package com.tmp.production.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tmp.production.application.port.OrderSpecificationQueryPort;
import com.tmp.production.application.port.OrderSpecificationQueryPort.ResolvedMaterialLine;
import com.tmp.production.application.port.OrderSpecificationQueryPort.ResolvedSpecification;
import com.tmp.production.application.port.WarehouseReferenceQueryPort;
import com.tmp.production.application.port.WarehouseReferenceQueryPort.MaterialReferenceEntry;
import com.tmp.production.application.port.WarehouseReferenceQueryPort.WarehouseReferenceEntry;
import com.tmp.production.domain.CuttingPlanLinks;
import com.tmp.production.domain.MaterialRequirement;
import com.tmp.production.domain.MaterialRequirementLine;
import com.tmp.production.domain.ProductionFoundation;
import com.tmp.production.domain.ProductionItemState;
import com.tmp.production.domain.ProductionQuantity;
import com.tmp.production.domain.SourceOrderId;
import com.tmp.production.domain.SourceOrderItemId;
import com.tmp.production.domain.SpecificationId;
import com.tmp.production.domain.SpecificationMaterialIdentity;
import com.tmp.production.persistence.JdbcMaterialRequirementRepository;
import com.tmp.production.persistence.JdbcOrderQuantityModeRepository;
import com.tmp.production.persistence.JdbcProductionItemStateRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.transaction.PlatformTransactionManager;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * COL-050B: Characterization of Production color string handling — aggregation identity,
 * one-off / composite literals, and PostgreSQL persistence (no production code changes).
 */
@Testcontainers
class ProductionColorStringCharacterizationIntegrationTest {

    private static final Clock CLOCK =
            Clock.fixed(Instant.parse("2026-11-30T12:00:00Z"), ZoneOffset.UTC);
    private static final Instant T0 = Instant.parse("2026-11-30T12:00:00Z");
    private static final UUID PROD_WAREHOUSE =
            UUID.fromString("00000000-0000-4000-8000-000000000022");

    private static final String ARTICLE_AGG = "COL-050B-AGG";
    private static final String ARTICLE_ONEOFF = "COL-050B-1OF";
    private static final String UNIT = "шт.";

    private static final String COLOR_RAL7016 = "RAL7016";
    private static final String COLOR_RAL7016_PIPE_30 = "RAL7016|30";
    private static final String COLOR_ral7016 = "ral7016";

    private static final String COLOR_COMPOSITE = "Белый/RAL7016|30";
    private static final String COLOR_BEZ = "Без цвета";
    private static final String COLOR_ARBITRARY = "Произвольный разовый COL-050B #7";

    @Container
    private static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>("postgres:16-alpine");

    private static DataSource dataSource;
    private static JdbcTemplate jdbc;
    private static PlatformTransactionManager txManager;

    private JdbcProductionItemStateRepository itemStates;
    private MaterialRequirementService service;
    private TrackingSpecificationQuery specificationQuery;
    private TrackingWarehouseQuery warehouseQuery;

    @BeforeAll
    static void migrate() {
        Flyway.configure()
                .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
                .locations("classpath:db/migration")
                .load()
                .migrate();
        DriverManagerDataSource ds = new DriverManagerDataSource();
        ds.setUrl(POSTGRES.getJdbcUrl());
        ds.setUsername(POSTGRES.getUsername());
        ds.setPassword(POSTGRES.getPassword());
        ds.setDriverClassName("org.postgresql.Driver");
        dataSource = ds;
        jdbc = new JdbcTemplate(dataSource);
        txManager = new DataSourceTransactionManager(dataSource);
    }

    @BeforeEach
    void setUp() {
        clearProductionAndWarehouseData();
        warehouseQuery = new TrackingWarehouseQuery();
        warehouseQuery.warehouses =
                List.of(new WarehouseReferenceEntry(PROD_WAREHOUSE, "PROD", "Production", true));
        specificationQuery = new TrackingSpecificationQuery();
        itemStates = new JdbcProductionItemStateRepository(jdbc, CLOCK);
        JdbcMaterialRequirementRepository requirementRepository =
                new JdbcMaterialRequirementRepository(jdbc, CLOCK, txManager);
        ProductionOrderViewService orderViewService = new ProductionOrderViewService(itemStates);
        service =
                new MaterialRequirementService(
                        orderViewService,
                        new ProductionFoundationQueryService(specificationQuery),
                        new ProductionDestinationWarehouse(PROD_WAREHOUSE),
                        warehouseQuery,
                        requirementRepository,
                        new JdbcOrderQuantityModeRepository(jdbc, CLOCK),
                        new MaterialRequirementCoverageService(orderViewService, requirementRepository),
                        CLOCK);
    }

    @Test
    void prepareAfterLaunchDistinctCanonicalColorsSeparateAggregationAndPersist() {
        SourceOrderId orderId = SourceOrderId.generate();
        SourceOrderItemId itemId = SourceOrderItemId.generate();
        SpecificationId specId = SpecificationId.generate();
        launchItem(orderId, itemId, specId);
        specificationQuery.byIdSpec =
                Optional.of(
                        new ResolvedSpecification(
                                specId,
                                itemId,
                                BigDecimal.ONE,
                                List.of(
                                        materialLine(ARTICLE_AGG, COLOR_RAL7016, BigDecimal.ONE),
                                        materialLine(ARTICLE_AGG, COLOR_RAL7016_PIPE_30, BigDecimal.ONE),
                                        materialLine(ARTICLE_AGG, COLOR_ral7016, BigDecimal.ONE))));

        MaterialRequirement prepared =
                service.prepareMaterialRequirement(
                        List.of(MaterialRequirementProductSelection.of(orderId, itemId)));

        assertEquals(3, prepared.lines().size());
        Set<String> colorsFromModel =
                prepared.lines().stream().map(MaterialRequirementLine::color).collect(Collectors.toSet());
        assertEquals(
                Set.of(COLOR_RAL7016, COLOR_RAL7016_PIPE_30, COLOR_ral7016), colorsFromModel);

        Set<SpecificationMaterialIdentity> identities = new HashSet<>();
        for (MaterialRequirementLine line : prepared.lines()) {
            SpecificationMaterialIdentity identity =
                    SpecificationMaterialIdentity.of(
                            line.materialCode(), line.color(), line.unitOfMeasure());
            assertTrue(identities.add(identity), "duplicate aggregation key: " + identity);
        }
        assertEquals(3, identities.size());
        assertNotEquals(COLOR_RAL7016, COLOR_RAL7016_PIPE_30);
        assertNotEquals(COLOR_RAL7016, COLOR_ral7016);
        assertTrue(COLOR_RAL7016_PIPE_30.contains("|"));

        MaterialRequirement reloaded = service.findById(prepared.requirementId()).orElseThrow();
        assertEquals(3, reloaded.lines().size());
        assertEquals(
                colorsFromModel,
                reloaded.lines().stream().map(MaterialRequirementLine::color).collect(Collectors.toSet()));

        List<String> colorsInDb =
                jdbc.queryForList(
                        """
                        SELECT color FROM production.material_requirement_lines
                        WHERE requirement_id = ?
                        """,
                        String.class,
                        prepared.requirementId().value());
        assertEquals(3, colorsInDb.size());
        assertEquals(
                Set.of(COLOR_RAL7016, COLOR_RAL7016_PIPE_30, COLOR_ral7016),
                new HashSet<>(colorsInDb));
    }

    @Test
    void oneOffAndCompositeColorsSurvivePrepareWithoutWarehouseCatalog() {
        SourceOrderId orderId = SourceOrderId.generate();
        SourceOrderItemId itemId = SourceOrderItemId.generate();
        SpecificationId specId = SpecificationId.generate();
        launchItem(orderId, itemId, specId);
        specificationQuery.byIdSpec =
                Optional.of(
                        new ResolvedSpecification(
                                specId,
                                itemId,
                                BigDecimal.ONE,
                                List.of(
                                        materialLine(ARTICLE_ONEOFF, COLOR_COMPOSITE, BigDecimal.ONE),
                                        materialLine(ARTICLE_ONEOFF + "-2", COLOR_BEZ, BigDecimal.ONE),
                                        materialLine(ARTICLE_ONEOFF + "-3", COLOR_ARBITRARY, BigDecimal.ONE))));
        warehouseQuery.materialReferences = List.of();

        MaterialRequirement prepared =
                service.prepareMaterialRequirement(
                        List.of(MaterialRequirementProductSelection.of(orderId, itemId)));

        assertEquals(3, prepared.lines().size());
        assertEquals(0, warehouseQuery.findMaterialReferencesCalls);

        assertEquals(
                Set.of(COLOR_COMPOSITE, COLOR_BEZ, COLOR_ARBITRARY),
                prepared.lines().stream().map(MaterialRequirementLine::color).collect(Collectors.toSet()));
        MaterialRequirementLine bezLine =
                prepared.lines().stream()
                        .filter(line -> COLOR_BEZ.equals(line.color()))
                        .findFirst()
                        .orElseThrow();
        assertEquals(COLOR_BEZ, bezLine.color());
        assertTrue(prepared.lines().stream().noneMatch(line -> "00".equals(line.color())));

        MaterialRequirement reloaded = service.findById(prepared.requirementId()).orElseThrow();
        assertEquals(
                Set.of(COLOR_COMPOSITE, COLOR_BEZ, COLOR_ARBITRARY),
                reloaded.lines().stream().map(MaterialRequirementLine::color).collect(Collectors.toSet()));

        List<String> colorsInDb =
                jdbc.queryForList(
                        """
                        SELECT color FROM production.material_requirement_lines
                        WHERE requirement_id = ?
                        """,
                        String.class,
                        prepared.requirementId().value());
        assertEquals(3, colorsInDb.size());
        assertTrue(colorsInDb.contains(COLOR_COMPOSITE));
        assertTrue(colorsInDb.contains(COLOR_BEZ));
        assertTrue(colorsInDb.contains(COLOR_ARBITRARY));
        assertTrue(COLOR_COMPOSITE.contains("/") && COLOR_COMPOSITE.contains("|"));
    }

    private static ResolvedMaterialLine materialLine(
            String materialCode, String color, BigDecimal quantity) {
        return new ResolvedMaterialLine(
                materialCode, materialCode, color, null, quantity, UNIT);
    }

    private void launchItem(
            SourceOrderId orderId, SourceOrderItemId itemId, SpecificationId specId) {
        ProductionFoundation foundation =
                ProductionFoundation.freeze(orderId, itemId, specId, T0);
        itemStates.save(
                ProductionItemState.launch(
                        foundation,
                        ProductionQuantity.positive(1L),
                        T0,
                        CuttingPlanLinks.empty()));
    }

    private void clearProductionAndWarehouseData() {
        jdbc.update("DELETE FROM production.material_requirement_routing_snapshot");
        jdbc.update("DELETE FROM production.material_requirement_generated_documents");
        jdbc.update("DELETE FROM production.material_requirement_line_source_items");
        jdbc.update("DELETE FROM production.material_requirement_lines");
        jdbc.update("DELETE FROM production.material_requirement_source_items");
        jdbc.update("DELETE FROM production.material_requirements");
        jdbc.update("DELETE FROM production.production_item_cutting_plan_links");
        jdbc.update("DELETE FROM production.production_item_states");
        jdbc.update("DELETE FROM warehouse.warehouse_movements");
        jdbc.update("DELETE FROM warehouse.warehouse_operations");
        jdbc.update("DELETE FROM warehouse.stock_positions");
        jdbc.update("DELETE FROM warehouse.demand_task_state");
        jdbc.update("DELETE FROM warehouse.warehouse_demand_transfer_links");
        jdbc.update("DELETE FROM warehouse.warehouse_demand_lines");
        jdbc.update("DELETE FROM warehouse.warehouse_demands");
        jdbc.update("DELETE FROM warehouse.transfer_document_lines");
        jdbc.update("DELETE FROM warehouse.transfer_document_payload");
    }

    private static final class TrackingSpecificationQuery implements OrderSpecificationQueryPort {
        Optional<ResolvedSpecification> byIdSpec = Optional.empty();

        @Override
        public Optional<ResolvedSpecification> resolveCurrentForLaunch(
                SourceOrderItemId sourceOrderItemId) {
            throw new UnsupportedOperationException("current path must not be used after launch");
        }

        @Override
        public Optional<ResolvedSpecification> resolveById(SpecificationId specificationId) {
            return byIdSpec.filter(spec -> spec.specificationId().equals(specificationId));
        }
    }

    private static final class TrackingWarehouseQuery implements WarehouseReferenceQueryPort {
        List<WarehouseReferenceEntry> warehouses = List.of();
        List<MaterialReferenceEntry> materialReferences = List.of();
        int findMaterialReferencesCalls;

        @Override
        public Optional<WarehouseReferenceEntry> getWarehouse(UUID warehouseId) {
            return warehouses.stream()
                    .filter(entry -> entry.warehouseId().equals(warehouseId))
                    .findFirst();
        }

        @Override
        public Optional<WarehouseReferenceEntry> findProductionWarehouse() {
            return Optional.empty();
        }

        @Override
        public List<MaterialReferenceEntry> findMaterialReferencesByIdentity(
                String article, String color, String unitOfMeasure) {
            findMaterialReferencesCalls++;
            String colorKey = color == null ? "" : color.trim();
            String unitKey = unitOfMeasure.trim();
            return materialReferences.stream()
                    .filter(
                            entry ->
                                    entry.article().equals(article)
                                            && entry.color().trim().equals(colorKey)
                                            && entry.unitOfMeasure().trim().equals(unitKey))
                    .toList();
        }

        @Override
        public java.util.Map<UUID, MaterialReferenceEntry> getMaterialReferencesByIds(
                java.util.Collection<UUID> materialReferenceIds) {
            if (materialReferenceIds == null || materialReferenceIds.isEmpty()) {
                return java.util.Map.of();
            }
            java.util.Map<UUID, MaterialReferenceEntry> result = new java.util.LinkedHashMap<>();
            for (UUID id : materialReferenceIds) {
                if (id == null) {
                    continue;
                }
                materialReferences.stream()
                        .filter(entry -> entry.materialReferenceId().equals(id))
                        .findFirst()
                        .ifPresent(entry -> result.put(id, entry));
            }
            return java.util.Map.copyOf(result);
        }
    }
}