package io.github.jibrilfr.fahimtu.ui.mots

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jibrilfr.fahimtu.donnees.Categorie
import io.github.jibrilfr.fahimtu.donnees.Mot
import io.github.jibrilfr.fahimtu.donnees.MotIndexe
import io.github.jibrilfr.fahimtu.donnees.Recherche
import io.github.jibrilfr.fahimtu.donnees.Statut
import io.github.jibrilfr.fahimtu.revision.Carte
import io.github.jibrilfr.fahimtu.ui.Ecran
import io.github.jibrilfr.fahimtu.ui.LocalContexte
import io.github.jibrilfr.fahimtu.ui.accord
import io.github.jibrilfr.fahimtu.ui.composants.JaugeMaitrise
import io.github.jibrilfr.fahimtu.ui.composants.LocalAffichage
import io.github.jibrilfr.fahimtu.ui.composants.LocalMargeBas
import io.github.jibrilfr.fahimtu.ui.composants.PastilleStatut
import io.github.jibrilfr.fahimtu.ui.composants.TexteArabe
import io.github.jibrilfr.fahimtu.ui.composants.TitreEcran
import io.github.jibrilfr.fahimtu.ui.nombre
import io.github.jibrilfr.fahimtu.ui.theme.LocalCouleurs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** [AJOUT] n'est proposé que pour les mots gardés : c'est le seul tri par date d'ajout. */
private enum class Tri(val libelle: String) {
    FREQUENCE("fréquence"),
    ARABE("alphabet arabe"),
    SENS("sens (A → Z)"),
    RECENTS("vus récemment"),
    AJOUT("gardés récemment"),
}

internal enum class Selection(val libelle: String) { MES_MOTS("Mes mots"), MOTS_GARDES("Mots gardés"), TOUS("Tous les mots") }

/**
 * Demande venue d'un autre écran : ouvrir l'onglet Mots sur une sélection précise.
 * Par exemple la tuile « Mots gardés » de Ma progression : `DemandeMots.motsGardes()`, puis on passe à l'onglet Mots.
 */
object DemandeMots {
    internal var selection by mutableStateOf<Selection?>(null)
    internal var statut: Statut? = null

    /** L'onglet Mots s'ouvrira sur les mots gardés, sans recherche ni filtre. */
    fun motsGardes() {
        statut = null
        selection = Selection.MOTS_GARDES
    }

    /** L'onglet Mots s'ouvrira sur « Mes mots », filtrés sur ce statut (tuiles « Sus » et « En cours » de Ma progression). */
    fun mesMots(s: Statut) {
        statut = s
        selection = Selection.MES_MOTS
    }
}

/** Pause après la dernière lettre tapée avant de chercher : la saisie reste fluide. */
private const val DELAI_FRAPPE = 180L

/** Tout ce qui décide de la liste affichée. */
private data class Criteres(
    val requete: String,
    val selection: Selection,
    val statut: Statut?,
    val categorie: Categorie?,
    val theme: String?,
    val tri: Tri,
) {
    val filtres: Boolean get() = statut != null || categorie != null || theme != null
}

/** La liste à afficher. Hors du fil principal : la recherche parcourt les 4 805 mots. */
private fun calculer(index: List<MotIndexe>, cartes: Map<Int, Carte>, moments: Map<Int, Long>, k: Criteres): List<Mot> {
    // La recherche cherche toujours dans tout le dictionnaire.
    if (k.requete.isNotBlank()) return Recherche.chercher(index, k.requete)
    val retenus = index.filter { i ->
        val m = i.mot
        val c = cartes[m.id]
        val dansSelection = when (k.selection) {
            Selection.MES_MOTS -> c != null && (c.vu || c.garde)
            Selection.MOTS_GARDES -> c?.garde == true
            Selection.TOUS -> true
        }
        dansSelection && (k.statut == null || (c?.statut ?: Statut.NOUVEAU) == k.statut) &&
            (k.categorie == null || m.categorie == k.categorie) && (k.theme == null || m.theme == k.theme)
    }
    val tries = when (k.tri) {
        Tri.FREQUENCE -> retenus // l'index suit déjà la fréquence (identifiant = rang)
        Tri.ARABE -> retenus.sortedBy { it.cleArabe }
        Tri.SENS -> retenus.sortedBy { it.cleSens }
        // Le jour d'abord, puis, pour les mots du même jour, le moment de la dernière réponse (ou du « Je le connais
        // déjà » : un mot marqué connu sans avoir été répondu remonte aussi en tête).
        Tri.RECENTS -> {
            val cles = retenus.associate { i -> i.mot.id to (cartes[i.mot.id]?.clesVuRecemment(moments[i.mot.id]) ?: (-1L to -1L)) }
            retenus.sortedWith(
                compareByDescending<MotIndexe> { cles.getValue(it.mot.id).first }.thenByDescending { cles.getValue(it.mot.id).second }
            )
        }
        Tri.AJOUT -> retenus.sortedByDescending { cartes[it.mot.id]?.gardeLe ?: -1 }
    }
    return tries.map { it.mot }
}

/** Onglet Mots : le dictionnaire (cahier des charges, §7). */
@Composable
fun EcranMots() {
    val ctx = LocalContexte.current
    val cartes by ctx.progression.cartes.collectAsStateWithLifecycle()
    var requete by rememberSaveable { mutableStateOf("") }
    var selection by rememberSaveable { mutableStateOf(Selection.MES_MOTS) }
    var statut by rememberSaveable { mutableStateOf<Statut?>(null) }
    var categorie by rememberSaveable { mutableStateOf<Categorie?>(null) }
    var theme by rememberSaveable { mutableStateOf<String?>(null) }
    var tri by rememberSaveable { mutableStateOf(Tri.FREQUENCE) }
    val etatListe = rememberLazyListState()
    val focus = LocalFocusManager.current

    fun choisirSelection(s: Selection) {
        selection = s
        if (tri == Tri.AJOUT && s != Selection.MOTS_GARDES) tri = Tri.FREQUENCE
    }

    fun retirerFiltres() {
        statut = null; categorie = null; theme = null
    }

    // Ouverture demandée par un autre écran (tuile « Mots gardés » de Ma progression).
    val demande = DemandeMots.selection
    LaunchedEffect(demande) {
        if (demande != null) {
            requete = ""
            retirerFiltres()
            choisirSelection(demande)
            statut = DemandeMots.statut
            DemandeMots.statut = null
            DemandeMots.selection = null
        }
    }
    // Toucher l'onglet Mots quand on y est déjà : retour en haut de la liste.
    io.github.jibrilfr.fahimtu.ui.AuRetourEnHaut { etatListe.animateScrollToItem(0) }

    // La pastille de l'onglet Mots compte les mots gardés pas encore regardés : les voir la remet à zéro.
    LaunchedEffect(selection) { if (selection == Selection.MOTS_GARDES) ctx.motsGardesVus() }

    // ------------------------------------------------------------ la liste, calculée en arrière-plan
    val criteres = Criteres(requete.trim(), selection, statut, categorie, theme, tri)
    var liste by remember {
        // Premier affichage : calcul direct si les mots sont prêts (quelques millisecondes), pour retrouver la position.
        mutableStateOf(
            if (ctx.base.indexRecherchePret) calculer(ctx.base.indexRecherche, cartes, ctx.progression.derniersMoments, criteres) else null
        )
    }
    var criteresAffiches by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(criteres, cartes) {
        if (criteres.requete.isNotEmpty() && liste != null) delay(DELAI_FRAPPE)
        val moments = ctx.progression.derniersMoments
        val nouvelle = withContext(Dispatchers.Default) { calculer(ctx.base.indexRecherche, cartes, moments, criteres) }
        liste = nouvelle
        // Nouvelle recherche ou nouveaux filtres : on revient en haut. Un mot gardé ou révisé ne fait pas bouger la liste.
        val signature = criteres.toString()
        if (criteresAffiches != null && criteresAffiches != signature &&
            (etatListe.firstVisibleItemIndex > 0 || etatListe.firstVisibleItemScrollOffset > 0)
        ) etatListe.scrollToItem(0)
        criteresAffiches = signature
    }
    // Faire défiler la liste range le clavier.
    LaunchedEffect(etatListe) {
        etatListe.interactionSource.interactions.collect { if (it is DragInteraction.Start) focus.clearFocus() }
    }

    val nbSus = remember(cartes) { cartes.values.count { it.statut == Statut.SU } }
    val nbEnCours = remember(cartes) { cartes.values.count { it.statut == Statut.EN_COURS } }
    val themes = remember(ctx.base, categorie, theme) {
        // Seulement les thèmes qui existent pour la nature choisie (les thèmes sont surtout posés sur les noms).
        (ctx.base.mots.filter { categorie == null || it.categorie == categorie }.mapNotNull { it.theme } + listOfNotNull(theme))
            .distinct().sorted()
    }
    val tris = Tri.entries.filter { it != Tri.AJOUT || selection == Selection.MOTS_GARDES }
    val couleurs = LocalCouleurs.current

    Column(Modifier.fillMaxSize()) {
        // En-tête fixe : le titre et la recherche restent visibles quand on fait défiler la liste.
        Column(Modifier.fillMaxWidth().statusBarsPadding().padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp)) {
            TitreEcran("Mots", Modifier.padding(start = 4.dp, bottom = 12.dp))
            ChampRecherche(requete, { requete = it }, surValider = { focus.clearFocus() })
        }
        LazyColumn(
            Modifier.fillMaxSize(),
            state = etatListe,
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = LocalMargeBas.current),
        ) {
            if (requete.isBlank()) {
                item(key = "selection") {
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        Selection.entries.forEachIndexed { i, s ->
                            SegmentedButton(
                                selected = selection == s,
                                onClick = { choisirSelection(s) },
                                shape = SegmentedButtonDefaults.itemShape(i, Selection.entries.size),
                                // Coche sur le choix actif, comme les autres sélecteurs de l'appli ; avec une grande
                                // police, le libellé passe sur deux lignes.
                            ) { Text(s.libelle, textAlign = TextAlign.Center, maxLines = 2) }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }
                item(key = "filtres") {
                    // Toutes les puces sont visibles : elles passent à la ligne au lieu d'être coupées.
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PuceStatut("$nbSus ${accord(nbSus, "su")}", statut == Statut.SU) {
                            statut = if (statut == Statut.SU) null else Statut.SU
                        }
                        PuceStatut("$nbEnCours en cours", statut == Statut.EN_COURS) {
                            statut = if (statut == Statut.EN_COURS) null else Statut.EN_COURS
                        }
                        Menu(
                            titre = "Nature",
                            options = Categorie.entries.map { it.pluriel },
                            choisi = categorie?.ordinal,
                            tous = "Toutes les natures",
                            pastilles = Categorie.entries.map { couleurs.nature(it) },
                            entete = "La couleur de l’arabe montre la nature du mot.",
                        ) { i -> categorie = i?.let { Categorie.entries[it] } }
                        Menu(
                            titre = "Thème",
                            options = themes,
                            choisi = theme?.let { themes.indexOf(it) }?.takeIf { it >= 0 },
                            tous = "Tous les thèmes",
                        ) { i -> theme = i?.let { themes[it] } }
                        Menu(
                            titre = "Tri : ${tri.libelle}",
                            options = tris.map { it.libelle },
                            choisi = tris.indexOf(tri),
                        ) { i -> tri = tris[i ?: 0] }
                    }
                    Spacer(Modifier.height(8.dp))
                }
                item(key = "lecon") { LienLecon { ctx.nav.ouvrir(Ecran.LeconPetitsMots) } }
            } else {
                liste?.takeIf { it.isNotEmpty() }?.let { l ->
                    item(key = "nombre") {
                        Text(
                            if (l.size >= Recherche.MAX_RESULTATS) "Les ${l.size} premiers mots trouvés"
                            else "${nombre(l.size, "mot")} ${accord(l.size, "trouvé")}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 4.dp, bottom = 4.dp),
                        )
                    }
                }
            }
            val l = liste
            if (l != null && l.isEmpty()) {
                item(key = "vide") {
                    when {
                        requete.isNotBlank() -> MessageVide("Aucun mot ne correspond à « ${requete.trim()} ».")
                        criteres.filtres -> MessageVide("Aucun mot pour ces filtres.", "Retirer les filtres") { retirerFiltres() }
                        selection == Selection.MOTS_GARDES ->
                            MessageVide("Tu n’as encore gardé aucun mot. Touche « Garder » sur la fiche d’un mot pour le retrouver ici.")
                        selection == Selection.MES_MOTS ->
                            MessageVide("Tu n’as encore vu aucun mot. Lance ta première séance depuis l’Accueil, ou regarde « Tous les mots ».")
                        else -> MessageVide("Aucun mot.")
                    }
                }
            }
            if (l != null) items(l, key = { it.id }) { m -> LigneMot(m, cartes[m.id] ?: Carte(m.id)) { ctx.nav.ouvrir(Ecran.Fiche(m.id)) } }
        }
    }
}

@Composable
private fun ChampRecherche(requete: String, changer: (String) -> Unit, surValider: () -> Unit) {
    TextField(
        value = requete,
        onValueChange = changer,
        modifier = Modifier.fillMaxWidth(),
        placeholder = { Text("Français, phonétique ou arabe", maxLines = 1, overflow = TextOverflow.Ellipsis) },
        leadingIcon = { Icon(Icons.Rounded.Search, null) },
        trailingIcon = { if (requete.isNotEmpty()) IconButton(onClick = { changer("") }) { Icon(Icons.Rounded.Close, "Effacer") } },
        singleLine = true,
        shape = CircleShape,
        // Touche « loupe », pas de correcteur ni de majuscule automatique.
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.None,
            autoCorrectEnabled = false,
            imeAction = ImeAction.Search,
        ),
        keyboardActions = KeyboardActions(onSearch = { surValider() }),
        colors = TextFieldDefaults.colors(
            focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
    )
}

@Composable
private fun PuceStatut(texte: String, choisie: Boolean, basculer: () -> Unit) {
    FilterChip(
        selected = choisie,
        onClick = basculer,
        label = { Text(texte) },
        leadingIcon = if (choisie) {
            { Icon(Icons.Rounded.Check, null, Modifier.size(18.dp)) }
        } else null,
    )
}

/** Petit rond de couleur (nature d'un mot). */
@Composable
private fun Pastille(couleur: Color) {
    Box(Modifier.size(12.dp).clip(CircleShape).background(couleur))
}

/**
 * Une puce qui ouvre un menu. Avec [tous], c'est un filtre : la puce choisie montre une croix pour l'enlever,
 * et le menu propose [tous] en premier. Sans [tous] (le tri), il y a toujours un choix.
 */
@Composable
private fun Menu(
    titre: String,
    options: List<String>,
    choisi: Int?,
    tous: String? = null,
    pastilles: List<Color>? = null,
    entete: String? = null,
    choisir: (Int?) -> Unit,
) {
    var ouvert by remember { mutableStateOf(false) }
    val filtreActif = tous != null && choisi != null
    Box {
        FilterChip(
            selected = filtreActif,
            onClick = { ouvert = true },
            label = { Text(if (filtreActif) options[choisi!!] else titre) },
            leadingIcon = if (filtreActif && pastilles != null) {
                { Pastille(pastilles[choisi!!]) }
            } else null,
            trailingIcon = {
                if (filtreActif) {
                    Icon(
                        Icons.Rounded.Close, "Retirer le filtre $titre",
                        Modifier.size(18.dp).clip(CircleShape).clickable { choisir(null) },
                    )
                } else Icon(Icons.Rounded.ArrowDropDown, null)
            },
        )
        DropdownMenu(ouvert, { ouvert = false }) {
            if (entete != null) {
                Text(
                    entete,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.widthIn(max = 260.dp).padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
            val coche: @Composable (Boolean) -> Unit = { oui -> if (oui) Icon(Icons.Rounded.Check, "Choisi", Modifier.size(20.dp)) }
            if (tous != null) {
                DropdownMenuItem(
                    text = { Text(tous) },
                    onClick = { choisir(null); ouvert = false },
                    trailingIcon = { coche(choisi == null) },
                )
            }
            options.forEachIndexed { i, o ->
                DropdownMenuItem(
                    text = { Text(o) },
                    onClick = { choisir(i); ouvert = false },
                    leadingIcon = pastilles?.let { p -> { Pastille(p[i]) } },
                    trailingIcon = { coche(choisi == i) },
                )
            }
        }
    }
}

/** Lien vers la leçon : une carte avec une flèche, pour ne pas la confondre avec un filtre. */
@Composable
private fun LienLecon(ouvrir: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 12.dp).clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.secondaryContainer).clickable(onClick = ouvrir)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.School, null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("Leçon : les petits mots collés", style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer)
            Text("« et », « par », « le »… collés au début ou à la fin des mots", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
    }
}

@Composable
private fun MessageVide(texte: String, action: String? = null, agir: () -> Unit = {}) {
    Column(Modifier.fillMaxWidth().padding(vertical = 32.dp, horizontal = 8.dp)) {
        Text(texte, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (action != null) TextButton(onClick = agir, Modifier.padding(top = 8.dp)) { Text(action) }
    }
}

@Composable
fun LigneMot(m: Mot, carte: Carte, onClick: () -> Unit) {
    val affichage = LocalAffichage.current
    val phonetique = when {
        !affichage.phonetique -> ""
        affichage.phonetiqueAcademique -> m.phonetiqueAcad
        else -> m.phonetiqueFr
    }
    // Avec TalkBack, la ligne se lit en une seule phrase : « qalb, cœur, 132 fois dans le Coran, en cours ».
    val phrase = listOfNotNull(
        m.phonetiqueFr.takeIf { it.isNotBlank() },
        m.sens,
        "${m.occurrences} fois dans le Coran",
        carte.statut.libelle.lowercase(),
        "dans les mots gardés".takeIf { carte.garde },
    ).joinToString(", ")
    Row(
        Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(RoundedCornerShape(20.dp))
            .clearAndSetSemantics {
                contentDescription = phrase
                role = Role.Button
                onClick(label = "Ouvrir la fiche") { onClick(); true }
            }
            .background(MaterialTheme.colorScheme.surfaceContainerLow).clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Colonne de largeur fixe : l'arabe et le sens sont alignés d'une ligne à l'autre.
        Column(Modifier.width(112.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            TexteArabe(m.arabe, taille = 26f, couleur = LocalCouleurs.current.nature(m.categorie), interligne = 1.6f)
            if (phonetique.isNotBlank()) {
                Text(
                    phonetique, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(m.sens, style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text("${m.occurrences} fois dans le Coran", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(8.dp))
        // Le marque-page se met sous la pastille, à côté de la jauge : il n'élargit pas la colonne, et le sens
        // garde toute sa place (sans passer à la ligne à cause de lui).
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            PastilleStatut(carte.statut)
            if (carte.garde || carte.statut != Statut.NOUVEAU) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (carte.garde) Icon(Icons.Rounded.Bookmark, "Dans les mots gardés", Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                    if (carte.statut != Statut.NOUVEAU) JaugeMaitrise(carte.maitrise)
                }
            }
        }
    }
}
