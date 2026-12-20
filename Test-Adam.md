Test unitaire (paquetage `trip`) : `RoadsTest`

Comportement vérifié : `Roads.bfsRoute` suit la rue de `TestMaps.street()` de 4 vers 0 en `[4, 2, 1, 0]`, et sur 100 trajets au hasard (graine fixe) il donne des routes valides avec le même nombre de nœuds que Dijkstra.
Cas limite couvert : un trajet d'un nœud vers lui-meme renvoie seulement `[3]`.