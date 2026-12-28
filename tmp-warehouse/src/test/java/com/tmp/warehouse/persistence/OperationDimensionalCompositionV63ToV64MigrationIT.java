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
 * V64 on a non-empty V63 warehouse: stock, position composition, operations, movements with
 * {@code operation_id}, and transfer-scoped V63 tables are preserved; operation dimensional fact
 * tables start empty (no backfill of historical operations).
 */
@Testcontainers
class OperationDimensionalCompositionV63ToV64MigrationIT {

    private static final Instant NOW = Instant.parse("2026-12-28T10:00:00Z");

    @Container
    private static final PostgreSQLContainer<?> NONEMPTY =
            new PostgreSQLContainer<>("postgres:16-alpine");

    private static DataSource nonemptyDataSource;
    private static JdbcTemplate jdbc;

    @BeforeAll
    static void connect() {
        nonemptyDataSource = dataSource(NONEMPTY);
        jdbc = new JdbcTemplate(nonemptyDataSource);
    }

    @Test
    void v64OnNonemptyV63PreservesDataWithoutBackfillOfOperationFacts() {
        Flyway.configure()
                .dataSource(nonemptyDataSource)
                .locations("classpath:db/migration")
                .target("63")
                .load()
                .migrate();

        UUID warehouseId = UUID.randomUUID();
        UUID cellId = UUID.randomUUID();
        UUID materialId = UUID.randomUUID();
        UUID positionId = UUID.randomUUID();
        UUID barGroupId = UUID.randomUUID();
        UUID consumptionOperationId = UUID.randomUUID();
        UUID movementId = UUID.randomUUID();
        UUID sendOperationId = UUID.randomUUID();

        jdbc.update(
                """
                INSERT INTO warehouse.warehouses (
                    id, code, name, active, version, created_at, updated_at)
                VALUES (?, 'MIG-V64', 'Migration WH', TRUE, 0, ?, ?)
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
                VALUES (?, 'MIG-V64-PROFILE', 'Profile', 'WHITE', '70mm profile', 'м.', ?, ?)
                """,
                materialId,
                Timestamp.from(NOW),
                Timestamp.from(NOW));
        jdbc.update(
                """
                INSERT INTO warehouse.material_reference_accounting_settings (
                    material_reference_id, accounting_method, created_at, updated_at)
                VALUES (?, 'BAR_LENGTH', ?, ?)
                """,
                materialId,
                Timestamp.from(NOW),
                Timestamp.from(NOW));
        jdbc.update(
                """
                INSERT INTO warehouse.stock_positions (
                    id, warehouse_id, storage_cell_id, material_reference_id,
                    quantity, stock_state, version, created_at, updated_at)
                VALUES (?, ?, ?, ?, 37.5, 'AVAILABLE', 0, ?, ?)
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
                VALUES (?, 'CONFIRMED', ?, ?)
                """,
                positionId,
                Timestamp.from(NOW),
                Timestamp.from(NOW));
        jdbc.update(
                """
                INSERT INTO warehouse.stock_position_bar_groups (
                    id, stock_position_id, length_mm, bar_count, created_at, updated_at)
                VALUES (?, ?, 6000, 3, ?, ?)
                """,
                barGroupId,
                positionId,
                Timestamp.from(NOW),
                Timestamp.from(NOW));
        jdbc.update(
                """
                INSERT INTO warehouse.warehouse_operations (
                    id, operation_type, status, warehouse_id, storage_cell_id,
                    material_reference_id, quantity, stock_state, version,
                    created_at, updated_at)
                VALUES (?, 'CONSUMPTION', 'COMPLETED', ?, ?, ?, 25.5, 'AVAILABLE', 0, ?, ?)
                """,
                consumptionOperationId,
                warehouseId,
                cellId,
                materialId,
                Timestamp.from(NOW),
                Timestamp.from(NOW));
        jdbc.update(
                """
                INSERT INTO warehouse.warehouse_movements (
                    id, stock_position_id, operation_type, quantity_delta, created_at, operation_id)
                VALUES (?, ?, 'CONSUMPTION', -12, ?, ?)
                """,
                movementId,
                positionId,
                Timestamp.from(NOW),
                consumptionOperationId);
        jdbc.update(
                """
                INSERT INTO warehouse.warehouse_operations (
                    id, operation_type, status, warehouse_id, storage_cell_id,
                    material_reference_id, quantity, stock_state, version,
                    created_at, updated_at)
                VALUES (?, 'TRANSFER_SEND', 'COMPLETED', ?, ?, ?, 6, 'AVAILABLE', 0, ?, ?)
                """,
                sendOperationId,
                warehouseId,
                cellId,
                materialId,
                Timestamp.from(NOW),
                Timestamp.from(NOW));
        jdbc.update(
                """
                INSERT INTO warehouse.transfer_send_dimensional_compositions (
                    send_operation_id, send_allocation_id, composition_status, created_at, updated_at)
                VALUES (?, NULL, 'CONFIRMED', ?, ?)
                """,
                sendOperationId,
                Timestamp.from(NOW),
                Timestamp.from(NOW));
        jdbc.update(
                """
                INSERT INTO warehouse.transfer_send_bar_groups (
                    id, send_operation_id, length_mm, remaining_bar_count, created_at, updated_at)
                VALUES (?, ?, 6500, 1, ?, ?)
                """,
                UUID.randomUUID(),
                sendOperationId,
                Timestamp.from(NOW),
                Timestamp.from(NOW));

        Flyway.configure()
                .dataSource(nonemptyDataSource)
                .locations("classpath:db/migration")
                .load()
                .migrate();

        assertEquals(1, flywayApplied(jdbc, "64"));
        assertEquals(
                0,
                new BigDecimal("37.5")
                        .compareTo(
                                jdbc.queryForObject(
                                        "SELECT quantity FROM warehouse.stock_positions WHERE id = ?",
                                        BigDecimal.class,
                                        positionId)));
        assertEquals(
                "CONFIRMED",
                jdbc.queryForObject(
                        """
                        SELECT composition_status
                        FROM warehouse.stock_position_dimensional_compositions
                        WHERE stock_position_id = ?
                        """,
                        String.class,
                        positionId));
        assertEquals(
                3,
                jdbc.queryForObject(
                        """
                        SELECT bar_count FROM warehouse.stock_position_bar_groups
                        WHERE stock_position_id = ?
                        """,
                        Integer.class,
                        positionId));
        assertEquals(
                consumptionOperationId,
                jdbc.queryForObject(
                        "SELECT operation_id FROM warehouse.warehouse_movements WHERE id = ?",
                        UUID.class,
                        movementId));
        assertEquals(1, count(jdbc, "warehouse.transfer_send_dimensional_compositions"));
        assertEquals(1, count(jdbc, "warehouse.transfer_send_bar_groups"));
        assertEquals(0, count(jdbc, "warehouse.warehouse_operation_dimensional_compositions"));
        assertEquals(0, count(jdbc, "warehouse.warehouse_operation_bar_groups"));
        assertTrue(count(jdbc, "warehouse.material_references") >= 1);
    }

    private static DataSource dataSource(PostgreSQLContainer<?> postgres) {
        DriverManagerDataSource ds = new DriverManagerDataSource();
        ds.setUrl(postgres.getJdbcUrl());
        ds.setUsername(postgres.getUsername());
        ds.setPassword(postgres.getPassword());
        ds.setDriverClassName("org.postgresql.Driver");
        return ds;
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