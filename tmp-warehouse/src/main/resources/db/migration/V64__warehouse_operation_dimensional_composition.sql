-- STAGE8-001F: immutable dimensional fact of a conducted warehouse operation
-- (consumption / adjustment on confirmed BAR_LENGTH composition).
-- Legacy quantitative operations and LENGTH_UNKNOWN paths have no rows here.

CREATE TABLE warehouse.warehouse_operation_dimensional_compositions (
    operation_id UUID PRIMARY KEY,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_warehouse_operation_dimensional_compositions_operation
        FOREIGN KEY (operation_id)
            REFERENCES warehouse.warehouse_operations (id)
);

CREATE TABLE warehouse.warehouse_operation_bar_groups (
    id UUID PRIMARY KEY,
    operation_id UUID NOT NULL,
    length_mm NUMERIC(19, 6) NOT NULL,
    bar_count INTEGER NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_warehouse_operation_bar_groups_composition
        FOREIGN KEY (operation_id)
            REFERENCES warehouse.warehouse_operation_dimensional_compositions (operation_id)
            ON DELETE CASCADE,
    CONSTRAINT uk_warehouse_operation_bar_groups_length
        UNIQUE (operation_id, length_mm),
    CONSTRAINT chk_warehouse_operation_bar_groups_length_positive
        CHECK (length_mm > 0),
    CONSTRAINT chk_warehouse_operation_bar_groups_count_positive
        CHECK (bar_count > 0)
);

CREATE INDEX idx_warehouse_operation_bar_groups_operation
    ON warehouse.warehouse_operation_bar_groups (operation_id);