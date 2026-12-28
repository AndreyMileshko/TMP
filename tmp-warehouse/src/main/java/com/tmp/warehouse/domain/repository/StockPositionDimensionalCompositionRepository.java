package com.tmp.warehouse.domain.repository;

import com.tmp.warehouse.domain.StockPositionDimensionalComposition;
import com.tmp.warehouse.domain.StockPositionId;
import java.util.Optional;

/**
 * Persistence of dimensional composition for a stock position (STAGE8-001B).
 *
 * <p>Does not mutate {@code stock_positions.quantity} and does not activate {@code BAR_LENGTH} on
 * live balances. Query contracts belong to STAGE8-001C.
 */
public interface StockPositionDimensionalCompositionRepository {

    Optional<StockPositionDimensionalComposition> findByStockPositionId(
            StockPositionId stockPositionId);

    /**
     * Stores composition after checking consistency with the current stock quantity. Does not
     * rewrite {@code stock_positions.quantity}.
     */
    void save(StockPositionDimensionalComposition composition);
}
