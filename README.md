# Calorie Fit Tracker

Application Android d'analyse et de correction des données fitness/santé de l'écosystème
Decathlon (Coach / Outdoor / Kiprun Pacer → Decathlon Hub → Google → Health Connect).

- **Cahier des charges** : [`docs/cahier-des-charges.md`](docs/cahier-des-charges.md) (v1.2, figé)
- **Plan de construction** : [`docs/plan-livrables.md`](docs/plan-livrables.md)

## Stack

- Kotlin natif + Jetpack Compose (Material 3), single-Activity
- Health Connect SDK (`androidx.health.connect:connect-client`)
- Architecture « B + publication » : centre d'analyse indépendant, écriture des valeurs corrigées dans Health Connect
- minSdk 28 · target/compileSdk 35 · Gradle Kotlin DSL + version catalog

## Démarrage

1. Ouvrir le projet dans Android Studio (JDK 17) — le wrapper Gradle est généré à la première synchronisation.
2. Installer **Health Connect** sur l'appareil de test (Pré-Android 14) et y connecter Decathlon Hub / Google Fit.
3. Lancer `app` : l'écran **Sources** cartographie les provenances Health Connect et permet le test de fusion des pas.

## État

Livrable 1 (Fondations) en cours — voir le tableau des livrables.
