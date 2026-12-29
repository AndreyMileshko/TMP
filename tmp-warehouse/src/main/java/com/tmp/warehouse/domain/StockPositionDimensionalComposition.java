package com.tmp.warehouse.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Dimensional composition of one stock position: physical bar length × integer bar count
 * (Warehouse Spec §16A.2, ADR-043).
 *
 * <p>Confirmed composition is the source of truth; meterage is derived. {@code LENGTH_UNKNOWN}
 * preserves existing quantity and does not invent bars. {@code PARTIALLY_CONFIRMED} stores confirmed
 * groups on the same position; unknown meterage is derived as quantity minus confirmed meterage.
 * Absence of a composition is legacy quantitative accounting, not a confirmed empty composition.
 */
public final class StockPositionDimensionalComposition {

    static final int WAREHOUSE_METER_SCALE = 6;
    static final int WAREHOUSE_METER_PRECISION = 19;
    private static final BigDecimal MM_PER_METER = BigDecimal.valueOf(1000);

    /** Persistence status of a recorded dimensional composition. */
    public enum Status {
        LENGTH_UNKNOWN,
        PARTIALLY_CONFIRMED,
        CONFIRMED
    }

    /**
     * One aggregated group of physical bars of the same length on a stock position.
     *
     * @param lengthMm positive bar length
     * @param barCount positive integer number of bars
     */
    public record BarGroup(BarLengthMm lengthMm, int barCount) {

        public BarGroup {
            Objects.requireNonNull(lengthMm, "lengthMm");
            if (barCount <= 0) {
                throw new IllegalArgumentException("Bar count must be a positive integer: " + barCount);
            }
        }

        public static BarGroup of(BarLengthMm lengthMm, int barCount) {
            return new BarGroup(lengthMm, barCount);
        }

        public static BarGroup of(BarLengthMm lengthMm, BigDecimal barCount) {
            Objects.requireNonNull(barCount, "barCount");
            BigDecimal stripped = barCount.stripTrailingZeros();
            if (stripped.scale() > 0) {
                throw new IllegalArgumentException(
                        "Bar count must be an integer number of physical bars: " + barCount);
            }
            try {
                return of(lengthMm, stripped.intValueExact());
            } catch (ArithmeticException ex) {
                throw new IllegalArgumentException("Bar count overflow: " + barCount, ex);
            }
        }
    }

    private final StockPositionId stockPositionId;
    private final Status status;
    private final List<BarGroup> groups;

    private StockPositionDimensionalComposition(
            StockPositionId stockPositionId, Status status, List<BarGroup> groups) {
        this.stockPositionId = stockPositionId;
        this.status = status;
        this.groups = groups;
    }

    public static StockPositionDimensionalComposition lengthUnknown(StockPositionId stockPositionId) {
        Objects.requireNonNull(stockPositionId, "stockPositionId");
        return new StockPositionDimensionalComposition(
                stockPositionId, Status.LENGTH_UNKNOWN, List.of());
    }

    public static StockPositionDimensionalComposition confirmedEmpty(StockPositionId stockPositionId) {
        return confirmed(stockPositionId, List.of());
    }

    public static StockPositionDimensionalComposition confirmed(
            StockPositionId stockPositionId, List<BarGroup> groups) {
        Objects.requireNonNull(stockPositionId, "stockPositionId");
        Objects.requireNonNull(groups, "groups");
        List<BarGroup> aggregated = aggregate(groups);
        derivedMeterageOf(aggregated);
        return new StockPositionDimensionalComposition(
                stockPositionId, Status.CONFIRMED, aggregated);
    }

    public static StockPositionDimensionalComposition partiallyConfirmed(
            StockPositionId stockPositionId, List<BarGroup> groups) {
        Objects.requireNonNull(stockPositionId, "stockPositionId");
        Objects.requireNonNull(groups, "groups");
        List<BarGroup> aggregated = aggregate(groups);
        if (aggregated.isEmpty()) {
            throw new IllegalArgumentException("PARTIALLY_CONFIRMED composition requires confirmed groups");
        }
        StockQuantity confirmed = derivedMeterageOf(aggregated);
        if (confirmed.value().signum() <= 0) {
            throw new IllegalArgumentException("PARTIALLY_CONFIRMED confirmed meterage must be positive");
        }
        return new StockPositionDimensionalComposition(
                stockPositionId, Status.PARTIALLY_CONFIRMED, aggregated);
    }

    /**
     * Rebuilds composition for the current quantity after confirmation or a quantitative change of
     * the unknown remainder. Does not invent bars.
     */
    public static StockPositionDimensionalComposition forQuantity(
            StockPositionId stockPositionId, List<BarGroup> confirmedGroups, StockQuantity quantity) {
        Objects.requireNonNull(quantity, "quantity");
        List<BarGroup> aggregated = aggregate(confirmedGroups == null ? List.of() : confirmedGroups);
        if (aggregated.isEmpty()) {
            return lengthUnknown(stockPositionId);
        }
        StockQuantity confirmed = derivedMeterageOf(aggregated);
        int comparison = confirmed.value().compareTo(quantity.value());
        if (comparison > 0) {
            throw new IllegalArgumentException(
                    "Confirmed meterage " + confirmed + " exceeds stock quantity " + quantity);
        }
        if (comparison == 0) {
            return confirmed(stockPositionId, aggregated);
        }
        return partiallyConfirmed(stockPositionId, aggregated);
    }

    public StockPositionId stockPositionId() {
        return stockPositionId;
    }

    public Status status() {
        return status;
    }

    public List<BarGroup> groups() {
        return List.copyOf(groups);
    }

    public boolean isLengthUnknown() {
        return status == Status.LENGTH_UNKNOWN;
    }

    public boolean isPartiallyConfirmed() {
        return status == Status.PARTIALLY_CONFIRMED;
    }

    public boolean isConfirmed() {
        return status == Status.CONFIRMED;
    }

    public boolean hasConfirmedGroups() {
        return !groups.isEmpty();
    }

    public boolean isConfirmedEmpty() {
        return isConfirmed() && groups.isEmpty();
    }

    /**
     * Confirmed physical bars may be used as limited-cutting stock. Unknown composition is not a
     * confirmed bar set.
     */
    public boolean confirmedBarsAvailableForLimitedCutting() {
        return isConfirmed() && !groups.isEmpty();
    }

    public Optional<Integer> physicalBarCount() {
        if (!hasConfirmedGroups()) {
            return Optional.empty();
        }
        int total = 0;
        for (BarGroup group : groups) {
            total = Math.addExact(total, group.barCount());
        }
        return Optional.of(total);
    }

    /**
     * Derived meterage {@code sum(length_mm × bar_count) / 1000} at warehouse {@code NUMERIC(19,6)}.
     * Empty for {@code LENGTH_UNKNOWN} because meters remain the stored stock quantity.
     * For {@code PARTIALLY_CONFIRMED} this is the confirmed meterage only.
     */
    public Optional<StockQuantity> derivedMeterage() {
        if (!hasConfirmedGroups()) {
            return Optional.empty();
        }
        return Optional.of(derivedMeterageOf(groups));
    }

    public Optional<StockQuantity> unknownMeterage(StockQuantity quantity) {
        Objects.requireNonNull(quantity, "quantity");
        if (isConfirmed()) {
            return Optional.of(StockQuantity.of(BigDecimal.ZERO.setScale(WAREHOUSE_METER_SCALE)));
        }
        if (!hasConfirmedGroups()) {
            return Optional.of(quantity);
        }
        BigDecimal unknown = quantity.value().subtract(derivedMeterageOf(groups).value());
        return Optional.of(toWarehouseMeterage(unknown));
    }

    /**
     * Checks consistency with the current stock-position quantity without mutating that quantity.
     *
     * <p>{@code LENGTH_UNKNOWN} keeps the existing quantity as the quantitative source of truth.
     * Confirmed composition requires exact equality with derived meterage.
     */
    /**
     * Merges a confirmed receipt into this confirmed composition. Equal lengths are aggregated;
     * new lengths become additional groups. Does not invent bars for {@code LENGTH_UNKNOWN}.
     */
    public StockPositionDimensionalComposition mergeConfirmedReceipt(List<BarGroup> incoming) {
        return mergeConfirmed(incoming);
    }

    /**
     * Merges confirmed bars into this confirmed composition. Equal lengths are aggregated; new
     * lengths become additional groups. Does not invent bars for {@code LENGTH_UNKNOWN}.
     */
    public StockPositionDimensionalComposition mergeConfirmed(List<BarGroup> incoming) {
        Objects.requireNonNull(incoming, "incoming");
        if (!hasConfirmedGroups()) {
            throw new IllegalArgumentException(
                    "Confirmed bars cannot be merged into LENGTH_UNKNOWN composition");
        }
        if (incoming.isEmpty()) {
            throw new IllegalArgumentException("Confirmed composition must not be empty");
        }
        List<BarGroup> combined = new ArrayList<>(groups);
        combined.addAll(incoming);
        if (isPartiallyConfirmed()) {
            return partiallyConfirmed(stockPositionId, combined);
        }
        return confirmed(stockPositionId, combined);
    }

    /**
     * Subtracts confirmed bars of the same lengths. Remaining zero-count groups are removed.
     * Does not substitute another length because meterage matches.
     */
    public StockPositionDimensionalComposition subtractConfirmed(List<BarGroup> outgoing) {
        Objects.requireNonNull(outgoing, "outgoing");
        if (!hasConfirmedGroups()) {
            throw new IllegalArgumentException(
                    "Confirmed bars cannot be subtracted from LENGTH_UNKNOWN composition");
        }
        if (outgoing.isEmpty()) {
            throw new IllegalArgumentException("Outgoing confirmed composition must not be empty");
        }
        Map<BarLengthMm, Integer> remaining = new LinkedHashMap<>();
        for (BarGroup group : groups) {
            remaining.put(group.lengthMm(), group.barCount());
        }
        for (BarGroup group : aggregate(outgoing)) {
            Integer available = remaining.get(group.lengthMm());
            if (available == null || available < group.barCount()) {
                throw new IllegalArgumentException(
                        "Insufficient bars of length "
                                + group.lengthMm().value()
                                + " mm: available="
                                + (available == null ? 0 : available)
                                + ", requested="
                                + group.barCount());
            }
            int left = available - group.barCount();
            if (left == 0) {
                remaining.remove(group.lengthMm());
            } else {
                remaining.put(group.lengthMm(), left);
            }
        }
        List<BarGroup> leftover = new ArrayList<>();
        remaining.forEach((length, count) -> leftover.add(BarGroup.of(length, count)));
        if (isPartiallyConfirmed()) {
            if (leftover.isEmpty()) {
                return lengthUnknown(stockPositionId);
            }
            return partiallyConfirmed(stockPositionId, leftover);
        }
        return confirmed(stockPositionId, leftover);
    }

    public boolean containsAtLeast(List<BarGroup> requested) {
        Objects.requireNonNull(requested, "requested");
        if (!hasConfirmedGroups()) {
            return false;
        }
        try {
            subtractConfirmed(requested);
            return true;
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    public void requireConsistentWith(StockQuantity quantity) {
        Objects.requireNonNull(quantity, "quantity");
        if (isLengthUnknown()) {
            if (!groups.isEmpty()) {
                throw new IllegalArgumentException("LENGTH_UNKNOWN composition cannot contain confirmed groups");
            }
            return;
        }
        StockQuantity derived = derivedMeterageOf(groups);
        int comparison = derived.value().compareTo(quantity.value());
        if (comparison > 0) {
            throw new IllegalArgumentException(
                    "Confirmed dimensional composition meterage "
                            + derived
                            + " exceeds stock quantity "
                            + quantity);
        }
        if (isConfirmed() && comparison != 0) {
            throw new IllegalArgumentException(
                    "Confirmed dimensional composition meterage "
                            + derived
                            + " does not match stock quantity "
                            + quantity);
        }
        if (isPartiallyConfirmed()) {
            if (groups.isEmpty() || comparison >= 0 || quantity.value().signum() <= 0) {
                throw new IllegalArgumentException(
                        "PARTIALLY_CONFIRMED composition requires confirmed meterage below positive stock quantity");
            }
            unknownMeterage(quantity);
        }
    }

    static StockQuantity derivedMeterageOf(List<BarGroup> groups) {
        BigDecimal millimeterTotal = BigDecimal.ZERO;
        for (BarGroup group : groups) {
            requireSingleBarMeterageRepresentable(group.lengthMm());
            BigDecimal groupMillimeters =
                    group.lengthMm().value().multiply(BigDecimal.valueOf(group.barCount()));
            millimeterTotal = millimeterTotal.add(groupMillimeters);
        }
        return toWarehouseMeterage(exactMeters(millimeterTotal));
    }

    static void requireSingleBarMeterageRepresentable(BarLengthMm lengthMm) {
        Objects.requireNonNull(lengthMm, "lengthMm");
        toWarehouseMeterage(exactMeters(lengthMm.value()));
    }

    private static BigDecimal exactMeters(BigDecimal millimeters) {
        try {
            return millimeters.divide(MM_PER_METER);
        } catch (ArithmeticException ex) {
            throw new IllegalArgumentException(
                    "Derived meterage is not exactly representable: " + millimeters, ex);
        }
    }

    static StockQuantity toWarehouseMeterage(BigDecimal meters) {
        Objects.requireNonNull(meters, "meters");
        BigDecimal stripped = meters.stripTrailingZeros();
        if (stripped.scale() > WAREHOUSE_METER_SCALE) {
            throw new IllegalArgumentException(
                    "Derived meterage exceeds warehouse NUMERIC(19,6) scale: " + meters);
        }
        BigDecimal scaled = meters.setScale(WAREHOUSE_METER_SCALE, RoundingMode.UNNECESSARY);
        if (scaled.precision() > WAREHOUSE_METER_PRECISION) {
            throw new IllegalArgumentException(
                    "Derived meterage exceeds warehouse NUMERIC(19,6) precision: " + meters);
        }
        return StockQuantity.of(scaled);
    }

    private static List<BarGroup> aggregate(List<BarGroup> groups) {
        Map<BarLengthMm, Integer> counts = new LinkedHashMap<>();
        for (BarGroup group : groups) {
            Objects.requireNonNull(group, "group");
            counts.merge(
                    group.lengthMm(),
                    group.barCount(),
                    (left, right) -> {
                        try {
                            return Math.addExact(left, right);
                        } catch (ArithmeticException ex) {
                            throw new IllegalArgumentException("Bar count overflow", ex);
                        }
                    });
        }
        List<BarGroup> aggregated = new ArrayList<>();
        counts.entrySet().stream()
                .sorted(Comparator.comparing(entry -> entry.getKey().value()))
                .forEach(entry -> aggregated.add(BarGroup.of(entry.getKey(), entry.getValue())));
        return List.copyOf(aggregated);
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof StockPositionDimensionalComposition that)) {
            return false;
        }
        return stockPositionId.equals(that.stockPositionId)
                && status == that.status
                && groups.equals(that.groups);
    }

    @Override
    public int hashCode() {
        return Objects.hash(stockPositionId, status, groups);
    }

    @Override
    public String toString() {
        return "StockPositionDimensionalComposition{stockPositionId="
                + stockPositionId
                + ", status="
                + status
                + ", groups="
                + groups
                + '}';
    }
}
