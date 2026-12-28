package com.tmp.warehouse.domain;

import com.tmp.warehouse.domain.StockPositionDimensionalComposition.BarGroup;
import com.tmp.warehouse.domain.StockPositionDimensionalComposition.Status;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Dimensional composition belonging to one transfer send. Remaining groups isolate this transfer
 * from other bars of the same material sitting in the shared {@code IN_TRANSIT} pool.
 */
public final class TransferSendDimensionalComposition {

    private final WarehouseOperationId sendOperationId;
    private final UUID sendAllocationId;
    private final Status status;
    private final List<BarGroup> remainingGroups;

    private TransferSendDimensionalComposition(
            WarehouseOperationId sendOperationId,
            UUID sendAllocationId,
            Status status,
            List<BarGroup> remainingGroups) {
        this.sendOperationId = sendOperationId;
        this.sendAllocationId = sendAllocationId;
        this.status = status;
        this.remainingGroups = remainingGroups;
    }

    public static TransferSendDimensionalComposition lengthUnknown(
            WarehouseOperationId sendOperationId, UUID sendAllocationId) {
        Objects.requireNonNull(sendOperationId, "sendOperationId");
        return new TransferSendDimensionalComposition(
                sendOperationId, sendAllocationId, Status.LENGTH_UNKNOWN, List.of());
    }

    public static TransferSendDimensionalComposition confirmed(
            WarehouseOperationId sendOperationId, UUID sendAllocationId, List<BarGroup> remainingGroups) {
        Objects.requireNonNull(sendOperationId, "sendOperationId");
        Objects.requireNonNull(remainingGroups, "remainingGroups");
        StockPositionDimensionalComposition snapshot =
                StockPositionDimensionalComposition.confirmed(
                        StockPositionId.generate(), remainingGroups);
        return new TransferSendDimensionalComposition(
                sendOperationId, sendAllocationId, Status.CONFIRMED, snapshot.groups());
    }

    public WarehouseOperationId sendOperationId() {
        return sendOperationId;
    }

    public Optional<UUID> sendAllocationId() {
        return Optional.ofNullable(sendAllocationId);
    }

    public Status status() {
        return status;
    }

    public List<BarGroup> remainingGroups() {
        return List.copyOf(remainingGroups);
    }

    public boolean isLengthUnknown() {
        return status == Status.LENGTH_UNKNOWN;
    }

    public boolean isConfirmed() {
        return status == Status.CONFIRMED;
    }

    public TransferSendDimensionalComposition subtractConfirmed(List<BarGroup> outgoing) {
        if (!isConfirmed()) {
            throw new IllegalArgumentException(
                    "Confirmed bars cannot be taken from LENGTH_UNKNOWN transfer composition");
        }
        StockPositionDimensionalComposition remaining =
                StockPositionDimensionalComposition.confirmed(
                                StockPositionId.generate(), remainingGroups)
                        .subtractConfirmed(outgoing);
        return confirmed(sendOperationId, sendAllocationId, remaining.groups());
    }
}
