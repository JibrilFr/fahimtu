# Contribuer à Fahimtu

Merci de vouloir aider ! Fahimtu est une appli Android gratuite et open source pour comprendre le vocabulaire du Coran. Toute aide compte : signaler un sens faux, un son qui coupe, un bug, proposer une idée ou du code.

Pas besoin de savoir programmer pour aider : la plupart des contributions utiles sont des **signalements d'erreurs**.

## Sommaire

- [Signaler une erreur](#signaler-une-erreur)
- [Proposer une amélioration](#proposer-une-amélioration)
- [Organisation du dépôt](#organisation-du-dépôt)
- [Construire l'appli](#construire-lappli)
- [Proposer une modification (pull request)](#proposer-une-modification-pull-request)
- [Règles du code](#règles-du-code)
- [Règles sur les données](#règles-sur-les-données)
- [Licence](#licence)

## Signaler une erreur

Ouvre une [issue](https://github.com/JibrilFr/fahimtu/issues/new/choose) et choisis le formulaire qui correspond :

| Ce qui ne va pas | Formulaire |
|---|---|
| Un **sens** faux ou incomplet, une **traduction** mal rendue, une **phonétique** fausse, un **son** qui ne correspond pas au mot (mauvais mot, coupé, décalé) | « Erreur dans un mot ou une traduction » |
| L'appli **plante**, un écran s'affiche mal, un bouton ne fait rien, un téléchargement échoue | « Bug dans l'appli » |

Pour une erreur de sens, le plus utile est de donner :

- le **mot** (en arabe si tu peux, sinon sa phonétique ou son sens affiché) ;
- le **verset** où tu l'as vu (par exemple 2:255) ;
- ce qui est **faux** et ce qui serait **juste** ;
- ta **source** si tu en as une (dictionnaire, traduction, tafsir). Chaque correction est recoupée avant d'entrer dans l'appli (voir [Règles sur les données](#règles-sur-les-données)).

Dans l'appli, chaque fiche a aussi un lien « Signaler une erreur ».

Tu préfères ne pas écrire en public ? Envoie un message à **fahimtu.rule960@passmail.com**.

## Proposer une amélioration

Ouvre une issue avec le formulaire « Idée ou amélioration » : explique le besoin (ce qui te manque, ce qui est pénible) avant la solution. Pour un gros changement, attends qu'on en ait discuté dans l'issue avant d'écrire du code : ça évite de travailler pour rien.

Jette un œil aux [issues existantes](https://github.com/JibrilFr/fahimtu/issues?q=is%3Aissue) avant de proposer : la question a peut-être déjà été posée.

## Organisation du dépôt

| Dossier | Contenu |
|---|---|
| `appli/` | L'appli Android : Kotlin, Jetpack Compose, Material 3 Expressive |
| `pipeline/` | Scripts Python qui préparent les données (`pipeline/audio/` pour les sons) |
| `data/` | Notre propre travail : sens vérifiés, explications des petits mots collés, corrections, noms des sourates |
| `docs/` | Architecture de l'appli, contrôles de qualité |

Les sons sont dans un dépôt à part, [fahimtu-audio](https://github.com/JibrilFr/fahimtu-audio), publiés en Releases.

## Construire l'appli

### Prérequis

- **Android Studio** (il apporte son propre JDK), ou un **JDK 21** et le SDK Android. Android Studio n'est pas obligatoire : tout se construit en ligne de commande avec Gradle.
- **Python 3.12** ou plus récent, bibliothèque standard seulement (pour reconstruire la base de mots).
- **Git**.

### 1. La base de mots

L'appli embarque une base SQLite, `build/fahimtu.sqlite`, qui n'est pas dans Git (elle contient des extraits de données tierces). Deux façons de l'obtenir :

- **La reconstruire** à partir des sources publiques :

  ```powershell
  python pipeline/download.py         # télécharge les sources dans sources/
  python pipeline/build_database.py   # construit build/fahimtu.sqlite
  ```

  Les mots à mots de QUL demandent un compte gratuit et se téléchargent à la main : voir [`pipeline/README.md`](pipeline/README.md).

- **La télécharger** toute prête depuis la Release `base-v2` du dépôt [JibrilFr/fahimtu-audio](https://github.com/JibrilFr/fahimtu-audio/releases), et la ranger dans `build/fahimtu.sqlite` à la racine du dépôt. C'est le plus simple si tu ne touches qu'au code de l'appli.

### 2. L'appli

```powershell
cd appli
.\gradlew.bat testDebugUnitTest assembleDebug   # sous Linux ou macOS : ./gradlew
```

Gradle lance les tests puis produit l'APK de test dans `appli/app/build/outputs/apk/debug/`. Installe-le avec `adb install -r` (ou depuis Android Studio). Il s'appelle « Fahimtu (dev) » et s'installe **à côté** de la version officielle, sans la remplacer : les progressions restent séparées.

## Proposer une modification (pull request)

1. Fais un fork du dépôt, puis crée une branche à partir de `main`.
2. **Une pull request par changement** : une correction ou une fonction à la fois. Une petite PR se relit vite ; une grosse attend.
3. Remplis le modèle de PR : ce qui change, pourquoi, comment tu l'as testé.
4. La vérification GitHub doit passer avant la fusion.

## Règles du code

- **Le code est en anglais** : noms des dossiers, fichiers, classes, fonctions, variables et commentaires, dans l'appli comme dans le pipeline.
  - Exception : les noms déjà enregistrés sur les téléphones ou dans la base (colonnes SQL, clés des réglages, champs de la sauvegarde, identifiants des packs, valeurs stockées) **ne changent jamais**, sinon les utilisateurs perdent leur progression.
- **Ce que lit l'utilisateur est en français** : les textes de l'appli, la documentation de `docs/`, le README, les notes de version. L'appli **tutoie** l'utilisateur, avec des phrases simples, sans jargon.
- **Les textes de l'appli vont dans `appli/app/src/main/res/values/strings.xml`**, jamais écrits en dur dans le code Kotlin : `stringResource(R.string.…)` dans Compose, `getString(…)` ailleurs, et un `<plurals>` pour les accords (« 1 mot », « 2 mots »), lu avec `pluralText(…)` / `quantityText(…)` (`ui/Plurals.kt`). Clés en anglais, préfixées par écran (`home_…`, `words_…`, `cd_…` pour TalkBack, `notif_…`…). Un test (`HardcodedTextTest`) signale un texte oublié dans le code.
- **Des tests.** Chaque nouvelle fonction a ses tests : tests unitaires pour la logique (`appli/app/src/test/`), tests d'interface pour les parcours importants. Côté pipeline, les tests sont dans `pipeline/tests/` (pytest) : `python -m pytest`.
- **Mise en forme automatique** : **ktlint** pour Kotlin, **ruff** pour Python. Le code doit aussi passer **Android Lint**.
- **Pas d'erreur avalée en silence.** Une erreur est soit journalisée, soit expliquée à l'utilisateur, jamais ignorée sans trace.
- **Des fichiers de taille raisonnable** : au-delà d'environ 500 lignes, on découpe.

> GitHub lance ces contrôles sur chaque pull request. Pour les lancer sur ton ordinateur avant de l'ouvrir : voir [`docs/qualite.md`](docs/qualite.md).

## Règles sur les données

- **Fiabilité avant tout.** Un sens français n'est marqué « vérifié » qu'après **croisement de plusieurs sources** : mot à mot de QUL, sens anglais du Quranic Arabic Corpus, traductions françaises du verset, explication d'Al-Mukhtasar, dictionnaire de Kazimirski. Si elles ne concordent pas, on fait une recherche ciblée et on note la décision. La méthode complète est dans [`pipeline/verification_guidelines.md`](pipeline/verification_guidelines.md).
- **Traçabilité.** Chaque sens garde, dans les fichiers de `data/`, ses sources et sa méthode de validation. Ces remarques de travail restent dans `note_interne` et ne sont jamais affichées dans l'appli.
- **Pas de données tierces dans Git.** Les fichiers téléchargés vont dans `sources/`, ignoré par Git : les scripts savent les retélécharger. Le dépôt ne contient que notre propre travail (`data/`) et les scripts. Les sons sont dans un dépôt à part, [fahimtu-audio](https://github.com/JibrilFr/fahimtu-audio).
- **Licences.** N'ajoute une source (texte, son, police, bibliothèque) que si sa licence permet de la redistribuer, et crédite-la dans [`CREDITS.md`](CREDITS.md). Certaines sources demandent un texte **non modifié** (Tanzil, QuranEnc) : on ne les retouche pas ; une erreur de la source se corrige à part, avec sa provenance (`data/source_errors.csv`).

## Licence

Fahimtu est sous licence **GPL-3.0** (voir [`LICENSE`](LICENSE)). En proposant une contribution, tu acceptes qu'elle soit publiée sous cette même licence. Chaque source de données garde sa propre licence : voir [`CREDITS.md`](CREDITS.md).
