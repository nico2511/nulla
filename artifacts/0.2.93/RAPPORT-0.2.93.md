# Nulla 0.2.93

## Anneau caméra — cause racine affichage 0.2.92

Le **calcul** path-based (540, 68.6, d=71) était bon, mais l’**affichage** restait sur le rect grossier car :
- `touchDiameterPx` forçait `ringDiameterPx.coerceAtLeast(camera_pill_head_height)` puis l’anneau en `MATCH_PARENT` prenait la taille du conteneur tactile (≈134 px, centre ≈497,63).
- Aucun **remeasure/layout** après `positionPill` avant le draw (capture Robolectric = ancienne géométrie).

**Correctif :** anneau en `ringDiameterPx` explicite, touch ≥48 px seulement pour la zone d’appui, `layoutAfterPlacement()` après chaque placement.

## 3a — valeurs dessinées

Centre **(540, 68.6)**, diamètre anneau **71 px** (density 2.34375).

## Compose

Masquage send / mic / attach / champ quand `automaticSenderFooter`.