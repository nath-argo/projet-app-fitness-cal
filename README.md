# Calorie Fit Tracker

Application Android d'analyse et de correction des données fitness/santé de l'écosystème
Decathlon (Coach / Outdoor / Kiprun Pacer → Decathlon Hub → Google → Health Connect).

- **Cahier des charges** : [`docs/cahier-des-charges.md`](docs/cahier-des-charges.md) (v1.2 + décision V1 lecture seule)
- **Plan de construction** : [`docs/plan-livrables.md`](docs/plan-livrables.md)

## Stack

- Kotlin natif + Jetpack Compose (Material 3 / Material You : couleurs dynamiques Android 12+), single-Activity
- Health Connect SDK (`androidx.health.connect:connect-client` 1.1.0), **lecture seule en V1**
- Stockage local chiffré : Keystore Android, AES-256-GCM (`SecureStore`)
- Architecture « B » : centre d'analyse indépendant ; HC/Google = entrants uniquement en V1
- minSdk 28 · compileSdk 36 · AGP 8.9.1 · Gradle 8.11.1

## Installation sur téléphone (sans ordinateur)

1. Ouvrir l'onglet **Actions** du dépôt sur github.com (navigateur du téléphone, connecté à GitHub).
2. Ouvrir le run **Android CI** le plus récent (branche de la PR).
3. Télécharger l'artefact **app-debug** (ZIP) → décompresser → ouvrir `app-debug.apk`.
4. Autoriser « Installer des applis inconnues » pour le navigateur si demandé.
   - En cas de « conflit avec un package déjà présent » : désinstaller une seule fois l'ancienne
     version de Calorie Fit Tracker, puis réinstaller. Depuis la v0.2.0, tous les builds sont
     signés avec la même clé (`keystore/caloriefit-debug.keystore`) : les mises à jour suivantes
     s'installent directement, sans désinstallation.
5. Au premier lancement : écran **Sources** → « Accorder » → valider les permissions Health Connect.

Health Connect est intégré à Android 14+ ; sur Android 13, installer l'app Health Connect depuis le Play Store.

## Écrans (V1)

- **Accueil** (style Google Fit/Health) : anneaux de progression (pas / 10 000, calories actives / 300), cartes Distance et Calories totales, détail des pas par provenance (diagnostic dédup), activités du jour, BMR.
- **Dépense** : historique 30 j des activités — heure début → fin, type, durée, distance, pas (si marche),
  calories brut / net (calcul local, MET × poids − BMR) vs calories Health Connect.
- **Corporel** : profil local chiffré (sexe, date de naissance → âge auto, taille, poids, % MG), BMR
  (Katch-McArdle si % MG connu, sinon Mifflin-St Jeor), historique HC poids / masse grasse (90 j).
- **Sources** : statut HC, permissions (revérifiées au démarrage), cartographie des provenances — accessible via le **menu triple barre** (drawer) ; la barre du bas contient Accueil / Dépense / Corporel.

## État

Livrable 1 (Fondations + vérification lecture/calculs) en cours — voir le tableau des livrables.
