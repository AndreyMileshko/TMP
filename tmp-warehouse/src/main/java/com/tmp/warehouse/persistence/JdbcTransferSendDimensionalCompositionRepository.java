package com.tmp.warehouse.persistence;

import com.tmp.warehouse.domain.BarLengthMm;
import com.tmp.warehouse.domain.StockPositionDimensionalComposition;
import com.tmp.warehouse.domain.StockPositionDimensionalComposition.BarGroup;
import com.tmp.warehouse.domain.StockPositionDimensionalComposition.Status;
import com.tmp.warehouse.domain.StockPositionId;
import com.tmp.warehouse.domain.TransferSendDimensionalComposition;
import com.tmp.warehouse.domain.WarehouseOperationId;
import com.tmp.warehouse.domain.repository.TransferSendDimensionalCompositionRepository;
import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;

/** JDBC adapter for Flyway V63 transfer-scoped dimensional composition. */
@SuppressFBWarnings(
        value = "EI_EXPOSE_REP2",
        justification = "Stores Spring-managed JdbcTemplate and Clock injected by the container.")
public final class JdbcTransferSendDimensionalCompositionRepository
        implements TransferSendDimensionalCompositionRepository {

    private final JdbcTemplate jdbcTemplate;
    private final Clock clock;

    public JdbcTransferSendDimensionalCompositionRepository(JdbcTemplate jdbcTemplate, Clock clock) {
        this.jdbcTemplate = Objects.requireNonNull(jdbcTemplate, "jdbcTemplate");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public void savePending(UUID sendAllocationId, StockPositionDimensionalComposition composition) {
        Objects.requireNonNull(sendAllocationId, "sendAllocationId");
        Objects.requireNonNull(composition, "composition");
        Instant now = clock.instant();
        int updated =
                jdbcTemplate.update(
                        """
                        UPDATE warehouse.transfer_allocation_dimensional_compositions
                        SET composition_status = ?, updated_at = ?
                        WHERE send_allocation_id = ?
                        """,
                        composition.status().name(),
                        Timestamp.from(now),
                        sendAllocationId);
        if (updated == 0) {
            jdbcTemplate.update(
                    """
                    INSERT INTO warehouse.transfer_allocation_dimensional_compositions (
                        send_allocation_id, composition_status, created_at, updated_at)
                    VALUES (?, ?, ?, ?)
                    """,
                    sendAllocationId,
                    composition.status().name(),
                    Timestamp.from(now),
                    Timestamp.from(now));
        }
        jdbcTemplate.update(
                "DELETE FROM warehouse.transfer_allocation_bar_groups WHERE send_allocation_id = ?",
                sendAllocationId);
        if (composition.isLengthUnknown()) {
            return;
        }
        for (BarGroup group : composition.groups()) {
            jdbcTemplate.update(
                    """
                    INSERT INTO warehouse.transfer_allocation_bar_groups (
                        id, send_allocation_id, length_mm, bar_count, created_at, updated_at)
                    VALUES (?, ?, ?, ?, ?, ?)
                    """,
                    UUID.randomUUID(),
                    sendAllocationId,
                    group.lengthMm().value(),
                    group.barCount(),
                    Timestamp.from(now),
                    Timestamp.from(now));
        }
    }

    @Override
    public Optional<StockPositionDimensionalComposition> findPending(UUID sendAllocationId) {
        Objects.requireNonNull(sendAllocationId, "sendAllocationId");
        List<String> statuses =
                jdbcTemplate.query(
                        """
                        SELECT composition_status
                        FROM warehouse.transfer_allocation_dimensional_compositions
                        WHERE send_allocation_id = ?
                        """,
                        (rs, rowNum) -> rs.getString("composition_status"),
                        sendAllocationId);
        if (statuses.isEmpty()) {
            return Optional.empty();
        }
        StockPositionId dummy = StockPositionId.generate();
        if (Status.valueOf(statuses.getFirst()) == Status.LENGTH_UNKNOWN) {
            return Optional.of(StockPositionDimensionalComposition.lengthUnknown(dummy));
        }
        return Optional.of(StockPositionDimensionalComposition.confirmed(dummy, loadPendingGroups(sendAllocationId)));
    }

    @Override
    public void saveOutstanding(TransferSendDimensionalComposition composition) {
        Objects.requireNonNull(composition, "composition");
        Instant now = clock.instant();
        UUID sendOperationId = composition.sendOperationId().value();
        UUID allocationId = composition.sendAllocationId().orElse(null);
        int updated =
                jdbcTemplate.update(
                        """
                        UPDATE warehouse.transfer_send_dimensional_compositions
                        SET composition_status = ?, send_allocation_id = ?, updated_at = ?
                        WHERE send_operation_id = ?
                        """,
                        composition.status().name(),
                        allocationId,
                        Timestamp.from(now),
                        sendOperationId);
        if (updated == 0) {
            jdbcTemplate.update(
                    """
                    INSERT INTO warehouse.transfer_send_dimensional_compositions (
                        send_operation_id, send_allocation_id, composition_status, created_at, updated_at)
                    VALUES (?, ?, ?, ?, ?)
                    """,
                    sendOperationId,
                    allocationId,
                    composition.status().name(),
                    Timestamp.from(now),
                    Timestamp.from(now));
        }
        jdbcTemplate.update(
                "DELETE FROM warehouse.transfer_send_bar_groups WHERE send_operation_id = ?",
                sendOperationId);
        if (composition.isLengthUnknown()) {
            return;
        }
        for (BarGroup group : composition.remainingGroups()) {
            jdbcTemplate.update(
                    """
                    INSERT INTO warehouse.transfer_send_bar_groups (
                        id, send_operation_id, length_mm, remaining_bar_count, created_at, updated_at)
                    VALUES (?, ?, ?, ?, ?, ?)
                    """,
                    UUID.randomUUID(),
                    sendOperationId,
                    group.lengthMm().value(),
                    group.barCount(),
                    Timestamp.from(now),
                    Timestamp.from(now));
        }
    }

    @Override
    public Optional<TransferSendDimensionalComposition> findOutstanding(
            WarehouseOperationId sendOperationId) {
        Objects.requireNonNull(sendOperationId, "sendOperationId");
        return loadOutstanding("send_operation_id = ?", sendOperationId.value());
    }

    @Override
    public Optional<TransferSendDimensionalComposition> findOutstandingByAllocationId(
            UUID sendAllocationId) {
        Objects.requireNonNull(sendAllocationId, "sendAllocationId");
        return loadOutstanding("send_allocation_id = ?", sendAllocationId);
    }

    private Optional<TransferSendDimensionalComposition> loadOutstanding(String where, UUID id) {
        List<OutstandingRow> rows =
                jdbcTemplate.query(
                        """
                        SELECT send_operation_id, send_allocation_id, composition_status
                        FROM warehouse.transfer_send_dimensional_compositions
                        WHERE
                        """
                                + where,
                        (rs, rowNum) ->
                                new OutstandingRow(
                                        rs.getObject("send_operation_id", UUID.class),
                                        rs.getObject("send_allocation_id", UUID.class),
                                        rs.getString("composition_status")),
                        id);
        if (rows.isEmpty()) {
            return Optional.empty();
        }
        OutstandingRow row = rows.getFirst();
        WarehouseOperationId operationId = WarehouseOperationId.of(row.sendOperationId());
        if (Status.valueOf(row.status()) == Status.LENGTH_UNKNOWN) {
            return Optional.of(
                    TransferSendDimensionalComposition.lengthUnknown(operationId, row.allocationId()));
        }
        return Optional.of(
                TransferSendDimensionalComposition.confirmed(
                        operationId, row.allocationId(), loadOutstandingGroups(row.sendOperationId())));
    }

    private List<BarGroup> loadPendingGroups(UUID sendAllocationId) {
        return jdbcTemplate.query(
                """
                SELECT length_mm, bar_count
                FROM warehouse.transfer_allocation_bar_groups
                WHERE send_allocation_id = ?
                ORDER BY length_mm, id
                """,
                (rs, rowNum) ->
                        BarGroup.of(
                                BarLengthMm.of(rs.getBigDecimal("length_mm")), rs.getInt("bar_count")),
                sendAllocationId);
    }

    private List<BarGroup> loadOutstandingGroups(UUID sendOperationId) {
        return jdbcTemplate.query(
                """
                SELECT length_mm, remaining_bar_count
                FROM warehouse.transfer_send_bar_groups
                WHERE send_operation_id = ? AND remaining_bar_count > 0
                ORDER BY length_mm, id
                """,
                (rs, rowNum) ->
                        BarGroup.of(
                                BarLengthMm.of(rs.getBigDecimal("length_mm")),
                                rs.getInt("remaining_bar_count")),
                sendOperationId);
    }

    private record OutstandingRow(UUID sendOperationId, UUID allocationId, String status) {}
}
