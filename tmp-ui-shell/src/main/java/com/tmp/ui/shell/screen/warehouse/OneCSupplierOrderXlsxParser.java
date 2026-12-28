package com.tmp.ui.shell.screen.warehouse;

import com.tmp.ui.shell.order.DecimalQuantityParser;
import com.tmp.warehouse.api.UnitOfMeasureKeys;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.FormulaEvaluator;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.ss.util.CellRangeAddress;

/**
 * Parses 1C «Заказ поставщику» XLSX print forms into receipt import lines. Column layout is resolved
 * from header labels and merged-cell metadata — not from fixed column letters.
 */
public final class OneCSupplierOrderXlsxParser {

    private static final String HEADER_ARTICLE = "Артикул";
    private static final String HEADER_QUANTITY = "Количество";
    private static final Pattern TRAILING_COLOR_SUFFIX =
            Pattern.compile("\\(([^()]*)\\)\\s*$");

    private final DataFormatter dataFormatter = new DataFormatter(Locale.ROOT);

    public List<SupplierOrderXlsxImportLine> parse(Path path) {
        Objects.requireNonNull(path, "path");
        try (InputStream in = Files.newInputStream(path)) {
            return parse(in);
        } catch (IOException ex) {
            throw new UncheckedIOException("Не удалось прочитать файл Excel: " + path, ex);
        }
    }

    public List<SupplierOrderXlsxImportLine> parse(InputStream inputStream) {
        Objects.requireNonNull(inputStream, "inputStream");
        try (Workbook workbook = WorkbookFactory.create(inputStream)) {
            if (workbook.getNumberOfSheets() == 0) {
                throw new IllegalArgumentException("Файл Excel не содержит листов.");
            }
            Sheet sheet = workbook.getSheetAt(0);
            FormulaEvaluator evaluator = workbook.getCreationHelper().createFormulaEvaluator();
            ProductTableLayout layout = locateProductTable(sheet, evaluator);
            return parseProductRows(sheet, evaluator, layout);
        } catch (IllegalArgumentException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new IllegalArgumentException("Не удалось прочитать файл Excel: повреждённый или неподдерживаемый XLSX.", ex);
        }
    }

    private ProductTableLayout locateProductTable(Sheet sheet, FormulaEvaluator evaluator) {
        int lastRow = sheet.getLastRowNum();
        for (int rowIndex = 0; rowIndex <= lastRow; rowIndex++) {
            Optional<Integer> articleCol = findArticleHeaderColumn(sheet, evaluator, rowIndex);
            if (articleCol.isEmpty()) {
                continue;
            }
            int articleColumn = articleCol.get();
            int nameColumn = findNameHeaderColumn(sheet, evaluator, rowIndex)
                    .orElseThrow(
                            () ->
                                    new IllegalArgumentException(
                                            "Не найден заголовок «Товары (работы, услуги)» на листе 1."));
            QuantityHeaderAnchor quantityHeader =
                    findQuantityHeader(sheet, evaluator, rowIndex)
                            .orElseThrow(
                                    () ->
                                            new IllegalArgumentException(
                                                    "Не найден заголовок «Количество» на листе 1."));
            int firstDataRow =
                    skipTableHeaderRows(
                            sheet,
                            evaluator,
                            rowIndex + 1,
                            articleColumn,
                            nameColumn,
                            quantityHeader.quantityBlock());
            int probeRow =
                    locateFirstProductProbeRow(
                            sheet,
                            evaluator,
                            firstDataRow,
                            articleColumn,
                            nameColumn,
                            quantityHeader.quantityBlock());
            QuantityUnitColumns quantityUnit =
                    resolveQuantityUnitColumns(sheet, evaluator, probeRow, quantityHeader.quantityBlock());
            return new ProductTableLayout(
                    articleColumn,
                    nameColumn,
                    quantityUnit.quantityColumn(),
                    quantityUnit.unitColumn(),
                    quantityHeader.quantityBlock(),
                    firstDataRow);
        }
        throw new IllegalArgumentException("Не найден заголовок «Артикул» на листе 1.");
    }

    private Optional<Integer> findArticleHeaderColumn(Sheet sheet, FormulaEvaluator evaluator, int rowIndex) {
        Row row = sheet.getRow(rowIndex);
        if (row == null) {
            return Optional.empty();
        }
        short lastCell = row.getLastCellNum();
        if (lastCell < 0) {
            return Optional.empty();
        }
        for (int col = 0; col < lastCell; col++) {
            String text = normalizeHeader(cellText(sheet, evaluator, rowIndex, col));
            if (HEADER_ARTICLE.equals(text)) {
                return Optional.of(col);
            }
        }
        return Optional.empty();
    }

    private Optional<Integer> findNameHeaderColumn(Sheet sheet, FormulaEvaluator evaluator, int rowIndex) {
        Row row = sheet.getRow(rowIndex);
        if (row == null) {
            return Optional.empty();
        }
        short lastCell = row.getLastCellNum();
        if (lastCell < 0) {
            return Optional.empty();
        }
        for (int col = 0; col < lastCell; col++) {
            String text = normalizeHeader(cellText(sheet, evaluator, rowIndex, col));
            if (isGoodsHeader(text)) {
                return Optional.of(col);
            }
        }
        return Optional.empty();
    }

    private Optional<QuantityHeaderAnchor> findQuantityHeader(
            Sheet sheet, FormulaEvaluator evaluator, int headerRow) {
        Row row = sheet.getRow(headerRow);
        if (row == null) {
            return Optional.empty();
        }
        short lastCell = row.getLastCellNum();
        if (lastCell < 0) {
            return Optional.empty();
        }
        for (int col = 0; col < lastCell; col++) {
            String text = normalizeHeader(cellText(sheet, evaluator, headerRow, col));
            if (!isQuantityHeader(text)) {
                continue;
            }
            CellRangeAddress merge = mergedRegionContaining(sheet, headerRow, col);
            if (merge == null) {
                merge = new CellRangeAddress(headerRow, headerRow, col, col);
            }
            return Optional.of(new QuantityHeaderAnchor(headerRow, merge));
        }
        return Optional.empty();
    }

    private int skipTableHeaderRows(
            Sheet sheet,
            FormulaEvaluator evaluator,
            int rowIndex,
            int articleColumn,
            int nameColumn,
            CellRangeAddress quantityBlock) {
        int row = rowIndex;
        int lastRow = sheet.getLastRowNum();
        while (row <= lastRow
                && isProductTableHeaderRow(
                        sheet, evaluator, row, articleColumn, nameColumn, quantityBlock)) {
            row++;
        }
        return row;
    }

    private boolean isProductTableHeaderRow(
            Sheet sheet,
            FormulaEvaluator evaluator,
            int rowIndex,
            int articleColumn,
            int nameColumn,
            CellRangeAddress quantityBlock) {
        String article = normalizeHeader(cellText(sheet, evaluator, rowIndex, articleColumn));
        if (HEADER_ARTICLE.equals(article)) {
            return true;
        }
        String name = normalizeHeader(cellText(sheet, evaluator, rowIndex, nameColumn));
        if (isGoodsHeader(name)) {
            return true;
        }
        for (int col = quantityBlock.getFirstColumn(); col <= quantityBlock.getLastColumn(); col++) {
            String text = normalizeHeader(cellText(sheet, evaluator, rowIndex, col));
            if (isQuantityHeader(text)) {
                return true;
            }
        }
        return false;
    }

    private int locateFirstProductProbeRow(
            Sheet sheet,
            FormulaEvaluator evaluator,
            int startRow,
            int articleColumn,
            int nameColumn,
            CellRangeAddress quantityBlock) {
        int lastRow = sheet.getLastRowNum();
        for (int row = startRow; row <= lastRow; row++) {
            if (isProductTableHeaderRow(sheet, evaluator, row, articleColumn, nameColumn, quantityBlock)) {
                continue;
            }
            String article = cellText(sheet, evaluator, row, articleColumn).trim();
            if (!article.isEmpty()) {
                return row;
            }
        }
        return startRow;
    }

    private QuantityUnitColumns resolveQuantityUnitColumns(
            Sheet sheet, FormulaEvaluator evaluator, int probeRowIndex, CellRangeAddress quantityBlock) {
        int lastRow = sheet.getLastRowNum();
        for (int row = probeRowIndex; row <= Math.min(probeRowIndex + 8, lastRow); row++) {
            Optional<QuantityUnitColumns> resolved = tryResolveQuantityUnitColumns(sheet, evaluator, row, quantityBlock);
            if (resolved.isPresent()) {
                return resolved.get();
            }
        }
        if (quantityBlock.getLastColumn() > quantityBlock.getFirstColumn()) {
            return new QuantityUnitColumns(quantityBlock.getFirstColumn(), quantityBlock.getLastColumn());
        }
        throw new IllegalArgumentException(
                "Не удалось определить колонки количества и единицы измерения по структуре листа.");
    }

    private QuantityUnitColumns columnsForProductRow(
            Sheet sheet, FormulaEvaluator evaluator, int rowIndex, ProductTableLayout layout) {
        try {
            return scanQuantityUnitColumns(sheet, evaluator, rowIndex, layout.quantityBlock());
        } catch (IllegalArgumentException scanFailed) {
            return tryResolveQuantityUnitColumns(sheet, evaluator, rowIndex, layout.quantityBlock())
                    .orElseGet(
                            () ->
                                    new QuantityUnitColumns(
                                            layout.quantityColumn(), layout.unitColumn()));
        }
    }

    private Optional<QuantityUnitColumns> tryResolveQuantityUnitColumns(
            Sheet sheet, FormulaEvaluator evaluator, int dataRowIndex, CellRangeAddress quantityBlock) {
        List<CellRangeAddress> segments = new ArrayList<>();
        for (int i = 0; i < sheet.getNumMergedRegions(); i++) {
            CellRangeAddress region = sheet.getMergedRegion(i);
            if (region.getFirstRow() > dataRowIndex || region.getLastRow() < dataRowIndex) {
                continue;
            }
            if (region.getFirstColumn() < quantityBlock.getFirstColumn()
                    || region.getLastColumn() > quantityBlock.getLastColumn()) {
                continue;
            }
            segments.add(region);
        }
        segments.sort(Comparator.comparingInt(CellRangeAddress::getFirstColumn));
        if (segments.size() >= 2) {
            int leftColumn = segments.get(0).getFirstColumn();
            int rightColumn = segments.get(1).getFirstColumn();
            String leftValue = cellText(sheet, evaluator, dataRowIndex, leftColumn).trim();
            String rightValue = cellText(sheet, evaluator, dataRowIndex, rightColumn).trim();
            if (looksLikeQuantity(rightValue) && isSupportedUnit(leftValue)) {
                return Optional.of(new QuantityUnitColumns(rightColumn, leftColumn));
            }
            if (looksLikeQuantity(leftValue) && isSupportedUnit(rightValue)) {
                return Optional.of(new QuantityUnitColumns(leftColumn, rightColumn));
            }
            return Optional.empty();
        }
        if (segments.size() == 1) {
            CellRangeAddress quantitySegment = segments.get(0);
            if (quantitySegment.getLastColumn() > quantitySegment.getFirstColumn()) {
                int unitStart = quantitySegment.getLastColumn() + 1;
                if (unitStart <= quantityBlock.getLastColumn()) {
                    return Optional.of(
                            new QuantityUnitColumns(quantitySegment.getFirstColumn(), unitStart));
                }
            }
        }
        try {
            return Optional.of(scanQuantityUnitColumns(sheet, evaluator, dataRowIndex, quantityBlock));
        } catch (IllegalArgumentException ex) {
            return Optional.empty();
        }
    }

    private QuantityUnitColumns scanQuantityUnitColumns(
            Sheet sheet, FormulaEvaluator evaluator, int dataRowIndex, CellRangeAddress quantityBlock) {
        Integer quantityCol = null;
        Integer unitCol = null;
        for (int col = quantityBlock.getFirstColumn(); col <= quantityBlock.getLastColumn(); col++) {
            String text = cellText(sheet, evaluator, dataRowIndex, col).trim();
            if (text.isEmpty()) {
                continue;
            }
            if (quantityCol == null && looksLikeQuantity(text)) {
                quantityCol = col;
                continue;
            }
            if (quantityCol != null && unitCol == null && isSupportedUnit(text)) {
                unitCol = col;
                break;
            }
        }
        if (quantityCol == null || unitCol == null) {
            throw new IllegalArgumentException(
                    "Не удалось определить колонки количества и единицы измерения в строке данных.");
        }
        return new QuantityUnitColumns(quantityCol, unitCol);
    }

    private static boolean isSupportedUnit(String text) {
        try {
            UnitOfMeasureKeys.requireCode(text);
            return true;
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    private static boolean looksLikeQuantity(String text) {
        try {
            DecimalQuantityParser.parsePositive(normalizeQuantityText(text), "количество");
            return true;
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    private List<SupplierOrderXlsxImportLine> parseProductRows(
            Sheet sheet, FormulaEvaluator evaluator, ProductTableLayout layout) {
        List<SupplierOrderXlsxImportLine> lines = new ArrayList<>();
        int lastRow = sheet.getLastRowNum();
        for (int rowIndex = layout.firstDataRowIndex; rowIndex <= lastRow; rowIndex++) {
            if (isFooterRow(sheet, evaluator, layout, rowIndex)) {
                break;
            }
            String article = cellText(sheet, evaluator, rowIndex, layout.articleColumn).trim();
            String rawName = cellText(sheet, evaluator, rowIndex, layout.nameColumn).trim();
            if (article.isEmpty() && rawName.isEmpty()) {
                continue;
            }
            if (isProductTableHeaderRow(
                    sheet,
                    evaluator,
                    rowIndex,
                    layout.articleColumn,
                    layout.nameColumn,
                    layout.quantityBlock)) {
                continue;
            }
            int excelRow = rowIndex + 1;
            if (article.isEmpty()) {
                throw rowError(excelRow, "не указан артикул.");
            }
            if (rawName.isEmpty()) {
                throw rowError(excelRow, "не указано наименование материала.");
            }
            if (isIgnorableNonProductRow(rawName)) {
                continue;
            }
            boolean articleNullMarker = isTableTerminatorMarker(article);
            boolean nameNullMarker = isTableTerminatorMarker(rawName);
            if (articleNullMarker && nameNullMarker) {
                continue;
            }
            if (articleNullMarker || nameNullMarker) {
                throw rowError(excelRow, "некорректное значение ячейки (#NULL!).");
            }
            QuantityUnitColumns rowColumns = columnsForProductRow(sheet, evaluator, rowIndex, layout);
            String quantityRaw =
                    cellText(sheet, evaluator, rowIndex, rowColumns.quantityColumn()).trim();
            String unitRaw = cellText(sheet, evaluator, rowIndex, rowColumns.unitColumn()).trim();
            if (quantityRaw.isEmpty()) {
                throw rowError(excelRow, "не указано количество.");
            }
            if (unitRaw.isEmpty()) {
                throw rowError(excelRow, "не указана единица измерения.");
            }
            String fieldLabel = "количество (строка " + excelRow + ")";
            BigDecimal quantity;
            try {
                quantity =
                        DecimalQuantityParser.parsePositive(
                                normalizeQuantityText(quantityRaw), fieldLabel);
            } catch (IllegalArgumentException ex) {
                throw rowError(excelRow, ex.getMessage());
            }
            String unitOfMeasure;
            try {
                unitOfMeasure = UnitOfMeasureKeys.requireCode(unitRaw);
            } catch (IllegalArgumentException ex) {
                throw rowError(
                        excelRow,
                        "неподдерживаемая единица измерения «" + unitRaw + "».");
            }
            NameAndColor nameAndColor = splitNameAndColor(rawName);
            lines.add(
                    new SupplierOrderXlsxImportLine(
                            article,
                            nameAndColor.name(),
                            nameAndColor.color(),
                            "",
                            quantity,
                            unitOfMeasure));
        }
        if (lines.isEmpty()) {
            throw new IllegalArgumentException("В файле не найдено строк товаров.");
        }
        return List.copyOf(lines);
    }

    private boolean isFooterRow(
            Sheet sheet, FormulaEvaluator evaluator, ProductTableLayout layout, int rowIndex) {
        String name = cellText(sheet, evaluator, rowIndex, layout.nameColumn).trim();
        String article = cellText(sheet, evaluator, rowIndex, layout.articleColumn).trim();
        String joined = (article + " " + name).toLowerCase(Locale.ROOT);
        if (joined.contains("итого")
                || joined.contains("всего")
                || name.toLowerCase(Locale.ROOT).startsWith("итог")) {
            return true;
        }
        if (name.contains("Руководитель") || name.contains("подпис")) {
            return true;
        }
        return false;
    }

    private static boolean isIgnorableNonProductRow(String rawName) {
        String lower = rawName.toLowerCase(Locale.ROOT);
        return lower.contains("всего наименований") || lower.contains("наименований на сумму");
    }

    private static boolean isTableTerminatorMarker(String value) {
        if (value == null || value.isBlank()) {
            return false;
        }
        String trimmed = value.trim();
        if (trimmed.startsWith("#")) {
            return true;
        }
        return trimmed.toUpperCase(Locale.ROOT).contains("NULL");
    }

    static NameAndColor splitNameAndColor(String rawName) {
        Matcher matcher = TRAILING_COLOR_SUFFIX.matcher(rawName);
        if (!matcher.find()) {
            return new NameAndColor(rawName.trim(), "");
        }
        String color = matcher.group(1).trim();
        String name = rawName.substring(0, matcher.start()).trim();
        return new NameAndColor(name, color);
    }

    private static IllegalArgumentException rowError(int excelRow, String detail) {
        return new IllegalArgumentException("Строка " + excelRow + ": " + detail);
    }

    private String cellText(Sheet sheet, FormulaEvaluator evaluator, int rowIndex, int columnIndex) {
        CellRangeAddress merged = mergedRegionContaining(sheet, rowIndex, columnIndex);
        int readRow = rowIndex;
        int readCol = columnIndex;
        if (merged != null) {
            readRow = merged.getFirstRow();
            readCol = merged.getFirstColumn();
        }
        Row row = sheet.getRow(readRow);
        if (row == null) {
            return "";
        }
        Cell cell = row.getCell(readCol);
        if (cell == null) {
            return "";
        }
        return dataFormatter.formatCellValue(cell, evaluator);
    }

    private static CellRangeAddress mergedRegionContaining(Sheet sheet, int row, int col) {
        for (int i = 0; i < sheet.getNumMergedRegions(); i++) {
            CellRangeAddress region = sheet.getMergedRegion(i);
            if (region.isInRange(row, col)) {
                return region;
            }
        }
        return null;
    }

    private static String normalizeHeader(String text) {
        return text.trim().replaceAll("\\s+", " ");
    }

    private static String normalizeQuantityText(String raw) {
        StringBuilder normalized = new StringBuilder(raw.length());
        for (int index = 0; index < raw.length(); index++) {
            char character = raw.charAt(index);
            if (Character.isDigit(character) || character == ',' || character == '.' || character == '-') {
                normalized.append(character);
            }
        }
        String compact = normalized.toString();
        int lastComma = compact.lastIndexOf(',');
        int lastDot = compact.lastIndexOf('.');
        if (lastComma >= 0 && lastDot >= 0) {
            if (lastComma > lastDot) {
                compact = compact.replace(".", "").replace(',', '.');
            } else {
                compact = compact.replace(",", "");
            }
        } else if (lastComma >= 0) {
            compact = compact.replace(',', '.');
        }
        return compact;
    }

    private static boolean isGoodsHeader(String normalized) {
        String lower = normalized.toLowerCase(Locale.ROOT);
        return lower.contains("товары") && lower.contains("услуги");
    }

    private static boolean isQuantityHeader(String normalized) {
        return normalized.equals(HEADER_QUANTITY) || normalized.startsWith(HEADER_QUANTITY + " ");
    }

    private record ProductTableLayout(
            int articleColumn,
            int nameColumn,
            int quantityColumn,
            int unitColumn,
            CellRangeAddress quantityBlock,
            int firstDataRowIndex) {}

    private record QuantityHeaderAnchor(int headerRow, CellRangeAddress quantityBlock) {}

    private record QuantityUnitColumns(int quantityColumn, int unitColumn) {}

    record NameAndColor(String name, String color) {}
}