-- STAGE8-001A: manual stock accounting method assignment and standard bar lengths per material.
-- No backfill; absence of settings row means legacy quantitative rules still apply.

CREATE TABLE warehouse.material_reference_accounting_settings (
    material_reference_id UUID PRIMARY KEY,
    accounting_method VARCHAR(32) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_material_reference_accounting_settings_material
        FOREIGN KEY (material_reference_id) REFERENCES warehouse.material_references (id),
    CONSTRAINT chk_material_reference_accounting_method
        CHECK (accounting_method IN ('BAR_LENGTH', 'METER_ONLY', 'PIECE'))
);

CREATE TABLE warehouse.material_reference_standard_lengths (
    id UUID PRIMARY KEY,
    material_reference_id UUID NOT NULL,
    length_mm NUMERIC(19, 6) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_material_reference_standard_lengths_material
        FOREIGN KEY (material_reference_id) REFERENCES warehouse.material_references (id),
    CONSTRAINT uk_material_reference_standard_lengths_identity
        UNIQUE (material_reference_id, length_mm),
    CONSTRAINT chk_material_reference_standard_lengths_positive
        CHECK (length_mm > 0)
);

CREATE INDEX idx_material_reference_standard_lengths_material
    ON warehouse.material_reference_standard_lengths (material_reference_id);