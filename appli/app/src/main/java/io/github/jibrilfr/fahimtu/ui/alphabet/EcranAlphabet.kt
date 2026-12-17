package io.github.jibrilfr.fahimtu.ui.alphabet

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import io.github.jibrilfr.fahimtu.ui.Contexte
import io.github.jibrilfr.fahimtu.ui.Ecran
import io.github.jibrilfr.fahimtu.ui.LocalContexte
import io.github.jibrilfr.fahimtu.ui.composants.LocalAffichage
import io.github.jibrilfr.fahimtu.ui.composants.LocalMargeBas
import io.github.jibrilfr.fahimtu.ui.composants.TexteArabe
import io.github.jibrilfr.fahimtu.ui.composants.TitreEcran
import io.github.jibrilfr.fahimtu.ui.composants.flouActif
import kotlinx.coroutines.delay
import java.io.File
import kotlin.math.roundToInt

const val LECON_VOYELLES = "alphabet:voyelles"
const val LECON_MOTS = "alphabet:mots"
fun cleFamille(f: Famille) = "alphabet:${f.cle}"

/** Le son d'une syllabe (pack Alphabet), ou null s'il n'est pas téléchargé. */
fun Contexte.sonSyllabe(l: Lettre, v: Voyelle): File? =
    File(app.filesDir, "packs/alphabet/%02d_%s.mp3".format(l.numero, v.code)).takeIf { it.exists() }

/** Joue la syllabe ; sans pack, propose de le télécharger. */
fun Contexte.jouerSyllabe(l: Lettre, v: Voyelle) {
    val f = sonSyllabe(l, v)
    if (f != null) lecteur.jouerFichier(f) else packManquant("alphabet", "Alphabet")
}

/** Ce qu'affiche la tuile d'une leçon (dans la grille, et soulevée par l'appui long). */
private data class Tuile(
    val cle: String,
    val ecran: Ecran,
    val titre: String,
    /** Le titre est en arabe (les familles de lettres). */
    val titreArabe: Boolean,
    /** Une ligne en dessous du titre : les noms des lettres. */
    val sousTitre: String?,
    /** Un aperçu en arabe, assez grand pour se lire. */
    val apercu: String?,
    val etat: String,
    val faite: Boolean,
    val icone: ImageVector?,
    /** Ce que lit TalkBack. */
    val description: String,
)

/** L'appui long sur une tuile : la tuile, et où elle se trouve (coordonnées de la fenêtre). */
private class MenuLecon(val tuile: Tuile, val cadre: Rect)

/** Retient où se trouve une tuile, sans recomposer. */
private class Cadre {
    var rect: Rect? = null
}

/** Onglet Alphabet (cahier des charges, §10) : « Leçons » · « Toutes les lettres ». */
@Composable
fun EcranAlphabet() {
    val ctx = LocalContexte.current
    val acad = LocalAffichage.current.phonetiqueAcademique
    var vue by rememberSaveable { mutableStateOf(0) }
    val lecons by ctx.progression.lecons.collectAsStateWithLifecycle()
    val revision by ctx.telechargements.revision.collectAsStateWithLifecycle()
    val sons = remember(revision) { ctx.telechargements.installe("alphabet") }
    val haptique = LocalHapticFeedback.current
    val flou = rememberHazeState()
    var menu by remember { mutableStateOf<MenuLecon?>(null) }
    var origine by remember { mutableStateOf(Offset.Zero) }
    BackHandler(enabled = menu != null) { menu = null }

    val basculer: (Tuile) -> Unit = { t ->
        if (t.cle in lecons) ctx.progression.retirerLecon(t.cle) else ctx.progression.marquerLecon(t.cle)
    }
    val ouvrirMenu: (Tuile, Rect) -> Unit = { t, r ->
        haptique.performHapticFeedback(HapticFeedbackType.LongPress)
        menu = MenuLecon(t, r)
    }

    val grille = androidx.compose.foundation.lazy.grid.rememberLazyGridState()
    io.github.jibrilfr.fahimtu.ui.AuRetourEnHaut { grille.animateScrollToItem(0) }
    Box(Modifier.fillMaxSize().onGloballyPositioned { origine = it.positionInWindow() }) {
        LazyVerticalGrid(
            state = grille,
            columns = GridCells.Fixed(4),
            modifier = Modifier.fillMaxSize().hazeSource(flou),
            contentPadding = PaddingValues(
                start = 16.dp, end = 16.dp,
                top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 16.dp, bottom = LocalMargeBas.current,
            ),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(span = { GridItemSpan(4) }) {
                Column {
                    TitreEcran("Alphabet", Modifier.padding(start = 4.dp, bottom = 12.dp))
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        listOf("Leçons", "Toutes les lettres").forEachIndexed { i, t ->
                            SegmentedButton(vue == i, { vue = i; menu = null }, SegmentedButtonDefaults.itemShape(i, 2)) {
                                // En grande police, le texte passe à la ligne au lieu de coller au bord.
                                Text(t, textAlign = TextAlign.Center, maxLines = 2)
                            }
                        }
                    }
                    if (!sons) {
                        Row(
                            Modifier.fillMaxWidth().padding(top = 12.dp).clip(RoundedCornerShape(20.dp))
                                .background(MaterialTheme.colorScheme.secondaryContainer)
                                .clickable(onClickLabel = "Ouvrir Sons hors ligne") { ctx.ouvrirSons("alphabet") }.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.CloudDownload, null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                            Spacer(Modifier.width(12.dp))
                            Text("Télécharge le pack son « Alphabet » (moins de 1 Mo) pour entendre les lettres.",
                                color = MaterialTheme.colorScheme.onSecondaryContainer, style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f))
                            Icon(Icons.Rounded.ChevronRight, null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                        }
                    }
                }
            }
            if (vue == 0) {
                val faites = FAMILLES.filter { cleFamille(it) in lecons }
                val lettresSues = faites.sumOf { it.lettres.size }
                val tout = faites.size == FAMILLES.size && LECON_VOYELLES in lecons && LECON_MOTS in lecons
                item(span = { GridItemSpan(4) }) {
                    Column {
                        if (tout) FinAlphabet()
                        TitreEtape("1. Les 28 lettres", "$lettresSues / 28 lettres")
                    }
                }
                items(FAMILLES, span = { GridItemSpan(2) }) { f ->
                    val cle = cleFamille(f)
                    val faite = cle in lecons
                    val premiereAFaire = FAMILLES.firstOrNull { cleFamille(it) !in lecons } == f
                    val etat = if (faite) "Faite" else if (premiereAFaire) "À faire maintenant" else "À venir"
                    val noms = f.noms(acad)
                    TuileLecon(
                        Tuile(cle, Ecran.LeconAlphabet(f.cle), f.titre, titreArabe = true, sousTitre = noms, apercu = null, etat = etat,
                            faite = faite, icone = null, description = "Leçon ${f.rang}, lettres $noms. $etat."),
                        cachee = menu?.tuile?.cle == cle, ouvrirMenu = ouvrirMenu, basculer = basculer,
                    )
                }
                item(span = { GridItemSpan(4) }) { TitreEtape("2. Voyelles et signes", null) }
                item(span = { GridItemSpan(4) }) {
                    val faite = LECON_VOYELLES in lecons
                    val etat = if (faite) "Faite" else "À faire"
                    TuileLecon(
                        Tuile(LECON_VOYELLES, Ecran.LeconAlphabet("voyelles"), "Voyelles courtes et longues, soukoun, shadda, tanwin", titreArabe = false,
                            sousTitre = null, apercu = "بَ بِ بُ · بَا · بْ · بّ · بٌ", etat = etat, faite = faite, icone = Icons.Rounded.Spellcheck,
                            description = "Voyelles courtes et longues, soukoun, shadda, tanwin. $etat."),
                        cachee = menu?.tuile?.cle == LECON_VOYELLES, ouvrirMenu = ouvrirMenu, basculer = basculer,
                    )
                }
                item(span = { GridItemSpan(4) }) { TitreEtape("3. Lire des mots", null) }
                item(span = { GridItemSpan(4) }) {
                    val faite = LECON_MOTS in lecons
                    val etat = if (faite) "Faite" else "À faire"
                    TuileLecon(
                        Tuile(LECON_MOTS, Ecran.LeconAlphabet("mots"), TITRE_LECON_MOTS, titreArabe = false, sousTitre = null,
                            apercu = "رَبّ · يَوْم · كِتَاب", etat = etat, faite = faite, icone = Icons.Rounded.MenuBook,
                            description = "$TITRE_LECON_MOTS. $etat."),
                        cachee = menu?.tuile?.cle == LECON_MOTS, ouvrirMenu = ouvrirMenu, basculer = basculer,
                    )
                }
            } else {
                item(span = { GridItemSpan(4) }) {
                    val v = if (acad) "a · i · u" else "a · i · ou"
                    Text(
                        "Touche une lettre pour l’entendre. Les boutons $v la font entendre avec chaque voyelle. " +
                            "L’arabe se lit de droite à gauche : le tableau commence en haut à droite.",
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                    )
                }
                item(span = { GridItemSpan(4) }) { ChoixVoyelle(acad) }
                // Tableau de référence : ordre alphabétique traditionnel, de droite à gauche.
                items(LETTRES.chunked(4).flatMap { it.reversed() }, key = { it.numero }) { l -> CaseLettre(l, acad) }
            }
        }

        menu?.let { m ->
            MenuAppuiLong(
                m, origine, flou,
                fermer = { menu = null },
                basculer = { basculer(m.tuile); menu = null },
            )
        }
    }
}

/** La voyelle choisie au-dessus de la grille (a · i · ou). */
private var voyelleGrille by mutableStateOf(Voyelle.A)

@Composable
private fun ChoixVoyelle(acad: Boolean) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
        Voyelle.entries.forEachIndexed { i, v ->
            SegmentedButton(voyelleGrille == v, { voyelleGrille = v }, SegmentedButtonDefaults.itemShape(i, 3)) { Text(v.son(acad)) }
        }
    }
}

@Composable
private fun CaseLettre(l: Lettre, acad: Boolean) {
    val ctx = LocalContexte.current
    var allumee by remember { mutableStateOf(false) }
    LaunchedEffect(allumee) { if (allumee) { delay(900); allumee = false } }
    val fond by animateColorAsState(
        if (allumee) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow, label = "case",
    )
    val jouer = { allumee = true; ctx.jouerSyllabe(l, voyelleGrille) }
    Column(
        // Hauteur naturelle (plus de proportion fixe) : en grands caractères, la case grandit au lieu de couper
        // les noms du bas ou de faire chevaucher la lettre et son nom. Toutes les cases ont le même contenu en
        // hauteur, donc la même taille.
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(fond)
            .clickable(onClick = jouer)
            .clearAndSetSemantics {
                contentDescription = "${l.nomPrecis(acad)}. Écouter « ${l.transcription(voyelleGrille, acad)} »"
                role = Role.Button
                onClick { jouer(); true }
            }
            .padding(start = 4.dp, end = 4.dp, top = 4.dp, bottom = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // La ligne de la lettre laisse déjà beaucoup de place au-dessus ; dessous, un petit écart pour que la
        // voyelle « i » (sous ج, ح, خ) ne touche pas le nom.
        TexteArabe(if (voyelleGrille == Voyelle.A && !allumee) l.arabe else l.syllabe(voyelleGrille), taille = 30f, interligne = 1.45f)
        Spacer(Modifier.height(8.dp))
        Text(l.nom(acad), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        // Les lettres fortes qui s'écrivent comme une autre (ح et ه : « hâ' ») : un mot de précision. Sa ligne est
        // gardée vide pour les autres lettres : toutes les lettres d'une rangée restent à la même hauteur.
        Text(l.precisionCourte(acad) ?: " ", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, maxLines = 1)
    }
}

@Composable
private fun TitreEtape(titre: String, detail: String?) {
    Row(Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 2.dp, start = 4.dp), verticalAlignment = Alignment.Bottom) {
        Text(titre, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        if (detail != null) Text(detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/**
 * La tuile d'une leçon. Toucher l'ouvre ; un appui long ouvre le petit menu « Marquer comme faite » ou
 * « Marquer à refaire » (la même action est proposée à TalkBack). [cachee] : la tuile est soulevée par le menu.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TuileLecon(tuile: Tuile, cachee: Boolean, ouvrirMenu: (Tuile, Rect) -> Unit, basculer: (Tuile) -> Unit) {
    val ctx = LocalContexte.current
    val cadre = remember { Cadre() }
    val ouvrir = { ctx.nav.ouvrir(tuile.ecran) }
    val appuiLong = { cadre.rect?.let { ouvrirMenu(tuile, it) }; Unit }
    val action = libelleMenu(tuile.faite)
    Box(
        Modifier.fillMaxWidth()
            .onGloballyPositioned { cadre.rect = it.boundsInWindow() }
            .graphicsLayer { alpha = if (cachee) 0f else 1f }
            .clip(RoundedCornerShape(24.dp))
            .combinedClickable(onClick = ouvrir, onLongClick = appuiLong, onLongClickLabel = action)
            .clearAndSetSemantics {
                contentDescription = tuile.description
                role = Role.Button
                onClick(label = "Ouvrir la leçon") { ouvrir(); true }
                onLongClick(label = action) { appuiLong(); true }
                customActions = listOf(CustomAccessibilityAction(action) { basculer(tuile); true })
            },
    ) {
        ContenuTuile(tuile)
    }
}

private fun libelleMenu(faite: Boolean) = if (faite) "Marquer à refaire" else "Marquer comme faite"

@Composable
private fun ContenuTuile(tuile: Tuile) {
    val c = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
            .background(if (tuile.faite) c.primaryContainer.copy(alpha = 0.6f) else c.surfaceContainerLow)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (tuile.icone != null) { Icon(tuile.icone, null, tint = c.primary); Spacer(Modifier.width(12.dp)) }
        Column(Modifier.weight(1f)) {
            if (tuile.titreArabe) TexteArabe(tuile.titre, taille = 28f, alignement = TextAlign.Left)
            else Text(tuile.titre, style = MaterialTheme.typography.titleSmall)
            tuile.sousTitre?.let { Text(it, style = MaterialTheme.typography.bodyMedium, maxLines = 1) }
            tuile.apercu?.let { TexteArabe(it, taille = 24f, alignement = TextAlign.Left, interligne = 1.7f) }
            Text(tuile.etat, style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
        }
        Icon(if (tuile.faite) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked, null,
            tint = if (tuile.faite) c.primary else c.outline, modifier = Modifier.size(20.dp))
    }
}

/**
 * L'appui long, comme sur une icône de l'écran d'accueil d'Android : tout le reste de l'écran devient flou,
 * la tuile reste nette et se soulève un peu, et un petit menu s'ouvre juste en dessous (au-dessus s'il n'y a
 * pas la place). Toucher ailleurs ou le retour le referme.
 */
@Composable
private fun MenuAppuiLong(m: MenuLecon, origine: Offset, flou: HazeState, fermer: () -> Unit, basculer: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val apparition = remember { Animatable(0f) }
    LaunchedEffect(Unit) { apparition.animateTo(1f, spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow)) }
    val avecFlou = flouActif()
    val fond = c.background
    val style = remember(fond) {
        HazeBlurStyle {
            blurRadius(18.dp)
            backgroundColor(fond)
            colorEffects(listOf(HazeColorEffect.tint(fond.copy(alpha = 0.25f))))
        }
    }
    // Le voile : flou (ou simplement assombri si le flou est coupé). Le toucher referme le menu.
    Box(
        Modifier.fillMaxSize()
            .graphicsLayer { alpha = apparition.value.coerceIn(0f, 1f) }
            .then(if (avecFlou) Modifier.hazeBlur(input = HazeInput.Sources(flou), style = style) else Modifier.background(c.scrim.copy(alpha = 0.32f)))
            .pointerInput(Unit) { detectTapGestures { fermer() } }
            .clearAndSetSemantics {
                contentDescription = "Fermer le menu"
                onClick { fermer(); true }
            },
    )
    val cadre = m.cadre.translate(-origine)
    val margeBas = LocalMargeBas.current
    val haut = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val faite = m.tuile.faite
    var dessous by remember { mutableStateOf(true) }
    Layout(
        content = {
            // La tuile, nette, soulevée : un peu plus grande, avec une ombre.
            Box(
                Modifier
                    .graphicsLayer {
                        val a = apparition.value
                        val echelle = 1f + 0.05f * a
                        scaleX = echelle; scaleY = echelle
                        shadowElevation = 14.dp.toPx() * a.coerceIn(0f, 1f)
                        shape = RoundedCornerShape(24.dp)
                        clip = true
                    }
                    // Fond opaque sous la tuile (une leçon faite a un fond translucide) : sinon l'ombre se voit
                    // au travers, en cadre plus foncé autour d'un rectangle clair.
                    .background(c.background)
                    .pointerInput(Unit) { detectTapGestures { fermer() } },
            ) { ContenuTuile(m.tuile) }
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = c.surfaceContainerHigh,
                shadowElevation = 6.dp,
                modifier = Modifier.graphicsLayer {
                    val a = apparition.value.coerceIn(0f, 1f)
                    alpha = a
                    scaleX = 0.85f + 0.15f * a; scaleY = 0.85f + 0.15f * a
                    transformOrigin = TransformOrigin(0.1f, if (dessous) 0f else 1f)
                },
            ) {
                Row(
                    Modifier.clickable(onClick = basculer).padding(start = 16.dp, end = 20.dp, top = 14.dp, bottom = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(if (faite) Icons.Rounded.Replay else Icons.Rounded.CheckCircle, null, tint = c.primary)
                    Spacer(Modifier.width(12.dp))
                    Text(libelleMenu(faite), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                }
            }
        },
        modifier = Modifier.fillMaxSize(),
    ) { mesures, contraintes ->
        val largeur = contraintes.maxWidth
        val hauteur = contraintes.maxHeight
        val tuile = mesures[0].measure(Constraints.fixed(cadre.width.roundToInt().coerceAtLeast(0), cadre.height.roundToInt().coerceAtLeast(0)))
        val marge = 16.dp.roundToPx()
        val ecart = 10.dp.roundToPx()
        val menuP = mesures[1].measure(Constraints(maxWidth = (largeur - 2 * marge).coerceAtLeast(0)))
        layout(largeur, hauteur) {
            tuile.place(cadre.left.roundToInt(), cadre.top.roundToInt())
            // Juste en dessous de la tuile ; au-dessus si le menu passerait sous les barres du bas.
            val yDessous = cadre.bottom.roundToInt() + ecart
            val enDessous = yDessous + menuP.height <= hauteur - margeBas.roundToPx()
            val y = if (enDessous) yDessous else (cadre.top.roundToInt() - ecart - menuP.height).coerceAtLeast(haut.roundToPx())
            val x = cadre.left.roundToInt().coerceIn(marge, (largeur - marge - menuP.width).coerceAtLeast(marge))
            dessous = enDessous
            menuP.place(x, y)
        }
    }
}

/** « Bravo, tu sais lire ! » avec le bouton « Masquer l'onglet » : l'onglet ne disparaît pas tout seul. */
@Composable
private fun FinAlphabet() {
    val ctx = LocalContexte.current
    Column(
        Modifier.fillMaxWidth().padding(top = 16.dp).clip(RoundedCornerShape(28.dp)).background(MaterialTheme.colorScheme.tertiaryContainer).padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("Bravo, tu sais lire !", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onTertiaryContainer, textAlign = TextAlign.Center)
        Text("Tu peux masquer cet onglet. Il se remet dans les Réglages si tu veux réviser.",
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onTertiaryContainer,
            textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp))
        Spacer(Modifier.height(12.dp))
        Button(onClick = {
            ctx.reglages.modifier { it.copy(ongletAlphabet = false) }
            ctx.nav.onglet = io.github.jibrilfr.fahimtu.ui.Onglet.ACCUEIL
        }) { Text("Masquer l’onglet") }
    }
}
