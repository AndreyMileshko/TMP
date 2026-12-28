package com.tmp.ui.shell.screen.warehouse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tmp.security.api.AccessDeniedException;
import com.tmp.security.api.AuthorizationService;
import com.tmp.security.api.PermissionId;
import com.tmp.ui.shell.UiShellScreens;
import com.tmp.ui.shell.order.worklist.DateTimePresentation;
import com.tmp.ui.shell.screen.warehouse.WarehouseUiErrorMapper;
import com.tmp.ui.shell.screen.warehouse.WarehouseWorkspaceViewModel.SupplyWaitingLineRow;
import com.tmp.ui.shell.screen.warehouse.WarehouseWorkspaceViewModel.ReceiveAllocationEditRow;
import com.tmp.ui.shell.screen.warehouse.WarehouseWorkspaceViewModel.ReturnAllocationEditRow;
import com.tmp.ui.shell.screen.warehouse.WarehouseWorkspaceViewModel.SourceAllocationEditRow;
import com.tmp.ui.shell.screen.warehouse.WarehouseWorkspaceViewModel.TaskRow;
import com.tmp.warehouse.api.WarehouseApi;
import com.tmp.warehouse.api.WarehouseApi.CreateTransferDocumentCommand;
import com.tmp.warehouse.api.WarehouseApi.CreateWarehouseCommand;
import com.tmp.warehouse.api.WarehouseApi.ExecuteOperationCommand;
import com.tmp.warehouse.api.WarehouseApi.MaterialReferenceView;
import com.tmp.warehouse.api.WarehouseApi.OperationResult;
import com.tmp.warehouse.api.WarehouseApi.PrepareProductionDemandTransfersResult;
import com.tmp.warehouse.api.WarehouseApi.PreparedTransferDocument;
import com.tmp.warehouse.api.WarehouseApi.ReceiveTransferDocumentCommand;
import com.tmp.warehouse.api.WarehouseApi.RejectTransferDocumentCommand;
import com.tmp.warehouse.api.WarehouseApi.ReturnTransferMaterialsCommand;
import com.tmp.warehouse.api.WarehouseApi.SendTransferDocumentCommand;
import com.tmp.warehouse.api.WarehouseApi.SourceCellSuggestion;
import com.tmp.warehouse.api.WarehouseApi.StorageCellView;
import com.tmp.warehouse.api.WarehouseApi.TransferDocumentDestinationAllocationInput;
import com.tmp.warehouse.api.WarehouseApi.TransferDocumentLineView;
import com.tmp.warehouse.api.WarehouseApi.TransferDocumentReceiveResult;
import com.tmp.warehouse.api.WarehouseApi.TransferDocumentRejectResult;
import com.tmp.warehouse.api.WarehouseApi.TransferDocumentReturnAllocationInput;
import com.tmp.warehouse.api.WarehouseApi.TransferDocumentReturnPlanItem;
import com.tmp.warehouse.api.WarehouseApi.TransferDocumentReturnResult;
import com.tmp.warehouse.api.WarehouseApi.TransferDocumentSendResult;
import com.tmp.warehouse.api.WarehouseApi.TransferDocumentSourceAllocationInput;
import com.tmp.warehouse.api.WarehouseApi.TransferDocumentSourceSuggestionLine;
import com.tmp.warehouse.api.WarehouseApi.TransferDocumentView;
import com.tmp.warehouse.api.WarehouseDemandQueryApi;
import com.tmp.warehouse.api.WarehouseDemandQueryApi.WarehouseDemandSupplyTaskView;
import com.tmp.warehouse.api.WarehouseDemandQueryApi.WarehouseDemandSupplyWaitingLineView;
import com.tmp.warehouse.api.WarehouseDemandQueryApi.WarehouseDemandView;
import com.tmp.warehouse.api.WarehouseApi.WarehouseStockCellFilterOptionView;
import com.tmp.warehouse.api.WarehouseApi.WarehouseStockCellLineView;
import com.tmp.warehouse.api.WarehouseApi.WarehouseStockCellPage;
import com.tmp.warehouse.api.WarehouseApi.WarehouseTaskKind;
import com.tmp.warehouse.api.WarehouseApi.WarehouseTaskSource;
import com.tmp.warehouse.api.WarehouseApi.WarehouseTaskState;
import com.tmp.warehouse.api.WarehouseApi.WarehouseTaskView;
import com.tmp.warehouse.api.WarehouseApi.WarehouseView;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.Optional;
import com.tmp.security.api.AuthenticationService;
import com.tmp.security.api.Login;
import com.tmp.security.api.SessionId;
import com.tmp.security.api.SessionSummary;
import com.tmp.security.api.UserId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class WarehouseWorkspaceViewModelTest {

    private FakeWarehouseApi api;
    private FakeAuthorization auth;
    private WarehouseWorkspaceViewModel viewModel;

    @BeforeEach
    void setUp() {
        api = new FakeWarehouseApi();
        auth = new FakeAuthorization(Set.of(UiShellScreens.WAREHOUSE_VIEW_PERMISSION));
        viewModel = new WarehouseWorkspaceViewModel(api, auth, Runnable::run, Runnable::run);
    }

    @Test
    void defaultTabIsTasks() {
        assertEquals(WarehouseWorkspaceViewModel.WorkspaceTab.TASKS, viewModel.selectedTabProperty().get());
    }

    @Test
    void emptyTasksMessageIsActionOriented() {
        UUID warehouseId = UUID.randomUUID();
        api.warehouses.add(new WarehouseView(warehouseId, "WH-1", "Main", true));
        viewModel.onScreenOpened();
        assertEquals(
                "Нет задач, требующих вашего действия",
                viewModel.statusMessageProperty().get());
        assertEquals(
                "Нет задач, требующих вашего действия",
                viewModel.tableEmptyMessageProperty().get());
    }

    @Test
    void documentStatusLabelsAreUserFacing() {
        assertEquals("Черновик", WarehouseWorkspaceViewModel.documentStatusLabel("DRAFT"));
        assertEquals("Проведён", WarehouseWorkspaceViewModel.documentStatusLabel("POSTED"));
        assertEquals("Закрыт", WarehouseWorkspaceViewModel.documentStatusLabel("CLOSED"));
    }

    @Test
    void onScreenOpenedLoadsTasksThroughPublicApi() {
        UUID warehouseId = UUID.randomUUID();
        UUID destId = UUID.randomUUID();
        api.warehouses.add(new WarehouseView(warehouseId, "WH-1", "Main", true));
        api.tasks.add(task(warehouseId, destId, "TR-1"));

        viewModel.onScreenOpened();

        assertEquals(1, api.listMyWarehousesCalls);
        assertEquals(1, api.listMyWarehouseTasksCalls.size());
        assertEquals(0, api.listStockByCellsCalls.size());
        assertEquals(1, viewModel.taskRows().size());
        assertEquals("TR-1", viewModel.taskRows().get(0).documentNumber());
        assertTrue(viewModel.errorMessageProperty().get().isBlank());
    }

    @Test
    void takeInWorkCallsPublicApiAndRefreshesTasks() {
        UUID sourceId = UUID.randomUUID();
        UUID destId = UUID.randomUUID();
        UUID docId = UUID.randomUUID();
        api.warehouses.add(new WarehouseView(sourceId, "WH-1", "Main", true));
        auth = new FakeAuthorization(
                Set.of(
                        UiShellScreens.WAREHOUSE_VIEW_PERMISSION,
                        UiShellScreens.WAREHOUSE_TRANSFER_PERMISSION));
        viewModel = new WarehouseWorkspaceViewModel(api, auth, Runnable::run, Runnable::run);
        api.tasks.add(task(docId, sourceId, destId, "TR-2", WarehouseTaskKind.TRANSFER_PREPARATION, WarehouseTaskState.NEW, null));
        viewModel.onScreenOpened();
        viewModel.selectTask(viewModel.taskRows().get(0));

        viewModel.takeSelectedTaskInWork();

        assertEquals(1, api.takeTransferTaskInWorkCalls.size());
        assertEquals(docId, api.takeTransferTaskInWorkCalls.get(0));
        assertEquals(2, api.listMyWarehouseTasksCalls.size());
    }

    @Test
    void selectTaskDoesNotLoadDocumentDetails() {
        UUID sourceId = UUID.randomUUID();
        UUID destId = UUID.randomUUID();
        UUID docId = UUID.randomUUID();
        api.warehouses.add(new WarehouseView(sourceId, "WH-1", "Main", true));
        auth = transferAuth();
        viewModel = new WarehouseWorkspaceViewModel(api, auth, Runnable::run, Runnable::run);
        api.tasks.add(
                task(
                        docId,
                        sourceId,
                        destId,
                        "TR-SEL",
                        WarehouseTaskKind.TRANSFER_PREPARATION,
                        WarehouseTaskState.NEW,
                        null));
        viewModel.onScreenOpened();
        int getDocBefore = api.getTransferDocumentCalls.size();

        viewModel.selectTask(viewModel.taskRows().get(0));

        assertEquals(getDocBefore, api.getTransferDocumentCalls.size());
        assertTrue(viewModel.actionLines().isEmpty());
        assertTrue(viewModel.canTakeSelectedTaskInWorkProperty().get());
        assertFalse(viewModel.canSendSelectedTaskProperty().get());
    }

    @Test
    void openTaskDialogDetailsLoadsLinesAndSplitsMaterialFields() {
        PreparationFixture fx = openPreparation();
        SourceAllocationEditRow row = (SourceAllocationEditRow) viewModel.actionLines().get(0);
        assertEquals("ART-P", row.article());
        assertEquals("Profile", row.name());
        assertEquals("шт", row.unitOfMeasure());
        assertEquals("SRC — Source", viewModel.selectedTaskProperty().get().sourceWarehouseLabel());
        assertEquals(
                "DST — Dest", viewModel.selectedTaskProperty().get().destinationWarehouseLabel());
        assertFalse(viewModel.canTakeSelectedTaskInWorkProperty().get());
        assertTrue(viewModel.canSendSelectedTaskProperty().get());
        assertEquals(fx.documentId, viewModel.selectedTaskProperty().get().documentId());
    }

    @Test
    void preparationUsesReadModelMaterialFieldsWithoutMaterialCache() {
        auth = transferAuth();
        viewModel = new WarehouseWorkspaceViewModel(api, auth, Runnable::run, Runnable::run);
        PreparationFixture fx = new PreparationFixture();
        stubPreparation(fx);
        api.materials.clear();
        viewModel.onScreenOpened();
        viewModel.openTaskDialogDetails(viewModel.taskRows().get(0));

        SourceAllocationEditRow row = (SourceAllocationEditRow) viewModel.actionLines().get(0);
        assertEquals("ART-P", row.article());
        assertEquals("Profile", row.name());
        assertEquals("шт", row.unitOfMeasure());
        assertNotEquals(fx.materialId.toString(), row.article());
    }

    @Test
    void taskOrderNumberShownInListAndHeader() {
        UUID sourceId = UUID.randomUUID();
        UUID destId = UUID.randomUUID();
        UUID docId = UUID.randomUUID();
        api.warehouses.add(new WarehouseView(sourceId, "WH-1", "Main", true));
        auth = transferAuth();
        viewModel = new WarehouseWorkspaceViewModel(api, auth, Runnable::run, Runnable::run);
        api.tasks.add(
                task(
                        docId,
                        sourceId,
                        destId,
                        "TR-ORD",
                        "TEST-001",
                        WarehouseTaskKind.TRANSFER_PREPARATION,
                        WarehouseTaskState.NEW,
                        null));
        viewModel.onScreenOpened();
        TaskRow row = viewModel.taskRows().get(0);
        assertEquals("TEST-001", row.orderNumberText());
        viewModel.openTaskDialogDetails(row);
        assertTrue(viewModel.taskDetailsTextProperty().get().contains("Заказ: TEST-001"));
    }

    @Test
    void supplyPrepareActionLabelIsCreateTransfer() {
        assertEquals("Создать перемещение", WarehouseTaskDialogSupport.PREPARE_BUTTON);
        assertFalse(WarehouseTaskDialogSupport.PREPARE_BUTTON.contains("Подготовить"));
    }

    @Test
    void warehouseFilterReloadsTasksOnceKeepingSameItemsInstance() {
        UUID warehouseId = UUID.randomUUID();
        UUID secondId = UUID.randomUUID();
        UUID destId = UUID.randomUUID();
        api.warehouses.add(new WarehouseView(warehouseId, "WH-1", "Main", true));
        api.warehouses.add(new WarehouseView(secondId, "WH-2", "Second", true));
        api.tasks.add(task(warehouseId, destId, "TR-F"));
        viewModel.onScreenOpened();
        Object items = viewModel.taskRows();
        int callsBefore = api.listMyWarehouseTasksCalls.size();

        WarehouseWorkspaceViewModel.WarehouseFilterOption option =
                viewModel.warehouseFilterOptions().stream()
                        .filter(o -> warehouseId.equals(o.warehouseId()))
                        .findFirst()
                        .orElseThrow();
        viewModel.selectWarehouseFilter(option);

        assertEquals(callsBefore + 1, api.listMyWarehouseTasksCalls.size());
        assertSame(items, viewModel.taskRows());
    }

    @Test
    void taskRowsPreserveApiNewestFirstOrderAndCreatedAtTextFormat() {
        UUID sourceId = UUID.randomUUID();
        UUID secondId = UUID.randomUUID();
        UUID destId = UUID.randomUUID();
        UUID idB = UUID.randomUUID();
        UUID idA = UUID.randomUUID();
        UUID idC = UUID.randomUUID();
        Instant tB = Instant.parse("2026-09-24T10:05:00Z");
        Instant tA = Instant.parse("2026-09-24T10:00:00Z");
        Instant tC = Instant.parse("2026-09-24T09:30:00Z");
        api.warehouses.add(new WarehouseView(sourceId, "MAIN", "Main", true));
        api.warehouses.add(new WarehouseView(secondId, "SECOND", "Second", true));
        // API already returns newest-first (createdAt DESC).
        api.tasks.add(
                task(
                        idB,
                        sourceId,
                        destId,
                        "TR-B",
                        null,
                        WarehouseTaskKind.TRANSFER_PREPARATION,
                        WarehouseTaskState.NEW,
                        null,
                        tB));
        api.tasks.add(
                task(
                        idA,
                        sourceId,
                        destId,
                        "TR-A",
                        null,
                        WarehouseTaskKind.TRANSFER_PREPARATION,
                        WarehouseTaskState.NEW,
                        null,
                        tA));
        api.tasks.add(
                task(
                        idC,
                        sourceId,
                        destId,
                        "TR-C",
                        null,
                        WarehouseTaskKind.TRANSFER_PREPARATION,
                        WarehouseTaskState.NEW,
                        null,
                        tC));
        viewModel.onScreenOpened();

        assertEquals(
                List.of(idB, idA, idC),
                viewModel.taskRows().stream().map(TaskRow::documentId).toList());
        assertEquals(tB, viewModel.taskRows().get(0).createdAt());
        assertEquals(
                DateTimePresentation.format(tB), viewModel.taskRows().get(0).createdAtText());
        assertEquals(tA, viewModel.taskRows().get(1).createdAt());
        assertEquals(tC, viewModel.taskRows().get(2).createdAt());

        Instant firstCreated = viewModel.taskRows().get(0).createdAt();
        WarehouseWorkspaceViewModel.WarehouseFilterOption main =
                viewModel.warehouseFilterOptions().stream()
                        .filter(o -> sourceId.equals(o.warehouseId()))
                        .findFirst()
                        .orElseThrow();
        viewModel.selectWarehouseFilter(main);
        WarehouseWorkspaceViewModel.WarehouseFilterOption all =
                viewModel.warehouseFilterOptions().stream()
                        .filter(WarehouseWorkspaceViewModel.WarehouseFilterOption::isAll)
                        .findFirst()
                        .orElseThrow();
        viewModel.selectWarehouseFilter(all);
        assertEquals(
                List.of(idB, idA, idC),
                viewModel.taskRows().stream().map(TaskRow::documentId).toList());
        assertEquals(firstCreated, viewModel.taskRows().get(0).createdAt());
    }

    @Test
    void switchingTasksAndStockTabsLoadsBothLists() {
        UUID warehouseId = UUID.randomUUID();
        UUID destId = UUID.randomUUID();
        api.warehouses.add(new WarehouseView(warehouseId, "WH-1", "Main", true));
        api.tasks.add(task(warehouseId, destId, "TR-3"));
        api.stockPages.add(page(List.of(cellLine(warehouseId, "A-1", "1-01", BigDecimal.TEN)), 0, 1));
        viewModel.onScreenOpened();
        assertEquals(1, api.listMyWarehouseTasksCalls.size());

        viewModel.selectTab(WarehouseWorkspaceViewModel.WorkspaceTab.STOCK);

        assertEquals(1, api.listStockByCellsCalls.size());
        assertEquals(1, viewModel.tableRows().size());
        viewModel.selectTab(WarehouseWorkspaceViewModel.WorkspaceTab.TASKS);
        assertEquals(2, api.listMyWarehouseTasksCalls.size());
    }

    @Test
    void historyTabLoadsThroughPublicApi() {
        UUID warehouseId = UUID.randomUUID();
        api.warehouses.add(new WarehouseView(warehouseId, "WH-1", "Main", true));
        api.historyPages.add(historyPage(List.of(historyEntry(warehouseId, "RECEIPT", BigDecimal.TEN)), 0, 1));
        viewModel.onScreenOpened();
        int taskCalls = api.listMyWarehouseTasksCalls.size();

        viewModel.selectTab(WarehouseWorkspaceViewModel.WorkspaceTab.HISTORY);

        assertEquals(WarehouseWorkspaceViewModel.WorkspaceTab.HISTORY, viewModel.selectedTabProperty().get());
        assertEquals(taskCalls, api.listMyWarehouseTasksCalls.size());
        assertEquals(0, api.listStockByCellsCalls.size());
        assertEquals(1, api.listHistoryCalls.size());
        assertEquals(warehouseId, api.listHistoryCalls.get(0).warehouseId());
        assertEquals(WarehouseWorkspaceViewModel.HISTORY_PAGE_SIZE, api.listHistoryCalls.get(0).pageSize());
        assertEquals(1, viewModel.historyRows().size());
        assertTrue(viewModel.loadingProperty().get() == false);
    }

    @Test
    void historyLoadingShowsWhileAsyncRequestRuns() {
        UUID warehouseId = UUID.randomUUID();
        api.warehouses.add(new WarehouseView(warehouseId, "WH-1", "Main", true));
        api.historyPages.add(emptyHistoryPage());
        java.util.concurrent.atomic.AtomicReference<WarehouseWorkspaceViewModel> ref =
                new java.util.concurrent.atomic.AtomicReference<>();
        java.util.concurrent.atomic.AtomicBoolean sawLoading = new java.util.concurrent.atomic.AtomicBoolean();
        Executor background =
                command -> {
                    sawLoading.set(ref.get().loadingProperty().get());
                    command.run();
                };
        WarehouseWorkspaceViewModel asyncVm =
                new WarehouseWorkspaceViewModel(api, auth, background, Runnable::run);
        ref.set(asyncVm);
        asyncVm.onScreenOpened();
        asyncVm.selectTab(WarehouseWorkspaceViewModel.WorkspaceTab.HISTORY);

        assertTrue(sawLoading.get());
        assertFalse(asyncVm.loadingProperty().get());
        assertEquals(1, api.listHistoryCalls.size());
    }

    @Test
    void historyRowsMapEntryFields() {
        UUID warehouseId = UUID.randomUUID();
        api.warehouses.add(new WarehouseView(warehouseId, "WH-1", "Main", true));
        WarehouseApi.WarehouseHistoryEntryView entry =
                new WarehouseApi.WarehouseHistoryEntryView(
                        UUID.randomUUID(),
                        Instant.parse("2026-09-01T10:15:00Z"),
                        "TRANSFER_SEND",
                        "Передача",
                        UUID.randomUUID(),
                        "ART-9",
                        "Profile",
                        "RAL9003",
                        "6500",
                        "шт",
                        new BigDecimal("-3"),
                        warehouseId,
                        "MAIN",
                        UUID.randomUUID(),
                        "A-01",
                        UUID.randomUUID(),
                        "PROD",
                        UUID.randomUUID(),
                        "B-02",
                        UUID.randomUUID(),
                        "TR-77",
                        List.of(),
                        UUID.randomUUID(),
                        "Иванов",
                        null);
        api.historyPages.add(historyPage(List.of(entry), 0, 1));
        viewModel.onScreenOpened();
        viewModel.selectTab(WarehouseWorkspaceViewModel.WorkspaceTab.HISTORY);

        WarehouseWorkspaceViewModel.HistoryRow row = viewModel.historyRows().get(0);
        assertEquals("Передача", row.operationLabel());
        assertEquals("ART-9", row.articleText());
        assertEquals("Profile", row.nameText());
        assertEquals("RAL9003", row.colorText());
        assertEquals("6500", row.sizeText());
        assertEquals("шт", row.unitText());
        assertEquals("-3", row.quantityText());
        assertEquals("MAIN / A-01", row.sourceText());
        assertEquals("PROD / B-02", row.destinationText());
        assertEquals("TR-77", row.originText());
        assertEquals("TR-77", row.documentText());
        assertEquals("Иванов", row.actorText());
        assertFalse(row.hasComment());
    }

    @Test
    void historyMissingMaterialMetadataShowsDash() {
        UUID warehouseId = UUID.randomUUID();
        api.warehouses.add(new WarehouseView(warehouseId, "WH-1", "Main", true));
        WarehouseApi.WarehouseHistoryEntryView entry =
                new WarehouseApi.WarehouseHistoryEntryView(
                        UUID.randomUUID(),
                        Instant.parse("2026-09-01T10:15:00Z"),
                        "RECEIPT",
                        "Приход",
                        UUID.randomUUID(),
                        "ART-1",
                        "Name",
                        "",
                        "  ",
                        "м.",
                        BigDecimal.TEN,
                        warehouseId,
                        "MAIN",
                        UUID.randomUUID(),
                        "A-01",
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        List.of(),
                        null,
                        null,
                        "Исправление остатка после пересчёта");
        api.historyPages.add(historyPage(List.of(entry), 0, 1));
        viewModel.onScreenOpened();
        viewModel.selectTab(WarehouseWorkspaceViewModel.WorkspaceTab.HISTORY);

        WarehouseWorkspaceViewModel.HistoryRow row = viewModel.historyRows().get(0);
        assertEquals("—", row.colorText());
        assertEquals("—", row.sizeText());
        assertEquals("м.", row.unitText());
        assertEquals("MAIN / A-01", row.sourceText());
        assertTrue(row.hasComment());
        assertEquals("Исправление остатка после пересчёта", row.commentText());
    }

    @Test
    void historyLocationPrefersWarehouseCodeNotDisplayName() {
        assertEquals(
                "MAIN / A-01",
                WarehouseWorkspaceViewModel.formatHistoryLocation("MAIN", "A-01", true));
        assertEquals(
                "SECOND / B-01",
                WarehouseWorkspaceViewModel.formatHistoryLocation("SECOND", "B-01", true));
        assertEquals("MAIN / —", WarehouseWorkspaceViewModel.formatHistoryLocation("MAIN", null, true));
        assertEquals("—", WarehouseWorkspaceViewModel.formatHistoryLocation(null, null, true));
        assertFalse(
                WarehouseWorkspaceViewModel.formatHistoryLocation("MAIN", "A-01", true)
                        .contains("Основной"));
    }

    @Test
    void historyFilterActionTriggersSingleReload() {
        UUID warehouseId = UUID.randomUUID();
        api.warehouses.add(new WarehouseView(warehouseId, "WH-1", "Main", true));
        api.historyPages.add(emptyHistoryPage());
        api.historyPages.add(emptyHistoryPage());
        viewModel.onScreenOpened();
        viewModel.selectTab(WarehouseWorkspaceViewModel.WorkspaceTab.HISTORY);
        Object itemsBefore = viewModel.historyRows();
        int calls = api.listHistoryCalls.size();

        WarehouseWorkspaceViewModel.HistoryOperationOption receipt =
                viewModel.historyOperationOptions().stream()
                        .filter(o -> "RECEIPT".equals(o.operationType()))
                        .findFirst()
                        .orElseThrow();
        viewModel.selectHistoryOperation(receipt);

        assertEquals(calls + 1, api.listHistoryCalls.size());
        assertSame(itemsBefore, viewModel.historyRows());
    }

    @Test
    void historyEmptyPeriodMessageWithoutExtraFilters() {
        UUID warehouseId = UUID.randomUUID();
        api.warehouses.add(new WarehouseView(warehouseId, "WH-1", "Main", true));
        api.historyPages.add(emptyHistoryPage());
        viewModel.onScreenOpened();
        viewModel.selectTab(WarehouseWorkspaceViewModel.WorkspaceTab.HISTORY);

        assertEquals("За выбранный период операций нет", viewModel.statusMessageProperty().get());
    }

    @Test
    void historyEmptyFilterMessageWithMaterialSearch() {
        UUID warehouseId = UUID.randomUUID();
        api.warehouses.add(new WarehouseView(warehouseId, "WH-1", "Main", true));
        api.historyPages.add(emptyHistoryPage());
        api.historyPages.add(emptyHistoryPage());
        viewModel.onScreenOpened();
        viewModel.selectTab(WarehouseWorkspaceViewModel.WorkspaceTab.HISTORY);
        viewModel.historySearchInputProperty().set("  aluminum  ");
        viewModel.commitHistorySearch();

        assertEquals("aluminum", api.listHistoryCalls.getLast().filter().materialSearch());
        assertEquals(
                "По выбранным условиям ничего не найдено",
                viewModel.statusMessageProperty().get());
    }

    @Test
    void historyErrorUsesUiErrorMapper() {
        UUID warehouseId = UUID.randomUUID();
        api.warehouses.add(new WarehouseView(warehouseId, "WH-1", "Main", true));
        api.historyPages.add(emptyHistoryPage());
        viewModel.onScreenOpened();
        viewModel.selectTab(WarehouseWorkspaceViewModel.WorkspaceTab.HISTORY);
        api.denyNextHistory = true;
        viewModel.refreshHistory();

        assertEquals(WarehouseUiErrorMapper.ACCESS_DENIED, viewModel.errorMessageProperty().get());
        assertEquals(WarehouseUiErrorMapper.LOAD_FAILED, viewModel.statusMessageProperty().get());
    }

    @Test
    void historyWarehouseChangeReloadsAndResetsPage() {
        UUID wh1 = UUID.randomUUID();
        UUID wh2 = UUID.randomUUID();
        api.warehouses.add(new WarehouseView(wh1, "WH-1", "One", true));
        api.warehouses.add(new WarehouseView(wh2, "WH-2", "Two", true));
        api.historyPages.add(historyPage(List.of(), 0, 80));
        api.historyPages.add(historyPage(List.of(), 0, 80));
        api.historyPages.add(emptyHistoryPage());
        viewModel.onScreenOpened();
        viewModel.selectTab(WarehouseWorkspaceViewModel.WorkspaceTab.HISTORY);
        viewModel.nextHistoryPage();
        assertEquals(1, viewModel.historyPageIndexProperty().get());
        int calls = api.listHistoryCalls.size();

        WarehouseWorkspaceViewModel.WarehouseFilterOption second =
                viewModel.warehouseFilterOptions().stream()
                        .filter(o -> wh2.equals(o.warehouseId()))
                        .findFirst()
                        .orElseThrow();
        viewModel.selectWarehouseFilter(second);

        assertEquals(calls + 1, api.listHistoryCalls.size());
        assertEquals(0, viewModel.historyPageIndexProperty().get());
        assertEquals(wh2, api.listHistoryCalls.getLast().warehouseId());
    }

    @Test
    void historyAllModeUsesNullWarehouseId() {
        api.warehouses.add(new WarehouseView(UUID.randomUUID(), "WH-1", "One", true));
        api.warehouses.add(new WarehouseView(UUID.randomUUID(), "WH-2", "Two", true));
        api.historyPages.add(emptyHistoryPage());
        viewModel.onScreenOpened();
        viewModel.selectTab(WarehouseWorkspaceViewModel.WorkspaceTab.HISTORY);

        assertEquals(1, api.listHistoryCalls.size());
        assertNull(api.listHistoryCalls.get(0).warehouseId());
    }

    @Test
    void historyPeriodChangeReloads() {
        UUID warehouseId = UUID.randomUUID();
        api.warehouses.add(new WarehouseView(warehouseId, "WH-1", "Main", true));
        api.historyPages.add(emptyHistoryPage());
        api.historyPages.add(emptyHistoryPage());
        viewModel.onScreenOpened();
        viewModel.selectTab(WarehouseWorkspaceViewModel.WorkspaceTab.HISTORY);
        int calls = api.listHistoryCalls.size();
        java.time.LocalDate from = viewModel.historyFromDateProperty().get().minusDays(5);

        viewModel.setHistoryFromDate(from);

        assertEquals(calls + 1, api.listHistoryCalls.size());
        assertEquals(
                from.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant(),
                api.listHistoryCalls.getLast().filter().fromInclusive());
    }

    @Test
    void historyOperationFilterReloads() {
        UUID warehouseId = UUID.randomUUID();
        api.warehouses.add(new WarehouseView(warehouseId, "WH-1", "Main", true));
        api.historyPages.add(emptyHistoryPage());
        api.historyPages.add(emptyHistoryPage());
        viewModel.onScreenOpened();
        viewModel.selectTab(WarehouseWorkspaceViewModel.WorkspaceTab.HISTORY);

        WarehouseWorkspaceViewModel.HistoryOperationOption receipt =
                viewModel.historyOperationOptions().stream()
                        .filter(o -> "RECEIPT".equals(o.operationType()))
                        .findFirst()
                        .orElseThrow();
        viewModel.selectHistoryOperation(receipt);

        assertEquals("RECEIPT", api.listHistoryCalls.getLast().filter().operationType());
        assertEquals(
                "По выбранным условиям ничего не найдено",
                viewModel.statusMessageProperty().get());
    }

    @Test
    void historyPaginationUsesDefaultPageSize() {
        UUID warehouseId = UUID.randomUUID();
        api.warehouses.add(new WarehouseView(warehouseId, "WH-1", "Main", true));
        api.historyPages.add(historyPage(List.of(), 0, 120));
        api.historyPages.add(historyPage(List.of(), 1, 120));
        viewModel.onScreenOpened();
        viewModel.selectTab(WarehouseWorkspaceViewModel.WorkspaceTab.HISTORY);

        viewModel.nextHistoryPage();

        assertEquals(1, viewModel.historyPageIndexProperty().get());
        assertEquals(50, api.listHistoryCalls.getLast().pageSize());
        assertTrue(viewModel.historyCanGoPreviousProperty().get());
        assertTrue(viewModel.historyCanGoNextProperty().get());
    }

    @Test
    void historyRefreshReloadsSameFilters() {
        UUID warehouseId = UUID.randomUUID();
        api.warehouses.add(new WarehouseView(warehouseId, "WH-1", "Main", true));
        api.historyPages.add(emptyHistoryPage());
        api.historyPages.add(emptyHistoryPage());
        viewModel.onScreenOpened();
        viewModel.selectTab(WarehouseWorkspaceViewModel.WorkspaceTab.HISTORY);
        viewModel.historySearchInputProperty().set("pipe");
        viewModel.commitHistorySearch();
        int calls = api.listHistoryCalls.size();

        viewModel.refreshHistory();

        assertEquals(calls + 1, api.listHistoryCalls.size());
        assertEquals("pipe", api.listHistoryCalls.getLast().filter().materialSearch());
    }

    @Test
    void staleAsyncHistoryResponseIsIgnored() throws InterruptedException {
        UUID warehouseId = UUID.randomUUID();
        api.warehouses.add(new WarehouseView(warehouseId, "WH-1", "Main", true));
        api.historyDelayMs = 150;
        api.historyPages.add(
                historyPage(List.of(historyEntry(warehouseId, "RECEIPT", BigDecimal.ONE)), 0, 1));
        api.historyPages.add(
                historyPage(List.of(historyEntry(warehouseId, "MOVE", BigDecimal.TEN)), 0, 1));

        Executor background = Executors.newCachedThreadPool();
        WarehouseWorkspaceViewModel asyncVm =
                new WarehouseWorkspaceViewModel(api, auth, background, Runnable::run);
        asyncVm.onScreenOpened();
        asyncVm.selectTab(WarehouseWorkspaceViewModel.WorkspaceTab.HISTORY);
        Thread.sleep(20);
        asyncVm.refreshHistory();
        Thread.sleep(400);

        assertEquals(1, asyncVm.historyRows().size());
        assertEquals("Перемещение", asyncVm.historyRows().get(0).operationLabel());
    }

    @Test
    void switchingTabsPreservesHistoryAndStockState() {
        UUID warehouseId = UUID.randomUUID();
        UUID destId = UUID.randomUUID();
        api.warehouses.add(new WarehouseView(warehouseId, "WH-1", "Main", true));
        api.tasks.add(task(warehouseId, destId, "TR-H"));
        api.stockPages.add(page(List.of(cellLine(warehouseId, "A-1", "1-01", BigDecimal.TEN)), 0, 1));
        api.historyPages.add(
                historyPage(List.of(historyEntry(warehouseId, "RECEIPT", BigDecimal.ONE)), 0, 1));
        viewModel.onScreenOpened();
        viewModel.selectTab(WarehouseWorkspaceViewModel.WorkspaceTab.STOCK);
        assertEquals(1, viewModel.tableRows().size());
        viewModel.selectTab(WarehouseWorkspaceViewModel.WorkspaceTab.HISTORY);
        assertEquals(1, viewModel.historyRows().size());

        viewModel.selectTab(WarehouseWorkspaceViewModel.WorkspaceTab.STOCK);
        assertEquals(1, viewModel.tableRows().size());
        viewModel.selectTab(WarehouseWorkspaceViewModel.WorkspaceTab.TASKS);
        assertFalse(viewModel.taskRows().isEmpty());
        viewModel.selectTab(WarehouseWorkspaceViewModel.WorkspaceTab.HISTORY);
        assertEquals(1, viewModel.historyRows().size());
    }

    @Test
    void historyTabDoesNotInvokeMutationCommands() {
        UUID warehouseId = UUID.randomUUID();
        api.warehouses.add(new WarehouseView(warehouseId, "WH-1", "Main", true));
        api.historyPages.add(emptyHistoryPage());
        viewModel.onScreenOpened();
        viewModel.selectTab(WarehouseWorkspaceViewModel.WorkspaceTab.HISTORY);
        viewModel.refreshHistory();

        assertEquals(0, api.executeCalls);
        assertEquals(0, api.createWarehouseCalls);
        assertEquals(0, api.sendCommands.size());
        assertEquals(0, api.receiveCommands.size());
        assertEquals(0, api.rejectCommands.size());
        assertEquals(0, api.returnCommands.size());
        assertEquals(0, api.takeTransferTaskInWorkCalls.size());
    }

    @Test
    void historyQuantityFormattingUsesSignExceptMove() {
        assertEquals(
                "+5",
                WarehouseWorkspaceViewModel.formatHistoryQuantity("RECEIPT", new BigDecimal("5")));
        assertEquals(
                "-2",
                WarehouseWorkspaceViewModel.formatHistoryQuantity(
                        "TRANSFER_SEND", new BigDecimal("-2")));
        assertEquals(
                "4", WarehouseWorkspaceViewModel.formatHistoryQuantity("MOVE", new BigDecimal("4")));
        assertEquals(
                "4",
                WarehouseWorkspaceViewModel.formatHistoryQuantity("MOVE", new BigDecimal("-4")));
        assertEquals(
                "+0,5",
                WarehouseWorkspaceViewModel.formatHistoryQuantity(
                        "RECEIPT", new BigDecimal("0.500000")));
        assertEquals(
                "-0,5",
                WarehouseWorkspaceViewModel.formatHistoryQuantity(
                        "TRANSFER_SEND", new BigDecimal("-0.500000")));
        assertEquals(
                "—",
                WarehouseWorkspaceViewModel.formatHistoryQuantity("CONSUMPTION", null));
    }

    @Test
    void allWarehousesModeUsesSingleStockByCellsCall() {
        api.warehouses.add(new WarehouseView(UUID.randomUUID(), "WH-1", "One", true));
        api.warehouses.add(new WarehouseView(UUID.randomUUID(), "WH-2", "Two", true));
        api.stockPages.add(emptyPage());
        viewModel.onScreenOpened();
        viewModel.selectTab(WarehouseWorkspaceViewModel.WorkspaceTab.STOCK);

        assertEquals(1, api.listStockByCellsCalls.size());
        assertEquals(null, api.listStockByCellsCalls.get(0).warehouseId());
    }

    @Test
    void firstLoadQueriesCellLinesThroughPublicApiWhenStockTabSelected() {
        UUID warehouseId = UUID.randomUUID();
        api.warehouses.add(new WarehouseView(warehouseId, "WH-1", "Main", true));
        api.stockPages.add(page(List.of(cellLine(warehouseId, "A-1", "1-01", BigDecimal.TEN)), 0, 1));
        viewModel.selectTab(WarehouseWorkspaceViewModel.WorkspaceTab.STOCK);

        viewModel.onScreenOpened();

        assertEquals(1, api.listMyWarehousesCalls);
        assertEquals(1, api.listStockByCellsCalls.size());
        assertEquals(1, viewModel.tableRows().size());
        assertInstanceOf(WarehouseWorkspaceViewModel.StockRow.class, viewModel.tableRows().get(0));
        assertTrue(viewModel.errorMessageProperty().get().isBlank());
    }

    @Test
    void singleWarehouseAutoSelectedWithoutAllOption() {
        UUID warehouseId = UUID.randomUUID();
        api.warehouses.add(new WarehouseView(warehouseId, "WH-1", "Main", true));
        api.stockPages.add(emptyPage());

        viewModel.onScreenOpened();
        viewModel.selectTab(WarehouseWorkspaceViewModel.WorkspaceTab.STOCK);

        assertEquals(1, viewModel.warehouseFilterOptions().size());
        assertFalse(viewModel.warehouseFilterOptions().stream().anyMatch(o -> o.isAll()));
        assertEquals(warehouseId, viewModel.selectedWarehouseFilterProperty().get().warehouseId());
        assertFalse(viewModel.showWarehouseColumnProperty().get());
    }

    @Test
    void multipleWarehousesIncludeAllMyWarehousesChoice() {
        api.warehouses.add(new WarehouseView(UUID.randomUUID(), "WH-1", "One", true));
        api.warehouses.add(new WarehouseView(UUID.randomUUID(), "WH-2", "Two", true));
        api.stockPages.add(emptyPage());

        viewModel.onScreenOpened();
        viewModel.selectTab(WarehouseWorkspaceViewModel.WorkspaceTab.STOCK);

        assertEquals(3, viewModel.warehouseFilterOptions().size());
        assertTrue(viewModel.warehouseFilterOptions().stream().anyMatch(WarehouseWorkspaceViewModel.WarehouseFilterOption::isAll));
        assertTrue(viewModel.selectedWarehouseFilterProperty().get().isAll());
        assertTrue(viewModel.showWarehouseColumnProperty().get());
        assertSame(
                viewModel.warehouseFilterOptions().stream()
                        .filter(WarehouseWorkspaceViewModel.WarehouseFilterOption::isAll)
                        .findFirst()
                        .orElseThrow(),
                viewModel.selectedWarehouseFilterProperty().get());
    }

    @Test
    void switchingWarehouseReloadsStocksAndResetsCellFilter() {
        UUID wh1 = UUID.randomUUID();
        UUID wh2 = UUID.randomUUID();
        UUID cell1 = UUID.randomUUID();
        api.warehouses.add(new WarehouseView(wh1, "WH-1", "One", true));
        api.warehouses.add(new WarehouseView(wh2, "WH-2", "Two", true));
        api.cellFilterOptionsByWarehouse.put(
                wh1,
                List.of(new WarehouseStockCellFilterOptionView(wh1, "WH-1", "One", cell1, "1-01")));
        api.cellFilterOptionsByWarehouse.put(wh2, List.of());
        api.stockPages.add(emptyPage());
        viewModel.onScreenOpened();
        viewModel.selectTab(WarehouseWorkspaceViewModel.WorkspaceTab.STOCK);
        viewModel.selectCellFilter(viewModel.cellFilterOptions().get(1));
        assertEquals(cell1, viewModel.selectedCellFilterProperty().get().storageCellId());
        int callsAfterOpen = api.listStockByCellsCalls.size();

        WarehouseWorkspaceViewModel.WarehouseFilterOption second =
                viewModel.warehouseFilterOptions().stream()
                        .filter(o -> wh2.equals(o.warehouseId()))
                        .findFirst()
                        .orElseThrow();
        viewModel.selectWarehouseFilter(second);

        assertTrue(api.listStockByCellsCalls.size() > callsAfterOpen);
        assertEquals(wh2, api.listStockByCellsCalls.getLast().warehouseId());
        assertTrue(viewModel.selectedCellFilterProperty().get().isAll());
        assertNull(api.listStockByCellsCalls.getLast().storageCellId());
    }

    @Test
    void searchCommitReloadsWithTrimmedQuery() {
        UUID warehouseId = UUID.randomUUID();
        api.warehouses.add(new WarehouseView(warehouseId, "WH-1", "Main", true));
        api.stockPages.add(emptyPage());
        viewModel.onScreenOpened();
        viewModel.selectTab(WarehouseWorkspaceViewModel.WorkspaceTab.STOCK);

        viewModel.searchInputProperty().set("  profile  ");
        viewModel.commitSearch();

        assertEquals("profile", api.listStockByCellsCalls.getLast().search());
        assertEquals("По выбранным условиям ничего не найдено", viewModel.statusMessageProperty().get());
    }

    @Test
    void paginationUsesPageSizeFifty() {
        UUID warehouseId = UUID.randomUUID();
        api.warehouses.add(new WarehouseView(warehouseId, "WH-1", "Main", true));
        api.stockPages.add(page(List.of(), 0, 120));
        viewModel.onScreenOpened();
        viewModel.selectTab(WarehouseWorkspaceViewModel.WorkspaceTab.STOCK);

        viewModel.nextPage();

        assertEquals(1, viewModel.pageIndexProperty().get());
        assertEquals(50, api.listStockByCellsCalls.getLast().pageSize());
        assertTrue(viewModel.canGoPreviousProperty().get());
        assertTrue(viewModel.canGoNextProperty().get());
    }

    @Test
    void stocksExposeFlatCellRowsWithoutExpansion() {
        UUID warehouseId = UUID.randomUUID();
        UUID cellA = UUID.randomUUID();
        UUID cellB = UUID.randomUUID();
        api.warehouses.add(new WarehouseView(warehouseId, "WH-1", "Main", true));
        api.stockPages.add(
                page(
                        List.of(
                                cellLine(warehouseId, cellA, "1-01", "A100", "Профиль", "12"),
                                cellLine(warehouseId, cellB, "1-04", "A100", "Профиль", "28")),
                        0,
                        2));
        viewModel.onScreenOpened();
        viewModel.selectTab(WarehouseWorkspaceViewModel.WorkspaceTab.STOCK);

        assertEquals(2, viewModel.tableRows().size());
        WarehouseWorkspaceViewModel.StockRow first = viewModel.tableRows().get(0);
        assertEquals("1-01", first.cellCode());
        assertEquals("A100", first.article());
        assertEquals("12", first.quantityText());
        assertEquals("1-04", viewModel.tableRows().get(1).cellCode());
        assertEquals("28", viewModel.tableRows().get(1).quantityText());
    }

    @Test
    void quantityFormattingUsesRussianDecimalSeparator() {
        UUID warehouseId = UUID.randomUUID();
        api.warehouses.add(new WarehouseView(warehouseId, "WH-1", "Main", true));
        api.stockPages.add(
                page(
                        List.of(
                                cellLine(
                                        warehouseId,
                                        UUID.randomUUID(),
                                        "1-01",
                                        "A1",
                                        "Name",
                                        "0.750000")),
                        0,
                        1));
        viewModel.onScreenOpened();
        viewModel.selectTab(WarehouseWorkspaceViewModel.WorkspaceTab.STOCK);
        assertEquals("0,75", viewModel.tableRows().get(0).quantityText());
    }

    @Test
    void selectingCellReloadsStocks() {
        UUID warehouseId = UUID.randomUUID();
        UUID cellId = UUID.randomUUID();
        api.warehouses.add(new WarehouseView(warehouseId, "WH-1", "Main", true));
        api.cellFilterOptionsByWarehouse.put(
                warehouseId,
                List.of(
                        new WarehouseStockCellFilterOptionView(
                                warehouseId, "WH-1", "Main", cellId, "1-01")));
        api.stockPages.add(emptyPage());
        viewModel.onScreenOpened();
        viewModel.selectTab(WarehouseWorkspaceViewModel.WorkspaceTab.STOCK);
        int before = api.listStockByCellsCalls.size();

        viewModel.selectCellFilter(viewModel.cellFilterOptions().get(1));

        assertEquals(before + 1, api.listStockByCellsCalls.size());
        assertEquals(cellId, api.listStockByCellsCalls.getLast().storageCellId());
        assertEquals(
                "В выбранной ячейке нет доступных остатков",
                viewModel.statusMessageProperty().get());
    }

    @Test
    void emptyStockAndAccessDeniedStates() {
        UUID warehouseId = UUID.randomUUID();
        api.warehouses.add(new WarehouseView(warehouseId, "WH-1", "Main", true));
        api.stockPages.add(emptyPage());
        viewModel.onScreenOpened();
        viewModel.selectTab(WarehouseWorkspaceViewModel.WorkspaceTab.STOCK);
        assertEquals(
                "На выбранном складе нет доступных остатков",
                viewModel.statusMessageProperty().get());

        api.denyNextStock = true;
        viewModel.commitSearch();
        assertEquals(WarehouseUiErrorMapper.ACCESS_DENIED, viewModel.errorMessageProperty().get());
    }

    @Test
    void staleAsyncStockResponseIsIgnored() throws InterruptedException {
        UUID warehouseId = UUID.randomUUID();
        api.warehouses.add(new WarehouseView(warehouseId, "WH-1", "Main", true));
        api.stockDelayMs = 150;
        api.stockPages.add(page(List.of(cellLine(warehouseId, "OLD", "1-01", BigDecimal.ONE)), 0, 1));
        api.stockPages.add(
                page(List.of(cellLine(warehouseId, "NEW", "1-02", BigDecimal.TEN)), 0, 1));

        Executor background = Executors.newCachedThreadPool();
        WarehouseWorkspaceViewModel asyncVm =
                new WarehouseWorkspaceViewModel(api, auth, background, Runnable::run);
        asyncVm.onScreenOpened();
        asyncVm.selectTab(WarehouseWorkspaceViewModel.WorkspaceTab.STOCK);
        Thread.sleep(20);
        asyncVm.commitSearch();
        Thread.sleep(400);

        assertEquals(1, asyncVm.tableRows().size());
        WarehouseWorkspaceViewModel.StockRow row = asyncVm.tableRows().get(0);
        assertEquals("NEW", row.article());
    }

    @Test
    void staleAsyncCellFilterChangeIsIgnored() throws InterruptedException {
        UUID warehouseId = UUID.randomUUID();
        UUID cellA = UUID.randomUUID();
        UUID cellB = UUID.randomUUID();
        api.warehouses.add(new WarehouseView(warehouseId, "WH-1", "Main", true));
        api.cellFilterOptionsByWarehouse.put(
                warehouseId,
                List.of(
                        new WarehouseStockCellFilterOptionView(
                                warehouseId, "WH-1", "Main", cellA, "1-01"),
                        new WarehouseStockCellFilterOptionView(
                                warehouseId, "WH-1", "Main", cellB, "1-02")));
        api.stockDelayMs = 150;
        api.stockPages.add(
                page(List.of(cellLine(warehouseId, cellA, "1-01", "A", "A", "1")), 0, 1));
        api.stockPages.add(
                page(List.of(cellLine(warehouseId, cellB, "1-02", "B", "B", "2")), 0, 1));

        Executor background = Executors.newCachedThreadPool();
        WarehouseWorkspaceViewModel asyncVm =
                new WarehouseWorkspaceViewModel(api, auth, background, Runnable::run);
        asyncVm.onScreenOpened();
        asyncVm.selectTab(WarehouseWorkspaceViewModel.WorkspaceTab.STOCK);
        Thread.sleep(20);
        asyncVm.selectCellFilter(asyncVm.cellFilterOptions().get(2));
        Thread.sleep(400);

        assertEquals(1, asyncVm.tableRows().size());
        assertEquals("B", asyncVm.tableRows().get(0).article());
        assertEquals(cellB, asyncVm.selectedCellFilterProperty().get().storageCellId());
    }

    @Test
    void cannotSelectInaccessibleWarehouse() {
        UUID allowed = UUID.randomUUID();
        UUID foreign = UUID.randomUUID();
        api.warehouses.add(new WarehouseView(allowed, "WH-1", "Main", true));
        api.stockPages.add(emptyPage());
        viewModel.onScreenOpened();
        viewModel.selectTab(WarehouseWorkspaceViewModel.WorkspaceTab.STOCK);

        WarehouseWorkspaceViewModel.WarehouseFilterOption foreignOption =
                new WarehouseWorkspaceViewModel.WarehouseFilterOption(foreign, "Foreign");
        viewModel.selectWarehouseFilter(foreignOption);

        assertEquals(allowed, viewModel.selectedWarehouseFilterProperty().get().warehouseId());
    }

    @Test
    void stockSelectionEnablesActionsAndRejectsMixedWarehouses() {
        auth =
                new FakeAuthorization(
                        Set.of(
                                UiShellScreens.WAREHOUSE_VIEW_PERMISSION,
                                UiShellScreens.WAREHOUSE_MOVE_PERMISSION,
                                UiShellScreens.WAREHOUSE_TRANSFER_PERMISSION,
                                UiShellScreens.WAREHOUSE_CONSUMPTION_PERMISSION,
                                UiShellScreens.WAREHOUSE_ADJUSTMENT_PERMISSION));
        viewModel = new WarehouseWorkspaceViewModel(api, auth, Runnable::run, Runnable::run);
        UUID wh1 = UUID.randomUUID();
        UUID wh2 = UUID.randomUUID();
        UUID cell1 = UUID.randomUUID();
        UUID cell2 = UUID.randomUUID();
        api.warehouses.add(new WarehouseView(wh1, "MAIN", "Main", true));
        api.warehouses.add(new WarehouseView(wh2, "SECOND", "Second", true));
        api.stockPages.add(
                page(
                        List.of(
                                cellLine(wh1, cell1, "A-01", "A1", "Mat A", "10"),
                                cellLine(wh1, cell2, "B-01", "B1", "Mat B", "5"),
                                cellLine(wh2, cell1, "C-01", "C1", "Mat C", "3")),
                        0,
                        3));
        viewModel.onScreenOpened();
        viewModel.selectTab(WarehouseWorkspaceViewModel.WorkspaceTab.STOCK);

        assertFalse(viewModel.canMoveSelectedStockProperty().get());
        WarehouseWorkspaceViewModel.StockRow first = viewModel.tableRows().get(0);
        assertEquals("WH-1", first.warehouseLabel());
        first.setSelected(true);
        viewModel.onStockSelectionChanged();
        assertTrue(viewModel.canMoveSelectedStockProperty().get());
        assertTrue(viewModel.canConsumeSelectedStockProperty().get());
        assertTrue(viewModel.canAdjustSelectedStockProperty().get());

        viewModel.tableRows().get(1).setSelected(true);
        viewModel.onStockSelectionChanged();
        assertTrue(viewModel.canMoveSelectedStockProperty().get());
        assertFalse(viewModel.canAdjustSelectedStockProperty().get());

        viewModel.tableRows().get(2).setSelected(true);
        viewModel.onStockSelectionChanged();
        try {
            viewModel.requireSameWarehouseSelectionForMove();
            throw new AssertionError("expected mixed warehouse rejection");
        } catch (IllegalArgumentException ex) {
            assertTrue(ex.getMessage().contains("одного склада"));
        }

        viewModel.clearStockSelection();
        assertFalse(viewModel.canMoveSelectedStockProperty().get());
    }

    @Test
    void requestToProductionEnabledForRegularWarehouseWithProductionDestination() {
        auth =
                new FakeAuthorization(
                        Set.of(
                                UiShellScreens.WAREHOUSE_VIEW_PERMISSION,
                                UiShellScreens.WAREHOUSE_TRANSFER_PERMISSION));
        viewModel = new WarehouseWorkspaceViewModel(api, auth, Runnable::run, Runnable::run);
        UUID source = UUID.randomUUID();
        UUID production = UUID.randomUUID();
        UUID cell = UUID.randomUUID();
        api.warehouses.add(new WarehouseView(source, "MAIN", "Main", true, false));
        api.warehouses.add(new WarehouseView(production, "PROD", "Production", true, true));
        api.stockPages.add(
                page(List.of(cellLine(source, cell, "A-01", "A1", "Mat A", "10")), 0, 1));
        viewModel.onScreenOpened();
        viewModel.selectTab(WarehouseWorkspaceViewModel.WorkspaceTab.STOCK);

        assertFalse(viewModel.canRequestToProductionSelectedStockProperty().get());
        viewModel.tableRows().get(0).setSelected(true);
        viewModel.onStockSelectionChanged();
        assertTrue(viewModel.canRequestToProductionSelectedStockProperty().get());
        assertEquals(1, viewModel.requireSelectionForRequestToProduction().size());
    }

    @Test
    void requestToProductionRejectsMixedWarehousesAndProductionSource() {
        auth =
                new FakeAuthorization(
                        Set.of(
                                UiShellScreens.WAREHOUSE_VIEW_PERMISSION,
                                UiShellScreens.WAREHOUSE_TRANSFER_PERMISSION));
        viewModel = new WarehouseWorkspaceViewModel(api, auth, Runnable::run, Runnable::run);
        UUID wh1 = UUID.randomUUID();
        UUID wh2 = UUID.randomUUID();
        UUID production = UUID.randomUUID();
        UUID cell1 = UUID.randomUUID();
        UUID cell2 = UUID.randomUUID();
        api.warehouses.add(new WarehouseView(wh1, "MAIN", "Main", true, false));
        api.warehouses.add(new WarehouseView(wh2, "SECOND", "Second", true, false));
        api.warehouses.add(new WarehouseView(production, "PROD", "Production", true, true));
        api.stockPages.add(
                page(
                        List.of(
                                cellLine(wh1, cell1, "A-01", "A1", "Mat A", "10"),
                                cellLine(wh2, cell2, "B-01", "B1", "Mat B", "5"),
                                cellLine(production, cell1, "P-01", "P1", "Mat P", "3")),
                        0,
                        3));
        viewModel.onScreenOpened();
        viewModel.selectTab(WarehouseWorkspaceViewModel.WorkspaceTab.STOCK);

        viewModel.tableRows().get(0).setSelected(true);
        viewModel.tableRows().get(1).setSelected(true);
        viewModel.onStockSelectionChanged();
        assertFalse(viewModel.canRequestToProductionSelectedStockProperty().get());
        IllegalArgumentException mixed =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> viewModel.requireSelectionForRequestToProduction());
        assertEquals(
                WarehouseWorkspaceViewModel.REQUEST_MIXED_WAREHOUSE_MESSAGE, mixed.getMessage());

        viewModel.clearStockSelection();
        viewModel.tableRows().get(2).setSelected(true);
        viewModel.onStockSelectionChanged();
        assertFalse(viewModel.canRequestToProductionSelectedStockProperty().get());
        IllegalArgumentException fromProd =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> viewModel.requireSelectionForRequestToProduction());
        assertEquals(
                WarehouseWorkspaceViewModel.REQUEST_PRODUCTION_SOURCE_MESSAGE,
                fromProd.getMessage());
    }

    @Test
    void requestToProductionRequiresPermissionAndProductionWarehouse() {
        UUID source = UUID.randomUUID();
        UUID cell = UUID.randomUUID();
        api.warehouses.add(new WarehouseView(source, "MAIN", "Main", true, false));
        api.stockPages.add(
                page(List.of(cellLine(source, cell, "A-01", "A1", "Mat A", "10")), 0, 1));
        viewModel.onScreenOpened();
        viewModel.selectTab(WarehouseWorkspaceViewModel.WorkspaceTab.STOCK);
        viewModel.tableRows().get(0).setSelected(true);
        viewModel.onStockSelectionChanged();
        assertFalse(viewModel.canRequestToProductionSelectedStockProperty().get());

        FakeWarehouseApi withTransfer = new FakeWarehouseApi();
        FakeAuthorization transferAuth =
                new FakeAuthorization(
                        Set.of(
                                UiShellScreens.WAREHOUSE_VIEW_PERMISSION,
                                UiShellScreens.WAREHOUSE_TRANSFER_PERMISSION));
        WarehouseWorkspaceViewModel transferVm =
                new WarehouseWorkspaceViewModel(
                        withTransfer, transferAuth, Runnable::run, Runnable::run);
        withTransfer.warehouses.add(new WarehouseView(source, "MAIN", "Main", true, false));
        withTransfer.stockPages.add(
                page(List.of(cellLine(source, cell, "A-01", "A1", "Mat A", "10")), 0, 1));
        transferVm.onScreenOpened();
        transferVm.selectTab(WarehouseWorkspaceViewModel.WorkspaceTab.STOCK);
        transferVm.tableRows().get(0).setSelected(true);
        transferVm.onStockSelectionChanged();
        assertFalse(transferVm.canRequestToProductionSelectedStockProperty().get());
        IllegalArgumentException missing =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> transferVm.requireSelectionForRequestToProduction());
        assertEquals(
                WarehouseWorkspaceViewModel.REQUEST_NO_PRODUCTION_WAREHOUSE_MESSAGE,
                missing.getMessage());
    }

    @Test
    void requestToProductionCreatesDraftOnlyAndAggregatesSameMaterial() {
        auth =
                new FakeAuthorization(
                        Set.of(
                                UiShellScreens.WAREHOUSE_VIEW_PERMISSION,
                                UiShellScreens.WAREHOUSE_TRANSFER_PERMISSION));
        viewModel = new WarehouseWorkspaceViewModel(api, auth, Runnable::run, Runnable::run);
        UUID source = UUID.randomUUID();
        UUID production = UUID.randomUUID();
        UUID cellA = UUID.randomUUID();
        UUID cellB = UUID.randomUUID();
        UUID material = UUID.randomUUID();
        api.warehouses.add(new WarehouseView(source, "MAIN", "Main", true, false));
        api.warehouses.add(new WarehouseView(production, "PROD", "Production", true, true));
        api.stockPages.add(
                page(
                        List.of(
                                new WarehouseStockCellLineView(
                                        source,
                                        "MAIN",
                                        "Main",
                                        cellA,
                                        "A-01",
                                        material,
                                        "MAT-001",
                                        "Profile",
                                        "white",
                                        "",
                                        "шт",
                                        new BigDecimal("3")),
                                new WarehouseStockCellLineView(
                                        source,
                                        "MAIN",
                                        "Main",
                                        cellB,
                                        "B-01",
                                        material,
                                        "MAT-001",
                                        "Profile",
                                        "white",
                                        "",
                                        "шт",
                                        new BigDecimal("2"))),
                        0,
                        2));
        viewModel.onScreenOpened();
        viewModel.selectTab(WarehouseWorkspaceViewModel.WorkspaceTab.STOCK);
        viewModel.tableRows().get(0).setSelected(true);
        viewModel.tableRows().get(1).setSelected(true);
        viewModel.onStockSelectionChanged();

        List<WarehouseWorkspaceViewModel.StockMoveLine> lines =
                List.of(
                        WarehouseWorkspaceViewModel.StockMoveLine.from(
                                viewModel.tableRows().get(0), new BigDecimal("3")),
                        WarehouseWorkspaceViewModel.StockMoveLine.from(
                                viewModel.tableRows().get(1), new BigDecimal("2")));
        viewModel.executeRequestToProduction(lines);

        assertEquals(1, api.createTransferDocumentCommands.size());
        assertEquals(0, api.sendCommands.size());
        assertEquals(0, api.executeCalls);
        CreateTransferDocumentCommand command = api.createTransferDocumentCommands.get(0);
        assertEquals(source, command.sourceWarehouseId());
        assertEquals(production, command.destinationWarehouseId());
        assertEquals(1, command.lines().size());
        assertEquals(material, command.lines().get(0).materialReferenceId());
        assertEquals(0, new BigDecimal("5").compareTo(command.lines().get(0).quantity()));
        assertEquals(
                WarehouseWorkspaceViewModel.REQUEST_TO_PRODUCTION_SUCCESS_MESSAGE,
                viewModel.statusMessageProperty().get());
        assertEquals("", viewModel.errorMessageProperty().get());
        TransferDocumentView created = api.documents.values().iterator().next();
        assertEquals("DRAFT", created.documentStatus());
    }

    @Test
    void requestToProductionRejectsQuantityAboveAvailableAndStaleLiveStock() {
        auth =
                new FakeAuthorization(
                        Set.of(
                                UiShellScreens.WAREHOUSE_VIEW_PERMISSION,
                                UiShellScreens.WAREHOUSE_TRANSFER_PERMISSION));
        viewModel = new WarehouseWorkspaceViewModel(api, auth, Runnable::run, Runnable::run);
        UUID source = UUID.randomUUID();
        UUID production = UUID.randomUUID();
        UUID cell = UUID.randomUUID();
        UUID material = UUID.randomUUID();
        api.warehouses.add(new WarehouseView(source, "MAIN", "Main", true, false));
        api.warehouses.add(new WarehouseView(production, "PROD", "Production", true, true));
        api.stockPages.add(
                page(
                        List.of(
                                new WarehouseStockCellLineView(
                                        source,
                                        "MAIN",
                                        "Main",
                                        cell,
                                        "A-01",
                                        material,
                                        "A1",
                                        "Mat A",
                                        "",
                                        "",
                                        "шт",
                                        new BigDecimal("10"))),
                        0,
                        1));
        viewModel.onScreenOpened();
        viewModel.selectTab(WarehouseWorkspaceViewModel.WorkspaceTab.STOCK);
        viewModel.tableRows().get(0).setSelected(true);
        viewModel.onStockSelectionChanged();

        assertThrows(
                IllegalArgumentException.class,
                () ->
                        viewModel.executeRequestToProduction(
                                List.of(
                                        WarehouseWorkspaceViewModel.StockMoveLine.from(
                                                viewModel.tableRows().get(0),
                                                new BigDecimal("11")))));
        assertEquals(0, api.createTransferDocumentCommands.size());

        api.stockByMaterial.add(
                new WarehouseApi.StockView(
                        material,
                        "A1",
                        "Mat A",
                        "",
                        "",
                        "шт",
                        "MAIN",
                        "A-01",
                        new BigDecimal("4"),
                        WarehouseApi.StockStateView.AVAILABLE,
                        "A1",
                        source,
                        cell));
        viewModel.executeRequestToProduction(
                List.of(
                        WarehouseWorkspaceViewModel.StockMoveLine.from(
                                viewModel.tableRows().get(0), new BigDecimal("5"))));
        assertEquals(0, api.createTransferDocumentCommands.size());
        assertEquals(
                WarehouseWorkspaceViewModel.REQUEST_STALE_STOCK_MESSAGE,
                viewModel.errorMessageProperty().get());
    }

    @Test
    void interWarehouseMultiLineMoveCreatesOneDocument() {
        auth =
                new FakeAuthorization(
                        Set.of(
                                UiShellScreens.WAREHOUSE_VIEW_PERMISSION,
                                UiShellScreens.WAREHOUSE_MOVE_PERMISSION,
                                UiShellScreens.WAREHOUSE_TRANSFER_PERMISSION));
        viewModel = new WarehouseWorkspaceViewModel(api, auth, Runnable::run, Runnable::run);
        UUID source = UUID.randomUUID();
        UUID dest = UUID.randomUUID();
        UUID cellA = UUID.randomUUID();
        UUID cellB = UUID.randomUUID();
        UUID materialA = UUID.randomUUID();
        UUID materialB = UUID.randomUUID();
        api.warehouses.add(new WarehouseView(source, "MAIN", "Main", true));
        api.warehouses.add(new WarehouseView(dest, "SECOND", "Second", true));
        api.stockPages.add(
                page(
                        List.of(
                                new WarehouseStockCellLineView(
                                        source,
                                        "MAIN",
                                        "Main",
                                        cellA,
                                        "A-01",
                                        materialA,
                                        "A1",
                                        "Mat A",
                                        "",
                                        "",
                                        "шт",
                                        new BigDecimal("10")),
                                new WarehouseStockCellLineView(
                                        source,
                                        "MAIN",
                                        "Main",
                                        cellB,
                                        "D-01",
                                        materialB,
                                        "B1",
                                        "Mat B",
                                        "",
                                        "",
                                        "шт",
                                        new BigDecimal("5"))),
                        0,
                        2));
        viewModel.onScreenOpened();
        viewModel.selectTab(WarehouseWorkspaceViewModel.WorkspaceTab.STOCK);
        viewModel.tableRows().get(0).setSelected(true);
        viewModel.tableRows().get(1).setSelected(true);
        viewModel.onStockSelectionChanged();

        List<WarehouseWorkspaceViewModel.StockMoveLine> lines =
                List.of(
                        WarehouseWorkspaceViewModel.StockMoveLine.from(
                                viewModel.tableRows().get(0), new BigDecimal("4")),
                        WarehouseWorkspaceViewModel.StockMoveLine.from(
                                viewModel.tableRows().get(1), new BigDecimal("2.5")));
        viewModel.executeInterWarehouseMove(lines, dest);

        assertEquals(1, api.sendCommands.size());
        assertEquals(2, api.sendCommands.get(0).sourceAllocations().size());
        assertEquals(1, api.documents.size());
    }

    @Test
    void noMutationApiIsCalled() {
        UUID warehouseId = UUID.randomUUID();
        api.warehouses.add(new WarehouseView(warehouseId, "WH-1", "Main", true));
        api.stockPages.add(emptyPage());
        viewModel.onScreenOpened();
        viewModel.selectTab(WarehouseWorkspaceViewModel.WorkspaceTab.STOCK);
        viewModel.commitSearch();
        viewModel.nextPage();

        assertEquals(0, api.executeCalls);
        assertEquals(0, api.createWarehouseCalls);
    }

    @Test
    void preparationLoadsSuggestionsIntoEditRows() {
        PreparationFixture fx = openPreparation();
        assertEquals(1, viewModel.actionLines().size());
        SourceAllocationEditRow row = (SourceAllocationEditRow) viewModel.actionLines().get(0);
        assertEquals(fx.lineId, row.lineId());
        assertEquals(fx.cellA, row.storageCellProperty().get().id());
        assertEquals("10", row.quantityTextProperty().get());
        assertTrue(viewModel.taskDetailsTextProperty().get().contains("TR-PREP"));
        assertEquals(1, api.suggestCalls.size());
        assertEquals(1, api.listStorageCellsCalls);
    }

    @Test
    void preparationAllowsOverrideSourceCellAndQuantity() {
        PreparationFixture fx = openPreparation();
        SourceAllocationEditRow row = (SourceAllocationEditRow) viewModel.actionLines().get(0);
        StorageCellChoice other =
                viewModel.actionCellChoices().stream()
                        .filter(c -> fx.cellB.equals(c.id()))
                        .findFirst()
                        .orElseThrow();
        row.storageCellProperty().set(other);
        row.quantityTextProperty().set("7");
        assertEquals(fx.cellB, row.storageCellProperty().get().id());
        assertEquals("7", row.quantityTextProperty().get());
        assertTrue(viewModel.canSendSelectedTaskProperty().get());
    }

    @Test
    void preparationFullSendMapsCommandAndReloadsInbox() {
        PreparationFixture fx = openPreparation();
        int tasksBefore = api.listMyWarehouseTasksCalls.size();
        viewModel.sendSelectedTask();

        assertEquals(1, api.sendCommands.size());
        SendTransferDocumentCommand command = api.sendCommands.get(0);
        assertEquals(fx.documentId, command.documentId());
        assertEquals(3L, command.expectedDocumentVersion());
        assertEquals(5L, command.expectedPayloadRevision());
        assertEquals(1, command.sourceAllocations().size());
        TransferDocumentSourceAllocationInput alloc = command.sourceAllocations().get(0);
        assertEquals(fx.lineId, alloc.lineId());
        assertEquals(fx.cellA, alloc.sourceStorageCellId());
        assertEquals(0, new BigDecimal("10").compareTo(alloc.quantity()));
        assertTrue(api.listMyWarehouseTasksCalls.size() > tasksBefore);
        assertTrue(viewModel.statusMessageProperty().get().startsWith("Передано:"));
    }

    @Test
    void preparationPartialSendMapsLowerQtyWithoutInventingContinuation() {
        PreparationFixture fx = openPreparation();
        SourceAllocationEditRow row = (SourceAllocationEditRow) viewModel.actionLines().get(0);
        row.quantityTextProperty().set("4");
        api.sendResultContinuationId = UUID.randomUUID();

        viewModel.sendSelectedTask();

        assertEquals(1, api.sendCommands.size());
        assertEquals(0, new BigDecimal("4").compareTo(api.sendCommands.get(0).sourceAllocations().get(0).quantity()));
        assertTrue(viewModel.statusMessageProperty().get().contains("Создано дополнительное перемещение."));
        assertNull(api.sendCommands.get(0).sourceAllocations().stream()
                .map(TransferDocumentSourceAllocationInput::quantity)
                .filter(q -> q.compareTo(new BigDecimal("6")) == 0)
                .findFirst()
                .orElse(null));
    }

    @Test
    void preparationStaleRevisionShowsStaleAndReloadsTasks() {
        openPreparation();
        int tasksBefore = api.listMyWarehouseTasksCalls.size();
        api.sendThrows = new IllegalStateException("stale document version");

        viewModel.sendSelectedTask();

        assertEquals(1, api.sendCommands.size());
        assertEquals(WarehouseUiErrorMapper.STALE_STATE, viewModel.taskDialogErrorMessageProperty().get());
        assertTrue(viewModel.errorMessageProperty().get().isBlank());
        assertTrue(api.listMyWarehouseTasksCalls.size() > tasksBefore);
    }

    @Test
    void taskDialogSendFailureShowsDialogErrorOnly() {
        openPreparation();
        api.sendThrows =
                new InvalidWarehouseStateException(
                        "Insufficient stock for transfer send: available=0.000000, requested=1.000000");

        viewModel.sendSelectedTask();

        assertEquals(
                "Недостаточно материала на складе. Доступно: 0. Запрошено: 1.",
                viewModel.taskDialogErrorMessageProperty().get());
        assertTrue(viewModel.errorMessageProperty().get().isBlank());
        assertTrue(viewModel.isTaskDialogOpen());
    }

    @Test
    void taskDialogReceiveRejectReturnFailuresUseDialogErrorOnly() {
        ReceiptFixture receipt = openReceipt();
        ReceiveAllocationEditRow receiveRow =
                (ReceiveAllocationEditRow) viewModel.actionLines().get(0);
        receiveRow.storageCellProperty().set(choice(viewModel.actionCellChoices(), receipt.destCell));
        api.receiveThrows =
                new InvalidWarehouseStateException(
                        "Insufficient IN_TRANSIT stock for transfer receive: available=0.000000, requested=2.000000");
        viewModel.receiveSelectedTask();
        assertEquals(
                "Недостаточно материала на складе. Доступно: 0. Запрошено: 2.",
                viewModel.taskDialogErrorMessageProperty().get());
        assertTrue(viewModel.errorMessageProperty().get().isBlank());

        api.receiveThrows = null;
        api.rejectThrows = new IllegalStateException("database locked");
        viewModel.rejectSelectedTask("брак", true);
        assertEquals(
                WarehouseUiErrorMapper.text(api.rejectThrows),
                viewModel.taskDialogErrorMessageProperty().get());
        assertTrue(viewModel.errorMessageProperty().get().isBlank());

        api.tasks.clear();
        api.documents.clear();
        api.returnPlans.clear();
        openReturn();
        api.returnThrows =
                new InvalidWarehouseStateException(
                        "Insufficient IN_TRANSIT stock for transfer return: available=1.500000, requested=3.000000");
        viewModel.returnSelectedTask();
        assertEquals(
                "Недостаточно материала на складе. Доступно: 1,5. Запрошено: 3.",
                viewModel.taskDialogErrorMessageProperty().get());
        assertTrue(viewModel.errorMessageProperty().get().isBlank());
    }

    @Test
    void closingTaskDialogClearsDialogErrorWithoutStaleWorkspaceBanner() {
        openPreparation();
        api.sendThrows =
                new InvalidWarehouseStateException(
                        "Insufficient stock for transfer send: available=0.000000, requested=1.000000");
        viewModel.sendSelectedTask();
        assertFalse(viewModel.taskDialogErrorMessageProperty().get().isBlank());

        viewModel.setTaskDialogOpen(false);

        assertTrue(viewModel.taskDialogErrorMessageProperty().get().isBlank());
        assertTrue(viewModel.errorMessageProperty().get().isBlank());
    }

    @Test
    void mainScreenOperationFailureKeepsWorkspaceError() {
        auth =
                new FakeAuthorization(
                        Set.of(
                                UiShellScreens.WAREHOUSE_VIEW_PERMISSION,
                                UiShellScreens.WAREHOUSE_TRANSFER_PERMISSION));
        viewModel = new WarehouseWorkspaceViewModel(api, auth, Runnable::run, Runnable::run);
        UUID source = UUID.randomUUID();
        UUID dest = UUID.randomUUID();
        UUID cell = UUID.randomUUID();
        UUID material = UUID.randomUUID();
        api.warehouses.add(new WarehouseView(source, "MAIN", "Main", true));
        api.warehouses.add(new WarehouseView(dest, "SECOND", "Second", true));
        api.stockPages.add(
                page(
                        List.of(
                                new WarehouseStockCellLineView(
                                        source,
                                        "MAIN",
                                        "Main",
                                        cell,
                                        "A-01",
                                        material,
                                        "A1",
                                        "Mat",
                                        "",
                                        "",
                                        "шт",
                                        new BigDecimal("1"))),
                        0,
                        1));
        viewModel.onScreenOpened();
        viewModel.selectTab(WarehouseWorkspaceViewModel.WorkspaceTab.STOCK);
        viewModel.tableRows().get(0).setSelected(true);
        viewModel.onStockSelectionChanged();
        api.sendThrows =
                new InvalidWarehouseStateException(
                        "Insufficient stock for transfer send: available=0.000000, requested=1.000000");

        viewModel.executeInterWarehouseMove(
                List.of(
                        WarehouseWorkspaceViewModel.StockMoveLine.from(
                                viewModel.tableRows().get(0), new BigDecimal("1"))),
                dest);

        assertEquals(
                "Недостаточно материала на складе. Доступно: 0. Запрошено: 1.",
                viewModel.errorMessageProperty().get());
        assertTrue(viewModel.taskDialogErrorMessageProperty().get().isBlank());
        assertFalse(viewModel.isTaskDialogOpen());
    }

    @Test
    void preparationDoubleSubmitIgnoresSecondWhileInFlight() throws Exception {
        PreparationFixture fx = new PreparationFixture();
        stubPreparation(fx);
        CountDownLatch started = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        api.sendBlock =
                () -> {
                    started.countDown();
                    release.await(5, TimeUnit.SECONDS);
                };
        java.util.concurrent.ExecutorService background = Executors.newSingleThreadExecutor();
        try {
            auth = transferAuth();
            viewModel = new WarehouseWorkspaceViewModel(api, auth, background, Runnable::run);
            viewModel.onScreenOpened();
            awaitCondition(() -> !viewModel.taskRows().isEmpty(), 5000);
            viewModel.openTaskDialogDetails(viewModel.taskRows().get(0));
            awaitCondition(
                    () ->
                            !viewModel.actionLines().isEmpty()
                                    && viewModel.canSendSelectedTaskProperty().get(),
                    5000);

            viewModel.sendSelectedTask();
            assertTrue(started.await(5, TimeUnit.SECONDS), "send API was not invoked");
            assertTrue(viewModel.commandInFlightProperty().get());
            viewModel.sendSelectedTask();
            release.countDown();
            awaitCondition(() -> !viewModel.commandInFlightProperty().get(), 5000);

            assertEquals(1, api.sendCommands.size());
        } finally {
            release.countDown();
            background.shutdownNow();
        }
    }

    @Test
    void receiptLoadsSentLinesAndAllowsDestinationCell() {
        ReceiptFixture fx = openReceipt();
        assertEquals(1, viewModel.actionLines().size());
        ReceiveAllocationEditRow row = (ReceiveAllocationEditRow) viewModel.actionLines().get(0);
        assertEquals("8", row.referenceQuantityText());
        assertEquals("8", row.quantityTextProperty().get());
        StorageCellChoice dest =
                viewModel.actionCellChoices().stream()
                        .filter(c -> fx.destCell.equals(c.id()))
                        .findFirst()
                        .orElseThrow();
        row.storageCellProperty().set(dest);
        assertTrue(viewModel.canReceiveSelectedTaskProperty().get());
        assertTrue(viewModel.canRejectSelectedTaskProperty().get());
    }

    @Test
    void receiptMultiCellReceiveMapsTwoRowsSameLine() {
        ReceiptFixture fx = openReceipt();
        ReceiveAllocationEditRow first = (ReceiveAllocationEditRow) viewModel.actionLines().get(0);
        first.quantityTextProperty().set("3");
        first.storageCellProperty()
                .set(choice(viewModel.actionCellChoices(), fx.destCell));
        viewModel.addReceiveAllocationForLine(fx.lineId);
        assertEquals(2, viewModel.actionLines().size());
        ReceiveAllocationEditRow second = (ReceiveAllocationEditRow) viewModel.actionLines().get(1);
        second.quantityTextProperty().set("5");
        second.storageCellProperty()
                .set(choice(viewModel.actionCellChoices(), fx.destCellB));

        viewModel.receiveSelectedTask();

        assertEquals(1, api.receiveCommands.size());
        List<TransferDocumentDestinationAllocationInput> allocs =
                api.receiveCommands.get(0).destinationAllocations();
        assertEquals(2, allocs.size());
        assertEquals(fx.lineId, allocs.get(0).lineId());
        assertEquals(fx.lineId, allocs.get(1).lineId());
        assertEquals(fx.destCell, allocs.get(0).destinationStorageCellId());
        assertEquals(fx.destCellB, allocs.get(1).destinationStorageCellId());
    }

    @Test
    void receiptFullAndPartialReceive() {
        ReceiptFixture fx = openReceipt();
        ReceiveAllocationEditRow row = (ReceiveAllocationEditRow) viewModel.actionLines().get(0);
        row.storageCellProperty().set(choice(viewModel.actionCellChoices(), fx.destCell));
        viewModel.receiveSelectedTask();
        assertEquals(1, api.receiveCommands.size());
        assertEquals(0, new BigDecimal("8").compareTo(api.receiveCommands.get(0).destinationAllocations().get(0).quantity()));
        assertEquals("Принято: 8", viewModel.statusMessageProperty().get());

        openReceipt();
        row = (ReceiveAllocationEditRow) viewModel.actionLines().get(0);
        row.quantityTextProperty().set("2");
        row.storageCellProperty().set(choice(viewModel.actionCellChoices(), fx.destCell));
        viewModel.receiveSelectedTask();
        assertEquals(2, api.receiveCommands.size());
        assertEquals(0, new BigDecimal("2").compareTo(api.receiveCommands.get(1).destinationAllocations().get(0).quantity()));
        assertEquals("Принято: 2", viewModel.statusMessageProperty().get());
    }

    @Test
    void receiveSuccessDoesNotReplaceEmptyTasksTableHint() {
        ReceiptFixture fx = openReceipt();
        ReceiveAllocationEditRow row = (ReceiveAllocationEditRow) viewModel.actionLines().get(0);
        row.storageCellProperty().set(choice(viewModel.actionCellChoices(), fx.destCell));
        api.tasks.clear();

        viewModel.receiveSelectedTask();

        assertEquals("Принято: 8", viewModel.statusMessageProperty().get());
        assertEquals(
                "Нет задач, требующих вашего действия",
                viewModel.tableEmptyMessageProperty().get());
        assertFalse(viewModel.tableEmptyMessageProperty().get().startsWith("Принято:"));
        assertTrue(viewModel.taskRows().isEmpty());
    }

    @Test
    void receiptBlocksAcceptGreaterThanSent() {
        ReceiptFixture fx = openReceipt();
        ReceiveAllocationEditRow row = (ReceiveAllocationEditRow) viewModel.actionLines().get(0);
        row.quantityTextProperty().set("9");
        row.storageCellProperty().set(choice(viewModel.actionCellChoices(), fx.destCell));
        assertFalse(viewModel.canReceiveSelectedTaskProperty().get());
    }

    /**
     * After Stage 3.5.7 shortfall send (requested 100, sent 98), Warehouse shrinks the POSTED
     * document line to actual sent. Receipt UI must use that persisted line quantity — not
     * reconstruct {@code requested - continuation}.
     */
    @Test
    void receiptAfterShortfallUsesPersistedSentQuantityNotOriginalRequest() {
        auth = transferAuth();
        viewModel = new WarehouseWorkspaceViewModel(api, auth, Runnable::run, Runnable::run);
        UUID documentId = UUID.randomUUID();
        UUID sourceId = UUID.randomUUID();
        UUID destId = UUID.randomUUID();
        UUID materialId = UUID.randomUUID();
        UUID lineId = UUID.randomUUID();
        UUID destCell = UUID.randomUUID();
        // Post-shortfall Warehouse read state only (actual sent = 98). Original request 100 is
        // intentionally absent — UI must not need it or continuation qty.
        api.warehouses.add(new WarehouseView(destId, "DST", "Dest", true));
        api.materials.add(new MaterialReferenceView(materialId, "ART-SF", "Profile", "", "", "м"));
        api.cellsByWarehouse.put(
                destId, List.of(new StorageCellView(destCell, destId, "D-01", true)));
        api.documents.put(
                documentId,
                document(
                        documentId,
                        sourceId,
                        destId,
                        List.of(
                                new TransferDocumentLineView(lineId, materialId, new BigDecimal("98"), 1, "", "", "", "", "")),
                        3L,
                        6L,
                        20L));
        api.tasks.add(
                task(
                        documentId,
                        sourceId,
                        destId,
                        "TR-SF-RCV",
                        WarehouseTaskKind.TRANSFER_RECEIPT,
                        WarehouseTaskState.IN_WORK,
                        UUID.randomUUID()));

        viewModel.onScreenOpened();
        viewModel.openTaskDialogDetails(viewModel.taskRows().get(0));

        assertEquals(1, viewModel.actionLines().size());
        ReceiveAllocationEditRow row = (ReceiveAllocationEditRow) viewModel.actionLines().get(0);
        assertEquals(0, new BigDecimal("98").compareTo(row.sentQuantity()));
        assertEquals("98", row.referenceQuantityText());
        assertEquals("98", row.quantityTextProperty().get());

        StorageCellChoice cell = choice(viewModel.actionCellChoices(), destCell);
        row.storageCellProperty().set(cell);

        row.quantityTextProperty().set("98");
        assertTrue(viewModel.canReceiveSelectedTaskProperty().get(), "receive 98 must be valid");

        row.quantityTextProperty().set("97");
        assertTrue(viewModel.canReceiveSelectedTaskProperty().get(), "receive 97 must be valid");

        row.quantityTextProperty().set("99");
        assertFalse(viewModel.canReceiveSelectedTaskProperty().get(), "receive 99 must be invalid");

        row.quantityTextProperty().set("100");
        assertFalse(viewModel.canReceiveSelectedTaskProperty().get(), "receive 100 must be invalid");
    }

    @Test
    void rejectBlankReasonBlockedAndTrimmedReasonPassed() {
        openReceipt();
        int before = api.rejectCommands.size();
        viewModel.rejectSelectedTask("   ", true);
        assertEquals(before, api.rejectCommands.size());
        assertEquals(
                WarehouseUiErrorMapper.VALIDATION,
                viewModel.taskDialogErrorMessageProperty().get());
        assertTrue(viewModel.errorMessageProperty().get().isBlank());

        viewModel.rejectSelectedTask("  брак  ", true);
        assertEquals(1, api.rejectCommands.size());
        assertEquals("брак", api.rejectCommands.get(0).rejectionReason());
        assertEquals(true, api.rejectCommands.get(0).resupplyRequired());
    }

    @Test
    void returnLoadsOutstandingDefaultsAndIgnoresQuantityEdit() {
        ReturnFixture fx = openReturn();
        assertEquals(1, viewModel.actionLines().size());
        ReturnAllocationEditRow row = (ReturnAllocationEditRow) viewModel.actionLines().get(0);
        assertEquals("6", row.referenceQuantityText());
        assertEquals(fx.defaultCell, row.storageCellProperty().get().id());
        assertFalse(row.quantityEditable());
        row.quantityTextProperty().set("999");
        assertEquals("6", row.quantityTextProperty().get());
        StorageCellChoice alt = choice(viewModel.actionCellChoices(), fx.altCell);
        row.storageCellProperty().set(alt);
        assertEquals(fx.altCell, row.storageCellProperty().get().id());
    }

    @Test
    void returnCommandUsesEmptyAllocationsForDefaultsAndFullListOnOverride() {
        ReturnFixture fx = openReturn();
        viewModel.returnSelectedTask();
        assertEquals(1, api.returnCommands.size());
        assertTrue(api.returnCommands.get(0).returnAllocations().isEmpty());

        openReturn();
        ReturnAllocationEditRow row = (ReturnAllocationEditRow) viewModel.actionLines().get(0);
        row.storageCellProperty().set(choice(viewModel.actionCellChoices(), fx.altCell));
        viewModel.returnSelectedTask();
        assertEquals(2, api.returnCommands.size());
        List<TransferDocumentReturnAllocationInput> allocs =
                api.returnCommands.get(1).returnAllocations();
        assertEquals(1, allocs.size());
        assertEquals(fx.lineId, allocs.get(0).lineId());
        assertEquals(fx.altCell, allocs.get(0).returnStorageCellId());
        assertEquals(0, new BigDecimal("6").compareTo(allocs.get(0).quantity()));
    }

    @Test
    void returnSuccessReloadsAndStaleHandled() {
        openReturn();
        api.tasks.clear();
        int before = api.listMyWarehouseTasksCalls.size();
        viewModel.returnSelectedTask();
        assertTrue(api.listMyWarehouseTasksCalls.size() > before);
        assertTrue(viewModel.taskRows().isEmpty());
        assertEquals("Материалы возвращены", viewModel.statusMessageProperty().get());
        assertFalse(viewModel.statusMessageProperty().get().contains("CLOSED"));

        ReturnFixture fx = openReturn();
        api.returnThrows = new IllegalStateException("stale operational revision");
        before = api.listMyWarehouseTasksCalls.size();
        viewModel.returnSelectedTask();
        assertEquals(
                WarehouseUiErrorMapper.STALE_STATE,
                viewModel.taskDialogErrorMessageProperty().get());
        assertTrue(viewModel.errorMessageProperty().get().isBlank());
        assertTrue(api.listMyWarehouseTasksCalls.size() > before);
        assertNotNull(fx.documentId);
    }

    @Test
    void inWorkWorkerDisplayDoesNotShowUuid() {
        UUID sourceId = UUID.randomUUID();
        UUID destId = UUID.randomUUID();
        UUID worker = UUID.randomUUID();
        api.warehouses.add(new WarehouseView(sourceId, "WH-1", "Main", true));
        api.tasks.add(
                task(
                        UUID.randomUUID(),
                        sourceId,
                        destId,
                        "TR-W",
                        WarehouseTaskKind.TRANSFER_PREPARATION,
                        WarehouseTaskState.IN_WORK,
                        worker));
        viewModel.onScreenOpened();
        assertEquals("В работе", viewModel.taskRows().get(0).workerDisplay());
        assertFalse(viewModel.taskRows().get(0).workerDisplay().contains(worker.toString()));
    }

    @Test
    void taskOrderColumnShowsAuthoritativeOrderNumberOrDash() {
        UUID sourceId = UUID.randomUUID();
        UUID destId = UUID.randomUUID();
        api.warehouses.add(new WarehouseView(sourceId, "WH-1", "Main", true));
        api.tasks.add(
                task(
                        UUID.randomUUID(),
                        sourceId,
                        destId,
                        "TR-MR",
                        "25117297",
                        WarehouseTaskKind.TRANSFER_PREPARATION,
                        WarehouseTaskState.NEW,
                        null));
        api.tasks.add(
                task(
                        UUID.randomUUID(),
                        sourceId,
                        destId,
                        "TR-MANUAL",
                        null,
                        WarehouseTaskKind.TRANSFER_PREPARATION,
                        WarehouseTaskState.NEW,
                        null));
        viewModel.onScreenOpened();
        assertEquals("25117297", viewModel.taskRows().get(0).orderNumberText());
        assertEquals("—", viewModel.taskRows().get(1).orderNumberText());
    }

    @Test
    void moveDialogSupportFormatsTotalsByUnitSameAndMixed() {
        UUID warehouseId = UUID.randomUUID();
        WarehouseWorkspaceViewModel.StockRow meters =
                WarehouseWorkspaceViewModel.StockRow.from(
                        new WarehouseStockCellLineView(
                                warehouseId,
                                "WH",
                                "Main",
                                UUID.randomUUID(),
                                "A-01",
                                UUID.randomUUID(),
                                "A1",
                                "Pipe",
                                "",
                                "",
                                "м",
                                new BigDecimal("12")));
        WarehouseWorkspaceViewModel.StockRow metersMore =
                WarehouseWorkspaceViewModel.StockRow.from(
                        new WarehouseStockCellLineView(
                                warehouseId,
                                "WH",
                                "Main",
                                UUID.randomUUID(),
                                "A-02",
                                UUID.randomUUID(),
                                "A2",
                                "Pipe2",
                                "",
                                "",
                                "м",
                                new BigDecimal("3")));
        WarehouseWorkspaceViewModel.StockRow pieces =
                WarehouseWorkspaceViewModel.StockRow.from(
                        new WarehouseStockCellLineView(
                                warehouseId,
                                "WH",
                                "Main",
                                UUID.randomUUID(),
                                "B-01",
                                UUID.randomUUID(),
                                "B1",
                                "Bolt",
                                "",
                                "",
                                "шт",
                                new BigDecimal("3")));
        assertEquals(
                "15 м.",
                WarehouseMoveDialogSupport.formatQuantityTotalsByUnit(List.of(meters, metersMore)));
        assertEquals(
                "12 м.; 3 шт.",
                WarehouseMoveDialogSupport.formatQuantityTotalsByUnit(List.of(meters, pieces)));
        assertEquals("—", WarehouseMoveDialogSupport.displayOrDash(""));
        assertEquals("red", WarehouseMoveDialogSupport.displayOrDash("red"));
    }

    @Test
    void destinationWarehouseChoicesAreAllActiveNotOnlyResponsible() {
        UUID mainId = UUID.randomUUID();
        UUID secondId = UUID.randomUUID();
        UUID inactiveId = UUID.randomUUID();
        api.warehouses.clear();
        api.warehouses.add(new WarehouseView(mainId, "MAIN", "Main", true, false));
        api.warehouses.add(new WarehouseView(secondId, "SECOND", "Second", true, false));
        api.warehouses.add(new WarehouseView(inactiveId, "OLD", "Old", false, false));
        api.myWarehouseIds = Set.of(mainId);

        List<WarehouseChoice> destinations = viewModel.listActiveWarehouseChoices();
        assertEquals(2, destinations.size());
        assertTrue(destinations.stream().anyMatch(c -> secondId.equals(c.id())));
        assertTrue(destinations.stream().anyMatch(c -> mainId.equals(c.id())));
        assertFalse(destinations.stream().anyMatch(c -> inactiveId.equals(c.id())));

        List<WarehouseChoice> responsible = viewModel.listResponsibleWarehouseChoices();
        assertEquals(1, responsible.size());
        assertEquals(mainId, responsible.get(0).id());
    }

    @Test
    void moveDialogSupportValidatesQuantityAndSelfMove() {
        BigDecimal available = new BigDecimal("10");
        assertEquals(
                0,
                new BigDecimal("0.5")
                        .compareTo(WarehouseMoveDialogSupport.parseMoveQuantity("0,5", available)));
        assertEquals(
                0,
                new BigDecimal("0.5")
                        .compareTo(WarehouseMoveDialogSupport.parseMoveQuantity("0.5", available)));
        assertThrows(
                IllegalArgumentException.class,
                () -> WarehouseMoveDialogSupport.parseMoveQuantity("0", available));
        assertThrows(
                IllegalArgumentException.class,
                () -> WarehouseMoveDialogSupport.parseMoveQuantity("11", available));
        UUID cell = UUID.randomUUID();
        assertThrows(
                IllegalArgumentException.class,
                () -> WarehouseMoveDialogSupport.validateNotSelfMove(cell, cell));
        WarehouseMoveDialogSupport.validateNotSelfMove(cell, UUID.randomUUID());
    }

    @Test
    void warehouseAndCellAllSelectorsKeepListIdentityAfterReload() {
        api.warehouses.add(new WarehouseView(UUID.randomUUID(), "WH-1", "One", true));
        api.warehouses.add(new WarehouseView(UUID.randomUUID(), "WH-2", "Two", true));
        api.stockPages.add(emptyPage());
        viewModel.onScreenOpened();
        assertEquals(
                WarehouseWorkspaceViewModel.WarehouseFilterOption.ALL_LABEL,
                viewModel.selectedWarehouseFilterProperty().get().label());
        assertSame(
                viewModel.warehouseFilterOptions().stream()
                        .filter(WarehouseWorkspaceViewModel.WarehouseFilterOption::isAll)
                        .findFirst()
                        .orElseThrow(),
                viewModel.selectedWarehouseFilterProperty().get());

        viewModel.selectTab(WarehouseWorkspaceViewModel.WorkspaceTab.STOCK);
        assertEquals(
                WarehouseWorkspaceViewModel.CellFilterOption.ALL_LABEL,
                viewModel.selectedCellFilterProperty().get().label());
        assertSame(
                viewModel.cellFilterOptions().get(0),
                viewModel.selectedCellFilterProperty().get());
        assertTrue(viewModel.cellFilterOptions().get(0).isAll());

        viewModel.onScreenOpened();
        assertSame(
                viewModel.warehouseFilterOptions().stream()
                        .filter(WarehouseWorkspaceViewModel.WarehouseFilterOption::isAll)
                        .findFirst()
                        .orElseThrow(),
                viewModel.selectedWarehouseFilterProperty().get());
    }

    @Test
    void receiveInvalidatesStockWithoutReloadUntilStockTabSelected() {
        auth = transferAuth();
        viewModel = new WarehouseWorkspaceViewModel(api, auth, Runnable::run, Runnable::run);
        ReceiptFixture fx = new ReceiptFixture();
        api.warehouses.add(new WarehouseView(fx.destId, "DST", "Dest", true));
        api.materials.add(
                new MaterialReferenceView(fx.materialId, "ART-R", "Panel", "", "", "шт"));
        api.cellsByWarehouse.put(
                fx.destId,
                List.of(
                        new StorageCellView(fx.destCell, fx.destId, "D-01", true),
                        new StorageCellView(fx.destCellB, fx.destId, "D-02", true)));
        api.documents.put(
                fx.documentId,
                document(
                        fx.documentId,
                        fx.sourceId,
                        fx.destId,
                        List.of(
                                new TransferDocumentLineView(fx.lineId, fx.materialId, new BigDecimal("8"), 1, "", "", "", "", "")),
                        2L,
                        4L,
                        11L));
        api.tasks.add(
                task(
                        fx.documentId,
                        fx.sourceId,
                        fx.destId,
                        "TR-RCV",
                        WarehouseTaskKind.TRANSFER_RECEIPT,
                        WarehouseTaskState.IN_WORK,
                        UUID.randomUUID()));
        api.stockPages.add(emptyPage());
        api.stockPages.add(emptyPage());

        viewModel.onScreenOpened();
        viewModel.selectTab(WarehouseWorkspaceViewModel.WorkspaceTab.STOCK);
        assertTrue(viewModel.isStockLoadedForCurrentFilter());
        int stockCallsAfterLoad = api.listStockByCellsCalls.size();

        viewModel.selectTab(WarehouseWorkspaceViewModel.WorkspaceTab.TASKS);
        viewModel.openTaskDialogDetails(viewModel.taskRows().get(0));
        ReceiveAllocationEditRow row = (ReceiveAllocationEditRow) viewModel.actionLines().get(0);
        row.storageCellProperty().set(choice(viewModel.actionCellChoices(), fx.destCell));
        viewModel.receiveSelectedTask();

        assertFalse(viewModel.isStockLoadedForCurrentFilter());
        assertEquals(stockCallsAfterLoad, api.listStockByCellsCalls.size());

        viewModel.selectTab(WarehouseWorkspaceViewModel.WorkspaceTab.STOCK);
        assertTrue(viewModel.isStockLoadedForCurrentFilter());
        assertEquals(stockCallsAfterLoad + 1, api.listStockByCellsCalls.size());
    }

    @Test
    void sendInvalidatesStockLoadedFlag() {
        PreparationFixture fx = openPreparation();
        SourceAllocationEditRow row = (SourceAllocationEditRow) viewModel.actionLines().get(0);
        row.storageCellProperty().set(choice(viewModel.actionCellChoices(), fx.cellA));
        row.quantityTextProperty().set("10");
        api.stockPages.add(emptyPage());
        viewModel.selectTab(WarehouseWorkspaceViewModel.WorkspaceTab.STOCK);
        assertTrue(viewModel.isStockLoadedForCurrentFilter());
        int calls = api.listStockByCellsCalls.size();
        viewModel.selectTab(WarehouseWorkspaceViewModel.WorkspaceTab.TASKS);
        viewModel.sendSelectedTask();
        assertFalse(viewModel.isStockLoadedForCurrentFilter());
        assertEquals(calls, api.listStockByCellsCalls.size());
    }

    @Test
    void taskQuantityUsesDecimalUiFormatAndStatusFormatting() {
        assertEquals(
                "Принято: 1",
                WarehouseWorkspaceViewModel.formatReceiveSuccess(
                        new TransferDocumentReceiveResult(
                                UUID.randomUUID(),
                                "COMPLETED",
                                1L,
                                "SETTLED",
                                "ACCEPTED",
                                1L,
                                List.of(),
                                null),
                        List.of(
                                new TransferDocumentDestinationAllocationInput(
                                        UUID.randomUUID(),
                                        UUID.randomUUID(),
                                        new BigDecimal("1.000000")))));
        assertEquals(
                "Принято: 0,5",
                WarehouseWorkspaceViewModel.formatReceiveSuccess(
                        new TransferDocumentReceiveResult(
                                UUID.randomUUID(),
                                "COMPLETED",
                                1L,
                                "SETTLED",
                                "ACCEPTED",
                                1L,
                                List.of(),
                                null),
                        List.of(
                                new TransferDocumentDestinationAllocationInput(
                                        UUID.randomUUID(),
                                        UUID.randomUUID(),
                                        new BigDecimal("0.500000")))));
        assertEquals(
                "Передано: 2",
                WarehouseWorkspaceViewModel.formatSendSuccess(
                        new TransferDocumentSendResult(
                                UUID.randomUUID(), "POSTED", 1L, 1L, List.of(), null),
                        List.of(
                                new TransferDocumentSourceAllocationInput(
                                        UUID.randomUUID(),
                                        UUID.randomUUID(),
                                        new BigDecimal("2.000000")))));

        SourceAllocationEditRow source =
                new SourceAllocationEditRow(
                        UUID.randomUUID(),
                        new WarehouseWorkspaceViewModel.MaterialParts("Mat", "", "", "", ""),
                        new BigDecimal("1.000000"),
                        null,
                        new BigDecimal("0.500000"));
        assertEquals("1", source.referenceQuantityText());
        assertEquals("0,5", source.quantityTextProperty().get());
    }

    @Test
    void stockReloadPreservesSelectionForExistingRows() {
        auth =
                new FakeAuthorization(
                        Set.of(
                                UiShellScreens.WAREHOUSE_VIEW_PERMISSION,
                                UiShellScreens.WAREHOUSE_MOVE_PERMISSION));
        viewModel = new WarehouseWorkspaceViewModel(api, auth, Runnable::run, Runnable::run);
        UUID warehouseId = UUID.randomUUID();
        UUID cellId = UUID.randomUUID();
        UUID materialId = UUID.randomUUID();
        WarehouseStockCellLineView line =
                new WarehouseStockCellLineView(
                        warehouseId,
                        "WH-1",
                        "Main",
                        cellId,
                        "A-01",
                        materialId,
                        "A1",
                        "Mat",
                        "",
                        "",
                        "шт",
                        new BigDecimal("5"));
        api.warehouses.add(new WarehouseView(warehouseId, "WH-1", "Main", true));
        api.stockPages.add(page(List.of(line), 0, 1));
        api.stockPages.add(page(List.of(line), 0, 1));
        viewModel.onScreenOpened();
        viewModel.selectTab(WarehouseWorkspaceViewModel.WorkspaceTab.STOCK);
        viewModel.tableRows().get(0).setSelected(true);
        viewModel.onStockSelectionChanged();
        viewModel.commitSearch();
        assertEquals(1, viewModel.tableRows().size());
        assertTrue(viewModel.tableRows().get(0).isSelected());
    }

    @Test
    void softSearchRefreshKeepsListIdentityAndNeverShowsIntermediateEmpty() {
        UUID warehouseId = UUID.randomUUID();
        UUID cellId = UUID.randomUUID();
        UUID materialId = UUID.randomUUID();
        WarehouseStockCellLineView lineA =
                new WarehouseStockCellLineView(
                        warehouseId,
                        "WH-1",
                        "Main",
                        cellId,
                        "A-01",
                        materialId,
                        "101.208",
                        "Mat A",
                        "",
                        "",
                        "шт",
                        new BigDecimal("5"));
        WarehouseStockCellLineView lineB =
                new WarehouseStockCellLineView(
                        warehouseId,
                        "WH-1",
                        "Main",
                        cellId,
                        "A-02",
                        UUID.randomUUID(),
                        "OTHER",
                        "Mat B",
                        "",
                        "",
                        "шт",
                        new BigDecimal("3"));
        api.warehouses.add(new WarehouseView(warehouseId, "WH-1", "Main", true));
        api.stockPages.add(page(List.of(lineA, lineB), 0, 2));
        api.stockPages.add(page(List.of(lineA), 0, 1));

        java.util.concurrent.atomic.AtomicReference<WarehouseWorkspaceViewModel> ref =
                new java.util.concurrent.atomic.AtomicReference<>();
        java.util.concurrent.atomic.AtomicInteger minRowsDuringReload =
                new java.util.concurrent.atomic.AtomicInteger(Integer.MAX_VALUE);
        java.util.concurrent.atomic.AtomicBoolean sawLoadingOnSoftRefresh =
                new java.util.concurrent.atomic.AtomicBoolean();
        Executor background =
                command -> {
                    WarehouseWorkspaceViewModel vm = ref.get();
                    if (vm != null) {
                        minRowsDuringReload.accumulateAndGet(vm.tableRows().size(), Math::min);
                        if (!vm.tableRows().isEmpty()) {
                            sawLoadingOnSoftRefresh.set(vm.loadingProperty().get());
                        }
                    }
                    command.run();
                };
        WarehouseWorkspaceViewModel asyncVm =
                new WarehouseWorkspaceViewModel(api, auth, background, Runnable::run);
        ref.set(asyncVm);
        asyncVm.onScreenOpened();
        asyncVm.selectTab(WarehouseWorkspaceViewModel.WorkspaceTab.STOCK);
        Object listIdentity = asyncVm.tableRows();
        assertEquals(2, asyncVm.tableRows().size());

        minRowsDuringReload.set(Integer.MAX_VALUE);
        sawLoadingOnSoftRefresh.set(false);
        asyncVm.searchInputProperty().set("101.208");
        asyncVm.commitSearch();

        assertSame(listIdentity, asyncVm.tableRows());
        assertEquals(1, asyncVm.tableRows().size());
        assertEquals("101.208", asyncVm.tableRows().get(0).article());
        assertTrue(minRowsDuringReload.get() > 0, "no intermediate empty state");
        assertFalse(sawLoadingOnSoftRefresh.get(), "soft refresh must not enable loading chrome");
        assertFalse(asyncVm.loadingProperty().get());
    }

    @Test
    void differentSourceCellsSameWarehouseAcceptedForMove() {
        auth =
                new FakeAuthorization(
                        Set.of(
                                UiShellScreens.WAREHOUSE_VIEW_PERMISSION,
                                UiShellScreens.WAREHOUSE_MOVE_PERMISSION));
        viewModel = new WarehouseWorkspaceViewModel(api, auth, Runnable::run, Runnable::run);
        UUID wh = UUID.randomUUID();
        UUID cell1 = UUID.randomUUID();
        UUID cell2 = UUID.randomUUID();
        api.warehouses.add(new WarehouseView(wh, "MAIN", "Main", true));
        api.stockPages.add(
                page(
                        List.of(
                                cellLine(wh, cell1, "A-01", "A1", "Mat A", "10"),
                                cellLine(wh, cell2, "B-01", "B1", "Mat B", "5")),
                        0,
                        2));
        viewModel.onScreenOpened();
        viewModel.selectTab(WarehouseWorkspaceViewModel.WorkspaceTab.STOCK);
        viewModel.tableRows().get(0).setSelected(true);
        viewModel.tableRows().get(1).setSelected(true);
        viewModel.onStockSelectionChanged();
        List<WarehouseWorkspaceViewModel.StockRow> selected =
                viewModel.requireSameWarehouseSelectionForMove();
        assertEquals(2, selected.size());
        assertTrue(viewModel.canMoveSelectedStockProperty().get());
    }

    @Test
    void supplyTaskNewShowsTakeWithoutPrepare() {
        UUID destId = UUID.randomUUID();
        UUID demandId = UUID.randomUUID();
        FakeDemandQuery demandQuery = new FakeDemandQuery();
        demandQuery.tasks.put(
                demandId,
                supplyDetail(
                        demandId,
                        destId,
                        waitingLine("ART-1", "Name", "NO_AVAILABLE_STOCK", "10", "0", "10")));
        api.warehouses.add(new WarehouseView(destId, "PROD", "Production", true));
        api.tasks.add(supplyTask(demandId, destId, WarehouseTaskState.NEW, null));
        viewModel =
                new WarehouseWorkspaceViewModel(
                        api, transferAuth(), null, demandQuery, Runnable::run, Runnable::run);
        viewModel.onScreenOpened();
        TaskRow row = viewModel.taskRows().get(0);
        assertEquals("Подать материалы в производство", row.kindLabel());
        assertFalse(row.routeLabel().contains("→"));
        viewModel.openTaskDialogDetails(row);

        assertTrue(viewModel.canTakeSelectedTaskInWorkProperty().get());
        assertFalse(viewModel.canPrepareSelectedSupplyTaskProperty().get());
        assertEquals(1, viewModel.actionLines().size());
        SupplyWaitingLineRow line = (SupplyWaitingLineRow) viewModel.actionLines().get(0);
        assertEquals("ART-1", line.article());
        assertEquals("Name", line.name());
        assertEquals("Нет доступного остатка", line.reasonLabel());
        assertFalse(viewModel.taskDetailsTextProperty().get().contains(demandId.toString()));
    }

    @Test
    void supplyTaskTakeInWorkThenPrepareAvailable() {
        UUID destId = UUID.randomUUID();
        UUID demandId = UUID.randomUUID();
        FakeDemandQuery demandQuery = new FakeDemandQuery();
        demandQuery.tasks.put(
                demandId,
                supplyDetail(
                        demandId,
                        destId,
                        waitingLine("ART-1", "Name", "NO_AVAILABLE_STOCK", "10", "4", "6")));
        api.warehouses.add(new WarehouseView(destId, "PROD", "Production", true));
        api.tasks.add(supplyTask(demandId, destId, WarehouseTaskState.NEW, null));
        viewModel =
                new WarehouseWorkspaceViewModel(
                        api, transferAuth(), null, demandQuery, Runnable::run, Runnable::run);
        viewModel.onScreenOpened();
        viewModel.openTaskDialogDetails(viewModel.taskRows().get(0));
        viewModel.takeSelectedTaskInWork();

        assertEquals(1, api.takeDemandSupplyTaskInWorkCalls.size());
        assertEquals(demandId, api.takeDemandSupplyTaskInWorkCalls.get(0));
        assertEquals(WarehouseTaskState.IN_WORK, viewModel.taskRows().get(0).taskState());
        viewModel.openTaskDialogDetails(viewModel.taskRows().get(0));
        assertFalse(viewModel.canTakeSelectedTaskInWorkProperty().get());
        assertTrue(viewModel.canPrepareSelectedSupplyTaskProperty().get());
        SupplyWaitingLineRow line = (SupplyWaitingLineRow) viewModel.actionLines().get(0);
        assertEquals("10", line.referenceQuantityText());
        assertEquals("4", line.receivedQuantityText());
        assertEquals("6", line.remainingQuantityText());
        assertEquals(0, api.prepareProductionDemandTransfersCalls.size());
    }

    @Test
    void supplyPrepareNothingRoutableKeepsDialogAndAssignment() {
        UUID destId = UUID.randomUUID();
        UUID demandId = UUID.randomUUID();
        UUID worker = UUID.randomUUID();
        FakeDemandQuery demandQuery = new FakeDemandQuery();
        demandQuery.tasks.put(
                demandId,
                supplyDetail(
                        demandId,
                        destId,
                        waitingLine("ART-1", "Name", "NO_AVAILABLE_STOCK", "5", "0", "5")));
        api.warehouses.add(new WarehouseView(destId, "PROD", "Production", true));
        api.tasks.add(supplyTask(demandId, destId, WarehouseTaskState.IN_WORK, worker));
        api.prepareResult =
                new PrepareProductionDemandTransfersResult(
                        demandId, List.of(), List.of(), 0, 0, 1);
        viewModel =
                new WarehouseWorkspaceViewModel(
                        api, transferAuth(), null, demandQuery, Runnable::run, Runnable::run);
        viewModel.onScreenOpened();
        viewModel.openTaskDialogDetails(viewModel.taskRows().get(0));
        assertTrue(viewModel.canPrepareSelectedSupplyTaskProperty().get());

        viewModel.prepareSelectedSupplyTaskTransfers();

        assertEquals(1, api.prepareProductionDemandTransfersCalls.size());
        assertEquals(
                WarehouseSupplyPrepareResultPresentation.NOTHING_ROUTABLE,
                viewModel.statusMessageProperty().get());
        assertTrue(viewModel.isTaskDialogOpen());
        assertEquals(WarehouseTaskState.IN_WORK, viewModel.selectedTaskProperty().get().taskState());
        assertEquals(1, viewModel.actionLines().size());
    }

    @Test
    void supplyPrepareAllRoutedClosesDialogAndRefreshes() {
        UUID destId = UUID.randomUUID();
        UUID demandId = UUID.randomUUID();
        FakeDemandQuery demandQuery = new FakeDemandQuery();
        demandQuery.tasks.put(
                demandId,
                supplyDetail(
                        demandId,
                        destId,
                        waitingLine("ART-1", "Name", "ROUTING_DEFERRED", "5", "0", "5")));
        api.warehouses.add(new WarehouseView(destId, "PROD", "Production", true));
        api.tasks.add(supplyTask(demandId, destId, WarehouseTaskState.IN_WORK, UUID.randomUUID()));
        api.prepareResult =
                new PrepareProductionDemandTransfersResult(
                        demandId,
                        List.of(),
                        List.of(
                                new PreparedTransferDocument(
                                        UUID.randomUUID(), UUID.randomUUID(), destId)),
                        1,
                        1,
                        0);
        AtomicBoolean closed = new AtomicBoolean(false);
        viewModel =
                new WarehouseWorkspaceViewModel(
                        api, transferAuth(), null, demandQuery, Runnable::run, Runnable::run);
        viewModel.setAfterTerminalTaskAction(() -> closed.set(true));
        viewModel.onScreenOpened();
        viewModel.openTaskDialogDetails(viewModel.taskRows().get(0));

        // After successful prepare, inbox no longer contains the supply task.
        api.tasks.clear();
        viewModel.prepareSelectedSupplyTaskTransfers();

        assertTrue(closed.get());
        assertEquals(
                WarehouseSupplyPrepareResultPresentation.SINGLE_TRANSFER,
                viewModel.statusMessageProperty().get());
        assertTrue(viewModel.taskRows().isEmpty());
    }

    @Test
    void supplyPreparePartialKeepsDialogAndRefreshesLines() {
        UUID destId = UUID.randomUUID();
        UUID demandId = UUID.randomUUID();
        FakeDemandQuery demandQuery = new FakeDemandQuery();
        WarehouseDemandSupplyWaitingLineView waitingA =
                waitingLine("A", "Alpha", "ROUTING_DEFERRED", "2", "0", "2");
        WarehouseDemandSupplyWaitingLineView waitingB =
                waitingLine("B", "Beta", "NO_AVAILABLE_STOCK", "3", "0", "3");
        demandQuery.tasks.put(demandId, supplyDetail(demandId, destId, waitingA, waitingB));
        api.warehouses.add(new WarehouseView(destId, "PROD", "Production", true));
        api.tasks.add(supplyTask(demandId, destId, WarehouseTaskState.IN_WORK, UUID.randomUUID()));
        api.prepareResult =
                new PrepareProductionDemandTransfersResult(
                        demandId,
                        List.of(),
                        List.of(
                                new PreparedTransferDocument(
                                        UUID.randomUUID(), UUID.randomUUID(), destId)),
                        1,
                        1,
                        1);
        viewModel =
                new WarehouseWorkspaceViewModel(
                        api, transferAuth(), null, demandQuery, Runnable::run, Runnable::run);
        viewModel.onScreenOpened();
        viewModel.openTaskDialogDetails(viewModel.taskRows().get(0));
        assertEquals(2, viewModel.actionLines().size());

        demandQuery.tasks.put(demandId, supplyDetail(demandId, destId, waitingB));
        viewModel.prepareSelectedSupplyTaskTransfers();

        assertTrue(viewModel.isTaskDialogOpen());
        assertTrue(
                viewModel
                        .statusMessageProperty()
                        .get()
                        .contains(WarehouseSupplyPrepareResultPresentation.PARTIAL_SUFFIX));
        assertEquals(1, viewModel.actionLines().size());
        assertEquals("B", ((SupplyWaitingLineRow) viewModel.actionLines().get(0)).article());
    }

    @Test
    void supplyPrepareStaleClosesWhenTaskGone() {
        UUID destId = UUID.randomUUID();
        UUID demandId = UUID.randomUUID();
        FakeDemandQuery demandQuery = new FakeDemandQuery();
        demandQuery.tasks.put(
                demandId,
                supplyDetail(
                        demandId,
                        destId,
                        waitingLine("ART-1", "Name", "ROUTING_DEFERRED", "1", "0", "1")));
        api.warehouses.add(new WarehouseView(destId, "PROD", "Production", true));
        api.tasks.add(supplyTask(demandId, destId, WarehouseTaskState.IN_WORK, UUID.randomUUID()));
        api.prepareResult =
                new PrepareProductionDemandTransfersResult(
                        demandId, List.of(), List.of(), 0, 0, 0);
        AtomicBoolean closed = new AtomicBoolean(false);
        viewModel =
                new WarehouseWorkspaceViewModel(
                        api, transferAuth(), null, demandQuery, Runnable::run, Runnable::run);
        viewModel.setAfterTerminalTaskAction(() -> closed.set(true));
        viewModel.onScreenOpened();
        viewModel.openTaskDialogDetails(viewModel.taskRows().get(0));
        api.tasks.clear();
        demandQuery.tasks.clear();

        viewModel.prepareSelectedSupplyTaskTransfers();

        assertTrue(closed.get());
        assertEquals(
                WarehouseSupplyPrepareResultPresentation.STALE_TASK,
                viewModel.statusMessageProperty().get());
    }

    @Test
    void supplyPrepareTechnicalFailureShowsMappedError() {
        UUID destId = UUID.randomUUID();
        UUID demandId = UUID.randomUUID();
        FakeDemandQuery demandQuery = new FakeDemandQuery();
        demandQuery.tasks.put(
                demandId,
                supplyDetail(
                        demandId,
                        destId,
                        waitingLine("ART-1", "Name", "ROUTING_DEFERRED", "1", "0", "1")));
        api.warehouses.add(new WarehouseView(destId, "PROD", "Production", true));
        api.tasks.add(supplyTask(demandId, destId, WarehouseTaskState.IN_WORK, UUID.randomUUID()));
        api.prepareThrows = new IllegalStateException("database locked");
        viewModel =
                new WarehouseWorkspaceViewModel(
                        api, transferAuth(), null, demandQuery, Runnable::run, Runnable::run);
        viewModel.onScreenOpened();
        viewModel.openTaskDialogDetails(viewModel.taskRows().get(0));

        viewModel.prepareSelectedSupplyTaskTransfers();

        assertEquals(
                WarehouseUiErrorMapper.text(api.prepareThrows),
                viewModel.taskDialogErrorMessageProperty().get());
        assertTrue(viewModel.errorMessageProperty().get().isBlank());
        assertTrue(viewModel.isTaskDialogOpen());
    }

    @Test
    void supplyTakeoverShowsTakeWhenAssignedToAnotherUser() {
        UUID destId = UUID.randomUUID();
        UUID demandId = UUID.randomUUID();
        UUID currentUser = UUID.randomUUID();
        UUID otherUser = UUID.randomUUID();
        FakeDemandQuery demandQuery = new FakeDemandQuery();
        demandQuery.tasks.put(
                demandId,
                supplyDetail(
                        demandId,
                        destId,
                        waitingLine("ART-1", "Name", "NO_AVAILABLE_STOCK", "1", "0", "1")));
        api.warehouses.add(new WarehouseView(destId, "PROD", "Production", true));
        api.tasks.add(supplyTask(demandId, destId, WarehouseTaskState.IN_WORK, otherUser));
        FakeAuthentication authService = new FakeAuthentication(currentUser, "worker-b");
        viewModel =
                new WarehouseWorkspaceViewModel(
                        api, transferAuth(), authService, demandQuery, Runnable::run, Runnable::run);
        viewModel.onScreenOpened();
        viewModel.openTaskDialogDetails(viewModel.taskRows().get(0));

        assertTrue(viewModel.canTakeSelectedTaskInWorkProperty().get());
        assertFalse(viewModel.canPrepareSelectedSupplyTaskProperty().get());
    }

    private PreparationFixture openPreparation() {
        auth = transferAuth();
        viewModel = new WarehouseWorkspaceViewModel(api, auth, Runnable::run, Runnable::run);
        PreparationFixture fx = new PreparationFixture();
        stubPreparation(fx);
        viewModel.onScreenOpened();
        viewModel.openTaskDialogDetails(viewModel.taskRows().get(0));
        return fx;
    }

    private void stubPreparation(PreparationFixture fx) {
        api.warehouses.add(new WarehouseView(fx.sourceId, "SRC", "Source", true));
        api.materials.add(
                new MaterialReferenceView(fx.materialId, "ART-P", "Profile", "", "", "шт"));
        api.cellsByWarehouse.put(
                fx.sourceId,
                List.of(
                        new StorageCellView(fx.cellA, fx.sourceId, "A-01", true),
                        new StorageCellView(fx.cellB, fx.sourceId, "A-02", true)));
        api.documents.put(
                fx.documentId,
                document(
                        fx.documentId,
                        fx.sourceId,
                        fx.destId,
                        List.of(new TransferDocumentLineView(fx.lineId, fx.materialId, new BigDecimal("10"), 1, "", "", "", "", "")),
                        3L,
                        5L,
                        null));
        api.suggestions.put(
                fx.documentId,
                List.of(
                        new TransferDocumentSourceSuggestionLine(fx.lineId, fx.materialId, "ART-P", "Profile", "", "", "шт", new BigDecimal("10"), List.of(
                                        new SourceCellSuggestion(
                                                fx.cellA,
                                                "A-01",
                                                new BigDecimal("20"),
                                                new BigDecimal("10"))))));
        api.tasks.add(
                task(
                        fx.documentId,
                        fx.sourceId,
                        fx.destId,
                        "TR-PREP",
                        WarehouseTaskKind.TRANSFER_PREPARATION,
                        WarehouseTaskState.IN_WORK,
                        UUID.randomUUID()));
    }

    private static void awaitCondition(java.util.function.BooleanSupplier condition, long timeoutMs)
            throws InterruptedException {
        long deadline = System.currentTimeMillis() + timeoutMs;
        while (System.currentTimeMillis() < deadline) {
            if (condition.getAsBoolean()) {
                return;
            }
            Thread.sleep(20);
        }
        assertTrue(condition.getAsBoolean(), "condition not met within " + timeoutMs + "ms");
    }

    private ReceiptFixture openReceipt() {
        auth = transferAuth();
        viewModel = new WarehouseWorkspaceViewModel(api, auth, Runnable::run, Runnable::run);
        ReceiptFixture fx = new ReceiptFixture();
        api.warehouses.add(new WarehouseView(fx.destId, "DST", "Dest", true));
        api.materials.add(
                new MaterialReferenceView(fx.materialId, "ART-R", "Panel", "", "", "шт"));
        api.cellsByWarehouse.put(
                fx.destId,
                List.of(
                        new StorageCellView(fx.destCell, fx.destId, "D-01", true),
                        new StorageCellView(fx.destCellB, fx.destId, "D-02", true)));
        api.documents.put(
                fx.documentId,
                document(
                        fx.documentId,
                        fx.sourceId,
                        fx.destId,
                        List.of(new TransferDocumentLineView(fx.lineId, fx.materialId, new BigDecimal("8"), 1, "", "", "", "", "")),
                        2L,
                        4L,
                        11L));
        api.tasks.add(
                task(
                        fx.documentId,
                        fx.sourceId,
                        fx.destId,
                        "TR-RCV",
                        WarehouseTaskKind.TRANSFER_RECEIPT,
                        WarehouseTaskState.IN_WORK,
                        UUID.randomUUID()));
        viewModel.onScreenOpened();
        viewModel.openTaskDialogDetails(viewModel.taskRows().get(0));
        return fx;
    }

    private ReturnFixture openReturn() {
        auth = transferAuth();
        viewModel = new WarehouseWorkspaceViewModel(api, auth, Runnable::run, Runnable::run);
        ReturnFixture fx = new ReturnFixture();
        api.warehouses.add(new WarehouseView(fx.sourceId, "SRC", "Source", true));
        api.materials.add(
                new MaterialReferenceView(fx.materialId, "ART-T", "Tube", "", "", "шт"));
        api.cellsByWarehouse.put(
                fx.sourceId,
                List.of(
                        new StorageCellView(fx.defaultCell, fx.sourceId, "S-01", true),
                        new StorageCellView(fx.altCell, fx.sourceId, "S-02", true)));
        api.documents.put(
                fx.documentId,
                document(
                        fx.documentId,
                        fx.sourceId,
                        fx.destId,
                        List.of(new TransferDocumentLineView(fx.lineId, fx.materialId, new BigDecimal("6"), 1, "", "", "", "", "")),
                        1L,
                        2L,
                        21L));
        api.returnPlans.put(
                fx.documentId,
                List.of(
                        new TransferDocumentReturnPlanItem(
                                fx.lineId,
                                fx.materialId,
                                "ART-T",
                                "Tube",
                                "",
                                "",
                                "шт",
                                new BigDecimal("6"),
                                fx.defaultCell,
                                "S-01")));
        api.tasks.add(
                task(
                        fx.documentId,
                        fx.sourceId,
                        fx.destId,
                        "TR-RET",
                        WarehouseTaskKind.RETURN_MATERIALS,
                        WarehouseTaskState.IN_WORK,
                        UUID.randomUUID()));
        viewModel.onScreenOpened();
        viewModel.openTaskDialogDetails(viewModel.taskRows().get(0));
        return fx;
    }

    private FakeAuthorization transferAuth() {
        return new FakeAuthorization(
                Set.of(
                        UiShellScreens.WAREHOUSE_VIEW_PERMISSION,
                        UiShellScreens.WAREHOUSE_TRANSFER_PERMISSION));
    }

    private static StorageCellChoice choice(
            java.util.Collection<StorageCellChoice> choices, UUID id) {
        return choices.stream().filter(c -> id.equals(c.id())).findFirst().orElseThrow();
    }

    private static TransferDocumentView document(
            UUID documentId,
            UUID sourceId,
            UUID destId,
            List<TransferDocumentLineView> lines,
            long documentVersion,
            long payloadRevision,
            Long operationalRevision) {
        return new TransferDocumentView(
                documentId,
                "DOC",
                "Transfer",
                "DRAFT",
                documentVersion,
                sourceId,
                destId,
                1,
                payloadRevision,
                lines,
                null,
                null,
                null,
                operationalRevision,
                null,
                null);
    }

    private static WarehouseStockCellPage emptyPage() {
        return page(List.of(), 0, 0);
    }

    private static WarehouseStockCellPage page(
            List<WarehouseStockCellLineView> content, int pageIndex, long total) {
        return WarehouseStockCellPage.of(
                content, pageIndex, WarehouseWorkspaceViewModel.PAGE_SIZE, total);
    }

    private static WarehouseApi.WarehouseHistoryPage emptyHistoryPage() {
        return historyPage(List.of(), 0, 0);
    }

    private static WarehouseApi.WarehouseHistoryPage historyPage(
            List<WarehouseApi.WarehouseHistoryEntryView> content, int pageIndex, long total) {
        return WarehouseApi.WarehouseHistoryPage.of(
                content, pageIndex, WarehouseWorkspaceViewModel.HISTORY_PAGE_SIZE, total);
    }

    private static WarehouseApi.WarehouseHistoryEntryView historyEntry(
            UUID warehouseId, String operationType, BigDecimal quantity) {
        String display =
                switch (operationType) {
                    case "RECEIPT" -> "Приход";
                    case "MOVE" -> "Перемещение";
                    case "TRANSFER_SEND" -> "Передача";
                    case "TRANSFER_RECEIVE" -> "Приёмка";
                    case "TRANSFER_RETURN" -> "Возврат";
                    case "CONSUMPTION" -> "Списание";
                    case "ADJUSTMENT" -> "Корректировка";
                    default -> operationType;
                };
        return new WarehouseApi.WarehouseHistoryEntryView(
                UUID.randomUUID(),
                Instant.parse("2026-09-10T08:00:00Z"),
                operationType,
                display,
                UUID.randomUUID(),
                "ART",
                "Material",
                "White",
                "1000",
                "шт",
                quantity,
                warehouseId,
                "Main",
                UUID.randomUUID(),
                "A-01",
                null,
                null,
                null,
                null,
                null,
                null,
                List.of(),
                null,
                null,
                null);
    }

    private static WarehouseStockCellLineView cellLine(
            UUID warehouseId, String article, String cellCode, BigDecimal qty) {
        return cellLine(warehouseId, UUID.randomUUID(), cellCode, article, article, qty.toPlainString());
    }

    private static WarehouseStockCellLineView cellLine(
            UUID warehouseId,
            UUID storageCellId,
            String cellCode,
            String article,
            String name,
            String qty) {
        return new WarehouseStockCellLineView(
                warehouseId,
                "WH-1",
                "Main",
                storageCellId,
                cellCode,
                UUID.randomUUID(),
                article,
                name,
                "",
                "",
                "шт",
                new BigDecimal(qty));
    }

    private static WarehouseTaskView task(UUID sourceId, UUID destId, String number) {
        return task(
                UUID.randomUUID(),
                sourceId,
                destId,
                number,
                WarehouseTaskKind.TRANSFER_PREPARATION,
                WarehouseTaskState.NEW,
                null);
    }

    private static WarehouseTaskView task(
            UUID documentId,
            UUID sourceId,
            UUID destId,
            String number,
            WarehouseTaskKind kind,
            WarehouseTaskState state,
            UUID workingUserId) {
        return task(documentId, sourceId, destId, number, null, kind, state, workingUserId);
    }

    private static WarehouseTaskView task(
            UUID documentId,
            UUID sourceId,
            UUID destId,
            String number,
            String sourceOrderNumber,
            WarehouseTaskKind kind,
            WarehouseTaskState state,
            UUID workingUserId) {
        return task(
                documentId,
                sourceId,
                destId,
                number,
                sourceOrderNumber,
                kind,
                state,
                workingUserId,
                Instant.EPOCH);
    }

    private static WarehouseTaskView task(
            UUID documentId,
            UUID sourceId,
            UUID destId,
            String number,
            String sourceOrderNumber,
            WarehouseTaskKind kind,
            WarehouseTaskState state,
            UUID workingUserId,
            Instant createdAt) {
        return new WarehouseTaskView(
                WarehouseTaskSource.TRANSFER_DOCUMENT,
                documentId,
                null,
                number,
                sourceOrderNumber,
                kind,
                state,
                sourceId,
                "SRC",
                "Source",
                destId,
                "DST",
                "Dest",
                2,
                workingUserId,
                workingUserId == null ? null : Instant.EPOCH,
                createdAt,
                null,
                null,
                null,
                null,
                null,
                null);
    }

    private static WarehouseTaskView supplyTask(
            UUID demandId, UUID destId, WarehouseTaskState state, UUID workingUserId) {
        return new WarehouseTaskView(
                WarehouseTaskSource.WAREHOUSE_DEMAND,
                null,
                demandId,
                "—",
                null,
                WarehouseTaskKind.PRODUCTION_MATERIAL_SUPPLY,
                state,
                null,
                null,
                null,
                destId,
                "PROD",
                "Production",
                1,
                workingUserId,
                workingUserId == null ? null : Instant.EPOCH,
                Instant.EPOCH,
                null,
                null,
                null,
                null,
                null,
                null);
    }

    private static WarehouseDemandSupplyTaskView supplyDetail(
            UUID demandId, UUID destId, WarehouseDemandSupplyWaitingLineView... lines) {
        return new WarehouseDemandSupplyTaskView(
                demandId, destId, Instant.EPOCH, List.of(lines));
    }

    private static WarehouseDemandSupplyWaitingLineView waitingLine(
            String code,
            String name,
            String reason,
            String required,
            String received,
            String remaining) {
        return new WarehouseDemandSupplyWaitingLineView(
                UUID.randomUUID(),
                code,
                name,
                "",
                "шт",
                null,
                new BigDecimal(required),
                new BigDecimal(received),
                BigDecimal.ZERO,
                new BigDecimal(remaining),
                reason);
    }

    private static final class FakeDemandQuery implements WarehouseDemandQueryApi {
        private final Map<UUID, WarehouseDemandSupplyTaskView> tasks = new HashMap<>();

        @Override
        public Optional<WarehouseDemandView> getDemand(UUID demandId) {
            return Optional.empty();
        }

        @Override
        public Optional<WarehouseDemandView> getDemandBySourceMaterialRequirementId(
                UUID sourceMaterialRequirementId) {
            return Optional.empty();
        }

        @Override
        public Optional<WarehouseDemandSupplyTaskView> getDemandSupplyTask(UUID demandId) {
            return Optional.ofNullable(tasks.get(demandId));
        }
    }

    private static final class FakeAuthentication implements AuthenticationService {
        private final SessionSummary session;

        private FakeAuthentication(UUID userId, String login) {
            this.session =
                    new SessionSummary(
                            SessionId.generate(),
                            UserId.of(userId),
                            Login.of(login),
                            Instant.EPOCH);
        }

        @Override
        public Optional<SessionSummary> currentSession() {
            return Optional.of(session);
        }

        @Override
        public SessionSummary login(Login login, char[] password) {
            throw new UnsupportedOperationException();
        }

        @Override
        public SessionSummary completePasswordSetup(
                Login login, String activationCode, char[] newPassword, char[] confirmPassword) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void logout() {}

        @Override
        public boolean isAuthenticated() {
            return true;
        }
    }

    private static final class PreparationFixture {
        final UUID documentId = UUID.randomUUID();
        final UUID sourceId = UUID.randomUUID();
        final UUID destId = UUID.randomUUID();
        final UUID lineId = UUID.randomUUID();
        final UUID materialId = UUID.randomUUID();
        final UUID cellA = UUID.randomUUID();
        final UUID cellB = UUID.randomUUID();
    }

    private static final class ReceiptFixture {
        final UUID documentId = UUID.randomUUID();
        final UUID sourceId = UUID.randomUUID();
        final UUID destId = UUID.randomUUID();
        final UUID lineId = UUID.randomUUID();
        final UUID materialId = UUID.randomUUID();
        final UUID destCell = UUID.randomUUID();
        final UUID destCellB = UUID.randomUUID();
    }

    private static final class ReturnFixture {
        final UUID documentId = UUID.randomUUID();
        final UUID sourceId = UUID.randomUUID();
        final UUID destId = UUID.randomUUID();
        final UUID lineId = UUID.randomUUID();
        final UUID materialId = UUID.randomUUID();
        final UUID defaultCell = UUID.randomUUID();
        final UUID altCell = UUID.randomUUID();
    }

    private static final class FakeAuthorization implements AuthorizationService {
        private Set<String> allowed;

        private FakeAuthorization(Set<String> allowed) {
            this.allowed = allowed;
        }

        @Override
        public boolean hasPermission(PermissionId permissionId) {
            return allowed.contains(permissionId.value());
        }

        @Override
        public void requirePermission(PermissionId permissionId) {
            if (!hasPermission(permissionId)) {
                throw new AccessDeniedException("denied");
            }
        }

        @Override
        public Set<PermissionId> effectivePermissions() {
            return Set.of();
        }
    }

    private static final class FakeWarehouseApi extends WarehouseWorkbenchUiTestSupport.NoOpWarehouseApi {
        private final List<WarehouseView> warehouses = new ArrayList<>();
        private final List<WarehouseStockCellPage> stockPages = new ArrayList<>();
        private final AtomicInteger stockPageCursor = new AtomicInteger();
        private final List<WarehouseApi.WarehouseHistoryPage> historyPages = new ArrayList<>();
        private final AtomicInteger historyPageCursor = new AtomicInteger();
        private final Map<UUID, List<WarehouseStockCellFilterOptionView>> cellFilterOptionsByWarehouse =
                new HashMap<>();
        private final List<StockByCellsCall> listStockByCellsCalls = new CopyOnWriteArrayList<>();
        private final List<HistoryCall> listHistoryCalls = new CopyOnWriteArrayList<>();
        private final List<UUID> listStockCellFilterOptionsCalls = new CopyOnWriteArrayList<>();
        private final List<WarehouseTaskView> tasks = new ArrayList<>();
        private final List<TaskListCall> listMyWarehouseTasksCalls = new CopyOnWriteArrayList<>();
        private final List<UUID> takeTransferTaskInWorkCalls = new CopyOnWriteArrayList<>();
        private final Map<UUID, TransferDocumentView> documents = new HashMap<>();
        private final Map<UUID, List<TransferDocumentSourceSuggestionLine>> suggestions = new HashMap<>();
        private final Map<UUID, List<TransferDocumentReturnPlanItem>> returnPlans = new HashMap<>();
        private final Map<UUID, List<StorageCellView>> cellsByWarehouse = new HashMap<>();
        private final List<MaterialReferenceView> materials = new ArrayList<>();
        private final List<SendTransferDocumentCommand> sendCommands = new CopyOnWriteArrayList<>();
        private final List<CreateTransferDocumentCommand> createTransferDocumentCommands =
                new CopyOnWriteArrayList<>();
        private final List<ReceiveTransferDocumentCommand> receiveCommands = new CopyOnWriteArrayList<>();
        private final List<RejectTransferDocumentCommand> rejectCommands = new CopyOnWriteArrayList<>();
        private final List<ReturnTransferMaterialsCommand> returnCommands = new CopyOnWriteArrayList<>();
        private final List<UUID> suggestCalls = new CopyOnWriteArrayList<>();
        private final List<UUID> getTransferDocumentCalls = new CopyOnWriteArrayList<>();
        private final List<WarehouseApi.StockView> stockByMaterial = new ArrayList<>();
        int listMyWarehousesCalls;
        int listStorageCellsCalls;
        int executeCalls;
        int createWarehouseCalls;
        boolean denyNextStock;
        boolean denyNextHistory;
        long stockDelayMs;
        long taskDelayMs;
        long historyDelayMs;
        UUID sendResultContinuationId;
        RuntimeException sendThrows;
        RuntimeException receiveThrows;
        RuntimeException rejectThrows;
        RuntimeException returnThrows;
        BlockingCallback sendBlock;
        Set<UUID> myWarehouseIds;

        @Override
        public List<WarehouseView> listWarehouses() {
            return List.copyOf(warehouses);
        }

        @Override
        public List<WarehouseView> listMyWarehouses() {
            listMyWarehousesCalls++;
            if (myWarehouseIds == null) {
                return List.copyOf(warehouses);
            }
            return warehouses.stream()
                    .filter(view -> myWarehouseIds.contains(view.warehouseId()))
                    .toList();
        }

        @Override
        public WarehouseStockCellPage listStockByCells(
                UUID warehouseId,
                UUID storageCellId,
                String search,
                int pageIndex,
                int pageSize) {
            if (denyNextStock) {
                denyNextStock = false;
                throw new AccessDeniedException("denied");
            }
            int index = stockPageCursor.getAndIncrement();
            if (index == 0 && stockDelayMs > 0) {
                sleep(stockDelayMs);
            }
            listStockByCellsCalls.add(
                    new StockByCellsCall(warehouseId, storageCellId, search, pageIndex, pageSize));
            index = Math.min(index, Math.max(stockPages.size() - 1, 0));
            if (stockPages.isEmpty()) {
                return WarehouseStockCellPage.of(List.of(), pageIndex, pageSize, 0);
            }
            return stockPages.get(index);
        }

        @Override
        public List<WarehouseStockCellFilterOptionView> listStockCellFilterOptions(UUID warehouseId) {
            listStockCellFilterOptionsCalls.add(warehouseId);
            if (warehouseId == null) {
                List<WarehouseStockCellFilterOptionView> all = new ArrayList<>();
                for (List<WarehouseStockCellFilterOptionView> options :
                        cellFilterOptionsByWarehouse.values()) {
                    all.addAll(options);
                }
                return all;
            }
            return cellFilterOptionsByWarehouse.getOrDefault(warehouseId, List.of());
        }

        @Override
        public WarehouseApi.WarehouseHistoryPage listHistory(
                UUID warehouseId,
                WarehouseApi.WarehouseHistoryFilter filter,
                int pageIndex,
                int pageSize) {
            if (denyNextHistory) {
                denyNextHistory = false;
                throw new AccessDeniedException("denied");
            }
            int index = historyPageCursor.getAndIncrement();
            if (index == 0 && historyDelayMs > 0) {
                sleep(historyDelayMs);
            }
            listHistoryCalls.add(new HistoryCall(warehouseId, filter, pageIndex, pageSize));
            index = Math.min(index, Math.max(historyPages.size() - 1, 0));
            if (historyPages.isEmpty()) {
                return WarehouseApi.WarehouseHistoryPage.of(List.of(), pageIndex, pageSize, 0);
            }
            return historyPages.get(index);
        }

        @Override
        public List<WarehouseTaskView> listMyWarehouseTasks(UUID warehouseId) {
            if (taskDelayMs > 0) {
                sleep(taskDelayMs);
            }
            listMyWarehouseTasksCalls.add(new TaskListCall(warehouseId));
            if (warehouseId == null) {
                return List.copyOf(tasks);
            }
            return tasks.stream()
                    .filter(
                            t ->
                                    warehouseId.equals(t.sourceWarehouseId())
                                            || warehouseId.equals(t.destinationWarehouseId()))
                    .toList();
        }

        @Override
        public WarehouseTaskView takeTransferTaskInWork(UUID documentId) {
            takeTransferTaskInWorkCalls.add(documentId);
            return tasks.stream()
                    .filter(t -> documentId.equals(t.documentId()))
                    .findFirst()
                    .orElseThrow();
        }

        private final List<UUID> takeDemandSupplyTaskInWorkCalls = new CopyOnWriteArrayList<>();
        private final List<UUID> prepareProductionDemandTransfersCalls = new CopyOnWriteArrayList<>();
        PrepareProductionDemandTransfersResult prepareResult;
        RuntimeException prepareThrows;

        @Override
        public WarehouseTaskView takeDemandSupplyTaskInWork(UUID demandId) {
            takeDemandSupplyTaskInWorkCalls.add(demandId);
            for (int i = 0; i < tasks.size(); i++) {
                WarehouseTaskView task = tasks.get(i);
                if (demandId.equals(task.demandId())) {
                    WarehouseTaskView updated =
                            new WarehouseTaskView(
                                    task.taskSource(),
                                    task.documentId(),
                                    task.demandId(),
                                    task.documentNumber(),
                                    task.sourceOrderNumber(),
                                    task.taskKind(),
                                    WarehouseTaskState.IN_WORK,
                                    task.sourceWarehouseId(),
                                    task.sourceWarehouseCode(),
                                    task.sourceWarehouseName(),
                                    task.destinationWarehouseId(),
                                    task.destinationWarehouseCode(),
                                    task.destinationWarehouseName(),
                                    task.lineCount(),
                                    UUID.randomUUID(),
                                    Instant.EPOCH,
                                    task.createdAt(),
                                    task.continuationOfDocumentId(),
                                    task.continuationReason(),
                                    task.settlementState(),
                                    task.operationalRevision(),
                                    task.settlementDecision(),
                                    task.rejectionReason());
                    tasks.set(i, updated);
                    return updated;
                }
            }
            throw new IllegalStateException("supply task not stubbed");
        }

        @Override
        public PrepareProductionDemandTransfersResult prepareProductionDemandTransfers(UUID demandId) {
            prepareProductionDemandTransfersCalls.add(demandId);
            if (prepareThrows != null) {
                throw prepareThrows;
            }
            if (prepareResult != null) {
                return prepareResult;
            }
            return new PrepareProductionDemandTransfersResult(
                    demandId, List.of(), List.of(), 0, 0, 0);
        }

        @Override
        public TransferDocumentView getTransferDocument(UUID documentId) {
            getTransferDocumentCalls.add(documentId);
            TransferDocumentView document = documents.get(documentId);
            if (document == null) {
                throw new IllegalStateException("document not stubbed");
            }
            return document;
        }

        @Override
        public List<TransferDocumentSourceSuggestionLine> suggestTransferDocumentSourceAllocations(
                UUID documentId) {
            suggestCalls.add(documentId);
            return suggestions.getOrDefault(documentId, List.of());
        }

        @Override
        public List<TransferDocumentReturnPlanItem> listTransferDocumentReturnPlan(UUID documentId) {
            return returnPlans.getOrDefault(documentId, List.of());
        }

        @Override
        public List<StorageCellView> listStorageCells(UUID warehouseId) {
            listStorageCellsCalls++;
            return cellsByWarehouse.getOrDefault(warehouseId, List.of());
        }

        @Override
        public List<MaterialReferenceView> listMaterialReferences() {
            return List.copyOf(materials);
        }

        @Override
        public TransferDocumentSendResult sendTransferDocument(SendTransferDocumentCommand command) {
            if (sendBlock != null) {
                try {
                    sendBlock.run();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException(ex);
                }
            }
            sendCommands.add(command);
            if (sendThrows != null) {
                throw sendThrows;
            }
            return new TransferDocumentSendResult(
                    command.documentId(),
                    "POSTED",
                    command.expectedDocumentVersion() + 1,
                    command.expectedPayloadRevision() + 1,
                    List.of(UUID.randomUUID()),
                    sendResultContinuationId);
        }

        @Override
        public TransferDocumentReceiveResult receiveTransferDocument(
                ReceiveTransferDocumentCommand command) {
            receiveCommands.add(command);
            if (receiveThrows != null) {
                throw receiveThrows;
            }
            return new TransferDocumentReceiveResult(
                    command.documentId(),
                    "COMPLETED",
                    3L,
                    "SETTLED",
                    "ACCEPTED",
                    command.expectedOperationalRevision() + 1,
                    List.of(UUID.randomUUID()),
                    null);
        }

        @Override
        public TransferDocumentRejectResult rejectTransferDocument(
                RejectTransferDocumentCommand command) {
            rejectCommands.add(command);
            if (rejectThrows != null) {
                throw rejectThrows;
            }
            return new TransferDocumentRejectResult(
                    command.documentId(),
                    "REJECTED",
                    "RETURN_PENDING",
                    "REJECTED",
                    command.expectedOperationalRevision() + 1,
                    command.rejectionReason());
        }

        @Override
        public TransferDocumentReturnResult returnTransferMaterials(
                ReturnTransferMaterialsCommand command) {
            returnCommands.add(command);
            if (returnThrows != null) {
                throw returnThrows;
            }
            return new TransferDocumentReturnResult(
                    command.documentId(),
                    "COMPLETED",
                    "SETTLED",
                    "RETURNED",
                    command.expectedOperationalRevision() + 1,
                    List.of(UUID.randomUUID()));
        }

        @Override
        public OperationResult executeWarehouseOperation(ExecuteOperationCommand command) {
            executeCalls++;
            return new OperationResult(
                    UUID.randomUUID(),
                    command.kind(),
                    "POSTED",
                    command.materialReferenceId() == null
                            ? UUID.randomUUID()
                            : command.materialReferenceId(),
                    "M",
                    command.warehouseId(),
                    command.storageCellId(),
                    command.quantity());
        }

        @Override
        public TransferDocumentView createTransferDocument(CreateTransferDocumentCommand command) {
            createTransferDocumentCommands.add(command);
            List<TransferDocumentLineView> lines = new ArrayList<>();
            int order = 1;
            for (var line : command.lines()) {
                lines.add(
                        new TransferDocumentLineView(
                                line.lineId() == null ? UUID.randomUUID() : line.lineId(),
                                line.materialReferenceId(),
                                line.quantity(),
                                line.lineOrder() == null ? order : line.lineOrder(),
                                "",
                                "",
                                "",
                                "",
                                ""));
                order++;
            }
            TransferDocumentView document =
                    new TransferDocumentView(
                            UUID.randomUUID(),
                            "TD-1",
                            "Transfer",
                            "DRAFT",
                            1L,
                            command.sourceWarehouseId(),
                            command.destinationWarehouseId(),
                            1,
                            1L,
                            lines,
                            null,
                            null,
                            null,
                            null,
                            null,
                            null);
            documents.put(document.documentId(), document);
            return document;
        }

        @Override
        public List<WarehouseApi.StockView> getStockByMaterialReferenceId(UUID materialReferenceId) {
            return stockByMaterial.stream()
                    .filter(view -> materialReferenceId.equals(view.materialReferenceId()))
                    .toList();
        }

        @Override
        public WarehouseView createWarehouse(CreateWarehouseCommand command) {
            createWarehouseCalls++;
            throw new UnsupportedOperationException();
        }

        private static void sleep(long ms) {
            try {
                Thread.sleep(ms);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            }
        }

        @FunctionalInterface
        private interface BlockingCallback {
            void run() throws InterruptedException;
        }

        private record StockByCellsCall(
                UUID warehouseId,
                UUID storageCellId,
                String search,
                int pageIndex,
                int pageSize) {}

        private record HistoryCall(
                UUID warehouseId,
                WarehouseApi.WarehouseHistoryFilter filter,
                int pageIndex,
                int pageSize) {}

        private record TaskListCall(UUID warehouseId) {}
    }

    private static final class InvalidWarehouseStateException extends RuntimeException {
        InvalidWarehouseStateException(String message) {
            super(message);
        }
    }
}
