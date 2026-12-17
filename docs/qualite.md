# Outils de qualité du code

Ces outils vérifient le code automatiquement. Ils tournent sur GitHub à chaque pull request
(workflow « Vérification », `.github/workflows/verification.yml`) et peuvent se lancer sur l'ordinateur.

| Outil | Pour quoi | Réglages |
|---|---|---|
| Tests unitaires (JUnit) | La logique de l'appli donne les bons résultats (ViewModels compris : voir `docs/architecture.md`) | `appli/app/src/test/` |
| Android Lint | Erreurs propres à Android (ressources, compatibilité, Compose…) | `lint { … }` dans `appli/app/build.gradle.kts` |
| ktlint (+ règles Compose) | Mise en forme du Kotlin, bonnes pratiques Compose | `.editorconfig` à la racine |
| ruff | Erreurs et mise en forme du Python (`pipeline/`, `research/`) | `ruff.toml` à la racine |
| Tests du pipeline (pytest) | Typographie, phonétique, tri des notes | `pipeline/tests/`, `pytest.ini` à la racine |
| Dependabot | Propose chaque mois les mises à jour des bibliothèques | `.github/dependabot.yml` |

## Textes de l'appli

Tous les textes affichés (écrans, boutons, messages, descriptions TalkBack, notifications) sont dans
`appli/app/src/main/res/values/strings.xml`, avec des `<plurals>` pour les accords. Deux contrôles empêchent d'en
réécrire un dans le code :

- **Android Lint**, règle `HardcodedText`, passée en erreur (`error += setOf("HardcodedText")` dans
  `build.gradle.kts`). Elle ne regarde que les mises en page XML : Android Lint n'a pas de règle pour les textes
  écrits en dur dans Compose.
- **`HardcodedTextTest`** (tests unitaires) comble ce manque : il cherche dans le Kotlin un texte écrit tel quel là où
  l'appli en affiche un (`Text("…")`, `contentDescription = "…"`, `title = "…"`, `showMessage("…")`, notifications…).
  Un texte fait seulement de nombres, de symboles ou de valeurs (`"$fait / $total"`, `" · "`) est accepté, ainsi que le
  nom « Fahimtu ».
- Le même test vérifie que les pluriels passent par `pluralText` / `quantityText` (`ui/Plurals.kt`) : ils
  suivent les règles de la langue des textes (`app_text_language`, « fr » : « 0 mot »), et non celles du téléphone
  (un téléphone réglé en anglais afficherait « 0 mots »).

Restent volontairement dans le code : les valeurs enregistrées (clés des réglages, SQL, `storedName`, identifiants
des packs), les URL, les messages de journalisation, les tableaux des lettres de l'alphabet (`ui/alphabet/Letters.kt` :
contenu pédagogique lié à la transcription française, comme le contenu de la base) et les noms propres.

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

## Ce qui est mis de côté (« baseline »)

Les outils sont arrivés après le code. Le passage du code en anglais (renommage + reformatage complet) a
fait disparaître presque toutes les mises de côté :

- **ktlint** : plus de baseline. Tout le Kotlin respecte les règles de `.editorconfig` (règles Compose
  comprises) : `ktlintCheck` doit passer tel quel. Lancer `.\gradlew.bat ktlintFormat` avant de valider ;
  ce qu'il ne corrige pas seul (lignes trop longues, paramètre `modifier` manquant…) se corrige à la main.
- **Android Lint** : `appli/app/lint-baseline.xml` (1 erreur, 3 avertissements) ; seuls les **nouveaux**
  problèmes font échouer la vérification. Il reste :
  - l'erreur `ExportedService` : dans le manifeste, le service de lecture audio exporté (normal pour Media3 :
    à justifier par un `tools:ignore`) ;
  - `UseKtx` dans `MainActivity.kt` (`ColorDrawable` → `toDrawable()`) ;
  - `UnusedAttribute` (`enableOnBackInvokedCallback`, ignoré par les vieux Android) ;
  - `PropertyEscape` dans `local.properties` (fichier propre à chaque ordinateur).

  Les caractères invisibles (U+FEFF, marques d'isolement U+2068/U+2069, espaces insécables) s'écrivent avec
  `\u` dans le code (`"\u2068"`), jamais tels quels : Lint les signale (`ByteOrderMark`, `BidiSpoofing`).
  Après correction : régénérer avec `.\gradlew.bat updateLintBaseline` (ou supprimer le fichier s'il ne
  reste rien).

## Rendre la vérification obligatoire avant de fusionner (pas encore activé)

Aujourd'hui, la vérification s'affiche sur chaque pull request mais ne bloque rien. Pour l'imposer :
GitHub → dépôt → **Settings → Branches → Add branch ruleset** (ou *Rules → Rulesets*), cible `main`,
cocher **Require status checks to pass** et ajouter les contrôles « Appli Android » et « Scripts Python ».
Laisser le propriétaire dans **Bypass list** pour pouvoir fusionner en cas d'urgence.
