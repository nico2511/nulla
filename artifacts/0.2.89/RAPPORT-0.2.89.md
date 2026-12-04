# Nulla 0.2.89

## 1) Pastille caméra / cutout

- Suppression du décalage `camera_pill_offset_x` ; centre = centre exact du `DisplayCutout` bounding rect en coordonnées fenêtre, converti dans l’overlay via `getLocationOnScreen`.
- Anneau masqué si ce n’est pas **un seul** trou arrondi en haut (encoche, plusieurs rects, absent).
- Diamètre = `max(largeur, hauteur) + 8px`.
- Rects lus depuis `WindowInsetsCompat.displayCutout`, puis `rootWindowInsets`, puis `Display.cutout` (API 29+).
- Logcat : tag **`NullaCutout`** (rects, centre anneau, diamètre).

## 2) Bas inbox / dock

- Conteneur **`nullaDockChrome`** : fond dock Rams (`nulla_dock_background` : filet #C8C6BE + `#E2E0D9`) bord à bord jusqu’au bas physique.
- Le dock garde 8dp de marge interne ; le **padding bas du dock** absorbe l’inset barre de navigation (gestes ou 3 boutons).
- Barre de navigation système teintée `#E2E0D9` (clair) ou `#262624` (nuit Papier) + icônes claires/sombres cohérentes.

## Tests

Voir CHECKSUMS.md.