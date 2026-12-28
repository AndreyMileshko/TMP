package com.tmp.warehouse.domain;

import com.tmp.warehouse.domain.StockPositionDimensionalComposition.BarGroup;
import java.util.List;
import java.util.Objects;

/** Immutable dimensional groups recorded for one completed warehouse operation. */
public record WarehouseOperationDimensionalFact(
        WarehouseOperationId operationId, List<BarGroup> groups) {

    public WarehouseOperationDimensionalFact {
        Objects.requireNonNull(operationId, "operationId");
        Objects.requireNonNull(groups, "groups");
        if (groups.isEmpty()) {
            throw new IllegalArgumentException(
                    "Warehouse operation dimensional fact requires at least one bar group");
        }
        StockPositionDimensionalComposition.confirmed(StockPositionId.generate(), groups);
        groups = List.copyOf(groups);
    }
}