<p align="center">
  <img src="docs/images/logo.png" width="112" alt="Le logo de Fahimtu : le mot arabe فهم, « comprendre », en doré sur fond nuit">
</p>

<h1 align="center">Fahimtu</h1>

<p align="center">
  <b>Comprends le Coran, un mot à la fois.</b><br>
  Appli Android gratuite et open source, sans compte et sans publicité.
</p>

<p align="center">
  <a href="https://github.com/JibrilFr/fahimtu/releases/latest"><b>⬇ Télécharger l'appli</b></a>
  &nbsp;·&nbsp; Android 8 ou plus récent &nbsp;·&nbsp; en français
</p>

<p align="center">
  <img src="docs/images/accueil.png" width="200" alt="L'accueil : la part des mots du Coran que tu comprends et la séance du jour">
  <img src="docs/images/coran.png" width="200" alt="L'onglet Coran : chaque mot se touche, avec sa phonétique en dessous">
  <img src="docs/images/fiche.png" width="200" alt="La fiche d'un mot touché dans un verset">
  <img src="docs/images/jeux.png" width="200" alt="Les jeux : Cartes, Quiz, Paires, Sprint, Mot en contexte…">
</p>

**Fahimtu** (فَهِمْتُ, « j'ai compris ») t'apprend **les mots les plus fréquents du Coran**, en arabe, en français et en phonétique : quelques minutes par jour, avec des petits jeux, et un onglet Coran où chaque mot se touche.

## Pourquoi Fahimtu ?

- **451 mots** suffisent pour comprendre **80 %** des mots du Coran, **1 074** pour 90 %, **1 956** pour 95 %. Ces chiffres sont calculés à partir de la morphologie du Coran (voir `pipeline/`).
- Les sens français sont **vérifiés en croisant plusieurs sources** (traductions, mot à mot, dictionnaire de Kazimirski) : pour les 4 805 mots du Coran et leurs 1 651 racines. Ce croisement a été fait avec l'aide d'une IA, et aucun spécialiste de l'arabe ne l'a encore relu : [les corrections sont bienvenues](CONTRIBUTING.md#signaler-une-erreur).
- Tout fonctionne **sur le téléphone**. Seuls les sons se téléchargent, quand on le veut.

## Ce que fait l'appli

| Onglet | Contenu |
|---|---|
| **Accueil** | Ta progression (« Tu comprends 57 % des mots du Coran »), la séance du jour (révisions puis nouveaux mots), les prochains mots à apprendre |
| **Jeux** | Cartes, Quiz, Paires, Sprint, Mot en contexte, Racines, Écoute, Pluriels, Formes des verbes |
| **Mots** | Le dictionnaire : recherche en arabe, en français ou en phonétique, les mots gardés, la fiche complète de chaque mot (sens selon le contexte, racine et famille, versets) |
| **Coran** | Lecture verset par verset avec 4 traductions françaises et la phonétique sous chaque mot si tu veux, chaque mot se touche, mots connus surlignés, récitation (chaque mot s'allume avec Mishary Alafasy) |
| **Alphabet** | Apprendre à lire : les lettres par familles de formes, les voyelles et les signes, la lecture de vrais mots |

La révision espacée utilise **FSRS**, l'algorithme d'Anki, avec deux boutons seulement : Su et Pas su.

## Installer l'appli

1. Sur ton téléphone, ouvre la [dernière version](https://github.com/JibrilFr/fahimtu/releases/latest) et touche **`app-release.apk`**.
2. Ouvre le fichier téléchargé. Android demande d'autoriser l'installation depuis ton navigateur : accepte, puis touche **Installer**.
3. C'est tout. Quand une nouvelle version sort, l'appli te la propose elle-même.

L'appli n'est pas (encore) sur le Play Store. Elle ne demande aucun compte et n'envoie aucune donnée : ta progression reste sur ton téléphone.

## Signaler une erreur

Dans l'appli, chaque fiche a un lien « Signaler une erreur ». Sinon : fahimtu.rule960@passmail.com.

## Contribuer

Signaler une erreur, proposer une idée, construire l'appli, règles du code et des données : tout est dans [`CONTRIBUTING.md`](CONTRIBUTING.md). Fahimtu est développé avec l'aide d'une IA ; les nouveautés de chaque version sont dans les [Releases](https://github.com/JibrilFr/fahimtu/releases).

## Sources et licences

Le code est sous licence **GPL-3.0** (voir `LICENSE`). Chaque source de données garde sa propre licence : voir [`CREDITS.md`](CREDITS.md).
