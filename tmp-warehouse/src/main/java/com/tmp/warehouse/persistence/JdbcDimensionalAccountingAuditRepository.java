package com.tmp.warehouse.persistence;

import com.tmp.warehouse.domain.MaterialReferenceId;
import com.tmp.warehouse.domain.StockPositionDimensionalComposition.BarGroup;
import com.tmp.warehouse.domain.StockPositionDimensionalComposition.Status;
import com.tmp.warehouse.domain.StockPositionId;
import com.tmp.warehouse.domain.StockQuantity;
import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;

/** Append-only audit of composition confirmation and BAR_LENGTH activation. No stock movement. */
@SuppressFBWarnings(
        value = "EI_EXPOSE_REP2",
        justification = "Stores Spring-managed JdbcTemplate and Clock.")
public final class JdbcDimensionalAccountingAuditRepository {

    private final JdbcTemplate jdbcTemplate;
    private final Clock clock;

    public JdbcDimensionalAccountingAuditRepository(JdbcTemplate jdbcTemplate, Clock clock) {
        this.jdbcTemplate = Objects.requireNonNull(jdbcTemplate, "jdbcTemplate");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public void saveConfirmation(
            MaterialReferenceId materialId,
            StockPositionId positionId,
            UUID actorUserId,
            Status previousStatus,
            Status newStatus,
            StockQuantity stockQuantity,
            List<BarGroup> confirmedGroups) {
        UUID confirmationId = UUID.randomUUID();
        Instant now = clock.instant();
        jdbcTemplate.update(
                """
                INSERT INTO warehouse.dimensional_composition_confirmations (
                    id, material_reference_id, stock_position_id, actor_user_id, confirmed_at,
                    previous_status, new_status, stock_quantity)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """,
                confirmationId,
                materialId.value(),
                positionId.value(),
                actorUserId,
                Timestamp.from(now),
                previousStatus.name(),
                newStatus.name(),
                stockQuantity.value());
        for (BarGroup group : confirmedGroups) {
            jdbcTemplate.update(
                    """
                    INSERT INTO warehouse.dimensional_composition_confirmation_groups (
                        id, confirmation_id, length_mm, bar_count)
                    VALUES (?, ?, ?, ?)
                    """,
                    UUID.randomUUID(),
                    confirmationId,
                    group.lengthMm().value(),
                    group.barCount());
        }
    }

    public void saveActivation(
            MaterialReferenceId materialId,
            UUID actorUserId,
            boolean previousActivated,
            boolean newActivated) {
        jdbcTemplate.update(
                """
                INSERT INTO warehouse.bar_length_activations (
                    id, material_reference_id, actor_user_id, activated_at,
                    previous_activated, new_activated)
                VALUES (?, ?, ?, ?, ?, ?)
                """,
                UUID.randomUUID(),
                materialId.value(),
                actorUserId,
                Timestamp.from(clock.instant()),
                previousActivated,
                newActivated);
    }
}
