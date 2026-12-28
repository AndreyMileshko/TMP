package com.tmp.warehouse.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tmp.warehouse.domain.StockPositionDimensionalComposition.BarGroup;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class StockPositionDimensionalCompositionTest {

    private static final StockPositionId POSITION_ID = StockPositionId.generate();

    @Test
    void onePhysicalBarDerivesMeterage() {
        StockPositionDimensionalComposition composition =
                StockPositionDimensionalComposition.confirmed(
                        POSITION_ID, List.of(BarGroup.of(BarLengthMm.ofMillimeters(6000), 1)));

        assertEquals(Optional.of(1), composition.physicalBarCount());
        assertEquals(new BigDecimal("6.000000"), composition.derivedMeterage().orElseThrow().value());
        composition.requireConsistentWith(StockQuantity.of(new BigDecimal("6.000000")));
    }

    @Test
    void severalBarsOfOneLengthAreCountedTogether() {
        StockPositionDimensionalComposition composition =
                StockPositionDimensionalComposition.confirmed(
                        POSITION_ID, List.of(BarGroup.of(BarLengthMm.ofMillimeters(6000), 2)));

        assertEquals(Optional.of(2), composition.physicalBarCount());
        assertEquals(new BigDecimal("12.000000"), composition.derivedMeterage().orElseThrow().value());
    }

    @Test
    void severalLengthGroupsDerivePhysicalCountAndMeterage() {
        StockPositionDimensionalComposition composition =
                StockPositionDimensionalComposition.confirmed(
                        POSITION_ID,
                        List.of(
                                BarGroup.of(BarLengthMm.ofMillimeters(6000), 2),
                                BarGroup.of(BarLengthMm.ofMillimeters(6500), 3)));

        assertEquals(Optional.of(5), composition.physicalBarCount());
        assertEquals(new BigDecimal("31.500000"), composition.derivedMeterage().orElseThrow().value());
        composition.requireConsistentWith(StockQuantity.of(new BigDecimal("31.500000")));
    }

    @Test
    void fractionalLengthsKeepWarehouseMeterPrecision() {
        StockPositionDimensionalComposition composition =
                StockPositionDimensionalComposition.confirmed(
                        POSITION_ID,
                        List.of(BarGroup.of(BarLengthMm.of(new BigDecimal("6000.125")), 2)));

        assertEquals(new BigDecimal("12.000250"), composition.derivedMeterage().orElseThrow().value());
        composition.requireConsistentWith(StockQuantity.of(new BigDecimal("12.000250")));
    }

    @Test
    void duplicateLengthsAreAggregatedIntoOneGroup() {
        StockPositionDimensionalComposition composition =
                StockPositionDimensionalComposition.confirmed(
                        POSITION_ID,
                        List.of(
                                BarGroup.of(BarLengthMm.ofMillimeters(6000), 2),
                                BarGroup.of(BarLengthMm.of(new BigDecimal("6000.000000")), 3)));

        assertEquals(1, composition.groups().size());
        assertEquals(5, composition.groups().getFirst().barCount());
        assertEquals(Optional.of(5), composition.physicalBarCount());
        assertEquals(new BigDecimal("30.000000"), composition.derivedMeterage().orElseThrow().value());
    }

    @Test
    void zeroAndNegativeLengthAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> BarLengthMm.of(BigDecimal.ZERO));
        assertThrows(IllegalArgumentException.class, () -> BarLengthMm.of(new BigDecimal("-1")));
    }

    @Test
    void zeroAndNegativeBarCountAreRejected() {
        BarLengthMm length = BarLengthMm.ofMillimeters(6000);
        assertThrows(IllegalArgumentException.class, () -> BarGroup.of(length, 0));
        assertThrows(IllegalArgumentException.class, () -> BarGroup.of(length, -2));
    }

    @Test
    void fractionalBarCountIsRejected() {
        BarLengthMm length = BarLengthMm.ofMillimeters(6000);
        assertThrows(
                IllegalArgumentException.class, () -> BarGroup.of(length, new BigDecimal("1.5")));
    }

    @Test
    void unrepresentableSingleBarMeterageIsRejectedEvenWhenGroupTotalFits() {
        BarLengthMm length = BarLengthMm.of(new BigDecimal("6000.0005"));
        BigDecimal oneBarMeters = length.value().divide(new BigDecimal("1000"));
        BigDecimal twoBarMeters =
                length.value().multiply(BigDecimal.valueOf(2)).divide(new BigDecimal("1000"));

        assertEquals(new BigDecimal("6.0000005"), oneBarMeters);
        assertEquals(0, new BigDecimal("12.000001").compareTo(twoBarMeters));
        assertTrue(oneBarMeters.stripTrailingZeros().scale() > 6);
        assertTrue(twoBarMeters.stripTrailingZeros().scale() <= 6);

        assertThrows(
                IllegalArgumentException.class,
                () ->
                        StockPositionDimensionalComposition.confirmed(
                                POSITION_ID, List.of(BarGroup.of(length, 1))));
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        StockPositionDimensionalComposition.confirmed(
                                POSITION_ID, List.of(BarGroup.of(length, 2))));
    }

    @Test
    void tooSmallFractionalLengthIsNotRepresentableAsWarehouseMeterage() {
        BarLengthMm tooSmall = BarLengthMm.of(new BigDecimal("0.000001"));
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        StockPositionDimensionalComposition.confirmed(
                                POSITION_ID, List.of(BarGroup.of(tooSmall, 1))));
    }

    @Test
    void overflowOfDerivedMeterageIsRejected() {
        BarLengthMm huge = BarLengthMm.of(new BigDecimal("9999999999999.000000"));
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        StockPositionDimensionalComposition.confirmed(
                                POSITION_ID, List.of(BarGroup.of(huge, 2000))));
    }

    @Test
    void inconsistentQuantityPrecisionIsRejected() {
        StockPositionDimensionalComposition composition =
                StockPositionDimensionalComposition.confirmed(
                        POSITION_ID,
                        List.of(BarGroup.of(BarLengthMm.of(new BigDecimal("6000.125")), 2)));

        assertThrows(
                IllegalArgumentException.class,
                () -> composition.requireConsistentWith(StockQuantity.of(new BigDecimal("12.000251"))));
    }

    @Test
    void lengthUnknownPreservesUnknownCompositionWithoutInventedBars() {
        StockPositionDimensionalComposition unknown =
                StockPositionDimensionalComposition.lengthUnknown(POSITION_ID);

        assertTrue(unknown.isLengthUnknown());
        assertTrue(unknown.groups().isEmpty());
        assertEquals(Optional.empty(), unknown.physicalBarCount());
        assertEquals(Optional.empty(), unknown.derivedMeterage());
        assertFalse(unknown.confirmedBarsAvailableForLimitedCutting());
        unknown.requireConsistentWith(StockQuantity.of(new BigDecimal("12.500000")));
    }

    @Test
    void mergeConfirmedReceiptAggregatesEqualLengthsAndAddsNewGroups() {
        StockPositionDimensionalComposition before =
                StockPositionDimensionalComposition.confirmed(
                        POSITION_ID, List.of(BarGroup.of(BarLengthMm.ofMillimeters(6000), 2)));

        StockPositionDimensionalComposition after =
                before.mergeConfirmedReceipt(
                        List.of(
                                BarGroup.of(BarLengthMm.ofMillimeters(6000), 3),
                                BarGroup.of(BarLengthMm.ofMillimeters(6500), 1)));

        assertEquals(2, after.groups().size());
        assertEquals(5, after.groups().get(0).barCount());
        assertEquals(1, after.groups().get(1).barCount());
        assertEquals(Optional.of(6), after.physicalBarCount());
        assertEquals(new BigDecimal("36.500000"), after.derivedMeterage().orElseThrow().value());
    }

    @Test
    void subtractConfirmedRemovesBarsAndRejectsAnotherLength() {
        StockPositionDimensionalComposition before =
                StockPositionDimensionalComposition.confirmed(
                        POSITION_ID,
                        List.of(
                                BarGroup.of(BarLengthMm.ofMillimeters(6000), 10),
                                BarGroup.of(BarLengthMm.ofMillimeters(6500), 5)));

        StockPositionDimensionalComposition after =
                before.subtractConfirmed(
                        List.of(
                                BarGroup.of(BarLengthMm.ofMillimeters(6000), 4),
                                BarGroup.of(BarLengthMm.ofMillimeters(6500), 2)));

        assertEquals(2, after.groups().size());
        assertEquals(6, after.groups().get(0).barCount());
        assertEquals(3, after.groups().get(1).barCount());
        assertEquals(new BigDecimal("55.500000"), after.derivedMeterage().orElseThrow().value());
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        after.subtractConfirmed(
                                List.of(BarGroup.of(BarLengthMm.ofMillimeters(7000), 1))));
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        after.subtractConfirmed(
                                List.of(BarGroup.of(BarLengthMm.ofMillimeters(6000), 7))));
    }

    @Test
    void mergeConfirmedReceiptRejectsLengthUnknown() {
        StockPositionDimensionalComposition unknown =
                StockPositionDimensionalComposition.lengthUnknown(POSITION_ID);
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        unknown.mergeConfirmedReceipt(
                                List.of(BarGroup.of(BarLengthMm.ofMillimeters(6000), 1))));
    }

    @Test
    void lengthUnknownIsDistinctFromConfirmedEmptyComposition() {
        StockPositionDimensionalComposition unknown =
                StockPositionDimensionalComposition.lengthUnknown(POSITION_ID);
        StockPositionDimensionalComposition empty =
                StockPositionDimensionalComposition.confirmedEmpty(POSITION_ID);

        assertNotEquals(unknown.status(), empty.status());
        assertTrue(empty.isConfirmedEmpty());
        assertEquals(Optional.of(0), empty.physicalBarCount());
        assertEquals(new BigDecimal("0.000000"), empty.derivedMeterage().orElseThrow().value());
        empty.requireConsistentWith(StockQuantity.zero());
        assertFalse(unknown.isConfirmedEmpty());
        assertThrows(
                IllegalArgumentException.class,
                () -> empty.requireConsistentWith(StockQuantity.of(new BigDecimal("12.500000"))));
    }
}
