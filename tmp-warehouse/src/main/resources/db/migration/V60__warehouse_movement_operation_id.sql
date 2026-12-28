-- Link warehouse movements to the warehouse operation that created them (1:N, nullable for legacy rows).

ALTER TABLE warehouse.warehouse_movements
    ADD COLUMN operation_id UUID NULL;

ALTER TABLE warehouse.warehouse_movements
    ADD CONSTRAINT fk_warehouse_movements_operation
        FOREIGN KEY (operation_id)
            REFERENCES warehouse.warehouse_operations (id);

CREATE INDEX idx_warehouse_movements_operation_id
    ON warehouse.warehouse_movements (operation_id);