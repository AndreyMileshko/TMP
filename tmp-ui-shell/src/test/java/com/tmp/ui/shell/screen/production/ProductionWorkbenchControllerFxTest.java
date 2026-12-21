package com.tmp.ui.shell.screen.production;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tmp.order.api.OrderId;
import com.tmp.production.api.ProductionQueryApi.ConsumedMaterialLineView;
import com.tmp.production.api.ProductionQueryApi.OrderProductionView;
import com.tmp.production.api.ProductionQueryApi.OrderProductionViewStatus;
import com.tmp.ui.shell.JavaFxTestSupport;
import com.tmp.ui.shell.UiShellScreens;
import com.tmp.ui.shell.theme.TmpTheme;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TreeTableView;
import javafx.stage.Stage;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ProductionWorkbenchControllerFxTest {

    @BeforeAll
    static void initJavaFx() {
        JavaFxTestSupport.ensureToolkit();
    }

    @Test
    void fxmlLoadsOrderCardWithModeRadiosAndBackButton() throws Exception {
        ProductionWorkbenchViewModel viewModel =
                new ProductionWorkbenchViewModel(
                        new ProductionWorkbenchUiTestSupport.StubQueryApi(),
                        new ProductionWorkbenchUiTestSupport.StubApplicationApi(),
                        new ProductionWorkbenchUiTestSupport.StubOrderQuery(),
                        new ProductionWorkbenchUiTestSupport.StubWorklistQuery(),
                        new ProductionWorkbenchUiTestSupport.StubWarehouseApi(),
                        new ProductionWorkbenchUiTestSupport.AllowAllAuthorization(),
                        new ProductionWorkbenchUiTestSupport.StubAuthentication());

        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<Throwable> error = new AtomicReference<>();
        AtomicReference<Boolean> ok = new AtomicReference<>(false);

        Platform.runLater(
                () -> {
                    try {
                        Parent root = loadRoot();
                        root.applyCss();
                        root.layout();

                        assertNotNull(root.lookup("#productionTree"));
                        assertNotNull(root.lookup("#detailPane"));
                        assertNotNull(root.lookup("#acceptButton"));
                        assertEquals(
                                "Принять в производство",
                                ((Button) root.lookup("#acceptButton")).getText());
                        assertEquals(
                                "← К производству",
                                ((Button) root.lookup("#backToTreeButton")).getText());
                        assertNotNull(root.lookup("#standardModeRadio"));
                        assertNotNull(root.lookup("#flexibleModeRadio"));
                        assertEquals(
                                "Стандартный",
                                ((RadioButton) root.lookup("#standardModeRadio")).getText());
                        assertEquals(
                                "Гибкий",
                                ((RadioButton) root.lookup("#flexibleModeRadio")).getText());
                        assertNotNull(root.lookup("#saveQuantityModeButton"));
                        assertNotNull(root.lookup("#materialsBlock"));
                        assertNotNull(root.lookup("#historyBlock"));
                        assertNotNull(root.lookup("#releaseButton"));
                        assertEquals(
                                "Выпустить", ((Button) root.lookup("#releaseButton")).getText());
                        assertNull(root.lookup("#materialRequirementPanel"));
                        assertNull(root.lookup("#prepareTransferButton"));
                        assertNull(root.lookup("#prepareReleaseButton"));
                        assertNull(root.lookup("#confirmReceiptButton"));
                        assertNull(root.lookup("#logicalTransferCombo"));

                        TabPane tabs = (TabPane) root.lookup("#orderCardTabs");
                        assertNotNull(tabs);
                        assertEquals(3, tabs.getTabs().size());
                        assertEquals("Обзор", tabs.getTabs().get(0).getText());
                        assertTrue(tabs.getTabs().get(1).getText().startsWith("Позиции"));
                        assertEquals("Списанные материалы", tabs.getTabs().get(2).getText());
                        assertEquals(tabs.getTabs().get(0), tabs.getSelectionModel().getSelectedItem());

                        @SuppressWarnings("unchecked")
                        TableView<ProductionItemRow> itemsTable =
                                (TableView<ProductionItemRow>) root.lookup("#itemsTable");
                        assertNotNull(itemsTable);
                        assertEquals(
                                List.of(
                                        "Позиция",
                                        "Изделие",
                                        "Кол-во",
                                        "Состояние",
                                        "Изготовлено",
                                        "Осталось"),
                                itemsTable.getColumns().stream()
                                        .map(TableColumn::getText)
                                        .toList());
                        assertTrue(itemsTable.getPlaceholder() instanceof Label);
                        assertEquals("Нет данных", ((Label) itemsTable.getPlaceholder()).getText());

                        @SuppressWarnings("unchecked")
                        TableView<ConsumedMaterialRow> consumedTable =
                                (TableView<ConsumedMaterialRow>)
                                        root.lookup("#consumedMaterialsTable");
                        assertNotNull(consumedTable);
                        assertFalse(consumedTable.isEditable());
                        assertEquals(
                                List.of(
                                        "Артикул",
                                        "Наименование",
                                        "Цвет",
                                        "Ед. изм.",
                                        "Списано"),
                                consumedTable.getColumns().stream()
                                        .map(TableColumn::getText)
                                        .toList());
                        assertTrue(consumedTable.getPlaceholder() instanceof Label);
                        assertEquals(
                                "Нет данных",
                                ((Label) consumedTable.getPlaceholder()).getText());
                        Button exportConsumed =
                                (Button) root.lookup("#exportConsumedMaterialsButton");
                        assertNotNull(exportConsumed);
                        assertEquals("Выгрузить в Excel", exportConsumed.getText());
                        assertTrue(exportConsumed.isDisable());
                        @SuppressWarnings("unchecked")
                        TreeTableView<?> tree =
                                (TreeTableView<?>) root.lookup("#productionTree");
                        assertTrue(tree.getPlaceholder() instanceof Label);
                        assertEquals("Нет данных", ((Label) tree.getPlaceholder()).getText());
                        ok.set(true);
                    } catch (Throwable throwable) {
                        error.set(throwable);
                    } finally {
                        latch.countDown();
                    }
                });

        assertTrue(latch.await(15, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw new AssertionError("Production workbench FX load failed", error.get());
        }
        assertTrue(ok.get());
        assertFalse(viewModel.canAcceptProperty().get());
    }

    @Test
    void exportConsumedMaterialsCancelSkipsFileWrite(@TempDir Path tempDir) throws Exception {
        UUID orderId = UUID.fromString("11111111-1111-4111-8111-111111111111");
        UUID materialId = UUID.fromString("55555555-5555-4555-8555-555555555555");
        UUID itemA = UUID.fromString("aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaa1");
        UUID itemB = UUID.fromString("aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaa2");

        ProductionWorkbenchUiTestSupport.StubQueryApi queryApi =
                new ProductionWorkbenchUiTestSupport.StubQueryApi();
        queryApi.view =
                new OrderProductionView(orderId, OrderProductionViewStatus.IN_PRODUCTION, 2, 20, 0, 0, 0);
        queryApi.putItemState(
                ProductionWorkbenchUiTestSupport.activeItemState(orderId, itemA, 10));
        queryApi.putItemState(
                ProductionWorkbenchUiTestSupport.activeItemState(orderId, itemB, 10));
        queryApi.consumedMaterialsByOrder.put(
                orderId,
                List.of(
                        new ConsumedMaterialLineView(
                                materialId,
                                "ART-1",
                                "Профиль",
                                "Белый",
                                "м",
                                new BigDecimal("2.5"))));

        ProductionWorkbenchUiTestSupport.StubOrderQuery orderQuery =
                new ProductionWorkbenchUiTestSupport.StubOrderQuery();
        orderQuery.orders.put(
                OrderId.of(orderId), ProductionWorkbenchUiTestSupport.order(orderId, "ORD-1"));
        orderQuery.items.add(ProductionWorkbenchUiTestSupport.item(orderId, itemA, "1"));
        orderQuery.items.add(ProductionWorkbenchUiTestSupport.item(orderId, itemB, "2"));

        ProductionWorkbenchViewModel viewModel =
                new ProductionWorkbenchViewModel(
                        queryApi,
                        new ProductionWorkbenchUiTestSupport.StubApplicationApi(),
                        orderQuery,
                        new ProductionWorkbenchUiTestSupport.StubWorklistQuery(),
                        new ProductionWorkbenchUiTestSupport.StubWarehouseApi(),
                        new ProductionWorkbenchUiTestSupport.AllowAllAuthorization(),
                        new ProductionWorkbenchUiTestSupport.StubAuthentication());

        Path wouldWrite = tempDir.resolve("cancelled-export.xlsx");
        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<Throwable> error = new AtomicReference<>();
        AtomicReference<Stage> stageRef = new AtomicReference<>();
        Platform.runLater(
                () -> {
                    try {
                        FXMLLoader loader =
                                new FXMLLoader(
                                        Thread.currentThread()
                                                .getContextClassLoader()
                                                .getResource(UiShellScreens.PRODUCTION_WORKBENCH_FXML));
                        loader.setControllerFactory(type -> new ProductionWorkbenchController());
                        Parent root = loader.load();
                        ProductionWorkbenchController controller = loader.getController();
                        controller.setViewModel(viewModel);
                        Stage stage = new Stage();
                        stageRef.set(stage);
                        Scene scene = new Scene(root, 1200, 800);
                        TmpTheme.apply(scene);
                        TmpTheme.addStylesheet(scene, ProductionWorkbenchVisualStyles.STYLESHEET);
                        stage.setScene(scene);
                        stage.show();

                        viewModel.openForOrder(OrderId.of(orderId));
                        controller.setConsumedMaterialsExportFileChooserOpenerForTest(() -> null);
                        Button exportButton =
                                (Button) root.lookup("#exportConsumedMaterialsButton");
                        assertFalse(exportButton.isDisable());
                        exportButton.fire();
                        assertEquals(0, viewModel.consumedMaterialsExportWriteAttemptsForTest());
                        assertFalse(Files.exists(wouldWrite));
                        assertEquals(1, queryApi.listConsumedMaterialsCalls);
                    } catch (Throwable throwable) {
                        error.set(throwable);
                    } finally {
                        Stage stage = stageRef.get();
                        if (stage != null) {
                            stage.close();
                        }
                        latch.countDown();
                    }
                });

        assertTrue(latch.await(15, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw new AssertionError("Export cancel FX test failed", error.get());
        }
    }

    private static Parent loadRoot() throws Exception {
        FXMLLoader loader =
                new FXMLLoader(
                        Thread.currentThread()
                                .getContextClassLoader()
                                .getResource(UiShellScreens.PRODUCTION_WORKBENCH_FXML));
        loader.setControllerFactory(type -> new ProductionWorkbenchController());
        Parent root = loader.load();
        ProductionWorkbenchController controller = loader.getController();
        controller.setViewModel(
                new ProductionWorkbenchViewModel(
                        new ProductionWorkbenchUiTestSupport.StubQueryApi(),
                        new ProductionWorkbenchUiTestSupport.StubApplicationApi(),
                        new ProductionWorkbenchUiTestSupport.StubOrderQuery(),
                        new ProductionWorkbenchUiTestSupport.StubWorklistQuery(),
                        new ProductionWorkbenchUiTestSupport.StubWarehouseApi(),
                        new ProductionWorkbenchUiTestSupport.AllowAllAuthorization(),
                        new ProductionWorkbenchUiTestSupport.StubAuthentication()));
        Stage stage = new Stage();
        Scene scene = new Scene(root, 1200, 800);
        TmpTheme.apply(scene);
        TmpTheme.addStylesheet(scene, ProductionWorkbenchVisualStyles.STYLESHEET);
        stage.setScene(scene);
        stage.show();
        return root;
    }
}
