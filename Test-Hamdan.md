Test unitaire (paquetage `settings`) : `KeysTest`

Comportement vérifié : `Keys.integer` refuse un nombre mal écrit (`fleet.busCapacity = abc`) avec un message qui nomme la clé et la valeur fautive.
Cas limite couvert : les deux bornes de la plage (1 et 100) sont acceptées, même avec des espaces autour (« 100 »), et une valeur faite seulement d'espaces compte comme une clé manquante (« Clé manquante : fleet.ubers »).

Test de non-régression du bug (paquetage `engine`) : `SameSeedTest`

Il fait tourner deux simulations avec la même graine pendant 5 heures simulées et vérifie qu'elles font apparaître le même nombre de clients. Il échouait avant la correction (par exemple 202 contre 208 clients) et passe après. Le rapport est dans `docs/bugs/meme-graine-clients-differents.md`.

Test de ma question Q10 (paquetage `trip`) : `ServiceAreaTest`

Il vérifie les distances du parcours en largeur sur `TestMaps.street()` depuis le nœud 0 ({0, 1, 2, 3, 3}), qu'une zone de 0 minute ne contient que l'arrêt de départ, que les points de route ne sont pas comptés, et que l'arrêt le plus desservi de `TestMaps.cross()` est l'arrêt de correspondance 2.
