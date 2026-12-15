# Crédits et licences des données

Les données brutes ne sont pas dans ce dépôt : `pipeline/telecharger.py` les récupère à leur source. La base de l'appli (`build/fahimtu.sqlite`) en contient des extraits, avec les mentions ci-dessous (table `licence`).

| Source | Ce qu'on en utilise | Licence ou conditions |
|---|---|---|
| [Tanzil](https://tanzil.net) | Texte du Coran, écriture othmanienne (version 1.1) | CC BY 3.0. Texte reproduit **sans modification**, avec la mention de copyright de Tanzil et un lien vers tanzil.net. |
| [Quranic Arabic Corpus](https://corpus.quran.com) (version corrigée [mustafa0x/quran-morphology](https://github.com/mustafa0x/quran-morphology)) | Morphologie : découpage des mots, mots de base, racines, nature | GNU GPL. La version corrigée ne déclare pas de licence propre. |
| [QuranEnc](https://quranenc.com) | Traductions françaises : Hamidullah, Rachid Maach, Montada (Noor International), Al-Mukhtasar | Republication autorisée **sans modification**, en citant QuranEnc. Deux erreurs de la source sont réparées (Hamidullah 6:24 et 6:42), avec leur provenance dans `donnees/erreurs_sources.csv`. |
| [Quranic Universal Library (QUL)](https://qul.tarteel.ai) | Mot à mot français et anglais | Licence **non confirmée** par QUL à ce jour. Téléchargement avec un compte gratuit. |
| [Kazimirski, *Dictionnaire arabe-français*](https://archive.org/details/dictionnairearab01bibeuoft) (1860) | Contrôle du sens des racines | Domaine public. Texte numérisé par archive.org. |
| [Arabic Almanac](https://ejtaal.net/aa) ([ejtaal/mr](https://github.com/ejtaal/mr)) | Index des pages de Kazimirski par racine (outil de préparation, rien n'est embarqué) | Pas de licence déclarée |
| [Wiktionnaire français](https://fr.wiktionary.org) | Sens de ~320 racines arabes | CC BY-SA 4.0 |

Nos propres fichiers (`donnees/`) sont sous la même licence que le code, GPL-3.0.
