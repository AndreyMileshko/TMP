package com.tmp.loadrunner;

import java.io.BufferedWriter;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import com.tmp.order.api.OrderId;
import com.tmp.order.api.OrderItemId;
import com.tmp.order.api.OrderQueryService;
import com.tmp.order.api.OrderSearchCriteria;
import com.tmp.order.api.OrderWorklistCriteria;
import com.tmp.order.api.OrderWorklistQuery;
import com.tmp.order.api.PageRequest;
import com.tmp.order.api.imports.OrderImportService;
import com.tmp.production.api.ProductionQueryApi;
import com.tmp.security.api.AuthenticationService;
import com.tmp.security.api.Login;
import com.tmp.security.api.SessionSummary;
import com.tmp.warehouse.api.WarehouseApi;
import com.tmp.warehouse.api.WarehouseApi.ReceiptCommand;
import org.springframework.context.ConfigurableApplicationContext;

/**
 * One JVM, one session, one LOAD-007 profile. Startup and authentication stay outside the window.
 */
final class BaselineSession {

    private static final long START_TIMEOUT_MS = 180_000L;
    private static final long LATE_START_MS = 5_000L;
    private static final long PROBE_NS = 5_000_000_000L;
    private static final int MAX_STEPS = 100_000;
    private static final List<String> READ_CYCLE = List.of(
            "worklist",
            "search_orders",
            "get_order",
            "get_order_items",
            "get_specification",
            "stock_summaries",
            "stock_cells",
            "production_list",
            "production_view");
    private static final List<String> MIXED_CYCLE = List.of(
            "worklist",
            "search_orders",
            "get_order",
            "stock_summaries",
            "production_list",
            "get_order_items",
            "stock_cells",
            "create_order",
            "receipt",
            "production_view");

    private BaselineSession() {
    }

    static int run(
            LoadCredentials credentials,
            Path planPath,
            String profile,
            Path syncDir,
            int warmupMs,
            int measureMs) throws SQLException {
        return run(credentials, planPath, profile, syncDir, warmupMs, measureMs, null);
    }

    static int run(
            LoadCredentials credentials,
            Path planPath,
            String profile,
            Path syncDir,
            int warmupMs,
            int measureMs,
            Path writeScopePath) throws SQLException {
        if (!"READ".equals(profile) && !"MIXED".equals(profile) && !"IDLE".equals(profile)) {
            throw new IllegalStateException("Profile must be READ, MIXED or IDLE");
        }
        if (warmupMs < 10_000 || warmupMs > 20_000 || measureMs < 1_000 || measureMs > 60_000) {
            throw new IllegalStateException("Warmup must be 10-20s and measurement at most 60s");
        }
        MixedScalingCatalog.WriteScope writeScope =
                MixedScalingCatalog.readWriteScope(writeScopePath);
        Plan plan = Plan.read(planPath);
        Path sync = BaselineCatalog.requireUnder(
                BaselineCatalog.reportsRoot(), syncDir, "Sync directory");
        BaselineCatalog.Loaded catalog = BaselineCatalog.read(Path.of(plan.catalog));
        assertWarehouse(plan, catalog);
        LoadSpringSession.assertMigrationsPresent(credentials);
        ConfigurableApplicationContext context = null;
        BufferedWriter samples = null;
        try {
            long springStart = System.nanoTime();
            context = LoadSpringSession.start(credentials);
            long startupMs = (System.nanoTime() - springStart) / 1_000_000L;
            long authStart = System.nanoTime();
            login(context, plan);
            long authMs = (System.nanoTime() - authStart) / 1_000_000L;
            Services services = Services.from(context, catalog, plan);
            long preflightStart = System.nanoTime();
            preflight(services);
            long preflightMs = (System.nanoTime() - preflightStart) / 1_000_000L;
            Files.createDirectories(sync);
            long readyAt = System.currentTimeMillis();
            writeReady(sync, plan.actor, readyAt);
            System.out.println("STARTUP_MS=" + startupMs);
            System.out.println("AUTH_MS=" + authMs);
            System.out.println("PREFLIGHT_MS=" + preflightMs);
            System.out.println("READY actor=" + plan.actor
                    + " epochMillis=" + readyAt
                    + " pid=" + ProcessHandle.current().pid());
            System.out.flush();
            long startAt = waitForStart(sync);
            waitUntil(sync, startAt);
            long syncWaitMs = Math.max(0L, System.currentTimeMillis() - readyAt);
            System.out.println("SYNC_WAIT_MS=" + syncWaitMs);
            samples = Files.newBufferedWriter(
                    BaselineCatalog.requireParent(sync).resolve("samples-" + plan.actor + ".txt"),
                    StandardCharsets.UTF_8);
            int code = measure(
                    sync,
                    samples,
                    services,
                    plan,
                    profile,
                    plan.actor,
                    new Limits(startAt, warmupMs, measureMs),
                    writeScope);
            System.out.println("SESSION_EXIT=" + code);
            System.out.flush();
            return code;
        } catch (SyncAbortException ex) {
            System.out.println("SESSION_EXIT=3");
            return 3;
        } catch (IOException ex) {
            throw new IllegalStateException("Could not write LOAD-007 samples", ex);
        } finally {
            Arrays.fill(plan.password, '\0');
            if (samples != null) {
                try {
                    samples.close();
                } catch (IOException ex) {
                    System.err.println("SAMPLE_CLOSE " + ex.getClass().getSimpleName());
                }
            }
            if (context != null) {
                context.close();
            }
        }
    }

    private static int measure(
            Path sync,
            BufferedWriter samples,
            Services services,
            Plan plan,
            String profile,
            String actor,
            Limits limits,
            MixedScalingCatalog.WriteScope writeScope) throws IOException {
        long warmupEnd = limits.startAt + limits.warmupMs;
        long measureEnd = warmupEnd + limits.measureMs;
        if (System.currentTimeMillis() > measureEnd) {
            writeAbort(sync, "late");
            return 3;
        }
        if ("IDLE".equals(profile)) {
            return holdIdle(sync, services, limits, warmupEnd, measureEnd);
        }
        List<String> cycle = "READ".equals(profile) ? READ_CYCLE : MIXED_CYCLE;
        long lastProbe = System.nanoTime();
        int steps = 0;
        int resourceStreak = 0;
        int emptyStreak = 0;
        String stop = "window";
        while (System.currentTimeMillis() < measureEnd && steps < MAX_STEPS) {
            if (Files.isRegularFile(sync.resolve("abort"))) {
                stop = "abort";
                break;
            }
            String phase = System.currentTimeMillis() >= warmupEnd ? "measure" : "warmup";
            String operation = cycle.get(steps % cycle.size());
            steps++;
            String prepared;
            try {
                prepared = prepareWrite(services, plan.writeTrack, actor, operation, writeScope);
            } catch (MixedScalingCatalog.MixedScalingCapException ex) {
                stop = "cap-" + ex.kind();
                writeAbort(sync, stop);
                break;
            }
            Outcome outcome = execute(
                    samples, services, profile, phase, actor, operation, prepared);
            if (!outcome.success && "RESOURCE".equals(outcome.category)) {
                resourceStreak++;
            } else {
                resourceStreak = 0;
            }
            if (!outcome.success && "EmptyBaselineResult".equals(outcome.errorClass)) {
                emptyStreak++;
            } else if (outcome.success) {
                emptyStreak = 0;
            }
            if (resourceStreak >= 5) {
                stop = "connections";
                writeAbort(sync, stop);
                break;
            }
            if (emptyStreak >= 3) {
                stop = "invariant";
                writeAbort(sync, stop);
                break;
            }
            if (System.nanoTime() - lastProbe > PROBE_NS) {
                probe(services.context);
                lastProbe = System.nanoTime();
            }
        }
        System.out.println("STOP_REASON=" + stop);
        return "window".equals(stop) ? 0 : 3;
    }

    private static int holdIdle(
            Path sync,
            Services services,
            Limits limits,
            long warmupEnd,
            long measureEnd) {
        long lastProbe = System.nanoTime();
        String stop = "window";
        while (System.currentTimeMillis() < measureEnd) {
            if (Files.isRegularFile(sync.resolve("abort"))) {
                stop = "abort";
                break;
            }
            if (System.nanoTime() - lastProbe > PROBE_NS) {
                probe(services.context);
                lastProbe = System.nanoTime();
            }
            try {
                Thread.sleep(250L);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                stop = "abort";
                break;
            }
        }
        System.out.println("STOP_REASON=" + stop);
        System.out.println("IDLE_HOLD_MS=" + limits.measureMs);
        return "window".equals(stop) ? 0 : 3;
    }

    private static String prepareWrite(
            Services services,
            String writeTrack,
            String actor,
            String operation,
            MixedScalingCatalog.WriteScope writeScope) {
        if (!"create_order".equals(operation) && !"receipt".equals(operation)) {
            return "";
        }
        if (MixedScalingCatalog.isMixedTrack(writeTrack)) {
            MixedScalingCatalog.Track track = MixedScalingCatalog.trackOf(writeTrack);
            if ("create_order".equals(operation)) {
                int sequence = writeScope == null
                        ? MixedScalingCatalog.allocateOrderSequence(track, actor)
                        : MixedScalingCatalog.allocateOrderSequence(track, actor, writeScope);
                return MixedScalingCatalog.mixedOrderNumber(track, actor, sequence);
            }
            int sequence = writeScope == null
                    ? MixedScalingCatalog.allocateReceiptSequence(track, actor)
                    : MixedScalingCatalog.allocateReceiptSequence(track, actor, writeScope);
            return MixedScalingCatalog.mixedArticle(track, actor, sequence);
        }
        int sequence = BaselineCatalog.allocateSequence(actor);
        if ("create_order".equals(operation)) {
            return BaselineCatalog.mixedOrderNumber(actor, sequence);
        }
        return BaselineCatalog.mixedArticle(actor, sequence);
    }

    private static Outcome execute(
            BufferedWriter samples,
            Services services,
            String profile,
            String phase,
            String actor,
            String operation,
            String prepared) throws IOException {
        long wall = System.currentTimeMillis();
        long started = System.nanoTime();
        boolean success = true;
        String error = "none";
        String category = "NONE";
        try {
            dispatch(services, operation, prepared);
        } catch (RuntimeException ex) {
            success = false;
            error = ex.getClass().getSimpleName();
            category = BaselineStats.classify(error, ex.getMessage());
            System.err.println("OP_ERROR op=" + operation + " class=" + error);
        }
        long duration = System.nanoTime() - started;
        samples.write("profile=" + profile
                + " phase=" + phase
                + " user=" + actor
                + " op=" + operation
                + " wallMs=" + wall
                + " durationNs=" + duration
                + " success=" + success
                + " error=" + error
                + " category=" + category
                + "\n");
        samples.flush();
        return new Outcome(success, error, category);
    }

    private static void dispatch(Services services, String operation, String prepared) {
        switch (operation) {
            case "worklist" -> worklist(services);
            case "search_orders" -> searchOrders(services);
            case "get_order" -> getOrder(services);
            case "get_order_items" -> getItems(services);
            case "get_specification" -> getSpecification(services);
            case "stock_summaries" -> stockSummaries(services);
            case "stock_cells" -> stockCells(services);
            case "production_list" -> productionList(services);
            case "production_view" -> productionView(services);
            case "create_order" -> createOrder(services, prepared);
            case "receipt" -> receive(services, prepared);
            default -> throw new IllegalStateException("Unknown baseline operation");
        }
    }

    private static void preflight(Services services) {
        worklist(services);
        searchOrders(services);
        getOrder(services);
        getItems(services);
        getSpecification(services);
        stockSummaries(services);
        stockCells(services);
        productionList(services);
        productionView(services);
    }

    private static void worklist(Services services) {
        int rows = services.worklist.listWorklistRows(
                OrderWorklistCriteria.builder()
                        .quickSearch(BaselineCatalog.CUSTOMER)
                        .build()).size();
        if (rows < services.catalog.requestedOrders()) {
            throw new EmptyBaselineResult();
        }
    }

    private static void searchOrders(Services services) {
        int pages = Math.max(1, (services.catalog.requestedOrders() + 49) / 50);
        int page = services.pageCursor % pages;
        services.pageCursor++;
        long total = services.orders.searchOrders(
                OrderSearchCriteria.builder().customerName(BaselineCatalog.CUSTOMER).build(),
                PageRequest.of(page, 50)).totalElements();
        if (total < services.catalog.requestedOrders()) {
            throw new EmptyBaselineResult();
        }
    }

    private static void getOrder(Services services) {
        services.currentOrderId = null;
        int index = services.orderCursor % services.catalog.orderIds().size();
        UUID orderId = services.catalog.orderIds().get(index);
        services.orderCursor++;
        if (services.orders.getOrder(OrderId.of(orderId)).isEmpty()) {
            throw new EmptyBaselineResult();
        }
        services.currentOrderId = orderId;
    }

    private static void getItems(Services services) {
        services.lastItemId = null;
        if (services.currentOrderId == null) {
            throw new EmptyBaselineResult();
        }
        var items = services.orders.getOrderItems(
                OrderId.of(services.currentOrderId), PageRequest.firstPage());
        if (items.content().size() != 1) {
            throw new EmptyBaselineResult();
        }
        services.lastItemId = items.content().get(0).orderItemId().value();
    }

    private static void getSpecification(Services services) {
        if (services.lastItemId == null) {
            throw new EmptyBaselineResult();
        }
        var specification = services.orders.getCurrentItemSpecification(
                OrderItemId.of(services.lastItemId));
        if (specification.isEmpty()) {
            throw new EmptyBaselineResult();
        }
    }

    private static void stockSummaries(Services services) {
        var page = services.warehouse.listStockSummaries(
                services.catalog.readWarehouseId(), "L7READ", 0, 20);
        if (page.totalElements() < 1L) {
            throw new EmptyBaselineResult();
        }
    }

    private static void stockCells(Services services) {
        var page = services.warehouse.listStockByCells(
                services.catalog.readWarehouseId(), services.catalog.readCellId(), "L7READ", 0, 20);
        if (page.content().isEmpty()) {
            throw new EmptyBaselineResult();
        }
    }

    private static void productionList(Services services) {
        int size = Math.min(20, services.catalog.orderIds().size());
        List<UUID> batch = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            int index = (services.listCursor + i) % services.catalog.orderIds().size();
            batch.add(services.catalog.orderIds().get(index));
        }
        services.listCursor += size;
        if (services.production.getOrderProductionListFacts(batch).size() != batch.size()) {
            throw new EmptyBaselineResult();
        }
    }

    private static void productionView(Services services) {
        if (services.currentOrderId == null) {
            throw new EmptyBaselineResult();
        }
        ProductionQueryApi.OrderProductionView view =
                services.production.getOrderProductionView(services.currentOrderId);
        if (view.itemCount() < 1) {
            throw new EmptyBaselineResult();
        }
    }

    private static void createOrder(Services services, String orderNumber) {
        if (orderNumber.isBlank()) {
            throw new IllegalStateException("Mixed order number was not prepared");
        }
        UUID created = MixedScalingCatalog.isMixedTrack(services.writeTrack)
                ? MixedScalingCatalog.importOrder(
                        MixedScalingCatalog.trackOf(services.writeTrack),
                        services.imports,
                        orderNumber)
                : BaselineCatalog.importOrder(services.imports, orderNumber);
        if (created == null) {
            throw new EmptyBaselineResult();
        }
    }

    private static void receive(Services services, String article) {
        if (article.isBlank()) {
            throw new IllegalStateException("Receipt article was not prepared");
        }
        UUID material = services.warehouse.receive(new ReceiptCommand(
                article,
                MixedScalingCatalog.isMixedTrack(services.writeTrack)
                        ? services.writeTrack + " write"
                        : "LOAD-007 write",
                BaselineCatalog.COLOR,
                "",
                BaselineCatalog.UNIT,
                BigDecimal.ONE,
                services.writeWarehouseId,
                services.writeCellId)).materialReferenceId();
        if (material == null) {
            throw new EmptyBaselineResult();
        }
    }

    private static void probe(ConfigurableApplicationContext context) {
        try {
            ResourceProbe.print("during", context);
        } catch (RuntimeException ex) {
            System.err.println("PROBE_ERROR " + ex.getClass().getSimpleName());
        }
    }

    private static void login(ConfigurableApplicationContext context, Plan plan) {
        AuthenticationService authentication = context.getBean(AuthenticationService.class);
        SessionSummary session = authentication.login(Login.of(plan.login), plan.password);
        if (!authentication.isAuthenticated() || !plan.userId.equals(session.userId().value())) {
            throw new IllegalStateException("Authenticated user does not match the LOAD-007 plan");
        }
    }

    private static void assertWarehouse(Plan plan, BaselineCatalog.Loaded catalog) {
        if (MixedScalingCatalog.isMixedTrack(plan.writeTrack)) {
            if ("A".equals(plan.actor)) {
                expectWarehouse(
                        plan,
                        catalog.writeWarehouseA(),
                        catalog.writeCellA());
            } else if ("B".equals(plan.actor)) {
                expectWarehouse(
                        plan,
                        catalog.writeWarehouseB(),
                        catalog.writeCellB());
            }
            return;
        }
        UUID expected;
        UUID cell;
        if ("A".equals(plan.actor)) {
            expected = catalog.writeWarehouseA();
            cell = catalog.writeCellA();
        } else if ("B".equals(plan.actor)) {
            expected = catalog.writeWarehouseB();
            cell = catalog.writeCellB();
        } else if (BaselineCatalog.isScalingActor(plan.actor)) {
            expected = catalog.readWarehouseId();
            cell = catalog.readCellId();
        } else {
            throw new IllegalStateException("Actor is not allowed in a baseline session");
        }
        expectWarehouse(plan, expected, cell);
    }

    private static void expectWarehouse(Plan plan, UUID expectedWarehouse, UUID expectedCell) {
        if (!expectedWarehouse.equals(plan.writeWarehouseId)
                || !expectedCell.equals(plan.writeCellId)) {
            throw new IllegalStateException("Actor plan does not match the LOAD-007 catalog");
        }
    }

    private static void writeReady(Path syncDir, String actor, long readyAt) {
        try {
            Files.writeString(
                    syncDir.resolve("ready-" + actor),
                    Long.toString(readyAt),
                    StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new IllegalStateException("Could not publish the ready signal", ex);
        }
    }

    private static void writeAbort(Path syncDir, String reason) {
        try {
            Files.writeString(syncDir.resolve("abort"), reason, StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new IllegalStateException("Could not publish the abort signal", ex);
        }
    }

    private static long waitForStart(Path syncDir) {
        Path start = syncDir.resolve("start");
        long deadline = System.currentTimeMillis() + START_TIMEOUT_MS;
        try {
            while (!Files.isRegularFile(start)) {
                if (Files.isRegularFile(syncDir.resolve("abort"))
                        || System.currentTimeMillis() > deadline) {
                    throw new SyncAbortException();
                }
                Thread.sleep(20L);
            }
            return Long.parseLong(Files.readString(start, StandardCharsets.UTF_8).trim());
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new SyncAbortException();
        } catch (IOException ex) {
            throw new IllegalStateException("Could not read the start signal", ex);
        } catch (NumberFormatException ex) {
            throw new IllegalStateException("Start signal is not an epoch millis", ex);
        }
    }

    private static void waitUntil(Path syncDir, long target) {
        long late = target + LATE_START_MS;
        try {
            while (System.currentTimeMillis() < target) {
                if (Files.isRegularFile(syncDir.resolve("abort"))
                        || System.currentTimeMillis() > late) {
                    break;
                }
                Thread.sleep(1L);
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new SyncAbortException();
        }
    }

    private static final class SyncAbortException extends RuntimeException {
        private static final long serialVersionUID = 1L;
    }

    private static final class EmptyBaselineResult extends RuntimeException {
        private static final long serialVersionUID = 1L;
    }

    private static final class Outcome {
        private final boolean success;
        private final String errorClass;
        private final String category;

        private Outcome(boolean success, String errorClass, String category) {
            this.success = success;
            this.errorClass = errorClass;
            this.category = category;
        }
    }

    private static final class Services {
        private final ConfigurableApplicationContext context;
        private final BaselineCatalog.Loaded catalog;
        private final OrderWorklistQuery worklist;
        private final OrderQueryService orders;
        private final OrderImportService imports;
        private final WarehouseApi warehouse;
        private final ProductionQueryApi production;
        private final UUID writeWarehouseId;
        private final UUID writeCellId;
        private final String writeTrack;
        private int orderCursor;
        private int pageCursor;
        private int listCursor;
        private UUID currentOrderId;
        private UUID lastItemId;

        private Services(
                ConfigurableApplicationContext context, BaselineCatalog.Loaded catalog, Plan plan) {
            this.context = context;
            this.catalog = catalog;
            this.worklist = context.getBean(OrderWorklistQuery.class);
            this.orders = context.getBean(OrderQueryService.class);
            this.imports = context.getBean(OrderImportService.class);
            this.warehouse = context.getBean(WarehouseApi.class);
            this.production = context.getBean(ProductionQueryApi.class);
            this.writeWarehouseId = plan.writeWarehouseId;
            this.writeCellId = plan.writeCellId;
            this.writeTrack = plan.writeTrack;
        }

        private static Services from(
                ConfigurableApplicationContext context, BaselineCatalog.Loaded catalog, Plan plan) {
            return new Services(context, catalog, plan);
        }
    }

    private record Limits(long startAt, int warmupMs, int measureMs) {
    }

    private static final class Plan {
        private final String actor;
        private final String login;
        private final char[] password;
        private final UUID userId;
        private final String catalog;
        private final UUID writeWarehouseId;
        private final UUID writeCellId;
        private final String writeTrack;

        private Plan(
                String actor,
                String login,
                char[] password,
                UUID userId,
                String catalog,
                UUID writeWarehouseId,
                UUID writeCellId,
                String writeTrack) {
            this.actor = actor;
            this.login = login;
            this.password = password;
            this.userId = userId;
            this.catalog = catalog;
            this.writeWarehouseId = writeWarehouseId;
            this.writeCellId = writeCellId;
            this.writeTrack = writeTrack == null || writeTrack.isBlank() ? "LOAD-007" : writeTrack;
        }

        private static Plan read(Path planPath) {
            Path normalized = planPath.toAbsolutePath().normalize();
            Path file = normalized;
            if (!normalized.startsWith(BaselineCatalog.secretsRoot())
                    && !normalized.startsWith(BaselineCatalog.reportsRoot())) {
                throw new IllegalStateException("Actor plan is outside allowed LOAD directories");
            }
            if (!Files.isRegularFile(file)) {
                throw new IllegalStateException("Actor plan is missing");
            }
            Map<String, String> values = ConcurrencyVerdict.readMap(file);
            String actor = required(values, "actor");
            if (!BaselineCatalog.isSessionActor(actor)) {
                throw new IllegalStateException("Actor must be A through T");
            }
            String track = values.getOrDefault("writeTrack", "LOAD-007");
            if (!"LOAD-007".equals(track) && !MixedScalingCatalog.isMixedTrack(track)) {
                throw new IllegalStateException("Unsupported writeTrack");
            }
            return new Plan(
                    actor,
                    required(values, "login"),
                    required(values, "password").toCharArray(),
                    UUID.fromString(required(values, "userId")),
                    required(values, "catalog"),
                    UUID.fromString(required(values, "writeWarehouseId")),
                    UUID.fromString(required(values, "writeCellId")),
                    track);
        }

        private static String required(Map<String, String> values, String key) {
            String value = values.get(key);
            if (value == null || value.isBlank()) {
                throw new IllegalStateException("Actor plan is missing " + key);
            }
            return value;
        }
    }
}
