5 sections (metrics, engine, ui, map, questions transversales)



Q6.

Question 1 : pourquoi compteur++ perd des mises à jour

Réponse
`compteur++` n'est pas une seule opération. La machine fait trois étapes : lire la valeur en mémoire, ajouter 1 dans un registre, puis réécrire le résultat.
Si deux threads lisent tous les deux 10, chacun calcule 11 et chacun écrit 11. Il y a eu deux incréments, mais le compteur n'a pris qu'un de plus : une mise à jour est perdue. Ça arrive dès que l'ordonnanceur coupe un thread entre la lecture et l'écriture, ce qui est fréquent quand des milliers de clients sont traités en parallèle.

Question 2 : LongAdder plutôt que AtomicLong

Réponse
Avec un `AtomicLong`, tous les threads font un `compareAndSet` sur la même variable. Quand beaucoup de threads écrivent en même temps, la plupart des CAS échouent et doivent recommencer.
`LongAdder` répartit le compte sur plusieurs cellules : chaque thread incrémente plutôt la sienne, donc ils se gênent beaucoup moins. `sum()` additionne les cellules au moment de la lecture. Ici, les clients écrivent sans arrêt pendant la phase parallèle, et l'interface ne lit qu'une fois par tick dans `Snapshot.capture` : c'est exactement le cas où `LongAdder` est meilleur.
`AtomicLong` est meilleur quand on lit souvent (le `sum()` d'un `LongAdder` parcourt toutes les cellules), quand il y a peu de contention, ou quand on a besoin d'une opération atomique sur la valeur entière, comme un maximum. C'est pour ça que Q1 garde la plus longue attente dans un `AtomicLong` avec `accumulateAndGet`.

Question 3 : l'expérience avec un long

Réponse
J'ai lancé `MetricsRaceTest` et `BoardingRaceTest` : les deux passent.
J'ai ensuite remplacé temporairement le `LongAdder` de `delivered` par un `long` (avec `delivered++`) et relancé. `MetricsRaceTest` échoue : `expected: <800000> but was: <671818>`. Sur 8 threads × 100 000 livraisons, environ 128 000 incréments ont été perdus. `BoardingRaceTest` passe toujours, parce qu'il teste `Bus.tryBoard()`, qui n'utilise pas `Metrics`.
J'ai remis le `LongAdder` après l'expérience.


Q7.

Question 1 : les 4 phases d'un tick

Réponse
Dans `Simulation.tick()` :
1. Bus : chaque bus avance avec `bus.update(tick)`, un par un, sur le thread du moteur. Ensuite `busStops.refresh(buses)` note quels bus sont arrêtés à quel arrêt.
2. Uber : `uberRequests.refresh(customers)` reconstruit la liste des demandes, le `Dispatcher` (Q12) assigne les Uber libres sur le thread du moteur, puis les Uber roulent en parallèle.
3. Clients : en parallèle, en deux temps. D'abord tous les clients arrivés descendent (`getOffIfArrived`), puis ceux qui attendent essaient de monter (`boardIfPossible`). Descendre avant de monter libère les places tout de suite.
4. Bilan, sur le thread du moteur : on retire les clients arrivés, `spawner.nextTrips()` crée les nouveaux clients, puis `publishSnapshot()` publie un `Snapshot`.
Seules les phases 2 et 3 sont parallèles. Ce sont les phases où il y a beaucoup d'agents indépendants, et les endroits où ils se disputent quelque chose sont protégés (`Bus.tryBoard()`, `Customer.tryClaim()`, `LongAdder`). Les phases 1 et 4 modifient des listes partagées (`busStops`, `customers`) ou utilisent le `Random` du spawner : en parallèle, ce seraient des races. Garder les races dans deux phases seulement rend le code plus facile à vérifier.
Depuis Q13, les phases 2 et 3 utilisent `WorkerPool.forEach` (un `ExecutorService` et `invokeAll`) au lieu de `parallelStream()`.

Question 2 : le rythme fixe de run()

Réponse
`run()` garde une échéance `nextTick`. Après chaque tick, elle avance d'une période (`tickPeriodNanos()`, 50 ms en ×1 à 20 ticks/s), et le thread dort avec `LockSupport.parkNanos` jusqu'à cette échéance. Comme l'échéance avance d'une période fixe au lieu de « maintenant + période », un tick un peu lent ne décale pas tous les suivants.
Si le moteur est en retard, il ne dort pas : il enchaîne les ticks pour rattraper. Si le retard dépasse `MAX_LAG_NANOS` (250 ms), il abandonne l'arriéré et repart de maintenant (`nextTick = System.nanoTime()`). Sans ça, après une pause du système, il ferait une rafale de ticks d'un coup et la simulation accélérerait brusquement.

Question 3 : le rythme du moteur du tableau de bord

Réponse
`DashboardPanel.refresh()` est appelé environ 60 fois par seconde. Une fois par seconde (`now - lastMeasureNanos >= 1_000_000_000L`), il calcule le nombre de ticks faits depuis la dernière mesure (`snapshot.tick() - lastTick`) divisé par le temps écoulé. Il compare ce chiffre à `ticksPerSecond() × speed()`.
Un rythme sous la cible veut dire qu'un tick prend plus de temps que sa période : le moteur ne suit plus et la simulation avance moins vite que demandé. Dans mes mesures, même `stress-test` tient 320 ticks/s en ×16.

Question 4 : les threads dans le débogueur

Réponse
Une remarque d'abord : un point d'arrêt dans `Customer.update` ne s'arrête jamais, parce que `Simulation.tick()` n'appelle pas `update`. Le moteur appelle directement `getOffIfArrived` et `boardIfPossible` (deux temps séparés). Il faut mettre le point d'arrêt dans `boardIfPossible`.
Les threads qu'on voit : `main` (qui se termine après avoir lancé la fenêtre), `simulation-engine`, `AWT-EventQueue-0` (l'EDT de Swing) et les threads internes de la JVM (`Reference Handler`, `Finalizer`, `Signal Dispatcher`, `Common-Cleaner`...).
Avec le code d'origine, on voit aussi `ForkJoinPool.commonPool-worker-1` à `-3` : `parallelStream` utilise le pool commun, et le code des clients s'exécute soit sur ces threads, soit sur `simulation-engine` lui-même. Depuis Q13, on voit `simulation-worker-1` à `-4` à la place, et c'est l'un d'eux qui exécute `boardIfPossible`.
J'ai vérifié la liste des threads avec `Thread.getAllStackTraces()` pendant que le moteur tournait, sans la fenêtre (donc sans `AWT-EventQueue-0`).

Question 5 : les structures partagées

Réponse

| Donnée | Qui écrit | Qui lit | Ce qui rend l'accès sûr |
|--------|-----------|---------|-------------------------|
| `Bus.passengers` | les threads des clients (`tryBoard()` à la montée, `alight()` à la descente) | les clients, le moteur (`isFull()`, `view()`) | `AtomicInteger` ; `tryBoard()` fait une boucle de `compareAndSet` |
| `Customer.state` | les clients (phase 3), les Uber (`pickedUp`, `droppedOff` en phase 2), le moteur (le `Dispatcher` appelle `tryClaim()`) | le moteur (`removeIf`, `Snapshot.capture`), les Uber | `AtomicReference` ; `tryClaim()` fait un `compareAndSet(WAITING, ASSIGNED)` |
| compteurs de `Metrics` | les clients et les Uber (montées, livraisons, tarifs) | le moteur, dans `Snapshot.capture` | `LongAdder` (et `AtomicLong` pour la plus longue attente) |
| `Simulation.snapshot` | le moteur, une fois par tick | l'EDT (carte et tableau de bord) | champ `volatile` et `Snapshot` immuable |
| `speed`, `paused` | l'EDT (boutons) | le moteur, dans `run()` | champs `volatile` |

Question 6 : snapshot volatile sans verrou

Réponse
Le moteur construit un `Snapshot` complet, puis l'écrit dans le champ `volatile` en une seule écriture de référence. Une écriture `volatile` arrive-avant toute lecture qui voit cette valeur : l'EDT qui lit la nouvelle référence voit aussi tout ce qui a été écrit dans l'objet avant. Comme le `Snapshot` ne change plus jamais ensuite (record, listes copiées avec `List.copyOf`), il n'y a rien d'autre à protéger. Il n'y a jamais deux écrivains, donc pas besoin de verrou.
Sans `volatile`, l'EDT pourrait continuer à voir un ancien snapshot longtemps (la valeur reste dans un cache ou un registre), ou voir la nouvelle référence avant que les champs de l'objet soient visibles. Si `Snapshot` était modifiable, l'interface pourrait lire un monde à moitié mis à jour : par exemple un bus déjà avancé avec ses passagers de l'ancien tick, ou une liste modifiée pendant qu'on la parcourt (`ConcurrentModificationException`).


Q8.

Question 1 : la ville dessinée une seule fois

Réponse
La ville (routes, lignes, arrêts, numéros) ne change jamais. `MapRenderer.render` la dessine une fois dans une `BufferedImage`, et `SimulationPanel.paintComponent` ne fait que copier cette image (`drawImage`) à chaque image. Elle n'est redessinée que si la taille de la fenêtre change.
Redessiner les 917 tronçons de la ville par défaut, plus les lignes et les arrêts, avec l'anticrénelage, 60 fois par seconde, coûterait des dizaines de milliers d'opérations de dessin par seconde sur l'EDT. L'EDT gère aussi les clics : l'interface deviendrait lente, et le dessin des véhicules prendrait du retard.

Question 2 : un mouvement fluide à 20 ticks par seconde

Réponse
Chaque `VehicleView` contient la position du tick précédent (`previousX`, `previousY`) et la position actuelle. Dans `SimulationPanel.drawVehicles` :
`alpha = clamp((System.nanoTime() - snapshot.publishedAtNanos()) / snapshot.tickPeriodNanos(), 0, 1)`
C'est la fraction de la période de tick déjà écoulée depuis la publication du snapshot. La position dessinée est `previous + (actuelle - previous) × alpha`. Entre deux ticks, l'interface dessine environ 3 images, et le véhicule avance un peu à chacune au lieu de sauter d'un coup.

Question 3 : qui appelle DashboardPanel.refresh()

Réponse
Le `javax.swing.Timer` créé dans le constructeur de `MainWindow`, toutes les `FRAME_MILLIS` = 16 ms, soit environ 60 fois par seconde. Un `Timer` Swing exécute son action sur l'EDT, donc `refresh()` tourne sur l'EDT. La même action appelle aussi `canvas.repaint()`.

Question 4 : afficher une nouvelle statistique

Réponse
C'est le chemin que j'ai suivi pour Q2 :
1. Le moteur calcule la donnée sur son thread. Pour une valeur qui s'accumule, on ajoute un compteur dans `Metrics` ; pour une photo de l'état actuel, on la calcule dans `Snapshot.capture` (Q2 compte les clients par ligne pendant le parcours des clients).
2. On ajoute un champ au record `Snapshot.Stats` (`waitingByLine`), copié de façon immuable (`Map.copyOf`).
3. `Snapshot.capture` passe la valeur au constructeur de `Stats`.
4. `StudentPanel.refresh(snapshot)` lit `snapshot.stats().waitingByLine()` sur l'EDT et ajoute ses lignes de texte.
L'interface ne lit jamais les agents directement, seulement le `Snapshot`.


Q9.

Question 1 : l'échantillonnage de Poisson

Réponse
`RoadLayout.sampleIntersections` fait du « lancer de fléchettes » : `SAMPLING_ATTEMPTS` = 30 000 fois, il tire un point au hasard dans la ville (sauf une marge de 150 px au bord). Il garde le point seulement s'il est à au moins `city.intersectionSpacing()` de tous les points déjà gardés.
Il n'y a pas d'amas parce que deux intersections ne peuvent jamais être plus proches que cette distance minimale. Avec 30 000 essais, presque tous les trous assez grands finissent aussi par recevoir un point, donc la ville est remplie de façon assez régulière. Un simple tirage au hasard, sans cette règle, ferait des groupes serrés et des zones vides.

Question 2 : la règle de Gabriel et les tests

Réponse
Deux intersections i et j sont reliées si et seulement si aucune autre intersection n'est dans le cercle qui a le segment [i, j] comme diamètre (`circleIsEmpty`).
`graphIsConnected` lance un parcours depuis le nœud 0 (`reachableFrom`) et vérifie qu'il atteint tous les nœuds de la carte : on peut aller partout.
`roadsNeverCrossOutsideIntersections` prend chaque paire de tronçons qui n'ont pas de bout commun et vérifie avec `properlyIntersect` (un test d'intersection de segments) qu'ils ne se croisent pas. Deux routes ne se coupent donc jamais au milieu, seulement à une intersection. Le test compare toutes les paires, en O(T²).

Question 3 : quand transit.db est régénéré

Réponse
`MapStore.loadOrGenerate` calcule une empreinte : `"v" + SCHEMA_VERSION + " seed=" + seed + " " + city`, par exemple « v3 seed=42 City[width=2274, ...] ». Elle regroupe la version du schéma, la graine et tous les réglages `city.*`.
Il lit l'empreinte stockée dans la table `meta`. Si elle est différente, ou si la table n'existe pas (nouveau fichier, ancien schéma), il régénère la ville avec `MapGenerator.generate` et réécrit toutes les tables avec la nouvelle empreinte. Sinon, il charge la ville depuis la base.
Changer `seed` ou une clé `city.*` régénère donc la carte. Changer les bus, les Uber ou les clients ne la régénère pas.

Question 4 : aucun accès SQLite pendant la simulation

Réponse
Un accès à SQLite passe par le disque. Ça prend des millisecondes, parfois beaucoup plus, et le temps n'est pas prévisible. Le moteur a 50 ms par tick en ×1 et environ 3 ms en ×16 : une seule requête pourrait lui faire rater son rythme. Une connexion JDBC n'est pas faite non plus pour être partagée entre les threads des phases parallèles.
Toute la ville est donc chargée une fois en mémoire au démarrage, dans un `CityMap` immuable que tous les threads lisent sans verrou. SQLite ne sert qu'« à froid », avant ou après la simulation.


Q10.

Question 1 : le graphe des dépendances

Réponse
D'après les README des paquetages et les imports :
- `model` : ne dépend de rien. Tous les autres en dépendent.
- `graph` et `settings` : ne dépendent de rien.
- `metrics` → `model`
- `trip` → `model`, `graph`
- `map` → `model`, `graph`, `settings`
- `agent` → `model`, `trip`, `metrics`
- `engine` → `agent`, `trip`, `metrics`, `model`, `settings`
- `ui` → `engine`, `agent`, `model` (et `trip` depuis Q10, pour `ServiceArea`)
- `Main` (à la racine) relie tout : `settings`, `map`, `engine`, `ui`.

Aucune flèche ne va vers `ui`, parce que le moteur ne doit pas savoir qu'il y a une fenêtre. C'est l'interface qui vient chercher le dernier `Snapshot` (`simulation::snapshot` passé à `SimulationPanel`), le moteur ne lui envoie rien. On peut donc tester tout le moteur sans fenêtre : c'est ce que font `SimulationTest` et `ScenariosRunTest`.

Question 2 : une classe bien écrite, une classe difficile

Réponse
Bien écrite : `Metrics`. Elle a une seule idée (les compteurs), chaque méthode fait une ligne ou deux avec un nom du domaine (`recordBoarding`, `recordDelivery`, `averageTripMinutes`), et le Javadoc explique le seul choix pas évident (`LongAdder` plutôt que `AtomicLong`). Elle ne dépend que de `model`.
Difficile à lire : `DashboardPanel`. Elle fait plus de 200 lignes alors que la règle du projet dit environ 150. Le constructeur est une longue suite de `add(...)`, et `refresh()` mélange plusieurs idées : l'horloge, la mesure du rythme du moteur et la mise à jour de toutes les étiquettes. On pourrait sortir la mesure du rythme dans une petite classe et regrouper les étiquettes par section, comme `FleetPanel` et `FaresSection` le font déjà.

Question 3 : ajouter un vélo en libre-service

Réponse
À créer :
- `agent/Bike` : un agent qui possède un `Movement`, comme `Bus` et `Uber` (composition, pas d'héritage).
- `trip/BikeRide` : un nouveau type de course, ajouté au `permits` de l'interface `sealed Ride`. Le compilateur signale alors chaque `switch` sur `Ride` qui ne gère pas encore le vélo (par exemple `Snapshot.view`).
- des stations de vélos : dans `CityMap` (comme `isStop`), placées par `MapGenerator` et enregistrées par `MapStore` (une nouvelle table, avec un `SCHEMA_VERSION` augmenté).

À modifier :
- `Customer` : prendre et rendre un vélo selon son état.
- `TripPlanner` ou `CustomerSpawner` : décider quand un trajet se fait à vélo.
- `Fares` et `Metrics` : le prix et les compteurs des courses à vélo.
- `Settings`, `Keys` et `simulation.properties` : `fleet.bikes`, `fares.bike`...
- `Simulation` : créer les vélos et les faire avancer dans une phase.
- `VehicleView.Kind`, `VehicleRenderer`, `Palette` et `DashboardPanel` : dessiner les vélos et afficher leurs chiffres.
