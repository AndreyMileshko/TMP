package com.tmp.warehouse.application;

import com.tmp.warehouse.domain.InvalidWarehouseStateException;
import com.tmp.warehouse.domain.StockPositionDimensionalComposition;
import com.tmp.warehouse.domain.StockPositionDimensionalComposition.BarGroup;
import com.tmp.warehouse.domain.StockQuantity;
import com.tmp.warehouse.domain.WarehouseOperation;
import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import java.util.List;
import java.util.Objects;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Internal Move operation — relocates stock between cells via {@link WarehouseOperationEngine}
 * (Specification §13.1).
 *
 * <p>Flow: Move Request → Warehouse Operation (MOVE) → Warehouse Movements (source −qty, destination
 * +qty) → Stock Position updates. Does not change material, warehouse, or total quantity. Does not
 * implement Transfer / Consumption / Adjustment.
 *
 * <p>Confirmed {@code BAR_LENGTH} composition moves with the physical bars in the same transaction.
 */
@SuppressFBWarnings(
        value = "EI_EXPOSE_REP2",
        justification = "Stores injected operation engine.")
public final class WarehouseMoveService {

    private final WarehouseOperationEngine operationEngine;
    private final WarehouseDimensionalRelocationService dimensionalRelocation;
    private final TransactionTemplate transactionTemplate;

    public WarehouseMoveService(WarehouseOperationEngine operationEngine) {
        this(operationEngine, null, null);
    }

    public WarehouseMoveService(
            WarehouseOperationEngine operationEngine,
            WarehouseDimensionalRelocationService dimensionalRelocation,
            TransactionTemplate transactionTemplate) {
        this.operationEngine = Objects.requireNonNull(operationEngine, "operationEngine");
        this.dimensionalRelocation = dimensionalRelocation;
        this.transactionTemplate = transactionTemplate;
    }

    /**
     * Executes an internal move within a single warehouse.
     *
     * @return completed MOVE warehouse operation
     * @throws InvalidWarehouseStateException if warehouses differ, cells are identical, or stock is
     *     insufficient
     */
    public WarehouseOperation move(MoveRequest request) {
        Objects.requireNonNull(request, "request");
        if (!request.sourceWarehouseId().equals(request.destinationWarehouseId())) {
            throw new InvalidWarehouseStateException(
                    "Internal move requires the same warehouse: source="
                            + request.sourceWarehouseId()
                            + ", destination="
                            + request.destinationWarehouseId());
        }
        if (request.sourceCellId().equals(request.destinationCellId())) {
            throw new InvalidWarehouseStateException(
                    "Internal move requires distinct source and destination cells: cellId="
                            + request.sourceCellId());
        }
        if (transactionTemplate == null || dimensionalRelocation == null) {
            return executeMove(request, request.quantity());
        }
        WarehouseOperation completed =
                transactionTemplate.execute(status -> moveInternal(request));
        if (completed == null) {
            throw new InvalidWarehouseStateException("Warehouse move returned null");
        }
        return completed;
    }

    private WarehouseOperation moveInternal(MoveRequest request) {
        dimensionalRelocation.lockAssignedSettings(request.material());
        StockQuantity quantity =
                dimensionalRelocation.requireMoveQuantity(
                        request.material(),
                        request.sourceWarehouseId(),
                        request.sourceCellId(),
                        request.quantity(),
                        request.confirmedBarGroups());
        boolean confirmed =
                dimensionalRelocation.isBarLengthAssigned(request.material())
                        && request.hasConfirmedBarGroups();
        dimensionalRelocation.requireCompatibleDestination(
                request.material(),
                request.destinationWarehouseId(),
                request.destinationCellId(),
                confirmed);
        StockPositionDimensionalComposition sourceBefore = null;
        List<BarGroup> outgoing = List.of();
        if (confirmed) {
            sourceBefore =
                    dimensionalRelocation.requireConfirmedSource(
                            request.material(),
                            request.sourceWarehouseId(),
                            request.sourceCellId());
            outgoing = WarehouseDimensionalRelocationService.toBarGroups(request.confirmedBarGroups());
        }
        WarehouseOperation completed = executeMove(request, quantity);
        if (confirmed) {
            dimensionalRelocation.applyConfirmedMove(
                    request.material(),
                    request.sourceWarehouseId(),
                    request.sourceCellId(),
                    request.destinationCellId(),
                    outgoing,
                    sourceBefore);
        } else if (dimensionalRelocation.isBarLengthAssigned(request.material())) {
            dimensionalRelocation.applyMove(
                    request.material(),
                    request.sourceWarehouseId(),
                    request.sourceCellId(),
                    request.destinationCellId());
        }
        return completed;
    }

    private WarehouseOperation executeMove(MoveRequest request, StockQuantity quantity) {
        return operationEngine.move(
                request.material(),
                request.sourceWarehouseId(),
                request.sourceCellId(),
                request.destinationCellId(),
                quantity);
    }
}
