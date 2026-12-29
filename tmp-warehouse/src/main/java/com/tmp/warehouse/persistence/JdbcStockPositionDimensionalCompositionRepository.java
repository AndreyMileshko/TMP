package com.tmp.warehouse.persistence;

import com.tmp.warehouse.domain.BarLengthMm;
import com.tmp.warehouse.domain.StockPositionDimensionalComposition;
import com.tmp.warehouse.domain.StockPositionDimensionalComposition.BarGroup;
import com.tmp.warehouse.domain.StockPositionDimensionalComposition.Status;
import com.tmp.warehouse.domain.StockPositionId;
import com.tmp.warehouse.domain.StockQuantity;
import com.tmp.warehouse.domain.repository.StockPositionDimensionalCompositionRepository;
import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;

/** JDBC adapter for Flyway V62 dimensional composition tables. */
@SuppressFBWarnings(
        value = "EI_EXPOSE_REP2",
        justification = "Stores Spring-managed JdbcTemplate and Clock injected by the container.")
public final class JdbcStockPositionDimensionalCompositionRepository
        implements StockPositionDimensionalCompositionRepository {

    private final JdbcTemplate jdbcTemplate;
    private final Clock clock;

    public JdbcStockPositionDimensionalCompositionRepository(JdbcTemplate jdbcTemplate, Clock clock) {
        this.jdbcTemplate = Objects.requireNonNull(jdbcTemplate, "jdbcTemplate");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public Optional<StockPositionDimensionalComposition> findByStockPositionId(
            StockPositionId stockPositionId) {
        Objects.requireNonNull(stockPositionId, "stockPositionId");
        List<String> statuses =
                jdbcTemplate.query(
                        """
                        SELECT composition_status
                        FROM warehouse.stock_position_dimensional_compositions
                        WHERE stock_position_id = ?
                        """,
                        (rs, rowNum) -> rs.getString("composition_status"),
                        stockPositionId.value());
        if (statuses.isEmpty()) {
            return Optional.empty();
        }
        Status status = Status.valueOf(statuses.getFirst());
        if (status == Status.LENGTH_UNKNOWN) {
            return Optional.of(StockPositionDimensionalComposition.lengthUnknown(stockPositionId));
        }
        List<BarGroup> groups =
                jdbcTemplate.query(
                        """
                        SELECT length_mm, bar_count
                        FROM warehouse.stock_position_bar_groups
                        WHERE stock_position_id = ?
                        ORDER BY length_mm, id
                        """,
                        (rs, rowNum) ->
                                BarGroup.of(
                                        BarLengthMm.of(rs.getBigDecimal("length_mm")),
                                        rs.getInt("bar_count")),
                        stockPositionId.value());
        if (status == Status.PARTIALLY_CONFIRMED) {
            return Optional.of(
                    StockPositionDimensionalComposition.partiallyConfirmed(stockPositionId, groups));
        }
        return Optional.of(StockPositionDimensionalComposition.confirmed(stockPositionId, groups));
    }

    @Override
    public void save(StockPositionDimensionalComposition composition) {
        Objects.requireNonNull(composition, "composition");
        StockQuantity quantity = requireStockQuantity(composition.stockPositionId());
        composition.requireConsistentWith(quantity);
        Instant now = clock.instant();
        int updated =
                jdbcTemplate.update(
                        """
                        UPDATE warehouse.stock_position_dimensional_compositions
                        SET composition_status = ?, updated_at = ?
                        WHERE stock_position_id = ?
                        """,
                        composition.status().name(),
                        Timestamp.from(now),
                        composition.stockPositionId().value());
        if (updated == 0) {
            jdbcTemplate.update(
                    """
                    INSERT INTO warehouse.stock_position_dimensional_compositions (
                        stock_position_id, composition_status, created_at, updated_at)
                    VALUES (?, ?, ?, ?)
                    """,
                    composition.stockPositionId().value(),
                    composition.status().name(),
                    Timestamp.from(now),
                    Timestamp.from(now));
        }
        jdbcTemplate.update(
                """
                DELETE FROM warehouse.stock_position_bar_groups
                WHERE stock_position_id = ?
                """,
                composition.stockPositionId().value());
        if (composition.isLengthUnknown()) {
            return;
        }
        for (BarGroup group : composition.groups()) {
            jdbcTemplate.update(
                    """
                    INSERT INTO warehouse.stock_position_bar_groups (
                        id, stock_position_id, length_mm, bar_count, created_at, updated_at)
                    VALUES (?, ?, ?, ?, ?, ?)
                    """,
                    UUID.randomUUID(),
                    composition.stockPositionId().value(),
                    group.lengthMm().value(),
                    group.barCount(),
                    Timestamp.from(now),
                    Timestamp.from(now));
        }
    }

    private StockQuantity requireStockQuantity(StockPositionId stockPositionId) {
        List<BigDecimal> quantities =
                jdbcTemplate.query(
                        """
                        SELECT quantity
                        FROM warehouse.stock_positions
                        WHERE id = ?
                        """,
                        (rs, rowNum) -> rs.getBigDecimal("quantity"),
                        stockPositionId.value());
        if (quantities.isEmpty()) {
            throw new NoSuchElementException("Stock position not found: " + stockPositionId);
        }
        return StockQuantity.of(quantities.getFirst());
    }
}
