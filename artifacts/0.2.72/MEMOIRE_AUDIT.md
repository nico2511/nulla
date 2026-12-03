# Audit mémoire conversation (Nulla 0.2.72)

Audit **en lecture seule** du pipeline « détection on-device → bandeau MÉMOIRE / cartes fil ». Aucune modification de comportement ni décision produit ci-dessous.

Univers d'exemples : fil maquette **Camille Roux / Julien Moreau / bnb-dinan.fr** uniquement.

---

## 1. Vue d'ensemble

| Étape | Fichier | Rôle |
|-------|---------|------|
| Préférence on/off | `Preferences` via `OnDeviceDetectionService.enabled()` | `prefs.onDeviceDetection` |
| Par message | `OnDeviceDetectionService.detectMessage` | Cache LRU 512 entrées, clé = `messageId` |
| Fusion | `OnDeviceDetectionEngine.detectInText` | Règles FR + entités « extra » |
| Enrichissement OS | `TextClassificationEnricher.enrich` | Appel `TextClassifier` (voir §2) |
| Fil (cartes) | `OnDeviceDetectionEngine.threadCard` | 1ère entité admissible parmi RDV, digicode, OTP, adresse |
| Bandeau | `OnDeviceDetectionService.memoryCapsules` → `ConversationMemoryExtractor` | Max 3 capsules, priorité par kind |
| Affichage bandeau | `ComposeMemoryStripRender.bind` + `ConversationMemoryBinder.bind` | Masqué si liste vide (`ConversationMemoryStripVisibility`) |

Le batch fil (`OnDeviceDetectionService.analyzeThreadBatch`) regroupe cartes fil + capsules mémoire pour limiter les passes sur les textes.

---

## 2. Types détectés et moyen exact

### 2.1 Règles déterministes (`OnDeviceFrenchRules.detect`)

Fichier : `domain/.../ondevice/OnDeviceFrenchRules.kt` — fonction `detectInternal`.

Pour un **même texte** et un **même** `referenceTimeMillis`, la sortie est déterministe (regex + arithmétique calendrier). Exceptions : `runCatching` qui renvoie `emptyList()` en cas d'erreur interne (non prévu en usage normal).

| Kind (moteur) | Mécanisme | Seuil / score typique | Fil discussion | Bandeau mémoire |
|---------------|-----------|------------------------|----------------|-----------------|
| **DIGICODE** | Regex `DIGICODE`, `DIGICODE_SHORT` | score **90** | oui | oui (si `keepForMemoryStrip`) |
| **OTP / code** | Regex mot-clé + alphanum ; fallback `MaintenantPolicy.containsOtpCode` + `\d{4,8}` | **86** / **85** | oui | oui |
| **TRACKING** | Amazon `###-#######-#######`, La Poste `AA#########AA`, regex « suivi/col… » | 65–70 | non | **jamais** en bandeau (kind absent de `kindPriority` mémoire) |
| **ADDRESS** | Regex rue + CP (STREET) | **75** | oui | oui si `OnDeviceMemoryQuality` (adresse rue, pas lieu familier) |
| **APPOINTMENT** | Heuristique : heure (`parseHour`, midi), jour relatif / semaine / `rdv` / doctolib… + `resolveStartMillis` | **95–100** | oui | oui **seulement** si `calendarStartMillis` non null **et** `threadTimeLabel` non vide |
| **PHONE** | Regex `FR_PHONE` | **50** | non | **exclu** explicitement dans `memoryCapsulesFromEntityLists` |
| **LINK** | `HTTP_URL`, domaine nu `.fr/.com/…` | via `linkEntity` | variable | oui (priorité basse) |

Guards associés (toujours déterministes) :

- `OnDeviceDeliveryGuards.suppressesFutureAppointment` — évite RDV sur messages type livraison.
- `OnDevicePlaceGuards` — filtre « chez Julien », lieux familiers, adresses non navigables.
- `hourBlocked` — ignore les heures voisines de montants €, « livré en X h », commandes « 14 h ».

Lieu / RDV : regex `PLACE_PROP` (« au Café… », « chez … ») pour sous-titre, pas ML.

### 2.2 TextClassifier Android (`TextClassificationEnricher`)

Fichier : `presentation/.../ondevice/TextClassificationEnricher.kt`.

- Condition : `Build.VERSION.SDK_INT >= P` et texte non vide.
- **Implémentation actuelle** : `TextClassifier.NO_OP` puis `generateLinks`.
- Effet : en pratique **aucune entité OS** n'est fusionnée aujourd'hui sur l'appareil réel ; le chemin est présent mais inactif (déterministe vide).
- Si un classifier actif était branché : TYPE_ADDRESS (score 60, thread oui, mémoire filtrée par `OnDevicePlaceGuards`), TYPE_PHONE (50, hors fil), TYPE_URL (lien). Dates TYPE_DATE / TYPE_DATE_TIME **ignorées** volontairement (commentaire : éviter faux rendez-vous).

**ML Kit** : non utilisé dans ce dépôt (aucune dépendance ni appel).

### 2.3 Agrégation mémoire (`OnDeviceDetectionEngine.memoryCapsulesFromEntityLists`)

- Parcourt les messages **du plus ancien au plus récent** ; pour chaque kind, garde la **première** entité rencontrée (donc la plus récente dans le fil).
- `Kind.PHONE` ignoré.
- `OnDeviceMemoryQuality.keepForMemoryStrip` pour ADRESSE et RENDEZ-VOUS.
- Priorité d'affichage : DIGICODE → ADDRESS → APPOINTMENT → OTP → TRACKING → PHONE → LINK (`kindPriority`), puis troncature à **3** capsules.
- Label MMS photos : heuristique `imageCount` (`mmsLabel`) — déterministe, une capsule « 1 photo » / « N photos ».

### 2.4 Mémoire conversation legacy

`ConversationMemoryExtractor.fromMessageTexts` appelle le même moteur ; utilisé en secours / tests. Pas de réseau.

---

## 3. Déterminisme résumé

| Source | Même texte → même résultat ? |
|--------|------------------------------|
| `OnDeviceFrenchRules` | Oui (avec même `referenceTimeMillis` pour RDV relatifs « demain », « jeudi ») |
| `TextClassifier.NO_OP` | Toujours liste vide |
| Cache `OnDeviceDetectionService` | Oui par `messageId` une fois calculé ; changement de texte sans invalidation cache = **stale** jusqu'à nouvel id |
| `memoryCapsules` sur le fil | Dépend de l'ordre des messages et du premier kind vu par kind |

Le caractère **aléatoire** perçu peut venir : (1) RDV relatifs à `System.currentTimeMillis()` / date du message, (2) faux positifs heuristiques, (3) cache par messageId, (4) concurrence kinds (un seul slot par kind).

---

## 4. Faux positifs / faux négatifs probables (maquettes)

### Faux positifs observés (terrain / maquette, avant durcissement option A)

| Observation | Mécanisme probable | Bandeau / fil |
|---|---|---|
| **« 2022 »** classé **code** | `extractOtp` : regex mot-clé + alphanum, ou fallback `\d{4,8}` si `MaintenantPolicy.containsOtpCode` — une année seule ne devrait pas matcher ; avec « code » dans le même message, `2022` peut gagner (score 85). | Capsule **code** |
| **`media.discordapp.net`** (URL PJ) en **lien** | `extractLink` → `BARE_DOMAIN_URL` sans exclure les CDN de pièces jointes. | Capsule **lien** |
| **« Mardi · 4:30 »** en **rendez-vous** | `extractAppointment` : jour de semaine + heure (`HOUR_COLON`) suffisent sans « rdv » explicite. | Carte fil et bandeau **rendez-vous** ; souvent une simple mention d’heure. |

### Faux positifs probables (maquettes)

| Exemple maquette | Risque |
|------------------|--------|
| « Boîte à clés, code **5931** puis tourner à droite. » | OTP via chiffres 4–8 (`MaintenantPolicy` / regex) → capsule **code** alors que c'est un digicode contextuel (digicode regex devrait gagner avec score 90). |
| « Je passe vers **18 h**. » | **APPOINTMENT** si ancrage jour (« jeudi » ailleurs dans le fil ou `OK pour jeudi » précédent — dépend du texte **du même** message : ici heure seule → souvent **pas** de RDV). |
| « Livraison **demain 14 h** » | Guard livraison peut supprimer RDV ; sinon risque RDV sur commande. |
| « 24 rue du Port, **22100 Dinan** » | Adresse + éventuelle capsule **adresse** (souhaitable). |
| « Voir **bnb-dinan.fr/annonce** » | Lien nu domaine → capsule **lien**. |
| « **6 500 €** · dispo août » | Prix + heure bloquée ; pas de RDV (hourBlocked si « 18 h » collé au €). |

### Faux négatifs

| Exemple maquette | Risque |
|------------------|--------|
| RDV implicite sans heure : « On se voit **au café de la gare** jeudi. » | Sans heure parsée → pas d'APPOINTMENT complet (`calendarStartMillis` / `threadTimeLabel` manquants) → **absent du bandeau** malgré carte fil partielle possible via date seule + `rdv`. |
| Digicode oral : « le code c'est **B1234** » (sans mot digicode) | Peut rater DIGICODE, tomber en OTP faible. |
| Téléphone utile pour l'utilisateur | Jamais en bandeau (volontaire). |
| Suivi colis maquette | Détecté en entités mais **pas** montré en mémoire. |

---

## 5. Affichage bandeau (`ConversationMemoryBinder`)

Fichier : `presentation/.../ConversationMemoryBinder.kt`.

- Ligne **MÉMOIRE** avec jusqu'à 3 pastilles : `memoryKey` (ex. digicode, rendez-vous, adresse, lien, mms) + `memoryValue`.
- Tape : COPY par défaut ; ouvre calendrier, cartes, lien, téléphone selon `TapAction`.
- Styles : couleurs `nullaMemoryKeyInk` / `nullaMemoryValueInk`.
- Bandeau **masqué** si `ConversationMemoryStripVisibility.shouldShowStrip` est faux (liste vide ou uniquement bruit filtré).

Cartes **dans le fil** (séances) : `SessionDetectedCompact` / `ThreadDetectedCardBinder` sur entités avec `showInThread` (digicode, OTP, adresse, RDV) — distinct du bandeau.

---

## 6. Options possibles (sans recommandation produit)

### Option A — Déterministe et « sûr » uniquement

**Contenu** : ne garder que DIGICODE (regex stricte), adresse avec CP, liens `https?`, numéros (optionnel, hors bandeau), dates/heures **avec** ancrage calendrier explicite.

**Changements code** : durcir `OnDeviceFrenchRules` (supprimer OTP chiffres seuls, resserrer APPOINTMENT) ; étendre `OnDeviceMemoryQuality` ; éventuellement retirer place `PLACE_PROP` des RDV ; invalider cache si corps message change ; tests maquette verrouillés.

**Effet UX** : moins de surprises, plus de messages « sans mémoire ».

### Option B — Mémoire alimentée manuellement

**Contenu** : l'utilisateur épingle digicode / adresse / RDV ; le bandeau lit un store local (Realm ou préférences par conversation).

**Changements code** : nouveau modèle + UI d'épingle ; `ComposeMemoryStripRender` lit le store avant ou après l'auto ; conserver ou désactiver `OnDeviceDetectionService` pour le bandeau.

**Effet UX** : contrôle total, coût de saisie.

### Option C — Retirer la fonctionnalité

**Changements code** : masquer fil mémoire par défaut (`onDeviceDetection` false) ; retirer cartes `SessionDetectedCompact` et batch `analyzeThreadBatch` ; supprimer bandeau du layout compose ou le laisser `GONE` permanent.

**Effet UX** : fil séances uniquement ; code mort à nettoyer progressivement.

---

## 7. Fichiers de référence (lecture)

- `domain/.../OnDeviceFrenchRules.kt` — regex et scores
- `domain/.../OnDeviceDetectionEngine.kt` — fusion, mémoire, cartes fil
- `domain/.../OnDeviceMemoryQuality.kt` — filtre bandeau
- `domain/.../OnDevicePlaceGuards.kt`, `OnDeviceDeliveryGuards.kt`
- `presentation/.../TextClassificationEnricher.kt`
- `presentation/.../OnDeviceDetectionService.kt`
- `presentation/.../ComposeMemoryStripRender.kt`
- `presentation/.../ConversationMemoryBinder.kt`
- `domain/.../ConversationMemoryExtractor.kt`

---

*Document généré pour release 0.2.72 — audit uniquement.*