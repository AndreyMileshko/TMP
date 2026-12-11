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
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import com.tmp.order.api.imports.OrderImportBatch;
import com.tmp.order.api.imports.OrderImportPosition;
import com.tmp.order.api.imports.OrderImportPreview;
import com.tmp.order.api.imports.OrderImportService;
import com.tmp.order.api.imports.OrderImportSpecificationLine;

/**
 * Mixed-scaling write identifiers, per-track caps and sequence files.
 * LOAD-009 and LOAD-010 counters stay in separate report directories.
 */
final class MixedScalingCatalog {

    static final String CUSTOMER = Track.LOAD_009.id();
    static final String ORDER_PATTERN = Track.LOAD_009.orderPattern();
    static final String ARTICLE_PATTERN = Track.LOAD_009.articlePattern();
    static final int ORDER_CAP = Track.LOAD_009.orderCap();
    static final int RECEIPT_CAP = Track.LOAD_009.receiptCap();
    private static final int SEQUENCE_CAP = 1_000_000;

    private MixedScalingCatalog() {
    }

    static Path reportRoot() {
        return Track.LOAD_009.reportRoot();
    }

    static boolean isMixedTrack(String writeTrack) {
        return Track.tryParse(writeTrack) != null;
    }

    static Track trackOf(String writeTrack) {
        Track track = Track.tryParse(writeTrack);
        if (track == null) {
            throw new IllegalArgumentException("Unsupported mixed writeTrack");
        }
        return track;
    }

    static String mixedOrderNumber(String actor, int sequence) {
        return mixedOrderNumber(Track.LOAD_009, actor, sequence);
    }

    static String mixedOrderNumber(Track track, String actor, int sequence) {
        BaselineCatalog.isSessionActor(actor);
        requireSequence(sequence);
        return track.orderPrefix() + actor + String.format(Locale.ROOT, "%06d", sequence);
    }

    static String mixedArticle(String actor, int sequence) {
        return mixedArticle(Track.LOAD_009, actor, sequence);
    }

    static String mixedArticle(Track track, String actor, int sequence) {
        BaselineCatalog.isSessionActor(actor);
        requireSequence(sequence);
        return track.articlePrefix() + actor + String.format(Locale.ROOT, "%06d", sequence);
    }

    static int allocateOrderSequence(String actor) {
        return allocateOrderSequence(Track.LOAD_009, actor);
    }

    static int allocateOrderSequence(Track track, String actor) {
        return allocate(track, actor, "order", track.orderCap(), null);
    }

    static int allocateOrderSequence(Track track, String actor, WriteScope scope) {
        int cap = scope == null ? track.orderCap() : scope.orderCap();
        return allocate(track, actor, "order", cap, scope);
    }

    static int allocateReceiptSequence(String actor) {
        return allocateReceiptSequence(Track.LOAD_009, actor);
    }

    static int allocateReceiptSequence(Track track, String actor) {
        return allocate(track, actor, "receipt", track.receiptCap(), null);
    }

    static int allocateReceiptSequence(Track track, String actor, WriteScope scope) {
        int cap = scope == null ? track.receiptCap() : scope.receiptCap();
        return allocate(track, actor, "receipt", cap, scope);
    }

    static UUID importOrder(OrderImportService imports, String orderNumber) {
        return importOrder(Track.LOAD_009, imports, orderNumber);
    }

    static UUID importOrder(Track track, OrderImportService imports, String orderNumber) {
        OrderImportPreview preview = imports.preview(OrderImportBatch.of(
                "MANUAL",
                orderNumber + track.importSuffix(),
                "checksum-" + orderNumber,
                orderNumber,
                BaselineCatalog.ORDER_DATE,
                null,
                track.id(),
                List.of(OrderImportPosition.of(
                        "1",
                        track.itemCode(),
                        track.id() + " item",
                        BaselineCatalog.POSITIONS,
                        specificationLines(track)))));
        if (!preview.canConfirm()) {
            throw new IllegalStateException(
                    "Order import preview cannot be confirmed for " + orderNumber);
        }
        return imports.confirm(preview.preparedPlan().orElseThrow()).orderId().value();
    }

    static int readGlobalCount(String kind) {
        return readGlobalCount(Track.LOAD_009, kind);
    }

    static int readGlobalCount(Track track, String kind) {
        Path file = track.reportRoot().resolve("global-" + kind + "-count.txt");
        if (!Files.isRegularFile(file)) {
            return 0;
        }
        try (FileChannel channel = FileChannel.open(file, StandardOpenOption.READ)) {
            return readSequence(channel);
        } catch (IOException ex) {
            throw new IllegalStateException("Could not read the mixed scaling counter", ex);
        }
    }

    private static int allocate(Track track, String actor, String kind, int cap, WriteScope scope) {
        if (!BaselineCatalog.isSessionActor(actor)) {
            throw new IllegalArgumentException("Actor must be A through T");
        }
        Path counterRoot = scope == null || scope.counterRoot() == null
                ? track.reportRoot()
                : scope.counterRoot();
        Path sequenceRoot = scope == null || scope.sequenceRoot() == null
                ? counterRoot
                : scope.sequenceRoot();
        Path global = counterRoot.resolve("global-" + kind + "-count.txt");
        Path perActor = sequenceRoot.resolve("seq-" + kind + "-" + actor + ".txt");
        try {
            Files.createDirectories(BaselineCatalog.requireParent(global));
            if (scope != null && scope.budgetRoot() != null) {
                bumpBudget(scope.budgetRoot(), kind, scope.budgetCap(kind));
            }
            try (FileChannel globalChannel = FileChannel.open(
                    global,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.READ,
                    StandardOpenOption.WRITE);
                    FileLock globalLock = globalChannel.lock()) {
                int globalCurrent = readSequence(globalChannel);
                if (globalCurrent >= cap) {
                    throw new MixedScalingCapException(kind, cap);
                }
                int globalNext = globalCurrent + 1;
                writeSequence(globalChannel, globalNext);
                try (FileChannel actorChannel = FileChannel.open(
                        perActor,
                        StandardOpenOption.CREATE,
                        StandardOpenOption.READ,
                        StandardOpenOption.WRITE);
                        FileLock actorLock = actorChannel.lock()) {
                    int actorCurrent = readSequence(actorChannel);
                    int actorNext = actorCurrent + 1;
                    if (actorNext > SEQUENCE_CAP) {
                        throw new IllegalStateException("Per-actor sequence exceeded the cap");
                    }
                    writeSequence(actorChannel, actorNext);
                    return actorNext;
                }
            }
        } catch (MixedScalingCapException ex) {
            throw ex;
        } catch (IOException ex) {
            throw new IllegalStateException("Could not allocate a mixed scaling sequence", ex);
        }
    }

    private static void bumpBudget(Path budgetRoot, String kind, int budgetCap) throws IOException {
        Path budget = budgetRoot.resolve("global-" + kind + "-count.txt");
        Files.createDirectories(BaselineCatalog.requireParent(budget));
        try (FileChannel channel = FileChannel.open(
                budget,
                StandardOpenOption.CREATE,
                StandardOpenOption.READ,
                StandardOpenOption.WRITE);
                FileLock lock = channel.lock()) {
            int current = readSequence(channel);
            if (current >= budgetCap) {
                throw new MixedScalingCapException(kind, budgetCap);
            }
            writeSequence(channel, current + 1);
        }
    }

    static WriteScope readWriteScope(Path scopeFile) {
        if (scopeFile == null || !Files.isRegularFile(scopeFile)) {
            return null;
        }
        Path file = BaselineCatalog.requireUnder(
                BaselineCatalog.reportsRoot(), scopeFile, "Write scope");
        Map<String, String> values = ConcurrencyVerdict.readMap(file);
        return writeScope(
                Path.of(required(values, "counterRoot")),
                Path.of(required(values, "sequenceRoot")),
                Path.of(required(values, "budgetRoot")),
                Integer.parseInt(required(values, "scopeOrderCap")),
                Integer.parseInt(required(values, "scopeReceiptCap")),
                Integer.parseInt(required(values, "budgetOrderCap")),
                Integer.parseInt(required(values, "budgetReceiptCap")));
    }

    private static String required(Map<String, String> values, String key) {
        String value = values.get(key);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Write scope is missing " + key);
        }
        return value.trim();
    }

    static WriteScope writeScope(
            Path counterRoot,
            Path sequenceRoot,
            Path budgetRoot,
            int scopeOrderCap,
            int scopeReceiptCap,
            int budgetOrderCap,
            int budgetReceiptCap) {
        return new WriteScope(
                counterRoot,
                sequenceRoot,
                budgetRoot,
                scopeOrderCap,
                scopeReceiptCap,
                budgetOrderCap,
                budgetReceiptCap);
    }

    record WriteScope(
            Path counterRoot,
            Path sequenceRoot,
            Path budgetRoot,
            int orderCap,
            int receiptCap,
            int budgetOrderCap,
            int budgetReceiptCap) {

        int budgetCap(String kind) {
            return "receipt".equals(kind) ? budgetReceiptCap : budgetOrderCap;
        }
    }

    private static List<OrderImportSpecificationLine> specificationLines(Track track) {
        return List.of(
                line(track.specCode("A"), track.id() + " material A"),
                line(track.specCode("B"), track.id() + " material B"),
                line(track.specCode("C"), track.id() + " material C"));
    }

    private static OrderImportSpecificationLine line(String code, String name) {
        return OrderImportSpecificationLine.of(
                code,
                name,
                BaselineCatalog.COLOR,
                new BigDecimal("1000"),
                BaselineCatalog.UNIT,
                BigDecimal.ONE);
    }

    private static void writeSequence(FileChannel channel, int value) throws IOException {
        byte[] encoded = Integer.toString(value).getBytes(StandardCharsets.UTF_8);
        channel.position(0);
        channel.write(ByteBuffer.wrap(encoded));
        channel.truncate(encoded.length);
        channel.force(true);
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

    private static void requireSequence(int sequence) {
        if (sequence < 1 || sequence > SEQUENCE_CAP) {
            throw new IllegalArgumentException("Write sequence is out of range");
        }
    }

    enum Track {
        LOAD_009("LOAD-009", "L9X", "L9W", "L9", "l9", 1_500, 1_500),
        LOAD_010("LOAD-010", "L10X", "L10W", "L10", "l10", 3_000, 3_000),
        LOAD_011(
                "LOAD-011",
                "L11X",
                "L11W",
                "L11",
                "l11",
                8_000,
                8_000,
                "[A-T]");

        private final String actorClass;

        private final String id;
        private final String orderPrefix;
        private final String articlePrefix;
        private final String token;
        private final String factPrefix;
        private final int orderCap;
        private final int receiptCap;

        Track(
                String id,
                String orderPrefix,
                String articlePrefix,
                String token,
                String factPrefix,
                int orderCap,
                int receiptCap) {
            this(id, orderPrefix, articlePrefix, token, factPrefix, orderCap, receiptCap, "[ABCDE]");
        }

        Track(
                String id,
                String orderPrefix,
                String articlePrefix,
                String token,
                String factPrefix,
                int orderCap,
                int receiptCap,
                String actorClass) {
            this.id = id;
            this.orderPrefix = orderPrefix;
            this.articlePrefix = articlePrefix;
            this.token = token;
            this.factPrefix = factPrefix;
            this.orderCap = orderCap;
            this.receiptCap = receiptCap;
            this.actorClass = actorClass;
        }

        static Track tryParse(String writeTrack) {
            if ("LOAD-009".equals(writeTrack)) {
                return LOAD_009;
            }
            if ("LOAD-010".equals(writeTrack)) {
                return LOAD_010;
            }
            if ("LOAD-011".equals(writeTrack)) {
                return LOAD_011;
            }
            return null;
        }

        String id() {
            return id;
        }

        String orderPrefix() {
            return orderPrefix;
        }

        String articlePrefix() {
            return articlePrefix;
        }

        String factPrefix() {
            return factPrefix;
        }

        int orderCap() {
            return orderCap;
        }

        int receiptCap() {
            return receiptCap;
        }

        String orderPattern() {
            return "^" + orderPrefix + actorClass + "[0-9]{6}$";
        }

        String articlePattern() {
            return "^" + articlePrefix + actorClass + "[0-9]{6}$";
        }

        String itemCode() {
            return token + "-ITEM";
        }

        String specCode(String suffix) {
            return token + "READ" + suffix;
        }

        String importSuffix() {
            if (this == LOAD_009) {
                return ".load009";
            }
            if (this == LOAD_010) {
                return ".load010";
            }
            return ".load011";
        }

        Path reportRoot() {
            return BaselineCatalog.loadRoot().resolve("reports").resolve(id);
        }

        Path secretRoot() {
            if (this == LOAD_009) {
                return BaselineCatalog.secretRoot();
            }
            return BaselineCatalog.secretsRoot().resolve(id);
        }

        int maxActors() {
            return "[A-T]".equals(actorClass) ? 20 : 5;
        }
    }

    static final class MixedScalingCapException extends RuntimeException {
        private static final long serialVersionUID = 1L;
        private final String kind;
        private final int cap;

        private MixedScalingCapException(String kind, int cap) {
            super("MIXED_SCALING_CAP kind=" + kind + " cap=" + cap);
            this.kind = kind;
            this.cap = cap;
        }

        String kind() {
            return kind;
        }

        int cap() {
            return cap;
        }
    }
}
