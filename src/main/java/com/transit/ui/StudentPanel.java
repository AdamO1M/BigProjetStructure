package com.transit.ui;

import com.transit.engine.Snapshot;
import com.transit.engine.Snapshot.Stats;
import com.transit.trip.ServiceArea;
import java.awt.Component;
import java.awt.Font;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;

/**
 * La boîte « Vos fonctionnalités » du tableau de bord : c'est ici que les questions de
 * développement affichent leurs résultats (voir {@code docs/QUESTIONS.md}).
 *
 * <p>Pour afficher quelque chose : ajoutez une ligne à la liste dans {@link #refresh(Snapshot)}.
 * Si une donnée n'est pas encore dans le {@link Snapshot}, ajoutez-la d'abord dans
 * {@code Snapshot.capture} (thread du moteur), puis lisez-la ici (thread de l'interface).
 */
class StudentPanel extends JPanel {

	private static final Font FONT = new Font("SansSerif", Font.PLAIN, 12);
	/** Largeur du texte, en pixels, pour qu'il passe à la ligne dans la boîte. */
	private static final int TEXT_WIDTH = 210;
	private static final String EMPTY =
		"Vos fonctionnalités s'afficheront ici. " +
		"Voir docs/QUESTIONS.md et les TODO Q1 à Q15 dans le code.";

	private final List<JLabel> labels = new ArrayList<>();

	StudentPanel() {
		setBackground(Palette.BACKGROUND);
		setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
		setAlignmentX(Component.LEFT_ALIGNMENT);
		setBorder(
			BorderFactory.createCompoundBorder(
				BorderFactory.createLineBorder(Palette.WAITING_BUS),
				BorderFactory.createEmptyBorder(6, 8, 6, 8)
			)
		);
	}

	void refresh(Snapshot snapshot) {
		List<String> lines = new ArrayList<>();
		Snapshot.Stats stats = snapshot.stats();
		// TODO Q1 : plus longue attente avant de monter
		lines.add(
			String.format(
				"Q1: Plus longue attente : %.2f min",
				stats.longestWaitMinutes()
			)
		);
		// FAIT Q2 : clients en attente, ligne par ligne
		addWaitingByLine(lines, stats.waitingByLine());
		// TODO Q3 : taux d'occupation moyen des bus et bus le plus chargé
		// TODO Q8 : nombre de clients qui ont abandonné
		// TODO Q9 : statistiques des lignes calculées en SQL (ou dans la console)
		// FAIT Q10 : nombre d'intersections dans la zone de K minutes autour de l'arrêt le plus desservi
		addServiceArea(lines, stats.serviceArea());
		// TODO Q11 : les 10 derniers événements, le plus récent en haut
		show(lines.isEmpty() ? List.of(EMPTY) : lines);
	}

	/**
	 * Q2 : une ligne d'affichage par ligne de bus, triée par numéro. Le {@code TreeMap} trie la petite
	 * table (une entrée par ligne de bus) ici, sur l'EDT ; le comptage, lui, reste dans le moteur.
	 * Une ligne de bus sans client en attente n'est pas affichée.
	 */
	private static void addWaitingByLine(
		List<String> lines,
		Map<Integer, Integer> waitingByLine
	) {
		if (waitingByLine.isEmpty()) {
			lines.add("Q2: Aucun client n'attend un bus");
			return;
		}
		new TreeMap<>(waitingByLine).forEach((line, count) ->
			lines.add(
				String.format(
					"Q2: Ligne %d : %d client%s",
					line,
					count,
					count > 1 ? "s" : ""
				)
			)
		);
	}

	/** Q10 : la taille de la zone desservie, calculée une fois au démarrage par le moteur. */
	private static void addServiceArea(List<String> lines, ServiceArea area) {
		lines.add(
			String.format(
				"Q10: Zone de %d min autour de l'arrêt %d : %d intersections",
				area.minutes(),
				area.stop(),
				area.size()
			)
		);
	}

	/** Du HTML de largeur fixe : Swing passe alors à la ligne au lieu de couper le texte. */
	private static String wrapped(String text) {
		return (
			"<html><div style='width:" +
			TEXT_WIDTH +
			"px'>" +
			text +
			"</div></html>"
		);
	}

	/** Remplace le contenu de la boîte par ces lignes (réutilise les étiquettes existantes). */
	private void show(List<String> lines) {
		while (labels.size() < lines.size()) {
			JLabel label = new JLabel();
			label.setFont(FONT);
			label.setForeground(Palette.TEXT);
			labels.add(label);
			add(label);
		}
		for (int i = 0; i < labels.size(); i++) {
			labels
				.get(i)
				.setText(i < lines.size() ? wrapped(lines.get(i)) : "");
			labels.get(i).setVisible(i < lines.size());
		}
	}
}
