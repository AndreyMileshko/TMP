package com.tmp.loadrunner;

import java.lang.management.ManagementFactory;
import java.lang.management.MemoryPoolMXBean;
import java.lang.management.MemoryType;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.Arrays;
import com.tmp.order.api.OrderWorklistCriteria;
import com.tmp.order.api.OrderWorklistQuery;
import com.tmp.order.capability.OrderManagementPermissions;
import com.tmp.security.api.AuthenticationService;
import com.tmp.security.api.Login;
import com.tmp.security.api.SessionSummary;
import com.tmp.security.api.SystemRolePermissionEnsureService;
import org.springframework.context.ConfigurableApplicationContext;

/**
 * One Spring context, one TMP user, one order-worklist read. Flyway stays disabled.
 */
final class SmokeSession {

    private static final String SECURITY_ADMINISTRATOR = "Security Administrator";
    private static final long IDLE_BEFORE_EXIT_MS = 2_000L;

    private SmokeSession() {
    }

    static void run(LoadCredentials credentials) throws SQLException {
        long startedAt = System.nanoTime();
        LoadSpringSession.assertMigrationsPresent(credentials);
        long springNanos = 0L;
        long authNanos = 0L;
        long readNanos = 0L;
        int orderRows = -1;
        String sessionLogin = "";
        ConfigurableApplicationContext context = null;
        try {
            long springStart = System.nanoTime();
            context = LoadSpringSession.start(credentials);
            springNanos = System.nanoTime() - springStart;
            ResourceProbe.print("after_spring", context);

            SystemRolePermissionEnsureService permissions =
                    context.getBean(SystemRolePermissionEnsureService.class);
            permissions.ensurePermissions(
                    SECURITY_ADMINISTRATOR, OrderManagementPermissions.asSet());

            AuthenticationService authentication = context.getBean(AuthenticationService.class);
            char[] password = credentials.adminPassword().toCharArray();
            SessionSummary session;
            long authStart = System.nanoTime();
            try {
                session = authentication.login(Login.of(credentials.adminLogin()), password);
            } finally {
                Arrays.fill(password, '\0');
            }
            authNanos = System.nanoTime() - authStart;
            sessionLogin = session.login().value();
            if (!authentication.isAuthenticated() || authentication.currentSession().isEmpty()) {
                throw new IllegalStateException("Authentication did not open a session");
            }
            ResourceProbe.print("after_auth", context);

            OrderWorklistQuery worklist = context.getBean(OrderWorklistQuery.class);
            long readStart = System.nanoTime();
            orderRows = worklist.listWorklistRows(OrderWorklistCriteria.builder().build()).size();
            readNanos = System.nanoTime() - readStart;
            ResourceProbe.print("after_order_read", context);
            idleBeforeExit();
            ResourceProbe.print("after_idle", context);
        } finally {
            if (context != null) {
                context.close();
            }
        }
        long totalNanos = System.nanoTime() - startedAt;
        System.out.println("SESSION_LOGIN=" + sessionLogin);
        System.out.println("ORDER_ROWS=" + orderRows);
        System.out.println("SPRING_START_MS=" + millis(springNanos));
        System.out.println("AUTH_MS=" + millis(authNanos));
        System.out.println("ORDER_READ_MS=" + millis(readNanos));
        System.out.println("TOTAL_MS=" + millis(totalNanos));
        System.out.println("PEAK_HEAP_BYTES=" + peakHeapBytes());
    }

    private static long peakHeapBytes() {
        long peak = 0L;
        for (MemoryPoolMXBean pool : ManagementFactory.getMemoryPoolMXBeans()) {
            if (pool.getType() == MemoryType.HEAP && pool.getPeakUsage() != null) {
                peak += pool.getPeakUsage().getUsed();
            }
        }
        return peak;
    }

    private static long millis(long nanos) {
        return nanos / 1_000_000L;
    }

    private static void idleBeforeExit() {
        Path ack = idleAckFile();
        try {
            if (ack != null) {
                Files.deleteIfExists(ack);
            }
            System.out.println("CHECKPOINT phase=after_idle");
            System.out.flush();
            if (ack != null) {
                long deadline = System.nanoTime() + 20_000_000_000L;
                while (!Files.isRegularFile(ack)) {
                    if (System.nanoTime() > deadline) {
                        throw new IllegalStateException("Idle checkpoint was not acknowledged");
                    }
                    Thread.sleep(100L);
                }
            }
            Thread.sleep(IDLE_BEFORE_EXIT_MS);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Idle pause was interrupted", ex);
        } catch (java.io.IOException ex) {
            throw new IllegalStateException("Could not prepare the idle checkpoint", ex);
        }
    }

    private static Path idleAckFile() {
        String raw = System.getenv("TMP_LOAD_IDLE_ACK");
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String local = System.getenv("LOCALAPPDATA");
        if (local == null || local.isBlank()) {
            throw new IllegalStateException("LOCALAPPDATA is required when TMP_LOAD_IDLE_ACK is set");
        }
        Path root = Path.of(local, "TMP-LoadTest", "reports").toAbsolutePath().normalize();
        Path ack = Path.of(raw).toAbsolutePath().normalize();
        if (!ack.startsWith(root)) {
            throw new IllegalStateException(
                    "TMP_LOAD_IDLE_ACK is outside the load-test report directory");
        }
        return ack;
    }
}
