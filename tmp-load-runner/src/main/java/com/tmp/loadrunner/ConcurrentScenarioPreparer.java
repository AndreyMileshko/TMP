package com.tmp.loadrunner;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import java.util.UUID;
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
import com.tmp.warehouse.api.WarehouseApi.CreateTransferDocumentCommand;
import com.tmp.warehouse.api.WarehouseApi.CreateWarehouseCommand;
import com.tmp.warehouse.api.WarehouseApi.ReceiptCommand;
import com.tmp.warehouse.api.WarehouseApi.StockStateView;
import com.tmp.warehouse.api.WarehouseApi.StockView;
import com.tmp.warehouse.api.WarehouseApi.StorageCellView;
import com.tmp.warehouse.api.WarehouseApi.TransferDocumentLineInput;
import com.tmp.warehouse.api.WarehouseApi.TransferDocumentView;
import com.tmp.warehouse.api.WarehouseApi.WarehouseView;
import com.tmp.warehouse.security.WarehousePermissions;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Builds one minimal Warehouse fixture for a single LOAD-005 attempt through application services.
 */
final class ConcurrentScenarioPreparer {

    private static final String SECURITY_ADMINISTRATOR = "Security Administrator";
    private static final String UNIT = "шт.";
    private static final SecureRandom RANDOM = new SecureRandom();

    private ConcurrentScenarioPreparer() {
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
            grantAdminWarehouseAccess(context);
            loginAdmin(authentication, credentials);
            RoleId senderRole = createSenderRole(context, normalized, id);
            first = createActor(context, normalized, id, "A");
            second = createActor(context, normalized, id, "B");
            activate(authentication, first);
            activate(authentication, second);
            loginAdmin(authentication, credentials);
            assignSenderRole(context, senderRole, first, second);
            Fixture fixture = createFixture(context, jdbc, authentication, normalized, id);
            assignActors(
                    context.getBean(WarehouseApi.class),
                    jdbc,
                    fixture.sourceWarehouseId,
                    first,
                    second);
            writeOutputs(normalized, id, first, second, fixture);
            System.out.println("PREPARE_OK scenario=" + normalized + " runId=" + id);
            System.out.println("USER_REF_A=" + first.userRef);
            System.out.println("USER_REF_B=" + second.userRef);
            System.out.println("RESPONSIBILITY_VERIFIED users=2");
            System.out.println("PERMISSION_VERIFIED exact=warehouse.transfer.create");
            System.out.println("AVAILABLE_BEFORE=" + fixture.availableBefore.toPlainString());
            System.out.println("DOCUMENT_A=" + fixture.documentA.documentId());
            System.out.println("DOCUMENT_B=" + documentIdOrNone(fixture.documentB));
        } finally {
            wipe(first);
            wipe(second);
            if (context != null) {
                context.close();
            }
        }
    }

    private static void grantAdminWarehouseAccess(ConfigurableApplicationContext context) {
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

    private static RoleId createSenderRole(
            ConfigurableApplicationContext context, String scenario, String runId) {
        RoleAdministrationService roles = context.getBean(RoleAdministrationService.class);
        RoleSummary created = roles.createRole(
                "L5" + scenario + runId,
                "LOAD-005 transfer sender " + scenario + " " + runId);
        RoleSummary granted = roles.grantPermissionToRole(
                created.id(), WarehousePermissions.WAREHOUSE_TRANSFER);
        if (!granted.permissionIds().contains(WarehousePermissions.WAREHOUSE_TRANSFER)) {
            throw new IllegalStateException("Sender role did not receive warehouse.transfer.create");
        }
        return granted.id();
    }

    private static Actor createActor(
            ConfigurableApplicationContext context, String scenario, String runId, String actor) {
        UserAdministrationService users = context.getBean(UserAdministrationService.class);
        String login = "l5" + scenario.toLowerCase(java.util.Locale.ROOT) + runId + actor.toLowerCase(
                java.util.Locale.ROOT);
        UserCreationResult created = users.createUser(
                Login.of(login),
                DisplayName.of("LOAD-005 " + scenario + " " + actor));
        String userRef = created.user().id().value().toString().replace("-", "").substring(0, 8);
        return new Actor(
                actor,
                created.user().id(),
                login,
                created.activationCode(),
                randomPassword(),
                userRef);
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

    private static void assignSenderRole(
            ConfigurableApplicationContext context, RoleId roleId, Actor first, Actor second) {
        RoleAdministrationService roles = context.getBean(RoleAdministrationService.class);
        roles.assignRole(first.userId, roleId);
        roles.assignRole(second.userId, roleId);
        assertExactTransferPermission(roles, first.userId);
        assertExactTransferPermission(roles, second.userId);
    }

    private static void assertExactTransferPermission(RoleAdministrationService roles, UserId userId) {
        Set<PermissionId> effective = roles.listEffectivePermissionsForUser(userId);
        if (!effective.equals(Set.of(WarehousePermissions.WAREHOUSE_TRANSFER))) {
            throw new IllegalStateException(
                    "Sender permissions are not exactly warehouse.transfer.create: count="
                            + effective.size());
        }
    }

    private static Fixture createFixture(
            ConfigurableApplicationContext context,
            JdbcTemplate jdbc,
            AuthenticationService authentication,
            String scenario,
            String runId) {
        WarehouseApi warehouse = context.getBean(WarehouseApi.class);
        boolean competing = "B".equals(scenario);
        BigDecimal availableBefore = competing ? new BigDecimal("10") : new BigDecimal("3");
        BigDecimal lineQuantity = competing ? new BigDecimal("6") : new BigDecimal("3");
        WarehouseView source = warehouse.createWarehouse(new CreateWarehouseCommand(
                "L5" + scenario + runId + "S",
                "LOAD-005 source " + runId,
                true));
        WarehouseView destination = warehouse.createWarehouse(
                new CreateWarehouseCommand(
                        "L5" + scenario + runId + "D", "LOAD-005 destination " + runId, true));
        StorageCellView cell = warehouse.createStorageCell(
                new CreateStorageCellCommand(source.warehouseId(), "SRC", true));
        UUID adminId = authentication.currentSession().orElseThrow().userId().value();
        warehouse.assignUserToWarehouse(source.warehouseId(), adminId);
        String article = "L5" + scenario + runId;
        warehouse.receive(new ReceiptCommand(
                article,
                "LOAD-005 " + scenario + " " + runId,
                "",
                "",
                UNIT,
                availableBefore,
                source.warehouseId(),
                cell.storageCellId()));
        BigDecimal stored = stockQuantity(
                jdbc, source.warehouseId(), cell.storageCellId(), article, "AVAILABLE");
        BigDecimal transit = stockQuantity(
                jdbc, source.warehouseId(), cell.storageCellId(), article, "IN_TRANSIT");
        if (stored.compareTo(availableBefore) != 0 || transit.signum() != 0) {
            throw new IllegalStateException("Opening stock does not match the receipt");
        }
        assertApiStock(
                warehouse, article, source.warehouseId(), cell.storageCellId(), availableBefore);
        UUID material = materialId(jdbc, article);
        TransferDocumentView firstDocument = createDraft(
                warehouse, source.warehouseId(), destination.warehouseId(), material, lineQuantity);
        TransferDocumentView secondDocument = null;
        if (competing) {
            secondDocument = createDraft(
                    warehouse,
                    source.warehouseId(),
                    destination.warehouseId(),
                    material,
                    lineQuantity);
        }
        return new Fixture(
                source.warehouseId(),
                destination.warehouseId(),
                cell.storageCellId(),
                material,
                availableBefore,
                lineQuantity,
                firstDocument,
                secondDocument);
    }

    private static void assignActors(
            WarehouseApi warehouse, JdbcTemplate jdbc, UUID sourceWarehouse, Actor first, Actor second) {
        warehouse.assignUserToWarehouse(sourceWarehouse, first.userId.value());
        warehouse.assignUserToWarehouse(sourceWarehouse, second.userId.value());
        if (responsibilityCount(jdbc, sourceWarehouse, first.userId.value()) != 1
                || responsibilityCount(jdbc, sourceWarehouse, second.userId.value()) != 1) {
            throw new IllegalStateException("Source warehouse responsibility was not stored");
        }
    }

    private static TransferDocumentView createDraft(
            WarehouseApi warehouse,
            UUID source,
            UUID destination,
            UUID materialId,
            BigDecimal quantity) {
        TransferDocumentView view = warehouse.createTransferDocument(
                new CreateTransferDocumentCommand(
                        source,
                        destination,
                        List.of(new TransferDocumentLineInput(null, materialId, quantity, 1))));
        if (!"DRAFT".equals(view.documentStatus()) || view.lines().size() != 1) {
            throw new IllegalStateException("Transfer draft was not created with one line");
        }
        return view;
    }

    private static void assertApiStock(
            WarehouseApi warehouse, String article, UUID warehouseId, UUID cellId, BigDecimal expected) {
        BigDecimal seen = BigDecimal.ZERO;
        for (StockView row : warehouse.getStock(article, warehouseId, cellId)) {
            if (row.stockState() == StockStateView.AVAILABLE) {
                seen = seen.add(row.quantity());
            }
        }
        if (seen.compareTo(expected) != 0) {
            throw new IllegalStateException("Warehouse stock API does not show the receipt quantity");
        }
    }

    private static BigDecimal stockQuantity(
            JdbcTemplate jdbc, UUID warehouseId, UUID cellId, String article, String state) {
        BigDecimal quantity = jdbc.queryForObject(
                "SELECT COALESCE(SUM(sp.quantity), 0) "
                        + "FROM warehouse.stock_positions sp "
                        + "JOIN warehouse.material_references mr ON mr.id = sp.material_reference_id "
                        + "WHERE sp.warehouse_id = ? AND sp.storage_cell_id = ? "
                        + "AND mr.article = ? AND sp.stock_state = ?",
                BigDecimal.class,
                warehouseId,
                cellId,
                article,
                state);
        return quantity == null ? BigDecimal.ZERO : quantity;
    }

    private static UUID materialId(JdbcTemplate jdbc, String article) {
        return jdbc.queryForObject(
                "SELECT id FROM warehouse.material_references WHERE article = ?",
                UUID.class,
                article);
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

    private static void writeOutputs(
            String scenario, String runId, Actor first, Actor second, Fixture fixture) {
        if (first == null || second == null) {
            throw new IllegalStateException("Actors were not created");
        }
        Path report = reportDir(runId);
        Path secret = secretDir(runId);
        try {
            Files.createDirectories(report.resolve("sync"));
            Files.createDirectories(secret);
            writeManifest(report.resolve("manifest.txt"), scenario, runId, first, second, fixture);
            writePlan(secret.resolve("actor-a.plan"), report.resolve("sync"), scenario, runId, first, fixture, true);
            writePlan(
                    secret.resolve("actor-b.plan"),
                    report.resolve("sync"),
                    scenario,
                    runId,
                    second,
                    fixture,
                    false);
        } catch (IOException ex) {
            throw new IllegalStateException("Could not write LOAD-005 plans", ex);
        }
    }

    private static void writeManifest(
            Path file, String scenario, String runId, Actor first, Actor second, Fixture fixture)
            throws IOException {
        StringBuilder body = new StringBuilder();
        body.append("scenario=").append(scenario).append('\n');
        body.append("runId=").append(runId).append('\n');
        body.append("userRefA=").append(first.userRef).append('\n');
        body.append("userRefB=").append(second.userRef).append('\n');
        body.append("sourceWarehouseId=").append(fixture.sourceWarehouseId).append('\n');
        body.append("destinationWarehouseId=").append(fixture.destinationWarehouseId).append('\n');
        body.append("sourceCellId=").append(fixture.sourceCellId).append('\n');
        body.append("materialId=").append(fixture.materialId).append('\n');
        body.append("availableBefore=").append(fixture.availableBefore.toPlainString()).append('\n');
        body.append("quantity=").append(fixture.lineQuantity.toPlainString()).append('\n');
        appendDocument(body, "A", fixture.documentA);
        if (fixture.documentB != null) {
            appendDocument(body, "B", fixture.documentB);
        }
        Files.writeString(file, body.toString(), StandardCharsets.UTF_8);
    }

    private static void appendDocument(StringBuilder body, String label, TransferDocumentView view) {
        body.append("documentId").append(label).append('=').append(view.documentId()).append('\n');
        body.append("lineId").append(label).append('=').append(view.lines().get(0).lineId()).append('\n');
        body.append("documentVersion").append(label).append('=').append(view.documentVersion()).append('\n');
        body.append("payloadRevision").append(label).append('=')
                .append(view.payloadRevision()).append('\n');
    }

    private static void writePlan(
            Path file,
            Path syncDir,
            String scenario,
            String runId,
            Actor actor,
            Fixture fixture,
            boolean firstDocument) throws IOException {
        TransferDocumentView document = firstDocument || fixture.documentB == null
                ? fixture.documentA
                : fixture.documentB;
        String secret = new String(actor.password);
        if (secret.trim().isEmpty()) {
            throw new IllegalStateException("Actor password was cleared before the plan was stored");
        }
        try {
            String body = "scenario=" + scenario + "\n"
                    + "runId=" + runId + "\n"
                    + "actor=" + actor.label + "\n"
                    + "login=" + actor.login + "\n"
                    + "password=" + secret + "\n"
                    + "userId=" + actor.userId.value() + "\n"
                    + "documentId=" + document.documentId() + "\n"
                    + "expectedDocumentVersion=" + document.documentVersion() + "\n"
                    + "expectedPayloadRevision=" + document.payloadRevision() + "\n"
                    + "lineId=" + document.lines().get(0).lineId() + "\n"
                    + "sourceCellId=" + fixture.sourceCellId + "\n"
                    + "quantity=" + fixture.lineQuantity.toPlainString() + "\n"
                    + "syncDir=" + syncDir.toAbsolutePath().normalize() + "\n";
            Files.writeString(file, body, StandardCharsets.UTF_8);
        } finally {
            secret = "";
        }
    }

    private static Path reportDir(String runId) {
        return loadRoot().resolve("reports").resolve("LOAD-005").resolve(runId);
    }

    private static Path secretDir(String runId) {
        return loadRoot().resolve("secrets").resolve("LOAD-005").resolve(runId);
    }

    private static Path loadRoot() {
        String local = System.getenv("LOCALAPPDATA");
        if (local == null || local.isBlank()) {
            throw new IllegalStateException("LOCALAPPDATA is not set");
        }
        return Path.of(local, "TMP-LoadTest").toAbsolutePath().normalize();
    }

    private static String requireScenario(String scenario) {
        if (!"A".equals(scenario) && !"B".equals(scenario)) {
            throw new IllegalStateException("Scenario must be A or B");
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
        char[] password = HexFormat.of().formatHex(bytes).toCharArray();
        Arrays.fill(bytes, (byte) 0);
        return password;
    }

    private static void wipe(Actor actor) {
        if (actor != null && actor.password != null) {
            Arrays.fill(actor.password, '\0');
        }
    }

    private static String documentIdOrNone(TransferDocumentView document) {
        return document == null ? "NONE" : document.documentId().toString();
    }

    private static final class Actor {
        private final String label;
        private final UserId userId;
        private final String login;
        private final String activationCode;
        private final char[] password;
        private final String userRef;

        private Actor(
                String label,
                UserId userId,
                String login,
                String activationCode,
                char[] password,
                String userRef) {
            this.label = label;
            this.userId = userId;
            this.login = login;
            this.activationCode = activationCode;
            this.password = password;
            this.userRef = userRef;
        }
    }

    private static final class Fixture {
        private final UUID sourceWarehouseId;
        private final UUID destinationWarehouseId;
        private final UUID sourceCellId;
        private final UUID materialId;
        private final BigDecimal availableBefore;
        private final BigDecimal lineQuantity;
        private final TransferDocumentView documentA;
        private final TransferDocumentView documentB;

        private Fixture(
                UUID sourceWarehouseId,
                UUID destinationWarehouseId,
                UUID sourceCellId,
                UUID materialId,
                BigDecimal availableBefore,
                BigDecimal lineQuantity,
                TransferDocumentView documentA,
                TransferDocumentView documentB) {
            this.sourceWarehouseId = sourceWarehouseId;
            this.destinationWarehouseId = destinationWarehouseId;
            this.sourceCellId = sourceCellId;
            this.materialId = materialId;
            this.availableBefore = availableBefore;
            this.lineQuantity = lineQuantity;
            this.documentA = documentA;
            this.documentB = documentB;
        }
    }
}
