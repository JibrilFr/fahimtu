# Audit de tous les écrans (16/12/2026)

## Bilan des corrections (16/12/2026, soir)

Après les 8 lots de corrections et les 2 vérifications, chacune des 302 remarques a été revue dans le code actuel (`main`, plus la branche `verification-3` pas encore fusionnée), sans émulateur. Son signe est ajouté en tête de la remarque, dans « Détails écran par écran » :

- ✔️ **corrigée** : on a vu dans le code ce qui règle le problème ;
- ✖️ **pas corrigée** : le problème est toujours là ;
- ↪️ **remplacée par une décision** du cahier des charges (§16, §12), appliquée dans le code, ou **sans objet** (remarque non reproduite qui ne demandait rien) ;
- ❔ **à vérifier à l'écran** : impossible de trancher en lisant le code.

| Écran | ✔️ | ✖️ | ↪️ | ❔ | Total |
|---|---|---|---|---|---|
| Coque (barre du bas, thème, messages) | 13 | 8 | 2 | 0 | 23 |
| Premier lancement | 10 | 0 | 0 | 0 | 10 |
| Accueil et Ma progression | 13 | 1 | 2 | 1 | 17 |
| Séance du jour | 18 | 3 | 1 | 1 | 23 |
| Jeux : écran de choix | 19 | 0 | 2 | 0 | 21 |
| Jeux : les parties | 22 | 1 | 2 | 0 | 25 |
| Mots : la liste | 22 | 2 | 0 | 0 | 24 |
| Fiche d'un mot | 24 | 6 | 1 | 2 | 33 |
| Coran : liste des sourates | 15 | 4 | 1 | 1 | 21 |
| Coran : lecture d'une sourate | 28 | 2 | 2 | 0 | 32 |
| Alphabet | 22 | 0 | 2 | 0 | 24 |
| Réglages | 24 | 1 | 0 | 0 | 25 |
| Sons hors ligne | 23 | 1 | 0 | 0 | 24 |
| **Total** | **253** | **29** | **15** | **5** | **302** |

Les 2 bloquants et les 52 importants sont tous réglés. Il reste 29 remarques : 3 moyennes et 26 mineures.

Les ↪️ « décision » : les icônes de la barre (nom sous chaque icône), le « +1 » de l'onglet Mots (pastille à chiffre et mini-pilule), « Tu comprends X % » (jauge de maîtrise et double barre), « Mots gardés » au lieu de « Ma liste », les choix en arabe des jeux (phonétique et son sous chaque choix) et la validation des leçons d'alphabet (6/6 et « Valider quand même »).

### Ce qui reste (✖️)

Par écran, du plus gênant au moins gênant.

**Coque (barre du bas, thème, messages)**
- [Mineur] Toucher l'onglet où l'on est déjà ne fait rien ; il devrait ramener en haut de la page (ou à la liste des sourates).
- [Mineur] Le message « Le pack son n'est pas téléchargé » a toujours un bouton « Ouvrir », trop vague ; il devrait dire « Télécharger ».
- [Mineur] Si Android ferme l'appli en arrière-plan, on revient sur l'Accueil au lieu de l'écran où l'on était.
- [Mineur] En mode clair, surtout en Or, la capsule de l'onglet choisi reste pâle, et son icône n'est pas dans la couleur principale.
- [Mineur] Les icônes non choisies de la barre peuvent rester peu lisibles quand une zone colorée passe dessous (teinte de la barre inchangée).
- [Mineur] Les écrans plein écran (séance, réglages…) disparaissent encore d'un coup quand on les ferme.
- [Mineur] Chaque « Garder » écrit encore dans la base pendant que l'écran se dessine (risque de petits à-coups).
- [Mineur] Du code inutilisé reste dans la navigation (ancien écran « Bientôt disponible », anciennes icônes).

**Accueil et Ma progression**
- [Mineur] Dans Ma progression, toucher « Sus » ou « En cours » ne fait toujours rien ; ça devrait ouvrir la liste de ces mots (le compte des mots « difficiles », lui, est corrigé).

**Séance du jour**
- [Mineur] Le bouton pour écouter le mot sur la carte est toujours petit (36 dp) ; il faudrait au moins 48 dp.
- [Mineur] Les traductions des versets d'exemple ont encore des espaces avant les points, des guillemets pas fermés, et parfois le même verset pour plusieurs mots.
- [Mineur] Dans la leçon des petits mots collés, les voyelles des petits morceaux arabes flottent encore, et le morceau reste collé à son explication.

**Jeux : les parties**
- [Mineur] Les questions sont encore préparées au moment où l'écran s'affiche : petit à-coup possible au début d'une partie sur un vieux téléphone.

**Mots : la liste**
- [Mineur] Avec le lecteur d'écran (TalkBack), une ligne de mot est lue en morceaux au lieu d'une seule phrase (« qalb, cœur, 132 fois, en cours »).
- [Mineur] Le tri « vus récemment » ne départage pas les mots vus le même jour (il ne connaît que le jour, pas l'heure).

**Fiche d'un mot**
- [Moyen] Fiche ouverte depuis le Coran : l'explication du pluriel irrégulier montre encore l'exemple arabe à l'envers (« قَلْب → قُلُوب »).
- [Mineur] Si on écrit une note puis qu'on touche « Annuler » après « Je le connais déjà », la note tapée entre-temps est effacée (la note ne s'écrit plus à chaque lettre, ça c'est réglé).
- [Mineur] Les boutons (Garder, Je le connais déjà, Écouter) ne sont pas au même endroit selon qu'on vient du Coran ou de la liste des mots.
- [Mineur] « Ma note » est toujours tout en bas de la fiche, après les versets.
- [Mineur] Les petits mots collés (comme « ـهُ ») s'affichent encore avec un trait de liaison et des voyelles qui flottent.
- [Mineur] Le bouton son à côté de la prononciation reste petit (36 dp) et n'est pas annoncé comme un bouton à TalkBack.

**Coran : liste des sourates**
- [Moyen] Avec TalkBack, chaque sourate est lue en plusieurs morceaux au lieu d'une phrase claire (« Al-Baqara, sourate 2, 286 versets… »).
- [Mineur] La petite icône « téléchargée » n'est expliquée nulle part à l'écran, et elle apparaît avec un léger retard.
- [Mineur] Les tuiles de sourates ont des marges intérieures un peu plus serrées que les autres tuiles de l'appli.
- [Mineur] L'ancienne liste des sourates en plein écran est toujours dans le code, sans servir.

**Coran : lecture d'une sourate**
- [Moyen] « Surligner les mots que je connais » allume encore tout mot vu une seule fois, même raté ; le pourcentage, lui, suit bien la maîtrise.
- [Mineur] Quand la fiche d'un mot est ouverte, toucher un autre mot du verset ferme seulement la fiche : il faut toucher une seconde fois.

**Réglages**
- [Mineur] Le rappel peut arriver en retard quand le téléphone est en veille profonde.

**Sons hors ligne**
- [Mineur] Si on quitte « Sons hors ligne » juste après y être arrivé par un message « pack manquant », la ligne du pack clignotera encore à la visite suivante.

### À vérifier à l'écran (❔)

- **Accueil** [Mineur] : avec une très grande police et « 100 % », le grand chiffre déborde-t-il ?
- **Séance** [Mineur] : le message du bas n'est plus violet, mais cache-t-il encore le bas de la carte pendant 4 secondes ?
- **Fiche** [Mineur] : le bloc « Racine » a-t-il encore un grand vide, et le sens est-il bien aligné avec les lettres ?
- **Fiche** [Mineur] : en mode clair, les tuiles de la famille paraissent-elles encore grises et froides sur le fond crème ?
- **Sourates** [Mineur] : le nom arabe est-il maintenant à la même hauteur que le nom français ?

## Comment l'audit a été fait

Pour cet audit, l'appli a été découpée en 13 parties : la « coque » (barre du bas, thème, messages), le premier lancement, l'Accueil, la séance, le choix des jeux, les parties de jeu, la liste des mots, la fiche d'un mot, la liste des sourates, la lecture du Coran, l'Alphabet, les Réglages et les Sons hors ligne. Pour chaque partie, un agent a lu le code en détail. Un second agent a ensuite tout vérifié sur l'émulateur : en clair et en sombre, avec les palettes Émeraude et Or, avec une grande police (130 %, parfois 180 %), en paysage, sans réseau. Il a pris des captures d'écran et noté ce qui se confirme ou non.

Chaque problème porte un statut :

- ✅ vu sur l'émulateur ;
- 📄 vu dans le code seulement (pas pu être provoqué à l'écran) ;
- ➖ non reproduit (signalé par la lecture du code, mais pas vu à l'écran). Ceux-là ne sont pas dans les listes prioritaires.

Les captures d'écran sont dans le dossier temporaire `C:/Users/Jibril/AppData/Local/Temp/claude/s/234106303518/scratchpad/audit/captures/`. Ce dossier peut être vidé au prochain redémarrage. Les rapports bruts (JSON) sont dans `.../scratchpad/audit/rapports.json`.

Dans la suite, les chemins de fichiers partent de `appli/app/src/main/java/io/github/jibrilfr/fahimtu/` (par exemple `ui/Barre.kt:84`, ou `donnees/Recherche.kt:22` pour la recherche). Seule exception : « `donnees/` (dossier de données) » désigne le dossier `donnees/` à la racine du dépôt.

## En bref

L'appli tient debout : tous les parcours principaux marchent de bout en bout (séance, jeux, fiche, lecture du Coran, réglages), et l'esprit « réglages Pixel » se reconnaît partout, surtout en mode sombre. Deux problèmes bloquent vraiment : la recherche de l'onglet Mots fige l'appli (Android a affiché « Fahimtu ne répond pas »), et l'icône de l'onglet Alphabet ne s'affiche pas du tout. Viennent ensuite des pertes de données sans prévenir : la récitation téléchargée effacée par un simple « Arrêter », une séance ou une leçon perdue au premier geste retour, des sons téléchargés en 4G/5G malgré « Wi-Fi uniquement ». En mode clair, les tuiles se confondent presque avec le fond sur tous les écrans, et les messages du bas sont violets, hors de la palette. Pour un débutant qui ne lit pas l'arabe, il manque souvent la phonétique (liste des mots, mot touché dans le Coran) et des explications simples (le « % », « palier », « racine »).

Au total : 302 remarques sur les 13 écrans (2 bloquantes, 52 importantes, 104 moyennes, 144 mineures). Beaucoup se répètent d'un écran à l'autre : une fois regroupées, il reste 35 corrections prioritaires.

| Écran | Note globale /10 | Bloquant | Important | Moyen | Mineur | Total |
|---|---|---|---|---|---|---|
| Coque (barre du bas, thème, messages) | 6 | 0 | 2 | 9 | 12 | 23 |
| Premier lancement | 7 | 0 | 3 | 3 | 4 | 10 |
| Accueil et Ma progression | 6,5 | 0 | 3 | 6 | 8 | 17 |
| Séance du jour | 6,5 | 0 | 2 | 7 | 14 | 23 |
| Jeux : écran de choix | 5,5 | 0 | 5 | 9 | 7 | 21 |
| Jeux : les parties | 6 | 0 | 3 | 11 | 11 | 25 |
| Mots : la liste | 5 | 1 | 3 | 8 | 12 | 24 |
| Fiche d'un mot | 6 | 0 | 5 | 9 | 19 | 33 |
| Coran : liste des sourates | 6 | 0 | 3 | 7 | 11 | 21 |
| Coran : lecture d'une sourate | 6 | 0 | 9 | 7 | 16 | 32 |
| Alphabet | 6 | 1 | 2 | 11 | 10 | 24 |
| Réglages | 6,5 | 0 | 5 | 10 | 10 | 25 |
| Sons hors ligne | 4,5 | 0 | 7 | 7 | 10 | 24 |
| **Moyenne / total** | **6** | **2** | **52** | **104** | **144** | **302** |

## À corriger en priorité

Problèmes bloquants et importants, regroupés quand c'est le même défaut sur plusieurs écrans, du plus grave au moins grave.

### Bloquants

1. **La recherche des mots fige l'appli.** ✅ Chaque lettre tapée bloque l'écran 1 à 5 secondes ; en tapant « paradis », Android a affiché « Fahimtu ne répond pas » et des lettres ont été perdues. Le tri « alphabétique » fige aussi l'écran 2 secondes. *Écran :* Mots. *Ce qu'on va faire :* préparer les mots une seule fois au démarrage et faire la recherche en arrière-plan, avec un petit délai après la frappe.
2. **L'icône de l'onglet Alphabet (la lettre ب) est invisible.** ✅ On voit une case vide dans la barre du bas, et le débutant croit que l'onglet promis au premier lancement n'existe pas. La lettre ع de l'icône Mots est aussi mal placée et disparaît avec une grande police. *Écrans :* coque, premier lancement, Alphabet, Réglages. *Ce qu'on va faire :* dessiner ces deux icônes comme de vraies images, comme la maison ou la manette.

### Importants

3. **« Arrêter » et « Tout supprimer » effacent la récitation sans prévenir.** ✅ La croix qui sert à arrêter un téléchargement efface aussi toutes les sourates déjà téléchargées ; la corbeille efface tout d'un seul toucher, sans confirmation. *Écran :* Sons hors ligne. *Ce qu'on va faire :* la croix arrête seulement ; la corbeille demande « Supprimer les 114 sourates ? ».
4. **« Wi-Fi uniquement » n'est pas respecté.** ✅ Au premier lancement, « Oui, télécharger » passe en données mobiles. Dans Sons hors ligne, si le Wi-Fi coupe en route, le téléchargement continue en 5G (140 Mo de plus en 20 s). *Écrans :* premier lancement, Sons hors ligne. *Ce qu'on va faire :* vérifier le Wi-Fi avant chaque fichier, mettre en pause sinon, et attendre le Wi-Fi au premier lancement.
5. **Quitter en cours de route fait tout perdre, sans rien demander.** ✅ Un geste retour en plein quiz de séance perd les 5 nouveaux mots du groupe ; dans un jeu, les réponses déjà données ne comptent pas ; dans une leçon d'alphabet, on recommence à la question 1. *Écrans :* séance (important), jeux et Alphabet (moyen). *Ce qu'on va faire :* enregistrer chaque réponse tout de suite, et demander « Arrêter ? » quand il y a quelque chose à perdre.
6. **Séance : un double appui saute un mot ou montre la réponse.** ✅ Deux appuis rapides sur « Suivant » sautent un mot qui sera pourtant demandé au quiz ; deux appuis sur « Su » retournent la carte suivante avant qu'on ait réfléchi. *Ce qu'on va faire :* ignorer les appuis pendant le passage d'une carte à l'autre.
7. **Alphabet : une leçon réussie n'est pas enregistrée si on sort par « retour ».** ✅ 6/6, puis retour : la leçon reste « À faire ». *Ce qu'on va faire :* enregistrer la leçon dès l'arrivée sur l'écran de score.
8. **Jeu Cartes : la réponse de la carte suivante s'affiche pendant l'animation.** ✅ On voit le sens du nouveau mot avant la question, avec le verset du mot précédent. *Ce qu'on va faire :* remettre chaque carte à zéro (face cachée) quand on passe à la suivante.
9. **Jeu Cartes : « Je le connais déjà » peut faire l'inverse.** 📄 Sur un mot déjà connu, ce lien le remet dans le parcours. *Ce qu'on va faire :* cacher le lien quand le mot est déjà connu.
10. **La récitation continue quand on quitte l'appli, sans aucun moyen de l'arrêter.** ✅ Pas de notification, pas de pause pendant un appel, et le son passe sur le haut-parleur si on débranche le casque. *Écran :* lecture du Coran. *Ce qu'on va faire :* une vraie lecture « comme une appli de musique », avec notification Pause / Arrêter.
11. **Les messages du bas et la barre de lecture sont mal placés.** ✅ Sous une fiche de mot, la barre de lecture et le message « Annuler » sont cachés : on ne peut ni arrêter un verset lancé depuis la fiche, ni annuler « Je le connais ». Ailleurs, les messages se posent par-dessus la barre de lecture et cachent Pause et Arrêter. *Écrans :* fiche (important), coque, lecture du Coran, séance, jeux. *Ce qu'on va faire :* placer les messages juste au-dessus des barres du bas, toujours devant la fiche, et montrer l'état de lecture dans la fiche.
12. **Le haut de l'écran est mal géré.** ✅ En mode sombre, l'heure et la batterie sont presque invisibles (gris sur noir), et l'écran de démarrage clignote en clair. Quand on fait défiler l'Accueil, le texte passe sous l'heure, sans fond. *Écrans :* tous (barre d'état), Accueil (défilement ; aussi Jeux et Mots en mineur). *Ce qu'on va faire :* régler la couleur des icônes du haut selon le thème de l'appli, appliquer le mode sombre dès le démarrage, et poser un léger fond sous l'heure.
13. **Coran : ce qu'on écoute ou ce qu'on touche sort de l'écran.** ✅ Le verset récité passe sous la barre de lecture ou sous l'en-tête ; le mot touché passe sous la fiche, il n'est pas marqué, et « Mot suivant » n'est pas visible puis change de place à chaque mot. *Écrans :* lecture du Coran, fiche (moyen). *Ce qu'on va faire :* faire défiler pour garder le verset et le mot dans la partie visible, entourer le mot ouvert, fixer la place de « Mot suivant ».
14. **Coran : chargement invisible et erreur hors connexion très lente.** ✅ Pendant le chargement, le bouton Lecture devient un rond vide ; sans réseau, on attend 40 secondes de silence avant le message d'erreur. *Ce qu'on va faire :* rendre le chargement visible et vérifier la connexion avant de lancer la récitation.
15. **Coran : pas de prononciation pour le mot touché.** ✅ La fiche montre le mot du verset et son sens, mais pas comment il se prononce. *Ce qu'on va faire :* afficher la phonétique du mot tel qu'il est dans le verset.
16. **Coran : en-tête de sourate trop chargé.** ✅ Avec une grande police, le titre se coupe au milieu du mot (« Al-Moumtaha / na ») ; même à taille normale, tout descend d'une ligne quand on lance la lecture. *Ce qu'on va faire :* titre sur une ligne, sous-titre dessous, et retirer le bouton Arrêter en double.
17. **Sons hors ligne : après une erreur ou une annulation, impossible de retélécharger une sourate.** ✅ Une erreur réseau casse la ligne (le nom s'écrit une lettre par ligne et le bouton disparaît) ; une sourate annulée ne réagit plus, même avec un autre récitateur, jusqu'au redémarrage. *Ce qu'on va faire :* message court sous le nom, bouton « Réessayer » toujours visible, et corriger le blocage.
18. **Sons hors ligne : taille de la récitation annoncée deux fois trop basse.** ✅ « Environ 700 Mo » annoncés, environ 1,3 à 1,5 Go en réalité. *Ce qu'on va faire :* mesurer la vraie taille de chaque récitateur et vérifier la place libre avant de lancer.
19. **Sons hors ligne : rien ne dit « installé ».** ✅ Seule l'icône corbeille indique qu'un son est déjà sur le téléphone. *Ce qu'on va faire :* écrire « Sur ton téléphone · 26 Mo » ou « À télécharger ».
20. **Réglages : le rappel paraît actif alors qu'il ne marchera pas.** ✅ Sans permission de notifications, l'interrupteur reste allumé ; si la permission est refusée, le rallumer ne fait rien, sans message. *Ce qu'on va faire :* le dire clairement et proposer « Ouvrir les réglages » du téléphone.
21. **Premier lancement : bouton « Commencer » invisible en paysage.** ✅ *Ce qu'on va faire :* fixer le bouton en bas de l'écran, comme « Continuer ».
22. **Grande police et petits écrans : textes coupés.** ✅ Pilule « Séance du jour » rognée (Accueil), boutons « Automatiq » coupés (Réglages), mot « questions » écrit lettre par lettre à la verticale et bouton sur deux lignes (Jeux), « Tous les » coupé (Mots, moyen). *Ce qu'on va faire :* hauteurs souples, libellés plus courts, éléments empilés quand la place manque.
23. **Mots : « coeur » et « oeil » introuvables.** ✅ La base écrit « cœur » ; en tapant « coeur », rien ne sort. *Ce qu'on va faire :* traiter « œ » comme « oe » dans la recherche.
24. **Sourates : la recherche est peu fiable.** ✅ « al baqara », « yusuf », « nur », « ya sin »… ne donnent rien, et les premiers résultats restent cachés au-dessus de l'écran. *Ce qu'on va faire :* recherche plus tolérante (espaces, orthographes courantes) et remonter la liste en haut à chaque recherche.
25. **Sourates : le « % » n'est expliqué nulle part.** ✅ 114 fois « 0 % » au début, sans qu'on sache que c'est la part des mots connus. *Ce qu'on va faire :* une phrase d'explication, et cacher le chiffre tant qu'aucun mot n'est appris.
26. **Ma progression : la tuile « Ma liste » ouvre « Mes mots ».** ✅ *Ce qu'on va faire :* ouvrir l'onglet Mots directement sur « Ma liste ».
27. **Fiche : le clavier cache « Ma note ».** ✅ On tape à l'aveugle. *Ce qu'on va faire :* faire remonter le champ au-dessus du clavier.
28. **Fiche : fermer une fiche de la famille ferme aussi la première.** ✅ Glisser vers le bas ferme les deux, et le retour ramène la première tout en haut. *Ce qu'on va faire :* ne fermer que la fiche du dessus, et garder la position.
29. **Fiche : des notes de travail internes s'affichent.** ✅ Exemple : « Le lemme porte l'étiquette « قول|ا »… ». *Ce qu'on va faire :* séparer les notes internes des astuces dans `donnees/`, et bloquer ce jargon au moment de construire la base.
30. **Jeux : la tuile Écoute reste sur « à télécharger » après le téléchargement.** ✅ Il faut changer d'onglet pour la débloquer. *Ce qu'on va faire :* la mettre à jour dès la fin du téléchargement.
31. **Jeux : des jeux qui ne réagissent pas ou s'ouvrent vides quand il manque des mots.** ✅ Avec 0 mot, les 9 tuiles ont l'air actives mais ne font rien (sans doute le « Mes mots ne marche pas » que tu avais vu) ; Racines et Pluriels s'ouvrent sur un écran vide. *Écrans :* choix des jeux (important), parties (moyen). *Ce qu'on va faire :* griser nettement les jeux indisponibles avec la raison (« Il te faut 5 mots avec une racine »), et proposer « Jouer avec tous les mots ».
32. **Jeux (QCM) : les choix sautent après la réponse.** ✅ Toute la liste descend d'un coup ; avec un long verset, les choix passent sous le bouton « Continuer ». *Ce qu'on va faire :* réserver la place de la correction dès le départ, ou la mettre sous les choix.
33. **Alphabet : des signes jamais enseignés.** ✅ Le premier mot à lire finit par ة, jamais expliqué ; la page des voyelles montre des signes (hamza, alif muet) non présentés. *Ce qu'on va faire :* ajouter une carte « Signes en plus », et d'ici là, éviter ces signes dans les exemples.
34. **Crédits : la licence Tanzil s'affiche brute.** ✅ 40 lignes d'anglais avec des « # » et des « ==== ». *Ce qu'on va faire :* un résumé en français d'une ligne, avec un lien vers le texte complet.
35. **Interrupteurs : seule la petite pastille réagit, et TalkBack ne sait pas ce qu'elle règle.** ✅ Toucher le titre de la ligne ne fait rien. *Écrans :* Réglages (important), Sons hors ligne (moyen), Alphabet (mineur). *Ce qu'on va faire :* rendre toute la ligne touchable, comme sur les Pixel.

## Ensuite

Les problèmes moyens, regroupés par thème (doublons fusionnés). Les numéros de ligne sont dans la partie « Détails ».

### Bugs (15)

- **Les choix sont oubliés en changeant d'onglet** ✅ : filtres, tri et position de Mots ; choix des mots et nombre de questions dans Jeux (et « Leçons / Toutes les lettres » dans Alphabet, mineur). Correction unique dans `ui/Appli.kt`.
- **Plantage sans explication si la préparation des mots échoue** 📄 (par exemple stockage plein au premier lancement) : afficher un message et un bouton « Réessayer ».
- **Séance : deux compteurs qui ne collent pas** ✅ (« Nouveaux mots 1 / 10 » sur le 2e mot, barre qui recule).
- **Séance : « Annuler » après « Je le connais déjà » ne remet pas le mot dans la séance** ✅.
- **Sprint (et sans doute Paires) : le chrono tourne quand on quitte l'appli** ✅ ; une partie a même fini en arrière-plan.
- **Paires : deux cases peuvent porter le même sens** 📄.
- **Record de Paires faussé** 📄 : une partie de 10 bat toujours une partie de 20.
- **Mots : message « liste vide » faux quand c'est un filtre qui vide la liste** ✅.
- **Recherche trop large** ✅ : « dieu » ramène surtout des « miséricordieux » (Mots) ; « anges » trouve « Les Rangés » (Sourates, mineur).
- **Mots : le tri « fréquence » trie par date d'ajout dans Ma liste** 📄.
- **Fiche : en passant en paysage, la fiche ouverte depuis le Coran disparaît** ✅.
- **Rappel : la notification ouvre une deuxième copie de l'appli** 📄.
- **Sons hors ligne : l'état d'un téléchargement peut se perdre** 📄 quand plusieurs se font en même temps.
- **Sons hors ligne : un long téléchargement s'arrête si on quitte l'appli** 📄 (pas de notification « Fahimtu télécharge… »).
- **Sons hors ligne : un fichier coupé en route peut être compté comme bon** 📄.

### Ergonomie (25)

- **Barre du bas : les icônes changent de place selon l'onglet actif** ✅ ; on se trompe d'onglet (voir « Questions pour toi »).
- **Le bas des listes reste caché sous la barre de lecture** pendant une récitation ✅ (marge du bas fixe).
- **Le « +1 » sur l'onglet Mots ne se voit jamais** ✅ (voir « Questions pour toi »).
- **Quiz de la séance trop facile** ✅ : les mauvaises réponses sont d'une autre famille ou très rares, on devine par élimination.
- **Première séance : longue leçon des « petits mots collés », sans transition ni moyen de la passer** ✅ ; validée même à 2/5.
- **Première séance entièrement muette** ✅ : les 10 premiers mots sont des pronoms collés sans enregistrement.
- **Accueil : « Prochains nouveaux mots » illisible pour un débutant** ✅ : arabe seul, sans phonétique, numéros inutiles, mots rares en tête.
- **Accueil : rien n'indique que la carte de progression se touche** ✅.
- **Jeux : écran de choix trop chargé** ✅ : pas de titres (« Avec quels mots ? », « Choisis un jeu »), et le bloc de réglages pousse les jeux hors de l'écran.
- **Jeux : « Tous les mots » tire surtout des mots très rares** 📄.
- **Jeux : « Quel mot arabe veut dire cela ? »** ✅ : quatre choix en arabe seul, une loterie pour qui ne lit pas l'arabe (voir « Questions pour toi »).
- **Sprint : le flash vert ou rouge colore la question suivante** ✅, et le rouge écrase tout.
- **Jeux et séance : le bouton s'appelle « Bien joué ! » au lieu de « Suivant »** ✅, et une erreur n'est pas expliquée par un texte.
- **Paires : commencer par un sens français ne fait rien** ✅, sans le dire.
- **Mots : filtres Nature et Thème cachés au bout d'une rangée coupée** ✅.
- **Mots : la phonétique n'apparaît pas dans la liste** ✅.
- **Mots : la recherche disparaît dès qu'on fait défiler** ✅ une liste de 4 805 mots.
- **Fiche : toucher un verset ferme la fiche sans retour possible** ✅.
- **Fiche : « Je le connais » / « Déjà connu » ambigu** ✅ : on ne voit pas que c'est un bouton qui annule.
- **Sourates : une recherche sans résultat laisse un écran vide** ✅, sans message.
- **Sourates : ouvrir une sourate par erreur efface la vraie position de lecture** ✅.
- **Coran : rien n'indique que les mots et les numéros de versets se touchent** ✅.
- **Flèches « Mot précédent / Mot suivant » à l'envers du sens de lecture arabe** ✅ (Coran ; fiche en mineur).
- **Alphabet : une leçon est marquée « Faite » même à 2/6** ✅, sans proposer de recommencer.
- **Sons hors ligne : pas d'avancement global pour « Toute la récitation »** ✅ (plus d'une heure sans savoir où on en est).

### Design (7)

- **Sourates : l'en-tête fixe prend un quart de l'écran** ✅ ; avec le clavier, il reste 4 sourates visibles.
- **Coran : le numéro de verset est placé n'importe où** ✅ (collé au dernier mot, seul sur une ligne, ou invisible).
- **Alphabet : aperçus arabes minuscules dans les tuiles des étapes 2 et 3** ✅, avec « … » au mauvais endroit.
- **Alphabet : trois haut-parleurs identiques sous ba, bi, bou** ✅ : on ne sait pas lequel joue quoi.
- **Réglages : avec une grande police, le texte touche l'interrupteur** ✅ (composant partagé `Ligne`).
- **Réglages : quand le flou est coupé, la fiche laisse voir l'écran de derrière, net** ✅ : moins lisible au lieu de plus simple.
- **Sons hors ligne : la liste des 114 sourates casse le style des groupes arrondis** ✅, sans bouton pour la replier.

### Couleurs (2, mais sur presque tous les écrans)

- **Les tuiles se confondent avec le fond en mode clair** ✅ (contraste mesuré 1,05:1) : premier lancement, Accueil, séance, jeux, sourates, Alphabet, Réglages, Sons hors ligne. L'effet « tuiles espacées façon Pixel » disparaît en clair. Correction unique dans `ui/theme/Theme.kt` : un fond un peu plus soutenu et des tuiles presque blanches.
- **Les messages du bas sont violets, hors palette** ✅ (fond lavande, « Annuler » violet, petits coins carrés) : sur tous les écrans. Correction unique dans `ui/theme/Theme.kt` : définir les couleurs « inverses » de chaque palette, et arrondir les messages.

### Textes (19)

- **Arabe mélangé au français affiché dans le désordre** ✅ : « قَلْب → قُلُوب » à l'envers (premier lancement, fiche), « ا, ي ou و » inversés (Alphabet), libellé de la leçon dans Mots (mineur).
- **« Tu comprends X % » : un chiffre qui ne veut pas dire ce qu'on croit** ✅ : il compte les mots seulement vus, et se trouve à côté de « 0 mot su » (Accueil ; aussi Coran 📄). Voir « Questions pour toi ».
- **« Palier 80 % » : jargon** ✅ (Ma progression, filtre des jeux).
- **Accords au pluriel** ✅ : « 1 nouveaux mots », « 1 mots », « 1 pts » (séance, Réglages, Accueil, Sprint). Une petite fonction commune.
- **Deux noms pour la même chose : « Mots gardés » et « Ma liste »** 📄.
- **Jeux : « Ces mots reviendront plus tôt dans ta révision » est faux** ✅ pour des mots jamais appris.
- **Jeux : la prononciation affichée n'est pas celle du mot surligné** ✅ (c'est celle de la forme de base, sans le dire).
- **Fiche : titre de la liste des versets dans le désordre** ✅ (« 1321 · قالَ versets »), sans le sens en français.
- **Fiche : « racine », « famille », « 91 % », la jauge : rien n'est expliqué** ✅.
- **Sourates : « Reprendre Al-Fâtiha » alors qu'on n'a jamais rien lu** ✅.
- **Coran : icône « sous-titres » et interrupteur « surligner » pas clairs** ✅.
- **Coran : « Écouter » sous le mot du verset joue la forme de base** 📄.
- **Alphabet : « Toutes les lettres » sans explication** ✅ (boutons a · i · ou, lecture de droite à gauche).
- **Alphabet : la leçon « Lis des mots de ta liste » est mal nommée, sans intro et sans son** ✅.
- **Alphabet : deux façons d'écrire la prononciation** ✅ (« dj » et « j », « ḥ » et « h »). Voir « Questions pour toi ».
- **Alphabet : voyelle posée sur un alif nu** ✅ (اَ au lieu de أَ) ; à faire relire par quelqu'un qui lit l'arabe.
- **Messages d'erreur techniques, en anglais** ✅ (import de progression, Sons hors ligne).
- **Crédits : les sons ne sont pas cités** ✅ (EveryAyah, récitateurs, minutage, packs).
- **Réglages : l'exemple de phonétique (« kitâb » / « kitāb ») ne montre pas la différence** ✅.

### Accessibilité (7)

- **TalkBack ne sait pas quel onglet est actif** ✅, et lit son nom deux fois.
- **Premier lancement : les choix n'ont ni rôle ni état pour TalkBack** 📄, l'étape n'est pas annoncée.
- **Fiche : tout le contenu est lu d'un seul bloc** 📄, la poignée n'est pas accessible.
- **Sourates : chaque tuile est lue de façon bavarde** 📄, sans dire ce que mesure le %.
- **Réglages : les curseurs sont mal lus** 📄 (« 25 % » pour une taille de 100 %).
- **Jeux : le texte des jeux indisponibles est trop pâle** ✅ (contraste 2,7:1).
- **Séance et jeux : juste ou faux n'est signalé que par la couleur** ✅, et le rouge est criard en sombre.

### Performances (3)

- **Sourates : gel d'une demi-seconde à la première ouverture de l'onglet Coran** ✅.
- **Fiche : la liste des versets se remplit carte par carte et saute** ✅.
- **Réglages : export et import faits sur le fil principal** 📄 : l'écran pourra geler après quelques mois d'usage.

## Détails écran par écran

Légende : ✅ vu sur l'émulateur · 📄 vu dans le code · ➖ non reproduit. Gravité entre crochets. Bilan du 16/12/2026 au soir, en tête de chaque remarque : ✔️ corrigée · ✖️ pas corrigée · ↪️ remplacée par une décision ou sans objet · ❔ à vérifier à l'écran.

### 1. Coque : barre du bas, thème, messages (6/10)

**Ce que l'utilisateur vient faire :** passer d'un onglet à l'autre (Accueil, Jeux, Mots, Coran, et Alphabet s'il est activé) avec la barre flottante, revenir en arrière, lire et annuler les messages brefs (« Gardé dans ta liste · Annuler »), et retrouver partout les mêmes couleurs et tuiles.

**Avis général :** la coque est solide. On change d'onglet d'un appui ou d'un glissé, le retour arrière est logique, la barre de lecture reste visible partout et le verre dépoli est réussi en clair. Mais l'icône Alphabet est invisible, la barre d'état est illisible en sombre, les messages sont violets et cachent la barre de lecture, les onglets oublient leurs filtres, et les icônes changent de place selon l'onglet actif.

**Notes :** clarté 7 · organisation 7 · design 6,5 · couleurs 6 · fiabilité 5,5 · **globale 6**

**Points forts :**
- Un appui (ou un glissé le long de la barre) suffit pour changer d'onglet.
- Retour arrière logique : écran du dessus, puis sourate vers liste, puis Accueil, puis sortie.
- La barre de lecture du Coran reste visible dans tous les onglets.
- Verre dépoli réussi en clair, coupé proprement en économie d'énergie.
- Palettes Or et Émeraude harmonieuses dans les deux modes.
- Les messages « Annuler » remplacent les « Es-tu sûr ? ».
- Barre bien proportionnée, qui tient même avec 5 onglets et une police à 180 %.
- Séance, jeux et réglages en plein écran : on reste concentré.
- Composants partagés homogènes, style Pixel.

**Problèmes :**
- ✔️ ✅ **[Important] L'icône de l'onglet Alphabet (« ب ») est invisible** — `ui/IconesOnglets.kt:64`. Case vide dans la barre, capsule « Alphabet » avec un trou. *À faire :* dessiner la lettre en image vectorielle.
- ✔️ ✅ **[Important] Icônes de la barre d'état invisibles en sombre, écran de démarrage clair** — `MainActivity.kt:13`. L'heure et la batterie suivent le thème du téléphone, pas celui de l'appli. *À faire :* régler la couleur des icônes selon le thème de l'appli et appliquer le mode dès le démarrage.
- ✔️ ✅ **[Moyen] Les messages cachent la barre de lecture** — `ui/Appli.kt:291`. Pause et Arrêter sont cachés 4 secondes ; idem pour « Mot suivant » et la consigne du jeu Cartes. *À faire :* poser les messages juste au-dessus des barres du bas.
- ✔️ ✅ **[Moyen] Messages violets hors palette, coins presque carrés** — `ui/theme/Theme.kt:31`. *À faire :* couleurs « inverses » dans les 4 palettes, coins arrondis à 20 dp, mêmes marges que les tuiles.
- ↪️ ✅ **[Moyen] Les icônes de la barre changent de place selon l'onglet actif** — `ui/Barre.kt:84`. Le même endroit mène à des onglets différents. *À faire :* une place fixe pour chaque onglet.
- ✔️ ✅ **[Moyen] Le bas des listes reste caché sous la barre de lecture** — `ui/Appli.kt:242`. Marge du bas fixe de 128 dp. *À faire :* mesurer la vraie hauteur des barres et la donner à chaque onglet.
- ✔️ ✅ **[Moyen] Changer d'onglet efface les filtres et la position de Mots et de Jeux** — `ui/Appli.kt:226`. *À faire :* garder l'état de chaque onglet.
- ✔️ ✅ **[Moyen] Le « ع » de l'icône Mots est mal placé et disparaît avec une grande police** — `ui/IconesOnglets.kt:61`. *À faire :* icône vectorielle, taille qui ne suit pas la police.
- ↪️ ✅ **[Moyen] Le « +1 » sur l'icône Mots ne se voit jamais** — `ui/Barre.kt:193`. Il s'anime sous la fiche ; l'animation prévue au cahier (§12) n'existe pas. *À faire :* un point sur Mots jusqu'à la prochaine visite, ou retirer la promesse.
- ✔️ ✅ **[Moyen] TalkBack ne sait pas quel onglet est actif** — `ui/Barre.kt:175`. Nom lu deux fois, pas de retour visuel à l'appui. *À faire :* marquer l'onglet comme « sélectionné », retirer le doublon.
- ✔️ 📄 **[Moyen] Plantage sans explication si la préparation de la base échoue** — `FahimtuApp.kt:31`. *À faire :* message « Libère un peu de place puis relance » et bouton Réessayer.
- ✖️ ✅ **[Mineur] Toucher l'onglet déjà actif ne fait rien** — `ui/Appli.kt:250`. *À faire :* revenir en haut (ou à la liste des sourates).
- ✔️ ✅ **[Mineur] Le contenu défile sous l'heure, sans voile** — `ui/Appli.kt:226`. *À faire :* léger dégradé sous la barre d'état.
- ✖️ ✅ **[Mineur] Les écrans plein écran disparaissent d'un coup** — `ui/Appli.kt:301`. *À faire :* animer aussi la sortie.
- ✖️ ✅ **[Mineur] Capsule de l'onglet actif pâle en clair, surtout en Or** — `ui/Barre.kt:160`. *À faire :* capsule un peu plus foncée, icône active en couleur principale.
- ✔️ ➖ **[Mineur] Avec 5 onglets et une grande police, la barre touche les bords** — `ui/Barre.kt:89`. Pas de débordement sur l'émulateur ; possible sur un téléphone étroit.
- ✔️ ✅ **[Mineur] L'onglet Alphabet est rangé dans « Avancé »** — `ui/Appli.kt:216`. Un débutant ne le trouvera pas (voir « Questions pour toi »).
- ✖️ 📄 **[Mineur] Navigation perdue si Android ferme l'appli en arrière-plan** — `ui/Appli.kt:210`. *À faire :* sauvegarder l'onglet et la pile d'écrans.
- ✖️ 📄 **[Mineur] Icônes inactives peu lisibles quand une zone colorée passe sous la barre** — `ui/Barre.kt:190`. *À faire :* teinte de la barre un peu plus forte.
- ✔️ 📄 **[Mineur] Pastille « Su » un peu pâle en clair** — `ui/composants/Composants.kt:159`. *À faire :* vert du texte plus foncé.
- ✖️ 📄 **[Mineur] Libellé « Ouvrir » vague dans le message de pack manquant** — `ui/Appli.kt:115`. *À faire :* « Sons des mots non téléchargés · Télécharger ».
- ✖️ 📄 **[Mineur] Écritures en base sur le fil principal à chaque « Garder »** — `ui/Appli.kt:77`. *À faire :* écrire en arrière-plan.
- ✖️ 📄 **[Mineur] Code mort et commentaire trompeur dans la navigation** — `ui/Navigation.kt:54`. *À faire :* nettoyer.

### 2. Premier lancement (7/10)

**Ce que l'utilisateur vient faire :** découvrir l'appli (« 451 mots suffisent… »), puis répondre à 6 questions courtes : alphabet connu ou non, phonétique, objectif (80/90/95 %), rythme, modules en option, téléchargement des sons. Le tout en 7 à 9 appuis.

**Avis général :** en portrait, c'est rapide et clair. Deux vrais bugs : le bouton « Commencer » est invisible en paysage, et les sons se téléchargent en données mobiles malgré « Wi-Fi uniquement ». Juste après, l'onglet Alphabet promis n'a pas d'icône visible. Les exemples en arabe s'affichent à l'envers, et en clair les cartes se voient à peine.

**Notes :** clarté 7,5 · organisation 8,5 · design 7 · couleurs 6 · fiabilité 6 · **globale 7**

**Points forts :**
- Une question par écran, un appui passe à la suivante : 8 appuis en tout.
- Rien n'est coché d'avance, mais le badge « Recommandé » guide bien.
- Vrais chiffres (451, 1074, 1956 mots) et durée estimée qui suit l'objectif.
- Le retour arrière garde les réponses.
- Les réglages sont bien enregistrés ; « Plus tard » marche aussi.
- Questions qui défilent en paysage, « Continuer » fixé en bas.
- Police à 130 % sans débordement en portrait.
- Avancement du téléchargement visible sur l'Accueil.
- Carte choisie bien visible ; tutoiement simple, sans faute.

**Problèmes :**
- ✔️ ✅ **[Important] Bouton « Commencer » invisible en paysage** — `ui/onboarding/Onboarding.kt:188`. L'écran d'accueil ne défile pas. *À faire :* fixer le bouton en bas, faire défiler le reste.
- ✔️ ✅ **[Important] Les sons passent en données mobiles malgré « Wi-Fi uniquement »** — `ui/onboarding/Onboarding.kt:166`. Environ 26 Mo sur le forfait ; le pack Alphabet est téléchargé même si on connaît l'alphabet. *À faire :* attendre le Wi-Fi et le dire ; n'ajouter l'Alphabet que si besoin ; montrer un échec.
- ✔️ ✅ **[Important] L'onglet Alphabet promis à l'étape 1 n'a pas d'icône visible** — `ui/IconesOnglets.kt:65`. (même défaut que dans la coque).
- ✔️ ✅ **[Moyen] Exemples « قَلْب → قُلُوب » à l'envers et en tout petit** — `ui/onboarding/Onboarding.kt:154`. *À faire :* forcer le sens de lecture, grossir l'arabe, ajouter le français (« cœur → cœurs »).
- ✔️ ✅ **[Moyen] Cartes et cases à cocher vides presque invisibles, surtout en clair** — `ui/onboarding/Onboarding.kt:256`. Contraste 1,05:1. *À faire :* cartes plus marquées, bordure sur la case vide.
- ✔️ 📄 **[Moyen] TalkBack : choix sans rôle ni état, étape non annoncée** — `ui/onboarding/Onboarding.kt:258`. *À faire :* marquer les choix (unique ou à cocher), annoncer « Étape 3 sur 6 ».
- ✔️ ✅ **[Mineur] La barre du haut apparaît d'un coup en quittant l'écran d'accueil** — `ui/onboarding/Onboarding.kt:91`. *À faire :* la faire apparaître en fondu.
- ✔️ ✅ **[Mineur] L'objectif « 80 % des mots » reste flou** — `ui/onboarding/Onboarding.kt:131`. On ne voit pas que 95 % coûte 4 fois plus de mots ; pas d'espace des milliers. *À faire :* « 80 % du texte du Coran », durée dans chaque option, « 1 074 ».
- ✔️ ✅ **[Mineur] Textes des questions un peu ambigus** — `ui/onboarding/Onboarding.kt:113`. « l'alphabet » contre « lire l'arabe » ; phrase sur les mots outils hors sujet. *À faire :* reformuler (voir le rapport).
- ✔️ 📄 **[Mineur] Taille des sons écrite en dur, cahier des charges pas à jour** — `ui/onboarding/Onboarding.kt:163`. Le §5 dit encore « 20 Mo » et « Téléchargements ». *À faire :* calculer la taille et mettre le §5 à jour.

### 3. Accueil et Ma progression (6,5/10)

**Ce que l'utilisateur vient faire :** voir où il en est (part du Coran comprise, mots restants avant l'objectif) et lancer sa séance du jour en un appui ; éventuellement ne faire que réviser ou qu'apprendre, regarder les prochains mots, ou ouvrir « Ma progression ».

**Avis général :** l'écran marche bien : la pilule « Séance du jour » se voit tout de suite et son texte suit l'état. Quatre défauts nets : le contenu passe sous l'heure en défilant, « Ma liste » ouvre « Mes mots », la grande police rogne la pilule, et les tuiles se distinguent à peine du fond. La liste « Prochains nouveaux mots » est la partie la moins claire pour un débutant.

**Notes :** clarté 6,5 · organisation 7 · design 6 · couleurs 6,5 · fiabilité 6,5 · **globale 6,5**

**Points forts :**
- La pilule « Séance du jour » lance la séance en un appui.
- Son texte suit l'état (« 10 nouveaux », « Encore 5 mots ? », révisions du lendemain).
- « Seulement réviser / apprendre » n'apparaissent que quand c'est utile, et lancent la bonne séance.
- Bilan et compteur mis à jour tout de suite, même après une séance interrompue.
- Signet « Dans ma liste » sur les mots gardés.
- Mode sombre sobre et cohérent.
- Ma progression reprend les tuiles des Réglages et tient une police à 130 %.
- Toucher un mot ouvre sa fiche.
- La série reste discrète, rien de culpabilisant.

**Problèmes :**
- ✔️ ✅ **[Important] En faisant défiler, le contenu passe sous l'heure** — `ui/accueil/Accueil.kt:76`. On lit « 1:2610 nouveaux ». *À faire :* mettre la marge du haut hors de la zone qui défile, ou un bandeau sous l'heure.
- ✔️ ✅ **[Important] La tuile « Ma liste » de Ma progression ouvre « Mes mots »** — `ui/accueil/MaProgression.kt:86`. Et le retour ramène à l'Accueil. *À faire :* ouvrir directement « Ma liste », ajouter un chevron.
- ✔️ ✅ **[Important] Grande police : la pilule est rognée et des textes se cassent** — `ui/accueil/Accueil.kt:129`. *À faire :* hauteur souple, liens empilés, textes de tuile plus courts.
- ✔️ ✅ **[Moyen] Les tuiles se distinguent à peine du fond, surtout en clair** — `ui/theme/Theme.kt:58`. Deux logiques de surface sur le même écran. *À faire :* écart plus net, même règle partout.
- ✔️ ✅ **[Moyen] « Prochains nouveaux mots » illisible pour un débutant et mal ordonné** — `ui/accueil/Accueil.kt:223`. Arabe seul, « n° 2551 · 2 fois » en tête. *À faire :* phonétique sous l'arabe, « 637 fois dans le Coran », 5 mots et « Voir tous », revoir l'ordre.
- ↪️ ✅ **[Moyen] « Tu comprends X % » à côté de « 0 mot su » : deux notions mélangées** — `ui/accueil/Accueil.kt:102`. *À faire :* une phrase d'un seul tenant, sortir la pastille (voir « Questions pour toi »).
- ✔️ ✅ **[Moyen] Rien n'indique que la carte de progression se touche** — `ui/accueil/Accueil.kt:95`. *À faire :* chevron ou lien « Voir ma progression ».
- ✔️ ✅ **[Moyen] Message du bas lavande et violet** — `ui/theme/Theme.kt`. (défaut commun, voir la coque).
- ✔️ ✅ **[Moyen] « Palier » : terme flou, barres posées à nu** — `ui/accueil/MaProgression.kt:63`. *À faire :* « Comprendre 80 % du Coran · 7 mots vus sur 451 », dans un groupe arrondi.
- ✖️ ✅ **[Mineur] Mots « difficiles » qui n'en sont pas, tuiles sans action** — `ui/accueil/MaProgression.kt:127`. Les erreurs du petit quiz comptent comme des oublis. *À faire :* ne compter que les « Pas su » en révision ; tuiles Sus / En cours cliquables.
- ✔️ 📄 **[Mineur] Marge du bas fixe qui peut cacher la fin de l'écran** — `ui/accueil/Accueil.kt:77`.
- ↪️ ➖ **[Mineur] Le « jour » n'est recalculé que si l'écran se redessine** — `ui/accueil/Accueil.kt:64`. Testé avec l'horloge avancée de 26 h : l'Accueil s'est bien mis à jour.
- ✔️ 📄 **[Mineur] « 10 nouveaux » annoncés quand il n'y a plus de mot à apprendre** — `ui/accueil/Accueil.kt:71`.
- ✔️ ✅ **[Mineur] Accords et formulations : « 1 nouveaux », « 3 revus », « ~8 min »** — `ui/accueil/Accueil.kt:147`. *À faire :* « 1 nouveau mot », « environ 8 min ».
- ❔ 📄 **[Mineur] Le grand pourcentage peut déborder avec une police agrandie** — `ui/accueil/Accueil.kt:112`.
- ✔️ ✅ **[Mineur] Accessibilité : clics sans libellé, graphique muet** — `ui/accueil/Accueil.kt:130`.
- ✔️ 📄 **[Mineur] Tout l'Accueil est recalculé à chaque pas du téléchargement** — `ui/accueil/Accueil.kt:182`.

### 4. Séance du jour (6,5/10)

**Ce que l'utilisateur vient faire :** revoir les mots prévus (retourner la carte, puis « Su » ou « Pas su »), puis découvrir les nouveaux mots par groupes de 5 (présentation, puis petit quiz). La toute première fois, il passe d'abord par la leçon « Les petits mots collés ». À la fin : bilan, mots à revoir, « Encore 5 mots ? ».

**Avis général :** la séance marche de bout en bout et suit le cahier des charges. Mais un double appui saute un mot, un geste retour en plein groupe perd tout, les deux compteurs ne collent pas, et « Annuler » après « Je le connais déjà » ne remet pas le mot. Le quiz est trop facile, la première séance est muette, et le rouge d'erreur est criard en sombre. L'écran de fin, lui, est bien centré.

**Notes :** clarté 6,5 · organisation 7 · design 7 · couleurs 6,5 · fiabilité 6 · **globale 6,5**

**Points forts :**
- Parcours complet qui marche : leçon, présentations, quiz, révisions, mots ratés qui reviennent, écran de fin.
- Chaque bouton dit quand le mot reviendra (« Revient dans 7 jours »).
- Le son marche ; pas de bouton mort pour les mots sans enregistrement.
- Marque-page avec « Annuler ».
- « Voir le mot dans son verset » s'ouvre et se ferme sans perdre la séance.
- Grosses cibles confortables.
- Retournement de carte soigné, phonétique jamais montrée côté question.
- Mode clair propre et lisible.
- Écran de fin bien centré ; les mots « À revoir » ouvrent leur fiche.

**Problèmes :**
- ✔️ ✅ **[Important] Un double appui saute un mot ou retourne la carte suivante** — `ui/seance/Seance.kt:121`. *À faire :* ignorer les appuis pendant la transition.
- ✔️ ✅ **[Important] Quitter en plein groupe perd tous les nouveaux mots, sans confirmation** — `ui/seance/EtatSeance.kt:174`. Le bilan des révisions est perdu aussi. *À faire :* enregistrer chaque mot dès sa réponse, demander « Arrêter ? ».
- ✔️ ✅ **[Moyen] Deux compteurs qui ne se correspondent pas** — `ui/seance/Seance.kt:116`. *À faire :* un seul compteur.
- ✔️ ✅ **[Moyen] Quiz trop facile : on devine par élimination** — `ui/seance/Seance.kt:230`. *À faire :* mauvaises réponses de la même famille (pronoms avec pronoms…), parmi les mots déjà vus.
- ✔️ ✅ **[Moyen] Première séance : longue leçon, sans transition ni moyen de la passer** — `ui/seance/Seance.kt:87`. Validée même à 2/5, message « Leçon terminée » en double. *À faire :* phrase d'introduction, « Passer la leçon », encouragement à la fin.
- ✔️ ✅ **[Moyen] Bon ou faux signalé seulement par la couleur, rouge criard en sombre** — `ui/seance/Seance.kt:242`. *À faire :* coche ou croix, texte « C'était : … », rouge plus doux.
- ✔️ ✅ **[Moyen] « Annuler » après « Je le connais déjà » ne remet pas le mot dans la séance** — `ui/seance/EtatSeance.kt:104`.
- ✔️ ✅ **[Moyen] Bilan de fin : pluriels fautifs, pas-su comptés par appui** — `ui/seance/Seance.kt:290`. « Continuer : 1 nouveaux mots ».
- ✔️ ✅ **[Moyen] La toute première séance n'a aucun son** — `ui/composants/BoutonSon.kt:59`. Les 10 premiers mots sont des pronoms collés sans enregistrement (voir « Questions pour toi »).
- ✔️ ✅ **[Mineur] « Je le connais déjà » coupé en bas de la carte en grande police** — `ui/composants/CarteMot.kt:103`.
- ❔ ✅ **[Mineur] Message du bas lavande, qui masque la carte** — `ui/theme/Theme.kt`.
- ✔️ ✅ **[Mineur] Libellés peu explicites : « Bien joué ! », « Petit quiz », pas d'annonce des phases** — `ui/seance/Seance.kt:260`. *À faire :* « Continuer », « Passer au quiz », « Révisions finies ! Maintenant, 5 nouveaux mots ».
- ✔️ ✅ **[Mineur] Couleurs de nature : le mot change de couleur, le rouge des verbes ressemble à une erreur** — `ui/theme/Theme.kt:117`.
- ✖️ ✅ **[Mineur] Petits mots collés : voyelles qui flottent, mot qui touche le sens** — `ui/mots/Lecon.kt`.
- ✔️ ✅ **[Mineur] La mise en page saute après la réponse au quiz** — `ui/seance/Seance.kt:236`. La phonétique apparaît et pousse les choix.
- ✔️ ✅ **[Mineur] Mode clair : carte et choix à peine visibles sur le fond** — `ui/theme/Theme.kt`.
- ✔️ ✅ **[Mineur] Écran de fin : trois titres empilés, liste « À revoir » sans explication** — `ui/seance/Seance.kt:283`.
- ↪️ ➖ **[Mineur] Boutons Su / Pas su de hauteur fixe** — `ui/composants/CarteMot.kt:132`. Tient encore à 130 %.
- ✖️ ✅ **[Mineur] Bouton son petit (36 dp)** — `ui/composants/BoutonSon.kt:76`.
- ✖️ ✅ **[Mineur] Traductions : espaces avant le point, guillemets non fermés, même verset répété** — pipeline de données.
- ✔️ 📄 **[Mineur] Exercices de la leçon : croix annoncée « Arrêter la partie »** — `ui/mots/Lecon.kt:185`.
- ✔️ 📄 **[Mineur] « Encore 5 mots ? » sans effet quand tous les mots sont vus** — `ui/seance/EtatSeance.kt:146`.
- ✔️ 📄 **[Mineur] Accès à la base sur le fil principal** — `ui/seance/Seance.kt:366`.

### 5. Jeux : écran de choix (5,5/10)

**Ce que l'utilisateur vient faire :** lancer vite un petit jeu. Il choisit avec quels mots jouer (mes mots, mots gardés, tous), un filtre éventuel, 10 ou 20 questions, puis touche la tuile d'un jeu.

**Avis général :** le choix « Mes mots » marche à chaque fois. Le souci que tu avais vu vient sans doute d'ailleurs : avec 0 mot, les tuiles de jeux ont l'air actives mais ne réagissent pas, et le choix revient à « Mes mots » dès qu'on change d'onglet. Trois vrais bugs (tuile Écoute bloquée, choix perdus, Pluriels/Racines vides) et deux débordements de texte. En clair, les tuiles se voient à peine.

**Notes :** clarté 6 · organisation 5,5 · design 5,5 · couleurs 6 · fiabilité 5,5 · **globale 5,5**

**Points forts :**
- Le choix des mots marche, avec une coche bien visible.
- Chaque ensemble de mots est expliqué simplement.
- Le message « pas assez de mots » dit pourquoi et propose une action.
- Le choix 10/20 marche, et le jeu s'adapte s'il y a moins de mots.
- Le filtre marche (paliers, natures, 12 thèmes).
- Les choix survivent à une partie.
- Le module Pluriels débloque bien sa tuile ; Écoute sans pack mène à « Sons hors ligne ».
- Le record du Sprint s'affiche.
- Couleurs cohérentes en clair et en sombre.

**Problèmes :**
- ✔️ ✅ **[Important] Écoute reste « à télécharger » après l'installation du pack** — `ui/jeux/EcranJeux.kt:89`. *À faire :* suivre la fin des téléchargements.
- ✔️ ✅ **[Important] Avec un thème long, « questions » se coupe ou s'écrit à la verticale** — `ui/jeux/EcranJeux.kt:119`. *À faire :* filtre et nombre sur deux lignes, ou « 10 questions » dans les boutons.
- ✔️ ✅ **[Important] Les deux boutons du message « pas assez de mots » ne tiennent pas sur une ligne** — `ui/jeux/EcranJeux.kt:214`. *À faire :* les empiler en pleine largeur.
- ✔️ ✅ **[Important] Sans mots, les tuiles de jeux ont l'air actives mais ne réagissent pas** — `ui/jeux/EcranJeux.kt:233`. Sans doute le « Mes mots ne marche pas ». *À faire :* griser nettement, ou un message au toucher.
- ✔️ ✅ **[Important] Pluriels et Racines s'ouvrent sur un écran vide** — `ui/jeux/EcranJeux.kt:139`. *À faire :* compter les mots jouables par jeu, griser avec la raison.
- ✔️ ✅ **[Moyen] Le choix des mots, du filtre et du nombre se perd en changeant d'onglet** — `ui/jeux/EcranJeux.kt:85`.
- ✔️ ✅ **[Moyen] Tuiles de jeux presque invisibles en clair** — `ui/jeux/EcranJeux.kt:232`. Contraste 1,05:1.
- ✔️ ✅ **[Moyen] Texte des jeux indisponibles trop pâle** — `ui/jeux/EcranJeux.kt:235`. La raison (seule info utile) est grisée aussi.
- ✔️ ✅ **[Moyen] Pas de titres de section** — `ui/jeux/EcranJeux.kt:112`. *À faire :* « Avec quels mots ? » et « Choisis un jeu ».
- ✔️ ✅ **[Moyen] Le bloc de réglages pousse les jeux hors de l'écran** — `ui/jeux/EcranJeux.kt:114`. *À faire :* compacter (sélecteur sur une ligne, ou la puce « Avec : Mes mots ▾ » du §8).
- ↪️ 📄 **[Moyen] « Mots gardés » ici, « Ma liste » ailleurs** — `ui/jeux/Partie.kt:34`. *À faire :* un seul nom (voir « Questions pour toi »).
- ✔️ ✅ **[Moyen] « Palier 80 % » : jargon, panneau de filtre sans titre** — `ui/jeux/EcranJeux.kt:186`.
- ✔️ 📄 **[Moyen] Record de Paires faussé par le nombre de questions** — `ui/jeux/Partie.kt:116`. Le record du Sprint s'affiche sans unité.
- ✔️ 📄 **[Moyen] « Tous les mots » sans filtre tire des mots très rares** — `ui/jeux/Partie.kt:55`.
- ✔️ ✅ **[Mineur] Hauteurs de tuiles inégales dans une même rangée** — `ui/jeux/EcranJeux.kt:231`.
- ✔️ ✅ **[Mineur] Le contenu passe sous l'heure** — `ui/jeux/EcranJeux.kt:104`.
- ✔️ ✅ **[Mineur] Pluriels et Formes désactivés sans raccourci vers les Réglages** — `ui/jeux/EcranJeux.kt:143`.
- ✔️ ✅ **[Mineur] Durée affichée fausse avec 20 questions** — `ui/jeux/EcranJeux.kt:151`.
- ✔️ 📄 **[Mineur] Record qui peut ne pas se mettre à jour après une partie** — `ui/jeux/EcranJeux.kt:140`.
- ✔️ 📄 **[Mineur] TalkBack incomplet** — `ui/jeux/EcranJeux.kt:233`.
- ↪️ ➖ **[Mineur] Accès disque sur le fil principal** — `ui/jeux/Partie.kt:95`. Aucun à-coup vu.

### 6. Jeux : les parties (6/10)

**Ce que l'utilisateur vient faire :** jouer une courte partie (10 ou 20 questions, ou 60 s pour le Sprint) : retourner des cartes, répondre à des questions à choix, relier des paires ou enchaîner des vrai ou faux. À la fin : score, mots ratés, Rejouer ou Retour aux jeux.

**Avis général :** les parties fonctionnent et le cadre commun (croix, barre ondulée, compteur, gros choix arrondis) est sobre. Mais dans Cartes, la réponse suivante s'affiche pendant l'animation ; dans les questions à choix, la liste saute après la réponse ; le Sprint colore la mauvaise question et continue de tourner hors de l'appli ; l'écran de fin dit des choses fausses ; le retour efface la partie. Les cases de choix se voient mal en clair.

**Notes :** clarté 5,5 · organisation 6,5 · design 6,5 · couleurs 6 · fiabilité 5 · **globale 6**

**Points forts :**
- Cadre commun à tous les jeux, cohérent et sobre.
- Questions tirées une fois par partie ; « Rejouer » fait un vrai nouveau tirage.
- Correction utile (mot, phonétique, son, traduction du verset après la réponse).
- Bons leurres : même nature, sens différents.
- Gros boutons, coins arrondis, vibration au toucher.
- Compte à rebours du Sprint clair.
- Les mots ratés ouvrent leur fiche, et le retour ramène à l'écran de fin.
- Tient une police à 130 %.

**Problèmes :**
- ✔️ ✅ **[Important] Cartes : la réponse de la carte suivante s'affiche pendant l'animation** — `ui/jeux/JeuxRapides.kt:66`. Avec le verset du mot précédent. *À faire :* remettre chaque carte à zéro.
- ✔️ ✅ **[Important] Questions à choix : la liste descend d'un coup après la réponse, et passe sous le bouton** — `ui/jeux/JeuQcm.kt:102`. *À faire :* réserver la place de la correction, ou la mettre sous les choix.
- ✔️ 📄 **[Important] Cartes : « Je le connais déjà » retire le statut d'un mot déjà connu** — `ui/jeux/JeuxRapides.kt:96`. Le message lavande cache aussi la consigne suivante. *À faire :* cacher le lien quand le mot est déjà connu.
- ↪️ ✅ **[Moyen] « Quel mot arabe veut dire cela ? » : choix en arabe seul** — `ui/jeux/JeuQcm.kt`. Une loterie pour un débutant.
- ✔️ ✅ **[Moyen] « Ces mots reviendront plus tôt dans ta révision » est faux avec « Tous les mots »** — `ui/jeux/EcranPartie.kt:167`.
- ✔️ ✅ **[Moyen] Le geste retour efface la partie sans confirmation** — `ui/jeux/EcranPartie.kt:106`.
- ✔️ ✅ **[Moyen] Sprint : le chrono tourne quand on quitte l'appli** — `ui/jeux/JeuxRapides.kt:212`. Une partie a fini en arrière-plan et enregistré un record.
- ✔️ ✅ **[Moyen] Sprint : le flash vert ou rouge colore la question suivante** — `ui/jeux/JeuxRapides.kt:261`.
- ✔️ ✅ **[Moyen] « Bien joué ! » sert de bouton Suivant ; correction par la couleur seulement** — `ui/jeux/JeuQcm.kt:139`.
- ✔️ ✅ **[Moyen] La prononciation affichée n'est pas celle du mot surligné** — `ui/jeux/JeuQcm.kt:102`. C'est celle de la forme de base, sans le dire.
- ✔️ ✅ **[Moyen] Paires : toucher d'abord un sens français ne fait rien** — `ui/jeux/JeuxRapides.kt:158`.
- ✔️ 📄 **[Moyen] Paires : deux cases peuvent porter le même sens** — `ui/jeux/JeuxRapides.kt:129`.
- ✔️ 📄 **[Moyen] Jeux des modules et Racines : parfois aucune question** — `ui/jeux/JeuQcm.kt:74`.
- ✔️ ✅ **[Moyen] Les cases de choix se détachent à peine du fond** — `ui/jeux/EcranPartie.kt:130`. Dans Paires, les paires finies paraissent plus actives que les autres.
- ✔️ ✅ **[Mineur] Arabe bleu sur fond rouge illisible, rouge plus fort que le vert** — `ui/jeux/JeuxRapides.kt`.
- ✔️ ✅ **[Mineur] Écran de fin : score sans unité, « Nouveau record ! » dès la première partie, « 1 pts »** — `ui/jeux/EcranPartie.kt:159`.
- ✔️ ✅ **[Mineur] « Retour aux jeux » caché en bas, mots ratés sans phonétique ni son** — `ui/jeux/EcranPartie.kt:176`.
- ✔️ ✅ **[Mineur] Le nom du jeu disparaît, la barre d'avancement n'est jamais pleine** — `ui/jeux/EcranPartie.kt:113`.
- ✔️ ✅ **[Mineur] Paires : les deux colonnes ne sont pas alignées** — `ui/jeux/JeuxRapides.kt:167`.
- ✔️ 📄 **[Mineur] La position de défilement n'est pas remise en haut entre deux questions** — `ui/jeux/JeuQcm.kt:83`.
- ↪️ ➖ **[Mineur] Phrases de correction arabe-français** — `ui/jeux/JeuxModules.kt:45`. L'ordre est bon ; seul l'arabe est tout petit.
- ✔️ ✅ **[Mineur] Écoute : consigne ambiguë, pas de phonétique après la réponse** — `ui/jeux/JeuxModules.kt`. *À faire :* « Que veut dire le mot que tu entends ? ».
- ✔️ ✅ **[Mineur] Cartes en grande police : « Je le connais déjà » caché** — `ui/jeux/JeuxRapides.kt`.
- ✖️ 📄 **[Mineur] Préparation des questions sur le fil principal** — `ui/jeux/EcranPartie.kt:88`.
- ✔️ 📄 **[Mineur] Fermeture d'écran déclenchée pendant le dessin** — `ui/jeux/JeuxRapides.kt:61`.

### 7. Mots : la liste (5/10)

**Ce que l'utilisateur vient faire :** retrouver un mot en tapant du français, de la phonétique ou de l'arabe ; parcourir ses mots ou tout le dictionnaire ; filtrer, trier, ouvrir la fiche d'un mot.

**Avis général :** tout ce que prévoit le cahier des charges est là, et la fiche, le marque-page et la pastille de statut marchent. Le gros problème est la recherche : chaque lettre bloque l'appli 1 à 5 secondes, jusqu'au « Fahimtu ne répond pas ». Le tri alphabétique fige aussi l'écran. « coeur » ne trouve rien. Les choix sont perdus en changeant d'onglet. En sombre, l'heure est presque invisible.

**Notes :** clarté 6 · organisation 6 · design 6 · couleurs 6,5 · fiabilité 3,5 · **globale 5**

**Points forts :**
- Recherche en français, phonétique et arabe ; accents ignorés.
- Recherche dans tout le dictionnaire, sans ambiguïté.
- Messages clairs quand la liste est vide (sans filtre).
- La fiche s'ouvre par-dessus ; au retour, la liste garde sa position et se met à jour.
- Filtres qui marchent et se combinent.
- Mode clair doux et cohérent.
- Couleurs du thème, rien en dur.
- La barre du bas laisse voir la liste dessous.

**Problèmes :**
- ✔️ ✅ **[Bloquant] La recherche bloque l'appli : « Fahimtu ne répond pas », lettres perdues** — `ui/mots/Mots.kt:90`. *À faire :* préparer les mots une fois, chercher en arrière-plan après 150 ms sans frappe.
- ✔️ ✅ **[Important] Le tri alphabétique fige l'écran environ 2 secondes** — `ui/mots/Mots.kt:100`. *À faire :* clé de tri préparée à l'avance ; renommer « alphabet arabe », ajouter « sens (A → Z) ».
- ✔️ ✅ **[Important] « coeur » et « oeil » introuvables** — `donnees/Recherche.kt:22`. *À faire :* « œ » → « oe », avec un test.
- ✔️ ✅ **[Important] Heure et icônes de la barre d'état presque invisibles en sombre** — `MainActivity.kt:13`. (défaut commun).
- ✔️ ✅ **[Moyen] Recherche, filtres et tri perdus en changeant d'onglet** — `ui/mots/Mots.kt:80`.
- ✔️ ✅ **[Moyen] Message « liste vide » faux quand c'est un filtre qui la vide** — `ui/mots/Mots.kt:178`. *À faire :* « Aucun mot avec ces filtres » et « Enlever les filtres ».
- ✔️ ✅ **[Moyen] Filtres Nature et Thème cachés, puces coupées net** — `ui/mots/Mots.kt:157`. *À faire :* une seule puce « Filtres (n) ».
- ✔️ ✅ **[Moyen] Police agrandie : « Tous les » coupé, libellés cassés** — `ui/mots/Mots.kt:151`.
- ✔️ ✅ **[Moyen] « dieu » ramène surtout des « miséricordieux »** — `donnees/Recherche.kt:42`. *À faire :* privilégier le début des mots.
- ✔️ ✅ **[Moyen] La phonétique n'apparaît pas dans la liste** — `ui/mots/Mots.kt:220`.
- ✔️ 📄 **[Moyen] Le tri « fréquence » trie par date d'ajout dans Ma liste** — `ui/mots/Mots.kt:107`.
- ✔️ ✅ **[Moyen] La recherche disparaît dès qu'on fait défiler** — `ui/mots/Mots.kt:125`. *À faire :* champ fixé en haut, ou bouton « remonter ».
- ✔️ ✅ **[Mineur] Le contenu passe sous la barre d'état sans fond** — `ui/mots/Mots.kt:121`.
- ✔️ ✅ **[Mineur] Libellé de la leçon : arabe à l'envers, ressemble à un filtre** — `ui/mots/Mots.kt:170`.
- ✔️ ✅ **[Mineur] Une recherche d'un seul signe (« - ») affiche tout le dictionnaire** — `donnees/Recherche.kt:42`.
- ✔️ ✅ **[Mineur] Pastille « Su » peu lisible en clair** — `ui/composants/Composants.kt:159`.
- ✔️ ✅ **[Mineur] Menus Tri, Nature et Thème sans coche ni croix pour effacer** — `ui/mots/Mots.kt:194`.
- ✔️ ✅ **[Mineur] Thème + Verbes ne trouve presque rien** — `ui/mots/Mots.kt:194`. Les thèmes sont surtout posés sur les noms : à vérifier dans `donnees/`.
- ✔️ ✅ **[Mineur] Les couleurs de l'arabe ne sont expliquées nulle part** — `ui/mots/Mots.kt:217`.
- ✔️ ✅ **[Mineur] Compteurs « Sus N / En cours N » et « n° 12 · 345 fois » peu parlants** — `ui/mots/Mots.kt:114`.
- ✖️ 📄 **[Mineur] Tri « vus récemment » imprécis** — `ui/mots/Mots.kt:71`.
- ✔️ ✅ **[Mineur] Clavier mal réglé (pas de loupe, correcteur actif, reste ouvert)** — `ui/mots/Mots.kt:126`.
- ✔️ ✅ **[Mineur] Lignes posées à nu, arabe mal aligné** — `ui/mots/Mots.kt:213`.
- ✖️ 📄 **[Mineur] TalkBack lit une ligne de façon peu utile** — `ui/mots/Mots.kt:213`.

### 8. Fiche d'un mot (6/10)

**Ce que l'utilisateur vient faire :** comprendre un mot en entier : sens, prononciation et son, nature, fréquence, avancement, autres sens, racine, famille, versets. Il peut le garder, dire qu'il le connaît, écrire une note. Depuis le Coran, un aperçu montre le mot du verset découpé en morceaux, puis sa forme de base, et il peut avancer mot par mot.

**Avis général :** la fiche est riche, bien construite, belle en clair comme en sombre, et tient une police à 130 %. Mais plusieurs actions secondaires piègent l'utilisateur : la récitation d'un verset ne se voit pas et ne s'arrête pas, le message « Annuler » est caché, le clavier couvre la note, fermer une fiche ferme aussi la précédente, toucher un verset fait tout perdre. Des notes internes s'affichent, et plusieurs termes ne sont pas expliqués.

**Notes :** clarté 6 · organisation 6,5 · design 7 · couleurs 7,5 · fiabilité 5,5 · **globale 6**

**Points forts :**
- Contenu fidèle au cahier (§7) : morceaux colorés, forme de base, sens selon le contexte, racine, famille, versets, note, signalement.
- Forme de base très lisible (grand arabe, phonétique et son, sens, pastilles, fréquence).
- Le son marche ; pas de bouton mort.
- Panneau bien pensé : aperçu à mi-hauteur, s'agrandit en défilant, fermeture par glissement.
- Surlignage du mot dans les versets bien contrasté.
- Couleurs douces en clair, sobres en sombre.
- Textes simples et tutoyés ; la note se sauvegarde.
- Le retour ramène la fiche précédente.

**Problèmes :**
- ✔️ ✅ **[Important] Lecture d'un verset invisible et impossible à arrêter** — `ui/mots/Verset.kt:84`. La barre de lecture est cachée sous la fiche. *À faire :* montrer l'état (lecture, pause, chargement) dans la fiche, ou passer la barre devant.
- ✔️ ✅ **[Important] Le message « Annuler » de Garder et Je le connais est invisible** — `ui/Appli.kt:246`. Dessiné sous la fiche. *À faire :* messages toujours devant la fiche.
- ✔️ ✅ **[Important] Le clavier cache « Ma note »** — `ui/mots/Fiche.kt:240`. *À faire :* faire remonter le champ.
- ✔️ ✅ **[Important] Fermer une fiche de la famille ferme aussi la première, et le retour perd la position** — `ui/Appli.kt:265`.
- ✔️ ✅ **[Important] Notes internes de travail affichées** — `donnees/` (dossier de données). « Le lemme porte l'étiquette… », références brutes. *À faire :* séparer notes internes et astuces, contrôle au moment de construire la base.
- ✔️ ✅ **[Moyen] Toucher un verset ferme la fiche, sans retour possible** — `ui/mots/Verset.kt:67`. Le verset ouvert est en plus à moitié caché sous le titre. *À faire :* lien explicite « Ouvrir dans le Coran », retour vers la fiche.
- ✔️ ✅ **[Moyen] Depuis le Coran : mot touché sous l'aperçu, « Mot suivant » hors de vue et qui bouge** — `ui/coran/MotDuVerset.kt:141`. Deux boutons son en double.
- ✔️ ✅ **[Moyen] Titre de la liste des versets dans le désordre, sans le sens** — `ui/mots/Lecon.kt:158`. *À faire :* « « dire » dans 1321 versets ».
- ✖️ ✅ **[Moyen] Arabe et français mélangés mal ordonnés** — `ui/coran/MotDuVerset.kt`. Flèche du pluriel à l'envers.
- ✔️ ✅ **[Moyen] Liste des versets : les cartes se remplissent une par une, la liste saute** — `ui/mots/Verset.kt:62`.
- ✔️ ✅ **[Moyen] « Je le connais » / « Déjà connu » : bouton ambigu** — `ui/mots/Fiche.kt:279`.
- ✔️ ✅ **[Moyen] En paysage, l'aperçu disparaît** — `ui/mots/Fiche.kt:104`.
- ✔️ ✅ **[Moyen] Termes non expliqués : racine, famille, %, jauge** — `ui/mots/Fiche.kt:331`. *À faire :* une phrase d'aide sous « Racine », « dans 91 % des cas ».
- ✔️ 📄 **[Moyen] TalkBack : la fiche est lue d'un seul bloc, la poignée n'est pas accessible** — `ui/mots/Fiche.kt:182`.
- ✖️ 📄 **[Mineur] Note perso : écriture en base à chaque lettre** — `ui/mots/Fiche.kt:373`. « Annuler » sur « Je le connais » peut effacer une note.
- ✔️ ✅ **[Mineur] Deux accès « Signaler une erreur », dont un très visible** — `ui/mots/Fiche.kt:198`.
- ✖️ ✅ **[Mineur] La note perso est reléguée tout en bas** — `ui/mots/Fiche.kt:372`.
- ❔ ✅ **[Mineur] Racine : grand vide et sens mal aligné** — `ui/mots/Fiche.kt`.
- ✔️ ✅ **[Mineur] Famille de la racine : doublons (« قَوْل parole » deux fois)** — `donnees/` (dossier de données).
- ✔️ ✅ **[Mineur] Cartes de versets peu détachées en sombre** — `ui/mots/Verset.kt:66`.
- ✔️ ✅ **[Mineur] Effet verre : taches floues derrière le texte** — `ui/mots/Fiche.kt`. (voir « Questions pour toi »).
- ❔ ✅ **[Mineur] Mode clair : tuiles de la famille grises froides sur fond crème** — `ui/mots/Fiche.kt`.
- ✖️ ✅ **[Mineur] Boutons à des places différentes selon qu'on vient du Coran ou de la liste** — `ui/coran/MotDuVerset.kt`.
- ✔️ ✅ **[Mineur] Flèches précédent / suivant à l'envers du sens de lecture** — `ui/coran/MotDuVerset.kt:144`.
- ✔️ ✅ **[Mineur] Références de versets sans nom de sourate** — `ui/mots/Verset.kt:78`. *À faire :* « Al-Baqara (2), verset 8 ».
- ✖️ ✅ **[Mineur] Pronom affiché avec un trait de liaison et des signes flottants** — `ui/mots/Fiche.kt`.
- ✔️ ➖ **[Mineur] « Je le connais » pourrait être coupé sur un écran étroit** — `ui/mots/Fiche.kt:282`. Tient à 130 % sur l'émulateur.
- ✔️ 📄 **[Mineur] Sens et fréquence pas centrés sur deux lignes** — `ui/mots/Fiche.kt:252`.
- ✔️ 📄 **[Mineur] « Voir les N versets » affiché même quand tout est montré** — `ui/mots/Fiche.kt:365`.
- ✔️ 📄 **[Mineur] Sens des mots de la famille coupé sans « … »** — `ui/mots/Fiche.kt:349`.
- ✖️ 📄 **[Mineur] Bouton son petit, sans rôle de bouton** — `ui/composants/BoutonSon.kt:76`.
- ✔️ 📄 **[Mineur] Couleurs des natures écrites en dur, hors palette** — `ui/theme/Theme.kt:117`.
- ↪️ ➖ **[Mineur] Le contenu clignoterait à chaque « Mot suivant »** — `ui/mots/Fiche.kt:204`. Pas vu à l'écran.

### 9. Coran : liste des sourates (6/10)

**Ce que l'utilisateur vient faire :** reprendre sa lecture là où il s'était arrêté (carte « Reprendre », un toucher), ou choisir une autre sourate en faisant défiler ou en cherchant par nom, sens ou numéro.

**Avis général :** le travail principal est bien fait : carte « Reprendre » très visible, style Pixel, sourate en cours surlignée. La recherche, elle, est peu fiable (« al baqara », « yusuf », « nur » ne donnent rien) et cache les premiers résultats. « Reprendre Al-Fâtiha » s'affiche alors qu'on n'a rien lu, toucher une sourate par erreur efface la vraie position, le « 0 % » n'est pas expliqué, et la première ouverture gèle une demi-seconde.

**Notes :** clarté 5,5 · organisation 6 · design 6,5 · couleurs 7 · fiabilité 5 · **globale 6**

**Points forts :**
- Carte « Reprendre » très visible ; reprise au bon verset.
- Carte et surlignage mis à jour dès le retour.
- Liste ouverte près de la sourate en cours.
- Style cohérent avec les réglages Pixel.
- Recherche tolérante aux accents et tirets, au sens et au numéro.
- Mode sombre harmonieux.
- La sourate 114 n'est jamais cachée par la barre.
- La touche « OK » ferme le clavier.
- Rien n'est coupé à 130 %.

**Problèmes :**
- ✔️ ✅ **[Important] La recherche par nom rate beaucoup de sourates connues** — `donnees/Recherche.kt:25`. Espaces, apostrophe ‘, orthographes courantes. *À faire :* comparer sans espaces, clé phonétique tolérante, quelques alias, et un test.
- ✔️ ✅ **[Important] En tapant une recherche, les premiers résultats restent cachés au-dessus** — `ui/coran/ListeSourates.kt:57`. *À faire :* remonter en haut à chaque recherche.
- ✔️ ✅ **[Important] Le « % » n'est expliqué nulle part, tout est à 0 % au début** — `ui/coran/ListeSourates.kt:139`.
- ✔️ ✅ **[Moyen] Recherche sans résultat : écran vide, sans message** — `ui/coran/ListeSourates.kt:108`.
- ✔️ ✅ **[Moyen] « Reprendre Al-Fâtiha » et « dernière lue » alors qu'on n'a rien lu** — `ui/coran/ListeSourates.kt:79`. *À faire :* « Commencer par Al-Fâtiha ».
- ✔️ ✅ **[Moyen] Toucher une sourate par erreur efface la vraie position de lecture** — `ui/coran/ListeSourates.kt:118`.
- ✔️ ✅ **[Moyen] Gel à la première ouverture de l'onglet Coran (34 images sautées)** — `ui/coran/ListeSourates.kt:110`.
- ✔️ ✅ **[Moyen] En clair, les tuiles se distinguent à peine du fond** — `ui/coran/ListeSourates.kt:117`.
- ✔️ ✅ **[Moyen] En-tête fixe haut : peu de place avec le clavier ouvert** — `ui/coran/ListeSourates.kt:76`.
- ✖️ 📄 **[Moyen] TalkBack lit chaque tuile de façon bavarde** — `ui/coran/ListeSourates.kt:114`.
- ✔️ ✅ **[Mineur] Pas de croix pour effacer la recherche, clavier ouvert pendant le défilement** — `ui/coran/ListeSourates.kt:98`.
- ✔️ ✅ **[Mineur] Après avoir vidé la recherche, la liste ne revient pas à la sourate en cours** — `ui/coran/ListeSourates.kt:64`.
- ✔️ ✅ **[Mineur] Sous-titres coupés sur 2 ou 3 lignes, même en taille normale** — `ui/coran/ListeSourates.kt:133`.
- ✔️ ✅ **[Mineur] La carte « Reprendre » est décalée de 4 dp** — `ui/coran/ListeSourates.kt:76`.
- ❔ ✅ **[Mineur] Nom arabe un peu plus bas que le nom français** — `ui/coran/ListeSourates.kt:137`.
- ✖️ 📄 **[Mineur] Marges intérieures des tuiles plus serrées qu'ailleurs** — `ui/coran/ListeSourates.kt:119`.
- ✔️ ✅ **[Mineur] « anges » trouve « Les Rangés »** — `ui/coran/ListeSourates.kt:61`.
- ✖️ 📄 **[Mineur] L'icône « téléchargée » n'est pas expliquée et apparaît en retard** — `ui/coran/ListeSourates.kt:129`.
- ✔️ 📄 **[Mineur] Le récitateur est lu sans être suivi** — `ui/coran/ListeSourates.kt:67`.
- ↪️ ➖ **[Mineur] Pastille du numéro de taille fixe** — `ui/coran/ListeSourates.kt:122`. « 114 » tient à 130 %.
- ✖️ 📄 **[Mineur] Code mort (liste des sourates en plein écran)** — `ui/coran/ListeSourates.kt:96`.

### 10. Coran : lecture d'une sourate (6/10)

**Ce que l'utilisateur vient faire :** lire une sourate verset par verset avec la traduction, toucher un mot pour voir son sens et passer au suivant, voir quelle part des mots il comprend, écouter la récitation (le verset et le mot récités s'allument), reprendre là où il s'était arrêté, et piloter la récitation depuis la petite barre de lecture.

**Avis général :** l'écran marche bien dans l'ensemble : récitation, surlignage du mot prononcé, barre de lecture sur tous les onglets, « Sourate suivante ». Mais le verset récité sort de l'écran, le chargement est invisible, l'erreur hors connexion met 40 secondes, la récitation continue appli quittée sans notification, la fiche cache le verset touché, et le titre se coupe en grande police. Pour un débutant, il manque la prononciation du mot touché.

**Notes :** clarté 6 · organisation 6,5 · design 6 · couleurs 7 · fiabilité 5 · **globale 6**

**Points forts :**
- La reprise de la lecture marche.
- Le verset et le mot prononcé s'allument pendant la récitation : très utile pour apprendre.
- Versets enchaînés sans blanc ; barre de lecture en verre sur tous les onglets.
- Fiche du mot riche ; « Mot suivant » remplace la fiche sans l'empiler.
- Mode clair réussi, mode sombre harmonieux.
- « Sourate suivante » et Basmala sans numéro.
- Menu du numéro de verset (écouter, lire depuis ici, copier) avec une bonne cible.
- Bouton de traduction qui marche tout de suite.

**Problèmes :**
- ✔️ ✅ **[Important] L'écran ne suit pas le verset récité quand il passe sous la barre de lecture** — `ui/coran/EcranCoran.kt:136`.
- ✔️ ✅ **[Important] Le verset récité ou repris se cache sous l'en-tête compact** — `ui/coran/EcranCoran.kt:136`. Le ▶ de l'en-tête a aussi relancé un autre verset alors que la lecture était en pause.
- ✔️ ✅ **[Important] Indicateur de chargement invisible : bouton Lecture vide** — `ui/coran/EcranCoran.kt:221` (et `ui/coran/BarreLecture.kt:65`). Vert sur vert.
- ✔️ ✅ **[Important] Hors connexion : 40 secondes de silence avant l'erreur** — `audio/Lecteur.kt:131`. *À faire :* vérifier la connexion avant, délai maximum de 10 s.
- ✔️ ✅ **[Important] Pas de notification, pas de pause pendant un appel : la récitation continue appli quittée** — `audio/Lecteur.kt:128`. *À faire :* lecture « comme une appli de musique » (Media3).
- ✔️ ✅ **[Important] Icônes de la barre d'état noires sur fond sombre** — `MainActivity.kt:13`. (défaut commun).
- ✔️ ✅ **[Important] La fiche cache le verset touché, le mot ouvert n'est pas marqué** — `ui/coran/EcranCoran.kt:279`.
- ✔️ ✅ **[Important] Pas de phonétique pour le mot tel qu'il est dans le verset** — `ui/coran/MotDuVerset.kt`.
- ✔️ ✅ **[Important] En-tête trop chargé : titre coupé au milieu du mot, contenu qui saute** — `ui/coran/EcranCoran.kt:198`.
- ✔️ ✅ **[Moyen] « Verset copié » cache la barre de lecture** — `ui/Appli.kt:291`. Un toucher sur la croix tombe sur le message.
- ✖️ ➖ **[Mineur] Toucher un autre mot pendant l'aperçu ferme la fiche au lieu de l'ouvrir** — `ui/coran/EcranCoran.kt:279`. L'empilement craint par le code n'arrive pas, mais il faut toucher deux fois.
- ✔️ ✅ **[Moyen] Icône « sous-titres » et interrupteur « surligner » pas clairs** — `ui/coran/EcranCoran.kt:234`. *À faire :* « Traduction » et « Surligner les mots que je connais ».
- ✔️ ✅ **[Moyen] Rien n'indique que les mots et les numéros se touchent** — `ui/coran/EcranCoran.kt:275`. *À faire :* une bulle d'aide, une seule fois.
- ✖️ 📄 **[Moyen] « Tu comprends X % » et le surlignage comptent des mots seulement vus** — `ui/coran/EcranCoran.kt:94`. (voir « Questions pour toi »).
- ✔️ ✅ **[Moyen] Flèches « Mot précédent / suivant » à l'envers du sens de lecture arabe** — `ui/coran/MotDuVerset.kt:141`.
- ✔️ ✅ **[Moyen] Numéro de verset placé de façon irrégulière** — `ui/coran/EcranCoran.kt:286`.
- ✔️ 📄 **[Moyen] « Écouter » sous le mot du verset joue la forme de base** — `ui/coran/MotDuVerset.kt:108`.
- ✔️ ✅ **[Mineur] Boutons Garder et Écouter mal alignés** — `ui/coran/MotDuVerset.kt`.
- ✔️ ✅ **[Mineur] Sens du mot et traduction du verset qui ne concordent pas** — `ui/coran/MotDuVerset.kt`. « Tous les compliments » contre « Louange ».
- ✔️ ✅ **[Mineur] Réessayer après une erreur rejoue un verset déjà entendu** — `ui/coran/EcranCoran.kt:213`.
- ✔️ 📄 **[Mineur] Pause ignorée pendant le chargement du verset suivant** — `audio/Lecteur.kt:97`.
- ✔️ ✅ **[Mineur] Surlignage du mot récité trop serré** — `ui/coran/EcranCoran.kt`.
- ✔️ ✅ **[Mineur] En-tête compact transparent : texte fantôme dessous** — `ui/coran/EcranCoran.kt:140`.
- ✔️ ✅ **[Mineur] Mots arabes sans libellé pour TalkBack** — `ui/coran/EcranCoran.kt:286`.
- ✔️ ✅ **[Mineur] Menu du verset aligné à droite, « Lire depuis ici » ambigu** — `ui/coran/EcranCoran.kt`. *À faire :* « Écouter depuis ce verset ».
- ↪️ ➖ **[Mineur] Calcul du % sur le fil principal** — `ui/coran/EcranCoran.kt:116`. Pas de gel vu ici (vu dans la liste des sourates).
- ↪️ ➖ **[Mineur] Traduction de l'ancienne sourate affichée un instant** — `ui/coran/EcranCoran.kt:113`.
- ✔️ ✅ **[Mineur] La traduction affichée n'est pas nommée** — `ui/coran/EcranCoran.kt:309`.
- ✔️ ✅ **[Mineur] Message d'erreur sans solution proposée** — `audio/Lecteur.kt:146`. *À faire :* « Télécharger pour écouter sans connexion ».
- ✔️ 📄 **[Mineur] La barre affiche le récitateur choisi, pas celui qu'on entend** — `ui/coran/BarreLecture.kt:55`.
- ✔️ ✅ **[Mineur] Pas de saut rapide à un verset dans les longues sourates** — `ui/coran/EcranCoran.kt:200`.
- ✔️ 📄 **[Mineur] Les sons de l'alphabet ne mettent pas la récitation en pause** — `audio/Lecteur.kt:230`.

### 11. Alphabet (6/10)

**Ce que l'utilisateur vient faire :** apprendre à lire l'arabe pas à pas : les 28 lettres par familles de formes (13 leçons), puis les voyelles et signes, puis la lecture de vrais mots. Chaque leçon a une page d'explication et 6 exercices. « Toutes les lettres » sert de tableau de référence à écouter.

**Avis général :** l'onglet est bien construit et fidèle au cahier : pages de lettres riches, sons qui marchent, retour visuel au toucher. Mais son icône est invisible dans la barre du bas, une leçon réussie n'est pas enregistrée si on sort par « retour » alors qu'une leçon ratée est marquée « Faite », et la lecture de mots utilise des signes jamais enseignés. En clair, les tuiles se voient à peine.

**Notes :** clarté 6 · organisation 7 · design 6,5 · couleurs 6,5 · fiabilité 5 · **globale 6**

**Points forts :**
- Fidèle au cahier (§10) : sélecteur, 13 familles, 3 étapes, compteur, « À faire maintenant » qui avance.
- Parcours très court.
- Les sons marchent ; la case s'allume avec la syllabe entendue.
- Pages de lettres riches et lisibles.
- Page « Voyelles et signes » bien découpée, explications simples.
- Exercices agréables, sens du mot montré après la réponse.
- Mode sombre cohérent et doux.
- Tutoiement, textes courts, sans faute.

**Problèmes :**
- ✔️ ✅ **[Bloquant] L'icône de l'onglet Alphabet est invisible dans la barre du bas** — `ui/IconesOnglets.kt:64`. (défaut commun, priorité n° 2).
- ✔️ ✅ **[Important] Leçon non validée si on quitte l'écran de score par retour** — `ui/alphabet/LeconAlphabet.kt:234`.
- ✔️ ✅ **[Important] La lecture de mots et la page des voyelles utilisent des signes jamais enseignés** — `ui/alphabet/LeconAlphabet.kt:219`. ة, hamza, alif muet…
- ↪️ ✅ **[Moyen] Leçon marquée « Faite » même avec un mauvais score** — `ui/alphabet/LeconAlphabet.kt:237`. (voir « Questions pour toi »).
- ✔️ ✅ **[Moyen] Mode clair : tuiles presque invisibles** — `ui/theme/Theme.kt:83`.
- ✔️ ✅ **[Moyen] Message « Leçon terminée » violet pâle, hors palette** — `ui/theme/Theme.kt:66`.
- ✔️ ✅ **[Moyen] Le retour en plein exercice ferme toute la leçon** — `ui/alphabet/LeconAlphabet.kt:81`. *À faire :* revenir à la page d'explication.
- ✔️ ✅ **[Moyen] Aperçus arabes minuscules et « … » mal placé** — `ui/alphabet/EcranAlphabet.kt:141`.
- ✔️ ✅ **[Moyen] « Toutes les lettres » : sélecteur a · i · ou et ordre de lecture non expliqués** — `ui/alphabet/EcranAlphabet.kt:150`.
- ✔️ ✅ **[Moyen] Lettres à l'envers dans « Une voyelle suivie de ا, ي ou و »** — `ui/alphabet/LeconAlphabet.kt:150`.
- ✔️ ✅ **[Moyen] Voyelles courtes : trois haut-parleurs identiques collés à gauche** — `ui/alphabet/LeconAlphabet.kt:162`.
- ✔️ ✅ **[Moyen] « Lis des mots de ta liste » : ambigu, sans intro, sans son** — `ui/alphabet/EcranAlphabet.kt:146`. *À faire :* « Lis des mots fréquents du Coran ».
- ✔️ ✅ **[Moyen] Deux façons d'écrire la prononciation** — `ui/alphabet/Lettres.kt:249`. (voir « Questions pour toi »).
- ✔️ ✅ **[Moyen] Voyelle posée sur un alif nu (اَ au lieu de أَ)** — `ui/alphabet/Lettres.kt:256`. À faire relire par quelqu'un qui lit l'arabe.
- ✔️ ✅ **[Mineur] Leçon alif : la même question trois fois, des leurres inconnus** — `ui/alphabet/LeconAlphabet.kt:194`.
- ✔️ ✅ **[Mineur] Page de leçon sans vrai titre, « alif · « — » »** — `ui/alphabet/LeconAlphabet.kt:85`.
- ✔️ ✅ **[Mineur] Texte faux et serré sur les lettres qui ne se lient pas** — `ui/alphabet/LeconAlphabet.kt:137`.
- ✔️ ✅ **[Mineur] « Leçons / Toutes les lettres » oublié en changeant d'onglet** — `ui/alphabet/EcranAlphabet.kt:84`.
- ✔️ ✅ **[Mineur] « Toutes les lettres » colle au bord du sélecteur en grande police** — `ui/alphabet/EcranAlphabet.kt:103`.
- ↪️ ➖ **[Mineur] Boutons de syllabes et cases du tableau** — `ui/alphabet/LeconAlphabet.kt:112`. Pas de coupure vue à 130 %.
- ✔️ ✅ **[Mineur] Activer l'onglet : seul l'interrupteur réagit** — `ui/reglages/EcranReglages.kt`.
- ✔️ 📄 **[Mineur] TalkBack : tuiles et cases sans description compréhensible** — `ui/alphabet/EcranAlphabet.kt:135`.
- ✔️ 📄 **[Mineur] Bandeau « Télécharge le pack son » sans signe d'action, carte « Bravo » mal alignée** — `ui/alphabet/EcranAlphabet.kt:233`.
- ✔️ 📄 **[Mineur] Pas d'explication après une erreur dans les exercices de voyelles** — `ui/alphabet/LeconAlphabet.kt:213`.

### 12. Réglages (6,5/10)

**Ce que l'utilisateur vient faire :** changer une seule chose rapidement : rythme, objectif, rappel et son heure, apparence (palette, clair ou sombre, taille de l'arabe, phonétique), traduction, récitateur, Sons hors ligne, sauvegarde de la progression, signalement d'erreur, crédits, et dans « Avancé » l'onglet Alphabet ou le flou.

**Avis général :** l'écran est bien organisé et tout fonctionne : chaque réglage testé a bien son effet ailleurs dans l'appli. Le défaut le plus gênant touche le rappel, qui paraît actif sans permission de notifications. Sur l'émulateur, on voit aussi l'icône Alphabet invisible, des boutons coupés en grande police, une licence Tanzil brute en anglais dans les crédits, des tuiles pâles en clair et des messages d'erreur techniques.

**Notes :** clarté 7 · organisation 8 · design 6 · couleurs 6,5 · fiabilité 6 · **globale 6,5**

**Points forts :**
- Regroupement clair et justifié.
- Sous-titres concrets et tutoyés.
- Tout s'applique tout de suite, et chaque réglage testé a son effet ailleurs.
- L'aperçu « كِتَاب » grandit en direct.
- Panneaux de choix propres.
- Export et import qui marchent ; un fichier abîmé ne change rien.
- Rappel bien programmé.
- Tuiles bien détachées en sombre.
- « Signaler une erreur » ouvre l'appli d'e-mail.

**Problèmes :**
- ✔️ ✅ **[Important] Rappel : interrupteur « actif » sans permission, ou sans effet quand elle est refusée** — `ui/reglages/Reglages.kt:146`. *À faire :* vérifier la permission à chaque retour, « Les notifications sont coupées » et « Ouvrir les réglages ».
- ✔️ ✅ **[Important] Icône de l'onglet Alphabet invisible** — `ui/IconesOnglets.kt:65`. (défaut commun).
- ✔️ ✅ **[Important] Boutons segmentés coupés (« Automatiq »)** — `ui/reglages/Reglages.kt:304`. *À faire :* « Auto / Clair / Sombre », « Française / Académique », exemple dans le sous-titre.
- ✔️ ✅ **[Important] Crédits : licence Tanzil brute, en anglais, avec des # et des ====** — `ui/reglages/APropos.kt:47`. *À faire :* résumé français et lien ; à faire dans `pipeline/construire.py`.
- ✔️ ✅ **[Important] Interrupteurs : seule la pastille réagit, TalkBack ne sait pas ce qu'elle règle** — `ui/composants/Composants.kt:237`.
- ✔️ ✅ **[Moyen] Grande police : le texte touche l'interrupteur** — `ui/composants/Composants.kt:255`.
- ✔️ ✅ **[Moyen] Mode clair : tuiles à peine visibles** — `ui/composants/Composants.kt:231`.
- ✔️ ✅ **[Moyen] Messages d'erreur d'import techniques, en anglais, qui recopient le fichier** — `ui/reglages/Reglages.kt:291`. *À faire :* « Ce fichier n'est pas une sauvegarde Fahimtu, ou il est abîmé. Ta progression n'a pas changé. »
- ✔️ ✅ **[Moyen] Flou coupé : la fiche laisse voir l'écran de derrière, net** — `ui/mots/Fiche.kt:181`. *À faire :* fond opaque quand le flou est coupé.
- ✔️ ✅ **[Moyen] Crédits incomplets : les sons ne sont pas cités** — `ui/reglages/APropos.kt:50`.
- ✔️ ✅ **[Moyen] Phonétique : l'exemple ne montre pas la différence** — `ui/reglages/Reglages.kt:182`.
- ✔️ ✅ **[Moyen] « 1 mots » et « 1 nouveaux mots par jour »** — `ui/reglages/Reglages.kt:126`. Aussi dans la notification.
- ✔️ 📄 **[Moyen] Export et import faits sur le fil principal** — `ui/reglages/Reglages.kt:98`.
- ✔️ 📄 **[Moyen] La notification ouvre une deuxième copie de l'appli** — `rappel/Rappel.kt:89`.
- ✔️ 📄 **[Moyen] Les curseurs sont mal lus par TalkBack** — `ui/reglages/Reglages.kt:174`.
- ✔️ ✅ **[Mineur] Rythme personnalisé : le 4e bouton devient « 1 », après le « 15 »** — `ui/reglages/Reglages.kt:127`.
- ✔️ ✅ **[Mineur] Rappel : l'heure fixe demande deux étapes, la tuile automatique ressemble à un bouton** — `ui/reglages/Reglages.kt:140`.
- ✔️ ✅ **[Mineur] Sélecteur d'heure : cadran seul, sans saisie au clavier** — `ui/reglages/Reglages.kt:265`.
- ✔️ ✅ **[Mineur] Traduction et récitateur : des noms sans explication** — `ui/reglages/Reglages.kt:228`. *À faire :* une ligne par choix (« Récitation lente, idéale pour apprendre »…), écoute d'essai.
- ✔️ ✅ **[Mineur] Icônes en double ou peu parlantes** — `ui/reglages/Reglages.kt:209`.
- ✔️ ✅ **[Mineur] Écran Crédits : mise en page différente du reste, note interne sur QUL** — `ui/reglages/APropos.kt:34`.
- ✔️ ✅ **[Mineur] Flash crème au lancement en mode sombre** — (thème de démarrage).
- ✔️ 📄 **[Mineur] Requête en base à chaque recomposition** — `ui/reglages/Reglages.kt:156`.
- ✖️ 📄 **[Mineur] Rappel retardé quand le téléphone est en veille profonde** — `rappel/Rappel.kt:62`.
- ✔️ 📄 **[Mineur] « Effets de flou » affiché activé sous Android 12 alors qu'il n'existe pas** — `ui/reglages/Reglages.kt:221`.

### 13. Sons hors ligne (4,5/10)

**Ce que l'utilisateur vient faire :** avoir les sons sans Internet : télécharger les packs « Alphabet » et « Mots » (souvent après le message « pack non téléchargé »), télécharger la récitation de son récitateur en entier ou sourate par sourate, voir la place prise, supprimer ce qu'il ne veut plus.

**Avis général :** l'écran est court et bien rangé, et télécharger ne demande qu'une touche. Mais c'est l'écran le moins fiable : « Arrêter » efface toute la récitation, « Tout supprimer » efface sans demander, une sourate annulée ou en erreur ne peut plus être retéléchargée, « Wi-Fi uniquement » laisse passer les données mobiles, la taille annoncée est deux fois trop basse, et rien ne dit « installé ».

**Notes :** clarté 5,5 · organisation 6 · design 5,5 · couleurs 7,5 · fiabilité 3 · **globale 4,5**

**Points forts :**
- Trois groupes nets, mêmes tuiles que les Réglages.
- Une touche pour télécharger, une croix pour annuler.
- Le rond de progression d'une sourate avance vraiment.
- « Sans téléchargement, la récitation passe par Internet » : clair.
- Panneau de choix du récitateur propre.
- Sans Wi-Fi, appuyer sur Télécharger affiche un message clair.
- Couleurs du thème, lisible en clair et en sombre.
- Rien ne déborde à 130 %.
- Gros travail disque fait en arrière-plan ; packs installés proprement.

**Problèmes :**
- ✔️ ✅ **[Important] Une erreur réseau casse la ligne de la sourate et fait disparaître le bouton** — `ui/reglages/EcranTelechargements.kt:175`. Nom écrit lettre par lettre, erreur en anglais. *À faire :* erreur courte sous le nom, bouton « Réessayer ».
- ✔️ ✅ **[Important] « Arrêter » efface toute la récitation déjà téléchargée** — `ui/reglages/EcranTelechargements.kt:157`.
- ✔️ ✅ **[Important] « Tout supprimer » efface la récitation sans demander** — `ui/reglages/EcranTelechargements.kt:162`.
- ✔️ ✅ **[Important] Une sourate annulée ne peut plus être téléchargée, même avec un autre récitateur** — `audio/Telechargements.kt:160`.
- ✔️ ✅ **[Important] « Wi-Fi uniquement » ne protège pas des données mobiles** — `ui/reglages/EcranTelechargements.kt:83`.
- ✔️ ✅ **[Important] Taille annoncée environ deux fois trop basse** — `ui/reglages/EcranTelechargements.kt:146`.
- ✔️ ✅ **[Important] Rien ne dit clairement « installé »** — `ui/reglages/EcranTelechargements.kt:121`.
- ✔️ ✅ **[Moyen] Messages d'erreur techniques, en anglais** — `audio/Telechargements.kt:122`. *À faire :* « Pas de connexion, réessaie plus tard ».
- ✔️ ✅ **[Moyen] Pas d'avancement global pour « Toute la récitation »** — `audio/Telechargements.kt:156`.
- ✔️ ✅ **[Moyen] La liste des sourates casse le style des groupes** — `ui/reglages/EcranTelechargements.kt:167`. « 0 téléchargées » au lieu de « 0 téléchargée ».
- ✔️ ✅ **[Moyen] Interrupteur « Wi-Fi uniquement » : seul le petit bouton réagit** — `ui/reglages/EcranTelechargements.kt:99`.
- ✔️ 📄 **[Moyen] État des téléchargements perdu quand plusieurs se font en même temps** — `audio/Telechargements.kt:85`.
- ✔️ 📄 **[Moyen] Téléchargements longs sans service ni notification** — `audio/Telechargements.kt:35`.
- ✔️ 📄 **[Moyen] Un fichier coupé en route peut être compté comme bon** — `audio/Telechargements.kt:244`.
- ✔️ ✅ **[Mineur] Icônes d'action pas alignées, la ligne saute** — `ui/reglages/EcranTelechargements.kt:159`.
- ✔️ ✅ **[Mineur] Mode clair : tuiles mal distinguées, icônes d'action lourdes** — `ui/reglages/EcranTelechargements.kt:216`.
- ✔️ 📄 **[Mineur] Lecture du disque sur le fil principal à chaque recomposition** — `ui/reglages/EcranTelechargements.kt:123`.
- ✔️ 📄 **[Mineur] Changer de récitateur cache un téléchargement en cours** — `ui/reglages/EcranTelechargements.kt:142`.
- ✔️ ✅ **[Mineur] Le message « Pas de Wi-Fi » n'a pas de bouton** — `ui/reglages/EcranTelechargements.kt:84`. *À faire :* « Télécharger quand même ».
- ✔️ 📄 **[Mineur] Valeurs fausses à l'ouverture (0 / 114, 0 Ko)** — `ui/reglages/EcranTelechargements.kt:77`.
- ✔️ 📄 **[Mineur] Boutons sans contexte pour TalkBack** — `ui/reglages/EcranTelechargements.kt:210`.
- ✖️ 📄 **[Mineur] Le pack mis en avant peut clignoter plus tard sans raison** — `ui/reglages/EcranTelechargements.kt:111`.
- ✔️ ✅ **[Mineur] Ordre des groupes et noms des packs peu parlants** — `ui/reglages/EcranTelechargements.kt:98`. *À faire :* packs d'abord ; « Sons de l'alphabet », « Prononciation des mots ».
- ✔️ 📄 **[Mineur] Code mort (imports inutiles, Spacer vide)** — `ui/reglages/EcranTelechargements.kt:218`.

## Questions pour toi

> **Toutes tranchées le 16/12/2026** : les décisions sont dans le cahier des charges (§16, « Décisions après l'audit »). En plus : la troisième couleur de la palette Or (bleu-vert) passe en cuivre.

Seulement les vrais choix de goût ou de direction. Pour chacun, une recommandation claire ; si tu ne dis rien, on part sur la recommandation.

1. **Barre du bas : comment garder les icônes à la même place ?** Aujourd'hui, l'onglet actif s'élargit pour afficher son nom et pousse les autres. Options : (a) tous les onglets ont la même largeur, le nom n'apparaît que dans la capsule active ; (b) le nom sous chaque icône, tout le temps ; (c) la capsule a toujours la largeur du nom le plus long. **Recommandation : (a)**, c'est le plus proche de ce que tu as aujourd'hui, en plus stable.
2. **Où proposer l'onglet Alphabet ?** Il est rangé tout en bas, dans « Avancé ». **Recommandation :** le déplacer dans « Mon apprentissage », et afficher sur l'Accueil un petit message pour ceux qui ont répondu ne pas lire l'arabe.
3. **« Tu comprends X % » : quels mots compter ?** Aujourd'hui, un mot compte dès qu'il a été vu une fois, même raté, et la pastille « 0 mot su » à côté ne compte que les mots retenus trois semaines. **Recommandation :** ne compter que les mots qui tiennent vraiment en mémoire (bien partis et « sus »), garder la phrase « Tu comprends X % du Coran » et retirer la pastille « N mot su » de l'Accueil (le détail reste dans Ma progression).
4. **Première séance : commencer par les petits mots collés ?** Aujourd'hui, la première séance ouvre sur une longue leçon, puis 10 pronoms collés sans aucun son. **Recommandation :** mélanger dès le premier groupe des mots courants qui ont un son (comme min « de » ou Allah) avec 2 petits mots collés, et permettre de passer la leçon.
5. **Questions « Quel mot arabe veut dire cela ? » pour un débutant.** Les quatre choix sont en arabe seul. **Recommandation :** ne pas poser cette question pour les mots jamais appris, et ajouter un bouton son sous chaque choix arabe.
6. **Couleurs selon la nature du mot (bleu, orange, violet, or).** Elles ne sont expliquées nulle part, le rouge des verbes fait penser à une erreur, et le mot change de couleur pendant la séance. **Recommandation :** les garder, mais les accorder à chaque palette, éviter le rouge, ajouter une pastille de couleur dans le menu Nature, et laisser le mot en couleur neutre pendant la séance.
7. **Un seul nom pour les mots gardés.** Jeux dit « Mots gardés », le reste de l'appli dit « Ma liste ». **Recommandation : « Ma liste »** partout.
8. **Écran de choix des jeux trop chargé.** Le cahier (§8) prévoyait une petite puce « Avec : Mes mots ▾ » qui ouvre un panneau ; l'écran actuel montre trois grandes tuiles. **Recommandation :** appliquer la puce prévue au §8 et ajouter le titre « Choisis un jeu ».
9. **Le « +1 » sur l'onglet Mots (cahier §12).** Il ne se voit jamais, et l'animation du mot qui glisse vers l'onglet n'existe pas. **Recommandation :** un petit point sur l'onglet Mots tant que tu n'es pas allé voir tes nouveaux mots gardés, et retirer l'animation du cahier.
10. **Leçons d'alphabet : à partir de quel score une leçon est-elle « Faite » ?** Aujourd'hui, même 2/6 compte. **Recommandation : 4/6** ; en dessous, proposer « Recommencer » ou « Revoir la leçon ».
11. **Prononciation dans l'Alphabet : quelle écriture ?** Aujourd'hui on voit à la fois « dj » et « j », « ḥ » et « h ». **Recommandation :** suivre le réglage Phonétique de l'appli, avec par défaut l'écriture « française », la plus simple (« dj », « h »).
12. **Effet verre de la fiche d'un mot.** En clair, le flou laisse des taches derrière le texte. **Recommandation :** fiche presque opaque (90 à 95 %), et garder le verre pour la barre du bas.
13. **Récitation en arrière-plan.** Aujourd'hui, elle continue appli quittée, sans moyen de l'arrêter. **Recommandation :** la faire marcher comme une appli de musique, avec une notification Pause / Arrêter et une pause automatique pendant un appel.
