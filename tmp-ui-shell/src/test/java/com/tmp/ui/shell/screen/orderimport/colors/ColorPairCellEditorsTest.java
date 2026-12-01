package com.tmp.ui.shell.screen.orderimport.colors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tmp.order.api.imports.OrderImportBatch;
import com.tmp.order.api.imports.OrderImportPosition;
import com.tmp.order.api.imports.OrderImportSpecificationLine;
import com.tmp.reference.api.ColorDto;
import com.tmp.reference.api.ColorImportResolutionApi;
import com.tmp.reference.api.ResolvedColorPair;
import com.tmp.reference.api.SourceColorResolution;
import com.tmp.order.api.imports.SpecificationColorConstraint;
import com.tmp.ui.shell.JavaFxTestSupport;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.control.skin.ComboBoxListViewSkin;
import javafx.scene.control.skin.TextFieldSkin;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.MoveTo;
import javafx.scene.shape.PathElement;
import javafx.scene.text.Text;
import javafx.stage.Stage;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class ColorPairCellEditorsTest {

    private static final UUID ID_ZERO = UUID.fromString("00000000-0000-0000-0000-000000000010");
    private static final UUID ID_BELYI = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID ID_RAL7016 = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final UUID ID_UQ901 = UUID.fromString("00000000-0000-0000-0000-000000000003");
    private static final UUID ID_RAL9005 = UUID.fromString("00000000-0000-0000-0000-000000000004");

    @BeforeAll
    static void initFx() {
        JavaFxTestSupport.ensureToolkit();
    }

    @Test
    void toolbarMouseSelectionFinalizesInsideAndOutsideIndependently() throws Exception {
        List<ColorDto> colors =
                List.of(
                        new ColorDto(ID_BELYI, "Белый", true, 1),
                        new ColorDto(ID_RAL7016, "RAL7016", true, 1),
                        new ColorDto(ID_UQ901, "UQ901-Z8", true, 1));
        JavaFxTestSupport.runOnFxThread(
                () -> {
                    ComboBox<ColorDto> inside = ColorPairCellEditors.createSearchableColorCombo(colors);
                    ComboBox<ColorDto> outside = ColorPairCellEditors.createSearchableColorCombo(colors);

                    ColorDto belyi = colors.get(0);
                    inside.getEditor().setText("Бел");
                    inside.show();
                    inside.getSelectionModel().select(belyi);
                    inside.hide();

                    assertEquals(ID_BELYI, ColorPairCellEditors.resolveComboSelection(inside).id());
                    assertEquals("Белый", inside.getEditor().getText());

                    ColorDto uq901 = colors.get(2);
                    outside.getEditor().setText("UQ9");
                    outside.show();
                    outside.getSelectionModel().select(uq901);
                    outside.hide();

                    assertEquals(ID_UQ901, ColorPairCellEditors.resolveComboSelection(outside).id());
                    assertEquals("UQ901-Z8", outside.getEditor().getText());
                });
    }

    @Test
    void keyboardEnterSelectionStillWorks() throws Exception {
        List<ColorDto> colors =
                List.of(
                        new ColorDto(ID_BELYI, "Белый", true, 1),
                        new ColorDto(ID_RAL7016, "RAL7016", true, 1));
        JavaFxTestSupport.runOnFxThread(
                () -> {
                    ComboBox<ColorDto> combo = ColorPairCellEditors.createSearchableColorCombo(colors);
                    ColorDto ral = colors.get(1);
                    combo.getEditor().setText("RAL7");
                    combo.show();
                    combo.getSelectionModel().select(ral);
                    combo.getEditor().fireEvent(
                            new KeyEvent(
                                    KeyEvent.KEY_PRESSED,
                                    "",
                                    "",
                                    KeyCode.ENTER,
                                    false,
                                    false,
                                    false,
                                    false));
                    combo.hide();
                    assertEquals(ID_RAL7016, ColorPairCellEditors.resolveComboSelection(combo).id());
                    assertEquals("RAL7016", combo.getEditor().getText());
                });
    }

    @Test
    void tableInlineEditCommitsAfterPopupCloseWithoutDoubleApply() throws Exception {
        ColorResolutionSession session = sessionUnmatched("ORD", "Цвет");
        ColorResolutionDialogViewModel vm = new ColorResolutionDialogViewModel(session);
        ColorResolutionRow.Id rowId = session.rows().get(0).id();
        AtomicInteger applyCount = new AtomicInteger();

        JavaFxTestSupport.runOnFxThread(
                () -> {
                    vm.setOnChange(() -> applyCount.incrementAndGet());
                    ComboBox<ColorDto> combo =
                            ColorPairCellEditors.createSearchableColorCombo(session.activeColors());
                    combo.getEditor().setText("RAL");
                    combo.show();
                    combo.getSelectionModel()
                            .select(session.activeColors().stream()
                                    .filter(c -> c.code().equals("RAL7016"))
                                    .findFirst()
                                    .orElseThrow());
                    combo.hide();

                    ColorDto picked = ColorPairCellEditors.resolveComboSelection(combo);
                    assertNotNull(picked);
                    vm.applyInsideColor(rowId, picked.id());
                    assertEquals("RAL7016", vm.insideDisplay(vm.session().rows().get(0)));
                });

        assertEquals(1, applyCount.get());
    }

    @Test
    void filterReflowWhileSelectedDoesNotClearValue() throws Exception {
        List<ColorDto> colors = catalog();
        JavaFxTestSupport.runOnFxThread(
                () -> {
                    ComboBox<ColorDto> combo = ColorPairCellEditors.createSearchableColorCombo(colors);
                    ColorDto ral = colors.get(1);
                    combo.getSelectionModel().select(ral);
                    combo.setValue(ral);
                    combo.getEditor().setText(ral.code());

                    combo.getEditor().setText("RAL");
                    assertEquals(ral, combo.getValue());
                    assertEquals(ral, combo.getSelectionModel().getSelectedItem());
                    assertEquals("RAL", combo.getEditor().getText());

                    combo.getEditor().positionCaret(0);
                    combo.getEditor().setText("XRAL");
                    assertEquals("XRAL", combo.getEditor().getText());
                    assertEquals(ral, combo.getValue());
                });
    }

    @Test
    void mouseClickSelectsFilteredColorOnFirstPress() throws Exception {
        ComboBox<ColorDto> combo = showCombo(catalog());
        onFx(
                () -> {
                    combo.requestFocus();
                    combo.getEditor().setText("RAL");
                    combo.show();
                });
        pulse();
        onFx(() -> clickCell(combo, "RAL7016"));
        pulse();
        onFx(
                () -> {
                    assertEquals(ID_RAL7016, ColorPairCellEditors.resolveComboSelection(combo).id());
                    assertEquals(ID_RAL7016, combo.getValue().id());
                    assertEquals("RAL7016", combo.getEditor().getText());
                    assertEquals(combo.getEditor().getCaretPosition(), combo.getEditor().getAnchor());
                    assertFalse(combo.isShowing());
                });
        close(combo);
    }

    @Test
    void mouseClickReplacesExistingColorWithoutClearing() throws Exception {
        ComboBox<ColorDto> inside = showCombo(catalog());
        ComboBox<ColorDto> outside = showCombo(catalog());
        onFx(
                () -> {
                    inside.requestFocus();
                    inside.getEditor().setText("RAL");
                    inside.show();
                });
        pulse();
        onFx(() -> clickCell(inside, "RAL7016"));
        pulse();

        onFx(
                () -> {
                    outside.requestFocus();
                    outside.getEditor().setText("UQ");
                    outside.show();
                });
        pulse();
        onFx(() -> clickCell(outside, "UQ901-Z8"));
        pulse();

        onFx(
                () -> {
                    inside.show();
                });
        pulse();
        onFx(() -> clickCell(inside, "Белый"));
        pulse();

        onFx(
                () -> {
                    assertEquals(ID_BELYI, inside.getValue().id());
                    assertEquals("Белый", inside.getEditor().getText());
                    assertEquals(ID_UQ901, outside.getValue().id());
                    assertEquals("UQ901-Z8", outside.getEditor().getText());
                });
        close(inside);
        close(outside);
    }

    @Test
    void caretInsertsAtClickAndKeyboardMovesIt() throws Exception {
        ComboBox<ColorDto> combo = showCombo(catalog());
        onFx(
                () -> {
                    combo.requestFocus();
                    combo.getEditor().setText("RAL");
                    combo.show();
                });
        pulse();
        onFx(() -> clickCell(combo, "RAL7016"));
        pulse();
        onFx(
                () -> {
                    TextField editor = combo.getEditor();
                    assertEquals("RAL7016", editor.getText());
                    assertEquals(editor.getLength(), editor.getCaretPosition());
                    assertEquals(editor.getCaretPosition(), editor.getAnchor());
                    assertTrue(caretShapeMinX(editor) > 1.0, "caret shape stuck at the start");

                    fireEditorClick(editor, 1);
                    assertEquals(0, editor.getCaretPosition());
                    assertEquals(0, editor.getAnchor());
                    assertTrue(caretShapeMinX(editor) < 2.0);
                    typeCharacter(editor, "Q");
                    assertEquals("QRAL7016", editor.getText());

                    int middle = editor.getLength() / 2;
                    editor.positionCaret(middle);
                    assertEquals(middle, editor.getCaretPosition());
                    assertEquals(middle, editor.getAnchor());
                    String before = editor.getText();
                    typeCharacter(editor, "Z");
                    assertEquals(
                            before.substring(0, middle) + "Z" + before.substring(middle), editor.getText());

                    fireKey(editor, KeyCode.HOME);
                    assertEquals(0, editor.getCaretPosition());
                    fireKey(editor, KeyCode.END);
                    assertEquals(editor.getLength(), editor.getCaretPosition());
                    fireKey(editor, KeyCode.LEFT);
                    assertEquals(editor.getLength() - 1, editor.getCaretPosition());
                    fireKey(editor, KeyCode.RIGHT);
                    assertEquals(editor.getLength(), editor.getCaretPosition());
                });
        close(combo);
    }

    @Test
    void escapeRestoresCommittedColorAndEnterKeepsSelection() throws Exception {
        ComboBox<ColorDto> combo = showCombo(catalog());
        onFx(
                () -> {
                    combo.requestFocus();
                    combo.getEditor().setText("Бел");
                    combo.show();
                });
        pulse();
        onFx(() -> clickCell(combo, "Белый"));
        pulse();
        onFx(
                () -> {
                    assertEquals("Белый", combo.getEditor().getText());
                    combo.show();
                });
        pulse();
        onFx(
                () -> {
                    combo.getEditor().setText("RAL");
                    fireKey(combo, KeyCode.ESCAPE);
                });
        pulse();
        onFx(
                () -> {
                    assertFalse(combo.isShowing());
                    assertEquals(ID_BELYI, combo.getValue().id());
                    assertEquals("Белый", combo.getEditor().getText());
                    combo.getEditor().setText("RAL");
                    combo.show();
                });
        pulse();
        onFx(
                () -> {
                    clickCell(combo, "RAL7016");
                    fireKey(combo.getEditor(), KeyCode.ENTER);
                });
        pulse();
        onFx(
                () -> {
                    assertEquals(ID_RAL7016, ColorPairCellEditors.resolveComboSelection(combo).id());
                    assertEquals("RAL7016", combo.getEditor().getText());
                });
        close(combo);
    }

    @Test
    void mousePicksUpdateBothSidesOfTheViewModelPair() throws Exception {
        ColorResolutionSession session = sessionUnmatched("ORD", "Цвет");
        ColorResolutionDialogViewModel viewModel = new ColorResolutionDialogViewModel(session);
        ColorResolutionRow.Id rowId = session.rows().get(0).id();
        AtomicInteger changes = new AtomicInteger();
        viewModel.setOnChange(() -> changes.incrementAndGet());
        List<ColorDto> colors = session.activeColors();
        ComboBox<ColorDto> inside = showCombo(colors);
        ComboBox<ColorDto> outside = showCombo(colors);

        onFx(
                () -> {
                    inside.getEditor().setText("Бел");
                    inside.show();
                });
        pulse();
        onFx(() -> clickCell(inside, "Белый"));
        pulse();
        onFx(
                () -> {
                    outside.getEditor().setText("RAL");
                    outside.show();
                });
        pulse();
        onFx(() -> clickCell(outside, "RAL7016"));
        pulse();
        onFx(
                () -> {
                    ColorDto pickedInside = ColorPairCellEditors.resolveComboSelection(inside);
                    ColorDto pickedOutside = ColorPairCellEditors.resolveComboSelection(outside);
                    assertEquals(ID_BELYI, pickedInside.id());
                    assertEquals(ID_RAL7016, pickedOutside.id());
                    assertEquals("Белый", inside.getEditor().getText());
                    assertEquals("RAL7016", outside.getEditor().getText());
                    viewModel.applyInsideColor(rowId, pickedInside.id());
                    viewModel.applyOutsideColor(rowId, pickedOutside.id());
                    ColorResolutionRow row = viewModel.session().rows().get(0);
                    assertEquals("Белый", viewModel.insideDisplay(row));
                    assertEquals("RAL7016", viewModel.outsideDisplay(row));
                    assertNull(viewModel.draftInsideId(rowId));
                    assertNull(viewModel.draftOutsideId(rowId));
                    viewModel.applyMassPairToHighlighted(pickedInside.id(), pickedOutside.id());
                });
        assertTrue(changes.get() >= 2);
        close(inside);
        close(outside);
    }

    private static List<ColorDto> catalog() {
        return List.of(
                new ColorDto(ID_BELYI, "Белый", true, 1),
                new ColorDto(ID_RAL7016, "RAL7016", true, 1),
                new ColorDto(ID_UQ901, "UQ901-Z8", true, 1));
    }

    /** Catalog order matches {@code ORDER BY code}: {@code 00} is the first row. */
    private static List<ColorDto> catalogWithZero() {
        return List.of(
                new ColorDto(ID_ZERO, "00", true, 1),
                new ColorDto(ID_BELYI, "Белый", true, 1),
                new ColorDto(ID_RAL7016, "RAL7016", true, 1),
                new ColorDto(ID_RAL9005, "RAL9005", true, 1),
                new ColorDto(ID_UQ901, "UQ901-Z8", true, 1));
    }

    private static void pickFiltered(ComboBox<ColorDto> combo, String prefix, String code)
            throws InterruptedException {
        onFx(
                () -> {
                    combo.requestFocus();
                    combo.getEditor().setText(prefix);
                    combo.show();
                });
        pulse();
        onFx(() -> clickCell(combo, code));
        pulse();
        pulse();
    }

    private static void clearEditor(ComboBox<ColorDto> combo) throws InterruptedException {
        onFx(
                () -> {
                    combo.requestFocus();
                    TextField editor = combo.getEditor();
                    editor.requestFocus();
                    editor.selectAll();
                    editor.fireEvent(
                            new KeyEvent(
                                    KeyEvent.KEY_PRESSED, "", "", KeyCode.BACK_SPACE, false, false, false, false));
                });
        pulse();
        pulse();
    }

    private static void assertCommitted(ComboBox<ColorDto> combo, UUID id, String code) {
        assertEquals(code, combo.getEditor().getText());
        assertNotNull(combo.getValue());
        assertEquals(id, combo.getValue().id());
        assertEquals(code, combo.getValue().code());
        assertNotNull(combo.getSelectionModel().getSelectedItem());
        assertEquals(id, combo.getSelectionModel().getSelectedItem().id());
        ColorDto resolved = ColorPairCellEditors.resolveComboSelection(combo);
        assertNotNull(resolved);
        assertEquals(id, resolved.id());
        assertEquals(code, resolved.code());
    }

    private static void assertCleared(ComboBox<ColorDto> combo) {
        assertEquals("", combo.getEditor().getText());
        assertNull(combo.getValue());
        assertNull(combo.getSelectionModel().getSelectedItem());
        assertNull(ColorPairCellEditors.resolveComboSelection(combo));
    }

    private static ComboBox<ColorDto> showCombo(List<ColorDto> colors) throws InterruptedException {
        AtomicReference<ComboBox<ColorDto>> ref = new AtomicReference<>();
        onFx(
                () -> {
                    ComboBox<ColorDto> combo = ColorPairCellEditors.createSearchableColorCombo(colors);
                    combo.setPrefWidth(220);
                    Stage stage = new Stage();
                    stage.setScene(new Scene(new StackPane(combo), 520, 420));
                    stage.show();
                    ref.set(combo);
                });
        pulse();
        return ref.get();
    }

    private static void close(ComboBox<?> combo) throws InterruptedException {
        onFx(
                () -> {
                    if (combo.getScene() != null && combo.getScene().getWindow() instanceof Stage stage) {
                        stage.close();
                    }
                });
    }

    private static void clickCell(ComboBox<?> combo, String code) {
        ListCell<?> target = null;
        for (Node node : popupList(combo).lookupAll(".list-cell")) {
            if (node instanceof ListCell<?> cell
                    && !cell.isEmpty()
                    && cell.getItem() instanceof ColorDto color
                    && code.equals(color.code())) {
                target = cell;
                break;
            }
        }
        assertNotNull(target, "missing popup cell " + code);
        firePrimaryClick(target);
    }

    private static void firePrimaryClick(Node target) {
        target.fireEvent(mouse(target, MouseEvent.MOUSE_PRESSED, true));
        target.fireEvent(mouse(target, MouseEvent.MOUSE_RELEASED, false));
        target.fireEvent(mouse(target, MouseEvent.MOUSE_CLICKED, false));
    }

    private static void fireEditorClick(TextField editor, double x) {
        editor.fireEvent(mouse(editor, MouseEvent.MOUSE_PRESSED, true, x));
        editor.fireEvent(mouse(editor, MouseEvent.MOUSE_RELEASED, false, x));
    }

    private static MouseEvent mouse(Node target, javafx.event.EventType<MouseEvent> type, boolean pressed) {
        return mouse(target, type, pressed, 8);
    }

    private static MouseEvent mouse(
            Node target, javafx.event.EventType<MouseEvent> type, boolean pressed, double x) {
        return new MouseEvent(
                type,
                x,
                8,
                x,
                8,
                MouseButton.PRIMARY,
                1,
                false,
                false,
                false,
                false,
                pressed,
                false,
                false,
                true,
                false,
                false,
                null);
    }

    private static void fireKey(javafx.scene.Node target, KeyCode code) {
        target.fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", code, false, false, false, false));
        target.fireEvent(new KeyEvent(KeyEvent.KEY_RELEASED, "", "", code, false, false, false, false));
    }

    private static void typeCharacter(TextField editor, String character) {
        editor.fireEvent(
                new KeyEvent(KeyEvent.KEY_TYPED, character, "", KeyCode.UNDEFINED, false, false, false, false));
    }

    private static double caretShapeMinX(TextField editor) {
        try {
            TextFieldSkin skin = (TextFieldSkin) editor.getSkin();
            var method = TextFieldSkin.class.getDeclaredMethod("getTextNode");
            method.setAccessible(true);
            Text text = (Text) method.invoke(skin);
            PathElement[] shape = text.caretShape(editor.getCaretPosition(), true);
            if (shape.length > 0 && shape[0] instanceof MoveTo move) {
                return move.getX();
            }
            return -1;
        } catch (ReflectiveOperationException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private static ListView<?> popupList(ComboBox<?> combo) {
        return (ListView<?>) ((ComboBoxListViewSkin<?>) combo.getSkin()).getPopupContent();
    }

    private static void onFx(Runnable action) throws InterruptedException {
        JavaFxTestSupport.runOnFxThread(action);
    }

    private static void pulse() throws InterruptedException {
        CountDownLatch latch = new CountDownLatch(1);
        Platform.runLater(latch::countDown);
        assertTrue(latch.await(5, TimeUnit.SECONDS));
    }
    @Test
    void filteredMouseSelectionOfRal7016CommitsExactColor() throws Exception {
        ComboBox<ColorDto> inside = showCombo(catalogWithZero());
        ComboBox<ColorDto> outside = showCombo(catalogWithZero());
        pickFiltered(inside, "RAL", "RAL7016");
        pickFiltered(outside, "RAL", "RAL7016");
        onFx(
                () -> {
                    popupList(inside).getSelectionModel().select(0);
                    popupList(outside).getSelectionModel().select(0);
                });
        pulse();
        ColorResolutionDialogViewModel viewModel =
                new ColorResolutionDialogViewModel(sessionUnmatched("ORD", "Цвет"));
        ColorResolutionRow.Id rowId = viewModel.session().rows().get(0).id();
        onFx(
                () -> {
                    assertCommitted(inside, ID_RAL7016, "RAL7016");
                    assertCommitted(outside, ID_RAL7016, "RAL7016");
                    viewModel.applyInsideColor(rowId, ColorPairCellEditors.resolveComboSelection(inside).id());
                    assertEquals(ID_RAL7016, viewModel.draftInsideId(rowId));
                    assertEquals("RAL7016", viewModel.displayCodeForColorId(viewModel.draftInsideId(rowId)));
                    viewModel.applyOutsideColor(rowId, ColorPairCellEditors.resolveComboSelection(outside).id());
                    assertNull(viewModel.draftInsideId(rowId));
                    assertNull(viewModel.draftOutsideId(rowId));
                });
        close(inside);
        close(outside);
    }

    @Test
    void clearingEditorDoesNotProduceZeroZero() throws Exception {
        ComboBox<ColorDto> inside = showCombo(catalogWithZero());
        ComboBox<ColorDto> outside = showCombo(catalogWithZero());
        pickFiltered(inside, "RAL", "RAL7016");
        pickFiltered(outside, "Бел", "Белый");
        clearEditor(inside);
        clearEditor(outside);
        onFx(
                () -> {
                    popupList(inside).getSelectionModel().select(0);
                    popupList(outside).getSelectionModel().select(0);
                });
        pulse();
        onFx(
                () -> {
                    assertCleared(inside);
                    assertCleared(outside);
                });
        close(inside);
        close(outside);
    }

    @Test
    void selectingColorAfterClearWorks() throws Exception {
        ComboBox<ColorDto> inside = showCombo(catalogWithZero());
        ComboBox<ColorDto> outside = showCombo(catalogWithZero());
        pickFiltered(inside, "RAL", "RAL7016");
        clearEditor(inside);
        pickFiltered(inside, "RAL", "RAL9005");
        pickFiltered(outside, "UQ", "UQ901-Z8");
        clearEditor(outside);
        pickFiltered(outside, "Бел", "Белый");
        onFx(
                () -> {
                    assertCommitted(inside, ID_RAL9005, "RAL9005");
                    assertCommitted(outside, ID_BELYI, "Белый");
                });
        close(inside);
        close(outside);
    }

    @Test
    void escapeDoesNotLeaveStaleValueAfterCanceledFilter() throws Exception {
        List<ColorDto> colors = List.of(new ColorDto(ID_BELYI, "Белый", true, 1));
        JavaFxTestSupport.runOnFxThread(
                () -> {
                    ComboBox<ColorDto> combo = ColorPairCellEditors.createSearchableColorCombo(colors);
                    combo.getEditor().setText("zzz");
                    assertNull(ColorPairCellEditors.resolveComboSelection(combo));
                    assertTrue(combo.getEditor().getText().startsWith("z"));
                    assertFalse(combo.isShowing());
                });
    }

    private static ColorResolutionSession sessionUnmatched(String order, String color) {
        FakeColorApi api = new FakeColorApi(true);
        api.resolutions.put(color, SourceColorResolution.noMapping(color, color.toLowerCase()));
        return new ColorResolutionCoordinator(api, new FakeConstraint())
                .prepare(List.of(sampleBatch(order, color)))
                .session();
    }

    private static final class FakeConstraint implements SpecificationColorConstraint {
        @Override
        public Result check(String colorValue) {
            if (colorValue == null || colorValue.trim().isEmpty()) {
                return Result.rejected(RejectionReason.BLANK);
            }
            if (colorValue.trim().length() > MAX_COLOR_LENGTH) {
                return Result.rejected(RejectionReason.TOO_LONG);
            }
            return Result.allowed();
        }
    }

    private static final class FakeColorApi implements ColorImportResolutionApi {
        private final boolean automatic;
        private final Map<String, SourceColorResolution> resolutions = new HashMap<>();

        private FakeColorApi(boolean automatic) {
            this.automatic = automatic;
        }

        @Override
        public boolean isAutomaticMatchingEnabled() {
            return automatic;
        }

        @Override
        public List<SourceColorResolution> resolveSourceTexts(List<String> sourceTexts) {
            List<SourceColorResolution> result = new ArrayList<>();
            for (String text : sourceTexts) {
                result.add(resolutions.getOrDefault(text, SourceColorResolution.noMapping(text, text.toLowerCase())));
            }
            return result;
        }

        @Override
        public List<ColorDto> listActiveColors() {
            return List.of(
                    new ColorDto(ID_BELYI, "Белый", true, 1),
                    new ColorDto(ID_RAL7016, "RAL7016", true, 1));
        }

        @Override
        public ResolvedColorPair composePair(UUID insideColorId, UUID outsideColorId) {
            return new ResolvedColorPair(ID_BELYI, ID_RAL7016, "Белый", "RAL7016", "Белый/RAL7016");
        }

        @Override
        public boolean canSaveGlobalMappings() {
            return true;
        }
    }

    private static OrderImportBatch sampleBatch(String orderNumber, String color) {
        return OrderImportBatch.of(
                "STXT",
                "f.stxt",
                "chk",
                orderNumber,
                LocalDate.of(2026, 1, 1),
                null,
                "Client",
                List.of(
                        OrderImportPosition.of(
                                "1",
                                "P1",
                                "Item",
                                1,
                                List.of(
                                        OrderImportSpecificationLine.of(
                                                "MAT", "Material", color, BigDecimal.ONE, "шт", BigDecimal.ONE)))));
    }
}
