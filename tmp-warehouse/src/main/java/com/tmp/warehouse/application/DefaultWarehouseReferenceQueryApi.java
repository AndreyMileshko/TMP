package com.tmp.warehouse.application;

import com.tmp.warehouse.api.WarehouseApi.MaterialDimensionalCatalogView;
import com.tmp.warehouse.api.WarehouseApi.MaterialReferenceView;
import com.tmp.warehouse.api.WarehouseApi.StockPositionDimensionalView;
import com.tmp.warehouse.api.WarehouseReferenceQueryApi;
import com.tmp.warehouse.domain.MaterialReference;
import com.tmp.warehouse.domain.MaterialReferenceId;
import com.tmp.warehouse.domain.UnitOfMeasure;
import com.tmp.warehouse.domain.Warehouse;
import com.tmp.warehouse.domain.WarehouseId;
import com.tmp.warehouse.domain.repository.MaterialReferenceRepository;
import com.tmp.warehouse.domain.repository.WarehouseCatalogRepository;
import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Default {@link WarehouseReferenceQueryApi}: repository reads without Warehouse user RBAC.
 *
 * <p>Caller capability owns authorization. No stock / routing / responsibility side effects.
 */
@SuppressFBWarnings(
        value = "EI_EXPOSE_REP2",
        justification = "Stores Spring-injected repository collaborators.")
public final class DefaultWarehouseReferenceQueryApi implements WarehouseReferenceQueryApi {

    private final WarehouseCatalogRepository warehouses;
    private final MaterialReferenceRepository materials;
    private final WarehouseDimensionalStockQueryService dimensionalStockQuery;

    public DefaultWarehouseReferenceQueryApi(
            WarehouseCatalogRepository warehouses,
            MaterialReferenceRepository materials,
            WarehouseDimensionalStockQueryService dimensionalStockQuery) {
        this.warehouses = Objects.requireNonNull(warehouses, "warehouses");
        this.materials = Objects.requireNonNull(materials, "materials");
        this.dimensionalStockQuery =
                Objects.requireNonNull(dimensionalStockQuery, "dimensionalStockQuery");
    }

    @Override
    public Optional<WarehouseReferenceView> getWarehouseReference(UUID warehouseId) {
        Objects.requireNonNull(warehouseId, "warehouseId");
        WarehouseId id = WarehouseId.of(warehouseId);
        return warehouses.findById(id).map(this::toView);
    }

    @Override
    public Optional<WarehouseReferenceView> findProductionWarehouse() {
        return warehouses.findProductionWarehouse().map(this::toView);
    }

    @Override
    public Map<UUID, MaterialReferenceView> getMaterialReferencesByIds(
            Collection<UUID> materialReferenceIds) {
        Objects.requireNonNull(materialReferenceIds, "materialReferenceIds");
        if (materialReferenceIds.isEmpty()) {
            return Map.of();
        }
        List<MaterialReferenceId> ids =
                materialReferenceIds.stream()
                        .filter(Objects::nonNull)
                        .distinct()
                        .map(MaterialReferenceId::of)
                        .toList();
        if (ids.isEmpty()) {
            return Map.of();
        }
        Map<UUID, MaterialReferenceView> result = new LinkedHashMap<>();
        for (MaterialReference material : materials.findByIds(ids)) {
            MaterialReferenceView view = toView(material);
            result.put(view.materialReferenceId(), view);
        }
        return Map.copyOf(result);
    }

    @Override
    public List<MaterialReferenceView> findMaterialReferencesByIdentity(
            String article, String color, String unitOfMeasure) {
        Objects.requireNonNull(article, "article");
        Objects.requireNonNull(unitOfMeasure, "unitOfMeasure");
        String articleKey = article.trim();
        String colorKey = normalizeColor(color);
        return materials.findAll().stream()
                .filter(
                        material ->
                                material.article().equals(articleKey)
                                        && normalizeColor(material.color()).equals(colorKey)
                                        && UnitOfMeasure.equalForKey(
                                                material.unitOfMeasure(), unitOfMeasure))
                .map(this::toView)
                .toList();
    }

    @Override
    public MaterialDimensionalCatalogView getMaterialDimensionalCatalog(UUID materialReferenceId) {
        return dimensionalStockQuery.getMaterialDimensionalCatalog(materialReferenceId);
    }

    @Override
    public Optional<StockPositionDimensionalView> getStockPositionDimensionalView(
            UUID stockPositionId) {
        return dimensionalStockQuery.findStockPositionDimensionalView(stockPositionId);
    }

    @Override
    public List<StockPositionDimensionalView> listStockPositionDimensionalViews(
            UUID materialReferenceId, UUID warehouseId, UUID storageCellId) {
        return dimensionalStockQuery.listStockPositionDimensionalViews(
                materialReferenceId, warehouseId, storageCellId);
    }

    private WarehouseReferenceView toView(Warehouse warehouse) {
        return new WarehouseReferenceView(
                warehouse.id().value(), warehouse.code(), warehouse.name(), warehouse.active());
    }

    private MaterialReferenceView toView(MaterialReference material) {
        return new MaterialReferenceView(
                material.id().value(),
                material.article(),
                material.name(),
                material.color(),
                material.size(),
                material.unitOfMeasure());
    }

    private static String normalizeColor(String color) {
        return color == null ? "" : color.trim();
    }
}
