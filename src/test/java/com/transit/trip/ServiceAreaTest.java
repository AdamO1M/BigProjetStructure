package com.transit.trip;

import com.transit.model.CityMap;
import com.transit.model.TestMaps;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

class ServiceAreaTest {

    @Test
    void distancesFromTheStartOfTheStreetCountTheSegments() {
        assertArrayEquals(new int[] {0, 1, 2, 3, 3}, ServiceArea.distancesFrom(TestMaps.street(), 0));
    }

    @Test
    void aZeroMinuteZoneHoldsOnlyTheStartingStop() {
        ServiceArea area = ServiceArea.around(TestMaps.street(), 0, 0);
        assertEquals(Set.of(0), area.intersections());
    }

    @Test
    void theZoneKeepsIntersectionsAndLeavesOutRoadPoints() {
        // à 2 tronçons de 0 : le point de route 1 (exclu) et l'intersection 2
        assertEquals(Set.of(0, 2), ServiceArea.around(TestMaps.street(), 0, 2).intersections());
    }

    @Test
    void theBusiestStopIsTheTransferStop() {
        CityMap cross = TestMaps.cross();
        assertEquals(2, ServiceArea.busiestStop(cross));
    }
}
