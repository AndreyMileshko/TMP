package com.tmp.loadrunner;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import com.tmp.production.api.ProductionApplicationApi;
import com.tmp.production.api.ProductionApplicationApi.ItemReleaseView;
import com.tmp.production.api.ProductionApplicationApi.MaterialActualUsageView;
import com.tmp.production.api.ProductionApplicationApi.SubmitMaterialRequirementResultView;
import com.tmp.security.api.AuthenticationService;
import com.tmp.security.api.Login;
import com.tmp.security.api.SessionSummary;
import org.springframework.context.ConfigurableApplicationContext;

/**
 * One JVM, one TMP session, one Production call, synchronized by files outside product code.
 */
final class ConcurrentProductionSession {

    private static final long START_TIMEOUT_MS = 180_000L;
    private static final long LATE_START_MS = 5_000L;

    private ConcurrentProductionSession() {
    }

    static int run(LoadCredentials credentials, Path planPath) throws SQLException {
        Plan plan = Plan.read(planPath);
        LoadSpringSession.assertMigrationsPresent(credentials);
        ConfigurableApplicationContext context = null;
        try {
            context = LoadSpringSession.start(credentials);
            SessionSummary session = login(context, plan);
            ResourceProbe.print("after_auth", context);
            String userRef = session.userId().value().toString().replace("-", "").substring(0, 8);
            long readyAt = System.currentTimeMillis();
            writeReady(plan.syncDir, plan.actor, readyAt);
            System.out.println(
                    "READY actor=" + plan.actor
                            + " epochMillis=" + readyAt
                            + " pid=" + ProcessHandle.current().pid()
                            + " userRef=" + userRef);
            System.out.flush();
            long target = waitForStart(plan.syncDir);
            waitUntil(plan.syncDir, target);
            return invokeOnce(context, plan);
        } catch (SyncAbortException ex) {
            writeResult(plan, ProductionVerdict.TECHNICAL, "SYNC_TIMEOUT", ex.getClass().getSimpleName(),
                    0L, 0L);
            System.out.println(
                    "RESULT actor=" + plan.actor + " outcome=" + ProductionVerdict.TECHNICAL
                            + " code=SYNC_TIMEOUT className=SyncAbort");
            return 3;
        } finally {
            Arrays.fill(plan.password, '\0');
            if (context != null) {
                context.close();
            }
        }
    }

    private static SessionSummary login(ConfigurableApplicationContext context, Plan plan) {
        AuthenticationService authentication = context.getBean(AuthenticationService.class);
        SessionSummary session = authentication.login(Login.of(plan.login), plan.password);
        if (!authentication.isAuthenticated() || !plan.userId.equals(session.userId().value())) {
            throw new IllegalStateException("Authenticated user does not match the actor plan");
        }
        return session;
    }

    private static int invokeOnce(ConfigurableApplicationContext context, Plan plan) {
        ProductionApplicationApi production = context.getBean(ProductionApplicationApi.class);
        long started = System.currentTimeMillis();
        try {
            Outcome outcome = call(production, plan);
            long ended = System.currentTimeMillis();
            writeResult(plan, outcome.outcome, outcome.code, "none", started, ended);
            System.out.println(resultLine(plan.actor, outcome.outcome, outcome.code, "none", started, ended));
            return 0;
        } catch (RuntimeException ex) {
            long ended = System.currentTimeMillis();
            String outcome = ProductionVerdict.classify(ex);
            String code = ProductionVerdict.conflictCode(ex);
            writeResult(plan, outcome, code, ex.getClass().getSimpleName(), started, ended);
            System.out.println(resultLine(
                    plan.actor, outcome, code, ex.getClass().getSimpleName(), started, ended));
            System.err.println("CALL_MESSAGE " + oneLine(ex.getMessage()));
            return ProductionVerdict.TECHNICAL.equals(outcome) ? 1 : 0;
        }
    }

    private static Outcome call(ProductionApplicationApi production, Plan plan) {
        return switch (plan.action) {
            case "SUBMIT" -> submit(production, plan);
            case "RELEASE" -> release(production, plan);
            case "CANCEL" -> cancel(production, plan);
            default -> throw new IllegalStateException("Unsupported action " + plan.action);
        };
    }

    private static Outcome submit(ProductionApplicationApi production, Plan plan) {
        SubmitMaterialRequirementResultView result = production.submitMaterialRequirement(
                plan.requirementId, plan.expectedVersion);
        if (result.created()) {
            return new Outcome(ProductionVerdict.SUCCESS, ProductionVerdict.SUCCESS);
        }
        return new Outcome(ProductionVerdict.IDEMPOTENT_SUCCESS, "IDEMPOTENT");
    }

    private static Outcome release(ProductionApplicationApi production, Plan plan) {
        production.releaseProducts(
                plan.orderId,
                List.of(new ItemReleaseView(plan.itemId, plan.releaseQuantity)),
                List.of(new MaterialActualUsageView(
                        plan.itemId, plan.materialId, plan.actualQuantity, List.of())));
        return new Outcome(ProductionVerdict.SUCCESS, ProductionVerdict.SUCCESS);
    }

    private static Outcome cancel(ProductionApplicationApi production, Plan plan) {
        production.cancelOrderProduction(plan.orderId, Optional.of("LOAD-006"));
        return new Outcome(ProductionVerdict.SUCCESS, ProductionVerdict.SUCCESS);
    }

    private static String resultLine(
            String actor, String outcome, String code, String className, long started, long ended) {
        return "RESULT actor=" + actor
                + " outcome=" + outcome
                + " code=" + code
                + " className=" + className
                + " startMillis=" + started
                + " endMillis=" + ended
                + " durationMs=" + (ended - started);
    }

    private static void writeReady(Path syncDir, String actor, long readyAt) {
        try {
            Files.writeString(syncDir.resolve("ready-" + actor), Long.toString(readyAt), StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new IllegalStateException("Could not publish the ready signal", ex);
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

    private static void writeResult(
            Plan plan, String outcome, String code, String className, long started, long ended) {
        String body = "outcome=" + outcome + "\n"
                + "code=" + code + "\n"
                + "className=" + className + "\n"
                + "startMillis=" + started + "\n"
                + "endMillis=" + ended + "\n"
                + "durationMs=" + (ended - started) + "\n";
        Path target = plan.syncDir.resolve("result-" + plan.actor);
        Path temp = plan.syncDir.resolve("result-" + plan.actor + ".tmp");
        try {
            Files.writeString(temp, body, StandardCharsets.UTF_8);
            try {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Could not write the production result", ex);
        }
    }

    private static String oneLine(String value) {
        if (value == null) {
            return "";
        }
        String single = value.replace('\r', ' ').replace('\n', ' ');
        return single.length() <= 180 ? single : single.substring(0, 180);
    }

    private static final class SyncAbortException extends RuntimeException {
        private static final long serialVersionUID = 1L;
    }

    private record Outcome(String outcome, String code) {
    }

    private static final class Plan {
        private final String actor;
        private final String login;
        private final char[] password;
        private final UUID userId;
        private final String action;
        private final UUID orderId;
        private final UUID itemId;
        private final long releaseQuantity;
        private final UUID requirementId;
        private final long expectedVersion;
        private final UUID materialId;
        private final BigDecimal actualQuantity;
        private final Path syncDir;

        private Plan(
                String actor,
                String login,
                char[] password,
                UUID userId,
                String action,
                UUID orderId,
                UUID itemId,
                long releaseQuantity,
                UUID requirementId,
                long expectedVersion,
                UUID materialId,
                BigDecimal actualQuantity,
                Path syncDir) {
            this.actor = actor;
            this.login = login;
            this.password = password;
            this.userId = userId;
            this.action = action;
            this.orderId = orderId;
            this.itemId = itemId;
            this.releaseQuantity = releaseQuantity;
            this.requirementId = requirementId;
            this.expectedVersion = expectedVersion;
            this.materialId = materialId;
            this.actualQuantity = actualQuantity;
            this.syncDir = syncDir;
        }

        private static Plan read(Path planPath) {
            Path file = planPath.toAbsolutePath().normalize();
            Path secrets = secretRoot();
            if (!file.startsWith(secrets) || !Files.isRegularFile(file)) {
                throw new IllegalStateException("Actor plan is outside the load-test secret directory");
            }
            Map<String, String> values = ConcurrencyVerdict.readMap(file);
            String actor = required(values, "actor");
            if (!"A".equals(actor) && !"B".equals(actor)) {
                throw new IllegalStateException("Actor must be A or B");
            }
            Path syncDir = Path.of(required(values, "syncDir")).toAbsolutePath().normalize();
            if (!syncDir.startsWith(reportRoot())) {
                throw new IllegalStateException("Sync directory is outside LOAD-006 reports");
            }
            String action = required(values, "action");
            String requirement = values.get("requirementId");
            return new Plan(
                    actor,
                    required(values, "login"),
                    required(values, "password").toCharArray(),
                    UUID.fromString(required(values, "userId")),
                    action,
                    UUID.fromString(required(values, "orderId")),
                    UUID.fromString(required(values, "itemId")),
                    Long.parseLong(required(values, "releaseQuantity")),
                    requirement == null || requirement.isBlank() ? null : UUID.fromString(requirement),
                    Long.parseLong(required(values, "expectedVersion")),
                    UUID.fromString(required(values, "materialId")),
                    new BigDecimal(required(values, "actualQuantity")),
                    syncDir);
        }

        private static Path secretRoot() {
            return loadRoot().resolve("secrets").resolve("LOAD-006");
        }

        private static Path reportRoot() {
            return loadRoot().resolve("reports").resolve("LOAD-006");
        }

        private static Path loadRoot() {
            String local = System.getenv("LOCALAPPDATA");
            if (local == null || local.isBlank()) {
                throw new IllegalStateException("LOCALAPPDATA is not set");
            }
            return Path.of(local, "TMP-LoadTest").toAbsolutePath().normalize();
        }

        private static String required(Map<String, String> values, String key) {
            String value = values.get(key);
            if (value == null || value.trim().isEmpty()) {
                throw new IllegalStateException("Actor plan is missing " + key);
            }
            return value;
        }
    }
}
