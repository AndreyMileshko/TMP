package com.tmp.warehouse.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tmp.warehouse.api.WarehouseApi.MaterialDimensionalCatalogView;
import com.tmp.warehouse.api.WarehouseApi.StockDimensionalCompositionStatusView;
import com.tmp.warehouse.api.WarehouseApi.StockPositionDimensionalView;
import com.tmp.warehouse.api.WarehouseApi.StockStateView;
import com.tmp.warehouse.api.WarehouseReferenceQueryApi;
import com.tmp.warehouse.domain.BarLengthMm;
import com.tmp.warehouse.domain.MaterialReference;
import com.tmp.warehouse.domain.StockPosition;
import com.tmp.warehouse.domain.StockPositionDimensionalComposition;
import com.tmp.warehouse.domain.StockPositionDimensionalComposition.BarGroup;
import com.tmp.warehouse.domain.StockPositionId;
import com.tmp.warehouse.domain.StockQuantity;
import com.tmp.warehouse.domain.StockState;
import com.tmp.warehouse.domain.StorageCellId;
import com.tmp.warehouse.domain.Warehouse;
import com.tmp.warehouse.domain.WarehouseId;
import com.tmp.warehouse.domain.WarehouseStockAccountingMethod;
import com.tmp.warehouse.security.WarehousePermissions;
import com.tmp.warehouse.testsupport.InMemoryMaterialReferenceDimensionalSettingsRepository;
import com.tmp.warehouse.testsupport.InMemoryMaterialReferenceRepository;
import com.tmp.warehouse.testsupport.InMemoryStockPositionDimensionalCompositionRepository;
import com.tmp.warehouse.testsupport.InMemoryStockPositionRepository;
import com.tmp.warehouse.testsupport.InMemoryWarehouseCatalogRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class WarehouseDimensionalPublicQueryTest {

    private InMemoryWarehouseCatalogRepository warehouses;
    private InMemoryMaterialReferenceRepository materials;
    private InMemoryStockPositionRepository stockPositions;
    private InMemoryMaterialReferenceDimensionalSettingsRepository dimensionalSettings;
    private InMemoryStockPositionDimensionalCompositionRepository compositions;
    private WarehouseDimensionalStockQueryService dimensionalStockQuery;
    private WarehouseReferenceQueryApi referenceApi;

    private WarehouseId warehouseId;
    private StorageCellId cellId;

    @BeforeEach
    void setUp() {
        warehouses = new InMemoryWarehouseCatalogRepository();
        materials = new InMemoryMaterialReferenceRepository();
        stockPositions = new InMemoryStockPositionRepository();
        dimensionalSettings = new InMemoryMaterialReferenceDimensionalSettingsRepository();
        compositions = new InMemoryStockPositionDimensionalCompositionRepository();
        dimensionalStockQuery =
                new WarehouseDimensionalStockQueryService(
                        materials, dimensionalSettings, stockPositions, compositions);
        referenceApi =
                new DefaultWarehouseReferenceQueryApi(
                        warehouses, materials, dimensionalStockQuery);
        Warehouse warehouse = Warehouse.of(WarehouseId.generate(), "WH1", "Warehouse 1", true);
        warehouses.save(warehouse);
        warehouseId = warehouse.id();
        cellId = StorageCellId.generate();
    }

    @Test
    void legacyMaterialWithoutAssignedAccountingMethod() {
        MaterialReference material = material("LEG-1", "м.");
        MaterialDimensionalCatalogView catalog =
                referenceApi.getMaterialDimensionalCatalog(material.id().value());
        assertTrue(catalog.accountingMethod().isEmpty());
        assertTrue(catalog.standardBarLengthsMm().isEmpty());

        StockPosition position = stock(material, bd("12.5"));
        StockPositionDimensionalView view =
                referenceApi.getStockPositionDimensionalView(position.id().value()).orElseThrow();

        assertEquals(StockDimensionalCompositionStatusView.NOT_RECORDED, view.composition().status());
        assertTrue(view.composition().barGroups().isEmpty());
        assertTrue(view.composition().derivedQuantityMeters().isEmpty());
        assertTrue(view.composition().physicalBarCount().isEmpty());
    }

    @Test
    void meterOnlyAndPieceCatalogsDoNotInventComposition() {
        MaterialReference meter = material("MTR-1", "м");
        dimensionalSettings.saveAccountingMethod(meter.id(), WarehouseStockAccountingMethod.METER_ONLY);
        StockPosition position = stock(meter, bd("8"));
        StockPositionDimensionalView view =
                referenceApi.getStockPositionDimensionalView(position.id().value()).orElseThrow();
        assertEquals(Optional.of("METER_ONLY"), view.materialCatalog().accountingMethod());
        assertEquals(StockDimensionalCompositionStatusView.NOT_RECORDED, view.composition().status());

        MaterialReference piece = material("PCS-1", "шт.");
        dimensionalSettings.saveAccountingMethod(piece.id(), WarehouseStockAccountingMethod.PIECE);
        stock(piece, bd("4"));
        assertEquals(
                Optional.of("PIECE"),
                referenceApi
                        .getMaterialDimensionalCatalog(piece.id().value())
                        .accountingMethod());
    }

    @Test
    void barLengthStandardLengthsDoNotAppearAsFactualComposition() {
        MaterialReference material = material("BAR-1", "м.");
        dimensionalSettings.saveAccountingMethod(material.id(), WarehouseStockAccountingMethod.BAR_LENGTH);
        dimensionalSettings.addStandardBarLength(material.id(), BarLengthMm.ofMillimeters(6000));
        dimensionalSettings.addStandardBarLength(material.id(), BarLengthMm.ofMillimeters(6500));

        StockPosition position = stock(material, bd("12"));
        StockPositionDimensionalView view =
                referenceApi.getStockPositionDimensionalView(position.id().value()).orElseThrow();

        assertEquals(2, view.materialCatalog().standardBarLengthsMm().size());
        assertTrue(view.composition().barGroups().isEmpty());
        assertEquals(StockDimensionalCompositionStatusView.NOT_RECORDED, view.composition().status());
    }

    @Test
    void confirmedCompositionWithMultipleGroupsAndDerivedMeterage() {
        MaterialReference material = material("BAR-2", "м.");
        dimensionalSettings.saveAccountingMethod(material.id(), WarehouseStockAccountingMethod.BAR_LENGTH);
        StockPosition position = stock(material, bd("31.5"));
        compositions.save(
                StockPositionDimensionalComposition.confirmed(
                        position.id(),
                        List.of(
                                BarGroup.of(BarLengthMm.ofMillimeters(6000), 2),
                                BarGroup.of(BarLengthMm.ofMillimeters(6500), 3))));

        StockPositionDimensionalView view =
                referenceApi.getStockPositionDimensionalView(position.id().value()).orElseThrow();

        assertEquals(StockDimensionalCompositionStatusView.CONFIRMED, view.composition().status());
        assertEquals(2, view.composition().barGroups().size());
        assertEquals(new BigDecimal("6000"), view.composition().barGroups().get(0).lengthMm());
        assertEquals(2, view.composition().barGroups().get(0).barCount());
        assertEquals(bd("31.500000"), view.composition().derivedQuantityMeters().orElseThrow());
        assertEquals(Optional.of(5), view.composition().physicalBarCount());
    }

    @Test
    void lengthUnknownDoesNotExposeBarsOrDerivedMeterage() {
        MaterialReference material = material("UNK-1", "м.");
        StockPosition position = stock(material, bd("10"));
        compositions.save(StockPositionDimensionalComposition.lengthUnknown(position.id()));

        StockPositionDimensionalView view =
                referenceApi.getStockPositionDimensionalView(position.id().value()).orElseThrow();

        assertEquals(StockDimensionalCompositionStatusView.LENGTH_UNKNOWN, view.composition().status());
        assertTrue(view.composition().barGroups().isEmpty());
        assertTrue(view.composition().derivedQuantityMeters().isEmpty());
        assertTrue(view.composition().physicalBarCount().isEmpty());
        assertEquals(bd("10"), view.quantity());
    }

    @Test
    void confirmedEmptyCompositionOmittedForNonPositiveStockPosition() {
        StockPositionId positionId = StockPositionId.generate();
        compositions.save(StockPositionDimensionalComposition.confirmedEmpty(positionId));
        assertTrue(referenceApi.getStockPositionDimensionalView(positionId.value()).isEmpty());
    }

    @Test
    void confirmedEmptyWithZeroMeterageOnPositiveStockRejectedOnRead() {
        MaterialReference material = material("EMP-2", "м.");
        StockPosition position = stock(material, bd("1"));
        compositions.save(StockPositionDimensionalComposition.confirmedEmpty(position.id()));
        assertThrows(
                IllegalArgumentException.class,
                () -> referenceApi.getStockPositionDimensionalView(position.id().value()));
    }

    @Test
    void confirmedCompositionMismatchRejectedOnRead() {
        MaterialReference material = material("BAD-1", "м.");
        StockPosition position = stock(material, bd("6"));
        compositions.save(
                StockPositionDimensionalComposition.confirmed(
                        position.id(), List.of(BarGroup.of(BarLengthMm.ofMillimeters(6000), 2))));

        assertThrows(
                IllegalArgumentException.class,
                () -> referenceApi.getStockPositionDimensionalView(position.id().value()));
    }

    @Test
    void fractionalLengthsPreservedInPublicDto() {
        MaterialReference material = material("FRAC-1", "м.");
        StockPosition position = stock(material, new BigDecimal("12.00025"));
        compositions.save(
                StockPositionDimensionalComposition.confirmed(
                        position.id(),
                        List.of(BarGroup.of(BarLengthMm.of(new BigDecimal("6000.125")), 2))));

        StockPositionDimensionalView view =
                referenceApi.getStockPositionDimensionalView(position.id().value()).orElseThrow();

        assertEquals(new BigDecimal("6000.125"), view.composition().barGroups().getFirst().lengthMm());
        assertEquals(
                0,
                new BigDecimal("12.00025")
                        .compareTo(view.composition().derivedQuantityMeters().orElseThrow()));
    }

    @Test
    void stockPositionsAreIsolatedByWarehouseCellAndState() {
        MaterialReference material = material("ISO-1", "м.");
        Warehouse otherWarehouse = Warehouse.of(WarehouseId.generate(), "WH2", "Warehouse 2", true);
        warehouses.save(otherWarehouse);
        StorageCellId otherCell = StorageCellId.generate();

        StockPosition available = stock(material, bd("6"), warehouseId, cellId, StockState.AVAILABLE);
        StockPosition blocked =
                stock(material, bd("6.5"), warehouseId, cellId, StockState.BLOCKED);
        StockPosition otherWarehousePosition =
                stock(material, bd("6"), otherWarehouse.id(), otherCell, StockState.AVAILABLE);

        compositions.save(
                StockPositionDimensionalComposition.confirmed(
                        available.id(),
                        List.of(BarGroup.of(BarLengthMm.ofMillimeters(6000), 1))));
        compositions.save(
                StockPositionDimensionalComposition.confirmed(
                        blocked.id(),
                        List.of(BarGroup.of(BarLengthMm.ofMillimeters(6500), 1))));
        compositions.save(
                StockPositionDimensionalComposition.confirmed(
                        otherWarehousePosition.id(),
                        List.of(BarGroup.of(BarLengthMm.ofMillimeters(7000), 1))));

        List<StockPositionDimensionalView> scoped =
                referenceApi.listStockPositionDimensionalViews(
                        material.id().value(), warehouseId.value(), cellId.value());

        assertEquals(2, scoped.size());
        assertTrue(
                scoped.stream()
                        .anyMatch(
                                view ->
                                        view.stockPositionId().equals(available.id().value())
                                                && view.stockState() == StockStateView.AVAILABLE
                                                && view.composition()
                                                                .barGroups()
                                                                .getFirst()
                                                                .lengthMm()
                                                        .equals(new BigDecimal("6000"))));
        assertTrue(
                scoped.stream()
                        .anyMatch(view -> view.stockState() == StockStateView.BLOCKED));
    }

    @Test
    void unknownMaterialReferenceFailsForScopedList() {
        assertThrows(
                IllegalArgumentException.class,
                () -> referenceApi.listStockPositionDimensionalViews(UUID.randomUUID(), null, null));
    }

    @Test
    void readOnlyDoesNotPersistCatalogOrComposition() {
        MaterialReference material = material("RO-1", "м.");
        int settingsBefore = dimensionalSettings.listStandardBarLengths(material.id()).size();
        referenceApi.getMaterialDimensionalCatalog(material.id().value());
        StockPosition position = stock(material, bd("3"));
        referenceApi.getStockPositionDimensionalView(position.id().value());
        assertEquals(settingsBefore, dimensionalSettings.listStandardBarLengths(material.id()).size());
        assertTrue(compositions.findByStockPositionId(position.id()).isEmpty());
    }

    private MaterialReference material(String article, String uom) {
        MaterialReference material =
                MaterialReference.create(article, article + " name", "WHITE", "70", uom);
        materials.create(material);
        return material;
    }

    private StockPosition stock(MaterialReference material, BigDecimal quantity) {
        return stock(material, quantity, warehouseId, cellId, StockState.AVAILABLE);
    }

    private StockPosition stock(
            MaterialReference material,
            BigDecimal quantity,
            WarehouseId wh,
            StorageCellId cell,
            StockState state) {
        StockPosition position =
                StockPosition.of(wh, cell, material, state, StockQuantity.of(quantity));
        stockPositions.save(position);
        return position;
    }

    private static BigDecimal bd(String value) {
        return new BigDecimal(value);
    }

}