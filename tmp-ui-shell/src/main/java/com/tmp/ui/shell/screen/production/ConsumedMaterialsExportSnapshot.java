package com.tmp.ui.shell.screen.production;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

/** In-memory aggregate for consumed-materials Excel export (same data as the order card tab). */
public final class ConsumedMaterialsExportSnapshot {

    private final String orderNumber;
    private final String customerName;
    private final List<Line> lines;

    public ConsumedMaterialsExportSnapshot(
            String orderNumber, String customerName, List<Line> lines) {
        this.orderNumber = Objects.requireNonNull(orderNumber, "orderNumber");
        this.customerName = customerName == null ? "" : customerName;
        this.lines = List.copyOf(Objects.requireNonNull(lines, "lines"));
    }

    public String orderNumber() {
        return orderNumber;
    }

    /** Raw customer name; blank means export header uses «—». */
    public String customerName() {
        return customerName;
    }

    public List<Line> lines() {
        return lines;
    }

    public record Line(
            String article,
            String name,
            String color,
            String unitOfMeasure,
            BigDecimal consumedQuantity) {
        public Line {
            Objects.requireNonNull(article, "article");
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(color, "color");
            Objects.requireNonNull(unitOfMeasure, "unitOfMeasure");
            Objects.requireNonNull(consumedQuantity, "consumedQuantity");
        }
    }
}