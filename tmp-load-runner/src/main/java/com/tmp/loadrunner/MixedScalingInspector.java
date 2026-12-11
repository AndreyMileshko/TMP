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
 * Post-level integrity checks for mixed writes (read-only SQL).
 * LOAD-009 facts stay valid; LOAD-010 also freezes LOAD-007/008/009 rows.
 */
final class MixedScalingInspector {

    private static final String L7_BASELINE = "^L7-[0-9]{4}$";
    private static final String L7_MIXED = "^L7X[AB][0-9]{6}$";

    private MixedScalingInspector() {
    }

    static int inspect(LoadCredentials credentials, Path catalogPath, Path factsPath)
            throws SQLException {
        BaselineCatalog.read(catalogPath);
        Map<String, String> facts = ConcurrencyVerdict.readMap(factsPath);
        MixedScalingCatalog.Track track = MixedScalingCatalog.Track.tryParse(
                facts.getOrDefault("writeTrack", "LOAD-009"));
        if (track == null) {
            track = MixedScalingCatalog.Track.LOAD_009;
        }
        String prefix = track.factPrefix();
        long ordersBefore = parseLong(facts, prefix + "_orders_before", 0L);
        long ordersAfter = parseLong(facts, prefix + "_orders_after", -1L);
        long receiptsBefore = parseLong(facts, prefix + "_receipts_before", 0L);
        long receiptsAfter = parseLong(facts, prefix + "_receipts_after", -1L);
        long measureCreates = parseLong(facts, "measure_create_success", -1L);
        long measureReceipts = parseLong(facts, "measure_receipt_success", -1L);

        List<String> failures = new ArrayList<>();
        try (Connection connection = LoadTargetGuard.openAllowedConnection(credentials)) {
            connection.setReadOnly(true);
            connection.setAutoCommit(true);
            LoadTargetGuard.assertSessionIdentity(connection);

            long trackOrders = count(connection, numbered(track.orderPattern()));
            long duplicateOrders = count(connection, duplicateOrders(track.orderPattern()));
            long itemMismatch = count(connection, itemMismatch(track.orderPattern()));
            long specMismatch = count(connection, lineMismatch(track.orderPattern()));
            long articles = count(connection, materialRefs(track.articlePattern()));
            long badOrderStatus = count(connection, unexpectedOrderStatus(track.orderPattern()));
            long badItemStatus = count(connection, unexpectedItemStatus(track.orderPattern()));
            long cancelledOrders = count(connection, cancelledOrders(track.orderPattern()));
            long negative = count(connection,
                    "SELECT count(*) FROM warehouse.stock_positions WHERE quantity < 0");
            long idle = count(connection,
                    "SELECT count(*) FROM pg_stat_activity WHERE datname = current_database()"
                            + " AND state = 'idle in transaction'");
            long deadlocks = count(connection,
                    "SELECT deadlocks FROM pg_stat_database WHERE datname = current_database()");
            long unposted = count(connection, unpostedReceiptDocs(track.articlePattern()));
            long stockMismatches = count(connection, receiptStockMismatch(track.articlePattern()));
            long l7Baseline = count(connection, numbered(L7_BASELINE));
            long l7Mixed = count(connection, numbered(L7_MIXED));
            long l9Orders = count(connection,
                    numbered(MixedScalingCatalog.Track.LOAD_009.orderPattern()));
            long l9Receipts = count(connection,
                    materialRefs(MixedScalingCatalog.Track.LOAD_009.articlePattern()));
            long l10Orders = count(connection,
                    numbered(MixedScalingCatalog.Track.LOAD_010.orderPattern()));
            long l10Receipts = count(connection,
                    materialRefs(MixedScalingCatalog.Track.LOAD_010.articlePattern()));

            System.out.println("MIXED_TRACK=" + track.id());
            System.out.println("MIXED_ORDERS=" + trackOrders);
            System.out.println("MIXED_DUPLICATE_ORDERS=" + duplicateOrders);
            System.out.println("MIXED_ITEM_MISMATCH=" + itemMismatch);
            System.out.println("MIXED_SPEC_MISMATCH=" + specMismatch);
            System.out.println("MIXED_ARTICLES=" + articles);
            System.out.println("MIXED_BAD_ORDER_STATUS=" + badOrderStatus);
            System.out.println("MIXED_BAD_ITEM_STATUS=" + badItemStatus);
            System.out.println("MIXED_CANCELLED_ORDERS=" + cancelledOrders);
            System.out.println("MIXED_NEGATIVE_STOCK=" + negative);
            System.out.println("MIXED_IDLE_TX=" + idle);
            System.out.println("MIXED_DEADLOCKS=" + deadlocks);
            System.out.println("MIXED_UNPOSTED_DOCS=" + unposted);
            System.out.println("MIXED_STOCK_MISMATCH=" + stockMismatches);
            System.out.println("MIXED_L7_BASELINE=" + l7Baseline);
            System.out.println("MIXED_L7_MIXED=" + l7Mixed);
            System.out.println("MIXED_L9_ORDERS=" + l9Orders);
            System.out.println("MIXED_L9_ARTICLES=" + l9Receipts);
            System.out.println("MIXED_L10_ORDERS=" + l10Orders);
            System.out.println("MIXED_L10_ARTICLES=" + l10Receipts);
            System.out.println("MIXED_FACT_ORDERS_BEFORE=" + ordersBefore);
            System.out.println("MIXED_FACT_ORDERS_AFTER=" + ordersAfter);
            System.out.println("MIXED_FACT_RECEIPTS_BEFORE=" + receiptsBefore);
            System.out.println("MIXED_FACT_RECEIPTS_AFTER=" + receiptsAfter);

            expect(failures, "orders-monotonic", trackOrders >= ordersBefore);
            if (ordersAfter >= 0) {
                expect(failures, "orders-after-match", trackOrders == ordersAfter);
            }
            if (receiptsAfter >= 0) {
                expect(failures, "receipts-after-match", articles == receiptsAfter);
            }
            if (measureCreates >= 0) {
                expect(failures, "create-delta", trackOrders - ordersBefore >= measureCreates);
            }
            if (measureReceipts >= 0) {
                expect(failures, "receipt-delta", articles - receiptsBefore >= measureReceipts);
            }
            expectFrozen(failures, facts, "frozen_l7_baseline", "frozen-l7-baseline", l7Baseline);
            expectFrozen(failures, facts, "frozen_l7_mixed", "frozen-l7-mixed", l7Mixed);
            if (track == MixedScalingCatalog.Track.LOAD_010
                    || track == MixedScalingCatalog.Track.LOAD_011) {
                expectFrozen(failures, facts, "frozen_l9_orders", "frozen-l9-orders", l9Orders);
                expectFrozen(
                        failures, facts, "frozen_l9_receipts", "frozen-l9-receipts", l9Receipts);
            }
            if (track == MixedScalingCatalog.Track.LOAD_011) {
                expectFrozen(failures, facts, "frozen_l10_orders", "frozen-l10-orders", l10Orders);
                expectFrozen(
                        failures, facts, "frozen_l10_receipts", "frozen-l10-receipts", l10Receipts);
            }
            expect(failures, "duplicate-orders", duplicateOrders == 0L);
            expect(failures, "order-items", itemMismatch == 0L);
            expect(failures, "order-specs", specMismatch == 0L);
            expect(failures, "order-status", badOrderStatus == 0L);
            expect(failures, "item-status", badItemStatus == 0L);
            expect(failures, "cancelled-orders", cancelledOrders == 0L);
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

    private static void expectFrozen(
            List<String> failures,
            Map<String, String> facts,
            String key,
            String name,
            long observed) {
        long expected = parseLong(facts, key, -1L);
        if (expected >= 0L) {
            expect(failures, name, observed == expected);
        }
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

    private static String duplicateOrders(String pattern) {
        return "SELECT count(*) FROM ("
                + "SELECT order_number FROM order_management.orders"
                + " WHERE order_number ~ '" + pattern + "'"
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

    private static String unexpectedOrderStatus(String pattern) {
        return "SELECT count(*) FROM order_management.orders"
                + " WHERE order_number ~ '" + pattern + "'"
                + " AND status NOT IN ('DRAFT', 'APPROVED', 'ACTIVE')";
    }

    private static String unexpectedItemStatus(String pattern) {
        return "SELECT count(*) FROM order_management.orders o"
                + " JOIN order_management.order_items i ON i.order_id = o.order_id"
                + " WHERE o.order_number ~ '" + pattern + "'"
                + " AND i.status NOT IN ('DRAFT', 'ACTIVE')";
    }

    private static String cancelledOrders(String pattern) {
        return "SELECT count(*) FROM order_management.orders"
                + " WHERE order_number ~ '" + pattern + "' AND status = 'CANCELLED'";
    }

    private static String materialRefs(String pattern) {
        return "SELECT count(*) FROM warehouse.material_references"
                + " WHERE article ~ '" + pattern + "'";
    }

    private static String unpostedReceiptDocs(String pattern) {
        return "SELECT count(*) FROM documents.documents d"
                + " WHERE d.document_number ~ '" + pattern + "'"
                + " AND d.status <> 'POSTED'";
    }

    private static String receiptStockMismatch(String pattern) {
        return "SELECT count(*) FROM warehouse.material_references m"
                + " WHERE m.article ~ '" + pattern + "'"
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
