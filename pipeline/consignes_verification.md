# Consignes de vérification des sens

Ces consignes servent à vérifier le sens français des mots du Coran pour l'appli Fahimtu : une appli Android gratuite qui apprend aux francophones débutants les mots les plus fréquents du Coran. **Le sens affiché doit être sûr** : l'utilisateur apprend ce qu'on lui montre et ne peut pas le vérifier lui-même.

## Ce que tu reçois

Un fichier `build/verification/batch_XX.json` (le lot n° XX) qui contient :

- `mots` : pour chaque mot de base (lemme) :
  - son rang de fréquence, sa racine, sa catégorie proposée, son nombre d'occurrences ;
  - `gloses_anglaises_qul` et `gloses_francaises_qul` : le mot à mot de chaque occurrence, regroupé et compté (QUL, Quranic Universal Library) ;
  - ses formes les plus fréquentes ;
  - un ou deux versets d'exemple, avec les traductions de Hamidullah et de Rachid Maach.
- `racines` : les racines à traiter dans ce lot, avec :
  - le sens du Wiktionnaire français quand il existe ;
  - la page de Kazimirski (dictionnaire arabe-français de 1860) ;
  - la famille de la racine (mots de même racine, nombre d'occurrences, glose anglaise la plus fréquente).

## Méthode

1. **Croise les sources** pour chaque mot :
   - le mot à mot français (QUL) ;
   - le mot à mot anglais (QUL, dans le style du Quranic Arabic Corpus) ;
   - les deux traductions françaises des versets ;
   - tes propres connaissances de l'arabe coranique.
2. **Si tout concorde**, la confiance est « haute » et la méthode « sources concordantes ».
3. **Si les sources divergent ou si tu as un doute**, fais une recherche ciblée :
   - lis la page de Kazimirski : la commande indiquée (`python pipeline/roots.py <racine>`), lancée depuis la racine du projet, affiche son texte numérisé. Le français y est lisible, l'arabe mal reconnu ;
   - au besoin, fais une recherche web.
   
   La méthode devient alors « vérifié par recherche ». Si le doute reste, mets la confiance « basse » et explique-le dans `note_interne`.
4. **Le mot à mot français de QUL est souvent interprétatif** (« Tous les compliments » pour الحمد). Ne le recopie pas : retiens le sens de base que confirment les autres sources.

## Comment rédiger le sens (`sens`)

- **Court** : 1 à 3 traductions séparées par une virgule, la principale en premier. 35 caractères au maximum.
- **Noms** : au singulier, sans article (« cœur », « jour »). Au pluriel seulement si le mot n'existe qu'au pluriel.
- **Adjectifs** : au masculin singulier (« miséricordieux »).
- **Verbes** : à l'infinitif (« dire », « croire »).
- **Mots outils** : leurs traductions usuelles (« de, parmi » ; « dans, en »).
- **Noms propres** : la forme d'origine arabe, suivie entre parenthèses de l'équivalent français s'il est différent : « Moussa (Moïse) », « Ibrâhîm (Abraham) ». Écris « Allah » pour اللَّه.
- **Majuscules** : seulement pour les noms propres, et pour « Seigneur » quand le mot désigne Allah dans la plupart de ses emplois.
- **Pronoms collés** (lemmes commençant par « ـ », comme ـهُمْ) : leurs sens usuels, par exemple « eux, leur, les ».
- Français correct, accents compris. Aucun mot anglais.

## Sens selon le contexte (`sens_contexte`)

Remplis-le **seulement si le mot a des sens nettement différents** dans le Coran, comme ضَرَبَ : frapper / citer (un exemple) / parcourir (la terre). Les simples variations grammaticales ne comptent pas (« il dit », « ils dirent »). Pour chaque sens, donne :
- `sens` ;
- `part` : la part approximative des occurrences, d'après les comptes des gloses (ex. 0.7) ;
- `gloses_en` : les gloses anglaises qui y correspondent ;
- `exemple` : un verset « sourate:verset » où ce sens apparaît (pris dans les données).

## Forme de base (`forme_de_base`)

Le corpus donne parfois une forme de base qui n'est pas la forme de dictionnaire, surtout pour les verbes : أَحْبَبْ au lieu de أَحَبَّ, يَشْعُرُ (présent) au lieu de شَعَرَ, مَلَكَتْ (« elle ») au lieu de مَلَكَ, voyelle finale fausse (ذاقُ au lieu de ذاقَ). Les mots marqués `"forme_de_base_a_verifier": true` sont suspects, mais vérifie aussi les autres.

- Si le lemme n'est **pas** la forme de dictionnaire, écris dans `forme_de_base` la bonne forme, **entièrement vocalisée** :
  - pour un verbe, le passé « il » (3e personne du masculin singulier) ;
  - pour un nom ou un adjectif, le singulier indéterminé, sans voyelle de cas.
- Exception : un verbe qui n'existe qu'au présent dans le Coran (يَذَرُ) garde sa forme de présent.
- Sinon, mets `null`.

## Mots rares

Pour les mots qui apparaissent 1 à 3 fois, tous les versets sont fournis. Le sens doit correspondre à **ces emplois-là**, pas à un sens du dictionnaire absent du Coran.

## Autres champs

- `categorie` : confirme la catégorie proposée ou corrige-la : « nom », « verbe », « mot outil » ou « nom propre ». Les adjectifs comptent comme « nom ». Les mots grammaticaux (prépositions, pronoms, conjonctions, « avant », « tout ») sont des « mot outil ».
- `theme` : un seul thème parmi la liste fermée, ou `null` (c'est le cas de la plupart des verbes et de tous les mots outils) :
  - Allah et ses attributs
  - Foi et culte
  - Au-delà
  - Univers et nature
  - Animaux
  - Corps humain
  - Personnes et famille
  - Temps
  - Lieux et habitat
  - Objets et nourriture
  - Qualités et sentiments
  - Parole et savoir
- `deja_connu_fr` : si le mot est **couramment employé tel quel en français** par les musulmans francophones, sa graphie usuelle : « salât », « zakât », « jannah », « dounya », « sabr », « îmân », « dîn », « dhikr »… Sinon `null`. Ne force pas.
- `confiance` : « haute », « moyenne » ou « basse ».
- `methode` : « sources concordantes » ou « vérifié par recherche ».
- `sources` : les sources utilisées, parmi « QUL-fr », « QUL-en », « Hamidullah », « Maach », « Wiktionnaire », « Kazimirski », « recherche web : <site> ».
- `note` : **affichée dans l'appli**, sous le mot : une astuce courte pour l'utilisateur, seulement si utile (nuance importante, pluriel, emploi typique avec un verset). Jamais de remarque sur les sources ou la méthode.
- `note_interne` : pour nous seulement, jamais dans l'appli : doutes, comparaison des sources (QUL, Hamidullah, Kazimirski…), défauts du corpus (lemme tronqué, forme de base), correction de catégorie, « à séparer ». `python pipeline/notes.py` signale toute note qui ressemble à une remarque interne, et `construire.py` la filtre.

## Racines

Pour chaque racine du lot, donne son **sens général** : l'idée commune à la famille de mots, en 1 à 4 mots ou expressions courtes (« écrire », « être, exister », « préserver, se garder »). Appuie-toi sur le Wiktionnaire (quand il existe), sur la famille de mots et sur tes connaissances. Consulte Kazimirski en cas de doute. Champs : `racine` (copiée telle quelle), `sens`, `confiance`, `sources`, `note`.

## Ce que tu écris

Le fichier `data/meanings/batch_XX.json` (même numéro que le lot reçu), en JSON valide, encodé en UTF-8. Les clés restent en français, comme dans l'exemple :

```json
{
  "lot": "lot_XX",
  "mots": [
    {
      "lemme": "قَلْب",
      "sens": "cœur",
      "forme_de_base": null,
      "sens_contexte": [],
      "categorie": "nom",
      "theme": "Corps humain",
      "deja_connu_fr": null,
      "confiance": "haute",
      "methode": "sources concordantes",
      "sources": ["QUL-fr", "QUL-en", "Hamidullah", "Maach"],
      "note": "",
      "note_interne": ""
    }
  ],
  "racines": [
    {"racine": "ق ل ب", "sens": "retourner, changer", "confiance": "haute", "sources": ["Wiktionnaire", "famille"], "note": ""}
  ]
}
```

- **Tous les mots et toutes les racines du lot**, chacun une fois, dans le même ordre que dans le fichier reçu.
- Le `lemme` et la `racine` sont copiés exactement depuis le fichier reçu.
- Ne modifie aucun autre fichier.

## Ta réponse finale

Quelques lignes seulement :
- le nombre de mots par niveau de confiance ;
- les cas « basse » ou délicats, avec la raison ;
- les catégories que tu as corrigées.
