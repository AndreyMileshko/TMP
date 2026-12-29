-- STAGE8-001G: PARTIALLY_CONFIRMED composition, separate BAR_LENGTH activation flag,
-- confirmation/activation audit. No backfill of lengths; existing materials are not activated.

ALTER TABLE warehouse.material_reference_accounting_settings
    ADD COLUMN bar_length_activated BOOLEAN NOT NULL DEFAULT FALSE;

ALTER TABLE warehouse.stock_position_dimensional_compositions
    DROP CONSTRAINT chk_stock_position_dimensional_composition_status;

ALTER TABLE warehouse.stock_position_dimensional_compositions
    ADD CONSTRAINT chk_stock_position_dimensional_composition_status
        CHECK (composition_status IN ('LENGTH_UNKNOWN', 'PARTIALLY_CONFIRMED', 'CONFIRMED'));

CREATE TABLE warehouse.dimensional_composition_confirmations (
    id UUID PRIMARY KEY,
    material_reference_id UUID NOT NULL,
    stock_position_id UUID NOT NULL,
    actor_user_id UUID,
    confirmed_at TIMESTAMP WITH TIME ZONE NOT NULL,
    previous_status VARCHAR(32) NOT NULL,
    new_status VARCHAR(32) NOT NULL,
    stock_quantity NUMERIC(19, 6) NOT NULL,
    CONSTRAINT fk_dimensional_composition_confirmations_material
        FOREIGN KEY (material_reference_id) REFERENCES warehouse.material_references (id),
    CONSTRAINT fk_dimensional_composition_confirmations_position
        FOREIGN KEY (stock_position_id) REFERENCES warehouse.stock_positions (id)
);

CREATE TABLE warehouse.dimensional_composition_confirmation_groups (
    id UUID PRIMARY KEY,
    confirmation_id UUID NOT NULL,
    length_mm NUMERIC(19, 6) NOT NULL,
    bar_count INTEGER NOT NULL,
    CONSTRAINT fk_dimensional_composition_confirmation_groups_confirmation
        FOREIGN KEY (confirmation_id)
            REFERENCES warehouse.dimensional_composition_confirmations (id),
    CONSTRAINT chk_dimensional_composition_confirmation_groups_length
        CHECK (length_mm > 0),
    CONSTRAINT chk_dimensional_composition_confirmation_groups_count
        CHECK (bar_count > 0)
);

CREATE INDEX idx_dimensional_composition_confirmations_position
    ON warehouse.dimensional_composition_confirmations (stock_position_id);

CREATE TABLE warehouse.bar_length_activations (
    id UUID PRIMARY KEY,
    material_reference_id UUID NOT NULL,
    actor_user_id UUID,
    activated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    previous_activated BOOLEAN NOT NULL,
    new_activated BOOLEAN NOT NULL,
    CONSTRAINT fk_bar_length_activations_material
        FOREIGN KEY (material_reference_id) REFERENCES warehouse.material_references (id)
);

CREATE INDEX idx_bar_length_activations_material
    ON warehouse.bar_length_activations (material_reference_id);
