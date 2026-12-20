# SIMULATION

## Fiche d'exploration

| Scénario            | Heure simulée | En attente (bus / Uber) | Bus FULL | Attente moyenne | Trajet porte-à-porte | Prix moyen d'un trajet | Rythme du moteur en ×16     |
| ------------------- | ------------- | ----------------------- | -------- | --------------- | -------------------- | ---------------------- | --------------------------- |
| terminus-populaires | 16:00         | 34                      | 0        | 26.7 min        | 91.1 min             | 6.32 $                 | 320,0 ticks / s (cible 320) |
| grande-ville        | 16:00         | 91                      | 0        | 26.2 min        | 98.7 min             | 4,63 $                 | 320,0 ticks / s (cible 320) |

## Questions de discussion

### `terminus-populaire`

#### Les bus du retour sont-ils vides ?

Non. Les passagers montent tout au long de la ligne, pas seulement au centre,
de sorte qu'un bus de retour continue de prendre en charge des usagers
se dirigeant vers la banlieue, et avec la majorité des trajets vers des terminus,
les deux sens transportent de la demande sur différents segments.
<br>
<br>
Une vraie société de transport examinerait les charges par segment (montées/descentes par route),
ce que ce modèle ne suit pas.

### `grande-ville`

#### “Bien desservie” - comment mesurer ?

Plus de lignes et plus de places ne suffisent pas à rendre une ville « bien desservie ».
Je mesurerais surtout l’efficacité du service pour les usagers :
<br>
le temps d’attente moyen et disponibilité à l’arrêt,
<br>
le temps de trajet porte-à-porte,
<br>
le nombre de correspondances nécessaires,
<br>
la couverture géographique : proportion des habitants à moins de 400–800 m d’un arrêt,
<br>
la fréquence,
<br>
fiabilité des horaires et capacité disponible,
<br>
et l'accessibilité selon les quartiers ou les populations.
<br>
<br>

Dans la simulation « grande-ville », l’attente moyenne est de 26,2 minutes, contre 26,7 minutes dans « terminus-populaires »,
et le trajet porte-à-porte atteint 98,7 minutes. Cela indique une légère amélioration de l’attente, mais pas nécessairement un meilleur service global puisque 91 personnes attendent encore, les trajets restent longs et les correspondances sont nombreuses.
<br>
<br>
Plus de lignes ne garantit pas que la ville « bien desservie ». La ville mieux desservie seulement si les nouvelles lignes réduisent réellement les correspondances, les temps d’attente et les trajets, tout en améliorant la couverture de l’ensemble des quartiers.
