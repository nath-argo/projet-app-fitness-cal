# Plan de construction — livrables

Ordre et statut (CDC : `docs/cahier-des-charges.md` §7).

| # | Livrable | Contenu | Statut |
|---|----------|---------|--------|
| 1 | Fondations | Projet Kotlin/Compose, permissions HC **lecture seule**, écran Sources (cartographie des provenances), écran Historique (pas/distance/temps/activités + calculs calories base/activité), profil chiffré Keystore (AES-256-GCM) | 🚧 en cours |
| 2 | Poids | Lecture, historique, saisie → écriture HC | À faire |
| 3 | BMR | Profil + Katch-McArdle / Mifflin-St Jeor | À faire |
| 4 | Marche corrigée segmentée | Segments 5 min / 500 m / 250 m, MET par vitesse, calibration, édition + alertes | À faire |
| 5 | UI Google Fit-style | Périodes jour/semaine/mois/année, tuiles Calories/Distance/Pas, badges provenance, courbes poids/composition | 🚧 démarré (anneaux d'accueil, drawer Sources) |
| 6 | Activités & classification | Déclassement « entraînement » Hub, historique sport filtrable | À faire |
| 7 | Déduplication | Anti double comptage | 🚧 partiel (pas : fusion des chevauchements intra-source + source principale du jour ; détail `stepsByOrigin` sur l'accueil pour diagnostic) |
| 8 | Musculation | MET ajustable (3,5–6,0, défaut 3,7), calories Decathlon ignorées | À faire |
| 9 | Publication HC complète | D8 + toggles d'écriture + test de fusion des pas + file de validation + export CSV — **phase 2, après la V1 lecture seule** | Reporté |
| 10 | Phase 2 | Charge hebdo/mensuelle par filtre, appareils connectés | À faire |

Chaque livrable est livré sur une branche dédiée avec une pull request.
