package com.tmp.warehouse.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tmp.security.api.AuthenticationService;
import com.tmp.security.api.AuthorizationService;
import com.tmp.security.api.Login;
import com.tmp.security.api.PermissionId;
import com.tmp.security.api.SessionId;
import com.tmp.security.api.SessionSummary;
import com.tmp.security.api.UserId;
import com.tmp.warehouse.application.AdjustmentRequest;
import com.tmp.warehouse.api.WarehouseApi;
import com.tmp.warehouse.api.WarehouseApi.CreateTransferDocumentCommand;
import com.tmp.warehouse.api.WarehouseApi.CreateWarehouseCommand;
import com.tmp.warehouse.api.WarehouseApi.ReceiptBarGroup;
import com.tmp.warehouse.api.WarehouseApi.TransferDocumentLineInput;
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
import com.tmp.warehouse.persistence.JdbcWarehouseOperationDimensionalFactRepository;
import com.tmp.warehouse.persistence.JdbcWarehouseCatalogRepository;
import com.tmp.warehouse.persistence.JdbcWarehouseMovementRepository;
import com.tmp.warehouse.persistence.JdbcWarehouseOperationRepository;
import com.tmp.warehouse.persistence.JdbcWarehouseStockRepository;
import com.tmp.warehouse.testsupport.WarehouseIntegrationTestSupport;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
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
class WarehouseBarLengthActivationConcurrencyIT {

    private static final Clock CLOCK = Clock.systemUTC();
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
    private WarehouseAdjustmentService adjustments;
    private WarehouseDimensionalConfirmationService confirmation;
    private TransactionTemplate transactionTemplate;
    private WarehouseApi api;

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
        jdbc.update("DELETE FROM warehouse.transfer_send_bar_groups");
        jdbc.update("DELETE FROM warehouse.transfer_send_dimensional_compositions");
        jdbc.update("DELETE FROM warehouse.transfer_allocation_bar_groups");
        jdbc.update("DELETE FROM warehouse.transfer_allocation_dimensional_compositions");
        jdbc.update("DELETE FROM warehouse.transfer_return_settlement_item");
        jdbc.update("DELETE FROM warehouse.transfer_receipt_settlement_item");
        jdbc.update("DELETE FROM warehouse.transfer_document_settlement");
        jdbc.update("DELETE FROM warehouse.transfer_document_send_allocation");
        jdbc.update("DELETE FROM warehouse.transfer_task_state");
        jdbc.update("DELETE FROM warehouse.transfer_document_lines");
        jdbc.update("DELETE FROM warehouse.transfer_document_payload");
        jdbc.update("DELETE FROM documents.document_lifecycle_journal");
        jdbc.update("DELETE FROM documents.document_versions");
        jdbc.update("DELETE FROM documents.documents");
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
        transactionTemplate =
                new TransactionTemplate(new DataSourceTransactionManager(dataSource));
        WarehouseOperationEngine engine =
                new WarehouseOperationEngine(
                        new JdbcWarehouseOperationRepository(stockJdbc, CLOCK),
                        stockPositions,
                        new JdbcWarehouseMovementRepository(jdbc),
                        transactionTemplate,
                        CLOCK,
                        authenticated());
        receipts =
                new WarehouseReceiptService(
                        engine,
                        stockPositions,
                        materials,
                        dimensionalSettings,
                        compositions,
                        transactionTemplate);
        adjustments =
                new WarehouseAdjustmentService(
                        engine,
                        stockPositions,
                        new WarehouseDimensionalStockMutationService(
                                dimensionalSettings,
                                compositions,
                                new JdbcWarehouseOperationDimensionalFactRepository(jdbc, CLOCK)),
                        transactionTemplate);
        confirmation =
                new WarehouseDimensionalConfirmationService(
                        allowAll(),
                        authenticated(),
                        warehouseId -> {},
                        materials,
                        dimensionalSettings,
                        stockPositions,
                        compositions,
                        new JdbcDimensionalAccountingAuditRepository(jdbc, CLOCK),
                        jdbc,
                        transactionTemplate,
                        receipts);
        api =
                WarehouseIntegrationTestSupport.createApiBundle(
                                dataSource,
                                CLOCK,
                                allowAll(),
                                authenticated(),
                                WarehouseIntegrationTestSupport.permitAllResponsibility())
                        .api();
    }

    @Test
    void legacyQuantitativeReceiptConcurrentWithInitialAssignAndActivationKeepsInvariant()
            throws Exception {
        BareMaterialFixture bare = bareMaterial("RACE-INIT");
        assertTrue(dimensionalSettings.findAccountingMethod(bare.material.id()).isEmpty());
        assertTrue(stockPositions.findByMaterial(bare.material).isEmpty());

        contendThenRace(
                bare.material,
                () ->
                        receipts.receive(
                                quantitative(
                                        bare.article(),
                                        bare.warehouseId(),
                                        bare.cellId(),
                                        bare.material,
                                        "12.000000")),
                () -> assignAndTryActivate(bare.material()));

        assertSafeActivationState(bare.material);
        assertTrue(dimensionalSettings.findAccountingMethod(bare.material.id()).isPresent());
        assertFalse(dimensionalSettings.isBarLengthActivated(bare.material.id()));
    }

    @Test
    void positiveAdjustmentConcurrentWithInitialAssignAndActivationKeepsInvariant()
            throws Exception {
        BareMaterialFixture bare = bareMaterial("RACE-ADJ");
        assertTrue(dimensionalSettings.findAccountingMethod(bare.material.id()).isEmpty());
        assertTrue(stockPositions.findByMaterial(bare.material).isEmpty());

        contendThenRace(
                bare.material,
                () ->
                        adjustments.adjust(
                                new AdjustmentRequest(
                                        bare.material,
                                        new BigDecimal("12.000000"),
                                        bare.warehouseId(),
                                        bare.cellId(),
                                        "inventory surplus")),
                () -> assignAndTryActivate(bare.material()));

        assertSafeActivationState(bare.material);
        assertTrue(dimensionalSettings.findAccountingMethod(bare.material.id()).isPresent());
        assertFalse(dimensionalSettings.isBarLengthActivated(bare.material.id()));
    }

    @Test
    void activationConcurrentWithReceiptIntoExistingPositionKeepsInvariant() throws Exception {
        Fixture fx = confirmed("RACE-EX", "12.000000", 2);
        contendThenRace(
                fx.material,
                () -> receipts.receive(quantitative(fx, fx.cellId, "6.000000")),
                () -> confirmation.activateBarLength(fx.material.id().value()));
        assertSafeActivationState(fx.material);
    }

    @Test
    void activationConcurrentWithReceiptCreatingNewPositionKeepsInvariant() throws Exception {
        Fixture fx = confirmed("RACE-NEW", "12.000000", 2);
        StorageCellId secondCell = StorageCellId.generate();
        catalog.insert(StorageCell.create(secondCell, fx.warehouseId, "B2"));
        contendThenRace(
                fx.material,
                () -> receipts.receive(quantitative(fx, secondCell, "6.000000")),
                () -> confirmation.activateBarLength(fx.material.id().value()));
        assertSafeActivationState(fx.material);
        if (dimensionalSettings.isBarLengthActivated(fx.material.id())) {
            assertEquals(1, stockPositions.findByMaterial(fx.material).size());
        }
    }

    @Test
    void activationConcurrentWithDraftTransferKeepsIncompleteTransferGuard() throws Exception {
        Fixture fx = confirmed("RACE-XF", "12.000000", 2);
        UUID destination =
                api.createWarehouse(new CreateWarehouseCommand("RACE-XF-D", "dest", true))
                        .warehouseId();
        contendThenRace(
                fx.material,
                () ->
                        api.createTransferDocument(
                                new CreateTransferDocumentCommand(
                                        fx.warehouseId.value(),
                                        destination,
                                        List.of(
                                                new TransferDocumentLineInput(
                                                        null,
                                                        fx.material.id().value(),
                                                        new BigDecimal("6.000000"),
                                                        1)))),
                () -> confirmation.activateBarLength(fx.material.id().value()));
        assertSafeActivationState(fx.material);
        if (dimensionalSettings.isBarLengthActivated(fx.material.id())) {
            Timestamp activatedAt =
                    jdbc.queryForObject(
                            "SELECT activated_at FROM warehouse.bar_length_activations",
                            Timestamp.class);
            List<Timestamp> draftCreated =
                    jdbc.query(
                            """
                            SELECT document.created_at
                            FROM warehouse.transfer_document_lines line
                            JOIN documents.documents document ON document.id = line.document_id
                            WHERE line.material_reference_id = ?
                              AND document.status = 'DRAFT'
                            """,
                            (rs, rowNum) -> rs.getTimestamp("created_at"),
                            fx.material.id().value());
            for (Timestamp createdAt : draftCreated) {
                assertFalse(createdAt.before(activatedAt));
            }
        }
    }

    @Test
    void activationConcurrentWithCompositionChangeKeepsInvariant() throws Exception {
        Fixture fx = stock("RACE-COMP", "30.000000");
        confirmation.assignAccountingMethod(fx.material.id().value(), "BAR_LENGTH");
        confirmCurrent(fx, List.of(group("6000", 2)));
        StockPosition partialSnapshot = position(fx);
        contendThenRace(
                fx.material,
                () ->
                        confirmation.confirmComposition(
                                fx.positionId(),
                                List.of(group("6000", 2)),
                                partialSnapshot.quantity().value(),
                                partialSnapshot.version()),
                () -> confirmation.activateBarLength(fx.material.id().value()));
        assertSafeActivationState(fx.material);
        assertFalse(dimensionalSettings.isBarLengthActivated(fx.material.id()));
    }

    @Test
    void activationPersistenceFailureRollsBackFlagAndAudit() {
        Fixture fx = confirmed("RACE-RB", "12.000000", 2);
        jdbc.execute(
                """
                CREATE OR REPLACE FUNCTION warehouse.fail_bar_length_activation()
                RETURNS trigger AS $$
                BEGIN
                    RAISE EXCEPTION 'forced activation audit failure';
                END;
                $$ LANGUAGE plpgsql
                """);
        jdbc.execute(
                """
                CREATE TRIGGER trg_fail_bar_length_activation
                BEFORE INSERT ON warehouse.bar_length_activations
                FOR EACH ROW EXECUTE FUNCTION warehouse.fail_bar_length_activation()
                """);
        try {
            assertThrows(
                    RuntimeException.class,
                    () -> confirmation.activateBarLength(fx.material.id().value()));
        } finally {
            jdbc.execute(
                    "DROP TRIGGER IF EXISTS trg_fail_bar_length_activation"
                            + " ON warehouse.bar_length_activations");
            jdbc.execute("DROP FUNCTION IF EXISTS warehouse.fail_bar_length_activation()");
        }
        assertFalse(dimensionalSettings.isBarLengthActivated(fx.material.id()));
        assertEquals(
                0,
                jdbc.queryForObject(
                        "SELECT COUNT(*) FROM warehouse.bar_length_activations", Integer.class));
        assertTrue(composition(fx).isConfirmed());
        assertEquals(2, composition(fx).physicalBarCount().orElseThrow());
    }

    @Test
    void repeatedPartialConfirmationAddsBarsOfTheSameLength() {
        Fixture fx = stock("CONF-30", "30.000000");
        confirmation.assignAccountingMethod(fx.material.id().value(), "BAR_LENGTH");
        confirmCurrent(fx, List.of(group("6000", 2)));
        assertPartial(fx, 2, "12.000000", "18.000000");

        confirmCurrent(fx, List.of(group("6000", 2)));
        assertPartial(fx, 4, "24.000000", "6.000000");

        confirmCurrent(fx, List.of(group("6000", 1)));
        StockPositionDimensionalComposition confirmed = composition(fx);
        assertTrue(confirmed.isConfirmed());
        assertEquals(5, confirmed.physicalBarCount().orElseThrow());
        assertEquals(
                0,
                confirmed.unknownMeterage(position(fx).quantity())
                        .orElseThrow()
                        .value()
                        .compareTo(BigDecimal.ZERO));

        StockPosition confirmedSnapshot = position(fx);
        assertThrows(
                InvalidWarehouseStateException.class,
                () ->
                        confirmation.confirmComposition(
                                fx.positionId(),
                                List.of(group("6000", 1)),
                                confirmedSnapshot.quantity().value(),
                                confirmedSnapshot.version()));
        assertEquals(5, composition(fx).physicalBarCount().orElseThrow());
    }

    @Test
    void staleConfirmationSnapshotDoesNotChangeComposition() {
        Fixture fx = stock("CONF-STALE", "30.000000");
        confirmation.assignAccountingMethod(fx.material.id().value(), "BAR_LENGTH");
        confirmCurrent(fx, List.of(group("6000", 2)));
        StockPosition snapshot = position(fx);
        receipts.receive(quantitative(fx, fx.cellId, "6.000000"));
        assertThrows(
                InvalidWarehouseStateException.class,
                () ->
                        confirmation.confirmComposition(
                                fx.positionId(),
                                List.of(group("6000", 2)),
                                snapshot.quantity().value(),
                                snapshot.version()));
        assertPartial(fx, 2, "12.000000", "24.000000");
    }

    @Test
    void activatedMaterialKeepsFlagOnRepeatedAssignmentAndRejectsMethodChange() {
        Fixture fx = confirmed("SET-ACT", "12.000000", 2);
        confirmation.activateBarLength(fx.material.id().value());
        confirmation.assignAccountingMethod(fx.material.id().value(), "BAR_LENGTH");
        assertTrue(dimensionalSettings.isBarLengthActivated(fx.material.id()));
        confirmation.activateBarLength(fx.material.id().value());
        assertTrue(dimensionalSettings.isBarLengthActivated(fx.material.id()));

        assertThrows(
                InvalidWarehouseStateException.class,
                () -> confirmation.assignAccountingMethod(fx.material.id().value(), "METER_ONLY"));
        assertThrows(
                InvalidWarehouseStateException.class,
                () -> confirmation.assignAccountingMethod(fx.material.id().value(), "PIECE"));
        assertEquals(
                WarehouseStockAccountingMethod.BAR_LENGTH,
                dimensionalSettings.findAccountingMethod(fx.material.id()).orElseThrow());
        assertTrue(dimensionalSettings.isBarLengthActivated(fx.material.id()));
        assertTrue(composition(fx).isConfirmed());
        assertEquals(2, composition(fx).physicalBarCount().orElseThrow());
        assertEquals(
                2,
                jdbc.queryForObject(
                        "SELECT COUNT(*) FROM warehouse.bar_length_activations", Integer.class));
        assertThrows(
                InvalidWarehouseStateException.class,
                () -> receipts.receive(quantitative(fx, fx.cellId, "6.000000")));
    }

    private void contendThenRace(
            MaterialReference material, ThrowingRunnable competing, ThrowingRunnable activation)
            throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(3);
        CountDownLatch locked = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        Future<?> holder =
                pool.submit(
                        () ->
                                transactionTemplate.executeWithoutResult(
                                        status -> {
                                            dimensionalSettings.lockMaterialReference(material.id());
                                            dimensionalSettings.lockAccountingSettings(material.id());
                                            locked.countDown();
                                            await(release);
                                        }));
        assertTrue(locked.await(10, TimeUnit.SECONDS));
        Future<?> competingFuture = pool.submit(() -> runQuietly(competing));
        Future<?> activationFuture = pool.submit(() -> runQuietly(activation));
        Thread.sleep(400);
        assertFalse(competingFuture.isDone());
        assertFalse(activationFuture.isDone());
        release.countDown();
        holder.get(20, TimeUnit.SECONDS);
        competingFuture.get(20, TimeUnit.SECONDS);
        activationFuture.get(20, TimeUnit.SECONDS);
        pool.shutdownNow();
    }

    private void assertSafeActivationState(MaterialReference material) {
        boolean activated = dimensionalSettings.isBarLengthActivated(material.id());
        for (StockPosition stock : stockPositions.findByMaterial(material)) {
            if (stock.quantity().value().signum() <= 0) {
                continue;
            }
            Optional<StockPositionDimensionalComposition> recorded =
                    compositions.findByStockPositionId(stock.id());
            if (activated) {
                assertTrue(recorded.isPresent() && recorded.get().isConfirmed());
                recorded.get().requireConsistentWith(stock.quantity());
            }
        }
    }

    private Fixture confirmed(String article, String quantity, int bars) {
        Fixture fx = stock(article, quantity);
        confirmation.assignAccountingMethod(fx.material.id().value(), "BAR_LENGTH");
        confirmCurrent(fx, List.of(group("6000", bars)));
        return fx;
    }

    private void confirmCurrent(Fixture fx, List<ReceiptBarGroup> groups) {
        StockPosition current = position(fx);
        confirmation.confirmComposition(
                fx.positionId(),
                groups,
                current.quantity().value(),
                current.version());
    }

    private void assignAndTryActivate(MaterialReference material) {
        confirmation.assignAccountingMethod(material.id().value(), "BAR_LENGTH");
        confirmation.activateBarLength(material.id().value());
    }

    private BareMaterialFixture bareMaterial(String article) {
        WarehouseId warehouseId = WarehouseId.generate();
        StorageCellId cellId = StorageCellId.generate();
        catalog.insert(Warehouse.create(warehouseId, article, article));
        catalog.insert(StorageCell.create(cellId, warehouseId, "R-01"));
        MaterialReference material =
                materials.create(MaterialReference.create(article, article, "", "", "м."));
        return new BareMaterialFixture(article, warehouseId, cellId, material);
    }

    private ReceiptRequest quantitative(
            String article,
            WarehouseId warehouseId,
            StorageCellId cellId,
            MaterialReference material,
            String quantity) {
        return new ReceiptRequest(
                article,
                article,
                "",
                "",
                material.unitOfMeasure(),
                StockQuantity.of(new BigDecimal(quantity)),
                warehouseId,
                cellId);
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
        return new Fixture(article, warehouseId, cellId, material, created);
    }

    private ReceiptRequest quantitative(Fixture fx, StorageCellId cellId, String quantity) {
        return new ReceiptRequest(
                fx.article,
                fx.article,
                "",
                "",
                "м.",
                StockQuantity.of(new BigDecimal(quantity)),
                fx.warehouseId,
                cellId);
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
                recorded.unknownMeterage(position(fx).quantity())
                        .orElseThrow()
                        .value()
                        .compareTo(new BigDecimal(unknown)));
    }

    private StockPositionDimensionalComposition composition(Fixture fx) {
        return compositions.findByStockPositionId(fx.position.id()).orElseThrow();
    }

    private StockPosition position(Fixture fx) {
        return stockPositions
                .findByNaturalKey(fx.warehouseId, fx.cellId, fx.material, StockState.AVAILABLE)
                .orElseThrow();
    }

    private static ReceiptBarGroup group(String length, int count) {
        return new ReceiptBarGroup(new BigDecimal(length), count);
    }

    private static void runQuietly(ThrowingRunnable action) {
        try {
            action.run();
        } catch (RuntimeException ignored) {
            // The competing command may be rejected by dimensional or activation rules.
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    private static void await(CountDownLatch latch) {
        try {
            if (!latch.await(15, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Timed out waiting for concurrent step");
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(ex);
        }
    }

    private static AuthorizationService allowAll() {
        return new AuthorizationService() {
            @Override
            public boolean hasPermission(PermissionId permissionId) {
                return true;
            }

            @Override
            public void requirePermission(PermissionId permissionId) {}

            @Override
            public Set<PermissionId> effectivePermissions() {
                return Set.of();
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
                                Instant.parse("2026-12-28T16:50:00Z")));
            }

            @Override
            public boolean isAuthenticated() {
                return true;
            }
        };
    }

    @FunctionalInterface
    private interface ThrowingRunnable {
        void run() throws Exception;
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

    private record BareMaterialFixture(
            String article,
            WarehouseId warehouseId,
            StorageCellId cellId,
            MaterialReference material) {}
}
