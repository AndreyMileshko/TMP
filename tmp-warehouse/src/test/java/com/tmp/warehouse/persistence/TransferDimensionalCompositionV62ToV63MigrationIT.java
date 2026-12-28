package com.tmp.warehouse.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * V63 on a clean schema and on a non-empty V62 warehouse: stock, composition and operation links
 * are preserved; transfer-scoped composition tables appear empty; BAR_LENGTH is not activated.
 */
@Testcontainers
class TransferDimensionalCompositionV62ToV63MigrationIT {

    private static final Instant NOW = Instant.parse("2026-12-28T08:00:00Z");

    @Container
    private static final PostgreSQLContainer<?> CLEAN =
            new PostgreSQLContainer<>("postgres:16-alpine");

    @Container
    private static final PostgreSQLContainer<?> NONEMPTY =
            new PostgreSQLContainer<>("postgres:16-alpine");

    private static JdbcTemplate cleanJdbc;
    private static DataSource nonemptyDataSource;
    private static JdbcTemplate jdbc;

    @BeforeAll
    static void connect() {
        cleanJdbc = jdbc(CLEAN);
        nonemptyDataSource = dataSource(NONEMPTY);
        jdbc = new JdbcTemplate(nonemptyDataSource);
    }

    @Test
    void v63OnCleanDatabaseCreatesTransferCompositionTables() {
        Flyway.configure()
                .dataSource(dataSource(CLEAN))
                .locations("classpath:db/migration")
                .load()
                .migrate();

        assertEquals(1, flywayApplied(cleanJdbc, "63"));
        assertEquals(0, count(cleanJdbc, "warehouse.transfer_allocation_dimensional_compositions"));
        assertEquals(0, count(cleanJdbc, "warehouse.transfer_allocation_bar_groups"));
        assertEquals(0, count(cleanJdbc, "warehouse.transfer_send_dimensional_compositions"));
        assertEquals(0, count(cleanJdbc, "warehouse.transfer_send_bar_groups"));
        Integer barLengthAssignments =
                cleanJdbc.queryForObject(
                        """
                        SELECT COUNT(*) FROM warehouse.material_reference_accounting_settings
                        WHERE accounting_method = 'BAR_LENGTH'
                        """,
                        Integer.class);
        assertEquals(0, barLengthAssignments);
    }

    @Test
    void v63OnNonemptyV62DatabasePreservesStockWithoutInventingTransferComposition() {
        Flyway.configure()
                .dataSource(nonemptyDataSource)
                .locations("classpath:db/migration")
                .target("62")
                .load()
                .migrate();

        UUID warehouseId = UUID.randomUUID();
        UUID cellId = UUID.randomUUID();
        UUID materialId = UUID.randomUUID();
        UUID positionId = UUID.randomUUID();
        UUID operationId = UUID.randomUUID();
        UUID movementId = UUID.randomUUID();

        jdbc.update(
                """
                INSERT INTO warehouse.warehouses (
                    id, code, name, active, version, created_at, updated_at)
                VALUES (?, 'MIG-V63', 'Migration WH', TRUE, 0, ?, ?)
                """,
                warehouseId,
                Timestamp.from(NOW),
                Timestamp.from(NOW));
        jdbc.update(
                """
                INSERT INTO warehouse.storage_cells (
                    id, warehouse_id, code, active, version, created_at, updated_at)
                VALUES (?, ?, 'M-01', TRUE, 0, ?, ?)
                """,
                cellId,
                warehouseId,
                Timestamp.from(NOW),
                Timestamp.from(NOW));
        jdbc.update(
                """
                INSERT INTO warehouse.material_references (
                    id, article, name, color, size, unit_of_measure, created_at, updated_at)
                VALUES (?, 'MIG-V63-PROFILE', 'Profile', 'WHITE', '70mm profile', 'м.', ?, ?)
                """,
                materialId,
                Timestamp.from(NOW),
                Timestamp.from(NOW));
        jdbc.update(
                """
                INSERT INTO warehouse.stock_positions (
                    id, warehouse_id, storage_cell_id, material_reference_id,
                    quantity, stock_state, version, created_at, updated_at)
                VALUES (?, ?, ?, ?, 12.5, 'AVAILABLE', 0, ?, ?)
                """,
                positionId,
                warehouseId,
                cellId,
                materialId,
                Timestamp.from(NOW),
                Timestamp.from(NOW));
        jdbc.update(
                """
                INSERT INTO warehouse.stock_position_dimensional_compositions (
                    stock_position_id, composition_status, created_at, updated_at)
                VALUES (?, 'LENGTH_UNKNOWN', ?, ?)
                """,
                positionId,
                Timestamp.from(NOW),
                Timestamp.from(NOW));
        jdbc.update(
                """
                INSERT INTO warehouse.warehouse_operations (
                    id, operation_type, status, warehouse_id, storage_cell_id,
                    material_reference_id, quantity, stock_state, version,
                    created_at, updated_at)
                VALUES (?, 'RECEIPT', 'COMPLETED', ?, ?, ?, 12.5, 'AVAILABLE', 0, ?, ?)
                """,
                operationId,
                warehouseId,
                cellId,
                materialId,
                Timestamp.from(NOW),
                Timestamp.from(NOW));
        jdbc.update(
                """
                INSERT INTO warehouse.warehouse_movements (
                    id, stock_position_id, operation_type, quantity_delta, created_at, operation_id)
                VALUES (?, ?, 'RECEIPT', 12.5, ?, ?)
                """,
                movementId,
                positionId,
                Timestamp.from(NOW),
                operationId);

        Flyway.configure()
                .dataSource(nonemptyDataSource)
                .locations("classpath:db/migration")
                .load()
                .migrate();

        assertEquals(1, flywayApplied(jdbc, "63"));
        assertEquals(
                0,
                new BigDecimal("12.5")
                        .compareTo(
                                jdbc.queryForObject(
                                        "SELECT quantity FROM warehouse.stock_positions WHERE id = ?",
                                        BigDecimal.class,
                                        positionId)));
        assertEquals(
                "LENGTH_UNKNOWN",
                jdbc.queryForObject(
                        """
                        SELECT composition_status
                        FROM warehouse.stock_position_dimensional_compositions
                        WHERE stock_position_id = ?
                        """,
                        String.class,
                        positionId));
        assertEquals(
                operationId,
                jdbc.queryForObject(
                        "SELECT operation_id FROM warehouse.warehouse_movements WHERE id = ?",
                        UUID.class,
                        movementId));
        assertEquals(0, count(jdbc, "warehouse.transfer_send_dimensional_compositions"));
        assertEquals(0, count(jdbc, "warehouse.transfer_allocation_dimensional_compositions"));
        assertTrue(count(jdbc, "warehouse.stock_positions") >= 1);
    }

    private static DataSource dataSource(PostgreSQLContainer<?> postgres) {
        DriverManagerDataSource ds = new DriverManagerDataSource();
        ds.setUrl(postgres.getJdbcUrl());
        ds.setUsername(postgres.getUsername());
        ds.setPassword(postgres.getPassword());
        ds.setDriverClassName("org.postgresql.Driver");
        return ds;
    }

    private static JdbcTemplate jdbc(PostgreSQLContainer<?> postgres) {
        return new JdbcTemplate(dataSource(postgres));
    }

    private static long count(JdbcTemplate template, String qualifiedTable) {
        Long count = template.queryForObject("SELECT COUNT(*) FROM " + qualifiedTable, Long.class);
        return count == null ? 0L : count;
    }

    private static int flywayApplied(JdbcTemplate template, String version) {
        Integer applied =
                template.queryForObject(
                        "SELECT COUNT(*) FROM flyway_schema_history WHERE version = ? AND success",
                        Integer.class,
                        version);
        return applied == null ? 0 : applied;
    }
}
