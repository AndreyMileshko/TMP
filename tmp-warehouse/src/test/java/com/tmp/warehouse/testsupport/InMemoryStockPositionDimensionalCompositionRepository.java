package com.tmp.warehouse.testsupport;

import com.tmp.warehouse.domain.StockPositionDimensionalComposition;
import com.tmp.warehouse.domain.StockPositionId;
import com.tmp.warehouse.domain.repository.StockPositionDimensionalCompositionRepository;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public final class InMemoryStockPositionDimensionalCompositionRepository
        implements StockPositionDimensionalCompositionRepository {

    private final Map<StockPositionId, StockPositionDimensionalComposition> store =
            new ConcurrentHashMap<>();

    @Override
    public Optional<StockPositionDimensionalComposition> findByStockPositionId(
            StockPositionId stockPositionId) {
        Objects.requireNonNull(stockPositionId, "stockPositionId");
        return Optional.ofNullable(store.get(stockPositionId));
    }

    @Override
    public void save(StockPositionDimensionalComposition composition) {
        Objects.requireNonNull(composition, "composition");
        store.put(composition.stockPositionId(), composition);
    }
}