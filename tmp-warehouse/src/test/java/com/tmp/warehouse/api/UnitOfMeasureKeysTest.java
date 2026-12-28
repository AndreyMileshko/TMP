package com.tmp.warehouse.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class UnitOfMeasureKeysTest {

    @Test
    void requireCodeNormalizesAliasesToCanonicalCodes() {
        assertEquals("м.", UnitOfMeasureKeys.requireCode("м"));
        assertEquals("м.", UnitOfMeasureKeys.requireCode("метры"));
        assertEquals("шт.", UnitOfMeasureKeys.requireCode("шт"));
        assertEquals("шт.", UnitOfMeasureKeys.requireCode("шт."));
    }

    @Test
    void requireCodeRejectsBlankAndUnsupportedUnits() {
        assertThrows(IllegalArgumentException.class, () -> UnitOfMeasureKeys.requireCode(""));
        assertThrows(IllegalArgumentException.class, () -> UnitOfMeasureKeys.requireCode("тонна"));
        assertThrows(IllegalArgumentException.class, () -> UnitOfMeasureKeys.requireCode("футы"));
    }

    @Test
    void equalForKeyStillMatchesCanonicalAliases() {
        assertTrue(UnitOfMeasureKeys.equalForKey("шт", "шт."));
        assertTrue(UnitOfMeasureKeys.equalForKey(" ШТ ", "шт."));
    }
}
