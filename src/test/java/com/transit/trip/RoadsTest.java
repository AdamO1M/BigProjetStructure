package com.transit.trip;

import com.transit.model.CityMap;
import com.transit.model.TestMaps;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RoadsTest {

    @Test
    void bfsRouteFollowsTheStreetFromTheDeadEndToTheStart() {
        assertEquals(List.of(4, 2, 1, 0), Roads.bfsRoute(TestMaps.street(), 4, 0));
    }

    @Test
    void bfsRouteToTheSameNodeIsJustThatNode() {
        assertEquals(List.of(3), Roads.bfsRoute(TestMaps.street(), 3, 3));
    }

    @Test
    void bfsRouteHasAsManyNodesAsDijkstraOnRandomTrips() {
        CityMap map = TestMaps.defaultCity();
        Random random = new Random(7);
        for (int i = 0; i < 100; i++) {
            int from = random.nextInt(map.nodeCount());
            int to = random.nextInt(map.nodeCount());
            List<Integer> bfs = Roads.bfsRoute(map, from, to);
            assertEquals(Roads.dijkstraRoute(map, from, to).size(), bfs.size());
            assertEquals(from, bfs.getFirst());
            assertEquals(to, bfs.getLast());
            for (int k = 1; k < bfs.size(); k++) {
                assertTrue(map.areAdjacent(bfs.get(k - 1), bfs.get(k)));
            }
        }
    }
}
