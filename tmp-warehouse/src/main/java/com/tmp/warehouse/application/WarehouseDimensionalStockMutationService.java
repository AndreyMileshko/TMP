package com.tmp.warehouse.application;

import com.tmp.warehouse.domain.InvalidWarehouseStateException;
import com.tmp.warehouse.domain.MaterialReference;
import com.tmp.warehouse.domain.StockPosition;
import com.tmp.warehouse.domain.StockPositionDimensionalComposition;
import com.tmp.warehouse.domain.StockPositionDimensionalComposition.BarGroup;
import com.tmp.warehouse.domain.StockPositionId;
import com.tmp.warehouse.domain.StockQuantity;
import com.tmp.warehouse.domain.StockState;
import com.tmp.warehouse.domain.StorageCellId;
import com.tmp.warehouse.domain.WarehouseId;
import com.tmp.warehouse.domain.WarehouseOperationDimensionalFact;
import com.tmp.warehouse.domain.WarehouseOperationId;
import com.tmp.warehouse.domain.WarehouseStockAccountingMethod;
import com.tmp.warehouse.domain.repository.MaterialReferenceDimensionalSettingsRepository;
import com.tmp.warehouse.domain.repository.StockPositionDimensionalCompositionRepository;
import com.tmp.warehouse.domain.repository.StockPositionRepository;
import com.tmp.warehouse.domain.repository.WarehouseOperationDimensionalFactRepository;
import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Applies confirmed {@code BAR_LENGTH} composition changes for consumption and adjustment
 * (STAGE8-001F) in the same transaction as {@link WarehouseOperationEngine}.
 */
@SuppressFBWarnings(
        value = "EI_EXPOSE_REP2",
        justification = "Stores injected repositories.")
public final class WarehouseDimensionalStockMutationService {

    private final MaterialReferenceDimensionalSettingsRepository dimensionalSettings;
    private final StockPositionDimensionalCompositionRepository compositions;
    private final WarehouseOperationDimensionalFactRepository operationFacts;
    private final StockPositionRepository stockPositions;

    public WarehouseDimensionalStockMutationService(
            MaterialReferenceDimensionalSettingsRepository dimensionalSettings,
            StockPositionDimensionalCompositionRepository compositions,
            WarehouseOperationDimensionalFactRepository operationFacts) {
        this(dimensionalSettings, compositions, operationFacts, null);
    }

    public WarehouseDimensionalStockMutationService(
            MaterialReferenceDimensionalSettingsRepository dimensionalSettings,
            StockPositionDimensionalCompositionRepository compositions,
            WarehouseOperationDimensionalFactRepository operationFacts,
            StockPositionRepository stockPositions) {
        this.dimensionalSettings =
                Objects.requireNonNull(dimensionalSettings, "dimensionalSettings");
        this.compositions = Objects.requireNonNull(compositions, "compositions");
        this.operationFacts = Objects.requireNonNull(operationFacts, "operationFacts");
        this.stockPositions = stockPositions;
    }

    public boolean isBarLength(MaterialReference material) {
        return dimensionalSettings.isBarLengthActivated(material.id());
    }

    public boolean isBarLengthAssigned(MaterialReference material) {
        return dimensionalSettings
                .findAccountingMethod(material.id())
                .filter(method -> method == WarehouseStockAccountingMethod.BAR_LENGTH)
                .isPresent();
    }

    public void lockAssignedSettings(MaterialReference material) {
        dimensionalSettings.lockMaterialReference(material.id());
        if (isBarLengthAssigned(material)) {
            dimensionalSettings.lockAccountingSettings(material.id());
        }
    }

    /**
     * Validates consumption against dimensional rules before the operation engine runs.
     *
     * @return effective quantity (always equals requested for quantitative paths)
     */
    public ConsumptionPlan planConsumption(
            MaterialReference material,
            WarehouseId warehouseId,
            StorageCellId cellId,
            StockQuantity requestedQuantity,
            List<ReceiptRequest.ConfirmedBarGroup> groups,
            StockPosition position) {
        Objects.requireNonNull(position, "position");
        List<ReceiptRequest.ConfirmedBarGroup> safeGroups = groups == null ? List.of() : groups;
        Optional<StockPositionDimensionalComposition> recorded =
                compositions.findByStockPositionId(position.id());
        if (!isBarLengthAssigned(material)) {
            if (!safeGroups.isEmpty()) {
                throw new InvalidWarehouseStateException(
                        "Confirmed bar composition is accepted only for materials with assigned BAR_LENGTH");
            }
            return ConsumptionPlan.quantitative(requestedQuantity);
        }
        lockAssignedSettings(material);
        if (!safeGroups.isEmpty()) {
            if (recorded.isEmpty() || !recorded.get().hasConfirmedGroups()) {
                throw new InvalidWarehouseStateException(
                        "Confirmed bar composition cannot be applied to unconfirmed BAR_LENGTH stock");
            }
            List<BarGroup> outgoing = WarehouseDimensionalRelocationService.toBarGroups(safeGroups);
            requireGroupsPresent(
                    outgoing, "BAR_LENGTH consumption requires confirmed physical bar composition");
            StockQuantity derived = WarehouseDimensionalRelocationService.derivedMeterage(outgoing);
            if (requestedQuantity.value().compareTo(derived.value()) != 0) {
                throw new InvalidWarehouseStateException(
                        "Consumption quantity "
                                + requestedQuantity
                                + " does not match confirmed composition meterage "
                                + derived);
            }
            recorded.get().requireConsistentWith(position.quantity());
            try {
                recorded.get().subtractConfirmed(outgoing);
            } catch (IllegalArgumentException ex) {
                throw new InvalidWarehouseStateException(ex.getMessage(), ex);
            }
            return ConsumptionPlan.confirmed(requestedQuantity, outgoing, recorded.get());
        }
        if (recorded.isPresent() && recorded.get().isPartiallyConfirmed()) {
            return quantitativeUnknownRemainder(recorded.get(), position, requestedQuantity);
        }
        if (recorded.isPresent() && recorded.get().isConfirmed() && !recorded.get().isConfirmedEmpty()) {
            throw new InvalidWarehouseStateException(
                    "Quantitative consumption cannot change confirmed dimensional groups");
        }
        if (isBarLength(material)
                && position.quantity().value().signum() > 0
                && (recorded.isEmpty() || !recorded.get().isConfirmed())) {
            throw new InvalidWarehouseStateException(
                    "Activated BAR_LENGTH consumption requires fully confirmed dimensional composition");
        }
        return ConsumptionPlan.quantitative(requestedQuantity);
    }

    private ConsumptionPlan quantitativeUnknownRemainder(
            StockPositionDimensionalComposition composition,
            StockPosition position,
            StockQuantity requestedQuantity) {
        StockQuantity unknown =
                composition.unknownMeterage(position.quantity()).orElseThrow();
        if (requestedQuantity.value().compareTo(unknown.value()) > 0) {
            throw new InvalidWarehouseStateException(
                    "Quantitative consumption exceeds unknown remainder "
                            + unknown
                            + " and cannot consume confirmed bars");
        }
        return new ConsumptionPlan(requestedQuantity, false, List.of(), composition);
    }

    public void finalizeConsumption(
            StockPositionId positionId,
            ConsumptionPlan plan,
            WarehouseOperationId operationId) {
        Objects.requireNonNull(plan, "plan");
        if (!plan.applyDimensional()) {
            if (plan.sourceBefore() != null
                    && plan.sourceBefore().hasConfirmedGroups()
                    && stockPositions != null) {
                StockPosition current = stockPositions.findById(positionId).orElseThrow();
                compositions.save(
                        StockPositionDimensionalComposition.forQuantity(
                                positionId, plan.sourceBefore().groups(), current.quantity()));
            }
            return;
        }
        StockPositionDimensionalComposition remaining = plan.sourceBefore().subtractConfirmed(plan.outgoing());
        persistPositionComposition(positionId, remaining);
        operationFacts.save(new WarehouseOperationDimensionalFact(operationId, plan.outgoing()));
    }

  /**
     * Validates signed adjustment delta against dimensional rules.
     *
     * @return target stock quantity after adjustment
     */
    public AdjustmentPlan planAdjustment(
            MaterialReference material,
            Optional<StockPosition> existingPosition,
            BigDecimal quantityDelta,
            List<ReceiptRequest.ConfirmedBarGroup> groups) {
        Objects.requireNonNull(quantityDelta, "quantityDelta");
        List<ReceiptRequest.ConfirmedBarGroup> safeGroups = groups == null ? List.of() : groups;
        BigDecimal current =
                existingPosition.map(p -> p.quantity().value()).orElse(BigDecimal.ZERO);
        BigDecimal target = current.add(quantityDelta);
        if (target.signum() < 0) {
            throw new InvalidWarehouseStateException(
                    "Adjustment would result in negative stock: current="
                            + current
                            + ", quantityDelta="
                            + quantityDelta);
        }
        StockQuantity targetQuantity = StockQuantity.of(target);
        Optional<StockPositionDimensionalComposition> recorded =
                existingPosition.isEmpty()
                        ? Optional.empty()
                        : compositions.findByStockPositionId(existingPosition.get().id());
        if (!isBarLengthAssigned(material)) {
            if (!safeGroups.isEmpty()) {
                throw new InvalidWarehouseStateException(
                        "Confirmed bar composition is accepted only for materials with assigned BAR_LENGTH");
            }
            return AdjustmentPlan.quantitative(targetQuantity);
        }
        lockAssignedSettings(material);
        if (!safeGroups.isEmpty()
                && recorded.isPresent()
                && (recorded.get().hasConfirmedGroups()
                        || recorded.get().isConfirmedEmpty()
                        || existingPosition.get().quantity().value().signum() == 0)) {
            List<BarGroup> deltaBars = WarehouseDimensionalRelocationService.toBarGroups(safeGroups);
            requireGroupsPresent(
                    deltaBars, "BAR_LENGTH adjustment requires confirmed physical bar composition");
            StockQuantity derived = WarehouseDimensionalRelocationService.derivedMeterage(deltaBars);
            BigDecimal expectedDelta = quantityDelta.abs();
            if (derived.value().compareTo(expectedDelta) != 0) {
                throw new InvalidWarehouseStateException(
                        "Adjustment quantityDelta "
                                + quantityDelta
                                + " does not match confirmed composition meterage "
                                + derived);
            }
            recorded.get().requireConsistentWith(existingPosition.get().quantity());
            StockPositionDimensionalComposition resulting;
            if (quantityDelta.signum() > 0) {
                resulting =
                        recorded.get().hasConfirmedGroups()
                                ? recorded.get().mergeConfirmed(deltaBars)
                                : StockPositionDimensionalComposition.confirmed(
                                        existingPosition.get().id(), deltaBars);
            } else {
                try {
                    resulting = recorded.get().subtractConfirmed(deltaBars);
                } catch (IllegalArgumentException ex) {
                    throw new InvalidWarehouseStateException(ex.getMessage(), ex);
                }
            }
            resulting.requireConsistentWith(targetQuantity);
            return AdjustmentPlan.confirmed(
                    targetQuantity, deltaBars, quantityDelta.signum() > 0, recorded.get(), resulting);
        }
        if (!isBarLength(material)) {
            if (!safeGroups.isEmpty()) {
                throw new InvalidWarehouseStateException(
                        "Confirmed bar composition cannot be applied to unconfirmed BAR_LENGTH stock");
            }
            if (recorded.isPresent()
                    && recorded.get().isConfirmed()
                    && !recorded.get().isConfirmedEmpty()) {
                throw new InvalidWarehouseStateException(
                        "Quantitative adjustment cannot change confirmed dimensional groups");
            }
            if (recorded.isPresent() && recorded.get().isPartiallyConfirmed()) {
                StockQuantity confirmed = recorded.get().derivedMeterage().orElseThrow();
                if (target.compareTo(confirmed.value()) < 0) {
                    throw new InvalidWarehouseStateException(
                            "Quantitative adjustment cannot reduce confirmed dimensional groups");
                }
                return new AdjustmentPlan(
                        targetQuantity, false, List.of(), false, recorded.get(), null);
            }
            return AdjustmentPlan.quantitative(targetQuantity);
        }
        if (isConfirmed(recorded)) {
            throw new InvalidWarehouseStateException(
                    "BAR_LENGTH adjustment requires confirmed physical bar composition");
        }
        if (existingPosition.isEmpty()
                && quantityDelta.signum() > 0
                && !safeGroups.isEmpty()) {
            List<BarGroup> incoming = WarehouseDimensionalRelocationService.toBarGroups(safeGroups);
            StockQuantity derived = WarehouseDimensionalRelocationService.derivedMeterage(incoming);
            if (derived.value().compareTo(quantityDelta) != 0) {
                throw new InvalidWarehouseStateException(
                        "Adjustment quantityDelta "
                                + quantityDelta
                                + " does not match confirmed composition meterage "
                                + derived);
            }
            StockPositionDimensionalComposition resulting =
                    StockPositionDimensionalComposition.confirmed(
                            StockPositionId.generate(), incoming);
            resulting.requireConsistentWith(targetQuantity);
            return AdjustmentPlan.confirmed(targetQuantity, incoming, true, null, resulting);
        }
        if (!safeGroups.isEmpty()) {
            throw new InvalidWarehouseStateException(
                    "Confirmed bar composition cannot be applied to unconfirmed BAR_LENGTH stock");
        }
        if (isBarLength(material)
                && existingPosition.isPresent()
                && existingPosition.get().quantity().value().signum() > 0
                && (recorded.isEmpty() || !recorded.get().isConfirmed())) {
            throw new InvalidWarehouseStateException(
                    "Activated BAR_LENGTH adjustment requires fully confirmed dimensional composition");
        }
        if (recorded.isPresent() && recorded.get().isLengthUnknown() && quantityDelta.signum() < 0) {
            return AdjustmentPlan.quantitative(targetQuantity);
        }
        if (recorded.isEmpty() && current.signum() > 0 && quantityDelta.signum() < 0) {
            return AdjustmentPlan.quantitative(targetQuantity);
        }
        if (quantityDelta.signum() > 0) {
            throw new InvalidWarehouseStateException(
                    "BAR_LENGTH adjustment increasing stock requires confirmed physical bar composition");
        }
        return AdjustmentPlan.quantitative(targetQuantity);
    }

    public void finalizeAdjustment(
            StockPositionId positionId,
            AdjustmentPlan plan,
            WarehouseOperationId operationId) {
        Objects.requireNonNull(plan, "plan");
        if (!plan.applyDimensional()) {
            if (plan.sourceBefore() != null
                    && plan.sourceBefore().hasConfirmedGroups()
                    && stockPositions != null) {
                StockPosition current = stockPositions.findById(positionId).orElseThrow();
                compositions.save(
                        StockPositionDimensionalComposition.forQuantity(
                                positionId, plan.sourceBefore().groups(), current.quantity()));
            }
            return;
        }
        persistPositionComposition(positionId, plan.resultingComposition());
        operationFacts.save(new WarehouseOperationDimensionalFact(operationId, plan.deltaGroups()));
    }

    private void persistPositionComposition(
            StockPositionId positionId, StockPositionDimensionalComposition composition) {
        if (stockPositions != null) {
            StockPosition current = stockPositions.findById(positionId).orElseThrow();
            compositions.save(
                    StockPositionDimensionalComposition.forQuantity(
                            positionId, composition.groups(), current.quantity()));
            return;
        }
        StockPositionDimensionalComposition toSave;
        if (composition.groups().isEmpty() && composition.isConfirmed()) {
            toSave = StockPositionDimensionalComposition.confirmedEmpty(positionId);
        } else if (composition.isPartiallyConfirmed()) {
            toSave =
                    StockPositionDimensionalComposition.partiallyConfirmed(
                            positionId, composition.groups());
        } else {
            toSave =
                    StockPositionDimensionalComposition.confirmed(positionId, composition.groups());
        }
        compositions.save(toSave);
    }

    private static boolean isConfirmed(Optional<StockPositionDimensionalComposition> recorded) {
        return recorded.isPresent() && recorded.get().isConfirmed();
    }

    private static void requireGroupsPresent(List<BarGroup> groups, String message) {
        if (groups == null || groups.isEmpty()) {
            throw new InvalidWarehouseStateException(message);
        }
    }

    @SuppressFBWarnings(
            value = "EI_EXPOSE_REP",
            justification = "Bar group lists are copied in factory methods.")
    public record ConsumptionPlan(
            StockQuantity effectiveQuantity,
            boolean applyDimensional,
            List<BarGroup> outgoing,
            StockPositionDimensionalComposition sourceBefore) {

        static ConsumptionPlan quantitative(StockQuantity quantity) {
            return new ConsumptionPlan(quantity, false, List.of(), null);
        }

        static ConsumptionPlan confirmed(
                StockQuantity quantity,
                List<BarGroup> outgoing,
                StockPositionDimensionalComposition sourceBefore) {
            return new ConsumptionPlan(quantity, true, List.copyOf(outgoing), sourceBefore);
        }
    }

    @SuppressFBWarnings(
            value = "EI_EXPOSE_REP",
            justification = "Bar group lists are copied in factory methods.")
    public record AdjustmentPlan(
            StockQuantity targetQuantity,
            boolean applyDimensional,
            List<BarGroup> deltaGroups,
            boolean increase,
            StockPositionDimensionalComposition sourceBefore,
            StockPositionDimensionalComposition resultingComposition) {

        static AdjustmentPlan quantitative(StockQuantity targetQuantity) {
            return new AdjustmentPlan(targetQuantity, false, List.of(), false, null, null);
        }

        static AdjustmentPlan confirmed(
                StockQuantity targetQuantity,
                List<BarGroup> deltaGroups,
                boolean increase,
                StockPositionDimensionalComposition sourceBefore,
                StockPositionDimensionalComposition resultingComposition) {
            return new AdjustmentPlan(
                    targetQuantity,
                    true,
                    List.copyOf(deltaGroups),
                    increase,
                    sourceBefore,
                    resultingComposition);
        }
    }
}