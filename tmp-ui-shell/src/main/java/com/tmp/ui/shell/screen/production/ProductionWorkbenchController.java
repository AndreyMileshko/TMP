package com.tmp.ui.shell.screen.production;

import com.tmp.order.api.OrderId;
import com.tmp.production.api.ProductionApplicationApi.MaterialRequirementLineProductionStockView;
import com.tmp.production.api.ProductionApplicationApi.MaterialRequirementView;
import com.tmp.production.api.ProductionApplicationApi.QuantityModeView;
import com.tmp.production.api.ProductionApplicationApi.SubmitMaterialRequirementResultView;
import com.tmp.ui.shell.navigation.ViewModelAware;
import com.tmp.ui.shell.order.worklist.OperationalStatusIndicator;
import com.tmp.ui.shell.order.worklist.OrderListPeriod;
import com.tmp.ui.shell.theme.TmpTheme;
import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.io.File;
import java.time.Clock;
import java.time.ZoneId;
import java.util.function.Function;
import java.util.function.Supplier;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.MenuButton;
import javafx.scene.control.MenuItem;
import javafx.scene.control.RadioButton;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeTableCell;
import javafx.scene.control.TreeTableColumn;
import javafx.scene.control.TreeTableRow;
import javafx.scene.control.TreeTableView;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Window;
import javafx.util.StringConverter;

/**
 * Production workbench FXML controller. LEVEL 1 Order→Item tree; LEVEL 2 Order Card. Confirmation
 * dialogs live here; no business logic.
 */
@SuppressFBWarnings(
        value = {"EI_EXPOSE_REP", "EI_EXPOSE_REP2", "URF_UNREAD_FIELD"},
        justification = "JavaFX Controller retains ViewModel for FXML wiring")
public final class ProductionWorkbenchController
        implements ViewModelAware<ProductionWorkbenchViewModel> {

    @FXML
    private Label titleLabel;

    @FXML
    private Label emptyStateLabel;

    @FXML
    private Label statusMessageLabel;

    @FXML
    private Label errorMessageLabel;

    @FXML
    private Label loadingLabel;

    @FXML
    private Label selectionCountLabel;

    @FXML
    private Button requestMaterialsButton;

    @FXML
    private Button materialDraftsButton;

    @FXML
    private Button releaseButton;

    @FXML
    private VBox treePane;

    @FXML
    private VBox detailPane;

    @FXML
    private TextField searchField;

    @FXML
    private ComboBox<ProductionTreeStatusFilter> statusFilterCombo;

    @FXML
    private ComboBox<OrderListPeriod.Preset> periodPresetCombo;

    @FXML
    private Label periodFromCaption;

    @FXML
    private DatePicker periodFromPicker;

    @FXML
    private Label periodToCaption;

    @FXML
    private DatePicker periodToPicker;

    @FXML
    private Button refreshButton;

    @FXML
    private TabPane orderCardTabs;

    @FXML
    private Tab overviewTab;

    @FXML
    private Tab positionsTab;

    @FXML
    private Tab consumedMaterialsTab;

    @FXML
    private TableView<ConsumedMaterialRow> consumedMaterialsTable;

    @FXML
    private TableColumn<ConsumedMaterialRow, String> consumedArticleColumn;

    @FXML
    private TableColumn<ConsumedMaterialRow, String> consumedNameColumn;

    @FXML
    private TableColumn<ConsumedMaterialRow, String> consumedColorColumn;

    @FXML
    private TableColumn<ConsumedMaterialRow, String> consumedUnitColumn;

    @FXML
    private TableColumn<ConsumedMaterialRow, String> consumedQuantityColumn;

    @FXML
    private Button exportConsumedMaterialsButton;

    private Supplier<File> consumedMaterialsExportFileChooserOpener;
    private Clock consumedMaterialsExportClock = Clock.systemDefaultZone();
    private ZoneId consumedMaterialsExportZoneId = ZoneId.systemDefault();

    @FXML
    private TreeTableView<ProductionTreeNode> productionTree;

    @FXML
    private TreeTableColumn<ProductionTreeNode, Boolean> treeSelectedColumn;

    @FXML
    private TreeTableColumn<ProductionTreeNode, String> treeIdentityColumn;

    @FXML
    private TreeTableColumn<ProductionTreeNode, String> treeSecondaryColumn;

    @FXML
    private TreeTableColumn<ProductionTreeNode, String> treeQuantityColumn;

    @FXML
    private TreeTableColumn<ProductionTreeNode, String> treeStatusColumn;

    @FXML
    private TreeTableColumn<ProductionTreeNode, String> treeReleasedColumn;

    @FXML
    private TreeTableColumn<ProductionTreeNode, String> treeRemainingColumn;

    @FXML
    private TreeTableColumn<ProductionTreeNode, String> treeMaterialRequestsColumn;

    @FXML
    private Button backToTreeButton;

    @FXML
    private MenuButton actionsMenuButton;

    @FXML
    private MenuItem actionsRefreshMenuItem;

    @FXML
    private SeparatorMenuItem actionsCancelSeparator;

    @FXML
    private MenuItem actionsCancelMenuItem;

    @FXML
    private Label orderTitleLabel;

    @FXML
    private Label customerLabel;

    @FXML
    private Label siteLabel;

    @FXML
    private Label statusLabel;

    @FXML
    private Label progressLabel;

    @FXML
    private Button acceptButton;

    @FXML
    private ToggleGroup quantityModeGroup;

    @FXML
    private RadioButton standardModeRadio;

    @FXML
    private RadioButton flexibleModeRadio;

    @FXML
    private Label quantityModeHintLabel;

    @FXML
    private Button saveQuantityModeButton;

    @FXML
    private VBox materialsBlock;

    @FXML
    private Label materialsSummaryLabel;

    @FXML
    private Label materialsDetailLabel;

    @FXML
    private Button materialsDetailsButton;

    @FXML
    private VBox historyBlock;

    @FXML
    private Label historyEmptyLabel;

    @FXML
    private VBox historyLatestPane;

    @FXML
    private Label historyLatestAtLabel;

    @FXML
    private Label historyLatestOperationLabel;

    @FXML
    private Button historyDetailsButton;

    @FXML
    private TableView<ProductionItemRow> itemsTable;

    @FXML
    private TableColumn<ProductionItemRow, String> itemPositionColumn;

    @FXML
    private TableColumn<ProductionItemRow, String> itemProductColumn;

    @FXML
    private TableColumn<ProductionItemRow, String> itemQuantityColumn;

    @FXML
    private TableColumn<ProductionItemRow, String> itemStatusColumn;

    @FXML
    private TableColumn<ProductionItemRow, String> itemReleasedColumn;

    @FXML
    private TableColumn<ProductionItemRow, String> itemRemainingColumn;

    private ProductionWorkbenchViewModel viewModel;

    private final TreeItem<ProductionTreeNode> treeRoot = new TreeItem<>();
    private final Map<UUID, TreeItem<ProductionTreeNode>> orderTreeItems = new HashMap<>();
    private boolean rebuildingTree;
    private boolean suppressingModeUi;

    @Override
    public void setViewModel(ProductionWorkbenchViewModel viewModel) {
        this.viewModel = viewModel;
        viewModel.ensurePreferencesLoaded();
        bind();
        viewModel.loadTree();
    }

    private void bind() {
        titleLabel.setText("Производство");
        emptyStateLabel.textProperty().bind(viewModel.emptyStateMessageProperty());
        statusMessageLabel.textProperty().bind(viewModel.statusMessageProperty());
        errorMessageLabel.textProperty().bind(viewModel.errorMessageProperty());
        loadingLabel.visibleProperty().bind(viewModel.loadingProperty());
        selectionCountLabel.textProperty().bind(viewModel.selectionCountLabelProperty());

        treePane.visibleProperty().bind(viewModel.treeVisibleProperty());
        treePane.managedProperty().bind(viewModel.treeVisibleProperty());
        detailPane.visibleProperty().bind(viewModel.detailVisibleProperty());
        detailPane.managedProperty().bind(viewModel.detailVisibleProperty());

        orderTitleLabel.textProperty().bind(viewModel.orderTitleProperty());
        customerLabel.textProperty().bind(viewModel.customerLabelProperty());
        siteLabel.textProperty().bind(viewModel.siteLabelProperty());
        statusLabel.textProperty().bind(viewModel.statusLabelProperty());
        progressLabel.textProperty().bind(viewModel.progressLabelProperty());
        quantityModeHintLabel.textProperty().bind(viewModel.quantityModeHintProperty());

        searchField.textProperty().bindBidirectional(viewModel.searchTextProperty());

        statusFilterCombo.setItems(
                FXCollections.observableArrayList(ProductionTreeStatusFilter.values()));
        statusFilterCombo.setConverter(
                new StringConverter<>() {
                    @Override
                    public String toString(ProductionTreeStatusFilter value) {
                        return value == null ? "" : value.caption();
                    }

                    @Override
                    public ProductionTreeStatusFilter fromString(String string) {
                        return ProductionTreeStatusFilter.IN_PROGRESS;
                    }
                });
        statusFilterCombo.valueProperty().bindBidirectional(viewModel.statusFilterProperty());

        periodPresetCombo.setItems(
                FXCollections.observableArrayList(
                        OrderListPeriod.Preset.TODAY,
                        OrderListPeriod.Preset.LAST_7_DAYS,
                        OrderListPeriod.Preset.LAST_30_DAYS,
                        OrderListPeriod.Preset.CURRENT_MONTH,
                        OrderListPeriod.Preset.ALL_PERIOD,
                        OrderListPeriod.Preset.CUSTOM));
        periodPresetCombo.setConverter(
                new StringConverter<>() {
                    @Override
                    public String toString(OrderListPeriod.Preset value) {
                        if (value == null) {
                            return "";
                        }
                        return switch (value) {
                            case TODAY -> "Сегодня";
                            case LAST_7_DAYS -> "7 дней";
                            case LAST_30_DAYS -> "30 дней";
                            case CURRENT_MONTH -> "Текущий месяц";
                            case ALL_PERIOD -> "Весь период";
                            case CUSTOM -> "Произвольный период…";
                        };
                    }

                    @Override
                    public OrderListPeriod.Preset fromString(String string) {
                        return OrderListPeriod.Preset.LAST_30_DAYS;
                    }
                });
        periodPresetCombo.valueProperty().bindBidirectional(viewModel.periodPresetProperty());
        periodFromPicker.valueProperty().bindBidirectional(viewModel.customFromProperty());
        periodToPicker.valueProperty().bindBidirectional(viewModel.customToProperty());
        periodPresetCombo
                .valueProperty()
                .addListener((obs, oldValue, newValue) -> updateCustomPeriodVisibility(newValue));
        updateCustomPeriodVisibility(viewModel.periodPresetProperty().get());

        refreshButton.setOnAction(e -> viewModel.refresh());
        backToTreeButton.setOnAction(
                e -> {
                    if (orderCardTabs != null && overviewTab != null) {
                        orderCardTabs.getSelectionModel().select(overviewTab);
                    }
                    viewModel.backToTree();
                });
        actionsRefreshMenuItem.setOnAction(e -> viewModel.refresh());
        actionsCancelMenuItem.setOnAction(e -> confirmCancelProduction());
        actionsCancelMenuItem.visibleProperty().bind(viewModel.canCancelProperty());
        actionsCancelSeparator.visibleProperty().bind(viewModel.canCancelProperty());
        actionsMenuButton.disableProperty().bind(viewModel.loadingProperty());

        requestMaterialsButton.visibleProperty().bind(viewModel.canRequestMaterialsProperty());
        requestMaterialsButton.managedProperty().bind(viewModel.canRequestMaterialsProperty());
        requestMaterialsButton
                .disableProperty()
                .bind(
                        viewModel
                                .requestMaterialsEnabledProperty()
                                .not()
                                .or(viewModel.loadingProperty()));
        requestMaterialsButton.setOnAction(e -> startMaterialRequest());

        materialDraftsButton.visibleProperty().bind(viewModel.canOpenMaterialDraftsProperty());
        materialDraftsButton.managedProperty().bind(viewModel.canOpenMaterialDraftsProperty());
        materialDraftsButton.disableProperty().bind(viewModel.loadingProperty());
        materialDraftsButton.setOnAction(e -> openMaterialDrafts());

        releaseButton.visibleProperty().bind(viewModel.canReleaseProperty());
        releaseButton.managedProperty().bind(viewModel.canReleaseProperty());
        releaseButton
                .disableProperty()
                .bind(
                        viewModel
                                .releaseEnabledProperty()
                                .not()
                                .or(viewModel.loadingProperty()));
        releaseButton.setOnAction(e -> startRelease());

        acceptButton
                .disableProperty()
                .bind(viewModel.canAcceptProperty().not().or(viewModel.loadingProperty()));
        acceptButton.visibleProperty().bind(viewModel.canAcceptProperty());
        acceptButton.managedProperty().bind(viewModel.canAcceptProperty());
        acceptButton.setOnAction(e -> confirmAccept());

        bindQuantityModeControls();
        bindHistoryBlock();
        bindProductionTree();
        bindItemsTable();
        bindConsumedMaterialsTable();
        wireConsumedMaterialsExport();
    }

    private void bindHistoryBlock() {
        historyEmptyLabel.visibleProperty().bind(viewModel.historyEmptyProperty());
        historyEmptyLabel.managedProperty().bind(viewModel.historyEmptyProperty());
        historyLatestPane.visibleProperty().bind(viewModel.historyDetailsVisibleProperty());
        historyLatestPane.managedProperty().bind(viewModel.historyDetailsVisibleProperty());
        historyLatestAtLabel.textProperty().bind(viewModel.historyLatestAtProperty());
        historyLatestOperationLabel
                .textProperty()
                .bind(viewModel.historyLatestOperationProperty());
        historyDetailsButton.disableProperty().bind(viewModel.loadingProperty());
        historyDetailsButton.setOnAction(e -> showHistoryDetails());
    }

    private void bindQuantityModeControls() {
        standardModeRadio
                .disableProperty()
                .bind(
                        viewModel
                                .canEditQuantityModeProperty()
                                .not()
                                .or(viewModel.loadingProperty()));
        flexibleModeRadio
                .disableProperty()
                .bind(
                        viewModel
                                .canEditQuantityModeProperty()
                                .not()
                                .or(viewModel.loadingProperty()));
        saveQuantityModeButton
                .disableProperty()
                .bind(
                        viewModel
                                .quantityModeDirtyProperty()
                                .not()
                                .or(viewModel.canEditQuantityModeProperty().not())
                                .or(viewModel.loadingProperty()));
        saveQuantityModeButton.visibleProperty().bind(viewModel.canEditQuantityModeProperty());
        saveQuantityModeButton.managedProperty().bind(viewModel.canEditQuantityModeProperty());
        saveQuantityModeButton.setOnAction(e -> viewModel.saveQuantityMode());

        materialsSummaryLabel.textProperty().bind(viewModel.materialsSummaryProperty());
        materialsDetailLabel.textProperty().bind(viewModel.materialsDetailProperty());
        materialsDetailLabel.visibleProperty().bind(viewModel.materialsDetailProperty().isNotEmpty());
        materialsDetailLabel.managedProperty().bind(materialsDetailLabel.visibleProperty());
        materialsDetailsButton.visibleProperty().bind(viewModel.materialsDetailsVisibleProperty());
        materialsDetailsButton.managedProperty().bind(viewModel.materialsDetailsVisibleProperty());
        materialsDetailsButton.setOnAction(e -> showMaterialReadinessDetails());

        standardModeRadio.setOnAction(
                e -> {
                    if (!suppressingModeUi) {
                        viewModel.selectQuantityMode(QuantityModeView.STANDARD);
                    }
                });
        flexibleModeRadio.setOnAction(
                e -> {
                    if (!suppressingModeUi) {
                        viewModel.selectQuantityMode(QuantityModeView.FLEXIBLE);
                    }
                });

        viewModel
                .selectedQuantityModeProperty()
                .addListener((obs, oldValue, newValue) -> syncModeRadios(newValue));
        syncModeRadios(viewModel.selectedQuantityModeProperty().get());
    }

    private void syncModeRadios(QuantityModeView mode) {
        suppressingModeUi = true;
        try {
            if (mode == QuantityModeView.FLEXIBLE) {
                flexibleModeRadio.setSelected(true);
            } else {
                standardModeRadio.setSelected(true);
            }
        } finally {
            suppressingModeUi = false;
        }
    }

    private void bindProductionTree() {
        productionTree.setRoot(treeRoot);
        productionTree.setShowRoot(false);
        productionTree.setColumnResizePolicy(TreeTableView.UNCONSTRAINED_RESIZE_POLICY);
        if (!productionTree.getStyleClass().contains(ProductionWorkbenchVisualStyles.TREE_STYLE)) {
            productionTree.getStyleClass().add(ProductionWorkbenchVisualStyles.TREE_STYLE);
        }
        ensureProductionWorkbenchStylesheet();
        configureTreeColumnWidths();

        treeIdentityColumn.setCellValueFactory(
                c ->
                        new SimpleStringProperty(
                                c.getValue() == null || c.getValue().getValue() == null
                                        ? ""
                                        : c.getValue().getValue().identityLabel()));
        treeSecondaryColumn.setCellValueFactory(
                c ->
                        new SimpleStringProperty(
                                c.getValue() == null || c.getValue().getValue() == null
                                        ? ""
                                        : c.getValue().getValue().secondaryLabel()));
        treeQuantityColumn.setCellValueFactory(
                c ->
                        new SimpleStringProperty(
                                c.getValue() == null || c.getValue().getValue() == null
                                        ? ""
                                        : c.getValue().getValue().quantityLabel()));
        treeStatusColumn.setCellValueFactory(
                c ->
                        new SimpleStringProperty(
                                c.getValue() == null || c.getValue().getValue() == null
                                        ? ""
                                        : c.getValue().getValue().statusLabel()));
        treeReleasedColumn.setCellValueFactory(
                c ->
                        new SimpleStringProperty(
                                c.getValue() == null || c.getValue().getValue() == null
                                        ? ""
                                        : c.getValue().getValue().releasedLabel()));
        treeRemainingColumn.setCellValueFactory(
                c ->
                        new SimpleStringProperty(
                                c.getValue() == null || c.getValue().getValue() == null
                                        ? ""
                                        : c.getValue().getValue().remainingLabel()));
        treeMaterialRequestsColumn.setCellValueFactory(
                c ->
                        new SimpleStringProperty(
                                c.getValue() == null || c.getValue().getValue() == null
                                        ? ""
                                        : c.getValue().getValue().materialRequestsLabel()));

        treeSelectedColumn.setSortable(false);
        treeSelectedColumn.setReorderable(false);
        treeSelectedColumn.setCellFactory(col -> new SelectionCheckCell());
        treeIdentityColumn.setCellFactory(col -> tooltipTreeCell(ProductionTreeNode::identityLabel));
        treeSecondaryColumn.setCellFactory(
                col -> tooltipTreeCell(ProductionTreeNode::secondaryLabel));
        treeQuantityColumn.setCellFactory(col -> plainTreeCell(ProductionTreeNode::quantityLabel));
        treeStatusColumn.setCellFactory(col -> statusTreeCell());
        treeReleasedColumn.setCellFactory(col -> plainTreeCell(ProductionTreeNode::releasedLabel));
        treeRemainingColumn.setCellFactory(col -> plainTreeCell(ProductionTreeNode::remainingLabel));
        treeMaterialRequestsColumn.setCellFactory(col -> materialRequestsCoverageTreeCell());

        productionTree.setRowFactory(
                table -> {
                    TreeTableRow<ProductionTreeNode> row =
                            new TreeTableRow<>() {
                                @Override
                                protected void updateItem(ProductionTreeNode item, boolean empty) {
                                    super.updateItem(item, empty);
                                    ProductionWorkbenchVisualStyles.clearRowStyleClasses(this);
                                    if (empty || item == null) {
                                        return;
                                    }
                                    getStyleClass()
                                            .add(
                                                    ProductionWorkbenchVisualStyles.rowStyleClass(
                                                            item));
                                }
                            };
                    row.addEventFilter(
                            MouseEvent.MOUSE_CLICKED,
                            event -> {
                                if (event.getButton() != MouseButton.PRIMARY
                                        || event.getClickCount() != 2
                                        || row.isEmpty()
                                        || row.getItem() == null) {
                                    return;
                                }
                                ProductionTreeNode node = row.getItem();
                                if (node.isOrder()) {
                                    viewModel.openOrderDetail(OrderId.of(node.sourceOrderId()));
                                    event.consume();
                                }
                            });
                    return row;
                });

        viewModel
                .visibleTreeProperty()
                .addListener((obs, oldValue, newValue) -> rebuildTree(newValue));
        viewModel
                .selectionModel()
                .revisionProperty()
                .addListener((obs, oldValue, newValue) -> productionTree.refresh());

        rebuildTree(viewModel.visibleTreeProperty().get());
    }

    /**
     * UNCONSTRAINED fixed prefs for non-flex columns; leftover viewport width goes to «Изделие /
     * Заказчик» (Warehouse Stocks name-column pattern). Avoids FLEX_LAST stretching «Осталось».
     */
    private void configureTreeColumnWidths() {
        treeSelectedColumn.setMinWidth(ProductionWorkbenchVisualStyles.COL_CHECKBOX_MIN);
        treeSelectedColumn.setPrefWidth(ProductionWorkbenchVisualStyles.COL_CHECKBOX_PREF);
        treeSelectedColumn.setMaxWidth(ProductionWorkbenchVisualStyles.COL_CHECKBOX_MAX);

        treeIdentityColumn.setMinWidth(ProductionWorkbenchVisualStyles.COL_IDENTITY_MIN);
        treeIdentityColumn.setPrefWidth(ProductionWorkbenchVisualStyles.COL_IDENTITY_PREF);
        treeIdentityColumn.setMaxWidth(ProductionWorkbenchVisualStyles.COL_IDENTITY_MAX);

        treeSecondaryColumn.setMinWidth(ProductionWorkbenchVisualStyles.COL_SECONDARY_MIN);
        treeSecondaryColumn.setPrefWidth(ProductionWorkbenchVisualStyles.COL_SECONDARY_MIN);

        treeQuantityColumn.setMinWidth(ProductionWorkbenchVisualStyles.COL_QUANTITY_MIN);
        treeQuantityColumn.setPrefWidth(ProductionWorkbenchVisualStyles.COL_QUANTITY_PREF);
        treeQuantityColumn.setMaxWidth(ProductionWorkbenchVisualStyles.COL_QUANTITY_MAX);

        treeStatusColumn.setMinWidth(ProductionWorkbenchVisualStyles.COL_STATUS_MIN);
        treeStatusColumn.setPrefWidth(ProductionWorkbenchVisualStyles.COL_STATUS_PREF);
        treeStatusColumn.setMaxWidth(ProductionWorkbenchVisualStyles.COL_STATUS_MAX);

        treeReleasedColumn.setMinWidth(ProductionWorkbenchVisualStyles.COL_RELEASED_MIN);
        treeReleasedColumn.setPrefWidth(ProductionWorkbenchVisualStyles.COL_RELEASED_PREF);
        treeReleasedColumn.setMaxWidth(ProductionWorkbenchVisualStyles.COL_RELEASED_MAX);

        treeRemainingColumn.setMinWidth(ProductionWorkbenchVisualStyles.COL_REMAINING_MIN);
        treeRemainingColumn.setPrefWidth(ProductionWorkbenchVisualStyles.COL_REMAINING_PREF);
        treeRemainingColumn.setMaxWidth(ProductionWorkbenchVisualStyles.COL_REMAINING_MAX);

        treeMaterialRequestsColumn.setMinWidth(
                ProductionWorkbenchVisualStyles.COL_MATERIAL_REQUESTS_MIN);
        treeMaterialRequestsColumn.setPrefWidth(
                ProductionWorkbenchVisualStyles.COL_MATERIAL_REQUESTS_PREF);
        treeMaterialRequestsColumn.setMaxWidth(
                ProductionWorkbenchVisualStyles.COL_MATERIAL_REQUESTS_MAX);

        Runnable redistribute = this::redistributeSecondaryColumnWidth;
        productionTree.widthProperty().addListener((obs, oldWidth, newWidth) -> redistribute.run());
        Platform.runLater(redistribute);
    }

    private void redistributeSecondaryColumnWidth() {
        double tableWidth = productionTree.getWidth();
        if (tableWidth <= 0) {
            return;
        }
        double fixed =
                treeSelectedColumn.getPrefWidth()
                        + treeIdentityColumn.getPrefWidth()
                        + treeQuantityColumn.getPrefWidth()
                        + treeStatusColumn.getPrefWidth()
                        + treeReleasedColumn.getPrefWidth()
                        + treeRemainingColumn.getPrefWidth()
                        + treeMaterialRequestsColumn.getPrefWidth();
        double next =
                ProductionWorkbenchVisualStyles.secondaryFlexPrefWidth(tableWidth, fixed);
        if (Math.abs(treeSecondaryColumn.getPrefWidth() - next) > 0.5) {
            treeSecondaryColumn.setPrefWidth(next);
        }
    }

    private void ensureProductionWorkbenchStylesheet() {
        var resource =
                ProductionWorkbenchController.class
                        .getClassLoader()
                        .getResource(ProductionWorkbenchVisualStyles.STYLESHEET);
        if (resource == null) {
            return;
        }
        String url = resource.toExternalForm();
        if (!productionTree.getStylesheets().contains(url)) {
            productionTree.getStylesheets().add(url);
        }
        if (titleLabel.getScene() != null) {
            TmpTheme.addStylesheet(titleLabel.getScene(), ProductionWorkbenchVisualStyles.STYLESHEET);
        }
    }

    private TreeTableCell<ProductionTreeNode, String> tooltipTreeCell(
            Function<ProductionTreeNode, String> value) {
        return new TreeTableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || getTreeTableRow() == null || getTreeTableRow().getItem() == null) {
                    setText(null);
                    setTooltip(null);
                    return;
                }
                String text = value.apply(getTreeTableRow().getItem());
                setText(text);
                setTooltip(ProductionTableCells.fullTextTooltip(text));
            }
        };
    }

    private TreeTableCell<ProductionTreeNode, String> materialRequestsCoverageTreeCell() {
        return new TreeTableCell<>() {
            private final Label multiLine = new Label();

            {
                multiLine.setWrapText(true);
                multiLine
                        .getStyleClass()
                        .add(ProductionWorkbenchVisualStyles.MATERIAL_REQUESTS_MULTILINE);
            }

            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || getTreeTableRow() == null || getTreeTableRow().getItem() == null) {
                    setText(null);
                    setGraphic(null);
                    setTooltip(null);
                    if (getTreeTableRow() != null) {
                        getTreeTableRow().setPrefHeight(Region.USE_COMPUTED_SIZE);
                    }
                    return;
                }
                String text = getTreeTableRow().getItem().materialRequestsLabel();
                boolean twoLine = text != null && text.indexOf('\n') >= 0;
                if (twoLine) {
                    multiLine.setText(text);
                    setText(null);
                    setGraphic(multiLine);
                    getTreeTableRow().setPrefHeight(44);
                } else {
                    setGraphic(null);
                    setText(text);
                    getTreeTableRow().setPrefHeight(Region.USE_COMPUTED_SIZE);
                }
                setTooltip(
                        ProductionTableCells.fullTextTooltip(
                                MaterialRequestCoverageLabels.tooltipFor(text)));
            }
        };
    }

    private TreeTableCell<ProductionTreeNode, String> plainTreeCell(
            Function<ProductionTreeNode, String> value) {
        return new TreeTableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || getTreeTableRow() == null || getTreeTableRow().getItem() == null) {
                    setText(null);
                    setTooltip(null);
                    return;
                }
                setText(value.apply(getTreeTableRow().getItem()));
                setTooltip(null);
            }
        };
    }

    private TreeTableCell<ProductionTreeNode, String> statusTreeCell() {
        return new TreeTableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || getTreeTableRow() == null || getTreeTableRow().getItem() == null) {
                    setText(null);
                    setGraphic(null);
                    setTooltip(null);
                    return;
                }
                ProductionTreeNode node = getTreeTableRow().getItem();
                String caption = node.statusLabel();
                setText(null);
                setGraphic(
                        OperationalStatusIndicator.create(
                                caption,
                                ProductionWorkbenchVisualStyles.statusDotStyleClass(node)));
                setTooltip(ProductionTableCells.fullTextTooltip(caption));
                setAlignment(Pos.CENTER_LEFT);
            }
        };
    }

    private void rebuildTree(List<ProductionWorkbenchViewModel.TreeOrderModel> models) {
        rebuildingTree = true;
        try {
            orderTreeItems.clear();
            treeRoot.getChildren().clear();
            if (models == null) {
                return;
            }
            for (ProductionWorkbenchViewModel.TreeOrderModel model : models) {
                TreeItem<ProductionTreeNode> orderItem = new TreeItem<>(model.orderNode());
                orderItem.setExpanded(model.expanded());
                for (ProductionTreeNode itemNode : model.items()) {
                    orderItem.getChildren().add(new TreeItem<>(itemNode));
                }
                orderItem
                        .expandedProperty()
                        .addListener(
                                (obs, wasExpanded, expanded) -> {
                                    if (rebuildingTree) {
                                        return;
                                    }
                                    viewModel.setOrderExpanded(
                                            model.orderNode().sourceOrderId(), expanded);
                                });
                orderTreeItems.put(model.orderNode().sourceOrderId(), orderItem);
                treeRoot.getChildren().add(orderItem);
            }
        } finally {
            rebuildingTree = false;
        }
    }

    private final class SelectionCheckCell extends TreeTableCell<ProductionTreeNode, Boolean> {
        private final CheckBox checkBox = new CheckBox();

        private SelectionCheckCell() {
            checkBox.addEventFilter(
                    MouseEvent.MOUSE_PRESSED,
                    event -> {
                        event.consume();
                        ProductionTreeNode node =
                                getTreeTableRow() == null ? null : getTreeTableRow().getItem();
                        if (node == null || checkBox.isDisable()) {
                            return;
                        }
                        if (node.isOrder()) {
                            viewModel.toggleOrderSelection(node.sourceOrderId());
                        } else if (node.selectable()) {
                            viewModel.toggleItemSelection(node.itemRef());
                        }
                    });
            checkBox.addEventFilter(MouseEvent.MOUSE_CLICKED, MouseEvent::consume);
        }

        @Override
        protected void updateItem(Boolean item, boolean empty) {
            super.updateItem(item, empty);
            if (empty || getTreeTableRow() == null || getTreeTableRow().getItem() == null) {
                setGraphic(null);
                return;
            }
            ProductionTreeNode node = getTreeTableRow().getItem();
            if (node.isOrder()) {
                checkBox.setAllowIndeterminate(true);
                checkBox.setDisable(!node.selectable());
                ProductionTreeSelectionModel.OrderCheckState state =
                        viewModel
                                .selectionModel()
                                .orderCheckState(node.sourceOrderId(), node.childRefs());
                switch (state) {
                    case CHECKED -> {
                        checkBox.setIndeterminate(false);
                        checkBox.setSelected(true);
                    }
                    case UNCHECKED -> {
                        checkBox.setIndeterminate(false);
                        checkBox.setSelected(false);
                    }
                    case INDETERMINATE -> checkBox.setIndeterminate(true);
                }
            } else {
                checkBox.setAllowIndeterminate(false);
                checkBox.setIndeterminate(false);
                checkBox.setDisable(!node.selectable());
                checkBox.setSelected(viewModel.selectionModel().isItemSelected(node.itemRef()));
            }
            setGraphic(checkBox);
        }
    }

    private void bindItemsTable() {
        itemsTable.setEditable(false);
        itemsTable.setPlaceholder(new Label("Нет данных"));
        itemPositionColumn.setCellValueFactory(
                c -> new SimpleStringProperty(c.getValue().positionLabel()));
        itemProductColumn.setCellValueFactory(
                c -> new SimpleStringProperty(c.getValue().productLabel()));
        itemQuantityColumn.setCellValueFactory(
                c -> new SimpleStringProperty(c.getValue().quantityLabel()));
        itemStatusColumn.setCellValueFactory(
                c -> new SimpleStringProperty(c.getValue().statusLabel()));
        itemReleasedColumn.setCellValueFactory(
                c -> new SimpleStringProperty(c.getValue().releasedLabel()));
        itemRemainingColumn.setCellValueFactory(
                c -> new SimpleStringProperty(c.getValue().remainingLabel()));
        itemsTable.setItems(viewModel.itemRows());
        viewModel
                .itemRows()
                .addListener(
                        (javafx.collections.ListChangeListener<ProductionItemRow>)
                                change -> updatePositionsTabLabel());
        updatePositionsTabLabel();
        if (orderCardTabs != null && overviewTab != null) {
            orderCardTabs.getSelectionModel().select(overviewTab);
        }
        productionTree.setPlaceholder(new Label("Нет данных"));
    }

    private void bindConsumedMaterialsTable() {
        if (consumedMaterialsTable == null) {
            return;
        }
        consumedMaterialsTable.setEditable(false);
        updateConsumedMaterialsPlaceholder(viewModel.consumedMaterialsPlaceholderProperty().get());
        viewModel
                .consumedMaterialsPlaceholderProperty()
                .addListener(
                        (obs, oldValue, newValue) ->
                                updateConsumedMaterialsPlaceholder(newValue));
        consumedArticleColumn.setCellValueFactory(
                c -> new SimpleStringProperty(c.getValue().articleLabel()));
        consumedNameColumn.setCellValueFactory(
                c -> new SimpleStringProperty(c.getValue().nameLabel()));
        consumedColorColumn.setCellValueFactory(
                c -> new SimpleStringProperty(c.getValue().colorLabel()));
        consumedUnitColumn.setCellValueFactory(
                c -> new SimpleStringProperty(c.getValue().unitOfMeasureLabel()));
        consumedQuantityColumn.setCellValueFactory(
                c -> new SimpleStringProperty(c.getValue().consumedQuantityLabel()));
        consumedMaterialsTable.setItems(viewModel.consumedMaterialRows());
    }

    private void updateConsumedMaterialsPlaceholder(String text) {
        if (consumedMaterialsTable == null) {
            return;
        }
        String message = text == null || text.isBlank() ? "Нет данных" : text;
        consumedMaterialsTable.setPlaceholder(new Label(message));
    }

    private void wireConsumedMaterialsExport() {
        if (exportConsumedMaterialsButton == null || viewModel == null) {
            return;
        }
        exportConsumedMaterialsButton
                .disableProperty()
                .bind(viewModel.consumedMaterialsExportReadyProperty().not());
        exportConsumedMaterialsButton.setOnAction(e -> performConsumedMaterialsExport());
    }

    private void performConsumedMaterialsExport() {
        if (viewModel == null) {
            return;
        }
        if (!viewModel.consumedMaterialsExportReadyProperty().get()) {
            viewModel.publishStatusMessage(ProductionUiErrorMapper.CONSUMED_MATERIALS_EXPORT_NOT_READY);
            return;
        }
        File target =
                consumedMaterialsExportFileChooserOpener != null
                        ? consumedMaterialsExportFileChooserOpener.get()
                        : chooseConsumedMaterialsExportFile();
        if (target == null) {
            return;
        }
        String error =
                viewModel.writeConsumedMaterialsExport(
                        target.toPath(), consumedMaterialsExportClock, consumedMaterialsExportZoneId);
        if (error != null) {
            viewModel.publishStatusMessage(error);
        } else {
            viewModel.publishStatusMessage("");
        }
    }

    private File chooseConsumedMaterialsExportFile() {
        Window owner =
                exportConsumedMaterialsButton != null && exportConsumedMaterialsButton.getScene() != null
                        ? exportConsumedMaterialsButton.getScene().getWindow()
                        : null;
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Сохранить списанные материалы");
        chooser
                .getExtensionFilters()
                .add(new FileChooser.ExtensionFilter("Книга Excel (*.xlsx)", "*.xlsx"));
        chooser.setInitialFileName(viewModel.suggestedConsumedMaterialsExportFileName());
        return chooser.showSaveDialog(owner);
    }

    /** Test hook: replaces native save FileChooser. Cancel is simulated by returning {@code null}. */
    void setConsumedMaterialsExportFileChooserOpenerForTest(Supplier<File> opener) {
        this.consumedMaterialsExportFileChooserOpener = Objects.requireNonNull(opener, "opener");
    }

    void setConsumedMaterialsExportClockForTest(Clock clock, ZoneId zoneId) {
        this.consumedMaterialsExportClock = Objects.requireNonNull(clock, "clock");
        this.consumedMaterialsExportZoneId = Objects.requireNonNull(zoneId, "zoneId");
    }

    private void updatePositionsTabLabel() {
        if (positionsTab == null) {
            return;
        }
        int count = viewModel == null ? 0 : viewModel.itemRows().size();
        positionsTab.setText("Позиции (" + count + ")");
    }

    private void updateCustomPeriodVisibility(OrderListPeriod.Preset preset) {
        boolean custom = preset == OrderListPeriod.Preset.CUSTOM;
        if (periodFromCaption != null) {
            periodFromCaption.setVisible(custom);
            periodFromCaption.setManaged(custom);
        }
        if (periodToCaption != null) {
            periodToCaption.setVisible(custom);
            periodToCaption.setManaged(custom);
        }
        if (periodFromPicker != null) {
            periodFromPicker.setVisible(custom);
            periodFromPicker.setManaged(custom);
        }
        if (periodToPicker != null) {
            periodToPicker.setVisible(custom);
            periodToPicker.setManaged(custom);
        }
    }

    private void confirmAccept() {
        String number = viewModel.currentOrderNumber();
        String orderCaption = number == null || number.isBlank() ? "заказ" : "заказ №" + number;
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        TmpTheme.apply(alert.getDialogPane());
        alert.setTitle("Принять в производство");
        alert.setHeaderText("Принять " + orderCaption + " в производство?");
        alert.setContentText("Будут приняты все активные позиции заказа.");
        Button accept = (Button) alert.getDialogPane().lookupButton(ButtonType.OK);
        if (accept != null) {
            accept.setText("Принять");
        }
        Button cancel = (Button) alert.getDialogPane().lookupButton(ButtonType.CANCEL);
        if (cancel != null) {
            cancel.setText("Отмена");
        }
        alert.showAndWait()
                .filter(response -> response == ButtonType.OK)
                .ifPresent(response -> viewModel.acceptOrder());
    }

    private void confirmCancelProduction() {
        String number = viewModel.currentOrderNumber();
        String orderCaption = number == null || number.isBlank() ? "заказ" : "Заказ №" + number;
        Dialog<ButtonType> dialog = new Dialog<>();
        TmpTheme.apply(dialog.getDialogPane());
        dialog.setTitle("Отменить производство");
        dialog.setHeaderText("ОТМЕНИТЬ ПРОИЗВОДСТВО?");

        Label orderLabel = new Label(orderCaption);
        Label unfinished =
                new Label("Незавершённые изделия будут отменены.");
        Label remaining =
                new Label("Осталось: " + viewModel.currentRemainingQuantity() + " шт.");
        Label released =
                new Label("Уже выпущено: " + viewModel.currentReleasedQuantity() + " шт.");
        Label warehouseNote =
                new Label(
                        "Материалы на производственном складе автоматически не возвращаются.");
        warehouseNote.setWrapText(true);
        Label reasonCaption = new Label("Причина:");
        TextArea reasonArea = new TextArea();
        reasonArea.setPrefRowCount(3);
        reasonArea.setWrapText(true);
        reasonArea.setPromptText("Необязательно");

        VBox content =
                new VBox(
                        8,
                        orderLabel,
                        unfinished,
                        remaining,
                        released,
                        warehouseNote,
                        reasonCaption,
                        reasonArea);
        dialog.getDialogPane().setContent(content);

        ButtonType confirmType =
                new ButtonType("Отменить производство", ButtonBar.ButtonData.OK_DONE);
        ButtonType dismissType =
                new ButtonType("Не отменять", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().setAll(confirmType, dismissType);

        Optional<ButtonType> result = dialog.showAndWait();
        if (result.isEmpty() || result.get() != confirmType) {
            return;
        }
        String reasonText = reasonArea.getText() == null ? "" : reasonArea.getText().trim();
        viewModel.cancelOrderProduction(
                reasonText.isEmpty() ? Optional.empty() : Optional.of(reasonText));
    }

    private void showHistoryDetails() {
        Dialog<Void> dialog = new Dialog<>();
        TmpTheme.apply(dialog.getDialogPane());
        dialog.setTitle("История производства");
        dialog.setHeaderText("ИСТОРИЯ ПРОИЗВОДСТВА");

        TableView<ProductionHistoryRow> table = new TableView<>();
        table.setEditable(false);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        TableColumn<ProductionHistoryRow, String> atColumn = new TableColumn<>("Дата / время");
        TableColumn<ProductionHistoryRow, String> operationColumn = new TableColumn<>("Операция");
        TableColumn<ProductionHistoryRow, String> actorColumn = new TableColumn<>("Пользователь");
        TableColumn<ProductionHistoryRow, String> descriptionColumn =
                new TableColumn<>("Описание");
        atColumn.setCellValueFactory(
                c -> new SimpleStringProperty(c.getValue().occurredAtLabel()));
        operationColumn.setCellValueFactory(
                c -> new SimpleStringProperty(c.getValue().operationLabel()));
        actorColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().actorLabel()));
        descriptionColumn.setCellValueFactory(
                c -> new SimpleStringProperty(c.getValue().descriptionLabel()));
        table.getColumns().setAll(atColumn, operationColumn, actorColumn, descriptionColumn);
        table.setItems(FXCollections.observableArrayList(viewModel.historyRows()));
        table.setPlaceholder(new Label("Нет данных"));
        table.setPrefHeight(360);
        table.setPrefWidth(720);
        VBox.setVgrow(table, Priority.ALWAYS);

        dialog.getDialogPane().setContent(table);
        dialog.getDialogPane().getButtonTypes().setAll(ButtonType.CLOSE);
        Button close = (Button) dialog.getDialogPane().lookupButton(ButtonType.CLOSE);
        if (close != null) {
            close.setText("Закрыть");
        }
        dialog.showAndWait();
    }

    private void startMaterialRequest() {
        ProductionWorkbenchViewModel.MaterialRequestStep1LoadResult loaded;
        try {
            loaded = viewModel.loadMaterialRequestStep1();
        } catch (RuntimeException ex) {
            viewModel.setErrorMessage(ProductionUiErrorMapper.text(ex));
            return;
        }
        if (loaded.accessDenied()) {
            viewModel.setErrorMessage(loaded.validationMessage());
            return;
        }
        if (!loaded.ok()) {
            MaterialRequestDialogSupport.showValidation(loaded.validationMessage());
            return;
        }
        runMaterialRequestFromStep1(loaded.rows());
    }

    private void startRelease() {
        ProductionWorkbenchViewModel.ReleaseStep1LoadResult loaded;
        try {
            loaded = viewModel.loadReleaseStep1();
        } catch (RuntimeException ex) {
            viewModel.setErrorMessage(ProductionUiErrorMapper.text(ex));
            return;
        }
        if (loaded.accessDenied()) {
            viewModel.setErrorMessage(loaded.validationMessage());
            return;
        }
        if (!loaded.ok()) {
            ReleaseDialogSupport.showValidation(loaded.validationMessage());
            return;
        }
        runReleaseFromStep1(loaded.rows());
    }

    private void runReleaseFromStep1(List<ReleaseQuantityRow> rows) {
        while (true) {
            ReleaseDialogSupport.Step1Outcome step1 = ReleaseDialogSupport.showStep1(rows);
            if (!step1.proceed()) {
                return;
            }
            ProductionWorkbenchViewModel.ReleaseStep1StaleResult stale;
            try {
                stale = viewModel.detectReleaseStep1Stale(step1.rows());
            } catch (RuntimeException ex) {
                viewModel.setErrorMessage(ProductionUiErrorMapper.text(ex));
                return;
            }
            if (stale.stale()) {
                ReleaseDialogSupport.showValidation(stale.message());
                if (stale.message().equals(ProductionUiErrorMapper.RELEASE_CANCELLED)) {
                    return;
                }
                ProductionWorkbenchViewModel.ReleaseStep1LoadResult reloaded;
                try {
                    reloaded = viewModel.loadReleaseStep1();
                } catch (RuntimeException ex) {
                    viewModel.setErrorMessage(ProductionUiErrorMapper.text(ex));
                    return;
                }
                if (!reloaded.ok()) {
                    if (!reloaded.validationMessage().isBlank()) {
                        ReleaseDialogSupport.showValidation(reloaded.validationMessage());
                    }
                    return;
                }
                rows = reloaded.rows();
                continue;
            }

            ProductionWorkbenchViewModel.ReleaseReadinessBatchResult readiness;
            try {
                readiness = viewModel.checkReleaseReadiness(step1.rows());
            } catch (RuntimeException ex) {
                viewModel.setErrorMessage(ProductionUiErrorMapper.text(ex));
                return;
            }
            if (readiness.fatalBlocked()) {
                ReleaseDialogSupport.showReadinessBlocked(readiness.blocking());
                return;
            }
            if (readiness.preliminaryShortage()) {
                if (!ReleaseDialogSupport.showPreliminaryShortageAdvisory(
                        readiness.advisory())) {
                    return;
                }
            }

            List<ReleaseMaterialRow> materials;
            try {
                materials = viewModel.prepareReleaseMaterialRows(step1.rows());
            } catch (RuntimeException ex) {
                viewModel.setErrorMessage(ProductionUiErrorMapper.text(ex));
                return;
            }
            ReleaseDialogSupport.Step2Outcome step2 =
                    ReleaseDialogSupport.showStep2(
                            materials, viewModel.canReleaseProperty().get());
            if (!step2.proceed()) {
                return;
            }
            if (!ReleaseDialogSupport.showConfirmSummary(step1.rows(), step2.materials())) {
                return;
            }

            ReleasePostConfirmOutcome outcome =
                    executeConfirmedRelease(viewModel, step1.rows(), step2.materials());
            presentConfirmedReleaseOutcome(viewModel, outcome);
            return;
        }
    }

    /**
     * Post-confirm release execution (package-visible for FX regression).
     *
     * <p>Must not call {@code releaseButton.setDisable} — that property is already bound. Busy
     * state uses {@code loadingProperty}, which participates in the existing disable binding.
     */
    static ReleasePostConfirmOutcome executeConfirmedRelease(
            ProductionWorkbenchViewModel viewModel,
            List<ReleaseQuantityRow> quantityRows,
            List<ReleaseMaterialRow> materials) {
        Objects.requireNonNull(viewModel, "viewModel");
        Objects.requireNonNull(quantityRows, "quantityRows");
        Objects.requireNonNull(materials, "materials");
        viewModel.loadingProperty().set(true);
        try {
            ProductionWorkbenchViewModel.MultiOrderReleaseResult result =
                    viewModel.confirmReleases(quantityRows, materials);
            ProductionWorkbenchViewModel.ReleaseCompletionKind kind =
                    viewModel.applyReleaseResult(result, quantityRows);
            return ReleasePostConfirmOutcome.handled(kind, result.summaryMessage());
        } catch (RuntimeException ex) {
            String mapped = ProductionUiErrorMapper.text(ex);
            viewModel.setErrorMessage(mapped);
            return ReleasePostConfirmOutcome.unexpected(mapped);
        } finally {
            viewModel.loadingProperty().set(false);
        }
    }

    /**
     * Presents post-confirm release outcome. For WARNING outcomes the duplicate inline error is
     * cleared before the modal so the red banner is not visible behind the dialog; the full error
     * text remains in {@code outcome.summary()} / the modal content.
     */
    static void presentConfirmedReleaseOutcome(
            ProductionWorkbenchViewModel viewModel, ReleasePostConfirmOutcome outcome) {
        Objects.requireNonNull(viewModel, "viewModel");
        Objects.requireNonNull(outcome, "outcome");
        if (outcome.unexpected()) {
            String summary = preparePostConfirmWarning(viewModel, outcome);
            ReleaseDialogSupport.showWarning(ReleaseDialogSupport.STEP1_TITLE, summary);
            return;
        }
        switch (outcome.kind()) {
            case FULL_SUCCESS ->
                    ReleaseDialogSupport.showInfo(
                            ReleaseDialogSupport.STEP1_TITLE, outcome.summary());
            case PARTIAL_SUCCESS, TOTAL_FAILURE -> {
                String summary = preparePostConfirmWarning(viewModel, outcome);
                ReleaseDialogSupport.showWarning(ReleaseDialogSupport.STEP1_TITLE, summary);
            }
        }
    }

    /**
     * Clears the duplicate inline error before a post-confirm WARNING and returns the modal text.
     * Package-visible for focused regression without opening dialogs.
     */
    static String preparePostConfirmWarning(
            ProductionWorkbenchViewModel viewModel, ReleasePostConfirmOutcome outcome) {
        Objects.requireNonNull(viewModel, "viewModel");
        Objects.requireNonNull(outcome, "outcome");
        String summary = outcome.summary();
        clearPostConfirmDuplicateInlineError(viewModel, outcome);
        return summary;
    }

    /**
     * Clears the inline error banner for post-confirm failure outcomes. Package visibility for
     * focused regression without opening dialogs.
     */
    static void clearPostConfirmDuplicateInlineError(
            ProductionWorkbenchViewModel viewModel, ReleasePostConfirmOutcome outcome) {
        Objects.requireNonNull(viewModel, "viewModel");
        Objects.requireNonNull(outcome, "outcome");
        if (outcome.unexpected()) {
            viewModel.setErrorMessage("");
            return;
        }
        if (outcome.kind() == ProductionWorkbenchViewModel.ReleaseCompletionKind.TOTAL_FAILURE
                || outcome.kind()
                        == ProductionWorkbenchViewModel.ReleaseCompletionKind.PARTIAL_SUCCESS) {
            viewModel.setErrorMessage("");
        }
    }

    /**
     * Result of post-confirm release posting before dialog presentation.
     *
     * @param unexpected when true, {@code kind} is null and {@code summary} is a mapped unexpected
     *     error (dialog must still be shown by the presenter)
     */
    record ReleasePostConfirmOutcome(
            boolean unexpected,
            ProductionWorkbenchViewModel.ReleaseCompletionKind kind,
            String summary) {

        ReleasePostConfirmOutcome {
            summary = summary == null ? "" : summary;
            if (!unexpected) {
                Objects.requireNonNull(kind, "kind");
            }
        }

        static ReleasePostConfirmOutcome handled(
                ProductionWorkbenchViewModel.ReleaseCompletionKind kind, String summary) {
            return new ReleasePostConfirmOutcome(false, kind, summary);
        }

        static ReleasePostConfirmOutcome unexpected(String summary) {
            return new ReleasePostConfirmOutcome(true, null, summary);
        }
    }

    private void runMaterialRequestFromStep1(List<MaterialRequestQuantityRow> rows) {
        while (true) {
            MaterialRequestDialogSupport.Step1Outcome step1 =
                    MaterialRequestDialogSupport.showStep1(rows);
            if (!step1.proceed()) {
                return;
            }
            MaterialRequirementView prepared;
            try {
                prepared = viewModel.prepareMaterialRequirement(step1.rows());
            } catch (RuntimeException ex) {
                if (ProductionUiErrorMapper.isMaterialModeChanged(ex)
                        || ProductionUiErrorMapper.isMaterialCoverageChanged(ex)) {
                    MaterialRequestDialogSupport.showValidation(ProductionUiErrorMapper.text(ex));
                    ProductionWorkbenchViewModel.MaterialRequestStep1LoadResult reloaded;
                    try {
                        reloaded = viewModel.loadMaterialRequestStep1();
                    } catch (RuntimeException reloadEx) {
                        viewModel.setErrorMessage(ProductionUiErrorMapper.text(reloadEx));
                        return;
                    }
                    if (!reloaded.ok()) {
                        if (!reloaded.validationMessage().isBlank()) {
                            MaterialRequestDialogSupport.showValidation(reloaded.validationMessage());
                        }
                        return;
                    }
                    rows = reloaded.rows();
                    continue;
                }
                viewModel.setErrorMessage(ProductionUiErrorMapper.text(ex));
                return;
            }
            openMaterialRequirementDraft(prepared, true, true);
            return;
        }
    }

    private void openMaterialDrafts() {
        List<MaterialRequestDialogSupport.DraftListRow> drafts;
        try {
            drafts = viewModel.materialRequirementDraftListRows();
        } catch (RuntimeException ex) {
            viewModel.setErrorMessage(ProductionUiErrorMapper.text(ex));
            return;
        }
        MaterialRequestDialogSupport.DraftListOutcome outcome =
                MaterialRequestDialogSupport.showDraftList(
                        drafts,
                        row -> {
                            try {
                                viewModel.deleteMaterialRequirementDraft(
                                        row.requirementId(), row.draft().version());
                                return Optional.empty();
                            } catch (RuntimeException ex) {
                                return Optional.of(ProductionUiErrorMapper.text(ex));
                            }
                        });
        if (outcome.openRequirementId().isEmpty()) {
            return;
        }
        Optional<MaterialRequirementView> requirement;
        try {
            requirement = viewModel.getMaterialRequirement(outcome.openRequirementId().get());
        } catch (RuntimeException ex) {
            viewModel.setErrorMessage(ProductionUiErrorMapper.text(ex));
            return;
        }
        if (requirement.isEmpty()) {
            MaterialRequestDialogSupport.showValidation("Черновик больше недоступен.");
            return;
        }
        openMaterialRequirementDraft(
                requirement.get(), viewModel.canRequestMaterialsProperty().get(), false);
    }

    /**
     * @param provisional when {@code true}, Cancel/X without an explicit Save physically deletes
     *     the prepare-created DRAFT so it does not remain actionable.
     */
    private void openMaterialRequirementDraft(
            MaterialRequirementView requirement, boolean canMutate, boolean provisional) {
        java.util.concurrent.atomic.AtomicReference<MaterialRequirementView> current =
                new java.util.concurrent.atomic.AtomicReference<>(requirement);
        List<String> sources = viewModel.materialRequirementSourceSummary(requirement);
        List<MaterialRequestDialogSupport.RepeatedSubmitConfirmRow> repeatedConfirmRows =
                viewModel.materialRequirementRepeatedSubmitConfirmRows(requirement);
        List<MaterialRequirementLineProductionStockView> productionStock;
        try {
            productionStock =
                    viewModel.getMaterialRequirementProductionStock(requirement.requirementId());
        } catch (RuntimeException ex) {
            viewModel.setErrorMessage(ProductionUiErrorMapper.text(ex));
            return;
        }
        MaterialRequestDialogSupport.Step2Outcome outcome =
                MaterialRequestDialogSupport.showStep2(
                        requirement,
                        productionStock,
                        sources,
                        repeatedConfirmRows,
                        canMutate,
                        !provisional,
                        rows -> {
                            try {
                                MaterialRequirementView latest = current.get();
                                MaterialRequirementView saved =
                                        viewModel.saveMaterialRequirementDraftQuantities(
                                                latest.requirementId(),
                                                rows,
                                                latest.version());
                                current.set(saved);
                                return Optional.of(saved);
                            } catch (RuntimeException ex) {
                                if (ProductionUiErrorMapper.isMaterialDraftConflict(ex)) {
                                    MaterialRequestDialogSupport.showValidation(
                                            ProductionUiErrorMapper.text(ex));
                                    Optional<MaterialRequirementView> reloaded =
                                            viewModel.getMaterialRequirement(
                                                    current.get().requirementId());
                                    reloaded.ifPresent(current::set);
                                    return reloaded;
                                }
                                MaterialRequestDialogSupport.showValidation(
                                        ProductionUiErrorMapper.text(ex));
                                return Optional.empty();
                            }
                        },
                        rows -> {
                            try {
                                MaterialRequirementView latest = current.get();
                                MaterialRequirementView flushed =
                                        viewModel.saveMaterialRequirementDraftQuantities(
                                                latest.requirementId(),
                                                rows,
                                                latest.version());
                                current.set(flushed);
                                SubmitMaterialRequirementResultView result =
                                        viewModel.submitMaterialRequirement(
                                                flushed.requirementId(), flushed.version());
                                MaterialRequirementView submitted =
                                        viewModel
                                                .getMaterialRequirement(result.requirementId())
                                                .orElse(flushed);
                                viewModel.afterSuccessfulMaterialSubmit(submitted);
                                MaterialRequestDialogSupport.showInfo(
                                        MaterialRequestDialogSupport.STEP2_TITLE,
                                        ProductionUiErrorMapper.MATERIAL_SUBMIT_SUCCESS_HINT);
                                return Optional.empty();
                            } catch (RuntimeException ex) {
                                if (ProductionUiErrorMapper.isMaterialDraftConflict(ex)) {
                                    Optional<MaterialRequirementView> reloaded =
                                            viewModel.getMaterialRequirement(
                                                    current.get().requirementId());
                                    reloaded.ifPresent(current::set);
                                }
                                return Optional.of(ProductionUiErrorMapper.text(ex));
                            }
                        });
        if (outcome.action() == MaterialRequestDialogSupport.Step2Action.SUBMITTED) {
            viewModel.refresh();
            return;
        }
        if (provisional && !outcome.explicitlySaved()) {
            MaterialRequirementView latest = current.get();
            try {
                viewModel.deleteMaterialRequirementDraft(
                        latest.requirementId(), latest.version());
            } catch (RuntimeException ex) {
                MaterialRequestDialogSupport.showValidation(
                        ProductionUiErrorMapper.MATERIAL_DRAFT_CANCEL_CLEANUP_FAILED
                                + "\n"
                                + ProductionUiErrorMapper.text(ex));
            }
        }
    }

    private void showMaterialReadinessDetails() {
        var readiness = viewModel.currentMaterialReadiness();
        if (readiness == null || readiness.lines().isEmpty()) {
            return;
        }
        TableView<MaterialReadinessLineRow> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.getColumns()
                .addAll(
                        stringColumn("Артикул", MaterialReadinessLineRow::materialCode),
                        stringColumn("Наименование", MaterialReadinessLineRow::materialName),
                        stringColumn("Цвет", MaterialReadinessLineRow::color),
                        ProductionTableCells.tooltipStringColumn(
                                "Требуется",
                                160,
                                ProductionTableCells.REQUIRED_QUANTITY_MIN_WIDTH,
                                MaterialReadinessLineRow::requiredQuantity),
                        stringColumn("Доступно", MaterialReadinessLineRow::availableQuantity),
                        stringColumn("Не хватает", MaterialReadinessLineRow::shortageQuantity),
                        stringColumn("Ед.", MaterialReadinessLineRow::unitOfMeasure));
        List<MaterialReadinessLineRow> rows = new ArrayList<>();
        for (var line : readiness.lines()) {
            rows.add(MaterialReadinessLineRow.from(line));
        }
        table.setItems(FXCollections.observableArrayList(rows));
        table.setPlaceholder(new Label("Нет данных"));
        table.setPrefHeight(Math.min(360, 48 + rows.size() * 28.0));

        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Материалы");
        alert.setHeaderText("МАТЕРИАЛЫ ДЛЯ ВЫПУСКА ОСТАТКА");
        alert.getDialogPane().setContent(table);
        alert.getDialogPane().setPrefWidth(760);
        alert.showAndWait();
    }

    private static TableColumn<MaterialReadinessLineRow, String> stringColumn(
            String title, java.util.function.Function<MaterialReadinessLineRow, String> getter) {
        TableColumn<MaterialReadinessLineRow, String> column = new TableColumn<>(title);
        column.setCellValueFactory(
                cell -> new SimpleStringProperty(getter.apply(cell.getValue())));
        return column;
    }
}
