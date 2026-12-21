package com.transit.trip;

import com.transit.model.CityMap;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.Set;
import java.util.TreeSet;

/**
 * La zone desservie par un arrêt : les intersections qu'on atteint en {@code minutes} minutes ou moins.
 * Chaque tronçon prend une minute, donc « K minutes » veut dire « K tronçons ».
 *
 * <p>La ville ne change pas : la zone se calcule une seule fois, au démarrage.
 *
 * @param stop          l'arrêt de départ
 * @param minutes       le rayon de la zone, en minutes (en tronçons)
 * @param intersections les intersections de la zone, l'arrêt de départ compris
 */
public record ServiceArea(int stop, int minutes, Set<Integer> intersections) {

    /** Le rayon affiché dans le tableau de bord : 10 tronçons, donc 10 minutes. */
    public static final int MINUTES = 10;

    /** Distance d'un nœud que le parcours n'a pas atteint. */
    public static final int NOT_REACHED = -1;

    public ServiceArea {
        intersections = Set.copyOf(intersections);
    }

    /** La zone de {@link #MINUTES} minutes autour de l'arrêt où passent le plus de lignes. */
    public static ServiceArea aroundBusiestStop(CityMap map) {
        return around(map, busiestStop(map), MINUTES);
    }

    /** Les intersections à {@code minutes} tronçons ou moins de {@code stop}. */
    public static ServiceArea around(CityMap map, int stop, int minutes) {
        int[] distances = distancesFrom(map, stop);
        Set<Integer> zone = new TreeSet<>();
        for (int id : map.intersectionIds()) {
            if (distances[id] != NOT_REACHED && distances[id] <= minutes) {
                zone.add(id);
            }
        }
        return new ServiceArea(stop, minutes, zone);
    }

    /**
     * Parcours en largeur depuis {@code start}. La file sort les nœuds par couches : tous ceux à
     * 1 tronçon, puis tous ceux à 2, etc. Le tableau sert aussi de « déjà vu » : un nœud reçoit
     * sa distance quand il entre dans la file, donc il n'y entre qu'une fois. O(N + T).
     *
     * @return pour chaque nœud, sa distance en tronçons depuis {@code start}, ou {@link #NOT_REACHED}
     */
    public static int[] distancesFrom(CityMap map, int start) {
        int[] distances = new int[map.nodeCount()];
        Arrays.fill(distances, NOT_REACHED);
        distances[start] = 0;

        Deque<Integer> queue = new ArrayDeque<>();
        queue.add(start);
        while (!queue.isEmpty()) {
            int node = queue.poll();
            for (int next : map.neighbors(node)) {
                if (distances[next] == NOT_REACHED) {
                    distances[next] = distances[node] + 1; // marqué à l'entrée dans la file
                    queue.add(next);
                }
            }
        }
        return distances;
    }

    /** L'arrêt où passent le plus de lignes ; à égalité, le plus petit numéro de nœud. */
    public static int busiestStop(CityMap map) {
        int busiest = NOT_REACHED;
        int mostLines = 0;
        for (int id : map.intersectionIds()) {
            int lines = map.linesAt(id).size();
            if (lines > mostLines) {
                busiest = id;
                mostLines = lines;
            }
        }
        if (busiest == NOT_REACHED) {
            throw new IllegalStateException("La ville n'a aucun arrêt");
        }
        return busiest;
    }

    public int size() {
        return intersections.size();
    }
}
