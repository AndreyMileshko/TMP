package com.tmp.warehouse.persistence;

import com.tmp.warehouse.domain.BarLengthMm;
import com.tmp.warehouse.domain.StockPositionDimensionalComposition.BarGroup;
import com.tmp.warehouse.domain.WarehouseOperationDimensionalFact;
import com.tmp.warehouse.domain.WarehouseOperationId;
import com.tmp.warehouse.domain.repository.WarehouseOperationDimensionalFactRepository;
import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;

/** JDBC adapter for Flyway V64 operation dimensional fact tables. */
@SuppressFBWarnings(
        value = "EI_EXPOSE_REP2",
        justification = "Stores Spring-managed JdbcTemplate and Clock injected by the container.")
public final class JdbcWarehouseOperationDimensionalFactRepository
        implements WarehouseOperationDimensionalFactRepository {

    private final JdbcTemplate jdbcTemplate;
    private final Clock clock;

    public JdbcWarehouseOperationDimensionalFactRepository(JdbcTemplate jdbcTemplate, Clock clock) {
        this.jdbcTemplate = Objects.requireNonNull(jdbcTemplate, "jdbcTemplate");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public void save(WarehouseOperationDimensionalFact fact) {
        Objects.requireNonNull(fact, "fact");
        Instant now = clock.instant();
        int updated =
                jdbcTemplate.update(
                        """
                        UPDATE warehouse.warehouse_operation_dimensional_compositions
                        SET updated_at = ?
                        WHERE operation_id = ?
                        """,
                        Timestamp.from(now),
                        fact.operationId().value());
        if (updated == 0) {
            jdbcTemplate.update(
                    """
                    INSERT INTO warehouse.warehouse_operation_dimensional_compositions (
                        operation_id, created_at, updated_at)
                    VALUES (?, ?, ?)
                    """,
                    fact.operationId().value(),
                    Timestamp.from(now),
                    Timestamp.from(now));
        }
        jdbcTemplate.update(
                "DELETE FROM warehouse.warehouse_operation_bar_groups WHERE operation_id = ?",
                fact.operationId().value());
        for (BarGroup group : fact.groups()) {
            jdbcTemplate.update(
                    """
                    INSERT INTO warehouse.warehouse_operation_bar_groups (
                        id, operation_id, length_mm, bar_count, created_at, updated_at)
                    VALUES (?, ?, ?, ?, ?, ?)
                    """,
                    UUID.randomUUID(),
                    fact.operationId().value(),
                    group.lengthMm().value(),
                    group.barCount(),
                    Timestamp.from(now),
                    Timestamp.from(now));
        }
    }

    @Override
    public Optional<WarehouseOperationDimensionalFact> findByOperationId(
            WarehouseOperationId operationId) {
        Objects.requireNonNull(operationId, "operationId");
        Integer count =
                jdbcTemplate.queryForObject(
                        """
                        SELECT COUNT(*) FROM warehouse.warehouse_operation_dimensional_compositions
                        WHERE operation_id = ?
                        """,
                        Integer.class,
                        operationId.value());
        if (count == null || count == 0) {
            return Optional.empty();
        }
        List<BarGroup> groups =
                jdbcTemplate.query(
                        """
                        SELECT length_mm, bar_count
                        FROM warehouse.warehouse_operation_bar_groups
                        WHERE operation_id = ?
                        ORDER BY length_mm, id
                        """,
                        (rs, rowNum) ->
                                BarGroup.of(
                                        BarLengthMm.of(rs.getBigDecimal("length_mm")),
                                        rs.getInt("bar_count")),
                        operationId.value());
        if (groups.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(new WarehouseOperationDimensionalFact(operationId, groups));
    }
}