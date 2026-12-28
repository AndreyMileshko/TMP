package com.tmp.warehouse.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.tmp.security.api.AuthenticationService;
import com.tmp.security.api.AuthorizationService;
import com.tmp.security.api.Login;
import com.tmp.security.api.PermissionId;
import com.tmp.security.api.SessionId;
import com.tmp.security.api.SessionSummary;
import com.tmp.security.api.UserId;
import java.util.Optional;
import com.tmp.warehouse.api.WarehouseApi.ConsumptionCommand;
import com.tmp.warehouse.api.WarehouseApi.OperationResult;
import com.tmp.warehouse.api.WarehouseApi.ReceiptCommand;
import com.tmp.warehouse.testsupport.WarehouseIntegrationTestSupport;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Set;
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
 * V57 → V60 on a non-empty warehouse schema: legacy rows keep nullable {@code operation_id}; new
 * engine writes link operation ↔ movement.
 */
@Testcontainers
class WarehouseMovementOperationIdV57ToV60MigrationIT {

    private static final Clock CLOCK =
            Clock.fixed(Instant.parse("2026-09-11T10:00:00Z"), ZoneOffset.UTC);
    private static final UUID USER = UUID.fromString("aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa");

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
    void v60OnNonemptyDatabasePreservesLegacyRowsAndLinksNewMovements() {
        Flyway.configure()
                .dataSource(dataSource)
                .locations("classpath:db/migration")
                .target("57")
                .load()
                .migrate();

        Instant now = CLOCK.instant();
        UUID warehouseId = UUID.randomUUID();
        UUID cellId = UUID.randomUUID();
        UUID materialId = UUID.randomUUID();
        UUID positionId = UUID.randomUUID();
        UUID legacyMovementId = UUID.randomUUID();

        jdbc.update(
                """
                INSERT INTO warehouse.warehouses (
                    id, code, name, active, version, created_at, updated_at)
                VALUES (?, 'MIG-WH', 'Migration WH', TRUE, 0, ?, ?)
                """,
                warehouseId,
                Timestamp.from(now),
                Timestamp.from(now));
        jdbc.update(
                """
                INSERT INTO warehouse.storage_cells (
                    id, warehouse_id, code, active, version, created_at, updated_at)
                VALUES (?, ?, 'M-01', TRUE, 0, ?, ?)
                """,
                cellId,
                warehouseId,
                Timestamp.from(now),
                Timestamp.from(now));
        jdbc.update(
                """
                INSERT INTO warehouse.material_references (
                    id, article, name, color, size, unit_of_measure, created_at, updated_at)
                VALUES (?, 'MIG-1', 'MIG-1', '', '', 'м.', ?, ?)
                """,
                materialId,
                Timestamp.from(now),
                Timestamp.from(now));
        jdbc.update(
                """
                INSERT INTO warehouse.stock_positions (
                    id, warehouse_id, storage_cell_id, material_reference_id,
                    quantity, stock_state, version, created_at, updated_at)
                VALUES (?, ?, ?, ?, 10, 'AVAILABLE', 0, ?, ?)
                """,
                positionId,
                warehouseId,
                cellId,
                materialId,
                Timestamp.from(now),
                Timestamp.from(now));
        jdbc.update(
                """
                INSERT INTO warehouse.warehouse_operations (
                    id, operation_type, status, warehouse_id, storage_cell_id,
                    material_reference_id, quantity, stock_state, version,
                    created_at, updated_at)
                VALUES (?, 'CONSUMPTION', 'COMPLETED', ?, ?, ?, 8, 'AVAILABLE', 0, ?, ?)
                """,
                UUID.randomUUID(),
                warehouseId,
                cellId,
                materialId,
                Timestamp.from(now),
                Timestamp.from(now));
        jdbc.update(
                """
                INSERT INTO warehouse.warehouse_movements (
                    id, stock_position_id, operation_type, quantity_delta, created_at)
                VALUES (?, ?, 'CONSUMPTION', -2, ?)
                """,
                legacyMovementId,
                positionId,
                Timestamp.from(now));

        long operationsBefore = count("warehouse.warehouse_operations");
        long movementsBefore = count("warehouse.warehouse_movements");

        Flyway.configure()
                .dataSource(dataSource)
                .locations("classpath:db/migration")
                .load()
                .migrate();

        assertEquals(1, flywayApplied("60"));
        assertEquals(operationsBefore, count("warehouse.warehouse_operations"));
        assertEquals(movementsBefore, count("warehouse.warehouse_movements"));
        assertNull(
                jdbc.queryForObject(
                        "SELECT operation_id FROM warehouse.warehouse_movements WHERE id = ?",
                        UUID.class,
                        legacyMovementId));

        jdbc.update(
                """
                INSERT INTO warehouse.warehouse_user_responsibility
                    (warehouse_id, user_id, assigned_at)
                VALUES (?, ?, CURRENT_TIMESTAMP)
                """,
                warehouseId,
                USER);

        WarehouseIntegrationTestSupport.ApiBundle bundle =
                WarehouseIntegrationTestSupport.createApiBundle(
                        dataSource, CLOCK, allowAllAuth(), fixedUser(USER), WarehouseIntegrationTestSupport.permitAllResponsibility());

        bundle.api()
                .receive(
                        new ReceiptCommand(
                                "MIG-1",
                                "MIG-1",
                                "",
                                "",
                                "м.",
                                new BigDecimal("1"),
                                warehouseId,
                                cellId));
        OperationResult consumption =
                bundle.api()
                        .consume(
                                new ConsumptionCommand(
                                        materialId, new BigDecimal("1"), warehouseId, cellId));

        UUID linkedOperationId =
                jdbc.queryForObject(
                        """
                        SELECT operation_id FROM warehouse.warehouse_movements
                        WHERE operation_type = 'CONSUMPTION'
                          AND operation_id = ?
                        """,
                        UUID.class,
                        consumption.operationId());
        assertEquals(consumption.operationId(), linkedOperationId);
    }

    private static int flywayApplied(String version) {
        Integer count =
                jdbc.queryForObject(
                        """
                        SELECT COUNT(*) FROM flyway_schema_history
                        WHERE version = ? AND success = TRUE
                        """,
                        Integer.class,
                        version);
        return count == null ? 0 : count;
    }

    private static long count(String table) {
        Long count = jdbc.queryForObject("SELECT COUNT(*) FROM " + table, Long.class);
        return count == null ? 0L : count;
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

    private static AuthenticationService fixedUser(UUID userId) {
        SessionSummary session =
                new SessionSummary(
                        SessionId.generate(),
                        UserId.of(userId),
                        Login.of("mig-user"),
                        Instant.parse("2026-09-11T10:00:00Z"));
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
}