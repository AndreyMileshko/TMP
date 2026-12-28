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
 * V61 → V62 on a non-empty warehouse schema: quantities, identities, standard lengths, operations
 * and movements are preserved; physical composition is not invented.
 */
@Testcontainers
class DimensionalCompositionV61ToV62MigrationIT {

    private static final Instant NOW = Instant.parse("2026-12-28T08:00:00Z");

    @Container
    private static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>("postgres:16-alpine");

    private static DataSource dataSource;
    private static JdbcTemplate jdbc;

    @BeforeAll
    static void connect() {
        DriverManagerDataSource ds = new DriverManagerDataSource();
        ds.setUrl(POSTGRES.getJdbcUrl());
        ds.setUsername(POSTGRES.getUsername());
        ds.setPassword(POSTGRES.getPassword());
        ds.setDriverClassName("org.postgresql.Driver");
        dataSource = ds;
        jdbc = new JdbcTemplate(dataSource);
    }

    @Test
    void v62OnNonemptyDatabasePreservesStockWithoutInventingComposition() {
        Flyway.configure()
                .dataSource(dataSource)
                .locations("classpath:db/migration")
                .target("61")
                .load()
                .migrate();

        UUID warehouseId = UUID.randomUUID();
        UUID cellId = UUID.randomUUID();
        UUID materialId = UUID.randomUUID();
        UUID positionId = UUID.randomUUID();
        UUID operationId = UUID.randomUUID();
        UUID movementId = UUID.randomUUID();
        UUID lengthId = UUID.randomUUID();
        String sizeBefore = "70mm profile";

        jdbc.update(
                """
                INSERT INTO warehouse.warehouses (
                    id, code, name, active, version, created_at, updated_at)
                VALUES (?, 'MIG-WH', 'Migration WH', TRUE, 0, ?, ?)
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
                VALUES (?, 'MIG-PROFILE', 'Profile', 'WHITE', ?, 'м.', ?, ?)
                """,
                materialId,
                sizeBefore,
                Timestamp.from(NOW),
                Timestamp.from(NOW));
        jdbc.update(
                """
                INSERT INTO warehouse.material_reference_accounting_settings (
                    material_reference_id, accounting_method, created_at, updated_at)
                VALUES (?, 'METER_ONLY', ?, ?)
                """,
                materialId,
                Timestamp.from(NOW),
                Timestamp.from(NOW));
        jdbc.update(
                """
                INSERT INTO warehouse.material_reference_standard_lengths (
                    id, material_reference_id, length_mm, created_at)
                VALUES (?, ?, 6000.125000, ?)
                """,
                lengthId,
                materialId,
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

        long materialsBefore = count("warehouse.material_references");
        BigDecimal quantityBefore =
                jdbc.queryForObject(
                        "SELECT quantity FROM warehouse.stock_positions WHERE id = ?",
                        BigDecimal.class,
                        positionId);

        Flyway.configure()
                .dataSource(dataSource)
                .locations("classpath:db/migration")
                .load()
                .migrate();

        assertEquals(1, flywayApplied("62"));
        assertEquals(materialsBefore, count("warehouse.material_references"));
        assertEquals(
                materialId,
                jdbc.queryForObject(
                        "SELECT id FROM warehouse.material_references WHERE article = 'MIG-PROFILE'",
                        UUID.class));
        assertEquals(
                sizeBefore,
                jdbc.queryForObject(
                        "SELECT size FROM warehouse.material_references WHERE id = ?",
                        String.class,
                        materialId));
        assertEquals(
                0,
                quantityBefore.compareTo(
                        jdbc.queryForObject(
                                "SELECT quantity FROM warehouse.stock_positions WHERE id = ?",
                                BigDecimal.class,
                                positionId)));
        assertTrue(quantityBefore.compareTo(new BigDecimal("12.5")) == 0);
        assertEquals(
                "METER_ONLY",
                jdbc.queryForObject(
                        """
                        SELECT accounting_method
                        FROM warehouse.material_reference_accounting_settings
                        WHERE material_reference_id = ?
                        """,
                        String.class,
                        materialId));
        assertEquals(1, count("warehouse.material_reference_accounting_settings"));
        assertEquals(
                0,
                new BigDecimal("6000.125000")
                        .compareTo(
                                jdbc.queryForObject(
                                        """
                                        SELECT length_mm
                                        FROM warehouse.material_reference_standard_lengths
                                        WHERE id = ?
                                        """,
                                        BigDecimal.class,
                                        lengthId)));
        assertEquals(1, count("warehouse.warehouse_operations"));
        assertEquals(1, count("warehouse.warehouse_movements"));
        assertEquals(
                operationId,
                jdbc.queryForObject(
                        "SELECT operation_id FROM warehouse.warehouse_movements WHERE id = ?",
                        UUID.class,
                        movementId));
        assertEquals(0, count("warehouse.stock_position_dimensional_compositions"));
        assertEquals(0, count("warehouse.stock_position_bar_groups"));
        Integer barLengthAssignments =
                jdbc.queryForObject(
                        """
                        SELECT COUNT(*) FROM warehouse.material_reference_accounting_settings
                        WHERE accounting_method = 'BAR_LENGTH'
                        """,
                        Integer.class);
        assertEquals(0, barLengthAssignments);
    }

    private static long count(String qualifiedTable) {
        Long count = jdbc.queryForObject("SELECT COUNT(*) FROM " + qualifiedTable, Long.class);
        return count == null ? 0L : count;
    }

    private static int flywayApplied(String version) {
        Integer applied =
                jdbc.queryForObject(
                        "SELECT COUNT(*) FROM flyway_schema_history WHERE version = ? AND success",
                        Integer.class,
                        version);
        return applied == null ? 0 : applied;
    }
}
