-- STAGE8-001B: dimensional composition of stock positions (length × physical bar count).
-- No backfill; existing stock_positions.quantity is unchanged; BAR_LENGTH is not activated.
-- Absence of a composition row means legacy quantitative accounting still applies.

CREATE TABLE warehouse.stock_position_dimensional_compositions (
    stock_position_id UUID PRIMARY KEY,
    composition_status VARCHAR(32) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_stock_position_dimensional_compositions_position
        FOREIGN KEY (stock_position_id) REFERENCES warehouse.stock_positions (id),
    CONSTRAINT chk_stock_position_dimensional_composition_status
        CHECK (composition_status IN ('LENGTH_UNKNOWN', 'CONFIRMED'))
);

CREATE TABLE warehouse.stock_position_bar_groups (
    id UUID PRIMARY KEY,
    stock_position_id UUID NOT NULL,
    length_mm NUMERIC(19, 6) NOT NULL,
    bar_count INTEGER NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_stock_position_bar_groups_composition
        FOREIGN KEY (stock_position_id)
            REFERENCES warehouse.stock_position_dimensional_compositions (stock_position_id),
    CONSTRAINT uk_stock_position_bar_groups_length
        UNIQUE (stock_position_id, length_mm),
    CONSTRAINT chk_stock_position_bar_groups_length_positive
        CHECK (length_mm > 0),
    CONSTRAINT chk_stock_position_bar_groups_count_positive
        CHECK (bar_count > 0)
);

CREATE INDEX idx_stock_position_bar_groups_position
    ON warehouse.stock_position_bar_groups (stock_position_id);
