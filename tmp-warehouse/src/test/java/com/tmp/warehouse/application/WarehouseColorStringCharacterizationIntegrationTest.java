package com.tmp.warehouse.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tmp.document.api.DocumentStatus;
import com.tmp.security.api.AuthenticationService;
import com.tmp.security.api.AuthorizationService;
import com.tmp.security.api.Login;
import com.tmp.security.api.PermissionId;
import com.tmp.security.api.SessionId;
import com.tmp.security.api.SessionSummary;
import com.tmp.security.api.UserId;
import com.tmp.warehouse.api.WarehouseApi.CreateStorageCellCommand;
import com.tmp.warehouse.api.WarehouseApi.CreateTransferDocumentCommand;
import com.tmp.warehouse.api.WarehouseApi.CreateWarehouseCommand;
import com.tmp.warehouse.api.WarehouseApi.ExecuteOperationCommand;
import com.tmp.warehouse.api.WarehouseApi.ReceiptCommand;
import com.tmp.warehouse.api.WarehouseApi.TransferDocumentLineInput;
import com.tmp.warehouse.api.WarehouseApi.TransferDocumentView;
import com.tmp.warehouse.api.WarehouseApi.WarehouseHistoryEntryView;
import com.tmp.warehouse.api.WarehouseApi.WarehouseHistoryFilter;
import com.tmp.warehouse.api.WarehouseApi.WarehouseHistoryPage;
import com.tmp.warehouse.api.WarehouseDemandCommandApi;
import com.tmp.warehouse.api.WarehouseDemandCommandApi.AcceptProductionDemandCommand;
import com.tmp.warehouse.api.WarehouseDemandCommandApi.AcceptProductionDemandResult;
import com.tmp.warehouse.api.WarehouseDemandCommandApi.DemandLineRoutingOutcome;
import com.tmp.warehouse.api.WarehouseDemandCommandApi.ProductionDemandLine;
import com.tmp.warehouse.api.WarehouseDemandQueryApi;
import com.tmp.warehouse.application.document.WarehouseTransferDocumentProcessor;
import com.tmp.warehouse.domain.MaterialReference;
import com.tmp.warehouse.persistence.JdbcAvailableStockAggregationQuery;
import com.tmp.warehouse.persistence.JdbcDemandTaskStateRepository;
import com.tmp.warehouse.persistence.JdbcWarehouseDemandFulfillmentReadQuery;
import com.tmp.warehouse.persistence.JdbcWarehouseDemandRepository;
import com.tmp.warehouse.testsupport.WarehouseIntegrationTestSupport;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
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

/**
 * COL-050A: Characterization of Warehouse color string handling — receipt literals, demand exact
 * match, move / transfer / history preservation (no production code changes).
 */
@Testcontainers
class WarehouseColorStringCharacterizationIntegrationTest {

    private static final Clock CLOCK =
            Clock.fixed(Instant.parse("2026-11-29T12:00:00Z"), ZoneOffset.UTC);
    private static final Instant HISTORY_FROM = Instant.parse("2026-11-01T00:00:00Z");
    private static final Instant HISTORY_TO = Instant.parse("2026-12-01T00:00:00Z");
    private static final String ARTICLE_RECEIPT = "COL-050A-RCV";
    private static final String ARTICLE_DEMAND = "COL-050A-DMD";
    private static final String ARTICLE_HISTORY = "COL-050A-HST";
    private static final String SIZE = "6000";
    private static final String UNIT = "шт.";
    private static final UUID API_USER =
            UUID.fromString("cccccccc-cccc-4ccc-8ccc-cccccccccccc");

    @Container
    private static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>("postgres:16-alpine");

    private static DataSource dataSource;
    private static JdbcTemplate jdbc;

    private WarehouseIntegrationTestSupport.ApiBundle bundle;
    private DefaultWarehouseApi api;
    private WarehouseDemandCommandApi demandApi;
    private WarehouseDemandQueryApi demandQuery;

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
    }

    @BeforeEach
    void setUp() {
        clearWarehouseData();
        bundle =
                WarehouseIntegrationTestSupport.createApiBundle(
                        dataSource,
                        CLOCK,
                        allowAllAuth(),
                        authenticationForUser(API_USER),
                        WarehouseIntegrationTestSupport.permitAllResponsibility());
        api = bundle.api();
        registerTransferProcessorIfNeeded();
        demandApi = new DefaultWarehouseDemandCommandApi(
                new MaterialSourceRoutingService(new JdbcAvailableStockAggregationQuery(jdbc)),
                bundle.transferDocumentService(),
                bundle.catalog(),
                bundle.materials(),
                new JdbcWarehouseDemandRepository(jdbc),
                bundle.transferDocuments(),
                new JdbcWarehouseDemandFulfillmentReadQuery(jdbc),
                new JdbcDemandTaskStateRepository(jdbc, CLOCK),
                CLOCK,
                new TransactionTemplate(new DataSourceTransactionManager(dataSource)));
        demandQuery =
                new DefaultWarehouseDemandQueryApi(
                        new JdbcWarehouseDemandRepository(jdbc),
                        new JdbcWarehouseDemandFulfillmentReadQuery(jdbc),
                        new com.tmp.warehouse.persistence.JdbcWarehouseDemandResupplyWaiverRepository(jdbc));
    }

    @Test
    void receiptPreservesDistinctColorLiteralsAndTrimFindsExistingNaturalKey() {
        UUID warehouseId = createWarehouse("WH-CLR-R", "Receipt color WH");
        UUID cellId = createCell(warehouseId, "R-01");

        List<String> colors =
                List.of(
                        "RAL7016",
                        "RAL7016|30",
                        "ral7016",
                        "Белый/RAL7016|30",
                        "Без цвета",
                        "C".repeat(64));

        for (String color : colors) {
            api.receive(receipt(ARTICLE_RECEIPT, color, warehouseId, cellId, "5"));
        }

        List<MaterialReference> materials =
                bundle.materials().findAll().stream()
                        .filter(m -> ARTICLE_RECEIPT.equals(m.article()))
                        .toList();
        assertEquals(6, materials.size(), "each color literal must be a separate MaterialReference");
        for (String expected : colors) {
            assertTrue(
                    materials.stream().anyMatch(m -> expected.equals(m.color())),
                    "stored color must match exactly: " + expected);
        }

        MaterialReference ral7016 =
                materials.stream()
                        .filter(m -> "RAL7016".equals(m.color()))
                        .findFirst()
                        .orElseThrow();
        api.receive(receipt(ARTICLE_RECEIPT, " RAL7016 ", warehouseId, cellId, "3"));

        List<MaterialReference> afterTrim =
                bundle.materials().findAll().stream()
                        .filter(m -> ARTICLE_RECEIPT.equals(m.article()))
                        .toList();
        assertEquals(6, afterTrim.size(), "trimmed color must reuse RAL7016, not create duplicate");
        assertEquals(
                ral7016.id(),
                afterTrim.stream()
                        .filter(m -> "RAL7016".equals(m.color()))
                        .findFirst()
                        .orElseThrow()
                        .id());
    }

    @Test
    void demandExactColorMatchingPreservesSnapshotAndMaterialRouting() {
        UUID destinationId = createWarehouse("WH-CLR-D", "Demand dest");
        UUID sourceId = createWarehouse("WH-CLR-S", "Demand source");
        UUID sourceCell = createCell(sourceId, "S-01");

        api.receive(
                receipt(ARTICLE_DEMAND, "RAL7016", sourceId, sourceCell, "100"));

        AcceptProductionDemandResult pipeMismatch =
                demandApi.acceptProductionDemand(
                        demandCommand(
                                destinationId,
                                demandLine(ARTICLE_DEMAND, "RAL7016|30", "2")));
        assertEquals(
                DemandLineRoutingOutcome.MATERIAL_UNMATCHED,
                pipeMismatch.lineOutcomes().getFirst().outcome());
        assertTrue(pipeMismatch.documents().isEmpty());
        assertEquals(
                "RAL7016|30",
                demandQuery
                        .getDemand(pipeMismatch.demandId())
                        .orElseThrow()
                        .lines()
                        .getFirst()
                        .color());

        AcceptProductionDemandResult caseMismatch =
                demandApi.acceptProductionDemand(
                        demandCommand(
                                destinationId, demandLine(ARTICLE_DEMAND, "ral7016", "2")));
        assertEquals(
                DemandLineRoutingOutcome.MATERIAL_UNMATCHED,
                caseMismatch.lineOutcomes().getFirst().outcome());
        assertTrue(caseMismatch.documents().isEmpty());
        assertEquals(
                "ral7016",
                demandQuery
                        .getDemand(caseMismatch.demandId())
                        .orElseThrow()
                        .lines()
                        .getFirst()
                        .color());

        AcceptProductionDemandResult exactMatch =
                demandApi.acceptProductionDemand(
                        demandCommand(destinationId, demandLine(ARTICLE_DEMAND, "RAL7016", "2")));
        assertEquals(
                DemandLineRoutingOutcome.ROUTED, exactMatch.lineOutcomes().getFirst().outcome());
        assertEquals(1, exactMatch.documents().size());

        String composite = "Белый/RAL7016|30";
        api.receive(receipt(ARTICLE_DEMAND, composite, sourceId, sourceCell, "10"));
        AcceptProductionDemandResult compositeMatch =
                demandApi.acceptProductionDemand(
                        demandCommand(destinationId, demandLine(ARTICLE_DEMAND, composite, "1")));
        assertEquals(
                DemandLineRoutingOutcome.ROUTED,
                compositeMatch.lineOutcomes().getFirst().outcome());
        assertEquals(1, compositeMatch.documents().size());

        String noColorLabel = "Без цвета";
        api.receive(receipt(ARTICLE_DEMAND, noColorLabel, sourceId, sourceCell, "10"));
        AcceptProductionDemandResult noColorMatch =
                demandApi.acceptProductionDemand(
                        demandCommand(
                                destinationId, demandLine(ARTICLE_DEMAND, noColorLabel, "1")));
        assertEquals(
                DemandLineRoutingOutcome.ROUTED, noColorMatch.lineOutcomes().getFirst().outcome());
        assertEquals(1, noColorMatch.documents().size());
        assertEquals(
                noColorLabel,
                demandQuery
                        .getDemand(noColorMatch.demandId())
                        .orElseThrow()
                        .lines()
                        .getFirst()
                        .color());
    }

    @Test
    void moveAndTransferLinePreserveExactColorInHistoryAndDocuments() {
        UUID sourceWh = createWarehouse("WH-CLR-H-S", "History source");
        UUID destWh = createWarehouse("WH-CLR-H-D", "History dest");
        UUID cellFrom = createCell(sourceWh, "H-01");
        UUID cellTo = createCell(sourceWh, "H-02");
        UUID destCell = createCell(destWh, "H-D1");

        String color = "Белый/RAL7016|30";

        assignWarehouseResponsibility(sourceWh);
        assignWarehouseResponsibility(destWh);

        api.receive(receipt(ARTICLE_HISTORY, color, sourceWh, cellFrom, "30"));
        UUID materialId = materialIdByArticleAndColor(ARTICLE_HISTORY, color);

        api.executeWarehouseOperation(
                ExecuteOperationCommand.move(
                        materialId,
                        new BigDecimal("10"),
                        sourceWh,
                        cellFrom,
                        sourceWh,
                        cellTo));

        WarehouseHistoryPage history =
                api.listHistory(
                        sourceWh,
                        new WarehouseHistoryFilter(HISTORY_FROM, HISTORY_TO, null, null),
                        0,
                        50);
        WarehouseHistoryEntryView receiptRow =
                history.content().stream()
                        .filter(e -> "RECEIPT".equals(e.operationType()))
                        .findFirst()
                        .orElseThrow();
        WarehouseHistoryEntryView moveRow =
                history.content().stream()
                        .filter(e -> "MOVE".equals(e.operationType()))
                        .findFirst()
                        .orElseThrow();
        assertEquals(color, receiptRow.materialColor());
        assertEquals(color, moveRow.materialColor());

        TransferDocumentView draft =
                api.createTransferDocument(
                        new CreateTransferDocumentCommand(
                                sourceWh,
                                destWh,
                                List.of(
                                        new TransferDocumentLineInput(
                                                null, materialId, new BigDecimal("5"), 1))));
        assertEquals(DocumentStatus.DRAFT.name(), draft.documentStatus());
        assertEquals(1, draft.lines().size());
        assertEquals(color, draft.lines().getFirst().color());
    }

    private ReceiptCommand receipt(
            String article, String color, UUID warehouseId, UUID cellId, String qty) {
        return new ReceiptCommand(
                article,
                "COL-050A material",
                color,
                SIZE,
                UNIT,
                new BigDecimal(qty),
                warehouseId,
                cellId);
    }

    private AcceptProductionDemandCommand demandCommand(
            UUID destinationId, ProductionDemandLine line) {
        return new AcceptProductionDemandCommand(
                UUID.randomUUID(), destinationId, "COL-050A", List.of(line));
    }

    private ProductionDemandLine demandLine(String article, String color, String qty) {
        return new ProductionDemandLine(
                UUID.randomUUID(),
                article,
                "COL-050A demand material",
                color,
                UNIT,
                null,
                new BigDecimal(qty),
                null);
    }

    private UUID createWarehouse(String code, String name) {
        return api.createWarehouse(new CreateWarehouseCommand(code, name, true)).warehouseId();
    }

    private UUID createCell(UUID warehouseId, String code) {
        return api.createStorageCell(new CreateStorageCellCommand(warehouseId, code, true))
                .storageCellId();
    }

    private void assignWarehouseResponsibility(UUID warehouseId) {
        jdbc.update(
                """
                INSERT INTO warehouse.warehouse_user_responsibility
                    (warehouse_id, user_id, assigned_at)
                VALUES (?, ?, CURRENT_TIMESTAMP)
                """,
                warehouseId,
                API_USER);
    }

    private UUID materialIdByArticleAndColor(String article, String color) {
        return jdbc.queryForObject(
                """
                SELECT id FROM warehouse.material_references
                 WHERE article = ? AND color = ?
                """,
                UUID.class,
                article,
                color);
    }

    private void registerTransferProcessorIfNeeded() {
        if (bundle.documentEngine().registeredTypes().stream()
                .noneMatch(
                        t ->
                                WarehouseTransferDocumentProcessor.DOCUMENT_TYPE_ID.equals(
                                        t.typeId()))) {
            bundle.documentEngine()
                    .registerProcessor(
                            new WarehouseTransferDocumentProcessor(bundle.transferDocuments()));
        }
    }

    private void clearWarehouseData() {
        jdbc.update("DELETE FROM warehouse.demand_task_state");
        jdbc.update("DELETE FROM warehouse.warehouse_demand_transfer_links");
        jdbc.update("DELETE FROM warehouse.warehouse_demand_lines");
        jdbc.update("DELETE FROM warehouse.warehouse_demands");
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
        jdbc.update("DELETE FROM warehouse.warehouse_user_responsibility");
        jdbc.update("DELETE FROM warehouse.transfer_operation_context");
        jdbc.update("DELETE FROM warehouse.material_reservation_links");
        jdbc.update("DELETE FROM warehouse.warehouse_movements");
        jdbc.update("DELETE FROM warehouse.warehouse_operations");
        jdbc.update("DELETE FROM warehouse.stock_positions");
        jdbc.update("DELETE FROM warehouse.storage_cells");
        jdbc.update("DELETE FROM warehouse.warehouses");
        jdbc.update("DELETE FROM warehouse.material_references");
    }

    private static AuthenticationService authenticationForUser(UUID userId) {
        SessionSummary session =
                new SessionSummary(
                        SessionId.generate(),
                        UserId.of(userId),
                        Login.of("col-050a-user"),
                        CLOCK.instant());
        return new AuthenticationService() {
            @Override
            public SessionSummary login(Login login, char[] password) {
                throw new UnsupportedOperationException();
            }

            @Override
            public SessionSummary completePasswordSetup(
                    Login login,
                    String activationCode,
                    char[] newPassword,
                    char[] confirmPassword) {
                throw new UnsupportedOperationException();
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
        };
    }

    private static AuthorizationService allowAllAuth() {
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
}