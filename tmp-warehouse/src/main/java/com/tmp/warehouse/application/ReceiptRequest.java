package com.tmp.warehouse.application;

import com.tmp.warehouse.domain.StockQuantity;
import com.tmp.warehouse.domain.StorageCellId;
import com.tmp.warehouse.domain.WarehouseId;
import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

/**
 * Receipt request: material arrives into a warehouse storage cell (Specification §12).
 *
 * <p>Creates or reuses a warehouse-owned {@link com.tmp.warehouse.domain.MaterialReference} by
 * natural key ({@code article + color + size + unitOfMeasure}). Does not include supplier,
 * procurement or price data.
 *
 * <p>{@code confirmedBarGroups} is required for materials with assigned {@code BAR_LENGTH} and must
 * be empty for quantitative accounting. Quantity, when composition is present, must match derived
 * meterage.
 */
public record ReceiptRequest(
        String article,
        String name,
        String color,
        String size,
        String unitOfMeasure,
        StockQuantity quantity,
        WarehouseId warehouseId,
        StorageCellId storageCellId,
        List<ConfirmedBarGroup> confirmedBarGroups) {

    /**
     * Confirmed physical bars of one length for receipt. Application-level; not a persistence type.
     */
    public record ConfirmedBarGroup(BigDecimal lengthMm, int barCount) {

        public ConfirmedBarGroup {
            Objects.requireNonNull(lengthMm, "lengthMm");
        }
    }

    public ReceiptRequest {
        Objects.requireNonNull(article, "article");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(quantity, "quantity");
        Objects.requireNonNull(warehouseId, "warehouseId");
        Objects.requireNonNull(storageCellId, "storageCellId");
        confirmedBarGroups =
                confirmedBarGroups == null ? List.of() : List.copyOf(confirmedBarGroups);
        if (quantity.value().signum() <= 0) {
            throw new IllegalArgumentException(
                    "Receipt quantity must be positive: " + quantity.value());
        }
    }

    public ReceiptRequest(
            String article,
            String name,
            String color,
            String size,
            String unitOfMeasure,
            StockQuantity quantity,
            WarehouseId warehouseId,
            StorageCellId storageCellId) {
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

    public boolean hasConfirmedBarGroups() {
        return !confirmedBarGroups.isEmpty();
    }
}
