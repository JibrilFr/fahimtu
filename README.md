# Fahimtu

**Fahimtu** (فَهِمْتُ, « j'ai compris ») est une appli Android gratuite, open source, sans compte et sans publicité, pour **apprendre les mots les plus fréquents du Coran** : en arabe, en français et en phonétique, avec des petits jeux et un onglet Coran où chaque mot se touche.

> **Télécharger l'appli :** l'APK est dans la [dernière version publiée](https://github.com/JibrilFr/fahimtu/releases/latest) (Android 8 ou plus récent).

## Le principe

- **451 mots** suffisent pour comprendre **80 %** des mots du Coran, **1 074** pour 90 %, **1 956** pour 95 %. Ces chiffres sont calculés à partir de la morphologie du Coran (voir `pipeline/`).
- Les sens français sont **vérifiés en croisant plusieurs sources** (traductions, mot à mot, dictionnaire de Kazimirski) : pour les 4 805 mots du Coran et leurs 1 651 racines. Ce croisement a été fait avec l'aide d'une IA, et aucun spécialiste de l'arabe ne l'a encore relu : [les corrections sont bienvenues](CONTRIBUTING.md#signaler-une-erreur).
- Tout fonctionne **sur le téléphone**. Seuls les sons se téléchargent, quand on le veut.

## Ce que fait l'appli

| Onglet | Contenu |
|---|---|
| **Accueil** | Ta progression (« Tu comprends 57 % des mots du Coran »), la séance du jour (révisions puis nouveaux mots), les prochains mots à apprendre |
| **Jeux** | Cartes, Quiz, Paires, Sprint, Mot en contexte, Racines, Écoute, Pluriels, Formes des verbes |
| **Mots** | Le dictionnaire : recherche en arabe, en français ou en phonétique, les mots gardés, la fiche complète de chaque mot (sens selon le contexte, racine et famille, versets) |
| **Coran** | Lecture verset par verset avec 4 traductions françaises, chaque mot se touche, mots connus surlignés, récitation (chaque mot s'allume avec Mishary Alafasy) |
| **Alphabet** | Apprendre à lire : les lettres par familles de formes, les voyelles et les signes, la lecture de vrais mots |

La révision espacée utilise **FSRS**, l'algorithme d'Anki, avec deux boutons seulement : Su et Pas su.

## Organisation du dépôt

| Dossier | Contenu |
|---|---|
| `appli/` | L'appli Android : Kotlin, Jetpack Compose, Material 3 Expressive |
| `pipeline/` | Scripts Python qui préparent les données (`pipeline/audio/` pour les sons) |
| `data/` | Notre propre travail : sens vérifiés, explications des petits mots collés, corrections, noms des sourates |
| `docs/` | Architecture de l'appli, contrôles de qualité |
| `research/` | Scripts d'exploration |

Les sons sont dans un dépôt à part, [fahimtu-audio](https://github.com/JibrilFr/fahimtu-audio), publiés en Releases.

## Construire l'appli

1. **Les données.** Python 3.12 ou plus récent, bibliothèque standard seulement.

   ```powershell
   python pipeline/download.py         # télécharge les sources publiques dans sources/
   python pipeline/build_database.py   # construit build/fahimtu.sqlite
   ```

   Les mots à mots de QUL demandent un compte gratuit : voir [`pipeline/README.md`](pipeline/README.md).

2. **L'appli.** JDK 17 ou plus (celui d'Android Studio convient) et le SDK Android.

   ```powershell
   cd appli
   .\gradlew.bat testDebugUnitTest assembleDebug
   ```

   L'APK de test (`app/build/outputs/apk/debug/`) s'installe à côté de la version officielle, sous le nom « Fahimtu (dev) ».

## Signaler une erreur

Dans l'appli, chaque fiche a un lien « Signaler une erreur ». Sinon : fahimtu.rule960@passmail.com.

## Développement

Fahimtu est développé avec l'aide d'une IA. Les nouveautés de chaque version sont dans les [Releases](https://github.com/JibrilFr/fahimtu/releases).

## Contribuer

Signaler une erreur, proposer une idée, construire l'appli, règles du code et des données : tout est dans [`CONTRIBUTING.md`](CONTRIBUTING.md).

## Sources et licences

Le code est sous licence **GPL-3.0** (voir `LICENSE`). Chaque source de données garde sa propre licence : voir [`CREDITS.md`](CREDITS.md).
