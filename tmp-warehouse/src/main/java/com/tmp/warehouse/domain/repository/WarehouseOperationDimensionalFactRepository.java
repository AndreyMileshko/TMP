package com.tmp.warehouse.domain.repository;

import com.tmp.warehouse.domain.WarehouseOperationDimensionalFact;
import com.tmp.warehouse.domain.WarehouseOperationId;
import java.util.Optional;

/** Persists immutable dimensional facts of completed warehouse operations. */
public interface WarehouseOperationDimensionalFactRepository {

    void save(WarehouseOperationDimensionalFact fact);

    Optional<WarehouseOperationDimensionalFact> findByOperationId(WarehouseOperationId operationId);
}