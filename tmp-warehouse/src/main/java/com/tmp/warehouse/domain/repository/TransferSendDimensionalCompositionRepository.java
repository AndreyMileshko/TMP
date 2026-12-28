package com.tmp.warehouse.domain.repository;

import com.tmp.warehouse.domain.StockPositionDimensionalComposition;
import com.tmp.warehouse.domain.TransferSendDimensionalComposition;
import com.tmp.warehouse.domain.WarehouseOperationId;
import java.util.Optional;
import java.util.UUID;

/**
 * Persistence of transfer-scoped dimensional composition (STAGE8-001E).
 *
 * <p>Pending rows are staged with send allocations before POST. Outstanding rows belong to a
 * completed {@code TRANSFER_SEND} and isolate remaining bars of that transfer.
 */
public interface TransferSendDimensionalCompositionRepository {

    void savePending(UUID sendAllocationId, StockPositionDimensionalComposition composition);

    Optional<StockPositionDimensionalComposition> findPending(UUID sendAllocationId);

    void saveOutstanding(TransferSendDimensionalComposition composition);

    Optional<TransferSendDimensionalComposition> findOutstanding(WarehouseOperationId sendOperationId);

    Optional<TransferSendDimensionalComposition> findOutstandingByAllocationId(UUID sendAllocationId);
}
