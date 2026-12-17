# Choix à valider

Les choix faits sans l'utilisateur pendant le travail en autonomie. Chacun attend sa confirmation ; une fois confirmé, il passe dans le cahier des charges et sort de cette liste.

Les choix de la phase 0 ont été validés le 15/12/2026 (cahier des charges, annexe E), ceux de la phase 1 le 16/12/2026 (annexe F).

## Nuit du 16/12/2026 : seulement les choix qui demandent ton avis

### 1. Le « sens dans ce verset » affiché quand on touche un mot du Coran
- **Ce qui est fait :** l'aperçu affiche le mot à mot français de QUL tel quel, sous le mot (« « pour les pieux » dans ce verset »). C'était le choix validé en phase 0 (annexe E, n° 10).
- **Le problème :** ce mot à mot est souvent une petite paraphrase. Par exemple, pour ٱلْعَٰلَمِينَ dans la Fâtiha, il donne « (de) toutes les générations de chaque créature ». On ne l'a pas vérifié mot par mot (77 429 mots).
- **Options :** le garder tel quel (choix actuel) ; l'afficher en plus petit avec la mention « mot à mot indicatif » ; ou le faire vérifier par des assistants, en commençant par les mots les plus fréquents (plusieurs heures de quota).

## 17/12/2026 : les noms des lettres

### 2. Un petit pack à part pour les noms des lettres
- **Ce qui est fait :** les 28 noms (voix d'Ibraheem alex, Wikipédia arabe, licence GFDL) sont dans un pack séparé, « Noms des lettres » (240 Ko), qui se télécharge **tout seul avec le pack Alphabet**. Dans Sons hors ligne, il a sa propre ligne. Si tu as déjà l'Alphabet sans les noms, un bandeau en haut de l'onglet Alphabet propose de les télécharger.
- **Pourquoi :** la licence GFDL reste à part (crédits et texte de la licence dans le zip), et le pack Alphabet déjà installé chez toi ne change pas.
- **Autre option :** une version 2 du pack Alphabet qui contiendrait les deux (une seule ligne dans Sons hors ligne, mais tout le pack à retélécharger).

### 3. Où s'entend le nom dans les leçons
- **Ce qui est fait :** dans chaque carte de lettre, le nom (« bâ' ») a un rond son à sa droite ; toucher le nom ou le rond le fait entendre. Sans le pack, le rond montre un nuage et mène aux Sons hors ligne.
- **Autre option :** le faire entendre tout seul à l'ouverture de la carte.

## À faire de ton côté (pas des choix)

- **Écouter les 28 noms des lettres** : onglet Alphabet → Toutes les lettres → « Nom », en touchant chaque case de droite à gauche. Le découpage et l'ordre ont été vérifiés par mesure (28 sons, ordre alphabétique habituel), pas à l'oreille.

- **Écouter les sons de l'alphabet** : `build/audio/alphabet_selection.csv` liste, pour chacun des 84 sons, la prise choisie et deux autres. Le plus simple : télécharger le pack Alphabet dans l'appli et parcourir « Toutes les lettres » en a, i, ou.
- **Écouter un échantillon du pack Mots** (les cas douteux sont dans `build/audio/mots_douteux.csv`).
- **Faire relire par quelqu'un qui lit l'arabe** : la prononciation des mots telle qu'elle est dans le verset (calculée par règles, dans l'aperçu d'un mot du Coran), les alifs voyellés de l'Alphabet (أَ, إِ, أُ) et la carte « Signes en plus ».
- **Envoyer les messages** préparés dans `docs/messages/` : QUL (`qul.md`, demande d'autorisation pour le mot à mot français), QuranEnc (`quranenc.md`, erreur du verset 6:24 et typographie) et Mu'alim al-Qur'an (`mualim-alquran.md`). Leurs sons compléteraient la leçon « Voyelles et signes », qui n'a pour l'instant que les sons des voyelles courtes.
