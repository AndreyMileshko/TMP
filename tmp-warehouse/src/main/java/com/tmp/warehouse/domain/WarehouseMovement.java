package com.tmp.warehouse.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Immutable warehouse movement history record (Specification §9).
 *
 * <p>Append-only audit entry for a stock change: references the affected {@link StockPosition},
 * records operation type and quantity delta. Never updated or deleted after creation.
 */
public final class WarehouseMovement {

    private final WarehouseMovementId id;
    private final StockPositionId stockPositionId;
    private final WarehouseOperationType operationType;
    private final BigDecimal quantityDelta;
    private final Instant createdAt;
    private final WarehouseOperationId warehouseOperationId;

    private WarehouseMovement(
            WarehouseMovementId id,
            StockPositionId stockPositionId,
            WarehouseOperationType operationType,
            BigDecimal quantityDelta,
            Instant createdAt,
            WarehouseOperationId warehouseOperationId) {
        this.id = id;
        this.stockPositionId = stockPositionId;
        this.operationType = operationType;
        this.quantityDelta = quantityDelta;
        this.createdAt = createdAt;
        this.warehouseOperationId = warehouseOperationId;
    }

    /**
     * Records a new immutable movement. Intended for append-only persistence.
     */
    public static WarehouseMovement record(
            WarehouseMovementId id,
            StockPositionId stockPositionId,
            WarehouseOperationType operationType,
            BigDecimal quantityDelta,
            Instant createdAt) {
        return record(id, stockPositionId, operationType, quantityDelta, createdAt, null);
    }

    public static WarehouseMovement record(
            WarehouseMovementId id,
            StockPositionId stockPositionId,
            WarehouseOperationType operationType,
            BigDecimal quantityDelta,
            Instant createdAt,
            WarehouseOperationId warehouseOperationId) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(stockPositionId, "stockPositionId");
        Objects.requireNonNull(operationType, "operationType");
        Objects.requireNonNull(quantityDelta, "quantityDelta");
        Objects.requireNonNull(createdAt, "createdAt");
        return new WarehouseMovement(
                id, stockPositionId, operationType, quantityDelta, createdAt, warehouseOperationId);
    }

    public WarehouseMovementId id() {
        return id;
    }

    public StockPositionId stockPositionId() {
        return stockPositionId;
    }

    public WarehouseOperationType operationType() {
        return operationType;
    }

    public BigDecimal quantityDelta() {
        return quantityDelta;
    }

    public Instant createdAt() {
        return createdAt;
    }

    public Optional<WarehouseOperationId> warehouseOperationId() {
        return Optional.ofNullable(warehouseOperationId);
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof WarehouseMovement that)) {
            return false;
        }
        return id.equals(that.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public String toString() {
        return "WarehouseMovement{id="
                + id
                + ", stockPositionId="
                + stockPositionId
                + ", operationType="
                + operationType
                + ", quantityDelta="
                + quantityDelta
                + ", createdAt="
                + createdAt
                + ", warehouseOperationId="
                + warehouseOperationId
                + '}';
    }
}
