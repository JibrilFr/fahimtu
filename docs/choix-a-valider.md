# Choix à valider

Les choix faits sans l'utilisateur pendant le travail en autonomie. Chacun attend sa confirmation ; une fois confirmé, il passe dans le cahier des charges et sort de cette liste.

> **15/12/2026 :** la liste de la phase 0 a été présentée à l'utilisateur, qui n'a soulevé d'objection que sur les n° 14 et 16, réglés plus bas. Selon sa règle (« si je ne réponds pas, je valide »), les autres choix sont **considérés comme validés**, sauf avis contraire.

## Phase 0 (15/12/2026)

### 1. Identité Git des commits
- **Contexte :** Git n'avait ni nom ni e-mail configurés sur le PC.
- **Choix fait :** dans ce dépôt seulement, le nom `JibrilFr` et l'adresse anonyme fournie par GitHub (`…@users.noreply.github.com`). Ton e-mail personnel n'apparaîtra donc jamais dans l'historique public.
- **Autre option :** utiliser ton e-mail personnel.

### 2. Pronoms et homographes corrigés : 451 mots pour 80 %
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

### 3. Catégories : « avant », « après », « tout »… sont des mots outils
- **Contexte :** en grammaire arabe, قَبْل (avant), بَعْد (après), كُلّ (tout), غَيْر (autre que)… sont des noms. Pour un apprenant, ce sont des mots outils.
- **Choix fait :**
  - 16 mots reclassés « mot outil » ;
  - 2 noms de temps remis en « nom » ;
  - liste et raisons dans `donnees/categories_corrections.csv`.
  
  La catégorie de chaque mot est maintenant celle qu'il a dans la majorité de ses occurrences : يَوْم (jour) redevient un nom.
- **Autre option :** suivre strictement la grammaire arabe.

### 4. Kazimirski : source de contrôle des racines douteuses
- **Contexte :** dans le texte numérisé de Kazimirski, le français est lisible, mais l'arabe est mal reconnu. On ne peut donc pas découper automatiquement l'article de chaque racine. L'index de l'Arabic Almanac donne la bonne page, à une page près dans la plupart des cas.
- **Choix fait :**
  - le sens général des racines est rédigé à partir du Wiktionnaire (~320 racines), de la famille de mots et des connaissances du vérificateur ;
  - Kazimirski est consulté pour les cas douteux (`python pipeline/racines.py <racine>` affiche la page) ;
  - la base garde pour chaque racine sa page de Kazimirski et un lien vers le scan.
- **Autre option :** lire Kazimirski pour chacune des ~860 racines. Beaucoup plus long, pour un gain faible sur les racines courantes.

### 5. Explications des 50 petits morceaux, rédigées par Claude
- **Contexte :** il fallait une phrase simple par préfixe ou suffixe (و « et », بِ « par, avec », ـهُمْ « eux, leur »…) et par marque de forme (pluriel, duel…).
- **Choix fait :** rédigées à partir des étiquettes et de la documentation du Quranic Arabic Corpus, dans `donnees/morceaux.json`.
- **À faire si possible :** les faire relire par quelqu'un qui connaît la grammaire arabe.

### 6. Noms français des sourates
- **Contexte :** aucune source téléchargée ne donnait les noms des sourates en français.
- **Choix fait :** les 114 noms sont écrits à la main dans `donnees/sourates.csv`, avec deux colonnes :
  - le nom en transcription française, avec la même convention que la phonétique (Al-Fâtiha, Al-Baqara) ;
  - son sens, avec les titres usuels de Hamidullah (L'Ouverture, La Vache).
- **À vérifier :** une relecture rapide de la liste.

### 7. Noms propres : forme arabe, puis le français entre parenthèses
- **Choix fait :** « Moussa (Moïse) », « Ibrâhîm (Abraham) », « Allah ». C'est l'usage courant chez les musulmans francophones, et ça reste compréhensible pour les autres.
- **Autre option :** seulement la forme française (Moïse), comme Hamidullah.

### 8. Thèmes : une liste fermée de 12
- **Choix fait :** Allah et ses attributs, Foi et culte, Au-delà, Univers et nature, Animaux, Corps humain, Personnes et famille, Temps, Lieux et habitat, Objets et nourriture, Qualités et sentiments, Parole et savoir. Les mots outils et la plupart des verbes n'ont pas de thème.
- **Autre option :** une autre liste, ou des thèmes plus fins.

### 9. Phonétique française : conventions retenues
- **Choix fait :** l'annexe B appliquée telle quelle, plus quelques règles complémentaires :
  - ظ s'écrit « dh », comme ذ (عَظِيم → ‘adhîm) ;
  - l'article s'écrit avec un tiret (al-qamar, ach-chams) ;
  - une voyelle d'appui « i » s'ajoute devant les mots comme اسْم (ism) ;
  - une hamza en début de mot ne s'écrit pas (أَرْض → ard) ;
  - Allah s'écrit « Allâh ».
  
  Le générateur passe 43 tests (`python pipeline/phonetique.py`).
- **Limite connue :** le style français ne distingue pas ح de ه, ni ض de د. Le style académique, lui, les distingue.

### 10. « Sens dans ce verset » : le mot à mot QUL tel quel, pour l'instant
- **Contexte :**
  - La fiche ouverte depuis le Coran affiche le sens du mot dans son verset (« pour les pieux »).
  - La base contient pour chaque mot le mot à mot français de QUL, mais il est parfois très interprétatif (الحمد : « Tous les compliments »).
- **Choix fait :** il est stocké tel quel, et le sens vérifié du mot de base s'affiche juste en dessous. Le contrôle mot par mot des 77 429 occurrences reste à faire.
- **Autre option :** n'afficher que le sens vérifié du mot de base, sans le sens propre à ce verset.

### 11. Conditions d'utilisation de Tanzil acceptées au téléchargement
- **Contexte :** le lien de téléchargement de Tanzil inclut l'acceptation de ses conditions : texte non modifié, mention de la source, lien vers tanzil.net.
- **Choix fait :** accepté, puisque tu avais validé le téléchargement de Tanzil. La mention obligatoire est recopiée dans la base (table `licence`) et dans `CREDITS.md`.

### 12. Formes de base de 15 verbes corrigées
- **Contexte :** dans la version corrigée du corpus qu'on utilise, la forme de base de certains verbes est bizarre : أَحْبَبْ au lieu de أَحَبَّ (« aimer »), يَشْعُرُ (au présent) au lieu de شَعَرَ, مَلَكَتْ (« elle a possédé ») au lieu de مَلَكَ. La fiche affiche cette forme comme « forme de base ».
- **Choix fait :**
  - les 15 verbes concernés dans le palier 80 % sont corrigés à la main (`donnees/formes_de_base.csv`, avec la raison de chaque correction) ;
  - une exception : يَذَرُ (« laisser »), qui n'existe qu'au présent, garde sa forme de présent ;
  - environ 60 autres verbes, au-delà du palier 80 %, ont le même défaut. Ils seront corrigés avec la vérification des paliers 90 et 95 %.
- **Autre option :** chercher la liste d'origine du Quranic Arabic Corpus (téléchargement avec un e-mail), dont les formes de base sont peut-être plus propres.

### 13. Noms propres : orthographe usuelle, sans accents
- **Contexte :** les vérificateurs avaient écrit les noms de façons différentes (« Ibrâhîm », « Moussa », « Fir‘awn »).
- **Choix fait :**
  - une seule orthographe, la plus courante chez les francophones : Ibrahim (Abraham), Moussa (Moïse), Issa (Jésus), Nouh (Noé), Lout (Loth), Youssouf (Joseph), Maryam (Marie), Firaoun (Pharaon), Thamoud, Jahannam (Enfer), Israël (Jacob), Adam ;
  - la prononciation exacte reste visible dans la ligne de phonétique ;
  - pas de mention « déjà connu en français » sur les noms propres, puisque le nom figure déjà dans le sens.
- **Autre option :** la transcription précise avec accents (Ibrâhîm).

### 14. Mots « déjà connus en français » : réglé, ce n'est qu'une aide pour retenir
- **Retenus sans hésitation :** salât, zakât, jannah, dounya, îmân, dîn, dhikr, harâm, nafs, oumma, rizq, khayr, salâm, fitna, âya, kâfir.
- **À confirmer :**
  - **ajr**, **wali**, **hassanate** et **koufr** : courants chez certains, pas chez tous ;
  - **sihr** et **sirât** ;
  - **soubhânallah** : c'est l'expression qui est connue, pas le mot seul ;
  - **âkhira** ;
  - **chahâda**, **chahîd** et **hadîth**, dont le sens courant en français diffère de leur sens dans le Coran (profession de foi / témoignage, martyr / témoin, parole du Prophète / récit). Une note l'explique dans la fiche.
- **Autre option :** ne garder que la liste « sans hésitation ».

### 15. Catégories corrigées pendant la vérification
- **Choix fait :** 9 mots supplémentaires passent en « mot outil » ou en « nom », ajoutés à `donnees/categories_corrections.csv` :
  - أَجْمَع et جَمِيع « tous » ;
  - عَسَى « peut-être » ;
  - أَنَّى « comment, d'où » ;
  - كَيْف « comment » ;
  - ماذا « quoi » ;
  - أَحَد « quelqu'un » ;
  - ذُو « doté de » ;
  - شَيْطان « diable », qui passe de « nom propre » à « nom ».
- **Autre option :** les laisser dans leur catégorie grammaticale.

### 16. Erreur dans Hamidullah (verset 6:24) : réglé, corrigée le 15/12/2026
- **Contexte :** dans la source (QuranEnc), la traduction de Hamidullah du verset 6:24 contient en fait le texte du verset 6:42. J'ai contrôlé les 4 traductions : c'est la seule erreur de ce genre.
- **Choix fait :**
  - on n'a pas le droit de modifier le texte : cette traduction est donc retirée de la base, avec une note (`donnees/erreurs_sources.csv`) ;
  - l'appli affichera une autre traduction pour ce verset.
- **Décision de l'utilisateur (15/12/2026) :** corriger plutôt que retirer, puisque c'est une simple réparation d'erreur. Le bon texte vient de quran.com, qui diffuse la même édition (versets voisins identiques). Une espace manquante est aussi corrigée en 6:42. Tout est tracé dans `donnees/erreurs_sources.csv`.
- **À faire par toi, si tu veux bien :** signaler l'erreur à QuranEnc (formulaire de contact du site). Message possible : « Dans la traduction française de Hamidullah (french_hameedullah), le verset 6:24 contient le texte du verset 6:42. »

### 17. Phonétique : les terminaisons usuelles
- **Choix fait :**
  - ة après un â se lit « t » (salât, zakât, hayât), comme on l'écrit couramment en français ;
  - ـِيّ et ـُوّ en fin de mot deviennent « î » et « oû » (nabî, walî, ‘adoû) dans le style français seulement ; le style académique garde la forme exacte (nabiyy) ;
  - 51 tests passent.

### 18. Thèmes : quelques classements discutables
- دُنْيا (ici-bas) et مَوْت (mort) sont rangés dans « Au-delà », par opposition à l'au-delà.
- Quelques verbes religieux ont un thème (« Foi et culte » : adorer, glorifier, se repentir, demander pardon). Les autres verbes n'en ont pas.
- **À confirmer :** ces deux règles.

### 19. Rattachements à une racine douteux dans le corpus
- Les vérificateurs ont signalé quelques mots que le corpus range sous une racine discutable :
  - مَلَك « ange », rangé sous م ل ك, viendrait plutôt de ل أ ك ;
  - نَصْرانِيّ « chrétien » vient de Nazareth ;
  - مُغِيرَة (100:3) relèverait plutôt de غ و ر.
- **Choix fait :** on garde le classement du corpus, avec une note dans les données. À revoir si on veut les corriger.
