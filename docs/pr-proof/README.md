# Preuves — étape 1 (thème Rams / renommage Nulla)

## Build

```bash
export JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64
./gradlew :presentation:assembleFossDebug -Dorg.gradle.java.home="$JAVA_HOME"
```

APK produit : `presentation/build/outputs/apk/foss/debug/Nulla-v0.1.20-debug.apk`

## Tests ciblés

```bash
./gradlew :presentation:testFossDebugUnitTest \
  --tests "dev.octoshrimpy.quik.common.util.AccentPaintTest" \
  --tests "dev.octoshrimpy.quik.util.AccentColorTest" \
  --tests "dev.octoshrimpy.quik.common.util.BundledFontLicensesTest" \
  -Dorg.gradle.java.home="$JAVA_HOME"
```

## Captures

Les PNG `*-avant.png` / `*-apres.png` dans ce dépôt (et en pièce jointe PR) illustrent la palette et la structure **avant** (fond blanc, accent rouge signal) vs **après** (aluminium `#ECEBE6`, encre `#1A1A18`, accent Braun `#E8541E`, filets `#C8C6BE`). Ce ne sont pas des captures d’émulateur : l’émulateur n’était pas installé dans l’environnement d’agent. Les maquettes Rams jointes au ticket restent la référence UX cible complète.