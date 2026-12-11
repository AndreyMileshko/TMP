package com.tmp.loadrunner;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class ProductionVerdictTest {

    @Test
    void submitPairPassesWhenOneCallIsIdempotent() {
        ProductionVerdict.Judgment judgment = ProductionVerdict.evaluate(observed(
                "A",
                true,
                ProductionVerdict.SUCCESS,
                ProductionVerdict.IDEMPOTENT_SUCCESS,
                "SUBMITTED",
                "IN_PRODUCTION",
                0L,
                2L,
                1,
                0,
                1,
                1,
                2L,
                "2",
                "2",
                "0",
                "0"));
        assertEquals(ProductionVerdict.PASS, judgment.verdict());
    }

    @Test
    void duplicateDemandFails() {
        ProductionVerdict.Judgment judgment = ProductionVerdict.evaluate(observed(
                "A",
                true,
                ProductionVerdict.SUCCESS,
                ProductionVerdict.IDEMPOTENT_SUCCESS,
                "SUBMITTED",
                "IN_PRODUCTION",
                0L,
                2L,
                1,
                0,
                2,
                1,
                2L,
                "2",
                "2",
                "0",
                "0"));
        assertEquals(ProductionVerdict.FAILED_INVARIANTS, judgment.verdict());
    }

    @Test
    void missingOverlapIsInconclusive() {
        ProductionVerdict.Judgment judgment = ProductionVerdict.evaluate(observed(
                "A",
                false,
                ProductionVerdict.SUCCESS,
                ProductionVerdict.IDEMPOTENT_SUCCESS,
                "SUBMITTED",
                "IN_PRODUCTION",
                0L,
                2L,
                1,
                0,
                1,
                1,
                2L,
                "2",
                "2",
                "0",
                "0"));
        assertEquals(ProductionVerdict.INCONCLUSIVE, judgment.verdict());
    }

    @Test
    void oneFullReleasePasses() {
        ProductionVerdict.Judgment judgment = ProductionVerdict.evaluate(observed(
                "B",
                true,
                ProductionVerdict.SUCCESS,
                ProductionVerdict.EXPECTED_CONFLICT,
                "",
                "RELEASED",
                2L,
                0L,
                1,
                0,
                0,
                0,
                0L,
                "2",
                "0",
                "2",
                "2"));
        assertEquals(ProductionVerdict.PASS, judgment.verdict());
    }

    @Test
    void twoReleasesFail() {
        ProductionVerdict.Judgment judgment = ProductionVerdict.evaluate(observed(
                "B",
                true,
                ProductionVerdict.SUCCESS,
                ProductionVerdict.SUCCESS,
                "",
                "RELEASED",
                4L,
                0L,
                2,
                0,
                0,
                0,
                0L,
                "2",
                "0",
                "4",
                "2"));
        assertEquals(ProductionVerdict.FAILED_INVARIANTS, judgment.verdict());
    }

    @Test
    void cancelWinnerPasses() {
        ProductionVerdict.Judgment judgment = ProductionVerdict.evaluate(observed(
                "C",
                true,
                ProductionVerdict.EXPECTED_CONFLICT,
                ProductionVerdict.SUCCESS,
                "",
                "CANCELLED",
                0L,
                0L,
                0,
                1,
                0,
                0,
                0L,
                "2",
                "2",
                "0",
                "2"));
        assertEquals(ProductionVerdict.PASS, judgment.verdict());
    }

    @Test
    void releaseAndCancellationTogetherFail() {
        ProductionVerdict.Judgment judgment = ProductionVerdict.evaluate(observed(
                "C",
                true,
                ProductionVerdict.SUCCESS,
                ProductionVerdict.SUCCESS,
                "",
                "RELEASED",
                2L,
                0L,
                1,
                1,
                0,
                0,
                0L,
                "2",
                "0",
                "2",
                "2"));
        assertEquals(ProductionVerdict.FAILED_INVARIANTS, judgment.verdict());
    }

    @Test
    void notInProductionIsAnExpectedConflict() {
        IllegalStateException error = new IllegalStateException(
                "Release is allowed only when order Production View is IN_PRODUCTION");
        assertEquals(ProductionVerdict.EXPECTED_CONFLICT, ProductionVerdict.classify(error));
        assertEquals("NOT_IN_PRODUCTION", ProductionVerdict.conflictCode(error));
    }

    private static ProductionVerdict.Observed observed(
            String scenario,
            boolean overlap,
            String outcomeA,
            String outcomeB,
            String requirementStatus,
            String itemStatus,
            long released,
            long active,
            int postedReleases,
            int postedCancellations,
            int demands,
            int documents,
            long coverage,
            String availableBefore,
            String availableAfter,
            String consumption,
            String actual) {
        return new ProductionVerdict.Observed(
                scenario,
                overlap,
                false,
                outcomeA,
                outcomeB,
                requirementStatus,
                2L,
                released,
                active,
                itemStatus,
                postedReleases,
                0,
                postedCancellations,
                0,
                demands,
                documents,
                coverage,
                new BigDecimal(availableBefore),
                new BigDecimal(availableAfter),
                new BigDecimal(actual),
                new BigDecimal(consumption),
                0,
                0,
                0);
    }
}
