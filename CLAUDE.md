# Fahimtu : appli de vocabulaire du Coran

Appli Android open source (Kotlin + Jetpack Compose) pour apprendre les mots les plus fréquents du Coran, en arabe, en français et en phonétique.

## À lire au début de chaque session

- `docs/CAHIER_DES_CHARGES.md` : toutes les décisions prises avec l'utilisateur. On le tient à jour à chaque nouvelle décision.
- `docs/journal.md` : le journal des modifications.
- `docs/choix-a-valider.md` : les choix faits sans l'utilisateur, en attente de sa confirmation.

## Règles

1. **Journal obligatoire.** Chaque modification (fichiers, données, dépôt, installation, réglages) est notée dans `docs/journal.md` : la date, ce qui a changé et pourquoi. Une entrée par lot de travail, la plus récente en haut.
2. **Choix à valider.** En travail autonome, une question qu'on aurait posée à l'utilisateur est tranchée puis notée dans `docs/choix-a-valider.md` (contexte, choix fait, autres options). On la lui présente à la fin du travail, et on la retire une fois confirmée.
3. **Langue.** Ce que lit l'utilisateur est en français : les textes de l'appli (qui tutoie), les documents de `docs/`, le README, les notes de version. **Le code est en anglais** (décidé le 17/12/2026) : noms des dossiers, fichiers, classes, fonctions, variables et commentaires, dans l'appli comme dans le pipeline. Exception : les noms déjà enregistrés sur les téléphones ou dans la base (colonnes SQL, clés des réglages, champs de la sauvegarde, identifiants des packs, valeurs d'énumérations stockées) ne changent jamais, pour ne pas perdre la progression.
4. **Git.** Une branche et une pull request par étape ; Claude fusionne lui-même la PR une fois la vérification automatique de GitHub passée. Depuis la publication (17/12/2026), la branche est supprimée une fois fusionnée.
8. **Qualité du code.** Chaque nouvelle fonction a ses tests (tests unitaires pour la logique, tests d'interface pour les parcours importants). Le code est mis en forme par les outils du projet (ktlint pour Kotlin, ruff pour Python) et passe Android Lint. Pas d'erreur avalée en silence : on la journalise ou on l'explique à l'utilisateur. Les fichiers restent de taille raisonnable (au-delà d'environ 500 lignes, on découpe).
5. **Données tierces.** Les fichiers téléchargés vont dans `sources/`, ignoré par Git : les scripts savent les retélécharger. Dans le dépôt, on ne met que notre propre travail (`data/`) et les scripts.
6. **L'utilisateur ne lit pas l'arabe.** On explique simplement et on recommande une option claire.
7. **Fiabilité avant tout.** Un sens français n'est marqué « vérifié » qu'après croisement des sources (voir le cahier des charges, §13).

## Organisation

| Dossier | Contenu | Dans Git ? |
|---|---|---|
| `docs/` | Cahier des charges, journal, choix à valider | Oui |
| `pipeline/` | Scripts Python de préparation des données (phase 0) | Oui |
| `data/` | Notre travail : sens vérifiés, corrections, explications des morceaux… | Oui |
| `sources/` | Sources brutes téléchargées | Non |
| `build/` | Fichiers produits par le pipeline, dont la base SQLite de l'appli | Non |
| `research/` | Scripts d'exploration | Oui |
| `appli/` | L'appli Android (Gradle, Kotlin, Compose) | Oui, sauf `appli/build/` |

## Commandes

```powershell
python pipeline/download.py         # télécharge les sources publiques dans sources/
python pipeline/build_database.py   # construit build/fahimtu.sqlite à partir des sources et de data/
python -m pytest                    # tests du pipeline (typographie, phonétique, notes)
```

Construire et installer l'appli (la base `build/fahimtu.sqlite` doit exister) :

```powershell
cd appli
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
$env:PATH = $env:PATH -replace '"',''   # le PATH contient un guillemet en trop qui casse les tests Gradle
.\gradlew.bat testDebugUnitTest assembleDebug
adb install -r app\build\outputs\apk\debug\app-debug.apk   # « Fahimtu (dev) » sur le téléphone ou l'émulateur
```

Avant une pull request, lancer les mêmes contrôles que GitHub (détails dans `docs/qualite.md`) :

```powershell
.\gradlew.bat ktlintCheck testDebugUnitTest lintDebug assembleDebug   # depuis appli/ ; ktlintFormat remet en forme
python -m ruff check . ; python -m ruff format --check .             # depuis la racine
```

Les mots à mots de QUL demandent un compte gratuit : ils se téléchargent à la main (voir `pipeline/README.md`).
