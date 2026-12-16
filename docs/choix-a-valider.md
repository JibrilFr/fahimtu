# Choix à valider

Les choix faits sans l'utilisateur pendant le travail en autonomie. Chacun attend sa confirmation ; une fois confirmé, il passe dans le cahier des charges et sort de cette liste.

Les choix de la phase 0 ont été validés le 15/12/2026 : ils sont dans le cahier des charges, annexe E.

## Phase 1 (16/12/2026)

### 1. Quand un mot devient « Su »
- **Choix :** un mot est « Su » quand FSRS estime qu'on s'en souviendra encore dans 3 semaines (stabilité ≥ 21 jours, comme un mot « mûr » dans Anki). Avec les réglages standard de FSRS, ça arrive après la 2e révision réussie : le mot revient 1 jour, puis 7 jours, puis environ 32 jours après. La jauge de maîtrise montre le chemin vers ce seuil.
- **Autres options :** exiger aussi un nombre minimum de bonnes réponses (par exemple 3), ou un seuil plus long (1 mois).

### 2. « Tu comprends X % des mots du Coran »
- **Choix :** on compte tous les mots déjà vus (en cours, sus, et « je le connais déjà »).
- **Autre option :** ne compter que les mots « Su ». Le chiffre monterait beaucoup plus lentement.

### 3. La leçon « Les petits mots collés »
- **Choix :** une leçon à lire, proposée en haut de l'Accueil tant qu'elle n'est pas faite. Elle présente 9 préfixes (وَ, فَ, بِ, لِ, كَ, سَ, ال, أَ, يَا) et 7 pronoms collés, avec les explications de `donnees/morceaux.json`. Le bouton « J'ai compris » la marque comme faite. Les 11 pronoms qui comptent comme des mots (ـهُ, ـهُمْ, ـكُمْ…) passent en tête de la file des nouveaux mots, juste après Ma liste.
- **Autre option :** des exercices sur les préfixes. Prévu avec les jeux (phase 2) si on le veut.

### 4. Le petit quiz des nouveaux mots
- **Choix :** 4 sens au choix. Les 3 mauvaises réponses sont des mots de même nature et de fréquence proche (rang ± 300), avec un sens différent. Seule la première réponse compte : un mot raté démarre avec une mémoire plus faible, mais revient quand même le lendemain.

### 5. Les révisions de la séance se font dans un seul sens
- **Choix :** arabe → français, comme prévu au §6. Les deux sens arrivent avec le jeu Cartes (phase 2). Un « Pas su » remet la carte en fin de séance (« tout à l'heure ») ; elle revient ensuite le lendemain.

### 6. Le verset d'exemple de chaque mot
- **Choix :** parmi les versets où le mot apparaît, celui dont la traduction de Hamidullah fait environ 90 caractères : assez court pour une carte, assez long pour ne pas être un bout de phrase sorti de son contexte. Calculé par le pipeline (`pipeline/construire.py`, colonne `exemple`).

### 7. La fiche ouverte depuis l'onglet Mots
- **Choix :** elle s'ouvre directement en plein écran (§7 : « sa fiche complète »). L'aperçu réduit, au-dessus de la barre, arrivera avec l'onglet Coran (phase 3), où il sert à garder le verset visible.
- Le bloc « Formes rencontrées » s'affiche si au moins un des deux modules (pluriels, formes des verbes) est activé.

### 8. L'écran « Télécharger les sons » de l'onboarding
- **Choix :** il arrivera avec l'audio (phase 4). L'onboarding de la phase 1 a donc 5 questions au lieu de 6. Si l'alphabet n'est pas connu, l'onglet Alphabet est visible avec « Bientôt disponible », comme Jeux et Coran.

### 9. Le rythme dans les réglages
- **Choix :** un curseur de 1 à 40 nouveaux mots par jour (la « valeur libre » du §11). L'onboarding garde 5, 10 ou 15.

### 10. La durée estimée de la séance
- **Choix :** environ 8 secondes par révision et 40 secondes par nouveau mot (présentation + question du quiz). À ajuster quand on aura mesuré de vraies séances.

### 11. Organisation technique
- **Dossier :** le projet Android est dans `appli/`, pas à la racine. À la racine, Gradle aurait utilisé le dossier `build/`, déjà pris par le pipeline (et `gradle clean` l'aurait vidé).
- **Base de données :** SQLite directement, sans la bibliothèque Room prévue au §15. La base de mots est en lecture seule et la progression n'a que 5 petites tables : Room ajoutait un générateur de code sans rien apporter. La progression est dans une base à part (`progression.db`), les réglages dans les préférences Android.
- **Police :** Amiri Quran (licence OFL) pour tout l'arabe, mots et versets. Le fichier de police est dans le dépôt (`appli/app/src/main/res/font/`), avec sa licence dans `appli/licences/` : c'est une exception à la règle « données tierces dans `sources/` », parce que l'APK en a besoin pour se construire.
- **Base de mots dans l'APK :** la base du pipeline (23 Mo) est copiée dans l'APK à la construction, puis sur le téléphone au premier lancement (quelques secondes, avec « Préparation des mots… »). L'APK de test pèse 30 Mo. On pourra l'alléger plus tard (sens anglais, notes de traduction inutiles dans l'appli).
- **Icône provisoire :** un livre ouvert doré sur fond sombre, en attendant l'icône définitive.
- **Notifications :** l'autorisation n'est demandée que si l'utilisateur accepte le rappel.
