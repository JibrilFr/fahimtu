package io.github.jibrilfr.fahimtu.ui.accueil

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import io.github.jibrilfr.fahimtu.review.LearningPath
import io.github.jibrilfr.fahimtu.ui.LocalAppContext
import io.github.jibrilfr.fahimtu.ui.Screen
import io.github.jibrilfr.fahimtu.ui.SessionType
import io.github.jibrilfr.fahimtu.ui.Tab
import io.github.jibrilfr.fahimtu.ui.components.ArabicText
import io.github.jibrilfr.fahimtu.ui.components.LocalDisplayOptions
import io.github.jibrilfr.fahimtu.ui.components.LongPressMenu
import io.github.jibrilfr.fahimtu.ui.components.ScreenTitle
import io.github.jibrilfr.fahimtu.ui.components.WindowBounds
import io.github.jibrilfr.fahimtu.ui.countLabel
import io.github.jibrilfr.fahimtu.ui.mots.IconeAstuce
import io.github.jibrilfr.fahimtu.ui.mots.LECON_PETITS_MOTS
import io.github.jibrilfr.fahimtu.ui.mots.PastilleAstuce
import io.github.jibrilfr.fahimtu.ui.theme.LocalAppColors
import java.util.Locale
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.roundToInt

/** Accueil (cahier des charges, §6) : progression, séance du jour, prochains nouveaux mots. */
@Composable
fun EcranAccueil() {
    val ctx = LocalAppContext.current
    val cartes by ctx.progress.cards.collectAsStateWithLifecycle()
    val joursActifs by ctx.progress.activeDays.collectAsStateWithLifecycle()
    val reglages by ctx.settings.settings.collectAsStateWithLifecycle()
    val aujourdhui = ctx.today()
    val parcours = remember(cartes, aujourdhui) { LearningPath(ctx.database.words, ctx.database.totalOccurrences, cartes, aujourdhui) }

    val compris = remember(parcours) { parcours.understood() }
    val vus = remember(parcours) { parcours.seen() }
    val restants = remember(parcours, reglages.goal) { parcours.remainingForGoal(reglages.goal) }
    val aReviser = remember(parcours) { parcours.dueWords().size }
    val apprisAujourdhui = parcours.learnedToday()
    val file = remember(parcours) { parcours.newWordQueue() }
    // Pas plus de nouveaux mots annoncés qu'il n'en reste à apprendre.
    val nouveauxDuJour = (reglages.pace - apprisAujourdhui).coerceAtLeast(0).coerceAtMost(file.size)
    val serie = LearningPath.streak(joursActifs, aujourdhui)

    val defilement = rememberScrollState()
    io.github.jibrilfr.fahimtu.ui.ScrollToTopEffect { defilement.animateScrollTo(0) }

    // L'astuce « Les petits mots collés » : une carte sous la séance du jour, jusqu'à ce qu'elle soit faite.
    // L'appui long la soulève (le reste de l'écran flouté) avec « Marquer comme faite », comme dans l'Alphabet.
    val lecons by ctx.progress.lessons.collectAsStateWithLifecycle()
    val haptique = LocalHapticFeedback.current
    val flou = rememberHazeState()
    var menuAstuce by remember { mutableStateOf<Rect?>(null) }
    var origine by remember { mutableStateOf(Offset.Zero) }
    BackHandler(enabled = menuAstuce != null) { menuAstuce = null }
    val marquerAstuce: () -> Unit = {
        menuAstuce = null
        ctx.progress.markLessonDone(LECON_PETITS_MOTS)
    }

    Box(Modifier.fillMaxSize().onGloballyPositioned { origine = it.positionInWindow() }) {
        // La marge du haut reste hors de la zone qui défile : le contenu ne passe plus sous l'heure.
        Column(
            Modifier.fillMaxSize().hazeSource(flou).statusBarsPadding().verticalScroll(defilement)
                .padding(horizontal = 16.dp).padding(
                    top = 16.dp,
                    bottom = io.github.jibrilfr.fahimtu.ui.components.LocalBottomPadding.current
                )
        ) {
            // ---------------------------------------------------------------- en-tête
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).padding(start = 4.dp)) {
                    ScreenTitle("Accueil")
                    if (serie >= 2) {
                        Text(
                            "$serie jours de suite",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = { ctx.nav.open(Screen.Settings) }) { Icon(Icons.Rounded.Settings, "Réglages") }
            }
            Spacer(Modifier.height(16.dp))

            // ---------------------------------------------------------------- progression : ce que tu comprends, ce que tu as vu
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(32.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .clickable(onClickLabel = "Voir ma progression", role = Role.Button) { ctx.nav.open(Screen.MyProgress) }
                    .padding(start = 24.dp, end = 16.dp, top = 18.dp, bottom = 22.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Tu comprends",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    // Rend visible que la carte se touche.
                    Text("Ma progression", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    Icon(
                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.padding(end = 8.dp)) {
                    Text(
                        "${pourcent(compris)} %",
                        fontSize = 64.sp,
                        lineHeight = 64.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-2).sp,
                        maxLines = 1
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "des mots du Coran",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f).padding(bottom = 8.dp)
                    )
                }
                Column(Modifier.padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    BarreComprehension(compris, vus, reglages.goal)
                    LegendeComprehension(compris, vus)
                    Text(
                        phraseObjectif(reglages.goal, compris, restants),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(16.dp))

            // ---------------------------------------------------------------- séance du jour : la grosse pilule de la maquette
            val rienAFaire = aReviser == 0 && nouveauxDuJour == 0
            Row(
                // Hauteur souple : avec une grande police, la pilule grandit au lieu d'être rognée.
                Modifier.fillMaxWidth().heightIn(min = 80.dp).clip(RoundedCornerShape(40.dp)).background(MaterialTheme.colorScheme.primary)
                    .clickable(onClickLabel = "Lancer la séance", role = Role.Button) {
                        ctx.nav.open(Screen.Session(if (rienAFaire) SessionType.LEARN else SessionType.ALL))
                    }
                    .padding(start = 26.dp, end = 14.dp, top = 12.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        when {
                            rienAFaire -> "Séance terminée"
                            aReviser > 0 && nouveauxDuJour == 0 -> "Révision du jour"
                            else -> "Séance du jour"
                        },
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Text(
                        when {
                            rienAFaire && file.isEmpty() -> "Tu as vu tous les mots"

                            rienAFaire -> "Encore 5 mots ?"

                            else -> listOfNotNull(
                                aReviser.takeIf { it > 0 }?.let { countLabel(it, "mot") + " à revoir" },
                                nouveauxDuJour.takeIf { it > 0 }?.let { countLabel(it, "nouveau mot", "nouveaux mots") },
                                // Espaces insécables : « environ 7 min » ne se coupe pas avant « min ».
                                "environ ${LearningPath.durationMinutes(aReviser, nouveauxDuJour)} min"
                            ).joinToString(" · ")
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
                Spacer(Modifier.width(8.dp))
                Box(
                    Modifier.size(52.dp).clip(CircleShape).background(MaterialTheme.colorScheme.onPrimary),
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Rounded.PlayArrow, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(30.dp)) }
            }
            if (!rienAFaire && aReviser > 0 && nouveauxDuJour > 0) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { ctx.nav.open(Screen.Session(SessionType.REVIEW)) }) { Text("Seulement réviser") }
                    Text("·")
                    TextButton(onClick = { ctx.nav.open(Screen.Session(SessionType.LEARN)) }) { Text("Seulement apprendre") }
                }
            } else {
                Spacer(Modifier.height(12.dp))
            }

            // ---------------------------------------------------------------- l'astuce à voir une fois
            AnimatedVisibility(
                visible = LECON_PETITS_MOTS !in lecons,
                enter = fadeIn(),
                exit = fadeOut() + shrinkVertically()
            ) {
                CarteAstuce(
                    cachee = menuAstuce != null,
                    ouvrirMenu = { r ->
                        haptique.performHapticFeedback(HapticFeedbackType.LongPress)
                        menuAstuce = r
                    },
                    marquerFaite = marquerAstuce
                )
            }

            // ---------------------------------------------------------------- bilan du jour
            val revusAujourdhui = cartes.values.count { it.lastReviewDay == aujourdhui && it.seenOn != aujourdhui }
            if (revusAujourdhui + apprisAujourdhui > 0) {
                Text(
                    "Aujourd’hui : " + listOfNotNull(
                        revusAujourdhui.takeIf { it > 0 }?.let { countLabel(it, "mot revu", "mots revus") },
                        apprisAujourdhui.takeIf { it > 0 }?.let { countLabel(it, "nouveau mot", "nouveaux mots") }
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    textAlign = TextAlign.Center
                )
            }

            // ---------------------------------------------------------------- nouvelle version sur GitHub
            io.github.jibrilfr.fahimtu.ui.components.UpdateCard(reglages.checkForUpdates)

            // ---------------------------------------------------------------- apprendre à lire l'arabe
            if (!reglages.alphabetKnown && !reglages.alphabetTab) CarteAlphabet()

            // ---------------------------------------------------------------- sons en cours de téléchargement
            BandeauTelechargement()

            // ---------------------------------------------------------------- prochains nouveaux mots, en tuiles espacées
            if (file.isNotEmpty()) {
                // Avec une grande police, le compteur passe sous le titre au lieu de le couper en deux lignes.
                @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
                androidx.compose.foundation.layout.FlowRow(
                    Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 8.dp, start = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    itemVerticalAlignment = Alignment.Bottom
                ) {
                    Text("Prochains nouveaux mots", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(end = 12.dp))
                    Text(
                        "$apprisAujourdhui / ${reglages.pace} aujourd’hui",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)),
                    verticalArrangement = Arrangement.spacedBy(io.github.jibrilfr.fahimtu.ui.components.TILE_SPACING)
                ) {
                    file.take(5).forEach { m -> TuileProchainMot(m, garde = cartes[m.id]?.kept == true) }
                }
            }
        }

        menuAstuce?.let { r ->
            LongPressMenu(
                bounds = r,
                origin = origine,
                blurSource = flou,
                shape = FORME_ASTUCE,
                label = "Marquer comme faite",
                icon = Icons.Rounded.CheckCircle,
                onDismiss = { menuAstuce = null },
                onAction = marquerAstuce
            ) { ContenuAstuce() }
        }
    }
}

private val FORME_ASTUCE = RoundedCornerShape(24.dp)

/**
 * « Avant de commencer : les petits mots collés » (décision du 17/12/2026) : une astuce à voir une seule fois,
 * pas une suite de leçons. Toucher l'ouvre ; l'appui long propose « Marquer comme faite » (aussi pour TalkBack).
 * [cachee] : la carte est soulevée par le menu de l'appui long.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CarteAstuce(cachee: Boolean, ouvrirMenu: (Rect) -> Unit, marquerFaite: () -> Unit) {
    val ctx = LocalAppContext.current
    val cadre = remember { WindowBounds() }
    val ouvrir = { ctx.nav.open(Screen.AttachedWordsLesson) }
    val appuiLong = {
        cadre.rect?.let(ouvrirMenu)
        Unit
    }
    Box(
        Modifier.fillMaxWidth().padding(bottom = 12.dp)
            .onGloballyPositioned { cadre.rect = it.boundsInWindow() }
            .graphicsLayer { alpha = if (cachee) 0f else 1f }
            .clip(FORME_ASTUCE)
            .combinedClickable(onClick = ouvrir, onLongClick = appuiLong, onLongClickLabel = "Marquer comme faite")
            .clearAndSetSemantics {
                contentDescription = "Avant de commencer : les petits mots collés. Astuce à voir une fois, 3 minutes."
                role = Role.Button
                onClick(label = "Ouvrir l’astuce") {
                    ouvrir()
                    true
                }
                onLongClick(label = "Marquer comme faite") {
                    appuiLong()
                    true
                }
                customActions = listOf(
                    CustomAccessibilityAction("Marquer comme faite") {
                        marquerFaite()
                        true
                    }
                )
            }
    ) { ContenuAstuce() }
}

@Composable
private fun ContenuAstuce() {
    val c = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().clip(FORME_ASTUCE).background(c.secondaryContainer)
            .padding(start = 16.dp, end = 12.dp, top = 14.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(40.dp).clip(CircleShape).background(c.tertiaryContainer), contentAlignment = Alignment.Center) {
            Icon(IconeAstuce, null, tint = c.onTertiaryContainer, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                "Avant de commencer : les petits mots collés",
                style = MaterialTheme.typography.titleSmall,
                color = c.onSecondaryContainer
            )
            Text(
                "« et », « par », « le »… collés au début ou à la fin des mots : apprends à les reconnaître.",
                style = MaterialTheme.typography.bodySmall,
                color = c.onSecondaryContainer
            )
            PastilleAstuce(Modifier.padding(top = 2.dp))
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = c.onSecondaryContainer)
    }
}

/** Un des prochains nouveaux mots : l'arabe, la prononciation, le sens, et combien de fois il revient dans le Coran. */
@Composable
private fun TuileProchainMot(m: io.github.jibrilfr.fahimtu.data.Word, garde: Boolean) {
    val ctx = LocalAppContext.current
    val affichage = LocalDisplayOptions.current
    Row(
        Modifier.fillMaxWidth().clip(io.github.jibrilfr.fahimtu.ui.components.TileShape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .clickable(onClickLabel = "Ouvrir la fiche") { ctx.nav.open(Screen.WordSheet(m.id)) }
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.widthIn(min = 80.dp), contentAlignment = Alignment.Center) {
            ArabicText(m.arabic, size = 24f, color = LocalAppColors.current.categoryColor(m.category), lineHeightFactor = 1.6f)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            val phonetique = if (!affichage.phonetics) {
                null
            } else if (affichage.academicPhonetics) {
                m.academicPhonetic
            } else {
                m.frenchPhonetic
            }
            Text(
                listOfNotNull(phonetique?.takeIf { it.isNotBlank() }, m.meaning.takeIf { it.isNotBlank() }).joinToString(" · "),
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                "${m.occurrences} fois dans le Coran",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (garde) Icon(Icons.Rounded.Bookmark, "Dans les mots gardés", Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
    }
}

/** Le téléchargement des sons, à part : il se redessine à chaque pas sans recalculer tout l'Accueil. */
@Composable
private fun BandeauTelechargement() {
    val ctx = LocalAppContext.current
    val telechargements by ctx.downloads.states.collectAsStateWithLifecycle()
    val enCours = telechargements.filterKeys { it == "mots" || it == "alphabet" || it == "noms" }.values.filter { it.active }
    if (enCours.isEmpty()) return
    val avancement = enCours.minOf { it.progress }
    Row(
        Modifier.fillMaxWidth().padding(bottom = 12.dp).clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow).clickable(onClickLabel = "Ouvrir Sons hors ligne") {
                ctx.openSoundDownloads()
            }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        androidx.compose.material3.CircularProgressIndicator(progress = { avancement }, modifier = Modifier.size(20.dp), strokeWidth = 3.dp)
        Spacer(Modifier.width(12.dp))
        val texte = when {
            enCours.all { it.waitingForWifi && it.offline } -> "Sons en pause : pas de connexion"
            enCours.all { it.waitingForWifi } -> "Sons en attente du Wi-Fi"
            else -> "Téléchargement des sons… ${(avancement * 100).roundToInt()} %"
        }
        Text(texte, style = MaterialTheme.typography.bodyMedium)
    }
}

/**
 * Pour ceux qui ont dit ne pas lire l'arabe et n'ont pas l'onglet Alphabet (décision du 16/12/2026) :
 * une petite carte qui l'ajoute et l'ouvre. La croix la masque pour de bon.
 */
@Composable
private fun CarteAlphabet() {
    val ctx = LocalAppContext.current
    val prefs = remember { ctx.app.getSharedPreferences("accueil", Context.MODE_PRIVATE) }
    var masquee by remember { mutableStateOf(prefs.getBoolean(CLE_ALPHABET_MASQUE, false)) }
    if (masquee) return
    Row(
        Modifier.fillMaxWidth().padding(bottom = 12.dp).clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.secondaryContainer)
            .clickable(onClickLabel = "Ajouter et ouvrir l’onglet Alphabet", role = Role.Button) {
                ctx.settings.update { it.copy(alphabetTab = true) }
                ctx.nav.closeAll()
                ctx.nav.tab = Tab.ALPHABET
            }
            .padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ArabicText("أ ب ت", size = 22f, color = MaterialTheme.colorScheme.onSecondaryContainer)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                "Apprends à lire l’arabe",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Text(
                "Des leçons courtes, lettre par lettre. L’onglet Alphabet s’ajoute en bas.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
        IconButton(onClick = {
            prefs.edit().putBoolean(CLE_ALPHABET_MASQUE, true).apply()
            masquee = true
        }) {
            Icon(Icons.Rounded.Close, "Masquer ce message", tint = MaterialTheme.colorScheme.onSecondaryContainer)
        }
    }
}

private const val CLE_ALPHABET_MASQUE = "carte_alphabet_masquee"

/** « Objectif 80 % : encore 364 mots », ou « atteint », ou « tous ses mots sont vus ». */
internal fun phraseObjectif(objectif: Int, compris: Double, restants: Int): String = when {
    compris * 100 >= objectif -> "Objectif $objectif % atteint !"
    restants > 0 -> "Objectif $objectif % : encore ${countLabel(restants, "mot")}"
    else -> "Objectif $objectif % : tous ses mots sont vus, continue de les réviser"
}

/** Un pourcentage lisible : « 57 », ou « 2,3 » sous 10 % pour que le chiffre bouge dès la première séance. */
internal fun pourcent(part: Double): String {
    val p = part * 100
    if (p <= 0.0) return "0"
    if (p >= 10.0) return p.roundToInt().toString()
    val dixiemes = max(0.1, floor(p * 10) / 10)
    return String.format(Locale.FRANCE, "%.1f", dixiemes).removeSuffix(",0")
}

/**
 * La double barre (décision du 16/12/2026) : derrière, en couleur d'accent transparente, la part des mots vus ;
 * devant, pleine, la part comprise. Un petit trait marque l'objectif.
 */
@Composable
internal fun BarreComprehension(compris: Double, vus: Double, objectif: Int, modifier: Modifier = Modifier) {
    val accent = MaterialTheme.colorScheme.primary
    val piste = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
    val repere = MaterialTheme.colorScheme.onSurfaceVariant
    val c by animateFloatAsState(compris.toFloat().coerceIn(0f, 1f), label = "compris")
    val v by animateFloatAsState(vus.toFloat().coerceIn(0f, 1f), label = "vus")
    val description = "Tu comprends ${pourcent(compris)} % et tu as vu ${pourcent(vus)} % des mots du Coran. Objectif : $objectif %."
    Canvas(Modifier.fillMaxWidth().height(22.dp).then(modifier).semantics { contentDescription = description }) {
        val hauteur = 12.dp.toPx()
        val haut = (size.height - hauteur) / 2
        val rayon = CornerRadius(hauteur / 2)
        drawRoundRect(piste, topLeft = Offset(0f, haut), size = Size(size.width, hauteur), cornerRadius = rayon)
        if (v > 0f) {
            drawRoundRect(
                accent.copy(alpha = 0.35f),
                topLeft = Offset(0f, haut),
                size = Size(max(hauteur, size.width * v), hauteur),
                cornerRadius = rayon
            )
        }
        if (c > 0f) {
            drawRoundRect(
                accent,
                topLeft = Offset(0f, haut),
                size = Size(max(hauteur, size.width * c), hauteur),
                cornerRadius = rayon
            )
        }
        // Repère de l'objectif.
        val x = size.width * objectif / 100f
        drawLine(repere, Offset(x, 0f), Offset(x, size.height), strokeWidth = 2.dp.toPx())
    }
}

/** « ● Compris 12 % · ● Vus 30 % ». */
@Composable
internal fun LegendeComprehension(compris: Double, vus: Double) {
    val accent = MaterialTheme.colorScheme.primary
    Row(verticalAlignment = Alignment.CenterVertically) {
        Pastille(accent)
        Text(
            " Compris ${pourcent(compris)} %",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text("  ·  ", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Pastille(accent.copy(alpha = 0.35f))
        Text(" Vus ${pourcent(vus)} %", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun Pastille(couleur: Color) {
    Box(Modifier.size(10.dp).clip(CircleShape).background(couleur))
}
