package com.tmp.loadrunner;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class ConcurrencyVerdictTest {

    @Test
    void classifiesDocumentAndStockConflictsAsConcurrentRejection() {
        assertEquals(
                ConcurrencyVerdict.SUCCESS,
                ConcurrencyVerdict.classify(null));
        assertEquals(
                ConcurrencyVerdict.CONCURRENT_REJECTION,
                ConcurrencyVerdict.classify(new IllegalStateException(
                        "Transfer document send requires DRAFT status: status=POSTED")));
        assertEquals(
                "DRAFT_STATUS",
                ConcurrencyVerdict.conflictCode(new IllegalStateException(
                        "Transfer document send requires DRAFT status: status=POSTED")));
        RuntimeException stockLock = new RuntimeException(
                "Warehouse transfer send failed",
                new IllegalStateException("Stock position version conflict: id"));
        assertEquals(ConcurrencyVerdict.CONCURRENT_REJECTION, ConcurrencyVerdict.classify(stockLock));
        assertEquals("OPTIMISTIC_LOCK", ConcurrencyVerdict.conflictCode(stockLock));
        IllegalStateException shortage = new IllegalStateException(
                "Insufficient stock for transfer send: available=4, requested=6");
        assertEquals(ConcurrencyVerdict.CONCURRENT_REJECTION, ConcurrencyVerdict.classify(shortage));
        assertEquals("INSUFFICIENT_STOCK", ConcurrencyVerdict.conflictCode(shortage));
        assertEquals(
                "DEADLOCK",
                ConcurrencyVerdict.conflictCode(new RuntimeException("deadlock detected")));
        assertEquals(
                ConcurrencyVerdict.TECHNICAL,
                ConcurrencyVerdict.classify(new NullPointerException("boom")));
    }

    @Test
    void overlapRequiresAPositiveSharedInterval() {
        assertTrue(ConcurrencyVerdict.overlaps(0L, 100L, 50L, 150L));
        assertFalse(ConcurrencyVerdict.overlaps(0L, 50L, 50L, 100L));
        assertFalse(ConcurrencyVerdict.overlaps(0L, 10L, 20L, 30L));
        assertFalse(ConcurrencyVerdict.overlaps(5L, 5L, 5L, 5L));
    }

    @Test
    void scenarioAPassesWhenOneSendPostsAndTheOtherIsRejected() {
        ConcurrencyVerdict.Judgment judgment = ConcurrencyVerdict.evaluate(consistent(
                "A", "3", "3", true, false,
                ConcurrencyVerdict.SUCCESS, ConcurrencyVerdict.CONCURRENT_REJECTION,
                "POSTED", "", "3", "0", "3"));

        assertEquals(ConcurrencyVerdict.PASS, judgment.verdict());
    }

    @Test
    void scenarioAFailsWhenTwoPhysicalSendsExist() {
        ConcurrencyVerdict.Judgment judgment = ConcurrencyVerdict.evaluate(consistent(
                "A", "3", "3", true, false,
                ConcurrencyVerdict.SUCCESS, ConcurrencyVerdict.SUCCESS,
                "POSTED", "", "6", "0", "6"));

        assertEquals(ConcurrencyVerdict.FAILED_INVARIANTS, judgment.verdict());
    }

    @Test
    void missingOverlapIsInconclusiveWhenInvariantsHold() {
        ConcurrencyVerdict.Judgment judgment = ConcurrencyVerdict.evaluate(consistent(
                "B", "10", "6", false, false,
                ConcurrencyVerdict.SUCCESS, ConcurrencyVerdict.CONCURRENT_REJECTION,
                "POSTED", "DRAFT", "6", "4", "6"));

        assertEquals(ConcurrencyVerdict.INCONCLUSIVE, judgment.verdict());
    }

    @Test
    void scenarioBPassesWhenOnlySixOfTenUnitsMove() {
        ConcurrencyVerdict.Judgment judgment = ConcurrencyVerdict.evaluate(consistent(
                "B", "10", "6", true, false,
                ConcurrencyVerdict.SUCCESS, ConcurrencyVerdict.CONCURRENT_REJECTION,
                "POSTED", "DRAFT", "6", "4", "6"));

        assertEquals(ConcurrencyVerdict.PASS, judgment.verdict());
    }

    @Test
    void scenarioBFailsWhenTwelveUnitsLeaveTheSource() {
        ConcurrencyVerdict.Judgment judgment = ConcurrencyVerdict.evaluate(consistent(
                "B", "10", "6", true, false,
                ConcurrencyVerdict.SUCCESS, ConcurrencyVerdict.SUCCESS,
                "POSTED", "POSTED", "12", "-2", "12"));

        assertEquals(ConcurrencyVerdict.FAILED_INVARIANTS, judgment.verdict());
    }

    @Test
    void aDraftMustNotKeepSendAllocations() {
        BigDecimal six = new BigDecimal("6");
        ConcurrencyVerdict.Observed observed = new ConcurrencyVerdict.Observed(
                "B",
                new BigDecimal("10"),
                six,
                true,
                false,
                0,
                ConcurrencyVerdict.SUCCESS,
                ConcurrencyVerdict.CONCURRENT_REJECTION,
                "POSTED",
                1,
                1,
                six,
                "DRAFT",
                1,
                0,
                six,
                1,
                six,
                0,
                0,
                new BigDecimal("4"),
                six,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                0,
                six.negate(),
                six,
                "",
                "");

        assertEquals(
                ConcurrencyVerdict.FAILED_INVARIANTS,
                ConcurrencyVerdict.evaluate(observed).verdict());
    }

    @Test
    void anIdleTransactionFailsTheInvariant() {
        ConcurrencyVerdict.Observed clean = consistent(
                "A", "3", "3", true, false,
                ConcurrencyVerdict.SUCCESS, ConcurrencyVerdict.CONCURRENT_REJECTION,
                "POSTED", "", "3", "0", "3");
        ConcurrencyVerdict.Observed idle = new ConcurrencyVerdict.Observed(
                clean.scenario(),
                clean.availableBefore(),
                clean.quantity(),
                clean.overlap(),
                clean.timedOut(),
                1,
                clean.outcomeA(),
                clean.outcomeB(),
                clean.docStatusA(),
                clean.allocationsA(),
                clean.linkedA(),
                clean.allocationQuantityA(),
                clean.docStatusB(),
                clean.allocationsB(),
                clean.linkedB(),
                clean.allocationQuantityB(),
                clean.completedSendCount(),
                clean.completedSendQuantity(),
                clean.failedSendCount(),
                clean.draftSendCount(),
                clean.available(),
                clean.inTransit(),
                clean.blocked(),
                clean.destinationQuantity(),
                clean.negativePositions(),
                clean.movementAvailableDelta(),
                clean.movementTransitDelta(),
                clean.continuationA(),
                clean.continuationB());

        assertEquals(
                ConcurrencyVerdict.FAILED_INVARIANTS,
                ConcurrencyVerdict.evaluate(idle).verdict());
    }

    private static ConcurrencyVerdict.Observed consistent(
            String scenario,
            String before,
            String quantity,
            boolean overlap,
            boolean timedOut,
            String outcomeA,
            String outcomeB,
            String statusA,
            String statusB,
            String completed,
            String available,
            String transit) {
        BigDecimal line = new BigDecimal(quantity);
        BigDecimal sent = new BigDecimal(completed);
        int posted = ("POSTED".equals(statusA) ? 1 : 0) + ("POSTED".equals(statusB) ? 1 : 0);
        return new ConcurrencyVerdict.Observed(
                scenario,
                new BigDecimal(before),
                line,
                overlap,
                timedOut,
                0,
                outcomeA,
                outcomeB,
                statusA,
                allocations(statusA),
                allocations(statusA),
                "POSTED".equals(statusA) ? line : BigDecimal.ZERO,
                statusB,
                allocations(statusB),
                allocations(statusB),
                "POSTED".equals(statusB) ? line : BigDecimal.ZERO,
                posted,
                sent,
                0,
                0,
                new BigDecimal(available),
                new BigDecimal(transit),
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                available.startsWith("-") ? 1 : 0,
                sent.negate(),
                sent,
                "",
                "");
    }

    private static int allocations(String status) {
        return "POSTED".equals(status) ? 1 : 0;
    }
}
