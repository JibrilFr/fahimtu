# Fahimtu : appli de vocabulaire du Coran

Appli Android open source (Kotlin + Jetpack Compose) pour apprendre les mots les plus fréquents du Coran, en arabe, en français et en phonétique.

## À lire au début de chaque session

- `docs/CAHIER_DES_CHARGES.md` : toutes les décisions prises avec l'utilisateur. On le tient à jour à chaque nouvelle décision.
- `docs/journal.md` : le journal des modifications.
- `docs/choix-a-valider.md` : les choix faits sans l'utilisateur, en attente de sa confirmation.

## Règles

1. **Journal obligatoire.** Chaque modification (fichiers, données, dépôt, installation, réglages) est notée dans `docs/journal.md` : la date, ce qui a changé et pourquoi. Une entrée par lot de travail, la plus récente en haut.
2. **Choix à valider.** En travail autonome, une question qu'on aurait posée à l'utilisateur est tranchée puis notée dans `docs/choix-a-valider.md` (contexte, choix fait, autres options). On la lui présente à la fin du travail, et on la retire une fois confirmée.
3. **Langue.** Tout est rédigé en français. L'appli tutoie l'utilisateur.
4. **Git.** Une branche et une pull request par étape ; Claude fusionne lui-même la PR, **sans supprimer la branche** (on fera le ménage à la publication).
5. **Données tierces.** Les fichiers téléchargés vont dans `sources/`, ignoré par Git : les scripts savent les retélécharger. Dans le dépôt, on ne met que notre propre travail (`donnees/`) et les scripts.
6. **L'utilisateur ne lit pas l'arabe.** On explique simplement et on recommande une option claire.
7. **Fiabilité avant tout.** Un sens français n'est marqué « vérifié » qu'après croisement des sources (voir le cahier des charges, §13).

## Organisation

| Dossier | Contenu | Dans Git ? |
|---|---|---|
| `docs/` | Cahier des charges, journal, choix à valider | Oui |
| `pipeline/` | Scripts Python de préparation des données (phase 0) | Oui |
| `donnees/` | Notre travail : sens vérifiés, corrections, explications des morceaux… | Oui |
| `sources/` | Sources brutes téléchargées | Non |
| `build/` | Fichiers produits par le pipeline, dont la base SQLite de l'appli | Non |
| `recherche/` | Scripts d'exploration | Oui |
| `appli/` | L'appli Android (Gradle, Kotlin, Compose) | Oui, sauf `appli/build/` |

## Commandes

```powershell
python pipeline/telecharger.py   # télécharge les sources publiques dans sources/
python pipeline/construire.py    # construit build/fahimtu.sqlite à partir des sources et de donnees/
```

Construire et installer l'appli (la base `build/fahimtu.sqlite` doit exister) :

```powershell
cd appli
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
$env:PATH = $env:PATH -replace '"',''   # le PATH contient un guillemet en trop qui casse les tests Gradle
.\gradlew.bat testDebugUnitTest assembleDebug
adb install -r app\build\outputs\apk\debug\app-debug.apk   # « Fahimtu (dev) » sur le téléphone ou l'émulateur
```

Les mots à mots de QUL demandent un compte gratuit : ils se téléchargent à la main (voir `pipeline/README.md`).
