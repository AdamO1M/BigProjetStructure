package com.transit.model;

/**
 * Quelques chiffres qui décrivent la forme du réseau routier, calculés sur les intersections seulement
 * (un point de route a toujours deux voisins : il fausserait les moyennes).
 *
 * @param averageDegree       nombre moyen de voisins par intersection (0 s'il n'y a aucune intersection)
 * @param mostConnectedId     numéro de l'intersection qui a le plus de voisins (-1 s'il n'y en a aucune)
 * @param mostConnectedDegree son nombre de voisins
 * @param deadEnds            nombre de culs-de-sac : les intersections qui n'ont qu'un seul voisin
 */
public record GraphPortrait(double averageDegree, int mostConnectedId, int mostConnectedDegree, int deadEnds) {
}