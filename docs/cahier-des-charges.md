# Cahier des charges — Calorie Fit Tracker (v1.2, figé)

Application Android d'analyse et de correction des données fitness/santé remontées depuis
l'écosystème Decathlon via Health Connect. Analyseur indépendant : Health Connect (et donc
Google/Decathlon) = entrants ; l'application écrit ses valeurs corrigées dans Health Connect.

## 0. Stack & architecture (D1, D2)

- **D1** : Kotlin natif + Jetpack Compose + Health Connect SDK (`androidx.health.connect:connect-client`), **minSdk 28**.
- **D2** : Architecture « **B + publication** » — centre d'analyse indépendant ; Google/Decathlon sont des entrants via Health Connect ; l'app publie ses valeurs corrigées dans HC.

## 1. Flux de données réel (remplace la v1.0 §1)

**Chaîne réelle** : Decathlon Coach / Outdoor / Kiprun Pacer → **Decathlon Hub** → **Google** → Health Connect.
Malgré la synchro, HC **ne reçoit pas d'enregistrements signés Decathlon** : tout arrive agrégé sous provenance Google.

**Conséquences sur les règles** :
- La priorité par `dataOrigin` seule ne suffit pas. Triage en deux temps : **type d'enregistrement + métadonnées** (nom de session, type d'exercice, présence GPS/fréquence cardiaque, plages horaires) → puis priorisation.
- L'app traite HC et Google comme **un seul flux « écosystème Google »** et devine l'origine réelle par recoupements (ex. session nommée par Outdoor, type rando, GPS → « Decathlon Outdoor probable »).
- **Livrable 1 renforcé** : l'écran Sources cartographie précisément quelles provenances écrivent quoi, à quels formats, avec quels noms/types de sessions. Les observations réelles sur le téléphone servent à coder les règles de triage — pas d'hypothèse.

## 2. Récapitulatif des décisions (D1 → D9)

| # | Décision | Choix |
|---|----------|-------|
| D1 | Stack | Kotlin natif + Compose + Health Connect SDK, minSdk 28 |
| D2 | Architecture | B + publication : centre d'analyse indépendant, écriture des valeurs corrigées dans HC |
| D3 | Calories | Nettes + brutes + BMR, toutes affichées |
| D4 | Pas | Pas pendant une session Decathlon exclus du total de marche du jour |
| D5 | Calories GPS | Course, rando : Decathlon conservé sauf écart > ±20 % → recalcul |
| D6 | Musculation | Calories Decathlon ignorées ; `brut = MET(3,7 défaut, plage 3,5–6,0) × poids × durée` ≈ 140 kcal/30 min brut @ 75 kg |
| D7 | Chiffres | Spécification chiffrée (coefficients, seuils, matrices) de ce document |
| D8 | Publication pas/distance | **Tout publier** dans HC : pas et distances corrigés écrits systématiquement. Risque de cumul côté Google accepté, avec (a) toggle par type de donnée dans les réglages, (b) test empirique de fusion au livrable 1 pour ajuster la stratégie (pas complets vs deltas) |
| D9 | UI | **Progressive** : écrans simples aux livrables 2–4 ; navigation période + tuiles détaillées aux livrables 5–6 |

## 3. Calculs

### 3.1 Données corporelles

- **BMR** : si un % de masse grasse est connu (saisi ou lu), formule **Katch-McArdle** prioritaire :
  `370 + 21.6 × masse maigre` ; sinon **Mifflin-St Jeor** (poids, taille, âge, sexe).
- **Toutes** les formules d'activité utilisent le **poids à la date de l'activité** : si un poids passé est saisi/corrigé, les calories de la période correspondante se recalculent **rétroactivement**.
- Composition (% MG, masse maigre) exploitée dès qu'elle est indiquée, sinon ignorée silencieusement.

### 3.2 Calories

- **D3** : calories nettes + brutes + BMR, toutes affichées.
- **D4** : les pas pendant une session Decathlon sont exclus du total de marche du jour.
- **D5** : calories GPS (course, rando) : valeur Decathlon conservée sauf écart > ±20 % → recalcul.
- **D6** : musculation — calories Decathlon ignorées ; `brut = MET × poids × durée`, MET par défaut 3,7 (ajustable 3,5–6,0) ≈ 140 kcal/30 min brut @ 75 kg.

### 3.3 Marche — calcul segmenté (remplace le coefficient unique)

Le pas est compris entre 3,5 et 5,5 km/h ; la vitesse réelle varie dans une sortie.

- **Découpage** : segments de **5 minutes** par défaut ; **500 m** quand la distance est fiable (GPS) ;
  **250 m** si la vitesse varie fortement (écart-type > 30 %).
- **Par segment** : vitesse du segment → MET brut :
  | Vitesse | MET |
  |---------|-----|
  | < 3 km/h | 2.4 |
  | 3–4 km/h | 2.8 |
  | 4–5 km/h | 3.3 |
  | 5–6 km/h | 4.0 |
  | 6–6,5 km/h | 4.8 |
- Calories nettes du segment = `MET × poids × durée − BMR × durée`. Somme = total de la sortie.
- **Contrôle intégré** : le total segmenté doit rester proche du repère **≈ 0,5 kcal/km/kg net à 5 km/h**
  (calibration automatique du jeu de METs si écart systématique).

## 4. Interface — style Google Fit / Health (D9 : progressive)

Navigation par période sur toutes les données : **Jour (par heure) / Semaine (par jour) / Mois (par jour ou semaine) / Année (par mois)**.

- **Tuiles Calories / Distance / Pas**, dépliables :
  - **Calories** : répartition **Métabolisme de base** + **Activité** (détail par sport/activité), provenance sur chaque composante ;
  - **Distance** : par activité (marche, course, rando…) + provenance (GPS, téléphone, Google) ;
  - **Provenance systématique** : badge app/appareil sur chaque donnée affichée.
- **Évolution poids & données corporelles** : courbes (jour → année), moyenne glissante 7 j, plage cible, % MG et masse maigre en parallèle.
- **Sport** : historique filtrable par type d'activité.
- **Charge hebdo/mensuelle** (heures par sport, heures actives, distances, filtres) : **Phase 2**.

Livrables 2–4 : écrans simples ; livrables 5–6 : périodes + tuiles détaillées.

## 5. Édition manuelle + contrôle de cohérence

- **Toute donnée est modifiable** : pas, distance, calories, durée, type d'activité, poids, composition —
  avec valeur d'origine conservée (historique avant/après, date, raison).
- **Alertes de cohérence** (avertissement + confirmation, jamais de blocage) :
  - poids : variation > 5 % en moins de 7 jours ;
  - % MG hors 3–60 % ;
  - pas/jour > 40 000 ;
  - distance vs pas : foulée hors 0,3–1,0 m ;
  - calories d'activité > 20 kcal/min ;
  - vitesse > 8 km/h classée « marche » → propose reclassification course ;
  - session muscu > 180 min.

## 6. Actualisation dans les autres applis — stratégie d'écriture HC

> **Décision V1 (actée)** : l'application est **en lecture seule** sur Health Connect, Google et Decathlon.
> Aucune écriture. Les données corrigées/calculées sont stockées **en local**, chiffrées via le **Keystore
> Android** (AES-256-GCM, coffre `SecureStore`, fichier jamais sauvegardé vers le cloud).
> L'écriture chirurgicale ci-dessous ne s'appliquera qu'à partir du livrable « Publication HC » (phase 2,
> avec toggles par type et test de fusion des pas D8 effectué au préalable).

**Réalité Health Connect** : aucun mécanisme « placer mon appli en haut » — pas d'ordre de priorité entre apps,
et l'agrégat de Google fusionne/somme tout. Écrire nos pas corrigés alors que le téléphone a déjà écrit les siens
peut **double-compter dans l'affichage Google Health**.

**Stratégie — écriture chirurgicale (phase 2)** :
- Poids, composition, BMR : écriture systématique (types uniques, sans risque) ;
- Calories nettes corrigées (`ActiveCaloriesBurned`) : écriture OK, agrégation par intervalles ;
- **Pas et distance corrigés : publication actée (D8)**, avec toggles par type dans les réglages et test
  empirique de fusion au livrable 1 pour choisir entre pas complets et deltas.

## 7. Livrables (ordre final)

1. **Fondations** : permissions HC + écran Sources renforcé (cartographie réelle des provenances Google/Decathlon + test de fusion des pas)
2. **Poids** : lecture, historique, saisie → écriture HC
3. **BMR** : profil + Katch-McArdle / Mifflin-St Jeor
4. **Marche corrigée segmentée** (§3.3 + édition manuelle + alertes)
5. **UI Google Fit-style** : périodes + tuiles détaillées + courbes poids/composition
6. **Activités & classification** (déclassement « entraînement » Hub) + historique sport filtrable
7. **Déduplication** anti double comptage
8. **Musculation** (formule MET ajustable, calories Decathlon ignorées)
9. **Publication HC complète** (D8) + file de validation + export CSV
10. **Phase 2** : charge hebdo/mensuelle par filtre, appareils connectés (futur bracelet)

## 8. Hors périmètre (phase 1)

- Charge hebdo/mensuelle détaillée (phase 2) ;
- Appareils connectés / futur bracelet (phase 2) ;
- Compte utilisateur, cloud, synchronisation hors HC.
