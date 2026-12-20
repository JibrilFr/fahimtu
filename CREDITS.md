# Crédits et licences des données

Les données brutes ne sont pas dans ce dépôt : `pipeline/download.py` les récupère à leur source. La base de l'appli (`build/fahimtu.sqlite`) en contient des extraits, avec les mentions ci-dessous (table `licence`).

| Source | Ce qu'on en utilise | Licence ou conditions |
|---|---|---|
| [Tanzil](https://tanzil.net) | Texte du Coran, écriture othmanienne (version 1.1) | CC BY 3.0. Texte reproduit **sans modification**, avec la mention de copyright de Tanzil et un lien vers tanzil.net. |
| [Quranic Arabic Corpus](https://corpus.quran.com) (version corrigée [mustafa0x/quran-morphology](https://github.com/mustafa0x/quran-morphology)) | Morphologie : découpage des mots, mots de base, racines, nature | GNU GPL. La version corrigée ne déclare pas de licence propre. |
| [QuranEnc](https://quranenc.com) | Traductions françaises : Hamidullah, Rachid Maach, Montada (Noor International), Al-Mukhtasar | Republication autorisée **sans modification**, en citant QuranEnc. Deux erreurs de la source sont réparées (Hamidullah 6:24 et 6:42), avec leur provenance dans `data/source_errors.csv`. |
| [Quranic Universal Library (QUL)](https://qul.tarteel.ai) | Mot à mot français et anglais | Licence **non confirmée** par QUL à ce jour. Téléchargement avec un compte gratuit. |
| [Kazimirski, *Dictionnaire arabe-français*](https://archive.org/details/dictionnairearab01bibeuoft) (1860) | Contrôle du sens des racines | Domaine public. Texte numérisé par archive.org. |
| [Arabic Almanac](https://ejtaal.net/aa) ([ejtaal/mr](https://github.com/ejtaal/mr)) | Index des pages de Kazimirski par racine (outil de préparation, rien n'est embarqué) | Pas de licence déclarée |
| [Wiktionnaire français](https://fr.wiktionary.org) | Sens de ~320 racines arabes | CC BY-SA 4.0 |
| [quran.com](https://quran.com) (API v4) | Minutage mot par mot de la récitation d'Alafasy (pour allumer chaque mot pendant la récitation, et découper le pack Mots) ; texte d'Hamidullah pour réparer le verset 6:24 | Conditions de la Quran Foundation ; utilisé seulement pendant la préparation des données. |

## Sons

Les sons sont publiés dans un dépôt à part, [JibrilFr/fahimtu-audio](https://github.com/JibrilFr/fahimtu-audio), et téléchargés par l'appli à la demande.

| Source | Ce qu'on en utilise | Licence ou conditions |
|---|---|---|
| [EveryAyah](https://everyayah.com) | Récitations verset par verset : Mishary Rashid Alafasy, Mahmoud Khalil Al-Husary, Mohamed Siddiq Al-Minshawi, Abdul Basit Abdul Samad. Pack Mots découpé dans la récitation d'Alafasy. | Pas de licence formelle ; usage courant en citant le récitateur et EveryAyah. Retrait sur simple demande. |
| [QuranHive](https://huggingface.co/datasets/quranhive/quran_word_by_word_audio) (Hugging Face) | Le Coran lu mot par mot : les mots seuls du Coran et du pack Mots. Version modifiée : mono, MP3 64 kb/s, regroupée par sourate (`pipeline/audio/quran_words.py`). Le lecteur n'est pas nommé par la source. | CC BY 4.0 |
| [Pelafalan Huruf Hijaiyah](https://huggingface.co/datasets/Reinjin/Pelafalan_Huruf_Hijaiyah) (Hugging Face) | Les 84 sons de l'alphabet (28 lettres × a, i, ou) | AFL-3.0 |
| [حروف الأبجدية العربية Arabic alphabet.ogg](https://commons.wikimedia.org/wiki/File:%D8%AD%D8%B1%D9%88%D9%81_%D8%A7%D9%84%D8%A3%D8%A8%D8%AC%D8%AF%D9%8A%D8%A9_%D8%A7%D9%84%D8%B9%D8%B1%D8%A8%D9%8A%D8%A9_Arabic_alphabet.ogg) (Wikimedia Commons), voix d'**Ibraheem alex** (Wikipédia en arabe, 2011) | Pack « Noms des lettres » : les 28 noms (alif, bâ'… yâ'). Version modifiée : découpée en un fichier par lettre aux silences, volume ramené à −18 LUFS, mono, MP3 64 kb/s (`pipeline/audio/pack_noms.py`). | GNU Free Documentation License 1.2 ou ultérieure, sans sections invariantes ; distribué sous la GFDL 1.3 (`appli/licenses/sounds-letter-names-GFDL-1.3.txt`, aussi dans le pack avec `CREDITS.txt`) |

## Code et polices tiers

| Élément | Licence |
|---|---|
| Police [Kitab](https://github.com/quranacademy/kitab-font) (Quran Academy, Khaled Hosny, d'après Scheherazade de SIL), pour tout le texte arabe. Version modifiée : agrandie de 10 % (`unitsPerEm` 2048 → 1862), rien d'autre ne change. | SIL Open Font License 1.1 (`appli/licenses/font-Kitab-OFL.txt`) |
| Police [Amiri](https://github.com/aliftype/amiri) (Khaled Hosny) : Amiri Bold pour le dessin de l'icône (فهم) | SIL Open Font License 1.1 (`appli/licenses/font-Amiri-OFL.txt`) |
| [Haze](https://github.com/chrisbanes/haze) (Chris Banes), verre dépoli | Apache 2.0 |
| Jetpack Compose, Material 3, AndroidX dont Media3 pour la récitation (Google) | Apache 2.0 |
| [FSRS](https://github.com/open-spaced-repetition) : formules et paramètres par défaut, réécrits en Kotlin | MIT |

Nos propres fichiers (`data/`) sont sous la même licence que le code, GPL-3.0.
