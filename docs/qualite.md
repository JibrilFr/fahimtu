# Outils de qualité du code

Ces outils vérifient le code automatiquement. Ils tournent sur GitHub à chaque pull request
(workflow « Vérification », `.github/workflows/verification.yml`) et peuvent se lancer sur l'ordinateur.

| Outil | Pour quoi | Réglages |
|---|---|---|
| Tests unitaires (JUnit) | La logique de l'appli donne les bons résultats | `appli/app/src/test/` |
| Android Lint | Erreurs propres à Android (ressources, compatibilité, Compose…) | `lint { … }` dans `appli/app/build.gradle.kts` |
| ktlint (+ règles Compose) | Mise en forme du Kotlin, bonnes pratiques Compose | `.editorconfig` à la racine |
| ruff | Erreurs et mise en forme du Python (`pipeline/`, `research/`) | `ruff.toml` à la racine |
| Tests du pipeline (pytest) | Typographie, phonétique, tri des notes | `pipeline/tests/`, `pytest.ini` à la racine |
| Dependabot | Propose chaque mois les mises à jour des bibliothèques | `.github/dependabot.yml` |

## Lancer les contrôles sur l'ordinateur

Appli (PowerShell, depuis `appli/`, la base `build/fahimtu.sqlite` doit exister) :

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
$env:PATH = $env:PATH -replace '"',''
.\gradlew.bat ktlintCheck testDebugUnitTest lintDebug assembleDebug   # tout ce que vérifie GitHub
.\gradlew.bat ktlintFormat                                         # remet en forme le Kotlin automatiquement
```

Rapports : `appli/app/build/reports/` (lint : `lint-results-debug.html`, ktlint : `ktlint/`).

Python (depuis la racine) :

```powershell
python -m pip install -r requirements-dev.txt   # une fois : installe ruff et pytest
python -m ruff check .                          # erreurs (ajouter --fix pour corriger ce qui peut l'être)
python -m ruff format .                         # remet en forme
python -m pytest                                # tests du pipeline
```

## Ce qui est mis de côté pour l'instant (« baseline »)

Les outils sont arrivés après le code : le code existant ne respecte pas encore toutes les règles.
Pour que la vérification passe dès aujourd'hui, les problèmes **déjà présents** sont mis de côté ;
seuls les **nouveaux** problèmes font échouer la vérification. Le passage du code en anglais
(renommage + reformatage complet) doit faire disparaître ces mises de côté :

- **ktlint** : `appli/app/ktlint-baseline.xml` (132 écarts, dans les écrans de `ui/` pas encore passés en
  anglais : `ui/alphabet`, `ui/coran`, `ui/jeux`, `ui/reglages` ; surtout des règles Compose,
  `modifier-missing-check`, et de la mise en forme que ktlint ne corrige pas seul, comme les points-virgules
  et les lignes trop longues ; 88 de ces écarts sont dans deux fichiers pas encore reformatés,
  `ui/coran/PhonetiqueVerset.kt` et `ui/alphabet/Lettres.kt`). La coque (`ui/*.kt`), `ui/components/` et
  `ui/theme/` n'en ont plus qu'un (`TileRow` sans paramètre `modifier`) ; `ui/home/`, `ui/session/`,
  `ui/words/` et `ui/onboarding/` n'en ont plus aucun.
  Elle repère les écarts par ligne et colonne : dès qu'on modifie un fichier, ses écarts décalés
  réapparaissent. Il faut donc lancer `ktlintFormat` sur les fichiers qu'on touche (il reformate aussi
  `PhonetiqueVerset.kt` et `Lettres.kt` : annuler ces deux changements tant qu'on ne les traite pas). Pour la retirer : `.\gradlew.bat ktlintFormat`, corriger à la main ce
  qui reste (`ktlintCheck`), supprimer le fichier et la ligne `baseline.set(…)` dans `appli/app/build.gradle.kts`.
- **Android Lint** : `appli/app/lint-baseline.xml` (1 erreur, 6 avertissements, 3 suggestions).
  L'erreur : dans le manifeste, le service de lecture audio exporté (`ExportedService`, normal pour
  Media3 : à justifier par un `tools:ignore`). Les avertissements : surtout `UseKtx` et
  `AutoboxingStateCreation`. Les caractères invisibles (U+FEFF, marques d'isolement U+2068/U+2069,
  espaces insécables) s'écrivent avec `\u` dans le code (`"\u2068"`), jamais tels quels : Lint les
  signale (`ByteOrderMark`, `BidiSpoofing`).
  Après correction : régénérer avec `.\gradlew.bat updateLintBaseline` (ou supprimer le fichier s'il ne
  reste rien).

## Rendre la vérification obligatoire avant de fusionner (pas encore activé)

Aujourd'hui, la vérification s'affiche sur chaque pull request mais ne bloque rien. Pour l'imposer :
GitHub → dépôt → **Settings → Branches → Add branch ruleset** (ou *Rules → Rulesets*), cible `main`,
cocher **Require status checks to pass** et ajouter les contrôles « Appli Android » et « Scripts Python ».
Laisser le propriétaire dans **Bypass list** pour pouvoir fusionner en cas d'urgence.
