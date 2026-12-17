# Choix à valider

Les choix faits sans l'utilisateur pendant le travail en autonomie. Chacun attend sa confirmation ; une fois confirmé, il passe dans le cahier des charges et sort de cette liste.

Les choix de la phase 0 ont été validés le 15/12/2026 (cahier des charges, annexe E), ceux de la phase 1 le 16/12/2026 (annexe F).

## Nuit du 16/12/2026 : seulement les choix qui demandent ton avis

### 1. Le « sens dans ce verset » affiché quand on touche un mot du Coran
- **Ce qui est fait :** l'aperçu affiche le mot à mot français de QUL tel quel, sous le mot (« « pour les pieux » dans ce verset »). C'était le choix validé en phase 0 (annexe E, n° 10).
- **Le problème :** ce mot à mot est souvent une petite paraphrase. Par exemple, pour ٱلْعَٰلَمِينَ dans la Fâtiha, il donne « (de) toutes les générations de chaque créature ». On ne l'a pas vérifié mot par mot (77 429 mots).
- **Options :** le garder tel quel (choix actuel) ; l'afficher en plus petit avec la mention « mot à mot indicatif » ; ou le faire vérifier par des assistants, en commençant par les mots les plus fréquents (plusieurs heures de quota).

### 2. Où mettre la base de mots pour GitHub Actions
- **Le problème :** l'APK a besoin de la base `build/fahimtu.sqlite`, qui n'est pas dans Git parce qu'elle contient des données tierces (Tanzil, QuranEnc, QUL…). Et GitHub ne peut pas la reconstruire seul : le mot à mot de QUL demande un compte.
- **Recommandation :** publier la base, déjà construite, en Release du dépôt des sons (`fahimtu-audio`, étiquette `base-v1`), et donner son adresse à GitHub Actions (variable `BASE_URL`). C'est cohérent avec la règle « contenu tiers à part ».
- **Autre option :** la publier en Release du dépôt principal.
- Rien n'est fait tant que tu n'as pas tranché : c'est la dernière marche avant de pouvoir publier.

### 3. Le minutage mot par mot vient de quran.com
- **Ce qui est fait :** pour allumer chaque mot pendant la récitation (les 4 récitateurs), et pour découper le pack Mots, on a utilisé le minutage de l'API de quran.com (pendant la préparation seulement, l'appli ne contacte jamais quran.com). Le minutage est embarqué dans la base de l'appli.
- **Pourquoi c'est à valider :** au §13 on avait écarté l'API de quran.com, mais pour une autre raison (elle exige un serveur pour l'appli elle-même). Les conditions de la Quran Foundation ne mentionnent pas clairement ce type de réutilisation. C'est la même position que pour EveryAyah : on cite la source et on retire sur demande.
- **Autre option :** le minutage libre (CC0) d'Al-Luhaidan, mais alors seul ce récitateur aurait les mots qui s'allument.

## Finitions (16/12/2026, soir)

### 4. La typographie des traductions de QuranEnc
- **Ce qui est fait :** les traductions des versets avaient des espaces mal placées (« chamelle: », « un jour . ») et des guillemets pas fermés. Le pipeline harmonise maintenant la typographie (espaces, guillemets « »), sans changer une seule lettre ni un seul mot. La mention de licence de QuranEnc dit : « sans modification du texte ; seule la typographie est harmonisée ».
- **Pourquoi c'est à valider :** les conditions de QuranEnc demandent de reproduire leurs traductions sans modification. Harmoniser les espaces est minime, mais c'est techniquement un changement.
- **Recommandation :** garder l'harmonisation, et le mentionner dans le message à QuranEnc (on leur signale déjà l'erreur du verset 6:24).
- **Autre option :** ne pas toucher aux traductions de QuranEnc (Hamidullah) et garder leurs espaces telles quelles.

## Police arabe (17/12/2026)

### 5. Kitab remplace Amiri Quran
- **Ce qui est fait :** tout l'arabe de l'appli (mots, versets, alphabet) passe d'Amiri Quran à **Kitab**, une police naskh libre (OFL) faite par Quran Academy et Khaled Hosny (l'auteur d'Amiri) pour le texte coranique de Tanzil, celui de l'appli.
- **Pourquoi :** avec Amiri Quran, les voyelles sont posées à une hauteur fixe, comme dans un mushaf : sur un petit mot seul (ـهُ) ou sur بِسْمِ, elles flottent loin au-dessus de la lettre (environ 1,1 fois la taille du texte, contre 0,8 avec Kitab). Kitab colle chaque voyelle à sa lettre, n'empile pas les lettres les unes sur les autres (عَلَيْهِمْ reste à plat) et se lit mieux en petit. Tous les signes du Coran (petits alifs, petit wâw, petit mîm, cercle du soukoun…) s'affichent, sur les 6 236 versets.
- **Les autres applis :** quran.com, Tarteel et la plupart des grandes applis utilisent les polices du Complexe du Roi Fahd (KFGQPC/QPC). Leur licence interdit de les reproduire sans accord écrit : impossible dans une appli libre.
- **Autres options :** revenir à Amiri Quran (plus calligraphique, mais voyelles hautes) ; Scheherazade New (SIL, proche de Kitab mais plus grasse et plus large).

## À faire de ton côté (pas des choix)

- **Écouter les sons de l'alphabet** : `build/audio/alphabet_selection.csv` liste, pour chacun des 84 sons, la prise choisie et deux autres. Le plus simple : télécharger le pack Alphabet dans l'appli et parcourir « Toutes les lettres » en a, i, ou.
- **Écouter un échantillon du pack Mots** (les cas douteux sont dans `build/audio/mots_douteux.csv`).
- **Faire relire par quelqu'un qui lit l'arabe** : la prononciation des mots telle qu'elle est dans le verset (calculée par règles, dans l'aperçu d'un mot du Coran), les alifs voyellés de l'Alphabet (أَ, إِ, أُ) et la carte « Signes en plus ».
- **Envoyer le message à Mu'alim al-Qur'an** : `docs/messages/mualim-alquran.md`. Leurs sons compléteraient la leçon « Voyelles et signes », qui n'a pour l'instant que les sons des voyelles courtes.
