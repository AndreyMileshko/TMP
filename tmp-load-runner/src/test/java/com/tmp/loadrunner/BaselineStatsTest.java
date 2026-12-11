package com.tmp.loadrunner;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class BaselineStatsTest {

    @TempDir
    Path tempDir;

    @Test
    void percentilesUseNearestRankAndHoldBackP99UntilOneHundredSamples() {
        long[] values = new long[100];
        for (int i = 0; i < values.length; i++) {
            values[i] = i + 1L;
        }
        assertEquals(50L, BaselineStats.percentile(values, 0.50d));
        assertEquals(95L, BaselineStats.percentile(values, 0.95d));
        assertEquals(99L, BaselineStats.percentile(values, 0.99d));

        String small = BaselineStats.render(List.of(
                sample("measure", 1_000L, 100L, true, "none", "NONE"),
                sample("measure", 2_000L, 300L, true, "none", "NONE")));
        assertTrue(small.contains("success.p99Ns=n/a"));
        assertTrue(small.contains("success.p50Ns=100"));
        assertTrue(small.contains("success.maxNs=300"));
    }

    @Test
    void warmupAndFailuresStayOutOfSuccessfulLatency() {
        List<String> lines = List.of(
                "profile=READ phase=warmup user=A op=get_order wallMs=500 durationNs=9999"
                        + " success=true error=none category=NONE",
                "profile=READ phase=measure user=A op=get_order wallMs=1000 durationNs=100"
                        + " success=true error=none category=NONE",
                "profile=READ phase=measure user=A op=get_order wallMs=2000 durationNs=300"
                        + " success=true error=none category=NONE",
                "profile=READ phase=measure user=A op=get_order wallMs=3000 durationNs=50"
                        + " success=false error=AccessDeniedException category=PERMISSION");
        String report = BaselineStats.render(BaselineStats.parse(lines));
        assertTrue(report.contains("measuredCalls=3"));
        assertTrue(report.contains("warmupCalls=1"));
        assertTrue(report.contains("errors=1"));
        assertTrue(report.contains("category.PERMISSION=1"));
        assertTrue(report.contains("success.maxNs=300"));
        assertFalse(report.contains("9999"));
        assertFalse(report.toLowerCase().contains("password="));
    }

    @Test
    void classifiesPermissionConflictAndResourceSeparately() {
        assertEquals("PERMISSION", BaselineStats.classify("AccessDeniedException", "no"));
        assertEquals("CONFLICT", BaselineStats.classify("OptimisticLockException", "version"));
        assertEquals("RESOURCE", BaselineStats.classify("SQLTransientConnectionException", "pool"));
        assertEquals("OTHER", BaselineStats.classify("IllegalStateException", "boom"));
    }

    @Test
    void refusesASecretInASampleLine() {
        assertThrows(IllegalStateException.class, () -> BaselineStats.parse(
                List.of("profile=READ phase=measure user=A op=get_order password=hidden")));
    }

    @Test
    void refusesASampleFileOutsideTheLoadReportDirectory() throws Exception {
        Path file = tempDir.resolve("samples-A.txt");
        Files.writeString(file, "profile=READ phase=measure user=A op=get_order wallMs=1"
                + " durationNs=1 success=true error=none category=NONE");
        assertThrows(IllegalStateException.class, () -> BaselineStats.renderFiles(
                new String[] {file.toString()}));
    }

    @Test
    void namesStayBoundedAndReproducible() {
        assertTrue(BaselineCatalog.allowedCount(100));
        assertTrue(BaselineCatalog.allowedCount(500));
        assertTrue(BaselineCatalog.allowedCount(1000));
        assertFalse(BaselineCatalog.allowedCount(200));
        assertEquals("L7-0001", BaselineCatalog.baselineNumber(1));
        assertEquals("L7-1000", BaselineCatalog.baselineNumber(1000));
        assertEquals("L7XA000001", BaselineCatalog.mixedOrderNumber("A", 1));
        assertEquals("L7WB000012", BaselineCatalog.mixedArticle("B", 12));
    }

    @Test
    void splitsReadAndWriteThroughputForMixedSamples() {
        String report = BaselineStats.render(List.of(
                sampleOp("measure", "worklist", true),
                sampleOp("measure", "create_order", true),
                sampleOp("measure", "receipt", true)));
        assertTrue(report.contains("read.throughputPerSec="));
        assertTrue(report.contains("write.throughputPerSec="));
        assertTrue(report.contains("readShare=0.3333"));
        assertTrue(report.contains("writeShare=0.6667"));
    }

    @Test
    void acceptsUpToFiveActorSampleNamesInMemory() {
        List<String> lines = new ArrayList<>();
        for (String actor : List.of("A", "B", "C", "D", "E")) {
            lines.add("profile=READ phase=measure user=" + actor + " op=worklist wallMs=1000"
                    + " durationNs=100 success=true error=none category=NONE");
        }
        String report = BaselineStats.render(BaselineStats.parse(lines));
        assertTrue(report.contains("user.E."));
        assertTrue(report.contains("user.A.spanMs="));
        assertTrue(report.contains("user.A.throughputPerSec="));
        assertTrue(report.contains("measuredCalls=5"));
    }

    @Test
    void fiveUsersStayUnrecommendedWhenTheSecondUserAlreadyPressesTheLimit() {
        assertEquals(
                "NOT_RECOMMENDED",
                BaselineStats.fiveUserAdvice(3.0d, 0.0d, 100L, 4_000_000_000L, true));
        assertEquals("NOT_RECOMMENDED", BaselineStats.fiveUserAdvice(
                1.1d, 0.0d, 800L * 1024L * 1024L, 4_000_000_000L, true));
        assertEquals(
                "NOT_RECOMMENDED",
                BaselineStats.fiveUserAdvice(1.1d, 0.02d, 100L, 4_000_000_000L, true));
        assertEquals("HEADROOM_EXISTS_NOT_RUN", BaselineStats.fiveUserAdvice(
                1.2d, 0.0d, 400L * 1024L * 1024L, 3L * 1024L * 1024L * 1024L, true));
        assertEquals(
                "INCONCLUSIVE",
                BaselineStats.fiveUserAdvice(1.2d, 0.0d, 100L, 4_000_000_000L, false));
    }

    @Test
    void oneHundredSuccessfulCallsPublishP99() {
        List<BaselineStats.Sample> samples = new ArrayList<>();
        for (int i = 0; i < 100; i++) {
            samples.add(sample("measure", 1_000L + i, i + 1L, true, "none", "NONE"));
        }
        String report = BaselineStats.render(samples);
        assertTrue(report.contains("success.p99Ns=99"));
        assertTrue(report.contains("measuredCalls=100"));
    }

    private static BaselineStats.Sample sampleOp(String phase, String op, boolean success) {
        return BaselineStats.parse(List.of(
                "profile=MIXED phase=" + phase + " user=A op=" + op + " wallMs=1000"
                        + " durationNs=100 success=" + success
                        + " error=none category=NONE")).get(0);
    }

    private static BaselineStats.Sample sample(
            String phase,
            long wallMs,
            long durationNs,
            boolean success,
            String error,
            String category) {
        return BaselineStats.parse(List.of(
                "profile=READ phase=" + phase + " user=A op=get_order wallMs=" + wallMs
                        + " durationNs=" + durationNs
                        + " success=" + success
                        + " error=" + error
                        + " category=" + category)).get(0);
    }
}
