package com.tmp.loadrunner;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import com.tmp.order.api.imports.OrderImportBatch;
import com.tmp.order.api.imports.OrderImportPosition;
import com.tmp.order.api.imports.OrderImportPreview;
import com.tmp.order.api.imports.OrderImportService;
import com.tmp.order.api.imports.OrderImportSpecificationLine;

/**
 * Reproducible LOAD-007 names, catalog file and order import shared by seed and mixed writes.
 * Counts 500 and 1000 are accepted here and are not started by the baseline script.
 */
final class BaselineCatalog {

    static final String CUSTOMER = "LOAD-007";
    static final int SPEC_LINES = 3;
    static final int POSITIONS = 1;
    static final int WARMUP_MS = 15_000;
    static final int MEASURE_MS = 45_000;
    static final String UNIT = "шт.";
    static final String COLOR = "L7";
    static final LocalDate ORDER_DATE = LocalDate.of(2026, 12, 11);

    private static final int SEQUENCE_CAP = 1_000_000;

    private BaselineCatalog() {
    }

    static boolean allowedCount(int count) {
        return count == 100 || count == 500 || count == 1000;
    }

    static String baselineNumber(int index) {
        if (index < 1 || index > 1000) {
            throw new IllegalArgumentException("Baseline index is out of range");
        }
        return String.format(Locale.ROOT, "L7-%04d", index);
    }

    static String mixedOrderNumber(String actor, int sequence) {
        requireActor(actor);
        requireSequence(sequence);
        return "L7X" + actor + String.format(Locale.ROOT, "%06d", sequence);
    }

    static String mixedArticle(String actor, int sequence) {
        requireActor(actor);
        requireSequence(sequence);
        return "L7W" + actor + String.format(Locale.ROOT, "%06d", sequence);
    }

    static Path loadRoot() {
        String local = System.getenv("LOCALAPPDATA");
        if (local == null || local.isBlank()) {
            throw new IllegalStateException("LOCALAPPDATA is not set");
        }
        return Path.of(local, "TMP-LoadTest").toAbsolutePath().normalize();
    }

    static Path reportRoot() {
        return loadRoot().resolve("reports").resolve("LOAD-007");
    }

    static Path scalingReportRoot() {
        return loadRoot().resolve("reports").resolve("LOAD-008");
    }

    static Path reportsRoot() {
        return loadRoot().resolve("reports");
    }

    static Path secretRoot() {
        return secretsRoot().resolve("LOAD-007");
    }

    static Path secretsRoot() {
        return loadRoot().resolve("secrets");
    }

    private static final String SESSION_ACTOR_LETTERS = "ABCDEFGHIJKLMNOPQRST";

    static boolean isScalingActor(String actor) {
        return "C".equals(actor) || "D".equals(actor) || "E".equals(actor);
    }

    static boolean isSessionActor(String actor) {
        return actor != null
                && actor.length() == 1
                && SESSION_ACTOR_LETTERS.indexOf(actor.charAt(0)) >= 0;
    }

    static List<String> sessionActorsUpTo(int count) {
        if (count < 1 || count > SESSION_ACTOR_LETTERS.length()) {
            throw new IllegalArgumentException("Session actor count is out of range");
        }
        List<String> actors = new ArrayList<>(count);
        for (int index = 0; index < count; index++) {
            actors.add(String.valueOf(SESSION_ACTOR_LETTERS.charAt(index)));
        }
        return List.copyOf(actors);
    }

    static boolean isAllowedReportPath(Path file) {
        Path normalized = file.toAbsolutePath().normalize();
        return normalized.startsWith(reportsRoot());
    }

    static Path requireParent(Path file) {
        Path parent = file.getParent();
        if (parent == null) {
            throw new IllegalStateException("Path has no parent");
        }
        return parent;
    }

    static Path requireUnder(Path root, Path candidate, String label) {
        Path file = candidate.toAbsolutePath().normalize();
        if (!file.startsWith(root)) {
            throw new IllegalStateException(label + " is outside the LOAD-007 directory");
        }
        return file;
    }

    static UUID importOrder(OrderImportService imports, String orderNumber) {
        OrderImportPreview preview = imports.preview(OrderImportBatch.of(
                "MANUAL",
                orderNumber + ".load007",
                "checksum-" + orderNumber,
                orderNumber,
                ORDER_DATE,
                null,
                CUSTOMER,
                List.of(OrderImportPosition.of(
                        "1",
                        "L7-ITEM",
                        "LOAD-007 item",
                        POSITIONS,
                        specificationLines()))));
        if (!preview.canConfirm()) {
            throw new IllegalStateException(
                    "Order import preview cannot be confirmed for " + orderNumber);
        }
        return imports.confirm(preview.preparedPlan().orElseThrow()).orderId().value();
    }

    static int allocateSequence(String actor) {
        requireActor(actor);
        Path file = reportRoot().resolve("write-seq-" + actor + ".txt");
        try {
            Files.createDirectories(requireParent(file));
            try (FileChannel channel = FileChannel.open(
                    file,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.READ,
                    StandardOpenOption.WRITE);
                    FileLock lock = channel.lock()) {
                if (!lock.isValid()) {
                    throw new IllegalStateException("Could not lock the write sequence");
                }
                int current = readSequence(channel);
                int next = current + 1;
                if (next > SEQUENCE_CAP) {
                    throw new IllegalStateException("Write sequence exceeded the baseline cap");
                }
                byte[] encoded = Integer.toString(next).getBytes(StandardCharsets.UTF_8);
                channel.position(0);
                channel.write(ByteBuffer.wrap(encoded));
                channel.truncate(encoded.length);
                channel.force(true);
                return next;
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Could not allocate a write sequence", ex);
        }
    }

    static void write(Path file, Loaded loaded) {
        StringBuilder body = new StringBuilder();
        body.append("customer=").append(CUSTOMER).append('\n');
        body.append("requestedOrders=").append(loaded.requestedOrders).append('\n');
        body.append("positionsPerOrder=").append(POSITIONS).append('\n');
        body.append("specLinesPerOrder=").append(SPEC_LINES).append('\n');
        body.append("readWarehouseId=").append(loaded.readWarehouseId).append('\n');
        body.append("readCellId=").append(loaded.readCellId).append('\n');
        body.append("writeWarehouseA=").append(loaded.writeWarehouseA).append('\n');
        body.append("writeCellA=").append(loaded.writeCellA).append('\n');
        body.append("writeWarehouseB=").append(loaded.writeWarehouseB).append('\n');
        body.append("writeCellB=").append(loaded.writeCellB).append('\n');
        for (int i = 0; i < loaded.orderNumbers.size(); i++) {
            body.append("order.").append(loaded.orderNumbers.get(i))
                    .append('=').append(loaded.orderIds.get(i)).append('\n');
        }
        try {
            Files.createDirectories(requireParent(file));
            Files.writeString(file, body.toString(), StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new IllegalStateException("Could not write the LOAD-007 catalog", ex);
        }
    }

    static Loaded read(Path file) {
        Path catalog = requireUnder(reportRoot(), file, "Catalog");
        Map<String, String> values = ConcurrencyVerdict.readMap(catalog);
        for (String key : values.keySet()) {
            if (key.toLowerCase(Locale.ROOT).contains("password")) {
                throw new IllegalStateException("Catalog must not carry a secret");
            }
        }
        TreeMap<String, UUID> orders = new TreeMap<>();
        for (Map.Entry<String, String> entry : values.entrySet()) {
            if (entry.getKey().startsWith("order.")) {
                String number = entry.getKey().substring("order.".length());
                orders.put(number, UUID.fromString(entry.getValue()));
            }
        }
        int requested = Integer.parseInt(required(values, "requestedOrders"));
        if (!allowedCount(requested) || orders.size() != requested) {
            throw new IllegalStateException(
                    "Catalog order count does not match the requested baseline");
        }
        if (!CUSTOMER.equals(required(values, "customer"))) {
            throw new IllegalStateException("Catalog customer is not LOAD-007");
        }
        return new Loaded(
                requested,
                UUID.fromString(required(values, "readWarehouseId")),
                UUID.fromString(required(values, "readCellId")),
                UUID.fromString(required(values, "writeWarehouseA")),
                UUID.fromString(required(values, "writeCellA")),
                UUID.fromString(required(values, "writeWarehouseB")),
                UUID.fromString(required(values, "writeCellB")),
                List.copyOf(orders.keySet()),
                List.copyOf(orders.values()));
    }

    private static List<OrderImportSpecificationLine> specificationLines() {
        return List.of(
                line("L7READA", "LOAD-007 material A"),
                line("L7READB", "LOAD-007 material B"),
                line("L7READC", "LOAD-007 material C"));
    }

    private static OrderImportSpecificationLine line(String code, String name) {
        return OrderImportSpecificationLine.of(
                code, name, COLOR, new BigDecimal("1000"), UNIT, BigDecimal.ONE);
    }

    private static int readSequence(FileChannel channel) throws IOException {
        int size = (int) Math.min(channel.size(), 64L);
        if (size == 0) {
            return 0;
        }
        ByteBuffer buffer = ByteBuffer.allocate(size);
        int read = channel.read(buffer);
        if (read <= 0) {
            return 0;
        }
        String text = new String(buffer.array(), 0, read, StandardCharsets.UTF_8).trim();
        if (text.isEmpty()) {
            return 0;
        }
        return Integer.parseInt(text);
    }

    private static void requireActor(String actor) {
        if (!"A".equals(actor) && !"B".equals(actor)) {
            throw new IllegalArgumentException("Actor must be A or B");
        }
    }

    private static void requireSequence(int sequence) {
        if (sequence < 1 || sequence > SEQUENCE_CAP) {
            throw new IllegalArgumentException("Write sequence is out of range");
        }
    }

    private static String required(Map<String, String> values, String key) {
        String value = values.get(key);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Catalog is missing " + key);
        }
        return value;
    }

    record Loaded(
            int requestedOrders,
            UUID readWarehouseId,
            UUID readCellId,
            UUID writeWarehouseA,
            UUID writeCellA,
            UUID writeWarehouseB,
            UUID writeCellB,
            List<String> orderNumbers,
            List<UUID> orderIds) {

        Loaded {
            orderNumbers = List.copyOf(orderNumbers);
            orderIds = List.copyOf(orderIds);
            if (orderNumbers.size() != orderIds.size() || orderNumbers.size() != requestedOrders) {
                throw new IllegalArgumentException(
                        "Catalog orders do not match the requested count");
            }
            if (orderNumbers.isEmpty()) {
                throw new IllegalArgumentException("Catalog has no orders");
            }
        }

    }
}
