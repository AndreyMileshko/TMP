package com.tmp.warehouse.application;

import com.tmp.warehouse.domain.BarLengthMm;
import com.tmp.warehouse.domain.InvalidWarehouseStateException;
import com.tmp.warehouse.domain.MaterialReference;
import com.tmp.warehouse.domain.MaterialReferenceId;
import com.tmp.warehouse.domain.StockPosition;
import com.tmp.warehouse.domain.StockPositionDimensionalComposition;
import com.tmp.warehouse.domain.StockPositionDimensionalComposition.BarGroup;
import com.tmp.warehouse.domain.StockQuantity;
import com.tmp.warehouse.domain.StockState;
import com.tmp.warehouse.domain.WarehouseOperation;
import com.tmp.warehouse.domain.WarehouseOperationType;
import com.tmp.warehouse.domain.WarehouseStockAccountingMethod;
import com.tmp.warehouse.domain.repository.MaterialReferenceDimensionalSettingsRepository;
import com.tmp.warehouse.domain.repository.MaterialReferenceRepository;
import com.tmp.warehouse.domain.repository.StockPositionDimensionalCompositionRepository;
import com.tmp.warehouse.domain.repository.StockPositionRepository;
import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Receipt operation — increases stock via {@link WarehouseOperationEngine} (Specification §12).
 *
 * <p>Flow: Receipt Request → resolve MaterialReference (find or create) → Warehouse Operation
 * (RECEIPT) → Warehouse Movement → Stock Position. Only Receipt may create MaterialReference rows.
 *
 * <p>For assigned {@code BAR_LENGTH}, confirmed physical composition is required; meterage is
 * derived. Legacy / {@code METER_ONLY} / {@code PIECE} keep the quantitative receipt path.
 */
@SuppressFBWarnings(
        value = "EI_EXPOSE_REP2",
        justification = "Stores injected engine and repositories.")
public final class WarehouseReceiptService {

    private final WarehouseOperationEngine operationEngine;
    private final StockPositionRepository stockPositions;
    private final MaterialReferenceRepository materials;
    private final MaterialReferenceDimensionalSettingsRepository dimensionalSettings;
    private final StockPositionDimensionalCompositionRepository compositions;
    private final TransactionTemplate transactionTemplate;

    public WarehouseReceiptService(
            WarehouseOperationEngine operationEngine,
            StockPositionRepository stockPositions,
            MaterialReferenceRepository materials) {
        this(
                operationEngine,
                stockPositions,
                materials,
                UnassignedDimensionalSettings.INSTANCE,
                NoOpCompositionRepository.INSTANCE,
                null);
    }

    public WarehouseReceiptService(
            WarehouseOperationEngine operationEngine,
            StockPositionRepository stockPositions,
            MaterialReferenceRepository materials,
            MaterialReferenceDimensionalSettingsRepository dimensionalSettings,
            StockPositionDimensionalCompositionRepository compositions,
            TransactionTemplate transactionTemplate) {
        this.operationEngine = Objects.requireNonNull(operationEngine, "operationEngine");
        this.stockPositions = Objects.requireNonNull(stockPositions, "stockPositions");
        this.materials = Objects.requireNonNull(materials, "materials");
        this.dimensionalSettings =
                Objects.requireNonNull(dimensionalSettings, "dimensionalSettings");
        this.compositions = Objects.requireNonNull(compositions, "compositions");
        this.transactionTemplate = transactionTemplate;
    }

    /**
     * Executes a receipt: resolves material reference, creates a RECEIPT operation, records a
     * positive movement delta, and creates or increases the AVAILABLE stock position.
     *
     * @return completed warehouse operation
     */
    public WarehouseOperation receive(ReceiptRequest request) {
        Objects.requireNonNull(request, "request");
        if (transactionTemplate == null) {
            return receiveInternal(request);
        }
        WarehouseOperation completed =
                transactionTemplate.execute(status -> receiveInternal(request));
        if (completed == null) {
            throw new InvalidWarehouseStateException("Warehouse receipt returned null");
        }
        return completed;
    }

    /**
     * Proposes a confirmed bar composition from standard lengths and imported meterage.
     *
     * <p>Does not post a receipt and does not replace user confirmation. The current helper proposes
     * a composition only for a single standard length that divides the meterage exactly. Other
     * unambiguous combinations remain available to a later confirmation UI. Multiple standard
     * lengths, a non-integer bar count and an unassigned accounting method yield no proposal.
     */
    public Optional<List<BarGroup>> proposeConfirmedComposition(
            MaterialReferenceId materialId, StockQuantity meterage) {
        Objects.requireNonNull(materialId, "materialId");
        Objects.requireNonNull(meterage, "meterage");
        Optional<WarehouseStockAccountingMethod> method =
                dimensionalSettings.findAccountingMethod(materialId);
        if (method.isEmpty() || method.get() != WarehouseStockAccountingMethod.BAR_LENGTH) {
            return Optional.empty();
        }
        List<BarLengthMm> standardLengths = dimensionalSettings.listStandardBarLengths(materialId);
        if (standardLengths.size() != 1) {
            return Optional.empty();
        }
        BarLengthMm length = standardLengths.getFirst();
        BigDecimal oneBarMeters;
        try {
            oneBarMeters =
                    StockPositionDimensionalComposition.confirmed(
                                    com.tmp.warehouse.domain.StockPositionId.generate(),
                                    List.of(BarGroup.of(length, 1)))
                            .derivedMeterage()
                            .orElseThrow()
                            .value();
        } catch (IllegalArgumentException ex) {
            return Optional.empty();
        }
        if (oneBarMeters.signum() <= 0) {
            return Optional.empty();
        }
        BigDecimal[] division = meterage.value().divideAndRemainder(oneBarMeters);
        if (division[1].compareTo(BigDecimal.ZERO) != 0) {
            return Optional.empty();
        }
        try {
            int barCount = division[0].intValueExact();
            if (barCount <= 0) {
                return Optional.empty();
            }
            BarGroup proposed = BarGroup.of(length, barCount);
            StockPositionDimensionalComposition.confirmed(
                    com.tmp.warehouse.domain.StockPositionId.generate(), List.of(proposed));
            return Optional.of(List.of(proposed));
        } catch (ArithmeticException | IllegalArgumentException ex) {
            return Optional.empty();
        }
    }

    private WarehouseOperation receiveInternal(ReceiptRequest request) {
        MaterialReference material = resolveMaterial(request);
        dimensionalSettings.lockMaterialReference(material.id());
        Optional<WarehouseStockAccountingMethod> method =
                dimensionalSettings.findAccountingMethod(material.id());
        boolean assignedBarLength =
                method.isPresent() && method.get() == WarehouseStockAccountingMethod.BAR_LENGTH;
        if (assignedBarLength) {
            dimensionalSettings.lockAccountingSettings(material.id());
            method = dimensionalSettings.findAccountingMethod(material.id());
            assignedBarLength =
                    method.isPresent() && method.get() == WarehouseStockAccountingMethod.BAR_LENGTH;
        }
        boolean activated = dimensionalSettings.isBarLengthActivated(material.id());

        if (activated) {
            return receiveBarLength(request, material);
        }
        if (request.hasConfirmedBarGroups()) {
            if (!assignedBarLength) {
                throw new InvalidWarehouseStateException(
                        "Confirmed bar composition is accepted only for materials with assigned BAR_LENGTH");
            }
            throw new InvalidWarehouseStateException(
                    "BAR_LENGTH receipt requires activation before confirmed physical bar composition");
        }
        return receiveQuantitativeProtectingConfirmedGroups(request, material);
    }

    private WarehouseOperation receiveQuantitativeProtectingConfirmedGroups(
            ReceiptRequest request, MaterialReference material) {
        Optional<StockPosition> existing =
                stockPositions.findByNaturalKey(
                        request.warehouseId(),
                        request.storageCellId(),
                        material,
                        StockState.AVAILABLE);
        if (existing.isPresent()) {
            Optional<StockPositionDimensionalComposition> recorded =
                    compositions.findByStockPositionId(existing.get().id());
            if (recorded.isPresent() && recorded.get().isConfirmed() && !recorded.get().isConfirmedEmpty()) {
                throw new InvalidWarehouseStateException(
                        "Quantitative receipt cannot change a fully confirmed dimensional composition");
            }
        }
        StockQuantity targetQuantity = resolveTargetQuantity(request, material);
        WarehouseOperation completed = executeReceipt(material, request, targetQuantity);
        if (existing.isPresent()) {
            Optional<StockPositionDimensionalComposition> recorded =
                    compositions.findByStockPositionId(existing.get().id());
            if (recorded.isPresent() && recorded.get().hasConfirmedGroups()) {
                StockPosition persisted =
                        stockPositions
                                .findByNaturalKey(
                                        request.warehouseId(),
                                        request.storageCellId(),
                                        material,
                                        StockState.AVAILABLE)
                                .orElseThrow();
                StockPositionDimensionalComposition updated =
                        StockPositionDimensionalComposition.forQuantity(
                                persisted.id(), recorded.get().groups(), persisted.quantity());
                compositions.save(updated);
            }
        }
        return completed;
    }

    private WarehouseOperation receiveBarLength(ReceiptRequest request, MaterialReference material) {
        if (!request.hasConfirmedBarGroups()) {
            throw new InvalidWarehouseStateException(
                    "BAR_LENGTH receipt requires confirmed physical bar composition");
        }
        List<BarGroup> incoming = toBarGroups(request.confirmedBarGroups());
        StockPositionDimensionalComposition incomingComposition =
                StockPositionDimensionalComposition.confirmed(
                        com.tmp.warehouse.domain.StockPositionId.generate(), incoming);
        StockQuantity derivedReceiptMeterage =
                incomingComposition.derivedMeterage().orElseThrow();
        if (request.quantity().value().compareTo(derivedReceiptMeterage.value()) != 0) {
            throw new InvalidWarehouseStateException(
                    "Receipt quantity "
                            + request.quantity()
                            + " does not match confirmed composition meterage "
                            + derivedReceiptMeterage);
        }

        Optional<StockPosition> existing =
                stockPositions.findByNaturalKey(
                        request.warehouseId(),
                        request.storageCellId(),
                        material,
                        StockState.AVAILABLE);
        StockPositionDimensionalComposition resultingComposition;
        StockQuantity targetQuantity;
        if (existing.isEmpty()) {
            resultingComposition =
                    StockPositionDimensionalComposition.confirmed(
                            com.tmp.warehouse.domain.StockPositionId.generate(), incoming);
            targetQuantity = derivedReceiptMeterage;
        } else {
            StockPosition position = existing.get();
            Optional<StockPositionDimensionalComposition> recorded =
                    compositions.findByStockPositionId(position.id());
            if (recorded.isPresent() && recorded.get().isLengthUnknown()) {
                throw new InvalidWarehouseStateException(
                        "BAR_LENGTH receipt rejected: stock position composition is LENGTH_UNKNOWN");
            }
            if (position.quantity().value().signum() > 0 && recorded.isEmpty()) {
                throw new InvalidWarehouseStateException(
                        "BAR_LENGTH receipt rejected: stock position has quantity without confirmed dimensional composition");
            }
            if (recorded.isPresent() && recorded.get().isConfirmed()) {
                recorded.get().requireConsistentWith(position.quantity());
                resultingComposition = recorded.get().mergeConfirmedReceipt(incoming);
                targetQuantity = resultingComposition.derivedMeterage().orElseThrow();
            } else {
                resultingComposition =
                        StockPositionDimensionalComposition.confirmed(position.id(), incoming);
                targetQuantity = derivedReceiptMeterage;
            }
        }

        WarehouseOperation completed = executeReceipt(material, request, targetQuantity);
        StockPosition persisted =
                stockPositions
                        .findByNaturalKey(
                                request.warehouseId(),
                                request.storageCellId(),
                                material,
                                StockState.AVAILABLE)
                        .orElseThrow(
                                () ->
                                        new InvalidWarehouseStateException(
                                                "Stock position missing after BAR_LENGTH receipt"));
        StockPositionDimensionalComposition persistedComposition =
                StockPositionDimensionalComposition.confirmed(
                        persisted.id(), resultingComposition.groups());
        persistedComposition.requireConsistentWith(persisted.quantity());
        compositions.save(persistedComposition);
        return completed;
    }

    private WarehouseOperation executeReceipt(
            MaterialReference material, ReceiptRequest request, StockQuantity targetQuantity) {
        WarehouseOperation draft =
                operationEngine.create(
                        WarehouseOperationType.RECEIPT,
                        material,
                        request.warehouseId(),
                        request.storageCellId(),
                        StockState.AVAILABLE,
                        targetQuantity);
        return operationEngine.execute(draft.id());
    }

    private MaterialReference resolveMaterial(ReceiptRequest request) {
        return materials
                .findByNaturalKey(
                        request.article(), request.color(), request.size(), request.unitOfMeasure())
                .orElseGet(
                        () ->
                                materials.create(
                                        MaterialReference.create(
                                                request.article(),
                                                request.name(),
                                                request.color(),
                                                request.size(),
                                                request.unitOfMeasure())));
    }

    private StockQuantity resolveTargetQuantity(ReceiptRequest request, MaterialReference material) {
        Optional<StockPosition> existing =
                stockPositions.findByNaturalKey(
                        request.warehouseId(),
                        request.storageCellId(),
                        material,
                        StockState.AVAILABLE);
        if (existing.isEmpty()) {
            return request.quantity();
        }
        return StockQuantity.of(
                existing.get().quantity().value().add(request.quantity().value()));
    }

    private static List<BarGroup> toBarGroups(List<ReceiptRequest.ConfirmedBarGroup> groups) {
        List<BarGroup> converted = new ArrayList<>();
        for (ReceiptRequest.ConfirmedBarGroup group : groups) {
            converted.add(BarGroup.of(BarLengthMm.of(group.lengthMm()), group.barCount()));
        }
        return List.copyOf(converted);
    }

    private enum UnassignedDimensionalSettings
            implements MaterialReferenceDimensionalSettingsRepository {
        INSTANCE;

        @Override
        public Optional<WarehouseStockAccountingMethod> findAccountingMethod(
                MaterialReferenceId materialId) {
            return Optional.empty();
        }

        @Override
        public boolean isBarLengthActivated(MaterialReferenceId materialId) {
            return false;
        }

        @Override
        public void saveBarLengthActivated(MaterialReferenceId materialId, boolean activated) {
            throw new UnsupportedOperationException("Dimensional settings are not configured");
        }

        @Override
        public void lockMaterialReference(MaterialReferenceId materialId) {
            throw new UnsupportedOperationException("Dimensional settings are not configured");
        }

        @Override
        public void lockAccountingSettings(MaterialReferenceId materialId) {
            throw new UnsupportedOperationException("Dimensional settings are not configured");
        }

        @Override
        public void saveAccountingMethod(
                MaterialReferenceId materialId, WarehouseStockAccountingMethod method) {
            throw new UnsupportedOperationException("Dimensional settings are not configured");
        }

        @Override
        public void deleteAccountingMethod(MaterialReferenceId materialId) {
            throw new UnsupportedOperationException("Dimensional settings are not configured");
        }

        @Override
        public List<BarLengthMm> listStandardBarLengths(MaterialReferenceId materialId) {
            return List.of();
        }

        @Override
        public void addStandardBarLength(MaterialReferenceId materialId, BarLengthMm lengthMm) {
            throw new UnsupportedOperationException("Dimensional settings are not configured");
        }

        @Override
        public void replaceStandardBarLengths(
                MaterialReferenceId materialId, List<BarLengthMm> lengths) {
            throw new UnsupportedOperationException("Dimensional settings are not configured");
        }
    }

    private enum NoOpCompositionRepository implements StockPositionDimensionalCompositionRepository {
        INSTANCE;

        @Override
        public Optional<StockPositionDimensionalComposition> findByStockPositionId(
                com.tmp.warehouse.domain.StockPositionId stockPositionId) {
            return Optional.empty();
        }

        @Override
        public void save(StockPositionDimensionalComposition composition) {
            throw new UnsupportedOperationException("Dimensional composition is not configured");
        }
    }
}
