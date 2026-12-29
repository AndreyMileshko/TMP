package com.tmp.warehouse.application;

import com.tmp.warehouse.api.WarehouseApi.MaterialDimensionalCatalogView;
import com.tmp.warehouse.api.WarehouseApi.StockDimensionalBarGroupView;
import com.tmp.warehouse.api.WarehouseApi.StockDimensionalCompositionStatusView;
import com.tmp.warehouse.api.WarehouseApi.StockDimensionalCompositionView;
import com.tmp.warehouse.api.WarehouseApi.StockPositionDimensionalView;
import com.tmp.warehouse.api.WarehouseApi.StockStateView;
import com.tmp.warehouse.domain.BarLengthMm;
import com.tmp.warehouse.domain.MaterialReference;
import com.tmp.warehouse.domain.MaterialReferenceId;
import com.tmp.warehouse.domain.StockPosition;
import com.tmp.warehouse.domain.StockPositionDimensionalComposition;
import com.tmp.warehouse.domain.StockPositionId;
import com.tmp.warehouse.domain.StorageCellId;
import com.tmp.warehouse.domain.WarehouseId;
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
import java.util.UUID;

/**
 * Read-only projection of material dimensional catalog and stock-position composition to public API
 * DTOs (STAGE8-001C).
 */
@SuppressFBWarnings(
        value = "EI_EXPOSE_REP2",
        justification = "Stores Spring-injected repository collaborators.")
public final class WarehouseDimensionalStockQueryService {

    private final MaterialReferenceRepository materials;
    private final MaterialReferenceDimensionalSettingsRepository dimensionalSettings;
    private final StockPositionRepository stockPositions;
    private final StockPositionDimensionalCompositionRepository compositions;

    public WarehouseDimensionalStockQueryService(
            MaterialReferenceRepository materials,
            MaterialReferenceDimensionalSettingsRepository dimensionalSettings,
            StockPositionRepository stockPositions,
            StockPositionDimensionalCompositionRepository compositions) {
        this.materials = Objects.requireNonNull(materials, "materials");
        this.dimensionalSettings =
                Objects.requireNonNull(dimensionalSettings, "dimensionalSettings");
        this.stockPositions = Objects.requireNonNull(stockPositions, "stockPositions");
        this.compositions = Objects.requireNonNull(compositions, "compositions");
    }

    public MaterialDimensionalCatalogView getMaterialDimensionalCatalog(UUID materialReferenceId) {
        Objects.requireNonNull(materialReferenceId, "materialReferenceId");
        return loadCatalog(MaterialReferenceId.of(materialReferenceId));
    }

    public MaterialDimensionalCatalogView getMaterialDimensionalCatalog(
            MaterialReferenceId materialReferenceId) {
        Objects.requireNonNull(materialReferenceId, "materialReferenceId");
        return loadCatalog(materialReferenceId);
    }

    public Optional<StockPositionDimensionalView> findStockPositionDimensionalView(
            UUID stockPositionId) {
        Objects.requireNonNull(stockPositionId, "stockPositionId");
        return stockPositions
                .findById(StockPositionId.of(stockPositionId))
                .filter(this::hasPositiveQuantity)
                .map(this::toDimensionalView);
    }

    public List<StockPositionDimensionalView> listStockPositionDimensionalViews(
            UUID materialReferenceId, UUID warehouseId, UUID storageCellId) {
        Objects.requireNonNull(materialReferenceId, "materialReferenceId");
        if (storageCellId != null && warehouseId == null) {
            throw new IllegalArgumentException(
                    "warehouseId is required when storageCellId is specified");
        }
        MaterialReference material = requireMaterial(materialReferenceId);
        List<StockPosition> positions;
        if (warehouseId == null) {
            positions = stockPositions.findByMaterial(material);
        } else {
            WarehouseId wh = WarehouseId.of(warehouseId);
            if (storageCellId == null) {
                positions =
                        stockPositions.findByMaterial(material).stream()
                                .filter(position -> position.warehouseId().equals(wh))
                                .toList();
            } else {
                StorageCellId cell = StorageCellId.of(storageCellId);
                positions =
                        stockPositions.findByMaterial(material).stream()
                                .filter(
                                        position ->
                                                position.warehouseId().equals(wh)
                                                        && position.storageCellId().equals(cell))
                                .toList();
            }
        }
        return positions.stream()
                .filter(this::hasPositiveQuantity)
                .map(this::toDimensionalView)
                .toList();
    }

    private MaterialDimensionalCatalogView loadCatalog(MaterialReferenceId materialId) {
        Optional<String> method =
                dimensionalSettings.findAccountingMethod(materialId).map(value -> value.code());
        List<BigDecimal> lengths =
                dimensionalSettings.listStandardBarLengths(materialId).stream()
                        .map(BarLengthMm::value)
                        .toList();
        boolean activated = dimensionalSettings.isBarLengthActivated(materialId);
        return new MaterialDimensionalCatalogView(method, lengths, activated);
    }

    private StockPositionDimensionalView toDimensionalView(StockPosition position) {
        MaterialDimensionalCatalogView catalog = loadCatalog(position.material().id());
        StockDimensionalCompositionView composition =
                mapComposition(
                        position,
                        compositions.findByStockPositionId(position.id()));
        return new StockPositionDimensionalView(
                position.id().value(),
                position.material().id().value(),
                position.warehouseId().value(),
                position.storageCellId().value(),
                StockStateView.valueOf(position.stockState().name()),
                position.quantity().value(),
                position.version(),
                catalog,
                composition);
    }

    private StockDimensionalCompositionView mapComposition(
            StockPosition position,
            Optional<StockPositionDimensionalComposition> recorded) {
        if (recorded.isEmpty()) {
            return legacyQuantitativeView();
        }
        StockPositionDimensionalComposition composition = recorded.get();
        if (composition.isLengthUnknown()) {
            return new StockDimensionalCompositionView(
                    StockDimensionalCompositionStatusView.LENGTH_UNKNOWN,
                    List.of(),
                    Optional.empty(),
                    Optional.empty(),
                    Optional.of(position.quantity().value()));
        }
        composition.requireConsistentWith(position.quantity());
        List<StockDimensionalBarGroupView> groups = new ArrayList<>();
        for (StockPositionDimensionalComposition.BarGroup group : composition.groups()) {
            groups.add(
                    new StockDimensionalBarGroupView(group.lengthMm().value(), group.barCount()));
        }
        StockDimensionalCompositionStatusView status =
                composition.isPartiallyConfirmed()
                        ? StockDimensionalCompositionStatusView.PARTIALLY_CONFIRMED
                        : StockDimensionalCompositionStatusView.CONFIRMED;
        return new StockDimensionalCompositionView(
                status,
                List.copyOf(groups),
                composition.derivedMeterage().map(quantity -> quantity.value()),
                composition.physicalBarCount(),
                composition.unknownMeterage(position.quantity()).map(quantity -> quantity.value()));
    }

    private static StockDimensionalCompositionView legacyQuantitativeView() {
        return new StockDimensionalCompositionView(
                StockDimensionalCompositionStatusView.NOT_RECORDED,
                List.of(),
                Optional.empty(),
                Optional.empty());
    }

    private boolean hasPositiveQuantity(StockPosition position) {
        return position.quantity().value().signum() > 0;
    }

    private MaterialReference requireMaterial(UUID materialReferenceId) {
        return materials
                .findById(MaterialReferenceId.of(materialReferenceId))
                .orElseThrow(
                        () ->
                                new IllegalArgumentException(
                                        "Material reference not found: " + materialReferenceId));
    }

}