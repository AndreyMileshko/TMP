package com.tmp.ui.shell.screen.warehouse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

class OneCSupplierOrderXlsxParserTest {

    private final OneCSupplierOrderXlsxParser parser = new OneCSupplierOrderXlsxParser();

    @Test
    void parsesSupplierOrderFixture() throws IOException {
        Path fixture =
                Path.of("src/test/resources/warehouse/onec-supplier-order-fixture.xlsx");
        List<SupplierOrderXlsxImportLine> lines = parser.parse(fixture);

        assertEquals(5, lines.size());

        SupplierOrderXlsxImportLine first = lines.get(0);
        assertEquals("101.208", first.article());
        assertEquals("Рама 67/70 SL", first.name());
        assertEquals("Белый", first.color());
        assertEquals("", first.size());
        assertEquals(0, new BigDecimal("3510").compareTo(first.quantity()));
        assertEquals("м.", first.unitOfMeasure());

        SupplierOrderXlsxImportLine second = lines.get(1);
        assertEquals("3008.00", second.article());
        assertEquals("Уплотнитель", second.name());
        assertEquals("RAL9005", second.color());
        assertEquals("м.", second.unitOfMeasure());
        assertEquals(0, new BigDecimal("12.5").compareTo(second.quantity()));

        SupplierOrderXlsxImportLine noColor = lines.get(2);
        assertEquals("Деталь без окраски", noColor.name());
        assertEquals("", noColor.color());

        SupplierOrderXlsxImportLine bezCveta = lines.get(3);
        assertEquals("Профиль", bezCveta.name());
        assertEquals("Без цвета", bezCveta.color());

        SupplierOrderXlsxImportLine duplicate = lines.get(4);
        assertEquals("ART-1", duplicate.article());
        assertEquals(0, new BigDecimal("3").compareTo(duplicate.quantity()));
    }

    @Test
    void detectsColumnsWhenPositionsShifted() throws Exception {
        byte[] bytes = buildWorkbookBytes(
                sheet -> {
                    sheet.createRow(0).createCell(0).setCellValue("Заказ поставщику");
                    int articleCol = 2;
                    int nameCol = 8;
                    int qtyCol = 15;
                    int unitCol = 16;
                    writeTableHeader(sheet, 4, articleCol, nameCol, qtyCol, unitCol);
                    Row row = sheet.createRow(6);
                    row.createCell(articleCol).setCellValue("A-1");
                    row.createCell(nameCol).setCellValue("Материал (Серый)");
                    row.createCell(qtyCol).setCellValue("2,5");
                    row.createCell(unitCol).setCellValue("м");
                });
        List<SupplierOrderXlsxImportLine> lines = parser.parse(new ByteArrayInputStream(bytes));
        assertEquals(1, lines.size());
        assertEquals("A-1", lines.get(0).article());
        assertEquals("Материал", lines.get(0).name());
        assertEquals("Серый", lines.get(0).color());
        assertEquals(0, new BigDecimal("2.5").compareTo(lines.get(0).quantity()));
    }

    @Test
    void preservesParenthesesInsideName() {
        OneCSupplierOrderXlsxParser.NameAndColor parsed =
                OneCSupplierOrderXlsxParser.splitNameAndColor("Профиль (тип A) (Красный)");
        assertEquals("Профиль (тип A)", parsed.name());
        assertEquals("Красный", parsed.color());
    }

    @Test
    void rejectsMissingArticleHeader() throws Exception {
        byte[] bytes =
                buildWorkbookBytes(
                        sheet -> sheet.createRow(0).createCell(0).setCellValue("Нет таблицы"));
        IllegalArgumentException ex =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> parser.parse(new ByteArrayInputStream(bytes)));
        assertTrue(ex.getMessage().contains("Артикул"));
    }

    @Test
    void rejectsMissingProductRows() throws Exception {
        byte[] bytes =
                buildWorkbookBytes(
                        sheet -> {
                            writeTableHeader(sheet, 0, 1, 2, 3, 4);
                            sheet.createRow(2).createCell(2).setCellValue("Итого");
                        });
        IllegalArgumentException ex =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> parser.parse(new ByteArrayInputStream(bytes)));
        assertTrue(ex.getMessage().contains("не найдено строк товаров"));
    }

    @Test
    void rejectsInvalidQuantityWithRowNumber() throws Exception {
        byte[] bytes =
                buildWorkbookBytes(
                        sheet -> {
                            writeTableHeader(sheet, 0, 1, 2, 3, 4);
                            Row row = sheet.createRow(2);
                            row.createCell(1).setCellValue("ART");
                            row.createCell(2).setCellValue("Имя");
                            row.createCell(3).setCellValue("0");
                            row.createCell(4).setCellValue("шт");
                        });
        IllegalArgumentException ex =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> parser.parse(new ByteArrayInputStream(bytes)));
        assertTrue(ex.getMessage().contains("Строка 3"));
    }

    @Test
    void rejectsUnsupportedUnit() throws Exception {
        byte[] bytes =
                buildWorkbookBytes(
                        sheet -> {
                            writeTableHeader(sheet, 0, 1, 2, 3, 4);
                            Row row = sheet.createRow(2);
                            row.createCell(1).setCellValue("ART");
                            row.createCell(2).setCellValue("Имя");
                            row.createCell(3).setCellValue("1");
                            row.createCell(4).setCellValue("тонна");
                        });
        IllegalArgumentException ex =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> parser.parse(new ByteArrayInputStream(bytes)));
        assertTrue(ex.getMessage().contains("единиц"));
    }

    @Test
    void rejectsDamagedBytes() {
        IllegalArgumentException ex =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> parser.parse(new ByteArrayInputStream(new byte[] {1, 2, 3})));
        assertTrue(ex.getMessage().contains("Не удалось прочитать файл Excel"));
    }

    @Test
    void ignoresFooterTotalRows() throws Exception {
        byte[] bytes =
                buildWorkbookBytes(
                        sheet -> {
                            writeTableHeader(sheet, 0, 1, 2, 3, 4);
                            Row row = sheet.createRow(2);
                            row.createCell(1).setCellValue("ART");
                            row.createCell(2).setCellValue("Имя");
                            row.createCell(3).setCellValue("1");
                            row.createCell(4).setCellValue("шт");
                            sheet.createRow(3).createCell(2).setCellValue("Итого");
                            Row bogus = sheet.createRow(4);
                            bogus.createCell(1).setCellValue("BAD");
                            bogus.createCell(2).setCellValue("После итого");
                            bogus.createCell(3).setCellValue("1");
                            bogus.createCell(4).setCellValue("шт");
                        });
        List<SupplierOrderXlsxImportLine> lines = parser.parse(new ByteArrayInputStream(bytes));
        assertEquals(1, lines.size());
    }

    @Test
    void parsesGroupedThousandsQuantityFromExcelDisplay() throws Exception {
        byte[] bytes =
                buildWorkbookBytes(
                        sheet -> {
                            writeSplitQuantityUnitHeader(sheet, 0, 1, 2, 10, 14);
                            Row row = sheet.createRow(2);
                            row.createCell(1).setCellValue("A-1");
                            row.createCell(2).setCellValue("Материал (Серый)");
                            row.createCell(10).setCellValue("3,510.0");
                            row.createCell(14).setCellValue("м");
                        });
        List<SupplierOrderXlsxImportLine> lines = parser.parse(new ByteArrayInputStream(bytes));
        assertEquals(1, lines.size());
        assertEquals(0, new BigDecimal("3510.0").compareTo(lines.get(0).quantity()));
        assertEquals("м.", lines.get(0).unitOfMeasure());
    }

    @Test
    void skipsFullyNullMarkerRowWithoutStoppingLaterProducts() throws Exception {
        byte[] bytes =
                buildWorkbookBytes(
                        sheet -> {
                            writeTableHeader(sheet, 0, 1, 2, 3, 4);
                            Row first = sheet.createRow(2);
                            first.createCell(1).setCellValue("ART-1");
                            first.createCell(2).setCellValue("Первый (Белый)");
                            first.createCell(3).setCellValue("1");
                            first.createCell(4).setCellValue("шт");
                            Row broken = sheet.createRow(3);
                            broken.createCell(1).setCellValue("#NULL!");
                            broken.createCell(2).setCellValue("#NULL!");
                            Row second = sheet.createRow(4);
                            second.createCell(1).setCellValue("ART-2");
                            second.createCell(2).setCellValue("Второй (RAL9005)");
                            second.createCell(3).setCellValue("2");
                            second.createCell(4).setCellValue("шт");
                        });
        List<SupplierOrderXlsxImportLine> lines = parser.parse(new ByteArrayInputStream(bytes));
        assertEquals(2, lines.size());
        assertEquals("ART-1", lines.get(0).article());
        assertEquals("ART-2", lines.get(1).article());
        assertEquals("RAL9005", lines.get(1).color());
    }

    @Test
    void rejectsPartialNullMarkerRow() throws Exception {
        byte[] bytes =
                buildWorkbookBytes(
                        sheet -> {
                            writeTableHeader(sheet, 0, 1, 2, 3, 4);
                            Row row = sheet.createRow(2);
                            row.createCell(1).setCellValue("ART-1");
                            row.createCell(2).setCellValue("#NULL!");
                            row.createCell(3).setCellValue("1");
                            row.createCell(4).setCellValue("шт");
                        });
        IllegalArgumentException ex =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> parser.parse(new ByteArrayInputStream(bytes)));
        assertTrue(ex.getMessage().contains("#NULL!"));
        assertTrue(ex.getMessage().contains("Строка 3"));
    }

    @Test
    void keepsArticleAndNameFromSameRowWithSplitQuantityMerges() throws Exception {
        byte[] bytes =
                buildWorkbookBytes(
                        sheet -> {
                            writeSplitQuantityUnitHeader(sheet, 0, 5, 13, 20, 24);
                            writeProductRow(sheet, 2, 5, 13, 20, 24, "102.241", "Импост 85/70 SL (Белый)", "1170", "м");
                            writeProductRow(sheet, 3, 5, 13, 20, 24, "103.232", "Створка 80/70 SL (Белый)", "2574", "м");
                        });
        List<SupplierOrderXlsxImportLine> lines = parser.parse(new ByteArrayInputStream(bytes));
        assertEquals(2, lines.size());
        assertEquals("102.241", lines.get(0).article());
        assertEquals("Импост 85/70 SL", lines.get(0).name());
        assertEquals("Белый", lines.get(0).color());
        assertEquals("103.232", lines.get(1).article());
        assertEquals("Створка 80/70 SL", lines.get(1).name());
    }

    @Test
    void readsFixtureFromClasspath() throws IOException {
        try (InputStream in =
                Files.newInputStream(
                        Path.of("src/test/resources/warehouse/onec-supplier-order-fixture.xlsx"))) {
            assertEquals(5, parser.parse(in).size());
        }
    }

    @FunctionalInterface
    private interface SheetConsumer {
        void accept(Sheet sheet) throws Exception;
    }

    private static void writeSplitQuantityUnitHeader(
            Sheet sheet, int headerRowIndex, int articleCol, int nameCol, int qtyCol, int unitCol) {
        Row header = sheet.createRow(headerRowIndex);
        header.createCell(articleCol).setCellValue("Артикул");
        header.createCell(nameCol).setCellValue("Товары (работы, услуги)");
        header.createCell(qtyCol).setCellValue("Количество");
        sheet.addMergedRegion(
                new CellRangeAddress(headerRowIndex, headerRowIndex, qtyCol, unitCol + 2));
        sheet.createRow(headerRowIndex + 1);
    }

    private static void writeProductRow(
            Sheet sheet,
            int rowIndex,
            int articleCol,
            int nameCol,
            int qtyCol,
            int unitCol,
            String article,
            String name,
            String quantity,
            String unit) {
        Row row = sheet.createRow(rowIndex);
        row.createCell(articleCol).setCellValue(article);
        row.createCell(nameCol).setCellValue(name);
        row.createCell(qtyCol).setCellValue(quantity);
        row.createCell(unitCol).setCellValue(unit);
        sheet.addMergedRegion(new CellRangeAddress(rowIndex, rowIndex, qtyCol, qtyCol + 3));
        sheet.addMergedRegion(new CellRangeAddress(rowIndex, rowIndex, unitCol, unitCol + 2));
    }

    private static void writeTableHeader(
            Sheet sheet, int headerRowIndex, int articleCol, int nameCol, int qtyCol, int unitCol) {
        Row header = sheet.createRow(headerRowIndex);
        header.createCell(articleCol).setCellValue("Артикул");
        header.createCell(nameCol).setCellValue("Товары (работы, услуги)");
        header.createCell(qtyCol).setCellValue("Количество");
        sheet.addMergedRegion(new CellRangeAddress(headerRowIndex, headerRowIndex, qtyCol, unitCol));
        sheet.createRow(headerRowIndex + 1);
    }

    private static byte[] buildWorkbookBytes(SheetConsumer consumer) throws Exception {
        try (Workbook workbook = new XSSFWorkbook();
                ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Лист1");
            consumer.accept(sheet);
            workbook.write(out);
            return out.toByteArray();
        }
    }
}