package com.tmp.loadrunner;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import com.tmp.order.api.OrderId;
import com.tmp.order.api.OrderQueryService;
import com.tmp.order.api.PageRequest;
import com.tmp.order.api.imports.OrderImportBatch;
import com.tmp.order.api.imports.OrderImportPosition;
import com.tmp.order.api.imports.OrderImportPreview;
import com.tmp.order.api.imports.OrderImportService;
import com.tmp.order.api.imports.OrderImportSpecificationLine;
import com.tmp.order.capability.OrderManagementPermissions;
import com.tmp.production.api.ProductionApplicationApi;
import com.tmp.production.api.ProductionApplicationApi.ItemReleaseView;
import com.tmp.production.api.ProductionApplicationApi.MaterialRequirementProductSelectionView;
import com.tmp.production.api.ProductionApplicationApi.MaterialRequirementStatusView;
import com.tmp.production.api.ProductionApplicationApi.MaterialRequirementView;
import com.tmp.production.api.ProductionApplicationApi.ReleasePreviewView;
import com.tmp.production.api.ProductionQueryApi;
import com.tmp.production.security.ProductionPermissions;
import com.tmp.security.api.AuthenticationService;
import com.tmp.security.api.DisplayName;
import com.tmp.security.api.Login;
import com.tmp.security.api.PermissionId;
import com.tmp.security.api.RoleAdministrationService;
import com.tmp.security.api.RoleId;
import com.tmp.security.api.RoleSummary;
import com.tmp.security.api.SecurityPermissions;
import com.tmp.security.api.SystemRolePermissionEnsureService;
import com.tmp.security.api.UserAdministrationService;
import com.tmp.security.api.UserCreationResult;
import com.tmp.security.api.UserId;
import com.tmp.warehouse.api.WarehouseApi;
import com.tmp.warehouse.api.WarehouseApi.CreateStorageCellCommand;
import com.tmp.warehouse.api.WarehouseApi.CreateWarehouseCommand;
import com.tmp.warehouse.api.WarehouseApi.ReceiptCommand;
import com.tmp.warehouse.api.WarehouseApi.StorageCellView;
import com.tmp.warehouse.api.WarehouseApi.WarehouseView;
import com.tmp.warehouse.api.WarehouseReferenceQueryApi;
import com.tmp.warehouse.security.WarehousePermissions;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Builds one minimal Production fixture for a single LOAD-006 attempt through application services.
 */
final class ProductionScenarioPreparer {

    private static final String SECURITY_ADMINISTRATOR = "Security Administrator";
    private static final String UNIT = "шт.";
    private static final String COLOR = "L6";
    private static final long ORDERED_QUANTITY = 2L;
    private static final SecureRandom RANDOM = new SecureRandom();

    private ProductionScenarioPreparer() {
    }

    static void prepare(LoadCredentials credentials, String scenario, String runId)
            throws SQLException {
        String normalized = requireScenario(scenario);
        String id = requireRunId(runId);
        LoadSpringSession.assertMigrationsPresent(credentials);
        ConfigurableApplicationContext context = null;
        Actor first = null;
        Actor second = null;
        try {
            context = LoadSpringSession.start(credentials);
            JdbcTemplate jdbc = context.getBean(JdbcTemplate.class);
            AuthenticationService authentication = context.getBean(AuthenticationService.class);
            grantAdminAccess(context);
            loginAdmin(authentication, credentials);
            first = createActor(context, normalized, id, "A");
            second = createActor(context, normalized, id, "B");
            activate(authentication, first);
            activate(authentication, second);
            loginAdmin(authentication, credentials);
            assignRoles(context, normalized, id, first, second);
            Fixture fixture = createFixture(context, jdbc, authentication, normalized, id, first, second);
            try {
                writeOutputs(normalized, id, first, second, fixture);
            } catch (IOException ex) {
                throw new IllegalStateException("Could not write LOAD-006 plans", ex);
            }
            System.out.println("PREPARE_OK scenario=" + normalized + " runId=" + id);
            System.out.println("USER_REF_A=" + first.userRef);
            System.out.println("USER_REF_B=" + second.userRef);
            System.out.println("ORDER=" + fixture.orderId);
            System.out.println("ITEM=" + fixture.itemId);
            System.out.println("PERMISSION_A=" + fixture.permissionA);
            System.out.println("PERMISSION_B=" + fixture.permissionB);
            System.out.println("AVAILABLE_BEFORE=" + fixture.availableBefore.toPlainString());
        } finally {
            wipe(first);
            wipe(second);
            if (context != null) {
                context.close();
            }
        }
    }

    private static void grantAdminAccess(ConfigurableApplicationContext context) {
        SystemRolePermissionEnsureService permissions =
                context.getBean(SystemRolePermissionEnsureService.class);
        permissions.ensurePermissions(
                SECURITY_ADMINISTRATOR,
                Set.of(
                        SecurityPermissions.USERS_VIEW,
                        SecurityPermissions.USERS_CREATE,
                        SecurityPermissions.ROLES_VIEW,
                        SecurityPermissions.ROLES_CREATE,
                        SecurityPermissions.ROLES_ASSIGN,
                        SecurityPermissions.PERMISSIONS_ASSIGN));
        permissions.ensurePermissions(SECURITY_ADMINISTRATOR, WarehousePermissions.asSet());
        permissions.ensurePermissions(SECURITY_ADMINISTRATOR, ProductionPermissions.asSet());
        permissions.ensurePermissions(
                SECURITY_ADMINISTRATOR, Set.copyOf(OrderManagementPermissions.all()));
    }

    private static void loginAdmin(AuthenticationService authentication, LoadCredentials credentials) {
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

    private static void assignRoles(
            ConfigurableApplicationContext context, String scenario, String runId, Actor first, Actor second) {
        RoleAdministrationService roles = context.getBean(RoleAdministrationService.class);
        if ("C".equals(scenario)) {
            RoleId releaseRole = createRole(
                    context,
                    "L6C" + runId + "R",
                    "LOAD-006 release " + runId,
                    releasePermissions());
            RoleId cancelRole = createRole(
                    context,
                    "L6C" + runId + "C",
                    "LOAD-006 cancel " + runId,
                    Set.of(ProductionPermissions.PRODUCTION_CANCEL));
            roles.assignRole(first.userId, releaseRole);
            roles.assignRole(second.userId, cancelRole);
            assertExact(roles, first.userId, releasePermissions());
            assertExact(roles, second.userId, Set.of(ProductionPermissions.PRODUCTION_CANCEL));
            return;
        }
        Set<PermissionId> permissions = "A".equals(scenario)
                ? Set.of(ProductionPermissions.PRODUCTION_CREATE_TRANSFER)
                : releasePermissions();
        RoleId role = createRole(
                context,
                "L6" + scenario + runId,
                "LOAD-006 " + scenario + " " + runId,
                permissions);
        roles.assignRole(first.userId, role);
        roles.assignRole(second.userId, role);
        assertExact(roles, first.userId, permissions);
        assertExact(roles, second.userId, permissions);
    }

    private static RoleId createRole(
            ConfigurableApplicationContext context,
            String name,
            String description,
            Set<PermissionId> permissions) {
        RoleAdministrationService roles = context.getBean(RoleAdministrationService.class);
        RoleSummary created = roles.createRole(name, description);
        RoleSummary granted = created;
        for (PermissionId permission : permissions) {
            granted = roles.grantPermissionToRole(granted.id(), permission);
        }
        if (!granted.permissionIds().equals(permissions)) {
            throw new IllegalStateException("Role permissions do not match the requested set");
        }
        return granted.id();
    }

    private static Set<PermissionId> releasePermissions() {
        return Set.of(
                ProductionPermissions.PRODUCTION_RELEASE,
                WarehousePermissions.WAREHOUSE_CONSUMPTION,
                WarehousePermissions.WAREHOUSE_VIEW,
                OrderManagementPermissions.ORDER_VIEW,
                OrderManagementPermissions.ITEM_VIEW,
                OrderManagementPermissions.SPECIFICATION_VIEW);
    }

    private static void assertExact(
            RoleAdministrationService roles, UserId userId, Set<PermissionId> expected) {
        Set<PermissionId> effective = roles.listEffectivePermissionsForUser(userId);
        if (!effective.equals(expected)) {
            throw new IllegalStateException(
                    "Effective permissions do not match the role: count=" + effective.size());
        }
    }

    private static Actor createActor(
            ConfigurableApplicationContext context, String scenario, String runId, String actor) {
        UserAdministrationService users = context.getBean(UserAdministrationService.class);
        String login = "l6" + scenario.toLowerCase(Locale.ROOT) + runId + actor.toLowerCase(Locale.ROOT);
        UserCreationResult created = users.createUser(
                Login.of(login), DisplayName.of("LOAD-006 " + scenario + " " + actor));
        String userRef = created.user().id().value().toString().replace("-", "").substring(0, 8);
        return new Actor(actor, created.user().id(), login, created.activationCode(), randomPassword(), userRef);
    }

    private static void activate(AuthenticationService authentication, Actor actor) {
        char[] current = actor.password.clone();
        char[] confirmation = actor.password.clone();
        try {
            authentication.completePasswordSetup(
                    Login.of(actor.login), actor.activationCode, current, confirmation);
        } finally {
            Arrays.fill(current, '\0');
            Arrays.fill(confirmation, '\0');
        }
        authentication.logout();
    }

    private static Fixture createFixture(
            ConfigurableApplicationContext context,
            JdbcTemplate jdbc,
            AuthenticationService authentication,
            String scenario,
            String runId,
            Actor first,
            Actor second) {
        WarehouseApi warehouse = context.getBean(WarehouseApi.class);
        UUID adminId = authentication.currentSession().orElseThrow().userId().value();
        UUID productionWarehouseId = ensureProductionWarehouse(context, warehouse);
        warehouse.assignUserToWarehouse(productionWarehouseId, adminId);
        UUID orderId = importOrder(context, scenario, runId);
        UUID itemId = singleItem(context, orderId);
        accept(context, orderId, adminId);
        String article = "L6" + scenario + runId;
        if ("A".equals(scenario)) {
            return prepareSubmit(
                    context, jdbc, warehouse, scenario, runId, article, productionWarehouseId,
                    orderId, itemId, adminId);
        }
        return prepareRelease(
                context, jdbc, warehouse, scenario, productionWarehouseId, orderId, itemId,
                article, runId, first, second);
    }

    private static Fixture prepareSubmit(
            ConfigurableApplicationContext context,
            JdbcTemplate jdbc,
            WarehouseApi warehouse,
            String scenario,
            String runId,
            String article,
            UUID productionWarehouseId,
            UUID orderId,
            UUID itemId,
            UUID adminId) {
        WarehouseView source = warehouse.createWarehouse(new CreateWarehouseCommand(
                "L6" + scenario + runId + "S", "LOAD-006 source " + runId, true));
        warehouse.assignUserToWarehouse(source.warehouseId(), adminId);
        StorageCellView cell = warehouse.createStorageCell(
                new CreateStorageCellCommand(source.warehouseId(), "SRC", true));
        BigDecimal quantity = new BigDecimal("2");
        UUID materialId = warehouse.receive(new ReceiptCommand(
                article,
                "LOAD-006 " + scenario + " " + runId,
                COLOR,
                "",
                UNIT,
                quantity,
                source.warehouseId(),
                cell.storageCellId())).materialReferenceId();
        MaterialRequirementView requirement = context.getBean(ProductionApplicationApi.class)
                .prepareMaterialRequirement(List.of(new MaterialRequirementProductSelectionView(
                        orderId, itemId, Optional.empty())));
        if (requirement.lines().isEmpty()
                || requirement.status() != MaterialRequirementStatusView.DRAFT) {
            throw new IllegalStateException("Material requirement was not prepared as a DRAFT");
        }
        assertNoResponsibility(jdbc, productionWarehouseId, context);
        return new Fixture(
                orderId,
                itemId,
                requirement.requirementId(),
                requirement.version(),
                materialId,
                productionWarehouseId,
                source.warehouseId(),
                quantity,
                BigDecimal.ZERO,
                ORDERED_QUANTITY,
                "SUBMIT",
                "SUBMIT",
                "production.transfer.create",
                "production.transfer.create");
    }

    private static Fixture prepareRelease(
            ConfigurableApplicationContext context,
            JdbcTemplate jdbc,
            WarehouseApi warehouse,
            String scenario,
            UUID productionWarehouseId,
            UUID orderId,
            UUID itemId,
            String article,
            String runId,
            Actor first,
            Actor second) {
        StorageCellView cell = warehouse.createStorageCell(
                new CreateStorageCellCommand(productionWarehouseId, "L6" + runId, true));
        BigDecimal stocked = BigDecimal.valueOf(ORDERED_QUANTITY);
        UUID receivedMaterial = warehouse.receive(new ReceiptCommand(
                article,
                "LOAD-006 " + scenario + " " + runId,
                COLOR,
                "",
                UNIT,
                stocked,
                productionWarehouseId,
                cell.storageCellId())).materialReferenceId();
        ReleasePreviewView preview = context.getBean(ProductionApplicationApi.class).prepareRelease(
                orderId, List.of(new ItemReleaseView(itemId, ORDERED_QUANTITY)));
        if (preview.defaultActuals().size() != 1) {
            throw new IllegalStateException(
                    "Release preview did not return one material actual: " + preview.defaultActuals().size());
        }
        BigDecimal actual = preview.defaultActuals().get(0).actualQuantity();
        UUID materialId = preview.defaultActuals().get(0).materialReferenceId();
        if (actual.compareTo(stocked) != 0 || !receivedMaterial.equals(materialId)) {
            throw new IllegalStateException("Release plan does not match the stocked material quantity");
        }
        if ("B".equals(scenario)) {
            assignChecked(warehouse, jdbc, productionWarehouseId, first.userId.value());
            assignChecked(warehouse, jdbc, productionWarehouseId, second.userId.value());
        } else {
            assignChecked(warehouse, jdbc, productionWarehouseId, first.userId.value());
            if (responsibilityCount(jdbc, productionWarehouseId, second.userId.value()) != 0) {
                throw new IllegalStateException("Cancel user must not have warehouse responsibility");
            }
        }
        String releasePermissions =
                "production.release.create,warehouse.consumption.create,warehouse.stock.view,"
                        + "order.order.view,order.item.view,order.specification.view";
        String secondAction = "B".equals(scenario) ? "RELEASE" : "CANCEL";
        String secondPermissions = "B".equals(scenario)
                ? releasePermissions
                : "production.cancellation.create";
        return new Fixture(
                orderId,
                itemId,
                null,
                0L,
                materialId,
                productionWarehouseId,
                null,
                actual,
                actual,
                ORDERED_QUANTITY,
                "RELEASE",
                secondAction,
                releasePermissions,
                secondPermissions);
    }

    private static void assertNoResponsibility(
            JdbcTemplate jdbc, UUID productionWarehouseId, ConfigurableApplicationContext context) {
        AuthenticationService authentication = context.getBean(AuthenticationService.class);
        UUID adminId = authentication.currentSession().orElseThrow().userId().value();
        if (responsibilityCount(jdbc, productionWarehouseId, adminId) != 1) {
            throw new IllegalStateException("Administrator responsibility was not stored");
        }
    }

    private static UUID importOrder(
            ConfigurableApplicationContext context, String scenario, String runId) {
        String orderNumber = "L6" + scenario + runId;
        OrderImportService imports = context.getBean(OrderImportService.class);
        OrderImportPreview preview = imports.preview(OrderImportBatch.of(
                "MANUAL",
                orderNumber + ".fixture",
                "checksum-" + orderNumber,
                orderNumber,
                LocalDate.of(2026, 12, 10),
                null,
                "LOAD-006",
                List.of(OrderImportPosition.of(
                        "1",
                        "L6-ITEM",
                        "LOAD-006 item",
                        (int) ORDERED_QUANTITY,
                        List.of(OrderImportSpecificationLine.of(
                                "L6" + scenario + runId,
                                "LOAD-006 " + scenario + " " + runId,
                                COLOR,
                                new BigDecimal("1000"),
                                UNIT,
                                BigDecimal.ONE))))));
        if (!preview.canConfirm()) {
            throw new IllegalStateException("Order import preview cannot be confirmed");
        }
        return imports.confirm(preview.preparedPlan().orElseThrow()).orderId().value();
    }

    private static UUID singleItem(ConfigurableApplicationContext context, UUID orderId) {
        List<com.tmp.order.api.OrderItemDto> items = context.getBean(OrderQueryService.class)
                .getOrderItems(OrderId.of(orderId), PageRequest.firstPage())
                .content();
        if (items.size() != 1) {
            throw new IllegalStateException("Expected one order item, found " + items.size());
        }
        return items.get(0).orderItemId().value();
    }

    private static void accept(ConfigurableApplicationContext context, UUID orderId, UUID adminId) {
        ProductionApplicationApi production = context.getBean(ProductionApplicationApi.class);
        production.acceptOrderIntoProduction(orderId, adminId.toString());
        ProductionQueryApi.OrderProductionViewStatus status = context.getBean(ProductionQueryApi.class)
                .getOrderProductionView(orderId)
                .status();
        if (status != ProductionQueryApi.OrderProductionViewStatus.IN_PRODUCTION) {
            throw new IllegalStateException("Accepted order is not IN_PRODUCTION: " + status);
        }
    }

    private static void assignChecked(
            WarehouseApi warehouse, JdbcTemplate jdbc, UUID warehouseId, UUID userId) {
        warehouse.assignUserToWarehouse(warehouseId, userId);
        if (responsibilityCount(jdbc, warehouseId, userId) != 1) {
            throw new IllegalStateException("Warehouse responsibility was not stored");
        }
    }

    private static int responsibilityCount(JdbcTemplate jdbc, UUID warehouseId, UUID userId) {
        Integer count = jdbc.queryForObject(
                "SELECT COUNT(*) FROM warehouse.warehouse_user_responsibility "
                        + "WHERE warehouse_id = ? AND user_id = ?",
                Integer.class,
                warehouseId,
                userId);
        return count == null ? 0 : count;
    }

    private static void writeOutputs(String scenario, String runId, Actor first, Actor second, Fixture fixture)
            throws IOException {
        Path reportDir = reportRoot().resolve(runId);
        Path syncDir = reportDir.resolve("sync");
        Path secretDir = secretRoot().resolve(runId);
        Files.createDirectories(syncDir);
        Files.createDirectories(secretDir);
        String manifest = "scenario=" + scenario + "\n"
                + "runId=" + runId + "\n"
                + "userRefA=" + first.userRef + "\n"
                + "userRefB=" + second.userRef + "\n"
                + "orderId=" + fixture.orderId + "\n"
                + "itemId=" + fixture.itemId + "\n"
                + "orderedQuantity=" + fixture.orderedQuantity + "\n"
                + "requirementId=" + (fixture.requirementId == null ? "" : fixture.requirementId) + "\n"
                + "expectedVersion=" + fixture.expectedVersion + "\n"
                + "materialId=" + fixture.materialId + "\n"
                + "productionWarehouseId=" + fixture.productionWarehouseId + "\n"
                + "sourceWarehouseId=" + (fixture.sourceWarehouseId == null ? "" : fixture.sourceWarehouseId) + "\n"
                + "availableBefore=" + fixture.availableBefore.toPlainString() + "\n"
                + "actualQuantity=" + fixture.actualQuantity.toPlainString() + "\n"
                + "actionA=" + fixture.actionA + "\n"
                + "actionB=" + fixture.actionB + "\n"
                + "permissionA=" + fixture.permissionA + "\n"
                + "permissionB=" + fixture.permissionB + "\n";
        Files.writeString(reportDir.resolve("manifest.txt"), manifest, StandardCharsets.UTF_8);
        writePlan(secretDir.resolve("actor-a.plan"), scenario, runId, first, fixture, fixture.actionA, syncDir);
        writePlan(secretDir.resolve("actor-b.plan"), scenario, runId, second, fixture, fixture.actionB, syncDir);
    }

    private static void writePlan(
            Path file, String scenario, String runId, Actor actor, Fixture fixture, String action, Path syncDir)
            throws IOException {
        String secret = new String(actor.password);
        if (secret.trim().isEmpty()) {
            throw new IllegalStateException("Actor password was cleared before the plan was stored");
        }
        String body = "scenario=" + scenario + "\n"
                + "runId=" + runId + "\n"
                + "actor=" + actor.actor + "\n"
                + "login=" + actor.login + "\n"
                + "password=" + secret + "\n"
                + "userId=" + actor.userId.value() + "\n"
                + "action=" + action + "\n"
                + "orderId=" + fixture.orderId + "\n"
                + "itemId=" + fixture.itemId + "\n"
                + "releaseQuantity=" + fixture.orderedQuantity + "\n"
                + "requirementId=" + (fixture.requirementId == null ? "" : fixture.requirementId) + "\n"
                + "expectedVersion=" + fixture.expectedVersion + "\n"
                + "materialId=" + fixture.materialId + "\n"
                + "actualQuantity=" + fixture.actualQuantity.toPlainString() + "\n"
                + "syncDir=" + syncDir.toAbsolutePath() + "\n";
        Files.writeString(file, body, StandardCharsets.UTF_8);
    }

    private static UUID ensureProductionWarehouse(
            ConfigurableApplicationContext context, WarehouseApi warehouse) {
        Optional<WarehouseReferenceQueryApi.WarehouseReferenceView> existing =
                context.getBean(WarehouseReferenceQueryApi.class).findProductionWarehouse();
        if (existing.isPresent()) {
            System.out.println("PRODUCTION_WAREHOUSE=REUSED");
            return existing.get().warehouseId();
        }
        WarehouseView named = warehouse.listWarehouses().stream()
                .filter(view -> "L6-PROD".equals(view.code()))
                .findFirst()
                .orElseGet(() -> warehouse.createWarehouse(
                        new CreateWarehouseCommand("L6-PROD", "LOAD-006 production", true)));
        WarehouseView assigned = warehouse.setProductionWarehouse(named.warehouseId());
        System.out.println("PRODUCTION_WAREHOUSE=ASSIGNED");
        return assigned.warehouseId();
    }

    private static Path reportRoot() {
        return loadRoot().resolve("reports").resolve("LOAD-006");
    }

    private static Path secretRoot() {
        return loadRoot().resolve("secrets").resolve("LOAD-006");
    }

    private static Path loadRoot() {
        String local = System.getenv("LOCALAPPDATA");
        if (local == null || local.isBlank()) {
            throw new IllegalStateException("LOCALAPPDATA is not set");
        }
        return Path.of(local, "TMP-LoadTest").toAbsolutePath().normalize();
    }

    private static String requireScenario(String scenario) {
        if (!"A".equals(scenario) && !"B".equals(scenario) && !"C".equals(scenario)) {
            throw new IllegalStateException("Scenario must be A, B, or C");
        }
        return scenario;
    }

    private static String requireRunId(String runId) {
        if (runId == null || !runId.matches("[A-Za-z0-9]{8,32}")) {
            throw new IllegalStateException("Run id must be 8-32 letters or digits");
        }
        return runId;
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

    private record Actor(
            String actor,
            UserId userId,
            String login,
            String activationCode,
            char[] password,
            String userRef) {
    }

    private record Fixture(
            UUID orderId,
            UUID itemId,
            UUID requirementId,
            long expectedVersion,
            UUID materialId,
            UUID productionWarehouseId,
            UUID sourceWarehouseId,
            BigDecimal availableBefore,
            BigDecimal actualQuantity,
            long orderedQuantity,
            String actionA,
            String actionB,
            String permissionA,
            String permissionB) {
    }
}
