package com.tmp.loadrunner;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Read-only post-run check of LOAD-007 orders, documents, stock and open transactions.
 */
final class BaselineInspector {

    private static final String BASELINE_NUMBER = "^L7-[0-9]{4}$";
    private static final String MIXED_NUMBER = "^L7X[AB][0-9]{6}$";

    private BaselineInspector() {
    }

    static int inspect(LoadCredentials credentials, Path catalogPath) throws SQLException {
        BaselineCatalog.Loaded catalog = BaselineCatalog.read(catalogPath);
        List<String> failures = new ArrayList<>();
        try (Connection connection = LoadTargetGuard.openAllowedConnection(credentials)) {
            connection.setReadOnly(true);
            connection.setAutoCommit(true);
            LoadTargetGuard.assertSessionIdentity(connection);
            String database = queryString(connection, "SELECT current_database()");
            String user = queryString(connection, "SELECT current_user");
            String flyway = queryString(
                    connection,
                    "SELECT COALESCE(MAX(CASE WHEN success THEN version::int END)::text, '')"
                            + " || '|' || (count(*) FILTER (WHERE NOT success))::text"
                            + " FROM flyway_schema_history");
            long baseline = count(connection, numbered(BASELINE_NUMBER));
            long baselineInactive = count(
                    connection, numbered(BASELINE_NUMBER) + " AND status <> 'ACTIVE'");
            long baselineItems = count(connection, itemMismatch(BASELINE_NUMBER));
            long baselineLines = count(connection, lineMismatch(BASELINE_NUMBER));
            long baselineProduction = count(connection, productionMismatch());
            long mixed = count(connection, numbered(MIXED_NUMBER));
            long mixedInactive = count(
                    connection, numbered(MIXED_NUMBER) + " AND status <> 'ACTIVE'");
            long mixedLines = count(connection, lineMismatch(MIXED_NUMBER));
            long mixedProduction = count(connection, mixedProduction());
            long negative = count(
                    connection,
                    "SELECT count(*) FROM warehouse.stock_positions WHERE quantity < 0");
            long idle = count(connection,
                    "SELECT count(*) FROM pg_stat_activity"
                            + " WHERE datname = current_database()"
                            + " AND state = 'idle in transaction'");
            long openTransactions = count(connection,
                    "SELECT count(*) FROM pg_stat_activity WHERE datname = current_database()"
                            + " AND pid <> pg_backend_pid() AND xact_start IS NOT NULL");
            long postedWithoutTime = count(connection,
                    "SELECT count(*) FROM documents.documents"
                            + " WHERE status = 'POSTED' AND posted_at IS NULL");
            long unpostedBaselineDocs = count(connection, unpostedDocuments());
            long unpostedReleases = count(connection, unpostedReleases());
            long otherOrders = count(connection,
                    "SELECT count(*) FROM order_management.orders"
                            + " WHERE order_number !~ '^L7-' AND order_number !~ '^L7X'");
            System.out.println("INSPECT_DATABASE=" + database);
            System.out.println("INSPECT_USER=" + user);
            System.out.println("INSPECT_FLYWAY=" + flyway);
            System.out.println("BASELINE_ORDERS=" + baseline);
            System.out.println("BASELINE_INACTIVE=" + baselineInactive);
            System.out.println("BASELINE_ITEM_MISMATCH=" + baselineItems);
            System.out.println("BASELINE_SPEC_MISMATCH=" + baselineLines);
            System.out.println("BASELINE_PRODUCTION_MISMATCH=" + baselineProduction);
            System.out.println("MIXED_ORDERS=" + mixed);
            System.out.println("MIXED_INACTIVE=" + mixedInactive);
            System.out.println("MIXED_SPEC_MISMATCH=" + mixedLines);
            System.out.println("MIXED_PRODUCTION=" + mixedProduction);
            System.out.println("NEGATIVE_POSITIONS=" + negative);
            System.out.println("IDLE_TRANSACTIONS=" + idle);
            System.out.println("OPEN_TRANSACTIONS=" + openTransactions);
            System.out.println("POSTED_WITHOUT_TIME=" + postedWithoutTime);
            System.out.println("UNPOSTED_LOAD_DOCUMENTS=" + unpostedBaselineDocs);
            System.out.println("UNPOSTED_RELEASES=" + unpostedReleases);
            System.out.println("OTHER_ORDERS=" + otherOrders);
            expect(failures, "database", "tmp_load_test".equals(database));
            expect(failures, "user", "tmp_load_app".equals(user));
            expect(failures, "flyway", "59|0".equals(flyway));
            expect(failures, "baseline-count", baseline == catalog.requestedOrders());
            expect(failures, "baseline-active", baselineInactive == 0L);
            expect(failures, "baseline-items", baselineItems == 0L);
            expect(failures, "baseline-specs", baselineLines == 0L);
            expect(failures, "baseline-production", baselineProduction == 0L);
            expect(failures, "mixed-active", mixedInactive == 0L);
            expect(failures, "mixed-specs", mixedLines == 0L);
            expect(failures, "mixed-production", mixedProduction == 0L);
            expect(failures, "negative-stock", negative == 0L);
            expect(failures, "idle-transactions", idle == 0L);
            expect(failures, "open-transactions", openTransactions == 0L);
            expect(failures, "posted-timestamp", postedWithoutTime == 0L);
            expect(failures, "unposted-documents", unpostedBaselineDocs == 0L);
            expect(failures, "unposted-releases", unpostedReleases == 0L);
        }
        if (!failures.isEmpty()) {
            System.out.println("INSPECT_OK=false");
            System.out.println("INSPECT_FAILURES=" + String.join("|", failures));
            return 1;
        }
        System.out.println("INSPECT_OK=true");
        return 0;
    }

    private static void expect(List<String> failures, String name, boolean ok) {
        if (!ok) {
            failures.add(name);
        }
    }

    private static String numbered(String pattern) {
        return "SELECT count(*) FROM order_management.orders"
                + " WHERE order_number ~ '" + pattern + "'";
    }

    private static String itemMismatch(String pattern) {
        return "SELECT count(*) FROM order_management.orders o WHERE o.order_number ~ '"
                + pattern + "' AND (SELECT count(*) FROM order_management.order_items i"
                + " WHERE i.order_id = o.order_id) <> 1";
    }

    private static String lineMismatch(String pattern) {
        return "SELECT count(*) FROM order_management.orders o"
                + " JOIN order_management.order_items i ON i.order_id = o.order_id"
                + " WHERE o.order_number ~ '" + pattern + "'"
                + " AND (SELECT count(*) FROM order_management.item_specification_lines l"
                + " WHERE l.order_item_id = i.order_item_id) <> " + BaselineCatalog.SPEC_LINES;
    }

    private static String productionMismatch() {
        return "SELECT count(*) FROM order_management.orders o"
                + " JOIN order_management.order_items i ON i.order_id = o.order_id"
                + " LEFT JOIN production.production_item_states p"
                + " ON p.source_order_item_id = i.order_item_id"
                + " WHERE o.order_number ~ '" + BASELINE_NUMBER + "'"
                + " AND (p.status IS DISTINCT FROM 'IN_PRODUCTION')";
    }

    private static String mixedProduction() {
        return "SELECT count(*) FROM production.production_item_states p"
                + " JOIN order_management.order_items i ON i.order_item_id = p.source_order_item_id"
                + " JOIN order_management.orders o ON o.order_id = i.order_id"
                + " WHERE o.order_number ~ '" + MIXED_NUMBER + "'";
    }

    private static String unpostedDocuments() {
        return "SELECT count(*) FROM documents.documents"
                + " WHERE (document_number ~ '" + BASELINE_NUMBER + "'"
                + " OR document_number ~ '" + MIXED_NUMBER + "')"
                + " AND status <> 'POSTED'";
    }

    private static String unpostedReleases() {
        return "SELECT count(*) FROM production.production_releases r"
                + " JOIN order_management.orders o ON o.order_id = r.source_order_id"
                + " WHERE o.order_number ~ '^L7' AND r.posted = FALSE";
    }

    private static long count(Connection connection, String sql) throws SQLException {
        try (Statement statement = connection.createStatement();
                ResultSet rows = statement.executeQuery(sql)) {
            if (!rows.next()) {
                throw new IllegalStateException("Inspection query returned no row");
            }
            return rows.getLong(1);
        }
    }

    private static String queryString(Connection connection, String sql) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql);
                ResultSet rows = statement.executeQuery()) {
            if (!rows.next()) {
                return "";
            }
            String value = rows.getString(1);
            return value == null ? "" : value;
        }
    }
}
