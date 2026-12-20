# Préparation de l'audio

Rapport de la dernière préparation : `build/audio/RAPPORT.md`.

## Commandes

```powershell
python pipeline/audio/timings.py [--check]        # 1. minutage mot par mot d'Alafasy -> build/audio/minutage_alafasy.json
python pipeline/audio/timings_others.py           #    minutage de Husary, Minshawi et Abdul Basit -> build/audio/minutage_{nom}.json
python pipeline/audio/quran_words.py              # 2. le Coran mot par mot -> build/audio/mots-coran/ + index dans l'appli (1,6 Go à télécharger)
python pipeline/audio/pack_words.py [--limit N]   #    pack Mots  -> build/audio/packs/v3/mots/ + pack-mots-v3.zip
python pipeline/audio/pack_alphabet.py [--per-sound]  # 3. pack Alphabet -> build/audio/packs/alphabet/ + pack-alphabet-v1.zip
python pipeline/audio/pack_names.py               # 4. pack Noms des lettres -> build/audio/packs/noms/ + pack-noms-v1.zip
```

Prérequis : Python 3 (bibliothèque standard seulement), `curl` et `ffmpeg` / `ffprobe` dans le PATH,
et la base `build/fahimtu.sqlite` (voir `pipeline/README.md`).

Les scripts sont relançables : ils ne retéléchargent pas ce qui est déjà dans `sources/audio/`
et ne réencodent pas un extrait déjà fait (`--force` pour tout refaire). Téléchargements un par un,
avec une courte pause, sous un User-Agent générique.

## Sources et licences

| Source | Utilisation | Licence / conditions |
|---|---|---|
| [API quran.com v4](https://api.quran.com/api/v4) : `recitations/7/by_chapter/{sourate}?fields=segments&per_page=300` | Minutage mot par mot d'Alafasy, relatif au fichier MP3 de chaque verset | Pas de licence explicite sur les données ; API publique et ouverte (Quran.Foundation). On cite quran.com. |
| idem : `qdc/audio/reciters/7/audio_files?chapter={sourate}&segments=true` | Minutage relatif aux fichiers d'une sourate entière (en réserve) | idem |
| [EveryAyah](https://everyayah.com/data/Alafasy_128kbps/) : `Alafasy_128kbps/{SSS}{VVV}.mp3` | Audio des versets, découpé pour le pack Mots | Pas de licence formelle ; usage courant : citer le récitateur (Mishary Rashid Alafasy) et EveryAyah |
| [Hugging Face quranhive/quran_word_by_word_audio](https://huggingface.co/datasets/quranhive/quran_word_by_word_audio) | Le Coran lu mot par mot : les mots seuls | CC BY 4.0 : citer QuranHive et dire ce qui est modifié. Lecteur non nommé. |
| [Hugging Face Reinjin/Pelafalan_Huruf_Hijaiyah](https://huggingface.co/datasets/Reinjin/Pelafalan_Huruf_Hijaiyah) : `dataset.zip` | Les 84 sons du pack Alphabet | AFL-3.0 (Academic Free License) : redistribution permise avec la mention de l'auteur et de la licence |
| [Wikimedia Commons : « حروف الأبجدية العربية Arabic alphabet.ogg »](https://commons.wikimedia.org/wiki/File:%D8%AD%D8%B1%D9%88%D9%81_%D8%A7%D9%84%D8%A3%D8%A8%D8%AC%D8%AF%D9%8A%D8%A9_%D8%A7%D9%84%D8%B9%D8%B1%D8%A8%D9%8A%D8%A9_Arabic_alphabet.ogg) (Ibraheem alex, Wikipédia en arabe) | Les 28 noms des lettres, découpés pour le pack Noms des lettres | GFDL 1.2 ou ultérieure : pack à part, avec `CREDITS.txt` et le texte de la GFDL 1.3 dans le zip |
| [Mu'alim al-Qur'an](https://mualim-alquran.com) | Compléments possibles (voyelles longues, soukoun, shadda, tanwin) : seulement listés, pas téléchargés | Leurs conditions d'utilisation disent « Copyright © Mu'alim Al-Qur'an 2023, All rights reserved » : **demander leur accord avant de les utiliser** |

Les fichiers de `verses.quran.com/Alafasy/mp3/` et ceux d'EveryAyah `Alafasy_128kbps` sont identiques
octet pour octet (vérifié par SHA-256) : le minutage par verset vaut pour les deux adresses.

## Fichiers

| Fichier | Rôle |
|---|---|
| `audio_common.py` | Chemins, téléchargement par curl, appels à ffmpeg, normalisation + encodage MP3, manifeste et zip des packs |
| `timings.py` | Télécharge les segments (114 + 114 réponses JSON dans `sources/audio/qurancom/`), contrôle la couverture et écrit les deux fichiers de minutage |
| `timings_others.py` | (ajouté par l'agent de l'appli) même minutage pour Husary, Minshawi et Abdul Basit -> `build/audio/minutage_{nom}.json` |
| `pack_words.py` | Choisit une occurrence par mot, garde 2 mots avant et 1 après, télécharge les versets nécessaires dans `sources/audio/alafasy/versets/`, découpe, normalise, encode ; listes `mots_selection.csv`, `mots_douteux.csv`, `mots_ignores.csv` |
| `quran_words.py` | Télécharge les 77 429 mots, les convertit en mono 64 kb/s, les regroupe par sourate (`001.mp3s`…) et écrit leurs tailles dans `appli/app/src/main/assets/mots_coran.idx`. À publier ensemble : l'index va avec les fichiers |
| `word_forms.py` | Dit si un mot du Coran se prononce comme le mot de la carte, à la terminaison près : `pack_words.py` choisit d'abord ces endroits |
| `pack_names.py` | Télécharge l'enregistrement de Commons (SHA-1 vérifié), le découpe aux silences en 28 noms (ordre hijâ'î vérifié), normalise, encode, ajoute crédits et licence au zip |
| `pack_alphabet.py` | Télécharge et décompresse le dataset, mesure les ~8 900 prises, présélectionne une prise par son, encode ; liste `alphabet_selection.csv` pour la validation à l'oreille |

## Format du minutage (`build/audio/minutage_alafasy.json`)

```json
{"url_modele": "https://everyayah.com/data/Alafasy_128kbps/{SSS}{VVV}.mp3",
 "sourates": {"1": {"versets": [[80, 5140, [[1, 80, 960], [2, 970, 1800], …]], …]}}}
```

`sourates["s"].versets[v-1] = [debut_ms, fin_ms, segments]`, temps relatifs au fichier MP3 **du verset**.
Chaque segment est `[position_du_mot, debut_ms, fin_ms]` (position comme dans la table `mot`, 1 = premier mot).
Rare (23 cas) : un segment qui couvre plusieurs mots a un 4e élément, la position du dernier mot couvert.
`SSS` et `VVV` : numéros de sourate et de verset sur 3 chiffres.
