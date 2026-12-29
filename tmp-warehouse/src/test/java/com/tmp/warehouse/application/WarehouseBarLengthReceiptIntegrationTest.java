package com.tmp.warehouse.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tmp.warehouse.domain.BarLengthMm;
import com.tmp.warehouse.domain.InvalidWarehouseStateException;
import com.tmp.warehouse.domain.MaterialReference;
import com.tmp.warehouse.domain.StockPosition;
import com.tmp.warehouse.domain.StockPositionDimensionalComposition;
import com.tmp.warehouse.domain.StockPositionDimensionalComposition.BarGroup;
import com.tmp.warehouse.domain.StockQuantity;
import com.tmp.warehouse.domain.StockState;
import com.tmp.warehouse.domain.StorageCell;
import com.tmp.warehouse.domain.StorageCellId;
import com.tmp.warehouse.domain.Warehouse;
import com.tmp.warehouse.domain.WarehouseId;
import com.tmp.warehouse.domain.WarehouseMovement;
import com.tmp.warehouse.api.WarehouseApi;
import com.tmp.warehouse.api.WarehouseApi.ExecuteOperationCommand;
import com.tmp.warehouse.api.WarehouseApi.OperationKind;
import com.tmp.warehouse.api.WarehouseApi.ReceiptBarGroup;
import com.tmp.warehouse.api.WarehouseApi.ReceiptCommand;
import com.tmp.warehouse.domain.WarehouseOperation;
import com.tmp.warehouse.domain.WarehouseOperationStatus;
import com.tmp.warehouse.domain.WarehouseStockAccountingMethod;
import com.tmp.warehouse.testsupport.WarehouseIntegrationTestSupport;
import com.tmp.warehouse.domain.repository.MaterialReferenceDimensionalSettingsRepository;
import com.tmp.warehouse.domain.repository.MaterialReferenceRepository;
import com.tmp.warehouse.domain.repository.StockPositionDimensionalCompositionRepository;
import com.tmp.warehouse.domain.repository.StockPositionRepository;
import com.tmp.warehouse.domain.repository.WarehouseMovementRepository;
import com.tmp.warehouse.domain.repository.WarehouseOperationRepository;
import com.tmp.warehouse.persistence.JdbcMaterialReferenceDimensionalSettingsRepository;
import com.tmp.warehouse.persistence.JdbcMaterialReferenceRepository;
import com.tmp.warehouse.persistence.JdbcStockPositionDimensionalCompositionRepository;
import com.tmp.warehouse.persistence.JdbcStockPositionRepository;
import com.tmp.warehouse.persistence.JdbcWarehouseCatalogRepository;
import com.tmp.warehouse.persistence.JdbcWarehouseMovementRepository;
import com.tmp.warehouse.persistence.JdbcWarehouseOperationRepository;
import com.tmp.warehouse.persistence.JdbcWarehouseStockRepository;
import com.tmp.warehouse.testsupport.UnauthenticatedAuthenticationService;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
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
class WarehouseBarLengthReceiptIntegrationTest {

    private static final Clock CLOCK =
            Clock.fixed(Instant.parse("2026-12-28T14:00:00Z"), ZoneOffset.UTC);

    @Container
    private static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>("postgres:16-alpine");

    private static DataSource dataSource;
    private static JdbcTemplate jdbc;

    private JdbcWarehouseCatalogRepository catalog;
    private MaterialReferenceRepository materials;
    private StockPositionRepository stockPositions;
    private WarehouseMovementRepository movements;
    private WarehouseOperationRepository operations;
    private MaterialReferenceDimensionalSettingsRepository dimensionalSettings;
    private StockPositionDimensionalCompositionRepository compositions;
    private WarehouseReceiptService receipts;
    private WarehouseOperationEngine operationEngine;
    private TransactionTemplate transactionTemplate;

    @BeforeAll
    static void migrate() {
        DriverManagerDataSource ds = new DriverManagerDataSource();
        ds.setUrl(POSTGRES.getJdbcUrl());
        ds.setUsername(POSTGRES.getUsername());
        ds.setPassword(POSTGRES.getPassword());
        ds.setDriverClassName("org.postgresql.Driver");
        dataSource = ds;
        jdbc = new JdbcTemplate(dataSource);
        Flyway.configure()
                .dataSource(dataSource)
                .locations("classpath:db/migration")
                .load()
                .migrate();
    }

    @BeforeEach
    void setUp() {
        jdbc.update("DELETE FROM warehouse.stock_position_bar_groups");
        jdbc.update("DELETE FROM warehouse.stock_position_dimensional_compositions");
        jdbc.update("DELETE FROM warehouse.warehouse_movements");
        jdbc.update("DELETE FROM warehouse.warehouse_operations");
        jdbc.update("DELETE FROM warehouse.stock_positions");
        jdbc.update("DELETE FROM warehouse.material_reference_standard_lengths");
        jdbc.update("DELETE FROM warehouse.material_reference_accounting_settings");
        jdbc.update("DELETE FROM warehouse.warehouse_user_responsibility");
        jdbc.update("DELETE FROM warehouse.storage_cells");
        jdbc.update("DELETE FROM warehouse.warehouses");
        jdbc.update("DELETE FROM warehouse.material_references");

        JdbcWarehouseStockRepository stockJdbc = new JdbcWarehouseStockRepository(jdbc, CLOCK);
        materials = new JdbcMaterialReferenceRepository(jdbc, CLOCK);
        catalog = new JdbcWarehouseCatalogRepository(jdbc, CLOCK);
        operations = new JdbcWarehouseOperationRepository(stockJdbc, CLOCK);
        stockPositions = new JdbcStockPositionRepository(stockJdbc);
        movements = new JdbcWarehouseMovementRepository(jdbc);
        dimensionalSettings = new JdbcMaterialReferenceDimensionalSettingsRepository(jdbc, CLOCK);
        compositions = new JdbcStockPositionDimensionalCompositionRepository(jdbc, CLOCK);
        transactionTemplate = new TransactionTemplate(new DataSourceTransactionManager(dataSource));
        receipts = receiptService(compositions);
    }

    @Test
    void oneBarReceiptDerivesMeterageAndPersistsComposition() {
        Fixture fx = fixture("BAR-ONE", "м.");
        assignBarLength(fx.material);

        WarehouseOperation completed =
                receipts.receive(barReceipt(fx, "6.000000", group("6000", 1)));

        StockPosition position = position(fx);
        assertEquals(0, position.quantity().value().compareTo(new BigDecimal("6.000000")));
        StockPositionDimensionalComposition composition =
                compositions.findByStockPositionId(position.id()).orElseThrow();
        assertTrue(composition.isConfirmed());
        assertEquals(1, composition.groups().size());
        assertEquals(1, composition.groups().getFirst().barCount());
        assertEquals(WarehouseOperationStatus.COMPLETED, completed.status());
        assertMovementLinked(position, completed, "6.000000");
        assertEquals(fx.material.id(), position.material().id());
    }

    @Test
    void severalBarsOfOneLengthAndSeveralLengthsDeriveMeterage() {
        Fixture fx = fixture("BAR-MULTI", "м.");
        assignBarLength(fx.material);

        receipts.receive(
                barReceipt(fx, "92.500000", group("6000", 10), group("6500", 5)));

        StockPosition position = position(fx);
        assertEquals(0, position.quantity().value().compareTo(new BigDecimal("92.500000")));
        StockPositionDimensionalComposition composition =
                compositions.findByStockPositionId(position.id()).orElseThrow();
        assertEquals(2, composition.groups().size());
        assertEquals(Optional.of(15), composition.physicalBarCount());
        composition.requireConsistentWith(position.quantity());
    }

    @Test
    void fractionalLengthKeepsWarehousePrecision() {
        Fixture fx = fixture("BAR-FRAC", "м.");
        assignBarLength(fx.material);

        receipts.receive(barReceipt(fx, "12.000250", group("6000.125", 2)));

        StockPosition position = position(fx);
        assertEquals(0, position.quantity().value().compareTo(new BigDecimal("12.000250")));
        compositions
                .findByStockPositionId(position.id())
                .orElseThrow()
                .requireConsistentWith(position.quantity());
    }

    @Test
    void receiptMergesExistingConfirmedComposition() {
        Fixture fx = fixture("BAR-MERGE", "м.");
        assignBarLength(fx.material);
        receipts.receive(barReceipt(fx, "12.000000", group("6000", 2)));

        receipts.receive(barReceipt(fx, "24.500000", group("6000", 3), group("6500", 1)));

        StockPosition position = position(fx);
        assertEquals(0, position.quantity().value().compareTo(new BigDecimal("36.500000")));
        StockPositionDimensionalComposition composition =
                compositions.findByStockPositionId(position.id()).orElseThrow();
        assertEquals(2, composition.groups().size());
        assertEquals(5, composition.groups().get(0).barCount());
        assertEquals(
                0,
                composition.groups().get(0).lengthMm().value().compareTo(new BigDecimal("6000")));
        assertEquals(1, composition.groups().get(1).barCount());
        assertEquals(Optional.of(6), composition.physicalBarCount());
        assertEquals(fx.material.id(), position.material().id());
        composition.requireConsistentWith(position.quantity());
    }

    @Test
    void invalidLengthCountMeterageAndMissingCompositionAreRejected() {
        Fixture fx = fixture("BAR-NEG", "м.");
        assignBarLength(fx.material);

        assertThrows(
                IllegalArgumentException.class,
                () -> receipts.receive(barReceipt(fx, "6.000000", group("0", 1))));
        assertThrows(
                IllegalArgumentException.class,
                () -> receipts.receive(barReceipt(fx, "6.000000", group("-1", 1))));
        assertThrows(
                IllegalArgumentException.class,
                () -> receipts.receive(barReceipt(fx, "6.000000", group("6000", 0))));
        assertThrows(
                IllegalArgumentException.class,
                () -> receipts.receive(barReceipt(fx, "12.000001", group("6000.0005", 2))));
        assertThrows(
                InvalidWarehouseStateException.class,
                () -> receipts.receive(barReceipt(fx, "7.000000", group("6000", 1))));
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
        assertTrue(stockPositions.findByMaterial(fx.material).isEmpty());
    }

    @Test
    void lengthUnknownAndUnconfirmedPositiveStockAreRejected() {
        Fixture unknown = fixture("BAR-UNK", "м.");
        assignBarLength(unknown.material);
        StockPosition unknownPosition =
                stockPositions.create(
                        StockPosition.of(
                                unknown.warehouseId,
                                unknown.cellId,
                                unknown.material,
                                StockState.AVAILABLE,
                                StockQuantity.of(new BigDecimal("12.000000"))));
        compositions.save(StockPositionDimensionalComposition.lengthUnknown(unknownPosition.id()));

        assertThrows(
                InvalidWarehouseStateException.class,
                () -> receipts.receive(barReceipt(unknown, "6.000000", group("6000", 1))));
        assertEquals(
                0,
                position(unknown).quantity().value().compareTo(new BigDecimal("12.000000")));
        assertTrue(
                compositions
                        .findByStockPositionId(unknownPosition.id())
                        .orElseThrow()
                        .isLengthUnknown());

        Fixture unconfirmed = fixture("BAR-LEGACY-QTY", "м.");
        assignBarLength(unconfirmed.material);
        stockPositions.create(
                StockPosition.of(
                        unconfirmed.warehouseId,
                        unconfirmed.cellId,
                        unconfirmed.material,
                        StockState.AVAILABLE,
                        StockQuantity.of(new BigDecimal("12.000000"))));
        assertThrows(
                InvalidWarehouseStateException.class,
                () -> receipts.receive(barReceipt(unconfirmed, "6.000000", group("6000", 1))));
        assertEquals(
                0,
                position(unconfirmed).quantity().value().compareTo(new BigDecimal("12.000000")));
        assertTrue(compositions.findByStockPositionId(position(unconfirmed).id()).isEmpty());
    }

    @Test
    void compositionOnNonBarLengthMaterialIsRejectedAndLegacyReceiptStillWorks() {
        Fixture meters = fixture("METER-ONLY", "м.");
        dimensionalSettings.saveAccountingMethod(
                meters.material.id(), WarehouseStockAccountingMethod.METER_ONLY);
        assertThrows(
                InvalidWarehouseStateException.class,
                () -> receipts.receive(barReceipt(meters, "6.000000", group("6000", 1))));

        receipts.receive(
                new ReceiptRequest(
                        meters.article,
                        meters.article,
                        "",
                        "",
                        "м.",
                        StockQuantity.of(new BigDecimal("12.500000")),
                        meters.warehouseId,
                        meters.cellId));
        assertEquals(
                0,
                position(meters).quantity().value().compareTo(new BigDecimal("12.500000")));
        assertTrue(compositions.findByStockPositionId(position(meters).id()).isEmpty());

        Fixture pieces = fixture("PIECE-1", "шт.");
        dimensionalSettings.saveAccountingMethod(
                pieces.material.id(), WarehouseStockAccountingMethod.PIECE);
        receipts.receive(
                new ReceiptRequest(
                        pieces.article,
                        pieces.article,
                        "",
                        "",
                        "шт.",
                        StockQuantity.of(4),
                        pieces.warehouseId,
                        pieces.cellId));
        assertEquals(0, position(pieces).quantity().value().compareTo(BigDecimal.valueOf(4)));

        Fixture legacy = fixture("LEGACY-M", "м.");
        receipts.receive(
                new ReceiptRequest(
                        legacy.article,
                        legacy.article,
                        "",
                        "",
                        "м.",
                        StockQuantity.of(new BigDecimal("8.000000")),
                        legacy.warehouseId,
                        legacy.cellId));
        assertEquals(
                0, position(legacy).quantity().value().compareTo(new BigDecimal("8.000000")));
        assertTrue(dimensionalSettings.findAccountingMethod(legacy.material.id()).isEmpty());
    }

    @Test
    void independentStockPositionsDoNotShareComposition() {
        Fixture first = fixture("BAR-CELL-A", "м.");
        assignBarLength(first.material);
        StorageCellId secondCell = StorageCellId.generate();
        catalog.insert(StorageCell.create(secondCell, first.warehouseId, "R-02"));

        receipts.receive(barReceipt(first, "6.000000", group("6000", 1)));
        receipts.receive(
                new ReceiptRequest(
                        first.article,
                        first.article,
                        "",
                        "",
                        "м.",
                        StockQuantity.of(new BigDecimal("13.000000")),
                        first.warehouseId,
                        secondCell,
                        List.of(group("6500", 2))));

        StockPosition positionA = position(first);
        StockPosition positionB =
                stockPositions
                        .findByNaturalKey(
                                first.warehouseId, secondCell, first.material, StockState.AVAILABLE)
                        .orElseThrow();
        assertEquals(1, compositions.findByStockPositionId(positionA.id()).orElseThrow().groups().size());
        assertEquals(
                0,
                compositions
                        .findByStockPositionId(positionA.id())
                        .orElseThrow()
                        .groups()
                        .getFirst()
                        .lengthMm()
                        .value()
                        .compareTo(new BigDecimal("6000")));
        assertEquals(
                0,
                compositions
                        .findByStockPositionId(positionB.id())
                        .orElseThrow()
                        .groups()
                        .getFirst()
                        .lengthMm()
                        .value()
                        .compareTo(new BigDecimal("6500")));
    }

    @Test
    void twoSequentialReceiptsAccumulateComposition() {
        Fixture fx = fixture("BAR-SEQ", "м.");
        assignBarLength(fx.material);
        receipts.receive(barReceipt(fx, "6.000000", group("6000", 1)));
        receipts.receive(barReceipt(fx, "6.000000", group("6000", 1)));

        StockPosition position = position(fx);
        assertEquals(0, position.quantity().value().compareTo(new BigDecimal("12.000000")));
        assertEquals(
                2,
                compositions
                        .findByStockPositionId(position.id())
                        .orElseThrow()
                        .groups()
                        .getFirst()
                        .barCount());
    }

    @Test
    void rollbackWhenCompositionPersistenceFailsLeavesQuantityUnchanged() {
        Fixture fx = fixture("BAR-RB", "м.");
        assignBarLength(fx.material);
        receipts.receive(barReceipt(fx, "12.000000", group("6000", 2)));
        StockPosition before = position(fx);

        WarehouseReceiptService failing =
                receiptService(
                        new StockPositionDimensionalCompositionRepository() {
                            @Override
                            public Optional<StockPositionDimensionalComposition> findByStockPositionId(
                                    com.tmp.warehouse.domain.StockPositionId stockPositionId) {
                                return compositions.findByStockPositionId(stockPositionId);
                            }

                            @Override
                            public void save(StockPositionDimensionalComposition composition) {
                                throw new IllegalStateException("composition persistence failed");
                            }
                        });

        assertThrows(
                RuntimeException.class,
                () -> failing.receive(barReceipt(fx, "6.000000", group("6000", 1))));

        StockPosition after = position(fx);
        assertEquals(0, after.quantity().value().compareTo(before.quantity().value()));
        StockPositionDimensionalComposition composition =
                compositions.findByStockPositionId(after.id()).orElseThrow();
        assertEquals(2, composition.groups().getFirst().barCount());
        composition.requireConsistentWith(after.quantity());
        assertEquals(1, movements.findHistoryByStockPosition(after.id()).size());
    }

    @Test
    void concurrentReceiptsDoNotLoseQuantityOrBarGroups() throws Exception {
        Fixture fx = fixture("BAR-CONC", "м.");
        assignBarLength(fx.material);
        receipts.receive(barReceipt(fx, "12.000000", group("6000", 2)));

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger successes = new AtomicInteger();
        try {
            List<Future<?>> futures = new ArrayList<>();
            for (int i = 0; i < 2; i++) {
                futures.add(
                        pool.submit(
                                () -> {
                                    start.await();
                                    receipts.receive(barReceipt(fx, "6.000000", group("6000", 1)));
                                    successes.incrementAndGet();
                                    return null;
                                }));
            }
            start.countDown();
            for (Future<?> future : futures) {
                try {
                    future.get(30, TimeUnit.SECONDS);
                } catch (Exception ignored) {
                    // Optimistic lock may reject one overlapping writer; retry below if needed.
                }
            }
        } finally {
            pool.shutdownNow();
        }

        if (successes.get() < 2) {
            receipts.receive(barReceipt(fx, "6.000000", group("6000", 1)));
            if (successes.get() == 0) {
                receipts.receive(barReceipt(fx, "6.000000", group("6000", 1)));
            }
        }

        StockPosition position = position(fx);
        StockPositionDimensionalComposition composition =
                compositions.findByStockPositionId(position.id()).orElseThrow();
        composition.requireConsistentWith(position.quantity());
        assertEquals(0, position.quantity().value().compareTo(new BigDecimal("24.000000")));
        assertEquals(4, composition.groups().getFirst().barCount());
    }

    @Test
    void importProposalRequiresConfirmationAndRejectsAmbiguity() {
        Fixture fx = fixture("BAR-IMP", "м.");
        assignBarLength(fx.material);
        dimensionalSettings.addStandardBarLength(fx.material.id(), BarLengthMm.ofMillimeters(6000));

        Optional<List<BarGroup>> proposed =
                receipts.proposeConfirmedComposition(
                        fx.material.id(), StockQuantity.of(new BigDecimal("12.000000")));
        assertTrue(proposed.isPresent());
        assertEquals(2, proposed.get().getFirst().barCount());
        assertTrue(stockPositions.findByMaterial(fx.material).isEmpty());

        dimensionalSettings.addStandardBarLength(fx.material.id(), BarLengthMm.ofMillimeters(3000));
        assertTrue(
                receipts.proposeConfirmedComposition(
                                fx.material.id(), StockQuantity.of(new BigDecimal("12.000000")))
                        .isEmpty());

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
                                        StockQuantity.of(new BigDecimal("12.000000")),
                                        fx.warehouseId,
                                        fx.cellId)));
    }

    @Test
    void publicReceiptPathsRejectMissingCompositionAndAcceptMatchingComposition() {
        Fixture fx = fixture("BAR-API", "м.");
        assignBarLength(fx.material);
        WarehouseApi api = WarehouseIntegrationTestSupport.createApiBundle(dataSource, CLOCK).api();

        assertThrows(
                InvalidWarehouseStateException.class,
                () ->
                        api.receive(
                                new ReceiptCommand(
                                        fx.article,
                                        fx.article,
                                        "",
                                        "",
                                        "м.",
                                        new BigDecimal("6.000000"),
                                        fx.warehouseId.value(),
                                        fx.cellId.value())));
        assertThrows(
                InvalidWarehouseStateException.class,
                () ->
                        api.executeWarehouseOperation(
                                ExecuteOperationCommand.receipt(
                                        fx.article,
                                        fx.article,
                                        "",
                                        "",
                                        "м.",
                                        new BigDecimal("6.000000"),
                                        fx.warehouseId.value(),
                                        fx.cellId.value())));
        assertTrue(stockPositions.findByMaterial(fx.material).isEmpty());

        List<ReceiptBarGroup> groups =
                List.of(new ReceiptBarGroup(new BigDecimal("6000"), 1));
        api.receive(
                new ReceiptCommand(
                        fx.article,
                        fx.article,
                        "",
                        "",
                        "м.",
                        new BigDecimal("6.000000"),
                        fx.warehouseId.value(),
                        fx.cellId.value(),
                        groups));
        api.executeWarehouseOperation(
                ExecuteOperationCommand.receipt(
                        fx.article,
                        fx.article,
                        "",
                        "",
                        "м.",
                        new BigDecimal("6.500000"),
                        fx.warehouseId.value(),
                        fx.cellId.value(),
                        List.of(new ReceiptBarGroup(new BigDecimal("6500"), 1))));

        StockPosition position = position(fx);
        assertEquals(0, position.quantity().value().compareTo(new BigDecimal("12.500000")));
        StockPositionDimensionalComposition composition =
                compositions.findByStockPositionId(position.id()).orElseThrow();
        assertEquals(2, composition.groups().size());
        composition.requireConsistentWith(position.quantity());
        assertEquals(2, movements.findHistoryByStockPosition(position.id()).size());
        assertEquals(
                WarehouseStockAccountingMethod.BAR_LENGTH,
                dimensionalSettings.findAccountingMethod(fx.material.id()).orElseThrow());
    }

    @Test
    void repeatedExecutionOfCompletedReceiptDoesNotIncreaseStockOrComposition() {
        Fixture fx = fixture("BAR-REPEAT", "м.");
        assignBarLength(fx.material);
        WarehouseOperation completed = receipts.receive(barReceipt(fx, "6.000000", group("6000", 1)));

        assertThrows(
                InvalidWarehouseStateException.class, () -> operationEngine.execute(completed.id()));

        StockPosition position = position(fx);
        assertEquals(0, position.quantity().value().compareTo(new BigDecimal("6.000000")));
        assertEquals(
                1,
                compositions
                        .findByStockPositionId(position.id())
                        .orElseThrow()
                        .groups()
                        .getFirst()
                        .barCount());
        assertEquals(1, movements.findHistoryByStockPosition(position.id()).size());
        assertEquals(WarehouseOperationStatus.COMPLETED, operations.findById(completed.id()).orElseThrow().status());
    }

    @Test
    void concurrentCreationOfNewStockPositionStaysConsistent() throws Exception {
        Fixture fx = fixture("BAR-NEW", "м.");
        assignBarLength(fx.material);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger successes = new AtomicInteger();
        try {
            List<Future<?>> futures = new ArrayList<>();
            for (int i = 0; i < 2; i++) {
                futures.add(
                        pool.submit(
                                () -> {
                                    start.await();
                                    receipts.receive(barReceipt(fx, "6.000000", group("6000", 1)));
                                    successes.incrementAndGet();
                                    return null;
                                }));
            }
            start.countDown();
            for (Future<?> future : futures) {
                try {
                    future.get(30, TimeUnit.SECONDS);
                } catch (Exception ignored) {
                    // Unique stock identity or optimistic lock may reject one writer.
                }
            }
        } finally {
            pool.shutdownNow();
        }

        StockPosition position = position(fx);
        StockPositionDimensionalComposition composition =
                compositions.findByStockPositionId(position.id()).orElseThrow();
        composition.requireConsistentWith(position.quantity());
        int movementsCount = movements.findHistoryByStockPosition(position.id()).size();
        assertEquals(successes.get(), movementsCount);
        assertEquals(successes.get(), composition.groups().getFirst().barCount());
        assertTrue(successes.get() >= 1 && successes.get() <= 2);
        Integer completed =
                jdbc.queryForObject(
                        """
                        SELECT COUNT(*) FROM warehouse.warehouse_operations
                        WHERE material_reference_id = ? AND status = 'COMPLETED'
                        """,
                        Integer.class,
                        fx.material.id().value());
        assertEquals(successes.get(), completed);
    }

    @Test
    void confirmedBarGroupsOnNonBarLengthMoveAreRejected() {
        Fixture fx = fixture("MOVE-LEGACY", "шт.");
        StorageCellId destination = StorageCellId.generate();
        catalog.insert(StorageCell.create(destination, fx.warehouseId, "R-02"));
        receipts.receive(
                new ReceiptRequest(
                        fx.article,
                        fx.article,
                        "",
                        "",
                        "шт.",
                        StockQuantity.of(4),
                        fx.warehouseId,
                        fx.cellId));
        WarehouseApi api = WarehouseIntegrationTestSupport.createApiBundle(dataSource, CLOCK).api();

        assertThrows(
                InvalidWarehouseStateException.class,
                () ->
                        api.executeWarehouseOperation(
                                new ExecuteOperationCommand(
                                        OperationKind.MOVE,
                                        null,
                                        BigDecimal.ONE,
                                        fx.warehouseId.value(),
                                        fx.cellId.value(),
                                        fx.warehouseId.value(),
                                        destination.value(),
                                        null,
                                        null,
                                        null,
                                        null,
                                        fx.material.id().value(),
                                        null,
                                        List.of(new ReceiptBarGroup(new BigDecimal("6000"), 1)))));

        assertTrue(dimensionalSettings.findAccountingMethod(fx.material.id()).isEmpty());
        stockPositions.findByMaterial(fx.material).forEach(
                position -> assertTrue(compositions.findByStockPositionId(position.id()).isEmpty()));
    }

    private WarehouseReceiptService receiptService(
            StockPositionDimensionalCompositionRepository compositionRepository) {
        operationEngine =
                new WarehouseOperationEngine(
                        operations,
                        stockPositions,
                        movements,
                        transactionTemplate,
                        CLOCK,
                        UnauthenticatedAuthenticationService.INSTANCE);
        return new WarehouseReceiptService(
                operationEngine,
                stockPositions,
                materials,
                dimensionalSettings,
                compositionRepository,
                transactionTemplate);
    }

    private Fixture fixture(String article, String unit) {
        WarehouseId warehouseId = WarehouseId.generate();
        StorageCellId cellId = StorageCellId.generate();
        catalog.insert(Warehouse.create(warehouseId, article, article));
        catalog.insert(StorageCell.create(cellId, warehouseId, "R-01"));
        MaterialReference material =
                materials.create(MaterialReference.create(article, article, "", "", unit));
        return new Fixture(article, warehouseId, cellId, material);
    }

    private void assignBarLength(MaterialReference material) {
        dimensionalSettings.saveAccountingMethod(
                material.id(), WarehouseStockAccountingMethod.BAR_LENGTH);
        dimensionalSettings.saveBarLengthActivated(material.id(), true);
    }

    private ReceiptRequest barReceipt(
            Fixture fx, String quantity, ReceiptRequest.ConfirmedBarGroup... groups) {
        return new ReceiptRequest(
                fx.article,
                fx.article,
                "",
                "",
                "м.",
                StockQuantity.of(new BigDecimal(quantity)),
                fx.warehouseId,
                fx.cellId,
                List.of(groups));
    }

    private static ReceiptRequest.ConfirmedBarGroup group(String lengthMm, int barCount) {
        return new ReceiptRequest.ConfirmedBarGroup(new BigDecimal(lengthMm), barCount);
    }

    private StockPosition position(Fixture fx) {
        return stockPositions
                .findByNaturalKey(fx.warehouseId, fx.cellId, fx.material, StockState.AVAILABLE)
                .orElseThrow();
    }

    private void assertMovementLinked(
            StockPosition position, WarehouseOperation operation, String delta) {
        List<WarehouseMovement> history = movements.findHistoryByStockPosition(position.id());
        assertEquals(1, history.size());
        assertEquals(0, history.getFirst().quantityDelta().compareTo(new BigDecimal(delta)));
        assertEquals(operation.id(), history.getFirst().warehouseOperationId().orElseThrow());
    }

    private record Fixture(
            String article, WarehouseId warehouseId, StorageCellId cellId, MaterialReference material) {}
}
