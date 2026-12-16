# Choix à valider

Les choix faits sans l'utilisateur pendant le travail en autonomie. Chacun attend sa confirmation ; une fois confirmé, il passe dans le cahier des charges et sort de cette liste.

Les choix de la phase 0 ont été validés le 15/12/2026 (cahier des charges, annexe E), ceux de la phase 1 le 16/12/2026 (annexe F).

## Nuit du 16/12/2026 : seulement les choix qui demandent ton avis

### 1. Le « sens dans ce verset » affiché quand on touche un mot du Coran
- **Ce qui est fait :** l'aperçu affiche le mot à mot français de QUL tel quel, sous le mot (« « pour les pieux » dans ce verset »). C'était le choix validé en phase 0 (annexe E, n° 10).
- **Le problème :** ce mot à mot est souvent une petite paraphrase. Par exemple, pour ٱلْعَٰلَمِينَ dans la Fâtiha, il donne « (de) toutes les générations de chaque créature ». On ne l'a pas vérifié mot par mot (77 429 mots).
- **Options :** le garder tel quel (choix actuel) ; l'afficher en plus petit avec la mention « mot à mot indicatif » ; ou le faire vérifier par des assistants, en commençant par les mots les plus fréquents (plusieurs heures de quota).

### 2. La récitation quand on quitte l'appli
- **Ce qui est fait :** la récitation continue écran éteint, tant que l'appli reste ouverte en arrière-plan. Android peut cependant la couper au bout d'un moment, et il n'y a pas de notification avec Pause/Suivant.
- **Option :** un vrai lecteur en arrière-plan, avec une notification de lecture (comme une appli de musique). Je le recommande si vous écoutez des sourates entières ; ça demande une demi-journée de travail.

### 3. Où mettre la base de mots pour GitHub Actions
- **Le problème :** l'APK a besoin de la base `build/fahimtu.sqlite`, qui n'est pas dans Git parce qu'elle contient des données tierces (Tanzil, QuranEnc, QUL…). Et GitHub ne peut pas la reconstruire seul : le mot à mot de QUL demande un compte.
- **Recommandation :** publier la base, déjà construite, en Release du dépôt des sons (`fahimtu-audio`, étiquette `base-v1`), et donner son adresse à GitHub Actions (variable `BASE_URL`). C'est cohérent avec la règle « contenu tiers à part ».
- **Autre option :** la publier en Release du dépôt principal.
- Rien n'est fait tant que tu n'as pas tranché : c'est la dernière marche avant de pouvoir publier.

### 4. Le minutage mot par mot vient de quran.com
- **Ce qui est fait :** pour allumer chaque mot pendant la récitation (les 4 récitateurs), et pour découper le pack Mots, on a utilisé le minutage de l'API de quran.com (pendant la préparation seulement, l'appli ne contacte jamais quran.com). Le minutage est embarqué dans la base de l'appli.
- **Pourquoi c'est à valider :** au §13 on avait écarté l'API de quran.com, mais pour une autre raison (elle exige un serveur pour l'appli elle-même). Les conditions de la Quran Foundation ne mentionnent pas clairement ce type de réutilisation. C'est la même position que pour EveryAyah : on cite la source et on retire sur demande.
- **Autre option :** le minutage libre (CC0) d'Al-Luhaidan, mais alors seul ce récitateur aurait les mots qui s'allument.

## À faire de ton côté (pas des choix)

- **Écouter les sons de l'alphabet** : `build/audio/alphabet_selection.csv` liste, pour chacun des 84 sons, la prise choisie et deux autres. Le plus simple : télécharger le pack Alphabet dans l'appli et parcourir « Toutes les lettres » en a, i, ou.
- **Écouter un échantillon du pack Mots** (les cas douteux sont dans `build/audio/mots_douteux.csv`).
- **Envoyer le message à Mu'alim al-Qur'an** : `docs/messages/mualim-alquran.md`. Leurs sons compléteraient la leçon « Voyelles et signes », qui n'a pour l'instant que les sons des voyelles courtes.
