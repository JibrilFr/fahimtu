package io.github.jibrilfr.fahimtu.ui.coran

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.SubtitlesOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.toSize
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jibrilfr.fahimtu.audio.RecitationState
import io.github.jibrilfr.fahimtu.data.QuranWord
import io.github.jibrilfr.fahimtu.data.Reference
import io.github.jibrilfr.fahimtu.review.ReviewCard
import io.github.jibrilfr.fahimtu.ui.LocalAppContext
import io.github.jibrilfr.fahimtu.ui.Screen
import io.github.jibrilfr.fahimtu.ui.components.ArabicText
import io.github.jibrilfr.fahimtu.ui.components.LocalDisplayOptions
import io.github.jibrilfr.fahimtu.ui.countLabel
import io.github.jibrilfr.fahimtu.ui.theme.ArabicFont
import io.github.jibrilfr.fahimtu.ui.theme.LocalAppColors
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

const val BASMALA = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ"

/** Part des mots d'une sourate que l'utilisateur comprend, même calcul que l'Accueil (voir [Comprehension]). */
fun pourcentageCompris(lemmes: IntArray?, cartes: Map<Int, ReviewCard>): Int =
    (io.github.jibrilfr.fahimtu.review.Comprehension.understoodInText(lemmes, cartes) * 100).roundToInt()

/**
 * Jauge de maîtrise à partir de laquelle un mot est « retenu » et surligné en foncé : il a tenu une dizaine de
 * jours (la moitié du seuil « Su »). Un mot vu une fois, ou raté, reste surligné en clair.
 */
private const val SEUIL_RETENU = 0.5f

/** Hauteur de l'en-tête compact (sous la barre d'état) : le haut de la zone de lecture. */
private val HAUTEUR_COMPACTE = 56.dp

/** Sourates assez longues pour proposer « Aller au verset ». */
private const val VERSETS_POUR_SAUT = 20

/** Positions à l'écran (pixels de la fenêtre) des versets et des mots suivis : pour les garder visibles. */
private class Bornes {
    var ecran: Rect? = null
    val versets = HashMap<Int, Rect>()
    val mots = HashMap<Pair<Int, Int>, Rect>()

    /**
     * Tous les mots affichés, avec leur place (suivie en direct par Compose, sans calcul pendant le défilement) :
     * pour retrouver le mot touché à travers le voile de la fiche.
     */
    val placesMots = HashMap<Pair<Int, Int>, Pair<LayoutCoordinates, QuranWord>>()

    /** Le mot affiché au point [p] (pixels de la fenêtre), s'il y en a un. */
    fun motA(p: Offset): QuranWord? = placesMots.values.firstOrNull { (place, _) ->
        place.isAttached && place.boundsInWindow().contains(p)
    }?.second
}

/** Le verset qui est en haut de la zone de lecture (juste sous l'en-tête compact) ; 0 = en-tête de la sourate. */
private fun LazyListState.versetEnHaut(hautZone: Float): Int {
    val info = layoutInfo
    return info.visibleItemsInfo.firstOrNull { it.offset - info.viewportStartOffset + it.size > hautZone + 2f }?.index
        ?: firstVisibleItemIndex
}

/**
 * Le verset en train d'être lu : le plus haut qui tient entièrement entre [haut] et [bas] (pixels depuis le haut de
 * la liste) ; 0 = l'en-tête de la sourate. Un verset plus grand que l'écran ne tient jamais en entier : c'est alors
 * celui du haut de la zone de lecture.
 */
private fun LazyListState.versetLu(haut: Float, bas: Float, hautZone: Float, nbVersets: Int): Int {
    val info = layoutInfo
    val entier = info.visibleItemsInfo.firstOrNull {
        val dessus = it.offset - info.viewportStartOffset
        it.index <= nbVersets && dessus >= haut - 2f && dessus + it.size <= bas + 2f
    }
    return (entier?.index ?: versetEnHaut(hautZone)).coerceAtMost(nbVersets)
}

/** Un verset compte comme lu (pour « Reprendre ») quand il reste affiché ce temps-là : un défilement rapide ne compte pas. */
private const val DUREE_LU_MS = 3_000L

/** Le cadre du mot ouvert reste ce temps-là après la fermeture de sa fiche, puis s'efface en fondu. */
private const val CADRE_RESTE_MS = 500L

private suspend fun attendreAffichage() = repeat(2) { withFrameNanos { } }

/**
 * Fait défiler pour que [cible] tienne entre [haut] et [bas] (pixels de la fenêtre).
 * [enHaut] : si elle en sort, on la remonte tout en haut de la zone (verset récité) ; sinon le défilement est minimal.
 */
private suspend fun LazyListState.garderVisible(cible: Rect, haut: Float, bas: Float, enHaut: Boolean) {
    val delta = when {
        cible.top < haut -> cible.top - haut
        cible.bottom > bas -> if (enHaut) cible.top - haut else minOf(cible.bottom - bas, cible.top - haut)
        else -> 0f
    }
    if (abs(delta) > 1f) animateScrollBy(delta)
}

/** Onglet Coran (cahier des charges, §9) : lecture verset par verset, mots qu'on touche, récitation. */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun EcranCoran() {
    val ctx = LocalAppContext.current
    val context = LocalContext.current
    val positionLue = remember { PositionLecture.de(context) }
    val reglages by ctx.settings.settings.collectAsStateWithLifecycle()
    val cartes by ctx.progress.cards.collectAsStateWithLifecycle()
    val lecture by ctx.player.state.collectAsStateWithLifecycle()
    val position = ctx.quranPosition
    val sourate = position.surah
    val infos = ctx.database.surahs.getOrNull(sourate - 1) ?: return

    val versets by produceState<List<List<QuranWord>>?>(null, sourate) {
        value = null
        value = withContext(Dispatchers.IO) { ctx.database.surahWords(sourate) }
    }
    val traductions by produceState<Map<Int, String>>(emptyMap(), sourate, reglages.translation) {
        value = withContext(Dispatchers.IO) { ctx.database.surahTranslation(sourate, reglages.translation.source) }
    }
    val compris = remember(sourate, cartes) { pourcentageCompris(ctx.database.lemmasBySurah[sourate], cartes) }

    val v = versets
    val l = lecture
    if (v == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { LoadingIndicator() }
        return
    }
    val densite = LocalDensity.current
    val barreEtat = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val margeHaut = barreEtat + 8.dp
    // Le haut de la zone de lecture, sous l'en-tête compact (pixels, depuis le haut de l'écran).
    val hautZone = with(densite) { (barreEtat + HAUTEUR_COMPACTE).toPx() }
    val marge = with(densite) { 12.dp.toPx() }
    val bornes = remember(sourate) { Bornes() }
    // Le mot ouvert dans la fiche (il est entouré et reste visible au-dessus de l'aperçu).
    val ouvert = (ctx.nav.stack.lastOrNull() as? Screen.WordSheet)?.fromVerse?.takeIf { it.surah == sourate && it.position != null }
    // Le cadre suit le mot ouvert ; la fiche fermée, il reste encore un instant puis s'efface en fondu :
    // dans un long verset, on voit sur quel mot on était.
    var cadre by remember(sourate) { mutableStateOf<Reference?>(null) }
    val opaciteCadre = remember { Animatable(1f) }
    LaunchedEffect(ouvert) {
        if (ouvert != null) {
            opaciteCadre.snapTo(1f)
            cadre = ouvert
        } else if (cadre != null) {
            delay(CADRE_RESTE_MS)
            opaciteCadre.animateTo(0f, tween(250))
            cadre = null
            opaciteCadre.snapTo(1f)
        }
    }
    val margeBasPx by rememberUpdatedState(with(densite) { io.github.jibrilfr.fahimtu.ui.components.LocalBottomPadding.current.toPx() })
    var allerAuVerset by remember { mutableStateOf(false) }

    // L'appli rouvre là où on s'était arrêté. Index 0 = en-tête ; le verset v est à l'index v.
    // La liste n'est créée qu'une fois les versets chargés (sinon la position serait ramenée au début),
    // et elle repart à zéro à chaque sourate ou verset demandé (depuis la liste des sourates, par exemple).
    key(sourate, ctx.quranRequests) {
        val debut = position.verse.coerceIn(0, v.size)
        val liste = rememberLazyListState(initialFirstVisibleItemIndex = debut)
        val portee = rememberCoroutineScope()

        fun zoneHautFenetre() = (bornes.ecran?.top ?: 0f) + hautZone

        /** Amène le verset [n] en haut de la zone de lecture. */
        suspend fun allerA(n: Int) {
            liste.scrollToItem(n)
            attendreAffichage()
            // Le verset se cale pile sous l'en-tête : c'est lui qui sera retenu comme position de lecture.
            if (n > 0) bornes.versets[n]?.let { liste.garderVisible(it, zoneHautFenetre(), Float.MAX_VALUE, enHaut = true) }
        }

        // Dès que la rangée de boutons du grand en-tête (retour, aller au verset, traduction) a défilé, l'en-tête compact
        // prend le relais. Sinon, rouvert au verset 1 (le haut de l'en-tête défile hors de l'écran mais il reste le premier
        // élément), il n'y avait plus ni retour, ni titre.
        // Le seuil : la marge au-dessus de cette rangée. Au-delà, elle passerait sous la barre d'état (à moitié cachée,
        // par exemple quand l'aperçu d'un mot fait défiler la page de quelques points) : l'en-tête compact la remplace.
        val seuilEntete = with(densite) { (margeHaut - barreEtat).toPx() }
        val enteteCache by remember {
            derivedStateOf { liste.firstVisibleItemIndex > 0 || liste.firstVisibleItemScrollOffset > seuilEntete }
        }

        LaunchedEffect(liste) {
            // Le verset repris s'affiche sous l'en-tête compact, pas caché dessous.
            snapshotFlow { liste.layoutInfo.totalItemsCount }.first { it > 0 }
            if (debut > 0) liste.scrollBy(-(hautZone - with(densite) { margeHaut.toPx() }))
            // La position d'affichage suit le défilement : l'onglet rouvre la sourate au même endroit.
            snapshotFlow { liste.versetEnHaut(hautZone) }.distinctUntilChanged().collect { i ->
                ctx.saveQuranPosition(sourate, i)
            }
        }
        // La vraie position de lecture (« Reprendre ») : un verset compte comme lu quand il reste affiché quelques
        // secondes, qu'on ait fait défiler ou non (une courte sourate se lit sans défiler). Ouvrir une sourate par erreur,
        // ou la parcourir vite, ne l'efface donc pas. Pendant que cette sourate est récitée, c'est l'écoute qui la tient
        // (voir [ecouterCoran]) ; le plus récent des deux l'emporte.
        LaunchedEffect(liste) {
            snapshotFlow { liste.layoutInfo.totalItemsCount }.first { it > 0 }
            snapshotFlow {
                val haut = if (enteteCache) hautZone else 0f
                liste.versetLu(haut, liste.layoutInfo.viewportSize.height - margeBasPx, hautZone, v.size)
            }.distinctUntilChanged().collectLatest { i ->
                delay(DUREE_LU_MS)
                val e = ctx.player.state.value
                if (e != null && e.surah == sourate && e.playing) return@collectLatest
                positionLue.memoriser(sourate, i)
            }
        }
        // Pendant la récitation, l'écran suit le verset récité et le garde entre l'en-tête et la barre de lecture.
        // Une fiche ouverte met ce suivi en pause (le mot étudié reste visible) ; il reprend quand elle se ferme.
        val ficheOuverte = ouvert != null
        LaunchedEffect(l?.verse, l?.surah, l?.playing, ficheOuverte) {
            if (l == null || l.surah != sourate || !l.playing) return@LaunchedEffect
            // Une récitation lancée ailleurs (depuis la fiche d'un mot) et suivie ici compte aussi pour « Reprendre ».
            positionLue.memoriser(sourate, l.verse)
            if (ficheOuverte) return@LaunchedEffect
            if (liste.layoutInfo.visibleItemsInfo.none { it.index == l.verse }) liste.scrollToItem(l.verse)
            attendreAffichage()
            val b = bornes.versets[l.verse] ?: return@LaunchedEffect
            val bas = ZoneLecture.hautBarre
                ?: ((bornes.ecran?.bottom ?: return@LaunchedEffect) - with(densite) { 200.dp.toPx() })
            liste.garderVisible(b, zoneHautFenetre(), bas - marge, enHaut = true)
        }
        // Dans un long verset, on suit aussi le mot récité quand il passe sous la barre de lecture.
        LaunchedEffect(l?.word) {
            if (l == null || l.surah != sourate || !l.playing || ficheOuverte || liste.isScrollInProgress) return@LaunchedEffect
            val m = l.word ?: return@LaunchedEffect
            if (liste.layoutInfo.visibleItemsInfo.none { it.index == l.verse }) return@LaunchedEffect
            val r = bornes.mots[l.verse to m] ?: return@LaunchedEffect
            val bas = ZoneLecture.hautApercu ?: ZoneLecture.hautBarre ?: return@LaunchedEffect
            if (r.bottom > bas - marge) liste.animateScrollBy(r.top - (zoneHautFenetre() + marge))
        }
        // Le mot ouvert reste visible entre l'en-tête et l'aperçu de la fiche (qui couvre la moitié basse de l'écran).
        // L'aperçu remonte un peu pendant une récitation (place de la barre de lecture) : on suit son haut réel.
        val hautApercu = ZoneLecture.hautApercu
        LaunchedEffect(ouvert, hautApercu) {
            val r = ouvert ?: return@LaunchedEffect
            // Fiche agrandie (plus d'aperçu) : rien à garder visible, la lecture ne bouge pas derrière.
            if (hautApercu == null) return@LaunchedEffect
            positionLue.marquerAstuceVue()
            if (liste.layoutInfo.visibleItemsInfo.none { it.index == r.verse }) liste.scrollToItem(r.verse)
            attendreAffichage()
            val ecran = bornes.ecran ?: return@LaunchedEffect
            val cible = bornes.mots[r.verse to (r.position ?: 0)] ?: bornes.versets[r.verse] ?: return@LaunchedEffect
            val basVisible = hautApercu ?: (ecran.top + ecran.height * 0.5f)
            liste.garderVisible(cible, zoneHautFenetre() + marge, basVisible - marge, enHaut = false)
        }

        // La fiche en aperçu demande quel mot est sous le doigt : un mot caché sous l'en-tête compact ne compte pas.
        val enteteCacheMaj by rememberUpdatedState(enteteCache)
        DisposableEffect(bornes) {
            val motSous: (Offset) -> QuranWord? = { p -> if (enteteCacheMaj && p.y < zoneHautFenetre()) null else bornes.motA(p) }
            ZoneLecture.motSous = motSous
            onDispose { if (ZoneLecture.motSous === motSous) ZoneLecture.motSous = null }
        }
        val versetsLongs = infos.verseCount > VERSETS_POUR_SAUT
        Box(Modifier.fillMaxSize().onGloballyPositioned { bornes.ecran = Rect(it.positionInWindow(), it.size.toSize()) }) {
            LazyColumn(
                state = liste,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = margeHaut,
                    // Le bas reste lisible au-dessus de la barre de lecture et de la barre des onglets.
                    bottom = maxOf(200.dp, io.github.jibrilfr.fahimtu.ui.components.LocalBottomPadding.current + 72.dp)
                )
            ) {
                item(key = "entete") {
                    EnTete(
                        numero = sourate, nom = infos.name, sens = infos.meaning, nbVersets = infos.verseCount, compris = compris,
                        lecture = l?.takeIf { it.surah == sourate },
                        surligner = reglages.highlightKnown,
                        traductions = reglages.translationsVisible,
                        nomTraduction = reglages.translation.label,
                        astuce = !positionLue.astuceVue,
                        surAstuceVue = { positionLue.marquerAstuceVue() },
                        surAllerAuVerset = if (versetsLongs) ({ allerAuVerset = true }) else null
                    )
                }
                itemsIndexed(v, key = { i, _ -> "$sourate:${i + 1}" }) { i, mots ->
                    Verset(
                        numero = i + 1, mots = mots, traduction = traductions[i + 1].takeIf { reglages.translationsVisible },
                        cartes = cartes, surligner = reglages.highlightKnown,
                        recite = l?.takeIf { it.surah == sourate && it.verse == i + 1 },
                        ouvert = cadre?.takeIf { it.verse == i + 1 }?.position,
                        opaciteCadre = { opaciteCadre.value },
                        bornes = bornes
                    )
                }
                // Fin de la sourate : on passe à la suivante d'un geste.
                ctx.database.surahs.getOrNull(sourate)?.let { suivante ->
                    item(key = "suivante") {
                        FilledTonalButton(
                            onClick = { ctx.openSurah(suivante.number, 0) },
                            modifier = Modifier.fillMaxWidth().padding(top = 16.dp)
                        ) { Text("Sourate suivante : ${suivante.number}. ${suivante.name}") }
                    }
                }
            }
            // L'en-tête a défilé : un en-tête compact (opaque) reste en haut : nom de la sourate, saut à un verset, lecture.
            androidx.compose.animation.AnimatedVisibility(
                enteteCache,
                enter = androidx.compose.animation.fadeIn(),
                exit = androidx.compose.animation.fadeOut()
            ) {
                EnTeteCompact(sourate, infos.name, surAllerAuVerset = if (versetsLongs) ({ allerAuVerset = true }) else null)
            }
        }
        if (allerAuVerset) {
            DialogueVerset(infos.verseCount, surFermer = { allerAuVerset = false }) { n ->
                allerAuVerset = false
                portee.launch { allerA(n) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun EnTete(
    numero: Int,
    nom: String,
    sens: String?,
    nbVersets: Int,
    compris: Int,
    lecture: RecitationState?,
    surligner: Boolean,
    traductions: Boolean,
    nomTraduction: String,
    astuce: Boolean,
    surAstuceVue: () -> Unit,
    surAllerAuVerset: (() -> Unit)?
) {
    val ctx = LocalAppContext.current
    val c = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
        // Barre d'actions : toujours les mêmes boutons, à la même place. L'écoute, elle, est en bas de l'écran
        // (pilule « Écouter », puis barre de lecture), toujours à portée de pouce.
        Row(Modifier.height(52.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { ctx.closeSurah() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Liste des sourates") }
            Spacer(Modifier.weight(1f))
            surAllerAuVerset?.let { IconButton(onClick = it) { Icon(Icons.Rounded.FormatListNumbered, "Aller au verset") } }
            FilterChip(
                selected = traductions,
                onClick = { ctx.settings.update { it.copy(translationsVisible = !it.translationsVisible) } },
                label = { Text("Traduction") },
                leadingIcon = { Icon(if (traductions) Icons.Rounded.Subtitles else Icons.Rounded.SubtitlesOff, null, Modifier.size(18.dp)) },
                modifier = Modifier.padding(end = 4.dp)
            )
        }
        // Le titre tient sur une ligne (il rétrécit plutôt que de se couper au milieu d'un mot), le sous-titre dessous.
        Text(
            nom,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
            autoSize = TextAutoSize.StepBased(minFontSize = 16.sp, maxFontSize = MaterialTheme.typography.headlineMedium.fontSize),
            modifier = Modifier.padding(start = 8.dp, top = 4.dp)
        )
        Text(
            listOfNotNull(sens, "sourate $numero", countLabel(nbVersets, "verset")).joinToString(" · "),
            style = MaterialTheme.typography.bodyMedium,
            color = c.onSurfaceVariant,
            modifier = Modifier.padding(start = 8.dp)
        )
        lecture?.error?.let { erreur ->
            Row(Modifier.padding(start = 8.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(erreur, color = c.error, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                if (lecture.offline) {
                    TextButton(onClick = {
                        ctx.player.stop()
                        ctx.openSoundDownloads()
                    }) { Text("Télécharger") }
                }
            }
        }
        Column(
            Modifier.fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(20.dp))
                .background(c.surfaceContainerLow).padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 4.dp)
        ) {
            Text("Tu comprends $compris % des mots", style = MaterialTheme.typography.bodyMedium)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Surligner les mots que je connais", style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
                    if (surligner) {
                        Text(
                            "Mots vus en clair, mots retenus en plus foncé",
                            style = MaterialTheme.typography.labelSmall,
                            color = c.onSurfaceVariant
                        )
                    }
                }
                Switch(surligner, { v -> ctx.settings.update { it.copy(highlightKnown = v) } })
            }
        }
        if (traductions) {
            Text(
                "Traduction : $nomTraduction",
                style = MaterialTheme.typography.labelSmall,
                color = c.onSurfaceVariant,
                modifier = Modifier.padding(start = 8.dp, top = 6.dp)
            )
        }
        // Une fois : rien ne montre que les mots et les numéros de verset se touchent.
        if (astuce) {
            Row(
                Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(20.dp)).background(c.secondaryContainer)
                    .padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Lightbulb, null, Modifier.size(20.dp), tint = c.onSecondaryContainer)
                Spacer(Modifier.width(10.dp))
                Text(
                    "Touche un mot pour voir son sens, et le numéro d’un verset pour l’écouter ou le copier.",
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.bodySmall,
                    color = c.onSecondaryContainer
                )
                TextButton(onClick = surAstuceVue) { Text("OK") }
            }
        }
        if (numero != 1 && numero != 9) {
            ArabicText(BASMALA, size = 26f, modifier = Modifier.fillMaxWidth().padding(top = 16.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Verset(
    numero: Int,
    mots: List<QuranWord>,
    traduction: String?,
    cartes: Map<Int, ReviewCard>,
    surligner: Boolean,
    recite: RecitationState?,
    /** Position du mot ouvert dans la fiche (ou dont la fiche vient de se fermer), s'il est dans ce verset. */
    ouvert: Int?,
    /** Opacité de son cadre : lue au dessin seulement (le fondu ne recompose pas le verset). */
    opaciteCadre: () -> Float,
    bornes: Bornes
) {
    val ctx = LocalAppContext.current
    val context = LocalContext.current
    val affichage = LocalDisplayOptions.current
    val echelle = affichage.arabicScale
    val couleurs = LocalAppColors.current
    val c = MaterialTheme.colorScheme
    var menu by remember { mutableStateOf(false) }
    val fondVerset by animateColorAsState(
        if (recite != null) c.primaryContainer.copy(alpha = 0.35f) else Color.Transparent,
        label = "verset"
    )
    val style = TextStyle(
        fontFamily = ArabicFont,
        fontSize = (27 * echelle).sp,
        lineHeight = (27 * echelle * 1.9f).sp,
        textDirection = TextDirection.Rtl,
        color = c.onSurface
    )
    val forme = RoundedCornerShape(12.dp)
    val sourate = mots.firstOrNull()?.reference?.surah ?: 0
    // Le verset quitte l'écran : ses mots ne peuvent plus être touchés.
    DisposableEffect(numero, mots) {
        onDispose { mots.forEach { bornes.placesMots.remove(numero to (it.reference.position ?: 0)) } }
    }

    @Composable
    fun Mot(m: QuranWord) {
        val pos = m.reference.position ?: 0
        val carte = cartes[m.wordId]
        val enCours = recite?.word == pos
        val estOuvert = ouvert == pos
        // Surlignage à deux niveaux, comme la double barre de l'Accueil : mot vu en clair, mot retenu en plus foncé.
        val fond = when {
            enCours -> c.tertiary.copy(alpha = 0.35f)
            !surligner || carte == null || !carte.seen -> Color.Transparent
            carte.mastery >= SEUIL_RETENU -> c.primary.copy(alpha = if (couleurs.isDark) 0.45f else 0.38f)
            else -> c.primary.copy(alpha = if (couleurs.isDark) 0.22f else 0.14f)
        }
        Text(
            m.form,
            style = style,
            modifier = Modifier
                // On ne suit la place que des mots qui comptent : le mot récité et le mot ouvert.
                .then(
                    if (enCours ||
                        estOuvert
                    ) {
                        Modifier.onGloballyPositioned { bornes.mots[numero to pos] = Rect(it.positionInWindow(), it.size.toSize()) }
                    } else {
                        Modifier
                    }
                )
                // Pour tous les mots, une seule fois : la place reste à jour d'elle-même (le mot touché sous la fiche).
                .onPlaced { bornes.placesMots[numero to pos] = it to m }
                .clip(forme).background(fond)
                .then(
                    if (estOuvert) {
                        Modifier.drawWithContent {
                            drawContent()
                            val trait = 2.dp.toPx()
                            drawRoundRect(
                                c.primary.copy(alpha = opaciteCadre()),
                                topLeft = Offset(trait / 2f, trait / 2f),
                                size = Size(size.width - trait, size.height - trait),
                                cornerRadius = CornerRadius(12.dp.toPx() - trait / 2f),
                                style = Stroke(trait)
                            )
                        }
                    } else {
                        Modifier
                    }
                )
                .semantics {
                    val prononciation = PhonetiqueVerset.transcrire(m.form, affichage.academicPhonetics)
                    contentDescription = listOfNotNull(prononciation, m.meaningHere?.let { "« $it »" }).joinToString(", ")
                }
                .clickable(onClickLabel = "Voir le sens de ce mot") { ctx.nav.open(Screen.WordSheet(m.wordId, m.reference)) }
                .padding(horizontal = 5.dp)
        )
    }

    Column(
        Modifier.fillMaxWidth()
            .onGloballyPositioned { bornes.versets[numero] = Rect(it.positionInWindow(), it.size.toSize()) }
            .padding(vertical = 4.dp).clip(RoundedCornerShape(24.dp)).background(fondVerset).padding(vertical = 10.dp, horizontal = 4.dp)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalArrangement = Arrangement.Center) {
                mots.dropLast(1).forEach { Mot(it) }
                // Le numéro du verset suit toujours le dernier mot : jamais seul sur une ligne.
                Row(verticalAlignment = Alignment.CenterVertically) {
                    mots.lastOrNull()?.let { Mot(it) }
                    Box {
                        Box(
                            Modifier.padding(horizontal = 4.dp).size(32.dp).clip(CircleShape)
                                .background(c.secondaryContainer).clickable(onClickLabel = "Écouter ou copier ce verset") { menu = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "$numero",
                                style = MaterialTheme.typography.labelMedium,
                                color = c.onSecondaryContainer,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.semantics { contentDescription = "Verset $numero" }
                            )
                        }
                        // Le menu se lit de gauche à droite, comme le reste de l'appli.
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            DropdownMenu(menu, { menu = false }) {
                                DropdownMenuItem({ Text("Écouter ce verset") }, {
                                    menu = false
                                    ctx.ecouterCoran(sourate, numero, numero)
                                })
                                DropdownMenuItem({ Text("Écouter depuis ce verset") }, {
                                    menu = false
                                    ctx.ecouterCoran(sourate, numero, ctx.database.surahs[sourate - 1].verseCount)
                                })
                                DropdownMenuItem({ Text("Copier le verset") }, {
                                    menu = false
                                    val texte =
                                        mots.joinToString(" ") { it.form } + (traduction?.let { "\n$it" } ?: "") + "\n($sourate:$numero)"
                                    (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager)
                                        .setPrimaryClip(ClipData.newPlainText("Verset $sourate:$numero", texte))
                                    ctx.showMessage("Verset copié")
                                })
                            }
                        }
                    }
                }
            }
        }
        if (traduction != null) {
            Text(
                traduction,
                style = MaterialTheme.typography.bodyMedium,
                color = c.onSurfaceVariant,
                modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 4.dp)
            )
        }
        Spacer(Modifier.height(2.dp))
    }
}

@Composable
private fun EnTeteCompact(numero: Int, nom: String, surAllerAuVerset: (() -> Unit)?) {
    val ctx = LocalAppContext.current
    Row(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background)
            .padding(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding())
            .height(HAUTEUR_COMPACTE)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = { ctx.closeSurah() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Liste des sourates") }
        Text(
            "$numero. $nom",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        surAllerAuVerset?.let { IconButton(onClick = it) { Icon(Icons.Rounded.FormatListNumbered, "Aller au verset") } }
    }
}

/** « Aller au verset » : un numéro, et la lecture s'y place. */
@Composable
private fun DialogueVerset(nbVersets: Int, surFermer: () -> Unit, surChoix: (Int) -> Unit) {
    var texte by remember { mutableStateOf("") }
    val n = texte.toIntOrNull()?.takeIf { it in 1..nbVersets }
    AlertDialog(
        onDismissRequest = surFermer,
        title = { Text("Aller au verset") },
        text = {
            OutlinedTextField(
                texte,
                { t -> texte = t.filter(Char::isDigit).take(3) },
                label = { Text("Numéro, de 1 à $nbVersets") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { n?.let(surChoix) })
            )
        },
        confirmButton = { TextButton(onClick = { n?.let(surChoix) }, enabled = n != null) { Text("Y aller") } },
        dismissButton = { TextButton(onClick = surFermer) { Text("Annuler") } }
    )
}
