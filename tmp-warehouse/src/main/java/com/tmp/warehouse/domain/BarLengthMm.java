package com.tmp.warehouse.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * Positive standard or physical bar length in millimetres (Warehouse Spec §16A.2, Database Spec
 * D.5).
 *
 * <p>Not a nomenclature {@code size} field and not a stock-position length until explicitly
 * confirmed in later Stage 8 tasks.
 */
public final class BarLengthMm {

    private final BigDecimal value;

    private BarLengthMm(BigDecimal value) {
        this.value = value;
    }

    public static BarLengthMm of(BigDecimal lengthMm) {
        Objects.requireNonNull(lengthMm, "lengthMm");
        BigDecimal stripped = lengthMm.stripTrailingZeros();
        if (stripped.signum() <= 0) {
            throw new IllegalArgumentException("Bar length mm must be positive: " + lengthMm);
        }
        if (stripped.scale() > 6) {
            throw new IllegalArgumentException(
                    "Bar length mm exceeds NUMERIC(19,6) scale: " + lengthMm);
        }
        BigDecimal normalized = new BigDecimal(stripped.toPlainString());
        return new BarLengthMm(normalized);
    }

    public static BarLengthMm ofMillimeters(long millimeters) {
        return of(BigDecimal.valueOf(millimeters));
    }

    public BigDecimal value() {
        return value;
    }

    public BigDecimal toMeters() {
        return value.divide(BigDecimal.valueOf(1000), 6, RoundingMode.HALF_UP);
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof BarLengthMm that)) {
            return false;
        }
        return value.compareTo(that.value) == 0;
    }

    @Override
    public int hashCode() {
        return value.stripTrailingZeros().hashCode();
    }

    @Override
    public String toString() {
        return value.toPlainString() + " mm";
    }
}