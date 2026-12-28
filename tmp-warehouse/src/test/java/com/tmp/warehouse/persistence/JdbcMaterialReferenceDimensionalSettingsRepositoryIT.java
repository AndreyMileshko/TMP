package com.tmp.warehouse.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tmp.warehouse.domain.BarLengthMm;
import com.tmp.warehouse.domain.MaterialReference;
import com.tmp.warehouse.domain.MaterialReferenceId;
import com.tmp.warehouse.domain.WarehouseStockAccountingMethod;
import com.tmp.warehouse.domain.repository.MaterialReferenceDimensionalSettingsRepository;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@Testcontainers
class JdbcMaterialReferenceDimensionalSettingsRepositoryIT {

    private static final Clock CLOCK =
            Clock.fixed(Instant.parse("2026-12-28T10:00:00Z"), ZoneOffset.UTC);

    @Container
    private static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>("postgres:16-alpine");

    private static DataSource dataSource;
    private static JdbcTemplate jdbc;
    private MaterialReferenceDimensionalSettingsRepository repository;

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
        repository = new JdbcMaterialReferenceDimensionalSettingsRepository(jdbc, CLOCK);
    }

    @Test
    void materialWithoutSettingsHasEmptyAccountingMethodAndLengths() {
        MaterialReferenceId id = insertMaterial("NO-SETTINGS");

        assertTrue(repository.findAccountingMethod(id).isEmpty());
        assertTrue(repository.listStandardBarLengths(id).isEmpty());
    }

    @Test
    void savesAccountingMethodAndMultipleStandardLengthsPerMaterial() {
        MaterialReferenceId id = insertMaterial("PROFILE-A");
        repository.saveAccountingMethod(id, WarehouseStockAccountingMethod.BAR_LENGTH);
        repository.addStandardBarLength(id, BarLengthMm.ofMillimeters(6000));
        repository.addStandardBarLength(id, BarLengthMm.ofMillimeters(6500));
        repository.addStandardBarLength(id, BarLengthMm.ofMillimeters(7000));

        assertEquals(
                WarehouseStockAccountingMethod.BAR_LENGTH, repository.findAccountingMethod(id).orElseThrow());
        assertEquals(
                List.of(
                        BarLengthMm.ofMillimeters(6000),
                        BarLengthMm.ofMillimeters(6500),
                        BarLengthMm.ofMillimeters(7000)),
                repository.listStandardBarLengths(id));
    }

    @Test
    void duplicateStandardLengthRejected() {
        MaterialReferenceId id = insertMaterial("DUP-LEN");
        repository.addStandardBarLength(id, BarLengthMm.ofMillimeters(6000));
        assertThrows(
                DuplicateKeyException.class,
                () -> repository.addStandardBarLength(id, BarLengthMm.ofMillimeters(6000)));
    }

    @Test
    void differentMaterialsHaveIndependentLengths() {
        MaterialReferenceId first = insertMaterial("MAT-1");
        MaterialReferenceId second = insertMaterial("MAT-2");
        repository.addStandardBarLength(first, BarLengthMm.ofMillimeters(6000));
        repository.addStandardBarLength(second, BarLengthMm.ofMillimeters(7000));

        assertEquals(List.of(BarLengthMm.ofMillimeters(6000)), repository.listStandardBarLengths(first));
        assertEquals(List.of(BarLengthMm.ofMillimeters(7000)), repository.listStandardBarLengths(second));
    }

    private MaterialReferenceId insertMaterial(String article) {
        MaterialReference material =
                MaterialReference.create(article, article, "", "70", "м.");
        Instant now = CLOCK.instant();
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
        return material.id();
    }
}