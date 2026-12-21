# SIMULATION

## Fiche d'exploration

| Scénario | Heure simulée | En attente (bus / Uber) | Bus FULL | Attente moyenne | Trajet porte-à-porte | Prix moyen d'un trajet | Rythme du moteur en ×16 |
| -------- | ------------- | ----------------------- | -------- | --------------- | -------------------- | ---------------------- | ----------------------- |
| defaut (référence) | 16:00 | 37 / 3 | 0 | 26,7 min | 92,7 min | 5,97 $ | 320,0 ticks / s (cible 320) |
| gros-bus | 16:00 | 36 / 3 | 0 | 25,1 min | 89,3 min | 5,96 $ | 320,0 ticks / s (cible 320) |
| plus-de-bus | 16:00 | 24 / 3 | 0 | 13,1 min | 64,1 min | 5,86 $ | 320,0 ticks / s (cible 320) |
| heure-de-pointe-continue (notre scénario) | 16:00 | 80 / 43 | 1 | 23,9 min | 84,6 min | 5,56 $ | 320,0 ticks / s (cible 320) |

Les chiffres viennent de la version avec la correction du bug de la graine (voir `docs/bugs/meme-graine-clients-differents.md`) : deux lancements du même scénario donnent maintenant les mêmes arrivées de clients, donc on peut comparer les scénarios entre eux. « Bus FULL » est le nombre de bus pleins à 16:00 pile.

## Notre scénario : `heure-de-pointe-continue`

Fichier : `src/main/resources/scenarios/heure-de-pointe-continue.properties`, ajouté à `Scenarios.BUNDLED`.

```properties
customers.perMinute = 6
fleet.busesPerLine = 3
fleet.busCapacity = 8
fleet.ubers = 8
```

L'idée : une heure de pointe qui dure toute la journée (3 fois plus de clients que `defaut`), et une flotte un peu plus grosse (3 bus de 8 places par ligne au lieu de 2 bus de 5 places, 8 Uber au lieu de 5). Notre question : est-ce qu'une flotte un peu plus grosse suffit quand la demande triple ?

Clients en attente (bus / Uber) toutes les 2 heures :

| Heure | 08:00 | 10:00 | 12:00 | 14:00 | 16:00 |
|-------|-------|-------|-------|-------|-------|
| defaut | 25 / 3 | 29 / 2 | 32 / 3 | 25 / 4 | 37 / 3 |
| heure-de-pointe-continue | 59 / 16 | 76 / 28 | 90 / 33 | 71 / 33 | 79 / 43 |

Côté bus, ça tient. 1 190 clients sont apparus à 16:00 contre 364 dans `defaut`, mais l'attente moyenne baisse un peu (23,9 min contre 26,7 min) et le trajet porte-à-porte aussi (84,6 min contre 92,7 min). La file jaune monte jusqu'à midi puis oscille entre 70 et 90 sans grossir. Avec 3 bus par ligne, un bus passe plus souvent, et c'est ce qui compte (voir `plus-de-bus` plus bas).

Côté Uber, ça ne tient pas. La file verte grossit sans arrêt (16, 28, 33, 33, 43) et la plus longue attente passe de 151 min à 431 min. Les Uber ont fait 131 courses contre 47, presque trois fois plus, avec seulement 1,6 fois plus de voitures.

Le prix moyen baisse (5,56 $ contre 5,97 $), mais ce n'est pas une bonne nouvelle : il ne compte que les trajets terminés. Les clients Uber qui attendent depuis des heures n'ont pas encore payé, donc la moyenne est surtout faite de trajets en bus, moins chers.

Pour répondre à notre question : ajouter un bus par ligne suffit pour le bus, mais il faudrait beaucoup plus d'Uber, à peu près en proportion de la demande hors réseau.

## Questions de discussion

### `gros-bus`

#### Quelle est la capacité minimale qui stabilise la file jaune ?

J'ai essayé 5, 6, 7, 8, 12, 20 et 40 places (`fleet.busCapacity`, le reste par défaut) :

| Places | En attente d'un bus à 16:00 | Attente moyenne | Plus longue attente |
|--------|-----------------------------|-----------------|---------------------|
| 5 | 37 | 26,7 min | 151 min |
| 6 | 36 | 25,6 min | 96 min |
| 7 | 36 | 25,1 min | 94 min |
| 8, 12, 20 ou 40 | 36 | 25,1 min | 94 min |

À partir de 7 places, les résultats sont exactement les mêmes qu'avec 40 places : aucun bus ne refuse plus personne. La capacité minimale est donc 7. La file jaune, elle, reste autour de 36 avec n'importe quelle capacité : elle ne dépend pas de la taille des bus, mais du temps entre deux bus.

#### Que deviennent les recettes ?

Elles ne changent pas : 299 trajets en bus et 1 046,50 $ de recettes avec 5 places comme avec 40. Les clients sont les mêmes et paient le même prix. Un plus gros bus ne crée pas de clients.

#### Un bus de 40 places à moitié vide est-il un bon investissement ?

Non. Comme un bus de 7 places ne se remplit jamais, un bus de 40 places a toujours au moins 33 places vides. Il est même plus qu'à moitié vide. Il coûte plus cher à acheter et à faire rouler pour les mêmes recettes et presque la même attente. Le même argent serait mieux placé dans plus de bus (voir `plus-de-bus`).

### `plus-de-bus`

#### Même nombre de places que des bus de 10 : qu'est-ce qui réduit le plus l'attente ?

J'ai comparé 4 bus de 5 places par ligne (`plus-de-bus`) avec 2 bus de 10 places par ligne (`fleet.busCapacity = 10`). Les deux donnent 20 places par ligne.

| | 2 bus de 10 places | 4 bus de 5 places |
|---|---|---|
| En attente d'un bus à 16:00 | 36 | 24 |
| Attente moyenne | 25,1 min | 13,1 min |
| Trajet porte-à-porte | 89,3 min | 64,1 min |

Plus de bus divise presque l'attente par deux, à nombre de places égal.

#### Pourquoi la fréquence compte-t-elle autant que la capacité ?

Avec 4 bus répartis sur l'aller-retour au lieu de 2, le temps entre deux bus à un arrêt est divisé par deux, donc l'attente moyenne aussi. La capacité n'aide que si les bus se remplissent, et ici ils ne se remplissent presque jamais (voir `gros-bus` : 7 places suffisent). Les clients qui font une correspondance profitent deux fois de la fréquence, à l'arrêt de départ et à l'arrêt de correspondance : c'est pour ça que le trajet porte-à-porte baisse de 25 minutes.

## Limites du modèle (en plus de celles d'Adam)

1. Le prix moyen ne compte que les trajets terminés.
Effet sur mes conclusions : dans `heure-de-pointe-continue`, le prix moyen baisse alors que le service Uber se dégrade, parce que les clients bloqués dans la file Uber ne sont pas encore comptés. Sans le savoir, on pourrait croire que le scénario est moins cher pour les clients.
Amélioration : afficher aussi le nombre de clients qui attendent depuis plus d'une heure, ou les compter comme des abandons (question Q8).

2. Les bus suivent un horaire implicite, sans régulation.
Effet : mes comparaisons de `plus-de-bus` supposent que les 4 bus restent bien espacés sur la ligne. Dans une vraie ville, les bus finissent par se suivre en paquet (*bus bunching*) et une partie du gain de fréquence disparaît. Mes 13,1 min sont donc un meilleur cas.
Amélioration : des départs à intervalles fixes au terminus, ou un bus qui attend à un arrêt s'il est trop près du précédent.

Chaque scénario a été lancé jusqu'à 16:00 avec la même graine (42). Mes écarts entre scénarios viennent donc des réglages et pas du hasard, mais ils ne valent que pour cette ville-là.
