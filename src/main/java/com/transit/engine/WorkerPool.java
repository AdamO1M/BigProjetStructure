package com.transit.engine;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

/**
 * Q13 : les threads qui font les phases parallèles du tick, à la place de {@code parallelStream()}.
 *
 * <p>Le pool est créé une seule fois, avec un nombre fixe de threads ({@code engine.workerThreads}).
 * À chaque phase, la liste est coupée en autant de tranches que de threads ; chaque tranche devient
 * une tâche, et {@link ExecutorService#invokeAll} ne rend la main qu'une fois toutes les tâches finies.
 * Tout ce que les tâches ont écrit est alors visible par le thread du moteur (<i>happens-before</i>).
 *
 * <p>Les threads sont des démons : ils n'empêchent pas le programme (ou les tests) de se terminer.
 */
final class WorkerPool implements AutoCloseable {

	private final int threads;
	private final ExecutorService executor;

	WorkerPool(int threads) {
		if (threads < 1) {
			throw new IllegalArgumentException("threads must be >= 1");
		}
		this.threads = threads;
		AtomicInteger number = new AtomicInteger();
		this.executor = Executors.newFixedThreadPool(threads, task -> {
			Thread thread = new Thread(
				task,
				"simulation-worker-" + number.incrementAndGet()
			);
			thread.setDaemon(true);
			return thread;
		});
	}

	/**
	 * Applique {@code action} à chaque élément, en parallèle, et attend que tout soit fini.
	 * La liste ne doit pas changer pendant l'appel (le moteur ne la modifie qu'au bilan).
	 */
	<T> void forEach(List<T> items, Consumer<T> action) {
		List<Callable<Void>> tasks = new ArrayList<>(threads);
		for (List<T> slice : slices(items)) {
			tasks.add(() -> {
				slice.forEach(action);
				return null;
			});
		}
		waitForAll(tasks);
	}

	/** Coupe la liste en au plus {@code threads} tranches de tailles presque égales (écart d'un élément). */
	private <T> List<List<T>> slices(List<T> items) {
		List<List<T>> slices = new ArrayList<>(threads);
		int count = Math.min(threads, items.size());
		for (int i = 0; i < count; i++) {
			int from = i * items.size() / count;
			int to = (i + 1) * items.size() / count;
			slices.add(items.subList(from, to));
		}
		return slices;
	}

	/** Lance les tâches, attend leur fin, et relance sur le moteur une erreur levée dans une tâche. */
	private void waitForAll(List<Callable<Void>> tasks) {
		try {
			for (Future<Void> done : executor.invokeAll(tasks)) {
				done.get();
			}
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		} catch (ExecutionException e) {
			if (e.getCause() instanceof RuntimeException cause) {
				throw cause;
			}
			throw new IllegalStateException(e.getCause());
		}
	}

	int threads() {
		return threads;
	}

	/** Arrête les threads. Appelé quand la boucle du moteur se termine. */
	@Override
	public void close() {
		executor.shutdownNow();
	}
}
