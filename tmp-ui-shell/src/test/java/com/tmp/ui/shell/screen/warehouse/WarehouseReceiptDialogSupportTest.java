package com.tmp.ui.shell.screen.warehouse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tmp.ui.shell.JavaFxTestSupport;
import com.tmp.ui.shell.screen.warehouse.WarehouseReceiptDialogSupport.ReceiptDialogRow;
import com.tmp.ui.shell.screen.warehouse.WarehouseReceiptDialogSupport.ReceiptDialogSession;
import com.tmp.ui.shell.screen.warehouse.WarehouseReceiptDialogSupport.ReceiptLineSubmission;
import java.io.File;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import javafx.event.ActionEvent;
import javafx.geometry.Rectangle2D;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.Region;
import javafx.stage.Screen;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class WarehouseReceiptDialogSupportTest {

    private static final UUID MAIN_ID = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
    private static final UUID SECOND_ID = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb");
    private static final UUID CELL_A01 = UUID.fromString("cccccccc-cccc-cccc-cccc-cccccccccccc");
    private static final UUID CELL_B01 = UUID.fromString("dddddddd-dddd-dddd-dddd-dddddddddddd");
    private static final UUID CELL_A02 = UUID.fromString("eeeeeeee-eeee-eeee-eeee-eeeeeeeeeeee");

    @BeforeAll
    static void initJavaFx() {
        JavaFxTestSupport.ensureToolkit();
    }

    @Test
    void columnsIncludeSeparateNameField() throws Exception {
        JavaFxTestSupport.runOnFxThread(
                () -> {
                    ReceiptDialogSession session = createSession();
                    assertEquals(
                            WarehouseReceiptDialogSupport.COLUMN_HEADERS,
                            session.table().getColumns().stream()
                                    .map(TableColumn::getText)
                                    .toList());
                });
    }

    @Test
    void dialogSizeFitsCellColumnAndMultipleRows() throws Exception {
        JavaFxTestSupport.runOnFxThread(
                () -> {
                    ReceiptDialogSession session = createSession();
                    Region pane = session.dialog().getDialogPane();
                    Rectangle2D bounds = Screen.getPrimary().getVisualBounds();
                    double expectedWidth =
                            Math.min(
                                    WarehouseReceiptDialogSupport.DIALOG_PREF_WIDTH,
                                    Math.max(
                                            WarehouseReceiptDialogSupport.DIALOG_MIN_WIDTH,
                                            bounds.getWidth() - 80));
                    double expectedHeight =
                            Math.min(
                                    WarehouseReceiptDialogSupport.DIALOG_PREF_HEIGHT,
                                    Math.max(
                                            WarehouseReceiptDialogSupport.DIALOG_MIN_HEIGHT,
                                            bounds.getHeight() - 80));
                    assertEquals(expectedWidth, pane.getPrefWidth(), 0.1);
                    assertEquals(expectedHeight, pane.getPrefHeight(), 0.1);
                    assertTrue(
                            pane.getPrefWidth()
                                    >= Math.min(
                                            WarehouseReceiptDialogSupport.DIALOG_PREF_WIDTH,
                                            expectedWidth)
                                                    - 0.1);
                    assertTrue(pane.getPrefWidth() >= 980.0);
                    assertTrue(pane.getPrefHeight() >= 420.0);
                    assertTrue(
                            WarehouseReceiptDialogSupport.DIALOG_PREF_WIDTH >= 1200.0);
                    assertTrue(
                            WarehouseReceiptDialogSupport.DIALOG_PREF_HEIGHT >= 650.0);

                    TableView<ReceiptDialogRow> table = session.table();
                    assertEquals(
                            WarehouseReceiptDialogSupport.TABLE_PREF_HEIGHT,
                            table.getPrefHeight(),
                            0.1);
                    TableColumn<ReceiptDialogRow, ?> cellCol =
                            table.getColumns().get(WarehouseReceiptDialogSupport.CELL_COLUMN);
                    assertEquals("Ячейка", cellCol.getText());
                    assertTrue(
                            cellCol.getMinWidth() >= 150.0,
                            "Ячейка min width must fit ComboBox");
                    assertTrue(
                            table.getColumns().stream()
                                            .mapToDouble(TableColumn::getMinWidth)
                                            .sum()
                                    < Math.max(pane.getPrefWidth(), expectedWidth),
                            "column mins must fit preferred dialog width without clipping");

                    for (int i = 0; i < 11; i++) {
                        session.rows().add(new ReceiptDialogRow());
                    }
                    assertEquals(12, session.rows().size());
                    forceLayout(session);
                    assertNotNull(
                            requireCell(
                                    table, 0, WarehouseReceiptDialogSupport.CELL_COLUMN));
                    assertNotNull(
                            requireCell(
                                    table, 0, WarehouseReceiptDialogSupport.WAREHOUSE_COLUMN));
                });
    }

    @Test
    void rowRemainsEditableAfterWarehouseSelection() throws Exception {
        AtomicReference<ReceiptDialogSession> sessionRef = new AtomicReference<>();
        JavaFxTestSupport.runOnFxThread(
                () -> {
                    ReceiptDialogSession session = createSession();
                    forceLayout(session);
                    ReceiptDialogRow row = session.rows().get(0);
                    row.materialTextProperty().set("101.208");
                    row.nameTextProperty().set("Плёнка ПВХ");
                    row.colorTextProperty().set("Белый");
                    row.sizeTextProperty().set("6500");
                    row.quantityTextProperty().set("10");
                    row.setUnitOfMeasure("шт.");

                    WarehouseChoice main = mainWarehouse();
                    selectWarehouseInUi(session.table(), 0, main);
                    forceLayout(session);

                    assertEquals(main, row.warehouse());
                    assertNull(row.cell());

                    TextField material =
                            requireTextField(
                                    session.table(),
                                    0,
                                    WarehouseReceiptDialogSupport.MATERIAL_COLUMN);
                    TextField name =
                            requireTextField(
                                    session.table(), 0, WarehouseReceiptDialogSupport.NAME_COLUMN);
                    TextField color =
                            requireTextField(
                                    session.table(), 0, WarehouseReceiptDialogSupport.COLOR_COLUMN);
                    TextField size =
                            requireTextField(
                                    session.table(), 0, WarehouseReceiptDialogSupport.SIZE_COLUMN);
                    TextField qty =
                            requireTextField(
                                    session.table(),
                                    0,
                                    WarehouseReceiptDialogSupport.QUANTITY_COLUMN);
                    assertFalse(material.isDisabled());
                    assertFalse(name.isDisabled());
                    assertFalse(color.isDisabled());
                    assertFalse(size.isDisabled());
                    assertFalse(qty.isDisabled());
                    assertTrue(material.isEditable());
                    assertTrue(name.isEditable());
                    assertTrue(color.isEditable());
                    assertTrue(size.isEditable());
                    assertTrue(qty.isEditable());

                    material.setText("101.209");
                    name.setText("Плёнка матовая");
                    color.setText("Чёрный");
                    size.setText("3000");
                    qty.setText("5");
                    assertEquals("101.209", row.materialTextProperty().get());
                    assertEquals("Плёнка матовая", row.nameTextProperty().get());
                    assertEquals("Чёрный", row.colorTextProperty().get());
                    assertEquals("3000", row.sizeTextProperty().get());
                    assertEquals("5", row.quantityTextProperty().get());

                    ComboBox<WarehouseChoice> warehouseCombo =
                            requireWarehouseCombo(session.table(), 0);
                    assertFalse(warehouseCombo.isDisabled());
                    ComboBox<StorageCellChoice> cellCombo = requireCellCombo(session.table(), 0);
                    assertFalse(cellCombo.isDisabled());

                    sessionRef.set(session);
                });
        assertNotNull(sessionRef.get());
    }

    @Test
    void cellListLoadsWhenWarehouseSelected() throws Exception {
        AtomicInteger loaderCalls = new AtomicInteger();
        JavaFxTestSupport.runOnFxThread(
                () -> {
                    ReceiptDialogSession session =
                            WarehouseReceiptDialogSupport.createReceiptDialog(
                                    List.of(mainWarehouse(), secondWarehouse()),
                                    List.of("шт.", "м."),
                                    id -> {
                                        loaderCalls.incrementAndGet();
                                        return cellsFor(id);
                                    });
                    forceLayout(session);
                    selectWarehouseInUi(session.table(), 0, mainWarehouse());
                    forceLayout(session);

                    ComboBox<StorageCellChoice> cellCombo = requireCellCombo(session.table(), 0);
                    assertFalse(cellCombo.isDisabled());
                    assertEquals(2, cellCombo.getItems().size());
                    assertTrue(
                            cellCombo.getItems().stream()
                                    .anyMatch(c -> "A-01".equals(c.label())));
                    assertTrue(loaderCalls.get() > 0);
                });
    }

    @Test
    void changingWarehouseResetsInvalidCell() throws Exception {
        JavaFxTestSupport.runOnFxThread(
                () -> {
                    ReceiptDialogSession session = createSession();
                    forceLayout(session);
                    ReceiptDialogRow row = session.rows().get(0);

                    row.applyWarehouseSelection(mainWarehouse());
                    forceLayout(session);
                    StorageCellChoice a01 = cellsFor(MAIN_ID).get(0);
                    row.setCell(a01);
                    forceLayout(session);
                    assertEquals(a01, row.cell());

                    row.applyWarehouseSelection(secondWarehouse());
                    forceLayout(session);
                    assertNull(row.cell());
                    ComboBox<StorageCellChoice> cellCombo = requireCellCombo(session.table(), 0);
                    assertFalse(cellCombo.isDisabled());
                    assertTrue(
                            cellCombo.getItems().stream()
                                    .anyMatch(c -> "B-01".equals(c.label())));
                    assertFalse(
                            cellCombo.getItems().stream()
                                    .anyMatch(c -> "A-01".equals(c.label())));
                });
    }

    @Test
    void multipleRowsKeepIndependentWarehouseAndCell() throws Exception {
        JavaFxTestSupport.runOnFxThread(
                () -> {
                    ReceiptDialogSession session = createSession();
                    session.rows().add(new ReceiptDialogRow());
                    forceLayout(session);

                    ReceiptDialogRow first = session.rows().get(0);
                    ReceiptDialogRow second = session.rows().get(1);
                    first.applyWarehouseSelection(mainWarehouse());
                    second.applyWarehouseSelection(secondWarehouse());
                    forceLayout(session);

                    StorageCellChoice a01 = cellsFor(MAIN_ID).get(0);
                    StorageCellChoice b01 = cellsFor(SECOND_ID).get(0);
                    first.setCell(a01);
                    second.setCell(b01);
                    forceLayout(session);

                    assertEquals(mainWarehouse(), first.warehouse());
                    assertEquals(a01, first.cell());
                    assertEquals(secondWarehouse(), second.warehouse());
                    assertEquals(b01, second.cell());

                    first.applyWarehouseSelection(secondWarehouse());
                    forceLayout(session);
                    assertNull(first.cell());
                    assertEquals(b01, second.cell());
                    assertEquals(secondWarehouse(), second.warehouse());

                    ComboBox<StorageCellChoice> firstCells = requireCellCombo(session.table(), 0);
                    ComboBox<StorageCellChoice> secondCells = requireCellCombo(session.table(), 1);
                    assertTrue(
                            firstCells.getItems().stream()
                                    .anyMatch(c -> "B-01".equals(c.label())));
                    assertTrue(
                            secondCells.getItems().stream()
                                    .anyMatch(c -> "B-01".equals(c.label())));
                });
    }

    @Test
    void validationBlocksEmptyCell() throws Exception {
        AtomicReference<ReceiptDialogSession> sessionRef = new AtomicReference<>();
        JavaFxTestSupport.runOnFxThread(
                () -> {
                    ReceiptDialogSession session = createSession();
                    ReceiptDialogRow row = session.rows().get(0);
                    row.materialTextProperty().set("101.208");
                    row.nameTextProperty().set("Плёнка ПВХ");
                    row.quantityTextProperty().set("10");
                    row.setUnitOfMeasure("шт.");
                    row.applyWarehouseSelection(mainWarehouse());
                    sessionRef.set(session);
                });

        IllegalArgumentException ex =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> sessionRef.get().requireSubmission());
        assertEquals("Укажите ячейку.", ex.getMessage());
    }

    @Test
    void submitWithoutCellKeepsDialogOpenAndPreservesRowData() throws Exception {
        JavaFxTestSupport.runOnFxThread(
                () -> {
                    ReceiptDialogSession session = createSession();
                    forceLayout(session);
                    showDialogForSubmitFilter(session);

                    ReceiptDialogRow row = session.rows().get(0);
                    row.materialTextProperty().set("101.208");
                    row.nameTextProperty().set("Плёнка ПВХ");
                    row.colorTextProperty().set("Белый");
                    row.sizeTextProperty().set("6500");
                    row.quantityTextProperty().set("10");
                    row.setUnitOfMeasure("шт.");
                    row.applyWarehouseSelection(mainWarehouse());
                    forceLayout(session);

                    Button submit =
                            (Button) session.dialog().getDialogPane().lookupButton(session.submitType());
                    assertNotNull(submit);
                    submit.fireEvent(new ActionEvent());

                    assertTrue(session.dialog().isShowing());
                    assertTrue(session.isErrorVisible());
                    assertEquals("Укажите ячейку.", session.errorText());
                    assertEquals("101.208", row.materialTextProperty().get());
                    assertEquals("Плёнка ПВХ", row.nameTextProperty().get());
                    assertEquals("Белый", row.colorTextProperty().get());
                    assertEquals("6500", row.sizeTextProperty().get());
                    assertEquals("10", row.quantityTextProperty().get());
                    assertEquals("шт.", row.unitOfMeasure());
                    assertEquals(mainWarehouse(), row.warehouse());
                    assertNull(row.cell());

                    session.dialog().close();
                });
    }

    private static final Path ONEC_FIXTURE =
            Path.of("src/test/resources/warehouse/onec-supplier-order-fixture.xlsx");

    @Test
    void excelImportReplacesInitialPlaceholder() throws Exception {
        JavaFxTestSupport.runOnFxThread(
                () -> {
                    ReceiptDialogSession session = createSession();
                    assertEquals(1, session.rows().size());
                    assertTrue(session.rows().get(0).isInitialPlaceholder());

                    session.performExcelImport(ONEC_FIXTURE.toFile());
                    assertFalse(session.isErrorVisible());
                    assertEquals(5, session.rows().size());
                    ReceiptDialogRow first = session.rows().get(0);
                    assertEquals("101.208", first.materialTextProperty().get());
                    assertEquals("Рама 67/70 SL", first.nameTextProperty().get());
                    assertEquals("Белый", first.colorTextProperty().get());
                    assertEquals("", first.sizeTextProperty().get());
                    assertEquals("м.", first.unitOfMeasure());
                    assertNull(first.warehouse());
                    assertNull(first.cell());
                });
    }

    @Test
    void excelImportMapsCanonicalUnitsAndQuantityFormat() throws Exception {
        JavaFxTestSupport.runOnFxThread(
                () -> {
                    ReceiptDialogSession session =
                            WarehouseReceiptDialogSupport.createReceiptDialog(
                                    List.of(mainWarehouse()),
                                    List.of("шт.", "м.", "кв.м."),
                                    WarehouseReceiptDialogSupportTest::cellsFor);
                    session.performExcelImport(ONEC_FIXTURE.toFile());

                    ReceiptDialogRow second = session.rows().get(1);
                    assertEquals("3008.00", second.materialTextProperty().get());
                    assertEquals("RAL9005", second.colorTextProperty().get());
                    assertEquals("м.", second.unitOfMeasure());
                    assertEquals("12,5", second.quantityTextProperty().get());

                    ReceiptDialogRow duplicate = session.rows().get(4);
                    assertEquals("ART-1", duplicate.materialTextProperty().get());
                    assertEquals("3", duplicate.quantityTextProperty().get());
                });
    }

    @Test
    void excelImportAppendsWithoutRemovingExistingRows() throws Exception {
        JavaFxTestSupport.runOnFxThread(
                () -> {
                    ReceiptDialogSession session = createSession();
                    ReceiptDialogRow existing = session.rows().get(0);
                    existing.materialTextProperty().set("USER-ART");
                    existing.nameTextProperty().set("Пользовательская строка");
                    existing.quantityTextProperty().set("7");
                    existing.setUnitOfMeasure("шт.");
                    existing.applyWarehouseSelection(mainWarehouse());

                    session.performExcelImport(ONEC_FIXTURE.toFile());
                    assertEquals(6, session.rows().size());
                    assertEquals("USER-ART", session.rows().get(0).materialTextProperty().get());
                    assertEquals(
                            "Пользовательская строка",
                            session.rows().get(0).nameTextProperty().get());
                    assertEquals(mainWarehouse(), session.rows().get(0).warehouse());
                    assertEquals("101.208", session.rows().get(1).materialTextProperty().get());
                });
    }

    @Test
    void excelImportKeepsImportedRowsEditable() throws Exception {
        JavaFxTestSupport.runOnFxThread(
                () -> {
                    ReceiptDialogSession session = createSession();
                    session.performExcelImport(ONEC_FIXTURE.toFile());
                    forceLayout(session);

                    TextField material =
                            requireTextField(
                                    session.table(),
                                    0,
                                    WarehouseReceiptDialogSupport.MATERIAL_COLUMN);
                    material.setText("CHANGED");
                    assertEquals("CHANGED", session.rows().get(0).materialTextProperty().get());
                    assertFalse(material.isDisabled());
                    assertTrue(material.isEditable());
                });
    }

    @Test
    void excelImportFailureDoesNotModifyRows() throws Exception {
        JavaFxTestSupport.runOnFxThread(
                () -> {
                    ReceiptDialogSession session = createSession();
                    ReceiptDialogRow row = session.rows().get(0);
                    row.materialTextProperty().set("KEEP");
                    row.nameTextProperty().set("Наименование");
                    row.quantityTextProperty().set("2");
                    row.setUnitOfMeasure("шт.");

                    File invalid = Path.of("src/test/resources/warehouse").resolve("not-a-real.xlsx").toFile();
                    session.performExcelImport(invalid);

                    assertTrue(session.isErrorVisible());
                    assertFalse(session.errorText().isBlank());
                    assertEquals(1, session.rows().size());
                    assertEquals("KEEP", row.materialTextProperty().get());
                    assertEquals("Наименование", row.nameTextProperty().get());
                });
    }

    @Test
    void canceledExcelImportLeavesTableUnchanged() throws Exception {
        JavaFxTestSupport.runOnFxThread(
                () -> {
                    ReceiptDialogSession session = createSession();
                    session.setExcelFileChooserOpenerForTest(() -> null);
                    session.performExcelImportFromUser();
                    assertEquals(1, session.rows().size());
                    assertTrue(session.rows().get(0).isInitialPlaceholder());
                    assertFalse(session.isErrorVisible());
                });
    }

    @Test
    void requireSubmissionStillRequiresWarehouseAfterImport() throws Exception {
        AtomicReference<ReceiptDialogSession> sessionRef = new AtomicReference<>();
        JavaFxTestSupport.runOnFxThread(
                () -> {
                    ReceiptDialogSession session = createSession();
                    session.performExcelImport(ONEC_FIXTURE.toFile());
                    sessionRef.set(session);
                });

        IllegalArgumentException ex =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> sessionRef.get().requireSubmission());
        assertEquals("Укажите склад.", ex.getMessage());
    }

    @Test
    void requireSubmissionKeepsArticleAndNameSeparate() throws Exception {
        AtomicReference<ReceiptDialogSession> sessionRef = new AtomicReference<>();
        JavaFxTestSupport.runOnFxThread(
                () -> {
                    ReceiptDialogSession session = createSession();
                    ReceiptDialogRow row = session.rows().get(0);
                    row.materialTextProperty().set("101.208");
                    row.nameTextProperty().set("Плёнка ПВХ");
                    row.colorTextProperty().set("Белый");
                    row.sizeTextProperty().set("6500");
                    row.quantityTextProperty().set("10");
                    row.setUnitOfMeasure("шт.");
                    row.applyWarehouseSelection(mainWarehouse());
                    row.setCell(cellsFor(MAIN_ID).get(0));
                    sessionRef.set(session);
                });

        List<ReceiptLineSubmission> lines = sessionRef.get().requireSubmission();
        assertEquals(1, lines.size());
        ReceiptLineSubmission line = lines.get(0);
        assertEquals("101.208", line.article());
        assertEquals("Плёнка ПВХ", line.name());
        assertEquals("Белый", line.color());
        assertEquals("6500", line.size());
        assertEquals(0, new BigDecimal("10").compareTo(line.quantity()));
        assertEquals("шт.", line.unitOfMeasure());
        assertEquals(MAIN_ID, line.warehouseId());
        assertEquals(CELL_A01, line.storageCellId());
    }

    private static ReceiptDialogSession createSession() {
        return WarehouseReceiptDialogSupport.createReceiptDialog(
                List.of(mainWarehouse(), secondWarehouse()),
                List.of("шт.", "м."),
                WarehouseReceiptDialogSupportTest::cellsFor);
    }

    private static void showDialogForSubmitFilter(ReceiptDialogSession session) {
        // setOnShown installs the submit validation filter; show without blocking.
        javafx.stage.Stage owner = new javafx.stage.Stage();
        owner.setScene(new javafx.scene.Scene(new Region(), 40, 40));
        owner.show();
        session.dialog().initOwner(owner);
        session.dialog().show();
        forceLayout(session);
    }

    private static WarehouseChoice mainWarehouse() {
        return new WarehouseChoice(MAIN_ID, "MAIN — Основной склад", true);
    }

    private static WarehouseChoice secondWarehouse() {
        return new WarehouseChoice(SECOND_ID, "SECOND — Второй склад", true);
    }

    private static List<StorageCellChoice> cellsFor(UUID warehouseId) {
        if (MAIN_ID.equals(warehouseId)) {
            return List.of(
                    new StorageCellChoice(CELL_A01, MAIN_ID, "A-01", true),
                    new StorageCellChoice(CELL_A02, MAIN_ID, "A-02", true));
        }
        if (SECOND_ID.equals(warehouseId)) {
            return List.of(new StorageCellChoice(CELL_B01, SECOND_ID, "B-01", true));
        }
        return List.of();
    }

    private static void forceLayout(ReceiptDialogSession session) {
        Region pane = session.dialog().getDialogPane();
        pane.applyCss();
        pane.layout();
        TableView<ReceiptDialogRow> table = session.table();
        table.applyCss();
        table.layout();
        double width = WarehouseReceiptDialogSupport.DIALOG_PREF_WIDTH;
        double height = WarehouseReceiptDialogSupport.TABLE_PREF_HEIGHT;
        table.setPrefWidth(width);
        table.setPrefHeight(height);
        table.resize(width, height);
        table.layout();
        for (Node node : table.lookupAll(".table-row-cell")) {
            node.applyCss();
            if (node instanceof Region region) {
                region.layout();
            }
        }
    }

    @SuppressWarnings("unchecked")
    private static void selectWarehouseInUi(
            TableView<ReceiptDialogRow> table, int rowIndex, WarehouseChoice warehouse) {
        ComboBox<WarehouseChoice> combo = requireWarehouseCombo(table, rowIndex);
        combo.getSelectionModel().select(warehouse);
    }

    private static TextField requireTextField(
            TableView<ReceiptDialogRow> table, int rowIndex, int columnIndex) {
        TableCell<?, ?> cell = requireCell(table, rowIndex, columnIndex);
        Node graphic = cell.getGraphic();
        assertNotNull(graphic, "expected TextField graphic at row=" + rowIndex + " col=" + columnIndex);
        assertTrue(graphic instanceof TextField, "graphic must be TextField");
        return (TextField) graphic;
    }

    @SuppressWarnings("unchecked")
    private static ComboBox<WarehouseChoice> requireWarehouseCombo(
            TableView<ReceiptDialogRow> table, int rowIndex) {
        TableCell<?, ?> cell =
                requireCell(table, rowIndex, WarehouseReceiptDialogSupport.WAREHOUSE_COLUMN);
        Node graphic = cell.getGraphic();
        assertNotNull(graphic, "warehouse ComboBox graphic missing");
        assertTrue(graphic instanceof ComboBox<?>);
        return (ComboBox<WarehouseChoice>) graphic;
    }

    @SuppressWarnings("unchecked")
    private static ComboBox<StorageCellChoice> requireCellCombo(
            TableView<ReceiptDialogRow> table, int rowIndex) {
        TableCell<?, ?> cell =
                requireCell(table, rowIndex, WarehouseReceiptDialogSupport.CELL_COLUMN);
        Node graphic = cell.getGraphic();
        assertNotNull(graphic, "cell ComboBox graphic missing");
        assertTrue(graphic instanceof ComboBox<?>);
        return (ComboBox<StorageCellChoice>) graphic;
    }

    private static TableCell<?, ?> requireCell(
            TableView<ReceiptDialogRow> table, int rowIndex, int columnIndex) {
        TableColumn<ReceiptDialogRow, ?> column = table.getColumns().get(columnIndex);
        for (Node node : table.lookupAll(".table-row-cell")) {
            if (!(node instanceof TableRow<?> tableRow)) {
                continue;
            }
            if (tableRow.getIndex() != rowIndex) {
                continue;
            }
            for (Node child : tableRow.lookupAll(".table-cell")) {
                if (child instanceof TableCell<?, ?> tableCell
                        && tableCell.getTableColumn() == column
                        && tableCell.getGraphic() != null) {
                    return tableCell;
                }
            }
        }
        throw new AssertionError(
                "TableCell not found for row=" + rowIndex + " column=" + columnIndex);
    }
}
