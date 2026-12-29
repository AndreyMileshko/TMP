package com.tmp.warehouse.application;

import com.tmp.document.api.DocumentEngine;
import com.tmp.document.api.DocumentMetadata;
import com.tmp.document.api.DocumentStatus;
import com.tmp.warehouse.application.document.WarehouseTransferDocumentProcessor;
import com.tmp.warehouse.domain.InvalidWarehouseStateException;
import com.tmp.warehouse.domain.MaterialReference;
import com.tmp.warehouse.domain.StockQuantity;
import com.tmp.warehouse.domain.StorageCellId;
import com.tmp.warehouse.domain.TransferDocumentOptimisticLockException;
import com.tmp.warehouse.domain.TransferDocumentSendAllocation;
import com.tmp.warehouse.domain.WarehouseTransferDocument;
import com.tmp.warehouse.domain.WarehouseTransferLine;
import com.tmp.warehouse.domain.WarehouseTransferLineId;
import com.tmp.warehouse.domain.repository.MaterialReferenceRepository;
import com.tmp.warehouse.domain.repository.TransferDocumentSendAllocationRepository;
import com.tmp.warehouse.domain.repository.TransferTaskStateRepository;
import com.tmp.warehouse.domain.repository.WarehouseCatalogRepository;
import com.tmp.warehouse.domain.repository.WarehouseTransferDocumentRepository;
import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Application orchestrator for atomic physical SEND of a Warehouse Transfer Document (Stage 3.5.6
 * / 3.5.7).
 *
 * <p>Full send: stage allocations → POST → clear task (payload unchanged).
 *
 * <p>Shortfall: shrink DRAFT payload to actual sent quantities → synchronize Demand
 * {@code linked_quantity} on retained parent lines to the sent quantity → create continuation DRAFT
 * for remainder → stage allocations against retained original line IDs → POST adjusted original →
 * clear original task. Processor still requires exact coverage of the posted payload. When parent
 * lines carry Demand links, SHORTFALL continuation lines inherit Demand lineage atomically
 * (B3B-3A). RECEIVE_SHORTFALL does not shrink the parent transfer line and does not rewrite parent
 * {@code linked_quantity}.
 */
@SuppressFBWarnings(
        value = "EI_EXPOSE_REP2",
        justification = "Stores Spring-managed collaborators.")
public final class WarehouseTransferSendService {

    private final DocumentEngine documentEngine;
    private final WarehouseTransferDocumentRepository transferDocuments;
    private final WarehouseTransferDocumentService transferDocumentService;
    private final TransferDocumentSendAllocationRepository sendAllocations;
    private final TransferTaskStateRepository taskStates;
    private final WarehouseCatalogRepository catalog;
    private final WarehouseResponsibilityGuard responsibilityGuard;
    private final WarehouseDemandContinuationLinkPropagator demandContinuationLinks;
    private final TransactionTemplate transactionTemplate;
    private final Clock clock;
    private final WarehouseDimensionalRelocationService dimensionalRelocation;
    private final MaterialReferenceRepository materials;

    public WarehouseTransferSendService(
            DocumentEngine documentEngine,
            WarehouseTransferDocumentRepository transferDocuments,
            WarehouseTransferDocumentService transferDocumentService,
            TransferDocumentSendAllocationRepository sendAllocations,
            TransferTaskStateRepository taskStates,
            WarehouseCatalogRepository catalog,
            WarehouseResponsibilityGuard responsibilityGuard,
            WarehouseDemandContinuationLinkPropagator demandContinuationLinks,
            TransactionTemplate transactionTemplate,
            Clock clock) {
        this(
                documentEngine,
                transferDocuments,
                transferDocumentService,
                sendAllocations,
                taskStates,
                catalog,
                responsibilityGuard,
                demandContinuationLinks,
                transactionTemplate,
                clock,
                null,
                null);
    }

    public WarehouseTransferSendService(
            DocumentEngine documentEngine,
            WarehouseTransferDocumentRepository transferDocuments,
            WarehouseTransferDocumentService transferDocumentService,
            TransferDocumentSendAllocationRepository sendAllocations,
            TransferTaskStateRepository taskStates,
            WarehouseCatalogRepository catalog,
            WarehouseResponsibilityGuard responsibilityGuard,
            WarehouseDemandContinuationLinkPropagator demandContinuationLinks,
            TransactionTemplate transactionTemplate,
            Clock clock,
            WarehouseDimensionalRelocationService dimensionalRelocation,
            MaterialReferenceRepository materials) {
        this.documentEngine = Objects.requireNonNull(documentEngine, "documentEngine");
        this.transferDocuments = Objects.requireNonNull(transferDocuments, "transferDocuments");
        this.transferDocumentService =
                Objects.requireNonNull(transferDocumentService, "transferDocumentService");
        this.sendAllocations = Objects.requireNonNull(sendAllocations, "sendAllocations");
        this.taskStates = Objects.requireNonNull(taskStates, "taskStates");
        this.catalog = Objects.requireNonNull(catalog, "catalog");
        this.responsibilityGuard =
                Objects.requireNonNull(responsibilityGuard, "responsibilityGuard");
        this.demandContinuationLinks =
                Objects.requireNonNull(demandContinuationLinks, "demandContinuationLinks");
        this.transactionTemplate =
                Objects.requireNonNull(transactionTemplate, "transactionTemplate");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.dimensionalRelocation = dimensionalRelocation;
        this.materials = materials;
    }

    public SendResult send(SendCommand command) {
        Objects.requireNonNull(command, "command");
        SendResult result =
                transactionTemplate.execute(
                        status -> {
                            WarehouseTransferDocument payload =
                                    transferDocuments
                                            .lockByDocumentId(command.documentId())
                                            .orElseThrow(
                                                    () ->
                                                            new IllegalArgumentException(
                                                                    "Transfer document payload not found: "
                                                                            + command
                                                                                    .documentId()));
                            DocumentMetadata metadata =
                                    documentEngine
                                            .findById(command.documentId())
                                            .orElseThrow(
                                                    () ->
                                                            new IllegalArgumentException(
                                                                    "Document not found: "
                                                                            + command
                                                                                    .documentId()));
                            if (!WarehouseTransferDocumentProcessor.DOCUMENT_TYPE_ID.equals(
                                    metadata.documentTypeId())) {
                                throw new IllegalArgumentException(
                                        "Not a warehouse.transfer document: "
                                                + command.documentId());
                            }
                            if (metadata.status() != DocumentStatus.DRAFT) {
                                throw new IllegalStateException(
                                        "Transfer document send requires DRAFT status: documentId="
                                                + command.documentId()
                                                + ", status="
                                                + metadata.status());
                            }
                            if (metadata.version() != command.expectedDocumentVersion()) {
                                throw new IllegalStateException(
                                        "Stale document version for transfer send: documentId="
                                                + command.documentId()
                                                + ", expected="
                                                + command.expectedDocumentVersion()
                                                + ", actual="
                                                + metadata.version());
                            }
                            if (payload.payloadRevision() != command.expectedPayloadRevision()) {
                                throw new TransferDocumentOptimisticLockException(
                                        command.documentId(),
                                        command.expectedPayloadRevision(),
                                        payload.payloadRevision());
                            }
                            lockAssignedMaterials(payload);
                            responsibilityGuard.requireResponsible(payload.sourceWarehouseId());

                            List<TransferDocumentSendAllocationValidator.AllocationInput> inputs =
                                    mapInputs(command.allocations());
                            TransferDocumentSendAllocationValidator.SendSupplyAnalysis supply =
                                    TransferDocumentSendAllocationValidator.analyzeSendSupply(
                                            payload, inputs);
                            TransferDocumentSendAllocationValidator
                                    .requireSourceCellsBelongToSourceWarehouse(
                                            payload.sourceWarehouseId(), inputs, catalog);

                            WarehouseTransferDocument payloadForPost = payload;
                            UUID continuationDocumentId = null;
                            if (!supply.fullSend()) {
                                ShortfallPreparation prepared =
                                        prepareShortfall(payload, supply, command);
                                payloadForPost = prepared.adjustedPayload();
                                continuationDocumentId = prepared.continuationDocumentId();
                            }

                            Instant now = clock.instant();
                            List<TransferDocumentSendAllocation> rows =
                                    new ArrayList<>(command.allocations().size());
                            for (SourceAllocationInput allocation : command.allocations()) {
                                rows.add(
                                        TransferDocumentSendAllocation.pending(
                                                UUID.randomUUID(),
                                                command.documentId(),
                                                WarehouseTransferLineId.of(allocation.lineId()),
                                                StorageCellId.of(
                                                        allocation.sourceStorageCellId()),
                                                StockQuantity.of(allocation.quantity()),
                                                now));
                            }
                            sendAllocations.insertAll(command.documentId(), rows);
                            stageDimensionalSend(command, payloadForPost);

                            DocumentMetadata posted =
                                    documentEngine.postDocument(command.documentId());
                            taskStates.clear(command.documentId());

                            List<UUID> sendOperationIds =
                                    sendAllocations.findByDocumentId(command.documentId()).stream()
                                            .map(
                                                    row ->
                                                            row.sendOperationIdOptional()
                                                                    .orElseThrow(
                                                                            () ->
                                                                                    new IllegalStateException(
                                                                                            "Send allocation missing operation after POST: "
                                                                                                    + row
                                                                                                            .id()))
                                                                    .value())
                                            .toList();
                            return new SendResult(
                                    posted.id(),
                                    posted.status().name(),
                                    posted.version(),
                                    payloadForPost.payloadRevision(),
                                    sendOperationIds,
                                    continuationDocumentId);
                        });
        if (result == null) {
            throw new IllegalStateException("Transfer document send returned null");
        }
        return result;
    }

    private ShortfallPreparation prepareShortfall(
            WarehouseTransferDocument original,
            TransferDocumentSendAllocationValidator.SendSupplyAnalysis supply,
            SendCommand command) {
        List<WarehouseTransferLine> actualSentLines = new ArrayList<>();
        List<WarehouseTransferLine> remainderLines = new ArrayList<>();
        for (WarehouseTransferLine line : original.orderedLines()) {
            UUID lineId = line.id().value();
            BigDecimal sent = supply.sentByLine().getOrDefault(lineId, BigDecimal.ZERO);
            BigDecimal remaining =
                    supply.remainderByLine().getOrDefault(lineId, BigDecimal.ZERO);
            if (sent.signum() > 0) {
                actualSentLines.add(
                        WarehouseTransferLine.of(
                                line.id(),
                                line.materialReferenceId(),
                                StockQuantity.of(sent),
                                line.lineOrder()));
            }
            if (remaining.signum() > 0) {
                // Preserve original relative lineOrder (gaps allowed by domain uniqueness).
                remainderLines.add(
                        WarehouseTransferLine.of(
                                WarehouseTransferLineId.generate(),
                                line.materialReferenceId(),
                                StockQuantity.of(remaining),
                                line.lineOrder()));
            }
        }
        if (actualSentLines.isEmpty() || remainderLines.isEmpty()) {
            throw new IllegalStateException(
                    "Shortfall preparation requires both sent and remainder lines: documentId="
                            + command.documentId());
        }

        long expectedRevision = original.payloadRevision();
        WarehouseTransferDocument adjusted =
                original.withContent(
                        original.sourceWarehouseId(),
                        original.destinationWarehouseId(),
                        actualSentLines,
                        expectedRevision);
        transferDocuments.update(adjusted, expectedRevision);
        // Park/restore keeps pre-shrink linked_quantity; sync retained parent links to sent qty.
        demandContinuationLinks.synchronizeLinkedQuantitiesToTransferLines(actualSentLines);

        WarehouseTransferDocumentService.CreatedTransferDocument continuation =
                transferDocumentService.createShortfallContinuation(
                        original.documentId(),
                        original.sourceWarehouseId(),
                        original.destinationWarehouseId(),
                        remainderLines);
        demandContinuationLinks.propagate(original.orderedLines(), continuation.payload());

        WarehouseTransferDocument persisted =
                transferDocuments
                        .findByDocumentId(command.documentId())
                        .orElseThrow(
                                () ->
                                        new IllegalStateException(
                                                "Transfer document missing after shortfall shrink: "
                                                        + command.documentId()));
        return new ShortfallPreparation(persisted, continuation.metadata().id());
    }

    private static List<TransferDocumentSendAllocationValidator.AllocationInput> mapInputs(
            List<SourceAllocationInput> allocations) {
        List<TransferDocumentSendAllocationValidator.AllocationInput> inputs =
                new ArrayList<>(allocations.size());
        for (SourceAllocationInput allocation : allocations) {
            Objects.requireNonNull(allocation, "allocation");
            inputs.add(
                    new TransferDocumentSendAllocationValidator.AllocationInput(
                            allocation.lineId(),
                            allocation.sourceStorageCellId(),
                            allocation.quantity()));
        }
        return inputs;
    }

    private record ShortfallPreparation(
            WarehouseTransferDocument adjustedPayload, UUID continuationDocumentId) {}

    private void lockAssignedMaterials(WarehouseTransferDocument payload) {
        if (dimensionalRelocation == null || materials == null) {
            return;
        }
        payload.orderedLines().stream()
                .map(WarehouseTransferLine::materialReferenceId)
                .distinct()
                .sorted((left, right) -> left.value().compareTo(right.value()))
                .forEach(
                        materialId ->
                                materials
                                        .findById(materialId)
                                        .ifPresent(dimensionalRelocation::lockAssignedSettings));
    }

    private void stageDimensionalSend(SendCommand command, WarehouseTransferDocument payload) {
        if (dimensionalRelocation == null || materials == null) {
            return;
        }
        List<TransferDocumentSendAllocation> persisted =
                sendAllocations.findByDocumentId(command.documentId());
        Map<UUID, WarehouseTransferLine> lines = new HashMap<>();
        for (WarehouseTransferLine line : payload.orderedLines()) {
            lines.put(line.id().value(), line);
        }
        Set<UUID> used = new HashSet<>();
        Map<UUID, com.tmp.warehouse.domain.StockPositionDimensionalComposition> remainingByCell =
                new HashMap<>();
        for (SourceAllocationInput input : command.allocations()) {
            TransferDocumentSendAllocation match =
                    persisted.stream()
                            .filter(
                                    row ->
                                            !used.contains(row.id())
                                                    && row.lineId().value().equals(input.lineId())
                                                    && row.sourceStorageCellId()
                                                            .value()
                                                            .equals(input.sourceStorageCellId())
                                                    && row.quantity()
                                                            .value()
                                                            .compareTo(input.quantity())
                                                            == 0
                                                    && !row.hasSendOperation())
                            .findFirst()
                            .orElseThrow(
                                    () ->
                                            new IllegalStateException(
                                                    "Staged send allocation missing for dimensional composition"));
            used.add(match.id());
            WarehouseTransferLine line = lines.get(input.lineId());
            MaterialReference material =
                    materials
                            .findById(line.materialReferenceId())
                            .orElseThrow(
                                    () ->
                                            new InvalidWarehouseStateException(
                                                    "Material reference not found: "
                                                            + line.materialReferenceId().value()));
            com.tmp.warehouse.domain.StockPositionDimensionalComposition remaining =
                    remainingByCell.computeIfAbsent(
                            match.sourceStorageCellId().value(),
                            ignored ->
                                    dimensionalRelocation
                                            .findAvailableComposition(
                                                    material,
                                                    payload.sourceWarehouseId(),
                                                    match.sourceStorageCellId())
                                            .orElse(null));
            if (remaining != null
                    && remaining.hasConfirmedGroups()
                    && !input.confirmedBarGroups().isEmpty()) {
                try {
                    remaining =
                            remaining.subtractConfirmed(
                                    WarehouseDimensionalRelocationService.toBarGroups(
                                            input.confirmedBarGroups()));
                } catch (IllegalArgumentException ex) {
                    throw new InvalidWarehouseStateException(ex.getMessage(), ex);
                }
                remainingByCell.put(match.sourceStorageCellId().value(), remaining);
            }
            dimensionalRelocation.stageSendAllocation(
                    match.id(),
                    material,
                    payload.sourceWarehouseId(),
                    match.sourceStorageCellId(),
                    match.quantity(),
                    input.confirmedBarGroups());
        }
    }

    public record SourceAllocationInput(
            UUID lineId,
            UUID sourceStorageCellId,
            BigDecimal quantity,
            List<ReceiptRequest.ConfirmedBarGroup> confirmedBarGroups) {
        public SourceAllocationInput {
            Objects.requireNonNull(lineId, "lineId");
            Objects.requireNonNull(sourceStorageCellId, "sourceStorageCellId");
            Objects.requireNonNull(quantity, "quantity");
            confirmedBarGroups =
                    confirmedBarGroups == null ? List.of() : List.copyOf(confirmedBarGroups);
        }

        public SourceAllocationInput(UUID lineId, UUID sourceStorageCellId, BigDecimal quantity) {
            this(lineId, sourceStorageCellId, quantity, List.of());
        }
    }

    public record SendCommand(
            UUID documentId,
            long expectedDocumentVersion,
            long expectedPayloadRevision,
            List<SourceAllocationInput> allocations) {
        public SendCommand {
            Objects.requireNonNull(documentId, "documentId");
            allocations = allocations == null ? List.of() : List.copyOf(allocations);
        }
    }

    public record SendResult(
            UUID documentId,
            String documentStatus,
            long documentVersion,
            long payloadRevision,
            List<UUID> sendOperationIds,
            UUID continuationDocumentId) {
        public SendResult {
            Objects.requireNonNull(documentId, "documentId");
            Objects.requireNonNull(documentStatus, "documentStatus");
            sendOperationIds =
                    sendOperationIds == null ? List.of() : List.copyOf(sendOperationIds);
        }
    }
}
