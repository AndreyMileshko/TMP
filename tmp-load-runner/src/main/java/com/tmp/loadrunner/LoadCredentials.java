package com.tmp.loadrunner;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Reads the load-test credential file from the user profile. Passwords are never logged.
 */
final class LoadCredentials {

    static final String ALLOWED_DATABASE_URL =
            "jdbc:postgresql://127.0.0.1:55433/tmp_load_test";
    static final String ALLOWED_USERNAME = "tmp_load_app";
    static final String ADMIN_LOGIN = "load-admin";
    static final String ADMIN_DISPLAY_NAME = "Load Test Administrator";

    private static final String URL_KEY = "TMP_LOAD_DB_URL";
    private static final String USER_KEY = "TMP_LOAD_DB_USERNAME";
    private static final String PASSWORD_KEY = "TMP_LOAD_DB_PASSWORD";
    private static final String ADMIN_LOGIN_KEY = "TMP_SECURITY_BOOTSTRAP_ADMIN_LOGIN";
    private static final String ADMIN_DISPLAY_KEY = "TMP_SECURITY_BOOTSTRAP_ADMIN_DISPLAY_NAME";
    private static final String ADMIN_PASSWORD_KEY = "TMP_SECURITY_BOOTSTRAP_ADMIN_PASSWORD";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final String databaseUrl;
    private final String username;
    private final String databasePassword;
    private final String adminLogin;
    private final String adminDisplayName;
    private final String adminPassword;

    private LoadCredentials(
            String databaseUrl,
            String username,
            String databasePassword,
            String adminLogin,
            String adminDisplayName,
            String adminPassword) {
        this.databaseUrl = databaseUrl;
        this.username = username;
        this.databasePassword = databasePassword;
        this.adminLogin = adminLogin;
        this.adminDisplayName = adminDisplayName;
        this.adminPassword = adminPassword;
    }

    static Path credentialsFile() {
        String localAppData = System.getenv("LOCALAPPDATA");
        if (localAppData == null || localAppData.isBlank()) {
            throw new IllegalStateException("LOCALAPPDATA is not set");
        }
        return Path.of(localAppData, "TMP-LoadTest", "credentials.env");
    }

    static LoadCredentials readDatabaseOnly() {
        Map<String, String> values = readFile(credentialsFile());
        String url = required(values, URL_KEY);
        String user = required(values, USER_KEY);
        String password = required(values, PASSWORD_KEY);
        if (!ALLOWED_DATABASE_URL.equals(url)) {
            throw new IllegalStateException(
                    "Refusing database URL that is not the load-test allowlist target");
        }
        if (!ALLOWED_USERNAME.equals(user)) {
            throw new IllegalStateException(
                    "Refusing database user that is not " + ALLOWED_USERNAME);
        }
        return new LoadCredentials(url, user, password, null, null, null);
    }

    static LoadCredentials readWithBootstrapAdmin() {
        Path file = credentialsFile();
        ensureBootstrapAdmin(file);
        Map<String, String> values = readFile(file);
        LoadCredentials database = readDatabaseOnly();
        String login = required(values, ADMIN_LOGIN_KEY);
        String displayName = required(values, ADMIN_DISPLAY_KEY);
        String adminPassword = required(values, ADMIN_PASSWORD_KEY);
        if (!ADMIN_LOGIN.equals(login) || !ADMIN_DISPLAY_NAME.equals(displayName)) {
            throw new IllegalStateException(
                    "Bootstrap administrator in the load credential file is not the load-test user");
        }
        return new LoadCredentials(
                database.databaseUrl,
                database.username,
                database.databasePassword,
                login,
                displayName,
                adminPassword);
    }

    String databaseUrl() {
        return databaseUrl;
    }

    String username() {
        return username;
    }

    String databasePassword() {
        return databasePassword;
    }

    String adminLogin() {
        return adminLogin;
    }

    String adminDisplayName() {
        return adminDisplayName;
    }

    String adminPassword() {
        return adminPassword;
    }

    private static void ensureBootstrapAdmin(Path file) {
        Map<String, String> values = readFile(file);
        boolean hasLogin = values.containsKey(ADMIN_LOGIN_KEY);
        boolean hasDisplay = values.containsKey(ADMIN_DISPLAY_KEY);
        boolean hasPassword = values.containsKey(ADMIN_PASSWORD_KEY);
        if (hasLogin && hasDisplay && hasPassword) {
            return;
        }
        if (hasLogin || hasDisplay || hasPassword) {
            throw new IllegalStateException(
                    "Load credential file has a partial bootstrap administrator. "
                            + "Refusing to overwrite it.");
        }
        String password = randomHex(32);
        String block = ADMIN_LOGIN_KEY + "=" + ADMIN_LOGIN + "\n"
                + ADMIN_DISPLAY_KEY + "=" + ADMIN_DISPLAY_NAME + "\n"
                + ADMIN_PASSWORD_KEY + "=" + password + "\n";
        try {
            Files.writeString(
                    file,
                    block,
                    StandardCharsets.UTF_8,
                    StandardOpenOption.APPEND);
        } catch (IOException ex) {
            throw new IllegalStateException("Could not store bootstrap administrator locally", ex);
        }
    }

    private static Map<String, String> readFile(Path file) {
        if (!Files.isRegularFile(file)) {
            throw new IllegalStateException("Load credential file is missing: " + file);
        }
        Map<String, String> values = new LinkedHashMap<>();
        try {
            for (String raw : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                String line = raw.trim();
                if (line.startsWith("\uFEFF")) {
                    line = line.substring(1).trim();
                }
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                int split = line.indexOf('=');
                if (split < 1) {
                    continue;
                }
                values.put(line.substring(0, split).trim(), line.substring(split + 1));
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Could not read load credential file", ex);
        }
        return values;
    }

    private static String required(Map<String, String> values, String key) {
        String value = values.get(key);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Load credential file is missing " + key);
        }
        return value;
    }

    private static String randomHex(int byteCount) {
        byte[] bytes = new byte[byteCount];
        RANDOM.nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }
}
