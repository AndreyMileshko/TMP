package com.tmp.warehouse.application;

import com.tmp.security.api.AccessDeniedException;
import com.tmp.security.api.AuthenticationService;
import com.tmp.security.api.AuthorizationService;
import com.tmp.warehouse.api.WarehouseApi.ReceiptBarGroup;
import com.tmp.warehouse.domain.BarLengthMm;
import com.tmp.warehouse.domain.InvalidWarehouseStateException;
import com.tmp.warehouse.domain.MaterialReference;
import com.tmp.warehouse.domain.MaterialReferenceId;
import com.tmp.warehouse.domain.StockPosition;
import com.tmp.warehouse.domain.StockPositionDimensionalComposition;
import com.tmp.warehouse.domain.StockPositionDimensionalComposition.BarGroup;
import com.tmp.warehouse.domain.StockPositionDimensionalComposition.Status;
import com.tmp.warehouse.domain.StockPositionId;
import com.tmp.warehouse.domain.StockQuantity;
import com.tmp.warehouse.domain.WarehouseStockAccountingMethod;
import com.tmp.warehouse.domain.repository.MaterialReferenceDimensionalSettingsRepository;
import com.tmp.warehouse.domain.repository.MaterialReferenceRepository;
import com.tmp.warehouse.domain.repository.StockPositionDimensionalCompositionRepository;
import com.tmp.warehouse.domain.repository.StockPositionRepository;
import com.tmp.warehouse.persistence.JdbcDimensionalAccountingAuditRepository;
import com.tmp.warehouse.persistence.WarehousePersistenceModels.OptimisticLockException;
import com.tmp.warehouse.security.WarehousePermissions;
import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Warehouse-owned proposal, confirmation and activation of dimensional stock (STAGE8-001G).
 *
 * <p>Proposal is read-only. Confirmation does not change quantity. Activation is a separate
 * explicit action and does not invent bar lengths.
 */
@SuppressFBWarnings(
        value = "EI_EXPOSE_REP2",
        justification = "Stores injected collaborators.")
public final class WarehouseDimensionalConfirmationService {

    private final AuthorizationService authorization;
    private final AuthenticationService authentication;
    private final WarehouseResponsibilityGuard responsibilityGuard;
    private final MaterialReferenceRepository materials;
    private final MaterialReferenceDimensionalSettingsRepository dimensionalSettings;
    private final StockPositionRepository stockPositions;
    private final StockPositionDimensionalCompositionRepository compositions;
    private final JdbcDimensionalAccountingAuditRepository audit;
    private final JdbcTemplate jdbcTemplate;
    private final TransactionTemplate transactionTemplate;
    private final WarehouseReceiptService receipts;

    public WarehouseDimensionalConfirmationService(
            AuthorizationService authorization,
            AuthenticationService authentication,
            WarehouseResponsibilityGuard responsibilityGuard,
            MaterialReferenceRepository materials,
            MaterialReferenceDimensionalSettingsRepository dimensionalSettings,
            StockPositionRepository stockPositions,
            StockPositionDimensionalCompositionRepository compositions,
            JdbcDimensionalAccountingAuditRepository audit,
            JdbcTemplate jdbcTemplate,
            TransactionTemplate transactionTemplate,
            WarehouseReceiptService receipts) {
        this.authorization = Objects.requireNonNull(authorization, "authorization");
        this.authentication = Objects.requireNonNull(authentication, "authentication");
        this.responsibilityGuard =
                Objects.requireNonNull(responsibilityGuard, "responsibilityGuard");
        this.materials = Objects.requireNonNull(materials, "materials");
        this.dimensionalSettings =
                Objects.requireNonNull(dimensionalSettings, "dimensionalSettings");
        this.stockPositions = Objects.requireNonNull(stockPositions, "stockPositions");
        this.compositions = Objects.requireNonNull(compositions, "compositions");
        this.audit = Objects.requireNonNull(audit, "audit");
        this.jdbcTemplate = Objects.requireNonNull(jdbcTemplate, "jdbcTemplate");
        this.transactionTemplate =
                Objects.requireNonNull(transactionTemplate, "transactionTemplate");
        this.receipts = Objects.requireNonNull(receipts, "receipts");
    }

    public Optional<List<ReceiptBarGroup>> proposeComposition(UUID stockPositionId) {
        authorization.requirePermission(WarehousePermissions.WAREHOUSE_VIEW);
        StockPosition position = requirePosition(stockPositionId);
        responsibilityGuard.requireResponsible(position.warehouseId());
        return receipts
                .proposeConfirmedComposition(position.material().id(), position.quantity())
                .map(WarehouseDimensionalConfirmationService::toApiGroups);
    }

    public void confirmComposition(
            UUID stockPositionId,
            List<ReceiptBarGroup> addedGroups,
            BigDecimal expectedQuantity,
            long expectedStockPositionVersion) {
        authorization.requirePermission(WarehousePermissions.WAREHOUSE_INVENTORY);
        Objects.requireNonNull(expectedQuantity, "expectedQuantity");
        transactionTemplate.executeWithoutResult(
                status ->
                        confirmInTransaction(
                                stockPositionId,
                                addedGroups,
                                expectedQuantity,
                                expectedStockPositionVersion));
    }

    public void assignAccountingMethod(UUID materialReferenceId, String accountingMethod) {
        authorization.requirePermission(WarehousePermissions.WAREHOUSE_MATERIAL_SETTINGS_UPDATE);
        transactionTemplate.executeWithoutResult(
                status -> {
                    MaterialReference material = requireMaterial(materialReferenceId);
                    WarehouseStockAccountingMethod method =
                            WarehouseStockAccountingMethod.fromCode(accountingMethod);
                    dimensionalSettings.lockMaterialReference(material.id());
                    dimensionalSettings.lockAccountingSettings(material.id());
                    if (dimensionalSettings.isBarLengthActivated(material.id())
                            && method != WarehouseStockAccountingMethod.BAR_LENGTH) {
                        throw new InvalidWarehouseStateException(
                                "Activated BAR_LENGTH cannot be changed to another accounting method");
                    }
                    dimensionalSettings.saveAccountingMethod(material.id(), method);
                    if (method != WarehouseStockAccountingMethod.BAR_LENGTH) {
                        dimensionalSettings.saveBarLengthActivated(material.id(), false);
                    }
                });
    }

    public void activateBarLength(UUID materialReferenceId) {
        authorization.requirePermission(WarehousePermissions.WAREHOUSE_MATERIAL_SETTINGS_UPDATE);
        transactionTemplate.executeWithoutResult(
                status -> activateInTransaction(materialReferenceId));
    }

    private void confirmInTransaction(
            UUID stockPositionId,
            List<ReceiptBarGroup> addedGroups,
            BigDecimal expectedQuantity,
            long expectedStockPositionVersion) {
        StockPosition peeked = requirePosition(stockPositionId);
        dimensionalSettings.lockMaterialReference(peeked.material().id());
        dimensionalSettings.lockAccountingSettings(peeked.material().id());
        StockPosition position = lockPosition(stockPositionId);
        responsibilityGuard.requireResponsible(position.warehouseId());
        if (position.version() != expectedStockPositionVersion) {
            throw new InvalidWarehouseStateException(
                    "Stock position changed since the composition was read: expectedVersion="
                            + expectedStockPositionVersion
                            + ", actualVersion="
                            + position.version());
        }
        if (position.quantity().value().compareTo(expectedQuantity) != 0) {
            throw new InvalidWarehouseStateException(
                    "Stock quantity changed since the composition was read: expected="
                            + expectedQuantity
                            + ", actual="
                            + position.quantity().value());
        }
        if (!isAssignedBarLength(position.material().id())) {
            throw new InvalidWarehouseStateException(
                    "Composition confirmation requires assigned BAR_LENGTH");
        }
        List<BarGroup> incoming = toDomainGroups(addedGroups);
        if (incoming.isEmpty()) {
            throw new InvalidWarehouseStateException("Confirmation requires at least one bar group");
        }
        Optional<StockPositionDimensionalComposition> recorded =
                compositions.findByStockPositionId(position.id());
        Status previous =
                recorded.map(StockPositionDimensionalComposition::status).orElse(Status.LENGTH_UNKNOWN);
        List<BarGroup> existing =
                recorded.filter(StockPositionDimensionalComposition::hasConfirmedGroups)
                        .map(StockPositionDimensionalComposition::groups)
                        .orElse(List.of());
        List<BarGroup> combined = new ArrayList<>(existing);
        combined.addAll(incoming);
        StockPositionDimensionalComposition resulting;
        try {
            resulting =
                    StockPositionDimensionalComposition.forQuantity(
                            position.id(), combined, position.quantity());
        } catch (IllegalArgumentException ex) {
            throw new InvalidWarehouseStateException(ex.getMessage(), ex);
        }
        resulting.requireConsistentWith(position.quantity());
        compositions.save(resulting);
        audit.saveConfirmation(
                position.material().id(),
                position.id(),
                currentUserId(),
                previous,
                resulting.status(),
                position.quantity(),
                incoming);
        try {
            stockPositions.updateQuantity(
                    position.id(), position.quantity(), expectedStockPositionVersion);
        } catch (OptimisticLockException ex) {
            throw new InvalidWarehouseStateException(
                    "Stock position changed since the composition was read: expectedVersion="
                            + expectedStockPositionVersion,
                    ex);
        }
    }

    private void activateInTransaction(UUID materialReferenceId) {
        MaterialReference material = requireMaterial(materialReferenceId);
        dimensionalSettings.lockMaterialReference(material.id());
        dimensionalSettings.lockAccountingSettings(material.id());
        lockMaterialPositions(material.id());
        if (!isAssignedBarLength(material.id())) {
            throw new InvalidWarehouseStateException(
                    "BAR_LENGTH activation requires a manually assigned BAR_LENGTH accounting method");
        }
        boolean previously = dimensionalSettings.isBarLengthActivated(material.id());
        List<StockPosition> positions = stockPositions.findByMaterial(material);
        for (StockPosition position : positions) {
            if (position.quantity().value().signum() <= 0) {
                continue;
            }
            Optional<StockPositionDimensionalComposition> recorded =
                    compositions.findByStockPositionId(position.id());
            if (recorded.isEmpty()
                    || !recorded.get().isConfirmed()
                    || recorded.get().isPartiallyConfirmed()) {
                recorded.ifPresent(value -> value.requireConsistentWith(position.quantity()));
                throw new InvalidWarehouseStateException(
                        "BAR_LENGTH activation requires every positive stock position to be fully CONFIRMED: "
                                + position.id());
            }
            recorded.get().requireConsistentWith(position.quantity());
        }
        if (hasIncompleteTransfer(material.id())) {
            throw new InvalidWarehouseStateException(
                    "BAR_LENGTH activation is blocked by an incomplete transfer of this material");
        }
        dimensionalSettings.saveBarLengthActivated(material.id(), true);
        audit.saveActivation(material.id(), currentUserId(), previously, true);
    }

    private boolean hasIncompleteTransfer(MaterialReferenceId materialId) {
        Integer documentCount =
                jdbcTemplate.queryForObject(
                        """
                        SELECT COUNT(*)
                        FROM warehouse.transfer_document_lines line
                        JOIN documents.documents document ON document.id = line.document_id
                        LEFT JOIN warehouse.transfer_document_settlement settlement
                            ON settlement.document_id = line.document_id
                        WHERE line.material_reference_id = ?
                          AND (
                            document.status = 'DRAFT'
                            OR (
                                document.status = 'POSTED'
                                AND COALESCE(settlement.settlement_state, 'AWAITING_RECEIPT')
                                    NOT IN ('SETTLED', 'CLOSED')
                            )
                          )
                        """,
                        Integer.class,
                        materialId.value());
        if (documentCount != null && documentCount > 0) {
            return true;
        }
        Integer legacy =
                jdbcTemplate.queryForObject(
                        """
                        SELECT COUNT(*)
                        FROM warehouse.warehouse_operations
                        WHERE material_reference_id = ?
                          AND operation_type IN ('TRANSFER_SEND', 'TRANSFER_RETURN')
                          AND status = 'DRAFT'
                        """,
                        Integer.class,
                        materialId.value());
        return legacy != null && legacy > 0;
    }

    private StockPosition lockPosition(UUID stockPositionId) {
        List<UUID> locked =
                jdbcTemplate.query(
                        """
                        SELECT id
                        FROM warehouse.stock_positions
                        WHERE id = ?
                        FOR UPDATE
                        """,
                        (rs, rowNum) -> rs.getObject("id", UUID.class),
                        stockPositionId);
        if (locked.isEmpty()) {
            throw new InvalidWarehouseStateException("Stock position not found: " + stockPositionId);
        }
        return requirePosition(stockPositionId);
    }

    private void lockMaterialPositions(MaterialReferenceId materialId) {
        jdbcTemplate.query(
                """
                SELECT id
                FROM warehouse.stock_positions
                WHERE material_reference_id = ?
                FOR UPDATE
                """,
                (rs, rowNum) -> rs.getObject("id", UUID.class),
                materialId.value());
    }

    private boolean isAssignedBarLength(MaterialReferenceId materialId) {
        return dimensionalSettings
                .findAccountingMethod(materialId)
                .filter(method -> method == WarehouseStockAccountingMethod.BAR_LENGTH)
                .isPresent();
    }

    private StockPosition requirePosition(UUID stockPositionId) {
        return stockPositions
                .findById(StockPositionId.of(stockPositionId))
                .orElseThrow(
                        () ->
                                new InvalidWarehouseStateException(
                                        "Stock position not found: " + stockPositionId));
    }

    private MaterialReference requireMaterial(UUID materialReferenceId) {
        return materials
                .findById(MaterialReferenceId.of(materialReferenceId))
                .orElseThrow(
                        () ->
                                new IllegalArgumentException(
                                        "Material reference not found: " + materialReferenceId));
    }

    private UUID currentUserId() {
        return authentication
                .currentSession()
                .map(session -> session.userId().value())
                .orElseThrow(() -> new AccessDeniedException("Authentication is required"));
    }

    private static List<BarGroup> toDomainGroups(List<ReceiptBarGroup> groups) {
        List<BarGroup> converted = new ArrayList<>();
        if (groups == null) {
            return List.of();
        }
        for (ReceiptBarGroup group : groups) {
            try {
                converted.add(
                        BarGroup.of(
                                BarLengthMm.of(group.lengthMm()), BigDecimal.valueOf(group.barCount())));
            } catch (IllegalArgumentException ex) {
                throw new InvalidWarehouseStateException(ex.getMessage(), ex);
            }
        }
        return List.copyOf(converted);
    }

    private static List<ReceiptBarGroup> toApiGroups(List<BarGroup> groups) {
        List<ReceiptBarGroup> converted = new ArrayList<>();
        for (BarGroup group : groups) {
            converted.add(new ReceiptBarGroup(group.lengthMm().value(), group.barCount()));
        }
        return List.copyOf(converted);
    }
}
