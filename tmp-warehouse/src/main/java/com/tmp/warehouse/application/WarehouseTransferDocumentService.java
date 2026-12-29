package com.tmp.warehouse.application;

import com.tmp.document.api.CreateDocumentCommand;
import com.tmp.document.api.DocumentEngine;
import com.tmp.document.api.DocumentMetadata;
import com.tmp.document.api.DocumentStatus;
import com.tmp.warehouse.application.document.WarehouseTransferDocumentProcessor;
import com.tmp.warehouse.domain.InvalidWarehouseStateException;
import com.tmp.warehouse.domain.MaterialReferenceId;
import com.tmp.warehouse.domain.StockQuantity;
import com.tmp.warehouse.domain.TransferContinuationReason;
import com.tmp.warehouse.domain.WarehouseId;
import com.tmp.warehouse.domain.WarehouseTransferDocument;
import com.tmp.warehouse.domain.WarehouseTransferLine;
import com.tmp.warehouse.domain.WarehouseTransferLineId;
import com.tmp.warehouse.domain.repository.MaterialReferenceDimensionalSettingsRepository;
import com.tmp.warehouse.domain.repository.MaterialReferenceRepository;
import com.tmp.warehouse.domain.repository.TransferTaskStateRepository;
import com.tmp.warehouse.domain.repository.WarehouseCatalogRepository;
import com.tmp.warehouse.domain.repository.WarehouseTransferDocumentRepository;
import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Application service for Warehouse-owned multi-line Transfer Document foundation (Stage 3.5.2).
 *
 * <p>Creates Document Engine DRAFT + typed payload atomically via {@link TransactionTemplate}.
 * Does not mutate stock.
 */
@SuppressFBWarnings(
        value = "EI_EXPOSE_REP2",
        justification = "Stores Spring-managed collaborators.")
public final class WarehouseTransferDocumentService {

    /** Document Engine title for user/manual Transfer Documents (Остатки → Переместить). */
    public static final String MANUAL_TRANSFER_DOCUMENT_TITLE = "Перемещение материалов";

    /**
     * Document Engine title for demand-driven Transfer Documents (Material Requirement → Warehouse
     * task). Used to distinguish RECEIVE_SHORTFALL continuation policy without a schema change.
     */
    public static final String DEMAND_TRANSFER_DOCUMENT_TITLE =
            "Перемещение материалов (потребность)";

    private final DocumentEngine documentEngine;
    private final WarehouseTransferDocumentRepository repository;
    private final TransferTaskStateRepository taskStates;
    private final WarehouseCatalogRepository warehouses;
    private final MaterialReferenceRepository materials;
    private final WarehouseResponsibilityGuard responsibilityGuard;
    private final TransactionTemplate transactionTemplate;
    private final MaterialReferenceDimensionalSettingsRepository dimensionalSettings;

    public WarehouseTransferDocumentService(
            DocumentEngine documentEngine,
            WarehouseTransferDocumentRepository repository,
            WarehouseCatalogRepository warehouses,
            MaterialReferenceRepository materials,
            WarehouseResponsibilityGuard responsibilityGuard,
            TransactionTemplate transactionTemplate) {
        this(
                documentEngine,
                repository,
                NoOpTransferTaskStateRepository.INSTANCE,
                warehouses,
                materials,
                responsibilityGuard,
                transactionTemplate);
    }

    public WarehouseTransferDocumentService(
            DocumentEngine documentEngine,
            WarehouseTransferDocumentRepository repository,
            TransferTaskStateRepository taskStates,
            WarehouseCatalogRepository warehouses,
            MaterialReferenceRepository materials,
            WarehouseResponsibilityGuard responsibilityGuard,
            TransactionTemplate transactionTemplate) {
        this(
                documentEngine,
                repository,
                taskStates,
                warehouses,
                materials,
                responsibilityGuard,
                transactionTemplate,
                null);
    }

    public WarehouseTransferDocumentService(
            DocumentEngine documentEngine,
            WarehouseTransferDocumentRepository repository,
            TransferTaskStateRepository taskStates,
            WarehouseCatalogRepository warehouses,
            MaterialReferenceRepository materials,
            WarehouseResponsibilityGuard responsibilityGuard,
            TransactionTemplate transactionTemplate,
            MaterialReferenceDimensionalSettingsRepository dimensionalSettings) {
        this.documentEngine = Objects.requireNonNull(documentEngine, "documentEngine");
        this.repository = Objects.requireNonNull(repository, "repository");
        this.taskStates = Objects.requireNonNull(taskStates, "taskStates");
        this.warehouses = Objects.requireNonNull(warehouses, "warehouses");
        this.materials = Objects.requireNonNull(materials, "materials");
        this.responsibilityGuard =
                Objects.requireNonNull(responsibilityGuard, "responsibilityGuard");
        this.transactionTemplate =
                Objects.requireNonNull(transactionTemplate, "transactionTemplate");
        this.dimensionalSettings = dimensionalSettings;
    }

    public CreatedTransferDocument create(CreateCommand command) {
        Objects.requireNonNull(command, "command");
        WarehouseId source = WarehouseId.of(command.sourceWarehouseId());
        WarehouseId destination = WarehouseId.of(command.destinationWarehouseId());
        responsibilityGuard.requireResponsible(source);
        requireWarehouseExists(source);
        requireWarehouseExists(destination);
        if (source.equals(destination)) {
            throw new InvalidWarehouseStateException(
                    "Transfer document requires distinct warehouses: warehouseId=" + source);
        }
        List<WarehouseTransferLine> lines = mapLines(command.lines());

        CreatedTransferDocument created =
                transactionTemplate.execute(
                        status -> insertOrdinaryDraft(source, destination, lines));
        if (created == null) {
            throw new IllegalStateException("Transfer document create returned null");
        }
        return created;
    }

    /**
     * Internal Stage 3.5.7 shortfall continuation: Document Engine DRAFT + typed payload + lineage
     * for the same source/destination route. Must run inside the caller's outer transaction.
     * Does not invoke source routing and does not assign a worker.
     */
    public CreatedTransferDocument createShortfallContinuation(
            UUID parentDocumentId,
            WarehouseId sourceWarehouseId,
            WarehouseId destinationWarehouseId,
            List<WarehouseTransferLine> remainderLines) {
        return createContinuation(
                parentDocumentId,
                TransferContinuationReason.SHORTFALL,
                sourceWarehouseId,
                destinationWarehouseId,
                remainderLines);
    }

    /**
     * Capability-internal continuation factory (SHORTFALL / RECEIVE_SHORTFALL). Invoked only after
     * the caller has authorized the parent operation and locked trusted parent payload. Does not
     * re-check current-user source responsibility — system-owned orchestration, not a public bypass.
     */
    public CreatedTransferDocument createContinuation(
            UUID parentDocumentId,
            TransferContinuationReason reason,
            WarehouseId sourceWarehouseId,
            WarehouseId destinationWarehouseId,
            List<WarehouseTransferLine> remainderLines) {
        Objects.requireNonNull(parentDocumentId, "parentDocumentId");
        Objects.requireNonNull(reason, "reason");
        Objects.requireNonNull(sourceWarehouseId, "sourceWarehouseId");
        Objects.requireNonNull(destinationWarehouseId, "destinationWarehouseId");
        Objects.requireNonNull(remainderLines, "remainderLines");
        if (remainderLines.isEmpty()) {
            throw new InvalidWarehouseStateException(
                    "Continuation requires at least one remainder line: parentDocumentId="
                            + parentDocumentId
                            + ", reason="
                            + reason);
        }
        if (sourceWarehouseId.equals(destinationWarehouseId)) {
            throw new InvalidWarehouseStateException(
                    "Transfer document requires distinct warehouses: warehouseId="
                            + sourceWarehouseId);
        }
        if (!repository.existsByDocumentId(parentDocumentId)) {
            throw new IllegalArgumentException(
                    "Continuation parent transfer payload not found: " + parentDocumentId);
        }
        DocumentMetadata parent =
                documentEngine
                        .findById(parentDocumentId)
                        .orElseThrow(
                                () ->
                                        new IllegalArgumentException(
                                                "Continuation parent document not found: "
                                                        + parentDocumentId));
        lockAssignedMaterials(remainderLines);
        DocumentMetadata draft =
                documentEngine.createDocument(
                        new CreateDocumentCommand(
                                WarehouseTransferDocumentProcessor.DOCUMENT_TYPE_ID,
                                titleFor(isDemandDrivenTitle(parent.title()))));
        WarehouseTransferDocument payload =
                WarehouseTransferDocument.createContinuation(
                        draft.id(),
                        parentDocumentId,
                        reason,
                        sourceWarehouseId,
                        destinationWarehouseId,
                        remainderLines);
        repository.insert(payload);
        return new CreatedTransferDocument(draft, payload);
    }

    /**
     * Capability-internal demand-driven DRAFT creation (Stage 3.5.10). Reuses the same Document
     * Engine + payload + repository + material/warehouse validation primitive as the ordinary
     * user-facing {@link #create}, but does NOT check current-user source responsibility — it is
     * trusted backend orchestration (Warehouse demand command), not a public UI bypass. Must run
     * inside the caller's outer transaction (participates via ambient TX); does not open its own.
     */
    public CreatedTransferDocument createDemandDraft(
            WarehouseId sourceWarehouseId,
            WarehouseId destinationWarehouseId,
            List<LineInput> lineInputs) {
        Objects.requireNonNull(sourceWarehouseId, "sourceWarehouseId");
        Objects.requireNonNull(destinationWarehouseId, "destinationWarehouseId");
        Objects.requireNonNull(lineInputs, "lineInputs");
        requireWarehouseExists(sourceWarehouseId);
        requireWarehouseExists(destinationWarehouseId);
        if (sourceWarehouseId.equals(destinationWarehouseId)) {
            throw new InvalidWarehouseStateException(
                    "Transfer document requires distinct warehouses: warehouseId="
                            + sourceWarehouseId);
        }
        if (lineInputs.isEmpty()) {
            throw new InvalidWarehouseStateException(
                    "Demand-driven transfer document requires at least one line: source="
                            + sourceWarehouseId);
        }
        List<WarehouseTransferLine> lines = mapLines(lineInputs);
        return insertOrdinaryDraft(
                sourceWarehouseId, destinationWarehouseId, lines, true);
    }

    private CreatedTransferDocument insertOrdinaryDraft(
            WarehouseId source, WarehouseId destination, List<WarehouseTransferLine> lines) {
        return insertOrdinaryDraft(source, destination, lines, false);
    }

    private CreatedTransferDocument insertOrdinaryDraft(
            WarehouseId source,
            WarehouseId destination,
            List<WarehouseTransferLine> lines,
            boolean demandDriven) {
        lockAssignedMaterials(lines);
        DocumentMetadata draft =
                documentEngine.createDocument(
                        new CreateDocumentCommand(
                                WarehouseTransferDocumentProcessor.DOCUMENT_TYPE_ID,
                                titleFor(demandDriven)));
        WarehouseTransferDocument payload =
                WarehouseTransferDocument.create(draft.id(), source, destination, lines);
        repository.insert(payload);
        return new CreatedTransferDocument(draft, payload);
    }

    public LoadedTransferDocument update(UpdateCommand command) {
        Objects.requireNonNull(command, "command");
        LoadedTransferDocument loaded =
                transactionTemplate.execute(
                        status -> {
                            DocumentMetadata metadata = requireDraftDocument(command.documentId());
                            WarehouseTransferDocument existing =
                                    repository
                                            .findByDocumentId(command.documentId())
                                            .orElseThrow(
                                                    () ->
                                                            new IllegalArgumentException(
                                                                    "Transfer document payload not found: "
                                                                            + command
                                                                                    .documentId()));
                            responsibilityGuard.requireResponsible(existing.sourceWarehouseId());

                            WarehouseId newSource = WarehouseId.of(command.sourceWarehouseId());
                            WarehouseId newDestination =
                                    WarehouseId.of(command.destinationWarehouseId());
                            if (!newSource.equals(existing.sourceWarehouseId())) {
                                responsibilityGuard.requireResponsible(newSource);
                            }
                            requireWarehouseExists(newSource);
                            requireWarehouseExists(newDestination);
                            if (newSource.equals(newDestination)) {
                                throw new InvalidWarehouseStateException(
                                        "Transfer document requires distinct warehouses: warehouseId="
                                                + newSource);
                            }

                            List<WarehouseTransferLine> lines = mapLines(command.lines());
                            lockAssignedMaterials(lines);
                            boolean sourceChanged = !newSource.equals(existing.sourceWarehouseId());
                            WarehouseTransferDocument updated =
                                    existing.withContent(
                                            newSource,
                                            newDestination,
                                            lines,
                                            command.expectedPayloadRevision());
                            repository.update(updated, command.expectedPayloadRevision());
                            if (sourceChanged) {
                                // Stale informational worker for previous source must clear
                                // atomically with the payload update (Stage 3.5.5).
                                taskStates.clear(command.documentId());
                            }
                            WarehouseTransferDocument persisted =
                                    repository
                                            .findByDocumentId(command.documentId())
                                            .orElseThrow(
                                                    () ->
                                                            new IllegalStateException(
                                                                    "Transfer document missing after update: "
                                                                            + command
                                                                                    .documentId()));
                            return new LoadedTransferDocument(metadata, persisted);
                        });
        if (loaded == null) {
            throw new IllegalStateException("Transfer document update returned null");
        }
        return loaded;
    }

    public void delete(UUID documentId) {
        Objects.requireNonNull(documentId, "documentId");
        transactionTemplate.executeWithoutResult(
                status -> {
                    DocumentMetadata metadata = requireDraftDocument(documentId);
                    WarehouseTransferDocument existing =
                            repository
                                    .findByDocumentId(documentId)
                                    .orElseThrow(
                                            () ->
                                                    new IllegalArgumentException(
                                                            "Transfer document payload not found: "
                                                                    + documentId));
                    responsibilityGuard.requireResponsible(existing.sourceWarehouseId());
                    documentEngine.deleteDocument(metadata.id());
                });
    }

    public Optional<LoadedTransferDocument> findByDocumentId(UUID documentId) {
        Objects.requireNonNull(documentId, "documentId");
        Optional<DocumentMetadata> metadata = documentEngine.findById(documentId);
        if (metadata.isEmpty()) {
            return Optional.empty();
        }
        Optional<WarehouseTransferDocument> payload = repository.findByDocumentId(documentId);
        if (payload.isEmpty()) {
            return Optional.empty();
        }
        WarehouseTransferDocument document = payload.orElseThrow();
        requireReadResponsibility(document);
        return Optional.of(new LoadedTransferDocument(metadata.orElseThrow(), document));
    }

    private void requireReadResponsibility(WarehouseTransferDocument document) {
        try {
            responsibilityGuard.requireResponsible(document.sourceWarehouseId());
        } catch (RuntimeException sourceDenied) {
            try {
                responsibilityGuard.requireResponsible(document.destinationWarehouseId());
            } catch (RuntimeException destinationDenied) {
                throw sourceDenied;
            }
        }
    }

    private DocumentMetadata requireDraftDocument(UUID documentId) {
        DocumentMetadata metadata =
                documentEngine
                        .findById(documentId)
                        .orElseThrow(
                                () ->
                                        new IllegalArgumentException(
                                                "Document not found: " + documentId));
        if (metadata.status() != DocumentStatus.DRAFT) {
            throw new IllegalStateException(
                    "Transfer document payload is editable only in DRAFT: documentId="
                            + documentId
                            + ", status="
                            + metadata.status());
        }
        return metadata;
    }

    private void requireWarehouseExists(WarehouseId warehouseId) {
        boolean exists =
                warehouses.findAll().stream().anyMatch(w -> w.id().equals(warehouseId));
        if (!exists) {
            throw new IllegalArgumentException("Warehouse not found: " + warehouseId.value());
        }
    }

    private List<WarehouseTransferLine> mapLines(List<LineInput> inputs) {
        List<LineInput> safe = inputs == null ? List.of() : inputs;
        List<WarehouseTransferLine> lines = new ArrayList<>(safe.size());
        int order = 1;
        for (LineInput input : safe) {
            Objects.requireNonNull(input, "line");
            Objects.requireNonNull(input.materialReferenceId(), "materialReferenceId");
            Objects.requireNonNull(input.quantity(), "quantity");
            if (materials.findById(MaterialReferenceId.of(input.materialReferenceId())).isEmpty()) {
                throw new IllegalArgumentException(
                        "Material reference not found: " + input.materialReferenceId());
            }
            WarehouseTransferLineId lineId =
                    input.lineId() == null
                            ? WarehouseTransferLineId.generate()
                            : WarehouseTransferLineId.of(input.lineId());
            int lineOrder = input.lineOrder() != null ? input.lineOrder() : order;
            lines.add(
                    WarehouseTransferLine.of(
                            lineId,
                            MaterialReferenceId.of(input.materialReferenceId()),
                            StockQuantity.of(input.quantity()),
                            lineOrder));
            order++;
        }
        return lines;
    }

    private void lockAssignedMaterials(List<WarehouseTransferLine> lines) {
        if (dimensionalSettings == null) {
            return;
        }
        lines.stream()
                .map(WarehouseTransferLine::materialReferenceId)
                .distinct()
                .sorted((left, right) -> left.value().compareTo(right.value()))
                .forEach(
                        materialId -> {
                            dimensionalSettings.lockMaterialReference(materialId);
                            dimensionalSettings.lockAccountingSettings(materialId);
                        });
    }

    /**
     * Stable Document Engine title — must not embed mutable DRAFT source/destination route
     * (Stage 3.5.2 corrective / 3.5.3). Demand title marks Material Requirement origin for
     * RECEIVE_SHORTFALL continuation policy.
     */
    static String titleFor(boolean demandDriven) {
        return demandDriven ? DEMAND_TRANSFER_DOCUMENT_TITLE : MANUAL_TRANSFER_DOCUMENT_TITLE;
    }

    static boolean isDemandDrivenTitle(String title) {
        return DEMAND_TRANSFER_DOCUMENT_TITLE.equals(title);
    }

    public record LineInput(
            UUID lineId, UUID materialReferenceId, BigDecimal quantity, Integer lineOrder) {}

    public record CreateCommand(
            UUID sourceWarehouseId, UUID destinationWarehouseId, List<LineInput> lines) {
        public CreateCommand {
            lines = lines == null ? List.of() : List.copyOf(lines);
        }
    }

    public record UpdateCommand(
            UUID documentId,
            long expectedPayloadRevision,
            UUID sourceWarehouseId,
            UUID destinationWarehouseId,
            List<LineInput> lines) {
        public UpdateCommand {
            lines = lines == null ? List.of() : List.copyOf(lines);
        }
    }

    public record CreatedTransferDocument(
            DocumentMetadata metadata, WarehouseTransferDocument payload) {}

    public record LoadedTransferDocument(
            DocumentMetadata metadata, WarehouseTransferDocument payload) {}

    /** No-op for unit tests that never exercise task assignment. */
    private static final class NoOpTransferTaskStateRepository implements TransferTaskStateRepository {
        static final NoOpTransferTaskStateRepository INSTANCE = new NoOpTransferTaskStateRepository();

        @Override
        public Optional<com.tmp.warehouse.domain.TransferTaskAssignment> findByDocumentId(
                UUID documentId) {
            return Optional.empty();
        }

        @Override
        public java.util.Map<UUID, com.tmp.warehouse.domain.TransferTaskAssignment> findByDocumentIds(
                java.util.Collection<UUID> documentIds) {
            return java.util.Map.of();
        }

        @Override
        public com.tmp.warehouse.domain.TransferTaskAssignment takeInWork(
                UUID documentId, UUID workingUserId, java.time.Instant workingSince) {
            throw new UnsupportedOperationException("task state not wired");
        }

        @Override
        public void clear(UUID documentId) {
            // no-op when task persistence is not wired (unit stubs)
        }
    }
}
