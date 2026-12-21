package com.transit.engine;

import com.transit.model.CityMap;
import com.transit.model.TestMaps;
import com.transit.model.Time;
import com.transit.settings.Settings;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Test de non-régression du bug « même graine, clients différents » (docs/bugs/meme-graine-clients-differents.md). */
class SameSeedTest {

    /** Cinq heures simulées : assez de ticks pour que les Uber errent souvent. */
    private static final int TICKS = 5 * 60 * Time.TICKS_PER_SIM_MINUTE;

    @Test
    void sameSeedGivesTheSameCustomerArrivals() {
        CityMap map = TestMaps.defaultCity();
        Settings settings = Settings.defaults();

        Simulation first = new Simulation(map, settings);
        Simulation second = new Simulation(map, settings);
        for (int i = 0; i < TICKS; i++) {
            first.tick();
            second.tick();
        }

        assertEquals(first.metrics().spawned(), second.metrics().spawned(),
                "deux simulations de même graine doivent faire apparaître autant de clients");
    }
}
