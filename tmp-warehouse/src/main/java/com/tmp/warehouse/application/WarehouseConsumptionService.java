package com.tmp.warehouse.application;

import com.tmp.warehouse.domain.InvalidWarehouseStateException;
import com.tmp.warehouse.domain.OperationOrigin;
import com.tmp.warehouse.domain.StockPosition;
import com.tmp.warehouse.domain.StockQuantity;
import com.tmp.warehouse.domain.StockState;
import com.tmp.warehouse.domain.WarehouseOperation;
import com.tmp.warehouse.domain.WarehouseOperationType;
import com.tmp.warehouse.domain.repository.StockPositionRepository;
import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import java.util.Objects;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Consumption operation — decreases stock via {@link WarehouseOperationEngine} (Specification §14).
 *
 * <p>Flow: Consumption Request → Warehouse Operation (CONSUMPTION) → Warehouse Movement (negative
 * quantityDelta) → Stock Position update. Production defines what and how much to consume; Warehouse
 * validates availability and records history. Does not implement Reservation.
 *
 * <p>Confirmed {@code BAR_LENGTH} composition decreases with the consumed bars in the same
 * transaction (STAGE8-001F).
 */
@SuppressFBWarnings(
        value = "EI_EXPOSE_REP2",
        justification = "Stores injected engine and stock repository.")
public final class WarehouseConsumptionService {

    private final WarehouseOperationEngine operationEngine;
    private final StockPositionRepository stockPositions;
    private final WarehouseDimensionalStockMutationService dimensionalMutation;
    private final TransactionTemplate transactionTemplate;

    public WarehouseConsumptionService(
            WarehouseOperationEngine operationEngine, StockPositionRepository stockPositions) {
        this(operationEngine, stockPositions, null, null);
    }

    public WarehouseConsumptionService(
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
     * Executes a consumption: creates a CONSUMPTION operation, records a negative movement delta,
     * and decreases the AVAILABLE stock position.
     *
     * @return completed warehouse operation
     * @throws InvalidWarehouseStateException if stock is missing or insufficient
     */
    public WarehouseOperation consume(ConsumptionRequest request) {
        Objects.requireNonNull(request, "request");
        if (transactionTemplate == null || dimensionalMutation == null) {
            return consumeInternal(request);
        }
        WarehouseOperation completed =
                transactionTemplate.execute(status -> consumeInternal(request));
        if (completed == null) {
            throw new InvalidWarehouseStateException("Warehouse consumption returned null");
        }
        return completed;
    }

    private WarehouseOperation consumeInternal(ConsumptionRequest request) {
        StockPosition existing = requireAvailableStock(request);
        if (dimensionalMutation != null) {
            dimensionalMutation.lockAssignedSettings(request.material());
        }
        WarehouseDimensionalStockMutationService.ConsumptionPlan plan =
                dimensionalMutation == null
                        ? WarehouseDimensionalStockMutationService.ConsumptionPlan.quantitative(
                                request.quantity())
                        : dimensionalMutation.planConsumption(
                                request.material(),
                                request.warehouseId(),
                                request.storageCellId(),
                                request.quantity(),
                                request.confirmedBarGroups(),
                                existing);
        StockQuantity targetQuantity =
                StockQuantity.of(
                        existing.quantity()
                                .value()
                                .subtract(plan.effectiveQuantity().value()));
        OperationOrigin origin = request.originOptional().orElse(null);
        WarehouseOperation draft =
                operationEngine.create(
                        WarehouseOperationType.CONSUMPTION,
                        request.material(),
                        request.warehouseId(),
                        request.storageCellId(),
                        StockState.AVAILABLE,
                        targetQuantity,
                        null,
                        origin);
        WarehouseOperation completed = operationEngine.execute(draft.id());
        if (dimensionalMutation != null) {
            dimensionalMutation.finalizeConsumption(
                    existing.id(), plan, completed.id());
        }
        return completed;
    }

    private StockPosition requireAvailableStock(ConsumptionRequest request) {
        StockPosition available =
                stockPositions
                        .findByNaturalKey(
                                request.warehouseId(),
                                request.storageCellId(),
                                request.material(),
                                StockState.AVAILABLE)
                        .orElseThrow(
                                () ->
                                        new InvalidWarehouseStateException(
                                                "Insufficient stock for consumption: no AVAILABLE position at cell="
                                                        + request.storageCellId()));
        if (available.quantity().value().compareTo(request.quantity().value()) < 0) {
            throw new InvalidWarehouseStateException(
                    "Insufficient stock for consumption: available="
                            + available.quantity().value()
                            + ", requested="
                            + request.quantity().value());
        }
        return available;
    }
}