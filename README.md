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
5. Au premier lancement : écran **Sources** → « Accorder » → valider les permissions Health Connect.

Health Connect est intégré à Android 14+ ; sur Android 13, installer l'app Health Connect depuis le Play Store.

## Écrans (V1)

- **Sources** : statut HC, permissions, cartographie des provenances (qui écrit quoi, formats, noms de sessions).
- **Historique** : 30 jours — pas / distance / calories par jour (HC) ; activités avec durée, MET,
  calories nettes estimées localement vs calories HC ; BMR calculé (Katch-McArdle si % MG connu, sinon Mifflin-St Jeor).
- **Profil** : saisie locale (sexe, âge, taille, poids, % MG), BMR, valeurs HC de référence — tout chiffré sur l'appareil.

## État

Livrable 1 (Fondations + vérification lecture/calculs) en cours — voir le tableau des livrables.
