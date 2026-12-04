# Nulla 0.2.91

## Cause probable (Nothing Phone 3a, ~35 px à gauche)

1. **Priorité des insets** : le cutout était lu d’abord depuis les window insets de l’overlay. Sur appareil réel, ces rects peuvent être vides ou décalés par rapport au repère fenêtre ; le decorView doit primer (`rootWindowInsets`).
2. **Racine XML `wrap_content`** : le contenu inflaté ne couvrait pas la fenêtre ; les marges de la pastille se calculaient dans un conteneur réduit.
3. **Confusion decor vs overlay** : des insets decor sans cutout (non null) empêchaient le repli sur les insets explicites de l’overlay (corrigé dans `refreshPlacement`).

## Changements

- Diagnostics presse longue sur l’anneau (REST) et sur la version (À propos).
- Pipeline : cutout decorView, overlay `match_parent`, largeur écran = decor, re-layout decor uniquement.
- Test Robolectric parent paddé + barre d’outils : `CameraRingPaddedLayout091Test`.

## Preuve

- Capture : `camera_ring_padded_layout_center_1080x2400.png`
- APK : `/opt/cursor/artifacts/0.2.91/Nulla-v0.2.91-foss-debug.apk`