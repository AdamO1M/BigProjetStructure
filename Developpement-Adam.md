Développement de Adam

Q5 (★) : Portrait du graphe

Fait par : Adam
Où : `CityMap.portrait()`, `GraphPortrait`, affichage dans `Main`

Ma reponse:
La ville est stockée en listes d'adjacence (`int[][] neighbors` dans `CityMap`) : `neighbors[i]` contient seulement les voisins du nœud `i`.
Avec 811 nœuds et 917 tronçons, cela donne 1 834 entrées (2 par tronçon), alors qu'une matrice d'adjacence en aurait 811 × 811 = 657 721, presque toutes vides.
Le graphe est tres creux (emviron 2 voisins par nœud), donc les listes sont bien plus économes en mémoire : O(N + A) contre O(N²).
La méthode `CityMap.portrait()` calcule le degré moyen, l'intersection la plus connectée et les culs-de-sac en un seul parcours des intersections, avec `neighbors[id].length` : O(N) en temps.
Résulat sur la ville par defaut : degré moyen 4,65, intersection 14 la plus connectée (7 voisins), 0 cul-de-sac.
Seules les intersections sont comptées : un point de route a toujours 2 voisins et fausserait la moyenne.

Q7 (★★) : Mémoriser les itinéraires
Fait par : Adam
Où : TripPlanner.java

Les itinéraires sont gardés dans une `ConcurrentHashMap<StopPair, List<BusRide>>`. La clé est un record `StopPair(origin, destination)`, dont `equals`/`hashCode` comparent le contenu (un `int[]` comparerait les adresses).
Le cache n'a jamais besoin d'être vidé : un trajet ne dépend que du départ, de l'arrivée, de la carte et de `transferMinutes`, qui ne changent pas.
Il y a 51 arrêts, donc au plus 51 × 50 = 2 550 paires, soit environ 250 octets chacune : au plus 0,6 Mo.
Une lecture coûte O(1) en moyenne, alors que Dijkstra coûte O((N + S) log N) : il n'est plus exécuté qu'une fois par paire.
`planByBus` n'est appelée que par le thread du moteur (via `CustomerSpawner`), donc une `HashMap` suffirait aujourd'hui. J'ai gardé une `ConcurrentHashMap` avec `computeIfAbsent`, parce que la classe promettait d'être utilisable depuis n'importe quel thread.
Les listes sont immuables (`List.copyOf`), car elles sont partagées entre tous les appels.
Mesure sur 10 000 appels : 169 ms avant, 86 ms après, avec la même empreinte des résultats. Le gain est modéré parce que ces appels visent seulement 2 550 paires, dont chacune est calculée une première fois.


