package com.tmp.ui.shell.screen.orderimport.colors;

import com.tmp.reference.api.ColorDto;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.event.EventTarget;
import javafx.scene.Node;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.skin.ComboBoxListViewSkin;
import javafx.scene.control.skin.TextFieldSkin;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.text.HitInfo;
import javafx.util.Callback;
import javafx.util.StringConverter;

/** Searchable catalog color editors for resolution table and toolbar (COL-041A). */
public final class ColorPairCellEditors {

    private static final String FINALIZING_PROPERTY = "tmp.colorCombo.finalizing";
    private static final String REFLOW_PROPERTY = "tmp.colorCombo.reflow";
    private static final String NEEDLE_PROPERTY = "tmp.colorCombo.needle";
    private static final String PENDING_PICK_PROPERTY = "tmp.colorCombo.pendingPick";
    private static final String PICK_INSTALLED_PROPERTY = "tmp.colorCombo.pickInstalled";
    private static final String CANCEL_HIDE_PROPERTY = "tmp.colorCombo.cancelHide";
    private static final String HAD_VALUE_AT_SHOW_PROPERTY = "tmp.colorCombo.hadValueAtShow";
    private static final String VALUE_AT_SHOW_PROPERTY = "tmp.colorCombo.valueAtShow";
    private static final String TEXT_AT_SHOW_PROPERTY = "tmp.colorCombo.textAtShow";
    private static final String EXPECTED_ITEM_PROPERTY = "tmp.colorCombo.expected";
    /** Sentinel: the editor was cleared, so a reflow must not adopt catalog row 0. */
    private static final Object EXPECT_NONE = new Object();

    public enum Side {
        INSIDE,
        OUTSIDE
    }

    private ColorPairCellEditors() {}

    /**
     * Editable catalog combobox with prefix filter. Mouse and keyboard picks update value,
     * selection, and editor text together. Filter rebuilds do not publish an intermediate null.
     */
    public static ComboBox<ColorDto> createSearchableColorCombo(List<ColorDto> activeColors) {
        ObservableList<ColorDto> source = FXCollections.observableArrayList(activeColors);
        FilteredList<ColorDto> filtered = new FilteredList<>(source, color -> true);
        ComboBox<ColorDto> combo = new ComboBox<>(filtered);
        combo.setEditable(true);
        combo.setMaxWidth(Double.MAX_VALUE);
        combo.setPromptText("Поиск цвета TMP");
        combo.setVisibleRowCount(12);
        combo.getProperties().put(NEEDLE_PROPERTY, "");
        StringConverter<ColorDto> converter =
                new StringConverter<>() {
                    @Override
                    public String toString(ColorDto color) {
                        return color == null ? "" : color.code();
                    }

                    @Override
                    public ColorDto fromString(String text) {
                        if (text == null || text.isBlank()) {
                            return null;
                        }
                        String trimmed = text.trim();
                        for (ColorDto color : source) {
                            if (color.code().equalsIgnoreCase(trimmed)) {
                                return color;
                            }
                        }
                        return null;
                    }
                };
        combo.setConverter(converter);
        combo.setCellFactory(
                list ->
                        new ListCell<>() {
                            @Override
                            protected void updateItem(ColorDto item, boolean empty) {
                                super.updateItem(item, empty);
                                setText(empty || item == null ? null : item.code());
                            }
                        });
        combo.setButtonCell(
                new ListCell<>() {
                    @Override
                    protected void updateItem(ColorDto item, boolean empty) {
                        super.updateItem(item, empty);
                        setText(empty || item == null ? null : item.code());
                    }
                });

        var editor = combo.getEditor();
        editor.textProperty()
                .addListener(
                        (obs, oldText, newText) -> {
                            if (isFinalizing(combo) || isReflow(combo)) {
                                return;
                            }
                            if (newText == null || newText.isBlank()) {
                                clearEditorValue(combo, filtered);
                                return;
                            }
                            ColorDto selected = currentColor(combo);
                            if (selected != null
                                    && Objects.equals(selected.code(), newText)
                                    && !combo.isShowing()
                                    && isEchoOfUnexpectedRow(combo, selected)) {
                                restoreExpected(combo, filtered);
                                return;
                            }
                            forgetExpectedIfUserEdited(combo, newText);
                            if (selected != null && Objects.equals(selected.code(), newText)) {
                                if (!combo.isShowing()) {
                                    applyNeedle(combo, filtered, "");
                                }
                                return;
                            }
                            String needle = newText.trim().toLowerCase(Locale.ROOT);
                            applyNeedle(combo, filtered, needle);
                            if (!needle.isEmpty() && !combo.isShowing() && combo.isFocused()) {
                                combo.show();
                            }
                        });
        combo.getSelectionModel()
                .selectedItemProperty()
                .addListener(
                        (obs, previous, item) -> {
                            if (combo.isShowing()
                                    || isFinalizing(combo)
                                    || isReflow(combo)
                                    || !(item instanceof ColorDto color)) {
                                return;
                            }
                            if (isEchoOfUnexpectedRow(combo, color)) {
                                restoreExpected(combo, filtered);
                            }
                        });
        editor.addEventHandler(
                MouseEvent.MOUSE_PRESSED,
                event -> {
                    if (event.getButton() != MouseButton.PRIMARY) {
                        return;
                    }
                    if (!(editor.getSkin() instanceof TextFieldSkin skin)) {
                        return;
                    }
                    HitInfo hit = skin.getIndex(event.getX(), event.getY());
                    placeCaret(editor, hit.getInsertionIndex());
                });

        combo.addEventFilter(
                KeyEvent.KEY_PRESSED,
                event -> {
                    if (event.getCode() == KeyCode.ESCAPE && combo.isShowing()) {
                        combo.getProperties().put(CANCEL_HIDE_PROPERTY, Boolean.TRUE);
                        combo.getProperties().remove(PENDING_PICK_PROPERTY);
                    }
                });
        combo.addEventHandler(
                ComboBox.ON_SHOWING,
                event -> {
                    combo.getProperties().put(HAD_VALUE_AT_SHOW_PROPERTY, combo.getValue() != null);
                    if (combo.getValue() != null) {
                        combo.getProperties().put(VALUE_AT_SHOW_PROPERTY, combo.getValue());
                    } else {
                        combo.getProperties().remove(VALUE_AT_SHOW_PROPERTY);
                    }
                    combo.getProperties().put(TEXT_AT_SHOW_PROPERTY, editor.getText());
                    combo.getProperties().remove(PENDING_PICK_PROPERTY);
                    combo.getProperties().remove(CANCEL_HIDE_PROPERTY);
                    installPopupPick(combo, filtered);
                });
        combo.addEventHandler(
                ComboBox.ON_HIDING, event -> finalizePopupSelection(combo, filtered, converter));
        combo.skinProperty()
                .addListener((obs, previous, skin) -> installPopupPick(combo, filtered));
        return combo;
    }

    /** Resolves the picked {@link ColorDto} after the dropdown closes (mouse or keyboard). */
    public static ColorDto resolveComboSelection(ComboBox<ColorDto> combo) {
        if (combo == null) {
            return null;
        }
        Object pending = combo.getProperties().get(PENDING_PICK_PROPERTY);
        if (pending instanceof ColorDto color) {
            return color;
        }
        ColorDto selected = combo.getSelectionModel().getSelectedItem();
        if (selected != null) {
            return selected;
        }
        selected = combo.getValue();
        if (selected != null) {
            return selected;
        }
        StringConverter<ColorDto> converter = combo.getConverter();
        if (converter == null) {
            return null;
        }
        return converter.fromString(combo.getEditor().getText());
    }

    private static void finalizePopupSelection(
            ComboBox<ColorDto> combo, FilteredList<ColorDto> filtered, StringConverter<ColorDto> converter) {
        if (Boolean.TRUE.equals(combo.getProperties().remove(CANCEL_HIDE_PROPERTY))) {
            restoreSnapshot(combo, filtered);
            return;
        }
        Object pending = combo.getProperties().remove(PENDING_PICK_PROPERTY);
        ColorDto resolved = pending instanceof ColorDto color ? color : null;
        if (resolved == null) {
            resolved = combo.getSelectionModel().getSelectedItem();
        }
        if (resolved == null) {
            resolved = combo.getValue();
        }
        if (resolved == null && converter != null) {
            resolved = converter.fromString(combo.getEditor().getText());
        }
        if (resolved == null) {
            applyNeedle(combo, filtered, "");
            return;
        }
        commitColor(combo, filtered, resolved, true);
    }

    private static void installPopupPick(ComboBox<ColorDto> combo, FilteredList<ColorDto> filtered) {
        if (Boolean.TRUE.equals(combo.getProperties().get(PICK_INSTALLED_PROPERTY))) {
            return;
        }
        if (!(combo.getSkin() instanceof ComboBoxListViewSkin<?> skin)) {
            return;
        }
        if (!(skin.getPopupContent() instanceof ListView<?> list)) {
            return;
        }
        combo.getProperties().put(PICK_INSTALLED_PROPERTY, Boolean.TRUE);
        list.addEventFilter(
                MouseEvent.MOUSE_PRESSED,
                event -> {
                    if (event.getButton() != MouseButton.PRIMARY) {
                        return;
                    }
                    ColorDto color = colorFromTarget(event.getTarget());
                    if (color == null) {
                        return;
                    }
                    combo.getProperties().put(PENDING_PICK_PROPERTY, color);
                    commitColor(combo, filtered, color, false);
                });
    }

    private static void commitColor(
            ComboBox<ColorDto> combo, FilteredList<ColorDto> filtered, ColorDto color, boolean resetFilter) {
        combo.getProperties().put(FINALIZING_PROPERTY, Boolean.TRUE);
        try {
            if (!Objects.equals(combo.getValue(), color)) {
                combo.setValue(color);
            }
            if (!Objects.equals(combo.getSelectionModel().getSelectedItem(), color)) {
                combo.getSelectionModel().select(color);
            }
            showEditorText(combo.getEditor(), color.code(), color.code().length());
            if (resetFilter) {
                applyNeedle(combo, filtered, "");
            }
            if (!Objects.equals(combo.getValue(), color)) {
                combo.setValue(color);
            }
            if (!Objects.equals(combo.getSelectionModel().getSelectedItem(), color)) {
                combo.getSelectionModel().select(color);
            }
            if (!Objects.equals(combo.getEditor().getText(), color.code())) {
                showEditorText(combo.getEditor(), color.code(), color.code().length());
            }
            combo.getProperties().put(EXPECTED_ITEM_PROPERTY, color);
        } finally {
            combo.getProperties().remove(FINALIZING_PROPERTY);
        }
    }

    private static void restoreSnapshot(ComboBox<ColorDto> combo, FilteredList<ColorDto> filtered) {
        combo.getProperties().put(FINALIZING_PROPERTY, Boolean.TRUE);
        try {
            boolean hadValue = Boolean.TRUE.equals(combo.getProperties().get(HAD_VALUE_AT_SHOW_PROPERTY));
            Object stored = combo.getProperties().get(VALUE_AT_SHOW_PROPERTY);
            ColorDto previous = stored instanceof ColorDto color ? color : null;
            Object storedText = combo.getProperties().get(TEXT_AT_SHOW_PROPERTY);
            String text = storedText instanceof String value ? value : "";
            if (hadValue && previous != null) {
                if (!Objects.equals(combo.getValue(), previous)) {
                    combo.setValue(previous);
                }
                if (!Objects.equals(combo.getSelectionModel().getSelectedItem(), previous)) {
                    combo.getSelectionModel().select(previous);
                }
            } else {
                combo.setValue(null);
                combo.getSelectionModel().clearSelection();
            }
            showEditorText(combo.getEditor(), text, text.length());
            applyNeedle(combo, filtered, "");
        } finally {
            combo.getProperties().remove(FINALIZING_PROPERTY);
        }
    }

    /**
     * FilteredList.refilter reports a full remove+add. ComboBoxSelectionModel treats that as
     * setAll and publishes a null value before selecting the same item again. Keep the editor
     * and value across that window.
     */
    private static void applyNeedle(ComboBox<ColorDto> combo, FilteredList<ColorDto> filtered, String needle) {
        String current = String.valueOf(combo.getProperties().getOrDefault(NEEDLE_PROPERTY, ""));
        if (Objects.equals(current, needle)) {
            return;
        }
        ColorDto preserved = currentColor(combo);
        String preservedText = combo.getEditor().getText() == null ? "" : combo.getEditor().getText();
        int preservedCaret = combo.getEditor().getCaretPosition();
        Object expected = expectedDuringReflow(preserved, preservedText);
        combo.getProperties().put(EXPECTED_ITEM_PROPERTY, expected);
        combo.getProperties().put(REFLOW_PROPERTY, Boolean.TRUE);
        try {
            filtered.setPredicate(
                    color -> needle.isEmpty() || color.code().toLowerCase(Locale.ROOT).contains(needle));
            combo.getProperties().put(NEEDLE_PROPERTY, needle);
            enforceExpected(combo, expected, preservedText, preservedCaret);
        } finally {
            combo.getProperties().remove(REFLOW_PROPERTY);
        }
        rememberExpected(combo, expected);
    }

    /**
     * A cleared editor must stay empty. FilteredList rebuilds make ListView keep a row index,
     * and the skin copies that index into the combo. Index 0 is catalog color {@code 00}.
     */
    private static void clearEditorValue(ComboBox<ColorDto> combo, FilteredList<ColorDto> filtered) {
        combo.getProperties().put(EXPECTED_ITEM_PROPERTY, EXPECT_NONE);
        String currentNeedle = String.valueOf(combo.getProperties().getOrDefault(NEEDLE_PROPERTY, ""));
        combo.getProperties().put(REFLOW_PROPERTY, Boolean.TRUE);
        try {
            if (!currentNeedle.isEmpty()) {
                filtered.setPredicate(color -> true);
                combo.getProperties().put(NEEDLE_PROPERTY, "");
            }
            enforceExpected(combo, EXPECT_NONE, "", 0);
        } finally {
            combo.getProperties().remove(REFLOW_PROPERTY);
        }
        rememberExpected(combo, EXPECT_NONE);
    }

    private static Object expectedDuringReflow(ColorDto preserved, String preservedText) {
        if (preservedText.isBlank()) {
            return EXPECT_NONE;
        }
        if (preserved != null) {
            return preserved;
        }
        return EXPECT_NONE;
    }

    private static void enforceExpected(
            ComboBox<ColorDto> combo, Object expected, String text, int caret) {
        boolean nested = isReflow(combo);
        if (!nested) {
            combo.getProperties().put(REFLOW_PROPERTY, Boolean.TRUE);
        }
        try {
            enforceExpectedBody(combo, expected, text, caret);
        } finally {
            if (!nested) {
                combo.getProperties().remove(REFLOW_PROPERTY);
            }
        }
    }

    private static void enforceExpectedBody(
            ComboBox<ColorDto> combo, Object expected, String text, int caret) {
        if (expected == EXPECT_NONE) {
            if (combo.getValue() != null) {
                combo.setValue(null);
            }
            if (combo.getSelectionModel().getSelectedItem() != null) {
                combo.getSelectionModel().clearSelection();
            }
        } else if (expected instanceof ColorDto color && containsColor(combo, color)) {
            if (!Objects.equals(combo.getValue(), color)) {
                combo.setValue(color);
            }
            if (!Objects.equals(combo.getSelectionModel().getSelectedItem(), color)) {
                combo.getSelectionModel().select(color);
            }
        }
        if (!Objects.equals(combo.getEditor().getText(), text)) {
            showEditorText(combo.getEditor(), text, caret);
        } else if (combo.getEditor().getAnchor() != caret || combo.getEditor().getCaretPosition() != caret) {
            placeCaret(combo.getEditor(), caret);
        }
    }

    private static void rememberExpected(ComboBox<ColorDto> combo, Object expected) {
        String text = combo.getEditor().getText() == null ? "" : combo.getEditor().getText();
        int caret = combo.getEditor().getCaretPosition();
        Platform.runLater(
                () -> {
                    if (isFinalizing(combo) || isReflow(combo)) {
                        return;
                    }
                    if (!Objects.equals(combo.getProperties().get(EXPECTED_ITEM_PROPERTY), expected)) {
                        return;
                    }
                    if (expected == EXPECT_NONE) {
                        if (combo.getEditor().getText() != null && !combo.getEditor().getText().isBlank()) {
                            return;
                        }
                        enforceExpected(combo, EXPECT_NONE, "", 0);
                        return;
                    }
                    if (expected instanceof ColorDto color
                            && color.code().equals(combo.getEditor().getText())
                            && !Objects.equals(combo.getValue(), color)) {
                        enforceExpected(combo, color, text, caret);
                    }
                });
    }

    private static void forgetExpectedIfUserEdited(ComboBox<ColorDto> combo, String newText) {
        Object expected = combo.getProperties().get(EXPECTED_ITEM_PROPERTY);
        if (expected == EXPECT_NONE) {
            combo.getProperties().remove(EXPECTED_ITEM_PROPERTY);
            return;
        }
        if (expected instanceof ColorDto color && !Objects.equals(color.code(), newText)) {
            combo.getProperties().remove(EXPECTED_ITEM_PROPERTY);
        }
    }

    private static boolean isEchoOfUnexpectedRow(ComboBox<ColorDto> combo, ColorDto selected) {
        Object expected = combo.getProperties().get(EXPECTED_ITEM_PROPERTY);
        if (expected == EXPECT_NONE) {
            return true;
        }
        return expected instanceof ColorDto color && !color.equals(selected);
    }

    private static void restoreExpected(ComboBox<ColorDto> combo, FilteredList<ColorDto> filtered) {
        Object expected = combo.getProperties().get(EXPECTED_ITEM_PROPERTY);
        if (expected == EXPECT_NONE) {
            clearEditorValue(combo, filtered);
            return;
        }
        if (expected instanceof ColorDto color) {
            combo.getProperties().put(REFLOW_PROPERTY, Boolean.TRUE);
            try {
                enforceExpected(combo, color, color.code(), color.code().length());
            } finally {
                combo.getProperties().remove(REFLOW_PROPERTY);
            }
        }
    }

    private static void showEditorText(javafx.scene.control.TextField editor, String text, int caret) {
        String value = text == null ? "" : text;
        if (!Objects.equals(editor.getText(), value)) {
            editor.setText(value);
        }
        int target = Math.max(0, Math.min(caret, value.length()));
        placeCaret(editor, target);
        Platform.runLater(
                () -> {
                    if (!Objects.equals(editor.getText(), value)) {
                        return;
                    }
                    int caretNow = editor.getCaretPosition();
                    int anchorNow = editor.getAnchor();
                    if (anchorNow != caretNow) {
                        placeCaret(editor, caretNow);
                        return;
                    }
                    if (caretNow == target) {
                        placeCaret(editor, target);
                    }
                });
    }

    private static void placeCaret(javafx.scene.control.TextField editor, int caret) {
        int length = editor.getLength();
        int target = Math.max(0, Math.min(caret, length));
        if (length > 0 && editor.getCaretPosition() == target && editor.getAnchor() == target) {
            editor.positionCaret(target == 0 ? 1 : target - 1);
        }
        editor.positionCaret(target);
    }

    private static ColorDto currentColor(ComboBox<ColorDto> combo) {
        ColorDto selected = combo.getSelectionModel().getSelectedItem();
        if (selected != null) {
            return selected;
        }
        return combo.getValue();
    }

    private static boolean containsColor(ComboBox<ColorDto> combo, ColorDto color) {
        if (combo.getItems() instanceof FilteredList<?> filtered) {
            for (Object item : filtered.getSource()) {
                if (color.equals(item)) {
                    return true;
                }
            }
            return false;
        }
        return combo.getItems().contains(color);
    }

    private static ColorDto colorFromTarget(EventTarget target) {
        Node node = target instanceof Node value ? value : null;
        while (node != null) {
            if (node instanceof ListCell<?> cell && cell.getItem() instanceof ColorDto color && !cell.isEmpty()) {
                return color;
            }
            node = node.getParent();
        }
        return null;
    }

    private static boolean isFinalizing(ComboBox<ColorDto> combo) {
        return Boolean.TRUE.equals(combo.getProperties().get(FINALIZING_PROPERTY));
    }

    private static boolean isReflow(ComboBox<ColorDto> combo) {
        return Boolean.TRUE.equals(combo.getProperties().get(REFLOW_PROPERTY));
    }

    public static Callback<TableColumn<ColorResolutionRow, String>, TableCell<ColorResolutionRow, String>> colorCellFactory(
            ColorResolutionDialogViewModel viewModel, Side side, Runnable onError) {
        return column -> new CatalogColorTableCell(viewModel, side, onError);
    }

    private static final class CatalogColorTableCell extends TableCell<ColorResolutionRow, String> {

        private final ColorResolutionDialogViewModel viewModel;
        private final Side side;
        private final Runnable onError;
        private ComboBox<ColorDto> combo;
        private boolean commitInProgress;

        private CatalogColorTableCell(
                ColorResolutionDialogViewModel viewModel, Side side, Runnable onError) {
            this.viewModel = viewModel;
            this.side = side;
            this.onError = onError;
        }

        @Override
        public void startEdit() {
            if (!isEditable() || !isEditing()) {
                return;
            }
            super.startEdit();
            ColorResolutionRow row = getTableRow() == null ? null : getTableRow().getItem();
            if (row == null) {
                cancelEdit();
                return;
            }
            combo = createSearchableColorCombo(viewModel.session().activeColors());
            UUID initialId =
                    side == Side.INSIDE
                            ? draftOrCatalogInside(row)
                            : draftOrCatalogOutside(row);
            if (initialId != null) {
                selectColor(combo, initialId);
            }
            combo.setOnAction(event -> commitFromCombo(row));
            combo.addEventHandler(
                    ComboBox.ON_HIDDEN,
                    event ->
                            Platform.runLater(
                                    () -> {
                                        if (combo != null && isEditing()) {
                                            commitFromCombo(row);
                                        }
                                    }));
            combo.setOnKeyReleased(
                    event -> {
                        if (event.getCode() == KeyCode.ESCAPE) {
                            viewModel.cancelDraft(row.id());
                            cancelEdit();
                            return;
                        }
                        if (event.getCode() == KeyCode.ENTER) {
                            commitFromCombo(row);
                        }
                    });
            setText(null);
            setGraphic(combo);
            combo.requestFocus();
        }

        {
            setOnMouseClicked(
                    event -> {
                        if (event.getClickCount() == 2 && !isEmpty() && !isEditing()) {
                            javafx.application.Platform.runLater(this::startEdit);
                        }
                    });
        }

        @Override
        public void cancelEdit() {
            if (combo != null && combo.isShowing()) {
                return;
            }
            ColorResolutionRow row = getTableRow() == null ? null : getTableRow().getItem();
            if (row != null) {
                viewModel.cancelDraft(row.id());
            }
            super.cancelEdit();
            cleanupAfterEdit();
        }

        @Override
        public void commitEdit(String newValue) {
            super.commitEdit(newValue);
            cleanupAfterEdit();
        }

        @Override
        protected void updateItem(String item, boolean empty) {
            super.updateItem(item, empty);
            if (empty || getTableRow() == null || getTableRow().getItem() == null) {
                setText(null);
                setGraphic(null);
                return;
            }
            if (isEditing()) {
                return;
            }
            ColorResolutionRow row = getTableRow().getItem();
            String display = side == Side.INSIDE ? viewModel.insideDisplay(row) : viewModel.outsideDisplay(row);
            setText(display);
            setGraphic(null);
        }

        private void commitFromCombo(ColorResolutionRow row) {
            if (commitInProgress) {
                return;
            }
            commitInProgress = true;
            try {
                ColorDto selected = resolveComboSelection(combo);
                if (selected == null) {
                    viewModel.cancelDraft(row.id());
                    cancelEdit();
                    return;
                }
                try {
                    if (side == Side.INSIDE) {
                        viewModel.applyInsideColor(row.id(), selected.id());
                    } else {
                        viewModel.applyOutsideColor(row.id(), selected.id());
                    }
                    commitEdit(selected.code());
                } catch (RuntimeException ex) {
                    viewModel.cancelDraft(row.id());
                    if (onError != null) {
                        onError.run();
                    }
                    cancelEdit();
                }
            } finally {
                commitInProgress = false;
            }
        }

        private void cleanupAfterEdit() {
            combo = null;
            setGraphic(null);
            ColorResolutionRow row = getTableRow() == null ? null : getTableRow().getItem();
            if (row != null) {
                String display = side == Side.INSIDE ? viewModel.insideDisplay(row) : viewModel.outsideDisplay(row);
                setText(display);
            }
        }

        private UUID draftOrCatalogInside(ColorResolutionRow row) {
            UUID draft = viewModel.draftInsideId(row.id());
            if (draft != null) {
                return draft;
            }
            return row.catalogPair() == null ? null : row.catalogPair().insideColorId();
        }

        private UUID draftOrCatalogOutside(ColorResolutionRow row) {
            UUID draft = viewModel.draftOutsideId(row.id());
            if (draft != null) {
                return draft;
            }
            return row.catalogPair() == null ? null : row.catalogPair().outsideColorId();
        }

        private static void selectColor(ComboBox<ColorDto> combo, UUID colorId) {
            ObservableList<ColorDto> items = combo.getItems();
            int sourceSize =
                    items instanceof FilteredList<?> filtered
                            ? filtered.getSource().size()
                            : items.size();
            for (int i = 0; i < sourceSize; i++) {
                ColorDto color =
                        items instanceof FilteredList<?> filtered
                                ? (ColorDto) filtered.getSource().get(i)
                                : items.get(i);
                if (color.id().equals(colorId)) {
                    combo.getSelectionModel().select(color);
                    combo.setValue(color);
                    showEditorText(combo.getEditor(), color.code(), color.code().length());
                    return;
                }
            }
        }
    }
}