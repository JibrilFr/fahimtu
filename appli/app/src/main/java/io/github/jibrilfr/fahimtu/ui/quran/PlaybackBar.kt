package io.github.jibrilfr.fahimtu.ui.coran

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.chrisbanes.haze.HazeState
import io.github.jibrilfr.fahimtu.audio.RecitationState
import io.github.jibrilfr.fahimtu.ui.AppContext
import io.github.jibrilfr.fahimtu.ui.LocalAppContext
import io.github.jibrilfr.fahimtu.ui.components.frostedGlass

/** Où se trouve la barre de lecture à l'écran : le Coran garde le verset récité au-dessus d'elle. */
object ZoneLecture {
    /** Haut de la barre de lecture, en pixels dans la fenêtre ; null si elle n'est pas affichée. */
    var hautBarre by mutableStateOf<Float?>(null)

    /** Haut de l'aperçu de la fiche (ouverte depuis le Coran), en pixels dans la fenêtre ; null sans aperçu. */
    var hautApercu by mutableStateOf<Float?>(null)

    /**
     * Le mot du verset affiché à cet endroit de la fenêtre (pixels), posé par l'écran du Coran tant qu'il est
     * affiché ; null ailleurs. La fiche en aperçu s'en sert : toucher un autre mot ouvre directement sa fiche.
     */
    var motSous: ((androidx.compose.ui.geometry.Offset) -> io.github.jibrilfr.fahimtu.data.QuranWord?)? = null
}

/**
 * Récitation lancée depuis l'onglet Coran : comme [AppContext.recite], et en plus « Reprendre » suit le verset
 * qu'on entend (le plus récent, lecture ou écoute, l'emporte), même si on change d'onglet ou quitte l'appli.
 */
fun AppContext.ecouterCoran(sourate: Int, depuis: Int, jusqua: Int) {
    recite(sourate, depuis, jusqua)
    val position = PositionLecture.de(app)
    player.onVerseHeard = { s, v -> position.memoriser(s, v) }
}

/**
 * « Reprendre » › « Écouter » (liste des sourates) : ouvre la sourate au verset retenu et lance la récitation à partir
 * de lui, avec le récitateur choisi (fichiers téléchargés, sinon en ligne ; sans connexion, le message habituel).
 */
fun AppContext.reprendreEnEcoutant(sourate: Int, verset: Int, nbVersets: Int) {
    val depuis = verset.coerceIn(1, nbVersets)
    val l = player.state.value
    openSurah(sourate, verset)
    // Cette récitation est déjà là, sur ce verset (en pause, par exemple) : on la reprend plutôt que de la relancer.
    if (l != null && l.surah == sourate && l.verse == depuis && l.error == null) {
        if (!l.playing) player.resume()
    } else {
        ecouterCoran(sourate, depuis, nbVersets)
    }
}

/** Lecture / pause / reprise après une erreur : la même action pour tous les boutons Lecture du Coran. */
fun AppContext.basculerLecture(l: RecitationState?, sourate: Int, depuis: Int, jusqua: Int) {
    when {
        l == null || l.surah != sourate -> ecouterCoran(sourate, depuis, jusqua)
        l.error != null -> player.retry()
        l.playing -> player.pause()
        else -> player.resume()
    }
}

/** Le contenu du bouton Lecture : un indicateur de chargement bien visible, sinon Lecture ou Pause. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun IconeLecture(l: RecitationState?, taille: androidx.compose.ui.unit.Dp, libelleLecture: String = "Écouter") {
    when {
        l?.loading == true -> LoadingIndicator(Modifier.size(taille), color = LocalContentColor.current)
        l?.error != null -> Icon(Icons.Rounded.Refresh, "Réessayer")
        l?.playing == true -> Icon(Icons.Rounded.Pause, "Pause")
        else -> Icon(Icons.Rounded.PlayArrow, if (l != null) "Reprendre" else libelleLecture)
    }
}

/**
 * Petite barre de lecture flottante, au-dessus de la barre des onglets, tant qu'une récitation est en cours :
 * sourate et verset, pause / reprise, arrêt. La toucher ramène au verset récité.
 */
@Composable
fun BarreLecture(etatFlou: HazeState?, modifier: Modifier = Modifier) {
    val ctx = LocalAppContext.current
    val lecture by ctx.player.state.collectAsStateWithLifecycle()
    val l = lecture
    DisposableEffect(l != null) { onDispose { ZoneLecture.hautBarre = null } }
    if (l == null) return
    val sourate = ctx.database.surahs.getOrNull(l.surah - 1)
    Row(
        modifier.widthIn(max = 420.dp)
            .onGloballyPositioned { ZoneLecture.hautBarre = it.positionInWindow().y }
            .frostedGlass(etatFlou, CircleShape)
            .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f), CircleShape)
            .clickable(onClickLabel = "Aller au verset récité") { ctx.openSurah(l.surah, l.verse) }
            .padding(start = 18.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(sourate?.name ?: "", style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                l.error ?: "Verset ${l.verse} · ${l.reciter.label}",
                style = MaterialTheme.typography.bodySmall,
                color = if (l.error != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (l.offline) {
            // Sans connexion : la solution est à un toucher.
            TextButton(onClick = {
                ctx.player.stop()
                ctx.openSoundDownloads()
            }) { Text("Télécharger") }
        } else {
            FilledIconButton(
                onClick = { ctx.basculerLecture(l, l.surah, l.verse, sourate?.verseCount ?: l.verse) },
                modifier = Modifier.size(44.dp)
            ) { IconeLecture(l, 24.dp) }
        }
        IconButton(onClick = { ctx.player.stop() }) { Icon(Icons.Rounded.Close, "Arrêter la récitation") }
    }
}

/**
 * Sourate ouverte, sans récitation : une petite pilule « Écouter » reste en bas au centre, au-dessus des onglets
 * (même verre que la barre de lecture). Elle lance la récitation à partir du premier verset affiché, puis la barre
 * de lecture prend sa place (voir la coque, `MainShell.kt`).
 */
@Composable
fun PiluleEcoute(etatFlou: HazeState?, modifier: Modifier = Modifier) {
    val ctx = LocalAppContext.current
    val c = MaterialTheme.colorScheme
    val p = ctx.quranPosition
    val nbVersets = ctx.database.surahs.getOrNull(p.surah - 1)?.verseCount ?: return
    val depuis = p.verse.coerceIn(1, nbVersets)
    Row(
        modifier
            .frostedGlass(etatFlou, CircleShape)
            .border(0.5.dp, c.outlineVariant.copy(alpha = 0.6f), CircleShape)
            .clickable(onClickLabel = "Écouter la récitation") { ctx.ecouterCoran(p.surah, depuis, nbVersets) }
            .animateContentSize()
            .padding(start = 6.dp, end = 20.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(36.dp).clip(CircleShape).background(c.primary), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.PlayArrow, null, Modifier.size(22.dp), tint = c.onPrimary)
        }
        Spacer(Modifier.width(10.dp))
        Column {
            Text("Écouter", style = MaterialTheme.typography.titleSmall, maxLines = 1)
            // D'où partira la récitation : le verset en haut de l'écran (il suit le défilement).
            Text(
                if (p.verse <= 1) "depuis le début" else "depuis le verset $depuis",
                style = MaterialTheme.typography.bodySmall,
                color = c.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}
