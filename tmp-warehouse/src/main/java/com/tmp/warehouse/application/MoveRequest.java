package com.tmp.warehouse.application;

import com.tmp.warehouse.domain.MaterialReference;
import com.tmp.warehouse.domain.StockQuantity;
import com.tmp.warehouse.domain.StorageCellId;
import com.tmp.warehouse.domain.WarehouseId;
import java.util.List;
import java.util.Objects;

/**
 * Internal move request: material relocates between storage cells (Specification §13.1).
 *
 * <p>Does not change material identity or total quantity. Cross-warehouse moves are rejected by
 * {@link WarehouseMoveService} (Transfer is out of scope).
 *
 * <p>{@code confirmedBarGroups} is required when the source position has confirmed {@code
 * BAR_LENGTH} composition and must be empty for quantitative accounting.
 */
public record MoveRequest(
        MaterialReference material,
        StockQuantity quantity,
        WarehouseId sourceWarehouseId,
        StorageCellId sourceCellId,
        WarehouseId destinationWarehouseId,
        StorageCellId destinationCellId,
        List<ReceiptRequest.ConfirmedBarGroup> confirmedBarGroups) {

    public MoveRequest {
        Objects.requireNonNull(material, "material");
        Objects.requireNonNull(quantity, "quantity");
        Objects.requireNonNull(sourceWarehouseId, "sourceWarehouseId");
        Objects.requireNonNull(sourceCellId, "sourceCellId");
        Objects.requireNonNull(destinationWarehouseId, "destinationWarehouseId");
        Objects.requireNonNull(destinationCellId, "destinationCellId");
        confirmedBarGroups =
                confirmedBarGroups == null ? List.of() : List.copyOf(confirmedBarGroups);
        if (quantity.value().signum() <= 0) {
            throw new IllegalArgumentException(
                    "Move quantity must be positive: " + quantity.value());
        }
    }

    public MoveRequest(
            MaterialReference material,
            StockQuantity quantity,
            WarehouseId sourceWarehouseId,
            StorageCellId sourceCellId,
            WarehouseId destinationWarehouseId,
            StorageCellId destinationCellId) {
        this(
                material,
                quantity,
                sourceWarehouseId,
                sourceCellId,
                destinationWarehouseId,
                destinationCellId,
                List.of());
    }

    public boolean hasConfirmedBarGroups() {
        return !confirmedBarGroups.isEmpty();
    }
}
