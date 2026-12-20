package com.transit.trip;

import com.transit.graph.ShortestPath;
import com.transit.graph.ShortestPath.Step;
import com.transit.model.CityMap;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * Rouler sur le réseau routier (les Uber). Chaque tronçon coûte une minute simulée.
 */
public final class Roads {

    /** Valeur de {@code previous[nœud]} tant que le nœud n'a pas été atteint. */
    private static final int NOT_REACHED = -1;

    private Roads() {
    }

    // FAIT Q14 (★★★) : trouver la route par un parcours en largeur (BFS) au lieu de Dijkstra — voir docs/QUESTIONS.md
    /** @return les nœuds de {@code from} à {@code to}, les deux inclus (le réseau est connexe) */
    public static List<Integer> fastestRoute(CityMap map, int from, int to) {
        return bfsRoute(map, from, to);
    }

    /**
     * Un plus court chemin en nombre de tronçons, par un parcours en largeur. C'est aussi le plus rapide,
     * parce que tous les tronçons coûtent la même minute.
     *
     * @return les nœuds de {@code from} à {@code to}, les deux inclus ({@code [from]} si c'est le même nœud)
     * @throws NoSuchElementException si {@code to} est inatteignable depuis {@code from}
     */
    public static List<Integer> bfsRoute(CityMap map, int from, int to) {
        int[] previous = new int[map.nodeCount()];
        Arrays.fill(previous, NOT_REACHED);
        previous[from] = from;

        Deque<Integer> queue = new ArrayDeque<>();
        queue.add(from);
        while (!queue.isEmpty() && previous[to] == NOT_REACHED) {
            int node = queue.poll();
            for (int next : map.neighbors(node)) {
                if (previous[next] == NOT_REACHED) {
                    previous[next] = node; // marqué dès qu'il entre dans la file, pas quand il en sort
                    queue.add(next);
                }
            }
        }
        if (previous[to] == NOT_REACHED) {
            throw new NoSuchElementException("No road from " + from + " to " + to);
        }
        return walkBack(previous, from, to);
    }

    /** Remonte les prédécesseurs de {@code to} jusqu'à {@code from}, puis remet le chemin à l'endroit. */
    private static List<Integer> walkBack(int[] previous, int from, int to) {
        List<Integer> route = new ArrayList<>();
        for (int node = to; node != from; node = previous[node]) {
            route.add(node);
        }
        route.add(from);
        Collections.reverse(route);
        return route;
    }


    /** L'ancienne méthode, gardée pour comparer : même résultat en longueur, mais avec une file de priorité. */
    public static List<Integer> dijkstraRoute(CityMap map, int from, int to) {
        return ShortestPath.find(List.of(from), n -> n == to, n -> steps(map, n)).orElseThrow().nodes();
    }

    private static List<Step<Integer>> steps(CityMap map, int node) {
        List<Step<Integer>> steps = new ArrayList<>();
        for (int next : map.neighbors(node)) {
            steps.add(new Step<>(next, 1));
        }
        return steps;
    }
}