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

## Après les corrections de l'audit (16/12/2026)

### 4. « dieu » ne trouve pas Allah dans la recherche
- **Ce qui est fait :** la recherche est corrigée, mais le sens d'Allah dans nos données est seulement « Allah ». En tapant « dieu », on trouve ilâh (« divinité ») en premier, pas Allah.
- **Recommandation :** écrire le sens « Allah (Dieu) », pour que « dieu » le trouve aussi.
- **Autre option :** laisser « Allah » seul.

### 5. Les nuances retirées des notes de mots
- **Ce qui est fait :** 977 notes contenaient des remarques de travail (sources, méthode) ; elles sont rangées à part et ne s'affichent plus. Les remarques qui comparaient les traductions ont suivi, et quelques nuances utiles ont disparu avec elles (par exemple « En 5:56, il s'agit de « prendre pour allié » »).
- **Recommandation :** une passe plus tard pour récrire ces nuances sans citer les sources, en commençant par les mots les plus fréquents.
- **Autre option :** les laisser de côté.

### 6. Deux lettres qui s'écrivent pareil dans l'Alphabet
- **Ce qui est fait :** l'Alphabet suit le réglage Phonétique (décidé le 16/12/2026). En écriture « française », ح et ه s'appellent tous deux « hâ' », et ت et ط tous deux « tâ' ». Les exercices évitent de proposer deux choix qui s'écrivent pareil, mais en lisant la grille, on ne voit pas la différence.
- **Recommandation :** dans l'Alphabet seulement, ajouter une courte précision à côté des lettres « fortes » (« h du fond de la gorge », « t appuyé »), en gardant l'écriture française.
- **Autre option :** montrer l'écriture savante (ḥ, ṭ) pour ces lettres-là, même en mode français.

### 7. La mention de licence de QUL dans les crédits
- **Ce qui est fait :** dans l'écran À propos, la phrase « Licence non confirmée par QUL à ce jour » a été retirée, comme une note interne.
- **Pourquoi c'est à valider :** c'est une information honnête sur le mot à mot de QUL, qui compte avant de publier.
- **Recommandation :** ne pas l'afficher dans l'appli ; elle reste écrite dans `CREDITS.md` du dépôt. Régler la question avec QUL avant la publication.

## Vérification 4 (16/12/2026)

### 8. Quand un mot compte comme « retenu » dans le surlignage du Coran
- **Ce qui est fait :** le surlignage a deux niveaux (ta décision) : mot vu en clair, mot retenu en plus foncé. « Retenu » = jauge de maîtrise d'au moins 0,5, c'est-à-dire un mot qui a tenu une dizaine de jours (la moitié du seuil « Su »). Un mot raté retombe en clair.
- **Autres options :** seulement les mots « Su » (plus strict : peu de mots foncés pendant les premières semaines) ; ou un seuil plus bas (0,3).
- Le mot en train d'être récité est maintenant surligné dans une autre couleur (la couleur tertiaire), pour ne pas le confondre avec un mot retenu.

### 9. La corbeille de Sons hors ligne demande confirmation
- **Ce qui est fait :** supprimer un pack (Alphabet, Mots) ou une seule sourate demande maintenant « Supprimer « … » ? », comme « Tout supprimer ». Avant, la suppression était immédiate.
- **Autre option :** suppression immédiate avec un message « Annuler » (plus rapide, mais il faut rattraper les fichiers).

## À faire de ton côté (pas des choix)

- **Écouter les sons de l'alphabet** : `build/audio/alphabet_selection.csv` liste, pour chacun des 84 sons, la prise choisie et deux autres. Le plus simple : télécharger le pack Alphabet dans l'appli et parcourir « Toutes les lettres » en a, i, ou.
- **Écouter un échantillon du pack Mots** (les cas douteux sont dans `build/audio/mots_douteux.csv`).
- **Faire relire par quelqu'un qui lit l'arabe** : la prononciation des mots telle qu'elle est dans le verset (calculée par règles, dans l'aperçu d'un mot du Coran), les alifs voyellés de l'Alphabet (أَ, إِ, أُ) et la carte « Signes en plus ».
- **Envoyer le message à Mu'alim al-Qur'an** : `docs/messages/mualim-alquran.md`. Leurs sons compléteraient la leçon « Voyelles et signes », qui n'a pour l'instant que les sons des voyelles courtes.
