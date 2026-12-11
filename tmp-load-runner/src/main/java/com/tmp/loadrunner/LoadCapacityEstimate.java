package com.tmp.loadrunner;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Turns one measured runner profile into a conservative process ceiling.
 * Heap, working set, and private bytes are never added together.
 * The RAM bound uses peak working set only.
 */
final class LoadCapacityEstimate {

    static final long SAFETY_RESERVE_BYTES = 2_560L * 1024L * 1024L;
    private static final int[] LEVELS = {2, 5, 10, 20, 30};
    private static final int MAX_RECOMMENDED = 5;
    private static final long MIN_PG_DELTA_BYTES = 1_048_576L;
    private static final String[] REQUIRED = {
        "peak_working_set_bytes",
        "available_physical_bytes",
        "total_physical_bytes",
        "cursor_working_set_bytes",
        "docker_host_working_set_bytes",
        "postgres_idle_bytes",
        "postgres_with_runner_bytes",
        "postgres_limit_bytes",
        "max_connections",
        "superuser_reserved_connections",
        "hikari_max_pool",
        "order_rows"
    };

    private LoadCapacityEstimate() {
    }

    static String report(Path path) {
        Inputs inputs = Inputs.parse(read(path));
        return format(assess(inputs), inputs);
    }

    static Assessment assess(Inputs inputs) {
        long usable = Math.max(0L, inputs.availablePhysicalBytes - SAFETY_RESERVE_BYTES);
        long ramUpper = usable / inputs.peakWorkingSetBytes;
        long connectionBudget = inputs.maxConnections - inputs.superuserReservedConnections;
        long connectionUpper = connectionBudget / inputs.hikariMaxPool;
        Long postgresUpper = postgresUpper(inputs);
        long processUpper = Math.min(ramUpper, connectionUpper);
        if (postgresUpper != null) {
            processUpper = Math.min(processUpper, postgresUpper);
        }
        Map<Integer, String> levels = new LinkedHashMap<>();
        int recommended = 0;
        for (int level : LEVELS) {
            String fit = fit(level, inputs, usable, ramUpper, connectionUpper, connectionBudget,
                    postgresUpper);
            levels.put(level, fit);
            if ("COMFORTABLE".equals(fit) && level <= MAX_RECOMMENDED) {
                recommended = level;
            }
        }
        return new Assessment(usable, ramUpper, connectionUpper, postgresUpper, processUpper,
                levels, recommended, inputs.orderRows == 0L);
    }

    private static Long postgresUpper(Inputs inputs) {
        if (inputs.postgresIdleBytes < 0L || inputs.postgresWithRunnerBytes < 0L) {
            return null;
        }
        long delta = inputs.postgresWithRunnerBytes - inputs.postgresIdleBytes;
        if (delta < MIN_PG_DELTA_BYTES) {
            return null;
        }
        long headroom = inputs.postgresLimitBytes - inputs.postgresIdleBytes;
        if (headroom <= 0L) {
            return 0L;
        }
        return headroom / delta;
    }

    private static String fit(
            int level,
            Inputs inputs,
            long usable,
            long ramUpper,
            long connectionUpper,
            long connectionBudget,
            Long postgresUpper) {
        boolean withinHardLimit = level <= ramUpper
                && level <= connectionUpper
                && (postgresUpper == null || level <= postgresUpper);
        if (!withinHardLimit) {
            return "OUT";
        }
        long ramBudget = (usable * 70L) / 100L;
        boolean ramComfort = level <= ramBudget / inputs.peakWorkingSetBytes;
        boolean connectionComfort = (long) level * inputs.hikariMaxPool <= connectionBudget / 2L;
        boolean postgresComfort = postgresUpper == null || level <= (postgresUpper * 70L) / 100L;
        if (ramComfort && connectionComfort && postgresComfort) {
            return "COMFORTABLE";
        }
        return "FITS";
    }

    private static String format(Assessment assessment, Inputs inputs) {
        StringBuilder text = new StringBuilder();
        text.append("USABLE_BYTES=").append(assessment.usableBytes).append('\n');
        text.append("SAFETY_RESERVE_BYTES=").append(SAFETY_RESERVE_BYTES).append('\n');
        text.append("RAM_UPPER=").append(assessment.ramUpper).append('\n');
        text.append("CONN_UPPER=").append(assessment.connectionUpper).append('\n');
        text.append("PG_RAM_UPPER=");
        text.append(assessment.postgresUpper == null ? "UNKNOWN" : assessment.postgresUpper);
        text.append('\n');
        text.append("PROCESS_UPPER=").append(assessment.processUpper).append('\n');
        for (Map.Entry<Integer, String> level : assessment.levels.entrySet()) {
            text.append("LEVEL_").append(level.getKey()).append('=').append(level.getValue());
            text.append('\n');
        }
        text.append("RECOMMENDED=").append(assessment.recommended).append('\n');
        text.append("BASELINE_CONTEXT=").append(assessment.baselineContext).append('\n');
        text.append("TOTAL_PHYSICAL_BYTES=").append(inputs.totalPhysicalBytes).append('\n');
        text.append("CURSOR_WORKING_SET_BYTES=").append(inputs.cursorWorkingSetBytes);
        text.append('\n');
        text.append("DOCKER_HOST_WORKING_SET_BYTES=").append(inputs.dockerHostWorkingSetBytes);
        text.append('\n');
        text.append("NOTE=RAM bound uses peak working set only. ")
                .append("Heap, working set, and private bytes are not added together.\n");
        return text.toString();
    }

    private static Map<String, Long> read(Path path) {
        String text;
        try {
            text = Files.readString(path, StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new UncheckedIOException("Could not read capacity profile", ex);
        }
        if (text.startsWith("\uFEFF")) {
            text = text.substring(1);
        }
        Map<String, Long> values = new LinkedHashMap<>();
        for (String raw : text.split("\\R")) {
            String line = raw.trim();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            int split = line.indexOf('=');
            if (split < 1) {
                throw new IllegalArgumentException("Capacity profile has a line without a key");
            }
            values.put(line.substring(0, split).trim(), parseLong(line.substring(split + 1).trim()));
        }
        for (String key : REQUIRED) {
            if (!values.containsKey(key)) {
                throw new IllegalArgumentException("Capacity profile is missing " + key);
            }
        }
        return values;
    }

    private static long parseLong(String raw) {
        try {
            return Long.parseLong(raw);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Capacity profile has a non-numeric value", ex);
        }
    }

    static final class Inputs {
        final long peakWorkingSetBytes;
        final long availablePhysicalBytes;
        final long totalPhysicalBytes;
        final long cursorWorkingSetBytes;
        final long dockerHostWorkingSetBytes;
        final long postgresIdleBytes;
        final long postgresWithRunnerBytes;
        final long postgresLimitBytes;
        final long maxConnections;
        final long superuserReservedConnections;
        final long hikariMaxPool;
        final long orderRows;

        private Inputs(
                long peakWorkingSetBytes,
                long availablePhysicalBytes,
                long totalPhysicalBytes,
                long cursorWorkingSetBytes,
                long dockerHostWorkingSetBytes,
                long postgresIdleBytes,
                long postgresWithRunnerBytes,
                long postgresLimitBytes,
                long maxConnections,
                long superuserReservedConnections,
                long hikariMaxPool,
                long orderRows) {
            this.peakWorkingSetBytes = peakWorkingSetBytes;
            this.availablePhysicalBytes = availablePhysicalBytes;
            this.totalPhysicalBytes = totalPhysicalBytes;
            this.cursorWorkingSetBytes = cursorWorkingSetBytes;
            this.dockerHostWorkingSetBytes = dockerHostWorkingSetBytes;
            this.postgresIdleBytes = postgresIdleBytes;
            this.postgresWithRunnerBytes = postgresWithRunnerBytes;
            this.postgresLimitBytes = postgresLimitBytes;
            this.maxConnections = maxConnections;
            this.superuserReservedConnections = superuserReservedConnections;
            this.hikariMaxPool = hikariMaxPool;
            this.orderRows = orderRows;
        }

        static Inputs parse(Map<String, Long> values) {
            Inputs inputs = new Inputs(
                    values.get("peak_working_set_bytes"),
                    values.get("available_physical_bytes"),
                    values.get("total_physical_bytes"),
                    values.get("cursor_working_set_bytes"),
                    values.get("docker_host_working_set_bytes"),
                    values.get("postgres_idle_bytes"),
                    values.get("postgres_with_runner_bytes"),
                    values.get("postgres_limit_bytes"),
                    values.get("max_connections"),
                    values.get("superuser_reserved_connections"),
                    values.get("hikari_max_pool"),
                    values.get("order_rows"));
            inputs.validate();
            return inputs;
        }

        private void validate() {
            requirePositive(peakWorkingSetBytes, "peak_working_set_bytes");
            requireNonNegative(availablePhysicalBytes, "available_physical_bytes");
            requirePositive(totalPhysicalBytes, "total_physical_bytes");
            requireNonNegative(cursorWorkingSetBytes, "cursor_working_set_bytes");
            requireNonNegative(dockerHostWorkingSetBytes, "docker_host_working_set_bytes");
            requireKnownOrMissing(postgresIdleBytes, "postgres_idle_bytes");
            requireKnownOrMissing(postgresWithRunnerBytes, "postgres_with_runner_bytes");
            requirePositive(postgresLimitBytes, "postgres_limit_bytes");
            requirePositive(maxConnections, "max_connections");
            requireNonNegative(superuserReservedConnections, "superuser_reserved_connections");
            if (superuserReservedConnections >= maxConnections) {
                throw new IllegalArgumentException("Reserved connections leave no application budget");
            }
            requirePositive(hikariMaxPool, "hikari_max_pool");
            requireNonNegative(orderRows, "order_rows");
        }

        private static void requirePositive(long value, String name) {
            if (value <= 0L) {
                throw new IllegalArgumentException(name + " must be positive");
            }
        }

        private static void requireNonNegative(long value, String name) {
            if (value < 0L) {
                throw new IllegalArgumentException(name + " must not be negative");
            }
        }

        private static void requireKnownOrMissing(long value, String name) {
            if (value < -1L) {
                throw new IllegalArgumentException(name + " must be -1 or a measured size");
            }
        }
    }

    static final class Assessment {
        final long usableBytes;
        final long ramUpper;
        final long connectionUpper;
        final Long postgresUpper;
        final long processUpper;
        final Map<Integer, String> levels;
        final int recommended;
        final boolean baselineContext;

        Assessment(
                long usableBytes,
                long ramUpper,
                long connectionUpper,
                Long postgresUpper,
                long processUpper,
                Map<Integer, String> levels,
                int recommended,
                boolean baselineContext) {
            this.usableBytes = usableBytes;
            this.ramUpper = ramUpper;
            this.connectionUpper = connectionUpper;
            this.postgresUpper = postgresUpper;
            this.processUpper = processUpper;
            this.levels = levels;
            this.recommended = recommended;
            this.baselineContext = baselineContext;
        }
    }
}
