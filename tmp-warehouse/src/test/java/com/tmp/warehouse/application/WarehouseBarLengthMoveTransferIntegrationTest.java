package com.tmp.warehouse.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tmp.security.api.AuthenticationService;
import com.tmp.security.api.Login;
import com.tmp.security.api.SessionId;
import com.tmp.security.api.SessionSummary;
import com.tmp.security.api.UserId;
import com.tmp.warehouse.api.WarehouseApi;
import com.tmp.warehouse.api.WarehouseApi.CreateStorageCellCommand;
import com.tmp.warehouse.api.WarehouseApi.CreateTransferDocumentCommand;
import com.tmp.warehouse.api.WarehouseApi.CreateWarehouseCommand;
import com.tmp.warehouse.api.WarehouseApi.ExecuteOperationCommand;
import com.tmp.warehouse.api.WarehouseApi.ReceiptBarGroup;
import com.tmp.warehouse.api.WarehouseApi.ReceiptCommand;
import com.tmp.warehouse.api.WarehouseApi.ReceiveTransferDocumentCommand;
import com.tmp.warehouse.api.WarehouseApi.RejectTransferDocumentCommand;
import com.tmp.warehouse.api.WarehouseApi.ReturnTransferMaterialsCommand;
import com.tmp.warehouse.api.WarehouseApi.SendTransferDocumentCommand;
import com.tmp.warehouse.api.WarehouseApi.TransferDocumentSendResult;
import com.tmp.warehouse.api.WarehouseApi.TransferDocumentDestinationAllocationInput;
import com.tmp.warehouse.api.WarehouseApi.TransferDocumentLineInput;
import com.tmp.warehouse.api.WarehouseApi.TransferDocumentSourceAllocationInput;
import com.tmp.warehouse.api.WarehouseApi.TransferDocumentView;
import com.tmp.warehouse.domain.InvalidWarehouseStateException;
import com.tmp.warehouse.domain.MaterialReference;
import com.tmp.warehouse.domain.StockPosition;
import com.tmp.warehouse.domain.StockPositionDimensionalComposition;
import com.tmp.warehouse.domain.StockQuantity;
import com.tmp.warehouse.domain.StockState;
import com.tmp.warehouse.domain.StorageCellId;
import com.tmp.warehouse.domain.WarehouseId;
import com.tmp.warehouse.domain.WarehouseOperationId;
import com.tmp.warehouse.domain.WarehouseOperation;
import com.tmp.warehouse.domain.WarehouseStockAccountingMethod;
import com.tmp.warehouse.domain.repository.MaterialReferenceDimensionalSettingsRepository;
import com.tmp.warehouse.domain.repository.MaterialReferenceRepository;
import com.tmp.warehouse.domain.repository.StockPositionDimensionalCompositionRepository;
import com.tmp.warehouse.domain.repository.StockPositionRepository;
import com.tmp.warehouse.domain.repository.WarehouseMovementRepository;
import com.tmp.warehouse.persistence.JdbcMaterialReferenceDimensionalSettingsRepository;
import com.tmp.warehouse.persistence.JdbcMaterialReferenceRepository;
import com.tmp.warehouse.persistence.JdbcStockPositionDimensionalCompositionRepository;
import com.tmp.warehouse.persistence.JdbcStockPositionRepository;
import com.tmp.warehouse.persistence.JdbcTransferSendDimensionalCompositionRepository;
import com.tmp.warehouse.persistence.JdbcWarehouseCatalogRepository;
import com.tmp.warehouse.persistence.JdbcWarehouseMovementRepository;
import com.tmp.warehouse.persistence.JdbcWarehouseOperationRepository;
import com.tmp.warehouse.persistence.JdbcWarehouseStockRepository;
import com.tmp.warehouse.testsupport.WarehouseIntegrationTestSupport;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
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
class WarehouseBarLengthMoveTransferIntegrationTest {

    private static final Clock CLOCK =
            Clock.fixed(Instant.parse("2026-12-28T15:00:00Z"), ZoneOffset.UTC);

    @Container
    private static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>("postgres:16-alpine");

    private static DataSource dataSource;
    private static JdbcTemplate jdbc;

    private JdbcWarehouseCatalogRepository catalog;
    private MaterialReferenceRepository materials;
    private StockPositionRepository stockPositions;
    private WarehouseMovementRepository movements;
    private MaterialReferenceDimensionalSettingsRepository dimensionalSettings;
    private StockPositionDimensionalCompositionRepository compositions;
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
        jdbc.update("DELETE FROM warehouse.transfer_operation_context");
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
        movements = new JdbcWarehouseMovementRepository(jdbc);
        dimensionalSettings = new JdbcMaterialReferenceDimensionalSettingsRepository(jdbc, CLOCK);
        compositions = new JdbcStockPositionDimensionalCompositionRepository(jdbc, CLOCK);
        api =
                WarehouseIntegrationTestSupport.createApiBundle(
                                dataSource,
                                CLOCK,
                                allowAll(),
                                new SessionAuthenticationService(),
                                WarehouseIntegrationTestSupport.permitAllResponsibility())
                        .api();
    }

    @Test
    void fullMoveOfOneLengthKeepsCompositionAndHistoryOperationId() {
        Fixture fx = barFixture("MOVE-ONE");
        receipt(fx, "12.000000", group("6000", 2));
        UUID dest = createCell(fx.sourceWarehouse, "SRC-B");

        api.executeWarehouseOperation(
                ExecuteOperationCommand.move(
                        fx.material.id().value(),
                        new BigDecimal("12.000000"),
                        fx.sourceWarehouse,
                        fx.sourceCell,
                        fx.sourceWarehouse,
                        dest,
                        List.of(group("6000", 2))));

        assertComposition(fx.sourceWarehouse, fx.sourceCell, fx.material, StockState.AVAILABLE, 0, List.of());
        assertComposition(fx.sourceWarehouse, dest, fx.material, StockState.AVAILABLE, 2, List.of(group("6000", 2)));
        assertTrue(
                movements.findHistoryByStockPosition(position(fx.sourceWarehouse, dest, fx.material).id())
                        .stream()
                        .allMatch(movement -> movement.warehouseOperationId().isPresent()));
    }

    @Test
    void partialMoveOfSeveralLengthsAndMergeOnDestination() {
        Fixture fx = barFixture("MOVE-PART");
        receipt(fx, "92.500000", group("6000", 10), group("6500", 5));
        UUID dest = createCell(fx.sourceWarehouse, "SRC-B");
        receiptTo(fx, dest, "6.000000", group("6000", 1));

        api.executeWarehouseOperation(
                ExecuteOperationCommand.move(
                        fx.material.id().value(),
                        new BigDecimal("37.000000"),
                        fx.sourceWarehouse,
                        fx.sourceCell,
                        fx.sourceWarehouse,
                        dest,
                        List.of(group("6000", 4), group("6500", 2))));

        assertComposition(
                fx.sourceWarehouse, fx.sourceCell, fx.material, StockState.AVAILABLE, 9, List.of(group("6000", 6), group("6500", 3)));
        assertComposition(
                fx.sourceWarehouse, dest, fx.material, StockState.AVAILABLE, 7, List.of(group("6000", 5), group("6500", 2)));
    }

    @Test
    void confirmedBarLengthCannotMoveAsMetersWithoutLength() {
        Fixture fx = barFixture("MOVE-METERS");
        receipt(fx, "12.000000", group("6000", 2));
        UUID dest = createCell(fx.sourceWarehouse, "SRC-B");
        assertThrows(
                InvalidWarehouseStateException.class,
                () ->
                        api.executeWarehouseOperation(
                                ExecuteOperationCommand.move(
                                        fx.material.id().value(),
                                        new BigDecimal("12.000000"),
                                        fx.sourceWarehouse,
                                        fx.sourceCell,
                                        fx.sourceWarehouse,
                                        dest)));
        assertComposition(
                fx.sourceWarehouse, fx.sourceCell, fx.material, StockState.AVAILABLE, 2, List.of(group("6000", 2)));
    }

    @Test
    void insufficientLengthQuantityAndMeterageMismatchAreRejected() {
        Fixture fx = barFixture("MOVE-NEG");
        receipt(fx, "92.500000", group("6000", 10), group("6500", 5));
        UUID dest = createCell(fx.sourceWarehouse, "SRC-B");

        assertThrows(
                InvalidWarehouseStateException.class,
                () ->
                        api.executeWarehouseOperation(
                                ExecuteOperationCommand.move(
                                        fx.material.id().value(),
                                        new BigDecimal("66.000000"),
                                        fx.sourceWarehouse,
                                        fx.sourceCell,
                                        fx.sourceWarehouse,
                                        dest,
                                        List.of(group("6000", 11)))));
        assertThrows(
                InvalidWarehouseStateException.class,
                () ->
                        api.executeWarehouseOperation(
                                ExecuteOperationCommand.move(
                                        fx.material.id().value(),
                                        new BigDecimal("24.000000"),
                                        fx.sourceWarehouse,
                                        fx.sourceCell,
                                        fx.sourceWarehouse,
                                        dest,
                                        List.of(group("6000", 3), group("6500", 1)))));
        assertComposition(
                fx.sourceWarehouse,
                fx.sourceCell,
                fx.material,
                StockState.AVAILABLE,
                15,
                List.of(group("6000", 10), group("6500", 5)));
    }

    @Test
    void numericControlScenarioPartialReceiveAndReturn() {
        Fixture fx = barFixture("XFER-CTRL");
        receipt(fx, "92.500000", group("6000", 10), group("6500", 5));
        TransferDocumentView sent =
                send(
                        fx,
                        "37.000000",
                        List.of(group("6000", 4), group("6500", 2)));
        UUID line = sent.lines().getFirst().lineId();

        TransferDocumentView afterSend = api.getTransferDocument(sent.documentId());
        api.receiveTransferDocument(
                new ReceiveTransferDocumentCommand(
                        sent.documentId(),
                        afterSend.operationalRevision(),
                        List.of(
                                new TransferDocumentDestinationAllocationInput(
                                        line,
                                        fx.destinationCell,
                                        new BigDecimal("24.500000"),
                                        List.of(group("6000", 3), group("6500", 1))))));

        assertComposition(
                fx.sourceWarehouse, fx.sourceCell, fx.material, StockState.AVAILABLE, 9, List.of(group("6000", 6), group("6500", 3)));
        assertEquals(0, qty(fx.sourceWarehouse, fx.sourceCell, fx.material, StockState.AVAILABLE).compareTo(new BigDecimal("55.500000")));
        assertComposition(
                fx.sourceWarehouse, fx.sourceCell, fx.material, StockState.IN_TRANSIT, 2, List.of(group("6000", 1), group("6500", 1)));
        assertEquals(0, qty(fx.sourceWarehouse, fx.sourceCell, fx.material, StockState.IN_TRANSIT).compareTo(new BigDecimal("12.500000")));
        assertComposition(
                fx.destinationWarehouse, fx.destinationCell, fx.material, StockState.AVAILABLE, 4, List.of(group("6000", 3), group("6500", 1)));
        assertEquals(0, qty(fx.destinationWarehouse, fx.destinationCell, fx.material, StockState.AVAILABLE).compareTo(new BigDecimal("24.500000")));

        TransferDocumentView pending = api.getTransferDocument(sent.documentId());
        api.returnTransferMaterials(
                new ReturnTransferMaterialsCommand(sent.documentId(), pending.operationalRevision(), List.of()));

        assertComposition(
                fx.sourceWarehouse, fx.sourceCell, fx.material, StockState.AVAILABLE, 11, List.of(group("6000", 7), group("6500", 4)));
        assertEquals(0, qty(fx.sourceWarehouse, fx.sourceCell, fx.material, StockState.IN_TRANSIT).compareTo(BigDecimal.ZERO));
        assertEquals(15, globalBars(fx.material));
        assertEquals(0, globalMeters(fx.material).compareTo(new BigDecimal("92.500000")));
    }

    @Test
    void fullSendAndReceiveKeepsComposition() {
        Fixture fx = barFixture("XFER-FULL");
        receipt(fx, "92.500000", group("6000", 10), group("6500", 5));
        TransferDocumentView sent =
                send(fx, "92.500000", List.of(group("6000", 10), group("6500", 5)));
        TransferDocumentView afterSend = api.getTransferDocument(sent.documentId());
        api.receiveTransferDocument(
                new ReceiveTransferDocumentCommand(
                        sent.documentId(),
                        afterSend.operationalRevision(),
                        List.of(
                                new TransferDocumentDestinationAllocationInput(
                                        sent.lines().getFirst().lineId(),
                                        fx.destinationCell,
                                        new BigDecimal("92.500000"),
                                        List.of(group("6000", 10), group("6500", 5))))));
        assertComposition(
                fx.destinationWarehouse,
                fx.destinationCell,
                fx.material,
                StockState.AVAILABLE,
                15,
                List.of(group("6000", 10), group("6500", 5)));
    }

    @Test
    void rejectAndReturnRestoresSourceComposition() {
        Fixture fx = barFixture("XFER-REJ");
        receipt(fx, "37.000000", group("6000", 4), group("6500", 2));
        TransferDocumentView sent =
                send(fx, "37.000000", List.of(group("6000", 4), group("6500", 2)));
        TransferDocumentView afterSend = api.getTransferDocument(sent.documentId());
        api.rejectTransferDocument(
                new RejectTransferDocumentCommand(
                        sent.documentId(), afterSend.operationalRevision(), "damaged packing"));
        TransferDocumentView rejected = api.getTransferDocument(sent.documentId());
        api.returnTransferMaterials(
                new ReturnTransferMaterialsCommand(sent.documentId(), rejected.operationalRevision(), List.of()));
        assertComposition(
                fx.sourceWarehouse,
                fx.sourceCell,
                fx.material,
                StockState.AVAILABLE,
                6,
                List.of(group("6000", 4), group("6500", 2)));
    }

    @Test
    void cannotReceiveCompositionOfAnotherTransfer() {
        Fixture fx = barFixture("XFER-ISO");
        receipt(fx, "37.000000", group("6000", 4), group("6500", 2));
        TransferDocumentView first =
                send(fx, "24.000000", List.of(group("6000", 4)));
        TransferDocumentView second =
                send(fx, "13.000000", List.of(group("6500", 2)));
        TransferDocumentView firstPosted = api.getTransferDocument(first.documentId());
        assertThrows(
                InvalidWarehouseStateException.class,
                () ->
                        api.receiveTransferDocument(
                                new ReceiveTransferDocumentCommand(
                                        first.documentId(),
                                        firstPosted.operationalRevision(),
                                        List.of(
                                                new TransferDocumentDestinationAllocationInput(
                                                        first.lines().getFirst().lineId(),
                                                        fx.destinationCell,
                                                        new BigDecimal("13.000000"),
                                                        List.of(group("6500", 2)))))));
        TransferDocumentView secondPosted = api.getTransferDocument(second.documentId());
        api.receiveTransferDocument(
                new ReceiveTransferDocumentCommand(
                        second.documentId(),
                        secondPosted.operationalRevision(),
                        List.of(
                                new TransferDocumentDestinationAllocationInput(
                                        second.lines().getFirst().lineId(),
                                        fx.destinationCell,
                                        new BigDecimal("13.000000"),
                                        List.of(group("6500", 2))))));
        assertComposition(
                fx.destinationWarehouse,
                fx.destinationCell,
                fx.material,
                StockState.AVAILABLE,
                2,
                List.of(group("6500", 2)));
        TransferDocumentView firstAfter = api.getTransferDocument(first.documentId());
        api.receiveTransferDocument(
                new ReceiveTransferDocumentCommand(
                        first.documentId(),
                        firstAfter.operationalRevision(),
                        List.of(
                                new TransferDocumentDestinationAllocationInput(
                                        first.lines().getFirst().lineId(),
                                        fx.destinationCell,
                                        new BigDecimal("24.000000"),
                                        List.of(group("6000", 4))))));
        assertComposition(
                fx.destinationWarehouse,
                fx.destinationCell,
                fx.material,
                StockState.AVAILABLE,
                6,
                List.of(group("6000", 4), group("6500", 2)));
    }

    @Test
    void repeatReceiveOfTheSameTransferPartIsRejected() {
        Fixture fx = barFixture("XFER-REPEAT");
        receipt(fx, "12.000000", group("6000", 2));
        TransferDocumentView sent = send(fx, "12.000000", List.of(group("6000", 2)));
        TransferDocumentView afterSend = api.getTransferDocument(sent.documentId());
        api.receiveTransferDocument(
                new ReceiveTransferDocumentCommand(
                        sent.documentId(),
                        afterSend.operationalRevision(),
                        List.of(
                                new TransferDocumentDestinationAllocationInput(
                                        sent.lines().getFirst().lineId(),
                                        fx.destinationCell,
                                        new BigDecimal("12.000000"),
                                        List.of(group("6000", 2))))));
        TransferDocumentView closed = api.getTransferDocument(sent.documentId());
        assertThrows(
                RuntimeException.class,
                () ->
                        api.receiveTransferDocument(
                                new ReceiveTransferDocumentCommand(
                                        sent.documentId(),
                                        closed.operationalRevision(),
                                        List.of(
                                                new TransferDocumentDestinationAllocationInput(
                                                        sent.lines().getFirst().lineId(),
                                                        fx.destinationCell,
                                                        new BigDecimal("12.000000"),
                                                        List.of(group("6000", 2)))))));
        assertComposition(
                fx.destinationWarehouse,
                fx.destinationCell,
                fx.material,
                StockState.AVAILABLE,
                2,
                List.of(group("6000", 2)));
    }

    @Test
    void concurrentPartialReceiveAcceptsOnlyOneSettlement() throws Exception {
        Fixture fx = barFixture("XFER-CONC");
        receipt(fx, "24.000000", group("6000", 4));
        TransferDocumentView sent = send(fx, "24.000000", List.of(group("6000", 4)));
        TransferDocumentView afterSend = api.getTransferDocument(sent.documentId());
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger successes = new AtomicInteger();
        try {
            List<Future<?>> futures =
                    List.of(
                            pool.submit(() -> receiveConcurrent(fx, sent, afterSend, start, successes)),
                            pool.submit(() -> receiveConcurrent(fx, sent, afterSend, start, successes)));
            start.countDown();
            for (Future<?> future : futures) {
                future.get(30, TimeUnit.SECONDS);
            }
        } finally {
            pool.shutdownNow();
        }
        assertEquals(1, successes.get());
        assertComposition(
                fx.destinationWarehouse,
                fx.destinationCell,
                fx.material,
                StockState.AVAILABLE,
                2,
                List.of(group("6000", 2)));
    }

    @Test
    void lengthUnknownTransferPreservesUnknownComposition() {
        Fixture unknown = assignedBarFixture("XFER-UNK");
        stockPositions.create(
                StockPosition.of(
                        WarehouseId.of(unknown.sourceWarehouse),
                        StorageCellId.of(unknown.sourceCell),
                        unknown.material,
                        StockState.AVAILABLE,
                        StockQuantity.of(new BigDecimal("12.500000"))));
        compositions.save(
                StockPositionDimensionalComposition.lengthUnknown(
                        position(unknown.sourceWarehouse, unknown.sourceCell, unknown.material).id()));
        TransferDocumentView draft =
                api.createTransferDocument(
                        new CreateTransferDocumentCommand(
                                unknown.sourceWarehouse,
                                unknown.destinationWarehouse,
                                List.of(
                                        new TransferDocumentLineInput(
                                                null,
                                                unknown.material.id().value(),
                                                new BigDecimal("12.500000"),
                                                1))));
        api.sendTransferDocument(
                new SendTransferDocumentCommand(
                        draft.documentId(),
                        draft.documentVersion(),
                        draft.payloadRevision(),
                        List.of(
                                new TransferDocumentSourceAllocationInput(
                                        draft.lines().getFirst().lineId(),
                                        unknown.sourceCell,
                                        new BigDecimal("12.500000")))));
        TransferDocumentView sent = api.getTransferDocument(draft.documentId());
        api.receiveTransferDocument(
                new ReceiveTransferDocumentCommand(
                        sent.documentId(),
                        sent.operationalRevision(),
                        List.of(
                                new TransferDocumentDestinationAllocationInput(
                                        sent.lines().getFirst().lineId(),
                                        unknown.destinationCell,
                                        new BigDecimal("12.500000")))));
        assertTrue(
                compositions
                        .findByStockPositionId(
                                position(
                                                unknown.destinationWarehouse,
                                                unknown.destinationCell,
                                                unknown.material)
                                        .id())
                        .orElseThrow()
                        .isLengthUnknown());
        assertEquals(
                0,
                qty(
                                unknown.destinationWarehouse,
                                unknown.destinationCell,
                                unknown.material,
                                StockState.AVAILABLE)
                        .compareTo(new BigDecimal("12.500000")));
    }

    @Test
    void unactivatedMaterialKeepsQuantitativeTransfer() {
        Fixture fx = fixture("LEGACY-XFER", "м.");
        api.receive(
                new ReceiptCommand(
                        fx.article,
                        fx.article,
                        "",
                        "",
                        "м.",
                        new BigDecimal("8.000000"),
                        fx.sourceWarehouse,
                        fx.sourceCell));
        TransferDocumentView draft =
                api.createTransferDocument(
                        new CreateTransferDocumentCommand(
                                fx.sourceWarehouse,
                                fx.destinationWarehouse,
                                List.of(
                                        new TransferDocumentLineInput(
                                                null, fx.material.id().value(), new BigDecimal("8.000000"), 1))));
        api.sendTransferDocument(
                new SendTransferDocumentCommand(
                        draft.documentId(),
                        draft.documentVersion(),
                        draft.payloadRevision(),
                        List.of(
                                new TransferDocumentSourceAllocationInput(
                                        draft.lines().getFirst().lineId(),
                                        fx.sourceCell,
                                        new BigDecimal("8.000000")))));
        TransferDocumentView sent = api.getTransferDocument(draft.documentId());
        api.receiveTransferDocument(
                new ReceiveTransferDocumentCommand(
                        sent.documentId(),
                        sent.operationalRevision(),
                        List.of(
                                new TransferDocumentDestinationAllocationInput(
                                        sent.lines().getFirst().lineId(),
                                        fx.destinationCell,
                                        new BigDecimal("8.000000")))));
        assertEquals(
                0,
                qty(fx.destinationWarehouse, fx.destinationCell, fx.material, StockState.AVAILABLE)
                        .compareTo(new BigDecimal("8.000000")));
        assertTrue(
                compositions
                        .findByStockPositionId(
                                position(fx.destinationWarehouse, fx.destinationCell, fx.material).id())
                        .isEmpty());
    }

    @Test
    void lengthUnknownAndUnrecordedBarLengthMoveWithoutInventingBars() {
        Fixture unknown = assignedBarFixture("UNK");
        stockPositions.create(
                StockPosition.of(
                        WarehouseId.of(unknown.sourceWarehouse),
                        StorageCellId.of(unknown.sourceCell),
                        unknown.material,
                        StockState.AVAILABLE,
                        StockQuantity.of(new BigDecimal("12.500000"))));
        compositions.save(
                StockPositionDimensionalComposition.lengthUnknown(
                        position(unknown.sourceWarehouse, unknown.sourceCell, unknown.material).id()));
        UUID destUnknown = createCell(unknown.sourceWarehouse, "UNK-B");
        api.executeWarehouseOperation(
                ExecuteOperationCommand.move(
                        unknown.material.id().value(),
                        new BigDecimal("12.500000"),
                        unknown.sourceWarehouse,
                        unknown.sourceCell,
                        unknown.sourceWarehouse,
                        destUnknown));
        assertTrue(
                compositions
                        .findByStockPositionId(
                                position(unknown.sourceWarehouse, destUnknown, unknown.material).id())
                        .orElseThrow()
                        .isLengthUnknown());

        Fixture unrecorded = assignedBarFixture("NR");
        stockPositions.create(
                StockPosition.of(
                        WarehouseId.of(unrecorded.sourceWarehouse),
                        StorageCellId.of(unrecorded.sourceCell),
                        unrecorded.material,
                        StockState.AVAILABLE,
                        StockQuantity.of(new BigDecimal("8.000000"))));
        UUID destUnrecorded = createCell(unrecorded.sourceWarehouse, "NR-B");
        api.executeWarehouseOperation(
                ExecuteOperationCommand.move(
                        unrecorded.material.id().value(),
                        new BigDecimal("8.000000"),
                        unrecorded.sourceWarehouse,
                        unrecorded.sourceCell,
                        unrecorded.sourceWarehouse,
                        destUnrecorded));
        assertTrue(
                compositions
                        .findByStockPositionId(
                                position(unrecorded.sourceWarehouse, destUnrecorded, unrecorded.material)
                                        .id())
                        .isEmpty());
    }

    @Test
    void legacyMeterOnlyAndPieceKeepQuantitativeMove() {
        Fixture piece = fixture("PIECE", "шт.");
        dimensionalSettings.saveAccountingMethod(piece.material.id(), WarehouseStockAccountingMethod.PIECE);
        api.receive(
                new ReceiptCommand(
                        piece.article, piece.article, "", "", "шт.", new BigDecimal("4"), piece.sourceWarehouse, piece.sourceCell));
        UUID dest = createCell(piece.sourceWarehouse, "P-B");
        api.executeWarehouseOperation(
                ExecuteOperationCommand.move(
                        piece.material.id().value(),
                        BigDecimal.ONE,
                        piece.sourceWarehouse,
                        piece.sourceCell,
                        piece.sourceWarehouse,
                        dest));
        assertEquals(0, qty(piece.sourceWarehouse, dest, piece.material, StockState.AVAILABLE).compareTo(BigDecimal.ONE));
        assertTrue(compositions.findByStockPositionId(position(piece.sourceWarehouse, dest, piece.material).id()).isEmpty());

        Fixture meters = fixture("METER", "м.");
        dimensionalSettings.saveAccountingMethod(meters.material.id(), WarehouseStockAccountingMethod.METER_ONLY);
        api.receive(
                new ReceiptCommand(
                        meters.article,
                        meters.article,
                        "",
                        "",
                        "м.",
                        new BigDecimal("5.500000"),
                        meters.sourceWarehouse,
                        meters.sourceCell));
        UUID meterDest = createCell(meters.sourceWarehouse, "M-B");
        api.executeWarehouseOperation(
                ExecuteOperationCommand.move(
                        meters.material.id().value(),
                        new BigDecimal("5.500000"),
                        meters.sourceWarehouse,
                        meters.sourceCell,
                        meters.sourceWarehouse,
                        meterDest));
        assertEquals(
                0,
                qty(meters.sourceWarehouse, meterDest, meters.material, StockState.AVAILABLE)
                        .compareTo(new BigDecimal("5.500000")));
        assertTrue(
                compositions
                        .findByStockPositionId(position(meters.sourceWarehouse, meterDest, meters.material).id())
                        .isEmpty());
    }

    @Test
    void fractionalLengthMoveKeepsWarehousePrecision() {
        Fixture fx = barFixture("FRAC");
        receipt(fx, "12.000250", group("6000.125", 2));
        UUID dest = createCell(fx.sourceWarehouse, "F-B");
        api.executeWarehouseOperation(
                ExecuteOperationCommand.move(
                        fx.material.id().value(),
                        new BigDecimal("6.000125"),
                        fx.sourceWarehouse,
                        fx.sourceCell,
                        fx.sourceWarehouse,
                        dest,
                        List.of(group("6000.125", 1))));
        assertComposition(fx.sourceWarehouse, dest, fx.material, StockState.AVAILABLE, 1, List.of(group("6000.125", 1)));
    }

    @Test
    void sequentialShortfallSendPreservesCompositionPerShipment() {
        Fixture fx = barFixture("PART-SEND");
        receipt(fx, "60.000000", group("6000", 10));
        TransferDocumentView draft =
                api.createTransferDocument(
                        new CreateTransferDocumentCommand(
                                fx.sourceWarehouse,
                                fx.destinationWarehouse,
                                List.of(
                                        new TransferDocumentLineInput(
                                                null, fx.material.id().value(), new BigDecimal("60.000000"), 1))));
        UUID lineId = draft.lines().getFirst().lineId();

        TransferDocumentSendResult firstSend =
                api.sendTransferDocument(
                        new SendTransferDocumentCommand(
                                draft.documentId(),
                                draft.documentVersion(),
                                draft.payloadRevision(),
                                List.of(
                                        new TransferDocumentSourceAllocationInput(
                                                lineId,
                                                fx.sourceCell,
                                                new BigDecimal("36.000000"),
                                                List.of(group("6000", 6))))));

        assertNotNull(firstSend.continuationDocumentId());
        assertEquals(1, firstSend.sendOperationIds().size());
        assertComposition(
                fx.sourceWarehouse, fx.sourceCell, fx.material, StockState.AVAILABLE, 4, List.of(group("6000", 4)));
        assertComposition(
                fx.sourceWarehouse, fx.sourceCell, fx.material, StockState.IN_TRANSIT, 6, List.of(group("6000", 6)));
        assertEquals(6, outstandingBars(firstSend.sendOperationIds().getFirst(), new BigDecimal("6000")));

        TransferDocumentView continuation = api.getTransferDocument(firstSend.continuationDocumentId());
        assertEquals(0, continuation.lines().getFirst().quantity().compareTo(new BigDecimal("24.000000")));

        assertThrows(
                InvalidWarehouseStateException.class,
                () ->
                        api.sendTransferDocument(
                                new SendTransferDocumentCommand(
                                        continuation.documentId(),
                                        continuation.documentVersion(),
                                        continuation.payloadRevision(),
                                        List.of(
                                                new TransferDocumentSourceAllocationInput(
                                                        continuation.lines().getFirst().lineId(),
                                                        fx.sourceCell,
                                                        new BigDecimal("30.000000"),
                                                        List.of(group("6000", 5)))))));

        TransferDocumentSendResult secondSend =
                api.sendTransferDocument(
                        new SendTransferDocumentCommand(
                                continuation.documentId(),
                                continuation.documentVersion(),
                                continuation.payloadRevision(),
                                List.of(
                                        new TransferDocumentSourceAllocationInput(
                                                continuation.lines().getFirst().lineId(),
                                                fx.sourceCell,
                                                new BigDecimal("24.000000"),
                                                List.of(group("6000", 4))))));

        assertComposition(fx.sourceWarehouse, fx.sourceCell, fx.material, StockState.AVAILABLE, 0, List.of());
        assertComposition(
                fx.sourceWarehouse, fx.sourceCell, fx.material, StockState.IN_TRANSIT, 10, List.of(group("6000", 10)));
        assertEquals(6, outstandingBars(firstSend.sendOperationIds().getFirst(), new BigDecimal("6000")));
        assertEquals(4, outstandingBars(secondSend.sendOperationIds().getFirst(), new BigDecimal("6000")));

        TransferDocumentView afterFirstSend = api.getTransferDocument(draft.documentId());
        assertThrows(
                InvalidWarehouseStateException.class,
                () ->
                        api.receiveTransferDocument(
                                new ReceiveTransferDocumentCommand(
                                        draft.documentId(),
                                        afterFirstSend.operationalRevision(),
                                        List.of(
                                                new TransferDocumentDestinationAllocationInput(
                                                        lineId,
                                                        fx.destinationCell,
                                                        new BigDecimal("42.000000"),
                                                        List.of(group("6000", 7)))))));
    }

    @Test
    void twoTransfersInSharedInTransitIsolateLengthsThroughPartialLifecycle() {
        Fixture fx = barFixture("IN-TRANSIT-ISO");
        receipt(fx, "90.000000", group("6000", 10), group("5000", 6));
        TransferDocumentView firstDoc =
                api.createTransferDocument(
                        new CreateTransferDocumentCommand(
                                fx.sourceWarehouse,
                                fx.destinationWarehouse,
                                List.of(
                                        new TransferDocumentLineInput(
                                                null,
                                                fx.material.id().value(),
                                                new BigDecimal("30.000000"),
                                                1))));
        api.sendTransferDocument(
                new SendTransferDocumentCommand(
                        firstDoc.documentId(),
                        firstDoc.documentVersion(),
                        firstDoc.payloadRevision(),
                        List.of(
                                new TransferDocumentSourceAllocationInput(
                                        firstDoc.lines().getFirst().lineId(),
                                        fx.sourceCell,
                                        new BigDecimal("30.000000"),
                                        List.of(group("6000", 5))))));

        TransferDocumentView secondDoc =
                api.createTransferDocument(
                        new CreateTransferDocumentCommand(
                                fx.sourceWarehouse,
                                fx.destinationWarehouse,
                                List.of(
                                        new TransferDocumentLineInput(
                                                null,
                                                fx.material.id().value(),
                                                new BigDecimal("30.000000"),
                                                1))));
        TransferDocumentSendResult secondSend =
                api.sendTransferDocument(
                        new SendTransferDocumentCommand(
                                secondDoc.documentId(),
                                secondDoc.documentVersion(),
                                secondDoc.payloadRevision(),
                                List.of(
                                        new TransferDocumentSourceAllocationInput(
                                                secondDoc.lines().getFirst().lineId(),
                                                fx.sourceCell,
                                                new BigDecimal("30.000000"),
                                                List.of(group("5000", 6))))));

        assertComposition(
                fx.sourceWarehouse,
                fx.sourceCell,
                fx.material,
                StockState.IN_TRANSIT,
                11,
                List.of(group("5000", 6), group("6000", 5)));

        TransferDocumentView firstPosted = api.getTransferDocument(firstDoc.documentId());
        assertThrows(
                InvalidWarehouseStateException.class,
                () ->
                        api.receiveTransferDocument(
                                new ReceiveTransferDocumentCommand(
                                        firstDoc.documentId(),
                                        firstPosted.operationalRevision(),
                                        List.of(
                                                new TransferDocumentDestinationAllocationInput(
                                                        firstDoc.lines().getFirst().lineId(),
                                                        fx.destinationCell,
                                                        new BigDecimal("30.000000"),
                                                        List.of(group("5000", 6)))))));

        assertThrows(
                InvalidWarehouseStateException.class,
                () ->
                        api.receiveTransferDocument(
                                new ReceiveTransferDocumentCommand(
                                        firstDoc.documentId(),
                                        firstPosted.operationalRevision(),
                                        List.of(
                                                new TransferDocumentDestinationAllocationInput(
                                                        firstDoc.lines().getFirst().lineId(),
                                                        fx.destinationCell,
                                                        new BigDecimal("12.000000"))))));

        api.receiveTransferDocument(
                new ReceiveTransferDocumentCommand(
                        firstDoc.documentId(),
                        firstPosted.operationalRevision(),
                        List.of(
                                new TransferDocumentDestinationAllocationInput(
                                        firstDoc.lines().getFirst().lineId(),
                                        fx.destinationCell,
                                        new BigDecimal("12.000000"),
                                        List.of(group("6000", 2))))));

        TransferDocumentView firstPending = api.getTransferDocument(firstDoc.documentId());
        api.returnTransferMaterials(
                new ReturnTransferMaterialsCommand(
                        firstDoc.documentId(), firstPending.operationalRevision(), List.of()));

        assertComposition(
                fx.sourceWarehouse,
                fx.sourceCell,
                fx.material,
                StockState.IN_TRANSIT,
                6,
                List.of(group("5000", 6)));
        assertEquals(6, outstandingBars(secondSend.sendOperationIds().getFirst(), new BigDecimal("5000")));
        assertEquals(16, globalBars(fx.material));
        assertEquals(0, globalMeters(fx.material).compareTo(new BigDecimal("90.000000")));

        TransferDocumentView secondPosted = api.getTransferDocument(secondDoc.documentId());
        api.receiveTransferDocument(
                new ReceiveTransferDocumentCommand(
                        secondDoc.documentId(),
                        secondPosted.operationalRevision(),
                        List.of(
                                new TransferDocumentDestinationAllocationInput(
                                        secondDoc.lines().getFirst().lineId(),
                                        fx.destinationCell,
                                        new BigDecimal("30.000000"),
                                        List.of(group("5000", 6))))));
        assertComposition(
                fx.destinationWarehouse,
                fx.destinationCell,
                fx.material,
                StockState.AVAILABLE,
                8,
                List.of(group("5000", 6), group("6000", 2)));
    }

    @Test
    void confirmedSendIntoLengthUnknownInTransitOnSameCellIsRejected() {
        Fixture fx = assignedBarFixture("MIX-UNK-FIRST");
        StockPosition available =
                StockPosition.of(
                        WarehouseId.of(fx.sourceWarehouse),
                        StorageCellId.of(fx.sourceCell),
                        fx.material,
                        StockState.AVAILABLE,
                        StockQuantity.of(new BigDecimal("36.500000")));
        stockPositions.create(available);
        compositions.save(StockPositionDimensionalComposition.lengthUnknown(available.id()));

        TransferDocumentView unknownDoc =
                api.createTransferDocument(
                        new CreateTransferDocumentCommand(
                                fx.sourceWarehouse,
                                fx.destinationWarehouse,
                                List.of(
                                        new TransferDocumentLineInput(
                                                null,
                                                fx.material.id().value(),
                                                new BigDecimal("12.500000"),
                                                1))));
        api.sendTransferDocument(
                new SendTransferDocumentCommand(
                        unknownDoc.documentId(),
                        unknownDoc.documentVersion(),
                        unknownDoc.payloadRevision(),
                        List.of(
                                new TransferDocumentSourceAllocationInput(
                                        unknownDoc.lines().getFirst().lineId(),
                                        fx.sourceCell,
                                        new BigDecimal("12.500000")))));
        assertTrue(
                compositions
                        .findByStockPositionId(
                                position(fx.sourceWarehouse, fx.sourceCell, fx.material, StockState.IN_TRANSIT).id())
                        .orElseThrow()
                        .isLengthUnknown());

        TransferDocumentView confirmedDoc =
                api.createTransferDocument(
                        new CreateTransferDocumentCommand(
                                fx.sourceWarehouse,
                                fx.destinationWarehouse,
                                List.of(
                                        new TransferDocumentLineInput(
                                                null,
                                                fx.material.id().value(),
                                                new BigDecimal("24.000000"),
                                                1))));
        assertThrows(
                InvalidWarehouseStateException.class,
                () ->
                        api.sendTransferDocument(
                                new SendTransferDocumentCommand(
                                        confirmedDoc.documentId(),
                                        confirmedDoc.documentVersion(),
                                        confirmedDoc.payloadRevision(),
                                        List.of(
                                                new TransferDocumentSourceAllocationInput(
                                                        confirmedDoc.lines().getFirst().lineId(),
                                                        fx.sourceCell,
                                                        new BigDecimal("24.000000"),
                                                        List.of(group("6000", 4)))))));
    }

    @Test
    void quantitativeSendWithoutGroupsCannotBypassConfirmedCompositionOnSharedCell() {
        Fixture fx = barFixture("MIX-CONF-FIRST");
        receipt(fx, "24.000000", group("6000", 4));
        TransferDocumentView confirmedDoc =
                api.createTransferDocument(
                        new CreateTransferDocumentCommand(
                                fx.sourceWarehouse,
                                fx.destinationWarehouse,
                                List.of(
                                        new TransferDocumentLineInput(
                                                null,
                                                fx.material.id().value(),
                                                new BigDecimal("12.000000"),
                                                1))));
        TransferDocumentSendResult confirmedSend =
                api.sendTransferDocument(
                        new SendTransferDocumentCommand(
                                confirmedDoc.documentId(),
                                confirmedDoc.documentVersion(),
                                confirmedDoc.payloadRevision(),
                                List.of(
                                        new TransferDocumentSourceAllocationInput(
                                                confirmedDoc.lines().getFirst().lineId(),
                                                fx.sourceCell,
                                                new BigDecimal("12.000000"),
                                                List.of(group("6000", 2))))));
        assertEquals(2, outstandingBars(confirmedSend.sendOperationIds().getFirst(), new BigDecimal("6000")));

        TransferDocumentView quantitativeDoc =
                api.createTransferDocument(
                        new CreateTransferDocumentCommand(
                                fx.sourceWarehouse,
                                fx.destinationWarehouse,
                                List.of(
                                        new TransferDocumentLineInput(
                                                null,
                                                fx.material.id().value(),
                                                new BigDecimal("12.000000"),
                                                1))));
        assertThrows(
                InvalidWarehouseStateException.class,
                () ->
                        api.sendTransferDocument(
                                new SendTransferDocumentCommand(
                                        quantitativeDoc.documentId(),
                                        quantitativeDoc.documentVersion(),
                                        quantitativeDoc.payloadRevision(),
                                        List.of(
                                                new TransferDocumentSourceAllocationInput(
                                                        quantitativeDoc.lines().getFirst().lineId(),
                                                        fx.sourceCell,
                                                        new BigDecimal("12.000000"))))));
        assertEquals(2, outstandingBars(confirmedSend.sendOperationIds().getFirst(), new BigDecimal("6000")));
        assertComposition(
                fx.sourceWarehouse, fx.sourceCell, fx.material, StockState.IN_TRANSIT, 2, List.of(group("6000", 2)));
    }

    @Test
    void unrecordedBarLengthSendDoesNotExposeConfirmedOutstandingForQuantitativeReceive() {
        Fixture fx = assignedBarFixture("MIX-UNREC");
        stockPositions.create(
                StockPosition.of(
                        WarehouseId.of(fx.sourceWarehouse),
                        StorageCellId.of(fx.sourceCell),
                        fx.material,
                        StockState.AVAILABLE,
                        StockQuantity.of(new BigDecimal("8.000000"))));
        UUID otherCell = createCell(fx.sourceWarehouse, "U2");
        StockPosition confirmedOther =
                stockPositions.create(
                        StockPosition.of(
                                WarehouseId.of(fx.sourceWarehouse),
                                StorageCellId.of(otherCell),
                                fx.material,
                                StockState.AVAILABLE,
                                StockQuantity.of(new BigDecimal("24.000000"))));
        compositions.save(
                StockPositionDimensionalComposition.confirmed(
                        confirmedOther.id(),
                        List.of(
                                StockPositionDimensionalComposition.BarGroup.of(
                                        com.tmp.warehouse.domain.BarLengthMm.of(new BigDecimal("6000")),
                                        4))));

        TransferDocumentView unrecordedDoc =
                api.createTransferDocument(
                        new CreateTransferDocumentCommand(
                                fx.sourceWarehouse,
                                fx.destinationWarehouse,
                                List.of(
                                        new TransferDocumentLineInput(
                                                null,
                                                fx.material.id().value(),
                                                new BigDecimal("8.000000"),
                                                1))));
        api.sendTransferDocument(
                new SendTransferDocumentCommand(
                        unrecordedDoc.documentId(),
                        unrecordedDoc.documentVersion(),
                        unrecordedDoc.payloadRevision(),
                        List.of(
                                new TransferDocumentSourceAllocationInput(
                                        unrecordedDoc.lines().getFirst().lineId(),
                                        fx.sourceCell,
                                        new BigDecimal("8.000000")))));
        assertEquals(
                0,
                qty(fx.sourceWarehouse, fx.sourceCell, fx.material, StockState.IN_TRANSIT)
                        .compareTo(new BigDecimal("8.000000")));
        assertTrue(
                compositions
                        .findByStockPositionId(
                                position(fx.sourceWarehouse, fx.sourceCell, fx.material, StockState.IN_TRANSIT).id())
                        .isEmpty());

        TransferDocumentView confirmedDoc =
                api.createTransferDocument(
                        new CreateTransferDocumentCommand(
                                fx.sourceWarehouse,
                                fx.destinationWarehouse,
                                List.of(
                                        new TransferDocumentLineInput(
                                                null,
                                                fx.material.id().value(),
                                                new BigDecimal("12.000000"),
                                                1))));
        TransferDocumentSendResult confirmedSend =
                api.sendTransferDocument(
                        new SendTransferDocumentCommand(
                                confirmedDoc.documentId(),
                                confirmedDoc.documentVersion(),
                                confirmedDoc.payloadRevision(),
                                List.of(
                                        new TransferDocumentSourceAllocationInput(
                                                confirmedDoc.lines().getFirst().lineId(),
                                                otherCell,
                                                new BigDecimal("12.000000"),
                                                List.of(group("6000", 2))))));

        TransferDocumentView unrecordedPosted = api.getTransferDocument(unrecordedDoc.documentId());
        api.receiveTransferDocument(
                new ReceiveTransferDocumentCommand(
                        unrecordedDoc.documentId(),
                        unrecordedPosted.operationalRevision(),
                        List.of(
                                new TransferDocumentDestinationAllocationInput(
                                        unrecordedDoc.lines().getFirst().lineId(),
                                        fx.destinationCell,
                                        new BigDecimal("8.000000")))));
        assertEquals(2, outstandingBars(confirmedSend.sendOperationIds().getFirst(), new BigDecimal("6000")));
        assertEquals(
                0,
                qty(fx.destinationWarehouse, fx.destinationCell, fx.material, StockState.IN_TRANSIT)
                        .compareTo(BigDecimal.ZERO));
    }

    @Test
    void rollbackWhenCompositionPersistenceFails() {
        Fixture fx = barFixture("RB");
        receipt(fx, "12.000000", group("6000", 2));
        UUID dest = createCell(fx.sourceWarehouse, "RB-B");
        TransactionTemplate tx = new TransactionTemplate(new DataSourceTransactionManager(dataSource));
        WarehouseOperationEngine engine =
                new WarehouseOperationEngine(
                        new JdbcWarehouseOperationRepository(new JdbcWarehouseStockRepository(jdbc, CLOCK), CLOCK),
                        stockPositions,
                        movements,
                        tx,
                        CLOCK,
                        new SessionAuthenticationService());
        StockPositionDimensionalCompositionRepository failing =
                new StockPositionDimensionalCompositionRepository() {
                    @Override
                    public Optional<StockPositionDimensionalComposition> findByStockPositionId(
                            com.tmp.warehouse.domain.StockPositionId stockPositionId) {
                        return compositions.findByStockPositionId(stockPositionId);
                    }

                    @Override
                    public void save(StockPositionDimensionalComposition composition) {
                        throw new IllegalStateException("forced composition persistence failure");
                    }
                };
        WarehouseMoveService moves =
                new WarehouseMoveService(
                        engine,
                        new WarehouseDimensionalRelocationService(
                                stockPositions,
                                dimensionalSettings,
                                failing,
                                new JdbcTransferSendDimensionalCompositionRepository(jdbc, CLOCK)),
                        tx);
        assertThrows(
                RuntimeException.class,
                () ->
                        moves.move(
                                new MoveRequest(
                                        fx.material,
                                        StockQuantity.of(new BigDecimal("12.000000")),
                                        WarehouseId.of(fx.sourceWarehouse),
                                        StorageCellId.of(fx.sourceCell),
                                        WarehouseId.of(fx.sourceWarehouse),
                                        StorageCellId.of(dest),
                                        List.of(
                                                new ReceiptRequest.ConfirmedBarGroup(
                                                        new BigDecimal("6000"), 2)))));
        assertComposition(
                fx.sourceWarehouse,
                fx.sourceCell,
                fx.material,
                StockState.AVAILABLE,
                2,
                List.of(group("6000", 2)));
        assertTrue(
                stockPositions
                        .findByNaturalKey(
                                WarehouseId.of(fx.sourceWarehouse),
                                StorageCellId.of(dest),
                                fx.material,
                                StockState.AVAILABLE)
                        .isEmpty());
    }

    @Test
    void concurrentMoveOfSameGroupAndRepeatCompletedOperation() throws Exception {
        Fixture fx = barFixture("CONC");
        receipt(fx, "60.000000", group("6000", 10));
        UUID dest = createCell(fx.sourceWarehouse, "C-B");
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger successes = new AtomicInteger();
        try {
            List<Future<?>> futures =
                    List.of(
                            pool.submit(() -> moveConcurrent(fx, dest, start, successes)),
                            pool.submit(() -> moveConcurrent(fx, dest, start, successes)));
            start.countDown();
            for (Future<?> future : futures) {
                future.get(30, TimeUnit.SECONDS);
            }
        } finally {
            pool.shutdownNow();
        }
        assertEquals(1, successes.get());
        assertComposition(
                fx.sourceWarehouse, fx.sourceCell, fx.material, StockState.AVAILABLE, 4, List.of(group("6000", 4)));
        UUID moveOperationId =
                jdbc.queryForObject(
                        "SELECT id FROM warehouse.warehouse_operations WHERE operation_type = 'MOVE' AND status = 'COMPLETED'",
                        UUID.class);
        WarehouseOperationEngine engine =
                new WarehouseOperationEngine(
                        new JdbcWarehouseOperationRepository(new JdbcWarehouseStockRepository(jdbc, CLOCK), CLOCK),
                        stockPositions,
                        movements,
                        new TransactionTemplate(new DataSourceTransactionManager(dataSource)),
                        CLOCK,
                        new SessionAuthenticationService());
        assertThrows(
                RuntimeException.class, () -> engine.execute(WarehouseOperationId.of(moveOperationId)));
    }

    private void receiveConcurrent(
            Fixture fx,
            TransferDocumentView sent,
            TransferDocumentView afterSend,
            CountDownLatch start,
            AtomicInteger successes) {
        try {
            start.await(10, TimeUnit.SECONDS);
            api.receiveTransferDocument(
                    new ReceiveTransferDocumentCommand(
                            sent.documentId(),
                            afterSend.operationalRevision(),
                            List.of(
                                    new TransferDocumentDestinationAllocationInput(
                                            sent.lines().getFirst().lineId(),
                                            fx.destinationCell,
                                            new BigDecimal("12.000000"),
                                            List.of(group("6000", 2))))));
            successes.incrementAndGet();
        } catch (Exception ignored) {
            // Optimistic lock or settlement state may reject the loser.
        }
    }

    private void moveConcurrent(Fixture fx, UUID dest, CountDownLatch start, AtomicInteger successes) {
        try {
            start.await(10, TimeUnit.SECONDS);
            api.executeWarehouseOperation(
                    ExecuteOperationCommand.move(
                            fx.material.id().value(),
                            new BigDecimal("36.000000"),
                            fx.sourceWarehouse,
                            fx.sourceCell,
                            fx.sourceWarehouse,
                            dest,
                            List.of(group("6000", 6))));
            successes.incrementAndGet();
        } catch (Exception ignored) {
            // Optimistic lock or insufficient bars may reject the loser.
        }
    }

    private TransferDocumentView send(Fixture fx, String quantity, List<ReceiptBarGroup> groups) {
        TransferDocumentView draft =
                api.createTransferDocument(
                        new CreateTransferDocumentCommand(
                                fx.sourceWarehouse,
                                fx.destinationWarehouse,
                                List.of(
                                        new TransferDocumentLineInput(
                                                null, fx.material.id().value(), new BigDecimal(quantity), 1))));
        api.sendTransferDocument(
                new SendTransferDocumentCommand(
                        draft.documentId(),
                        draft.documentVersion(),
                        draft.payloadRevision(),
                        List.of(
                                new TransferDocumentSourceAllocationInput(
                                        draft.lines().getFirst().lineId(),
                                        fx.sourceCell,
                                        new BigDecimal(quantity),
                                        groups))));
        return api.getTransferDocument(draft.documentId());
    }

    private Fixture barFixture(String article) {
        Fixture fx = assignedBarFixture(article);
        dimensionalSettings.saveBarLengthActivated(fx.material.id(), true);
        return fx;
    }

    private Fixture assignedBarFixture(String article) {
        Fixture fx = fixture(article, "м.");
        dimensionalSettings.saveAccountingMethod(fx.material.id(), WarehouseStockAccountingMethod.BAR_LENGTH);
        return fx;
    }

    private Fixture fixture(String article, String unit) {
        var source = api.createWarehouse(new CreateWarehouseCommand(article + "-S", article + " source", true));
        var destination =
                api.createWarehouse(new CreateWarehouseCommand(article + "-D", article + " dest", true));
        UUID sourceCell =
                api.createStorageCell(new CreateStorageCellCommand(source.warehouseId(), "A1", true))
                        .storageCellId();
        UUID destCell =
                api.createStorageCell(new CreateStorageCellCommand(destination.warehouseId(), "B1", true))
                        .storageCellId();
        MaterialReference material =
                materials.create(MaterialReference.create(article, article, "", "", unit));
        return new Fixture(
                article,
                source.warehouseId(),
                destination.warehouseId(),
                sourceCell,
                destCell,
                material);
    }

    private void receipt(Fixture fx, String quantity, ReceiptBarGroup... groups) {
        receiptTo(fx, fx.sourceCell, quantity, groups);
    }

    private void receiptTo(Fixture fx, UUID cell, String quantity, ReceiptBarGroup... groups) {
        api.receive(
                new ReceiptCommand(
                        fx.article,
                        fx.article,
                        "",
                        "",
                        "м.",
                        new BigDecimal(quantity),
                        fx.sourceWarehouse,
                        cell,
                        List.of(groups)));
    }

    private UUID createCell(UUID warehouseId, String code) {
        return api.createStorageCell(new CreateStorageCellCommand(warehouseId, code, true)).storageCellId();
    }

    private void assertComposition(
            UUID warehouseId,
            UUID cellId,
            MaterialReference material,
            StockState state,
            int bars,
            List<ReceiptBarGroup> expected) {
        StockPosition position = position(warehouseId, cellId, material, state);
        if (bars == 0 && position.quantity().value().signum() == 0) {
            compositions
                    .findByStockPositionId(position.id())
                    .ifPresent(composition -> assertTrue(composition.groups().isEmpty() || composition.isConfirmedEmpty()));
            return;
        }
        StockPositionDimensionalComposition composition =
                compositions.findByStockPositionId(position.id()).orElseThrow();
        assertEquals(bars, composition.physicalBarCount().orElseThrow());
        assertEquals(expected.size(), composition.groups().size());
        for (int i = 0; i < expected.size(); i++) {
            assertEquals(0, composition.groups().get(i).lengthMm().value().compareTo(expected.get(i).lengthMm()));
            assertEquals(expected.get(i).barCount(), composition.groups().get(i).barCount());
        }
        composition.requireConsistentWith(position.quantity());
    }

    private StockPosition position(UUID warehouseId, UUID cellId, MaterialReference material) {
        return position(warehouseId, cellId, material, StockState.AVAILABLE);
    }

    private StockPosition position(
            UUID warehouseId, UUID cellId, MaterialReference material, StockState state) {
        return stockPositions
                .findByNaturalKey(
                        WarehouseId.of(warehouseId), StorageCellId.of(cellId), material, state)
                .orElseThrow();
    }

    private BigDecimal qty(UUID warehouseId, UUID cellId, MaterialReference material, StockState state) {
        return stockPositions
                .findByNaturalKey(
                        WarehouseId.of(warehouseId), StorageCellId.of(cellId), material, state)
                .map(position -> position.quantity().value())
                .orElse(BigDecimal.ZERO);
    }

    private int globalBars(MaterialReference material) {
        return stockPositions.findByMaterial(material).stream()
                .map(position -> compositions.findByStockPositionId(position.id()))
                .flatMap(Optional::stream)
                .filter(StockPositionDimensionalComposition::isConfirmed)
                .mapToInt(composition -> composition.physicalBarCount().orElse(0))
                .sum();
    }

    private BigDecimal globalMeters(MaterialReference material) {
        return stockPositions.findByMaterial(material).stream()
                .map(position -> position.quantity().value())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private int outstandingBars(UUID sendOperationId, BigDecimal lengthMm) {
        Integer count =
                jdbc.queryForObject(
                        """
                        SELECT COALESCE(SUM(remaining_bar_count), 0)
                        FROM warehouse.transfer_send_bar_groups
                        WHERE send_operation_id = ? AND length_mm = ?
                        """,
                        Integer.class,
                        sendOperationId,
                        lengthMm);
        return count == null ? 0 : count;
    }

    private static ReceiptBarGroup group(String lengthMm, int barCount) {
        return new ReceiptBarGroup(new BigDecimal(lengthMm), barCount);
    }

    private static com.tmp.security.api.AuthorizationService allowAll() {
        return new com.tmp.security.api.AuthorizationService() {
            @Override
            public boolean hasPermission(com.tmp.security.api.PermissionId permissionId) {
                return true;
            }

            @Override
            public void requirePermission(com.tmp.security.api.PermissionId permissionId) {}

            @Override
            public java.util.Set<com.tmp.security.api.PermissionId> effectivePermissions() {
                return java.util.Set.of();
            }
        };
    }

    private record Fixture(
            String article,
            UUID sourceWarehouse,
            UUID destinationWarehouse,
            UUID sourceCell,
            UUID destinationCell,
            MaterialReference material) {}

    private static final class SessionAuthenticationService implements AuthenticationService {
        private final SessionSummary session =
                new SessionSummary(
                        SessionId.of(UUID.fromString("11111111-1111-1111-1111-111111111111")),
                        UserId.of(UUID.fromString("22222222-2222-2222-2222-222222222222")),
                        Login.of("stage8-001e"),
                        Instant.parse("2026-12-28T15:00:00Z"));

        @Override
        public SessionSummary login(Login login, char[] password) {
            return session;
        }

        @Override
        public SessionSummary completePasswordSetup(
                Login login, String activationCode, char[] newPassword, char[] confirmPassword) {
            return session;
        }

        @Override
        public void logout() {}

        @Override
        public Optional<SessionSummary> currentSession() {
            return Optional.of(session);
        }

        @Override
        public boolean isAuthenticated() {
            return true;
        }
    }
}
