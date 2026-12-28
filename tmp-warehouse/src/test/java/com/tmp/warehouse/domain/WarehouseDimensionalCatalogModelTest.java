package com.tmp.warehouse.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class WarehouseDimensionalCatalogModelTest {

    @Test
    void accountingMethodsIncludeDistinctBarLengthMeterOnlyAndPiece() {
        assertEquals(3, WarehouseStockAccountingMethod.values().length);
        assertNotEquals(
                WarehouseStockAccountingMethod.BAR_LENGTH,
                WarehouseStockAccountingMethod.METER_ONLY);
        assertNotEquals(
                WarehouseStockAccountingMethod.BAR_LENGTH, WarehouseStockAccountingMethod.PIECE);
        assertEquals("BAR_LENGTH", WarehouseStockAccountingMethod.BAR_LENGTH.code());
        assertEquals(
                WarehouseStockAccountingMethod.METER_ONLY,
                WarehouseStockAccountingMethod.fromCode("meter_only"));
    }

    @Test
    void barLengthRejectsZeroAndNegativeValues() {
        assertThrows(IllegalArgumentException.class, () -> BarLengthMm.of(BigDecimal.ZERO));
        assertThrows(IllegalArgumentException.class, () -> BarLengthMm.of(new BigDecimal("-1")));
    }

    @Test
    void barLengthPreservesFractionalMillimeters() {
        BarLengthMm length = BarLengthMm.of(new BigDecimal("6000.125"));
        assertEquals(new BigDecimal("6000.125"), length.value());
        assertEquals(new BigDecimal("6.000125"), length.toMeters());
    }

    @Test
    void barLengthEqualityUsesNumericValue() {
        BarLengthMm sixMeters = BarLengthMm.ofMillimeters(6000);
        BarLengthMm sixMetersDecimal = BarLengthMm.of(new BigDecimal("6000.000000"));
        assertEquals(sixMeters, sixMetersDecimal);
    }
}