Nom: Jeffrey Sénécal (Nom Github: KyattoKasai)

**Q1**:
Le code, et la réponse écrite : expliquez, pas à pas, comment deux threads peuvent perdre le record avec un simple long ; ce que fait accumulateAndGet pour l'éviter (une boucle de compareAndSet, comme Bus.tryBoard) ; pourquoi un LongAdder (utilisé pour les autres compteurs) ne convient pas pour un maximum.

**Comment deux threads peuvent perdre le record avec un simple `long`**
Supposons que `long max = 10;` est une variable partagé entre deux threads (A et B) qui s'exécutent en même temps pour lire et modifier cette variable.

Thread A lit `max` : Il lit `10` et évalue `50 > 10` (vrai). Il s'apprête à écrire `50`, mais l'ordonnanceur suspend le Thread A juste avant l'écriture.

Thread B arrive : Il lit `max` (toujours 10), constate que `25 > 10` (vrai), et écrit `max = 25`.

Thread A reprend : Sans savoir que `max` a changé, il exécute une écriture retardée : `max = 50`. Ici, `50` gagne, mais l'inverse est possible :

    Par exemple, Thread B avait la valeur `50` et Thread A la valeur `25`.

    Thread A lit `10` (`25 > 10` vrai) et se met en pause.

    Thread B lit `10` (`50 > 10` vrai) et écrit max = 50.

    Thread A reprend et exécute `max = 25` : le record `50` est écrasé et perdu.

**Ce que fait accumulateAndGet pour l'éviter**
accumulateAndGet fait une opération atomique:
D'abord, le thread lit la valeur courante `prev` de AtomicLong.
Ensuite, il calcule `next = Math.max(prev, x)`.
On utilise compareAndSet(prev, next) pour faire une comparaison et une assignation de valeur atomiquement.
Enfin, le thread recommence la boucle avec la valeur mise à jour.

**Pourquoi un LongAdder ne convient pas pour un maximum**
Son architecture repose sur un cumul de valeur indépendantes plutôt que sur la comparaison d'un état global partagé entre Threads.

**Q6**:
Le code, et la réponse écrite : comparez l'attente moyenne et la plus longue attente (visible dans la file d'attente) des deux stratégies sur flotte-uber après 10 h simulées ; complexité de chaque stratégie pour un Uber libre.

**Comparaison**:
Plus proche:
Attente moyenne: 51.6 minutes
Plus longue attente: 542 minutes

FIFO:
Attente moyenne: 55.7 minutes
Plus longue attente: 446 minutes

**Complexité temporelle**:
Plus proche: O(n log n)
FIFO: O(n) dans le pire des cas; O(1) si la demande la moins récente est encore disponible.
