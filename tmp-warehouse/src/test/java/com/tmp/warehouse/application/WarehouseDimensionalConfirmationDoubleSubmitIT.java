package com.tmp.warehouse.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tmp.security.api.AuthenticationService;
import com.tmp.security.api.AuthorizationService;
import com.tmp.security.api.Login;
import com.tmp.security.api.PermissionId;
import com.tmp.security.api.SessionId;
import com.tmp.security.api.SessionSummary;
import com.tmp.security.api.UserId;
import com.tmp.warehouse.api.WarehouseApi.ReceiptBarGroup;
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
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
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
class WarehouseDimensionalConfirmationDoubleSubmitIT {

    private static final Clock CLOCK =
            Clock.fixed(Instant.parse("2026-12-29T01:30:00Z"), ZoneOffset.UTC);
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
    private JdbcWarehouseCatalogRepository catalog;
    private WarehouseReceiptService receipts;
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
        jdbc.update("DELETE FROM warehouse.stock_position_bar_groups");
        jdbc.update("DELETE FROM warehouse.stock_position_dimensional_compositions");
        jdbc.update("DELETE FROM warehouse.stock_positions");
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
        service = confirmationService();
    }

    @Test
    void staleSnapshotRepeatsSameAdditionalGroupsWithoutDoubleCounting() {
        Fixture fx = stock("DBL-30", "30.000000");
        service.assignAccountingMethod(fx.material().id().value(), "BAR_LENGTH");

        StockPosition snapshot = position(fx);
        assertEquals(0, snapshot.version());
        assertTrue(compositions.findByStockPositionId(snapshot.id()).isEmpty());

        service.confirmComposition(
                fx.positionId(),
                List.of(group("6000", 2)),
                snapshot.quantity().value(),
                snapshot.version());

        assertPartial(fx, 2, "12.000000", "18.000000");
        assertEquals(1, confirmationFactCount());
        assertEquals(1, position(fx).version());

        assertThrows(
                InvalidWarehouseStateException.class,
                () ->
                        service.confirmComposition(
                                fx.positionId(),
                                List.of(group("6000", 2)),
                                snapshot.quantity().value(),
                                snapshot.version()));
        assertPartial(fx, 2, "12.000000", "18.000000");
        assertEquals(1, confirmationFactCount());

        StockPosition refreshed = position(fx);
        service.confirmComposition(
                fx.positionId(),
                List.of(group("6000", 2)),
                refreshed.quantity().value(),
                refreshed.version());
        assertPartial(fx, 4, "24.000000", "6.000000");
        assertEquals(2, confirmationFactCount());
        assertEquals(2, position(fx).version());
    }

    @Test
    void parallelCommandsWithTheSameStaleSnapshotAllowOnlyOneConfirmation() throws Exception {
        Fixture fx = stock("DBL-PAR", "18.000000");
        service.assignAccountingMethod(fx.material().id().value(), "BAR_LENGTH");
        StockPosition snapshot = position(fx);

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        Callable<Boolean> confirm =
                () -> {
                    start.await();
                    try {
                        service.confirmComposition(
                                fx.positionId(),
                                List.of(group("6000", 3)),
                                snapshot.quantity().value(),
                                snapshot.version());
                        return true;
                    } catch (RuntimeException ex) {
                        return false;
                    }
                };
        Future<Boolean> first = pool.submit(confirm);
        Future<Boolean> second = pool.submit(confirm);
        start.countDown();
        int successes = (first.get() ? 1 : 0) + (second.get() ? 1 : 0);
        pool.shutdownNow();

        assertEquals(1, successes);
        StockPositionDimensionalComposition composition = composition(fx);
        assertTrue(composition.isConfirmed());
        assertEquals(3, composition.physicalBarCount().orElseThrow());
        assertEquals(1, confirmationFactCount());
        assertEquals(1, position(fx).version());
    }

    @Test
    void confirmationBumpsStockPositionVersionWithoutChangingQuantity() {
        Fixture fx = stock("DBL-VER", "12.000000");
        service.assignAccountingMethod(fx.material().id().value(), "BAR_LENGTH");
        StockPosition before = position(fx);
        service.confirmComposition(
                fx.positionId(),
                List.of(group("6000", 2)),
                before.quantity().value(),
                before.version());
        StockPosition after = position(fx);
        assertEquals(0, after.quantity().value().compareTo(before.quantity().value()));
        assertEquals(before.version() + 1, after.version());
    }

    private void assertPartial(Fixture fx, int bars, String confirmed, String unknown) {
        StockPositionDimensionalComposition recorded = composition(fx);
        assertTrue(recorded.isPartiallyConfirmed());
        assertEquals(bars, recorded.physicalBarCount().orElseThrow());
        assertEquals(
                0,
                recorded.derivedMeterage().orElseThrow().value().compareTo(new BigDecimal(confirmed)));
        assertEquals(
                0,
                recorded
                        .unknownMeterage(position(fx).quantity())
                        .orElseThrow()
                        .value()
                        .compareTo(new BigDecimal(unknown)));
    }

    private StockPositionDimensionalComposition composition(Fixture fx) {
        return compositions.findByStockPositionId(fx.position.id()).orElseThrow();
    }

    private int confirmationFactCount() {
        return jdbc.queryForObject(
                "SELECT COUNT(*) FROM warehouse.dimensional_composition_confirmations", Integer.class);
    }

    private Fixture stock(String article, String quantity) {
        WarehouseId warehouseId = WarehouseId.generate();
        StorageCellId cellId = StorageCellId.generate();
        catalog.insert(Warehouse.create(warehouseId, article, article));
        catalog.insert(StorageCell.create(cellId, warehouseId, "R-01"));
        MaterialReference material =
                materials.create(MaterialReference.create(article, article, "", "", "м."));
        StockPosition created =
                stockPositions.create(
                        StockPosition.of(
                                warehouseId,
                                cellId,
                                material,
                                StockState.AVAILABLE,
                                StockQuantity.of(new BigDecimal(quantity))));
        return new Fixture(created);
    }

    private StockPosition position(Fixture fx) {
        return stockPositions.findById(fx.position.id()).orElseThrow();
    }

    private static ReceiptBarGroup group(String length, int count) {
        return new ReceiptBarGroup(new BigDecimal(length), count);
    }

    private WarehouseDimensionalConfirmationService confirmationService() {
        Set<PermissionId> permissions =
                Set.of(
                        WarehousePermissions.WAREHOUSE_VIEW,
                        WarehousePermissions.WAREHOUSE_INVENTORY,
                        WarehousePermissions.WAREHOUSE_MATERIAL_SETTINGS_UPDATE,
                        WarehousePermissions.WAREHOUSE_RECEIPT);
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
                    throw new com.tmp.security.api.AccessDeniedException(
                            "Access denied: " + permissionId.value());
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
                                Instant.parse("2026-12-29T01:30:00Z")));
            }

            @Override
            public boolean isAuthenticated() {
                return true;
            }
        };
    }

    private record Fixture(StockPosition position) {
        UUID positionId() {
            return position.id().value();
        }

        MaterialReference material() {
            return position.material();
        }
    }
}