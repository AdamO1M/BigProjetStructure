5 sections (model, settings, graph, trip, agent)



Q1.

Question 1 : trouver les voisins d'un nœud

Réponse
CityMap.neighbors est un tableau d'entiers à deux dimensions (int[][]). neighbors[i] contient les numéros de tous les nœuds voisins du nœud i. Pour trouver les voisins, on appelle neighbors(id), qui renvoie directement neighbors[id].
buildAdjacency fait deux passes sur la liste des tronçons :
Passe 1 : pour chaque tronçon, on ajoute 1 au degré de ses deux extrémités (degree[e.a()]++ et degree[e.b()]++). Ensuite, pour chaque nœud, on crée un tableau dont la taille correspond à son degré.
Passe 2 : on reparcourt les tronçons. Pour chacun, on écrit b dans le tableau de a et a dans celui de b, avec le compteur fill[] qui indique la prochaine case libre.
On n'utilise pas une List<List<Integer>> parce qu'elle stocke des objets Integer (boxing) et qu'elle crée une liste par nœud. Les int[] sont plus compacts, de taille exacte et plus rapides à parcourir.


Question 2 : pas de setter, List.copyOf
Réponse
Aucun setter, des champs final et des copies avec List.copyOf garantissent que la carte ne change jamais après sa construction. Comme List.copyOf fait une copie, modifier la liste d'origine plus tard n'a aucun effet sur CityMap.
Le paquetage engine en profite : le thread simulation-engine lit la carte. Le paquetage ui aussi : le thread Swing (celui qui dessine la fenêtre) la lit en même temps. Les deux lisent donc sans synchronisation (voir le Javadoc de la classe).

Question 3 : arrêt, correspondance, terminus
Réponse
Arrêt : une intersection où au moins une ligne s'arrête. Il est reconnu par isStop(nodeId).
Arrêt de correspondance : un arrêt où au moins deux lignes passent, donc où l'on peut changer de ligne. Il est reconnu par isTransferStop(nodeId).
Terminus : le premier ou le dernier arrêt d'une ligne. Il est reconnu par terminals(), qui renvoie l'ensemble des terminus. On vérifie avec terminals().contains(id).

Q2.
Question 1 : valeurs par défaut et choix de gros-bus
Réponse
Les valeurs par défaut sont dans src/main/resources/simulation.properties. Ce fichier documente aussi chaque clé et sa plage permise.
Quand on choisit gros-bus, voici ce qui se passe, pas à pas :
Main.main sans argument appelle chooseOnScreen(), qui exécute ScenarioChooser.choose() sur le thread Swing.
choose() affiche une liste construite avec Scenarios.names(), c'est-à-dire defaut suivi des scénarios fournis.
Quand on clique sur Lancer, choose() appelle Scenarios.load("gros-bus").
Scenarios.load ouvre la ressource /scenarios/gros-bus.properties avec Resources.open, puis appelle Settings.withOverrides(reader).
withOverrides charge d'abord les valeurs par défaut (readDefaults()), puis le fichier du scénario. Les clés du scénario remplacent celles par défaut : ici fleet.busCapacity = 40.
Settings.from(properties) lit chaque valeur avec Keys, qui vérifie le type et la plage, puis construit le record Settings.
choose() renvoie Choice(label, settings) à Main.

Question 2 : ressources plutôt que fichiers
Réponse
Les scénarios sont lus avec getResourceAsStream (dans Resources.open), parce que les fichiers de src/main/resources voyagent avec le programme (sur le classpath). Ils sont donc trouvés quel que soit le dossier d'où on lance. Avec un vrai chemin de fichier comme scenarios/gros-bus.properties, la lecture dépendrait du dossier de travail.
Avec le bouton Play, IntelliJ lance le programme avec les ressources sur le classpath. Le scénario est trouvé sans rien régler, ce qui ne serait pas garanti avec un chemin de fichier.

Question 3 : l'expérience fleet.busCapacity = 0
Réponse (à vérifier par toi)
Le code dit que Keys.integer("fleet.busCapacity", 1, 100) refuse 0 et lance une IllegalArgumentException avec le message fleet.busCapacity = 0 : hors plage [1 .. 100]. C'est la classe Keys qui refuse. Dans la fenêtre de choix, l'erreur est attrapée : une boîte « Scénario invalide » s'affiche et la fenêtre de choix reste ouverte.
C'est mieux qu'un plantage plus tard, parce que l'erreur arrive au démarrage, avec le nom de la clé à corriger, avant que la simulation ne tourne. Une capacité de 0 aurait pu causer une erreur bizarre loin du réglage fautif.

Q3
Question 1 : le rôle de la PriorityQueue
Réponse
La PriorityQueue est la file qui dit quel nœud explorer ensuite : elle est triée par coût croissant (le comparateur compare a.cost() et b.cost()). queue.poll() renvoie donc toujours l'entrée la moins chère. Chaque entrée est un Entry(node, cost) :
un nœud et le coût du chemin trouvé jusqu'à lui au moment où l'entrée a été ajoutée.

Question 2 : les entrées « périmées »
Réponse
Une entrée est périmée (stale) quand un chemin moins cher vers le même nœud a été trouvé après son ajout dans la file. L'ancienne entrée reste dans la file avec son coût plus élevé. Au moment du poll(), le test head.cost() > cost.get(head.node()) la détecte et le code fait continue : il l'ignore.
On les ignore plutôt que de les retirer parce que retirer un élément du milieu d'une PriorityQueue est lent (remove(Object) est en O(n) : il parcourt la file), alors que tester et sauter une entrée coûte presque rien.

Question 3 : les trois utilisations
Réponse

Question 4 : la complexité
Réponse
Avec N nœuds et S pas (arêtes), find coûte O((N + S) log N). On peut aussi la noter O(S log N) quand le graphe est connecté.

Q4.
Question 1 : le Boarding
Réponse
Un Boarding est un record défini dans BusNetwork : Boarding(stop, line), c'est-à-dire « à cet arrêt, sur cette ligne ». Le nœud du graphe de recherche est cette paire et pas seulement l'arrêt, parce qu'être à un même arrêt dans la ligne 14 ou dans la ligne 62 n'est pas la même situation : passer de l'une à l'autre coûte une correspondance (transferMinutes).
Exemple où ça change le résultat : l'arrêt X est desservi par les lignes 14 et 62. Aller de A à B en restant sur la ligne 14 ne coûte que des minutes de trajet. Aller de A à B en changeant de ligne en X coûte en plus une correspondance. Avec un graphe d'arrêts seulement, rien ne distinguerait ces deux cas, donc la correspondance serait gratuite et Dijkstra pourrait choisir un itinéraire avec changement alors qu'il est plus long en réalité.

Question 2 : toRides
Réponse
toRides parcourt la liste des Boarding du chemin. Il garde en mémoire rideStart, le Boarding où la course en cours a commencé. Chaque fois que la ligne change entre deux Boarding consécutifs (current.line() != previous.line()), il crée un BusRide(previous.line(), rideStart.stop(), previous.stop()) et recommence une course au Boarding courant. À la fin, il ajoute la dernière course avec path.getLast().

Question 3 : Ride est sealed
Réponse
sealed interface Ride permits BusRide, UberRide limite les implémentations à ces deux types : personne ne peut en ajouter une troisième sans modifier la déclaration. Le compilateur connaît donc tous les cas possibles.
Le projet en profite dans engine/Snapshot, avec un switch sur le type de course : case BusRide ride -> ... et case UberRide ride -> ..., sans default.

Question 4 : les tarifs en cents dans un long
Réponse
Fares garde les montants en cents dans un long parce que les double accumulent des erreurs d'arrondi quand on additionne de l'argent (le Javadoc le dit). Un entier est exact.
Exemple d'erreur avec un double : 0.1 + 0.2 donne 0.30000000000000004 et non 0.3. Additionner beaucoup de petits montants fait dériver le total, et une comparaison total == 0.3 échouerait. En cents, 10 + 20 = 30 exactement.

Q5.
Question 1 : le Bus au terminus
Réponse
À chaque tick, Bus.update regarde si le bus est à l'arrêt (movement.isIdle()).
Tant qu'il lui reste des ticks d'attente (dwellTicksLeft > 0), il les décompte : il reste arrêté.
Quand l'attente est finie, il appelle departToNextNode().
Dans departToNextNode, si le nœud suivant (index + direction) sort de la liste (< 0 ou >= nodes.size()), c'est qu'il est à un terminus : il inverse sa direction (direction = -direction) puis part avec movement.headTo(...).

Question 2 : la machine à états d'un Customer
Réponse

Question 3 : composition plutôt qu'héritage
Réponse
Bus et Uber ont un champ Movement (ils le possèdent) au lieu d'hériter d'une classe Vehicle. Ils partagent seulement la façon d'avancer de nœud en nœud, mais leur comportement est très différent : le bus suit une ligne fixe avec des arrêts, l'Uber réserve des clients ou erre au hasard.
La composition apporte une classe Movement courte, qui ne fait qu'une chose et se teste seule. Chaque classe reste libre de ses choix. Avec l'héritage, on perdrait cette séparation : une classe mère Vehicle imposerait à Bus et Uber ses champs et méthodes, et toute modification de Vehicle les toucherait tous les deux. Elle prendrait aussi l'unique place d'héritage possible en Java.

Question 4 : la boucle de Bus.tryBoard()
Réponse
tryBoard lit le nombre de passagers (passengers.get()), renvoie false si le bus est plein, sinon tente compareAndSet(seated, seated + 1). Cette opération n'écrit seated + 1 que si la valeur n'a pas changé entre-temps. Si un autre thread est passé avant, le compareAndSet échoue et la boucle while (true) recommence avec la nouvelle valeur.

Question 5 : Customer.tryClaim() et deux Uber
Réponse
tryClaim fait state.compareAndSet(State.WAITING, State.ASSIGNED). Si deux Uber libres veulent le même client dans le même tick, un seul compareAndSet réussit (true) : cet Uber prend le client. L'autre reçoit false et passe à la demande suivante (la boucle de Uber.claimNearestRequest).

Question 6 : VehicleView et CustomerView
Réponse
Ce sont des « photos » immuables (des records) d'un véhicule ou d'un client, créées par le moteur à la fin de chaque tick (Snapshot.capture, avec bus.view(), uber.view() et la méthode view(c)). L'interface ne lit que ces photos, jamais les Bus eux-mêmes.
Elle ne lit pas directement les Bus parce que le moteur les modifie à chaque tick (position, index, direction, passagers) pendant que le thread de l'interface les dessine. Elle pourrait alors voir un état à moitié mis à jour, sans aucune synchronisation. Avec les vues, elle voit toujours un monde cohérent.
