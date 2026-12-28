package com.tmp.warehouse.api;

import com.tmp.warehouse.api.WarehouseApi.MaterialDimensionalCatalogView;
import com.tmp.warehouse.api.WarehouseApi.MaterialReferenceView;
import com.tmp.warehouse.api.WarehouseApi.StockPositionDimensionalView;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Warehouse-owned cross-capability reference reads for trusted backend callers (Stage 3.5.9
 * corrective).
 *
 * <p>Read-only: no stock mutation, no source routing, no Transfer Document / task creation, no
 * WarehouseResponsibility filter. Does not replace user-facing {@link WarehouseQueryApi} catalogue
 * methods — those retain Warehouse permission guards. Caller use-case owns user-facing
 * authorization.
 */
public interface WarehouseReferenceQueryApi {

    /**
     * Returns the warehouse reference for a known id, or empty if it does not exist.
     *
     * <p>No RBAC check. Does not expose the full warehouse catalogue.
     */
    Optional<WarehouseReferenceView> getWarehouseReference(UUID warehouseId);

    /**
     * Returns the warehouse marked as Production destination, if any. Empty means none assigned
     * (valid system state — no hidden MAIN/SECOND fallback).
     *
     * <p>No RBAC check. Caller capability owns authorization.
     */
    Optional<WarehouseReferenceView> findProductionWarehouse();

    /**
     * Material references matching Spec→Warehouse identity ({@code article + color +
     * unitOfMeasure}). Size is not part of Spec matching. Returns 0..N candidates for caller
     * fail-closed resolution (exact / unresolved / ambiguous). Does not create Material→Warehouse
     * bindings.
     */
    List<MaterialReferenceView> findMaterialReferencesByIdentity(
            String article, String color, String unitOfMeasure);

    /**
     * Batch lookup of material references by primary key. Missing ids are omitted (caller
     * fail-closed). No RBAC check.
     */
    Map<UUID, MaterialReferenceView> getMaterialReferencesByIds(
            Collection<UUID> materialReferenceIds);

    /**
     * Read-only dimensional catalog for a material: manually assigned stock accounting method (empty
     * when not assigned) and configured standard bar lengths in millimetres. Does not mutate stock.
     */
    MaterialDimensionalCatalogView getMaterialDimensionalCatalog(UUID materialReferenceId);

    /**
     * Read-only dimensional snapshot for one positive stock position. Empty when the position does
     * not exist or quantity is not positive. No RBAC check.
     */
    Optional<StockPositionDimensionalView> getStockPositionDimensionalView(UUID stockPositionId);

    /**
     * Lists positive stock positions with dimensional data for one material. Optional {@code
     * warehouseId} / {@code storageCellId} narrow the scope. Does not mutate stock. No RBAC check.
     */
    List<StockPositionDimensionalView> listStockPositionDimensionalViews(
            UUID materialReferenceId, UUID warehouseId, UUID storageCellId);

    /** Minimal warehouse identity snapshot for destination validation. */
    record WarehouseReferenceView(UUID warehouseId, String code, String name, boolean active) {

        public WarehouseReferenceView {
            Objects.requireNonNull(warehouseId, "warehouseId");
            Objects.requireNonNull(code, "code");
            Objects.requireNonNull(name, "name");
        }
    }
}
