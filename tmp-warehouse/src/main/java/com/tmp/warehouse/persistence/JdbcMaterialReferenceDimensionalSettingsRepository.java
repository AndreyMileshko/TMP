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