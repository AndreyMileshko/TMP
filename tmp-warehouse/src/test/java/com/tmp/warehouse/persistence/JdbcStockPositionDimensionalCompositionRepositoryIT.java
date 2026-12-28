package com.tmp.warehouse.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tmp.warehouse.domain.BarLengthMm;
import com.tmp.warehouse.domain.MaterialReference;
import com.tmp.warehouse.domain.StockPositionDimensionalComposition;
import com.tmp.warehouse.domain.StockPositionDimensionalComposition.BarGroup;
import com.tmp.warehouse.domain.StockPositionId;
import com.tmp.warehouse.domain.StockQuantity;
import com.tmp.warehouse.domain.repository.StockPositionDimensionalCompositionRepository;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@Testcontainers
class JdbcStockPositionDimensionalCompositionRepositoryIT {

    private static final Clock CLOCK =
            Clock.fixed(Instant.parse("2026-12-28T12:00:00Z"), ZoneOffset.UTC);

    @Container
    private static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>("postgres:16-alpine");

    private static DataSource dataSource;
    private static JdbcTemplate jdbc;
    private StockPositionDimensionalCompositionRepository repository;
    private TransactionTemplate transactionTemplate;

    @BeforeAll
    static void migrateClean() {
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
    void freshRepository() {
        repository = new JdbcStockPositionDimensionalCompositionRepository(jdbc, CLOCK);
        transactionTemplate = new TransactionTemplate(new DataSourceTransactionManager(dataSource));
    }

    @Test
    void cleanDatabaseContainsDimensionalCompositionTables() {
        Integer compositions =
                jdbc.queryForObject(
                        """
                        SELECT COUNT(*) FROM information_schema.tables
                        WHERE table_schema = 'warehouse'
                          AND table_name = 'stock_position_dimensional_compositions'
                        """,
                        Integer.class);
        Integer groups =
                jdbc.queryForObject(
                        """
                        SELECT COUNT(*) FROM information_schema.tables
                        WHERE table_schema = 'warehouse'
                          AND table_name = 'stock_position_bar_groups'
                        """,
                        Integer.class);
        assertEquals(1, compositions);
        assertEquals(1, groups);
        assertEquals(
                1,
                jdbc.queryForObject(
                        "SELECT COUNT(*) FROM flyway_schema_history WHERE version = '62' AND success",
                        Integer.class));
    }

    @Test
    void savesAndReadsMultipleLengthGroups() {
        StockPositionId positionId = insertPosition("POS-A", new BigDecimal("31.500000"));
        StockPositionDimensionalComposition composition =
                StockPositionDimensionalComposition.confirmed(
                        positionId,
                        List.of(
                                BarGroup.of(BarLengthMm.ofMillimeters(6000), 2),
                                BarGroup.of(BarLengthMm.ofMillimeters(6500), 3)));

        repository.save(composition);

        StockPositionDimensionalComposition loaded =
                repository.findByStockPositionId(positionId).orElseThrow();
        assertEquals(composition, loaded);
        assertEquals(2, loaded.groups().size());
        loaded.requireConsistentWith(StockQuantity.of(new BigDecimal("31.500000")));
        assertEquals(
                0,
                new BigDecimal("31.500000")
                        .compareTo(
                                jdbc.queryForObject(
                                        "SELECT quantity FROM warehouse.stock_positions WHERE id = ?",
                                        BigDecimal.class,
                                        positionId.value())));
    }

    @Test
    void duplicateLengthInOnePositionIsRejectedByUniqueConstraint() {
        StockPositionId positionId = insertPosition("POS-DUP", new BigDecimal("12.000000"));
        repository.save(
                StockPositionDimensionalComposition.confirmed(
                        positionId, List.of(BarGroup.of(BarLengthMm.ofMillimeters(6000), 2))));

        Instant now = CLOCK.instant();
        assertThrows(
                DuplicateKeyException.class,
                () ->
                        jdbc.update(
                                """
                                INSERT INTO warehouse.stock_position_bar_groups (
                                    id, stock_position_id, length_mm, bar_count, created_at, updated_at)
                                VALUES (?, ?, 6000, 1, ?, ?)
                                """,
                                UUID.randomUUID(),
                                positionId.value(),
                                Timestamp.from(now),
                                Timestamp.from(now)));
    }

    @Test
    void differentStockPositionsKeepIndependentCompositions() {
        StockPositionId first = insertPosition("POS-1", new BigDecimal("12.000000"));
        StockPositionId second = insertPosition("POS-2", new BigDecimal("19.500000"));
        repository.save(
                StockPositionDimensionalComposition.confirmed(
                        first, List.of(BarGroup.of(BarLengthMm.ofMillimeters(6000), 2))));
        repository.save(
                StockPositionDimensionalComposition.confirmed(
                        second, List.of(BarGroup.of(BarLengthMm.ofMillimeters(6500), 3))));

        assertEquals(
                List.of(BarGroup.of(BarLengthMm.ofMillimeters(6000), 2)),
                repository.findByStockPositionId(first).orElseThrow().groups());
        assertEquals(
                List.of(BarGroup.of(BarLengthMm.ofMillimeters(6500), 3)),
                repository.findByStockPositionId(second).orElseThrow().groups());
    }

    @Test
    void missingStockPositionForeignKeyIsRejected() {
        StockPositionDimensionalComposition composition =
                StockPositionDimensionalComposition.lengthUnknown(StockPositionId.generate());
        assertThrows(NoSuchElementException.class, () -> repository.save(composition));
        assertThrows(
                DataIntegrityViolationException.class,
                () ->
                        jdbc.update(
                                """
                                INSERT INTO warehouse.stock_position_dimensional_compositions (
                                    stock_position_id, composition_status, created_at, updated_at)
                                VALUES (?, 'LENGTH_UNKNOWN', ?, ?)
                                """,
                                UUID.randomUUID(),
                                Timestamp.from(CLOCK.instant()),
                                Timestamp.from(CLOCK.instant())));
    }

    @Test
    void lengthUnknownIsStoredWithoutBarGroupsAndKeepsQuantity() {
        StockPositionId positionId = insertPosition("POS-UNK", new BigDecimal("12.500000"));
        repository.save(StockPositionDimensionalComposition.lengthUnknown(positionId));

        StockPositionDimensionalComposition loaded =
                repository.findByStockPositionId(positionId).orElseThrow();
        assertTrue(loaded.isLengthUnknown());
        assertTrue(loaded.groups().isEmpty());
        assertEquals(
                0,
                jdbc.queryForObject(
                        """
                        SELECT COUNT(*) FROM warehouse.stock_position_bar_groups
                        WHERE stock_position_id = ?
                        """,
                        Integer.class,
                        positionId.value()));
        assertEquals(
                0,
                new BigDecimal("12.500000")
                        .compareTo(
                                jdbc.queryForObject(
                                        "SELECT quantity FROM warehouse.stock_positions WHERE id = ?",
                                        BigDecimal.class,
                                        positionId.value())));
    }

    @Test
    void absentCompositionIsNotConfirmedEmpty() {
        StockPositionId positionId = insertPosition("POS-LEGACY", new BigDecimal("8.000000"));
        assertTrue(repository.findByStockPositionId(positionId).isEmpty());
    }

    @Test
    void invariantViolationRollsBackCompositionWrite() {
        StockPositionId positionId = insertPosition("POS-RB", new BigDecimal("12.000000"));
        StockPositionDimensionalComposition mismatch =
                StockPositionDimensionalComposition.confirmed(
                        positionId, List.of(BarGroup.of(BarLengthMm.ofMillimeters(6500), 2)));

        assertThrows(
                IllegalArgumentException.class,
                () ->
                        transactionTemplate.executeWithoutResult(
                                status -> repository.save(mismatch)));
        assertTrue(repository.findByStockPositionId(positionId).isEmpty());
        assertEquals(
                0,
                jdbc.queryForObject(
                        """
                        SELECT COUNT(*) FROM warehouse.stock_position_dimensional_compositions
                        WHERE stock_position_id = ?
                        """,
                        Integer.class,
                        positionId.value()));
    }

    private StockPositionId insertPosition(String article, BigDecimal quantity) {
        Instant now = CLOCK.instant();
        UUID warehouseId = UUID.randomUUID();
        UUID cellId = UUID.randomUUID();
        MaterialReference material = MaterialReference.create(article, article, "", "70", "м.");
        UUID positionId = UUID.randomUUID();
        jdbc.update(
                """
                INSERT INTO warehouse.warehouses (
                    id, code, name, active, version, created_at, updated_at)
                VALUES (?, ?, ?, TRUE, 0, ?, ?)
                """,
                warehouseId,
                article,
                article,
                Timestamp.from(now),
                Timestamp.from(now));
        jdbc.update(
                """
                INSERT INTO warehouse.storage_cells (
                    id, warehouse_id, code, active, version, created_at, updated_at)
                VALUES (?, ?, 'C-01', TRUE, 0, ?, ?)
                """,
                cellId,
                warehouseId,
                Timestamp.from(now),
                Timestamp.from(now));
        jdbc.update(
                """
                INSERT INTO warehouse.material_references (
                    id, article, name, color, size, unit_of_measure, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """,
                material.id().value(),
                material.article(),
                material.name(),
                material.color(),
                material.size(),
                material.unitOfMeasure(),
                Timestamp.from(now),
                Timestamp.from(now));
        jdbc.update(
                """
                INSERT INTO warehouse.stock_positions (
                    id, warehouse_id, storage_cell_id, material_reference_id,
                    quantity, stock_state, version, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, 'AVAILABLE', 0, ?, ?)
                """,
                positionId,
                warehouseId,
                cellId,
                material.id().value(),
                quantity,
                Timestamp.from(now),
                Timestamp.from(now));
        return StockPositionId.of(positionId);
    }
}
