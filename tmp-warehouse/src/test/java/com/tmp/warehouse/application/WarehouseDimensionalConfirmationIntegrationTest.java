package com.tmp.warehouse.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tmp.security.api.AccessDeniedException;
import com.tmp.security.api.AuthenticationService;
import com.tmp.security.api.AuthorizationService;
import com.tmp.security.api.Login;
import com.tmp.security.api.PermissionId;
import com.tmp.security.api.SessionId;
import com.tmp.security.api.SessionSummary;
import com.tmp.security.api.UserId;
import com.tmp.warehouse.api.WarehouseApi.ReceiptBarGroup;
import com.tmp.warehouse.domain.BarLengthMm;
import com.tmp.warehouse.domain.InvalidWarehouseStateException;
import com.tmp.warehouse.domain.MaterialReference;
import com.tmp.warehouse.domain.StockPosition;
import com.tmp.warehouse.domain.StockPositionDimensionalComposition;
import com.tmp.warehouse.domain.StockQuantity;
import com.tmp.warehouse.domain.StockState;
import com.tmp.warehouse.domain.StorageCell;
import com.tmp.warehouse.domain.StorageCellId;
import com.tmp.warehouse.domain.Warehouse;
import com.tmp.warehouse.domain.WarehouseId;
import com.tmp.warehouse.domain.WarehouseStockAccountingMethod;
import com.tmp.warehouse.domain.repository.MaterialReferenceDimensionalSettingsRepository;
import com.tmp.warehouse.domain.repository.MaterialReferenceRepository;
import com.tmp.warehouse.domain.repository.StockPositionDimensionalCompositionRepository;
import com.tmp.warehouse.domain.repository.StockPositionRepository;
import com.tmp.warehouse.persistence.JdbcDimensionalAccountingAuditRepository;
import com.tmp.warehouse.persistence.JdbcMaterialReferenceDimensionalSettingsRepository;
import com.tmp.warehouse.persistence.JdbcMaterialReferenceRepository;
import com.tmp.warehouse.persistence.JdbcStockPositionDimensionalCompositionRepository;
import com.tmp.warehouse.persistence.JdbcStockPositionRepository;
import com.tmp.warehouse.persistence.JdbcWarehouseCatalogRepository;
import com.tmp.warehouse.persistence.JdbcWarehouseMovementRepository;
import com.tmp.warehouse.persistence.JdbcWarehouseOperationRepository;
import com.tmp.warehouse.persistence.JdbcWarehouseStockRepository;
import com.tmp.warehouse.security.WarehousePermissions;
import com.tmp.warehouse.testsupport.UnauthenticatedAuthenticationService;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@Testcontainers
class WarehouseDimensionalConfirmationIntegrationTest {

    private static final Clock CLOCK =
            Clock.fixed(Instant.parse("2026-12-28T16:00:00Z"), ZoneOffset.UTC);
    private static final UUID USER_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");

    @Container
    private static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>("postgres:16-alpine");

    private static DataSource dataSource;
    private static JdbcTemplate jdbc;

    private MaterialReferenceRepository materials;
    private StockPositionRepository stockPositions;
    private MaterialReferenceDimensionalSettingsRepository dimensionalSettings;
    private StockPositionDimensionalCompositionRepository compositions;
    private WarehouseReceiptService receipts;
    private JdbcWarehouseCatalogRepository catalog;
    private WarehouseDimensionalConfirmationService service;

    @BeforeAll
    static void migrate() {
        DriverManagerDataSource ds = new DriverManagerDataSource();
        ds.setUrl(POSTGRES.getJdbcUrl());
        ds.setUsername(POSTGRES.getUsername());
        ds.setPassword(POSTGRES.getPassword());
        ds.setDriverClassName("org.postgresql.Driver");
        dataSource = ds;
        jdbc = new JdbcTemplate(dataSource);
        Flyway.configure().dataSource(dataSource).locations("classpath:db/migration").load().migrate();
    }

    @BeforeEach
    void setUp() {
        jdbc.update("DELETE FROM warehouse.dimensional_composition_confirmation_groups");
        jdbc.update("DELETE FROM warehouse.dimensional_composition_confirmations");
        jdbc.update("DELETE FROM warehouse.bar_length_activations");
        jdbc.update("DELETE FROM warehouse.stock_position_bar_groups");
        jdbc.update("DELETE FROM warehouse.stock_position_dimensional_compositions");
        jdbc.update("DELETE FROM warehouse.warehouse_movements");
        jdbc.update("DELETE FROM warehouse.warehouse_operations");
        jdbc.update("DELETE FROM warehouse.stock_positions");
        jdbc.update("DELETE FROM warehouse.material_reference_standard_lengths");
        jdbc.update("DELETE FROM warehouse.material_reference_accounting_settings");
        jdbc.update("DELETE FROM warehouse.storage_cells");
        jdbc.update("DELETE FROM warehouse.warehouses");
        jdbc.update("DELETE FROM warehouse.material_references");

        JdbcWarehouseStockRepository stockJdbc = new JdbcWarehouseStockRepository(jdbc, CLOCK);
        materials = new JdbcMaterialReferenceRepository(jdbc, CLOCK);
        catalog = new JdbcWarehouseCatalogRepository(jdbc, CLOCK);
        stockPositions = new JdbcStockPositionRepository(stockJdbc);
        dimensionalSettings = new JdbcMaterialReferenceDimensionalSettingsRepository(jdbc, CLOCK);
        compositions = new JdbcStockPositionDimensionalCompositionRepository(jdbc, CLOCK);
        TransactionTemplate tx = new TransactionTemplate(new DataSourceTransactionManager(dataSource));
        WarehouseOperationEngine engine =
                new WarehouseOperationEngine(
                        new JdbcWarehouseOperationRepository(stockJdbc, CLOCK),
                        stockPositions,
                        new JdbcWarehouseMovementRepository(jdbc),
                        tx,
                        CLOCK,
                        UnauthenticatedAuthenticationService.INSTANCE);
        receipts =
                new WarehouseReceiptService(
                        engine, stockPositions, materials, dimensionalSettings, compositions, tx);
        service =
                confirmationService(
                        Set.of(
                                WarehousePermissions.WAREHOUSE_VIEW,
                                WarehousePermissions.WAREHOUSE_INVENTORY,
                                WarehousePermissions.WAREHOUSE_MATERIAL_SETTINGS_UPDATE,
                                WarehousePermissions.WAREHOUSE_RECEIPT));
    }

    @Test
    void proposalDoesNotWriteComposition() {
        Fixture fx = stock("PROP", "30.000000");
        assign(fx.material);
        dimensionalSettings.addStandardBarLength(fx.material.id(), BarLengthMm.of(new BigDecimal("6000")));
        Optional<List<ReceiptBarGroup>> proposal = service.proposeComposition(fx.positionId());
        assertTrue(proposal.isPresent());
        assertEquals(5, proposal.get().getFirst().barCount());
        assertTrue(compositions.findByStockPositionId(fx.position.id()).isEmpty());
        assertEquals(0, position(fx).quantity().value().compareTo(new BigDecimal("30.000000")));
    }

    @Test
    void fullAndPartialConfirmationControlScenarios() {
        Fixture full = stock("FULL", "29.500000");
        assign(full.material);
        confirmCurrent(
                full,
                List.of(group("6000", 2), group("6500", 1), group("5500", 2)));
        StockPositionDimensionalComposition confirmed =
                compositions.findByStockPositionId(full.position.id()).orElseThrow();
        assertTrue(confirmed.isConfirmed());
        assertEquals(5, confirmed.physicalBarCount().orElseThrow());
        assertEquals(0, position(full).quantity().value().compareTo(new BigDecimal("29.500000")));
        assertEquals(full.material.id(), position(full).material().id());

        Fixture partial = stock("PART", "29.500000");
        assign(partial.material);
        confirmCurrent(partial, List.of(group("6000", 3)));
        StockPositionDimensionalComposition mixed =
                compositions.findByStockPositionId(partial.position.id()).orElseThrow();
        assertTrue(mixed.isPartiallyConfirmed());
        assertEquals(
                0, mixed.derivedMeterage().orElseThrow().value().compareTo(new BigDecimal("18.000000")));
        assertEquals(
                0,
                mixed.unknownMeterage(position(partial).quantity())
                        .orElseThrow()
                        .value()
                        .compareTo(new BigDecimal("11.500000")));
        confirmCurrent(partial, List.of(group("6500", 1), group("5000", 1)));
        assertTrue(compositions.findByStockPositionId(partial.position.id()).orElseThrow().isConfirmed());
        StockPosition partialSnapshot = position(partial);
        assertThrows(
                InvalidWarehouseStateException.class,
                () ->
                        service.confirmComposition(
                                partial.positionId(),
                                List.of(group("6000", 3)),
                                partialSnapshot.quantity().value(),
                                partialSnapshot.version()));
    }

    @Test
    void assignmentDoesNotActivateAndQuantitativeReceiptStillWorks() {
        Fixture fx = fixture("ASSIGN", "м.");
        service.assignAccountingMethod(fx.material.id().value(), "BAR_LENGTH");
        assertFalse(dimensionalSettings.isBarLengthActivated(fx.material.id()));
        receipts.receive(
                new ReceiptRequest(
                        fx.article,
                        fx.article,
                        "",
                        "",
                        "м.",
                        StockQuantity.of(new BigDecimal("12.000000")),
                        fx.warehouseId,
                        fx.cellId));
        assertEquals(0, position(fx).quantity().value().compareTo(new BigDecimal("12.000000")));
        assertTrue(compositions.findByStockPositionId(position(fx).id()).isEmpty());
    }

    @Test
    void activationGuardsAndSuccess() {
        Fixture fx = stock("ACT", "12.000000");
        assign(fx.material);
        assertThrows(
                InvalidWarehouseStateException.class,
                () -> service.activateBarLength(fx.material.id().value()));
        confirmCurrent(fx, List.of(group("6000", 2)));
        service.activateBarLength(fx.material.id().value());
        assertTrue(dimensionalSettings.isBarLengthActivated(fx.material.id()));
        assertThrows(
                InvalidWarehouseStateException.class,
                () ->
                        receipts.receive(
                                new ReceiptRequest(
                                        fx.article,
                                        fx.article,
                                        "",
                                        "",
                                        "м.",
                                        StockQuantity.of(new BigDecimal("6.000000")),
                                        fx.warehouseId,
                                        fx.cellId)));
        receipts.receive(
                new ReceiptRequest(
                        fx.article,
                        fx.article,
                        "",
                        "",
                        "м.",
                        StockQuantity.of(new BigDecimal("6.000000")),
                        fx.warehouseId,
                        fx.cellId,
                        List.of(new ReceiptRequest.ConfirmedBarGroup(new BigDecimal("6000"), 1))));
        assertEquals(0, position(fx).quantity().value().compareTo(new BigDecimal("18.000000")));
        Integer movements =
                jdbc.queryForObject("SELECT COUNT(*) FROM warehouse.warehouse_movements", Integer.class);
        assertEquals(1, movements);
        Integer confirmations =
                jdbc.queryForObject(
                        "SELECT COUNT(*) FROM warehouse.dimensional_composition_confirmations",
                        Integer.class);
        assertEquals(1, confirmations);
        UUID actor =
                jdbc.queryForObject(
                        "SELECT actor_user_id FROM warehouse.dimensional_composition_confirmations",
                        UUID.class);
        assertEquals(USER_ID, actor);
    }

    @Test
    void staleQuantityAndInvalidGroupsAreRejectedWithoutChangingStock() {
        Fixture fx = stock("STALE", "12.000000");
        assign(fx.material);
        BigDecimal snapshotQuantity = position(fx).quantity().value();
        long snapshotVersion = position(fx).version();
        receipts.receive(
                new ReceiptRequest(
                        fx.article,
                        fx.article,
                        "",
                        "",
                        "м.",
                        StockQuantity.of(new BigDecimal("6.000000")),
                        fx.warehouseId,
                        fx.cellId));
        assertThrows(
                InvalidWarehouseStateException.class,
                () ->
                        service.confirmComposition(
                                position(fx).id().value(),
                                List.of(group("6000", 2)),
                                snapshotQuantity,
                                snapshotVersion));
        assertThrows(
                InvalidWarehouseStateException.class,
                () ->
                        service.confirmComposition(
                                position(fx).id().value(),
                                List.of(group("6000", 0)),
                                position(fx).quantity().value(),
                                position(fx).version()));
        assertEquals(0, position(fx).quantity().value().compareTo(new BigDecimal("18.000000")));
        assertTrue(compositions.findByStockPositionId(position(fx).id()).isEmpty());
    }

    @Test
    void concurrentConfirmationsDoNotDoubleCount() throws Exception {
        Fixture fx = stock("CONC", "18.000000");
        assign(fx.material);
        BigDecimal snapshotQuantity = position(fx).quantity().value();
        long snapshotVersion = position(fx).version();
        java.util.concurrent.ExecutorService pool = java.util.concurrent.Executors.newFixedThreadPool(2);
        java.util.concurrent.CountDownLatch start = new java.util.concurrent.CountDownLatch(1);
        java.util.concurrent.Callable<Boolean> confirm =
                () -> {
                    start.await();
                    try {
                        service.confirmComposition(
                                fx.positionId(),
                                List.of(group("6000", 3)),
                                snapshotQuantity,
                                snapshotVersion);
                        return true;
                    } catch (RuntimeException ex) {
                        return false;
                    }
                };
        java.util.concurrent.Future<Boolean> first = pool.submit(confirm);
        java.util.concurrent.Future<Boolean> second = pool.submit(confirm);
        start.countDown();
        int successes = (first.get() ? 1 : 0) + (second.get() ? 1 : 0);
        pool.shutdownNow();
        assertEquals(1, successes);
        StockPositionDimensionalComposition composition =
                compositions.findByStockPositionId(fx.position.id()).orElseThrow();
        assertTrue(composition.isConfirmed());
        assertEquals(3, composition.physicalBarCount().orElseThrow());
        assertEquals(0, position(fx).quantity().value().compareTo(new BigDecimal("18.000000")));
    }

    @Test
    void zeroStockActivationIsAllowed() {
        Fixture fx = fixture("ZERO", "м.");
        service.assignAccountingMethod(fx.material.id().value(), "BAR_LENGTH");
        service.activateBarLength(fx.material.id().value());
        assertTrue(dimensionalSettings.isBarLengthActivated(fx.material.id()));
    }

    @Test
    void securitySeparationAndDeniedWritesLeaveDataUnchanged() {
        Fixture fx = stock("SEC", "12.000000");
        WarehouseDimensionalConfirmationService viewOnly =
                confirmationService(Set.of(WarehousePermissions.WAREHOUSE_VIEW));
        viewOnly.proposeComposition(fx.positionId());
        assertThrows(
                AccessDeniedException.class,
                () ->
                        viewOnly.confirmComposition(
                                fx.positionId(),
                                List.of(group("6000", 2)),
                                position(fx).quantity().value(),
                                position(fx).version()));
        assertThrows(
                AccessDeniedException.class,
                () -> viewOnly.assignAccountingMethod(fx.material.id().value(), "BAR_LENGTH"));
        assertThrows(
                AccessDeniedException.class, () -> viewOnly.activateBarLength(fx.material.id().value()));
        assertTrue(dimensionalSettings.findAccountingMethod(fx.material.id()).isEmpty());
        assertTrue(compositions.findByStockPositionId(fx.position.id()).isEmpty());

        WarehouseDimensionalConfirmationService inventoryOnly =
                confirmationService(
                        Set.of(
                                WarehousePermissions.WAREHOUSE_VIEW,
                                WarehousePermissions.WAREHOUSE_INVENTORY));
        assign(fx.material);
        inventoryOnly.confirmComposition(
                fx.positionId(),
                List.of(group("6000", 2)),
                position(fx).quantity().value(),
                position(fx).version());
        assertThrows(
                AccessDeniedException.class,
                () -> inventoryOnly.assignAccountingMethod(fx.material.id().value(), "METER_ONLY"));
        assertThrows(
                AccessDeniedException.class,
                () -> inventoryOnly.activateBarLength(fx.material.id().value()));
        assertFalse(dimensionalSettings.isBarLengthActivated(fx.material.id()));

        WarehouseDimensionalConfirmationService adjustmentOnly =
                confirmationService(Set.of(WarehousePermissions.WAREHOUSE_ADJUSTMENT));
        assertThrows(
                AccessDeniedException.class,
                () -> adjustmentOnly.assignAccountingMethod(fx.material.id().value(), "BAR_LENGTH"));
        assertThrows(
                AccessDeniedException.class,
                () -> adjustmentOnly.activateBarLength(fx.material.id().value()));

        WarehouseDimensionalConfirmationService warehouseUpdateOnly =
                confirmationService(Set.of(WarehousePermissions.WAREHOUSE_STRUCTURE_UPDATE));
        assertThrows(
                AccessDeniedException.class,
                () ->
                        warehouseUpdateOnly.assignAccountingMethod(
                                fx.material.id().value(), "BAR_LENGTH"));
        assertThrows(
                AccessDeniedException.class,
                () -> warehouseUpdateOnly.activateBarLength(fx.material.id().value()));

        WarehouseDimensionalConfirmationService settingsOnly =
                confirmationService(Set.of(WarehousePermissions.WAREHOUSE_MATERIAL_SETTINGS_UPDATE));
        settingsOnly.assignAccountingMethod(fx.material.id().value(), "BAR_LENGTH");
        assertThrows(
                AccessDeniedException.class,
                () ->
                        settingsOnly.confirmComposition(
                                fx.positionId(),
                                List.of(group("6500", 1)),
                                position(fx).quantity().value(),
                                position(fx).version()));
        Fixture unprepared = stock("SEC-UNPREP", "12.000000");
        settingsOnly.assignAccountingMethod(unprepared.material.id().value(), "BAR_LENGTH");
        assertThrows(
                InvalidWarehouseStateException.class,
                () -> settingsOnly.activateBarLength(unprepared.material.id().value()));
        assertFalse(dimensionalSettings.isBarLengthActivated(unprepared.material.id()));
        assertTrue(compositions.findByStockPositionId(unprepared.position.id()).isEmpty());
        assertEquals(
                WarehouseStockAccountingMethod.BAR_LENGTH,
                dimensionalSettings.findAccountingMethod(fx.material.id()).orElseThrow());
        assertTrue(compositions.findByStockPositionId(fx.position.id()).orElseThrow().isConfirmed());
        settingsOnly.activateBarLength(fx.material.id().value());
        assertTrue(dimensionalSettings.isBarLengthActivated(fx.material.id()));
    }

    private WarehouseDimensionalConfirmationService confirmationService(Set<PermissionId> permissions) {
        return new WarehouseDimensionalConfirmationService(
                authorization(permissions),
                authenticated(),
                warehouseId -> {},
                materials,
                dimensionalSettings,
                stockPositions,
                compositions,
                new JdbcDimensionalAccountingAuditRepository(jdbc, CLOCK),
                jdbc,
                new TransactionTemplate(new DataSourceTransactionManager(dataSource)),
                receipts);
    }

    private static AuthorizationService authorization(Set<PermissionId> permissions) {
        Set<PermissionId> granted = new HashSet<>(permissions);
        return new AuthorizationService() {
            @Override
            public void requirePermission(PermissionId permissionId) {
                if (!granted.contains(permissionId)) {
                    throw new AccessDeniedException("Access denied: " + permissionId.value());
                }
            }

            @Override
            public boolean hasPermission(PermissionId permissionId) {
                return granted.contains(permissionId);
            }

            @Override
            public Set<PermissionId> effectivePermissions() {
                return Set.copyOf(granted);
            }
        };
    }

    private static AuthenticationService authenticated() {
        return new AuthenticationService() {
            @Override
            public SessionSummary login(Login login, char[] password) {
                throw new UnsupportedOperationException();
            }

            @Override
            public SessionSummary completePasswordSetup(
                    Login login, String activationCode, char[] newPassword, char[] confirmPassword) {
                throw new UnsupportedOperationException();
            }

            @Override
            public void logout() {}

            @Override
            public Optional<SessionSummary> currentSession() {
                return Optional.of(
                        new SessionSummary(
                                SessionId.of(UUID.randomUUID()),
                                UserId.of(USER_ID),
                                Login.of("tester"),
                                Instant.parse("2026-12-28T16:00:00Z")));
            }

            @Override
            public boolean isAuthenticated() {
                return true;
            }
        };
    }

    private Fixture stock(String article, String quantity) {
        Fixture fx = fixture(article, "м.");
        StockPosition created =
                stockPositions.create(
                        StockPosition.of(
                                fx.warehouseId,
                                fx.cellId,
                                fx.material,
                                StockState.AVAILABLE,
                                StockQuantity.of(new BigDecimal(quantity))));
        return new Fixture(fx.article, fx.warehouseId, fx.cellId, fx.material, created);
    }

    private Fixture fixture(String article, String unit) {
        WarehouseId warehouseId = WarehouseId.generate();
        StorageCellId cellId = StorageCellId.generate();
        catalog.insert(Warehouse.create(warehouseId, article, article));
        catalog.insert(StorageCell.create(cellId, warehouseId, "R-01"));
        MaterialReference material =
                materials.create(MaterialReference.create(article, article, "", "", unit));
        return new Fixture(article, warehouseId, cellId, material, null);
    }

    private void confirmCurrent(Fixture fx, List<ReceiptBarGroup> groups) {
        StockPosition current = position(fx);
        service.confirmComposition(
                fx.positionId(),
                groups,
                current.quantity().value(),
                current.version());
    }

    private void assign(MaterialReference material) {
        dimensionalSettings.saveAccountingMethod(material.id(), WarehouseStockAccountingMethod.BAR_LENGTH);
    }

    private StockPosition position(Fixture fx) {
        return stockPositions
                .findByNaturalKey(fx.warehouseId, fx.cellId, fx.material, StockState.AVAILABLE)
                .orElseThrow();
    }

    private static ReceiptBarGroup group(String length, int count) {
        return new ReceiptBarGroup(new BigDecimal(length), count);
    }

    private record Fixture(
            String article,
            WarehouseId warehouseId,
            StorageCellId cellId,
            MaterialReference material,
            StockPosition position) {
        UUID positionId() {
            return position.id().value();
        }
    }
}
