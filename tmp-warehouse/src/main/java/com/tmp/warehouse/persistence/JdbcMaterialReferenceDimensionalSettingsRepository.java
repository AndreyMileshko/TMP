package com.tmp.warehouse.persistence;

import com.tmp.warehouse.domain.BarLengthMm;
import com.tmp.warehouse.domain.MaterialReferenceId;
import com.tmp.warehouse.domain.WarehouseStockAccountingMethod;
import com.tmp.warehouse.domain.repository.MaterialReferenceDimensionalSettingsRepository;
import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

/** JDBC adapter for dimensional material catalog tables introduced in Flyway V61. */
@SuppressFBWarnings(
        value = "EI_EXPOSE_REP2",
        justification = "Stores Spring-managed JdbcTemplate and Clock injected by the container.")
public final class JdbcMaterialReferenceDimensionalSettingsRepository
        implements MaterialReferenceDimensionalSettingsRepository {

    private static final RowMapper<BarLengthMm> LENGTH_MAPPER =
            JdbcMaterialReferenceDimensionalSettingsRepository::mapLength;

    private final JdbcTemplate jdbcTemplate;
    private final Clock clock;

    public JdbcMaterialReferenceDimensionalSettingsRepository(
            JdbcTemplate jdbcTemplate, Clock clock) {
        this.jdbcTemplate = Objects.requireNonNull(jdbcTemplate, "jdbcTemplate");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public Optional<WarehouseStockAccountingMethod> findAccountingMethod(
            MaterialReferenceId materialId) {
        Objects.requireNonNull(materialId, "materialId");
        List<String> codes =
                jdbcTemplate.query(
                        """
                        SELECT accounting_method
                        FROM warehouse.material_reference_accounting_settings
                        WHERE material_reference_id = ?
                        """,
                        (rs, rowNum) -> rs.getString("accounting_method"),
                        materialId.value());
        if (codes.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(WarehouseStockAccountingMethod.fromCode(codes.getFirst()));
    }

    @Override
    public boolean isBarLengthActivated(MaterialReferenceId materialId) {
        Objects.requireNonNull(materialId, "materialId");
        List<Boolean> flags =
                jdbcTemplate.query(
                        """
                        SELECT bar_length_activated
                        FROM warehouse.material_reference_accounting_settings
                        WHERE material_reference_id = ?
                          AND accounting_method = 'BAR_LENGTH'
                        """,
                        (rs, rowNum) -> rs.getBoolean("bar_length_activated"),
                        materialId.value());
        return !flags.isEmpty() && Boolean.TRUE.equals(flags.getFirst());
    }

    @Override
    public void saveBarLengthActivated(MaterialReferenceId materialId, boolean activated) {
        Objects.requireNonNull(materialId, "materialId");
        Instant now = clock.instant();
        int updated =
                jdbcTemplate.update(
                        """
                        UPDATE warehouse.material_reference_accounting_settings
                        SET bar_length_activated = ?, updated_at = ?
                        WHERE material_reference_id = ?
                        """,
                        activated,
                        Timestamp.from(now),
                        materialId.value());
        if (updated == 0) {
            throw new IllegalStateException(
                    "Cannot activate BAR_LENGTH before accounting method is assigned: " + materialId);
        }
    }

    @Override
    public void lockMaterialReference(MaterialReferenceId materialId) {
        Objects.requireNonNull(materialId, "materialId");
        List<UUID> locked =
                jdbcTemplate.query(
                        """
                        SELECT id
                        FROM warehouse.material_references
                        WHERE id = ?
                        FOR UPDATE
                        """,
                        (rs, rowNum) -> rs.getObject("id", UUID.class),
                        materialId.value());
        if (locked.isEmpty()) {
            throw new IllegalStateException("Material reference not found: " + materialId);
        }
    }

    @Override
    public void lockAccountingSettings(MaterialReferenceId materialId) {
        Objects.requireNonNull(materialId, "materialId");
        jdbcTemplate.query(
                """
                SELECT material_reference_id
                FROM warehouse.material_reference_accounting_settings
                WHERE material_reference_id = ?
                FOR UPDATE
                """,
                (rs, rowNum) -> rs.getObject("material_reference_id", UUID.class),
                materialId.value());
    }

    @Override
    public void saveAccountingMethod(
            MaterialReferenceId materialId, WarehouseStockAccountingMethod method) {
        Objects.requireNonNull(materialId, "materialId");
        Objects.requireNonNull(method, "method");
        Instant now = clock.instant();
        int updated =
                jdbcTemplate.update(
                        """
                        UPDATE warehouse.material_reference_accounting_settings
                        SET accounting_method = ?, updated_at = ?
                        WHERE material_reference_id = ?
                        """,
                        method.code(),
                        Timestamp.from(now),
                        materialId.value());
        if (updated == 0) {
            jdbcTemplate.update(
                    """
                    INSERT INTO warehouse.material_reference_accounting_settings (
                        material_reference_id, accounting_method, created_at, updated_at)
                    VALUES (?, ?, ?, ?)
                    """,
                    materialId.value(),
                    method.code(),
                    Timestamp.from(now),
                    Timestamp.from(now));
        }
    }

    @Override
    public void deleteAccountingMethod(MaterialReferenceId materialId) {
        Objects.requireNonNull(materialId, "materialId");
        jdbcTemplate.update(
                """
                DELETE FROM warehouse.material_reference_accounting_settings
                WHERE material_reference_id = ?
                """,
                materialId.value());
    }

    @Override
    public List<BarLengthMm> listStandardBarLengths(MaterialReferenceId materialId) {
        Objects.requireNonNull(materialId, "materialId");
        return jdbcTemplate.query(
                """
                SELECT length_mm
                FROM warehouse.material_reference_standard_lengths
                WHERE material_reference_id = ?
                ORDER BY length_mm, id
                """,
                LENGTH_MAPPER,
                materialId.value());
    }

    @Override
    public void addStandardBarLength(MaterialReferenceId materialId, BarLengthMm lengthMm) {
        Objects.requireNonNull(materialId, "materialId");
        Objects.requireNonNull(lengthMm, "lengthMm");
        Instant now = clock.instant();
        jdbcTemplate.update(
                """
                INSERT INTO warehouse.material_reference_standard_lengths (
                    id, material_reference_id, length_mm, created_at)
                VALUES (?, ?, ?, ?)
                """,
                UUID.randomUUID(),
                materialId.value(),
                lengthMm.value(),
                Timestamp.from(now));
    }

    @Override
    public void replaceStandardBarLengths(
            MaterialReferenceId materialId, List<BarLengthMm> lengths) {
        Objects.requireNonNull(materialId, "materialId");
        Objects.requireNonNull(lengths, "lengths");
        jdbcTemplate.update(
                """
                DELETE FROM warehouse.material_reference_standard_lengths
                WHERE material_reference_id = ?
                """,
                materialId.value());
        for (BarLengthMm length : lengths) {
            addStandardBarLength(materialId, length);
        }
    }

    private static BarLengthMm mapLength(ResultSet rs, int rowNum) throws SQLException {
        BigDecimal lengthMm = rs.getBigDecimal("length_mm");
        return BarLengthMm.of(lengthMm);
    }
}