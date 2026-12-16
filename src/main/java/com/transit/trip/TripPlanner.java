package com.transit.trip;

import com.transit.graph.ShortestPath;
import com.transit.model.CityMap;
import com.transit.trip.BusNetwork.Boarding;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Planifie les trajets des clients.
 *
 * <p>En bus : Dijkstra sur le {@link BusNetwork}, puis les arrêts consécutifs sur une même ligne sont
 * regroupés en {@link BusRide} : une par ligne empruntée.
 *
 * <p>Seul son cache d'itinéraires change après la construction, et c'est une {@link ConcurrentHashMap} :
 * on peut donc toujours l'appeler depuis n'importe quel thread.
 */
public final class TripPlanner {

    private final CityMap map;
    private final BusNetwork graph;
    private final Map<StopPair, List<BusRide>> cache = new ConcurrentHashMap<>();

    /** Clé du cache : un itinéraire ne dépend que de l'arrêt de départ et de l'arrêt d'arrivée. */
    private record StopPair(int origin, int destination) {
    }

    /**
     * @param transferMinutes attente estimée à une correspondance, qui fait coûter du temps aux changements de ligne
     */
    public TripPlanner(CityMap map, int transferMinutes) {
        this.map = map;
        this.graph = new BusNetwork(map, transferMinutes);
    }

    // FAIT Q7 (★★) : mémoriser les itinéraires déjà calculés (cache HashMap) — voir docs/QUESTIONS.md
    /**
     * Le résultat est mémorisé : le même trajet n'est calculé (Dijkstra) qu'une seule fois.
     *
     * @return les courses en bus les plus rapides de {@code origin} à {@code destination} (deux arrêts), ou
     *         une liste vide si c'est le même arrêt, si ce ne sont pas des arrêts, ou s'ils ne sont pas reliés ;
     *         la liste est immuable, car elle est partagée entre tous les appels
     */
    public List<BusRide> planByBus(int origin, int destination) {
        if (origin == destination || !map.isStop(origin) || !map.isStop(destination)) {
            return List.of();
        }
        return cache.computeIfAbsent(new StopPair(origin, destination), pair -> computeByBus(origin, destination));
    }

    private List<BusRide> computeByBus(int origin, int destination) {
        return ShortestPath.find(graph.boardingsAt(origin), b -> b.stop() == destination, graph::steps)
                .map(path -> List.copyOf(toRides(path.nodes())))
                .orElse(List.of());
    }

    /**
     * Une nouvelle course commence à chaque changement de ligne (une correspondance se fait toujours à un seul arrêt).
     */
    private static List<BusRide> toRides(List<Boarding> path) {
        List<BusRide> rides = new ArrayList<>();
        Boarding rideStart = path.getFirst();
        for (int i = 1; i < path.size(); i++) {
            Boarding previous = path.get(i - 1), current = path.get(i);
            if (current.line() != previous.line()) {
                rides.add(new BusRide(previous.line(), rideStart.stop(), previous.stop()));
                rideStart = current;
            }
        }
        rides.add(new BusRide(path.getLast().line(), rideStart.stop(), path.getLast().stop()));
        return rides;
    }
}