package com.tmp.loadrunner;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LoadCapacityEstimateTest {

    @TempDir
    Path tempDir;

    @Test
    void recommendsFiveWhenHeadroomCoversFiveButNotTheUnmeasuredJump() {
        LoadCapacityEstimate.Assessment assessment = LoadCapacityEstimate.assess(sample(
                300L * 1024L * 1024L,
                10L * 1024L * 1024L * 1024L,
                -1L,
                -1L,
                100L,
                3L,
                2L,
                0L));

        assertEquals("COMFORTABLE", assessment.levels.get(2));
        assertEquals("COMFORTABLE", assessment.levels.get(5));
        assertEquals("COMFORTABLE", assessment.levels.get(10));
        assertEquals("FITS", assessment.levels.get(20));
        assertEquals(5, assessment.recommended);
        assertTrue(assessment.baselineContext);
        assertNull(assessment.postgresUpper);
    }

    @Test
    void connectionComfortKeepsFiveOutOfTheRecommendation() {
        LoadCapacityEstimate.Assessment assessment = LoadCapacityEstimate.assess(sample(
                50L * 1024L * 1024L,
                10L * 1024L * 1024L * 1024L,
                -1L,
                -1L,
                20L,
                3L,
                2L,
                0L));

        assertEquals("COMFORTABLE", assessment.levels.get(2));
        assertEquals("FITS", assessment.levels.get(5));
        assertEquals("OUT", assessment.levels.get(10));
        assertEquals(2, assessment.recommended);
        assertEquals(8L, assessment.connectionUpper);
    }

    @Test
    void tightHostRecommendsNoParallelRun() {
        LoadCapacityEstimate.Assessment assessment = LoadCapacityEstimate.assess(sample(
                2L * 1024L * 1024L * 1024L,
                4L * 1024L * 1024L * 1024L,
                -1L,
                -1L,
                100L,
                3L,
                2L,
                0L));

        assertEquals("OUT", assessment.levels.get(2));
        assertEquals(0, assessment.recommended);
        assertEquals(0L, assessment.ramUpper);
    }

    @Test
    void postgresContainerLimitCanRejectThirtyUsers() {
        long limit = 1024L * 1024L * 1024L;
        LoadCapacityEstimate.Assessment assessment = LoadCapacityEstimate.assess(sample(
                200L * 1024L * 1024L,
                16L * 1024L * 1024L * 1024L,
                80L * 1024L * 1024L,
                80L * 1024L * 1024L + 40L * 1024L * 1024L,
                100L,
                3L,
                2L,
                4L));

        assertEquals(23L, assessment.postgresUpper);
        assertEquals("OUT", assessment.levels.get(30));
        assertEquals("FITS", assessment.levels.get(20));
        assertEquals(5, assessment.recommended);
    }

    @Test
    void reportStatesBaselineContextWithoutEchoingArbitraryText() throws Exception {
        Path profile = tempDir.resolve("profile.txt");
        StringBuilder body = new StringBuilder();
        sampleMap(
                300L * 1024L * 1024L,
                8L * 1024L * 1024L * 1024L,
                -1L,
                -1L,
                100L,
                3L,
                2L,
                0L).forEach((key, value) -> body.append(key).append('=').append(value).append('\n'));
        Files.writeString(profile, "\uFEFF" + body);

        String report = LoadCapacityEstimate.report(profile);

        assertTrue(report.contains("BASELINE_CONTEXT=true"));
        assertTrue(report.contains("RECOMMENDED="));
        assertTrue(report.contains("PG_RAM_UPPER=UNKNOWN"));
        assertTrue(report.contains("Heap, working set, and private bytes are not added together."));
    }

    private static LoadCapacityEstimate.Inputs sample(
            long peakWorkingSet,
            long available,
            long postgresIdle,
            long postgresWithRunner,
            long maxConnections,
            long reserved,
            long pool,
            long orderRows) {
        return LoadCapacityEstimate.Inputs.parse(sampleMap(
                peakWorkingSet,
                available,
                postgresIdle,
                postgresWithRunner,
                maxConnections,
                reserved,
                pool,
                orderRows));
    }

    private static Map<String, Long> sampleMap(
            long peakWorkingSet,
            long available,
            long postgresIdle,
            long postgresWithRunner,
            long maxConnections,
            long reserved,
            long pool,
            long orderRows) {
        Map<String, Long> values = new LinkedHashMap<>();
        values.put("peak_working_set_bytes", peakWorkingSet);
        values.put("available_physical_bytes", available);
        values.put("total_physical_bytes", 16L * 1024L * 1024L * 1024L);
        values.put("cursor_working_set_bytes", 1024L);
        values.put("docker_host_working_set_bytes", 2048L);
        values.put("postgres_idle_bytes", postgresIdle);
        values.put("postgres_with_runner_bytes", postgresWithRunner);
        values.put("postgres_limit_bytes", 1024L * 1024L * 1024L);
        values.put("max_connections", maxConnections);
        values.put("superuser_reserved_connections", reserved);
        values.put("hikari_max_pool", pool);
        values.put("order_rows", orderRows);
        return values;
    }
}
