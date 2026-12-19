# Pipeline de préparation des données (phase 0)

Méthode de vérification des sens : [`verification_guidelines.md`](verification_guidelines.md).

## Étapes

```powershell
python pipeline/download.py                 # 1. sources publiques -> sources/
python -m pytest                            # (tests : typographie, phonétique, notes ; voir docs/qualite.md)
python pipeline/verification.py prepare 451 9   # 2. dossiers de vérification -> build/verification/
#   ... vérification des sens (consignes : pipeline/verification_guidelines.md) -> data/meanings/batch_XX.json
python pipeline/verification.py merge       # 3. -> data/verified_meanings.json
python pipeline/build_database.py           # 4. -> build/fahimtu.sqlite et build/rapport.json
```

## Téléchargement manuel : QUL

Les mots à mots de la Quranic Universal Library demandent un compte gratuit sur [qul.tarteel.ai](https://qul.tarteel.ai).
1. Connecte-toi.
2. Télécharge, au format JSON, « French wbw translation » et « English Word by Word Translation ».
3. Range les deux fichiers dans `sources/qul/` sans les décompresser : `french-wbw-translation.json.zip` et `english-wbw-translation.json.zip`.

`download.py` vérifie leurs empreintes MD5.

## Fichiers

Le code (noms de fichiers, fonctions, variables, commentaires) est en anglais ; les noms des tables et colonnes
de la base, les clés JSON de `data/` et les textes affichés restent en français (l'appli et les données les utilisent).

| Fichier | Rôle |
|---|---|
| `common.py` | Chemins, lecture des sources, aides pour l'arabe |
| `download.py` | Télécharge les sources publiques, tient `sources/manifeste.json` (adresse, date, SHA-256) |
| `lexicon.py` | Mots de base : fréquences, rangs, couverture, catégories, formes, mots à mots regroupés |
| `phonetics.py` | Phonétique française et académique (DIN 31635) |
| `typography.py` | Typographie française des traductions (espaces insécables avant : ; ! ?, guillemets « », pas d'espace avant . ou ,), appliquée par `build_database.py` sans toucher aux mots |
| `roots.py` | Page de Kazimirski de chaque racine (index de l'Arabic Almanac) et sens du Wiktionnaire. `python pipeline/roots.py كتب` affiche la page. |
| `verification.py` | Prépare les dossiers de vérification des sens et fusionne les résultats |
| `notes.py` | Sépare, dans les notes des mots, les remarques de travail (sources, corpus, « à vérifier »…) des astuces pour l'utilisateur : `python pipeline/notes.py split` les range dans `note_interne`, jamais envoyé dans l'appli. `build_database.py` filtre aussi et avertit s'il en reste. |
| `verification_guidelines.md` | La méthode et le format de vérification des sens |
| `build_database.py` | Construit la base SQLite de l'appli et un rapport de contrôle |
| `logo_icon.py` | Tracé vectoriel du logo « فهم » pour l'icône de l'appli |
| `tests/` | Tests pytest de la typographie, de la phonétique et des notes (`python -m pytest`) |

## Base produite : `build/fahimtu.sqlite`

| Table | Contenu |
|---|---|
| `lemme` | Les mots de base (4 805) : arabe, racine, catégorie, fréquence, couverture, palier, phonétiques, sens vérifié, confiance, thème… |
| `sens_contexte` | Les sens selon le contexte, quand un mot en a plusieurs |
| `forme` | Les formes rencontrées (pluriels, formes des verbes) |
| `racine` | Les racines : sens général, confiance, page de Kazimirski |
| `mot` | Les 77 429 mots du Coran : forme, mot de base, découpage en morceaux, mot à mot français et anglais |
| `morceau` | Les explications des petits morceaux collés (préfixes, suffixes, marques de forme) |
| `verset`, `traduction`, `sourate` | Le texte, les 4 traductions, les noms des sourates |
| `licence`, `meta` | Mentions obligatoires des sources, version des données |
