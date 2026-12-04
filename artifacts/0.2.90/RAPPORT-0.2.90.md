# Nulla 0.2.90

Correctifs suite rejet 0.2.89.

## Dock bas (traitement Rams retenu)

Barre dock **flottante** : `nullaDockBar` avec **marges latérales 8dp**, coins supérieurs arrondis (12dp) + filet Rams, fond `surfaceMuted`. Sous la barre, `nullaDockNavFill` pleine largeur prolonge la même teinte sur l’inset navigation : la poignée gestuelle est dessinée **dans** cette zone (captures), pas sur un fond fenêtre disjoint.

## Papier (nuit)

Captures « Papier » = **mode nuit** (`values-night`) : fond `#1C1C1A`, dock `#3A3936`, barre nav `#262624`. Pas le thème Rams clair.

## Barre 3 boutons (captures)

La bande basse grise + libellé « simulated 3-button nav inset » est **uniquement** l’inset navigation simulé (144px) ; les boutons système ne sont pas rendus par Robolectric.

## Badge dock

Pastille non lue ancrée **coin supérieur droit du segment** (plus sur l’icône), `clipChildren=false` sur la hiérarchie.

## Anneau caméra (captures)

Trou noir de référence + anneau Nulla centré sur le rect cutout simulé (x=540 et x=900, y=60).