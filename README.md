# Calorie Fit Tracker — version simple

Application Android minimale (Kotlin + Jetpack Compose, Material You) qui :

- lit **Health Connect** (agrégat du jour, lecture seule) : **pas**, **distance**, **calories actives** ;
- calcule les **calories totales du jour** = calories actives + part du jour du **métabolisme de base** ;
- permet de saisir les **données corporelles** : sexe, année de naissance (âge auto), taille, poids,
  % de masse grasse (optionnel) — stockées localement (SharedPreferences) ;
- calcule le **BMR** : Katch-McArdle si % MG connu (3–60 %), sinon Mifflin-St Jeor ;
- fournit un **widget écran d'accueil** (pas / distance / calories) actualisé toutes les 30 min
  et à chaque actualisation de l'app.

Fichiers principaux : `MainActivity.kt` (écran unique), `Hc.kt` (lecture HC via agrégat),
`Profile.kt` (profil + BMR), `MetricsWidgetProvider.kt` (widget).

## Installation de l'APK (sans ordinateur)

1. Ouvrir l'onglet **Actions** du dépôt.
2. Ouvrir le run **Android CI** le plus récent (branche de la PR).
3. Télécharger l'artefact **app-debug** (ZIP) → décompresser → ouvrir `app-debug.apk`.
4. Autoriser « Installer des applis inconnues » pour le navigateur si demandé.
   - En cas de « conflit avec un package déjà présent » : désinstaller une seule fois l'ancienne
     version, puis réinstaller. Tous les builds sont signés avec la même clé
     (`keystore/caloriefit-debug.keystore`) : les mises à jour suivantes s'installent directement.
5. Au premier lancement : « Accorder les permissions » → valider dans Health Connect.

## Widget

Appui long sur l'écran d'accueil Android → Widgets → **Calorie Fit Tracker** → ajouter.

## Historique

Les specs complètes (v1.2) restent dans `docs/` ; l'application a été **réinitialisée en version
simple** à la demande (lecture HC pas/distance/calories + profil corporel + widget). Les écrans
avancés (historique, drawer, cartographie des sources) pourront être réintroduits progressivement.
