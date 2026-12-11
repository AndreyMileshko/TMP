package com.tmp.loadrunner;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Classifies one concurrent send and checks Warehouse invariants from a read-only snapshot.
 */
final class ConcurrencyVerdict {

    static final String PASS = "PASS";
    static final String INCONCLUSIVE = "INCONCLUSIVE";
    static final String TECHNICAL = "TECHNICAL";
    static final String FAILED_INVARIANTS = "FAILED_INVARIANTS";
    static final String SUCCESS = "SUCCESS";
    static final String CONCURRENT_REJECTION = "CONCURRENT_REJECTION";

    private ConcurrencyVerdict() {
    }

    static String classify(Throwable error) {
        if (error == null) {
            return SUCCESS;
        }
        String blob = describe(error);
        if (isConcurrentConflict(blob)) {
            return CONCURRENT_REJECTION;
        }
        return TECHNICAL;
    }

    static String conflictCode(Throwable error) {
        if (error == null) {
            return SUCCESS;
        }
        String blob = describe(error);
        if (blob.contains("requires DRAFT status")) {
            return "DRAFT_STATUS";
        }
        if (blob.contains("Stale document version")
                || blob.contains("Document version conflict")
                || blob.contains("payload revision mismatch")) {
            return "STALE_DOCUMENT";
        }
        if (blob.contains("OptimisticLockException")
                || blob.contains("version conflict")) {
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

    static boolean overlaps(long startA, long endA, long startB, long endB) {
        if (endA < startA || endB < startB) {
            return false;
        }
        long overlapStart = Math.max(startA, startB);
        long overlapEnd = Math.min(endA, endB);
        return overlapEnd > overlapStart;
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
        if (!SUCCESS.equals(observed.outcomeA())
                && !CONCURRENT_REJECTION.equals(observed.outcomeA())) {
            return new Judgment(TECHNICAL, "actor A outcome was not classified");
        }
        if (!SUCCESS.equals(observed.outcomeB())
                && !CONCURRENT_REJECTION.equals(observed.outcomeB())) {
            return new Judgment(TECHNICAL, "actor B outcome was not classified");
        }
        if (!observed.overlap()) {
            return new Judgment(INCONCLUSIVE, "business calls did not overlap in wall-clock time");
        }
        int posted = postedCount(observed);
        int successes = successCount(observed);
        if (successes != posted) {
            return new Judgment(
                    FAILED_INVARIANTS, "successful API calls do not match posted documents");
        }
        int rejections = rejectionCount(observed);
        if (successes + rejections != 2) {
            return new Judgment(TECHNICAL, "both actors must be success or concurrent rejection");
        }
        return new Judgment(PASS, "overlapping calls preserved warehouse invariants");
    }

    static void inspect(LoadCredentials credentials, Path manifestPath, Path factsPath)
            throws SQLException {
        Path manifestFile = requireReportFile(manifestPath);
        Path factsFile = requireReportFile(factsPath);
        Map<String, String> manifest = readMap(manifestFile);
        Map<String, String> facts = readMap(factsFile);
        rejectSecrets(manifest);
        rejectSecrets(facts);
        Observed observed = readObserved(credentials, manifest, facts);
        Judgment judgment = evaluate(observed);
        System.out.println("VERDICT=" + judgment.verdict());
        System.out.println("REASON=" + oneLine(judgment.reason()));
        System.out.println("OVERLAP=" + observed.overlap());
        System.out.println("DOC_A=" + observed.docStatusA());
        System.out.println("DOC_B=" + blank(observed.docStatusB()));
        System.out.println("AVAILABLE=" + observed.available().toPlainString());
        System.out.println("IN_TRANSIT=" + observed.inTransit().toPlainString());
        System.out.println("COMPLETED_SEND_QTY=" + observed.completedSendQuantity().toPlainString());
        System.out.println("FAILED_SENDS=" + observed.failedSendCount());
        System.out.println("DRAFT_SENDS=" + observed.draftSendCount());
        System.out.println("NEGATIVE_POSITIONS=" + observed.negativePositions());
        System.out.println("IDLE_IN_TRANSACTION=" + observed.idleInTransaction());
        System.out.println("OUTCOME_A=" + observed.outcomeA());
        System.out.println("OUTCOME_B=" + observed.outcomeB());
    }

    static Map<String, String> readMap(Path file) {
        Map<String, String> values = new LinkedHashMap<>();
        List<String> lines;
        try {
            lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new IllegalStateException("Could not read " + file.getFileName(), ex);
        }
        for (String raw : lines) {
            String line = raw.trim();
            if (line.startsWith("\uFEFF")) {
                line = line.substring(1).trim();
            }
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            int split = line.indexOf('=');
            if (split < 1) {
                throw new IllegalStateException("Malformed line in " + file.getFileName());
            }
            values.put(line.substring(0, split).trim(), line.substring(split + 1).trim());
        }
        return values;
    }

    private static Observed readObserved(
            LoadCredentials credentials, Map<String, String> manifest, Map<String, String> facts)
            throws SQLException {
        String scenario = required(manifest, "scenario");
        if (!"A".equals(scenario) && !"B".equals(scenario)) {
            throw new IllegalStateException("Scenario must be A or B");
        }
        UUID sourceWarehouse = uuid(manifest, "sourceWarehouseId");
        UUID sourceCell = uuid(manifest, "sourceCellId");
        UUID material = uuid(manifest, "materialId");
        UUID destination = uuid(manifest, "destinationWarehouseId");
        UUID documentA = uuid(manifest, "documentIdA");
        UUID documentB = "B".equals(scenario) ? uuid(manifest, "documentIdB") : null;
        long startA = Long.parseLong(required(facts, "startA"));
        long endA = Long.parseLong(required(facts, "endA"));
        long startB = Long.parseLong(required(facts, "startB"));
        long endB = Long.parseLong(required(facts, "endB"));
        try (Connection connection = LoadTargetGuard.openAllowedConnection(credentials)) {
            connection.setReadOnly(true);
            LoadTargetGuard.assertSessionIdentity(connection);
            DocumentFacts left = readDocument(connection, documentA);
            DocumentFacts right = documentB == null
                    ? DocumentFacts.empty()
                    : readDocument(connection, documentB);
            SendFacts sends = readSends(connection, material);
            StockFacts stock = readStock(connection, sourceWarehouse, sourceCell, material);
            BigDecimal destinationQuantity = queryDecimal(
                    connection,
                    "SELECT COALESCE(SUM(quantity), 0) FROM warehouse.stock_positions"
                            + " WHERE warehouse_id = ? AND material_reference_id = ?",
                    destination,
                    material);
            int negative = (int) queryLong(
                    connection,
                    "SELECT count(*) FROM warehouse.stock_positions"
                            + " WHERE material_reference_id = ? AND quantity < 0",
                    material);
            int idle = (int) queryLong(
                    connection,
                    "SELECT count(*) FROM pg_stat_activity"
                            + " WHERE datname = current_database()"
                            + " AND state = 'idle in transaction'",
                    new Object[0]);
            MovementFacts movements = readMovements(connection, material);
            return new Observed(
                    scenario,
                    decimal(manifest, "availableBefore"),
                    decimal(manifest, "quantity"),
                    overlaps(startA, endA, startB, endB),
                    Boolean.parseBoolean(required(facts, "timedOut")),
                    idle,
                    required(facts, "outcomeA"),
                    required(facts, "outcomeB"),
                    left.status,
                    left.allocations,
                    left.linked,
                    left.allocationQuantity,
                    right.status,
                    right.allocations,
                    right.linked,
                    right.allocationQuantity,
                    sends.completedCount,
                    sends.completedQuantity,
                    sends.failedCount,
                    sends.draftCount,
                    stock.available,
                    stock.inTransit,
                    stock.blocked,
                    destinationQuantity,
                    negative,
                    movements.availableDelta,
                    movements.transitDelta,
                    blank(facts.get("continuationA")),
                    blank(facts.get("continuationB")));
        }
    }

    private static List<String> invariantFailures(Observed observed) {
        List<String> failures = new ArrayList<>();
        if (observed.negativePositions() != 0) {
            failures.add("negative stock positions");
        }
        if (observed.idleInTransaction() != 0) {
            failures.add("idle in transaction sessions remain");
        }
        if (observed.blocked().signum() != 0) {
            failures.add("blocked stock appeared");
        }
        if (observed.destinationQuantity().signum() != 0) {
            failures.add("destination warehouse received stock before receive");
        }
        if (!same(observed.available().add(observed.inTransit()), observed.availableBefore())) {
            failures.add("source available plus in-transit does not match the opening balance");
        }
        if (observed.failedSendCount() != 0 || observed.draftSendCount() != 0) {
            failures.add("a transfer send operation was left unfinished");
        }
        if (observed.completedSendQuantity().compareTo(observed.availableBefore()) > 0) {
            failures.add("completed sends exceed the opening available balance");
        }
        if (!same(observed.inTransit(), observed.completedSendQuantity())) {
            failures.add("in-transit quantity does not match completed sends");
        }
        if (!same(observed.movementTransitDelta(), observed.completedSendQuantity())) {
            failures.add("in-transit movement delta does not match completed sends");
        }
        if (!same(observed.movementAvailableDelta(), observed.completedSendQuantity().negate())) {
            failures.add("available movement delta does not match completed sends");
        }
        if (!observed.continuationA().isEmpty() || !observed.continuationB().isEmpty()) {
            failures.add("full send created a continuation document");
        }
        if ("A".equals(observed.scenario())) {
            checkSingleDocument(observed, failures);
        } else if ("B".equals(observed.scenario())) {
            checkCompetingDocuments(observed, failures);
        } else {
            failures.add("unknown scenario");
        }
        int posted = postedCount(observed);
        if (posted != successCount(observed)
                && !TECHNICAL.equals(observed.outcomeA())
                && !TECHNICAL.equals(observed.outcomeB())
                && !observed.timedOut()) {
            failures.add("posted documents do not match successful calls");
        }
        return failures;
    }

    private static void checkSingleDocument(Observed observed, List<String> failures) {
        if (!observed.docStatusB().isEmpty()) {
            failures.add("scenario A inspected a second document");
        }
        checkDocument(
                "A",
                observed.docStatusA(),
                observed.allocationsA(),
                observed.linkedA(),
                observed.allocationQuantityA(),
                observed.quantity(),
                failures);
        BigDecimal expectedSent = "POSTED".equals(observed.docStatusA())
                ? observed.quantity()
                : BigDecimal.ZERO;
        if (!same(observed.completedSendQuantity(), expectedSent)) {
            failures.add("scenario A send quantity does not match the document");
        }
    }

    private static void checkCompetingDocuments(Observed observed, List<String> failures) {
        checkDocument(
                "A",
                observed.docStatusA(),
                observed.allocationsA(),
                observed.linkedA(),
                observed.allocationQuantityA(),
                observed.quantity(),
                failures);
        checkDocument(
                "B",
                observed.docStatusB(),
                observed.allocationsB(),
                observed.linkedB(),
                observed.allocationQuantityB(),
                observed.quantity(),
                failures);
        int posted = postedCount(observed);
        if (posted > 1) {
            failures.add("both competing transfers posted");
        }
        BigDecimal expectedSent = observed.quantity().multiply(BigDecimal.valueOf(posted));
        if (!same(observed.completedSendQuantity(), expectedSent)) {
            failures.add("completed send quantity does not match posted transfers");
        }
    }

    private static void checkDocument(
            String label,
            String status,
            int allocations,
            int linked,
            BigDecimal allocationQuantity,
            BigDecimal quantity,
            List<String> failures) {
        if ("POSTED".equals(status)) {
            if (allocations != 1 || linked != 1 || !same(allocationQuantity, quantity)) {
                failures.add("posted document " + label + " does not have one full send");
            }
            return;
        }
        if ("DRAFT".equals(status)) {
            if (allocations != 0 || linked != 0 || allocationQuantity.signum() != 0) {
                failures.add("draft document " + label + " kept send allocations");
            }
            return;
        }
        failures.add("document " + label + " status is " + status);
    }

    private static int postedCount(Observed observed) {
        int posted = "POSTED".equals(observed.docStatusA()) ? 1 : 0;
        if ("POSTED".equals(observed.docStatusB())) {
            posted++;
        }
        return posted;
    }

    private static int successCount(Observed observed) {
        int count = SUCCESS.equals(observed.outcomeA()) ? 1 : 0;
        if (SUCCESS.equals(observed.outcomeB())) {
            count++;
        }
        return count;
    }

    private static int rejectionCount(Observed observed) {
        int count = CONCURRENT_REJECTION.equals(observed.outcomeA()) ? 1 : 0;
        if (CONCURRENT_REJECTION.equals(observed.outcomeB())) {
            count++;
        }
        return count;
    }

    private static DocumentFacts readDocument(Connection connection, UUID documentId)
            throws SQLException {
        String status = queryString(
                connection,
                "SELECT status FROM documents.documents WHERE id = ?",
                documentId);
        if (status == null) {
            status = "MISSING";
        }
        long allocations = queryLong(
                connection,
                "SELECT count(*) FROM warehouse.transfer_document_send_allocation"
                        + " WHERE document_id = ?",
                documentId);
        long linked = queryLong(
                connection,
                "SELECT count(*) FROM warehouse.transfer_document_send_allocation"
                        + " WHERE document_id = ? AND send_operation_id IS NOT NULL",
                documentId);
        BigDecimal quantity = queryDecimal(
                connection,
                "SELECT COALESCE(SUM(quantity), 0)"
                        + " FROM warehouse.transfer_document_send_allocation WHERE document_id = ?",
                documentId);
        return new DocumentFacts(status, (int) allocations, (int) linked, quantity);
    }

    private static SendFacts readSends(Connection connection, UUID material) throws SQLException {
        int completed = 0;
        int failed = 0;
        int draft = 0;
        BigDecimal completedQuantity = BigDecimal.ZERO;
        String sql = "SELECT status, count(*), COALESCE(SUM(quantity), 0)"
                + " FROM warehouse.warehouse_operations"
                + " WHERE material_reference_id = ? AND operation_type = 'TRANSFER_SEND'"
                + " GROUP BY status";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setObject(1, material);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    String status = rows.getString(1);
                    int count = rows.getInt(2);
                    BigDecimal quantity = rows.getBigDecimal(3);
                    if ("COMPLETED".equals(status)) {
                        completed = count;
                        completedQuantity = quantity;
                    } else if ("FAILED".equals(status)) {
                        failed = count;
                    } else if ("DRAFT".equals(status)) {
                        draft = count;
                    } else {
                        failed += count;
                    }
                }
            }
        }
        return new SendFacts(completed, completedQuantity, failed, draft);
    }

    private static StockFacts readStock(
            Connection connection, UUID warehouse, UUID cell, UUID material) throws SQLException {
        BigDecimal available = BigDecimal.ZERO;
        BigDecimal inTransit = BigDecimal.ZERO;
        BigDecimal blocked = BigDecimal.ZERO;
        String sql = "SELECT stock_state, COALESCE(SUM(quantity), 0)"
                + " FROM warehouse.stock_positions"
                + " WHERE warehouse_id = ? AND storage_cell_id = ? AND material_reference_id = ?"
                + " GROUP BY stock_state";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setObject(1, warehouse);
            statement.setObject(2, cell);
            statement.setObject(3, material);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    String state = rows.getString(1);
                    BigDecimal quantity = rows.getBigDecimal(2);
                    if ("AVAILABLE".equals(state)) {
                        available = quantity;
                    } else if ("IN_TRANSIT".equals(state)) {
                        inTransit = quantity;
                    } else if ("BLOCKED".equals(state)) {
                        blocked = quantity;
                    }
                }
            }
        }
        return new StockFacts(available, inTransit, blocked);
    }

    private static MovementFacts readMovements(Connection connection, UUID material)
            throws SQLException {
        BigDecimal available = BigDecimal.ZERO;
        BigDecimal transit = BigDecimal.ZERO;
        String sql = "SELECT sp.stock_state, COALESCE(SUM(m.quantity_delta), 0)"
                + " FROM warehouse.warehouse_movements m"
                + " JOIN warehouse.stock_positions sp ON sp.id = m.stock_position_id"
                + " WHERE sp.material_reference_id = ? AND m.operation_type = 'TRANSFER_SEND'"
                + " GROUP BY sp.stock_state";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setObject(1, material);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    String state = rows.getString(1);
                    BigDecimal delta = rows.getBigDecimal(2);
                    if ("AVAILABLE".equals(state)) {
                        available = delta;
                    } else if ("IN_TRANSIT".equals(state)) {
                        transit = delta;
                    }
                }
            }
        }
        return new MovementFacts(available, transit);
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
                    return null;
                }
                return rows.getString(1);
            }
        }
    }

    private static void bind(PreparedStatement statement, Object[] args) throws SQLException {
        for (int index = 0; index < args.length; index++) {
            statement.setObject(index + 1, args[index]);
        }
    }

    private static boolean isConcurrentConflict(String blob) {
        String lower = blob.toLowerCase(Locale.ROOT);
        return blob.contains("requires DRAFT status")
                || blob.contains("Stale document version")
                || blob.contains("Document version conflict")
                || blob.contains("payload revision mismatch")
                || blob.contains("OptimisticLockException")
                || blob.contains("version conflict")
                || blob.contains("Insufficient stock")
                || blob.contains("40P01")
                || blob.contains("40001")
                || lower.contains("deadlock detected");
    }

    private static String describe(Throwable error) {
        StringBuilder text = new StringBuilder();
        Throwable current = error;
        for (int depth = 0; depth < 12 && current != null; depth++) {
            text.append(' ').append(current.getClass().getName());
            if (current.getMessage() != null) {
                text.append(' ').append(current.getMessage());
            }
            if (current instanceof SQLException sql && sql.getSQLState() != null) {
                text.append(' ').append(sql.getSQLState());
            }
            current = current.getCause();
        }
        return text.toString();
    }

    private static Path requireReportFile(Path path) {
        Path file = path.toAbsolutePath().normalize();
        Path root = reportRoot();
        if (!file.startsWith(root) || !Files.isRegularFile(file)) {
            throw new IllegalStateException("Concurrency file is outside LOAD-005 reports");
        }
        return file;
    }

    private static Path reportRoot() {
        String local = System.getenv("LOCALAPPDATA");
        if (local == null || local.isBlank()) {
            throw new IllegalStateException("LOCALAPPDATA is not set");
        }
        return Path.of(local, "TMP-LoadTest", "reports", "LOAD-005").toAbsolutePath().normalize();
    }

    private static void rejectSecrets(Map<String, String> values) {
        for (String key : values.keySet()) {
            String lower = key.toLowerCase(Locale.ROOT);
            if (lower.contains("password") || lower.contains("activation")) {
                throw new IllegalStateException("Refusing a concurrency file that carries a secret");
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

    private static boolean same(BigDecimal left, BigDecimal right) {
        return left.compareTo(right) == 0;
    }

    private static String blank(String value) {
        return value == null ? "" : value;
    }

    private static String oneLine(String value) {
        return value.replace('\r', ' ').replace('\n', ' ');
    }

    record Judgment(String verdict, String reason) {
    }

    record Observed(
            String scenario,
            BigDecimal availableBefore,
            BigDecimal quantity,
            boolean overlap,
            boolean timedOut,
            int idleInTransaction,
            String outcomeA,
            String outcomeB,
            String docStatusA,
            int allocationsA,
            int linkedA,
            BigDecimal allocationQuantityA,
            String docStatusB,
            int allocationsB,
            int linkedB,
            BigDecimal allocationQuantityB,
            int completedSendCount,
            BigDecimal completedSendQuantity,
            int failedSendCount,
            int draftSendCount,
            BigDecimal available,
            BigDecimal inTransit,
            BigDecimal blocked,
            BigDecimal destinationQuantity,
            int negativePositions,
            BigDecimal movementAvailableDelta,
            BigDecimal movementTransitDelta,
            String continuationA,
            String continuationB) {
    }

    private record DocumentFacts(
            String status, int allocations, int linked, BigDecimal allocationQuantity) {

        private static DocumentFacts empty() {
            return new DocumentFacts("", 0, 0, BigDecimal.ZERO);
        }
    }

    private record SendFacts(
            int completedCount, BigDecimal completedQuantity, int failedCount, int draftCount) {
    }

    private record StockFacts(BigDecimal available, BigDecimal inTransit, BigDecimal blocked) {
    }

    private record MovementFacts(BigDecimal availableDelta, BigDecimal transitDelta) {
    }
}
