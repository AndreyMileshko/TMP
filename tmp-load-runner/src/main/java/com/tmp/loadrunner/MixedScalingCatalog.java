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
import java.util.UUID;
import com.tmp.order.api.imports.OrderImportBatch;
import com.tmp.order.api.imports.OrderImportPosition;
import com.tmp.order.api.imports.OrderImportPreview;
import com.tmp.order.api.imports.OrderImportService;
import com.tmp.order.api.imports.OrderImportSpecificationLine;

/**
 * LOAD-009 mixed-scaling write identifiers, global caps and sequence files.
 */
final class MixedScalingCatalog {

    static final String CUSTOMER = "LOAD-009";
    static final String ORDER_PATTERN = "^L9X[ABCDE][0-9]{6}$";
    static final String ARTICLE_PATTERN = "^L9W[ABCDE][0-9]{6}$";
    static final int ORDER_CAP = 1_500;
    static final int RECEIPT_CAP = 1_500;
    private static final int SEQUENCE_CAP = 1_000_000;

    private MixedScalingCatalog() {
    }

    static Path reportRoot() {
        return BaselineCatalog.loadRoot().resolve("reports").resolve("LOAD-009");
    }

    static String mixedOrderNumber(String actor, int sequence) {
        BaselineCatalog.isSessionActor(actor);
        requireSequence(sequence);
        return "L9X" + actor + String.format(Locale.ROOT, "%06d", sequence);
    }

    static String mixedArticle(String actor, int sequence) {
        BaselineCatalog.isSessionActor(actor);
        requireSequence(sequence);
        return "L9W" + actor + String.format(Locale.ROOT, "%06d", sequence);
    }

    static int allocateOrderSequence(String actor) {
        return allocate(actor, "order", ORDER_CAP);
    }

    static int allocateReceiptSequence(String actor) {
        return allocate(actor, "receipt", RECEIPT_CAP);
    }

    static UUID importOrder(OrderImportService imports, String orderNumber) {
        OrderImportPreview preview = imports.preview(OrderImportBatch.of(
                "MANUAL",
                orderNumber + ".load009",
                "checksum-" + orderNumber,
                orderNumber,
                BaselineCatalog.ORDER_DATE,
                null,
                CUSTOMER,
                List.of(OrderImportPosition.of(
                        "1",
                        "L9-ITEM",
                        "LOAD-009 item",
                        BaselineCatalog.POSITIONS,
                        specificationLines()))));
        if (!preview.canConfirm()) {
            throw new IllegalStateException(
                    "Order import preview cannot be confirmed for " + orderNumber);
        }
        return imports.confirm(preview.preparedPlan().orElseThrow()).orderId().value();
    }

    static int readGlobalCount(String kind) {
        Path file = reportRoot().resolve("global-" + kind + "-count.txt");
        if (!Files.isRegularFile(file)) {
            return 0;
        }
        try (FileChannel channel = FileChannel.open(file, StandardOpenOption.READ)) {
            return readSequence(channel);
        } catch (IOException ex) {
            throw new IllegalStateException("Could not read the mixed scaling counter", ex);
        }
    }

    private static int allocate(String actor, String kind, int cap) {
        if (!BaselineCatalog.isSessionActor(actor)) {
            throw new IllegalArgumentException("Actor must be A, B, C, D or E");
        }
        Path root = reportRoot();
        Path global = root.resolve("global-" + kind + "-count.txt");
        Path perActor = root.resolve("seq-" + kind + "-" + actor + ".txt");
        try {
            Files.createDirectories(BaselineCatalog.requireParent(global));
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

    private static List<OrderImportSpecificationLine> specificationLines() {
        return List.of(
                line("L9READA", "LOAD-009 material A"),
                line("L9READB", "LOAD-009 material B"),
                line("L9READC", "LOAD-009 material C"));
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