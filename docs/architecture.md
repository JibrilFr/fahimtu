# Organisation de l'appli : écrans, ViewModels et données

Code dans `appli/app/src/main/java/io/github/jibrilfr/fahimtu/`.

## Les trois étages

| Étage | Où | Rôle |
|---|---|---|
| **Données** | `data/`, `audio/`, `review/` | La base des mots (`WordDatabase`, en lecture seule), la progression (`ProgressStore`), les réglages (`SettingsRepository`), les sons. `review/` ne contient que des calculs (révision FSRS, parcours, choix du quiz), sans stockage. |
| **ViewModels** | à côté de leur écran (`ui/session/SessionViewModel.kt`…) | L'état d'un écran complexe et sa logique : ce qui est affiché, ce que fait chaque bouton, les lectures en base en arrière-plan. |
| **Écrans** | `ui/` (Jetpack Compose) | L'affichage. Ils lisent l'état et appellent les fonctions du ViewModel ; ils gardent ce qui ne concerne que l'affichage (animations, défilement, fenêtres « Arrêter ? »). |

`FahimtuApp` (l'`Application`) crée une seule fois les données et les garde pour toute l'appli. `AppContext`
(`ui/AppContext.kt`) rassemble ce que partagent les écrans : la navigation, les messages du bas (« Annuler »),
« Garder », le lecteur, la position dans le Coran. Il vit avec l'interface : un ViewModel ne le garde jamais (il
survit à l'interface et la retiendrait en mémoire).

## Les ViewModels

| ViewModel | Écran | Contenu | Durée de vie |
|---|---|---|---|
| `SessionViewModel` | Séance | Le plan de la séance (`SessionPlan`), le déroulé (cartes, nouveaux mots, quiz), les compteurs, les mots ratés, l'astuce « petits mots collés » | L'écran de la séance |
| `WordsViewModel` | Onglet Mots | Recherche, sélection, filtres, tri, thèmes proposés, liste calculée en arrière-plan | L'activité ; choix gardés dans un `SavedStateHandle` |
| `QuranViewModel` | Lecture d'une sourate | Versets et traduction, lus en base en arrière-plan | L'activité (la sourate reste chargée en changeant d'onglet) |
| `GameViewModel` | Partie de jeu | Préparation (tirage des mots et des questions), réponses données, résultat, record, « Rejouer » | L'écran de la partie |

Règles suivies par chacun :

- l'état est **une data class immuable** exposée en `StateFlow` (`state`) ; l'écran la lit avec
  `collectAsStateWithLifecycle()`. Exception : le texte du champ de recherche des Mots est un état Compose
  (`mutableStateOf`), parce qu'un champ de saisie doit voir chaque lettre tout de suite (recommandation Android) ;
- chaque action de l'utilisateur est **une fonction du ViewModel** (`answerCard`, `select`, `replay`…) ;
- le travail en base ou de calcul se fait dans `viewModelScope`, sur `Dispatchers.IO` (base) ou
  `Dispatchers.Default` (calcul) ; ce répartiteur est un paramètre, que les tests remplacent ;
- les données arrivent par une **petite interface** (`SessionData`, `WordsData`, `QuranData`) ou des fonctions,
  avec une version réelle (`AppSessionData`…) et un faux dans les tests ;
- chaque ViewModel a une `factory(app, …)` (`viewModelFactory { initializer { … } }`) qui prend ce qu'il faut dans
  `FahimtuApp` : pas de framework d'injection. L'écran la reçoit en paramètre par défaut :
  `viewModel: SessionViewModel = viewModel(factory = SessionViewModel.factory(LocalAppContext.current.app, type))` ;
- un ViewModel ne montre rien lui-même : pas de texte, pas de message. Quand une action propose « Annuler », il
  renvoie l'action d'annulation et l'écran affiche le message (`markKnownOnCard` dans la séance).

L'écriture de la progression (`ProgressStore.save`) reste immédiate, sur le fil principal, comme avant : la
progression garde ses cartes en mémoire et l'étape suivante les relit aussitôt (un mot marqué « su » puis annulé).

### Durée de vie

- Les onglets (Mots, Coran) utilisent le propriétaire par défaut, l'activité : leur ViewModel survit aux
  changements d'onglet et à une recréation de l'activité.
- Chaque écran ouvert par-dessus les onglets (séance, partie…) a ses propres ViewModels
  (`rememberViewModelStoreOwner()` dans `ui/ScreenStack.kt`) : ils vivent aussi longtemps que l'écran, animation de
  sortie comprise, et sont effacés quand il disparaît. Rouvrir une séance repart donc de zéro, comme avant.
- Quand Android ferme l'appli en arrière-plan, la navigation (onglet, écrans ouverts) et les choix des Mots
  reviennent ; une séance ou une partie rouverte repart de son début (comme avant).

## Quand créer un ViewModel

Oui, quand un écran :

- a une **logique** qui mérite des tests (déroulé d'une séance, filtres et tri) ;
- **lit la base ou des fichiers** et doit montrer un chargement ;
- a un état qui doit **survivre** à un changement d'onglet ou à une recréation de l'activité.

Non, pour un écran simple ou un petit composant : `remember` / `rememberSaveable` suffisent (réglages, À propos,
boutons, fenêtres de confirmation). Ce qui dépend de la mise en page (position de défilement, suivi du verset récité,
animations) reste dans l'écran, même s'il a un ViewModel.

Les tests des ViewModels sont dans `appli/app/src/test/` (`SessionViewModelTest`, `WordsViewModelTest`,
`ScreenViewModelsTest`) ; ils utilisent `kotlinx-coroutines-test` (`StandardTestDispatcher`, `Dispatchers.setMain`)
et des faux des données.
