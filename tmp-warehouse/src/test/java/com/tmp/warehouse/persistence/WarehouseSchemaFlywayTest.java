package com.tmp.warehouse.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Applies classpath Flyway migrations (platform baseline + V15 warehouse schema) and verifies
 * warehouse tables, referential integrity and non-negative quantity constraints.
 */
@Testcontainers
class WarehouseSchemaFlywayTest {

    @Container
    private static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>("postgres:16-alpine");

    private static JdbcTemplate jdbc;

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

    @Test
    void v15CreatesWarehouseCoreTables() {
        List<String> tables = jdbc.queryForList(
                """
                SELECT table_name FROM information_schema.tables
                WHERE table_schema = 'warehouse'
                ORDER BY table_name
                """,
                String.class);

        assertTrue(
                tables.containsAll(List.of(
                        "warehouses",
                        "storage_cells",
                        "material_references",
                        "stock_positions",
                        "warehouse_movements",
                        "warehouse_operations",
                        "material_reservation_links")),
                () -> "Missing warehouse tables: " + tables);

        Integer reservedState = jdbc.queryForObject(
                """
                SELECT COUNT(*) FROM information_schema.check_constraints
                WHERE constraint_schema = 'warehouse'
                  AND check_clause ILIKE '%RESERVED%'
                """,
                Integer.class);
        assertEquals(0, reservedState, "RESERVED stock state must not exist in schema");

        Integer forbiddenTables = jdbc.queryForObject(
                """
                SELECT COUNT(*) FROM information_schema.tables
                WHERE table_schema = 'warehouse'
                  AND (
                    table_name ILIKE '%batch%'
                    OR table_name ILIKE '%material_master%'
                  )
                """,
                Integer.class);
        assertEquals(0, forbiddenTables);
    }

    @Test
    void flywayRecordsV37DeferredDestinationCellMigration() {
        Integer applied =
                jdbc.queryForObject(
                        """
                        SELECT COUNT(*) FROM flyway_schema_history
                        WHERE version = '37' AND success = TRUE
                        """,
                        Integer.class);
        assertEquals(1, applied);

        String nullable =
                jdbc.queryForObject(
                        """
                        SELECT is_nullable FROM information_schema.columns
                        WHERE table_schema = 'warehouse'
                          AND table_name = 'transfer_operation_context'
                          AND column_name = 'destination_storage_cell_id'
                        """,
                        String.class);
        assertEquals("YES", nullable);

        UUID warehouseId = UUID.randomUUID();
        UUID otherWarehouseId = UUID.randomUUID();
        UUID cellId = UUID.randomUUID();
        UUID operationId = UUID.randomUUID();
        UUID materialId = insertMaterialReference("MAT-V37");

        jdbc.update(
                """
                INSERT INTO warehouse.warehouses (id, code, name, active, version, created_at, updated_at)
                VALUES (?, 'WH-V37A', 'V37 A', TRUE, 0, NOW(), NOW())
                """,
                warehouseId);
        jdbc.update(
                """
                INSERT INTO warehouse.warehouses (id, code, name, active, version, created_at, updated_at)
                VALUES (?, 'WH-V37B', 'V37 B', TRUE, 0, NOW(), NOW())
                """,
                otherWarehouseId);
        jdbc.update(
                """
                INSERT INTO warehouse.storage_cells
                    (id, warehouse_id, code, active, version, created_at, updated_at)
                VALUES (?, ?, 'V37-01', TRUE, 0, NOW(), NOW())
                """,
                cellId,
                warehouseId);
        jdbc.update(
                """
                INSERT INTO warehouse.warehouse_operations (
                    id, operation_type, status, warehouse_id, storage_cell_id, material_reference_id,
                    quantity, stock_state, version, created_at, updated_at)
                VALUES (?, 'TRANSFER_SEND', 'DRAFT', ?, ?, ?, 1, 'IN_TRANSIT', 0, NOW(), NOW())
                """,
                operationId,
                warehouseId,
                cellId,
                materialId);

        // Deferred context with NULL destination cell is allowed.
        jdbc.update(
                """
                INSERT INTO warehouse.transfer_operation_context (
                    operation_id, destination_warehouse_id, destination_storage_cell_id,
                    receive_operation_id)
                VALUES (?, ?, NULL, NULL)
                """,
                operationId,
                otherWarehouseId);

        UUID preserved =
                jdbc.queryForObject(
                        """
                        SELECT destination_storage_cell_id
                        FROM warehouse.transfer_operation_context
                        WHERE operation_id = ?
                        """,
                        UUID.class,
                        operationId);
        assertNull(preserved);

        // Wrong warehouse/cell pair still rejected by composite FK when cell is non-null.
        UUID badOp = UUID.randomUUID();
        jdbc.update(
                """
                INSERT INTO warehouse.warehouse_operations (
                    id, operation_type, status, warehouse_id, storage_cell_id, material_reference_id,
                    quantity, stock_state, version, created_at, updated_at)
                VALUES (?, 'TRANSFER_SEND', 'DRAFT', ?, ?, ?, 1, 'IN_TRANSIT', 0, NOW(), NOW())
                """,
                badOp,
                warehouseId,
                cellId,
                materialId);
        assertThrows(
                DataIntegrityViolationException.class,
                () ->
                        jdbc.update(
                                """
                                INSERT INTO warehouse.transfer_operation_context (
                                    operation_id, destination_warehouse_id, destination_storage_cell_id,
                                    receive_operation_id)
                                VALUES (?, ?, ?, NULL)
                                """,
                                badOp,
                                otherWarehouseId,
                                cellId));

        // Stock tables untouched by V37 (still present; no destructive change).
        Integer stockTable =
                jdbc.queryForObject(
                        """
                        SELECT COUNT(*) FROM information_schema.tables
                        WHERE table_schema = 'warehouse' AND table_name = 'stock_positions'
                        """,
                        Integer.class);
        assertEquals(1, stockTable);
    }

    @Test
    void flywayRecordsV36TransferDocumentMigration() {
        Integer applied =
                jdbc.queryForObject(
                        """
                        SELECT COUNT(*) FROM flyway_schema_history
                        WHERE version = '36' AND success = TRUE
                        """,
                        Integer.class);
        assertEquals(1, applied);

        Integer header =
                jdbc.queryForObject(
                        """
                        SELECT COUNT(*) FROM information_schema.tables
                        WHERE table_schema = 'warehouse'
                          AND table_name = 'transfer_document_payload'
                        """,
                        Integer.class);
        assertEquals(1, header);

        Integer lines =
                jdbc.queryForObject(
                        """
                        SELECT COUNT(*) FROM information_schema.tables
                        WHERE table_schema = 'warehouse'
                          AND table_name = 'transfer_document_lines'
                        """,
                        Integer.class);
        assertEquals(1, lines);

        Integer type =
                jdbc.queryForObject(
                        """
                        SELECT COUNT(*) FROM documents.document_types
                        WHERE id = 'warehouse.transfer'
                        """,
                        Integer.class);
        assertEquals(1, type);
    }

    @Test
    void flywayRecordsV35ResponsibilityMigration() {
        Integer applied =
                jdbc.queryForObject(
                        """
                        SELECT COUNT(*) FROM flyway_schema_history
                        WHERE version = '35' AND success = TRUE
                        """,
                        Integer.class);
        assertEquals(1, applied);

        Integer table =
                jdbc.queryForObject(
                        """
                        SELECT COUNT(*) FROM information_schema.tables
                        WHERE table_schema = 'warehouse'
                          AND table_name = 'warehouse_user_responsibility'
                        """,
                        Integer.class);
        assertEquals(1, table);
    }

    @Test
    void flywayRecordsV15Migration() {
        Integer applied = jdbc.queryForObject(
                """
                SELECT COUNT(*) FROM flyway_schema_history
                WHERE version = '15' AND success = TRUE
                """,
                Integer.class);
        assertEquals(1, applied);
    }

    @Test
    void v22AddsOneTimeReceiveLinkAndUniqueIndex() {
        Integer applied =
                jdbc.queryForObject(
                        """
                        SELECT COUNT(*) FROM flyway_schema_history
                        WHERE version = '22' AND success = TRUE
                        """,
                        Integer.class);
        assertEquals(1, applied);

        Integer receiveColumn =
                jdbc.queryForObject(
                        """
                        SELECT COUNT(*) FROM information_schema.columns
                        WHERE table_schema = 'warehouse'
                          AND table_name = 'transfer_operation_context'
                          AND column_name = 'receive_operation_id'
                        """,
                        Integer.class);
        assertEquals(1, receiveColumn);

        Integer uniqueIndex =
                jdbc.queryForObject(
                        """
                        SELECT COUNT(*) FROM pg_indexes
                        WHERE schemaname = 'warehouse'
                          AND indexname = 'uq_transfer_operation_context_receive_operation_id'
                        """,
                        Integer.class);
        assertEquals(1, uniqueIndex);
    }

    @Test
    void warehouseCodeIsUniqueAndCellBelongsToWarehouse() {
        UUID warehouseId = UUID.randomUUID();
        UUID otherWarehouseId = UUID.randomUUID();
        UUID cellId = UUID.randomUUID();

        jdbc.update(
                """
                INSERT INTO warehouse.warehouses (id, code, name, active, version, created_at, updated_at)
                VALUES (?, 'WH-A', 'Alpha', TRUE, 0, NOW(), NOW())
                """,
                warehouseId);
        jdbc.update(
                """
                INSERT INTO warehouse.warehouses (id, code, name, active, version, created_at, updated_at)
                VALUES (?, 'WH-B', 'Beta', TRUE, 0, NOW(), NOW())
                """,
                otherWarehouseId);

        assertThrows(
                DataIntegrityViolationException.class,
                () -> jdbc.update(
                        """
                        INSERT INTO warehouse.warehouses
                            (id, code, name, active, version, created_at, updated_at)
                        VALUES (?, 'WH-A', 'Dup', TRUE, 0, NOW(), NOW())
                        """,
                        UUID.randomUUID()));

        jdbc.update(
                """
                INSERT INTO warehouse.storage_cells
                    (id, warehouse_id, code, active, version, created_at, updated_at)
                VALUES (?, ?, 'A-01', TRUE, 0, NOW(), NOW())
                """,
                cellId,
                warehouseId);

        UUID materialId = insertMaterialReference("MAT-1");
        assertThrows(
                DataIntegrityViolationException.class,
                () -> jdbc.update(
                        """
                        INSERT INTO warehouse.stock_positions (
                            id, warehouse_id, storage_cell_id, material_reference_id, quantity,
                            stock_state, version, created_at, updated_at)
                        VALUES (?, ?, ?, ?, 1, 'AVAILABLE', 0, NOW(), NOW())
                        """,
                        UUID.randomUUID(),
                        otherWarehouseId,
                        cellId,
                        materialId));
    }

    @Test
    void negativeQuantityRejectedAndReservedStateRejected() {
        UUID warehouseId = UUID.randomUUID();
        UUID cellId = UUID.randomUUID();
        jdbc.update(
                """
                INSERT INTO warehouse.warehouses (id, code, name, active, version, created_at, updated_at)
                VALUES (?, 'WH-Q', 'Qty', TRUE, 0, NOW(), NOW())
                """,
                warehouseId);
        jdbc.update(
                """
                INSERT INTO warehouse.storage_cells
                    (id, warehouse_id, code, active, version, created_at, updated_at)
                VALUES (?, ?, 'Q-01', TRUE, 0, NOW(), NOW())
                """,
                cellId,
                warehouseId);

        UUID negativeMaterialId = insertMaterialReference("MAT-NEG");
        assertThrows(
                DataIntegrityViolationException.class,
                () -> jdbc.update(
                        """
                        INSERT INTO warehouse.stock_positions (
                            id, warehouse_id, storage_cell_id, material_reference_id, quantity,
                            stock_state, version, created_at, updated_at)
                        VALUES (?, ?, ?, ?, -1, 'AVAILABLE', 0, NOW(), NOW())
                        """,
                        UUID.randomUUID(),
                        warehouseId,
                        cellId,
                        negativeMaterialId));

        UUID reservedMaterialId = insertMaterialReference("MAT-RES");
        assertThrows(
                DataIntegrityViolationException.class,
                () -> jdbc.update(
                        """
                        INSERT INTO warehouse.stock_positions (
                            id, warehouse_id, storage_cell_id, material_reference_id, quantity,
                            stock_state, version, created_at, updated_at)
                        VALUES (?, ?, ?, ?, 1, 'RESERVED', 0, NOW(), NOW())
                        """,
                        UUID.randomUUID(),
                        warehouseId,
                        cellId,
                        reservedMaterialId));
    }

    @Test
    void movementRequiresStockPositionAndAllowsQuantityDelta() {
        UUID warehouseId = UUID.randomUUID();
        UUID cellId = UUID.randomUUID();
        UUID positionId = UUID.randomUUID();
        jdbc.update(
                """
                INSERT INTO warehouse.warehouses (id, code, name, active, version, created_at, updated_at)
                VALUES (?, 'WH-M', 'Move', TRUE, 0, NOW(), NOW())
                """,
                warehouseId);
        jdbc.update(
                """
                INSERT INTO warehouse.storage_cells
                    (id, warehouse_id, code, active, version, created_at, updated_at)
                VALUES (?, ?, 'M-01', TRUE, 0, NOW(), NOW())
                """,
                cellId,
                warehouseId);
        UUID materialId = insertMaterialReference("MAT-M");
        jdbc.update(
                """
                INSERT INTO warehouse.stock_positions (
                    id, warehouse_id, storage_cell_id, material_reference_id, quantity,
                    stock_state, version, created_at, updated_at)
                VALUES (?, ?, ?, ?, 10, 'AVAILABLE', 0, NOW(), NOW())
                """,
                positionId,
                warehouseId,
                cellId,
                materialId);

        jdbc.update(
                """
                INSERT INTO warehouse.warehouse_movements
                    (id, stock_position_id, operation_type, quantity_delta, created_at)
                VALUES (?, ?, 'RECEIPT', ?, NOW())
                """,
                UUID.randomUUID(),
                positionId,
                new BigDecimal("5.000000"));

        assertThrows(
                DataIntegrityViolationException.class,
                () -> jdbc.update(
                        """
                        INSERT INTO warehouse.warehouse_movements
                            (id, stock_position_id, operation_type, quantity_delta, created_at)
                        VALUES (?, ?, 'RECEIPT', 1, NOW())
                        """,
                        UUID.randomUUID(),
                        UUID.randomUUID()));
    }

    @Test
    void flywayRecordsV38TransferTaskStateMigration() {
        Integer applied =
                jdbc.queryForObject(
                        """
                        SELECT COUNT(*) FROM flyway_schema_history
                        WHERE version = '38' AND success = TRUE
                        """,
                        Integer.class);
        assertEquals(1, applied);

        Integer tableCount =
                jdbc.queryForObject(
                        """
                        SELECT COUNT(*) FROM information_schema.tables
                        WHERE table_schema = 'warehouse'
                          AND table_name = 'transfer_task_state'
                        """,
                        Integer.class);
        assertEquals(1, tableCount);

        Integer securityFk =
                jdbc.queryForObject(
                        """
                        SELECT COUNT(*) FROM information_schema.table_constraints tc
                        JOIN information_schema.constraint_column_usage ccu
                          ON tc.constraint_name = ccu.constraint_name
                         AND tc.table_schema = ccu.table_schema
                        WHERE tc.table_schema = 'warehouse'
                          AND tc.table_name = 'transfer_task_state'
                          AND tc.constraint_type = 'FOREIGN KEY'
                          AND ccu.table_schema = 'security'
                        """,
                        Integer.class);
        assertEquals(0, securityFk, "working_user_id must not FK to Security");

        Integer documentsFk =
                jdbc.queryForObject(
                        """
                        SELECT COUNT(*) FROM information_schema.table_constraints tc
                        JOIN information_schema.constraint_column_usage ccu
                          ON tc.constraint_name = ccu.constraint_name
                         AND tc.table_schema = ccu.table_schema
                        WHERE tc.table_schema = 'warehouse'
                          AND tc.table_name = 'transfer_task_state'
                          AND tc.constraint_type = 'FOREIGN KEY'
                          AND ccu.table_schema = 'documents'
                        """,
                        Integer.class);
        assertEquals(0, documentsFk, "document_id must not FK to Document Engine schema");

        Integer payloadFk =
                jdbc.queryForObject(
                        """
                        SELECT COUNT(*) FROM information_schema.table_constraints tc
                        JOIN information_schema.constraint_column_usage ccu
                          ON tc.constraint_name = ccu.constraint_name
                         AND tc.table_schema = ccu.table_schema
                        WHERE tc.table_schema = 'warehouse'
                          AND tc.table_name = 'transfer_task_state'
                          AND tc.constraint_type = 'FOREIGN KEY'
                          AND ccu.table_name = 'transfer_document_payload'
                        """,
                        Integer.class);
        assertEquals(1, payloadFk);

        String deleteRule =
                jdbc.queryForObject(
                        """
                        SELECT rc.delete_rule
                          FROM information_schema.referential_constraints rc
                          JOIN information_schema.table_constraints tc
                            ON rc.constraint_name = tc.constraint_name
                           AND rc.constraint_schema = tc.table_schema
                         WHERE tc.table_schema = 'warehouse'
                           AND tc.table_name = 'transfer_task_state'
                           AND tc.constraint_type = 'FOREIGN KEY'
                        """,
                        String.class);
        assertEquals("CASCADE", deleteRule);

        UUID warehouseA = UUID.randomUUID();
        UUID warehouseB = UUID.randomUUID();
        jdbc.update(
                """
                INSERT INTO warehouse.warehouses (id, code, name, active, version, created_at, updated_at)
                VALUES (?, 'V38A', 'V38 A', TRUE, 0, NOW(), NOW()),
                       (?, 'V38B', 'V38 B', TRUE, 0, NOW(), NOW())
                """,
                warehouseA,
                warehouseB);
        UUID documentId = UUID.randomUUID();
        jdbc.update(
                """
                INSERT INTO warehouse.transfer_document_payload (
                    document_id, source_warehouse_id, destination_warehouse_id,
                    payload_schema_version, payload_revision, created_at, updated_at)
                VALUES (?, ?, ?, 1, 0, NOW(), NOW())
                """,
                documentId,
                warehouseA,
                warehouseB);
        UUID opaqueUser = UUID.randomUUID();
        jdbc.update(
                """
                INSERT INTO warehouse.transfer_task_state (
                    document_id, working_user_id, working_since, updated_at)
                VALUES (?, ?, NOW(), NOW())
                """,
                documentId,
                opaqueUser);

        Integer stockBefore =
                jdbc.queryForObject(
                        "SELECT COUNT(*) FROM warehouse.stock_positions", Integer.class);

        jdbc.update(
                "DELETE FROM warehouse.transfer_document_payload WHERE document_id = ?",
                documentId);
        Integer taskRows =
                jdbc.queryForObject(
                        "SELECT COUNT(*) FROM warehouse.transfer_task_state WHERE document_id = ?",
                        Integer.class,
                        documentId);
        assertEquals(0, taskRows);

        Integer stockAfter =
                jdbc.queryForObject(
                        "SELECT COUNT(*) FROM warehouse.stock_positions", Integer.class);
        assertEquals(stockBefore, stockAfter);
    }

    @Test
    void v45AddsProductionAssignmentColumnWithDefaultFalseAndUniqueness() {
        Integer applied =
                jdbc.queryForObject(
                        """
                        SELECT COUNT(*) FROM flyway_schema_history
                        WHERE version = '45' AND success = TRUE
                        """,
                        Integer.class);
        assertEquals(1, applied);

        Integer columnPresent =
                jdbc.queryForObject(
                        """
                        SELECT COUNT(*) FROM information_schema.columns
                        WHERE table_schema = 'warehouse'
                          AND table_name = 'warehouses'
                          AND column_name = 'is_production'
                        """,
                        Integer.class);
        assertEquals(1, columnPresent);

        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        jdbc.update(
                """
                INSERT INTO warehouse.warehouses (
                    id, code, name, active, is_production, version, created_at, updated_at)
                VALUES (?, 'V45-A', 'A', TRUE, FALSE, 0, NOW(), NOW()),
                       (?, 'V45-B', 'B', TRUE, FALSE, 0, NOW(), NOW())
                """,
                a,
                b);

        Boolean defaultA =
                jdbc.queryForObject(
                        "SELECT is_production FROM warehouse.warehouses WHERE id = ?",
                        Boolean.class,
                        a);
        assertEquals(Boolean.FALSE, defaultA);

        jdbc.update("UPDATE warehouse.warehouses SET is_production = TRUE WHERE id = ?", a);

        assertThrows(
                DataIntegrityViolationException.class,
                () ->
                        jdbc.update(
                                "UPDATE warehouse.warehouses SET is_production = TRUE WHERE id = ?",
                                b));

        Integer productionCount =
                jdbc.queryForObject(
                        "SELECT COUNT(*) FROM warehouse.warehouses WHERE is_production = TRUE",
                        Integer.class);
        assertEquals(1, productionCount);
    }

    @Test
    void flywayRecordsV60WarehouseMovementOperationIdMigration() {
        Integer applied =
                jdbc.queryForObject(
                        """
                        SELECT COUNT(*) FROM flyway_schema_history
                        WHERE version = '60' AND success = TRUE
                        """,
                        Integer.class);
        assertEquals(1, applied);

        String nullable =
                jdbc.queryForObject(
                        """
                        SELECT is_nullable FROM information_schema.columns
                        WHERE table_schema = 'warehouse'
                          AND table_name = 'warehouse_movements'
                          AND column_name = 'operation_id'
                        """,
                        String.class);
        assertEquals("YES", nullable);

        Integer fkCount =
                jdbc.queryForObject(
                        """
                        SELECT COUNT(*) FROM information_schema.table_constraints tc
                        JOIN information_schema.key_column_usage kcu
                          ON tc.constraint_name = kcu.constraint_name
                         AND tc.table_schema = kcu.table_schema
                        WHERE tc.table_schema = 'warehouse'
                          AND tc.table_name = 'warehouse_movements'
                          AND tc.constraint_type = 'FOREIGN KEY'
                          AND kcu.column_name = 'operation_id'
                        """,
                        Integer.class);
        assertEquals(1, fkCount);

        Integer indexCount =
                jdbc.queryForObject(
                        """
                        SELECT COUNT(*) FROM pg_indexes
                        WHERE schemaname = 'warehouse'
                          AND tablename = 'warehouse_movements'
                          AND indexname = 'idx_warehouse_movements_operation_id'
                        """,
                        Integer.class);
        assertEquals(1, indexCount);
    }

    private UUID insertMaterialReference(String article) {
        UUID materialId = UUID.randomUUID();
        jdbc.update(
                """
                INSERT INTO warehouse.material_references (
                    id, article, name, color, size, unit_of_measure, created_at, updated_at)
                VALUES (?, ?, ?, '', '', '', NOW(), NOW())
                """,
                materialId,
                article,
                article);
        return materialId;
    }
}
