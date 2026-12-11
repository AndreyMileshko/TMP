package com.tmp.loadrunner;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Classifies one Production concurrency attempt and checks invariants with read-only SQL.
 */
final class ProductionVerdict {

    static final String PASS = "PASS";
    static final String INCONCLUSIVE = "INCONCLUSIVE";
    static final String TECHNICAL = "TECHNICAL";
    static final String FAILED_INVARIANTS = "FAILED_INVARIANTS";
    static final String SUCCESS = "SUCCESS";
    static final String IDEMPOTENT_SUCCESS = "IDEMPOTENT_SUCCESS";
    static final String EXPECTED_CONFLICT = "EXPECTED_CONFLICT";

    private ProductionVerdict() {
    }

    static String classify(Throwable error) {
        if (error == null) {
            return SUCCESS;
        }
        return isExpectedConflict(describe(error)) ? EXPECTED_CONFLICT : TECHNICAL;
    }

    static String conflictCode(Throwable error) {
        if (error == null) {
            return SUCCESS;
        }
        String blob = describe(error);
        if (blob.contains("only when order Production View is IN_PRODUCTION")) {
            return "NOT_IN_PRODUCTION";
        }
        if (blob.contains("exceeds active production quantity")) {
            return "QUANTITY_EXCEEDED";
        }
        if (blob.contains("ProductionCancellationAlreadyExistsException")
                || blob.contains("already exists")) {
            return "ALREADY_CANCELLED";
        }
        if (blob.contains("OptimisticLockException")
                || blob.contains("version conflict")
                || blob.contains("MaterialRequirementOptimisticLockException")) {
            return "OPTIMISTIC_LOCK";
        }
        if (blob.contains("Insufficient stock")) {
            return "INSUFFICIENT_STOCK";
        }
        if (blob.contains("40P01")
                || blob.contains("40001")
                || blob.toLowerCase(Locale.ROOT).contains("deadlock detected")) {
            return "DEADLOCK";
        }
        return TECHNICAL;
    }

    static Judgment evaluate(Observed observed) {
        List<String> failures = invariantFailures(observed);
        if (!failures.isEmpty()) {
            return new Judgment(FAILED_INVARIANTS, String.join("; ", failures));
        }
        if (observed.timedOut()
                || TECHNICAL.equals(observed.outcomeA())
                || TECHNICAL.equals(observed.outcomeB())) {
            return new Judgment(TECHNICAL, "a process timed out or returned a technical error");
        }
        if (!acceptedOutcomes(observed)) {
            return new Judgment(TECHNICAL, "a process returned an unclassified outcome");
        }
        if (!observed.overlap()) {
            return new Judgment(INCONCLUSIVE, "the two calls did not overlap");
        }
        if (!expectedShape(observed)) {
            return new Judgment(TECHNICAL, "overlapping calls did not leave the expected terminal state");
        }
        return new Judgment(PASS, "overlapping calls preserved production invariants");
    }

    static void inspect(LoadCredentials credentials, Path manifestPath, Path factsPath)
            throws SQLException {
        Map<String, String> manifest = ConcurrencyVerdict.readMap(reportFile(manifestPath));
        Map<String, String> facts = ConcurrencyVerdict.readMap(reportFile(factsPath));
        rejectSecrets(manifest);
        rejectSecrets(facts);
        Observed observed = readObserved(credentials, manifest, facts);
        Judgment judgment = evaluate(observed);
        System.out.println("VERDICT=" + judgment.verdict());
        System.out.println("REASON=" + judgment.reason());
        System.out.println("OVERLAP=" + observed.overlap());
        System.out.println("REQUIREMENT_STATUS=" + observed.requirementStatus());
        System.out.println("ITEM_STATUS=" + observed.itemStatus());
        System.out.println("RELEASED_QTY=" + observed.releasedQuantity());
        System.out.println("ACTIVE_QTY=" + observed.activeQuantity());
        System.out.println("POSTED_RELEASES=" + observed.postedReleases());
        System.out.println("POSTED_CANCELLATIONS=" + observed.postedCancellations());
        System.out.println("DEMANDS=" + observed.demandCount());
        System.out.println("GENERATED_DOCS=" + observed.generatedDocuments());
        System.out.println("COVERAGE=" + observed.submittedCoverage());
        System.out.println("AVAILABLE=" + observed.availableAfter().toPlainString());
        System.out.println("CONSUMPTION_QTY=" + observed.consumptionQuantity().toPlainString());
        System.out.println("NEGATIVE_POSITIONS=" + observed.negativePositions());
        System.out.println("IDLE_IN_TRANSACTION=" + observed.idle());
        System.out.println("OUTCOME_A=" + observed.outcomeA());
        System.out.println("OUTCOME_B=" + observed.outcomeB());
    }

    private static boolean acceptedOutcomes(Observed observed) {
        return known(observed.outcomeA()) && known(observed.outcomeB());
    }

    private static boolean known(String outcome) {
        return SUCCESS.equals(outcome)
                || IDEMPOTENT_SUCCESS.equals(outcome)
                || EXPECTED_CONFLICT.equals(outcome);
    }

    private static boolean expectedShape(Observed observed) {
        return switch (observed.scenario()) {
            case "A" -> oneFreshAndOneIdempotent(observed)
                    && "SUBMITTED".equals(observed.requirementStatus())
                    && observed.demandCount() == 1
                    && observed.generatedDocuments() >= 1
                    && observed.submittedCoverage() == observed.orderedQuantity();
            case "B" -> oneSuccessOneConflict(observed)
                    && observed.postedReleases() == 1
                    && "RELEASED".equals(observed.itemStatus())
                    && observed.releasedQuantity() == observed.orderedQuantity()
                    && observed.activeQuantity() == 0L;
            case "C" -> oneSuccessOneConflict(observed) && exclusiveTerminal(observed);
            default -> false;
        };
    }

    private static boolean exclusiveTerminal(Observed observed) {
        boolean releaseWon = observed.postedReleases() == 1
                && observed.postedCancellations() == 0
                && "RELEASED".equals(observed.itemStatus())
                && observed.releasedQuantity() == observed.orderedQuantity()
                && observed.activeQuantity() == 0L;
        boolean cancelWon = observed.postedReleases() == 0
                && observed.postedCancellations() == 1
                && "CANCELLED".equals(observed.itemStatus())
                && observed.releasedQuantity() == 0L
                && observed.activeQuantity() == 0L;
        return releaseWon || cancelWon;
    }

    private static boolean oneFreshAndOneIdempotent(Observed observed) {
        int fresh = count(observed, SUCCESS);
        int idempotent = count(observed, IDEMPOTENT_SUCCESS);
        return fresh == 1 && idempotent == 1;
    }

    private static boolean oneSuccessOneConflict(Observed observed) {
        return count(observed, SUCCESS) == 1 && count(observed, EXPECTED_CONFLICT) == 1;
    }

    private static int count(Observed observed, String outcome) {
        int total = 0;
        if (outcome.equals(observed.outcomeA())) {
            total++;
        }
        if (outcome.equals(observed.outcomeB())) {
            total++;
        }
        return total;
    }

    private static List<String> invariantFailures(Observed observed) {
        List<String> failures = new ArrayList<>();
        if (observed.negativePositions() > 0) {
            failures.add("negative stock positions");
        }
        if (observed.idle() > 0) {
            failures.add("idle in transaction");
        }
        if (observed.unpostedReleases() > 0 || observed.unpostedCancellations() > 0) {
            failures.add("unposted production documents");
        }
        if (observed.releasedQuantity() < 0L
                || observed.releasedQuantity() > observed.orderedQuantity()
                || observed.activeQuantity() < 0L) {
            failures.add("released or active quantity is outside the ordered quantity");
        }
        if (observed.postedReleases() > 1 || observed.postedCancellations() > 1) {
            failures.add("more than one posted release or cancellation");
        }
        if (observed.availableAfter().signum() < 0) {
            failures.add("available stock is negative");
        }
        if (observed.availableAfter().compareTo(observed.availableBefore()) > 0) {
            failures.add("available stock increased");
        }
        BigDecimal consumedStock = observed.availableBefore().subtract(observed.availableAfter());
        if (consumedStock.compareTo(observed.consumptionQuantity()) != 0) {
            failures.add("stock decrease does not match consumption movements");
        }
        if (observed.postedReleases() == 0 && observed.consumptionQuantity().signum() != 0) {
            failures.add("consumption without a posted release");
        }
        if (observed.postedReleases() > 0
                && observed.consumptionQuantity().compareTo(observed.actualQuantity()) != 0) {
            failures.add("consumption quantity does not match the single release plan");
        }
        if ("A".equals(observed.scenario())) {
            appendSubmitFailures(observed, failures);
        }
        if ("B".equals(observed.scenario()) && observed.postedReleases() > 1) {
            failures.add("duplicate release");
        }
        if ("C".equals(observed.scenario())
                && observed.postedReleases() > 0
                && observed.postedCancellations() > 0) {
            failures.add("full release and cancellation both posted");
        }
        if ("C".equals(observed.scenario())
                && observed.postedCancellations() > 0
                && observed.releasedQuantity() != 0L) {
            failures.add("cancellation did not preserve a zero release quantity");
        }
        return failures;
    }

    private static void appendSubmitFailures(Observed observed, List<String> failures) {
        if (observed.demandCount() > 1) {
            failures.add("more than one warehouse demand for the requirement");
        }
        if (observed.submittedCoverage() > observed.orderedQuantity()) {
            failures.add("submitted product coverage exceeds the ordered quantity");
        }
        if (observed.transferMovements() > 0) {
            failures.add("submit created physical stock movements");
        }
        if (observed.consumptionQuantity().signum() != 0) {
            failures.add("submit consumed stock");
        }
    }

    private static Observed readObserved(
            LoadCredentials credentials, Map<String, String> manifest, Map<String, String> facts)
            throws SQLException {
        String scenario = required(manifest, "scenario");
        if (!"A".equals(scenario) && !"B".equals(scenario) && !"C".equals(scenario)) {
            throw new IllegalStateException("Scenario must be A, B, or C");
        }
        UUID orderId = uuid(manifest, "orderId");
        UUID itemId = uuid(manifest, "itemId");
        UUID materialId = uuid(manifest, "materialId");
        UUID requirementId = blank(manifest.get("requirementId"))
                ? null
                : uuid(manifest, "requirementId");
        long startA = Long.parseLong(required(facts, "startA"));
        long endA = Long.parseLong(required(facts, "endA"));
        long startB = Long.parseLong(required(facts, "startB"));
        long endB = Long.parseLong(required(facts, "endB"));
        try (Connection connection = LoadTargetGuard.openAllowedConnection(credentials)) {
            connection.setReadOnly(true);
            LoadTargetGuard.assertSessionIdentity(connection);
            ItemRow item = readItem(connection, itemId);
            CountPair releases = readReleaseCounts(connection, orderId);
            CountPair cancellations = readCancellationCounts(connection, orderId);
            int demands = requirementId == null
                    ? 0
                    : (int) queryLong(
                            connection,
                            "SELECT count(*) FROM warehouse.warehouse_demands"
                                    + " WHERE source_material_requirement_id = ?",
                            requirementId);
            int documents = requirementId == null
                    ? 0
                    : (int) queryLong(
                            connection,
                            "SELECT count(*) FROM production.material_requirement_generated_documents"
                                    + " WHERE requirement_id = ?",
                            requirementId);
            long coverage = requirementId == null
                    ? 0L
                    : queryLong(
                            connection,
                            "SELECT COALESCE(SUM(si.requested_product_quantity), 0)"
                                    + " FROM production.material_requirement_source_items si"
                                    + " JOIN production.material_requirements mr"
                                    + " ON mr.id = si.requirement_id"
                                    + " WHERE si.source_order_item_id = ? AND mr.status = 'SUBMITTED'",
                            itemId);
            String requirementStatus = requirementId == null
                    ? ""
                    : queryString(
                            connection,
                            "SELECT status FROM production.material_requirements WHERE id = ?",
                            requirementId);
            BigDecimal available = queryDecimal(
                    connection,
                    "SELECT COALESCE(SUM(quantity), 0) FROM warehouse.stock_positions"
                            + " WHERE material_reference_id = ? AND stock_state = 'AVAILABLE'",
                    materialId);
            BigDecimal consumption = queryDecimal(
                    connection,
                    "SELECT COALESCE(SUM(-m.quantity_delta), 0)"
                            + " FROM warehouse.warehouse_movements m"
                            + " JOIN warehouse.stock_positions sp ON sp.id = m.stock_position_id"
                            + " WHERE sp.material_reference_id = ? AND m.operation_type = 'CONSUMPTION'",
                    materialId);
            int transfers = (int) queryLong(
                    connection,
                    "SELECT count(*) FROM warehouse.warehouse_movements m"
                            + " JOIN warehouse.stock_positions sp ON sp.id = m.stock_position_id"
                            + " WHERE sp.material_reference_id = ?"
                            + " AND m.operation_type IN ('TRANSFER', 'MOVE')",
                    materialId);
            int negative = (int) queryLong(
                    connection,
                    "SELECT count(*) FROM warehouse.stock_positions"
                            + " WHERE material_reference_id = ? AND quantity < 0",
                    materialId);
            int idle = (int) queryLong(
                    connection,
                    "SELECT count(*) FROM pg_stat_activity"
                            + " WHERE datname = current_database()"
                            + " AND state = 'idle in transaction'");
            return new Observed(
                    scenario,
                    ConcurrencyVerdict.overlaps(startA, endA, startB, endB),
                    Boolean.parseBoolean(required(facts, "timedOut")),
                    required(facts, "outcomeA"),
                    required(facts, "outcomeB"),
                    requirementStatus,
                    Long.parseLong(required(manifest, "orderedQuantity")),
                    item.released(),
                    item.active(),
                    item.status(),
                    releases.posted(),
                    releases.unposted(),
                    cancellations.posted(),
                    cancellations.unposted(),
                    demands,
                    documents,
                    coverage,
                    decimal(manifest, "availableBefore"),
                    available,
                    decimal(manifest, "actualQuantity"),
                    consumption,
                    transfers,
                    negative,
                    idle);
        }
    }

    private static ItemRow readItem(Connection connection, UUID itemId) throws SQLException {
        String sql = "SELECT status, released_quantity, active_production_quantity"
                + " FROM production.production_item_states WHERE source_order_item_id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setObject(1, itemId);
            try (ResultSet rows = statement.executeQuery()) {
                if (!rows.next()) {
                    throw new IllegalStateException("Production item state was not found");
                }
                return new ItemRow(
                        rows.getString("status"),
                        rows.getLong("released_quantity"),
                        rows.getLong("active_production_quantity"));
            }
        }
    }

    private static CountPair readReleaseCounts(Connection connection, UUID orderId)
            throws SQLException {
        return readCounts(
                connection,
                "SELECT COALESCE(SUM(CASE WHEN posted THEN 1 ELSE 0 END), 0),"
                        + " COALESCE(SUM(CASE WHEN posted THEN 0 ELSE 1 END), 0)"
                        + " FROM production.production_releases WHERE source_order_id = ?",
                orderId);
    }

    private static CountPair readCancellationCounts(Connection connection, UUID orderId)
            throws SQLException {
        return readCounts(
                connection,
                "SELECT COALESCE(SUM(CASE WHEN posted THEN 1 ELSE 0 END), 0),"
                        + " COALESCE(SUM(CASE WHEN posted THEN 0 ELSE 1 END), 0)"
                        + " FROM production.production_cancellations WHERE source_order_id = ?",
                orderId);
    }

    private static CountPair readCounts(Connection connection, String sql, UUID orderId)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setObject(1, orderId);
            try (ResultSet rows = statement.executeQuery()) {
                if (!rows.next()) {
                    return new CountPair(0, 0);
                }
                return new CountPair(rows.getInt(1), rows.getInt(2));
            }
        }
    }

    private static long queryLong(Connection connection, String sql, Object... args)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            bind(statement, args);
            try (ResultSet rows = statement.executeQuery()) {
                if (!rows.next()) {
                    return 0L;
                }
                return rows.getLong(1);
            }
        }
    }

    private static BigDecimal queryDecimal(Connection connection, String sql, Object... args)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            bind(statement, args);
            try (ResultSet rows = statement.executeQuery()) {
                if (!rows.next() || rows.getBigDecimal(1) == null) {
                    return BigDecimal.ZERO;
                }
                return rows.getBigDecimal(1);
            }
        }
    }

    private static String queryString(Connection connection, String sql, Object... args)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            bind(statement, args);
            try (ResultSet rows = statement.executeQuery()) {
                if (!rows.next()) {
                    return "";
                }
                String value = rows.getString(1);
                return value == null ? "" : value;
            }
        }
    }

    private static void bind(PreparedStatement statement, Object[] args) throws SQLException {
        for (int index = 0; index < args.length; index++) {
            statement.setObject(index + 1, args[index]);
        }
    }

    private static boolean isExpectedConflict(String blob) {
        return blob.contains("only when order Production View is IN_PRODUCTION")
                || blob.contains("exceeds active production quantity")
                || blob.contains("ProductionCancellationAlreadyExistsException")
                || blob.contains("OptimisticLockException")
                || blob.contains("version conflict")
                || blob.contains("MaterialRequirementOptimisticLockException")
                || blob.contains("Insufficient stock")
                || blob.contains("40P01")
                || blob.contains("40001")
                || blob.toLowerCase(Locale.ROOT).contains("deadlock detected");
    }

    private static String describe(Throwable error) {
        StringBuilder blob = new StringBuilder();
        Throwable current = error;
        int depth = 0;
        while (current != null && depth < 12) {
            blob.append(current.getClass().getName()).append(' ');
            if (current.getMessage() != null) {
                blob.append(current.getMessage()).append(' ');
            }
            if (current instanceof SQLException sql) {
                if (sql.getSQLState() != null) {
                    blob.append(sql.getSQLState()).append(' ');
                }
            }
            current = current.getCause();
            depth++;
        }
        return blob.toString();
    }

    private static void rejectSecrets(Map<String, String> values) {
        for (String key : values.keySet()) {
            String lower = key.toLowerCase(Locale.ROOT);
            if (lower.contains("password") || lower.contains("activation") || lower.contains("secret")) {
                throw new IllegalStateException("Inspection input contains a secret key");
            }
        }
    }

    private static String required(Map<String, String> values, String key) {
        String value = values.get(key);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Missing " + key);
        }
        return value;
    }

    private static UUID uuid(Map<String, String> values, String key) {
        return UUID.fromString(required(values, key));
    }

    private static BigDecimal decimal(Map<String, String> values, String key) {
        return new BigDecimal(required(values, key));
    }

    private static boolean blank(String value) {
        return value == null || value.isBlank();
    }

    static Path reportFile(Path file) {
        Path absolute = file.toAbsolutePath().normalize();
        String local = System.getenv("LOCALAPPDATA");
        if (local == null || local.isBlank()) {
            throw new IllegalStateException("LOCALAPPDATA is not set");
        }
        Path reports = Path.of(local, "TMP-LoadTest", "reports", "LOAD-006").toAbsolutePath().normalize();
        if (!absolute.startsWith(reports) || !Files.isRegularFile(absolute)) {
            throw new IllegalStateException("Inspection file is outside LOAD-006 reports");
        }
        return absolute;
    }

    record Observed(
            String scenario,
            boolean overlap,
            boolean timedOut,
            String outcomeA,
            String outcomeB,
            String requirementStatus,
            long orderedQuantity,
            long releasedQuantity,
            long activeQuantity,
            String itemStatus,
            int postedReleases,
            int unpostedReleases,
            int postedCancellations,
            int unpostedCancellations,
            int demandCount,
            int generatedDocuments,
            long submittedCoverage,
            BigDecimal availableBefore,
            BigDecimal availableAfter,
            BigDecimal actualQuantity,
            BigDecimal consumptionQuantity,
            int transferMovements,
            int negativePositions,
            int idle) {
    }

    record Judgment(String verdict, String reason) {
    }

    private record ItemRow(String status, long released, long active) {
    }

    private record CountPair(int posted, int unposted) {
    }

}
