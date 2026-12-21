package com.tmp.ui.shell.screen.production;

import java.io.IOException;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Objects;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.DataFormat;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

/** Writes the consumed-materials tab aggregate to a single-sheet XLSX workbook. */
public final class ProductionConsumedMaterialsXlsxWriter {

    static final DateTimeFormatter FORMATION_TIME =
            DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    private static final String SHEET_NAME = "Списанные материалы";
    private static final String[] TABLE_HEADERS =
            {"Артикул", "Наименование", "Цвет", "Ед. изм.", "Списано"};

    /** Excel stores numeric cells as IEEE-754 binary64 (~15 decimal significant digits). */
    private static final MathContext EXCEL_SIGNIFICANT_DIGITS =
            new MathContext(15, RoundingMode.HALF_UP);

    private ProductionConsumedMaterialsXlsxWriter() {}

    public static String suggestedFileName(String orderNumber) {
        String number =
                orderNumber == null || orderNumber.isBlank()
                        ? "заказ"
                        : sanitizeFileNameSegment(orderNumber);
        return "Списанные материалы - " + number + ".xlsx";
    }

    private static String sanitizeFileNameSegment(String raw) {
        if (raw == null || raw.isBlank()) {
            return "заказ";
        }
        return raw.replaceAll("[\\\\/:*?\"<>|]", "_").trim();
    }

    public static void write(
            ConsumedMaterialsExportSnapshot snapshot, Path target, Clock clock, ZoneId zoneId)
            throws IOException {
        Objects.requireNonNull(snapshot, "snapshot");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(clock, "clock");
        Objects.requireNonNull(zoneId, "zoneId");
        Path parent = target.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        try (Workbook workbook = new XSSFWorkbook();
                OutputStream out = Files.newOutputStream(target)) {
            populateWorkbook(workbook, snapshot, clock, zoneId);
            workbook.write(out);
        }
    }

    static void populateWorkbook(
            Workbook workbook,
            ConsumedMaterialsExportSnapshot snapshot,
            Clock clock,
            ZoneId zoneId) {
        Sheet sheet = workbook.createSheet(SHEET_NAME);
        DataFormat dataFormat = workbook.createDataFormat();

        CellStyle textCellStyle = workbook.createCellStyle();
        textCellStyle.setDataFormat(dataFormat.getFormat("@"));

        CellStyle headerLabelStyle = workbook.createCellStyle();
        Font headerLabelFont = workbook.createFont();
        headerLabelFont.setBold(true);
        headerLabelStyle.setFont(headerLabelFont);

        CellStyle tableHeaderStyle = workbook.createCellStyle();
        Font tableHeaderFont = workbook.createFont();
        tableHeaderFont.setBold(true);
        tableHeaderStyle.setFont(tableHeaderFont);
        tableHeaderStyle.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        tableHeaderStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

        int rowIndex = 0;
        rowIndex = writeHeaderPair(sheet, rowIndex, "Номер заказа", snapshot.orderNumber(), null);
        rowIndex =
                writeHeaderPair(
                        sheet,
                        rowIndex,
                        "Заказчик",
                        formatCustomer(snapshot.customerName()),
                        null);
        rowIndex =
                writeHeaderPair(
                        sheet,
                        rowIndex,
                        "Дата и время формирования",
                        clock.instant().atZone(zoneId).format(FORMATION_TIME),
                        headerLabelStyle);
        rowIndex++;

        Row tableHeaderRow = sheet.createRow(rowIndex++);
        for (int column = 0; column < TABLE_HEADERS.length; column++) {
            Cell cell = tableHeaderRow.createCell(column);
            cell.setCellValue(TABLE_HEADERS[column]);
            cell.setCellStyle(tableHeaderStyle);
        }

        for (ConsumedMaterialsExportSnapshot.Line line : snapshot.lines()) {
            Row dataRow = sheet.createRow(rowIndex++);
            Cell articleCell = dataRow.createCell(0);
            articleCell.setCellStyle(textCellStyle);
            articleCell.setCellValue(line.article());

            dataRow.createCell(1).setCellValue(line.name());
            dataRow.createCell(2).setCellValue(line.color());
            dataRow.createCell(3).setCellValue(line.unitOfMeasure());

            Cell qtyCell = dataRow.createCell(4);
            qtyCell.setCellValue(toExcelNumeric(line.consumedQuantity()));
        }

        for (int column = 0; column < TABLE_HEADERS.length; column++) {
            sheet.autoSizeColumn(column);
            int width = sheet.getColumnWidth(column);
            sheet.setColumnWidth(column, Math.min(width + 512, 256 * 60));
        }
    }

    static String formatCustomer(String customerName) {
        if (customerName == null || customerName.isBlank()) {
            return "—";
        }
        return customerName.trim();
    }

    /**
     * Maps {@link BigDecimal} to Excel binary64. Rejects values that would lose precision in XLSX
     * (15 significant digits or IEEE-754 round-trip).
     */
    static double toExcelNumeric(BigDecimal quantity) {
        Objects.requireNonNull(quantity, "quantity");
        BigDecimal normalized = quantity.stripTrailingZeros();
        BigDecimal withinExcelDigits = normalized.round(EXCEL_SIGNIFICANT_DIGITS);
        if (withinExcelDigits.compareTo(normalized) != 0) {
            throw new IllegalArgumentException(
                    "Количество "
                            + normalized.toPlainString()
                            + " превышает точность Excel (15 значащих цифр).");
        }
        double value = normalized.doubleValue();
        if (Double.isNaN(value) || Double.isInfinite(value)) {
            throw new IllegalArgumentException(
                    "Количество не может быть представлено в Excel: "
                            + normalized.toPlainString());
        }
        BigDecimal roundTrip = new BigDecimal(Double.toString(value));
        if (roundTrip.compareTo(normalized) != 0) {
            throw new IllegalArgumentException(
                    "Количество "
                            + normalized.toPlainString()
                            + " теряет точность в формате Excel (IEEE-754, ~15 значащих цифр).");
        }
        return value;
    }

    private static int writeHeaderPair(
            Sheet sheet, int rowIndex, String label, String value, CellStyle labelStyle) {
        Row row = sheet.createRow(rowIndex);
        Cell labelCell = row.createCell(0);
        labelCell.setCellValue(label);
        if (labelStyle != null) {
            labelCell.setCellStyle(labelStyle);
        }
        row.createCell(1).setCellValue(value);
        return rowIndex + 1;
    }
}