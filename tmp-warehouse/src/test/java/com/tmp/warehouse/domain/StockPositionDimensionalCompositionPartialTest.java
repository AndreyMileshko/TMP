package com.tmp.warehouse.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class StockPositionDimensionalCompositionPartialTest {

    @Test
    void partialConfirmationKeepsUnknownMeterageDerived() {
        StockPositionId id = StockPositionId.generate();
        StockPositionDimensionalComposition composition =
                StockPositionDimensionalComposition.forQuantity(
                        id,
                        List.of(
                                StockPositionDimensionalComposition.BarGroup.of(
                                        BarLengthMm.of(new BigDecimal("6000")), 3)),
                        StockQuantity.of(new BigDecimal("29.500000")));
        assertTrue(composition.isPartiallyConfirmed());
        assertEquals(0, composition.derivedMeterage().orElseThrow().value().compareTo(new BigDecimal("18.000000")));
        assertEquals(
                0,
                composition
                        .unknownMeterage(StockQuantity.of(new BigDecimal("29.500000")))
                        .orElseThrow()
                        .value()
                        .compareTo(new BigDecimal("11.500000")));
        assertFalse(composition.confirmedBarsAvailableForLimitedCutting());
        composition.requireConsistentWith(StockQuantity.of(new BigDecimal("29.500000")));
    }

    @Test
    void fullConfirmationMatchesControlScenario() {
        StockPositionId id = StockPositionId.generate();
        StockPositionDimensionalComposition composition =
                StockPositionDimensionalComposition.forQuantity(
                        id,
                        List.of(
                                StockPositionDimensionalComposition.BarGroup.of(
                                        BarLengthMm.of(new BigDecimal("6000")), 2),
                                StockPositionDimensionalComposition.BarGroup.of(
                                        BarLengthMm.of(new BigDecimal("6500")), 1),
                                StockPositionDimensionalComposition.BarGroup.of(
                                        BarLengthMm.of(new BigDecimal("5500")), 2)),
                        StockQuantity.of(new BigDecimal("29.500000")));
        assertTrue(composition.isConfirmed());
        assertEquals(5, composition.physicalBarCount().orElseThrow());
        assertEquals(0, composition.derivedMeterage().orElseThrow().value().compareTo(new BigDecimal("29.500000")));
    }

    @Test
    void confirmedMeterageCannotExceedQuantity() {
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        StockPositionDimensionalComposition.forQuantity(
                                StockPositionId.generate(),
                                List.of(
                                        StockPositionDimensionalComposition.BarGroup.of(
                                                BarLengthMm.of(new BigDecimal("6000")), 6)),
                                StockQuantity.of(new BigDecimal("29.500000"))));
    }
}
