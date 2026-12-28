-- STAGE8-001E: transfer-scoped dimensional composition for BAR_LENGTH send/receive/return.
-- Shared IN_TRANSIT stock positions keep aggregated composition; isolation of a concrete
-- transfer uses remaining groups keyed by send operation. No backfill; BAR_LENGTH is not activated.

CREATE TABLE warehouse.transfer_allocation_dimensional_compositions (
    send_allocation_id UUID PRIMARY KEY,
    composition_status VARCHAR(32) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_transfer_allocation_dimensional_compositions_allocation
        FOREIGN KEY (send_allocation_id)
            REFERENCES warehouse.transfer_document_send_allocation (id)
            ON DELETE CASCADE,
    CONSTRAINT chk_transfer_allocation_dimensional_composition_status
        CHECK (composition_status IN ('LENGTH_UNKNOWN', 'CONFIRMED'))
);

CREATE TABLE warehouse.transfer_allocation_bar_groups (
    id UUID PRIMARY KEY,
    send_allocation_id UUID NOT NULL,
    length_mm NUMERIC(19, 6) NOT NULL,
    bar_count INTEGER NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_transfer_allocation_bar_groups_composition
        FOREIGN KEY (send_allocation_id)
            REFERENCES warehouse.transfer_allocation_dimensional_compositions (send_allocation_id)
            ON DELETE CASCADE,
    CONSTRAINT uk_transfer_allocation_bar_groups_length
        UNIQUE (send_allocation_id, length_mm),
    CONSTRAINT chk_transfer_allocation_bar_groups_length_positive
        CHECK (length_mm > 0),
    CONSTRAINT chk_transfer_allocation_bar_groups_count_positive
        CHECK (bar_count > 0)
);

CREATE TABLE warehouse.transfer_send_dimensional_compositions (
    send_operation_id UUID PRIMARY KEY,
    send_allocation_id UUID NULL,
    composition_status VARCHAR(32) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_transfer_send_dimensional_compositions_operation
        FOREIGN KEY (send_operation_id)
            REFERENCES warehouse.warehouse_operations (id),
    CONSTRAINT fk_transfer_send_dimensional_compositions_allocation
        FOREIGN KEY (send_allocation_id)
            REFERENCES warehouse.transfer_document_send_allocation (id),
    CONSTRAINT uk_transfer_send_dimensional_compositions_allocation
        UNIQUE (send_allocation_id),
    CONSTRAINT chk_transfer_send_dimensional_composition_status
        CHECK (composition_status IN ('LENGTH_UNKNOWN', 'CONFIRMED'))
);

CREATE TABLE warehouse.transfer_send_bar_groups (
    id UUID PRIMARY KEY,
    send_operation_id UUID NOT NULL,
    length_mm NUMERIC(19, 6) NOT NULL,
    remaining_bar_count INTEGER NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_transfer_send_bar_groups_composition
        FOREIGN KEY (send_operation_id)
            REFERENCES warehouse.transfer_send_dimensional_compositions (send_operation_id)
            ON DELETE CASCADE,
    CONSTRAINT uk_transfer_send_bar_groups_length
        UNIQUE (send_operation_id, length_mm),
    CONSTRAINT chk_transfer_send_bar_groups_length_positive
        CHECK (length_mm > 0),
    CONSTRAINT chk_transfer_send_bar_groups_remaining_non_negative
        CHECK (remaining_bar_count >= 0)
);

CREATE INDEX idx_transfer_send_bar_groups_operation
    ON warehouse.transfer_send_bar_groups (send_operation_id);
