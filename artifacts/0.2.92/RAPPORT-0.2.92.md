# Nulla 0.2.92

## Nothing Phone 3a (A059) — valeurs cibles

- Path `RectF(518.5, 47.1, 561.5, 90.1)` → centre **(540.0, 68.6)**, trou **43 px**
- Anneau : **71 px** de diamètre (43 + 2×14 px de marge à 6dp, density 2.34375)

## Changements

- Priorité au `cutoutPath` (API 31+) pour centre et diamètre.
- Rejet des `boundingRects` « bande » status bar (hauteur ≥ inset barre, largeur < hauteur).
- Rect seul : centre du rect, diamètre depuis `min(largeur, hauteur)`.
- Diagnostic : `${onScreen[0]}` au lieu de `$onScreen[0]`.