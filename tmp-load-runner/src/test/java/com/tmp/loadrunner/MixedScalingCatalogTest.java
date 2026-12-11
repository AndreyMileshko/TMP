package com.tmp.loadrunner;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MixedScalingCatalogTest {

    @TempDir
    Path tempDir;

    @Test
    void load009IdentifiersStayStable() {
        MixedScalingCatalog.Track track = MixedScalingCatalog.Track.LOAD_009;
        assertEquals("L9XA000001", MixedScalingCatalog.mixedOrderNumber(track, "A", 1));
        assertEquals("L9WE000012", MixedScalingCatalog.mixedArticle(track, "E", 12));
        assertEquals("^L9X[ABCDE][0-9]{6}$", track.orderPattern());
        assertEquals("^L9W[ABCDE][0-9]{6}$", track.articlePattern());
        assertEquals(1_500, track.orderCap());
        assertEquals(1_500, track.receiptCap());
        assertEquals(".load009", track.importSuffix());
        assertEquals("L9-ITEM", track.itemCode());
        assertEquals("L9READA", track.specCode("A"));
        assertTrue("L9XA000001".matches(track.orderPattern()));
        assertFalse("L10XA000001".matches(track.orderPattern()));
    }

    @Test
    void load010IdentifiersStayIndependent() {
        MixedScalingCatalog.Track track = MixedScalingCatalog.Track.LOAD_010;
        assertEquals("L10XA000001", MixedScalingCatalog.mixedOrderNumber(track, "A", 1));
        assertEquals("L10WC000300", MixedScalingCatalog.mixedArticle(track, "C", 300));
        assertEquals("^L10X[ABCDE][0-9]{6}$", track.orderPattern());
        assertEquals("^L10W[ABCDE][0-9]{6}$", track.articlePattern());
        assertEquals(3_000, track.orderCap());
        assertEquals(3_000, track.receiptCap());
        assertEquals(".load010", track.importSuffix());
        assertEquals("L10-ITEM", track.itemCode());
        assertEquals("L10READA", track.specCode("A"));
        assertTrue("L10XA000001".matches(track.orderPattern()));
        assertFalse("L9XA000001".matches(track.orderPattern()));
        assertFalse("L10XA000001".matches(MixedScalingCatalog.ORDER_PATTERN));
    }

    @Test
    void writeScopeFileMustStayUnderReportsRoot() throws Exception {
        Path scope = tempDir.resolve("write-scope.txt");
        Files.writeString(
                scope,
                "counterRoot=" + tempDir.resolve("counter") + "\n"
                        + "sequenceRoot=" + tempDir.resolve("seq") + "\n"
                        + "budgetRoot=" + tempDir.resolve("budget") + "\n"
                        + "scopeOrderCap=10\n"
                        + "scopeReceiptCap=10\n"
                        + "budgetOrderCap=100\n"
                        + "budgetReceiptCap=100\n");
        assertThrows(
                IllegalStateException.class,
                () -> MixedScalingCatalog.readWriteScope(scope));
    }

    @Test
    void load011IdentifiersSupportTwentyActors() {
        MixedScalingCatalog.Track track = MixedScalingCatalog.Track.LOAD_011;
        assertEquals("L11XT000001", MixedScalingCatalog.mixedOrderNumber(track, "T", 1));
        assertEquals("L11WJ000042", MixedScalingCatalog.mixedArticle(track, "J", 42));
        assertEquals("^L11X[A-T][0-9]{6}$", track.orderPattern());
        assertEquals("^L11W[A-T][0-9]{6}$", track.articlePattern());
        assertEquals(8_000, track.orderCap());
        assertEquals(8_000, track.receiptCap());
        assertEquals(".load011", track.importSuffix());
        assertEquals(20, track.maxActors());
        assertTrue(MixedScalingCatalog.isMixedTrack("LOAD-011"));
        assertEquals(track, MixedScalingCatalog.trackOf("LOAD-011"));
    }

    @Test
    void tracksDoNotSharePrefixesOrCaps() {
        MixedScalingCatalog.Track nine = MixedScalingCatalog.Track.LOAD_009;
        MixedScalingCatalog.Track ten = MixedScalingCatalog.Track.LOAD_010;
        assertNotEquals(nine.orderPrefix(), ten.orderPrefix());
        assertNotEquals(nine.articlePrefix(), ten.articlePrefix());
        assertNotEquals(nine.reportRoot(), ten.reportRoot());
        assertNotEquals(nine.secretRoot(), ten.secretRoot());
        assertNotEquals(nine.orderCap(), ten.orderCap());
        assertTrue(MixedScalingCatalog.isMixedTrack("LOAD-009"));
        assertTrue(MixedScalingCatalog.isMixedTrack("LOAD-010"));
        assertFalse(MixedScalingCatalog.isMixedTrack("LOAD-007"));
        assertEquals(nine, MixedScalingCatalog.trackOf("LOAD-009"));
        assertEquals(ten, MixedScalingCatalog.trackOf("LOAD-010"));
        assertNull(MixedScalingCatalog.Track.tryParse("LOAD-007"));
        assertThrows(IllegalArgumentException.class, () -> MixedScalingCatalog.trackOf("LOAD-007"));
    }
}
