package com.tmp.warehouse.domain.repository;

import com.tmp.warehouse.domain.BarLengthMm;
import com.tmp.warehouse.domain.MaterialReferenceId;
import com.tmp.warehouse.domain.WarehouseStockAccountingMethod;
import java.util.List;
import java.util.Optional;

/**
 * Persistence for per-material dimensional catalog data owned by Warehouse (STAGE8-001A).
 *
 * <p>Does not mutate stock positions or activate {@link WarehouseStockAccountingMethod#BAR_LENGTH}
 * on live balances.
 */
public interface MaterialReferenceDimensionalSettingsRepository {

    Optional<WarehouseStockAccountingMethod> findAccountingMethod(MaterialReferenceId materialId);

    boolean isBarLengthActivated(MaterialReferenceId materialId);

    void saveBarLengthActivated(MaterialReferenceId materialId, boolean activated);

    /**
     * Locks the material reference row for serialization of accounting assignment, activation and
     * stock changes when {@link #lockAccountingSettings} has no row yet.
     */
    void lockMaterialReference(MaterialReferenceId materialId);

    /** Locks the settings row of one material for activation and concurrent stock changes. */
    void lockAccountingSettings(MaterialReferenceId materialId);

    void saveAccountingMethod(
            MaterialReferenceId materialId, WarehouseStockAccountingMethod method);

    void deleteAccountingMethod(MaterialReferenceId materialId);

    List<BarLengthMm> listStandardBarLengths(MaterialReferenceId materialId);

    void addStandardBarLength(MaterialReferenceId materialId, BarLengthMm lengthMm);

    void replaceStandardBarLengths(MaterialReferenceId materialId, List<BarLengthMm> lengths);
}