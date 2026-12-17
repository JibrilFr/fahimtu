package io.github.jibrilfr.fahimtu.ui.mots

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jibrilfr.fahimtu.data.Category
import io.github.jibrilfr.fahimtu.data.IndexedWord
import io.github.jibrilfr.fahimtu.data.Status
import io.github.jibrilfr.fahimtu.data.Word
import io.github.jibrilfr.fahimtu.data.WordSearch
import io.github.jibrilfr.fahimtu.review.ReviewCard
import io.github.jibrilfr.fahimtu.ui.LocalAppContext
import io.github.jibrilfr.fahimtu.ui.Screen
import io.github.jibrilfr.fahimtu.ui.components.ArabicText
import io.github.jibrilfr.fahimtu.ui.components.InfoBubble
import io.github.jibrilfr.fahimtu.ui.components.LocalBottomPadding
import io.github.jibrilfr.fahimtu.ui.components.LocalDisplayOptions
import io.github.jibrilfr.fahimtu.ui.components.MasteryGauge
import io.github.jibrilfr.fahimtu.ui.components.ScreenTitle
import io.github.jibrilfr.fahimtu.ui.components.StatusChip
import io.github.jibrilfr.fahimtu.ui.countLabel
import io.github.jibrilfr.fahimtu.ui.pluralForm
import io.github.jibrilfr.fahimtu.ui.theme.LocalAppColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** [AJOUT] n'est proposé que pour les mots gardés : c'est le seul tri par date d'ajout. */
private enum class Tri(val libelle: String) {
    FREQUENCE("fréquence"),
    ARABE("alphabet arabe"),
    SENS("sens (A → Z)"),
    RECENTS("vus récemment"),
    AJOUT("gardés récemment")
}

/** [explication] : l'infobulle qui s'affiche sous le sélecteur quand on touche le choix. */
internal enum class Selection(val libelle: String, val explication: String) {
    MES_MOTS("Mes mots", "Les mots que tu as déjà vus en séance ou appris, et tes mots gardés."),
    MOTS_GARDES("Mots gardés", "Les mots que tu as gardés avec le marque-page, même s’ils ne sont pas encore appris."),
    TOUS("Tous", "Tous les mots du Coran, y compris ceux que tu n’as pas encore vus.")
}

/**
 * Demande venue d'un autre écran : ouvrir l'onglet Mots sur une sélection précise.
 * Par exemple la tuile « Mots gardés » de Ma progression : `DemandeMots.motsGardes()`, puis on passe à l'onglet Mots.
 */
object DemandeMots {
    internal var selection by mutableStateOf<Selection?>(null)
    internal var statut: Status? = null

    /** L'onglet Mots s'ouvrira sur les mots gardés, sans recherche ni filtre. */
    fun motsGardes() {
        statut = null
        selection = Selection.MOTS_GARDES
    }

    /** L'onglet Mots s'ouvrira sur « Mes mots », filtrés sur ce statut (tuiles « Sus » et « En cours » de Ma progression). */
    fun mesMots(s: Status) {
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
    val statut: Status?,
    val categorie: Category?,
    val theme: String?,
    val tri: Tri
) {
    val filtres: Boolean get() = statut != null || categorie != null || theme != null
}

/** La liste à afficher. Hors du fil principal : la recherche parcourt les 4 805 mots. */
private fun calculer(index: List<IndexedWord>, cartes: Map<Int, ReviewCard>, moments: Map<Int, Long>, k: Criteres): List<Word> {
    // La recherche cherche toujours dans tout le dictionnaire.
    if (k.requete.isNotBlank()) return WordSearch.search(index, k.requete)
    val retenus = index.filter { i ->
        val m = i.word
        val c = cartes[m.id]
        val dansSelection = when (k.selection) {
            Selection.MES_MOTS -> c != null && (c.seen || c.kept)
            Selection.MOTS_GARDES -> c?.kept == true
            Selection.TOUS -> true
        }
        dansSelection && (k.statut == null || (c?.status ?: Status.NEW) == k.statut) &&
            (k.categorie == null || m.category == k.categorie) && (k.theme == null || m.theme == k.theme)
    }
    val tries = when (k.tri) {
        Tri.FREQUENCE -> retenus // l'index suit déjà la fréquence (identifiant = rang)

        Tri.ARABE -> retenus.sortedBy { it.arabicKey }

        Tri.SENS -> retenus.sortedBy { it.meaningKey }

        // Le jour d'abord, puis, pour les mots du même jour, le moment de la dernière réponse (ou du « Je le connais
        // déjà » : un mot marqué connu sans avoir été répondu remonte aussi en tête).
        Tri.RECENTS -> {
            val cles = retenus.associate { i -> i.word.id to (cartes[i.word.id]?.recentlySeenKeys(moments[i.word.id]) ?: (-1L to -1L)) }
            retenus.sortedWith(
                compareByDescending<IndexedWord> { cles.getValue(it.word.id).first }.thenByDescending { cles.getValue(it.word.id).second }
            )
        }

        Tri.AJOUT -> retenus.sortedByDescending { cartes[it.word.id]?.keptAt ?: -1 }
    }
    return tries.map { it.word }
}

/** Onglet Mots : le dictionnaire (cahier des charges, §7). */
@Composable
fun EcranMots() {
    val ctx = LocalAppContext.current
    val cartes by ctx.progress.cards.collectAsStateWithLifecycle()
    var requete by rememberSaveable { mutableStateOf("") }
    var selection by rememberSaveable { mutableStateOf(Selection.MES_MOTS) }
    var statut by rememberSaveable { mutableStateOf<Status?>(null) }
    var categorie by rememberSaveable { mutableStateOf<Category?>(null) }
    var theme by rememberSaveable { mutableStateOf<String?>(null) }
    var tri by rememberSaveable { mutableStateOf(Tri.FREQUENCE) }
    val etatListe = rememberLazyListState()
    val focus = LocalFocusManager.current
    // Le choix du sélecteur dont l'infobulle est affichée (null : aucune).
    var infobulle by remember { mutableStateOf<Selection?>(null) }

    fun choisirSelection(s: Selection) {
        selection = s
        if (tri == Tri.AJOUT && s != Selection.MOTS_GARDES) tri = Tri.FREQUENCE
    }

    fun retirerFiltres() {
        statut = null
        categorie = null
        theme = null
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
    io.github.jibrilfr.fahimtu.ui.ScrollToTopEffect { etatListe.animateScrollToItem(0) }

    // La pastille de l'onglet Mots compte les mots gardés pas encore regardés : les voir la remet à zéro
    // (aussi pour un mot gardé pendant qu'on regarde déjà « Mots gardés »).
    val gardesNonVus = remember(cartes, ctx.keptSeenUntil) { ctx.unseenKeptCount(cartes) }
    val nbGardes = remember(cartes) { cartes.values.count { it.kept } }
    LaunchedEffect(selection, gardesNonVus) { if (selection == Selection.MOTS_GARDES) ctx.markKeptWordsSeen() }

    // ------------------------------------------------------------ la liste, calculée en arrière-plan
    val criteres = Criteres(requete.trim(), selection, statut, categorie, theme, tri)
    var liste by remember {
        // Premier affichage : calcul direct si les mots sont prêts (quelques millisecondes), pour retrouver la position.
        mutableStateOf(
            if (ctx.database.searchIndexReady) calculer(ctx.database.searchIndex, cartes, ctx.progress.lastAnswerTimes, criteres) else null
        )
    }
    var criteresAffiches by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(criteres, cartes) {
        if (criteres.requete.isNotEmpty() && liste != null) delay(DELAI_FRAPPE)
        val moments = ctx.progress.lastAnswerTimes
        val nouvelle = withContext(Dispatchers.Default) { calculer(ctx.database.searchIndex, cartes, moments, criteres) }
        liste = nouvelle
        // Nouvelle recherche ou nouveaux filtres : on revient en haut. Un mot gardé ou révisé ne fait pas bouger la liste.
        val signature = criteres.toString()
        if (criteresAffiches != null && criteresAffiches != signature &&
            (etatListe.firstVisibleItemIndex > 0 || etatListe.firstVisibleItemScrollOffset > 0)
        ) {
            etatListe.scrollToItem(0)
        }
        criteresAffiches = signature
    }
    // L'infobulle se ferme dès que la liste bouge, ou quand le sélecteur disparaît (recherche).
    LaunchedEffect(etatListe.isScrollInProgress, requete.isBlank()) {
        if (etatListe.isScrollInProgress || requete.isNotBlank()) infobulle = null
    }
    // Faire défiler la liste range le clavier.
    LaunchedEffect(etatListe) {
        etatListe.interactionSource.interactions.collect { if (it is DragInteraction.Start) focus.clearFocus() }
    }

    val themes = remember(ctx.database, categorie, theme) {
        // Seulement les thèmes qui existent pour la nature choisie (les thèmes sont surtout posés sur les noms).
        (ctx.database.words.filter { categorie == null || it.category == categorie }.mapNotNull { it.theme } + listOfNotNull(theme))
            .distinct().sorted()
    }
    val tris = Tri.entries.filter { it != Tri.AJOUT || selection == Selection.MOTS_GARDES }
    val couleurs = LocalAppColors.current

    Column(Modifier.fillMaxSize()) {
        // En-tête fixe : le titre et la recherche restent visibles quand on fait défiler la liste.
        Column(Modifier.fillMaxWidth().statusBarsPadding().padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp)) {
            ScreenTitle("Mots", Modifier.padding(start = 4.dp, bottom = 12.dp))
            ChampRecherche(requete, { requete = it }, surValider = { focus.clearFocus() })
        }
        LazyColumn(
            Modifier.fillMaxSize(),
            state = etatListe,
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = LocalBottomPadding.current)
        ) {
            if (requete.isBlank()) {
                // Explique la pastille à chiffre de l'onglet Mots : des mots gardés pas encore regardés.
                if (gardesNonVus > 0 && selection != Selection.MOTS_GARDES) {
                    item(key = "gardes_non_vus") {
                        BandeauGardes(gardesNonVus) { choisirSelection(Selection.MOTS_GARDES) }
                    }
                }
                item(key = "selection") {
                    Box {
                        // Hauteur commune : si un libellé passe à la ligne (petit écran, grande police), toute la
                        // rangée grandit et les trois choix gardent la même hauteur, texte centré.
                        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                            Selection.entries.forEachIndexed { i, s ->
                                // « Mots gardés (2) » : le nombre de mots gardés. L'espace insécable garde « (2) »
                                // collé à « gardés » quand le libellé passe à la ligne.
                                val libelle = if (s == Selection.MOTS_GARDES && nbGardes > 0) "${s.libelle}\u00A0($nbGardes)" else s.libelle
                                SegmentedButton(
                                    selected = selection == s,
                                    onClick = {
                                        focus.clearFocus()
                                        choisirSelection(s)
                                        infobulle = s
                                    },
                                    shape = SegmentedButtonDefaults.itemShape(i, Selection.entries.size),
                                    modifier = Modifier.fillMaxHeight()
                                    // Coche sur le choix actif, comme les autres sélecteurs de l'appli.
                                ) { Text(libelle, textAlign = TextAlign.Center, maxLines = 3) }
                            }
                        }
                        // L'explication du choix touché, juste dessous, la flèche au milieu de ce choix.
                        val n = Selection.entries.size
                        InfoBubble(
                            text = infobulle?.explication,
                            pointer = ((infobulle?.ordinal ?: 0) * 2 + 1) / (2f * n),
                            onDismiss = { infobulle = null }
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                }
                item(key = "filtres") {
                    // Une seule rangée de puces, qui défile de côté si elle dépasse (fondu sur le bord).
                    RangeeDefilante(Modifier.padding(bottom = 8.dp)) {
                        Menu(
                            titre = "Statut",
                            options = listOf(Status.LEARNED.label, Status.LEARNING.label),
                            choisi = when (statut) {
                                Status.LEARNED -> 0;
                                Status.LEARNING -> 1;
                                else -> null
                            },
                            tous = "Tous les statuts",
                            entete = "« Su » : retenu au moins trois semaines, ou déjà connu. « En cours » : en train d’être appris."
                        ) { i ->
                            statut = when (i) {
                                0 -> Status.LEARNED;
                                1 -> Status.LEARNING;
                                else -> null
                            }
                        }
                        Menu(
                            titre = "Nature",
                            options = Category.entries.map { it.plural },
                            choisi = categorie?.ordinal,
                            tous = "Toutes les natures",
                            pastilles = Category.entries.map { couleurs.categoryColor(it) },
                            entete = "La couleur de l’arabe montre la nature du mot."
                        ) { i -> categorie = i?.let { Category.entries[it] } }
                        Menu(
                            titre = "Thème",
                            options = themes,
                            choisi = theme?.let { themes.indexOf(it) }?.takeIf { it >= 0 },
                            tous = "Tous les thèmes"
                        ) { i -> theme = i?.let { themes[it] } }
                        Menu(
                            titre = "Tri",
                            // Le tri par défaut (fréquence) ne s'affiche pas : la puce reste courte.
                            libelle = if (tri == Tri.FREQUENCE) "Tri" else "Tri : ${tri.libelle}",
                            options = tris.map { it.libelle },
                            choisi = tris.indexOf(tri),
                            entete = "Trier par"
                        ) { i -> tri = tris[i ?: 0] }
                    }
                }
            } else {
                liste?.takeIf { it.isNotEmpty() }?.let { l ->
                    item(key = "nombre") {
                        Text(
                            if (l.size >= WordSearch.MAX_RESULTS) {
                                "Les ${l.size} premiers mots trouvés"
                            } else {
                                "${countLabel(l.size, "mot")} ${pluralForm(l.size, "trouvé")}"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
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
                            MessageVide(
                                "Tu n’as encore vu aucun mot. Lance ta première séance depuis l’Accueil, ou regarde « Tous les mots »."
                            )

                        else -> MessageVide("Aucun mot.")
                    }
                }
            }
            if (l !=
                null
            ) {
                items(l, key = { it.id }) { m -> LigneMot(m, cartes[m.id] ?: ReviewCard(m.id)) { ctx.nav.open(Screen.WordSheet(m.id)) } }
            }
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
            imeAction = ImeAction.Search
        ),
        keyboardActions = KeyboardActions(onSearch = { surValider() }),
        colors = TextFieldDefaults.colors(
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        )
    )
}

/**
 * « 2 mots gardés depuis ta dernière visite · Voir » : explique la pastille à chiffre de l'onglet Mots.
 * Le toucher ouvre « Mots gardés », ce qui remet la pastille à zéro.
 */
@Composable
private fun BandeauGardes(n: Int, voir: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().padding(bottom = 12.dp).clip(RoundedCornerShape(20.dp)).background(c.primaryContainer)
            .clickable(onClickLabel = "Voir les mots gardés", role = Role.Button, onClick = voir)
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Rounded.Bookmark, null, tint = c.onPrimaryContainer, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Text(
            "${countLabel(n, "mot gardé", "mots gardés")} depuis ta dernière visite",
            style = MaterialTheme.typography.bodyMedium,
            color = c.onPrimaryContainer,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(12.dp))
        Text("Voir", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = c.primary)
    }
}

/**
 * Une rangée de puces qui défile de côté quand elle dépasse. Elle va d'un bord à l'autre de l'écran (par-dessus
 * la marge [marge] de la liste) et s'estompe sur le bord où il reste des puces à voir.
 */
@Composable
private fun RangeeDefilante(modifier: Modifier = Modifier, marge: Dp = 16.dp, contenu: @Composable RowScope.() -> Unit) {
    val defilement = rememberScrollState()
    Row(
        modifier
            .layout { mesurable, contraintes ->
                if (!contraintes.hasBoundedWidth) {
                    val p = mesurable.measure(contraintes)
                    return@layout layout(p.width, p.height) { p.place(0, 0) }
                }
                val extra = (marge * 2).roundToPx()
                val p =
                    mesurable.measure(contraintes.copy(minWidth = contraintes.minWidth + extra, maxWidth = contraintes.maxWidth + extra))
                layout(contraintes.maxWidth, p.height) { p.place(-extra / 2, 0) }
            }
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                val fondu = 28.dp.toPx()
                if (defilement.canScrollBackward) {
                    drawRect(
                        Brush.horizontalGradient(listOf(Color.Transparent, Color.Black), startX = 0f, endX = fondu),
                        size = Size(fondu, size.height),
                        blendMode = BlendMode.DstIn
                    )
                }
                if (defilement.canScrollForward) {
                    drawRect(
                        Brush.horizontalGradient(listOf(Color.Black, Color.Transparent), startX = size.width - fondu, endX = size.width),
                        topLeft = Offset(size.width - fondu, 0f),
                        size = Size(fondu, size.height),
                        blendMode = BlendMode.DstIn
                    )
                }
            }
            .horizontalScroll(defilement)
            .padding(horizontal = marge),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = contenu
    )
}

/** Petit rond de couleur (nature d'un mot). */
@Composable
private fun Pastille(couleur: Color) {
    Box(Modifier.size(12.dp).clip(CircleShape).background(couleur))
}

/**
 * Une puce qui ouvre un menu. Avec [tous], c'est un filtre : la puce choisie montre le choix (« Nature : Verbes »)
 * et une croix pour l'enlever, et le menu propose [tous] en premier. Sans [tous] (le tri), il y a toujours un choix,
 * et la puce montre [libelle].
 */
@Composable
private fun Menu(
    titre: String,
    libelle: String = titre,
    options: List<String>,
    choisi: Int?,
    tous: String? = null,
    pastilles: List<Color>? = null,
    entete: String? = null,
    choisir: (Int?) -> Unit
) {
    var ouvert by remember { mutableStateOf(false) }
    val filtreActif = tous != null && choisi != null
    Box {
        FilterChip(
            selected = filtreActif,
            onClick = { ouvert = true },
            label = { Text(if (filtreActif) "$titre : ${options[choisi!!]}" else libelle, maxLines = 1) },
            leadingIcon = if (filtreActif && pastilles != null) {
                { Pastille(pastilles[choisi!!]) }
            } else {
                null
            },
            trailingIcon = {
                if (filtreActif) {
                    Icon(
                        Icons.Rounded.Close,
                        "Retirer le filtre $titre",
                        Modifier.size(18.dp).clip(CircleShape).clickable { choisir(null) }
                    )
                } else {
                    Icon(Icons.Rounded.ArrowDropDown, null)
                }
            }
        )
        DropdownMenu(ouvert, { ouvert = false }) {
            if (entete != null) {
                Text(
                    entete,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.widthIn(max = 260.dp).padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
            val coche: @Composable (Boolean) -> Unit = { oui -> if (oui) Icon(Icons.Rounded.Check, "Choisi", Modifier.size(20.dp)) }
            if (tous != null) {
                DropdownMenuItem(
                    text = { Text(tous) },
                    onClick = {
                        choisir(null)
                        ouvert = false
                    },
                    trailingIcon = { coche(choisi == null) }
                )
            }
            options.forEachIndexed { i, o ->
                DropdownMenuItem(
                    text = { Text(o) },
                    onClick = {
                        choisir(i)
                        ouvert = false
                    },
                    leadingIcon = pastilles?.let { p -> { Pastille(p[i]) } },
                    trailingIcon = { coche(choisi == i) }
                )
            }
        }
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
fun LigneMot(m: Word, carte: ReviewCard, onClick: () -> Unit) {
    val affichage = LocalDisplayOptions.current
    val phonetique = when {
        !affichage.phonetics -> ""
        affichage.academicPhonetics -> m.academicPhonetic
        else -> m.frenchPhonetic
    }
    // Avec TalkBack, la ligne se lit en une seule phrase : « qalb, cœur, 132 fois dans le Coran, en cours ».
    val phrase = listOfNotNull(
        m.frenchPhonetic.takeIf { it.isNotBlank() },
        m.meaning,
        "${m.occurrences} fois dans le Coran",
        carte.status.label.lowercase(),
        "dans les mots gardés".takeIf { carte.kept }
    ).joinToString(", ")
    Row(
        Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(RoundedCornerShape(20.dp))
            .clearAndSetSemantics {
                contentDescription = phrase
                role = Role.Button
                onClick(label = "Ouvrir la fiche") {
                    onClick()
                    true
                }
            }
            .background(MaterialTheme.colorScheme.surfaceContainerLow).clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Colonne de largeur fixe : l'arabe et le sens sont alignés d'une ligne à l'autre.
        Column(Modifier.width(112.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            ArabicText(m.arabic, size = 26f, color = LocalAppColors.current.categoryColor(m.category), lineHeightFactor = 1.6f)
            if (phonetique.isNotBlank()) {
                Text(
                    phonetique,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(m.meaning, style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                "${m.occurrences} fois dans le Coran",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(8.dp))
        // Le marque-page se met sous la pastille, à côté de la jauge : il n'élargit pas la colonne, et le sens
        // garde toute sa place (sans passer à la ligne à cause de lui).
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            StatusChip(carte.status)
            if (carte.kept || carte.status != Status.NEW) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (carte.kept) {
                        Icon(
                            Icons.Rounded.Bookmark,
                            "Dans les mots gardés",
                            Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (carte.status != Status.NEW) MasteryGauge(carte.mastery)
                }
            }
        }
    }
}
