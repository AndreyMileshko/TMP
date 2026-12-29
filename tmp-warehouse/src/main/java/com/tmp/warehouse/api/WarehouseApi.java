package com.tmp.warehouse.api;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Combined Warehouse public surface for Stage 6 UI bootstrap.
 *
 * <p>Cross-capability integration must depend on {@link WarehouseQueryApi} and {@link
 * WarehouseCommandApi} separately rather than this aggregate.
 */
public interface WarehouseApi extends WarehouseQueryApi, WarehouseCommandApi {

    /** Normalized material identity for exact availability queries. */
    record MaterialIdentityRequest(String article, String color, String size, String unitOfMeasure) {

        public MaterialIdentityRequest {
            java.util.Objects.requireNonNull(article, "article");
            color = color == null ? "" : color.trim();
            size = size == null ? "" : size.trim();
            unitOfMeasure = unitOfMeasure == null ? "" : unitOfMeasure.trim();
        }

        public static MaterialIdentityRequest of(
                String article, String color, String size, String unitOfMeasure) {
            return new MaterialIdentityRequest(article, color, size, unitOfMeasure);
        }
    }

    /**
     * Confirmed physical bar group for a {@code BAR_LENGTH} receipt: length in millimetres and
     * integer bar count. Meterage is derived; this DTO does not expose Warehouse domain types.
     */
    record ReceiptBarGroup(java.math.BigDecimal lengthMm, int barCount) {

        public ReceiptBarGroup {
            java.util.Objects.requireNonNull(lengthMm, "lengthMm");
        }
    }

    record ReceiptCommand(
            String article,
            String name,
            String color,
            String size,
            String unitOfMeasure,
            java.math.BigDecimal quantity,
            UUID warehouseId,
            UUID storageCellId,
            List<ReceiptBarGroup> confirmedBarGroups) {

        public ReceiptCommand {
            java.util.Objects.requireNonNull(article, "article");
            java.util.Objects.requireNonNull(name, "name");
            java.util.Objects.requireNonNull(quantity, "quantity");
            java.util.Objects.requireNonNull(warehouseId, "warehouseId");
            java.util.Objects.requireNonNull(storageCellId, "storageCellId");
            confirmedBarGroups =
                    confirmedBarGroups == null ? List.of() : List.copyOf(confirmedBarGroups);
        }

        /** Quantitative receipt without dimensional composition (legacy / non-BAR_LENGTH). */
        public ReceiptCommand(
                String article,
                String name,
                String color,
                String size,
                String unitOfMeasure,
                java.math.BigDecimal quantity,
                UUID warehouseId,
                UUID storageCellId) {
            this(
                    article,
                    name,
                    color,
                    size,
                    unitOfMeasure,
                    quantity,
                    warehouseId,
                    storageCellId,
                    List.of());
        }
    }

    /**
     * Opaque origin of a Warehouse Consumption (informational metadata only).
     *
     * <p>Typically a Production Release document identity plus the customer order number(s)
     * attributed by the caller. Warehouse persists and displays this data; it does not validate the
     * referenced document and does not compute order attribution.
     */
    record ConsumptionOrigin(
            String sourceDocumentType,
            UUID sourceDocumentId,
            String sourceDocumentNumber,
            java.util.List<String> customerOrderNumbers) {

        public ConsumptionOrigin {
            java.util.Objects.requireNonNull(sourceDocumentType, "sourceDocumentType");
            java.util.Objects.requireNonNull(sourceDocumentId, "sourceDocumentId");
            java.util.Objects.requireNonNull(sourceDocumentNumber, "sourceDocumentNumber");
            java.util.Objects.requireNonNull(customerOrderNumbers, "customerOrderNumbers");
            sourceDocumentType = sourceDocumentType.trim();
            sourceDocumentNumber = sourceDocumentNumber.trim();
            if (sourceDocumentType.isEmpty()) {
                throw new IllegalArgumentException("sourceDocumentType must not be blank");
            }
            if (sourceDocumentNumber.isEmpty()) {
                throw new IllegalArgumentException("sourceDocumentNumber must not be blank");
            }
            if (customerOrderNumbers.isEmpty()) {
                throw new IllegalArgumentException("customerOrderNumbers must not be empty");
            }
            java.util.ArrayList<String> normalized =
                    new java.util.ArrayList<>(customerOrderNumbers.size());
            for (String raw : customerOrderNumbers) {
                if (raw == null || raw.isBlank()) {
                    throw new IllegalArgumentException(
                            "customerOrderNumbers entries must not be blank");
                }
                String trimmed = raw.trim();
                if (!normalized.contains(trimmed)) {
                    normalized.add(trimmed);
                }
            }
            customerOrderNumbers = java.util.List.copyOf(normalized);
        }
    }

    record ConsumptionCommand(
            UUID materialReferenceId,
            java.math.BigDecimal quantity,
            UUID warehouseId,
            UUID storageCellId,
            ConsumptionOrigin origin,
            List<ReceiptBarGroup> confirmedBarGroups) {

        public ConsumptionCommand(
                UUID materialReferenceId,
                java.math.BigDecimal quantity,
                UUID warehouseId,
                UUID storageCellId) {
            this(materialReferenceId, quantity, warehouseId, storageCellId, null, List.of());
        }

        public ConsumptionCommand(
                UUID materialReferenceId,
                java.math.BigDecimal quantity,
                UUID warehouseId,
                UUID storageCellId,
                ConsumptionOrigin origin) {
            this(materialReferenceId, quantity, warehouseId, storageCellId, origin, List.of());
        }

        public ConsumptionCommand {
            java.util.Objects.requireNonNull(materialReferenceId, "materialReferenceId");
            java.util.Objects.requireNonNull(quantity, "quantity");
            java.util.Objects.requireNonNull(warehouseId, "warehouseId");
            java.util.Objects.requireNonNull(storageCellId, "storageCellId");
            confirmedBarGroups =
                    confirmedBarGroups == null ? List.of() : List.copyOf(confirmedBarGroups);
        }
    }

    record CreateTransferDraftCommand(
            UUID materialReferenceId,
            java.math.BigDecimal quantity,
            UUID sourceWarehouseId,
            UUID sourceStorageCellId,
            UUID destinationWarehouseId,
            UUID destinationStorageCellId) {

        public CreateTransferDraftCommand {
            java.util.Objects.requireNonNull(materialReferenceId, "materialReferenceId");
            java.util.Objects.requireNonNull(quantity, "quantity");
            java.util.Objects.requireNonNull(sourceWarehouseId, "sourceWarehouseId");
            java.util.Objects.requireNonNull(sourceStorageCellId, "sourceStorageCellId");
            java.util.Objects.requireNonNull(destinationWarehouseId, "destinationWarehouseId");
            java.util.Objects.requireNonNull(destinationStorageCellId, "destinationStorageCellId");
        }
    }

    record TransferRequestView(
            UUID operationId,
            String status,
            UUID materialReferenceId,
            java.math.BigDecimal quantity,
            UUID sourceWarehouseId,
            UUID sourceStorageCellId,
            UUID destinationWarehouseId,
            UUID destinationStorageCellId) {

        public TransferRequestView {
            java.util.Objects.requireNonNull(operationId, "operationId");
            java.util.Objects.requireNonNull(status, "status");
            java.util.Objects.requireNonNull(materialReferenceId, "materialReferenceId");
            java.util.Objects.requireNonNull(quantity, "quantity");
            java.util.Objects.requireNonNull(sourceWarehouseId, "sourceWarehouseId");
            java.util.Objects.requireNonNull(sourceStorageCellId, "sourceStorageCellId");
            java.util.Objects.requireNonNull(destinationWarehouseId, "destinationWarehouseId");
            // destinationStorageCellId may be null for deferred-destination drafts (Stage 3.5.3)
        }
    }

    /** One line of a multi-line Transfer Document command / view. */
    record TransferDocumentLineInput(
            UUID lineId, UUID materialReferenceId, BigDecimal quantity, Integer lineOrder) {

        public TransferDocumentLineInput {
            java.util.Objects.requireNonNull(materialReferenceId, "materialReferenceId");
            java.util.Objects.requireNonNull(quantity, "quantity");
        }
    }

    /**
     * Transfer line read model. Human material fields are resolved from Warehouse {@code
     * MaterialReference} at query time — never stringify {@code materialReferenceId} as article.
     */
    record TransferDocumentLineView(
            UUID lineId,
            UUID materialReferenceId,
            BigDecimal quantity,
            int lineOrder,
            String article,
            String materialName,
            String color,
            String size,
            String unitOfMeasure) {

        public TransferDocumentLineView {
            java.util.Objects.requireNonNull(lineId, "lineId");
            java.util.Objects.requireNonNull(materialReferenceId, "materialReferenceId");
            java.util.Objects.requireNonNull(quantity, "quantity");
            article = article == null ? "" : article;
            materialName = materialName == null ? "" : materialName;
            color = color == null ? "" : color;
            size = size == null ? "" : size;
            unitOfMeasure = unitOfMeasure == null ? "" : unitOfMeasure;
        }
    }

    /**
     * Create Warehouse-owned multi-line Transfer Document (Document Engine DRAFT + typed payload).
     * Empty initial lines are allowed.
     */
    record CreateTransferDocumentCommand(
            UUID sourceWarehouseId,
            UUID destinationWarehouseId,
            List<TransferDocumentLineInput> lines) {

        public CreateTransferDocumentCommand {
            java.util.Objects.requireNonNull(sourceWarehouseId, "sourceWarehouseId");
            java.util.Objects.requireNonNull(destinationWarehouseId, "destinationWarehouseId");
            lines = lines == null ? List.of() : List.copyOf(lines);
        }
    }

    /**
     * Atomically replace DRAFT Transfer Document warehouses and lines using payload optimistic
     * lock.
     */
    record UpdateTransferDocumentCommand(
            UUID documentId,
            long expectedPayloadRevision,
            UUID sourceWarehouseId,
            UUID destinationWarehouseId,
            List<TransferDocumentLineInput> lines) {

        public UpdateTransferDocumentCommand {
            java.util.Objects.requireNonNull(documentId, "documentId");
            java.util.Objects.requireNonNull(sourceWarehouseId, "sourceWarehouseId");
            java.util.Objects.requireNonNull(destinationWarehouseId, "destinationWarehouseId");
            lines = lines == null ? List.of() : List.copyOf(lines);
        }
    }

    /** Combined Document Engine metadata + Warehouse Transfer Document payload view. */
    record TransferDocumentView(
            UUID documentId,
            String documentNumber,
            String title,
            String documentStatus,
            long documentVersion,
            UUID sourceWarehouseId,
            UUID destinationWarehouseId,
            int payloadSchemaVersion,
            long payloadRevision,
            List<TransferDocumentLineView> lines,
            UUID continuationOfDocumentId,
            String continuationReason,
            String settlementState,
            Long operationalRevision,
            String settlementDecision,
            String rejectionReason) {

        public TransferDocumentView {
            java.util.Objects.requireNonNull(documentId, "documentId");
            java.util.Objects.requireNonNull(documentNumber, "documentNumber");
            java.util.Objects.requireNonNull(title, "title");
            java.util.Objects.requireNonNull(documentStatus, "documentStatus");
            java.util.Objects.requireNonNull(sourceWarehouseId, "sourceWarehouseId");
            java.util.Objects.requireNonNull(destinationWarehouseId, "destinationWarehouseId");
            lines = lines == null ? List.of() : List.copyOf(lines);
        }
    }

    /**
     * Source-cell suggestions for one Transfer Document line (fixed source warehouse). Planning
     * only — does not reserve or mutate stock.
     */
    record TransferDocumentSourceSuggestionLine(
            UUID lineId,
            UUID materialReferenceId,
            String article,
            String materialName,
            String color,
            String size,
            String unitOfMeasure,
            BigDecimal requiredQuantity,
            List<SourceCellSuggestion> suggestions) {

        public TransferDocumentSourceSuggestionLine {
            java.util.Objects.requireNonNull(lineId, "lineId");
            java.util.Objects.requireNonNull(materialReferenceId, "materialReferenceId");
            java.util.Objects.requireNonNull(requiredQuantity, "requiredQuantity");
            article = article == null ? "" : article;
            materialName = materialName == null ? "" : materialName;
            color = color == null ? "" : color;
            size = size == null ? "" : size;
            unitOfMeasure = unitOfMeasure == null ? "" : unitOfMeasure;
            suggestions = suggestions == null ? List.of() : List.copyOf(suggestions);
        }
    }

    /**
     * Outstanding return target for one send allocation of a RETURN_PENDING Transfer Document.
     * Default cell is the original source cell from send allocation.
     */
    record TransferDocumentReturnPlanItem(
            UUID lineId,
            UUID materialReferenceId,
            String article,
            String materialName,
            String color,
            String size,
            String unitOfMeasure,
            BigDecimal outstandingQuantity,
            UUID defaultReturnStorageCellId,
            String defaultReturnStorageCellCode) {

        public TransferDocumentReturnPlanItem {
            java.util.Objects.requireNonNull(lineId, "lineId");
            java.util.Objects.requireNonNull(materialReferenceId, "materialReferenceId");
            java.util.Objects.requireNonNull(outstandingQuantity, "outstandingQuantity");
            java.util.Objects.requireNonNull(
                    defaultReturnStorageCellId, "defaultReturnStorageCellId");
            java.util.Objects.requireNonNull(
                    defaultReturnStorageCellCode, "defaultReturnStorageCellCode");
            article = article == null ? "" : article;
            materialName = materialName == null ? "" : materialName;
            color = color == null ? "" : color;
            size = size == null ? "" : size;
            unitOfMeasure = unitOfMeasure == null ? "" : unitOfMeasure;
        }
    }

    /** One destination-cell allocation for Transfer Document physical RECEIVE (Stage 3.5.8.1). */
    record TransferDocumentDestinationAllocationInput(
            UUID lineId,
            UUID destinationStorageCellId,
            BigDecimal quantity,
            List<ReceiptBarGroup> confirmedBarGroups) {

        public TransferDocumentDestinationAllocationInput {
            java.util.Objects.requireNonNull(lineId, "lineId");
            java.util.Objects.requireNonNull(destinationStorageCellId, "destinationStorageCellId");
            java.util.Objects.requireNonNull(quantity, "quantity");
            confirmedBarGroups =
                    confirmedBarGroups == null ? List.of() : List.copyOf(confirmedBarGroups);
        }

        public TransferDocumentDestinationAllocationInput(
                UUID lineId, UUID destinationStorageCellId, BigDecimal quantity) {
            this(lineId, destinationStorageCellId, quantity, List.of());
        }
    }

    /**
     * Document-level acceptance of a POSTED Transfer Document (Stage 3.5.8.1 / 3.5.8.2). Supports
     * full or partial acceptance: total accepted must be {@code > 0}; per-line accepted must be
     * {@code <=} sent. Full reject uses {@link WarehouseCommandApi#rejectTransferDocument}.
     */
    record ReceiveTransferDocumentCommand(
            UUID documentId,
            long expectedOperationalRevision,
            List<TransferDocumentDestinationAllocationInput> destinationAllocations) {

        public ReceiveTransferDocumentCommand {
            java.util.Objects.requireNonNull(documentId, "documentId");
            destinationAllocations =
                    destinationAllocations == null
                            ? List.of()
                            : List.copyOf(destinationAllocations);
        }
    }

    /** Compact result of a successful Transfer Document receive (full or partial). */
    record TransferDocumentReceiveResult(
            UUID documentId,
            String documentStatus,
            long documentVersion,
            String settlementState,
            String decision,
            long operationalRevision,
            List<UUID> receiveOperationIds,
            UUID continuationDocumentId) {

        public TransferDocumentReceiveResult {
            java.util.Objects.requireNonNull(documentId, "documentId");
            java.util.Objects.requireNonNull(documentStatus, "documentStatus");
            java.util.Objects.requireNonNull(settlementState, "settlementState");
            receiveOperationIds =
                    receiveOperationIds == null ? List.of() : List.copyOf(receiveOperationIds);
        }
    }

    /**
     * Whole-document reject of a POSTED Transfer Document awaiting receipt (Stage 3.5.8.3).
     * {@code rejectionReason} is mandatory (non-blank after trim, max 500). Caller must not supply
     * rejectedBy — resolved from the authenticated session.
     */
    record RejectTransferDocumentCommand(
            UUID documentId,
            long expectedOperationalRevision,
            String rejectionReason,
            boolean resupplyRequired) {

        public RejectTransferDocumentCommand {
            java.util.Objects.requireNonNull(documentId, "documentId");
        }

        /** Backward-compatible: resupply required (checkbox CHECKED / historical default). */
        public RejectTransferDocumentCommand(
                UUID documentId, long expectedOperationalRevision, String rejectionReason) {
            this(documentId, expectedOperationalRevision, rejectionReason, true);
        }
    }

    /** Compact result of a successful Transfer Document reject. */
    record TransferDocumentRejectResult(
            UUID documentId,
            String documentStatus,
            String settlementState,
            String decision,
            long operationalRevision,
            String rejectionReason,
            boolean resupplyRequired) {

        public TransferDocumentRejectResult {
            java.util.Objects.requireNonNull(documentId, "documentId");
            java.util.Objects.requireNonNull(documentStatus, "documentStatus");
            java.util.Objects.requireNonNull(settlementState, "settlementState");
        }

        /** Backward-compatible: assumes resupply required. */
        public TransferDocumentRejectResult(
                UUID documentId,
                String documentStatus,
                String settlementState,
                String decision,
                long operationalRevision,
                String rejectionReason) {
            this(
                    documentId,
                    documentStatus,
                    settlementState,
                    decision,
                    operationalRevision,
                    rejectionReason,
                    true);
        }
    }

    /** One return-cell allocation for Transfer Document physical RETURN (Stage 3.5.8.3). */
    record TransferDocumentReturnAllocationInput(
            UUID lineId, UUID returnStorageCellId, BigDecimal quantity) {

        public TransferDocumentReturnAllocationInput {
            java.util.Objects.requireNonNull(lineId, "lineId");
            java.util.Objects.requireNonNull(returnStorageCellId, "returnStorageCellId");
            java.util.Objects.requireNonNull(quantity, "quantity");
        }
    }

    /**
     * Physical return of outstanding Transfer Document materials to the source warehouse. Empty
     * {@code returnAllocations} uses the default plan (original source cells). Non-empty list is a
     * complete override covering outstanding quantity exactly.
     */
    record ReturnTransferMaterialsCommand(
            UUID documentId,
            long expectedOperationalRevision,
            List<TransferDocumentReturnAllocationInput> returnAllocations) {

        public ReturnTransferMaterialsCommand {
            java.util.Objects.requireNonNull(documentId, "documentId");
            returnAllocations =
                    returnAllocations == null ? List.of() : List.copyOf(returnAllocations);
        }
    }

    /** Compact result of a successful Transfer Document physical return. */
    record TransferDocumentReturnResult(
            UUID documentId,
            String documentStatus,
            String settlementState,
            String decision,
            long operationalRevision,
            List<UUID> returnOperationIds) {

        public TransferDocumentReturnResult {
            java.util.Objects.requireNonNull(documentId, "documentId");
            java.util.Objects.requireNonNull(documentStatus, "documentStatus");
            java.util.Objects.requireNonNull(settlementState, "settlementState");
            returnOperationIds =
                    returnOperationIds == null ? List.of() : List.copyOf(returnOperationIds);
        }
    }

    /** One source-cell allocation for Transfer Document physical SEND (Stage 3.5.6). */
    record TransferDocumentSourceAllocationInput(
            UUID lineId,
            UUID sourceStorageCellId,
            BigDecimal quantity,
            List<ReceiptBarGroup> confirmedBarGroups) {

        public TransferDocumentSourceAllocationInput {
            java.util.Objects.requireNonNull(lineId, "lineId");
            java.util.Objects.requireNonNull(sourceStorageCellId, "sourceStorageCellId");
            java.util.Objects.requireNonNull(quantity, "quantity");
            confirmedBarGroups =
                    confirmedBarGroups == null ? List.of() : List.copyOf(confirmedBarGroups);
        }

        public TransferDocumentSourceAllocationInput(
                UUID lineId, UUID sourceStorageCellId, BigDecimal quantity) {
            this(lineId, sourceStorageCellId, quantity, List.of());
        }
    }

    /**
     * Atomically send a DRAFT Transfer Document: stage source-cell allocations and POST (physical
     * AVAILABLE → IN_TRANSIT). Destination cell remains deferred until receive.
     */
    record SendTransferDocumentCommand(
            UUID documentId,
            long expectedDocumentVersion,
            long expectedPayloadRevision,
            List<TransferDocumentSourceAllocationInput> sourceAllocations) {

        public SendTransferDocumentCommand {
            java.util.Objects.requireNonNull(documentId, "documentId");
            sourceAllocations =
                    sourceAllocations == null ? List.of() : List.copyOf(sourceAllocations);
        }
    }

    /** Compact result of a successful Transfer Document physical SEND. */
    record TransferDocumentSendResult(
            UUID documentId,
            String documentStatus,
            long documentVersion,
            long payloadRevision,
            List<UUID> sendOperationIds,
            UUID continuationDocumentId) {

        public TransferDocumentSendResult {
            java.util.Objects.requireNonNull(documentId, "documentId");
            java.util.Objects.requireNonNull(documentStatus, "documentStatus");
            sendOperationIds =
                    sendOperationIds == null ? List.of() : List.copyOf(sendOperationIds);
        }
    }

    /**
     * Stage 3.5 / B3B-3C1 task kinds: preparation (DRAFT), receipt (POSTED+AWAITING_RECEIPT),
     * return materials (POSTED+RETURN_PENDING), and Demand-backed production material supply when
     * uncovered WAITING lines exist. Physical return action is Stage 3.5.8.3. Supply action
     * «Создать перемещение» is B3B-3C2 / B3-MA-02 (creates Transfer DRAFT only).
     */
    enum WarehouseTaskKind {
        TRANSFER_PREPARATION,
        TRANSFER_RECEIPT,
        RETURN_MATERIALS,
        PRODUCTION_MATERIAL_SUPPLY
    }

    /** Typed operational-task source identity (B3B-3C1). */
    enum WarehouseTaskSource {
        TRANSFER_DOCUMENT,
        WAREHOUSE_DEMAND
    }

    /** Derived informational task state: no assignment row → NEW; assignment present → IN_WORK. */
    enum WarehouseTaskState {
        NEW,
        IN_WORK
    }

    /**
     * Compact operational inbox projection.
     *
     * <p>Transfer-backed tasks use {@link WarehouseTaskSource#TRANSFER_DOCUMENT} with
     * {@code documentId}. Demand-backed supply tasks use {@link
     * WarehouseTaskSource#WAREHOUSE_DEMAND} with {@code demandId} (never faked as documentId).
     * Worker fields are opaque Security UUIDs / timestamps. {@code createdAt} is the authoritative
     * moment this projected task became actionable (preparation = document create; receipt =
     * settlement create at Send; return = settlement update into RETURN_PENDING; supply = Demand
     * acceptedAt) — not reused document createdAt across phases. For {@code RETURN_MATERIALS},
     * {@code settlementDecision}/{@code rejectionReason} expose reject metadata when decision is
     * {@code REJECTED}. Supply tasks have no source warehouse yet ({@code sourceWarehouseId} null).
     */
    record WarehouseTaskView(
            WarehouseTaskSource taskSource,
            UUID documentId,
            UUID demandId,
            String documentNumber,
            String sourceOrderNumber,
            WarehouseTaskKind taskKind,
            WarehouseTaskState taskState,
            UUID sourceWarehouseId,
            String sourceWarehouseCode,
            String sourceWarehouseName,
            UUID destinationWarehouseId,
            String destinationWarehouseCode,
            String destinationWarehouseName,
            int lineCount,
            UUID workingUserId,
            java.time.Instant workingSince,
            java.time.Instant createdAt,
            UUID continuationOfDocumentId,
            String continuationReason,
            String settlementState,
            Long operationalRevision,
            String settlementDecision,
            String rejectionReason) {

        public WarehouseTaskView {
            java.util.Objects.requireNonNull(taskSource, "taskSource");
            java.util.Objects.requireNonNull(taskKind, "taskKind");
            java.util.Objects.requireNonNull(taskState, "taskState");
            java.util.Objects.requireNonNull(destinationWarehouseId, "destinationWarehouseId");
            java.util.Objects.requireNonNull(createdAt, "createdAt");
            if (lineCount < 0) {
                throw new IllegalArgumentException("lineCount must not be negative");
            }
            switch (taskSource) {
                case TRANSFER_DOCUMENT -> {
                    java.util.Objects.requireNonNull(documentId, "documentId");
                    java.util.Objects.requireNonNull(documentNumber, "documentNumber");
                    java.util.Objects.requireNonNull(sourceWarehouseId, "sourceWarehouseId");
                    if (demandId != null) {
                        throw new IllegalArgumentException(
                                "demandId must be null for TRANSFER_DOCUMENT tasks");
                    }
                    if (taskKind == WarehouseTaskKind.PRODUCTION_MATERIAL_SUPPLY) {
                        throw new IllegalArgumentException(
                                "PRODUCTION_MATERIAL_SUPPLY requires WAREHOUSE_DEMAND source");
                    }
                }
                case WAREHOUSE_DEMAND -> {
                    java.util.Objects.requireNonNull(demandId, "demandId");
                    if (documentId != null) {
                        throw new IllegalArgumentException(
                                "documentId must be null for WAREHOUSE_DEMAND tasks");
                    }
                    if (taskKind != WarehouseTaskKind.PRODUCTION_MATERIAL_SUPPLY) {
                        throw new IllegalArgumentException(
                                "WAREHOUSE_DEMAND source requires PRODUCTION_MATERIAL_SUPPLY");
                    }
                    if (documentNumber == null || documentNumber.isBlank()) {
                        documentNumber = "—";
                    }
                }
            }
        }

        /** Stable sort/identity key: document id for transfers, demand id for supply tasks. */
        public UUID taskIdentity() {
            return taskSource == WarehouseTaskSource.WAREHOUSE_DEMAND ? demandId : documentId;
        }
    }

    /** Per-line outcome of «Создать перемещение» (B3B-3C2 / B3-MA-02). */
    enum PrepareDemandTransferLineOutcome {
        TRANSFER_CREATED,
        MATERIAL_UNMATCHED,
        MATERIAL_AMBIGUOUS,
        NO_AVAILABLE_STOCK,
        SKIPPED_ACTIVE_TRANSFER,
        SKIPPED_FULFILLED,
        SKIPPED_CANCELLED
    }

    record PrepareDemandTransferLineResult(
            UUID demandLineId,
            UUID sourceMaterialRequirementLineId,
            PrepareDemandTransferLineOutcome outcome,
            UUID materialReferenceId,
            BigDecimal routedQuantity,
            UUID warehouseDocumentId,
            UUID warehouseTransferLineId) {
        public PrepareDemandTransferLineResult {
            Objects.requireNonNull(demandLineId, "demandLineId");
            Objects.requireNonNull(
                    sourceMaterialRequirementLineId, "sourceMaterialRequirementLineId");
            Objects.requireNonNull(outcome, "outcome");
        }
    }

    /** Created Transfer DRAFT reference from supply preparation (no Warehouse internals). */
    record PreparedTransferDocument(
            UUID documentId, UUID sourceWarehouseId, UUID destinationWarehouseId) {
        public PreparedTransferDocument {
            Objects.requireNonNull(documentId, "documentId");
            Objects.requireNonNull(sourceWarehouseId, "sourceWarehouseId");
            Objects.requireNonNull(destinationWarehouseId, "destinationWarehouseId");
        }
    }

    /**
     * Compact typed result of supply-task Transfer preparation. Empty {@code documents} means
     * nothing was routed. Summary counts support UI messages without exposing Warehouse internals.
     */
    record PrepareProductionDemandTransfersResult(
            UUID demandId,
            List<PrepareDemandTransferLineResult> lineOutcomes,
            List<PreparedTransferDocument> documents,
            int transfersCreated,
            int linesRouted,
            int linesStillWaiting) {
        public PrepareProductionDemandTransfersResult {
            Objects.requireNonNull(demandId, "demandId");
            lineOutcomes = lineOutcomes == null ? List.of() : List.copyOf(lineOutcomes);
            documents = documents == null ? List.of() : List.copyOf(documents);
            if (transfersCreated < 0 || linesRouted < 0 || linesStillWaiting < 0) {
                throw new IllegalArgumentException("summary counts must be >= 0");
            }
        }

        public static PrepareProductionDemandTransfersResult of(
                UUID demandId,
                List<PrepareDemandTransferLineResult> lineOutcomes,
                List<PreparedTransferDocument> documents) {
            List<PrepareDemandTransferLineResult> outcomes =
                    lineOutcomes == null ? List.of() : List.copyOf(lineOutcomes);
            List<PreparedTransferDocument> docs =
                    documents == null ? List.of() : List.copyOf(documents);
            int routed = 0;
            int waiting = 0;
            for (PrepareDemandTransferLineResult line : outcomes) {
                switch (line.outcome()) {
                    case TRANSFER_CREATED -> routed++;
                    case MATERIAL_UNMATCHED, MATERIAL_AMBIGUOUS, NO_AVAILABLE_STOCK -> waiting++;
                    case SKIPPED_ACTIVE_TRANSFER, SKIPPED_FULFILLED, SKIPPED_CANCELLED -> {
                        // not waiting supply work for this command summary
                    }
                }
            }
            return new PrepareProductionDemandTransfersResult(
                    demandId, outcomes, docs, docs.size(), routed, waiting);
        }
    }

    /**
     * Logical transfer status for a send reference (or receive operation).
     *
     * <p>Legacy (non-document) transfers use {@code DRAFT}, {@code SENT}, {@code RECEIVED}.
     * Document-managed send allocations use settlement-aware statuses: {@code SENT}, {@code
     * PARTIALLY_RECEIVED}, {@code REJECTED}, {@code RETURNED}, {@code RECEIVED}.
     */
    record TransferStatusView(
            UUID operationId,
            OperationKind kind,
            String status,
            UUID materialReferenceId,
            java.math.BigDecimal quantity,
            UUID warehouseId,
            UUID storageCellId,
            UUID destinationWarehouseId,
            UUID destinationStorageCellId,
            UUID receiveOperationId) {

        public TransferStatusView {
            java.util.Objects.requireNonNull(operationId, "operationId");
            java.util.Objects.requireNonNull(kind, "kind");
            java.util.Objects.requireNonNull(status, "status");
        }
    }

    /** @deprecated Use {@link WarehouseQueryApi#checkAvailabilityByLegacyArticle} */
    @Deprecated
    default AvailabilityResult checkAvailability(String materialCode, java.math.BigDecimal quantity) {
        return checkAvailabilityByLegacyArticle(materialCode, quantity);
    }

    /** Public warehouse catalogue snapshot. */
    record WarehouseView(
            UUID warehouseId, String code, String name, boolean active, boolean productionWarehouse) {

        public WarehouseView {
            Objects.requireNonNull(warehouseId, "warehouseId");
            Objects.requireNonNull(code, "code");
            Objects.requireNonNull(name, "name");
        }

        /** Compatibility constructor — production flag defaults to false. */
        public WarehouseView(UUID warehouseId, String code, String name, boolean active) {
            this(warehouseId, code, name, active, false);
        }
    }

    /** Public storage cell catalogue snapshot. */
    record StorageCellView(UUID storageCellId, UUID warehouseId, String code, boolean active) {

        public StorageCellView {
            Objects.requireNonNull(storageCellId, "storageCellId");
            Objects.requireNonNull(warehouseId, "warehouseId");
            Objects.requireNonNull(code, "code");
        }
    }

    /** Create warehouse catalogue command. */
    record CreateWarehouseCommand(String code, String name, boolean active) {

        public CreateWarehouseCommand {
            Objects.requireNonNull(code, "code");
            Objects.requireNonNull(name, "name");
        }
    }

    /** Create storage cell catalogue command. */
    record CreateStorageCellCommand(UUID warehouseId, String code, boolean active) {

        public CreateStorageCellCommand {
            Objects.requireNonNull(warehouseId, "warehouseId");
            Objects.requireNonNull(code, "code");
        }
    }

    /** Update warehouse catalogue command (id immutable). */
    record UpdateWarehouseCommand(UUID warehouseId, String code, String name, boolean active) {

        public UpdateWarehouseCommand {
            Objects.requireNonNull(warehouseId, "warehouseId");
            Objects.requireNonNull(code, "code");
            Objects.requireNonNull(name, "name");
        }
    }

    /** Update storage cell catalogue command (id and warehouse immutable). */
    record UpdateStorageCellCommand(UUID storageCellId, String code, boolean active) {

        public UpdateStorageCellCommand {
            Objects.requireNonNull(storageCellId, "storageCellId");
            Objects.requireNonNull(code, "code");
        }
    }

    /** Warehouse-owned material reference snapshot. */
    record MaterialReferenceView(
            UUID materialReferenceId,
            String article,
            String name,
            String color,
            String size,
            String unitOfMeasure) {

        public MaterialReferenceView {
            Objects.requireNonNull(materialReferenceId, "materialReferenceId");
            Objects.requireNonNull(article, "article");
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(color, "color");
            Objects.requireNonNull(size, "size");
            Objects.requireNonNull(unitOfMeasure, "unitOfMeasure");
        }

        /** Backward-compatible alias for {@link #article()}. */
        public String materialCode() {
            return article;
        }
    }

    /** Extended MaterialReference display snapshot for Warehouse reads. */
    record MaterialReferenceDisplayView(
            String article,
            String materialName,
            String color,
            String size,
            String unitOfMeasure) {

        public MaterialReferenceDisplayView {
            Objects.requireNonNull(article, "article");
            Objects.requireNonNull(materialName, "materialName");
            Objects.requireNonNull(color, "color");
            Objects.requireNonNull(size, "size");
            Objects.requireNonNull(unitOfMeasure, "unitOfMeasure");
        }

        /** Backward-compatible alias for {@link #article()}. */
        public String materialCode() {
            return article;
        }
    }

    /** Public stock snapshot — not a domain StockPosition. */
    record StockView(
            UUID materialReferenceId,
            String article,
            String materialName,
            String color,
            String size,
            String unitOfMeasure,
            String warehouse,
            String storageCell,
            BigDecimal quantity,
            StockStateView stockState,
            String materialCode,
            UUID warehouseId,
            UUID storageCellId) {

        public StockView {
            Objects.requireNonNull(materialReferenceId, "materialReferenceId");
            Objects.requireNonNull(article, "article");
            Objects.requireNonNull(materialName, "materialName");
            Objects.requireNonNull(color, "color");
            Objects.requireNonNull(size, "size");
            Objects.requireNonNull(unitOfMeasure, "unitOfMeasure");
            Objects.requireNonNull(warehouse, "warehouse");
            Objects.requireNonNull(storageCell, "storageCell");
            Objects.requireNonNull(quantity, "quantity");
            Objects.requireNonNull(stockState, "stockState");
            Objects.requireNonNull(materialCode, "materialCode");
            Objects.requireNonNull(warehouseId, "warehouseId");
            Objects.requireNonNull(storageCellId, "storageCellId");
        }

        public static StockView of(
                UUID materialReferenceId,
                String article,
                String materialName,
                String color,
                String size,
                String unitOfMeasure,
                String warehouse,
                String storageCell,
                BigDecimal quantity,
                StockStateView stockState,
                UUID warehouseId,
                UUID storageCellId) {
            return new StockView(
                    materialReferenceId,
                    article,
                    materialName,
                    color,
                    size,
                    unitOfMeasure,
                    warehouse,
                    storageCell,
                    quantity,
                    stockState,
                    article,
                    warehouseId,
                    storageCellId);
        }
    }

    enum StockStateView {
        AVAILABLE,
        IN_TRANSIT,
        BLOCKED
    }

    /**
     * Warehouse-owned dimensional settings snapshot (STAGE8-001A). {@code accountingMethod} is empty
     * until a user assigns a mode; standard lengths do not imply BAR_LENGTH activation on stock.
     */
    record MaterialDimensionalCatalogView(
            Optional<String> accountingMethod,
            List<BigDecimal> standardBarLengthsMm,
            boolean barLengthActivated) {

        public MaterialDimensionalCatalogView(
                Optional<String> accountingMethod, List<BigDecimal> standardBarLengthsMm) {
            this(accountingMethod, standardBarLengthsMm, false);
        }

        public MaterialDimensionalCatalogView {
            Objects.requireNonNull(accountingMethod, "accountingMethod");
            standardBarLengthsMm =
                    standardBarLengthsMm == null
                            ? List.of()
                            : List.copyOf(standardBarLengthsMm);
        }
    }

    /**
     * Recorded dimensional composition status on a stock position. {@code NOT_RECORDED} is legacy
     * quantitative accounting, not a confirmed empty bar set.
     */
    enum StockDimensionalCompositionStatusView {
        NOT_RECORDED,
        LENGTH_UNKNOWN,
        PARTIALLY_CONFIRMED,
        CONFIRMED
    }

    /** One length group of physical bars on a stock position (public read model). */
    record StockDimensionalBarGroupView(BigDecimal lengthMm, int barCount) {

        public StockDimensionalBarGroupView {
            Objects.requireNonNull(lengthMm, "lengthMm");
            if (barCount <= 0) {
                throw new IllegalArgumentException("barCount must be positive: " + barCount);
            }
        }
    }

    /**
     * Dimensional composition read snapshot for one stock position. Does not mix standard catalog
     * lengths with factual bar groups.
     */
    record StockDimensionalCompositionView(
            StockDimensionalCompositionStatusView status,
            List<StockDimensionalBarGroupView> barGroups,
            Optional<BigDecimal> derivedQuantityMeters,
            Optional<Integer> physicalBarCount,
            Optional<BigDecimal> unknownQuantityMeters) {

        public StockDimensionalCompositionView(
                StockDimensionalCompositionStatusView status,
                List<StockDimensionalBarGroupView> barGroups,
                Optional<BigDecimal> derivedQuantityMeters,
                Optional<Integer> physicalBarCount) {
            this(status, barGroups, derivedQuantityMeters, physicalBarCount, Optional.empty());
        }

        public StockDimensionalCompositionView {
            Objects.requireNonNull(status, "status");
            barGroups = barGroups == null ? List.of() : List.copyOf(barGroups);
            Objects.requireNonNull(derivedQuantityMeters, "derivedQuantityMeters");
            Objects.requireNonNull(physicalBarCount, "physicalBarCount");
            Objects.requireNonNull(unknownQuantityMeters, "unknownQuantityMeters");
        }
    }

    /**
     * Stock position with quantitative balance and dimensional composition (read-only). Each row
     * belongs to one warehouse, cell, material and stock state.
     */
    record StockPositionDimensionalView(
            UUID stockPositionId,
            UUID materialReferenceId,
            UUID warehouseId,
            UUID storageCellId,
            StockStateView stockState,
            BigDecimal quantity,
            long stockPositionVersion,
            MaterialDimensionalCatalogView materialCatalog,
            StockDimensionalCompositionView composition) {

        public StockPositionDimensionalView {
            Objects.requireNonNull(stockPositionId, "stockPositionId");
            Objects.requireNonNull(materialReferenceId, "materialReferenceId");
            Objects.requireNonNull(warehouseId, "warehouseId");
            Objects.requireNonNull(storageCellId, "storageCellId");
            Objects.requireNonNull(stockState, "stockState");
            Objects.requireNonNull(quantity, "quantity");
            if (stockPositionVersion < 0) {
                throw new IllegalArgumentException(
                        "stockPositionVersion must not be negative: " + stockPositionVersion);
            }
            Objects.requireNonNull(materialCatalog, "materialCatalog");
            Objects.requireNonNull(composition, "composition");
        }
    }

    /** Default page size for modern Остатки summaries (aligned with Order list). */
    int STOCK_SUMMARY_DEFAULT_PAGE_SIZE = 50;

    /** Max page size for modern Остатки summaries. */
    int STOCK_SUMMARY_MAX_PAGE_SIZE = 100;

    /**
     * Material-level AVAILABLE stock summary for modern Остатки (not a persisted inventory entity).
     */
    record WarehouseStockSummaryView(
            UUID warehouseId,
            UUID materialReferenceId,
            String article,
            String name,
            String color,
            String size,
            String unitOfMeasure,
            BigDecimal availableQuantity) {

        public WarehouseStockSummaryView {
            Objects.requireNonNull(warehouseId, "warehouseId");
            Objects.requireNonNull(materialReferenceId, "materialReferenceId");
            Objects.requireNonNull(article, "article");
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(color, "color");
            Objects.requireNonNull(size, "size");
            Objects.requireNonNull(unitOfMeasure, "unitOfMeasure");
            Objects.requireNonNull(availableQuantity, "availableQuantity");
        }
    }

    /** One active storage cell with positive AVAILABLE quantity. */
    record WarehouseStockCellView(
            UUID storageCellId, String storageCellCode, BigDecimal availableQuantity) {

        public WarehouseStockCellView {
            Objects.requireNonNull(storageCellId, "storageCellId");
            Objects.requireNonNull(storageCellCode, "storageCellCode");
            Objects.requireNonNull(availableQuantity, "availableQuantity");
        }
    }

    /** Expand details for one material on one warehouse. */
    record WarehouseMaterialStockDetailsView(
            UUID warehouseId,
            UUID materialReferenceId,
            BigDecimal totalAvailable,
            List<WarehouseStockCellView> cells) {

        public WarehouseMaterialStockDetailsView {
            Objects.requireNonNull(warehouseId, "warehouseId");
            Objects.requireNonNull(materialReferenceId, "materialReferenceId");
            Objects.requireNonNull(totalAvailable, "totalAvailable");
            Objects.requireNonNull(cells, "cells");
            cells = List.copyOf(cells);
        }
    }

    /** Paginated AVAILABLE stock summaries. */
    record WarehouseStockPage(
            List<WarehouseStockSummaryView> content,
            int pageIndex,
            int pageSize,
            long totalElements) {

        public WarehouseStockPage {
            Objects.requireNonNull(content, "content");
            content = List.copyOf(content);
            if (pageIndex < 0) {
                throw new IllegalArgumentException("pageIndex must be >= 0: " + pageIndex);
            }
            if (pageSize < 1) {
                throw new IllegalArgumentException("pageSize must be >= 1: " + pageSize);
            }
            if (totalElements < 0) {
                throw new IllegalArgumentException("totalElements must be >= 0: " + totalElements);
            }
        }

        public static WarehouseStockPage of(
                List<WarehouseStockSummaryView> content,
                int pageIndex,
                int pageSize,
                long totalElements) {
            return new WarehouseStockPage(content, pageIndex, pageSize, totalElements);
        }
    }

    /**
     * Cell-centric AVAILABLE stock line for modern Остатки (one material in one cell on one
     * warehouse). Not a persisted inventory entity.
     */
    record WarehouseStockCellLineView(
            UUID warehouseId,
            String warehouseCode,
            String warehouseName,
            UUID storageCellId,
            String storageCellCode,
            UUID materialReferenceId,
            String article,
            String name,
            String color,
            String size,
            String unitOfMeasure,
            BigDecimal availableQuantity) {

        public WarehouseStockCellLineView {
            Objects.requireNonNull(warehouseId, "warehouseId");
            Objects.requireNonNull(warehouseCode, "warehouseCode");
            Objects.requireNonNull(warehouseName, "warehouseName");
            Objects.requireNonNull(storageCellId, "storageCellId");
            Objects.requireNonNull(storageCellCode, "storageCellCode");
            Objects.requireNonNull(materialReferenceId, "materialReferenceId");
            Objects.requireNonNull(article, "article");
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(color, "color");
            Objects.requireNonNull(size, "size");
            Objects.requireNonNull(unitOfMeasure, "unitOfMeasure");
            Objects.requireNonNull(availableQuantity, "availableQuantity");
        }
    }

    /** Paginated cell-centric AVAILABLE stock lines. */
    record WarehouseStockCellPage(
            List<WarehouseStockCellLineView> content,
            int pageIndex,
            int pageSize,
            long totalElements) {

        public WarehouseStockCellPage {
            Objects.requireNonNull(content, "content");
            content = List.copyOf(content);
            if (pageIndex < 0) {
                throw new IllegalArgumentException("pageIndex must be >= 0: " + pageIndex);
            }
            if (pageSize < 1) {
                throw new IllegalArgumentException("pageSize must be >= 1: " + pageSize);
            }
            if (totalElements < 0) {
                throw new IllegalArgumentException("totalElements must be >= 0: " + totalElements);
            }
        }

        public static WarehouseStockCellPage of(
                List<WarehouseStockCellLineView> content,
                int pageIndex,
                int pageSize,
                long totalElements) {
            return new WarehouseStockCellPage(content, pageIndex, pageSize, totalElements);
        }
    }

    /** Active storage cell option for Stocks cell filter (identity by storageCellId). */
    record WarehouseStockCellFilterOptionView(
            UUID warehouseId,
            String warehouseCode,
            String warehouseName,
            UUID storageCellId,
            String storageCellCode) {

        public WarehouseStockCellFilterOptionView {
            Objects.requireNonNull(warehouseId, "warehouseId");
            Objects.requireNonNull(warehouseCode, "warehouseCode");
            Objects.requireNonNull(warehouseName, "warehouseName");
            Objects.requireNonNull(storageCellId, "storageCellId");
            Objects.requireNonNull(storageCellCode, "storageCellCode");
        }
    }

    /** Default page size for Warehouse History. */
    int HISTORY_DEFAULT_PAGE_SIZE = STOCK_SUMMARY_DEFAULT_PAGE_SIZE;

    /** Max page size for Warehouse History. */
    int HISTORY_MAX_PAGE_SIZE = STOCK_SUMMARY_MAX_PAGE_SIZE;

    /**
     * Server-side history filter. {@code fromInclusive} / {@code toExclusive} use Instant half-open
     * range ({@code occurredAt >= from && occurredAt < to}). {@code operationType} null = all
     * physical types. {@code materialSearch} matches material article/name, transfer document
     * number, origin document number, persisted origin order numbers, and related production order
     * numbers resolved via Demand/Material Requirement relationships (trim, case-insensitive).
     */
    record WarehouseHistoryFilter(
            Instant fromInclusive,
            Instant toExclusive,
            String materialSearch,
            String operationType) {

        public WarehouseHistoryFilter {
            Objects.requireNonNull(fromInclusive, "fromInclusive");
            Objects.requireNonNull(toExclusive, "toExclusive");
            if (!fromInclusive.isBefore(toExclusive)) {
                throw new IllegalArgumentException(
                        "fromInclusive must be before toExclusive: "
                                + fromInclusive
                                + " / "
                                + toExclusive);
            }
        }
    }

    /** One logical Warehouse History row (completed physical operation). */
    record WarehouseHistoryEntryView(
            UUID entryId,
            Instant occurredAt,
            String operationType,
            String operationDisplayName,
            UUID materialReferenceId,
            String materialArticle,
            String materialName,
            String materialColor,
            String materialSize,
            String unitOfMeasure,
            BigDecimal quantity,
            UUID sourceWarehouseId,
            String sourceWarehouseName,
            UUID sourceCellId,
            String sourceCellCode,
            UUID destinationWarehouseId,
            String destinationWarehouseName,
            UUID destinationCellId,
            String destinationCellCode,
            UUID documentId,
            String documentNumber,
            java.util.List<String> originOrderNumbers,
            UUID actorUserId,
            String actorDisplayName,
            String comment) {

        public WarehouseHistoryEntryView {
            Objects.requireNonNull(entryId, "entryId");
            Objects.requireNonNull(occurredAt, "occurredAt");
            Objects.requireNonNull(operationType, "operationType");
            Objects.requireNonNull(operationDisplayName, "operationDisplayName");
            Objects.requireNonNull(materialReferenceId, "materialReferenceId");
            Objects.requireNonNull(materialArticle, "materialArticle");
            Objects.requireNonNull(materialName, "materialName");
            Objects.requireNonNull(unitOfMeasure, "unitOfMeasure");
            materialColor = materialColor == null ? "" : materialColor;
            materialSize = materialSize == null ? "" : materialSize;
            originOrderNumbers =
                    originOrderNumbers == null
                            ? java.util.List.of()
                            : java.util.List.copyOf(originOrderNumbers);
            comment = comment == null || comment.isBlank() ? null : comment.trim();
        }
    }

    /** Paginated Warehouse History. */
    record WarehouseHistoryPage(
            List<WarehouseHistoryEntryView> content,
            int pageIndex,
            int pageSize,
            long totalElements) {

        public WarehouseHistoryPage {
            Objects.requireNonNull(content, "content");
            content = List.copyOf(content);
            if (pageIndex < 0) {
                throw new IllegalArgumentException("pageIndex must be >= 0: " + pageIndex);
            }
            if (pageSize < 1) {
                throw new IllegalArgumentException("pageSize must be >= 1: " + pageSize);
            }
            if (totalElements < 0) {
                throw new IllegalArgumentException("totalElements must be >= 0: " + totalElements);
            }
        }

        public static WarehouseHistoryPage of(
                List<WarehouseHistoryEntryView> content,
                int pageIndex,
                int pageSize,
                long totalElements) {
            return new WarehouseHistoryPage(content, pageIndex, pageSize, totalElements);
        }
    }

    enum AvailabilityStatus {
        AVAILABLE,
        INSUFFICIENT
    }

    record AvailabilityResult(
            AvailabilityStatus status,
            String materialCode,
            BigDecimal requestedQuantity,
            BigDecimal availableQuantity) {

        public AvailabilityResult {
            Objects.requireNonNull(status, "status");
            Objects.requireNonNull(materialCode, "materialCode");
            Objects.requireNonNull(requestedQuantity, "requestedQuantity");
            Objects.requireNonNull(availableQuantity, "availableQuantity");
        }

        public boolean isAvailable() {
            return status == AvailabilityStatus.AVAILABLE;
        }
    }

    enum ReservationTargetTypeView {
        ORDER,
        PRODUCTION_DEMAND
    }

    record CreateReservationLinkCommand(
            UUID materialReferenceId,
            ReservationTargetTypeView targetType,
            String targetReference,
            BigDecimal quantity) {

        public CreateReservationLinkCommand {
            Objects.requireNonNull(materialReferenceId, "materialReferenceId");
            Objects.requireNonNull(targetType, "targetType");
            Objects.requireNonNull(targetReference, "targetReference");
            Objects.requireNonNull(quantity, "quantity");
        }
    }

    record ReservationLinkView(
            UUID linkId,
            UUID materialReferenceId,
            String materialCode,
            ReservationTargetTypeView targetType,
            String targetReference,
            BigDecimal quantity,
            Instant createdAt) {

        public ReservationLinkView {
            Objects.requireNonNull(linkId, "linkId");
            Objects.requireNonNull(materialReferenceId, "materialReferenceId");
            Objects.requireNonNull(materialCode, "materialCode");
            Objects.requireNonNull(targetType, "targetType");
            Objects.requireNonNull(targetReference, "targetReference");
            Objects.requireNonNull(quantity, "quantity");
            Objects.requireNonNull(createdAt, "createdAt");
        }
    }

    /**
     * Warehouse Operation kinds exposed through Public API.
     *
     * <p>{@link #TRANSFER_SEND}, {@link #TRANSFER_RECEIVE}, and {@link #TRANSFER_RETURN} are
     * result/history representations only. They must not be executed via unrestricted {@link
     * WarehouseCommandApi#executeWarehouseOperation}. Inter-warehouse stock mutation is owned by
     * Transfer Document lifecycle ({@code sendTransferDocument} / {@code receiveTransferDocument} /
     * {@code returnTransferMaterials}) or by draft APIs ({@code sendTransfer} / {@code
     * receiveTransfer}) for Production-created drafts.
     */
    enum OperationKind {
        RECEIPT,
        MOVE,
        TRANSFER_SEND,
        TRANSFER_RECEIVE,
        TRANSFER_RETURN,
        CONSUMPTION,
        ADJUSTMENT
    }

    /**
     * Command to execute a Warehouse Operation.
     *
     * <p>Field usage by kind:
     *
     * <ul>
     *   <li>RECEIPT — materialCode = article; materialName/color/size/unitOfMeasure required;
     *       warehouseId, storageCellId, quantity (positive)
     *   <li>MOVE / CONSUMPTION / ADJUSTMENT — materialReferenceId required; warehouseId,
     *       storageCellId, quantity
     *   <li>TRANSFER_SEND / TRANSFER_RECEIVE / TRANSFER_RETURN — rejected by {@link
     *       WarehouseCommandApi#executeWarehouseOperation}; factories remain for contract/tests only
     * </ul>
     */
    record ExecuteOperationCommand(
            OperationKind kind,
            String materialCode,
            BigDecimal quantity,
            UUID warehouseId,
            UUID storageCellId,
            UUID destinationWarehouseId,
            UUID destinationStorageCellId,
            String materialName,
            String color,
            String size,
            String unitOfMeasure,
            UUID materialReferenceId,
            String comment,
            List<ReceiptBarGroup> confirmedBarGroups) {

        public ExecuteOperationCommand {
            Objects.requireNonNull(kind, "kind");
            Objects.requireNonNull(quantity, "quantity");
            Objects.requireNonNull(warehouseId, "warehouseId");
            Objects.requireNonNull(storageCellId, "storageCellId");
            comment = comment == null || comment.isBlank() ? null : comment.trim();
            confirmedBarGroups =
                    confirmedBarGroups == null ? List.of() : List.copyOf(confirmedBarGroups);
        }

        /** Existing command shape without dimensional receipt composition. */
        public ExecuteOperationCommand(
                OperationKind kind,
                String materialCode,
                BigDecimal quantity,
                UUID warehouseId,
                UUID storageCellId,
                UUID destinationWarehouseId,
                UUID destinationStorageCellId,
                String materialName,
                String color,
                String size,
                String unitOfMeasure,
                UUID materialReferenceId,
                String comment) {
            this(
                    kind,
                    materialCode,
                    quantity,
                    warehouseId,
                    storageCellId,
                    destinationWarehouseId,
                    destinationStorageCellId,
                    materialName,
                    color,
                    size,
                    unitOfMeasure,
                    materialReferenceId,
                    comment,
                    List.of());
        }

        public static ExecuteOperationCommand receipt(
                String article,
                String name,
                String color,
                String size,
                String unitOfMeasure,
                BigDecimal quantity,
                UUID warehouseId,
                UUID storageCellId) {
            return receipt(
                    article,
                    name,
                    color,
                    size,
                    unitOfMeasure,
                    quantity,
                    warehouseId,
                    storageCellId,
                    List.of());
        }

        public static ExecuteOperationCommand receipt(
                String article,
                String name,
                String color,
                String size,
                String unitOfMeasure,
                BigDecimal quantity,
                UUID warehouseId,
                UUID storageCellId,
                List<ReceiptBarGroup> confirmedBarGroups) {
            return new ExecuteOperationCommand(
                    OperationKind.RECEIPT,
                    article,
                    quantity,
                    warehouseId,
                    storageCellId,
                    null,
                    null,
                    name,
                    color,
                    size,
                    unitOfMeasure,
                    null,
                    null,
                    confirmedBarGroups);
        }

        public static ExecuteOperationCommand move(
                UUID materialReferenceId,
                BigDecimal quantity,
                UUID sourceWarehouseId,
                UUID sourceCellId,
                UUID destinationWarehouseId,
                UUID destinationCellId) {
            return move(
                    materialReferenceId,
                    quantity,
                    sourceWarehouseId,
                    sourceCellId,
                    destinationWarehouseId,
                    destinationCellId,
                    List.of());
        }

        public static ExecuteOperationCommand move(
                UUID materialReferenceId,
                BigDecimal quantity,
                UUID sourceWarehouseId,
                UUID sourceCellId,
                UUID destinationWarehouseId,
                UUID destinationCellId,
                List<ReceiptBarGroup> confirmedBarGroups) {
            return new ExecuteOperationCommand(
                    OperationKind.MOVE,
                    null,
                    quantity,
                    sourceWarehouseId,
                    sourceCellId,
                    destinationWarehouseId,
                    destinationCellId,
                    null,
                    null,
                    null,
                    null,
                    materialReferenceId,
                    null,
                    confirmedBarGroups);
        }

        public static ExecuteOperationCommand transferSend(
                UUID materialReferenceId,
                BigDecimal quantity,
                UUID sourceWarehouseId,
                UUID sourceCellId,
                UUID destinationWarehouseId) {
            return new ExecuteOperationCommand(
                    OperationKind.TRANSFER_SEND,
                    null,
                    quantity,
                    sourceWarehouseId,
                    sourceCellId,
                    destinationWarehouseId,
                    null,
                    null,
                    null,
                    null,
                    null,
                    materialReferenceId,
                    null);
        }

        public static ExecuteOperationCommand transferReceive(
                UUID materialReferenceId,
                BigDecimal quantity,
                UUID sourceWarehouseId,
                UUID sourceCellId,
                UUID destinationWarehouseId,
                UUID destinationCellId) {
            return new ExecuteOperationCommand(
                    OperationKind.TRANSFER_RECEIVE,
                    null,
                    quantity,
                    sourceWarehouseId,
                    sourceCellId,
                    destinationWarehouseId,
                    destinationCellId,
                    null,
                    null,
                    null,
                    null,
                    materialReferenceId,
                    null);
        }

        public static ExecuteOperationCommand consumption(
                UUID materialReferenceId,
                BigDecimal quantity,
                UUID warehouseId,
                UUID storageCellId) {
            return new ExecuteOperationCommand(
                    OperationKind.CONSUMPTION,
                    null,
                    quantity,
                    warehouseId,
                    storageCellId,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    materialReferenceId,
                    null);
        }

        public static ExecuteOperationCommand adjustment(
                UUID materialReferenceId,
                BigDecimal quantityDelta,
                UUID warehouseId,
                UUID storageCellId,
                String comment) {
            return new ExecuteOperationCommand(
                    OperationKind.ADJUSTMENT,
                    null,
                    quantityDelta,
                    warehouseId,
                    storageCellId,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    materialReferenceId,
                    comment);
        }
    }

    record OperationResult(
            UUID operationId,
            OperationKind kind,
            String status,
            UUID materialReferenceId,
            String materialCode,
            UUID warehouseId,
            UUID storageCellId,
            BigDecimal quantity) {

        public OperationResult {
            Objects.requireNonNull(operationId, "operationId");
            Objects.requireNonNull(kind, "kind");
            Objects.requireNonNull(status, "status");
            Objects.requireNonNull(materialReferenceId, "materialReferenceId");
            Objects.requireNonNull(materialCode, "materialCode");
            Objects.requireNonNull(warehouseId, "warehouseId");
            Objects.requireNonNull(storageCellId, "storageCellId");
            Objects.requireNonNull(quantity, "quantity");
        }
    }

    /**
     * One material demand line for automatic source routing. {@code demandKey} correlates batch
     * input to result; duplicate material ids are not merged.
     */
    record MaterialDemand(String demandKey, UUID materialReferenceId, BigDecimal quantity) {

        public MaterialDemand {
            Objects.requireNonNull(demandKey, "demandKey");
            if (demandKey.isBlank()) {
                throw new IllegalArgumentException("demandKey must not be blank");
            }
            Objects.requireNonNull(materialReferenceId, "materialReferenceId");
            Objects.requireNonNull(quantity, "quantity");
        }
    }

    /** Outcome of automatic source warehouse selection. */
    enum MaterialSourceRoutingOutcome {
        SOURCE_SELECTED,
        NO_AVAILABLE_SOURCE
    }

    /**
     * Suggested pick from one source cell. Suggestion only — not a reservation or stock mutation.
     * Future UI may replace allocations before send.
     */
    record SourceCellSuggestion(
            UUID storageCellId,
            String storageCellCode,
            BigDecimal availableQuantity,
            BigDecimal suggestedQuantity) {

        public SourceCellSuggestion {
            Objects.requireNonNull(storageCellId, "storageCellId");
            Objects.requireNonNull(storageCellCode, "storageCellCode");
            Objects.requireNonNull(availableQuantity, "availableQuantity");
            Objects.requireNonNull(suggestedQuantity, "suggestedQuantity");
        }
    }

    /**
     * Automatic source routing result for one demand line. Destination cell is intentionally
     * absent (deferred to receive).
     */
    record MaterialSourceRoutingResult(
            String demandKey,
            UUID materialReferenceId,
            BigDecimal quantity,
            MaterialSourceRoutingOutcome outcome,
            UUID sourceWarehouseId,
            String sourceWarehouseCode,
            BigDecimal availableAtSelectedSource,
            BigDecimal routedQuantity,
            BigDecimal uncoveredQuantity,
            List<SourceCellSuggestion> sourceCellSuggestions) {

        public MaterialSourceRoutingResult {
            Objects.requireNonNull(demandKey, "demandKey");
            Objects.requireNonNull(materialReferenceId, "materialReferenceId");
            Objects.requireNonNull(quantity, "quantity");
            Objects.requireNonNull(outcome, "outcome");
            Objects.requireNonNull(availableAtSelectedSource, "availableAtSelectedSource");
            Objects.requireNonNull(routedQuantity, "routedQuantity");
            Objects.requireNonNull(uncoveredQuantity, "uncoveredQuantity");
            Objects.requireNonNull(sourceCellSuggestions, "sourceCellSuggestions");
            sourceCellSuggestions = List.copyOf(sourceCellSuggestions);
            if (outcome == MaterialSourceRoutingOutcome.SOURCE_SELECTED) {
                Objects.requireNonNull(sourceWarehouseId, "sourceWarehouseId");
                Objects.requireNonNull(sourceWarehouseCode, "sourceWarehouseCode");
            }
        }
    }

    /**
     * Approved printable Warehouse document kinds. Receiving does not have a printable form.
     */
    enum TransferPrintDocumentKind {
        TRANSFER_PICKING,
        MATERIAL_RETURN
    }

    /**
     * Read-only print projection allocation semantics. {@code PLANNED} = current task UI selections
     * not yet executed; {@code CONFIRMED} = persisted send/return allocations.
     */
    enum TransferPrintAllocationKind {
        PLANNED,
        CONFIRMED
    }

    /**
     * Optional planned cell row for print only (not persisted). Null {@code storageCellId} means
     * unassigned (print shows «—»). Used for active preparation source cells and active return
     * destination cells.
     */
    record TransferDocumentPrintPlannedCellAllocation(
            UUID lineId, UUID storageCellId, BigDecimal quantity) {

        public TransferDocumentPrintPlannedCellAllocation {
            Objects.requireNonNull(lineId, "lineId");
            Objects.requireNonNull(quantity, "quantity");
        }
    }

    /**
     * @deprecated Use {@link TransferDocumentPrintPlannedCellAllocation}.
     */
    @Deprecated
    record TransferDocumentPrintPlannedSourceAllocation(
            UUID lineId, UUID sourceStorageCellId, BigDecimal quantity) {

        public TransferDocumentPrintPlannedSourceAllocation {
            Objects.requireNonNull(lineId, "lineId");
            Objects.requireNonNull(quantity, "quantity");
        }

        public TransferDocumentPrintPlannedCellAllocation toCellAllocation() {
            return new TransferDocumentPrintPlannedCellAllocation(
                    lineId, sourceStorageCellId, quantity);
        }
    }

    /**
     * One printable row matching Warehouse Stock columns (Ячейка, Артикул, Наименование, Цвет,
     * Размер, Количество, Ед.). May expand one material line across multiple cells.
     */
    record TransferDocumentPrintLineView(
            int rowNumber,
            UUID lineId,
            UUID materialReferenceId,
            String article,
            String materialName,
            String color,
            String size,
            String unitOfMeasure,
            BigDecimal quantity,
            UUID storageCellId,
            String storageCellCode,
            TransferPrintAllocationKind allocationKind) {

        public static final List<String> COLUMN_HEADERS =
                List.of(
                        "Ячейка",
                        "Артикул",
                        "Наименование",
                        "Цвет",
                        "Размер",
                        "Количество",
                        "Ед.");

        public TransferDocumentPrintLineView {
            Objects.requireNonNull(lineId, "lineId");
            Objects.requireNonNull(materialReferenceId, "materialReferenceId");
            Objects.requireNonNull(quantity, "quantity");
            Objects.requireNonNull(allocationKind, "allocationKind");
            article = article == null ? "" : article;
            materialName = materialName == null ? "" : materialName;
            color = color == null ? "" : color;
            size = size == null ? "" : size;
            unitOfMeasure = unitOfMeasure == null ? "" : unitOfMeasure;
            storageCellCode =
                    storageCellCode == null || storageCellCode.isBlank()
                            ? "—"
                            : storageCellCode.trim();
        }
    }

    /**
     * Read-only Transfer Document print projection. Never mutates stock, tasks or documents.
     *
     * <p>{@code plannedAllocations} is true when lines come from the active task UI. Confirmed
     * historical prints use persisted send or return allocations.
     */
    record TransferDocumentPrintView(
            UUID documentId,
            String documentNumber,
            Instant documentCreatedAt,
            String documentStatus,
            String documentTitle,
            TransferPrintDocumentKind documentKind,
            String printHeading,
            List<String> orderNumbers,
            UUID sourceWarehouseId,
            String sourceWarehouseCode,
            String sourceWarehouseName,
            UUID destinationWarehouseId,
            String destinationWarehouseCode,
            String destinationWarehouseName,
            TransferPrintAllocationKind allocationKind,
            boolean plannedAllocations,
            String advisoryNote,
            List<TransferDocumentPrintLineView> lines,
            Instant operationOccurredAt) {

        /**
         * Active/planned print model without a completed operation timestamp.
         */
        public TransferDocumentPrintView(
                UUID documentId,
                String documentNumber,
                Instant documentCreatedAt,
                String documentStatus,
                String documentTitle,
                TransferPrintDocumentKind documentKind,
                String printHeading,
                List<String> orderNumbers,
                UUID sourceWarehouseId,
                String sourceWarehouseCode,
                String sourceWarehouseName,
                UUID destinationWarehouseId,
                String destinationWarehouseCode,
                String destinationWarehouseName,
                TransferPrintAllocationKind allocationKind,
                boolean plannedAllocations,
                String advisoryNote,
                List<TransferDocumentPrintLineView> lines) {
            this(
                    documentId,
                    documentNumber,
                    documentCreatedAt,
                    documentStatus,
                    documentTitle,
                    documentKind,
                    printHeading,
                    orderNumbers,
                    sourceWarehouseId,
                    sourceWarehouseCode,
                    sourceWarehouseName,
                    destinationWarehouseId,
                    destinationWarehouseCode,
                    destinationWarehouseName,
                    allocationKind,
                    plannedAllocations,
                    advisoryNote,
                    lines,
                    null);
        }

        public TransferDocumentPrintView {
            Objects.requireNonNull(documentId, "documentId");
            Objects.requireNonNull(documentNumber, "documentNumber");
            Objects.requireNonNull(documentCreatedAt, "documentCreatedAt");
            Objects.requireNonNull(documentStatus, "documentStatus");
            Objects.requireNonNull(documentTitle, "documentTitle");
            Objects.requireNonNull(documentKind, "documentKind");
            Objects.requireNonNull(printHeading, "printHeading");
            Objects.requireNonNull(sourceWarehouseId, "sourceWarehouseId");
            Objects.requireNonNull(sourceWarehouseCode, "sourceWarehouseCode");
            Objects.requireNonNull(sourceWarehouseName, "sourceWarehouseName");
            Objects.requireNonNull(destinationWarehouseId, "destinationWarehouseId");
            Objects.requireNonNull(destinationWarehouseCode, "destinationWarehouseCode");
            Objects.requireNonNull(destinationWarehouseName, "destinationWarehouseName");
            Objects.requireNonNull(allocationKind, "allocationKind");
            orderNumbers = orderNumbers == null ? List.of() : List.copyOf(orderNumbers);
            advisoryNote =
                    advisoryNote == null || advisoryNote.isBlank() ? null : advisoryNote.trim();
            lines = lines == null ? List.of() : List.copyOf(lines);
        }

        /**
         * Attaches a historical SEND/RETURN operation timestamp for reprints. Null clears the
         * field (active task prints must not invent a completed operation time).
         */
        public TransferDocumentPrintView withOperationOccurredAt(Instant operationOccurredAt) {
            return new TransferDocumentPrintView(
                    documentId,
                    documentNumber,
                    documentCreatedAt,
                    documentStatus,
                    documentTitle,
                    documentKind,
                    printHeading,
                    orderNumbers,
                    sourceWarehouseId,
                    sourceWarehouseCode,
                    sourceWarehouseName,
                    destinationWarehouseId,
                    destinationWarehouseCode,
                    destinationWarehouseName,
                    allocationKind,
                    plannedAllocations,
                    advisoryNote,
                    lines,
                    operationOccurredAt);
        }
    }
}
