package com.tmp.production.domain;

import java.math.BigDecimal;
import java.util.Objects;

/** Sum of {@code actual_quantity} for one material across posted Production Releases of an order. */
public record PostedReleaseMaterialConsumptionAggregate(
        MaterialReferenceId materialReferenceId, BigDecimal consumedQuantity) {

    public PostedReleaseMaterialConsumptionAggregate {
        Objects.requireNonNull(materialReferenceId, "materialReferenceId");
        Objects.requireNonNull(consumedQuantity, "consumedQuantity");
    }
}