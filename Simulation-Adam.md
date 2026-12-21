defaut

Question : les files se stabilisent-elles ? Où se forment-elles : aux correspondances, aux arrêts isolés ? Pourquoi là ?
Sur ma capture à 16:00, les plus grosses files sont aux croisements de plusieurs lignes (6, 4 et 3 clients), alors que les arrêts isolés ont presque tous 1 client : les correspondances concentrent les clients de plusieurs lignes à la fois, et chacun attend un bus de 5 places.
Un seul instant ne dit pas si elles se stabilisent : pour le savoir, il faut relever « En attente » à 12:00, 14:00 et 16:00 et voir si le nombre monte ou se stabilise.

| `defaut` | Ville resserrée : bus de 5 places, 7 lignes, 5 Uber (référence) |
| `sans-uber` | Aucun Uber, aucun client hors réseau |
| `correspondances-cheres` | Correspondance estimée à 30 min au lieu de 5 |


Limites du modèle

1. Le mode (bus ou Uber) est imposé par l'endroit où le client part et arrive.**
Effet sur mes conclusions : dans `sans-uber`, personne ne choisit entre l'Uber et le bus : les clients hors réseau disparaissent et deviennent des clients du bus. Je ne peux donc pas dire combien d'anciens usagers d'Uber accepteraient de prendre le bus.
Amélioration : un coût généralisé (prix + valeur du temps × durée), avec des profils de clients.

2. Le client choisit son trajet une fois et ne change jamais d'avis.**
Effet : dans `correspondances-cheres`, l'attente moyenne bouge peu (26,3 → 27,4 min) mais la plus longue attente passe de 268 à 409 min. Une explication possible, à vérifier, est qu'un client qui a planifié une correspondance reste bloqué sans pouvoir prendre un autre bus ou un Uber.
Amélioration : recalculer le trajet quand l'attente devient trop longue ou quand un bus est FULL.

3. La demande est uniforme dans la journée et dans la ville.**
Effet : mes chiffres sont pris à 16:00 sur une demande plate : ils ne montrent ni la pointe du matin ni du soir, qui aggraverait sans doute les files de `sans-uber`.
Amélioration : des zones de demande et un débit qui varie selon l'heure simulée.

De plus, chaque scénario n'a été lancé qu'une fois, et les deux simulations ne génèrent pas exactement le même nombre de clients (364, 361, 372) : mes écarts sont des ordres de grandeur, pas des mesures précises.