package com.tmp.production.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tmp.production.api.ProductionQueryApi;
import com.tmp.production.application.port.DefaultWarehouseReferenceQueryAdapter;
import com.tmp.production.application.port.WarehouseReferenceQueryPort;
import com.tmp.production.domain.SourceOrderId;
import com.tmp.production.persistence.JdbcProductionReleaseRepository;
import com.tmp.production.security.ProductionPermissions;
import com.tmp.security.api.AccessDeniedException;
import com.tmp.security.api.AuthorizationService;
import com.tmp.security.api.PermissionId;
import com.tmp.warehouse.api.WarehouseReferenceQueryApi;
import com.tmp.warehouse.application.DefaultWarehouseReferenceQueryApi;
import com.tmp.warehouse.application.WarehouseDimensionalStockQueryService;
import com.tmp.warehouse.persistence.JdbcMaterialReferenceDimensionalSettingsRepository;
import com.tmp.warehouse.persistence.JdbcStockPositionDimensionalCompositionRepository;
import com.tmp.warehouse.persistence.JdbcStockPositionRepository;
import com.tmp.warehouse.persistence.JdbcWarehouseStockRepository;
import com.tmp.warehouse.domain.MaterialReference;
import com.tmp.warehouse.domain.Warehouse;
import com.tmp.warehouse.domain.WarehouseId;
import com.tmp.warehouse.persistence.JdbcMaterialReferenceRepository;
import com.tmp.warehouse.persistence.JdbcWarehouseCatalogRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@Testcontainers
class ListConsumedMaterialsPostgresIT {

    private static final Clock CLOCK =
            Clock.fixed(Instant.parse("2026-08-23T12:00:00Z"), ZoneOffset.UTC);

    @Container
    private static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>("postgres:16-alpine");

    private static JdbcTemplate jdbc;
    private JdbcProductionReleaseRepository releaseRepository;
    private WarehouseReferenceQueryPort warehouseReferences;
    private ConsumedMaterialsQueryService queryService;

    @BeforeAll
    static void migrate() {
        Flyway.configure()
                .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
                .locations("classpath:db/migration")
                .load()
                .migrate();
        DriverManagerDataSource dataSource = new DriverManagerDataSource();
        dataSource.setUrl(POSTGRES.getJdbcUrl());
        dataSource.setUsername(POSTGRES.getUsername());
        dataSource.setPassword(POSTGRES.getPassword());
        dataSource.setDriverClassName("org.postgresql.Driver");
        jdbc = new JdbcTemplate(dataSource);
    }

    @BeforeEach
    void setUp() {
        jdbc.update("DELETE FROM production.production_release_material_lines");
        jdbc.update("DELETE FROM production.production_release_item_lines");
        jdbc.update("DELETE FROM production.production_releases");
        jdbc.update("DELETE FROM warehouse.material_references");
        jdbc.update("DELETE FROM warehouse.warehouses");

        var catalogs = new JdbcWarehouseCatalogRepository(jdbc, CLOCK);
        var materials = new JdbcMaterialReferenceRepository(jdbc, CLOCK);
        catalogs.save(
                Warehouse.create(
                        WarehouseId.generate(), "WH-IT-" + UUID.randomUUID().toString().substring(0, 8), "Main"));
        WarehouseReferenceQueryApi referenceApi =
                new DefaultWarehouseReferenceQueryApi(
                        catalogs,
                        materials,
                        new WarehouseDimensionalStockQueryService(
                                materials,
                                new JdbcMaterialReferenceDimensionalSettingsRepository(jdbc, CLOCK),
                                new JdbcStockPositionRepository(
                                        new JdbcWarehouseStockRepository(jdbc, CLOCK)),
                                new JdbcStockPositionDimensionalCompositionRepository(jdbc, CLOCK)));
        warehouseReferences = new DefaultWarehouseReferenceQueryAdapter(referenceApi);
        releaseRepository = new JdbcProductionReleaseRepository(jdbc, CLOCK);
        queryService = new ConsumedMaterialsQueryService(releaseRepository, warehouseReferences);
    }

    @Test
    void emptyWhenNoPostedReleases() {
        SourceOrderId orderId = SourceOrderId.generate();
        assertTrue(queryService.listByOrder(orderId).isEmpty());
    }

    @Test
    void postedReleaseVisibleDraftIgnoredOtherOrderIsolated() {
        Fixture fixture = insertPostedRelease(
                SourceOrderId.generate(), material("MAT-A", "Name", "WHITE", "шт."), bd("3.25"));
        insertDraftRelease(fixture.orderId(), fixture.material(), bd("100"));
        insertPostedRelease(SourceOrderId.generate(), fixture.material(), bd("50"));

        List<ProductionQueryApi.ConsumedMaterialLineView> lines =
                queryService.listByOrder(fixture.orderId());
        assertEquals(1, lines.size());
        assertEquals(0, bd("3.25").compareTo(lines.getFirst().consumedQuantity()));
        assertEquals("MAT-A", lines.getFirst().article());
    }

    @Test
    void partialAndRepeatedReleasesSumWithFractionalPrecision() {
        SourceOrderId orderId = SourceOrderId.generate();
        MaterialReference material = material("101.208", "Roll", "белый", "м");
        insertPostedRelease(orderId, material, new BigDecimal("5.984000"));
        insertPostedRelease(orderId, material, new BigDecimal("1.016000"));

        List<ProductionQueryApi.ConsumedMaterialLineView> lines = queryService.listByOrder(orderId);
        assertEquals(1, lines.size());
        assertEquals(0, new BigDecimal("7.000000").compareTo(lines.getFirst().consumedQuantity()));

        List<ProductionQueryApi.ConsumedMaterialLineView> secondRead =
                queryService.listByOrder(orderId);
        assertEquals(lines, secondRead);
    }

    @Test
    void productionViewPermissionRequiredWithoutWarehouseRights() {
        Fixture fixture =
                insertPostedRelease(
                        SourceOrderId.generate(),
                        material("MAT-P", "Protected", "BLACK", "шт."),
                        BigDecimal.ONE);
        AuthorizationService productionOnly =
                new AuthorizationService() {
                    @Override
                    public boolean hasPermission(PermissionId permissionId) {
                        return ProductionPermissions.PRODUCTION_VIEW.equals(permissionId);
                    }

                    @Override
                    public void requirePermission(PermissionId permissionId) {
                        if (!hasPermission(permissionId)) {
                            throw new AccessDeniedException("denied: " + permissionId);
                        }
                    }

                    @Override
                    public Set<PermissionId> effectivePermissions() {
                        return Set.of(ProductionPermissions.PRODUCTION_VIEW);
                    }
                };

        DefaultProductionQueryApi api =
                new DefaultProductionQueryApi(
                        productionOnly,
                        Mockito.mock(ProductionOrderViewService.class),
                        Mockito.mock(CurrentMaterialAvailabilityQueryService.class),
                        Mockito.mock(ProductionHistoryService.class),
                        queryService);

        List<ProductionQueryApi.ConsumedMaterialLineView> lines =
                api.listConsumedMaterials(fixture.orderId().value());
        assertEquals(1, lines.size());

        AuthorizationService denied =
                new AuthorizationService() {
                    @Override
                    public boolean hasPermission(PermissionId permissionId) {
                        return false;
                    }

                    @Override
                    public void requirePermission(PermissionId permissionId) {
                        throw new AccessDeniedException("denied");
                    }

                    @Override
                    public Set<PermissionId> effectivePermissions() {
                        return Set.of();
                    }
                };
        DefaultProductionQueryApi deniedApi =
                new DefaultProductionQueryApi(
                        denied,
                        Mockito.mock(ProductionOrderViewService.class),
                        Mockito.mock(CurrentMaterialAvailabilityQueryService.class),
                        Mockito.mock(ProductionHistoryService.class),
                        queryService);
        assertThrows(
                AccessDeniedException.class,
                () -> deniedApi.listConsumedMaterials(fixture.orderId().value()));
    }

    private Fixture insertPostedRelease(
            SourceOrderId orderId, MaterialReference material, BigDecimal actual) {
        UUID documentId = UUID.randomUUID();
        jdbc.update(
                """
                INSERT INTO production.production_releases
                    (document_id, source_order_id, released_at, posted, created_at, updated_at)
                VALUES (?, ?, ?, TRUE, NOW(), NOW())
                """,
                documentId,
                orderId.value(),
                java.sql.Timestamp.from(Instant.parse("2026-08-23T12:00:00Z")));
        jdbc.update(
                """
                INSERT INTO production.production_release_item_lines
                    (id, document_id, source_order_item_id, specification_id, release_quantity, line_order)
                VALUES (?, ?, ?, ?, 1, 0)
                """,
                UUID.randomUUID(),
                documentId,
                UUID.randomUUID(),
                UUID.randomUUID());
        jdbc.update(
                """
                INSERT INTO production.production_release_material_lines
                    (id, document_id, material_reference_id, planned_quantity, actual_quantity,
                     planning_source, line_order)
                VALUES (?, ?, ?, ?, ?, 'SPECIFICATION', 0)
                """,
                UUID.randomUUID(),
                documentId,
                material.id().value(),
                actual,
                actual);
        return new Fixture(orderId, material);
    }

    private void insertDraftRelease(
            SourceOrderId orderId, MaterialReference material, BigDecimal actual) {
        UUID documentId = UUID.randomUUID();
        jdbc.update(
                """
                INSERT INTO production.production_releases
                    (document_id, source_order_id, released_at, posted, created_at, updated_at)
                VALUES (?, ?, ?, FALSE, NOW(), NOW())
                """,
                documentId,
                orderId.value(),
                java.sql.Timestamp.from(Instant.parse("2026-08-23T12:00:00Z")));
        jdbc.update(
                """
                INSERT INTO production.production_release_material_lines
                    (id, document_id, material_reference_id, planned_quantity, actual_quantity,
                     planning_source, line_order)
                VALUES (?, ?, ?, ?, ?, 'SPECIFICATION', 0)
                """,
                UUID.randomUUID(),
                documentId,
                material.id().value(),
                actual,
                actual);
    }

    private MaterialReference material(String article, String name, String color, String unit) {
        var materials = new JdbcMaterialReferenceRepository(jdbc, CLOCK);
        return materials.create(MaterialReference.create(article, name, color, "", unit));
    }

    private static BigDecimal bd(String value) {
        return new BigDecimal(value);
    }

    private record Fixture(SourceOrderId orderId, MaterialReference material) {}
}