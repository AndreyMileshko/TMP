package com.tmp.warehouse.application;

import com.tmp.warehouse.domain.BarLengthMm;
import com.tmp.warehouse.domain.InvalidWarehouseStateException;
import com.tmp.warehouse.domain.MaterialReference;
import com.tmp.warehouse.domain.StockPosition;
import com.tmp.warehouse.domain.StockPositionDimensionalComposition;
import com.tmp.warehouse.domain.StockPositionDimensionalComposition.BarGroup;
import com.tmp.warehouse.domain.StockQuantity;
import com.tmp.warehouse.domain.StockState;
import com.tmp.warehouse.domain.StorageCellId;
import com.tmp.warehouse.domain.TransferSendDimensionalComposition;
import com.tmp.warehouse.domain.WarehouseId;
import com.tmp.warehouse.domain.WarehouseOperationId;
import com.tmp.warehouse.domain.WarehouseStockAccountingMethod;
import com.tmp.warehouse.domain.repository.MaterialReferenceDimensionalSettingsRepository;
import com.tmp.warehouse.domain.repository.StockPositionDimensionalCompositionRepository;
import com.tmp.warehouse.domain.repository.StockPositionRepository;
import com.tmp.warehouse.domain.repository.TransferSendDimensionalCompositionRepository;
import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Moves confirmed {@code BAR_LENGTH} composition together with physical bars (STAGE8-001E).
 *
 * <p>Quantitative stock updates remain owned by {@link WarehouseOperationEngine}. This service
 * keeps dimensional composition consistent in the same transaction. Legacy / {@code METER_ONLY} /
 * {@code PIECE} / unassigned materials keep the quantitative path. {@code LENGTH_UNKNOWN} and
 * unrecorded composition move as meterage without inventing lengths.
 */
@SuppressFBWarnings(
        value = "EI_EXPOSE_REP2",
        justification = "Stores injected repositories.")
public final class WarehouseDimensionalRelocationService {

    private final StockPositionRepository stockPositions;
    private final MaterialReferenceDimensionalSettingsRepository dimensionalSettings;
    private final StockPositionDimensionalCompositionRepository compositions;
    private final TransferSendDimensionalCompositionRepository transferCompositions;

    public WarehouseDimensionalRelocationService(
            StockPositionRepository stockPositions,
            MaterialReferenceDimensionalSettingsRepository dimensionalSettings,
            StockPositionDimensionalCompositionRepository compositions,
            TransferSendDimensionalCompositionRepository transferCompositions) {
        this.stockPositions = Objects.requireNonNull(stockPositions, "stockPositions");
        this.dimensionalSettings =
                Objects.requireNonNull(dimensionalSettings, "dimensionalSettings");
        this.compositions = Objects.requireNonNull(compositions, "compositions");
        this.transferCompositions =
                Objects.requireNonNull(transferCompositions, "transferCompositions");
    }

    public boolean isBarLength(MaterialReference material) {
        return dimensionalSettings.isBarLengthActivated(material.id());
    }

    public boolean isBarLengthAssigned(MaterialReference material) {
        return dimensionalSettings
                .findAccountingMethod(material.id())
                .filter(method -> method == WarehouseStockAccountingMethod.BAR_LENGTH)
                .isPresent();
    }

    public void lockAssignedSettings(MaterialReference material) {
        dimensionalSettings.lockMaterialReference(material.id());
        if (isBarLengthAssigned(material)) {
            dimensionalSettings.lockAccountingSettings(material.id());
        }
    }

    public StockQuantity requireMoveQuantity(
            MaterialReference material,
            WarehouseId warehouseId,
            StorageCellId sourceCellId,
            StockQuantity requestedQuantity,
            List<ReceiptRequest.ConfirmedBarGroup> groups) {
        Objects.requireNonNull(requestedQuantity, "requestedQuantity");
        List<ReceiptRequest.ConfirmedBarGroup> safeGroups = groups == null ? List.of() : groups;
        if (!isBarLengthAssigned(material)) {
            if (!safeGroups.isEmpty()) {
                throw new InvalidWarehouseStateException(
                        "Confirmed bar composition is accepted only for materials with assigned BAR_LENGTH");
            }
            return requestedQuantity;
        }
        StockPosition source = requirePosition(warehouseId, sourceCellId, material, StockState.AVAILABLE);
        Optional<StockPositionDimensionalComposition> recorded =
                compositions.findByStockPositionId(source.id());
        if (!safeGroups.isEmpty()) {
            if (recorded.isEmpty() || !recorded.get().hasConfirmedGroups()) {
                throw new InvalidWarehouseStateException(
                        "Confirmed bar composition cannot be applied to unconfirmed BAR_LENGTH stock");
            }
            List<BarGroup> outgoing = toBarGroups(safeGroups);
            requireGroupsPresent(outgoing, "BAR_LENGTH move requires confirmed physical bar composition");
            StockQuantity derived = derivedMeterage(outgoing);
            if (requestedQuantity.value().compareTo(derived.value()) != 0) {
                throw new InvalidWarehouseStateException(
                        "Move quantity "
                                + requestedQuantity
                                + " does not match confirmed composition meterage "
                                + derived);
            }
            recorded.get().requireConsistentWith(source.quantity());
            try {
                recorded.get().subtractConfirmed(outgoing);
            } catch (IllegalArgumentException ex) {
                throw new InvalidWarehouseStateException(ex.getMessage(), ex);
            }
            return derived;
        }
        if (recorded.isPresent() && recorded.get().hasConfirmedGroups()) {
            if (recorded.get().isConfirmed()) {
                throw new InvalidWarehouseStateException(
                        "Quantitative move cannot change confirmed dimensional groups");
            }
            StockQuantity unknown = recorded.get().unknownMeterage(source.quantity()).orElseThrow();
            if (requestedQuantity.value().compareTo(unknown.value()) > 0) {
                throw new InvalidWarehouseStateException(
                        "Quantitative move exceeds unknown remainder "
                                + unknown
                                + " and cannot move confirmed bars");
            }
        }
        if (isBarLength(material)
                && source.quantity().value().signum() > 0
                && (recorded.isEmpty() || !recorded.get().isConfirmed())) {
            throw new InvalidWarehouseStateException(
                    "Activated BAR_LENGTH move requires fully confirmed dimensional composition");
        }
        return requestedQuantity;
    }

    public void requireCompatibleDestination(
            MaterialReference material,
            WarehouseId warehouseId,
            StorageCellId destinationCellId,
            boolean movingConfirmed) {
        if (!isBarLengthAssigned(material)) {
            return;
        }
        if (!isBarLength(material)) {
            return;
        }
        Optional<StockPosition> destination =
                stockPositions.findByNaturalKey(
                        warehouseId, destinationCellId, material, StockState.AVAILABLE);
        if (destination.isEmpty()) {
            return;
        }
        Optional<StockPositionDimensionalComposition> recorded =
                compositions.findByStockPositionId(destination.get().id());
        boolean destinationConfirmed = isConfirmed(recorded);
        boolean destinationUnknown =
                recorded.isPresent() && recorded.get().isLengthUnknown()
                        || destination.get().quantity().value().signum() > 0 && recorded.isEmpty();
        if (movingConfirmed && destinationUnknown && destination.get().quantity().value().signum() > 0) {
            throw new InvalidWarehouseStateException(
                    "Confirmed BAR_LENGTH bars cannot be merged into unconfirmed destination stock");
        }
        if (!movingConfirmed
                && destinationConfirmed
                && destination.get().quantity().value().signum() > 0) {
            throw new InvalidWarehouseStateException(
                    "Unconfirmed BAR_LENGTH stock cannot be merged into confirmed destination composition");
        }
    }

    public void applyMove(
            MaterialReference material,
            WarehouseId warehouseId,
            StorageCellId sourceCellId,
            StorageCellId destinationCellId) {
        if (!isBarLengthAssigned(material)) {
            return;
        }
        StockPosition source = requirePosition(warehouseId, sourceCellId, material, StockState.AVAILABLE);
        StockPosition destination =
                requirePosition(warehouseId, destinationCellId, material, StockState.AVAILABLE);
        relocatePositionComposition(source, destination);
    }

    public Optional<StockPositionDimensionalComposition> findAvailableComposition(
            MaterialReference material, WarehouseId warehouseId, StorageCellId sourceCellId) {
        StockPosition source = requirePosition(warehouseId, sourceCellId, material, StockState.AVAILABLE);
        return compositions.findByStockPositionId(source.id());
    }

    public void stageSendAllocation(
            UUID sendAllocationId,
            MaterialReference material,
            WarehouseId warehouseId,
            StorageCellId sourceCellId,
            StockQuantity quantity,
            List<ReceiptRequest.ConfirmedBarGroup> groups) {
        List<ReceiptRequest.ConfirmedBarGroup> safeGroups = groups == null ? List.of() : groups;
        if (!isBarLengthAssigned(material)) {
            if (!safeGroups.isEmpty()) {
                throw new InvalidWarehouseStateException(
                        "Confirmed bar composition is accepted only for materials with assigned BAR_LENGTH");
            }
            return;
        }
        lockAssignedSettings(material);
        StockPosition source = requirePosition(warehouseId, sourceCellId, material, StockState.AVAILABLE);
        Optional<StockPositionDimensionalComposition> recorded =
                compositions.findByStockPositionId(source.id());
        if (!safeGroups.isEmpty()) {
            if (recorded.isEmpty() || !recorded.get().hasConfirmedGroups()) {
                throw new InvalidWarehouseStateException(
                        "Confirmed bar composition cannot be applied to unconfirmed BAR_LENGTH stock");
            }
            List<BarGroup> outgoing = toBarGroups(safeGroups);
            requireGroupsPresent(
                    outgoing, "BAR_LENGTH transfer send requires confirmed physical bar composition");
            StockQuantity derived = derivedMeterage(outgoing);
            if (quantity.value().compareTo(derived.value()) != 0) {
                throw new InvalidWarehouseStateException(
                        "Transfer send quantity "
                                + quantity
                                + " does not match confirmed composition meterage "
                                + derived);
            }
            recorded.get().requireConsistentWith(source.quantity());
            try {
                recorded.get().subtractConfirmed(outgoing);
            } catch (IllegalArgumentException ex) {
                throw new InvalidWarehouseStateException(ex.getMessage(), ex);
            }
            transferCompositions.savePending(
                    sendAllocationId,
                    StockPositionDimensionalComposition.confirmed(source.id(), outgoing));
            return;
        }
        if (recorded.isPresent() && recorded.get().hasConfirmedGroups()) {
            if (recorded.get().isConfirmed() || isBarLength(material)) {
                throw new InvalidWarehouseStateException(
                        "BAR_LENGTH transfer send requires confirmed physical bar composition");
            }
            StockQuantity unknown = recorded.get().unknownMeterage(source.quantity()).orElseThrow();
            if (quantity.value().compareTo(unknown.value()) > 0) {
                throw new InvalidWarehouseStateException(
                        "Quantitative transfer send exceeds unknown remainder " + unknown);
            }
            return;
        }
        if (isBarLength(material)
                && source.quantity().value().signum() > 0
                && (recorded.isEmpty() || !recorded.get().isConfirmed())) {
            throw new InvalidWarehouseStateException(
                    "Activated BAR_LENGTH transfer send requires fully confirmed dimensional composition");
        }
        if (recorded.isPresent() && recorded.get().isLengthUnknown()) {
            transferCompositions.savePending(
                    sendAllocationId, StockPositionDimensionalComposition.lengthUnknown(source.id()));
        }
    }

    public void applyTransferSend(
            MaterialReference material,
            WarehouseId warehouseId,
            StorageCellId sourceCellId,
            WarehouseOperationId sendOperationId,
            UUID sendAllocationId) {
        if (!isBarLengthAssigned(material)) {
            return;
        }
        lockAssignedSettings(material);
        StockPosition source = requirePosition(warehouseId, sourceCellId, material, StockState.AVAILABLE);
        StockPosition inTransit =
                requirePosition(warehouseId, sourceCellId, material, StockState.IN_TRANSIT);
        Optional<StockPositionDimensionalComposition> pending =
                sendAllocationId == null
                        ? Optional.empty()
                        : transferCompositions.findPending(sendAllocationId);
        Optional<StockPositionDimensionalComposition> sourceComposition =
                compositions.findByStockPositionId(source.id());
        if (pending.isPresent() && pending.get().isConfirmed()) {
            List<BarGroup> outgoing = pending.get().groups();
            subtractFromPosition(source, outgoing);
            mergeIntoPosition(inTransit, outgoing);
            transferCompositions.saveOutstanding(
                    TransferSendDimensionalComposition.confirmed(
                            sendOperationId, sendAllocationId, outgoing));
            return;
        }
        if (sourceComposition.isPresent() && sourceComposition.get().isConfirmed()
                && !sourceComposition.get().groups().isEmpty()) {
            throw new InvalidWarehouseStateException(
                    "BAR_LENGTH transfer send requires confirmed physical bar composition");
        }
        if (sourceComposition.isPresent() && sourceComposition.get().hasConfirmedGroups()) {
            compositions.save(
                    StockPositionDimensionalComposition.forQuantity(
                            source.id(), sourceComposition.get().groups(), source.quantity()));
            rebalanceUnknownDestination(inTransit);
            transferCompositions.saveOutstanding(
                    TransferSendDimensionalComposition.lengthUnknown(
                            sendOperationId, sendAllocationId));
            return;
        }
        if (pending.isPresent() && pending.get().isLengthUnknown()
                || sourceComposition.isPresent() && sourceComposition.get().isLengthUnknown()) {
            markUnknown(source);
            markUnknown(inTransit);
            transferCompositions.saveOutstanding(
                    TransferSendDimensionalComposition.lengthUnknown(
                            sendOperationId, sendAllocationId));
        }
    }

    public void applyDraftTransferSend(
            MaterialReference material,
            WarehouseId warehouseId,
            StorageCellId sourceCellId,
            StockQuantity quantity,
            WarehouseOperationId sendOperationId,
            List<ReceiptRequest.ConfirmedBarGroup> groups) {
        if (!isBarLengthAssigned(material)) {
            if (groups != null && !groups.isEmpty()) {
                throw new InvalidWarehouseStateException(
                        "Confirmed bar composition is accepted only for materials with assigned BAR_LENGTH");
            }
            return;
        }
        StockPosition source = requirePosition(warehouseId, sourceCellId, material, StockState.AVAILABLE);
        StockPosition inTransit =
                requirePosition(warehouseId, sourceCellId, material, StockState.IN_TRANSIT);
        Optional<StockPositionDimensionalComposition> recorded =
                compositions.findByStockPositionId(source.id());
        List<ReceiptRequest.ConfirmedBarGroup> safeGroups = groups == null ? List.of() : groups;
        if (!safeGroups.isEmpty() || isConfirmedLookingAtRemaining(source, recorded, safeGroups)) {
            List<BarGroup> outgoing = toBarGroups(safeGroups);
            requireGroupsPresent(
                    outgoing, "BAR_LENGTH transfer send requires confirmed physical bar composition");
            StockQuantity derived = derivedMeterage(outgoing);
            if (quantity.value().compareTo(derived.value()) != 0) {
                throw new InvalidWarehouseStateException(
                        "Transfer send quantity "
                                + quantity
                                + " does not match confirmed composition meterage "
                                + derived);
            }
            subtractFromPosition(source, outgoing);
            mergeIntoPosition(inTransit, outgoing);
            transferCompositions.saveOutstanding(
                    TransferSendDimensionalComposition.confirmed(sendOperationId, null, outgoing));
            return;
        }
        if (recorded.isPresent() && recorded.get().hasConfirmedGroups()) {
            compositions.save(
                    StockPositionDimensionalComposition.forQuantity(
                            source.id(), recorded.get().groups(), source.quantity()));
            rebalanceUnknownDestination(inTransit);
            transferCompositions.saveOutstanding(
                    TransferSendDimensionalComposition.lengthUnknown(sendOperationId, null));
            return;
        }
        if (recorded.isPresent() && recorded.get().isLengthUnknown()) {
            markUnknown(source);
            markUnknown(inTransit);
            transferCompositions.saveOutstanding(
                    TransferSendDimensionalComposition.lengthUnknown(sendOperationId, null));
        }
    }

    public void requireDraftSendComposition(
            MaterialReference material,
            WarehouseId warehouseId,
            StorageCellId sourceCellId,
            StockQuantity quantity,
            List<ReceiptRequest.ConfirmedBarGroup> groups) {
        requireMoveQuantity(material, warehouseId, sourceCellId, quantity, groups);
    }

    private boolean isConfirmedLookingAtRemaining(
            StockPosition source,
            Optional<StockPositionDimensionalComposition> recorded,
            List<ReceiptRequest.ConfirmedBarGroup> groups) {
        return isConfirmed(recorded) && groups != null && !groups.isEmpty();
    }

    public List<BarGroup> requireReceiveGroups(
            WarehouseOperationId sendOperationId,
            StockQuantity quantity,
            List<ReceiptRequest.ConfirmedBarGroup> requestedGroups) {
        Optional<TransferSendDimensionalComposition> outstanding =
                transferCompositions.findOutstanding(sendOperationId);
        if (outstanding.isEmpty()) {
            if (requestedGroups != null && !requestedGroups.isEmpty()) {
                throw new InvalidWarehouseStateException(
                        "Confirmed bar composition is accepted only for transfers with BAR_LENGTH composition");
            }
            return List.of();
        }
        TransferSendDimensionalComposition remaining = outstanding.get();
        if (remaining.isLengthUnknown()) {
            if (requestedGroups != null && !requestedGroups.isEmpty()) {
                throw new InvalidWarehouseStateException(
                        "Confirmed bar composition cannot be applied to LENGTH_UNKNOWN transfer");
            }
            return List.of();
        }
        List<BarGroup> incoming =
                requestedGroups == null || requestedGroups.isEmpty()
                        ? remaining.remainingGroups()
                        : toBarGroups(requestedGroups);
        requireGroupsPresent(
                incoming, "BAR_LENGTH transfer receive requires confirmed physical bar composition");
        StockQuantity derived = derivedMeterage(incoming);
        if (quantity.value().compareTo(derived.value()) != 0) {
            throw new InvalidWarehouseStateException(
                    "Transfer receive quantity "
                            + quantity
                            + " does not match confirmed composition meterage "
                            + derived);
        }
        try {
            remaining.subtractConfirmed(incoming);
        } catch (IllegalArgumentException ex) {
            throw new InvalidWarehouseStateException(
                    "Cannot receive bars that do not belong to this transfer: " + ex.getMessage(),
                    ex);
        }
        return incoming;
    }

    public void applyTransferReceive(
            MaterialReference material,
            WarehouseId sourceWarehouseId,
            StorageCellId sourceCellId,
            WarehouseId destinationWarehouseId,
            StorageCellId destinationCellId,
            WarehouseOperationId sendOperationId,
            List<BarGroup> receivedGroups) {
        Optional<TransferSendDimensionalComposition> outstanding =
                transferCompositions.findOutstanding(sendOperationId);
        if (outstanding.isEmpty()) {
            return;
        }
        StockPosition inTransit =
                requirePosition(sourceWarehouseId, sourceCellId, material, StockState.IN_TRANSIT);
        StockPosition destination =
                requirePosition(
                        destinationWarehouseId, destinationCellId, material, StockState.AVAILABLE);
        TransferSendDimensionalComposition remaining = outstanding.get();
        if (remaining.isConfirmed()) {
            subtractFromPosition(inTransit, receivedGroups);
            mergeIntoPosition(destination, receivedGroups);
            transferCompositions.saveOutstanding(remaining.subtractConfirmed(receivedGroups));
            return;
        }
        rebalanceUnknownDestination(inTransit);
        rebalanceUnknownDestination(destination);
    }

    public List<BarGroup> remainingConfirmedGroups(WarehouseOperationId sendOperationId) {
        return transferCompositions
                .findOutstanding(sendOperationId)
                .filter(TransferSendDimensionalComposition::isConfirmed)
                .map(TransferSendDimensionalComposition::remainingGroups)
                .orElse(List.of());
    }

    public void applyTransferReturn(
            MaterialReference material,
            WarehouseId warehouseId,
            StorageCellId inTransitSourceCellId,
            StorageCellId returnStorageCellId,
            WarehouseOperationId sendOperationId,
            List<BarGroup> returnedGroups) {
        Optional<TransferSendDimensionalComposition> outstanding =
                transferCompositions.findOutstanding(sendOperationId);
        if (outstanding.isEmpty()) {
            return;
        }
        StockPosition inTransit =
                requirePosition(warehouseId, inTransitSourceCellId, material, StockState.IN_TRANSIT);
        StockPosition destination =
                requirePosition(warehouseId, returnStorageCellId, material, StockState.AVAILABLE);
        TransferSendDimensionalComposition remaining = outstanding.get();
        if (remaining.isConfirmed()) {
            List<BarGroup> groups =
                    returnedGroups == null || returnedGroups.isEmpty()
                            ? remaining.remainingGroups()
                            : returnedGroups;
            subtractFromPosition(inTransit, groups);
            mergeIntoPosition(destination, groups);
            transferCompositions.saveOutstanding(remaining.subtractConfirmed(groups));
            return;
        }
        rebalanceUnknownDestination(inTransit);
        rebalanceUnknownDestination(destination);
    }

    public static List<BarGroup> toBarGroups(List<ReceiptRequest.ConfirmedBarGroup> groups) {
        List<BarGroup> converted = new ArrayList<>();
        if (groups == null) {
            return List.of();
        }
        for (ReceiptRequest.ConfirmedBarGroup group : groups) {
            converted.add(BarGroup.of(BarLengthMm.of(group.lengthMm()), group.barCount()));
        }
        return List.copyOf(converted);
    }

    public static StockQuantity derivedMeterage(List<BarGroup> groups) {
        return StockPositionDimensionalComposition.confirmed(com.tmp.warehouse.domain.StockPositionId.generate(), groups)
                .derivedMeterage()
                .orElseThrow();
    }

    private void relocatePositionComposition(StockPosition sourceAfter, StockPosition destinationAfter) {
        Optional<StockPositionDimensionalComposition> sourceRecorded =
                compositions.findByStockPositionId(sourceAfter.id());
        Optional<StockPositionDimensionalComposition> destinationRecorded =
                compositions.findByStockPositionId(destinationAfter.id());
        if (sourceRecorded.isPresent() && sourceRecorded.get().hasConfirmedGroups()) {
            compositions.save(
                    StockPositionDimensionalComposition.forQuantity(
                            sourceAfter.id(),
                            sourceRecorded.get().groups(),
                            sourceAfter.quantity()));
        } else if (sourceAfter.quantity().value().signum() == 0 && sourceRecorded.isPresent()) {
            if (sourceRecorded.get().isConfirmed()) {
                compositions.save(StockPositionDimensionalComposition.confirmedEmpty(sourceAfter.id()));
            } else {
                compositions.save(StockPositionDimensionalComposition.lengthUnknown(sourceAfter.id()));
            }
        }
        if (destinationRecorded.isPresent() && destinationRecorded.get().hasConfirmedGroups()) {
            compositions.save(
                    StockPositionDimensionalComposition.forQuantity(
                            destinationAfter.id(),
                            destinationRecorded.get().groups(),
                            destinationAfter.quantity()));
        } else if (destinationRecorded.isEmpty()
                && sourceRecorded.isPresent()
                && sourceRecorded.get().isLengthUnknown()) {
            compositions.save(StockPositionDimensionalComposition.lengthUnknown(destinationAfter.id()));
        }
    }

    /**
     * Applies a confirmed composition delta after the quantitative engine has already moved stock.
     * The source composition stored before the engine call is required because the source position
     * quantity has already decreased.
     */
    public void applyConfirmedMove(
            MaterialReference material,
            WarehouseId warehouseId,
            StorageCellId sourceCellId,
            StorageCellId destinationCellId,
            List<BarGroup> outgoing,
            StockPositionDimensionalComposition sourceBefore) {
        StockPosition source = requirePosition(warehouseId, sourceCellId, material, StockState.AVAILABLE);
        StockPosition destination =
                requirePosition(warehouseId, destinationCellId, material, StockState.AVAILABLE);
        StockPositionDimensionalComposition remaining = sourceBefore.subtractConfirmed(outgoing);
        compositions.save(
                StockPositionDimensionalComposition.forQuantity(
                        source.id(), remaining.groups(), source.quantity()));
        mergeIntoPosition(destination, outgoing);
    }

    public StockPositionDimensionalComposition requireConfirmedSource(
            MaterialReference material, WarehouseId warehouseId, StorageCellId sourceCellId) {
        StockPosition source = requirePosition(warehouseId, sourceCellId, material, StockState.AVAILABLE);
        StockPositionDimensionalComposition recorded =
                compositions
                        .findByStockPositionId(source.id())
                        .orElseThrow(
                                () ->
                                        new InvalidWarehouseStateException(
                                                "BAR_LENGTH stock position has no confirmed dimensional composition"));
        if (!recorded.hasConfirmedGroups()) {
            throw new InvalidWarehouseStateException(
                    "BAR_LENGTH stock position composition is LENGTH_UNKNOWN");
        }
        recorded.requireConsistentWith(source.quantity());
        return recorded;
    }

    private void subtractFromPosition(StockPosition position, List<BarGroup> outgoing) {
        Optional<StockPositionDimensionalComposition> recorded =
                compositions.findByStockPositionId(position.id());
        if (recorded.isEmpty() || !recorded.get().hasConfirmedGroups()) {
            throw new InvalidWarehouseStateException(
                    "Confirmed BAR_LENGTH composition missing on stock position " + position.id());
        }
        StockPositionDimensionalComposition remaining = recorded.get().subtractConfirmed(outgoing);
        compositions.save(
                StockPositionDimensionalComposition.forQuantity(
                        position.id(), remaining.groups(), position.quantity()));
    }

    private void mergeIntoPosition(StockPosition position, List<BarGroup> incoming) {
        Optional<StockPositionDimensionalComposition> recorded =
                compositions.findByStockPositionId(position.id());
        List<BarGroup> existing =
                recorded.filter(StockPositionDimensionalComposition::hasConfirmedGroups)
                        .map(StockPositionDimensionalComposition::groups)
                        .orElse(List.of());
        List<BarGroup> combined = new ArrayList<>(existing);
        combined.addAll(incoming);
        compositions.save(
                StockPositionDimensionalComposition.forQuantity(
                        position.id(), combined, position.quantity()));
    }

    private void rebalanceUnknownDestination(StockPosition position) {
        Optional<StockPositionDimensionalComposition> recorded =
                compositions.findByStockPositionId(position.id());
        if (recorded.isPresent() && recorded.get().hasConfirmedGroups()) {
            compositions.save(
                    StockPositionDimensionalComposition.forQuantity(
                            position.id(), recorded.get().groups(), position.quantity()));
            return;
        }
        markUnknown(position);
    }

    private void markUnknown(StockPosition position) {
        Optional<StockPositionDimensionalComposition> recorded =
                compositions.findByStockPositionId(position.id());
        if (recorded.isPresent() && recorded.get().isConfirmed() && !recorded.get().groups().isEmpty()) {
            throw new InvalidWarehouseStateException(
                    "LENGTH_UNKNOWN stock cannot be merged with confirmed BAR_LENGTH composition");
        }
        compositions.save(StockPositionDimensionalComposition.lengthUnknown(position.id()));
    }

    private StockPosition requirePosition(
            WarehouseId warehouseId,
            StorageCellId cellId,
            MaterialReference material,
            StockState state) {
        return stockPositions
                .findByNaturalKey(warehouseId, cellId, material, state)
                .orElseThrow(
                        () ->
                                new InvalidWarehouseStateException(
                                        "Stock position missing for dimensional relocation: warehouse="
                                                + warehouseId
                                                + ", cell="
                                                + cellId
                                                + ", state="
                                                + state));
    }

    private static boolean isConfirmed(Optional<StockPositionDimensionalComposition> recorded) {
        return recorded.isPresent() && recorded.get().isConfirmed();
    }

    private static void requireGroupsPresent(List<BarGroup> groups, String message) {
        if (groups == null || groups.isEmpty()) {
            throw new InvalidWarehouseStateException(message);
        }
        for (BarGroup group : groups) {
            if (group.barCount() <= 0) {
                throw new InvalidWarehouseStateException(
                        "Bar count must be a positive integer: " + group.barCount());
            }
        }
    }
}
