package com.tmp.warehouse.testsupport;

import com.tmp.warehouse.domain.MaterialReference;
import com.tmp.warehouse.domain.StockPosition;
import com.tmp.warehouse.domain.StockPositionId;
import com.tmp.warehouse.domain.StockQuantity;
import com.tmp.warehouse.domain.StockState;
import com.tmp.warehouse.domain.StorageCellId;
import com.tmp.warehouse.domain.WarehouseId;
import com.tmp.warehouse.domain.repository.StockPositionRepository;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public final class InMemoryStockPositionRepository implements StockPositionRepository {

    private final Map<StockPositionId, StockPosition> byId = new ConcurrentHashMap<>();

    public StockPosition save(StockPosition position) {
        return create(position);
    }

    @Override
    public StockPosition create(StockPosition position) {
        byId.put(position.id(), position);
        return position;
    }

    @Override
    public Optional<StockPosition> findById(StockPositionId id) {
        return Optional.ofNullable(byId.get(id));
    }

    @Override
    public Optional<StockPosition> findByNaturalKey(
            WarehouseId warehouseId,
            StorageCellId storageCellId,
            MaterialReference material,
            StockState stockState) {
        return byId.values().stream()
                .filter(
                        position ->
                                position.warehouseId().equals(warehouseId)
                                        && position.storageCellId().equals(storageCellId)
                                        && position.material().equals(material)
                                        && position.stockState().equals(stockState))
                .findFirst();
    }

    @Override
    public List<StockPosition> findByMaterial(MaterialReference material) {
        return byId.values().stream().filter(position -> position.material().equals(material)).toList();
    }

    @Override
    public List<StockPosition> findByArticle(String article) {
        return byId.values().stream()
                .filter(position -> position.material().article().equals(article))
                .toList();
    }

    @Override
    public List<StockPosition> findByWarehouse(WarehouseId warehouseId) {
        return byId.values().stream()
                .filter(position -> position.warehouseId().equals(warehouseId))
                .toList();
    }

    @Override
    public StockPosition updateQuantity(
            StockPositionId id, StockQuantity quantity, long expectedVersion) {
        return updateQuantityAndState(id, quantity, byId.get(id).stockState(), expectedVersion);
    }

    @Override
    public StockPosition updateState(
            StockPositionId id, StockState stockState, long expectedVersion) {
        return updateQuantityAndState(id, byId.get(id).quantity(), stockState, expectedVersion);
    }

    @Override
    public StockPosition updateQuantityAndState(
            StockPositionId id,
            StockQuantity quantity,
            StockState stockState,
            long expectedVersion) {
        StockPosition current = byId.get(id);
        StockPosition updated =
                StockPosition.rehydrate(
                        id,
                        current.warehouseId(),
                        current.storageCellId(),
                        current.material(),
                        stockState,
                        quantity,
                        expectedVersion + 1);
        byId.put(id, updated);
        return updated;
    }
}