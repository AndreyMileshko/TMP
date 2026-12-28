package com.tmp.warehouse.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tmp.warehouse.api.WarehouseApi.MaterialDimensionalCatalogView;
import com.tmp.warehouse.api.WarehouseApi.MaterialReferenceView;
import com.tmp.warehouse.api.WarehouseReferenceQueryApi;
import com.tmp.warehouse.api.WarehouseReferenceQueryApi.WarehouseReferenceView;
import com.tmp.warehouse.domain.MaterialReference;
import com.tmp.warehouse.domain.Warehouse;
import com.tmp.warehouse.domain.WarehouseId;
import com.tmp.warehouse.domain.BarLengthMm;
import com.tmp.warehouse.domain.WarehouseStockAccountingMethod;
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

class DefaultWarehouseReferenceQueryApiTest {

    private InMemoryWarehouseCatalogRepository warehouses;
    private InMemoryMaterialReferenceRepository materials;
    private InMemoryMaterialReferenceDimensionalSettingsRepository dimensionalSettings;
    private WarehouseReferenceQueryApi api;

    @BeforeEach
    void setUp() {
        warehouses = new InMemoryWarehouseCatalogRepository();
        materials = new InMemoryMaterialReferenceRepository();
        dimensionalSettings = new InMemoryMaterialReferenceDimensionalSettingsRepository();
        WarehouseDimensionalStockQueryService dimensionalStockQuery =
                new WarehouseDimensionalStockQueryService(
                        materials,
                        dimensionalSettings,
                        new InMemoryStockPositionRepository(),
                        new InMemoryStockPositionDimensionalCompositionRepository());
        api = new DefaultWarehouseReferenceQueryApi(warehouses, materials, dimensionalStockQuery);
    }

    @Test
    void getWarehouseReferenceReturnsExistingWithoutRbac() {
        Warehouse warehouse =
                Warehouse.of(WarehouseId.generate(), "PROD", "Production", true);
        warehouses.save(warehouse);

        Optional<WarehouseReferenceView> found =
                api.getWarehouseReference(warehouse.id().value());

        assertTrue(found.isPresent());
        assertEquals(warehouse.id().value(), found.orElseThrow().warehouseId());
        assertTrue(found.orElseThrow().active());
    }

    @Test
    void getWarehouseReferenceEmptyWhenUnknown() {
        assertTrue(api.getWarehouseReference(UUID.randomUUID()).isEmpty());
    }

    @Test
    void findProductionWarehouseReturnsNoneThenAssigned() {
        Warehouse warehouse = Warehouse.of(WarehouseId.generate(), "MAIN", "Main", true);
        warehouses.save(warehouse);
        assertTrue(api.findProductionWarehouse().isEmpty());

        warehouses.assignProductionWarehouse(warehouse.id());
        Optional<WarehouseReferenceView> found = api.findProductionWarehouse();
        assertTrue(found.isPresent());
        assertEquals(warehouse.id().value(), found.orElseThrow().warehouseId());
    }

    @Test
    void findMaterialReferencesByIdentityMatchesArticleColorUnitIgnoringSize() {
        MaterialReference matchA =
                MaterialReference.create("MAT-1", "Name A", "WHITE", "1000", "шт.");
        MaterialReference matchB =
                MaterialReference.create("MAT-1", "Name B", "WHITE", "2000", "шт.");
        MaterialReference otherColor =
                MaterialReference.create("MAT-1", "Other", "BLACK", "", "шт.");
        materials.create(matchA);
        materials.create(matchB);
        materials.create(otherColor);

        List<MaterialReferenceView> found =
                api.findMaterialReferencesByIdentity("MAT-1", "WHITE", "шт.");

        assertEquals(2, found.size());
        assertTrue(
                found.stream()
                        .map(MaterialReferenceView::materialReferenceId)
                        .toList()
                        .containsAll(List.of(matchA.id().value(), matchB.id().value())));
    }

    @Test
    void findMaterialReferencesByIdentityReturnsEmptyWhenUnresolved() {
        materials.create(MaterialReference.create("MAT-X", "X", "WHITE", "", "шт."));

        assertTrue(api.findMaterialReferencesByIdentity("MISSING", "WHITE", "шт.").isEmpty());
    }

    @Test
    void findMaterialReferencesByIdentityCanonicalizesOmUomAliases() {
        MaterialReference match =
                MaterialReference.create("MAT-001", "Name", "White", "", "шт.");
        materials.create(match);

        List<MaterialReferenceView> found =
                api.findMaterialReferencesByIdentity("MAT-001", "White", "шт");

        assertEquals(1, found.size());
        assertEquals(match.id().value(), found.getFirst().materialReferenceId());

        List<MaterialReferenceView> spaced =
                api.findMaterialReferencesByIdentity("MAT-001", "White", " ШТ ");
        assertEquals(1, spaced.size());
        assertEquals(match.id().value(), spaced.getFirst().materialReferenceId());
    }

    @Test
    void findMaterialReferencesByIdentityDoesNotFuzzyMatchDifferentUnits() {
        materials.create(MaterialReference.create("MAT-001", "Name", "White", "", "шт."));

        assertTrue(api.findMaterialReferencesByIdentity("MAT-001", "White", "м").isEmpty());
    }

    @Test
    void getMaterialReferencesByIdsReturnsBatchWithoutRbac() {
        MaterialReference first =
                MaterialReference.create("MAT-A", "Name A", "WHITE", "", "шт.");
        MaterialReference second =
                MaterialReference.create("MAT-B", "Name B", "BLACK", "1000", "м");
        materials.create(first);
        materials.create(second);

        var found =
                api.getMaterialReferencesByIds(
                        List.of(first.id().value(), second.id().value(), UUID.randomUUID()));

        assertEquals(2, found.size());
        assertEquals("MAT-A", found.get(first.id().value()).article());
        assertEquals("MAT-B", found.get(second.id().value()).article());
    }

    @Test
    void getMaterialDimensionalCatalogReturnsEmptyMethodWhenUnassigned() {
        MaterialReference material =
                MaterialReference.create("DIM-1", "Dim", "WHITE", "70", "м.");
        materials.create(material);

        MaterialDimensionalCatalogView catalog =
                api.getMaterialDimensionalCatalog(material.id().value());

        assertTrue(catalog.accountingMethod().isEmpty());
        assertTrue(catalog.standardBarLengthsMm().isEmpty());
    }

    @Test
    void getMaterialDimensionalCatalogReturnsPersistedMethodAndLengths() {
        MaterialReference material =
                MaterialReference.create("DIM-2", "Dim 2", "WHITE", "70", "м.");
        materials.create(material);
        dimensionalSettings.saveAccountingMethod(
                material.id(), WarehouseStockAccountingMethod.METER_ONLY);
        dimensionalSettings.addStandardBarLength(material.id(), BarLengthMm.ofMillimeters(6000));
        dimensionalSettings.addStandardBarLength(material.id(), BarLengthMm.ofMillimeters(6500));

        MaterialDimensionalCatalogView catalog =
                api.getMaterialDimensionalCatalog(material.id().value());

        assertEquals(Optional.of("METER_ONLY"), catalog.accountingMethod());
        assertEquals(
                List.of(BigDecimal.valueOf(6000), BigDecimal.valueOf(6500)),
                catalog.standardBarLengthsMm());
    }
}
