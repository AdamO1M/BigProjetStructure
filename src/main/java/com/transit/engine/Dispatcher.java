package com.transit.engine;

import com.transit.agent.Customer;
import com.transit.agent.Uber;
import com.transit.model.CityMap;
import com.transit.model.Node;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.PriorityQueue;
import java.util.Set;

// Dispatcher for Q12
public final class Dispatcher {

	private final CityMap map;

	public Dispatcher(CityMap map) {
		this.map = map;
	}

	private record Pairing(Uber uber, Customer customer, double distance) {}

	public void dispatch(
		Collection<Uber> ubers,
		Collection<Customer> waiting,
		Uber.Dispatch strategy
	) {
		PriorityQueue<Pairing> pairs = new PriorityQueue<>(
			comparator(strategy)
		);
		for (Uber uber : ubers) {
			if (!uber.isFree()) {
				continue;
			}
			Node here = map.node(uber.targetNode());
			for (Customer customer : waiting) {
				pairs.offer(
					new Pairing(
						uber,
						customer,
						here.distanceTo(map.node(customer.currentRide().from()))
					)
				);
			}
		}

		Set<Uber> busyUbers = new HashSet<>();
		Set<Customer> takenCustomers = new HashSet<>();
		Pairing pair;
		while ((pair = pairs.poll()) != null) {
			if (
				busyUbers.contains(pair.uber()) ||
				takenCustomers.contains(pair.customer())
			) {
				continue;
			}
			if (pair.uber().assign(pair.customer())) {
				busyUbers.add(pair.uber());
				takenCustomers.add(pair.customer());
			}
		}
	}

	// comparator docs: https://docs.oracle.com/javase/8/docs/api/java/util/Comparator.html
	private static Comparator<Pairing> comparator(Uber.Dispatch strategy) {
		return strategy == Uber.Dispatch.FIFO
			? Comparator.comparingLong((Pairing p) ->
					p.customer().waitingSince()
				).thenComparingDouble(Pairing::distance) // TIL this right here is equivalent to (Pairing p) -> p.distance() (method reference). Nice.
			: Comparator.comparingDouble(Pairing::distance).thenComparingLong(
					p -> p.customer().waitingSince()
				);
	}
}
