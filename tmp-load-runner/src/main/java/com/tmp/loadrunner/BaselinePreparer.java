package com.tmp.loadrunner;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import com.tmp.order.api.OrderQueryService;
import com.tmp.order.api.OrderSearchCriteria;
import com.tmp.order.api.OrderSummaryDto;
import com.tmp.order.api.PageRequest;
import com.tmp.order.api.PageResult;
import com.tmp.order.api.imports.OrderImportService;
import com.tmp.order.capability.OrderManagementPermissions;
import com.tmp.production.api.ProductionApplicationApi;
import com.tmp.production.api.ProductionQueryApi;
import com.tmp.production.security.ProductionPermissions;
import com.tmp.security.api.AuthenticationService;
import com.tmp.security.api.DisplayName;
import com.tmp.security.api.Login;
import com.tmp.security.api.PasswordResetResult;
import com.tmp.security.api.PermissionId;
import com.tmp.security.api.RoleAdministrationService;
import com.tmp.security.api.RoleId;
import com.tmp.security.api.RoleSummary;
import com.tmp.security.api.SecurityPermissions;
import com.tmp.security.api.SystemRolePermissionEnsureService;
import com.tmp.security.api.UserAdministrationService;
import com.tmp.security.api.UserCreationResult;
import com.tmp.security.api.UserId;
import com.tmp.security.api.UserSummary;
import com.tmp.warehouse.api.WarehouseApi;
import com.tmp.warehouse.api.WarehouseApi.CreateStorageCellCommand;
import com.tmp.warehouse.api.WarehouseApi.CreateWarehouseCommand;
import com.tmp.warehouse.api.WarehouseApi.ReceiptCommand;
import com.tmp.warehouse.api.WarehouseApi.StorageCellView;
import com.tmp.warehouse.api.WarehouseApi.WarehouseStockPage;
import com.tmp.warehouse.api.WarehouseApi.WarehouseView;
import com.tmp.warehouse.api.WarehouseReferenceQueryApi;
import com.tmp.warehouse.security.WarehousePermissions;
import org.springframework.context.ConfigurableApplicationContext;

/**
 * Seeds a bounded LOAD-007 dataset through application services.
 * Existing LOAD-005 and LOAD-006 rows are not updated.
 */
final class BaselinePreparer {

    private static final String SECURITY_ADMINISTRATOR = "Security Administrator";
    private static final String[] ARTICLES = {"L7READA", "L7READB", "L7READC"};
    private static final SecureRandom RANDOM = new SecureRandom();

    private BaselinePreparer() {
    }

    /**
     * Ensures read-only LOAD-008 actors C, D and E against the existing LOAD-007 catalog.
     * Does not seed orders or change stock.
     */
    static void prepareReadScalingActors(LoadCredentials credentials) throws SQLException {
        Path catalog = BaselineCatalog.reportRoot().resolve("catalog.txt");
        if (!java.nio.file.Files.isRegularFile(catalog)) {
            throw new IllegalStateException("LOAD-007 catalog is missing; seed baseline data first");
        }
        BaselineCatalog.Loaded loaded = BaselineCatalog.read(catalog);
        LoadSpringSession.assertMigrationsPresent(credentials);
        ConfigurableApplicationContext context = null;
        Actor third = null;
        Actor fourth = null;
        Actor fifth = null;
        try {
            context = LoadSpringSession.start(credentials);
            grantAdminAccess(context);
            AuthenticationService authentication = context.getBean(AuthenticationService.class);
            loginAdmin(authentication, credentials);
            WarehouseApi warehouse = context.getBean(WarehouseApi.class);
            third = ensureActor(context, authentication, credentials, "C");
            fourth = ensureActor(context, authentication, credentials, "D");
            fifth = ensureActor(context, authentication, credentials, "E");
            loginAdmin(authentication, credentials);
            assignReadOnlyActor(context, third, warehouse, loaded.readWarehouseId());
            assignReadOnlyActor(context, fourth, warehouse, loaded.readWarehouseId());
            assignReadOnlyActor(context, fifth, warehouse, loaded.readWarehouseId());
            writePlan(third, catalog, loaded.readWarehouseId(), loaded.readCellId());
            writePlan(fourth, catalog, loaded.readWarehouseId(), loaded.readCellId());
            writePlan(fifth, catalog, loaded.readWarehouseId(), loaded.readCellId());
            System.out.println("READ_SCALING_ACTORS_DONE actors=C,D,E"
                    + " catalogOrders=" + loaded.requestedOrders());
            System.out.flush();
        } finally {
            wipe(third);
            wipe(fourth);
            wipe(fifth);
            if (context != null) {
                context.close();
            }
        }
    }

    /**
     * Grants MIXED write permissions and LOAD-009 writeTrack for actors A–E.
     * Creates dedicated writer warehouses for C, D and E when needed.
     */
    static void prepareMixedScalingActors(LoadCredentials credentials) throws SQLException {
        prepareMixedScalingActors(credentials, MixedScalingCatalog.Track.LOAD_009);
    }

    /**
     * Grants MIXED write permissions for one mixed track. LOAD-010 plans stay
     * under a separate secret directory and do not overwrite LOAD-007/009 plans.
     */
    static void prepareMixedScalingActors(
            LoadCredentials credentials, MixedScalingCatalog.Track track) throws SQLException {
        if (track == MixedScalingCatalog.Track.LOAD_011) {
            prepareLoad011MixedScalingActors(credentials, track);
            return;
        }
        Path catalog = BaselineCatalog.reportRoot().resolve("catalog.txt");
        if (!java.nio.file.Files.isRegularFile(catalog)) {
            throw new IllegalStateException("LOAD-007 catalog is missing; seed baseline data first");
        }
        BaselineCatalog.Loaded loaded = BaselineCatalog.read(catalog);
        LoadSpringSession.assertMigrationsPresent(credentials);
        ConfigurableApplicationContext context = null;
        Actor first = null;
        Actor second = null;
        Actor third = null;
        Actor fourth = null;
        Actor fifth = null;
        try {
            context = LoadSpringSession.start(credentials);
            grantAdminAccess(context);
            AuthenticationService authentication = context.getBean(AuthenticationService.class);
            loginAdmin(authentication, credentials);
            UUID adminId = authentication.currentSession().orElseThrow().userId().value();
            WarehouseApi warehouse = context.getBean(WarehouseApi.class);
            WarehouseView warehouseC = ensureWarehouse(warehouse, "L7WC", "LOAD-009 writer C");
            WarehouseView warehouseD = ensureWarehouse(warehouse, "L7WD", "LOAD-009 writer D");
            WarehouseView warehouseE = ensureWarehouse(warehouse, "L7WE", "LOAD-009 writer E");
            StorageCellView cellC = ensureCell(warehouse, warehouseC.warehouseId(), "WC");
            StorageCellView cellD = ensureCell(warehouse, warehouseD.warehouseId(), "WD");
            StorageCellView cellE = ensureCell(warehouse, warehouseE.warehouseId(), "WE");
            warehouse.assignUserToWarehouse(warehouseC.warehouseId(), adminId);
            warehouse.assignUserToWarehouse(warehouseD.warehouseId(), adminId);
            warehouse.assignUserToWarehouse(warehouseE.warehouseId(), adminId);
            first = ensureActor(context, authentication, credentials, "A");
            second = ensureActor(context, authentication, credentials, "B");
            third = ensureActor(context, authentication, credentials, "C");
            fourth = ensureActor(context, authentication, credentials, "D");
            fifth = ensureActor(context, authentication, credentials, "E");
            loginAdmin(authentication, credentials);
            assignActor(context, first, warehouse,
                    loaded.readWarehouseId(), loaded.writeWarehouseA());
            assignActor(context, second, warehouse,
                    loaded.readWarehouseId(), loaded.writeWarehouseB());
            assignActor(context, third, warehouse,
                    loaded.readWarehouseId(), warehouseC.warehouseId());
            assignActor(context, fourth, warehouse,
                    loaded.readWarehouseId(), warehouseD.warehouseId());
            assignActor(context, fifth, warehouse,
                    loaded.readWarehouseId(), warehouseE.warehouseId());
            Path secrets = track.secretRoot();
            writePlan(first, catalog, loaded.writeWarehouseA(), loaded.writeCellA(),
                    track.id(), secrets);
            writePlan(second, catalog, loaded.writeWarehouseB(), loaded.writeCellB(),
                    track.id(), secrets);
            writePlan(third, catalog, warehouseC.warehouseId(), cellC.storageCellId(),
                    track.id(), secrets);
            writePlan(fourth, catalog, warehouseD.warehouseId(), cellD.storageCellId(),
                    track.id(), secrets);
            writePlan(fifth, catalog, warehouseE.warehouseId(), cellE.storageCellId(),
                    track.id(), secrets);
            System.out.println("MIXED_SCALING_ACTORS_DONE actors=A,B,C,D,E writeTrack="
                    + track.id());
            System.out.flush();
        } finally {
            wipe(first);
            wipe(second);
            wipe(third);
            wipe(fourth);
            wipe(fifth);
            if (context != null) {
                context.close();
            }
        }
    }

    private static void prepareLoad011MixedScalingActors(
            LoadCredentials credentials, MixedScalingCatalog.Track track) throws SQLException {
        Path catalog = BaselineCatalog.reportRoot().resolve("catalog.txt");
        if (!Files.isRegularFile(catalog)) {
            throw new IllegalStateException("LOAD-007 catalog is missing; seed baseline data first");
        }
        BaselineCatalog.Loaded loaded = BaselineCatalog.read(catalog);
        LoadSpringSession.assertMigrationsPresent(credentials);
        ConfigurableApplicationContext context = null;
        List<Actor> actors = new ArrayList<>();
        try {
            context = LoadSpringSession.start(credentials);
            grantAdminAccess(context);
            AuthenticationService authentication = context.getBean(AuthenticationService.class);
            loginAdmin(authentication, credentials);
            UUID adminId = authentication.currentSession().orElseThrow().userId().value();
            WarehouseApi warehouse = context.getBean(WarehouseApi.class);
            for (String actor : BaselineCatalog.sessionActorsUpTo(track.maxActors())) {
                actors.add(ensureActor(context, authentication, credentials, actor));
            }
            loginAdmin(authentication, credentials);
            assignActor(context, actors.get(0), warehouse,
                    loaded.readWarehouseId(), loaded.writeWarehouseA());
            assignActor(context, actors.get(1), warehouse,
                    loaded.readWarehouseId(), loaded.writeWarehouseB());
            for (int index = 2; index < actors.size(); index++) {
                String actor = actors.get(index).actor;
                String code = "L7W" + actor;
                WarehouseView writer = ensureWarehouse(warehouse, code, "LOAD-011 writer " + actor);
                StorageCellView cell = ensureCell(warehouse, writer.warehouseId(), actor);
                warehouse.assignUserToWarehouse(writer.warehouseId(), adminId);
                assignActor(context, actors.get(index), warehouse,
                        loaded.readWarehouseId(), writer.warehouseId());
                writePlan(actors.get(index), catalog, writer.warehouseId(), cell.storageCellId(),
                        track.id(), track.secretRoot());
            }
            writePlan(actors.get(0), catalog, loaded.writeWarehouseA(), loaded.writeCellA(),
                    track.id(), track.secretRoot());
            writePlan(actors.get(1), catalog, loaded.writeWarehouseB(), loaded.writeCellB(),
                    track.id(), track.secretRoot());
            StringBuilder names = new StringBuilder();
            for (int index = 0; index < actors.size(); index++) {
                if (index > 0) {
                    names.append(',');
                }
                names.append(actors.get(index).actor);
            }
            System.out.println("MIXED_SCALING_ACTORS_DONE actors=" + names + " writeTrack="
                    + track.id());
            System.out.flush();
        } finally {
            for (Actor actor : actors) {
                wipe(actor);
            }
            if (context != null) {
                context.close();
            }
        }
    }

    static void prepare(LoadCredentials credentials, int orderCount) throws SQLException {
        if (!BaselineCatalog.allowedCount(orderCount)) {
            throw new IllegalStateException("Baseline order count must be 100, 500 or 1000");
        }
        LoadSpringSession.assertMigrationsPresent(credentials);
        ConfigurableApplicationContext context = null;
        Actor first = null;
        Actor second = null;
        try {
            context = LoadSpringSession.start(credentials);
            grantAdminAccess(context);
            AuthenticationService authentication = context.getBean(AuthenticationService.class);
            loginAdmin(authentication, credentials);
            UUID adminId = authentication.currentSession().orElseThrow().userId().value();
            WarehouseApi warehouse = context.getBean(WarehouseApi.class);
            ensureProductionWarehouse(context, warehouse);
            WarehouseView readWarehouse = ensureWarehouse(warehouse, "L7READ", "LOAD-007 read");
            StorageCellView readCell = ensureCell(warehouse, readWarehouse.warehouseId(), "READ");
            warehouse.assignUserToWarehouse(readWarehouse.warehouseId(), adminId);
            ensureReadStock(warehouse, readWarehouse.warehouseId(), readCell.storageCellId());
            WarehouseView warehouseA = ensureWarehouse(warehouse, "L7WA", "LOAD-007 writer A");
            WarehouseView warehouseB = ensureWarehouse(warehouse, "L7WB", "LOAD-007 writer B");
            StorageCellView cellA = ensureCell(warehouse, warehouseA.warehouseId(), "WA");
            StorageCellView cellB = ensureCell(warehouse, warehouseB.warehouseId(), "WB");
            warehouse.assignUserToWarehouse(warehouseA.warehouseId(), adminId);
            warehouse.assignUserToWarehouse(warehouseB.warehouseId(), adminId);
            List<String> numbers = new ArrayList<>();
            List<UUID> ids = new ArrayList<>();
            int created = seedOrders(context, orderCount, adminId, numbers, ids);
            first = ensureActor(context, authentication, credentials, "A");
            second = ensureActor(context, authentication, credentials, "B");
            loginAdmin(authentication, credentials);
            assignActor(context, first, warehouse,
                    readWarehouse.warehouseId(), warehouseA.warehouseId());
            assignActor(context, second, warehouse,
                    readWarehouse.warehouseId(), warehouseB.warehouseId());
            BaselineCatalog.Loaded loaded = new BaselineCatalog.Loaded(
                    orderCount,
                    readWarehouse.warehouseId(),
                    readCell.storageCellId(),
                    warehouseA.warehouseId(),
                    cellA.storageCellId(),
                    warehouseB.warehouseId(),
                    cellB.storageCellId(),
                    numbers,
                    ids);
            Path catalog = BaselineCatalog.reportRoot().resolve("catalog.txt");
            BaselineCatalog.write(catalog, loaded);
            writePlan(first, catalog, warehouseA.warehouseId(), cellA.storageCellId());
            writePlan(second, catalog, warehouseB.warehouseId(), cellB.storageCellId());
            System.out.println("SEED_DONE orders=" + orderCount
                    + " created=" + created
                    + " reused=" + (orderCount - created)
                    + " positions=" + orderCount
                    + " specLines=" + (orderCount * BaselineCatalog.SPEC_LINES));
            System.out.flush();
        } finally {
            wipe(first);
            wipe(second);
            if (context != null) {
                context.close();
            }
        }
    }

    private static int seedOrders(
            ConfigurableApplicationContext context, int orderCount, UUID adminId,
            List<String> numbers, List<UUID> ids) {
        Map<String, UUID> existing = findBaselineOrders(context);
        OrderImportService imports = context.getBean(OrderImportService.class);
        ProductionApplicationApi production = context.getBean(ProductionApplicationApi.class);
        ProductionQueryApi query = context.getBean(ProductionQueryApi.class);
        int created = 0;
        for (int index = 1; index <= orderCount; index++) {
            String number = BaselineCatalog.baselineNumber(index);
            UUID id = existing.get(number);
            if (id == null) {
                id = BaselineCatalog.importOrder(imports, number);
                created++;
            }
            acceptIfNeeded(production, query, id, adminId);
            numbers.add(number);
            ids.add(id);
            if (index % 10 == 0 || index == orderCount) {
                System.out.println("SEED_PROGRESS index=" + index
                        + " created=" + created
                        + " reused=" + (index - created));
                System.out.flush();
            }
        }
        return created;
    }

    private static Map<String, UUID> findBaselineOrders(ConfigurableApplicationContext context) {
        OrderQueryService orders = context.getBean(OrderQueryService.class);
        OrderSearchCriteria criteria = OrderSearchCriteria.builder()
                .customerName(BaselineCatalog.CUSTOMER)
                .build();
        Map<String, UUID> found = new TreeMap<>();
        int page = 0;
        while (page < 50) {
            PageResult<OrderSummaryDto> result =
                    orders.searchOrders(criteria, PageRequest.of(page, 100));
            for (OrderSummaryDto row : result.content()) {
                if (row.orderNumber().matches("L7-\\d{4}")) {
                    found.put(row.orderNumber(), row.orderId().value());
                }
            }
            if (result.content().isEmpty() || (long) (page + 1) * 100L >= result.totalElements()) {
                break;
            }
            page++;
        }
        return found;
    }

    private static void acceptIfNeeded(
            ProductionApplicationApi production,
            ProductionQueryApi query,
            UUID orderId,
            UUID adminId) {
        ProductionQueryApi.OrderProductionViewStatus status =
                query.getOrderProductionView(orderId).status();
        if (status == ProductionQueryApi.OrderProductionViewStatus.NOT_ACCEPTED) {
            production.acceptOrderIntoProduction(orderId, adminId.toString());
            status = query.getOrderProductionView(orderId).status();
        }
        if (status != ProductionQueryApi.OrderProductionViewStatus.IN_PRODUCTION) {
            throw new IllegalStateException("Baseline order is " + status);
        }
    }

    private static void ensureReadStock(WarehouseApi warehouse, UUID warehouseId, UUID cellId) {
        for (String article : ARTICLES) {
            WarehouseStockPage page = warehouse.listStockSummaries(warehouseId, article, 0, 20);
            boolean present = page.content().stream()
                    .anyMatch(row -> article.equals(row.article()));
            if (!present) {
                warehouse.receive(new ReceiptCommand(
                        article,
                        "LOAD-007 " + article,
                        BaselineCatalog.COLOR,
                        "",
                        BaselineCatalog.UNIT,
                        new BigDecimal("100"),
                        warehouseId,
                        cellId));
            }
        }
    }

    private static WarehouseView ensureWarehouse(WarehouseApi warehouse, String code, String name) {
        for (WarehouseView view : warehouse.listWarehouses()) {
            if (code.equals(view.code())) {
                return view;
            }
        }
        return warehouse.createWarehouse(new CreateWarehouseCommand(code, name, true));
    }

    private static StorageCellView ensureCell(
            WarehouseApi warehouse, UUID warehouseId, String code) {
        for (StorageCellView cell : warehouse.listStorageCells(warehouseId)) {
            if (code.equals(cell.code())) {
                return cell;
            }
        }
        return warehouse.createStorageCell(new CreateStorageCellCommand(warehouseId, code, true));
    }

    private static void ensureProductionWarehouse(
            ConfigurableApplicationContext context, WarehouseApi warehouse) {
        Optional<WarehouseReferenceQueryApi.WarehouseReferenceView> existing =
                context.getBean(WarehouseReferenceQueryApi.class).findProductionWarehouse();
        if (existing.isPresent()) {
            System.out.println("PRODUCTION_WAREHOUSE=REUSED");
            return;
        }
        WarehouseView created = ensureWarehouse(warehouse, "L7PROD", "LOAD-007 production");
        warehouse.setProductionWarehouse(created.warehouseId());
        System.out.println("PRODUCTION_WAREHOUSE=ASSIGNED");
    }

    private static Actor ensureActor(
            ConfigurableApplicationContext context,
            AuthenticationService authentication,
            LoadCredentials credentials,
            String actor) {
        String login = "l7baseline" + actor.toLowerCase(Locale.ROOT);
        UserAdministrationService users = context.getBean(UserAdministrationService.class);
        UserSummary existing = findUser(users, login);
        if (existing != null) {
            return reuseActor(users, authentication, credentials, actor, login, existing.id());
        }
        try {
            UserCreationResult created = users.createUser(
                    Login.of(login), DisplayName.of("LOAD-007 " + actor));
            char[] password = randomPassword();
            activate(authentication, login, created.activationCode(), password);
            loginAdmin(authentication, credentials);
            return new Actor(actor, created.user().id(), login, password);
        } catch (RuntimeException ex) {
            if (!"DuplicateLoginException".equals(ex.getClass().getSimpleName())) {
                throw ex;
            }
            loginAdmin(authentication, credentials);
            UserSummary again = findUser(users, login);
            if (again == null) {
                throw ex;
            }
            return reuseActor(users, authentication, credentials, actor, login, again.id());
        }
    }

    private static Actor reuseActor(
            UserAdministrationService users,
            AuthenticationService authentication,
            LoadCredentials credentials,
            String actor,
            String login,
            UserId userId) {
        Path plan = BaselineCatalog.secretRoot().resolve(planName(actor));
        if (!Files.isRegularFile(plan)) {
            PasswordResetResult reset = users.requestPasswordReset(userId);
            char[] password = randomPassword();
            activate(authentication, login, reset.activationCode(), password);
            loginAdmin(authentication, credentials);
            return new Actor(actor, userId, login, password);
        }
        Map<String, String> previous = ConcurrencyVerdict.readMap(plan);
        if (!login.equals(previous.get("login"))) {
            throw new IllegalStateException("Existing LOAD-007 plan does not match " + login);
        }
        String secret = previous.get("password");
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException("Existing LOAD-007 plan has no password");
        }
        return new Actor(actor, userId, login, secret.toCharArray());
    }

    private static UserSummary findUser(UserAdministrationService users, String login) {
        for (UserSummary summary : users.searchUsers(login, 5)) {
            if (login.equalsIgnoreCase(summary.login().value())) {
                return summary;
            }
        }
        return null;
    }

    private static void activate(
            AuthenticationService authentication,
            String login,
            String activationCode,
            char[] password) {
        char[] current = password.clone();
        char[] confirmation = password.clone();
        try {
            authentication.completePasswordSetup(
                    Login.of(login), activationCode, current, confirmation);
        } finally {
            Arrays.fill(current, '\0');
            Arrays.fill(confirmation, '\0');
        }
        authentication.logout();
    }

    private static void assignActor(
            ConfigurableApplicationContext context,
            Actor actor,
            WarehouseApi warehouse,
            UUID readWarehouseId,
            UUID writeWarehouseId) {
        RoleAdministrationService roles = context.getBean(RoleAdministrationService.class);
        String roleName = "L7-BASELINE-" + actor.actor;
        RoleSummary role = roles.listRoles().stream()
                .filter(candidate -> roleName.equals(candidate.name()))
                .findFirst()
                .orElseGet(() -> roles.createRole(roleName, "LOAD-007 " + actor.actor));
        RoleId roleId = roles.setRolePermissions(role.id(), actorPermissions()).id();
        if (!roles.listRolesForUser(actor.userId).contains(roleId)) {
            roles.assignRole(actor.userId, roleId);
        }
        Set<PermissionId> effective = roles.listEffectivePermissionsForUser(actor.userId);
        if (!effective.equals(actorPermissions())) {
            throw new IllegalStateException(
                    "LOAD-007 user permissions do not match the baseline role");
        }
        warehouse.assignUserToWarehouse(readWarehouseId, actor.userId.value());
        warehouse.assignUserToWarehouse(writeWarehouseId, actor.userId.value());
    }

    private static void assignReadOnlyActor(
            ConfigurableApplicationContext context,
            Actor actor,
            WarehouseApi warehouse,
            UUID readWarehouseId) {
        RoleAdministrationService roles = context.getBean(RoleAdministrationService.class);
        String roleName = "L7-READ-SCALE-" + actor.actor;
        RoleSummary role = roles.listRoles().stream()
                .filter(candidate -> roleName.equals(candidate.name()))
                .findFirst()
                .orElseGet(() -> roles.createRole(roleName, "LOAD-008 read " + actor.actor));
        RoleId roleId = roles.setRolePermissions(role.id(), readOnlyPermissions()).id();
        if (!roles.listRolesForUser(actor.userId).contains(roleId)) {
            roles.assignRole(actor.userId, roleId);
        }
        Set<PermissionId> effective = roles.listEffectivePermissionsForUser(actor.userId);
        if (!effective.equals(readOnlyPermissions())) {
            throw new IllegalStateException(
                    "LOAD-008 read user permissions do not match the read role");
        }
        warehouse.assignUserToWarehouse(readWarehouseId, actor.userId.value());
    }

    private static Set<PermissionId> readOnlyPermissions() {
        return Set.of(
                OrderManagementPermissions.ORDER_VIEW,
                OrderManagementPermissions.ITEM_VIEW,
                OrderManagementPermissions.SPECIFICATION_VIEW,
                WarehousePermissions.WAREHOUSE_VIEW,
                ProductionPermissions.PRODUCTION_VIEW);
    }

    private static Set<PermissionId> actorPermissions() {
        Set<PermissionId> permissions = new LinkedHashSet<>();
        permissions.add(OrderManagementPermissions.ORDER_VIEW);
        permissions.add(OrderManagementPermissions.ITEM_VIEW);
        permissions.add(OrderManagementPermissions.SPECIFICATION_VIEW);
        permissions.add(OrderManagementPermissions.ORDER_CREATE);
        permissions.add(OrderManagementPermissions.ITEM_CREATE);
        permissions.add(OrderManagementPermissions.REVISION_EDIT);
        permissions.add(OrderManagementPermissions.ITEM_APPROVE);
        permissions.add(OrderManagementPermissions.ORDER_APPROVE);
        permissions.add(WarehousePermissions.WAREHOUSE_VIEW);
        permissions.add(WarehousePermissions.WAREHOUSE_RECEIPT);
        permissions.add(ProductionPermissions.PRODUCTION_VIEW);
        return Set.copyOf(permissions);
    }

    private static void grantAdminAccess(ConfigurableApplicationContext context) {
        SystemRolePermissionEnsureService permissions =
                context.getBean(SystemRolePermissionEnsureService.class);
        permissions.ensurePermissions(
                SECURITY_ADMINISTRATOR,
                Set.of(
                        SecurityPermissions.USERS_VIEW,
                        SecurityPermissions.USERS_CREATE,
                        SecurityPermissions.USERS_RESET_PASSWORD,
                        SecurityPermissions.ROLES_VIEW,
                        SecurityPermissions.ROLES_CREATE,
                        SecurityPermissions.ROLES_ASSIGN,
                        SecurityPermissions.PERMISSIONS_ASSIGN));
        permissions.ensurePermissions(SECURITY_ADMINISTRATOR, WarehousePermissions.asSet());
        permissions.ensurePermissions(SECURITY_ADMINISTRATOR, ProductionPermissions.asSet());
        permissions.ensurePermissions(
                SECURITY_ADMINISTRATOR, Set.copyOf(OrderManagementPermissions.all()));
    }

    private static void loginAdmin(
            AuthenticationService authentication, LoadCredentials credentials) {
        authentication.logout();
        char[] password = credentials.adminPassword().toCharArray();
        try {
            authentication.login(Login.of(credentials.adminLogin()), password);
        } finally {
            Arrays.fill(password, '\0');
        }
        if (!authentication.isAuthenticated()) {
            throw new IllegalStateException("Load administrator login did not open a session");
        }
    }

    private static void writePlan(Actor actor, Path catalog, UUID warehouseId, UUID cellId) {
        writePlan(actor, catalog, warehouseId, cellId, "LOAD-007", BaselineCatalog.secretRoot());
    }

    private static void writePlan(
            Actor actor,
            Path catalog,
            UUID warehouseId,
            UUID cellId,
            String writeTrack,
            Path secretDir) {
        String secret = new String(actor.password);
        if (secret.isBlank()) {
            throw new IllegalStateException(
                    "Actor password was cleared before the plan was stored");
        }
        String body = "actor=" + actor.actor + "\n"
                + "login=" + actor.login + "\n"
                + "password=" + secret + "\n"
                + "userId=" + actor.userId.value() + "\n"
                + "catalog=" + catalog.toAbsolutePath() + "\n"
                + "writeWarehouseId=" + warehouseId + "\n"
                + "writeCellId=" + cellId + "\n"
                + "writeTrack=" + writeTrack + "\n";
        Path file = secretDir.resolve(planName(actor.actor));
        try {
            Files.createDirectories(BaselineCatalog.requireParent(file));
            Files.writeString(file, body, StandardCharsets.UTF_8);
        } catch (java.io.IOException ex) {
            throw new IllegalStateException("Could not write the LOAD-007 actor plan", ex);
        }
    }

    private static String planName(String actor) {
        return "actor-" + actor.toLowerCase(Locale.ROOT) + ".plan";
    }

    private static char[] randomPassword() {
        byte[] bytes = new byte[16];
        RANDOM.nextBytes(bytes);
        return HexFormat.of().formatHex(bytes).toCharArray();
    }

    private static void wipe(Actor actor) {
        if (actor != null && actor.password != null) {
            Arrays.fill(actor.password, '\0');
        }
    }

    private static final class Actor {
        private final String actor;
        private final UserId userId;
        private final String login;
        private final char[] password;

        private Actor(String actor, UserId userId, String login, char[] password) {
            this.actor = actor;
            this.userId = userId;
            this.login = login;
            this.password = password;
        }
    }
}
