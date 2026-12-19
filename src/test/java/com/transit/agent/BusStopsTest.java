package com.transit.agent;

import com.transit.model.CityMap;
import com.transit.model.TestMaps;

import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BusStopsTest {

    private final CityMap map = TestMaps.street();

    @Test
    void listsOnlyBusesDwellingAtTheirStop() {
        BusStops stops = new BusStops();
        Bus bus = new Bus("5A", map.busLines().getFirst(), map, 40, 0);

        assertTrue(stops.dwellingAt(0).isEmpty(), "avant le premier refresh, aucun arrêt n'est occupé");

        long tick = 0;
        boolean sawBusAtStop2 = false;
        while (tick < 2_000 && !sawBusAtStop2) {
            bus.update(++tick);
            stops.refresh(List.of(bus));

            // le point de route 1 n'est jamais un arrêt, même quand le bus le traverse
            assertTrue(stops.dwellingAt(1).isEmpty());
            if (bus.isAtStop()) {
                assertEquals(List.of(bus), stops.dwellingAt(bus.currentNode()));
                sawBusAtStop2 = bus.currentNode() == 2;
            }
        }
        assertTrue(sawBusAtStop2, "le bus n'est jamais arrivé à l'arrêt 2");

        // une fois reparti, le refresh suivant ne le liste plus à son ancien arrêt
        do {
            bus.update(++tick);
            stops.refresh(List.of(bus));
        } while (bus.isAtStop());
        assertTrue(stops.dwellingAt(2).isEmpty(), "un bus en route ne doit plus figurer à son ancien arrêt");
    }
}
