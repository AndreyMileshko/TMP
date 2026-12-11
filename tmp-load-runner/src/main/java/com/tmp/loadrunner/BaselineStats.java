package com.tmp.loadrunner;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * Latency, throughput and error classification for one LOAD-007 window.
 * Warmup rows stay out of the measured percentiles.
 */
final class BaselineStats {

    static final int P99_MIN_SAMPLES = 100;
    static final long POSTGRES_RAM_LIMIT_BYTES = 1_073_741_824L;
    static final long FIVE_USER_RAM_BYTES = 700L * 1024L * 1024L;
    static final long FIVE_USER_HOST_FREE_BYTES = 2L * 1024L * 1024L * 1024L;
    static final double FIVE_USER_P95_RATIO = 2.5d;
    static final double FIVE_USER_ERROR_RATE = 0.01d;

    private BaselineStats() {
    }

    static String classify(String className, String message) {
        String blob = ((className == null ? "" : className) + " "
                + (message == null ? "" : message)).toLowerCase(Locale.ROOT);
        if (containsAny(blob, "accessdenied", "authorization", "permission", "forbidden")) {
            return "PERMISSION";
        }
        if (containsAny(blob, "conflict", "optimistic", "duplicate", "alreadyexists",
                "alreadylaunched", "dataintegrity")) {
            return "CONFLICT";
        }
        if (containsAny(blob, "timeout", "timedout", "connection", "socket", "pool",
                "sqlexception", "outofmemory", "resource")) {
            return "RESOURCE";
        }
        return "OTHER";
    }

    static long percentile(long[] sortedAscending, double fraction) {
        if (sortedAscending.length == 0) {
            return -1L;
        }
        int index = (int) Math.ceil(fraction * sortedAscending.length) - 1;
        if (index < 0) {
            index = 0;
        }
        if (index >= sortedAscending.length) {
            index = sortedAscending.length - 1;
        }
        return sortedAscending[index];
    }

    static String fiveUserAdvice(
            double p95Ratio,
            double errorRate,
            long postgresRamPeakBytes,
            long hostFreeMinBytes,
            boolean bothUserCountsMeasured) {
        if (!bothUserCountsMeasured || !Double.isFinite(p95Ratio) || p95Ratio <= 0.0d
                || !Double.isFinite(errorRate)) {
            return "INCONCLUSIVE";
        }
        if (errorRate > FIVE_USER_ERROR_RATE
                || postgresRamPeakBytes > FIVE_USER_RAM_BYTES
                || hostFreeMinBytes < FIVE_USER_HOST_FREE_BYTES
                || p95Ratio > FIVE_USER_P95_RATIO) {
            return "NOT_RECOMMENDED";
        }
        return "HEADROOM_EXISTS_NOT_RUN";
    }

    static List<Sample> parse(List<String> lines) {
        List<Sample> samples = new ArrayList<>();
        for (String raw : lines) {
            String line = stripBom(raw).trim();
            if (line.isEmpty()) {
                continue;
            }
            if (line.toLowerCase(Locale.ROOT).contains("password=")) {
                throw new IllegalStateException("Sample file carries a secret");
            }
            samples.add(Sample.parse(line));
        }
        return samples;
    }

    static String render(List<Sample> samples) {
        List<Sample> measured = new ArrayList<>();
        int warmup = 0;
        String profile = "";
        for (Sample sample : samples) {
            if (!profile.isEmpty() && !profile.equals(sample.profile)) {
                throw new IllegalStateException("Sample files mix profiles");
            }
            profile = sample.profile;
            if ("warmup".equals(sample.phase)) {
                warmup++;
            } else if ("measure".equals(sample.phase)) {
                measured.add(sample);
            } else {
                throw new IllegalStateException("Unexpected sample phase");
            }
        }
        StringBuilder report = new StringBuilder();
        report.append("profile=").append(profile.isEmpty() ? "NONE" : profile).append('\n');
        report.append("users=").append(distinctUsers(measured).size()).append('\n');
        report.append("measuredCalls=").append(measured.size()).append('\n');
        report.append("warmupCalls=").append(warmup).append('\n');
        int errors = countErrors(measured);
        report.append("errors=").append(errors).append('\n');
        report.append("errorRate=")
                .append(format(measured.isEmpty() ? 0.0d : (double) errors / measured.size()))
                .append('\n');
        long spanMs = spanMillis(measured);
        report.append("spanMs=").append(spanMs).append('\n');
        report.append("throughputPerSec=")
                .append(format(perSecond(measured.size(), spanMs)))
                .append('\n');
        appendLatency(report, "success", successes(measured));
        appendCategories(report, measured);
        for (String user : distinctUsers(measured)) {
            List<Sample> own = filterUser(measured, user);
            long userSpan = spanMillis(own);
            report.append("user.").append(user).append(".calls=").append(own.size()).append('\n');
            report.append("user.").append(user).append(".errors=")
                    .append(countErrors(own)).append('\n');
            report.append("user.").append(user).append(".spanMs=").append(userSpan).append('\n');
            report.append("user.").append(user).append(".throughputPerSec=")
                    .append(format(perSecond(own.size(), userSpan))).append('\n');
            appendLatency(report, "user." + user, successes(own));
        }
        for (String operation : operationNames(measured)) {
            List<Sample> own = filterOperation(measured, operation);
            String prefix = "op." + operation;
            report.append(prefix).append(".calls=").append(own.size()).append('\n');
            report.append(prefix).append(".errors=").append(countErrors(own)).append('\n');
            report.append(prefix).append(".throughputPerSec=")
                    .append(format(perSecond(own.size(), spanMs)))
                    .append('\n');
            appendLatency(report, prefix, successes(own));
        }
        appendReadWriteSplit(report, measured, spanMs);
        return report.toString();
    }

    private static boolean isWriteOperation(String operation) {
        return "create_order".equals(operation) || "receipt".equals(operation);
    }

    private static void appendReadWriteSplit(
            StringBuilder report, List<Sample> measured, long spanMs) {
        List<Sample> read = new ArrayList<>();
        List<Sample> write = new ArrayList<>();
        for (Sample sample : measured) {
            if (isWriteOperation(sample.operation)) {
                write.add(sample);
            } else {
                read.add(sample);
            }
        }
        report.append("read.calls=").append(read.size()).append('\n');
        report.append("read.errors=").append(countErrors(read)).append('\n');
        report.append("read.throughputPerSec=")
                .append(format(perSecond(read.size(), spanMs)))
                .append('\n');
        appendLatency(report, "read", successes(read));
        report.append("write.calls=").append(write.size()).append('\n');
        report.append("write.errors=").append(countErrors(write)).append('\n');
        report.append("write.throughputPerSec=")
                .append(format(perSecond(write.size(), spanMs)))
                .append('\n');
        appendLatency(report, "write", successes(write));
        int total = measured.size();
        if (total > 0) {
            report.append("readShare=")
                    .append(format((double) read.size() / total))
                    .append('\n');
            report.append("writeShare=")
                    .append(format((double) write.size() / total))
                    .append('\n');
        }
    }

    static String renderFiles(String[] paths) {
        if (paths.length < 1 || paths.length > 5) {
            throw new IllegalStateException("Summarize between one and five sample files");
        }
        List<Sample> samples = new ArrayList<>();
        for (String raw : paths) {
            Path file = Path.of(raw).toAbsolutePath().normalize();
            if (!BaselineCatalog.isAllowedReportPath(file) || !Files.isRegularFile(file)) {
                throw new IllegalStateException("Sample file is outside TMP load reports");
            }
            Path fileName = file.getFileName();
            if (fileName == null) {
                throw new IllegalStateException("Sample file has no name");
            }
            String name = fileName.toString();
            if (!name.matches("samples-[A-E]\\.txt")) {
                throw new IllegalStateException("Unexpected sample file name");
            }
            try {
                samples.addAll(parse(Files.readAllLines(file, StandardCharsets.UTF_8)));
            } catch (IOException ex) {
                throw new IllegalStateException("Could not read " + name, ex);
            }
        }
        return render(samples);
    }

    private static void appendLatency(
            StringBuilder report, String prefix, List<Sample> successful) {
        long[] durations = durations(successful);
        Arrays.sort(durations);
        report.append(prefix).append(".p50Ns=")
                .append(formatNanos(percentile(durations, 0.50d))).append('\n');
        report.append(prefix).append(".p95Ns=")
                .append(formatNanos(percentile(durations, 0.95d))).append('\n');
        long p99 = durations.length >= P99_MIN_SAMPLES ? percentile(durations, 0.99d) : -1L;
        report.append(prefix).append(".p99Ns=").append(formatNanos(p99)).append('\n');
        long min = durations.length == 0 ? -1L : durations[0];
        long max = durations.length == 0 ? -1L : durations[durations.length - 1];
        report.append(prefix).append(".minNs=").append(formatNanos(min)).append('\n');
        report.append(prefix).append(".maxNs=").append(formatNanos(max)).append('\n');
    }

    private static void appendCategories(StringBuilder report, List<Sample> measured) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        counts.put("PERMISSION", 0);
        counts.put("CONFLICT", 0);
        counts.put("RESOURCE", 0);
        counts.put("OTHER", 0);
        for (Sample sample : measured) {
            if (!sample.success) {
                counts.merge(sample.category, 1, Integer::sum);
            }
        }
        for (Map.Entry<String, Integer> entry : counts.entrySet()) {
            report.append("category.").append(entry.getKey()).append('=')
                    .append(entry.getValue()).append('\n');
        }
    }

    private static List<String> distinctUsers(List<Sample> samples) {
        Map<String, Boolean> users = new TreeMap<>();
        for (Sample sample : samples) {
            users.put(sample.user, Boolean.TRUE);
        }
        return List.copyOf(users.keySet());
    }

    private static List<String> operationNames(List<Sample> samples) {
        Map<String, Boolean> names = new TreeMap<>();
        for (Sample sample : samples) {
            names.put(sample.operation, Boolean.TRUE);
        }
        return List.copyOf(names.keySet());
    }

    private static List<Sample> filterUser(List<Sample> samples, String user) {
        List<Sample> own = new ArrayList<>();
        for (Sample sample : samples) {
            if (user.equals(sample.user)) {
                own.add(sample);
            }
        }
        return own;
    }

    private static List<Sample> filterOperation(List<Sample> samples, String operation) {
        List<Sample> own = new ArrayList<>();
        for (Sample sample : samples) {
            if (operation.equals(sample.operation)) {
                own.add(sample);
            }
        }
        return own;
    }

    private static List<Sample> successes(List<Sample> samples) {
        List<Sample> ok = new ArrayList<>();
        for (Sample sample : samples) {
            if (sample.success) {
                ok.add(sample);
            }
        }
        return ok;
    }

    private static int countErrors(List<Sample> samples) {
        int errors = 0;
        for (Sample sample : samples) {
            if (!sample.success) {
                errors++;
            }
        }
        return errors;
    }

    private static long[] durations(List<Sample> samples) {
        long[] values = new long[samples.size()];
        for (int i = 0; i < samples.size(); i++) {
            values[i] = samples.get(i).durationNs;
        }
        return values;
    }

    private static long spanMillis(List<Sample> samples) {
        if (samples.isEmpty()) {
            return 0L;
        }
        long start = Long.MAX_VALUE;
        long end = Long.MIN_VALUE;
        for (Sample sample : samples) {
            if (sample.wallMs < start) {
                start = sample.wallMs;
            }
            long finished = sample.wallMs + sample.durationNs / 1_000_000L;
            if (finished > end) {
                end = finished;
            }
        }
        long span = end - start;
        return span < 0L ? 0L : span;
    }

    private static double perSecond(int calls, long spanMs) {
        if (calls == 0 || spanMs <= 0L) {
            return 0.0d;
        }
        return calls / (spanMs / 1000.0d);
    }

    private static String format(double value) {
        return String.format(Locale.ROOT, "%.4f", value);
    }

    private static String formatNanos(long value) {
        return value < 0L ? "n/a" : Long.toString(value);
    }

    private static boolean containsAny(String blob, String... tokens) {
        for (String token : tokens) {
            if (blob.contains(token)) {
                return true;
            }
        }
        return false;
    }

    private static String stripBom(String value) {
        if (value != null && value.startsWith("\uFEFF")) {
            return value.substring(1);
        }
        return value == null ? "" : value;
    }

    record Sample(
            String profile,
            String phase,
            String user,
            String operation,
            long wallMs,
            long durationNs,
            boolean success,
            String errorClass,
            String category) {

        private static Sample parse(String line) {
            Map<String, String> values = new LinkedHashMap<>();
            for (String part : line.split(" ")) {
                int split = part.indexOf('=');
                if (split < 1) {
                    throw new IllegalStateException("Malformed sample");
                }
                values.put(part.substring(0, split), part.substring(split + 1));
            }
            String profile = required(values, "profile");
            String phase = required(values, "phase");
            String user = required(values, "user");
            String operation = required(values, "op");
            if (!profile.matches("READ|MIXED") || !user.matches("[A-E]")
                    || !operation.matches("[a-z_]+")) {
                throw new IllegalStateException("Unexpected sample identity");
            }
            return new Sample(
                    profile,
                    phase,
                    user,
                    operation,
                    Long.parseLong(required(values, "wallMs")),
                    Long.parseLong(required(values, "durationNs")),
                    Boolean.parseBoolean(required(values, "success")),
                    required(values, "error"),
                    required(values, "category"));
        }

        private static String required(Map<String, String> values, String key) {
            String value = values.get(key);
            if (value == null || value.isBlank()) {
                throw new IllegalStateException("Sample is missing " + key);
            }
            return value;
        }
    }
}
