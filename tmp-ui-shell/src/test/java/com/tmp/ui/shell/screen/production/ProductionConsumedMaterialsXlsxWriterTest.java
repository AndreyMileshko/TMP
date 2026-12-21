package com.tmp.ui.shell.screen.production;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ProductionConsumedMaterialsXlsxWriterTest {

    private static final ZoneId ZONE = ZoneId.of("Europe/Moscow");
    private static final Clock FIXED_CLOCK =
            Clock.fixed(Instant.parse("2026-12-21T15:04:00Z"), ZONE);

    @Test
    void suggestedFileNameUsesOrderNumberTemplate() {
        assertEquals(
                "Списанные материалы - 26127337.xlsx",
                ProductionConsumedMaterialsXlsxWriter.suggestedFileName("26127337"));
    }

    @Test
    void suggestedFileNameSanitizesInvalidCharacters() {
        assertEquals(
                "Списанные материалы - ORD_2.xlsx",
                ProductionConsumedMaterialsXlsxWriter.suggestedFileName("ORD:2"));
    }

    @Test
    void formatCustomerBlankToDash() {
        assertEquals("—", ProductionConsumedMaterialsXlsxWriter.formatCustomer(null));
        assertEquals("—", ProductionConsumedMaterialsXlsxWriter.formatCustomer("   "));
        assertEquals(
                "ООО Ромашка",
                ProductionConsumedMaterialsXlsxWriter.formatCustomer("ООО Ромашка"));
    }

    @Test
    void toExcelNumericAcceptsFractionalQuantities() {
        assertEquals(
                2.5d, ProductionConsumedMaterialsXlsxWriter.toExcelNumeric(new BigDecimal("2.5")));
        assertEquals(
                0.000001d,
                ProductionConsumedMaterialsXlsxWriter.toExcelNumeric(new BigDecimal("0.000001")));
    }

    @Test
    void toExcelNumericRejectsPrecisionLossOnDoubleRoundTrip() {
        BigDecimal tooPrecise = new BigDecimal("12345678901234561");
        IllegalArgumentException ex =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> ProductionConsumedMaterialsXlsxWriter.toExcelNumeric(tooPrecise));
        assertTrue(
                ex.getMessage().contains("теряет точность")
                        || ex.getMessage().contains("15 значащих"));
    }

    @Test
    void toExcelNumericRejectsMoreThanFifteenSignificantDigitsEvenWhenDoubleRoundTrips() {
        BigDecimal sixteenDigits = new BigDecimal("1.234567890123456");
        IllegalArgumentException ex =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> ProductionConsumedMaterialsXlsxWriter.toExcelNumeric(sixteenDigits));
        assertTrue(ex.getMessage().contains("15 значащих"));
    }

    @Test
    void toExcelNumericAcceptsExactlyFifteenSignificantDigits() {
        assertEquals(
                new BigDecimal("1.23456789012345"),
                BigDecimal.valueOf(
                        ProductionConsumedMaterialsXlsxWriter.toExcelNumeric(
                                new BigDecimal("1.23456789012345"))));
    }

    @Test
    void writesHeaderTableAndRereadPreservesData(@TempDir Path tempDir) throws Exception {
        ConsumedMaterialsExportSnapshot snapshot =
                new ConsumedMaterialsExportSnapshot(
                        "26127337",
                        "ООО Ромашка",
                        List.of(
                                new ConsumedMaterialsExportSnapshot.Line(
                                        "00123", "Профиль", "Белый", "м", new BigDecimal("2.5")),
                                new ConsumedMaterialsExportSnapshot.Line(
                                        "X-9",
                                        "Лист",
                                        "—",
                                        "шт",
                                        new BigDecimal("0.000001"))));
        Path file = tempDir.resolve("out.xlsx");
        ProductionConsumedMaterialsXlsxWriter.write(snapshot, file, FIXED_CLOCK, ZONE);

        try (Workbook workbook = WorkbookFactory.create(file.toFile())) {
            Sheet sheet = workbook.getSheetAt(0);
            assertEquals("Списанные материалы", sheet.getSheetName());
            assertEquals("26127337", sheet.getRow(0).getCell(1).getStringCellValue());
            assertEquals("ООО Ромашка", sheet.getRow(1).getCell(1).getStringCellValue());
            assertEquals("21.12.2026 18:04", sheet.getRow(2).getCell(1).getStringCellValue());

            assertEquals("Артикул", sheet.getRow(4).getCell(0).getStringCellValue());
            assertEquals("Списано", sheet.getRow(4).getCell(4).getStringCellValue());

            Row firstData = sheet.getRow(5);
            Cell articleCell = firstData.getCell(0);
            assertEquals(CellType.STRING, articleCell.getCellType());
            assertEquals("00123", articleCell.getStringCellValue());

            Cell qtyCell = firstData.getCell(4);
            assertEquals(CellType.NUMERIC, qtyCell.getCellType());
            assertEquals(2.5d, qtyCell.getNumericCellValue(), 0.0);

            Row secondData = sheet.getRow(6);
            assertEquals("X-9", secondData.getCell(0).getStringCellValue());
            assertEquals(0.000001d, secondData.getCell(4).getNumericCellValue(), 0.0);
        }
    }

    @Test
    void emptyAggregateWritesHeaderAndTableHeadersOnly(@TempDir Path tempDir) throws Exception {
        ConsumedMaterialsExportSnapshot snapshot =
                new ConsumedMaterialsExportSnapshot("EMPTY-1", "", List.of());
        Path file = tempDir.resolve("empty.xlsx");
        ProductionConsumedMaterialsXlsxWriter.write(snapshot, file, FIXED_CLOCK, ZONE);

        try (Workbook workbook = WorkbookFactory.create(file.toFile())) {
            Sheet sheet = workbook.getSheetAt(0);
            assertEquals("—", sheet.getRow(1).getCell(1).getStringCellValue());
            assertEquals("Артикул", sheet.getRow(4).getCell(0).getStringCellValue());
            assertTrue(sheet.getRow(5) == null || sheet.getRow(5).getPhysicalNumberOfCells() == 0);
        }
    }

    @Test
    void writeCreatesParentDirectories(@TempDir Path tempDir) throws Exception {
        Path nested = tempDir.resolve("a/b/c.xlsx");
        ConsumedMaterialsExportSnapshot snapshot =
                new ConsumedMaterialsExportSnapshot("1", "", List.of());
        ProductionConsumedMaterialsXlsxWriter.write(snapshot, nested, FIXED_CLOCK, ZONE);
        assertTrue(Files.isRegularFile(nested));
    }
}