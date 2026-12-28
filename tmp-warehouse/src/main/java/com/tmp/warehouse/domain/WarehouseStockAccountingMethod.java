package com.tmp.warehouse.domain;

import java.util.Locale;
import java.util.Objects;

/**
 * Warehouse stock accounting mode for Stage 8 dimensional materials (Specification §16A.1).
 *
 * <p>Assignment is manual; absence of a persisted setting means legacy quantitative rules apply.
 * This enum does not encode unit of measure — materials in meters are not implicitly {@code
 * BAR_LENGTH}.
 */
public enum WarehouseStockAccountingMethod {
    BAR_LENGTH,
    METER_ONLY,
    PIECE;

    public String code() {
        return name();
    }

    public static WarehouseStockAccountingMethod fromCode(String code) {
        Objects.requireNonNull(code, "code");
        String normalized = code.trim().toUpperCase(Locale.ROOT);
        if (normalized.isEmpty()) {
            throw new IllegalArgumentException("accountingMethod must not be blank");
        }
        try {
            return valueOf(normalized);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Unsupported accountingMethod: " + code.trim(), ex);
        }
    }
}