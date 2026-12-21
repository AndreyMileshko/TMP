package com.tmp.ui.shell.screen.warehouse;

import java.math.BigDecimal;
import java.util.Objects;

/** One product line parsed from a 1C «Заказ поставщику» XLSX export. */
public record SupplierOrderXlsxImportLine(
        String article,
        String name,
        String color,
        String size,
        BigDecimal quantity,
        String unitOfMeasure) {

    public SupplierOrderXlsxImportLine {
        Objects.requireNonNull(article, "article");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(color, "color");
        Objects.requireNonNull(size, "size");
        Objects.requireNonNull(quantity, "quantity");
        Objects.requireNonNull(unitOfMeasure, "unitOfMeasure");
    }
}