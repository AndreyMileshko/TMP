package com.tmp.loadrunner;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import com.zaxxer.hikari.HikariDataSource;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * One allowlisted headless Spring context. Flyway stays disabled and the pool stays at two.
 */
final class LoadSpringSession {

    private LoadSpringSession() {
    }

    static void assertMigrationsPresent(LoadCredentials credentials) throws SQLException {
        try (Connection connection = LoadTargetGuard.openAllowedConnection(credentials)) {
            LoadTargetGuard.assertSessionIdentity(connection);
            long success = LoadTargetGuard.queryLong(
                    connection,
                    "SELECT count(*) FROM flyway_schema_history WHERE success = TRUE");
            long failed = LoadTargetGuard.queryLong(
                    connection,
                    "SELECT count(*) FROM flyway_schema_history WHERE success = FALSE");
            if (success != 59L || failed != 0L) {
                throw new IllegalStateException(
                        "Load database is not at successful V1-V59. Refusing to start Spring.");
            }
        }
    }

    static ConfigurableApplicationContext start(LoadCredentials credentials) {
        SpringApplication application = new SpringApplication(LoadRunnerApplication.class);
        application.setWebApplicationType(WebApplicationType.NONE);
        application.setDefaultProperties(forcedSettings(credentials));
        application.addInitializers(ctx -> forceAllowlist(ctx.getEnvironment(), credentials));
        ConfigurableApplicationContext context = application.run();
        assertContextDatabase(context);
        return context;
    }

    private static void assertContextDatabase(ConfigurableApplicationContext context) {
        JdbcTemplate jdbc = context.getBean(JdbcTemplate.class);
        String database = jdbc.queryForObject("SELECT current_database()", String.class);
        String user = jdbc.queryForObject("SELECT current_user", String.class);
        if (!"tmp_load_test".equals(database) || !"tmp_load_app".equals(user)) {
            throw new IllegalStateException(
                    "Spring connected as " + user + " on " + database + ". Refusing to continue.");
        }
        HikariDataSource dataSource = context.getBean(HikariDataSource.class);
        if (dataSource.getMaximumPoolSize() != 2) {
            throw new IllegalStateException(
                    "Hikari maximumPoolSize is " + dataSource.getMaximumPoolSize()
                            + ". The load runner must keep it at 2.");
        }
    }

    private static void forceAllowlist(
            ConfigurableEnvironment environment, LoadCredentials credentials) {
        environment.getPropertySources().addFirst(
                new MapPropertySource("tmp-load-allowlist", forcedSettings(credentials)));
        String url = environment.getProperty("spring.datasource.url");
        String user = environment.getProperty("spring.datasource.username");
        String flyway = environment.getProperty("spring.flyway.enabled");
        if (!LoadCredentials.ALLOWED_DATABASE_URL.equals(url)
                || !LoadCredentials.ALLOWED_USERNAME.equals(user)
                || !"false".equals(flyway)) {
            throw new IllegalStateException("Spring environment left the load-test allowlist");
        }
    }

    private static Map<String, Object> forcedSettings(LoadCredentials credentials) {
        Map<String, Object> settings = new HashMap<>();
        settings.put("spring.datasource.url", credentials.databaseUrl());
        settings.put("spring.datasource.username", credentials.username());
        settings.put("spring.datasource.password", credentials.databasePassword());
        settings.put("spring.datasource.driver-class-name", "org.postgresql.Driver");
        settings.put(
                "spring.datasource.hikari.data-source-properties.ApplicationName",
                "tmp-load-runner");
        settings.put("spring.flyway.enabled", "false");
        settings.put("spring.main.web-application-type", "none");
        settings.put("tmp.security.bootstrap.admin-login", credentials.adminLogin());
        settings.put("tmp.security.bootstrap.admin-display-name", credentials.adminDisplayName());
        settings.put("tmp.security.bootstrap.admin-password", credentials.adminPassword());
        settings.put("tmp.capability.sample.diagnostic", "false");
        return settings;
    }
}
