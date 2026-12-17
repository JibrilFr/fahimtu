package io.github.jibrilfr.fahimtu.ui.alphabet

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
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
import io.github.jibrilfr.fahimtu.ui.AppContext
import io.github.jibrilfr.fahimtu.ui.LocalAppContext
import io.github.jibrilfr.fahimtu.ui.Screen
import io.github.jibrilfr.fahimtu.ui.components.ArabicText
import io.github.jibrilfr.fahimtu.ui.components.LocalBottomPadding
import io.github.jibrilfr.fahimtu.ui.components.LocalDisplayOptions
import io.github.jibrilfr.fahimtu.ui.components.ScreenTitle
import io.github.jibrilfr.fahimtu.ui.components.TILE_SPACING
import io.github.jibrilfr.fahimtu.ui.components.TileShape
import io.github.jibrilfr.fahimtu.ui.components.isBlurEnabled
import io.github.jibrilfr.fahimtu.ui.countLabel
import io.github.jibrilfr.fahimtu.ui.theme.LocalAppColors
import java.io.File
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

const val LECON_VOYELLES = "alphabet:voyelles"
const val LECON_MOTS = "alphabet:mots"

fun cleFamille(f: Famille) = "alphabet:${f.cle}"

/** Le son d'une syllabe (pack Alphabet), ou null s'il n'est pas téléchargé. */
fun AppContext.sonSyllabe(l: Lettre, v: Voyelle): File? =
    File(app.filesDir, "packs/alphabet/%02d_%s.mp3".format(l.numero, v.code)).takeIf { it.exists() }

/** Joue la syllabe ; sans pack, propose de le télécharger. */
fun AppContext.jouerSyllabe(l: Lettre, v: Voyelle) {
    val f = sonSyllabe(l, v)
    if (f != null) player.playFile(f) else showMissingPack("alphabet", "Alphabet")
}

/** Le nom de la lettre (« alif », « bâ' »…), du pack Noms des lettres, ou null s'il n'est pas téléchargé. */
fun AppContext.sonNom(l: Lettre): File? = File(app.filesDir, "packs/noms/%02d_nom.mp3".format(l.numero)).takeIf { it.exists() }

/** Fait entendre le nom de la lettre ; sans pack, propose de le télécharger. */
fun AppContext.jouerNom(l: Lettre) {
    val f = sonNom(l)
    if (f != null) player.playFile(f) else showMissingPack("noms", "Noms des lettres")
}

/** Une des 15 leçons de l'onglet, numérotées de 1 à 15 dans l'ordre où on les fait. */
private data class Lecon(
    val cle: String,
    val numero: Int,
    val ecran: Screen,
    val titre: String,
    /** Le titre est en arabe (les familles de lettres). */
    val titreArabe: Boolean,
    /** Une ligne en dessous du titre : les noms des lettres. */
    val sousTitre: String?,
    /** Un aperçu en arabe, assez grand pour se lire. */
    val apercu: String?,
    /** Le nom court, pour la carte de progression : « dâl, dhâl », « Voyelles et signes ». */
    val nomCourt: String,
    /** Ce que lit TalkBack après « Leçon 4, ». */
    val description: String
)

/** Les étapes regroupent les leçons : les 28 lettres, puis les voyelles et signes, puis la lecture de mots. */
private class Etape(val numero: Int, val titre: String, val lecons: List<Lecon>)

private enum class EtatLecon(val libelle: String) { FAITE("Faite"), MAINTENANT("À faire maintenant"), A_VENIR("À venir") }

private fun etapes(acad: Boolean): List<Etape> {
    val n = FAMILLES.size
    return listOf(
        Etape(
            1,
            "Les 28 lettres",
            FAMILLES.map { f ->
                val noms = f.noms(acad)
                Lecon(
                    cleFamille(f), f.rang, Screen.AlphabetLesson(f.cle), f.titre, titreArabe = true, sousTitre = noms, apercu = null,
                    nomCourt = noms, description = "lettres $noms"
                )
            }
        ),
        Etape(
            2,
            "Voyelles et signes",
            listOf(
                Lecon(
                    LECON_VOYELLES, n + 1, Screen.AlphabetLesson("voyelles"), "Voyelles courtes et longues, soukoun, shadda, tanwin",
                    titreArabe = false, sousTitre = null, apercu = "بَ بِ بُ · بَا · بْ · بّ · بٌ",
                    nomCourt = "Voyelles et signes", description = "voyelles courtes et longues, soukoun, shadda, tanwin"
                )
            )
        ),
        Etape(
            3,
            "Lire des mots",
            listOf(
                Lecon(
                    LECON_MOTS, n + 2, Screen.AlphabetLesson("mots"), TITRE_LECON_MOTS, titreArabe = false, sousTitre = null,
                    apercu = "رَبّ · يَوْم · كِتَاب", nomCourt = "Lire des mots", description = TITRE_LECON_MOTS.lowercase()
                )
            )
        )
    )
}

/** L'appui long sur une leçon : la leçon, son état, et où se trouve sa ligne (coordonnées de la fenêtre). */
private class MenuLecon(val lecon: Lecon, val etat: EtatLecon, val cadre: Rect)

/** Retient où se trouve une ligne, sans recomposer. */
private class Cadre {
    var rect: Rect? = null
}

/** Onglet Alphabet (cahier des charges, §10) : « Leçons » · « Toutes les lettres ». */
@Composable
fun EcranAlphabet() {
    val ctx = LocalAppContext.current
    val acad = LocalDisplayOptions.current.academicPhonetics
    var vue by rememberSaveable { mutableStateOf(0) }
    val lecons by ctx.progress.lessons.collectAsStateWithLifecycle()
    val revision by ctx.downloads.diskVersion.collectAsStateWithLifecycle()
    val sons = remember(revision) { ctx.downloads.isInstalled("alphabet") }
    val noms = remember(revision) { ctx.downloads.isInstalled("noms") }
    val haptique = LocalHapticFeedback.current
    val flou = rememberHazeState()
    var menu by remember { mutableStateOf<MenuLecon?>(null) }
    var origine by remember { mutableStateOf(Offset.Zero) }
    // Ouverture des étapes, choisie à la main : 0 = selon la progression (l'étape en cours est ouverte), 1 = ouverte, 2 = repliée.
    var choixEtapes by rememberSaveable { mutableStateOf(IntArray(3)) }
    BackHandler(enabled = menu != null) { menu = null }

    val basculer: (Lecon) -> Unit = { l ->
        if (l.cle in lecons) ctx.progress.unmarkLesson(l.cle) else ctx.progress.markLessonDone(l.cle)
    }
    val ouvrirMenu: (Lecon, EtatLecon, Rect) -> Unit = { l, e, r ->
        haptique.performHapticFeedback(HapticFeedbackType.LongPress)
        menu = MenuLecon(l, e, r)
    }

    val grille = androidx.compose.foundation.lazy.grid.rememberLazyGridState()
    io.github.jibrilfr.fahimtu.ui.ScrollToTopEffect { grille.animateScrollToItem(0) }
    Box(Modifier.fillMaxSize().onGloballyPositioned { origine = it.positionInWindow() }) {
        LazyVerticalGrid(
            state = grille,
            columns = GridCells.Fixed(4),
            modifier = Modifier.fillMaxSize().hazeSource(flou),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 16.dp,
                bottom = LocalBottomPadding.current
            ),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(span = { GridItemSpan(4) }) {
                Column {
                    ScreenTitle("Alphabet", Modifier.padding(start = 4.dp, bottom = 12.dp))
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        listOf("Leçons", "Toutes les lettres").forEachIndexed { i, t ->
                            SegmentedButton(vue == i, {
                                vue = i
                                menu = null
                            }, SegmentedButtonDefaults.itemShape(i, 2)) {
                                // En grande police, le texte passe à la ligne au lieu de coller au bord.
                                Text(t, textAlign = TextAlign.Center, maxLines = 2)
                            }
                        }
                    }
                    // Le pack Alphabet amène aussi les noms des lettres ; s'il est déjà là sans eux, on propose les noms seuls.
                    if (!sons) {
                        BandeauSons("Télécharge le pack son « Alphabet » (moins de 1 Mo) pour entendre les lettres.") {
                            ctx.openSoundDownloads("alphabet")
                        }
                    } else if (!noms) {
                        BandeauSons(
                            "Télécharge les noms des lettres (moins de 300 Ko) pour entendre « ${lettre(1).nom(acad)} », " +
                                "« ${lettre(2).nom(acad)} »…"
                        ) { ctx.openSoundDownloads("noms") }
                    }
                }
            }
            if (vue == 0) {
                val etapes = etapes(acad)
                val toutes = etapes.flatMap { it.lecons }
                // La prochaine leçon à faire : la première pas encore faite, dans l'ordre.
                val prochaine = toutes.firstOrNull { it.cle !in lecons }
                item(span = { GridItemSpan(4) }) {
                    Column {
                        CarteProgression(prochaine, faites = toutes.count { it.cle in lecons }, total = toutes.size)
                        if (prochaine == null) FinAlphabet()
                    }
                }
                etapes.forEachIndexed { i, etape ->
                    item(span = { GridItemSpan(4) }) {
                        val enCours = prochaine != null && etape.lecons.any { it.cle == prochaine.cle }
                        val ouverte = when (choixEtapes[i]) {
                            1 -> true;
                            2 -> false;
                            else -> enCours
                        }
                        BlocEtape(
                            etape,
                            lecons,
                            prochaine,
                            ouverte,
                            basculerOuverture = { choixEtapes = choixEtapes.copyOf().also { it[i] = if (ouverte) 2 else 1 } },
                            cachee = menu?.lecon?.cle,
                            ouvrirMenu = ouvrirMenu,
                            basculer = basculer
                        )
                    }
                }
            } else {
                item(span = { GridItemSpan(4) }) {
                    val v = if (acad) "a · i · u" else "a · i · ou"
                    Text(
                        "Touche une lettre pour entendre son nom. Avec $v, tu l’entends avec chaque voyelle. " +
                            "L’arabe se lit de droite à gauche : le tableau commence en haut à droite.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                    )
                }
                item(span = { GridItemSpan(4) }) { ChoixVoyelle(acad) }
                // Tableau de référence : ordre alphabétique traditionnel, de droite à gauche.
                items(LETTRES.chunked(4).flatMap { it.reversed() }, key = { it.numero }) { l -> CaseLettre(l, acad) }
            }
        }

        menu?.let { m ->
            MenuAppuiLong(
                m,
                origine,
                flou,
                fermer = { menu = null },
                basculer = {
                    basculer(m.lecon)
                    menu = null
                }
            )
        }
    }
}

/** Le bandeau qui mène à Sons hors ligne quand des sons de l'onglet manquent. */
@Composable
private fun BandeauSons(texte: String, ouvrir: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(top = 12.dp).clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.secondaryContainer)
            .clickable(onClickLabel = "Ouvrir Sons hors ligne", onClick = ouvrir).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Rounded.CloudDownload, null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
        Spacer(Modifier.width(12.dp))
        Text(
            texte,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        Icon(Icons.Rounded.ChevronRight, null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
    }
}

/** Ce que joue la grille, choisi au-dessus : null = le nom de la lettre (par défaut), sinon la syllabe avec a, i ou ou. */
private var voyelleGrille by mutableStateOf<Voyelle?>(null)

@Composable
private fun ChoixVoyelle(acad: Boolean) {
    val choix = listOf<Voyelle?>(null) + Voyelle.entries
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
        choix.forEachIndexed { i, v ->
            SegmentedButton(voyelleGrille == v, { voyelleGrille = v }, SegmentedButtonDefaults.itemShape(i, choix.size)) {
                Text(v?.son(acad) ?: "Nom")
            }
        }
    }
}

@Composable
private fun CaseLettre(l: Lettre, acad: Boolean) {
    val ctx = LocalAppContext.current
    var allumee by remember { mutableStateOf(false) }
    LaunchedEffect(allumee) {
        if (allumee) {
            delay(900)
            allumee = false
        }
    }
    val fond by animateColorAsState(
        if (allumee) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        label = "case"
    )
    val v = voyelleGrille
    val jouer = {
        allumee = true
        if (v == null) ctx.jouerNom(l) else ctx.jouerSyllabe(l, v)
    }
    Column(
        // Hauteur naturelle (plus de proportion fixe) : en grands caractères, la case grandit au lieu de couper
        // les noms du bas ou de faire chevaucher la lettre et son nom. Toutes les cases ont le même contenu en
        // hauteur, donc la même taille.
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(fond)
            .clickable(onClick = jouer)
            .clearAndSetSemantics {
                contentDescription = "${l.nomPrecis(acad)}. " +
                    if (v == null) "Écouter son nom" else "Écouter « ${l.transcription(v, acad)} »"
                role = Role.Button
                onClick {
                    jouer()
                    true
                }
            }
            .padding(start = 4.dp, end = 4.dp, top = 4.dp, bottom = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // La ligne de la lettre laisse déjà beaucoup de place au-dessus ; dessous, un petit écart pour que la
        // voyelle « i » (sous ج, ح, خ) ne touche pas le nom.
        // En mode Nom (et avec a, au repos), la lettre seule ; sinon la syllabe avec sa voyelle.
        ArabicText(if (v == null || (v == Voyelle.A && !allumee)) l.arabe else l.syllabe(v), size = 30f, lineHeightFactor = 1.45f)
        Spacer(Modifier.height(8.dp))
        Text(l.nom(acad), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        // Les lettres fortes qui s'écrivent comme une autre (ح et ه : « hâ' ») : un mot de précision. Sa ligne est
        // gardée vide pour les autres lettres : toutes les lettres d'une rangée restent à la même hauteur.
        Text(
            l.precisionCourte(acad) ?: " ",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1
        )
    }
}

/**
 * En haut des leçons, une carte fine : où on en est (« Leçon 4 sur 15 ») avec une barre de progression, et le
 * bouton « Continuer » qui ouvre la prochaine leçon à faire. Quand tout est fait, une seule ligne avec une coche.
 */
@Composable
private fun CarteProgression(prochaine: Lecon?, faites: Int, total: Int) {
    val ctx = LocalAppContext.current
    val c = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().padding(top = 12.dp).clip(RoundedCornerShape(20.dp)).background(c.surfaceContainerLow)
            .padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (prochaine == null) {
            Icon(Icons.Rounded.CheckCircle, null, tint = LocalAppColors.current.success)
            Spacer(Modifier.width(12.dp))
            Text("Toutes les leçons sont faites", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            Text("$total / $total", style = MaterialTheme.typography.bodyMedium, color = c.onSurfaceVariant)
        } else {
            Column(
                Modifier.weight(1f).clearAndSetSemantics {
                    contentDescription = "Leçon ${prochaine.numero} sur $total : ${prochaine.nomCourt}. " +
                        "${countLabel(faites, "leçon faite", "leçons faites")} sur $total."
                }
            ) {
                Text(
                    buildAnnotatedString {
                        withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append("Leçon ${prochaine.numero} sur $total") }
                        withStyle(SpanStyle(color = c.onSurfaceVariant)) { append(" · ${prochaine.nomCourt}") }
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { faites / total.toFloat() },
                    modifier = Modifier.fillMaxWidth().height(4.dp),
                    strokeCap = StrokeCap.Round,
                    gapSize = 0.dp,
                    drawStopIndicator = {}
                )
            }
            Spacer(Modifier.width(12.dp))
            Button(onClick = { ctx.nav.open(prochaine.ecran) }, contentPadding = PaddingValues(start = 16.dp, end = 10.dp)) {
                Text("Continuer")
                Icon(Icons.Rounded.ChevronRight, null, Modifier.size(18.dp))
            }
        }
    }
}

/**
 * Une étape : un en-tête qui se touche pour ouvrir ou replier (« Étape 1 · Les 28 lettres · 3/13 »), puis ses
 * leçons, en lignes groupées comme les réglages.
 */
@Composable
private fun BlocEtape(
    etape: Etape,
    lecons: Set<String>,
    prochaine: Lecon?,
    ouverte: Boolean,
    basculerOuverture: () -> Unit,
    cachee: String?,
    ouvrirMenu: (Lecon, EtatLecon, Rect) -> Unit,
    basculer: (Lecon) -> Unit
) {
    val c = MaterialTheme.colorScheme
    val succes = LocalAppColors.current.success
    val faites = etape.lecons.count { it.cle in lecons }
    val total = etape.lecons.size
    val finie = faites == total
    val rotation by animateFloatAsState(if (ouverte) 180f else 0f, label = "fleche")
    Column {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(16.dp))
                .clickable(onClick = basculerOuverture)
                .clearAndSetSemantics {
                    heading()
                    contentDescription =
                        "Étape ${etape.numero}, ${etape.titre}, ${countLabel(faites, "leçon faite", "leçons faites")} sur $total"
                    stateDescription = if (ouverte) "ouverte" else "repliée"
                    role = Role.Button
                    onClick(label = if (ouverte) "Replier" else "Ouvrir") {
                        basculerOuverture()
                        true
                    }
                }
                .padding(start = 4.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Étape ${etape.numero} · ${etape.titre}", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(8.dp))
            if (finie) {
                Icon(Icons.Rounded.CheckCircle, null, tint = succes, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
            }
            Text("$faites/$total", style = MaterialTheme.typography.bodyMedium, color = if (finie) succes else c.onSurfaceVariant)
            Spacer(Modifier.width(4.dp))
            Icon(Icons.Rounded.ExpandMore, null, tint = c.onSurfaceVariant, modifier = Modifier.rotate(rotation))
        }
        AnimatedVisibility(ouverte, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            Column(
                Modifier.fillMaxWidth().padding(top = 4.dp).clip(RoundedCornerShape(24.dp)),
                verticalArrangement = Arrangement.spacedBy(TILE_SPACING)
            ) {
                etape.lecons.forEach { l ->
                    val etat = when {
                        l.cle in lecons -> EtatLecon.FAITE
                        l.cle == prochaine?.cle -> EtatLecon.MAINTENANT
                        else -> EtatLecon.A_VENIR
                    }
                    LigneLecon(l, etat, cachee = cachee == l.cle, ouvrirMenu = ouvrirMenu, basculer = basculer)
                }
            }
        }
    }
}

/**
 * La ligne d'une leçon. Toucher l'ouvre ; un appui long ouvre le petit menu « Marquer comme faite » ou
 * « Marquer à refaire » (la même action est proposée à TalkBack). [cachee] : la ligne est soulevée par le menu.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LigneLecon(
    lecon: Lecon,
    etat: EtatLecon,
    cachee: Boolean,
    ouvrirMenu: (Lecon, EtatLecon, Rect) -> Unit,
    basculer: (Lecon) -> Unit
) {
    val ctx = LocalAppContext.current
    val cadre = remember { Cadre() }
    val ouvrir = { ctx.nav.open(lecon.ecran) }
    val appuiLong = {
        cadre.rect?.let { ouvrirMenu(lecon, etat, it) }
        Unit
    }
    val action = libelleMenu(etat == EtatLecon.FAITE)
    Box(
        Modifier.fillMaxWidth()
            .onGloballyPositioned { cadre.rect = it.boundsInWindow() }
            .graphicsLayer { alpha = if (cachee) 0f else 1f }
            .clip(TileShape)
            .combinedClickable(onClick = ouvrir, onLongClick = appuiLong, onLongClickLabel = action)
            .clearAndSetSemantics {
                contentDescription = "Leçon ${lecon.numero}, ${lecon.description}. ${etat.libelle}."
                role = Role.Button
                onClick(label = "Ouvrir la leçon") {
                    ouvrir()
                    true
                }
                onLongClick(label = action) {
                    appuiLong()
                    true
                }
                customActions = listOf(
                    CustomAccessibilityAction(action) {
                        basculer(lecon)
                        true
                    }
                )
            }
    ) {
        ContenuLigne(lecon, etat, TileShape)
    }
}

private fun libelleMenu(faite: Boolean) = if (faite) "Marquer à refaire" else "Marquer comme faite"

/** Le dessin d'une ligne : numéro dans un rond, lettres et noms, état à droite. La prochaine leçon est mise en avant. */
@Composable
private fun ContenuLigne(lecon: Lecon, etat: EtatLecon, forme: Shape) {
    val c = MaterialTheme.colorScheme
    val succes = LocalAppColors.current.success
    val enAvant = etat == EtatLecon.MAINTENANT
    val texte = if (enAvant) c.onPrimaryContainer else c.onSurface
    val texteSecondaire = if (enAvant) c.onPrimaryContainer else c.onSurfaceVariant
    Row(
        Modifier.fillMaxWidth().clip(forme).background(if (enAvant) c.primaryContainer else c.surfaceContainerLow)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val (fondRond, texteRond) = when (etat) {
            EtatLecon.FAITE -> succes.copy(alpha = 0.18f) to succes
            EtatLecon.MAINTENANT -> c.primary to c.onPrimary
            EtatLecon.A_VENIR -> c.surfaceContainerHighest to c.onSurfaceVariant
        }
        // En grande police, le rond s'élargit au lieu de couper le numéro.
        Box(
            Modifier.widthIn(min = 32.dp).heightIn(min = 32.dp).clip(CircleShape).background(fondRond).padding(horizontal = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("${lecon.numero}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = texteRond)
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            if (lecon.titreArabe) {
                ArabicText(lecon.titre, size = 26f, color = texte, textAlign = TextAlign.Left, lineHeightFactor = 1.6f)
            } else {
                Text(lecon.titre, style = MaterialTheme.typography.titleSmall, color = texte)
            }
            lecon.sousTitre?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = texteSecondaire) }
            lecon.apercu?.let { ArabicText(it, size = 22f, color = texte, textAlign = TextAlign.Left, lineHeightFactor = 1.7f) }
        }
        Spacer(Modifier.width(12.dp))
        when (etat) {
            EtatLecon.FAITE -> Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.CheckCircle, null, tint = succes, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(etat.libelle, style = MaterialTheme.typography.labelLarge, color = succes)
            }

            EtatLecon.MAINTENANT -> Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.PlayArrow, null, tint = c.onPrimaryContainer, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(2.dp))
                // « À faire maintenant » passe sur deux lignes plutôt que de serrer les noms des lettres.
                Text(
                    etat.libelle,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = c.onPrimaryContainer,
                    textAlign = TextAlign.End,
                    modifier = Modifier.widthIn(max = 84.dp)
                )
            }

            EtatLecon.A_VENIR -> Text(etat.libelle, style = MaterialTheme.typography.labelLarge, color = c.onSurfaceVariant)
        }
    }
}

/**
 * L'appui long, comme sur une icône de l'écran d'accueil d'Android : tout le reste de l'écran devient flou,
 * la ligne de la leçon reste nette et se soulève un peu, et un petit menu s'ouvre juste en dessous (au-dessus s'il n'y a
 * pas la place). Toucher ailleurs ou le retour le referme.
 */
@Composable
private fun MenuAppuiLong(m: MenuLecon, origine: Offset, flou: HazeState, fermer: () -> Unit, basculer: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val apparition = remember { Animatable(0f) }
    LaunchedEffect(Unit) { apparition.animateTo(1f, spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow)) }
    val avecFlou = isBlurEnabled()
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
            .then(
                if (avecFlou) {
                    Modifier.hazeBlur(input = HazeInput.Sources(flou), style = style)
                } else {
                    Modifier.background(
                        c.scrim.copy(alpha = 0.32f)
                    )
                }
            )
            .pointerInput(Unit) { detectTapGestures { fermer() } }
            .clearAndSetSemantics {
                contentDescription = "Fermer le menu"
                onClick {
                    fermer()
                    true
                }
            }
    )
    val cadre = m.cadre.translate(-origine)
    val margeBas = LocalBottomPadding.current
    val haut = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val faite = m.etat == EtatLecon.FAITE
    var dessous by remember { mutableStateOf(true) }
    Layout(
        content = {
            // La ligne, nette, soulevée : un peu plus grande (la ligne est large : à peine), avec une ombre.
            Box(
                Modifier
                    .graphicsLayer {
                        val a = apparition.value
                        val echelle = 1f + 0.03f * a
                        scaleX = echelle
                        scaleY = echelle
                        shadowElevation = 14.dp.toPx() * a.coerceIn(0f, 1f)
                        shape = RoundedCornerShape(20.dp)
                        clip = true
                    }
                    // Fond opaque sous la ligne : sinon l'ombre se voit au travers, en cadre plus foncé autour d'un
                    // rectangle clair.
                    .background(c.background)
                    .pointerInput(Unit) { detectTapGestures { fermer() } }
            ) { ContenuLigne(m.lecon, m.etat, RoundedCornerShape(20.dp)) }
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = c.surfaceContainerHigh,
                shadowElevation = 6.dp,
                modifier = Modifier.graphicsLayer {
                    val a = apparition.value.coerceIn(0f, 1f)
                    alpha = a
                    scaleX = 0.85f + 0.15f * a
                    scaleY = 0.85f + 0.15f * a
                    transformOrigin = TransformOrigin(0.1f, if (dessous) 0f else 1f)
                }
            ) {
                Row(
                    Modifier.clickable(onClick = basculer).padding(start = 16.dp, end = 20.dp, top = 14.dp, bottom = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(if (faite) Icons.Rounded.Replay else Icons.Rounded.CheckCircle, null, tint = c.primary)
                    Spacer(Modifier.width(12.dp))
                    Text(libelleMenu(faite), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                }
            }
        },
        modifier = Modifier.fillMaxSize()
    ) { mesures, contraintes ->
        val largeur = contraintes.maxWidth
        val hauteur = contraintes.maxHeight
        val tuile =
            mesures[0].measure(Constraints.fixed(cadre.width.roundToInt().coerceAtLeast(0), cadre.height.roundToInt().coerceAtLeast(0)))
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
    val ctx = LocalAppContext.current
    Column(
        Modifier.fillMaxWidth().padding(top = 16.dp).clip(RoundedCornerShape(28.dp)).background(MaterialTheme.colorScheme.tertiaryContainer).padding(
            20.dp
        ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            "Bravo, tu sais lire !",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onTertiaryContainer,
            textAlign = TextAlign.Center
        )
        Text(
            "Tu peux masquer cet onglet. Il se remet dans les Réglages si tu veux réviser.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onTertiaryContainer,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 4.dp)
        )
        Spacer(Modifier.height(12.dp))
        Button(onClick = {
            ctx.settings.update { it.copy(alphabetTab = false) }
            ctx.nav.tab = io.github.jibrilfr.fahimtu.ui.Tab.HOME
        }) { Text("Masquer l’onglet") }
    }
}
