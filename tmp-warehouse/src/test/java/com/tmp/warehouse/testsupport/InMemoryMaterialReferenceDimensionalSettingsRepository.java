package com.tmp.warehouse.testsupport;

import com.tmp.warehouse.domain.BarLengthMm;
import com.tmp.warehouse.domain.MaterialReferenceId;
import com.tmp.warehouse.domain.WarehouseStockAccountingMethod;
import com.tmp.warehouse.domain.repository.MaterialReferenceDimensionalSettingsRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** In-memory dimensional catalog store for unit tests. */
public final class InMemoryMaterialReferenceDimensionalSettingsRepository
        implements MaterialReferenceDimensionalSettingsRepository {

    private final Map<MaterialReferenceId, WarehouseStockAccountingMethod> methods =
            new ConcurrentHashMap<>();
    private final Map<MaterialReferenceId, Boolean> activated = new ConcurrentHashMap<>();
    private final Map<MaterialReferenceId, List<BarLengthMm>> lengths = new ConcurrentHashMap<>();

    @Override
    public Optional<WarehouseStockAccountingMethod> findAccountingMethod(
            MaterialReferenceId materialId) {
        return Optional.ofNullable(methods.get(materialId));
    }

    @Override
    public void saveAccountingMethod(
            MaterialReferenceId materialId, WarehouseStockAccountingMethod method) {
        methods.put(materialId, method);
    }

    @Override
    public void deleteAccountingMethod(MaterialReferenceId materialId) {
        methods.remove(materialId);
        activated.remove(materialId);
    }

    @Override
    public boolean isBarLengthActivated(MaterialReferenceId materialId) {
        return methods.get(materialId) == WarehouseStockAccountingMethod.BAR_LENGTH
                && Boolean.TRUE.equals(activated.get(materialId));
    }

    @Override
    public void saveBarLengthActivated(MaterialReferenceId materialId, boolean value) {
        if (!methods.containsKey(materialId)) {
            throw new IllegalStateException("Accounting method is not assigned: " + materialId);
        }
        activated.put(materialId, value);
    }

    @Override
    public void lockMaterialReference(MaterialReferenceId materialId) {
        // in-memory tests do not need row locks
    }

    @Override
    public void lockAccountingSettings(MaterialReferenceId materialId) {
        // in-memory tests do not need row locks
    }

    @Override
    public List<BarLengthMm> listStandardBarLengths(MaterialReferenceId materialId) {
        return List.copyOf(lengths.getOrDefault(materialId, List.of()));
    }

    @Override
    public void addStandardBarLength(MaterialReferenceId materialId, BarLengthMm lengthMm) {
        lengths.compute(
                materialId,
                (id, current) -> {
                    List<BarLengthMm> next = new ArrayList<>(current == null ? List.of() : current);
                    if (next.stream().anyMatch(existing -> existing.equals(lengthMm))) {
                        throw new IllegalStateException("Duplicate standard bar length: " + lengthMm);
                    }
                    next.add(lengthMm);
                    next.sort((a, b) -> a.value().compareTo(b.value()));
                    return List.copyOf(next);
                });
    }

    @Override
    public void replaceStandardBarLengths(
            MaterialReferenceId materialId, List<BarLengthMm> replacement) {
        lengths.put(materialId, List.copyOf(replacement));
    }
}