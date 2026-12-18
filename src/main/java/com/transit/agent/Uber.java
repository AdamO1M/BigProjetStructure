package com.transit.agent;

import com.transit.model.CityMap;
import com.transit.model.Node;
import com.transit.model.Time;
import com.transit.trip.Roads;
import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.Random;

/**
 * Agent proactif. Libre, il réserve une demande ouverte — la plus proche ou la plus ancienne selon la
 * stratégie de dispatch — puis erre sans jamais faire demi-tour sauf en cul-de-sac ; ensuite il va chercher le client, le prend à bord, puis roule
 * jusqu'au dépôt, chaque fois par la route la plus rapide. Il s'arrête une minute simulée à la prise
 * en charge et au dépôt, le temps que le client monte ou descende.
 */
public final class Uber implements Agent {

	private final String id;
	private final CityMap map;
	private final Movement movement;
	private final Random random;
	private final UberRequests requests;
	private volatile Dispatch dispatch;

	private final Deque<Integer> route = new ArrayDeque<>();
	private Customer customer;
	private boolean onBoard;
	private int stopTicksLeft;
	private int previousNode = -1;

	// Un Uber transporte un client (ou un groupe qui voyage ensemble) à la fois.
	public static final int CAPACITY = 1;

	// Pour Q6
	public enum Dispatch {
		// Le client le plus proche de l'Uber.
		NEAREST,
		// Le client qui attend depuis le plus longtemps (ordre d'arrivée).
		FIFO,
	}

	public Uber(
		String id,
		CityMap map,
		int startNode,
		Random random,
		UberRequests requests
	) {
		this(id, map, startNode, random, requests, Dispatch.NEAREST);
	}

	public Uber(
		String id,
		CityMap map,
		int startNode,
		Random random,
		UberRequests requests,
		Dispatch dispatch
	) {
		this.id = id;
		this.map = map;
		this.movement = new Movement(map, startNode);
		this.random = random;
		this.requests = requests;
		this.dispatch = dispatch;
	}

	@Override
	public void update(long currentTick) {
		if (customer == null) {
			claimRequest();
		}
		if (stopTicksLeft > 0) {
			stopTicksLeft--; // arrêté le temps que le client monte ou descende
		} else if (movement.isIdle()) {
			if (customer != null && route.isEmpty()) {
				arrive(currentTick);
				stopTicksLeft = Time.STOP_DWELL_TICKS - 1; // ce tick compte déjà dans l'arrêt
			} else if (!route.isEmpty()) {
				movement.headTo(route.poll());
			} else if (customer == null) {
				wanderToRandomNeighbor();
			}
		}
		movement.step();
	}

	/**
	 * Essaie de réserver une demande selon la stratégie : la plus proche (NEAREST) ou la plus ancienne
	 * (FIFO). Un autre Uber peut gagner n'importe laquelle.
	 */
	private void claimRequest() {
		if (dispatch == Dispatch.FIFO) {
			claimOldestRequest();
			return;
		}
		claimNearestRequest();
	}

	/**
	 * Essaie les demandes de la plus ancienne à la plus récente ; la file est déjà triée par
	 * {@code waitingSince}, donc le premier {@code tryClaim()} réussi suffit.
	 */
	private void claimOldestRequest() {
		for (Customer candidate : requests.open()) {
			if (candidate.tryClaim()) {
				customer = candidate;
				onBoard = false;
				driveTo(candidate.currentRide().from());
				return;
			}
		}
	}

	/**
	 * Essaie les demandes ouvertes de la plus proche à la plus lointaine ; un autre Uber peut gagner n'importe laquelle.
	 */
	private void claimNearestRequest() {
		Node here = map.node(movement.targetNode());
		List<Customer> byDistance = requests
			.open()
			.stream()
			.sorted(
				Comparator.comparingDouble(c ->
					here.distanceTo(map.node(c.currentRide().from()))
				)
			)
			.toList();
		for (Customer candidate : byDistance) {
			if (candidate.tryClaim()) {
				customer = candidate;
				onBoard = false;
				driveTo(candidate.currentRide().from());
				return;
			}
		}
	}

	/** À la prise en charge : prend le client à bord. Au dépôt : le fait descendre et redevient libre. */
	private void arrive(long currentTick) {
		if (!onBoard) {
			customer.pickedUp(currentTick);
			onBoard = true;
			driveTo(customer.currentRide().to());
		} else {
			customer.droppedOff(currentTick);
			customer = null;
			onBoard = false;
		}
	}

	/** Planifie la route à partir de l'endroit où l'Uber sera de nouveau arrêté. */
	private void driveTo(int destination) {
		route.clear();
		List<Integer> nodes = Roads.fastestRoute(
			map,
			movement.targetNode(),
			destination
		);
		route.addAll(nodes.subList(1, nodes.size()));
	}

	/** N'importe quel voisin sauf celui qu'il vient de quitter, sauf en cul-de-sac. */
	private void wanderToRandomNeighbor() {
		int here = movement.currentNode();
		int[] neighbors = map.neighbors(here);
		int next;
		do {
			next = neighbors[random.nextInt(neighbors.length)];
		} while (next == previousNode && neighbors.length > 1);
		previousNode = here;
		movement.headTo(next);
	}

	public VehicleView view() {
		return new VehicleView(
			id,
			VehicleView.Kind.UBER,
			0,
			movement.previousX(),
			movement.previousY(),
			movement.x(),
			movement.y(),
			onBoard ? 1 : 0,
			CAPACITY,
			customer == null
		);
	}

	public String id() {
		return id;
	}

	public int currentNode() {
		return movement.currentNode();
	}

	// Le nœud vers lequel il roule : c'est de là que le dispatcher mesure la distance à un client.
	public int targetNode() {
		return movement.targetNode();
	}

	/**
	 * Client attribué par le dispatcher central : le réserve et part vers son arrêt.
	 *
	 * @return false si le client a déjà été réservé entre-temps
	 */
	public boolean assign(Customer customer) {
		if (!customer.tryClaim()) {
			return false;
		}
		this.customer = customer;
		onBoard = false;
		driveTo(customer.currentRide().from());
		return true;
	}

	public boolean isFree() {
		return customer == null;
	}

	// Changeable à chaud : le tableau de bord permet de comparer les stratégies sans relancer.
	public void setDispatch(Dispatch dispatch) {
		this.dispatch = dispatch;
	}
}
