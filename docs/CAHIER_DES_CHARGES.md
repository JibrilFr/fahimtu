# Cahier des charges : Fahimtu, appli d'apprentissage du vocabulaire du Coran

> **Statut :** brouillon de travail, version 1 (15/12/2026).
> **Pour qui :** nous (toi + Claude). Ce document sert de référence pour construire l'app : idées, décisions, méthode, et liste de ce qui reste à faire.
> **Comment le lire :** chaque section dit **ce qu'on veut** et, quand c'est utile, **comment on le fera**. Les points pas encore tranchés sont regroupés dans [Décisions ouvertes](#18-décisions-ouvertes). Le travail manuel ou à faire plus tard est dans [Tâches manuelles et à faire plus tard](#17-tâches-manuelles-et-à-faire-plus-tard).

---

## Sommaire

1. [Contexte et origine du projet](#1-contexte-et-origine-du-projet)
2. [Vision, principes et public](#2-vision-principes-et-public)
3. [Les chiffres qui fondent l'app](#3-les-chiffres-qui-fondent-lapp)
4. [Structure de l'app (onglets)](#4-structure-de-lapp-onglets)
5. [Onboarding](#5-onboarding)
6. [Onglet Accueil et parcours d'apprentissage](#6-onglet-accueil-et-parcours-dapprentissage)
7. [Onglet Mots (dictionnaire)](#7-onglet-mots-dictionnaire)
8. [Onglet Jeux](#8-onglet-jeux)
9. [Onglet Coran](#9-onglet-coran)
10. [Onglet Alphabet](#10-onglet-alphabet)
11. [Réglages et téléchargements](#11-réglages-et-téléchargements)
12. [Design et ergonomie](#12-design-et-ergonomie)
13. [Données texte : sources, fiabilité, préparation](#13-données-texte--sources-fiabilité-préparation)
14. [Audio : sources, packs, préparation](#14-audio--sources-packs-préparation)
15. [Organisation technique et open source](#15-organisation-technique-et-open-source)
16. [Roadmap par phases](#16-roadmap-par-phases)
17. [Tâches manuelles et à faire plus tard](#17-tâches-manuelles-et-à-faire-plus-tard)
18. [Décisions ouvertes](#18-décisions-ouvertes)
19. [Hors périmètre](#19-hors-périmètre)
20. [Annexes](#20-annexes)

---

## 1. Contexte et origine du projet

### La demande de départ

Un ami veut une appli mobile pour **apprendre les mots les plus répétés du Coran**, afin de **comprendre le Coran à la lecture**. Ce qu'il a dit, en résumé :

- Une partie limitée du vocabulaire (« 200, 300, 400, 500 mots ») revient sans cesse. Connaître ces mots permet de deviner le sens des phrases.
- Il veut **juste le vocabulaire**, sous forme de **petits jeux** : un mot, une définition, on clique, on recommence.
- Pouvoir marquer les mots : **favoris**, **« j'ai retenu »**, **« pas retenu »**.
- Pour chaque mot, **les différents sens selon le contexte**.
- Les **racines trilitères** sont importantes en arabe : un jeu « Racines » serait bien. Un « Sprint » aussi.
- Il ne veut **pas apprendre la conjugaison** ni la grammaire : ça viendra avec le temps.
- Ce qu'il veut vraiment : lire un verset et se dire « ce verset parle d'une vache, d'une grotte… ».
- Chaque mot **en arabe, en français et en phonétique**.
- Il ne connaît pas encore bien l'arabe : il apprend. Toi non plus. **Claude recommande, vous validez.**

### L'inspiration : Muzzlimin

L'idée vient de l'appli **Muzzlimin** ([muzzlimin.com](https://muzzlimin.com/)), qui fait ça mais **vend un cours par abonnement**. On s'en inspire au début, puis on s'en éloigne.

Ce qu'on a observé chez eux (décembre 2026) :

| Élément | Muzzlimin |
|---|---|
| Onglets | Accueil, Cours, Coran, Jeux, Compte |
| Jeux | Cartes, Quiz (4 choix, 10 questions), Écoute, Paires, Sprint (60 s), Formes (passé, présent, masdar), Pluriels, Racines. Les 4 derniers sont payants. |
| Révision | « Un mot raté dans un jeu revient plus tôt dans ta révision du jour » |
| Progression | « 13 blocs pour 90 %, 8 blocs de plus pour 95 % » du Coran. Avant, ils annonçaient 80 %. |
| Rythme | 12 nouveaux mots par jour par défaut, réglable |
| Coran | Tout le Coran interactif : on touche un mot et on voit son sens, sa nature, sa racine. Les mots appris « s'allument ». |
| Alphabet | Un « bloc 0 » pour apprendre à lire, avec l'audio |
| Modèle | Freemium : gratuit pour commencer, abonnement « Pro » pour le reste. Compte en ligne. |
| Onglet Mots (captures du 15/12/2026) | Les onglets sont devenus Accueil, Cours, Coran (gros bouton central), Mots, Compte. **Mots** est coupé en deux : **« Mon carnet »** (révision du jour, compteurs connus / en cours / même racine, tableaux de grammaire, « Mon chemin de mots » avec des paliers 28, 50, 86, 90, 95, 100 %) et **« Jouer »** (les jeux). Dans Jouer, « Avec quels mots ? » propose « Tous mes mots » (connus, en cours et gardés) ou « Gardés depuis le Coran » (les mots où l'on a touché « Garder »), et 10 ou 20 questions. Le jeu Écoute reste bloqué tant qu'il n'y a « pas assez de sons vérifiés ». |
| Cartes de révision (captures du 15/12/2026) | Recto : « Tu connais ce mot ? », compteur 1/3, étiquette « Nouveau · Mes mots », audio, « Touche la carte pour voir le sens » et un bouton « Voir la réponse ». Verso : le mot, son sens, « nom · racine ح م د · 43 fois dans le Coran », un verset avec le mot surligné et sa traduction, l'audio du verset, « Ouvrir dans le Coran », un lien « Je le connais, ne plus me le montrer ». **4 boutons** : À revoir (1 min), Difficile (6 min), Bien (10 min), Facile (16 jours). Ces délais ressemblent aux réglages par défaut d'Anki avec FSRS. |
| Fiche d'un mot touché dans le Coran (captures du 15/12/2026) | Un panneau qui défile. On y trouve : le mot du verset **découpé en morceaux colorés** (préfixe, article, mot) avec son sens dans ce verset ; la **forme de base** (nature, racine, occurrences, rang, audio) ; « Comprendre le mot » (une phrase par morceau) ; les formes (singulier, pluriel) ; la **racine et son sens** ; la **famille de la racine** (mots colorés selon leur nature, avec leur nombre) ; les **versets où le mot apparaît**. Boutons « Garder » et « Mot suivant ». |

### Ce qui nous différencie

- **Gratuit, sans compte, sans pub, 100 % hors ligne.**
- **Pas de cours vidéo** : on se concentre sur les mots, les jeux et le Coran.
- **Open source** sur GitHub.
- Des **données vérifiées et sourcées**, avec des chiffres calculés par nous et reproductibles.

---

## 2. Vision, principes et public

### En une phrase

> Apprendre, par petits jeux, les mots les plus fréquents du Coran (arabe, français, phonétique), pour comprendre les versets à la lecture.

### Principes

1. **Le cœur, c'est le vocabulaire.** Tout le reste (Coran, alphabet, pluriels, formes) sert à mieux comprendre les mots.
2. **Léger.** Pas de fonctionnalité « pour faire joli ».
3. **Hors ligne.** Après un téléchargement unique des sons, tout marche sans connexion.
4. **Fiable.** Chaque sens en français est croisé entre plusieurs sources et vérifié **avant** la sortie. L'app embarque des données prêtes.
5. **Une ergonomie qui montre au lieu d'expliquer.** Chaque action montre visuellement son effet (voir [Ergonomie](#12-design-et-ergonomie)).
6. **Un projet propre.** Code et données organisés et reproductibles, licences respectées.

### Public

- L'ami à l'origine du projet : débutant, il apprend l'arabe pour comprendre le Coran.
- La famille et les amis : francophones, certains ne savent pas lire l'alphabet arabe.
- Plus largement, tout francophone qui veut comprendre le vocabulaire du Coran.

### Plateforme

- **Android uniquement**, distribué en **APK** (pas d'App Store, pas d'iPhone).
- **Une seule sortie complète**, construite par phases (voir [Roadmap](#16-roadmap-par-phases)). Pas de logique « V1 puis V2 ».

---

## 3. Les chiffres qui fondent l'app

Calculés à partir des données morphologiques du Coran (voir [§13](#13-données-texte--sources-fiabilité-préparation)). Premier calcul le 15/12/2026 avec `research/coverage.py`, **recalculé le même jour par le pipeline** (`pipeline/lexicon.py`) après trois corrections : pronoms collés regroupés par personne (ـهُمْ, ـكُمْ…), pronoms isolés séparés (هُوَ, هُمْ…) et mots homographes séparés par racine (عَصا « bâton » / عَصَى « désobéir »). Les chiffres ont un peu changé.

### Taille du Coran

| Mesure | Valeur |
|---|---|
| Mots (tels qu'écrits) | **77 429** |
| Mots de base distincts (« lemmes ») | **4 805** |
| Racines | **1 651** |

### Comment on compte : les « mots entiers » (décidé)

Un mot du Coran est **compris** si on connaît **le sens de son mot principal**, quels que soient les petits éléments collés autour.

- Exemple : وَبِٱلْآخِرَةِ (« et en l'au-delà ») compte pour **1 mot**. Il est compris si on connaît آخِرَة (au-delà).
- **Pourquoi pas l'autre méthode ?** Compter les « morceaux » collés (و et, بِ en, ال le…) comme des mots séparés donne des chiffres **trop flatteurs** : 18 mots suffiraient pour « 50 % », alors que connaître « et, le, de » ne fait pas comprendre un verset. Muzzlimin semble utiliser ce comptage-là.
- Les **petits mots collés** (une quinzaine) restent enseignés : c'est la leçon « Les petits mots collés » au début du parcours (voir [§6](#6-onglet-accueil-et-parcours-dapprentissage)). Ils ne comptent simplement pas dans le pourcentage.

### Les objectifs proposés dans l'app

| Objectif | Mots à apprendre | À 5 mots/jour | À 10 mots/jour | À 15 mots/jour | Ce que ça change |
|---|---|---|---|---|---|
| **80 %** | ~451 | ~3 mois | ~1 mois ½ | ~1 mois | Tu suis le sens général de la plupart des versets |
| **90 %** | ~1 074 | ~7 mois | ~3 mois ½ | ~2 mois ½ | Il te manque rarement plus d'un mot par verset |
| **95 %** | ~1 956 | ~13 mois | ~6 mois ½ | ~4 mois ½ | Ce qui reste, ce sont surtout des mots rares |

- **Pas d'objectif sous 80 %** : ça n'aurait pas de sens pour l'utilisateur.
- L'objectif n'est **qu'une cible**. Le parcours continue au-delà.
- Les durées comptent seulement l'introduction des nouveaux mots. L'app les recalcule selon le rythme choisi.

### Répartition par catégorie

| Catégorie | Part du texte | Nb de mots de base | Exemples |
|---|---|---|---|
| Noms et adjectifs | 33 % | ~3 117 | رَبّ Seigneur, أَرْض terre |
| Mots outils | 37 % | ~116 | مِن de, فِي dans, لا non, الَّذِي celui qui |
| Verbes | 25 % | ~1 473 | قَالَ dire, عَلِمَ savoir |
| Noms propres | 5 % | ~99 | Allah, Moussa, Ibrâhîm |

**Conséquence : les mots outils sont inclus.** Environ 120 mots couvrent plus d'un tiers du texte : sans eux, impossible de comprendre une phrase.

> Classification affinée le 15/12/2026 : catégorie majoritaire sur toutes les occurrences (يَوْم redevient un nom), plus les corrections de `data/category_corrections.csv` (« avant », « après », « tout »… comptent comme mots outils).

D'autres chiffres sont en [annexe A](#a-chiffres-détaillés).

---

## 4. Structure de l'app (onglets)

Une barre en bas de l'écran, **5 onglets au maximum** (recommandation Android) :

| Onglet | Contenu |
|---|---|
| **Accueil** | Révision du jour, nouveaux mots du jour, progression vers l'objectif. Icône d'accès aux **Réglages**. |
| **Jeux** | Tous les jeux (voir [§8](#8-onglet-jeux)) |
| **Mots** | Le dictionnaire : liste, filtres, fiches, Mots gardés |
| **Coran** | Lecture, traductions, audio, mots qu'on peut toucher |
| **Alphabet** | Apprendre à lire. **Visible seulement si activé** dans l'onboarding ou les réglages. |

Ceux qui savent lire l'arabe ne voient que 4 onglets. **L'alphabet ne se mélange jamais aux mots.**

**Par rapport à Muzzlimin :** leur onglet Mots est coupé en « Mon carnet » et « Jouer ». Chez nous, c'est réparti sur 3 onglets :
- **Accueil** : ce qu'il y a à faire aujourd'hui (révision du jour, nouveaux mots, progression) ;
- **Mots** : le carnet et le dictionnaire (tous les mots, statuts, Mots gardés, recherche) ;
- **Jeux** : jouer.

Les jeux gardent leur propre onglet parce qu'ils sont le cœur de l'appli.

---

## 5. Onboarding

Au premier lancement, quelques écrans courts aux **questions directes**. Tout est modifiable ensuite dans les Réglages. Validé le 15/12/2026, dans cet ordre :

0. **Bienvenue :** « 451 mots suffisent pour comprendre 80 % des mots du Coran ». Bouton « Commencer ».
1. **Tu connais déjà l'alphabet arabe ?** Oui ou non. Sous-titre : « Non : un onglet Alphabet apparaît pour l'apprendre. Modifiable à tout moment. » C'est la première question, parce que c'est la toute première chose à savoir.
2. **Afficher la phonétique ?** Oui ou non. Pré-réglée sur Oui si l'alphabet n'est pas connu. Sous-titre : « Elle s'affiche avec la réponse, jamais quand tu dois deviner. »
3. **Ton objectif :** 80 %, 90 % ou 95 %, avec le nombre de mots et l'effort expliqués (tableau du [§3](#3-les-chiffres-qui-fondent-lapp)).
4. **Ton rythme :** 5, 10 ou 15 nouveaux mots par jour, avec la **durée estimée** pour atteindre l'objectif.
5. **Apprendre aussi les pluriels et les formes des verbes ?** Deux modules en option. Le vocabulaire et les **mots outils sont toujours inclus**, sans case à cocher : les mots outils font 34 % du texte, et sans eux on ne comprend aucune phrase.
6. **Télécharger les sons pour le hors ligne ?** Alphabet (seulement pour qui ne lit pas l'arabe) + mots, avec la taille réelle affichée. Oui ou Plus tard ; avec « Wi-Fi uniquement », le téléchargement attend le Wi-Fi. Si c'est plus tard : Réglages → Sons hors ligne, et un rappel discret sur le bouton audio.

Puis arrivée sur l'Accueil, avec la première leçon « Les petits mots collés ».

**Ton de l'appli : tutoiement** partout (décidé le 15/12/2026).

**Règle de la phonétique :** elle n'apparaît **jamais du côté question**, seulement avec la réponse : verso des cartes, correction des quiz, fiches. Seule exception : le quiz « phonétique → sens », où elle est la question.

---

## 6. Onglet Accueil et parcours d'apprentissage

### Le parcours

- **Par défaut, tous les mots sont dans le parcours**, dans l'**ordre de fréquence**. L'utilisateur n'a rien à ajouter.
- Le parcours **commence par la leçon « Les petits mots collés »** : و et, فَ alors, بِ par/avec, لِ pour, كَ comme, سَ (futur), ال le/la, et les pronoms collés à la fin (ـهُمْ leur/eux, ـكُمْ vous, ـنَا nous…).
- Les mots des modules activés (mots outils, et plus tard pluriels et formes) s'y intègrent.

### Apprendre et réviser

Ce sont deux activités différentes, avec chacune son bloc sur l'Accueil :

| | Apprendre (nouveaux mots) | Réviser |
|---|---|---|
| Quels mots | Des mots **jamais vus** | Des mots **déjà vus**, dont la date de révision est arrivée |
| Combien par jour | **N**, le rythme choisi (ex. 10). C'est un objectif, pas une limite : « Continuer » en propose 5 de plus. | Autant que l'algorithme en a prévu pour ce jour-là |
| Si on ne le fait pas | Rien ne s'accumule : les mots non vus restent simplement en tête de la file | Les révisions restent à faire et **s'additionnent**, comme dans toute appli de révision espacée |
| Ensuite | Le mot vu passe « En cours » et entre dans la révision | L'intervalle s'allonge si on a su, raccourcit si on n'a pas su |

### Les Mots gardés et la file des nouveaux mots (décidé le 15/12/2026)

- **« Garder »** (un marque-page, dans la fiche et dans l'aperçu du Coran) range le mot dans les **Mots gardés**.
- **Les Mots gardés ne se vident jamais.** On les retrouve dans l'onglet Mots (filtre « Mots gardés »), avec la date où chaque mot a été gardé et son statut.
- **Les mots gardés passent avant tous les autres** dans la file des nouveaux mots, dans l'ordre où on les a gardés. Ensuite, le parcours reprend par fréquence.
  - On les apprend à la prochaine séance de nouveaux mots : le soir même si on en lance une, sinon le lendemain.
- **Il n'y a pas de liste du jour figée**, donc rien ne disparaît à minuit. L'Accueil montre simplement les prochains mots de la file, avec un marque-page sur ceux des Mots gardés.
- **La journée se termine à 4 h du matin** (comme Anki), pas à minuit : une séance tard le soir compte pour la même journée.
- Sur un mot déjà en cours ou su, « Garder » le range juste dans les Mots gardés, sans changer sa révision.
- **« Garder » remplace l'étoile Favori** : un seul bouton, une seule liste.
- Écartés :
  - **« Apprendre aujourd'hui »** : un mot ajouté le soir pour le lendemain se perdait dans la liste du jour, et rien ne gardait la trace des mots choisis.
  - **Le mélange moitié liste, moitié parcours.**

### Révision espacée

- Une **révision du jour** regroupe les mots à revoir. L'intervalle s'allonge quand on répond bien et raccourcit quand on se trompe.
- La révision se fait **en cartes** (le jeu Cartes, voir [§8](#8-onglet-jeux)).
  - Le recto montre le mot arabe ; on essaie de se souvenir du sens, puis on touche la carte (ou le bouton « Voir la réponse ») pour la retourner.
  - Le verso montre le sens, la phonétique, l'audio et un verset d'exemple, avec un lien « Ouvrir dans le Coran ».
  - **Deux boutons, Su et Pas su (décidé le 15/12/2026).** Chaque bouton affiche quand le mot reviendra (« tout à l'heure », « dans 6 jours »).
  - Un lien **« Je le connais déjà »** sort du parcours les mots trop faciles.
  - Écarté : 4 boutons comme Anki et Muzzlimin (À revoir / Difficile / Bien / Facile). On hésite davantage, et beaucoup appuient sur « Difficile » alors qu'ils ont oublié : le mot revient alors trop tard. FSRS fonctionne très bien avec deux boutons, et les jeux donnent de toute façon du juste ou faux.
- **Tous les jeux alimentent la révision** : un mot raté dans un jeu revient plus tôt.
- Algorithme : **FSRS** (moderne, open source, utilisé par Anki) ou un **SM-2 simplifié**. À trancher au moment du code (voir [Décisions ouvertes](#18-décisions-ouvertes)).

### Statuts d'un mot

| Statut | Signification |
|---|---|
| **Nouveau** | Pas encore présenté |
| **En cours** | En apprentissage, revient en révision |
| **Su** | Attribué **automatiquement** après plusieurs bonnes réponses espacées dans le temps |
| **Gardé** | Dans les Mots gardés (marque-page), indépendamment du statut |

Chaque mot affiche aussi une **petite jauge de maîtrise**.

### Actions sur un mot

| Bouton | Effet | Où |
|---|---|---|
| **Garder** | Range le mot dans les **Mots gardés** (marque-page). Un mot nouveau passe en tête de la file des nouveaux mots. N'ouvre aucune page. Un second appui le retire. | Partout où le mot apparaît : fiche, aperçu dans le Coran, verso des cartes |
| **Je le connais déjà** | Retire le mot du parcours et le marque « Su » (utile pour salât, jannah…) | Fiche du mot, première présentation, verso des cartes |
| **Su / Pas su** | Réponse pendant les cartes : décide quand le mot revient | Cartes, révision |

Chaque action **montre** son effet (voir [§12](#12-design-et-ergonomie)).

### Contenu de l'écran Accueil

Validé le 15/12/2026, de haut en bas :

| Élément | Contenu | Au toucher |
|---|---|---|
| En-tête | Titre « Accueil », **série discrète** (« 6 jours de suite »), icône Réglages | Icône : **Réglages** |
| Progression | « Tu comprends 57 % des mots du Coran », indicateur ondulé, « Objectif 80 % : encore 364 mots » | Écran **« Ma progression »** : paliers 80/90/95 %, nombre de mots sus, en cours et à venir, Mots gardés |
| **Séance du jour** (bouton principal) | « 18 à revoir · 10 nouveaux · environ 7 min » | Lance la séance : **d'abord les révisions, puis les nouveaux mots**. On peut s'arrêter à tout moment. |
| Liens discrets sous le bouton | « Seulement réviser » · « Seulement apprendre » | Ne fait qu'une des deux parties |
| Prochains nouveaux mots | Les prochains mots de la file, ceux des Mots gardés d'abord (avec un marque-page), et l'objectif du jour (ex. 4 / 10) | Un mot : **sa fiche** |

**En fin de séance :** « Séance terminée · Encore 5 mots ? ». L'objectif du jour n'est pas une limite.

**Apprendre un mot nouveau** (décidé le 15/12/2026) : **présentation, puis petit quiz.**
- Le mot est d'abord montré en entier : arabe, sens, phonétique, son, nombre d'occurrences, verset d'exemple. Boutons « Je le connais déjà », « Garder », « Suivant ».
- **Tous les 5 mots, un quiz de 5 questions** (4 choix) sur ces 5 mots, pour les ancrer.
- Ensuite, chaque mot entre dans la révision : il revient le lendemain.
- Écarté : la carte à deviner directement, comme dans Anki ou Muzzlimin. C'est déroutant pour un débutant qui n'a jamais vu le mot.

**Série de jours** (décidé le 15/12/2026) : discrète, sans flamme ni notification culpabilisante. Une journée compte dès qu'on a fini sa révision ou appris un mot. Un jour manqué remet le compteur à zéro, sans message.

---

## 7. Onglet Mots (dictionnaire)

### Liste

Validé le 15/12/2026, de haut en bas :

| Élément | Contenu | Au toucher |
|---|---|---|
| Recherche | En arabe, en français ou en phonétique. **Cherche toujours dans tout le dictionnaire.** | Un résultat : sa fiche |
| Sélecteur | **« Mes mots »** (par défaut : sus, en cours et gardés) · **« Mots gardés »** (seulement les mots gardés) · **« Tous les mots »** (les ~2 000, y compris ceux pas encore vus, avec la pastille « Nouveau ») | Change la liste affichée |
| Compteurs | « Sus 100 » · « En cours 40 » · « Mots gardés 5 » | Filtre la liste sur ce statut |
| Leçon « Les petits mots collés » | Toujours accessible : و et, بِ par, ال le… et les pronoms collés | Ouvre la leçon |
| Filtres | Catégorie (noms, verbes, mots outils, noms propres) · Thème (animaux, nature, corps, au-delà, objets…) · Statut | — |
| Liste | Triée **par fréquence** par défaut. Chaque ligne : l'arabe, le sens, la pastille de statut, la jauge de maîtrise. | Un mot : **sa fiche complète**, la même que depuis le Coran |

### Fiche d'un mot

**Présentation (décidé le 15/12/2026) :** un **panneau en verre** qui monte du bas de l'écran.
- **Aperçu** : le panneau s'ouvre réduit, au-dessus de la barre, et le verset reste visible.
- **Fiche complète** : on tire la **poignée** vers le haut. Le panneau prend tout l'écran et on fait défiler la fiche dedans.
- **Fermer** : on le tire vers le bas.
- Pas de bouton « Fiche » : la poignée suffit.

**Deux points d'entrée :**
- **Depuis le Coran**, la fiche part du mot **tel qu'il est écrit dans le verset** (ex. لِّلْمُتَّقِينَ, « pour les pieux »), puis descend vers sa forme de base.
- **Depuis l'onglet Mots ou un jeu**, elle commence directement à la forme de base.

**Contenu, de haut en bas :**

| Bloc | Contenu | Quand |
|---|---|---|
| **Aperçu** (panneau réduit) | Le mot du verset, son **sens dans ce verset**, la forme de base et son nombre d'occurrences. Boutons Garder et Écouter. | Toujours |
| **Le mot dans ce verset** | La référence (ex. 2:2, mot 7). Le mot **découpé en morceaux colorés** : préfixe, article, mot de base, suffixe. **Une phrase par morceau** (« لِ : pour, à », « ـِينَ : marque du pluriel »). Chaque morceau renvoie à la leçon « Les petits mots collés ». | Ouvert depuis le Coran |
| **Forme de base** | Arabe vocalisé (grand, taille réglable). Phonétique selon les réglages (française ou académique, affichée ou non, voir [annexe B](#b-convention-phonétique-brouillon)). Sens principal en français. Nature (nom, verbe, mot outil). **Nombre d'occurrences et rang de fréquence.** Statut et jauge de maîtrise. Audio (le mot récité, pack Mots). | Toujours |
| **Sens selon le contexte** | Chaque sens avec **un ou plusieurs versets d'exemple** et son nombre d'occurrences. Ex. ضَرَبَ : frapper / citer (un exemple) / parcourir (la terre). | Si le mot a plusieurs sens |
| **Formes rencontrées** | Singulier, pluriels et formes verbales présents dans le Coran | Si le module est activé |
| **Racine** | Les 3 lettres et le **sens général de la racine** (ex. و ق ي : préserver, se garder). | Si le mot a une racine |
| **Famille de la racine** | Les mots de la même racine, avec leur sens et leur nombre d'occurrences, **colorés selon leur nature**, cliquables | Si le mot a une racine |
| **Dans le Coran** | Les versets où le mot apparaît, avec le mot surligné : les premiers, puis « Voir les N versets » | Toujours |
| **Aides-mémoire** | Icône pour les noms concrets (🐄 بَقَرَة), mention « déjà connu en français » (salât, jannah, dounya, sabr…), **note personnelle** libre | Si disponible |

**La mention « déjà connu en français »** (précisé le 15/12/2026) est **une aide pour retenir le mot, pas un tri**.
- Le mot reste dans le parcours, comme les autres. Rien n'est retiré automatiquement.
- Sur la fiche et au verso des cartes, une ligne s'affiche : « Tu connais sûrement déjà ce mot : salât ». Faire le lien avec un mot connu aide à le retenir.
- À la première présentation de ces mots, le bouton « Je le connais déjà » est mis en avant. C'est l'utilisateur qui décide de l'utiliser.
- Quand le sens courant en français diffère du sens dans le Coran, la mention le dit : « En français, chahîd veut dire martyr ; ici, c'est surtout témoin. » C'est aussi un piège à éviter, donc une chose utile à apprendre.
| **Actions** | Garder · Je le connais déjà | Toujours |
| **Navigation** | **Mot précédent / mot suivant du verset**, sans fermer la fiche : on lit le verset mot par mot | Ouvert depuis le Coran |
| Signaler une erreur | Lien discret qui ouvre **un e-mail déjà rempli** (le mot, sa référence, la version de l'appli) vers l'adresse du projet, **fahimtu.rule960@passmail.com**. Pas de compte nécessaire. **E-mail seulement** (décidé le 15/12/2026) : on recopie ensuite les signalements utiles sur GitHub. | Toujours |

**Couleurs par nature :** noms, verbes et mots outils ont chacun leur couleur, la même partout (morceaux du mot, famille de la racine, listes). Couleurs tirées de la palette choisie.

---

## 8. Onglet Jeux

**Écran (validé le 15/12/2026) :**
- **En haut :** « Avec : Mes mots ▾ » (Mes mots, Mots gardés, un thème ou une catégorie, comme le « Avec quels mots ? » de Muzzlimin), et le nombre de questions, 10 ou 20.
- **Puis une tuile par jeu.** Toucher une tuile lance la partie tout de suite.
- Un jeu indisponible est **grisé avec sa raison** : pack son absent pour Écoute, module désactivé pour Pluriels et Formes.
- **Fin de partie :** le score, les mots ratés (chacun ouvre sa fiche) et « Rejouer ».

Un mot gardé peut être joué avant même d'avoir été appris : le jeu compte alors comme sa première rencontre.

**Effet sur la révision (décidé le 15/12/2026) : seuls les ratés comptent.**
- Un mot raté dans un jeu revient plus tôt en révision.
- Un mot réussi ne repousse pas sa révision : reconnaître le bon choix parmi 4 ne prouve pas qu'on le sait de mémoire.
- Les cartes de révision restent la référence.

**Records personnels (décidé le 15/12/2026)**, discrets, pour **Sprint et Paires** seulement : meilleur score sur la tuile et « Nouveau record ! » en fin de partie. Rien n'est partagé en ligne.

| Jeu | Principe | Module requis |
|---|---|---|
| **Cartes** | Recto/verso, dans les deux sens (AR→FR et FR→AR). Réponse « Su » ou « Pas su ». | — |
| **Quiz** | QCM à 4 choix, jusqu'à 10 questions : AR→FR, FR→AR, phonétique→sens | — |
| **Paires** | Relier 5 mots arabes à leur traduction | — |
| **Sprint** | 60 secondes de vrai/faux en rafale | — |
| **Mot en contexte** | Un **vrai verset** avec un mot surligné : que veut-il dire ? (répond au « ce verset parle d'une vache ») | — |
| **Racines** | Relier des mots à leur racine, ou trouver l'intrus d'une famille | — |
| **Écoute** | Entendre le mot (récité) et retrouver le sens | Pack audio Mots |
| **Pluriels** | **Reconnaissance** : on montre قُلُوب, on retrouve le mot et son sens (« cœurs » / قَلْب) | Module Pluriels |
| **Formes** | **Reconnaissance** : on montre يَقُولُونَ, on retrouve le verbe (قَالَ, dire) et l'indication « présent, ils » | Module Formes des verbes |

### Pourquoi Pluriels et Formes, alors que l'ami ne veut pas de conjugaison ?

Ce ne sont **pas** des cours de grammaire : on ne demande jamais de produire une forme, seulement de la **reconnaître à la lecture**.

- **Pluriels :** beaucoup sont irréguliers. قَلْب (cœur) devient قُلُوب (cœurs). Sans le savoir, on ne reconnaît pas le mot dans un verset.
- **Formes des verbes :** قَالَ apparaît 1 618 fois, mais sous des dizaines de formes (قَالَ il a dit, يَقُولُ il dit, قُلْ dis !, قَالُوا ils ont dit…).

Les deux modules sont **optionnels**, activables dans l'onboarding ou les réglages, pour la famille et les amis qui voudront aller plus loin. On n'affiche **que les formes réellement présentes dans le Coran**, extraites des mêmes données. Le jeu Formes affiche une étiquette (« présent, ils ») plutôt qu'une conjugaison française générée, trop risquée à automatiser.

---

## 9. Onglet Coran

- **Lecture par sourate**, texte arabe (Tanzil), avec la **traduction française au choix** :
  - Muhammad Hamidullah (révisée)
  - Rachid Maach
  - Montada Islamic Foundation
  - Al-Mukhtasar : pas une traduction mais une **explication courte** de chaque verset
- **Chaque mot se touche.** Sa fiche s'ouvre en **aperçu** dans un panneau en verre, au-dessus de la barre, avec le bouton « Garder ». On tire la poignée vers le haut pour la **fiche complète en plein écran**, et on passe au **mot suivant du verset** sans fermer (voir [§7](#7-onglet-mots-dictionnaire)).
- **Option « surligner les mots que je connais »**, et par sourate : « tu comprends 62 % des mots d'Al-Fâtiha ». C'est le lien entre les deux onglets.
- **Audio :** récitation verset par verset ou sourate entière, avec le récitateur au choix. Lecture en streaming si le pack n'est pas téléchargé.
- **Pendant la récitation (décidé le 15/12/2026) :** le verset récité est surligné et l'écran défile tout seul. **Pour les récitateurs dont on a le minutage mot par mot, chaque mot s'allume aussi** au moment où il est prononcé (voir [§14](#14-audio--sources-packs-préparation)).

**Écran (validé le 15/12/2026), de haut en bas :**

| Élément | Contenu | Au toucher |
|---|---|---|
| Titre | Nom de la sourate, sens, numéro, nombre de versets | **Liste des 114 sourates** : recherche, % compris pour chacune, dernière lue |
| Bouton lecture | Récitation de la sourate | Lance ou met en pause |
| Ligne d'info | « Tu comprends 38 % des mots », interrupteur « surligner » | Active ou coupe le surlignage des mots connus |
| Versets | **Verset par verset, la traduction dessous.** Un bouton cache les traductions pour lire en arabe seul. | Un mot : **son aperçu** (voir plus haut). Le numéro du verset : petit menu (écouter ce verset, copier, lire depuis ici). |

- **L'appli rouvre là où on s'était arrêté.**
- Pas de vue « pages du mushaf » : le verset par verset est plus adapté pour apprendre, et les images des pages officielles posent une question de licence.

---

## 10. Onglet Alphabet

Visible seulement si activé. **Progression propre**, séparée de celle des mots.

1. **Les 28 lettres** et leurs formes : une lettre change de forme selon sa place dans le mot (isolée, début, milieu, fin). **Par familles de formes** (décidé le 15/12/2026) : ب ت ث, puis ج ح خ, puis د ذ… On apprend une forme, puis les points qui changent tout.
2. **Les voyelles courtes** (fatha, kasra, damma), **les voyelles longues**, puis **les signes** : soukoun, shadda, tanwin.
3. **Lire de vrais mots du Coran** déjà présents dans la liste de vocabulaire (رَبّ, يَوْم…). L'alphabet débouche ainsi sur le vocabulaire.

Exercices courts réutilisant le moteur des jeux : entendre et choisir la lettre, voir et choisir le son, lire un mot.

**Écran :** un sélecteur en haut, **« Leçons » · « Toutes les lettres »**.
- **Leçons** : la progression (« 12 / 28 lettres »), puis les 3 étapes. Chaque famille de lettres est une tuile (faite, en cours, à venir). La toucher ouvre sa leçon : le son de chaque lettre, ses formes, puis les exercices.
- **Toutes les lettres** (ajouté le 15/12/2026) : un **tableau des 28 lettres**, accessible à tout moment, même avant les leçons.
  - **Grille de cases** dans l'ordre alphabétique traditionnel, puisque c'est un tableau de référence. Chaque case contient la lettre en grand et son nom en dessous (alif, bâ', tâ'…).
  - Un sélecteur **« Nom · a · i · ou »** au-dessus de la grille (décidé le 17/12/2026). **« Nom »**, en premier et choisi par défaut : toucher une case fait entendre le **nom de la lettre** (« alif », « bâ' »…), pack Noms des lettres. **a · i · ou** : la lettre avec chaque voyelle (ba, bi, bou), les 84 sons du pack Alphabet (28 lettres × 3 voyelles).
  - Dans les leçons, le nom de chaque lettre se fait entendre aussi (le nom ou son rond son).
  - La case touchée s'allume pendant le son.

**À la fin** (décidé le 15/12/2026) : « Bravo, tu sais lire ! » avec un bouton **« Masquer l'onglet »**. L'onglet ne disparaît pas tout seul, et on peut le remettre dans les Réglages pour réviser.

**Audio :** voir [§14](#14-audio--sources-packs-préparation) (dataset Hugging Face + Mu'alim al-Qur'an).

---

## 11. Réglages et téléchargements

### Réglages

Validé le 15/12/2026. Des groupes arrondis, comme dans Essentials :

| Groupe | Réglage | Valeurs |
|---|---|---|
| Apprentissage | Objectif | 80 / 90 / 95 % |
| | Rythme | 5 / 10 / 15 nouveaux mots par jour, ou une valeur libre |
| | Modules | Pluriels, Formes des verbes. Les **mots outils sont toujours inclus** : pas de case. |
| | Onglet Alphabet | Afficher / masquer |
| Lecture | Phonétique | Oui / non. Elle ne s'affiche de toute façon qu'avec la réponse (voir [§5](#5-onboarding)). |
| | Style de phonétique | **Française** (par défaut) / académique |
| | Traduction du Coran | Hamidullah / Maach / Montada / Mukhtasar (celle par défaut est à choisir avec l'ami) |
| | Récitateur | Liste des récitateurs disponibles |
| | Taille de l'arabe | Curseur |
| Apparence | Palette | Or / Émeraude / Couleurs du téléphone |
| | Mode | Automatique (suit le téléphone) / clair / sombre |
| | Effets de flou | Oui / non |
| — | Téléchargements | Les packs son (voir plus bas) |
| — | Rappel quotidien | Oui / non, heure automatique ou choisie (voir plus bas) |
| — | Données | **Exporter / importer la progression** (fichier), puisque tout est local |
| — | À propos | Crédits, licences, signaler une erreur (e-mail) |

### Rappel quotidien (décidé le 15/12/2026)

- **Proposé à la fin de la première séance** : « Un rappel chaque jour ? ». Il reste désactivé tant qu'on ne dit pas oui.
- **Heure automatique** par défaut :
  - c'est l'**heure médiane des séances des 2 dernières semaines** ;
  - avant 3 séances, il sonne à **18 h** ;
  - la médiane résiste mieux aux jours inhabituels que la dernière séance seule.
- Dans les Réglages, on peut **choisir une heure fixe** à la place.
- **Un seul rappel par jour**, et jamais si la séance du jour est déjà faite.

### Téléchargements (packs audio)

Écran **Réglages → Sons hors ligne**. Chaque pack affiche sa taille, un bouton télécharger ou supprimer et une barre de progression.

| Pack | Contenu | Taille estimée | Téléchargé depuis |
|---|---|---|---|
| **Alphabet** | Sons des lettres et syllabes | < 2 Mo | Notre dépôt audio |
| **Mots** | Un extrait récité par mot (~2 000) | ~15 à 25 Mo | Notre dépôt audio |
| **Récitation : [récitateur]** | Les 6 236 versets, en entier ou **sourate par sourate** | Mesuré le 16/12/2026 : Husary 1,24 Go, Minshawi 1,67 Go, Alafasy 1,71 Go, Abdul Basit 2,68 Go | **EveryAyah directement**, notre dépôt en secours |

- Option **« Wi-Fi uniquement »**.
- Affichage de l'espace utilisé.
- Mise à jour proposée quand une nouvelle version d'un pack sort (un son corrigé, par exemple).
- Sans pack, les boutons son affichent une **petite icône de téléchargement** : on comprend tout de suite pourquoi ça ne joue pas.

---

## 12. Design et ergonomie

### Direction visuelle

**Base : Material 3 Expressive**, la dernière version du design Android. Ses composants sont stables dans Compose Material 3 1.5.0 (décembre 2026) : barre d'outils flottante, groupes de boutons, indicateurs de progression ondulés, formes qui se transforment, animations « à ressort ». Kotlin + Compose est le meilleur choix pour ça : Google sort ces composants d'abord en Compose.

**Couche « verre » :** fonds translucides et flous plutôt qu'aplats de couleur. Les **formes** viennent de l'appli **Essentials** (Sameera W., open source, licence MIT : [github.com/sameerasw/essentials](https://github.com/sameerasw/essentials)), **pas son flou**.

Comment Essentials fait (lu dans son code) :
- La **barre du bas est une barre flottante** en forme de pilule, avec une **pastille qui glisse** sous l'onglet actif et le nom sous chaque icône (décidé le 16/12/2026). Un bouton rond séparé (recherche) est posé à côté.
- Son flou n'est pas un flou de la barre elle-même : c'est **le contenu de l'écran qui est flouté progressivement vers le bas** (`Modifier.blur` natif avec un rayon en dégradé), vu à travers une barre translucide à 60 %. Même principe en haut.
- **Le flou est coupé** en mode économie d'énergie, sur les appareils où il pose problème, et via un réglage. La barre redevient alors opaque.

**Décision (15/12/2026) : pas de flou progressif.** L'utilisateur trouve ce rendu pas beau. On fait un **verre dépoli sur la barre uniquement** : la barre montre, floutée, la partie du contenu qui passe **juste derrière elle**. Le reste de l'écran reste net, bords compris.
- **Comment :** le `Modifier.blur` natif de Compose floute un élément lui-même, pas ce qu'il y a derrière. Pour flouter l'arrière-plan d'un élément, on utilise la bibliothèque **Haze** (Chris Banes, licence Apache 2.0, compatible GPL). Le contenu de l'écran est déclaré « source », la barre applique l'effet : flou, teinte de la palette, léger grain.
- Une API native d'Android 17 pour ce type de flou est évoquée mais **non confirmée**. On reste sur Haze tant qu'elle n'est pas stable dans Compose.
- **Pas de bouton de recherche à côté de la barre :** la barre ne contient que les onglets. La recherche de mots est un champ en haut de l'onglet Mots (voir [§7](#7-onglet-mots-dictionnaire)).
- À juger sur maquette : le même verre pour la barre du haut quand le contenu défile dessous.

Ce qu'on reprend :

| Élément | Choix |
|---|---|
| Barre du bas | **Barre flottante en pilule**, en **verre dépoli** (flou de ce qui passe derrière), pastille glissante sous l'onglet actif, nom sous chaque icône (masquable dans les réglages, décidé le 16/12/2026). Onglets uniquement, pas de bouton à part. |
| Bords de l'écran | **Nets.** Pas de flou progressif (rejeté). |
| Listes et réglages | **Groupes arrondis** avec séparateurs fins (comme les réglages d'Essentials), icônes dans des carrés arrondis colorés |
| Cartes et tuiles de jeux | Grands coins arrondis, formes Material 3 Expressive |
| Progression | **Indicateur ondulé** de Material 3 Expressive pour la progression vers l'objectif |
| Animations | Ressorts (Material 3 Expressive), carte qui se retourne pour les flashcards |
| Repli | **Réglage « Effets de flou »** (activé par défaut). Coupé automatiquement en économie d'énergie, et sur Android 11 et moins (flou disponible à partir d'Android 12). La barre devient alors un aplat translucide, sans flou. |

**Couleurs :** des **palettes à nous**, plutôt que les couleurs de base. L'utilisateur trouve les couleurs d'Essentials moyennes : on reprend les formes et le flou, pas les couleurs.

Palettes retenues le 15/12/2026, au choix dans les réglages :
- **Or** : accent or doux, qui évoque les mushafs enluminés. Fond presque noir bleuté en sombre, parchemin en clair.
- **Émeraude** : accent vert émeraude. Fond sable en clair, vert très sombre en sombre.
- **Couleurs du téléphone** (Material You) : les couleurs viennent du fond d'écran. Disponible sur Android 12 et plus seulement ; l'option est cachée en dessous.
- *Graphite* (gris neutres) : **abandonnée**. Couleurs du téléphone joue déjà le rôle de la palette sobre, et ça fait une palette de moins à soigner.

Palette par défaut : **Or** (recommandée, à confirmer).

**Thème :** clair et sombre, qui suit le système par défaut.

**Palette et mode, deux réglages différents :**
- La **palette**, ce sont les couleurs. On en choisit une.
- Le **mode**, c'est clair ou sombre. Il suit le réglage du téléphone.
- **Chaque palette existe donc en version claire et en version sombre.**
- « Couleurs du téléphone » (Material You) suit aussi le mode clair ou sombre.

**Panneau de la fiche :** même verre dépoli que la barre, avec une poignée. Il s'ouvre en aperçu puis passe en plein écran quand on tire vers le haut (voir [§7](#7-onglet-mots-dictionnaire)).

**Polices :**
- **Interface** : la police du système, pour un rendu natif partout et aucune licence à gérer.
- **Texte arabe (Coran et mots)** : **Kitab** (licence libre OFL), depuis le 17/12/2026 ; avant, Amiri Quran. Les polices du Complexe du Roi Fahd (KFGQPC, et les polices QPC de quran.com) sont exclues : leur licence interdit de les reproduire sans accord écrit.

**Version minimale d'Android :** Android 8 (API 26) comme Essentials, pour les téléphones plus anciens de la famille. Le flou ne s'active qu'à partir d'Android 12.

**Réutilisation :** Essentials est sous licence MIT, compatible avec la GPL. On peut s'inspirer de son code, voire en reprendre des morceaux en le créditant.

### Ergonomie

Principe : **chaque action montre son effet**, sans long texte d'explication.

- **Animation de l'effet** (revu le 16/12/2026). « Garder » : le marque-page se remplit avec un petit rebond et une légère vibration. Si la barre du bas est visible, le mot arabe s'envole vers l'onglet Mots ; si elle est cachée (fiche, Coran, liste), une mini-pilule en verre avec l'icône Mots apparaît à la place exacte de l'onglet, le mot y plonge, puis elle s'efface (elle ne bloque aucun toucher). En séance et en jeu : seulement le rebond et la vibration. Partout : une **pastille à chiffre** sur l'onglet Mots (nombre de mots gardés pas encore regardés), qui reste jusqu'à ce qu'on ouvre les Mots gardés.
- **Message bref avec « Annuler ».** « Gardé · Voir » (et « Annuler » juste après). On annule au lieu de demander « Es-tu sûr ? ».
- **Statut toujours visible.** Pastille (Nouveau / En cours / Su) et jauge de maîtrise sur chaque mot.
- **Une seule astuce la première fois.** Une bulle pointe vers un bouton au premier usage, puis ne revient plus.
- **L'arabe d'abord.** Grande police arabe, réglable, toujours vocalisée.
- **Sobriété.** Pas de surcharge : l'app reste centrée sur les mots.

---

## 13. Données texte : sources, fiabilité, préparation

### Sources retenues

| Besoin | Source | Licence / conditions | Statut |
|---|---|---|---|
| Texte du Coran | [Tanzil](https://tanzil.net/docs/tanzil_project) | CC BY 3.0 : citer + lien vers tanzil.net, **texte non modifié** | Retenu |
| Morphologie : découpage, **lemme, racine, nature**, nombre, temps… pour chaque mot | [Quranic Arabic Corpus](https://corpus.quran.com/download/default.jsp) v0.4 (Univ. de Leeds), via la version corrigée [mustafa0x/quran-morphology](https://github.com/mustafa0x/quran-morphology) | GPL, citer + lien vers corpus.quran.com, copie verbatim. La [FAQ](https://Corpus.Quran.com/faq.jsp) précise « pas d'usage commercial » : OK, l'app est gratuite. La version corrigée n'affiche pas de licence (elle hérite a priori de celle du corpus). | Retenu, licence de la version corrigée à vérifier |
| Sens anglais **de chaque occurrence** | Quranic Arabic Corpus (mot à mot). Compilé par Shehnaz Shaikh et Kausar Khatri, puis vérifié avec Sahih International, Pickthall et Yusuf Ali. | Idem corpus | Retenu. **D'où le récupérer exactement : à déterminer** (absent de la version corrigée). |
| Traduction française mot à mot | [QUL (Tarteel)](https://qul.tarteel.ai/docs/translation) | À vérifier. Le téléchargement demanderait un compte. | À vérifier (qualité + licence) |
| Traductions françaises des versets | [QuranEnc](https://quranenc.com/fr/home) : Hamidullah, Rachid Maach, Montada, Al-Mukhtasar | Téléchargeables (CSV, XML, SQLite). Republication autorisée **sans modification** et en citant QuranEnc. | Retenu |
| Sens des racines (français) | Dictionnaire arabe-français **Kazimirski** (1860), [domaine public](https://opendata.uni-halle.de/handle/1981185920/100209), aussi sur archive.org | Domaine public | Retenu comme source de contrôle et comme **source principale du sens général de chaque racine** affiché dans la fiche. OCR d'archive.org vérifié le 15/12/2026 : le français est lisible, l'arabe ne l'est pas. |
| Page de Kazimirski pour chaque racine | Index « kz » de l'[Arabic Almanac](https://ejtaal.net/aa) (fichier `mawrid-configs.js` du dépôt [ejtaal/mr](https://github.com/ejtaal/mr)) : 3 030 pages, chacune avec la première racine qu'elle contient | Pas de licence déclarée. Outil de préparation seulement, rien n'est embarqué dans l'app. | Retenu. Vérifié sur كتب : la page trouvée correspond à la référence du Wiktionnaire (tome 2, p. 858). |
| Sens des racines en français (complément) | **Wiktionnaire français** : un modèle par racine (ex. `Modèle:ar-ktb` : « relatif à l'action d'écrire, relier »), avec les sens des mots dérivés et la page de Kazimirski | CC BY-SA 4.0 | Retenu en recoupement. Ne couvre que **~350 racines** : 39 % des racines des mots du palier 80 %, 24 % au palier 95 %. |
| Explication des morceaux (préfixes, suffixes) | **Rédigée par nous**, à partir des étiquettes de la morphologie du corpus et de leur documentation | Notre texte | À faire. Liste relevée le 15/12/2026 : **24 préfixes et 26 suffixes**, plus une dizaine de marques de forme (pluriel en ـُونَ/ـِينَ, duel, féminin). |
| Fréquences, couverture, catégories | **Calculées par nous** à partir de la morphologie | Script dans le dépôt | Fait (premier calcul) |
| Phonétique | **Générée par des règles** à partir de l'arabe vocalisé | Notre code | À faire |

**Écartées :**
- **API de la Quran Foundation (quran.com)** : elle exige un serveur à nous, alors que l'app est 100 % locale.
- **Audio mot à mot de quran.com** : il appartiendrait au Centre de Tafsir saoudien, avec une licence obligatoire (voir [§14](#14-audio--sources-packs-préparation)).

### Les « sens selon le contexte » : comment on les obtient

Les sens viennent **de sources externes, établies par des humains**. Nous, on se contente de **compter et regrouper** :

1. Pour un mot (ex. ضَرَبَ), on liste toutes ses occurrences avec leur sens anglais.
2. On les **regroupe par sens** : « strike » ×n, « set forth (an example) » ×m, « travel » ×k…
3. On écrit le **sens français de chaque groupe une seule fois**, en le vérifiant (voir ci-dessous).
4. L'app y attache automatiquement les **versets d'exemple**.

### La fiabilité du français : triangulation, puis recherches ciblées

**Le but est d'apprendre, donc le français doit être le plus sûr possible.** La vérification est faite **avant la sortie, par Claude**. Aucune relecture n'est demandée à l'utilisateur dans l'app.

1. **Croiser des sources indépendantes** pour chaque mot et chaque sens :
   - la traduction française mot à mot (QUL) ;
   - le sens anglais du corpus ;
   - comment les **3 traductions françaises** rendent le mot **dans ce verset précis** ;
   - l'explication d'Al-Mukhtasar ;
   - le dictionnaire Kazimirski pour la racine.
2. **Si elles concordent :** confiance haute.
3. **Sinon :** **recherche ciblée** sur ce mot (dictionnaires, exégèse, traductions dans plusieurs versets), puis décision documentée.
4. **Traçabilité :** chaque entrée garde, **dans les fichiers de données** (visibles sur GitHub, **pas dans l'app**), sa **méthode de validation** (« sources concordantes » ou « vérifié par recherche ») et **ses sources**.
5. *Optionnel, plus tard :* faire relire **un échantillon d'une cinquantaine de mots** par quelqu'un qui maîtrise l'arabe, pour mesurer la qualité. Qui ? Question en suspens.
6. Dans l'app, un lien discret **« Signaler une erreur »**.

### Pipeline de préparation des données (phase 0)

Une suite de **scripts reproductibles**. N'importe qui peut relancer le calcul et obtenir le même résultat.

1. Télécharger le texte Tanzil et la morphologie, puis construire la **table des occurrences** (sourate, verset, mot, segments, lemme, racine, nature, traits).
2. Calculer **fréquences, rangs, couverture cumulée et catégories**. Corriger les catégories mal classées.
3. Récupérer les **sens anglais par occurrence**.
4. Récupérer les **sources françaises** (QUL mot à mot, QuranEnc ×4, Kazimirski).
5. **Regrouper les sens par contexte** pour chaque mot.
6. **Trianguler**, marquer la confiance, faire les **recherches ciblées** sur les cas douteux, documenter.
7. Générer la **phonétique** (française + académique) et la tester sur des cas connus.
8. Ajouter les **thèmes**, les **emojis/icônes** des noms concrets et les mots « déjà connus en français ».
9. Extraire les **formes** : pluriels et formes verbales présents dans le Coran, rattachés à leur mot de base.
10. Préparer ce qu'il faut pour **la fiche ouverte depuis le Coran** (voir [§7](#7-onglet-mots-dictionnaire)) :
    - le **sens de chaque occurrence dans son verset** (« pour les pieux »), tiré du mot à mot français de QUL et contrôlé avec le sens validé du mot ;
    - le **découpage en morceaux** : il est déjà dans la morphologie (préfixes, mot, suffixes) ;
    - les **explications des morceaux** : 24 préfixes et 26 suffixes relevés dans la morphologie, plus une dizaine de marques de forme. Chacune est rédigée une seule fois en français, à partir de la documentation des étiquettes du corpus, puis vérifiée ;
    - le **sens général de chaque racine** des ~2 000 mots (environ 860 racines) :
      1. l'index de l'Arabic Almanac donne la page de Kazimirski ;
      2. on prend le texte OCR de cette page (archive.org) ;
      3. Claude le lit et en tire un sens court ;
      4. on recoupe avec le Wiktionnaire (quand la racine y est) et avec les sens anglais des mots de la famille dans le corpus ;
      5. en cas de doute, on consulte l'image de la page (Kazimirski, ou Lane en anglais) dans l'Arabic Almanac ;
    - la **liste des versets** de chaque mot.
11. Exporter vers le **format de l'app** (SQLite ou JSON, à décider), avec un fichier de crédits.

Taille : il faut **au moins ~2 000 mots** (palier 95 %). On peut prioriser la vérification par ordre de fréquence : les 451 premiers d'abord (80 %), puis jusqu'à 1 074 (90 %), puis 1 956 (95 %).

### Notes des mots : astuces et remarques internes (16/12/2026)

Dans `data/meanings/`, chaque mot a deux notes : `note`, une **astuce pour l'utilisateur** affichée dans la fiche (pluriel, emploi typique, verset), et `note_interne`, nos **remarques de travail** (comparaison des sources, défauts du corpus, « à séparer »…), jamais envoyée dans l'appli. `pipeline/notes.py` a fait le tri le 16/12/2026 ; `build_database.py` filtre toute note qui contient encore ce jargon (QUL, corpus, lemme, Kazimirski, Hamidullah…) et l'affiche en avertissement.

---

## 14. Audio : sources, packs, préparation

### Sources

| Usage | Source | Licence / statut | Décision |
|---|---|---|---|
| **Récitation des versets** | [EveryAyah](https://everyayah.com/) : un MP3 par verset, des dizaines de récitateurs | Pas de licence formelle. La pratique courante est de citer le récitateur et EveryAyah. | **Retenu**, téléchargé directement depuis la source |
| Récitation (alternative) | [Islamic Network / alquran.cloud](https://alquran.cloud/terms-and-conditions) | Récitations concédées pour une redistribution **gratuite et non commerciale** | En réserve |
| Récitation + **minutage mot par mot** | [QUL](https://qul.tarteel.ai/resources) : audio par sourate ou par verset + « segments » (début et fin de chaque mot) | Aucune licence affichée sur l'audio | Retenu pour le minutage |
| Minutage libre | [its3li/quran-word-timings](https://github.com/its3li/quran-word-timings) (récitateur Al-Luhaidan) | **CC0** (minutage seulement, pas l'audio) | Retenu |
| **Audio des mots** | **Découpé** dans la récitation des versets grâce au minutage | Celle de la récitation utilisée | **Retenu** |
| Audio mot à mot de quran.com | Appartiendrait au Centre de Tafsir saoudien (licence obligatoire) | — | **Écarté** |
| **Alphabet : base** | Dataset [Pelafalan Huruf Hijaiyah](https://huggingface.co/datasets/Reinjin/Pelafalan_Huruf_Hijaiyah) (Hugging Face) : **84 sons** (28 lettres × fatha/kasra/damma), enregistrés par des élèves d'une école de mémorisation du Coran (Pondok Tahfidz Yanbu'ul Qur'an, Indonésie) | **AFL-3.0** (licence libre). L'auteur écrit en indonésien « utilisez-le si besoin ». Déjà utilisé par l'appli open source Kebun Huruf. | **Retenu** |
| **Alphabet : noms des lettres** (décidé le 17/12/2026, l'utilisateur a choisi cette voix à l'écoute) | Enregistrement [« Arabic alphabet »](https://commons.wikimedia.org/wiki/File:%D8%AD%D8%B1%D9%88%D9%81_%D8%A7%D9%84%D8%A3%D8%A8%D8%AC%D8%AF%D9%8A%D8%A9_%D8%A7%D9%84%D8%B9%D8%B1%D8%A8%D9%8A%D8%A9_Arabic_alphabet.ogg) de Wikimedia Commons, voix d'Ibraheem alex (Wikipédia en arabe) : les 28 noms à la suite, découpés en un fichier par lettre | **GFDL** 1.2 ou ultérieure : pack séparé (« Noms des lettres », Release `noms-v1`) pour garder cette licence à part ; crédits et texte de la licence dans le zip | **Retenu** |
| **Alphabet : compléments** | [Mu'alim al-Qur'an](https://mualim-alquran.com/en/about-us) : site gratuit basé sur la Qaida Nourania, prévu aussi pour les francophones | « Copyright, all rights reserved » en bas de leur site (vérifié le 16/12/2026). Une appli open source utilise déjà leurs MP3. | **En attente de leur accord** (voyelles longues, soukoun, shadda, tanwin…) : message prêt dans `docs/messages/mualim-alquran.md`. Rien n'est utilisé avant leur réponse. |
| Synthèse vocale du téléphone | — | — | **Secours seulement** : elle prononce mal les syllabes isolées (بَ) et les lettres ع, ح, ق |

**Position assumée :** l'app est gratuite et open source. Si une source n'est pas claire, on l'utilise quand même. Si un ayant droit demande d'arrêter, on retire le contenu.

### Les packs

- Les sons préparés sont publiés en **packs** dans les **Releases GitHub du dépôt audio**, jamais dans l'historique git.
- Chaque pack contient un **manifeste** : version, liste des fichiers, sommes de contrôle. L'app détecte les mises à jour.
- **Format :** audio compressé adapté à la voix (Opus ou MP3 à faible débit), volume normalisé.
- La récitation complète est téléchargée **directement depuis EveryAyah**. Un miroir dans le dépôt audio sert **en secours** si la source change ou disparaît.

### Préparation de l'audio

**Pack Alphabet**
1. Télécharger le dataset (`dataset.zip`, ~490 Mo, plusieurs prises par son).
2. **Présélection automatique** de la meilleure prise pour chacun des 84 sons (volume, durée, bruit de fond).
3. **Validation à l'oreille par toi**, environ 5 minutes.
4. Compléter avec **Mu'alim al-Qur'an** : voyelles longues, soukoun, shadda, tanwin.
5. Normaliser, encoder, publier le pack.

**Pack Mots**
1. Choisir **un récitateur** dont on a le minutage mot par mot (Al-Luhaidan en CC0, ou un récitateur couvert par les segments QUL).
2. Pour chaque mot de la liste, choisir **une occurrence nette**, de préférence **en fin de verset**, là où le récitateur marque une pause.
3. Découper l'extrait.
4. **Contrôler à l'oreille** un échantillon et les cas signalés comme douteux. Limite connue : en récitation, les mots s'enchaînent, donc certains extraits sonneront coupés. On les écarte ou on choisit une autre occurrence.
5. Normaliser, encoder, publier le pack.

**Récitations**
- Rien à préparer : l'app télécharge depuis EveryAyah. On choisit les récitateurs proposés.

---

## 15. Organisation technique et open source

### Deux dépôts GitHub

| Dépôt | Contenu |
|---|---|
| **Dépôt 1 : l'application** | Le code de l'app, les **données texte** (mots, sens, traductions…), les **scripts de préparation** (données et audio), la documentation, `CREDITS.md` |
| **Dépôt 2 : l'audio** | Les **packs audio** publiés en Releases, avec leurs manifestes. **Aucun contenu tiers dans le dépôt 1.** |

**Pourquoi :** si un ayant droit demande un retrait, GitHub peut désactiver **un dépôt entier** tant que les fichiers ne sont pas retirés. En isolant l'audio, le code n'est jamais menacé : on retire un pack ou on change une ligne de script.

### Choix techniques

| Sujet | Recommandation | Alternatives |
|---|---|---|
| Langage / UI | **Kotlin + Jetpack Compose + Material 3 Expressive** : natif, idéal pour Android seul. **Validé.** | — |
| Version minimale | **Android 8 (API 26)**, flou à partir d'Android 12 | — |
| Flou derrière la barre | Bibliothèque **Haze** (Apache 2.0) | Flou natif d'arrière-plan, s'il devient stable dans Compose |
| Stockage local | **SQLite** (via Room) : données embarquées + progression | — |
| Révision espacée | **FSRS** | SM-2 simplifié |
| Scripts de préparation | **Python** | — |
| Distribution | **APK** dans les Releases GitHub | Plus tard : **F-Droid** (le store open source ; il signale les applis qui téléchargent du contenu non libre) |

### Licences

- **Code : GPL-3.0 recommandée**, compatible avec les données GPL du Quranic Arabic Corpus. À confirmer.
- **Données :** chaque source garde sa licence. Tout est crédité dans `CREDITS.md` et dans l'écran « À propos » de l'app (Tanzil, Quranic Arabic Corpus, QuranEnc, QUL, Kazimirski, EveryAyah et les récitateurs, dataset Hugging Face, Mu'alim al-Qur'an…).

### Qualité du projet

Projet propre dès le départ : README clair, structure de dossiers lisible, scripts reproductibles, conventions de code, issues GitHub pour les signalements d'erreurs. **Organisation détaillée à définir** au démarrage du code.

### Environnement de développement

**Qui fait quoi :** Claude écrit le code, compile et installe l'appli **en ligne de commande** (Gradle). Il lance l'émulateur, prend des captures d'écran et lit les journaux de plantage. L'utilisateur n'a **pas besoin d'ouvrir Android Studio**, sauf s'il veut voir les aperçus d'écrans.

**État du PC (vérifié le 15/12/2026) :**

| Outil | État | À faire |
|---|---|---|
| Java (JDK) | JDK 17, 21 et 25 installés. Le JDK 21 convient. | Rien (Android Studio apporte aussi le sien) |
| Git | 2.42 installé | Rien |
| Android Studio | **Installé et configuré le 15/12/2026** (2026.2.3, avec son propre JDK) | Rien |
| SDK Android | Mis à jour : outils adb 37, émulateur récent. Plateforme de compilation encore en Android 13, sans `cmdline-tools`. | Les plateformes récentes se téléchargent toutes seules au premier build. `cmdline-tools` à ajouter via le gestionnaire de SDK si besoin. |
| Émulateur | Accélération **WHPX disponible** (Ryzen 5 3600, 16 Go de RAM). Téléphone virtuel **« Medium Phone », Android 17**, créé. | Ajouter un téléphone virtuel Android 8 pour tester le repli sans flou |
| GitHub CLI (`gh`) | **Installé et connecté le 15/12/2026** (2.106.1, protocole HTTPS) | Rien |
| scrcpy | Absent | *Optionnel* : affiche et pilote le téléphone sur le PC |
| Disque | C: 115 Go libres, E: 35 Go libres | Suffisant |

Installation possible en une commande par outil via `winget` : `Google.AndroidStudio`, `GitHub.cli`, `Genymobile.scrcpy`.

### Tester l'appli

1. **Sur le téléphone de l'utilisateur, sans câble.** Le **débogage sans fil** (Android 11 et plus) est activé une seule fois puis appairé avec le PC par un code. Ensuite, à chaque modification, Claude installe la nouvelle version : elle apparaît sur le téléphone en quelques secondes. Pas de copie d'APK à la main. Le téléphone et le PC doivent être sur le même Wi-Fi. Claude peut aussi y prendre des captures d'écran et lire les plantages.
2. **Sur l'émulateur du PC.** Claude teste seul : Android 8 contre Android 12+ (flou), petits écrans, thème sombre.
3. **Pour l'ami et la famille.** **GitHub Actions** compile l'APK signé et le publie dans les **Releases** du dépôt. Sur leur téléphone : l'appli open source **Obtainium**, pointée sur le dépôt, prévient des nouvelles versions et les installe. Des versions « test » peuvent être publiées comme pré-versions à chaque étape importante.

**Deux versions côte à côte sur le téléphone :** la version installée depuis le PC s'appelle « … (dev) » et a un identifiant différent (suffixe `.dev`). Elle ne remplace pas la version officielle, et les progressions restent séparées.

**Clé de signature :** une seule clé, créée une fois, stockée en secret sur GitHub **et** sauvegardée par l'utilisateur (gestionnaire de mots de passe ou clé USB). **Si elle est perdue, les mises à jour deviennent impossibles** : chacun doit désinstaller puis réinstaller l'appli, et perd sa progression sauf export.

---

## 16. Roadmap par phases

Une **seule sortie complète**, construite dans cet ordre (ajustable) :

| Phase | Contenu | Dépend de |
|---|---|---|
| **0 · Données texte** | Pipeline du [§13](#13-données-texte--sources-fiabilité-préparation) : fréquences, sens français vérifiés, phonétique, racines, formes, traductions | — |
| **1 · Socle** | Structure de l'app, onboarding, liste des mots, fiches, Cartes, révision espacée, progression vers l'objectif, réglages, export/import | Phase 0 |
| **2 · Jeux** | Quiz, Paires, Sprint, Mot en contexte, Racines | Phase 1 |
| **3 · Coran** | Lecture, 4 traductions, mots qu'on peut toucher, mots connus surlignés, % par sourate | Phases 0, 1 |
| **4 · Audio** | Dépôt audio, packs Mots et Alphabet, écran Téléchargements, récitation (téléchargement + streaming), jeu Écoute | Phases 1, 3 |
| **5 · Pluriels et Formes** | Modules optionnels et leurs jeux de reconnaissance | Phases 0, 2 |
| **6 · Alphabet** | Onglet Alphabet, leçons et exercices | Phase 4 (audio) |
| **7 · Publication** | Finitions, README, crédits, licences, APK sur GitHub | Tout |

### Où on en est (16/12/2026, au matin)

Toutes les phases sont codées, de 0 à 6. La phase 7 est préparée (README, crédits, GitHub Actions) mais **rien n'est publié** : l'appli est en test. Le détail est dans `docs/journal.md`.

### Décisions pour la phase 1 (16/12/2026)

- **Révision : FSRS.**
- **Tests :** sur le téléphone de l'utilisateur (débogage sans fil) et sur l'émulateur. L'utilisateur voit l'appli **à chaque gros écran** (onboarding, Accueil, Mots, fiche, cartes) : il répond s'il veut, sinon on continue.
- **Onglets Jeux et Coran :** visibles dès la phase 1, avec un écran « Bientôt disponible ».
- **Traduction affichée sous les versets d'exemple :** Hamidullah, en attendant le choix avec l'ami.
- **Identifiant de l'appli :** `io.github.jibrilfr.fahimtu` (la convention pour un projet sans nom de domaine, hébergé sur GitHub ; c'est aussi ce qu'attend F-Droid). Version de test : `io.github.jibrilfr.fahimtu.dev`.
- **APK pour l'ami (GitHub Actions, clé de signature) :** reporté à la phase 7.
- **Récitateur par défaut : Alafasy** (décidé le 16/12/2026). **Dépôt des sons : `JibrilFr/fahimtu-audio`**, public, créé le 16/12/2026.
- **GitHub :** une branche et une pull request par étape. Claude fusionne lui-même chaque PR, **sans supprimer la branche**. Les branches inutiles seront supprimées au moment de la publication.

### Décisions après l'audit de tous les écrans (16/12/2026)

L'audit complet est dans `docs/audit-ecrans.md`. L'utilisateur a tranché ces choix :

- **Barre du bas :** le **nom est affiché sous chaque icône**, tout le temps ; la capsule glisse derrière l'onglet choisi, rien ne bouge. Un réglage (apparence, activé par défaut) permet de **masquer les noms** pour n'avoir que les icônes.
- **Onglet Alphabet :** son réglage passe dans « Mon apprentissage » (plus dans « Avancé ») ; l'Accueil propose l'Alphabet par un petit message à ceux qui ont dit ne pas lire l'arabe.
- **« Tu comprends X % » :** chaque mot compte selon sa **jauge de maîtrise** (stabilité / 21 jours), pondérée par sa fréquence dans le Coran : un mot tout juste su compte un peu, un mot « su » compte en entier, un mot raté retombe presque à zéro. Le chiffre bouge dès la première séance.
- **Double barre de progression** sur l'Accueil : derrière, en couleur d'accent transparente (~35 %), les mots **vus** ; devant, pleine, ce que tu **comprends**. Petite légende « ● Compris X % · ● Vus Y % », repère de l'objectif sur la barre. La pastille « N mots sus » quitte l'Accueil (le détail reste dans Ma progression).
- **Couleurs :** la troisième couleur (tertiaire) de la palette **Or** était un bleu-vert qui jurait ; elle devient un **cuivre / terre cuite**. L'Émeraude garde son or. Le vert des bonnes réponses reste vert partout.
- **Première séance :** on **mélange** dès le premier groupe des mots courants qui ont un son avec 2 petits mots collés ; la leçon des petits mots peut être passée.
- **Question « Quel mot arabe veut dire cela ? » :** la **phonétique sous chaque choix arabe** (selon le réglage Phonétique) et un **bouton son à droite** de chaque choix quand le pack est installé ; la question reste pour tous les mots.
- **Couleurs de nature des mots :** gardées, mais accordées à chaque palette, **sans rouge**, expliquées par une pastille dans le menu Nature ; le mot reste en couleur neutre pendant la séance.
- **Nom unique : « Mots gardés »** partout (plus « Ma liste »).
- **Écran de choix des Jeux :** en haut, une **puce « Avec : Mes mots ▾ »** qui ouvre un panneau avec les trois choix et leurs descriptions ; titre « Choisis un jeu ».
- **« Garder » :** voir l'animation décrite au §12 (mini-pilule, pastille à chiffre).
- **Leçons d'alphabet :** validée toute seule à **6/6** ; en dessous, l'écran de fin propose « Recommencer » (principal), « Revoir la leçon » et « Valider quand même ». Sur le premier écran d'une leçon, « Je connais déjà ces lettres » la marque comme faite. **Appui long** sur une leçon dans la grille : le reste de l'écran devient flou, la leçon se soulève, un petit menu propose « Marquer comme faite » ou « Marquer à refaire ».
- **Prononciation dans l'Alphabet :** suit le réglage Phonétique (écriture « française » par défaut : « dj », « h »).
- **Fiche d'un mot :** presque opaque (90 à 95 %) ; le verre reste pour la barre du bas et la barre de lecture.
- **Récitation :** comme une appli de musique : elle continue appli quittée, avec une notification Pause / Arrêter (et sur l'écran verrouillé), et se met en pause pendant un appel.

### Décisions du 16/12/2026 au soir (choix validés et finitions)

Choix validés (ex-`choix-a-valider.md` n° 4 à 9) :
- Le sens d'Allah devient « Allah (Dieu) », pour que la recherche « dieu » le trouve.
- Les nuances utiles retirées des notes de mots seront récrites plus tard, sans citer les sources (tâche au §17).
- Alphabet : à côté des lettres « fortes » qui s'écrivent pareil en écriture française (ح / ه, ت / ط…), une courte précision (« h du fond de la gorge », « t appuyé »).
- La mention « licence non confirmée » de QUL ne s'affiche pas dans l'appli ; elle reste dans `CREDITS.md`.
- Surlignage du Coran à deux niveaux : mot vu en clair, mot **retenu** (jauge de maîtrise ≥ 0,5, une dizaine de jours tenus) en plus foncé.
- Supprimer un pack ou une sourate demande une confirmation.

Finitions demandées par l'utilisateur :
- **Retour prédictif d'Android** : la fiche suit le geste retour en descendant ; les écrans qui s'ouvrent avec une animation se ferment avec l'animation inverse (la fiche redescend au lieu de disparaître).
- **Changement d'onglet animé** : léger glissement avec fondu, vers la gauche ou la droite selon le sens ; seulement si c'est propre, sans superposition.
- **Son d'un mot** : il s'arrête dès qu'on quitte l'appli (seule la récitation continue en arrière-plan).
- **Mini-pilule de « Garder »** : elle affiche aussi le nom « Mots » quand les noms sous les icônes sont activés.
- **Zone protégée** sous et autour de la barre du bas : un toucher n'y atteint jamais le contenu derrière.
- **Réglages en sous-pages** : la liste des sections, chacune ouvre sa page ; « Affichage » devient « **Affichage et thème** » et reçoit l'effet de flou.
- Coran : un seul toucher sur un autre mot ouvre sa fiche, même quand une fiche est déjà ouverte.
- Toutes les remarques mineures restantes de l'audit sont à corriger.

### Publication (décidée le 17/12/2026)

- Le dépôt `JibrilFr/fahimtu` devient **public**, avec l'APK signé en Release (version 0.1.0, première version publique).
- La base de mots déjà construite est publiée en Release du dépôt des sons (`fahimtu-audio`, étiquette `base-v1`) ; GitHub Actions la récupère par la variable `BASE_URL`.
- Le mot à mot français de QUL est publié en citant la source ; une demande d'autorisation leur est envoyée, et on retire les données s'ils refusent (même position que pour EveryAyah et le minutage de quran.com, validée aussi).
- La typographie harmonisée des traductions de QuranEnc est gardée, et mentionnée dans le message à QuranEnc.
- Police arabe : **Kitab** (validée).
- Les branches de travail déjà fusionnées sont supprimées.
- La clé de signature est créée par l'utilisateur (mot de passe choisi par lui) avec `appli/creer-cle-signature.ps1`, et gardée dans `Documents\Fahimtu-cle\` ; il doit la sauvegarder ailleurs.

### Décisions du 17/12/2026 au soir (à faire après le passage du code en anglais)

- **Aucun son ne se lance tout seul** (séances, leçons, jeux) : on touche le bouton son. Réglage « Lire les sons automatiquement », désactivé par défaut.
- **Carte de nouvelle version** tout en haut de l'Accueil, en **rouge pastel** (accordé à chaque palette), pour qu'on ne puisse pas la manquer.
- **Astuce des petits mots collés** : à la première séance, un petit écran explique en une phrase et un exemple visuel (« Leçon unique · 3 minutes ») et propose « La faire maintenant », « Plus tard » ou « Jamais ». La carte quitte l'Accueil et va dans l'onglet Mots, **sobre** (tuile neutre, petite ampoule grise, sans jaune ni pastille) ; elle disparaît une fois faite ou après « Jamais » ; on la revoit depuis la fiche d'un mot.
- **Recherche des listes (Coran et Mots)** : la barre de recherche n'est plus collée en haut et ne rétrécit plus ; dès qu'elle sort de l'écran, un bouton rond avec une loupe, en verre dépoli comme la barre du bas, apparaît en haut à droite ; le toucher déploie la recherche sur toute la largeur, dans le même style.
- **Notifications de téléchargement** : sons hors ligne et nouvelle version de l'appli, notification silencieuse avec l'avancée.
- **Bouton de téléchargement sur l'Accueil**, à gauche de l'engrenage, toujours affiché pendant un téléchargement (notifications autorisées ou non) : cercle qui se remplit autour d'une flèche ; il ouvre Sons hors ligne.

---

## 17. Tâches manuelles et à faire plus tard

### Pour toi (ou ton ami)

- [ ] **Valider à l'oreille** les 84 sons présélectionnés de l'alphabet (~5 min), puis les compléments Mu'alim.
- [ ] **Écouter un échantillon** des extraits du pack Mots et les cas douteux.
- [ ] **Créer les comptes ou fournir l'email** pour les téléchargements qui l'exigent : le Quranic Arabic Corpus demande un email (la version corrigée sur GitHub l'évite) ; QUL demanderait un compte.
- [ ] **Envoyer les demandes d'autorisation** que Claude rédigera : Mu'alim al-Qur'an et éventuellement QUL / Islamic Network.
- [ ] Choisir avec l'ami la **traduction par défaut** (Hamidullah en attendant). Récitateur par défaut : Alafasy (16/12/2026).
- [x] ~~Trouver le nom de l'app~~ (15/12/2026) : **Fahimtu** (فَهِمْتُ, « j'ai compris »).
- [x] ~~Trouver l'**icône** de l'app~~ (17/12/2026) : le mot فهم (« compréhension »), calligraphie naskh (police Amiri Bold), en or sur fond nuit.
- [x] ~~Créer une adresse e-mail pour le projet~~ (15/12/2026) : fahimtu.rule960@passmail.com.
- [ ] **Signaler à QuranEnc** l'erreur de la traduction de Hamidullah au verset 6:24 (déjà corrigée chez nous, voir `data/source_errors.csv`).
- [ ] **Relire `docs/choix-a-valider.md`** (choix faits pendant la phase 0) et confirmer ou corriger.
- [x] ~~Installer Android Studio et GitHub CLI~~ (fait par Claude via winget le 15/12/2026).
- [x] ~~Ouvrir Android Studio une fois et suivre l'assistant « Standard »~~ (fait le 15/12/2026).
- [x] ~~Connecter GitHub CLI à ton compte~~ (fait le 15/12/2026).
- [x] ~~Activer le débogage sans fil et appairer le téléphone~~ (16/12/2026, Samsung sous Android 17).
- [ ] **Sauvegarder la clé de signature** de l'appli quand elle sera créée.
- [ ] *(Optionnel)* Trouver quelqu'un qui maîtrise l'arabe pour **relire un échantillon** d'une cinquantaine de mots.

### Pour Claude

- [ ] Récrire les nuances utiles retirées des notes de mots (comparaisons de traductions), sans citer les sources, en commençant par les mots les plus fréquents (décidé le 16/12/2026).

- [x] ~~Vérifier la licence et la qualité du mot à mot français de QUL~~ (15/12/2026) : licence « non confirmée » par QUL, téléchargement avec un compte gratuit. Qualité : couvre les 77 429 mots, mais souvent interprétatif (الحمد : « Tous les compliments ») : on ne le recopie jamais sans contrôle.
- [x] ~~Déterminer où récupérer les sens anglais par occurrence~~ (15/12/2026) : mot à mot anglais de QUL, dans le style du Quranic Arabic Corpus, aligné mot pour mot sur la morphologie.
- [x] ~~Vérifier la licence de la version corrigée de la morphologie (mustafa0x)~~ (15/12/2026) : le dépôt ne déclare aucune licence. On s'en tient à la GPL du corpus d'origine.
- [x] ~~Vérifier la qualité de l'OCR du Kazimirski numérisé~~ (15/12/2026) : le français est lisible, l'arabe non. On retrouve chaque racine grâce à l'index de l'Arabic Almanac.
- [x] ~~Écrire le script racine → page de Kazimirski → texte~~ (15/12/2026) : `pipeline/roots.py`.
- [x] ~~Rédiger les explications des 50 morceaux et des marques de forme~~ (15/12/2026) : `data/word_parts.json`, à faire relire si possible.
- [x] ~~Construire le pipeline de données~~ (15/12/2026) : `pipeline/`, base `build/fahimtu.sqlite`.
- [x] ~~Vérifier les sens du palier 80 %~~ (15/12/2026) : les 451 mots, tous en confiance haute, et 258 racines.
- [x] ~~Vérifier les sens de tous les autres mots~~ (16/12/2026) : les 4 805 mots ont un sens vérifié (4 714 en confiance haute, 90 moyenne, 1 basse : وَطْء). 60 lots de plus, traités par 60 assistants.
- [x] ~~Corriger les formes de base~~ (16/12/2026) : 1 252 formes corrigées par les vérificateurs (champ `forme_de_base`), en plus des 15 de `data/base_forms.csv`.
- [x] ~~Vérifier le sens général des racines~~ (16/12/2026) : les 1 651 racines ont un sens vérifié.
- [ ] Contrôler le **« sens dans ce verset »** (mot à mot QUL) mot par mot, ou décider de ne pas l'afficher (voir `docs/choix-a-valider.md`, n° 10).
- [ ] Faire relire les **explications des morceaux** (`data/word_parts.json`) et les **noms des sourates** (`data/surahs.csv`).
- [x] ~~Fixer la convention phonétique et coder le générateur~~ (15/12/2026) : `pipeline/phonetics.py`, 43 tests.
- [x] ~~Présélectionner les prises du dataset alphabet et lister les sons de Mu'alim~~ (16/12/2026 : `build/audio/alphabet_selection.csv`, `build/audio/mualim_fichiers.csv`).
- [x] ~~Choisir le récitateur du pack Mots et découper les extraits~~ (16/12/2026 : Alafasy, `pipeline/audio/`).
- [x] ~~Rédiger les messages de demande d'autorisation~~ (16/12/2026 : `docs/messages/mualim-alquran.md`).
- [x] ~~Affiner la classification des catégories~~ (15/12/2026) : catégorie majoritaire, plus `data/category_corrections.csv`.
- [x] ~~Faire une maquette visuelle (Accueil, carte, Coran) dans les 3 palettes~~ : faite le 15/12/2026 ([maquette](https://claude.ai/artifact/3JG7bNk81xSokfdEJwvnXP)). Chaque écran a un réglage « mode » (naturel / clair / sombre). Les chiffres affichés sont réels : avec les 100 mots les plus fréquents, on comprend 57 % du Coran et 38 % des mots d'Al-Fâtiha.
- [ ] Faire la **maquette de la fiche d'un mot** : l'aperçu et la fiche complète en plein écran.
- [ ] Vérifier la **licence de la police KFGQPC**.
- [ ] Vérifier si **Android 17 apporte un flou d'arrière-plan natif** utilisable dans Compose. Sinon : Haze.
- [x] ~~Mettre en place la version « dev »~~ (16/12/2026 : « Fahimtu (dev) », `io.github.jibrilfr.fahimtu.dev`).
- [ ] Mettre en place **GitHub Actions** (APK signé publié dans les Releases, phase 7).

---

## 18. Décisions ouvertes

| Question | Options | Recommandation actuelle |
|---|---|---|
| Qui relit un échantillon des sens ? | Personne / l'ami / quelqu'un qui maîtrise l'arabe | **En suspens** |
| Traduction du Coran par défaut | Hamidullah / Maach / Montada | À voir avec l'ami. **Hamidullah en attendant** (16/12/2026). |
| ~~Récitateur par défaut (Coran)~~ | Alafasy, Al-Minshawi, Abdul Basit… | **Alafasy**, décidé le 16/12/2026 (minutage mot par mot disponible) |
| ~~Récitateur du pack Mots~~ | Al-Luhaidan (minutage CC0) / récitateur couvert par QUL | **Alafasy**, découpé avec le minutage de quran.com (16/12/2026) |
| ~~Algorithme de révision~~ | FSRS / SM-2 simplifié | **FSRS**, décidé le 16/12/2026 |
| Palette par défaut | Or / Émeraude / Couleurs du téléphone (les trois restent au choix dans les réglages) | Or |
| Police du texte coranique | Amiri Quran (OFL) / Kitab (OFL) / KFGQPC (non libre) | **Kitab**, depuis le 17/12/2026 (avant : Amiri Quran) |
| Format des données embarquées | SQLite / JSON | SQLite |
| Licence du code | GPL-3.0 / autre compatible | GPL-3.0 |
| Rythme : valeurs fixes ou libres ? | 5/10/15 / valeur libre | 5/10/15 dans l'onboarding, valeur libre dans les réglages |
| Thèmes des mots | Quelle liste exacte ? | À établir pendant la phase 0 |
| ~~Nom de l'app~~ | **Fahimtu** (فَهِمْتُ, « j'ai compris »), choisi le 15/12/2026 parmi Tafham, Fahimtu, Yafham, Kalimaty, Jidhr. Aucun projet GitHub de ce nom (3 dépôts proches). | Décidé |

---

## 19. Hors périmètre

Ce que l'app **ne fera pas**, assumé :

- Cours de **grammaire** ou de **conjugaison** (les modules Pluriels et Formes restent de la **reconnaissance**).
- **Tafsir complet** (seule l'explication courte d'Al-Mukhtasar est proposée).
- **Comptes en ligne**, synchronisation cloud, classements, réseau social.
- **Publicité**, abonnement, achats.
- **iPhone** / App Store.
- Cours vidéo (le gros du contenu de Muzzlimin).

---

## 20. Annexes

### A. Chiffres détaillés

Calcul du 15/12/2026 (recalculé par le pipeline : pronoms et homographes corrigés), morphologie [mustafa0x/quran-morphology](https://github.com/mustafa0x/quran-morphology) (dérivée du Quranic Arabic Corpus v0.4).

**Comptage retenu : mots entiers** (77 429 mots, classés selon leur mot principal)

| Nb de mots appris (par fréquence) | 50 | 100 | 200 | 300 | 400 | 500 | 750 | 1 000 | 1 500 | 2 000 |
|---|---|---|---|---|---|---|---|---|---|---|
| Couverture | 47,4 % | 57,8 % | 68,1 % | 74,2 % | 78,4 % | 81,4 % | 86,3 % | 89,3 % | 93,0 % | 95,2 % |

| Couverture visée | 50 % | 60 % | 70 % | 80 % | 90 % | 95 % |
|---|---|---|---|---|---|---|
| Mots nécessaires | 59 | 117 | 227 | 451 | 1 074 | 1 956 |

**Comptage écarté : « morceaux »** (130 030 segments, préfixes et pronoms collés comptés à part)

| Couverture visée | 50 % | 60 % | 70 % | 80 % | 90 % | 95 % |
|---|---|---|---|---|---|---|
| Éléments nécessaires | 18 | 31 | 70 | 189 | 585 | 1 275 |

**Les 40 mots les plus fréquents** (comptage mots entiers) :

مِن (3 226), اللَّه (2 699), ما (2 177), فِي (1 701), لا (1 691), إِنّ (1 682), قالَ (1 618), الَّذِي (1 468), عَلَى (1 445), كانَ (1 358), ذا (1 058), رَبّ (975), مَن (824), إِلَى (742), إِن (703), إِلّا (659), ـهُ (637, pronom collé), أَن (616), آمَنَ (537), هُوَ (481), يَوْم (475), عَن (465), ـهُمْ (464, pronom collé), أَرْض (461), هُمْ (442), إِذا (423), قَد (406), ـكُمْ (395, pronom collé), قَوْم (383), آيَة (382), عَلِمَ (382), أَنّ (362), كُلّ (359), لَم (347), جَعَلَ (340), ثُمّ (338), رَسُول (332), عَذاب (322), سَماء (310), نَفْس (295)

### B. Convention phonétique (brouillon)

Deux styles **générés automatiquement** à partir du même texte vocalisé. Par défaut : **français**. À valider pendant la phase 0.

| Lettre | Français | Académique | | Lettre | Français | Académique |
|---|---|---|---|---|---|---|
| ء | ' | ʾ | | ض | d | ḍ |
| ب | b | b | | ط | t | ṭ |
| ت | t | t | | ظ | dh | ẓ |
| ث | th | ṯ | | ع | ‘ | ʿ |
| ج | dj | ǧ | | غ | gh | ġ |
| ح | h | ḥ | | ف | f | f |
| خ | kh | ḫ | | ق | q | q |
| د | d | d | | ك | k | k |
| ذ | dh | ḏ | | ل | l | l |
| ر | r | r | | م | m | m |
| ز | z | z | | ن | n | n |
| س | s | s | | ه | h | h |
| ش | ch | š | | و | w / ou | w / u |
| ص | s | ṣ | | ي | y / i | y / i |

| Voyelle | Français | Académique |
|---|---|---|
| fatha / alif long | a / â | a / ā |
| kasra / ya long | i / î | i / ī |
| damma / waw long | ou / oû | u / ū |

Exemples : شَمْس → *chams* / *šams* · خَيْر → *khayr* / *ḫayr* · قُلُوب → *qouloûb* / *qulūb*

Points à traiter dans le générateur :
- **Lettres solaires** : l'article s'assimile. الشَّمْس → *ach-chams*.
- **Tâ marbouta** : se lit *a* à la pause, *at* en liaison.
- **Hamza de liaison** (hamzat al-wasl).
- **Signes propres à l'écriture othmanienne** du Coran.
- **Forme de pause** pour les fiches de mots.

> Limite connue du style français : il ne distingue pas ح de ه, ni ص de س. L'académique le fait.

### C. Contenu d'une entrée « mot » (ébauche du modèle de données)

| Champ | Exemple |
|---|---|
| identifiant | `qalb` |
| arabe vocalisé (lemme) | قَلْب |
| catégorie | nom |
| racine | ق ل ب |
| occurrences / rang / couverture cumulée | 132 / … / … |
| sens principal (FR) | cœur |
| sens par contexte | [{sens, occurrences, versets d'exemple}] |
| phonétique (FR / académique) | *qalb* / *qalb* |
| formes rencontrées | قُلُوب (pluriel, n occurrences)… |
| thèmes | corps |
| emoji / icône | — |
| déjà connu en français | non |
| audio | référence de l'extrait dans le pack Mots |
| validation | « sources concordantes » ou « vérifié par recherche » |
| sources | [QUL FR, corpus EN, Hamidullah 2:7, …] |

*(132 occurrences est le chiffre réel. Les autres valeurs de l'exemple sont à compléter par le pipeline.)*

### D. Sources consultées

**Muzzlimin**
- [muzzlimin.com](https://muzzlimin.com/)

**Texte et morphologie**
- [Tanzil, présentation et conditions](https://tanzil.net/docs/tanzil_project)
- [Quranic Arabic Corpus, téléchargement](https://corpus.quran.com/download/default.jsp) · [FAQ](https://Corpus.Quran.com/faq.jsp) · [contact (origine du mot à mot)](https://corpus.quran.com/contact.jsp)
- [mustafa0x/quran-morphology](https://github.com/mustafa0x/quran-morphology)

**Traductions et dictionnaires**
- [QuranEnc, traductions françaises](https://quranenc.com/fr/home)
- [QUL, traductions (dont mot à mot français)](https://qul.tarteel.ai/docs/translation) · [ressources](https://qul.tarteel.ai/resources)
- [Kazimirski, Uni Halle (domaine public)](https://opendata.uni-halle.de/handle/1981185920/100209) · [SOAS](https://digital.soas.ac.uk/LOAA005662/00001/citation)

**Audio : récitations**
- [EveryAyah, avertissement](https://everyayah.com/data/timings_files/000_disclaimer.txt) · [statut des licences (fiche de dataset)](https://huggingface.co/datasets/Quran-Auido/en-sahih-international-ibrahim-walk-192kbps)
- [Islamic Network, conditions](https://alquran.cloud/terms-and-conditions)
- [Quran Foundation, conditions développeurs](https://api-docs.quran.foundation/legal/developer-terms/)
- [QUL, question sur les permissions audio](https://github.com/TarteelAI/quranic-universal-library/issues/644)
- [its3li/quran-word-timings (CC0)](https://github.com/its3li/quran-word-timings)
- [QuranWBW, droits de l'audio mot à mot](https://github.com/marwan/quranwbw/issues/611)

**Audio : alphabet**
- [Dataset Pelafalan Huruf Hijaiyah](https://huggingface.co/datasets/Reinjin/Pelafalan_Huruf_Hijaiyah)
- [Mu'alim al-Qur'an](https://mualim-alquran.com/en/about-us)
- Applis open source étudiées : [Kebun Huruf](https://github.com/riskirachmad/kebun-huruf), [arabic-alphabet-app](https://github.com/halouly/arabic-alphabet-app), [Baby Mo Hijaiyah](https://github.com/roisa/hijaiyah), [Alfathon](https://github.com/kholmatov/alfathon), [BelajarHijaiyah](https://github.com/Irfankurni/BelajarHijaiyah)
- Écarté : [Arabic Letter Utterance (Mendeley), 10 lettres seulement](https://data.mendeley.com/datasets/r5y668c92d/2)

**Design**
- [Essentials (sameerasw), code source MIT](https://github.com/sameerasw/essentials) : barre flottante, réglage du flou (son flou progressif est écarté)
- [Compose Material 3, versions](https://developer.android.com/jetpack/androidx/releases/compose-material3)
- [Material 3 Expressive stable dans Compose (Android Headlines)](https://www.androidheadlines.com/2026/12/compose-material-3-expressive-stable-material-2-deprecated.html)
- [Haze (flou d'arrière-plan pour Compose), retenue pour la barre](https://chrisbanes.github.io/haze) et [sa FAQ (repli sur Android 11 et moins)](https://chrisbanes.github.io/haze/faq)
- [Le flou dans Compose (documentation Android) : `Modifier.blur` floute l'élément lui-même](https://developer.android.com/develop/ui/compose/graphics/blur/overview)

**Sens des racines et révision**
- [Wiktionnaire : page de la racine ك ت ب](https://fr.wiktionary.org/wiki/Racine:arabe/%D9%83_%D8%AA_%D8%A8) et son modèle `Modèle:ar-ktb`
- [Arabic Almanac (ejtaal)](https://ejtaal.net/aa), [présentation (UCLA)](https://nelc.ucla.edu/resource/ejtaal-arabic-almanac/), [dépôt ejtaal/mr](https://github.com/ejtaal/mr) (index des pages de Kazimirski)
- [Kazimirski, tome 2, avec OCR (archive.org)](https://archive.org/details/dictionnairearab02bibeuoft) et [tome 1](https://archive.org/details/dictionnairearab01bibeuoft)
- [Forum Anki : mauvais usage du bouton « Difficile »](https://forums.ankiweb.net/t/how-to-prevent-users-from-misusing-hard-ideas-are-welcome/49092?page=8) et [deux boutons avec FSRS](https://forums.ankiweb.net/t/only-use-again-or-hard/41476)

**Développement et tests**
- [Débogage sans fil (documentation Android)](https://developer.android.com/tools/adb#connect-to-a-device-over-wi-fi)
- [Obtainium, mises à jour depuis GitHub](https://github.com/ImranR98/Obtainium)
- [scrcpy, afficher le téléphone sur le PC](https://github.com/Genymobile/scrcpy)

### E. Choix de la phase 0 (validés le 15/12/2026)

Choix faits en autonomie pendant la phase 0, puis présentés à l'utilisateur et **validés le 15/12/2026**. Ils restent ici pour en garder la trace et les raisons.

#### 1. Identité Git des commits
- **Contexte :** Git n'avait ni nom ni e-mail configurés sur le PC.
- **Choix fait :** dans ce dépôt seulement, le nom `JibrilFr` et l'adresse anonyme fournie par GitHub (`…@users.noreply.github.com`). Ton e-mail personnel n'apparaîtra donc jamais dans l'historique public.
- **Autre option :** utiliser ton e-mail personnel.

#### 2. Pronoms et homographes corrigés : 451 mots pour 80 %
- **Contexte :** trois défauts du corpus faussaient un peu le comptage :
  1. Les **pronoms** n'ont pas de mot de base : هُمْ, هُم, هُمُ, هِمْ… comptaient comme des mots différents.
  2. Un premier regroupement par personne mélangeait le pronom **isolé** (هُوَ « il ») et le pronom **collé** après une préposition (لَهُ « à lui »). Le vérificateur du lot 9 l'a repéré.
  3. Quelques **homographes** partageaient un même mot de base alors que ce sont deux mots différents : عَصا « bâton » et عَصَى « désobéir », عاد (le peuple de ‘Âd) et عادٍ « transgresseur », نَعَم « bétail » et نَعَمْ « oui ». 7 cas au total.
- **Choix fait :**
  - pronoms collés regroupés par personne (ـهُ, ـهُمْ…), enseignés dans la leçon « Les petits mots collés » ;
  - pronoms isolés regroupés à part (هُوَ, هُمْ, أَنتُمْ…), comme de vrais mots ;
  - homographes séparés selon leur racine.
  
  Les chiffres deviennent :
  - **451 mots pour 80 %** (au lieu de 464) ;
  - 1 074 pour 90 % (au lieu de 1 089) ;
  - 1 956 pour 95 % (au lieu de 1 972).
  
  Cahier des charges, écran de bienvenue (« 451 mots suffisent… ») et README mis à jour. Les 451 mots du palier 80 % ont tous un sens vérifié.
- **Autre option :** garder l'ancien comptage, moins juste.

#### 3. Catégories : « avant », « après », « tout »… sont des mots outils
- **Contexte :** en grammaire arabe, قَبْل (avant), بَعْد (après), كُلّ (tout), غَيْر (autre que)… sont des noms. Pour un apprenant, ce sont des mots outils.
- **Choix fait :**
  - 16 mots reclassés « mot outil » ;
  - 2 noms de temps remis en « nom » ;
  - liste et raisons dans `data/category_corrections.csv`.
  
  La catégorie de chaque mot est maintenant celle qu'il a dans la majorité de ses occurrences : يَوْم (jour) redevient un nom.
- **Autre option :** suivre strictement la grammaire arabe.

#### 4. Kazimirski : source de contrôle des racines douteuses
- **Contexte :** dans le texte numérisé de Kazimirski, le français est lisible, mais l'arabe est mal reconnu. On ne peut donc pas découper automatiquement l'article de chaque racine. L'index de l'Arabic Almanac donne la bonne page, à une page près dans la plupart des cas.
- **Choix fait :**
  - le sens général des racines est rédigé à partir du Wiktionnaire (~320 racines), de la famille de mots et des connaissances du vérificateur ;
  - Kazimirski est consulté pour les cas douteux (`python pipeline/roots.py <racine>` affiche la page) ;
  - la base garde pour chaque racine sa page de Kazimirski et un lien vers le scan.
- **Autre option :** lire Kazimirski pour chacune des ~860 racines. Beaucoup plus long, pour un gain faible sur les racines courantes.

#### 5. Explications des 50 petits morceaux, rédigées par Claude
- **Contexte :** il fallait une phrase simple par préfixe ou suffixe (و « et », بِ « par, avec », ـهُمْ « eux, leur »…) et par marque de forme (pluriel, duel…).
- **Choix fait :** rédigées à partir des étiquettes et de la documentation du Quranic Arabic Corpus, dans `data/word_parts.json`.
- **À faire si possible :** les faire relire par quelqu'un qui connaît la grammaire arabe.

#### 6. Noms français des sourates
- **Contexte :** aucune source téléchargée ne donnait les noms des sourates en français.
- **Choix fait :** les 114 noms sont écrits à la main dans `data/surahs.csv`, avec deux colonnes :
  - le nom en transcription française, avec la même convention que la phonétique (Al-Fâtiha, Al-Baqara) ;
  - son sens, avec les titres usuels de Hamidullah (L'Ouverture, La Vache).
- **À vérifier :** une relecture rapide de la liste.

#### 7. Noms propres : forme arabe, puis le français entre parenthèses
- **Choix fait :** « Moussa (Moïse) », « Ibrâhîm (Abraham) », « Allah ». C'est l'usage courant chez les musulmans francophones, et ça reste compréhensible pour les autres.
- **Autre option :** seulement la forme française (Moïse), comme Hamidullah.

#### 8. Thèmes : une liste fermée de 12
- **Choix fait :** Allah et ses attributs, Foi et culte, Au-delà, Univers et nature, Animaux, Corps humain, Personnes et famille, Temps, Lieux et habitat, Objets et nourriture, Qualités et sentiments, Parole et savoir. Les mots outils et la plupart des verbes n'ont pas de thème.
- **Autre option :** une autre liste, ou des thèmes plus fins.

#### 9. Phonétique française : conventions retenues
- **Choix fait :** l'annexe B appliquée telle quelle, plus quelques règles complémentaires :
  - ظ s'écrit « dh », comme ذ (عَظِيم → ‘adhîm) ;
  - l'article s'écrit avec un tiret (al-qamar, ach-chams) ;
  - une voyelle d'appui « i » s'ajoute devant les mots comme اسْم (ism) ;
  - une hamza en début de mot ne s'écrit pas (أَرْض → ard) ;
  - Allah s'écrit « Allâh ».
  
  Le générateur passe 43 tests (`pipeline/tests/test_phonetics.py`, `python -m pytest`).
- **Limite connue :** le style français ne distingue pas ح de ه, ni ض de د. Le style académique, lui, les distingue.

#### 10. « Sens dans ce verset » : le mot à mot QUL tel quel, pour l'instant
- **Contexte :**
  - La fiche ouverte depuis le Coran affiche le sens du mot dans son verset (« pour les pieux »).
  - La base contient pour chaque mot le mot à mot français de QUL, mais il est parfois très interprétatif (الحمد : « Tous les compliments »).
- **Choix fait :** il est stocké tel quel, et le sens vérifié du mot de base s'affiche juste en dessous. Le contrôle mot par mot des 77 429 occurrences reste à faire.
- **Autre option :** n'afficher que le sens vérifié du mot de base, sans le sens propre à ce verset.

#### 11. Conditions d'utilisation de Tanzil acceptées au téléchargement
- **Contexte :** le lien de téléchargement de Tanzil inclut l'acceptation de ses conditions : texte non modifié, mention de la source, lien vers tanzil.net.
- **Choix fait :** accepté, puisque tu avais validé le téléchargement de Tanzil. La mention obligatoire est recopiée dans la base (table `licence`) et dans `CREDITS.md`.

#### 12. Formes de base de 15 verbes corrigées
- **Contexte :** dans la version corrigée du corpus qu'on utilise, la forme de base de certains verbes est bizarre : أَحْبَبْ au lieu de أَحَبَّ (« aimer »), يَشْعُرُ (au présent) au lieu de شَعَرَ, مَلَكَتْ (« elle a possédé ») au lieu de مَلَكَ. La fiche affiche cette forme comme « forme de base ».
- **Choix fait :**
  - les 15 verbes concernés dans le palier 80 % sont corrigés à la main (`data/base_forms.csv`, avec la raison de chaque correction) ;
  - une exception : يَذَرُ (« laisser »), qui n'existe qu'au présent, garde sa forme de présent ;
  - environ 60 autres verbes, au-delà du palier 80 %, ont le même défaut. Ils seront corrigés avec la vérification des paliers 90 et 95 %.
- **Autre option :** chercher la liste d'origine du Quranic Arabic Corpus (téléchargement avec un e-mail), dont les formes de base sont peut-être plus propres.

#### 13. Noms propres : orthographe usuelle, sans accents
- **Contexte :** les vérificateurs avaient écrit les noms de façons différentes (« Ibrâhîm », « Moussa », « Fir‘awn »).
- **Choix fait :**
  - une seule orthographe, la plus courante chez les francophones : Ibrahim (Abraham), Moussa (Moïse), Issa (Jésus), Nouh (Noé), Lout (Loth), Youssouf (Joseph), Maryam (Marie), Firaoun (Pharaon), Thamoud, Jahannam (Enfer), Israël (Jacob), Adam ;
  - la prononciation exacte reste visible dans la ligne de phonétique ;
  - pas de mention « déjà connu en français » sur les noms propres, puisque le nom figure déjà dans le sens.
- **Autre option :** la transcription précise avec accents (Ibrâhîm).

#### 14. Mots « déjà connus en français » : réglé, ce n'est qu'une aide pour retenir
- **Retenus sans hésitation :** salât, zakât, jannah, dounya, îmân, dîn, dhikr, harâm, nafs, oumma, rizq, khayr, salâm, fitna, âya, kâfir.
- **À confirmer :**
  - **ajr**, **wali**, **hassanate** et **koufr** : courants chez certains, pas chez tous ;
  - **sihr** et **sirât** ;
  - **soubhânallah** : c'est l'expression qui est connue, pas le mot seul ;
  - **âkhira** ;
  - **chahâda**, **chahîd** et **hadîth**, dont le sens courant en français diffère de leur sens dans le Coran (profession de foi / témoignage, martyr / témoin, parole du Prophète / récit). Une note l'explique dans la fiche.
- **Autre option :** ne garder que la liste « sans hésitation ».

#### 15. Catégories corrigées pendant la vérification
- **Choix fait :** 9 mots supplémentaires passent en « mot outil » ou en « nom », ajoutés à `data/category_corrections.csv` :
  - أَجْمَع et جَمِيع « tous » ;
  - عَسَى « peut-être » ;
  - أَنَّى « comment, d'où » ;
  - كَيْف « comment » ;
  - ماذا « quoi » ;
  - أَحَد « quelqu'un » ;
  - ذُو « doté de » ;
  - شَيْطان « diable », qui passe de « nom propre » à « nom ».
- **Autre option :** les laisser dans leur catégorie grammaticale.

#### 16. Erreur dans Hamidullah (verset 6:24) : réglé, corrigée le 15/12/2026
- **Contexte :** dans la source (QuranEnc), la traduction de Hamidullah du verset 6:24 contient en fait le texte du verset 6:42. J'ai contrôlé les 4 traductions : c'est la seule erreur de ce genre.
- **Choix fait :**
  - on n'a pas le droit de modifier le texte : cette traduction est donc retirée de la base, avec une note (`data/source_errors.csv`) ;
  - l'appli affichera une autre traduction pour ce verset.
- **Décision de l'utilisateur (15/12/2026) :** corriger plutôt que retirer, puisque c'est une simple réparation d'erreur. Le bon texte vient de quran.com, qui diffuse la même édition (versets voisins identiques). Une espace manquante est aussi corrigée en 6:42. Tout est tracé dans `data/source_errors.csv`.
- **À faire par toi, si tu veux bien :** signaler l'erreur à QuranEnc (formulaire de contact du site). Message possible : « Dans la traduction française de Hamidullah (french_hameedullah), le verset 6:24 contient le texte du verset 6:42. »

#### 17. Phonétique : les terminaisons usuelles
- **Choix fait :**
  - ة après un â se lit « t » (salât, zakât, hayât), comme on l'écrit couramment en français ;
  - ـِيّ et ـُوّ en fin de mot deviennent « î » et « oû » (nabî, walî, ‘adoû) dans le style français seulement ; le style académique garde la forme exacte (nabiyy) ;
  - 51 tests passent.

#### 18. Thèmes : quelques classements discutables
- دُنْيا (ici-bas) et مَوْت (mort) sont rangés dans « Au-delà », par opposition à l'au-delà.
- Quelques verbes religieux ont un thème (« Foi et culte » : adorer, glorifier, se repentir, demander pardon). Les autres verbes n'en ont pas.
- **À confirmer :** ces deux règles.

#### 19. Rattachements à une racine douteux dans le corpus
- Les vérificateurs ont signalé quelques mots que le corpus range sous une racine discutable :
  - مَلَك « ange », rangé sous م ل ك, viendrait plutôt de ل أ ك ;
  - نَصْرانِيّ « chrétien » vient de Nazareth ;
  - مُغِيرَة (100:3) relèverait plutôt de غ و ر.
- **Choix fait :** on garde le classement du corpus, avec une note dans les données. À revoir si on veut les corriger.

### F. Choix de la phase 1 (validés le 16/12/2026)

#### 1. Quand un mot devient « Su »
- **Choix :** un mot est « Su » quand FSRS estime qu'on s'en souviendra encore dans 3 semaines (stabilité ≥ 21 jours, comme un mot « mûr » dans Anki). Avec les réglages standard de FSRS, ça arrive après la 2e révision réussie : le mot revient 1 jour, puis 7 jours, puis environ 32 jours après. La jauge de maîtrise montre le chemin vers ce seuil.
- **Autres options :** exiger aussi un nombre minimum de bonnes réponses (par exemple 3), ou un seuil plus long (1 mois).

#### 2. « Tu comprends X % des mots du Coran »
- **Choix :** on compte tous les mots déjà vus (en cours, sus, et « je le connais déjà »).
- **Autre option :** ne compter que les mots « Su ». Le chiffre monterait beaucoup plus lentement.

#### 3. La leçon « Les petits mots collés »
- **Choix :** une leçon à lire, proposée en haut de l'Accueil tant qu'elle n'est pas faite. Elle présente 9 préfixes (وَ, فَ, بِ, لِ, كَ, سَ, ال, أَ, يَا) et 7 pronoms collés, avec les explications de `data/word_parts.json`. Le bouton « J'ai compris » la marque comme faite. Les 11 pronoms qui comptent comme des mots (ـهُ, ـهُمْ, ـكُمْ…) passent en tête de la file des nouveaux mots, juste après les Mots gardés.
- **Autre option :** des exercices sur les préfixes. Prévu avec les jeux (phase 2) si on le veut.

#### 4. Le petit quiz des nouveaux mots
- **Choix :** 4 sens au choix. Les 3 mauvaises réponses sont des mots de même nature et de fréquence proche (rang ± 300), avec un sens différent. Seule la première réponse compte : un mot raté démarre avec une mémoire plus faible, mais revient quand même le lendemain.

#### 5. Les révisions de la séance se font dans un seul sens
- **Choix :** arabe → français, comme prévu au §6. Les deux sens arrivent avec le jeu Cartes (phase 2). Un « Pas su » remet la carte en fin de séance (« tout à l'heure ») ; elle revient ensuite le lendemain.

#### 6. Le verset d'exemple de chaque mot
- **Choix :** parmi les versets où le mot apparaît, celui dont la traduction de Hamidullah fait environ 90 caractères : assez court pour une carte, assez long pour ne pas être un bout de phrase sorti de son contexte. Calculé par le pipeline (`pipeline/build_database.py`, colonne `exemple`).

#### 7. La fiche ouverte depuis l'onglet Mots
- **Choix :** elle s'ouvre directement en plein écran (§7 : « sa fiche complète »). L'aperçu réduit, au-dessus de la barre, arrivera avec l'onglet Coran (phase 3), où il sert à garder le verset visible.
- Le bloc « Formes rencontrées » s'affiche si au moins un des deux modules (pluriels, formes des verbes) est activé.

#### 8. L'écran « Télécharger les sons » de l'onboarding
- **Choix :** il arrivera avec l'audio (phase 4). L'onboarding de la phase 1 a donc 5 questions au lieu de 6. Si l'alphabet n'est pas connu, l'onglet Alphabet est visible avec « Bientôt disponible », comme Jeux et Coran.

#### 9. Le rythme dans les réglages
- **Choix :** un curseur de 1 à 40 nouveaux mots par jour (la « valeur libre » du §11). L'onboarding garde 5, 10 ou 15.

#### 10. La durée estimée de la séance
- **Choix :** environ 8 secondes par révision et 40 secondes par nouveau mot (présentation + question du quiz). À ajuster quand on aura mesuré de vraies séances.

#### 11. Organisation technique
- **Dossier :** le projet Android est dans `appli/`, pas à la racine. À la racine, Gradle aurait utilisé le dossier `build/`, déjà pris par le pipeline (et `gradle clean` l'aurait vidé).
- **Base de données :** SQLite directement, sans la bibliothèque Room prévue au §15. La base de mots est en lecture seule et la progression n'a que 5 petites tables : Room ajoutait un générateur de code sans rien apporter. La progression est dans une base à part (`progression.db`), les réglages dans les préférences Android.
- **Police :** Kitab (licence OFL) pour tout l'arabe, mots et versets (Amiri Quran jusqu'au 17/12/2026). Le fichier est agrandi de 10 % (`unitsPerEm` 2048 → 1862) pour garder la taille de lettre d'Amiri Quran. Le fichier de police est dans le dépôt (`appli/app/src/main/res/font/`), avec sa licence dans `appli/licences/` : c'est une exception à la règle « données tierces dans `sources/` », parce que l'APK en a besoin pour se construire.
- **Base de mots dans l'APK :** la base du pipeline (23 Mo) est copiée dans l'APK à la construction, puis sur le téléphone au premier lancement (quelques secondes, avec « Préparation des mots… »). L'APK de test pèse 30 Mo. On pourra l'alléger plus tard (sens anglais, notes de traduction inutiles dans l'appli).
- **Icône provisoire :** un livre ouvert doré sur fond sombre, en attendant l'icône définitive.
- **Notifications :** l'autorisation n'est demandée que si l'utilisateur accepte le rappel.

## Audio : minutage et packs Mots / Alphabet (16/12/2026)

Détails et chiffres : `build/audio/RAPPORT.md` ; scripts : `pipeline/audio/`.

#### 12. Source du minutage mot par mot
- **Choix :** le minutage **par verset** de l'API publique de quran.com (récitation n° 7, Mishary Alafasy). Il est relatif aux fichiers MP3 d'un verset, et ces fichiers sont **identiques octet pour octet** à ceux d'EveryAyah (`Alafasy_128kbps`), que l'appli utilise déjà (§14). Couverture : 99,96 % des mots. Récitateur par défaut : Alafasy.
- **Autres options :** le minutage par sourate de quran.com (fichiers d'une sourate sans blanc, `download.quranicaudio.com/qdc/...`), aussi produit en réserve mais moins propre ; les segments de QUL (même origine, mais compte obligatoire) ; its3li (CC0, mais récitateur Al-Luhaidan seulement).
- Même source possible plus tard pour Husary, Minshawi et Abdul Basit (voir le rapport).

#### 13. Le choix de l'extrait de chaque mot (pack Mots)
- **Choix :** une occurrence où le mot est **seul** (sans morceau collé), de préférence **en fin de verset** ; sinon, on mesure 3 occurrences et on garde celle suivie d'une pause. Les extraits pris au milieu d'un verset (la majorité des mots outils) sont signalés dans `build/audio/mots_douteux.csv` pour une écoute. Les pronoms collés (ـهُ, ـكُمْ…) n'ont pas d'extrait : ils ne se prononcent jamais seuls.
- **Autre option :** préférer une fin de verset même avec l'article ال collé (ex. « an-nâs » plutôt que « nâs » coupé au milieu d'une phrase).

#### 14. Une seule voix pour tout l'alphabet
- **Choix :** les 84 sons viennent du **même élève** (Masykur), dont les prises sont toutes valides et parmi les meilleures. Une voix qui change à chaque lettre serait déroutante dans le tableau des lettres. `build/audio/alphabet_selection.csv` donne, pour chaque son, 2 autres prises à écouter si une ne plaît pas.
- **Autre option :** la meilleure prise de chaque son, quelle que soit la voix (`python pipeline/audio/pack_alphabet.py --par-son`).
- Bon à savoir : « alif » avec une voyelle est en fait la hamza (أَ إِ أُ).

#### 15. Mu'alim al-Qur'an : pas utilisé pour l'instant
- **Constat :** leurs conditions d'utilisation disent « Copyright © Mu'alim Al-Qur'an 2023, All rights reserved ». Le cahier des charges disait « aucune interdiction vue ». On a seulement listé leurs fichiers (`build/audio/mualim_fichiers.csv`), sans les télécharger.
- **Choix :** leur écrire pour demander l'accord avant de les utiliser (déjà prévu au §14).

#### 16. Format des sons
- **Choix :** MP3 mono 64 kb/s, 44,1 kHz, volume normalisé à -18 LUFS (MP3 plutôt qu'Opus : sûr sur Android 8). Nommage : `mots/{id du mot}.mp3`, `alphabet/{rang de la lettre 01–28}_{a|i|ou}.mp3`.
