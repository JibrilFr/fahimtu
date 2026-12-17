# Journal des modifications

La plus récente en haut. Chaque entrée dit ce qui a changé et pourquoi.

## 18/12/2026 — Changements visibles, qualité du code, version 0.5.0

- **Changements demandés par l'utilisateur** (PR #70, #72) : plus aucun son lancé tout seul (réglage « Lire les sons automatiquement », désactivé par défaut ; le jeu Écoute et les questions de syllabes gardent leur son) ; carte de nouvelle version tout en haut de l'Accueil, en rouge pastel ; notification silencieuse du téléchargement de la mise à jour ; bouton rond de téléchargement à gauche de l'engrenage ; astuce des petits mots proposée avant la première séance (« La faire maintenant / Plus tard / Jamais », « Plus tard » une seule fois) et tuile sobre dans l'onglet Mots ; recherche des listes (Coran, Mots) avec un bouton rond en verre dépoli qui se déploie.
- **Erreurs ignorées** relues (PR #73, #74) : journalisées ou corrigées ; 8 vrais problèmes corrigés (import et export de la sauvegarde, copie de la base, son illisible qui plantait, Wi-Fi uniquement, sauvegarde énorme, écran d'installation, réglage mal formé qui faisait planter l'appli).
- **Textes dans `strings.xml`** (PR #75) : 954 entrées dont 58 pluriels, textes identiques à l'écran ; un test signale tout nouveau texte écrit en dur.
- **ViewModels** (PR #76) pour la séance, l'onglet Mots, le Coran et les parties de jeu, avec 16 tests ; `docs/architecture.md`.
- **Tests d'interface** (PR #77) : premier lancement, séance, garder un mot, Coran ; 4/4, plusieurs fois de suite sur l'émulateur, aussi après les ViewModels.
- **Version 0.5.0** (versionCode 6) publiée.

## 17/12/2026 — Code en anglais et outils de qualité

L'utilisateur a demandé de passer le code en anglais et d'appliquer les règles de base d'un bon code (consignes mises à jour dans CLAUDE.md, règles 3 et 8).
- **Outils** (PR #61) : vérification GitHub à chaque PR et à chaque fusion (compilation, tests, Android Lint, ktlint, ruff, tests Python) ; Dependabot une fois par mois ; `docs/qualite.md`.
- **Guide des contributeurs** (PR #60) : `CONTRIBUTING.md`, formulaires d'issues et modèle de PR.
- **Pipeline Python en anglais** (PR #63) : `data/` remplace `donnees/`, scripts renommés (`build_database.py`…), 96 tests pytest ; base reconstruite identique à l'ancienne.
- **Appli en anglais**, en 4 lots (PR #64, #65, #66, #68) : paquets `data`, `review`, `reminder`, `ui/home`, `ui/session`, `ui/words`, `ui/games`, `ui/quran`, `ui/settings`… ; gros fichiers découpés (coque, fiche d'un mot, réglages, téléchargements…) ; plus aucune exception de mise en forme (baseline ktlint supprimée). Les valeurs enregistrées (base de progression, réglages, records, sauvegarde, état de navigation) sont conservées grâce à `storedName` : chaque lot a été testé en installant la nouvelle version par-dessus une vraie progression.
- Le rappel est reprogrammé dès la mise à jour de l'appli (`MY_PACKAGE_REPLACED`).
- Première mise à jour de Dependabot fusionnée (PR #62).

## 17/12/2026 — Versions 0.4.0 et 0.4.1

- **0.4.0** publiée avec les noms des lettres.
- **Liste des sourates** (PR #57) : le titre et la carte « Reprendre » défilent avec la liste ; la recherche reste collée en haut et s'affine quand on descend (56 → 44 dp), reprend sa taille quand on remonte. La liste s'ouvre en haut (et non plus sur la sourate en cours) pour que « Reprendre » soit visible.
- **Barre du bas compacte** : sur tous les écrans à onglets, elle devient une pilule plus petite (icônes seules) quand on fait défiler vers le bas, et redevient normale dès qu'on remonte un peu, en changeant d'onglet ou en touchant l'onglet actif. La capsule, le glisser, la pastille, la mini-pilule de « Garder », la pilule « Écouter » et la barre de lecture suivent.
- **Version de test** : plus aucune recherche de mise à jour (ni bouton, ni téléchargement) ; À propos dit « elle se met à jour à la main ».
- **0.4.1** publiée avec ces corrections.

## 17/12/2026 — Les noms des lettres

- **Recherche** des enregistrements des noms des 28 lettres (Commons, Wiktionnaire, Lingua Libre, Hugging Face, Kaggle, Mendeley, GitHub, sites de Qaida, synthèse vocale). Deux sources libres sérieuses : GCompris (GPL) et un enregistrement de Wikipédia arabe (GFDL). L'utilisateur a écouté les deux : GCompris dit « alifoun, bâ'oun… » (terminaison grammaticale), il a choisi **Wikipédia arabe (Ibraheem alex, GFDL)**.
- **Pack « noms-v1 »** publié dans `fahimtu-audio` : 28 MP3 découpés aux silences, normalisés, avec la licence GFDL et les crédits ; script `pipeline/audio/pack_noms.py`.
- **Dans l'appli** : le sélecteur de « Toutes les lettres » devient « Nom · a · i · ou » (Nom par défaut) ; dans les leçons, le nom de chaque lettre s'écoute ; le pack se télécharge avec le pack Alphabet ; crédits et licence ajoutés.
- Mu'alim al-Qur'an a aussi les 28 noms (voix de Qaida) : la demande d'autorisation les inclut.

## 17/12/2026 — Mises à jour dans l'appli, version 0.3.0

- **Vérification des mises à jour** (PR #53) : une fois par jour, au lancement, l'appli demande à l'API de GitHub la dernière Release (rien d'autre n'est envoyé) ; si elle est plus récente, une carte sur l'Accueil propose de la télécharger. L'APK est téléchargé dans le cache de l'appli, vérifié (taille, empreinte sha256 donnée par GitHub), puis l'installeur d'Android s'ouvre ; si on annule, « Installer » le relance sans retélécharger. Dans À propos : la version, l'interrupteur « Vérifier les mises à jour » (activé par défaut) et « Vérifier maintenant ». Rien d'automatique dans la version de test. Nouvelle permission `REQUEST_INSTALL_PACKAGES`.
- **Version 0.3.0** (versionCode 3) publiée : la première qui sait se mettre à jour toute seule. La 0.2.0 et la 0.1.0 doivent encore être mises à jour à la main vers la 0.3.0.

## 17/12/2026 — Sélecteur de l'onglet Mots, version 0.2.0

- **Sélecteur de l'onglet Mots** : « Tous les mots » devient « Tous » ; les trois choix gardent la même hauteur quand un libellé passe à la ligne ; toucher un choix affiche une infobulle qui explique ce qu'il montre (elle reste jusqu'au prochain toucher ou défilement). Nouveau composant `ui/composants/InfoBulle.kt`.
- **Version 0.2.0** (versionCode 2) : nouvelle Release publique avec tout ce qui a été fait depuis la 0.1.0. La base de mots utilisée est maintenant `base-v2` (Release du dépôt `fahimtu-audio`, variable `BASE_URL` mise à jour).
- APK de dev mis à disposition de l'utilisateur dans un brouillon de Release (visible par lui seul), le premier brouillon ayant été supprimé après installation.

## 17/12/2026 — Leçons plus claires, onglet Mots, pluriels et formes, lecteur du Coran

Retours de l'utilisateur, tous faits (PR #46 à #50) :
- **Alphabet** : carte de progression fine (« Leçon 4 sur 15 » + « Continuer »), 3 étapes repliables avec leur compte, leçons numérotées en liste avec un état clair (faite, à faire maintenant, à venir) ; plus de rond vide qui ressemblait à une case à cocher.
- **Astuce des petits mots collés** (ex-leçon des petits mots) : présentée comme une astuce **à voir une fois** (« Avant de commencer : les petits mots collés », ampoule, « À voir une fois · 3 min ») ; une seule carte sur l'Accueil jusqu'à ce qu'elle soit faite (appui long pour la valider, bouton « Je les connais déjà ») ; elle n'interrompt plus la première séance et ne revient plus le lendemain ; on la revoit depuis la fiche d'un mot et Ma progression.
- **Onglet Mots** : bandeau « N mots gardés depuis ta dernière visite · Voir » qui explique la pastille de l'onglet ; « Mots gardés (N) » dans le sélecteur ; une seule rangée de filtres qui défile (Statut, Nature, Thème, Tri) ; plus de carte de leçon.
- **Pluriels et formes des verbes** : présentés comme « Aller plus loin (facultatif) », au premier lancement et dans les Réglages, en disant ce que ça change (séances, jeux, fiche des mots) ; icônes plus parlantes.
- **Onglet Coran** : « Reprendre » avec « Lire » et « ▶ Écouter » ; une pilule « Écouter depuis le verset N » toujours visible quand on lit une sourate, qui devient la barre de lecture ; une seule position retenue, en lecture (verset visible 3 s) comme en écoute, la plus récente l'emporte ; le cadre du mot touché reste une demi-seconde après la fermeture de la fiche ; bouton lecture des en-têtes retiré (doublon).
- **Traductions** : plus d'espace à l'intérieur des parenthèses (38 versets), base reconstruite. À publier en `base-v2` avec la prochaine version (la Release `base-v1` date d'avant les apostrophes et les parenthèses).
- Vérification rapide à l'écran de l'Accueil, de l'onglet Mots, de l'Alphabet et du lecteur du Coran. APK de dev envoyé à l'utilisateur dans la conversation (son téléphone n'était pas joignable par adb).

## 17/12/2026 — Publication de la version 0.1.0

- Dépôt vérifié avant d'être rendu public (pas d'adresse personnelle ni de secret dans l'historique, pas de données tierces brutes ; un chemin local retiré du rapport d'audit), puis **rendu public**.
- Base de mots publiée en Release `base-v1` du dépôt `fahimtu-audio` ; variable `BASE_URL` du dépôt principal réglée.
- Clé de signature créée par l'utilisateur avec `appli/creer-cle-signature.ps1` (mot de passe choisi par lui, gardé dans son gestionnaire de mots de passe) ; secrets GitHub réglés.
- Construction sur GitHub Actions corrigée : `setup-android` remplacé par le SDK déjà présent (PR #43), `gradlew` rendu exécutable (PR #44).
- **Release v0.1.0** : APK signé (CN=Fahimtu), 13 Mo, `io.github.jibrilfr.fahimtu`, notes en français. Vérifié : signature valide, l'appli démarre sur l'émulateur.
- 70 branches de travail déjà fusionnées supprimées, comme prévu à la publication.
- Messages préparés : QUL (autorisation du mot à mot), QuranEnc (erreur 6:24 et typographie).

## 17/12/2026 — Fiche d'un mot réorganisée, police Kitab, petites finitions

- **Fiche d'un mot** (demande de l'utilisateur, inspirée de Muslimine) : en haut, une petite ligne « Al-Baqara · 2:2 · mot 2 » avec deux boutons ronds (signaler, écouter) ; le mot dans une carte grise, ses morceaux colorés dans le mot même (le mot est dessiné d'un seul bloc puis repeint par bandes, pour que les voyelles ne se détachent jamais), la phonétique, le sens dans le verset et le sens de base ; les morceaux en tuiles ; la carte « Forme de base » ; une barre fixe en bas (Garder, mot précédent, Mot suivant) ; puis une séparation « Détails » (comprendre le mot, sens selon le contexte, formes, racine, famille, versets, note).
- **Police arabe** : Kitab (OFL, Quran Academy et Khaled Hosny, faite pour le texte de Tanzil) remplace Amiri Quran : voyelles collées aux lettres, plus lisible en petit. Les polices des grandes applis (KFGQPC, QPC, Me Quran) ne sont pas redistribuables. Kitab est agrandie de 10 % pour garder la même taille de lettre.
- **Petites finitions** : le tri « vus récemment » tient compte de « Je le connais déjà » (nouvelle colonne `connu_le`, migration douce de la base de progression) ; apostrophes typographiques dans la base (reconstruite) et l'interface ; bouton son toujours dans un rond (composant `RondSon`, deux tailles).
- Contrôle rapide sur l'émulateur de la nouvelle fiche depuis le Coran. Nouvelle version installée sur le téléphone.

## 17/12/2026 — Icône de l'appli

Après plusieurs séries de maquettes (coufique, naskh, roqaa, le nom entier, la lettre seule), l'utilisateur a choisi **فهم** (« compréhension », même racine que Fahimtu) en **naskh**, police Amiri Bold, **or (#E2BE78) sur fond nuit (#0F1117)**, à une taille entre deux maquettes (76 px dans un carré de 132 px).
- Le mot est transformé en tracé vectoriel par `pipeline/logo_icone.py` (HarfBuzz pour l'assemblage des lettres, fontTools pour les contours) : l'icône ne dépend d'aucune police dans l'appli.
- Icône adaptative Android : fond, premier plan (`ic_launcher_premier_plan.xml`) et version monochrome pour les thèmes d'icônes (`ic_launcher_monochrome.xml`).
- La police Amiri Bold (OFL) est téléchargée dans `sources/polices/`, hors de Git ; elle est citée dans `CREDITS.md`.

## 16/12/2026 (soir) — Finitions : dernières remarques et nouvelles demandes

L'utilisateur a validé les choix n° 4 à 9 et demandé de corriger toutes les remarques restantes, plus quelques finitions (cahier des charges §16, « Décisions du 16/12/2026 au soir », PR #30). Quatre lots en parallèle puis deux vérifications sur l'émulateur :
- **Coran, fiche, son** (PR #31) : le son d'un mot s'arrête quand on quitte l'appli (la récitation continue) ; un seul toucher sur un autre mot ouvre sa fiche ; « Annuler » n'efface plus la note ; boutons de la fiche toujours au même endroit ; « Ma note » plus haut ; liste des sourates (légende, marges, nom arabe aligné).
- **Réglages et sons** (PR #32) : réglages en sous-pages (« Affichage et thème » avec l'effet de flou), mise en avant d'un réglage, « Pas de connexion » en mode avion, import vérifié d'abord, sourates commencées visibles, rappel autorisé en veille profonde.
- **Navigation** (PR #33) : retour prédictif d'Android (la fiche suit le geste), écrans qui se ferment avec l'animation inverse, changement d'onglet animé, nom « Mots » dans la mini-pilule, zone protégée autour de la barre du bas, retour au bon écran après une fermeture par Android, capsule lisible en clair ; ancien écran des sourates retiré.
- **Données et contenu** (PR #34) : « Allah (Dieu) », typographie des traductions et versets d'exemple mieux répartis (base reconstruite), petits mots collés sans long trait, précisions « gorge / appuyé » dans l'Alphabet, jeux préparés hors du fil principal. Nouveau choix à valider n° 4 (typographie des traductions de QuranEnc).
- **Vérifications 5 et 6** (PR #35, #36) : textes superposés pendant l'ouverture des écrans, légende des sourates, dialogues d'arrêt dans le même ordre, raccourci Pluriels qui revient à Jeux, touchers non bloqués pendant une fermeture, en-tête de sourate, aperçu de بِسْمِ, grille de l'Alphabet.
- Les 21 remarques mineures restantes de l'audit sont traitées (bilan mis à jour dans `docs/audit-ecrans.md`). Nouvelle version installée sur le téléphone.

## 16/12/2026 — Vérifications sur l'émulateur et bilan de l'audit

Quatre passages de vérification sur l'émulateur, l'un après l'autre, chacun corrigeant ce qu'il trouvait (PR #24, #25, #27, #28), et un bilan remarque par remarque de l'audit (PR #26).
- **Vérification 1** (barre, couleurs, Accueil, séance) : barre d'état illisible après un changement de mode, libellé « Mode » toujours sur « Auto ».
- **Vérification 2** (Mots, fiche, Jeux) : « Mot gardé » qui chevauchait la mini-pilule, textes coupés en grande police, coche dans le sélecteur de Mots.
- **Vérification 3** (fiche, Coran, Alphabet) : pause de la carte du verset, aperçu caché par la barre de lecture, « Revenir » à la même position, en-tête compact au verset 1, tuile soulevée en clair.
- **Vérification 4** (réglages, sons, premier lancement, restes) : **surlignage à deux niveaux dans le Coran** (décision de l'utilisateur : mots vus en clair, mots retenus en plus foncé, comme la double barre de l'Accueil) ; exemple arabe dans le bon ordre ; TalkBack sur les sourates ; suivi de la récitation suspendu pendant l'aperçu d'un mot ; toucher l'onglet actif remonte en haut ; confirmation avant de supprimer un pack ou une sourate.
- **Bilan de l'audit** (en tête de `docs/audit-ecrans.md`) : 261 remarques corrigées sur 302, 15 réglées par une décision ou sans objet, 5 à regarder à l'écran, 21 mineures restantes.
- Nouveaux choix à valider : n° 8 (seuil « retenu ») et n° 9 (confirmation avant suppression).
- Nouvelle version installée sur le téléphone de l'utilisateur, progression conservée.

## 16/12/2026 — Corrections de l'audit (8 lots)

Toutes les corrections prioritaires de `docs/audit-ecrans.md` et les décisions du 16/12/2026 (cahier des charges §16), en 8 lots faits en parallèle par des agents (chacun dans sa copie du dépôt), puis relus et fusionnés un par un. Les tests unitaires passent (32) et l'appli compile à chaque fusion.
- **Préparation** (PR #14) : « Ma liste » devient « Mots gardés » partout ; fonction d'accord au pluriel (`ui/Textes.kt`).
- **Mots** (PR #15) : la recherche ne fige plus l'appli (index préparé une fois, recherche hors du fil principal) ; « coeur » = « cœur » ; résultats mieux classés ; filtres visibles avec pastilles de couleur ; phonétique dans la liste ; en-tête fixe.
- **Jeux** (PR #16) : puce « Avec : Mes mots ▾ » et panneau ; jeux indisponibles grisés avec leur raison ; phonétique et son sous les choix arabes ; Cartes sans réponse visible ; « Arrêter la partie ? » ; chrono en pause en arrière-plan ; Paires corrigé.
- **Barre, thème, messages** (PR #17) : icônes ب et ع dessinées ; nom sous chaque icône (réglage pour le masquer) ; animation de « Garder » (mini-pilule, pastille à chiffre) ; messages au-dessus des barres ; barre d'état et démarrage en sombre ; cuivre pour la palette Or, tuiles visibles en clair, natures sans rouge ; lignes de réglage touchables en entier ; choix gardés entre onglets.
- **Séance, Accueil, progression** (PR #18) : pourcentage selon la jauge de maîtrise (`revision/Comprehension.kt`) et double barre vus / compris ; première séance mélangée ; leçon des petits mots qu'on peut passer ; carte « Apprends à lire l'arabe » ; réponses enregistrées tout de suite et « Arrêter la séance ? » ; double appui ignoré ; quiz plus exigeant.
- **Fiche** (PR #19) : clavier qui ne cache plus « Ma note » ; fiches de la famille empilées ; **977 notes nettoyées** de leurs remarques internes (`pipeline/notes.py`, base reconstruite) ; fiche opaque à 92 % ; état de récitation dans la fiche ; « Ouvrir dans le Coran » avec « Revenir » ; arabe isolé dans le français ; aides « ? ».
- **Coran** (PR #20) : récitation avec Media3 (notification, écran verrouillé, pause pendant un appel) ; verset et mot toujours visibles ; message immédiat hors connexion ; prononciation du mot dans le verset ; recherche de sourates tolérante ; vraie position de lecture gardée.
- **Alphabet** (PR #21) : leçon enregistrée dès le score ; validation à tout juste avec Recommencer / Revoir / Valider quand même ; « Je connais déjà ces lettres » ; appui long avec flou et menu ; prononciation selon le réglage ; carte « Signes en plus ».
- **Réglages, sons, premier lancement** (PR #22) : la croix arrête sans effacer, la corbeille demande confirmation ; Wi-Fi uniquement respecté (pause et reprise) ; tailles réelles de la récitation (1,2 à 2,7 Go) ; téléchargement qui continue appli quittée ; rappel honnête sur les notifications ; Alphabet dans « Mon apprentissage » ; crédits en français avec les sons cités.
- Nouveaux choix à valider : n° 4 à 7 dans `docs/choix-a-valider.md`. Cahier des charges : tailles mesurées de la récitation, écran « Sons hors ligne ».
- `.claude/worktrees/` ajouté au `.gitignore` (copies de travail des agents).

## 16/12/2026 — Décisions après l'audit

L'utilisateur a répondu aux 13 questions de l'audit (et à deux idées de plus). Tout est noté dans le cahier des charges (§16, « Décisions après l'audit », et §12 pour l'animation de « Garder ») :
- barre du bas avec le nom sous chaque icône (masquable) ; pourcentage selon la jauge de maîtrise, avec une double barre « vus / compris » ;
- « Mots gardés » remplace « Ma liste » partout dans le cahier ;
- couleur tertiaire de la palette Or : cuivre au lieu de bleu-vert ;
- leçons d'alphabet validées à 6/6, « Valider quand même », « Je connais déjà ces lettres » et appui long avec flou ;
- récitation comme une appli de musique : retirée de `docs/choix-a-valider.md`, puisque tranchée.
Aucun code modifié.

## 16/12/2026 — Audit de tous les écrans

À la demande de l'utilisateur, audit détaillé de l'appli, écran par écran (13 écrans). Pour chaque écran, un agent a lu tout le code, puis un autre l'a vérifié sur l'émulateur (mode sombre et clair, grande police). L'état de l'appli sur l'émulateur a été sauvegardé avant et remis après chaque vérification.
- Résultat dans `docs/audit-ecrans.md` : notes par écran, 302 remarques (2 bloquantes, 52 importantes, 104 moyennes, 144 mineures), 35 corrections prioritaires dédoublonnées, et 13 questions pour l'utilisateur avec une recommandation chacune.
- Aucun code modifié : les corrections viendront dans les étapes suivantes.

## 17/12/2026 — Ergonomie, deuxième passe

Retours de l'utilisateur après essai, tous faits :
- **Jeux** : d'abord « quels mots ? » en trois choix expliqués (Mes mots : déjà vus ; Mots gardés : avec le marque-page, même pas appris ; Tous les mots : y compris ceux pas encore appris), puis un filtre en option (palier, nature, thème) qui s'applique au choix. Plus de mots inconnus glissés dans « Mes mots ». Quand il n'y a pas assez de mots : un message clair avec « Faire une séance » ou « Jouer avec tous les mots ».
- **Listes en tuiles espacées** (comme les réglages du Pixel) : chaque ligne est une tuile séparée par un fin espace, grands coins aux deux bouts. Réglages, Sons hors ligne, Ma progression, prochains nouveaux mots (lignes aussi un peu moins hautes), liste des sourates. Un contrôle sous une ligne (curseur, choix) reste dans la même tuile.
- **Choix en liste à coche** à la place des boutons radio : tuiles espacées, la tuile choisie a une coche et la couleur d'accent ; ouverte en panneau depuis le bas (palette, traduction, récitateur), et dans les Jeux.
- **Verre dépoli plus visible** : la teinte posée sur le flou est plus légère (barre, barre de lecture, fiche).
- **Accueil comme la maquette** : grande carte « Tu comprends X % » (chiffre en très grand, pastille « N mots sus »), puis la grosse pilule « Séance du jour / Révision du jour » avec son bouton lecture rond.
- **Carte de mot comme la maquette** (révision, présentation des nouveaux mots, jeu Cartes) : statut et marque-page en haut, le mot en très grand, le sens, la prononciation avec le bouton son, le verset d'exemple, « Je le connais déjà » ; en bas les deux gros boutons Pas su / Su collés (avec « Revient dans… » en révision seulement). Plus de nombre d'occurrences ni de racine sur les cartes : ils sont sur la fiche.
- **La leçon « Les petits mots collés »** n'est plus une carte sur l'Accueil : elle ouvre la toute première séance (et reste accessible depuis l'onglet Mots).
- **Icônes** : toute l'appli passe aux icônes « arrondies » ; barre du bas avec les dessins de la maquette (maison, manette, livre ouvert avec sa reliure), une bulle avec « ع » pour Mots, la lettre « ب » pour Alphabet.
- **Barre du bas** : elle tient toujours dans l'écran avec 5 onglets (les marges se resserrent si besoin) ; la capsule est « pressée » : le bord avant va plus vite que l'arrière, elle s'étire un peu pendant le trajet.
- **Coran** : l'onglet s'ouvre sur la liste des sourates, avec en haut « Reprendre : sourate, verset » ; une sourate s'ouvre avec une flèche de retour vers la liste (le bouton retour du téléphone aussi).
- **Pack son manquant** : le message a un bouton « Ouvrir » qui mène à Sons hors ligne et fait clignoter le bon pack ; la tuile Écoute y mène aussi.

## 17/12/2026 — Ergonomie : retours sur le téléphone et revue de chaque écran

Après l'essai sur le téléphone, puis une analyse de chaque écran (à quoi il sert, ce qui gêne), tout ce qui suit est fait :
- **Bug « télécharge le pack Mots » alors qu'il est là** : il venait des 10 pronoms collés (ـكَ « toi »…), qui n'ont pas d'enregistrement. Ils n'ont plus de bouton son ; le message ne parle du pack que s'il manque vraiment.
- **Un seul bouton son, partout** (`ui/composants/BoutonSon.kt`) : un rond sur fond d'accent transparent, à côté de la prononciation (fiche, présentation, dos des cartes en séance et dans le jeu Cartes, correction des jeux) ; la pastille « Écouter » dans l'aperçu depuis le Coran. Le mot se joue tout seul quand la réponse apparaît.
- **Alphabet** : le nom des lettres tient dans sa case (interligne réduit) ; moins de vide autour de la grande lettre des leçons.
- **Réglages réorganisés en 5 groupes** : Mon apprentissage (objectif, rythme 5/10/15/Autre…, modules, rappel), Affichage, Coran et sons (traduction, récitateur, Sons hors ligne), Mes données, À propos, puis « Avancé » (onglet Alphabet, flou).
- **Sons hors ligne** (ex-Téléchargements) : options en haut, packs, puis la récitation avec le choix du récitateur sur place ; 3 sourates et « Afficher les 114 sourates ».
- **Coran** : barre de lecture flottante au-dessus des onglets pendant la récitation (sourate, verset, pause, arrêt ; la toucher ramène au verset) ; en-tête compact qui reste en haut quand on défile ; « Sourate suivante » en fin de sourate ; liste des sourates avec le nom arabe et une marque sur celles téléchargées.
- **Accueil** : la séance du jour en premier ; bilan « Aujourd'hui : 12 revus · 10 appris » ; les prochains mots ne dévoilent plus leur sens ; indicateur pendant le téléchargement des sons.
- **Séance** : compteur « Révision 3 / 18 » ; « Je le connais déjà » et « Garder » en liens discrets ; « Voir le mot dans son verset » ; à la fin, les mots ratés (chacun ouvre sa fiche) et « Continuer : N nouveaux mots » tant que l'objectif du jour n'est pas atteint.
- **Ma progression** : les mots appris semaine par semaine (8 semaines), la série, les mots les plus difficiles.
- **Mots** : plus de doublon « Ma liste », la leçon en lien discret, un tri (fréquence, alphabétique, vus récemment).
- **Fiche** : « Signaler une erreur » en haut à droite ; pas de second « Garder » dans l'aperçu ; les versets s'ouvrent dans le Coran et s'écoutent.
- **Jeux** : le choix des mots dans un panneau en sections, une durée par jeu, les jeux indisponibles en bas ; « 3, 2, 1 » avant le Sprint ; une vibration sur bonne et mauvaise réponse.
- **Leçon des petits mots collés** : 5 questions à la fin.
- **Barre du bas** : icônes plus claires pour Jeux (manette) et Alphabet (ABC). Onboarding : un exemple de phonétique.
- **Données** : `donnees/sourates.csv` a maintenant le nom arabe de chaque sourate (source : quran.com) ; colonne `sourate.nom_arabe` dans la base.

## 16/12/2026 — Fin de nuit : sons publiés, mots qui s'allument avec tous les récitateurs

- **Pack Mots v1 publié** dans [fahimtu-audio](https://github.com/JibrilFr/fahimtu-audio/releases/tag/mots-v1) (1 946 extraits, 25,8 Mo) ; `packs.json` à jour (Alphabet + Mots, tailles et empreintes).
- **Minutage mot par mot des 4 récitateurs** : `pipeline/audio/minutage_autres.py` récupère celui d'Al-Husary, Al-Minshawi et Abdul Basit (même source, fichiers EveryAyah identiques) ; la base de l'appli contient maintenant les 4 (table `minutage_verset`). Al-Husary passe en 64 kb/s, le fichier qui correspond au minutage.
- Testé sur l'émulateur : téléchargement du pack Mots depuis GitHub, jeu Écoute, récitation avec le verset et le mot récités surlignés, position de lecture retenue.
- Finitions : curseur du rythme continu, le mot récité se joue au dos des cartes et à la présentation, récitation écran éteint, tailles des packs à jour.
- `docs/choix-a-valider.md` : ne garde que 4 choix qui demandent ton avis, plus 3 choses à faire (écouter, envoyer un message). Les choix de la phase 1 sont archivés dans le cahier des charges (annexe F).
- Message de demande d'autorisation pour Mu'alim al-Qur'an : `docs/messages/mualim-alquran.md` (leur site est « all rights reserved » : rien n'est utilisé avant leur accord).

## 16/12/2026 — Audio : minutage d'Alafasy, packs Mots et Alphabet

- **Nouveau dossier `pipeline/audio/`** (`minutage.py`, `pack_mots.py`, `pack_alphabet.py`, `commun_audio.py`, `README.md`) : préparation de l'audio, relançable. Rien dans `appli/`.
- **Minutage mot par mot** de Mishary Alafasy depuis l'API publique de quran.com (récitation 7, par verset) : il vaut pour les fichiers EveryAyah `Alafasy_128kbps`, identiques octet pour octet. 99,96 % des mots couverts. Produit `build/audio/minutage_alafasy.json` (et, en réserve, le minutage par sourate).
- **Pack Mots** : 1 946 extraits sur 1 956 mots (les 10 pronoms collés n'ont pas d'extrait), 25 Mo, découpés dans 2 698 versets téléchargés dans `sources/audio/alafasy/versets/` (0,9 Go). Listes à écouter : `build/audio/mots_douteux.csv`.
- **Pack Alphabet** : 84 sons d'une même voix, choisis automatiquement parmi les ~8 900 prises du dataset Hugging Face (AFL-3.0), 0,5 Mo. À valider à l'oreille : `build/audio/alphabet_selection.csv`.
- **Mu'alim al-Qur'an** : leurs conditions disent « All rights reserved » ; fichiers seulement listés, rien téléchargé.
- Rapport complet : `build/audio/RAPPORT.md`. Le seul choix qui demande un avis (minutage de quran.com) est dans `docs/choix-a-valider.md` ; les autres choix techniques sont expliqués dans le rapport.

## 16/12/2026 — Relecture du code et corrections

Une relecture indépendante (assistant sans mon contexte) a relevé 20 problèmes ; tous corrigés :
- **Grave : importer une progression pouvait faire planter l'appli à chaque lancement** (la taille de l'arabe, 1.0, relue comme un entier). Corrigé, et la lecture du réglage est maintenant tolérante.
- **Récitation** : plus de double lecture en tapant vite, plus de fausse erreur en touchant le bouton pendant le chargement, plus d'attente sans fin si le verset suivant ne se charge pas ; **bouton Arrêter**, arrêt en changeant de sourate, le son d'un mot met la récitation en pause.
- **Coran** : la position de lecture était écrasée au retour sur l'onglet (liste créée avant le chargement des versets). Corrigé.
- **Jeux** : jouer avec « Les mots du palier 80 % » marquait des mots jamais vus comme appris ; seuls les mots de Ma liste comptent maintenant comme première rencontre. Un jeu ne valide plus la journée (le rappel sonnait pas alors que des révisions restaient). Questions tirées une fois par partie ; Sprint protégé contre une liste vide.
- **Séance** : une carte « Pas su » qui revient se présente face cachée ; un mot raté puis su dans la séance revient le lendemain ; « Encore 5 mots » suit la même file que la séance (leçon des petits mots comprise).
- **Rappel** : jamais deux fois le même jour, même si l'heure change le soir.
- **FSRS** : la difficulté revient vers la valeur de référence non bornée (comme les implémentations officielles ; effet minime).
- **Téléchargements** : annuler n'affiche plus d'erreur ; supprimer une sourate pendant « tout télécharger » la saute vraiment ; supprimer un pack pendant son installation ne le fait plus revenir ; la liste des sourates téléchargées est calculée hors du fil principal.
- **Rotation de l'écran** (ou changement clair/sombre) : la navigation n'est plus remise à zéro.
- **Fiche** : au mot suivant du verset, le contenu et le défilement repartent du haut.

## 16/12/2026 — Phase 7 : publication préparée (rien n'est publié)

- **README** réécrit (ce que fait l'appli, comment la construire) et **CREDITS.md** complété : sons (EveryAyah et les récitateurs, dataset de l'alphabet), minutage de quran.com, police Amiri, Haze, Compose, FSRS.
- **GitHub Actions** (`.github/workflows/apk.yml`) : construit et teste l'APK, le signe si la clé est fournie, et le publie dans les Releases **seulement quand on pousse une étiquette `v…`** (ou à la main). Aucune étiquette n'a été poussée.
- **Signature** : `appli/app/build.gradle.kts` lit la clé dans des variables d'environnement (jamais dans Git). Pas de clé créée.
- **Version finale vérifiée** : l'APK optimisé pèse 10 Mo (30 Mo pour la version de test) ; installé sur l'émulateur, il fonctionne (onboarding, séance).

## 16/12/2026 — Phase 5 : les modules Pluriels et Formes des verbes

- Quand un module est activé, **la présentation d'un nouveau mot et le dos des cartes montrent ses formes réellement présentes dans le Coran** : les 2 pluriels les plus fréquents d'un nom, les 3 formes les plus fréquentes d'un verbe, avec une étiquette lisible (« présent, ils », « passé, nous (passif) ») et leur nombre d'occurrences.
- La fiche (« Formes rencontrées ») utilise les mêmes étiquettes.
- Les jeux Pluriels et Formes (phase 2) se débloquent avec leur module.
- Test unitaire des étiquettes.

## 16/12/2026 — Phases 4 et 6 : l'audio dans l'appli, l'onglet Alphabet

- **Dépôt public des sons créé : [JibrilFr/fahimtu-audio](https://github.com/JibrilFr/fahimtu-audio)** (README, `packs.json` qui liste les packs avec leur taille et leur empreinte). **Pack Alphabet v1 publié** (84 sons, 494 Ko), à valider à l'oreille.
- **Téléchargements** (Réglages → Téléchargements) :
  - packs Alphabet et Mots : taille, télécharger / supprimer, barre d'avancement, mise à jour proposée quand `packs.json` annonce une version plus récente, empreinte SHA-256 vérifiée ;
  - récitation hors ligne, sourate par sourate ou « Toute la récitation », directement depuis EveryAyah ;
  - option « Wi-Fi uniquement » (activée par défaut), espace utilisé.
- **Récitateur au choix** dans les Réglages : Alafasy (par défaut, les mots s'allument), Al-Husary, Al-Minshawi, Abdul Basit. Lecture du fichier téléchargé s'il existe, sinon en ligne.
- **Onboarding** : nouvelle dernière étape « Télécharger les sons pour le hors ligne ? » (Oui / Plus tard).
- **Bouton Écouter** sur la fiche d'un mot ; sans pack, une icône de téléchargement mène aux Téléchargements. Le jeu Écoute s'active quand le pack Mots est là.
- **Onglet Alphabet** (phase 6) :
  - « Leçons » : 13 familles de formes (ا ; ب ت ث ; ج ح خ ; …), chacune avec le son de chaque lettre en a / i / ou, ses 4 formes, une astuce de prononciation, puis 6 exercices (entendre et choisir la syllabe, lire une syllabe) ; puis « Voyelles et signes » (voyelles courtes et longues, soukoun, shadda, tanwin) ; puis « Lire de vrais mots » (10 mots du palier 80 % à lire) ;
  - « Toutes les lettres » : la grille des 28 lettres de droite à gauche, sélecteur a · i · ou, la case s'allume et joue le son ;
  - à la fin : « Bravo, tu sais lire ! » et « Masquer l'onglet ».
- Corrigé : l'appli plantait au téléchargement (autorisation de lire l'état du réseau manquante).

## 16/12/2026 — Phase 3 : l'onglet Coran

- **Lecture par sourate**, verset par verset, la traduction choisie dessous (Hamidullah par défaut) ; un bouton cache les traductions. Basmala en tête des sourates (sauf 1 et 9).
- **Chaque mot se touche** : sa fiche s'ouvre en **aperçu** (moitié basse de l'écran, le verset reste visible) ; on tire vers le haut pour la fiche complète, vers le bas pour fermer.
  - En haut de la fiche : le mot tel qu'il est écrit, **coloré par morceaux** (préfixes, mot de base, suffixes), son **sens dans ce verset** (mot à mot QUL), la référence, Garder et Écouter ;
  - « Le mot dans ce verset » : une phrase par morceau (explications de `donnees/morceaux.json`), lien vers la leçon ;
  - **mot précédent / mot suivant** sans fermer la fiche (on lit le verset mot par mot, et on passe au verset suivant).
- **Mots connus surlignés** (interrupteur « surligner »), « Tu comprends X % des mots » pour la sourate.
- **Liste des 114 sourates** : recherche (nom, sens, numéro), % compris, dernière lue.
- **L'appli rouvre là où on s'était arrêté** (sourate et verset).
- **Récitation** (en ligne pour l'instant) : sourate entière, ou depuis le menu du numéro de verset (écouter ce verset, lire depuis ici, copier). Le verset suivant est préparé pendant que l'actuel est récité ; le verset récité est surligné et l'écran le suit. Avec Alafasy, chaque mot s'allume quand il est prononcé (minutage mot par mot).
- **Pipeline** : table `minutage_verset` (minutage Alafasy, préparé par `pipeline/audio/minutage.py`), ajoutée à la base si le fichier existe.
- Permission Internet ajoutée (récitation en ligne, téléchargements).

## 16/12/2026 — Phase 2 : les jeux

- **Onglet Jeux** : « Avec : Mes mots ▾ » (Mes mots, Ma liste, paliers 80/90/95 %, une nature, un thème), 10 ou 20 questions, une tuile par jeu. Un jeu indisponible est grisé avec sa raison (pack son absent, module désactivé). Il faut au moins 5 mots.
- **Jeux** :
  - **Cartes** : une carte sur deux dans l'autre sens (français → arabe), Su / Pas su ;
  - **Quiz** : 4 choix, en alternance arabe → français, français → arabe, phonétique → sens ;
  - **Paires** : relier 5 mots à leur sens, par manches de 5, chronométré (record = meilleur temps) ;
  - **Sprint** : 60 secondes de vrai ou faux (record = meilleur score) ;
  - **Mot en contexte** : un vrai verset avec le mot surligné, la traduction apparaît avec la correction ;
  - **Racines** : retrouver la racine d'un mot parmi 4 (lettres + sens) ;
  - **Pluriels** et **Formes** (modules) : on montre une forme réellement présente dans le Coran, on retrouve le mot de base ; la correction donne l'étiquette (« présent, ils ») ;
  - **Écoute** : prêt, attend le pack son (phase 4).
- **Fin de partie** : score, « Nouveau record ! », mots ratés (chacun ouvre sa fiche), Rejouer.
- **Effet sur la révision** : seuls les ratés comptent ; un mot raté revient au plus tard le lendemain. Un mot gardé joué avant d'être appris compte comme sa première rencontre.

## 16/12/2026 — Retours sur la phase 1

Après le premier essai sur le téléphone :
- **Onboarding** : chaque réponse passe directement à l'étape suivante, rien n'est coché d'avance, plus de bouton « Continuer ». Étiquette « Recommandé » sur 80 % et 10 mots par jour (et sur la phonétique si l'alphabet n'est pas connu). Les modules gardent leurs cases à cocher et le bouton « C'est parti ».
- **Fiche d'un mot** : on la tire vers le bas depuis n'importe où (le contenu remonte d'abord tout en haut). Elle ne se ferme qu'au-delà de la moitié de l'écran, ou lancée fort après un bon quart ; sinon elle remonte.
- **Barre du bas** :
  - la taille de chaque onglet est calculée d'avance : la capsule va directement à sa place et à sa taille finales, sans rebond ;
  - comme la barre « Liquid Glass » d'iOS, on glisse le doigt sur la barre : la capsule se soulève, suit le doigt (petite vibration à chaque onglet) et ouvre l'onglet où on la lâche.
- **Rappel** : choix « Automatique | Heure fixe ». En automatique, l'heure prévue est affichée ; en heure fixe, on touche l'heure pour la changer (OK / Annuler).
- **Fenêtres de choix** (palette, traduction) : toute la ligne est cliquable.

## 16/12/2026 — Phase 1 : le socle de l'appli

- **Projet Android créé dans `appli/`** : Kotlin, Jetpack Compose, Material 3 Expressive (BOM 2026.12.00, Material 3 1.5.0), Haze 2.2 pour le verre dépoli, Gradle 9.9.4, AGP 9.5.3, compilé pour Android 17.2, minimum Android 8.
  - Identifiant `io.github.jibrilfr.fahimtu` ; la version installée depuis le PC est `…fahimtu.dev`, nommée « Fahimtu (dev) ».
  - La base du pipeline est copiée dans l'APK à la construction (tâche Gradle `copierBaseMots`), puis sur le téléphone au premier lancement.
  - Police Amiri Quran (OFL) ajoutée au dépôt, avec sa licence dans `appli/licences/`.
- **Écrans faits :**
  - onboarding (bienvenue, alphabet, phonétique, objectif, rythme, modules) ;
  - barre flottante en pilule de verre, avec la pastille qui glisse et le « +1 » sur Mots après « Garder » ;
  - Accueil : progression avec l'indicateur ondulé, séance du jour, prochains nouveaux mots, première leçon ;
  - séance : cartes de révision qui se retournent (Su / Pas su), nouveaux mots présentés par 5 puis petit quiz, écran de fin, proposition du rappel ;
  - Mots : recherche (arabe sans voyelles, français, phonétique), Mes mots / Ma liste / Tous les mots, compteurs, filtres nature et thème ;
  - fiche d'un mot dans un panneau en verre avec poignée : sens selon le contexte, formes, racine, famille, versets avec le mot surligné, note personnelle, signaler une erreur ;
  - leçon « Les petits mots collés », liste des versets d'un mot, Ma progression ;
  - Réglages complets (sauf récitateur et téléchargements, qui viennent avec l'audio), export / import de la progression, crédits et licences ;
  - Jeux, Coran et Alphabet : écran « Bientôt disponible ».
- **Révision : FSRS-6** (`revision/Fsrs.kt`), avec la journée qui finit à 4 h. Rappel quotidien à heure automatique (médiane des séances) ou fixe.
- **Tests :** 8 tests unitaires (FSRS, file des nouveaux mots, série, recherche). Testé sur l'émulateur (Android 17) et installé sur le téléphone de l'utilisateur (Samsung, Android 17) par débogage sans fil.
- **Pipeline :** nouvelle table `occurrence` (toutes les places de chaque mot, y compris les pronoms collés) et colonne `lemme.exemple` (verset d'exemple de chaque mot).
- **Choix faits en autonomie** : 11 points dans `docs/choix-a-valider.md`.
- Bon à savoir : le PATH de Windows contient une entrée avec un guillemet en trop (`C:\Program Files\PowerToys\bin"`), qui empêche Gradle de lancer les tests. On lance Gradle avec un PATH nettoyé (voir `CLAUDE.md`).

## 16/12/2026 — Questions de la phase 1

- **Décisions prises avec l'utilisateur pour la phase 1** (cahier des charges, §16) : FSRS, tests sur son téléphone et sur l'émulateur avec un point à chaque gros écran, onglets Jeux et Coran visibles avec « Bientôt disponible », Hamidullah sous les versets d'exemple en attendant, identifiant `io.github.jibrilfr.fahimtu`, APK pour l'ami reporté à la phase 7.
- **Nouvelle façon d'enregistrer le travail :** une branche et une pull request par étape, fusionnée par Claude, sans supprimer la branche.
- Décisions ouvertes (§18) mises à jour : FSRS décidé, Hamidullah par défaut en attendant.

## 16/12/2026 — Vérification de tous les mots

- **Tous les mots du Coran ont un sens vérifié : 4 805 mots de base et 1 651 racines.**
  - 60 nouveaux lots (`donnees/sens/lot_10.json` à `lot_69.json`), traités par 60 assistants en parallèle (workflow).
  - Lots 10 à 37 : les mots jusqu'au palier 95 %, avec un dossier complet.
  - Lots 38 à 69 : les mots rares, avec un dossier allégé ; tous les versets sont fournis quand le mot apparaît 3 fois ou moins.
  - Une partie des lots avait été bloquée par la limite d'utilisation : relancés en reprise, sans refaire les lots terminés.
- **Résultat :**
  - 4 714 mots en confiance haute, 90 moyenne, 1 basse (وَطْء, en 73:6, sens précis discuté par les commentateurs, expliqué en note) ;
  - **1 252 formes de base corrigées** (verbes au présent ou au féminin, voyelles finales, pluriels…) ;
  - 32 catégories corrigées ;
  - 673 cas délicats, notés dans le champ `note` des entrées.
- **Consignes de vérification** complétées : champ `forme_de_base` et règle pour les mots rares.
- **Outils** :
  - `verification.py` : nouvelle commande `preparer_reste` ; la fusion contrôle maintenant les formes de base et applique la règle « pas de déjà connu sur les noms propres » ;
  - `construire.py` : la base utilise la forme de base corrigée.
- **Noms propres harmonisés** (47 changements) : orthographe usuelle sans accents (Haroun, Yaqoub, Ishaq, Kaaba…).
- Base reconstruite : `build/fahimtu.sqlite`, 23 Mo.

## 15/12/2026 — Choix validés, dépôt renommé

- L'utilisateur valide tous les choix de la phase 0. Ils passent dans le cahier des charges (annexe E), et `docs/choix-a-valider.md` est vidé.
- Dépôt GitHub renommé : **https://github.com/JibrilFr/fahimtu** (toujours privé). L'ancienne adresse redirige vers la nouvelle.
- Lancement de la vérification de **tous les mots restants** (au-delà du palier 80 %), à la demande de l'utilisateur, avec de nombreux assistants en parallèle.

## 15/12/2026 — Nom de l'appli et correction de Hamidullah

- **Nom choisi par l'utilisateur : Fahimtu** (فَهِمْتُ, « j'ai compris »).
  - Titre mis à jour dans le cahier des charges, `README.md` et `CLAUDE.md`.
  - La base s'appelle désormais `build/fahimtu.sqlite`.
- **Adresse e-mail du projet**, créée par l'utilisateur : fahimtu.rule960@passmail.com. Elle sert aux signalements d'erreurs (cahier des charges, §7) et figure dans la table `meta` de la base.
- **Hamidullah, verset 6:24 : corrigé** au lieu d'être retiré, à la demande de l'utilisateur.
  - Le bon texte vient de l'API publique de quran.com (traduction n° 31). Avant de l'utiliser, j'ai vérifié qu'il s'agit de la même édition : les versets 6:22, 6:23, 6:25 et 6:42 sont identiques aux nôtres.
  - L'espace manquante du verset 6:42 (« peut-êtresupplieront-ils ») est aussi corrigée.
  - Les deux corrections et leur provenance sont dans `donnees/erreurs_sources.csv`, et mentionnées dans `CREDITS.md`.
- `docs/choix-a-valider.md` : les choix de la phase 0 sont considérés comme validés, selon la règle « silence = accord » de l'utilisateur. Les n° 14 et 16 sont réglés.

## 15/12/2026 — Précisions après la phase 0

- Cahier des charges, §7 : la mention « déjà connu en français » est une aide pour retenir le mot. Elle ne le retire pas du parcours ; seul le bouton « Je le connais déjà » le fait, à l'initiative de l'utilisateur.
- Noms d'appli proposés à l'utilisateur. Nombre de dépôts GitHub portant chaque nom, vérifié avec `gh search repos` : tafham 0, qalamot 0, kalimatic 0, yafham 1, fahimtu 3, lafdh 3, jidhr 7, kalimaty 8.

## 15/12/2026 — Phase 0 : pipeline de données

**Dépôt**
- Dépôt Git local et dépôt GitHub **privé** créé : https://github.com/JibrilFr/coran-mots (nom provisoire, renommé fahimtu ensuite). Commits signés avec l'adresse anonyme de GitHub.
- Ajout de `README.md`, `CREDITS.md` (sources et licences) et `pipeline/README.md`.

**Téléchargements** (`pipeline/telecharger.py`, moins de 30 Mo, rangés dans `sources/`, ignoré par Git) :
- morphologie mustafa0x ;
- Tanzil (texte othmanien) ;
- QuranEnc : Hamidullah, Maach, Montada, Al-Mukhtasar ;
- Kazimirski (texte numérisé des 2 tomes) ;
- index « kz » de l'Arabic Almanac ;
- Wiktionnaire : 321 pages de racines, dont 318 avec un sens.

Un manifeste garde l'adresse, la date et l'empreinte SHA-256 de chaque fichier.

**Scripts du pipeline**
- `commun.py` : lecture des sources.
- `lexique.py` : mots de base, fréquences, couverture, catégories, formes, mots à mots regroupés.
- `phonetique.py` : générateur et 51 tests.
- `racines.py` : page de Kazimirski par racine et sens du Wiktionnaire.
- `verification.py` : dossiers de vérification, fusion et contrôle automatique.
- `construire.py` : base SQLite de l'appli et rapport de contrôle.

**Données que nous avons rédigées** (`donnees/`)
- `morceaux.json` : 24 préfixes, 19 entrées de suffixes, 10 marques de forme.
- `categories_corrections.csv` : 27 corrections (18 au départ, 9 venues des vérificateurs).
- `sourates.csv` : noms des 114 sourates en français.
- `formes_de_base.csv` : formes de base corrigées pour 15 verbes.
- `erreurs_sources.csv` : erreur constatée dans une source (Hamidullah 6:24).
- `sens/lot_01…09.json` : sens vérifiés par lot.
- `sens/corrections.json` : pronoms, homographes, 2 mots entrés dans le palier.
- `sens_verifies.json` : la fusion de tous ces fichiers.

**Changements de méthode**
- Pronoms collés regroupés par personne, pronoms isolés séparés et 7 homographes séparés par racine. Les paliers deviennent **451, 1 074 et 1 956 mots** (avant : 464, 1 089, 1 972). Cahier des charges, README et écran de bienvenue mis à jour : §3, §5, §13, annexe A.
- Catégorie d'un mot = catégorie majoritaire sur ses occurrences : يَوْم redevient un nom.
- Contrôles de Kazimirski : l'index de l'Almanac tombe sur la bonne page, à une page près, pour 79 % des 317 racines dont le Wiktionnaire donne la page, et à 3 pages près pour 93 %. Feuillet du scan = page imprimée + 10, sur les 2 tomes.

**Vérification des sens du palier 80 %**
- 9 lots, traités en parallèle par 9 assistants qui suivent `pipeline/consignes_verification.md`.
- Ces 9 lots couvrent les 443 premiers mots du comptage d'avant ; `corrections.json` complète avec les clés créées par les corrections.
- Résultat : 457 mots vérifiés, dont **les 451 du palier 80 %**, tous en confiance « haute ».
  - 20 mots ont été vérifiés par recherche ciblée (Kazimirski).
  - 68 mots ont plusieurs sens selon le contexte.
- 258 racines ont un sens vérifié. Les 162 autres racines ont pour l'instant seulement le sens du Wiktionnaire, non vérifié.
- Harmonisation entre les lots :
  - orthographe usuelle des noms propres ;
  - pas de « déjà connu en français » sur les noms propres.
- Phonétique : « t » après â (salât), « î » pour ـِيّ (nabî), et la variante d'écriture d'Allah reconnue.

**Base de l'appli** (`build/coran-mots.sqlite`, 21 Mo, non versionnée) :
- 77 429 mots du Coran, 6 236 versets, 4 traductions, 4 805 mots de base, 1 651 racines ;
- découpage de chaque mot en morceaux expliqués : 52 036 morceaux reconnus, 2 sans explication ;
- rapport de contrôle dans `build/rapport.json`.

**Contrôles des sources :**
- seule erreur trouvée dans les 4 traductions : Hamidullah 6:24 (texte du verset 6:42) ;
- les autres textes identiques correspondent à de vrais versets répétés, ou à des traductions libres de Maach.

**Cahier des charges** : tâches de phase 0 cochées au §17, chiffres recalculés au §3 et en annexe A.

**Choix faits en autonomie** : voir `docs/choix-a-valider.md`.

## 15/12/2026 — Phase 0 : mise en place du dépôt

- Création de la structure du projet : `docs/`, `pipeline/`, `donnees/`, `sources/` (ignoré par Git), `build/` (ignoré par Git).
- `CAHIER_DES_CHARGES.md` déplacé dans `docs/`, comme décidé avec l'utilisateur.
- Ajout de `CLAUDE.md` (consignes lues automatiquement par Claude Code), `AGENTS.md` (renvoi vers les mêmes consignes pour les autres outils), `docs/journal.md` (ce fichier), `docs/choix-a-valider.md`, `.gitignore`.
- Ajout de `LICENSE` : GPL-3.0, choisie par l'utilisateur (compatible avec les données GPL du Quranic Arabic Corpus).
- Mots à mots QUL français et anglais téléchargés par l'utilisateur après création de son compte, rangés dans `sources/qul/`. Empreintes MD5 vérifiées, identiques à celles affichées par QUL.

## 15/12/2026 — Avant la phase 0 (résumé de la journée)

- Cahier des charges rédigé, puis complété au fil des décisions : design, fonctionnement de chaque onglet (tour en QCM), « Ma liste » et « Garder », notation à 2 boutons, palettes Or / Émeraude / Couleurs du téléphone, sources des sens des racines.
- Maquette interactive publiée (Accueil, carte de révision, Coran, en 3 palettes) : https://claude.ai/artifact/3JG7bNk81xSokfdEJwvnXP
- Installés sur le PC avec winget : Android Studio 2026.2.3 et GitHub CLI 2.106.1. SDK Android mis à jour par l'assistant d'Android Studio, GitHub CLI connecté au compte de l'utilisateur.
- Script d'exploration `recherche/couverture.py` (courbes de couverture du Coran).
