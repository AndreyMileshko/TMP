package com.tmp.warehouse.application;

import com.tmp.warehouse.domain.InvalidWarehouseStateException;
import com.tmp.warehouse.domain.StockPosition;
import com.tmp.warehouse.domain.StockQuantity;
import com.tmp.warehouse.domain.StockState;
import com.tmp.warehouse.domain.WarehouseOperation;
import com.tmp.warehouse.domain.WarehouseOperationType;
import com.tmp.warehouse.domain.repository.StockPositionRepository;
import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Adjustment operation — corrects stock via {@link WarehouseOperationEngine} (Specification §11).
 *
 * <p>Flow: Adjustment Request → Warehouse Operation (ADJUSTMENT) → Warehouse Movement → Stock
 * Position update. Used for confirmed discrepancies and as the write path for Inventory
 * reconciliation. Does not implement Reservation / Public API / UI.
 *
 * <p>Confirmed {@code BAR_LENGTH} adjustments change composition groups consistently with the signed
 * quantity delta (STAGE8-001F).
 */
@SuppressFBWarnings(
        value = "EI_EXPOSE_REP2",
        justification = "Stores injected engine and stock repository.")
public final class WarehouseAdjustmentService {

    private final WarehouseOperationEngine operationEngine;
    private final StockPositionRepository stockPositions;
    private final WarehouseDimensionalStockMutationService dimensionalMutation;
    private final TransactionTemplate transactionTemplate;

    public WarehouseAdjustmentService(
            WarehouseOperationEngine operationEngine, StockPositionRepository stockPositions) {
        this(operationEngine, stockPositions, null, null);
    }

    public WarehouseAdjustmentService(
            WarehouseOperationEngine operationEngine,
            StockPositionRepository stockPositions,
            WarehouseDimensionalStockMutationService dimensionalMutation,
            TransactionTemplate transactionTemplate) {
        this.operationEngine = Objects.requireNonNull(operationEngine, "operationEngine");
        this.stockPositions = Objects.requireNonNull(stockPositions, "stockPositions");
        this.dimensionalMutation = dimensionalMutation;
        this.transactionTemplate = transactionTemplate;
    }

    /**
     * Executes an adjustment: creates an ADJUSTMENT operation with the resulting target quantity,
     * records a movement, and updates the AVAILABLE stock position.
     *
     * @return completed warehouse operation
     * @throws InvalidWarehouseStateException if the resulting quantity would be negative or stock is
     *     missing for a decrease
     */
    public WarehouseOperation adjust(AdjustmentRequest request) {
        Objects.requireNonNull(request, "request");
        if (transactionTemplate == null || dimensionalMutation == null) {
            return adjustInternal(request);
        }
        WarehouseOperation completed =
                transactionTemplate.execute(status -> adjustInternal(request));
        if (completed == null) {
            throw new InvalidWarehouseStateException("Warehouse adjustment returned null");
        }
        return completed;
    }

    private WarehouseOperation adjustInternal(AdjustmentRequest request) {
        Optional<StockPosition> existing =
                stockPositions.findByNaturalKey(
                        request.warehouseId(),
                        request.storageCellId(),
                        request.material(),
                        StockState.AVAILABLE);
        if (existing.isEmpty() && request.quantityDelta().signum() < 0) {
            throw new InvalidWarehouseStateException(
                    "Insufficient stock for adjustment: no AVAILABLE position at cell="
                            + request.storageCellId());
        }
        if (dimensionalMutation != null) {
            dimensionalMutation.lockAssignedSettings(request.material());
        }
        WarehouseDimensionalStockMutationService.AdjustmentPlan plan =
                dimensionalMutation == null
                        ? WarehouseDimensionalStockMutationService.AdjustmentPlan.quantitative(
                                resolveTargetQuantityLegacy(request, existing))
                        : dimensionalMutation.planAdjustment(
                                request.material(),
                                existing,
                                request.quantityDelta(),
                                request.confirmedBarGroups());
        WarehouseOperation draft =
                operationEngine.create(
                        WarehouseOperationType.ADJUSTMENT,
                        request.material(),
                        request.warehouseId(),
                        request.storageCellId(),
                        StockState.AVAILABLE,
                        plan.targetQuantity(),
                        request.comment());
        WarehouseOperation completed = operationEngine.execute(draft.id());
        existing.ifPresent(
                position ->
                        {
                            if (dimensionalMutation != null) {
                                dimensionalMutation.finalizeAdjustment(
                                        position.id(), plan, completed.id());
                            }
                        });
        if (existing.isEmpty() && dimensionalMutation != null && plan.applyDimensional()) {
            stockPositions
                    .findByNaturalKey(
                            request.warehouseId(),
                            request.storageCellId(),
                            request.material(),
                            StockState.AVAILABLE)
                    .ifPresent(
                            position ->
                                    dimensionalMutation.finalizeAdjustment(
                                            position.id(), plan, completed.id()));
        }
        return completed;
    }

    private StockQuantity resolveTargetQuantityLegacy(
            AdjustmentRequest request, Optional<StockPosition> existing) {
        BigDecimal current =
                existing.map(position -> position.quantity().value()).orElse(BigDecimal.ZERO);
        BigDecimal target = current.add(request.quantityDelta());
        if (target.signum() < 0) {
            throw new InvalidWarehouseStateException(
                    "Adjustment would result in negative stock: current="
                            + current
                            + ", quantityDelta="
                            + request.quantityDelta());
        }
        return StockQuantity.of(target);
    }
}