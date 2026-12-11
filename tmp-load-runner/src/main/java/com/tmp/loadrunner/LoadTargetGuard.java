package com.tmp.loadrunner;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileStore;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.concurrent.TimeUnit;

/**
 * Allowlist checks that run before Flyway or Spring. A mismatch aborts the process.
 */
final class LoadTargetGuard {

    static final String CONTAINER_NAME = "tmp-load-pg";
    private static final long MINIMUM_FREE_BYTES = 1_000_000_000L;

    private LoadTargetGuard() {
    }

    static void assertEnvironmentCannotRedirect() {
        rejectIfPresent("SPRING_DATASOURCE_URL");
        rejectIfPresent("SPRING_DATASOURCE_USERNAME");
        rejectIfPresent("SPRING_DATASOURCE_PASSWORD");
        rejectIfPresent("SPRING_PROFILES_ACTIVE");
        rejectIfPresent("SPRING_PROFILES_INCLUDE");
        rejectIfPresent("SPRING_CONFIG_LOCATION");
        rejectIfPresent("SPRING_CONFIG_ADDITIONAL_LOCATION");
        rejectIfPresent("TMP_DB_URL");
        rejectIfPresent("TMP_DB_USERNAME");
        rejectIfPresent("TMP_DB_PASSWORD");
        rejectIfPresent("TMP_PROFILE");
    }

    static void assertDockerTarget() {
        ProcessBuilder builder = new ProcessBuilder(
                "docker",
                "inspect",
                CONTAINER_NAME,
                "--format",
                "{{.State.Status}}|{{json .HostConfig.PortBindings}}");
        builder.redirectErrorStream(true);
        String output;
        int exit;
        try {
            Process process = builder.start();
            output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8).trim();
            if (!process.waitFor(20, TimeUnit.SECONDS)) {
                process.destroyForcibly();
                throw new IllegalStateException("docker inspect timed out for " + CONTAINER_NAME);
            }
            exit = process.exitValue();
        } catch (IOException ex) {
            throw new IllegalStateException("Could not inspect " + CONTAINER_NAME, ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while inspecting " + CONTAINER_NAME, ex);
        }
        if (exit != 0) {
            throw new IllegalStateException(
                    "Container " + CONTAINER_NAME + " is not available. Refusing to continue.");
        }
        int split = output.indexOf('|');
        if (split < 1) {
            throw new IllegalStateException("Unexpected docker inspect result for " + CONTAINER_NAME);
        }
        String status = output.substring(0, split).trim();
        String ports = output.substring(split + 1);
        if (!"running".equals(status)) {
            throw new IllegalStateException(
                    "Container " + CONTAINER_NAME + " is " + status + ". Refusing to continue.");
        }
        boolean localPort = ports.contains("\"HostIp\":\"127.0.0.1\"")
                && ports.contains("\"HostPort\":\"55433\"");
        if (!localPort || ports.contains("0.0.0.0")) {
            throw new IllegalStateException(
                    "Container " + CONTAINER_NAME + " is not published only on 127.0.0.1:55433");
        }
    }

    static void assertFreeDisk() {
        try {
            FileStore store = Files.getFileStore(Path.of("C:\\"));
            long usable = store.getUsableSpace();
            System.out.println("FREE_DISK_BYTES=" + usable);
            if (usable < MINIMUM_FREE_BYTES) {
                throw new IllegalStateException("Less than 1 GiB free on C:. Refusing to continue.");
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Could not read free disk space", ex);
        }
    }

    static Connection openAllowedConnection(LoadCredentials credentials) throws SQLException {
        return DriverManager.getConnection(
                credentials.databaseUrl(),
                credentials.username(),
                credentials.databasePassword());
    }

    static void assertSessionIdentity(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement();
                ResultSet rows = statement.executeQuery(
                        "SELECT current_database(), current_user")) {
            if (!rows.next()) {
                throw new IllegalStateException("Database identity query returned no row");
            }
            String database = rows.getString(1);
            String user = rows.getString(2);
            if (!"tmp_load_test".equals(database) || !"tmp_load_app".equals(user)) {
                throw new IllegalStateException(
                        "Connected session is " + user + " on " + database
                                + ". Refusing to continue.");
            }
        }
        try (Statement statement = connection.createStatement();
                ResultSet rows = statement.executeQuery(
                        "SELECT pg_catalog.pg_get_userbyid(datdba) "
                                + "FROM pg_database WHERE datname = current_database()")) {
            if (!rows.next() || !"tmp_load_app".equals(rows.getString(1))) {
                throw new IllegalStateException(
                        "Database tmp_load_test is not owned by tmp_load_app");
            }
        }
    }

    static void assertEmptyMigrationTarget(Connection connection) throws SQLException {
        String history = queryString(connection, "SELECT to_regclass('public.flyway_schema_history')");
        if (history != null) {
            throw new IllegalStateException(
                    "flyway_schema_history already exists. Refusing to migrate or recreate.");
        }
        long tables = queryLong(
                connection,
                "SELECT count(*) FROM pg_class c "
                        + "JOIN pg_namespace n ON n.oid = c.relnamespace "
                        + "WHERE n.nspname NOT IN ('pg_catalog', 'information_schema') "
                        + "AND c.relkind = 'r'");
        if (tables != 0L) {
            throw new IllegalStateException(
                    "Load database already has " + tables + " tables. Refusing to migrate.");
        }
    }

    static long queryLong(Connection connection, String sql) throws SQLException {
        try (Statement statement = connection.createStatement();
                ResultSet rows = statement.executeQuery(sql)) {
            if (!rows.next()) {
                throw new IllegalStateException("Query returned no row");
            }
            return rows.getLong(1);
        }
    }

    static String queryString(Connection connection, String sql) throws SQLException {
        try (Statement statement = connection.createStatement();
                ResultSet rows = statement.executeQuery(sql)) {
            if (!rows.next()) {
                return null;
            }
            return rows.getString(1);
        }
    }

    private static void rejectIfPresent(String variable) {
        String value = System.getenv(variable);
        if (value != null && !value.isBlank()) {
            throw new IllegalStateException(
                    "Refusing to start while " + variable
                            + " is set. The load target is fixed in the runner.");
        }
    }
}
