package com.tmp.warehouse.persistence;

import com.tmp.warehouse.domain.MaterialReference;
import com.tmp.warehouse.domain.OperationOrigin;
import com.tmp.warehouse.domain.OperationOriginOrderNumbersCodec;
import com.tmp.warehouse.domain.StockPosition;
import com.tmp.warehouse.domain.StockPositionId;
import com.tmp.warehouse.domain.StockQuantity;
import com.tmp.warehouse.domain.StockState;
import com.tmp.warehouse.domain.StorageCell;
import com.tmp.warehouse.domain.StorageCellId;
import com.tmp.warehouse.domain.Warehouse;
import com.tmp.warehouse.domain.WarehouseId;
import com.tmp.warehouse.domain.WarehouseMovement;
import com.tmp.warehouse.domain.WarehouseMovementId;
import com.tmp.warehouse.domain.WarehouseOperation;
import com.tmp.warehouse.domain.WarehouseOperationId;
import com.tmp.warehouse.domain.WarehouseOperationStatus;
import com.tmp.warehouse.domain.WarehouseOperationType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Persistence-facing records for Warehouse schema rows (STAGE6-003). Domain types remain free of
 * JDBC/timestamps; adapters map between these records and domain where applicable.
 */
public final class WarehousePersistenceModels {

    private WarehousePersistenceModels() {}

    /**
     * Thrown when a Warehouse persistence optimistic-lock update affects zero rows.
     */
    public static final class OptimisticLockException extends RuntimeException {

        public OptimisticLockException(String message) {
            super(message);
        }
    }

    public record WarehouseRow(
            WarehouseId id,
            String code,
            String name,
            boolean active,
            boolean productionWarehouse,
            long version,
            Instant createdAt,
            Instant updatedAt) {

        public WarehouseRow {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(code, "code");
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(createdAt, "createdAt");
            Objects.requireNonNull(updatedAt, "updatedAt");
        }

        public static WarehouseRow fromDomain(Warehouse warehouse, long version, Instant createdAt, Instant updatedAt) {
            Objects.requireNonNull(warehouse, "warehouse");
            return new WarehouseRow(
                    warehouse.id(),
                    warehouse.code(),
                    warehouse.name(),
                    warehouse.active(),
                    warehouse.productionWarehouse(),
                    version,
                    createdAt,
                    updatedAt);
        }

        public Warehouse toDomain() {
            return Warehouse.of(id, code, name, active, productionWarehouse);
        }
    }

    public record StorageCellRow(
            StorageCellId id,
            WarehouseId warehouseId,
            String code,
            boolean active,
            long version,
            Instant createdAt,
            Instant updatedAt) {

        public StorageCellRow {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(warehouseId, "warehouseId");
            Objects.requireNonNull(code, "code");
            Objects.requireNonNull(createdAt, "createdAt");
            Objects.requireNonNull(updatedAt, "updatedAt");
        }

        public static StorageCellRow fromDomain(
                StorageCell cell, long version, Instant createdAt, Instant updatedAt) {
            Objects.requireNonNull(cell, "cell");
            return new StorageCellRow(
                    cell.id(),
                    cell.warehouseId(),
                    cell.code(),
                    cell.active(),
                    version,
                    createdAt,
                    updatedAt);
        }

        public StorageCell toDomain() {
            return StorageCell.of(id, warehouseId, code, active);
        }
    }

    public record StockPositionRow(
            UUID id,
            WarehouseId warehouseId,
            StorageCellId storageCellId,
            MaterialReference materialReference,
            StockQuantity quantity,
            StockState stockState,
            long version,
            Instant createdAt,
            Instant updatedAt) {

        public StockPositionRow {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(warehouseId, "warehouseId");
            Objects.requireNonNull(storageCellId, "storageCellId");
            Objects.requireNonNull(materialReference, "materialReference");
            Objects.requireNonNull(quantity, "quantity");
            Objects.requireNonNull(stockState, "stockState");
            Objects.requireNonNull(createdAt, "createdAt");
            Objects.requireNonNull(updatedAt, "updatedAt");
        }

        public static StockPositionRow fromDomain(
                StockPosition position, Instant createdAt, Instant updatedAt) {
            Objects.requireNonNull(position, "position");
            return new StockPositionRow(
                    position.id().value(),
                    position.warehouseId(),
                    position.storageCellId(),
                    position.material(),
                    position.quantity(),
                    position.stockState(),
                    position.version(),
                    createdAt,
                    updatedAt);
        }

        public StockPosition toDomain() {
            return StockPosition.rehydrate(
                    StockPositionId.of(id),
                    warehouseId,
                    storageCellId,
                    materialReference,
                    stockState,
                    quantity,
                    version);
        }
    }

    public record WarehouseMovementRow(
            UUID id,
            UUID stockPositionId,
            WarehouseOperationType operationType,
            BigDecimal quantityDelta,
            Instant createdAt,
            UUID operationId) {

        public WarehouseMovementRow {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(stockPositionId, "stockPositionId");
            Objects.requireNonNull(operationType, "operationType");
            Objects.requireNonNull(quantityDelta, "quantityDelta");
            Objects.requireNonNull(createdAt, "createdAt");
        }

        public static WarehouseMovementRow fromDomain(WarehouseMovement movement) {
            Objects.requireNonNull(movement, "movement");
            UUID linkedOperationId =
                    movement.warehouseOperationId().map(WarehouseOperationId::value).orElse(null);
            return new WarehouseMovementRow(
                    movement.id().value(),
                    movement.stockPositionId().value(),
                    movement.operationType(),
                    movement.quantityDelta(),
                    movement.createdAt(),
                    linkedOperationId);
        }

        public WarehouseMovement toDomain() {
            return WarehouseMovement.record(
                    WarehouseMovementId.of(id),
                    StockPositionId.of(stockPositionId),
                    operationType,
                    quantityDelta,
                    createdAt,
                    operationId == null ? null : WarehouseOperationId.of(operationId));
        }
    }

    public record WarehouseOperationRow(
            WarehouseOperationId id,
            WarehouseOperationType operationType,
            WarehouseOperationStatus status,
            WarehouseId warehouseId,
            StorageCellId storageCellId,
            MaterialReference materialReference,
            StockQuantity quantity,
            StockState stockState,
            long version,
            Instant createdAt,
            Instant updatedAt,
            UUID actorUserId,
            String actorLogin,
            String commentText,
            String originDocumentType,
            UUID originDocumentId,
            String originDocumentNumber,
            String originOrderNumbers) {

        public WarehouseOperationRow {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(operationType, "operationType");
            Objects.requireNonNull(status, "status");
            Objects.requireNonNull(warehouseId, "warehouseId");
            Objects.requireNonNull(storageCellId, "storageCellId");
            Objects.requireNonNull(materialReference, "materialReference");
            Objects.requireNonNull(quantity, "quantity");
            Objects.requireNonNull(stockState, "stockState");
            Objects.requireNonNull(createdAt, "createdAt");
            Objects.requireNonNull(updatedAt, "updatedAt");
        }

        public static WarehouseOperationRow fromDomain(
                WarehouseOperation operation, Instant createdAt, Instant updatedAt) {
            Objects.requireNonNull(operation, "operation");
            OperationOrigin origin = operation.origin().orElse(null);
            return new WarehouseOperationRow(
                    operation.id(),
                    operation.type(),
                    operation.status(),
                    operation.warehouseId(),
                    operation.storageCellId(),
                    operation.material(),
                    operation.quantity(),
                    operation.stockState(),
                    operation.version(),
                    createdAt,
                    updatedAt,
                    operation.actorUserId().orElse(null),
                    operation.actorLogin().orElse(null),
                    operation.commentText().orElse(null),
                    origin == null ? null : origin.documentType(),
                    origin == null ? null : origin.documentId(),
                    origin == null ? null : origin.documentNumber(),
                    origin == null
                            ? null
                            : OperationOriginOrderNumbersCodec.encode(origin.orderNumbers()));
        }

        public WarehouseOperation toDomain() {
            OperationOrigin origin = null;
            if (originDocumentType != null
                    && originDocumentId != null
                    && originDocumentNumber != null
                    && originOrderNumbers != null) {
                origin =
                        OperationOrigin.of(
                                originDocumentType,
                                originDocumentId,
                                originDocumentNumber,
                                OperationOriginOrderNumbersCodec.decode(originOrderNumbers));
            }
            return WarehouseOperation.rehydrate(
                    id,
                    operationType,
                    status,
                    materialReference,
                    warehouseId,
                    storageCellId,
                    stockState,
                    quantity,
                    version,
                    actorUserId,
                    actorLogin,
                    commentText,
                    origin);
        }
    }
}
