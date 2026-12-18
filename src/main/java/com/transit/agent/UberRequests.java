package com.transit.agent;

import com.transit.trip.UberRide;
import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.List;

/**
 * Les clients qui attendent un Uber pendant ce tick et que personne n'a encore réservés.
 *
 * <p>Reconstruit par le thread du moteur avant la phase parallèle des Uber, puis seulement lu. Plusieurs
 * Uber peuvent voir le même client : {@link Customer#tryClaim()} décide qui l'obtient.
 *
 * <p>FAIT Q6 : les demandes sont gardées dans une file FIFO ({@code ArrayDeque}). Comme la file est
 * reconstruite à chaque tick, elle est remplie dans l'ordre de {@link Customer#waitingSince()} : la tête
 * est donc toujours le client qui attend depuis le plus longtemps.
 */
public final class UberRequests {

	private final ArrayDeque<Customer> open = new ArrayDeque<>();

	public void refresh(List<Customer> customers) {
		open.clear();

		customers
			.stream()
			.filter(
				c ->
					c.state() == Customer.State.WAITING &&
					c.currentRide() instanceof UberRide
			)
			.sorted(Comparator.comparingLong(Customer::waitingSince))
			.forEach(open::addLast);
	}

	/** Les demandes ouvertes, de la plus ancienne à la plus récente. */
	public ArrayDeque<Customer> open() {
		return open;
	}
}
