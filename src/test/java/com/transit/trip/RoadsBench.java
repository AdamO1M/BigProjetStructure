package com.transit.trip;

import com.transit.model.CityMap;
import com.transit.model.TestMaps;

import java.util.Random;

/** Mesure jetable pour Q14 : ne pas commiter. */
public class RoadsBench {

    public static void main(String[] args) {
        CityMap map = TestMaps.defaultCity();
        Random random = new Random(7);
        int[][] pairs = new int[1_000][2];
        for (int[] pair : pairs) {
            pair[0] = random.nextInt(map.nodeCount());
            pair[1] = random.nextInt(map.nodeCount());
        }
        for (int run = 1; run <= 3; run++) {
            long start = System.nanoTime();
            for (int[] pair : pairs) {
                Roads.dijkstraRoute(map, pair[0], pair[1]);
            }
            long dijkstraMillis = (System.nanoTime() - start) / 1_000_000;

            start = System.nanoTime();
            for (int[] pair : pairs) {
                Roads.bfsRoute(map, pair[0], pair[1]);
            }
            long bfsMillis = (System.nanoTime() - start) / 1_000_000;
            System.out.println("Passe " + run + " : Dijkstra " + dijkstraMillis + " ms, BFS " + bfsMillis + " ms");
        }
    }
}