# Pipeline de préparation des données (phase 0)

Méthode complète : cahier des charges, §13.

## Étapes

```powershell
python pipeline/telecharger.py              # 1. sources publiques -> sources/
python pipeline/phonetique.py               # (tests du générateur de phonétique)
python pipeline/typographie.py              # (tests de la typographie des traductions)
python pipeline/verification.py preparer 451 9   # 2. dossiers de vérification -> build/verification/
#   ... vérification des sens (consignes : pipeline/consignes_verification.md) -> donnees/sens/lot_XX.json
python pipeline/verification.py fusionner   # 3. -> donnees/sens_verifies.json
python pipeline/construire.py               # 4. -> build/fahimtu.sqlite et build/rapport.json
```

## Téléchargement manuel : QUL

Les mots à mots de la Quranic Universal Library demandent un compte gratuit sur [qul.tarteel.ai](https://qul.tarteel.ai).
1. Connecte-toi.
2. Télécharge, au format JSON, « French wbw translation » et « English Word by Word Translation ».
3. Range les deux fichiers dans `sources/qul/` sans les décompresser : `french-wbw-translation.json.zip` et `english-wbw-translation.json.zip`.

`telecharger.py` vérifie leurs empreintes MD5.

## Fichiers

| Fichier | Rôle |
|---|---|
| `commun.py` | Chemins, lecture des sources, aides pour l'arabe |
| `telecharger.py` | Télécharge les sources publiques, tient `sources/manifeste.json` (adresse, date, SHA-256) |
| `lexique.py` | Mots de base : fréquences, rangs, couverture, catégories, formes, mots à mots regroupés |
| `phonetique.py` | Phonétique française et académique (DIN 31635), avec ses tests |
| `typographie.py` | Typographie française des traductions (espaces insécables avant : ; ! ?, guillemets « », pas d'espace avant . ou ,), appliquée par `construire.py` sans toucher aux mots, avec ses tests |
| `racines.py` | Page de Kazimirski de chaque racine (index de l'Arabic Almanac) et sens du Wiktionnaire. `python pipeline/racines.py كتب` affiche la page. |
| `verification.py` | Prépare les dossiers de vérification des sens et fusionne les résultats |
| `notes.py` | Sépare, dans les notes des mots, les remarques de travail (sources, corpus, « à vérifier »…) des astuces pour l'utilisateur : `python pipeline/notes.py separer` les range dans `note_interne`, jamais envoyé dans l'appli. `construire.py` filtre aussi et avertit s'il en reste. |
| `consignes_verification.md` | La méthode et le format de vérification des sens |
| `construire.py` | Construit la base SQLite de l'appli et un rapport de contrôle |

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
