package com.transit.engine;

import com.transit.agent.Bus;
import com.transit.agent.Customer;
import com.transit.agent.CustomerView;
import com.transit.agent.Uber;
import com.transit.agent.VehicleView;
import com.transit.metrics.Metrics;
import com.transit.model.Time;
import com.transit.trip.BusRide;
import com.transit.trip.ServiceArea;
import com.transit.trip.UberRide;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * État immuable du monde, publié par le moteur après chaque tick.
 * L'interface ne lit que des snapshots : elle ne voit donc jamais un monde à moitié mis à jour.
 *
 * @param waiting          les clients qui attendent un bus ou un Uber
 * @param publishedAtNanos {@link System#nanoTime()} au moment de la publication
 * @param tickPeriodNanos  durée actuelle d'un tick (plus courte en avance rapide)
 */
public record Snapshot(
	long tick,
	List<VehicleView> vehicles,
	List<CustomerView> waiting,
	Stats stats,
	long publishedAtNanos,
	long tickPeriodNanos
) {
	public Snapshot {
		vehicles = List.copyOf(vehicles);
		waiting = List.copyOf(waiting);
	}

	/** Prend la photo du monde à la fin d'un tick. Thread du moteur seulement. */
	static Snapshot capture(
		long tick,
		List<Bus> buses,
		List<Uber> ubers,
		List<Customer> customers,
		Metrics metrics,
		ServiceArea serviceArea,
		long tickPeriodNanos
	) {
		List<VehicleView> vehicles = new ArrayList<>(
			buses.size() + ubers.size()
		);
		buses.forEach(b -> vehicles.add(b.view()));
		ubers.forEach(u -> vehicles.add(u.view()));

		List<CustomerView> waiting = new ArrayList<>();
		Map<Integer, Integer> waitingByLine = new HashMap<>();
		long inTransit = 0;
		for (Customer c : customers) {
			if (c.isWaiting()) {
				CustomerView view = view(c);
				waiting.add(view);
				countByLine(waitingByLine, view);
			} else if (c.state() == Customer.State.IN_TRANSIT) {
				inTransit++;
			}
		}
		// FAIT Q2 (★) : compter les clients en attente par ligne (Map<Integer, Integer>) — voir docs/QUESTIONS.md
		// TODO Q3 (★) : taux d'occupation moyen des bus et bus le plus chargé — voir docs/QUESTIONS.md
		int fullBuses = (int) buses.stream().filter(Bus::isFull).count();
		Stats stats = new Stats(
			metrics.spawned(),
			customers.size() - inTransit,
			inTransit,
			metrics.delivered(),
			metrics.transfers(),
			metrics.averageWaitMinutes(),
			metrics.averageTripMinutes(),
			fullBuses,
			metrics.busFares(),
			metrics.busRevenueCents(),
			metrics.uberFares(),
			metrics.uberRevenueCents(),
			metrics.averageTripPriceCents(),
			metrics.longestWaitMinutes(),
			waitingByLine,
			serviceArea
		);

		return new Snapshot(
			tick,
			vehicles,
			waiting,
			stats,
			System.nanoTime(),
			tickPeriodNanos
		);
	}

	/**
	 * Q2 : ajoute un client en attente au compte de sa ligne. Les clients qui attendent un Uber
	 * ne comptent pas. {@code merge} crée l'entrée à 1 ou ajoute 1 : O(1) en moyenne.
	 */
	private static void countByLine(
		Map<Integer, Integer> waitingByLine,
		CustomerView view
	) {
		if (view.mode() == CustomerView.Mode.BUS) {
			waitingByLine.merge(view.line(), 1, Integer::sum);
		}
	}

	private static CustomerView view(Customer c) {
		return switch (c.currentRide()) {
			case BusRide ride -> new CustomerView(
				c.id(),
				ride.from(),
				CustomerView.Mode.BUS,
				ride.line(),
				c.waitingSince()
			);
			case UberRide ride -> new CustomerView(
				c.id(),
				ride.from(),
				CustomerView.Mode.UBER,
				0,
				c.waitingSince()
			);
		};
	}

	public long simulatedMinutes() {
		return tick / Time.TICKS_PER_SIM_MINUTE;
	}

	/**
	 * Les chiffres du tableau de bord à la fin du tick. Les durées sont en minutes simulées.
	 *
	 * @param waitingByLine numéro de ligne → clients qui attendent un bus de cette ligne (Q2) ;
	 *                      une ligne sans client en attente n'y est pas
	 * @param serviceArea   la zone desservie autour de l'arrêt le plus desservi (Q10)
	 */
	public record Stats(
		long spawned,
		long waiting,
		long inTransit,
		long delivered,
		long transfers,
		double averageWaitMinutes,
		double averageTripMinutes,
		int fullBuses,
		long busFares,
		long busRevenueCents,
		long uberFares,
		long uberRevenueCents,
		double averageTripPriceCents,
		double longestWaitMinutes,
		Map<Integer, Integer> waitingByLine,
		ServiceArea serviceArea
	) {
		public Stats {
			waitingByLine = Map.copyOf(waitingByLine);
		}
	}
}
