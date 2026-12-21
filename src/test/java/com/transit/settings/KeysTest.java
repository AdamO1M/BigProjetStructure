package com.transit.settings;

import org.junit.jupiter.api.Test;

import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KeysTest {

    private static Keys keysWith(String key, String value) {
        Properties properties = new Properties();
        properties.setProperty(key, value);
        return new Keys(properties);
    }

    @Test
    void aBadlyWrittenIntegerIsRefusedWithTheKeyName() {
        Keys keys = keysWith("fleet.busCapacity", "abc");
        var error = assertThrows(IllegalArgumentException.class,
                () -> keys.integer("fleet.busCapacity", 1, 100));
        assertTrue(error.getMessage().contains("fleet.busCapacity"), error.getMessage());
        assertTrue(error.getMessage().contains("abc"), error.getMessage());
    }

    @Test
    void theBoundsOfTheRangeAreAccepted() {
        assertEquals(1, keysWith("fleet.busCapacity", "1").integer("fleet.busCapacity", 1, 100));
        assertEquals(100, keysWith("fleet.busCapacity", " 100 ").integer("fleet.busCapacity", 1, 100));
    }

    @Test
    void aBlankValueCountsAsAMissingKey() {
        Keys keys = keysWith("fleet.ubers", "   ");
        var error = assertThrows(IllegalArgumentException.class, () -> keys.integer("fleet.ubers", 0, 100));
        assertTrue(error.getMessage().contains("Clé manquante : fleet.ubers"), error.getMessage());
    }
}
