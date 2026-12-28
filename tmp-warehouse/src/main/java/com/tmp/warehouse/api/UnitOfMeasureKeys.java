package com.tmp.warehouse.api;

import com.tmp.warehouse.domain.UnitOfMeasure;

/**
 * Public Warehouse unit-of-measure identity comparison for cross-capability matching.
 *
 * <p>Delegates to the single Warehouse canonical rules {@link UnitOfMeasure#equalForKey(String,
 * String)} and {@link UnitOfMeasure#requireCode(String)}. Callers must not invent parallel normalize
 * helpers.
 */
public final class UnitOfMeasureKeys {

    private UnitOfMeasureKeys() {}

    /**
     * Comparison-time equality for material identity matching. Does not mutate persisted or display
     * values.
     */
    public static boolean equalForKey(String left, String right) {
        return UnitOfMeasure.equalForKey(left, right);
    }

    /**
     * Resolves user/API input to a canonical Warehouse unit code.
     *
     * @throws IllegalArgumentException when blank or unsupported
     */
    public static String requireCode(String raw) {
        return UnitOfMeasure.requireCode(raw);
    }
}
