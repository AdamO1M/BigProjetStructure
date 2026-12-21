# Même graine, clients différents

**Trouvé par** : Hamdan — **Corrigé par** : Hamdan — **Commit de la correction** : (à remplir)

## Symptôme
Deux lancements du même scénario, avec la même graine, ne font pas apparaître le même nombre de clients. Pourtant `SIMULATION.md` dit : « Même graine = même ville et mêmes arrivées de clients. »
Adam l'avait déjà remarqué dans `Simulation-Adam.md` : ses lancements donnaient 364, 361 et 372 clients. En faisant tourner `heure-de-pointe-continue` deux fois de suite, j'ai eu 1 186 puis 1 198 clients à 16:00.
Conséquence : on ne peut pas comparer deux scénarios proprement, parce qu'une partie de l'écart vient du hasard et pas des réglages.

## Étapes pour reproduire
1. Scénario `defaut`, sans toucher la vitesse.
2. Lancer la simulation deux fois jusqu'à 16:00 et noter « Clients apparus », ou plus simplement :
3. Créer deux `Simulation` avec `Settings.defaults()` et la même carte, appeler `tick()` 3 000 fois sur chacune (5 heures simulées), puis comparer `metrics().spawned()`.

## Résultat attendu / obtenu
Attendu : le même nombre de clients dans les deux simulations.
Obtenu : un nombre différent à chaque essai. Sur trois essais du test : 202 contre 208, 185 contre 196, 192 contre 209.

## Recherche
- La carte est toujours la même (même nombre de nœuds et de lignes), donc le problème n'est pas dans `MapGenerator`.
- Les clients sont créés par `CustomerSpawner.nextTrips()`, qui ne fait que des tirages dans son `Random` : à graine égale, il devrait toujours donner la même suite. Il fallait donc que quelqu'un d'autre utilise le même `Random`.
- Dans le constructeur de `Simulation`, un seul `Random random = new Random(settings.seed())` est créé, puis passé à chaque `Uber` et au `CustomerSpawner`.
- `Uber.wanderToRandomNeighbor()` tire dans ce `Random` quand un Uber libre erre. Or les Uber avancent en parallèle (phase 2 du tick). L'ordre et le nombre de tirages des Uber changent d'une exécution à l'autre, donc les tirages qui restent pour le `CustomerSpawner` changent aussi.
- Hypothèse écartée : ce n'est pas lié à Q13. Le bug est aussi là avec le `parallelStream` d'origine, et le test échoue avec les deux versions.

## Cause
`Simulation` partage un seul `java.util.Random` entre le `CustomerSpawner` (thread du moteur) et tous les `Uber` (threads de la phase parallèle). `Random` est sûr entre threads, il ne plante pas, mais l'ordre des tirages dépend de l'ordonnanceur. La suite de nombres que reçoit le `CustomerSpawner` n'est donc plus la même d'une exécution à l'autre.

## Correction
Dans le constructeur de `Simulation`, chaque Uber reçoit maintenant son propre `Random`, créé avec `new Random(random.nextLong())`. Ces graines sont tirées sur le thread du moteur, dans l'ordre des Uber, donc elles sont toujours les mêmes pour une graine donnée.
Le `Random` principal n'est plus utilisé que sur le thread du moteur (positions de départ des Uber, puis `CustomerSpawner`), et chaque Uber tire seulement dans le sien : le hasard ne dépend plus de l'ordre des threads.

## Test de non-régression
`SameSeedTest.sameSeedGivesTheSameCustomerArrivals` (paquetage `engine`) : deux simulations avec la même graine, 3 000 ticks chacune, doivent avoir le même `metrics().spawned()`. Il échouait trois fois sur trois avant la correction et passe après. Tous les autres tests restent verts.
