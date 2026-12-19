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

Q14 (★★★) : Route des Uber par BFS
Fait par : Adam
Où : Roads.java

`Roads.bfsRoute` parcourt le réseau en largeur avec une `ArrayDeque` et note le prédécesseur de chaque nœud dans un `int[] previous`, puis remonte de `to` jusqu'à `from` et inverse la liste. `fastestRoute` l'appelle, donc les Uber l'utilisent.
Le BFS visite les nœuds par couches : le premier chemin trouvé vers un nœud est celui qui a le moins de tronçons. Ça donne un plus court chemin seulement si tous les tronçons coûtent pareil.
Exemple où il se tromperait : A–B coûte 10, A–C coûte 1 et C–B coûte 1. Le BFS renvoie A → B (1 tronçon, coût 10), alors que A → C → B ne coûte que 2.
Complexité : le BFS est en O(N + S) (chaque nœud est mis dans la file une fois, chaque tronçon regardé une fois), alors que Dijkstra est en O((N + S) log N) à cause de la file de priorité.
Mesure sur 1 000 routes au hasard (3e passe) : Dijkstra 83 ms, BFS 10 ms, soit environ 8 fois plus rapide.
Sur 100 trajets au hasard, les deux donnent le même nombre de nœuds ; un test (`RoadsTest`) le vérifie. Un nœud est marqué dès qu'il entre dans la file : sinon il pourrait y être mis plusieurs fois.