package com.tmp.ui.shell.screen.production;

import java.util.Objects;

/** Read-only presentation row for consumed materials on the Production Order Card. */
public final class ConsumedMaterialRow {

    private final String articleLabel;
    private final String nameLabel;
    private final String colorLabel;
    private final String unitOfMeasureLabel;
    private final String consumedQuantityLabel;

    public ConsumedMaterialRow(
            String articleLabel,
            String nameLabel,
            String colorLabel,
            String unitOfMeasureLabel,
            String consumedQuantityLabel) {
        this.articleLabel = Objects.requireNonNull(articleLabel, "articleLabel");
        this.nameLabel = Objects.requireNonNull(nameLabel, "nameLabel");
        this.colorLabel = Objects.requireNonNull(colorLabel, "colorLabel");
        this.unitOfMeasureLabel = Objects.requireNonNull(unitOfMeasureLabel, "unitOfMeasureLabel");
        this.consumedQuantityLabel =
                Objects.requireNonNull(consumedQuantityLabel, "consumedQuantityLabel");
    }

    public String articleLabel() {
        return articleLabel;
    }

    public String nameLabel() {
        return nameLabel;
    }

    public String colorLabel() {
        return colorLabel;
    }

    public String unitOfMeasureLabel() {
        return unitOfMeasureLabel;
    }

    public String consumedQuantityLabel() {
        return consumedQuantityLabel;
    }
}