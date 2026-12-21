package com.tmp.production.domain;

import java.util.Objects;
import java.util.UUID;

/**
 * Fail-closed signal when Production Release references a {@code material_reference_id} that is
 * absent from the Warehouse catalogue (Production Spec §15.4).
 */
public final class ConsumedMaterialReferenceUnresolvedException extends RuntimeException {

    private final UUID materialReferenceId;

    public ConsumedMaterialReferenceUnresolvedException(UUID materialReferenceId) {
        super(
                "Warehouse material reference not found for consumed material: "
                        + materialReferenceId);
        this.materialReferenceId = Objects.requireNonNull(materialReferenceId, "materialReferenceId");
    }

    public UUID materialReferenceId() {
        return materialReferenceId;
    }
}