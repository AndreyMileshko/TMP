package com.tmp.loadrunner;

import java.sql.Connection;
import java.sql.SQLException;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.output.MigrateResult;

/**
 * Applies the project's classpath migrations to the allowlisted load database.
 */
final class FlywayLoadMigrator {

    private FlywayLoadMigrator() {
    }

    static void migrate(LoadCredentials credentials) throws SQLException {
        try (Connection connection = LoadTargetGuard.openAllowedConnection(credentials)) {
            LoadTargetGuard.assertSessionIdentity(connection);
            LoadTargetGuard.assertEmptyMigrationTarget(connection);
        }
        MigrateResult result = Flyway.configure()
                .dataSource(
                        credentials.databaseUrl(),
                        credentials.username(),
                        credentials.databasePassword())
                .locations("classpath:db/migration")
                .baselineOnMigrate(false)
                .load()
                .migrate();
        if (!result.success) {
            throw new IllegalStateException("Flyway reported an unsuccessful migration");
        }
        try (Connection connection = LoadTargetGuard.openAllowedConnection(credentials)) {
            LoadTargetGuard.assertSessionIdentity(connection);
            verifyHistory(connection, result.migrationsExecuted);
        }
    }

    private static void verifyHistory(Connection connection, int executed) throws SQLException {
        long success = LoadTargetGuard.queryLong(
                connection,
                "SELECT count(*) FROM flyway_schema_history WHERE success = TRUE");
        long failed = LoadTargetGuard.queryLong(
                connection,
                "SELECT count(*) FROM flyway_schema_history WHERE success = FALSE");
        String latest = LoadTargetGuard.queryString(
                connection,
                "SELECT version FROM flyway_schema_history "
                        + "WHERE success = TRUE ORDER BY installed_rank DESC LIMIT 1");
        long colors = LoadTargetGuard.queryLong(
                connection, "SELECT count(*) FROM reference.colors");
        long mappings = LoadTargetGuard.queryLong(
                connection, "SELECT count(*) FROM reference.so7_color_mappings");
        long foreignOwners = LoadTargetGuard.queryLong(
                connection,
                "SELECT count(*) FROM pg_class c "
                        + "JOIN pg_namespace n ON n.oid = c.relnamespace "
                        + "WHERE n.nspname NOT IN ('pg_catalog', 'information_schema', 'pg_toast') "
                        + "AND c.relkind IN ('r', 'p', 'v', 'S') "
                        + "AND pg_catalog.pg_get_userbyid(c.relowner) <> current_user");
        String schemas = LoadTargetGuard.queryString(
                connection,
                "SELECT string_agg(nspname, ',' ORDER BY nspname) FROM pg_namespace "
                        + "WHERE nspname NOT LIKE 'pg_%' AND nspname <> 'information_schema'");
        System.out.println("MIGRATIONS_EXECUTED=" + executed);
        System.out.println("MIGRATIONS_SUCCESS=" + success);
        System.out.println("MIGRATIONS_FAILED=" + failed);
        System.out.println("LATEST_VERSION=" + latest);
        System.out.println("COLOR_ROWS=" + colors);
        System.out.println("SO7_MAPPING_ROWS=" + mappings);
        System.out.println("FOREIGN_OWNERS=" + foreignOwners);
        System.out.println("SCHEMAS=" + schemas);
        if (success != 59L || failed != 0L || !"59".equals(latest)) {
            throw new IllegalStateException(
                    "Flyway history is not exactly V1-V59 with zero failures");
        }
        if (colors != 860L || mappings != 245L) {
            throw new IllegalStateException("Reference seed counts do not match V59");
        }
        if (foreignOwners != 0L) {
            throw new IllegalStateException(
                    "Some load-database objects are not owned by tmp_load_app");
        }
    }
}
