package com.tmp.warehouse.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
import com.tmp.warehouse.domain.WarehouseOperation;
import com.tmp.warehouse.domain.WarehouseOperationStatus;
import com.tmp.warehouse.domain.repository.WarehouseMovementRepository;
import com.tmp.warehouse.domain.repository.WarehouseOperationRepository;
import com.tmp.warehouse.domain.WarehouseOperationDimensionalFact;
import com.tmp.warehouse.domain.WarehouseStockAccountingMethod;
import com.tmp.warehouse.domain.repository.MaterialReferenceDimensionalSettingsRepository;
import com.tmp.warehouse.domain.repository.MaterialReferenceRepository;
import com.tmp.warehouse.domain.repository.StockPositionDimensionalCompositionRepository;
import com.tmp.warehouse.domain.repository.StockPositionRepository;
import com.tmp.warehouse.domain.repository.WarehouseOperationDimensionalFactRepository;
import com.tmp.warehouse.persistence.JdbcMaterialReferenceDimensionalSettingsRepository;
import com.tmp.warehouse.persistence.JdbcMaterialReferenceRepository;
import com.tmp.warehouse.persistence.JdbcStockPositionDimensionalCompositionRepository;
import com.tmp.warehouse.persistence.JdbcStockPositionRepository;
import com.tmp.warehouse.persistence.JdbcWarehouseCatalogRepository;
import com.tmp.warehouse.persistence.JdbcWarehouseMovementRepository;
import com.tmp.warehouse.persistence.JdbcWarehouseOperationDimensionalFactRepository;
import com.tmp.warehouse.persistence.JdbcWarehouseOperationRepository;
import com.tmp.warehouse.persistence.JdbcWarehouseStockRepository;
import com.tmp.warehouse.testsupport.UnauthenticatedAuthenticationService;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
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
class WarehouseBarLengthConsumptionAdjustmentIntegrationTest {

    private static final Clock CLOCK =
            Clock.fixed(Instant.parse("2026-12-28T16:00:00Z"), ZoneOffset.UTC);

    @Container
    private static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>("postgres:16-alpine");

    private static DataSource dataSource;
    private static JdbcTemplate jdbc;

    private JdbcWarehouseCatalogRepository catalog;
    private MaterialReferenceRepository materials;
    private StockPositionRepository stockPositions;
    private MaterialReferenceDimensionalSettingsRepository dimensionalSettings;
    private StockPositionDimensionalCompositionRepository compositions;
    private WarehouseOperationDimensionalFactRepository operationFacts;
    private WarehouseReceiptService receipts;
    private WarehouseConsumptionService consumptions;
    private WarehouseAdjustmentService adjustments;
    private WarehouseOperationEngine operationEngine;
    private WarehouseOperationRepository operations;
    private WarehouseMovementRepository movements;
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
        jdbc.update("DELETE FROM warehouse.warehouse_operation_bar_groups");
        jdbc.update("DELETE FROM warehouse.warehouse_operation_dimensional_compositions");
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
        operationFacts = new JdbcWarehouseOperationDimensionalFactRepository(jdbc, CLOCK);
        transactionTemplate = new TransactionTemplate(new DataSourceTransactionManager(dataSource));
        WarehouseDimensionalStockMutationService mutation =
                new WarehouseDimensionalStockMutationService(
                        dimensionalSettings, compositions, operationFacts);
        operations = new JdbcWarehouseOperationRepository(stockJdbc, CLOCK);
        movements = new JdbcWarehouseMovementRepository(jdbc);
        operationEngine =
                new WarehouseOperationEngine(
                        operations,
                        stockPositions,
                        movements,
                        transactionTemplate,
                        CLOCK,
                        UnauthenticatedAuthenticationService.INSTANCE);
        receipts =
                new WarehouseReceiptService(
                        operationEngine,
                        stockPositions,
                        materials,
                        dimensionalSettings,
                        compositions,
                        transactionTemplate);
        consumptions =
                new WarehouseConsumptionService(
                        operationEngine, stockPositions, mutation, transactionTemplate);
        adjustments =
                new WarehouseAdjustmentService(
                        operationEngine, stockPositions, mutation, transactionTemplate);
    }

    @Test
    void repeatedExecutionOfCompletedConsumptionDoesNotChangeStockOrComposition() {
        Fixture fx = fixture("REPEAT-C", "м.");
        assignBarLength(fx.material);
        receipts.receive(barReceipt(fx, "12.000000", group("6000", 2)));
        WarehouseOperation completed =
                consumptions.consume(
                        new ConsumptionRequest(
                                fx.material,
                                StockQuantity.of(new BigDecimal("6.000000")),
                                fx.warehouseId,
                                fx.cellId,
                                null,
                                List.of(group("6000", 1))));

        assertThrows(
                InvalidWarehouseStateException.class,
                () -> operationEngine.execute(completed.id()));

        StockPosition position = position(fx);
        assertEquals(0, position.quantity().value().compareTo(new BigDecimal("6.000000")));
        assertEquals(1, compositions.findByStockPositionId(position.id()).orElseThrow().groups().getFirst().barCount());
        assertEquals(2, movements.findHistoryByStockPosition(position.id()).size());
        assertEquals(WarehouseOperationStatus.COMPLETED, operations.findById(completed.id()).orElseThrow().status());
    }

    @Test
    void numericControlScenarioConsumptionPreservesCompositionAndHistoryFact() {
        Fixture fx = fixture("CTRL", "м.");
        assignBarLength(fx.material);
        receipts.receive(barReceipt(fx, "49.500000", group("6000", 5), group("6500", 3)));

        WarehouseOperation consumed =
                consumptions.consume(
                        new ConsumptionRequest(
                                fx.material,
                                StockQuantity.of(new BigDecimal("12.000000")),
                                fx.warehouseId,
                                fx.cellId,
                                null,
                                List.of(group("6000", 2))));

        StockPosition position = position(fx);
        assertEquals(0, position.quantity().value().compareTo(new BigDecimal("37.500000")));
        StockPositionDimensionalComposition after =
                compositions.findByStockPositionId(position.id()).orElseThrow();
        assertEquals(2, after.groups().size());
        assertEquals(3, after.groups().get(0).barCount());
        assertEquals(3, after.groups().get(1).barCount());
        assertEquals(Optional.of(6), after.physicalBarCount());
        after.requireConsistentWith(position.quantity());

        WarehouseOperationDimensionalFact fact =
                operationFacts.findByOperationId(consumed.id()).orElseThrow();
        assertEquals(1, fact.groups().size());
        assertEquals(2, fact.groups().getFirst().barCount());

        BigDecimal movementDelta =
                jdbc.queryForObject(
                        """
                        SELECT quantity_delta
                        FROM warehouse.warehouse_movements
                        WHERE operation_id = ?
                        """,
                        BigDecimal.class,
                        consumed.id().value());
        assertEquals(0, movementDelta.compareTo(new BigDecimal("-12.000000")));

        adjustments.adjust(
                new AdjustmentRequest(
                        fx.material,
                        new BigDecimal("-6.500000"),
                        fx.warehouseId,
                        fx.cellId,
                        "remove one 6500 bar",
                        List.of(group("6500", 1))));
        WarehouseOperationDimensionalFact firstFact =
                operationFacts.findByOperationId(consumed.id()).orElseThrow();
        assertEquals(2, firstFact.groups().getFirst().barCount());
    }

    @Test
    void confirmedConsumptionWithoutCompositionIsRejected() {
        Fixture fx = fixture("BYPASS", "м.");
        assignBarLength(fx.material);
        receipts.receive(barReceipt(fx, "12.000000", group("6000", 2)));
        assertThrows(
                InvalidWarehouseStateException.class,
                () ->
                        consumptions.consume(
                                new ConsumptionRequest(
                                        fx.material,
                                        StockQuantity.of(new BigDecimal("6.000000")),
                                        fx.warehouseId,
                                        fx.cellId)));
    }

    @Test
    void cannotSubstituteLengthWithEqualMeterage() {
        Fixture fx = fixture("SUBST", "м.");
        assignBarLength(fx.material);
        receipts.receive(barReceipt(fx, "12.000000", group("6000", 2)));
        assertThrows(
                InvalidWarehouseStateException.class,
                () ->
                        consumptions.consume(
                                new ConsumptionRequest(
                                        fx.material,
                                        StockQuantity.of(new BigDecimal("12.000000")),
                                        fx.warehouseId,
                                        fx.cellId,
                                        null,
                                        List.of(group("4000", 3)))));
    }

    @Test
    void lengthUnknownConsumesQuantitativelyWithoutOperationFact() {
        Fixture fx = fixture("UNK", "м.");
        dimensionalSettings.saveAccountingMethod(
                fx.material.id(), WarehouseStockAccountingMethod.BAR_LENGTH);
        StockPosition position = positionAfterMeterOnlySeed(fx, "10.000000");
        compositions.save(StockPositionDimensionalComposition.lengthUnknown(position.id()));

        WarehouseOperation consumed =
                consumptions.consume(
                        new ConsumptionRequest(
                                fx.material,
                                StockQuantity.of(new BigDecimal("3.000000")),
                                fx.warehouseId,
                                fx.cellId));
        assertTrue(operationFacts.findByOperationId(consumed.id()).isEmpty());
        assertEquals(0, position(fx).quantity().value().compareTo(new BigDecimal("7.000000")));
    }

    @Test
    void legacyMaterialConsumesWithoutDimensionalRows() {
        Fixture fx = fixture("LEG", "м.");
        jdbc.update(
                """
                INSERT INTO warehouse.stock_positions (
                    id, warehouse_id, storage_cell_id, material_reference_id,
                    stock_state, quantity, version, created_at, updated_at)
                VALUES (?, ?, ?, ?, 'AVAILABLE', 5, 0, NOW(), NOW())
                """,
                java.util.UUID.randomUUID(),
                fx.warehouseId.value(),
                fx.cellId.value(),
                fx.material.id().value());
        WarehouseOperation consumed =
                consumptions.consume(
                        new ConsumptionRequest(
                                fx.material,
                                StockQuantity.of(new BigDecimal("2")),
                                fx.warehouseId,
                                fx.cellId));
        assertTrue(operationFacts.findByOperationId(consumed.id()).isEmpty());
        assertTrue(compositions.findByStockPositionId(position(fx).id()).isEmpty());
    }

    @Test
    void sameMeterageRecompositionViaSequentialStandardAdjustments() {
        Fixture fx = fixture("RECOMP", "м.");
        assignBarLength(fx.material);
        receipts.receive(barReceipt(fx, "12.000000", group("6000", 2)));

        WarehouseOperation remove =
                adjustments.adjust(
                        new AdjustmentRequest(
                                fx.material,
                                new BigDecimal("-12.000000"),
                                fx.warehouseId,
                                fx.cellId,
                                "replace length mix step 1",
                                List.of(group("6000", 2))));
        StockPosition afterRemove = position(fx);
        assertEquals(0, afterRemove.quantity().value().signum());
        StockPositionDimensionalComposition emptyComposition =
                compositions.findByStockPositionId(afterRemove.id()).orElseThrow();
        assertTrue(emptyComposition.isConfirmedEmpty());
        operationFacts.findByOperationId(remove.id()).orElseThrow();

        WarehouseOperation add =
                adjustments.adjust(
                        new AdjustmentRequest(
                                fx.material,
                                new BigDecimal("12.000000"),
                                fx.warehouseId,
                                fx.cellId,
                                "replace length mix step 2",
                                List.of(group("4000", 3))));
        StockPosition afterAdd = position(fx);
        assertEquals(0, afterAdd.quantity().value().compareTo(new BigDecimal("12.000000")));
        StockPositionDimensionalComposition recomposed =
                compositions.findByStockPositionId(afterAdd.id()).orElseThrow();
        assertEquals(1, recomposed.groups().size());
        assertEquals(3, recomposed.groups().getFirst().barCount());
        assertEquals(
                0,
                recomposed.groups().getFirst().lengthMm().value().compareTo(new BigDecimal("4000")));
        recomposed.requireConsistentWith(afterAdd.quantity());
        operationFacts.findByOperationId(add.id()).orElseThrow();
    }

    @Test
    void positiveAndNegativeAdjustmentChangeConfirmedGroups() {
        Fixture fx = fixture("ADJ", "м.");
        assignBarLength(fx.material);
        receipts.receive(barReceipt(fx, "12.000000", group("6000", 2)));

        WarehouseOperation increase =
                adjustments.adjust(
                        new AdjustmentRequest(
                                fx.material,
                                new BigDecimal("6.500000"),
                                fx.warehouseId,
                                fx.cellId,
                                "found bar",
                                List.of(group("6500", 1))));
        StockPositionDimensionalComposition afterIncrease =
                compositions.findByStockPositionId(position(fx).id()).orElseThrow();
        assertEquals(2, afterIncrease.groups().size());
        operationFacts.findByOperationId(increase.id()).orElseThrow();

        WarehouseOperation decrease =
                adjustments.adjust(
                        new AdjustmentRequest(
                                fx.material,
                                new BigDecimal("-6.000000"),
                                fx.warehouseId,
                                fx.cellId,
                                "lost one",
                                List.of(group("6000", 1))));
        StockPositionDimensionalComposition afterDecrease =
                compositions.findByStockPositionId(position(fx).id()).orElseThrow();
        assertEquals(1, afterDecrease.groups().get(0).barCount());
        operationFacts.findByOperationId(decrease.id()).orElseThrow();
    }

    private StockPosition positionAfterMeterOnlySeed(Fixture fx, String qty) {
        jdbc.update(
                """
                INSERT INTO warehouse.stock_positions (
                    id, warehouse_id, storage_cell_id, material_reference_id,
                    stock_state, quantity, version, created_at, updated_at)
                VALUES (?, ?, ?, ?, 'AVAILABLE', ?, 0, NOW(), NOW())
                """,
                java.util.UUID.randomUUID(),
                fx.warehouseId.value(),
                fx.cellId.value(),
                fx.material.id().value(),
                new BigDecimal(qty));
        return position(fx);
    }

    private Fixture fixture(String article, String unit) {
        WarehouseId warehouseId = WarehouseId.generate();
        StorageCellId cellId = StorageCellId.generate();
        catalog.insert(Warehouse.create(warehouseId, article, article));
        catalog.insert(StorageCell.create(cellId, warehouseId, "C-01"));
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

    private record Fixture(
            String article, WarehouseId warehouseId, StorageCellId cellId, MaterialReference material) {}
}