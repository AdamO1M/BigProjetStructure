Développement de Hamdan

Q2 (★) : Les clients par ligne

Fait par : Hamdan
Où : `Snapshot.capture()` et `Snapshot.countByLine()`, champ `waitingByLine` de `Snapshot.Stats`, affichage dans `StudentPanel.addWaitingByLine()`

Ma reponse:
Pendant le parcours des clients que `Snapshot.capture` faisait déjà, chaque client qui attend un bus est ajouté au compte de sa ligne avec `waitingByLine.merge(ligne, 1, Integer::sum)`. Les clients qui attendent un Uber ne comptent pas.
Il n'y a donc qu'un seul parcours des clients, sur le thread du moteur : O(n) en temps pour n clients, avec un `merge` en O(1) en moyenne dans la `HashMap`. En mémoire, la table a une entrée par ligne de bus, soit au plus 7 dans la ville par défaut : O(L).
La table est copiée avec `Map.copyOf` dans le constructeur de `Stats`, donc l'interface reçoit une table immuable qu'elle peut lire sans risque depuis l'EDT.
Un `TreeMap` donnerait directement les lignes triées, mais chaque ajout coûterait O(log L) au lieu de O(1), et ce serait payé à chaque client, à chaque tick. J'ai gardé la `HashMap` dans le moteur et je trie seulement à l'affichage, avec `new TreeMap<>(waitingByLine)` : O(L log L), avec L = 7, donc rien du tout.
Une ligne sans client en attente n'apparaît pas dans la table. J'ai choisi de ne rien afficher pour elle plutôt que « 0 client ».
Vérification sur la ville par défaut à 16:00 : {14=10, 22=5, 25=4, 29=8, 62=2, 63=3, 91=5}. La somme fait 37, le même nombre que les clients qui attendent un bus.
Dans `terminus-populaires`, les lignes 29 (13 clients) et 14 (10 clients) ressortent nettement, les autres en ont 5 ou moins.

Q10 (★★) : La zone desservie par un arrêt

Fait par : Hamdan
Où : nouvelle classe `trip/ServiceArea`, calcul au démarrage dans le constructeur de `Simulation`, affichage dans `StudentPanel.addServiceArea()`, couleur dans `MapRenderer.drawStops()` (bonus) et `Palette.SERVICE_AREA`

Ma reponse:
`ServiceArea.distancesFrom(map, start)` fait un parcours en largeur avec une `ArrayDeque`. Un `int[]` rempli de -1 sert à la fois de distance et de « déjà vu ». Un nœud reçoit sa distance au moment où il entre dans la file, donc il n'y entre qu'une seule fois.
La file sort les nœuds dans l'ordre de leur distance parce qu'elle est FIFO : quand on sort un nœud à la distance d, on ajoute ses voisins à la distance d + 1 derrière tous ceux qui sont déjà à d. Toute la couche d sort donc avant la couche d + 1. Comme chaque tronçon prend une minute, la distance en tronçons est aussi la distance en minutes.
Complexité : O(N + T) en temps, avec N nœuds et T tronçons (chaque nœud entre une fois dans la file, chaque tronçon est regardé deux fois, une fois par bout). En mémoire, O(N) pour le tableau et la file.
L'arrêt de départ est celui où passent le plus de lignes (`ServiceArea.busiestStop`, avec `map.linesAt(id).size()`). Le rayon est la constante `ServiceArea.MINUTES = 10`.
La ville ne change pas, donc la zone est calculée une seule fois, dans le constructeur de `Simulation`, puis passée au `Snapshot` (le même objet immuable à chaque tick). L'interface la lit dans le `Snapshot`, comme les autres données.
Résultat sur la ville par défaut : l'arrêt 1 (lignes 14, 29 et 63) a 16 intersections dans sa zone de 10 minutes. C'est peu parce que la ville a 811 nœuds mais seulement 80 intersections : les points de route entre deux intersections coûtent aussi une minute chacun.
Bonus : `MapRenderer` dessine en bleu les simples intersections de la zone. Les arrêts gardent leur dessin habituel pour qu'on les reconnaisse encore.
Le test `ServiceAreaTest` vérifie les distances sur `TestMaps.street()` ({0, 1, 2, 3, 3} depuis le nœud 0) et qu'avec K = 0 la zone ne contient que l'arrêt de départ.
Note : `ui` utilise maintenant `trip.ServiceArea`. La dépendance reste à sens unique, `trip` ne connaît pas `ui`.

Q13 (★★★) : Remplacer parallelStream

Fait par : Hamdan
Où : nouvelle classe `engine/WorkerPool`, phases 2 et 3 de `Simulation.tick()`, clé `engine.workerThreads` dans `Settings` et `simulation.properties`

Ma reponse:
`WorkerPool` crée un `ExecutorService` à taille fixe une seule fois, dans le constructeur de `Simulation`. Le nombre de threads vient de la clé `engine.workerThreads` (4 par défaut, de 1 à 64). Les threads s'appellent `simulation-worker-1` à `simulation-worker-N` et ce sont des démons, donc ils ne bloquent pas la fermeture du programme ni la fin des tests.
À chaque phase, `WorkerPool.forEach` coupe la liste en N tranches avec `subList` (les tailles diffèrent d'au plus un élément), fait une tâche `Callable` par tranche et les lance avec `invokeAll`. `invokeAll` ne rend la main qu'une fois toutes les tâches finies, donc le moteur ne passe à la phase suivante qu'après. Le moteur ne modifie la liste des clients qu'au bilan (phase 4), jamais pendant qu'on la découpe.
La phase des Uber et les deux temps des clients (descentes, puis montées) passent par `forEach`. Si une tâche lève une exception, `Future.get()` la relance sur le thread du moteur, comme le faisait `parallelStream`. Quand la boucle de `Simulation.run()` s'arrête, `workers.close()` arrête les threads.

Pourquoi le moteur voit les écritures des autres threads : le Javadoc de `java.util.concurrent` garantit que tout ce qu'une tâche fait arrive-avant (*happens-before*) le retour de `Future.get()` pour cette tâche. Le moteur appelle `get()` sur chaque `Future` renvoyé par `invokeAll`, donc tout ce que les threads ont écrit (places des bus, état des clients, compteurs) lui est visible après. Les races déjà gérées par `AtomicInteger`, `AtomicReference` et `LongAdder` restent gérées pareil : on change qui exécute le code, pas le code des agents.

Mesures sur `stress-test`, après 5 h simulées (environ 1 240 clients), sur une machine à 4 cœurs, sans la fenêtre :

| N | Rythme en ×16 (cible 320) | Ticks/s sans limite |
|---|---------------------------|---------------------|
| 1 | 320,0 | 3 708 |
| 2 | 320,0 | 3 738 |
| 4 | 320,0 | 3 142 |
| 8 | 320,0 | 3 274 |
| `parallelStream` (avant) | 320,0 | 4 297 |

En ×16, le moteur tient la cible avec toutes les valeurs de N : il a encore une grosse marge, même sur `stress-test`.
Sans limite de rythme, plus de threads ne va pas plus vite, et 4 ou 8 threads vont même un peu moins vite que 1 ou 2. Le travail d'un client pendant un tick est minuscule (quelques comparaisons), donc le coût de coordination (créer les tâches, réveiller les threads, attendre le plus lent) pèse plus que le calcul partagé. Avec 8 threads sur 4 cœurs, il y a en plus des changements de contexte.
`parallelStream` est plus rapide parce que le thread qui l'appelle travaille aussi (il prend une part du travail), et le pool commun équilibre les tranches par vol de travail. Avec `invokeAll`, le thread du moteur ne fait qu'attendre.
Les chiffres changeront sur un autre ordinateur, mais la conclusion devrait rester la même tant que le travail par client reste aussi petit.
