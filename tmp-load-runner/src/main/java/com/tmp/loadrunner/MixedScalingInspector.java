package com.tmp.loadrunner;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Post-level integrity checks for LOAD-009 mixed writes (read-only SQL).
 */
final class MixedScalingInspector {

    private MixedScalingInspector() {
    }

    static int inspect(LoadCredentials credentials, Path catalogPath, Path factsPath)
            throws SQLException {
        BaselineCatalog.read(catalogPath);
        Map<String, String> facts = ConcurrencyVerdict.readMap(factsPath);
        long l9Before = parseLong(facts, "l9_orders_before", 0L);
        long l9After = parseLong(facts, "l9_orders_after", -1L);
        long receiptsBefore = parseLong(facts, "l9_receipts_before", 0L);
        long receiptsAfter = parseLong(facts, "l9_receipts_after", -1L);
        long measureCreates = parseLong(facts, "measure_create_success", -1L);
        long measureReceipts = parseLong(facts, "measure_receipt_success", -1L);

        List<String> failures = new ArrayList<>();
        try (Connection connection = LoadTargetGuard.openAllowedConnection(credentials)) {
            connection.setReadOnly(true);
            connection.setAutoCommit(true);
            LoadTargetGuard.assertSessionIdentity(connection);

            long l9Orders = count(connection, numbered(MixedScalingCatalog.ORDER_PATTERN));
            long duplicateOrders = count(connection, duplicateOrders());
            long l9Items = count(connection, itemMismatch(MixedScalingCatalog.ORDER_PATTERN));
            long l9Specs = count(connection, lineMismatch(MixedScalingCatalog.ORDER_PATTERN));
            long l9Articles = count(connection, materialRefs(MixedScalingCatalog.ARTICLE_PATTERN));
            long negative = count(connection,
                    "SELECT count(*) FROM warehouse.stock_positions WHERE quantity < 0");
            long idle = count(connection,
                    "SELECT count(*) FROM pg_stat_activity WHERE datname = current_database()"
                            + " AND state = 'idle in transaction'");
            long deadlocks = count(connection,
                    "SELECT deadlocks FROM pg_stat_database WHERE datname = current_database()");
            long unposted = count(connection, unpostedReceiptDocs());
            long stockMismatches = count(connection, receiptStockMismatch());

            System.out.println("MIXED_L9_ORDERS=" + l9Orders);
            System.out.println("MIXED_L9_DUPLICATE_ORDERS=" + duplicateOrders);
            System.out.println("MIXED_L9_ITEM_MISMATCH=" + l9Items);
            System.out.println("MIXED_L9_SPEC_MISMATCH=" + l9Specs);
            System.out.println("MIXED_L9_ARTICLES=" + l9Articles);
            System.out.println("MIXED_NEGATIVE_STOCK=" + negative);
            System.out.println("MIXED_IDLE_TX=" + idle);
            System.out.println("MIXED_DEADLOCKS=" + deadlocks);
            System.out.println("MIXED_UNPOSTED_DOCS=" + unposted);
            System.out.println("MIXED_STOCK_MISMATCH=" + stockMismatches);
            System.out.println("MIXED_FACT_ORDERS_BEFORE=" + l9Before);
            System.out.println("MIXED_FACT_ORDERS_AFTER=" + l9After);
            System.out.println("MIXED_FACT_RECEIPTS_BEFORE=" + receiptsBefore);
            System.out.println("MIXED_FACT_RECEIPTS_AFTER=" + receiptsAfter);

            expect(failures, "l9-monotonic", l9Orders >= l9Before);
            if (l9After >= 0) {
                expect(failures, "l9-after-match", l9Orders == l9After);
            }
            if (receiptsAfter >= 0) {
                expect(failures, "receipts-after-match", l9Articles == receiptsAfter);
            }
            if (measureCreates >= 0) {
                long delta = l9Orders - l9Before;
                expect(failures, "create-delta", delta >= measureCreates);
            }
            if (measureReceipts >= 0) {
                long delta = l9Articles - receiptsBefore;
                expect(failures, "receipt-delta", delta >= measureReceipts);
            }
            expect(failures, "duplicate-orders", duplicateOrders == 0L);
            expect(failures, "order-items", l9Items == 0L);
            expect(failures, "order-specs", l9Specs == 0L);
            expect(failures, "negative-stock", negative == 0L);
            expect(failures, "idle-transactions", idle == 0L);
            expect(failures, "unposted-docs", unposted == 0L);
            expect(failures, "stock-mismatch", stockMismatches == 0L);
        }
        if (!failures.isEmpty()) {
            System.out.println("MIXED_INSPECT_OK=false");
            System.out.println("MIXED_INSPECT_FAILURES=" + String.join("|", failures));
            return 1;
        }
        System.out.println("MIXED_INSPECT_OK=true");
        return 0;
    }

    private static long parseLong(Map<String, String> facts, String key, long defaultValue) {
        String raw = facts.get(key);
        if (raw == null || raw.isBlank()) {
            return defaultValue;
        }
        return Long.parseLong(raw.trim());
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

    private static String duplicateOrders() {
        return "SELECT count(*) FROM ("
                + "SELECT order_number FROM order_management.orders"
                + " WHERE order_number ~ '" + MixedScalingCatalog.ORDER_PATTERN + "'"
                + " GROUP BY order_number HAVING count(*) > 1"
                + ") d";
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

    private static String materialRefs(String pattern) {
        return "SELECT count(*) FROM warehouse.material_references"
                + " WHERE article ~ '" + pattern + "'";
    }

    private static String unpostedReceiptDocs() {
        return "SELECT count(*) FROM documents.documents d"
                + " WHERE d.document_number ~ '" + MixedScalingCatalog.ARTICLE_PATTERN + "'"
                + " AND d.status <> 'POSTED'";
    }

    private static String receiptStockMismatch() {
        return "SELECT count(*) FROM warehouse.material_references m"
                + " WHERE m.article ~ '" + MixedScalingCatalog.ARTICLE_PATTERN + "'"
                + " AND NOT EXISTS ("
                + "SELECT 1 FROM warehouse.stock_positions s"
                + " WHERE s.material_reference_id = m.id"
                + " AND s.quantity > 0)";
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
}