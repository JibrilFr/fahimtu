package io.github.jibrilfr.fahimtu.ui.mots

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jibrilfr.fahimtu.BuildConfigLite
import io.github.jibrilfr.fahimtu.data.Reference
import io.github.jibrilfr.fahimtu.data.Verse
import io.github.jibrilfr.fahimtu.data.Word
import io.github.jibrilfr.fahimtu.ui.AppContext
import io.github.jibrilfr.fahimtu.ui.LocalAppContext
import io.github.jibrilfr.fahimtu.ui.Screen
import io.github.jibrilfr.fahimtu.ui.components.ArabicText
import io.github.jibrilfr.fahimtu.ui.components.LocalBottomPadding
import io.github.jibrilfr.fahimtu.ui.components.LocalDisplayOptions
import io.github.jibrilfr.fahimtu.ui.countLabel
import io.github.jibrilfr.fahimtu.ui.theme.ArabicFont
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Charge un verset (texte arabe et traduction choisie) hors du fil principal. */
@Composable
fun chargerVerset(ref: Reference?): Verse? {
    val ctx = LocalAppContext.current
    val traduction = ctx.settings.current.translation.source
    val v by produceState<Verse?>(null, ref, traduction) {
        value = ref?.let { withContext(Dispatchers.IO) { ctx.database.verse(it, traduction) } }
    }
    return v
}

// --------------------------------------------------------------------- arabe au milieu du français

private val ARABE = Regex("""[؀-ۿݐ-ݿࢠ-ࣿﭐ-﷿ﹰ-﻿]+(?:[  ]+[؀-ۿݐ-ݿࢠ-ࣿﭐ-﷿ﹰ-﻿]+)*""")

/**
 * Isole chaque passage arabe d'un texte français (marques Unicode FSI / PDI) : « قَلْب → قُلُوب » s'affiche
 * dans l'ordre où on l'a écrit, au lieu d'être retourné en bloc de droite à gauche. Les mots arabes qui se
 * suivent (séparés par des espaces) restent ensemble, dans l'ordre de lecture arabe.
 */
fun String.arabeIsole(): String = if (none { it in '؀'..'ۿ' || it in 'ݐ'..'ࣿ' || it in 'ﭐ'..'﻿' }) {
    this
} else {
    ARABE.replace(this) { "⁨${it.value}⁩" }
}

/** « Al-Baqara (2), verset 8 » : la référence d'un verset, avec le nom de la sourate. */
fun nomVerset(ctx: AppContext, ref: Reference): String {
    val nom = ctx.database.surahs.getOrNull(ref.surah - 1)?.name
    return if (nom != null) "$nom (${ref.surah}), verset ${ref.verse}" else "Sourate ${ref.surah}, verset ${ref.verse}"
}

/**
 * Ouvre le verset dans l'onglet Coran sans perdre le mot : la fiche du mot se rouvre en aperçu, sur le verset,
 * et un message propose de revenir exactement où on était (fiche, liste des versets…).
 */
fun ouvrirDansLeCoran(ctx: AppContext, ref: Reference, motId: Int?) {
    val pile = ctx.nav.stack.toList()
    val onglet = ctx.nav.tab
    // Où on en était dans chaque écran (fiche, liste des versets) : « Revenir » les rouvre au même endroit.
    val positions = pile.mapNotNull { e -> ctx.scrollPositions[e]?.let { e to it } }.toMap()
    ctx.openSurah(ref.surah, ref.verse)
    if (motId != null && ref.position != null) ctx.nav.open(Screen.WordSheet(motId, ref))
    ctx.showMessage("Verset ouvert dans le Coran", "Revenir", long = true) {
        ctx.nav.closeAll()
        ctx.nav.tab = onglet
        ctx.pendingScrollPositions.clear()
        ctx.pendingScrollPositions.putAll(positions)
        pile.forEach { ctx.nav.open(it) }
    }
}

/** Un verset avec un mot surligné, sa référence et sa traduction. */
@Composable
fun BlocVerset(
    ref: Reference,
    modifier: Modifier = Modifier,
    tailleArabe: Float = 22f,
    avecTraduction: Boolean = true,
    /** Le verset peut s'écouter ici et s'ouvrir dans l'onglet Coran (boutons en bas de la carte). */
    ouvrable: Boolean = false,
    /** Le verset déjà chargé (liste des versets) : la carte s'affiche d'un coup, sans sauter. */
    verset: Verse? = null,
    /** Le mot étudié : sa fiche se rouvre sur le verset quand on l'ouvre dans le Coran. */
    motId: Int? = null,
    fond: Color = Color.Unspecified
) {
    val charge = chargerVerset(if (verset == null) ref else null)
    val v = verset ?: charge
    val ctx = LocalAppContext.current
    val lecture by ctx.player.state.collectAsStateWithLifecycle()
    // Ce verset est-il en train d'être récité (lancé ici ou ailleurs) ?
    val ici = ouvrable && lecture?.let { it.surah == ref.surah && it.verse == ref.verse } == true
    val forme = RoundedCornerShape(20.dp)
    Column(
        modifier.fillMaxWidth().clip(forme)
            .background(if (fond != Color.Unspecified) fond else MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.7f))
            .then(if (ici) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, forme) else Modifier)
            .padding(16.dp)
    ) {
        if (v != null) {
            VersetArabe(v, ref.position, tailleArabe)
            if (avecTraduction && v.translation != null) {
                Text(v.translation, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 8.dp))
            }
        } else {
            // Place réservée pendant le chargement : la carte ne grandit pas d'un coup.
            Spacer(Modifier.fillMaxWidth().heightIn(min = (tailleArabe * 2.4f).dp + if (avecTraduction) 40.dp else 0.dp))
        }
        Text(
            nomVerset(ctx, ref),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp)
        )
        if (ouvrable) {
            Row(Modifier.fillMaxWidth().padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                val e = lecture
                when {
                    // Lecture de ce verset : son état, et de quoi la mettre en pause ou l'arrêter. Le bouton reste le
                    // même pendant le chargement (un indicateur dedans) : il ne disparaît pas sous le doigt quand le
                    // son se charge par à-coups, et la pause marche dès le premier instant.
                    ici && e != null && e.error == null -> {
                        // Dans un rond, comme tous les boutons son de l'appli.
                        val c = MaterialTheme.colorScheme
                        Box(
                            Modifier.minimumInteractiveComponentSize().size(40.dp).clip(CircleShape)
                                .background(c.primaryContainer.copy(alpha = 0.7f))
                                .clickable(role = Role.Button) { if (e.playing) ctx.player.pause() else ctx.player.resume() },
                            contentAlignment = Alignment.Center
                        ) {
                            when {
                                e.loading -> {
                                    CircularProgressIndicator(Modifier.size(30.dp), strokeWidth = 2.5.dp, color = c.onPrimaryContainer)
                                    Icon(Icons.Rounded.Pause, "Mettre en pause", Modifier.size(16.dp), tint = c.onPrimaryContainer)
                                }

                                e.playing -> Icon(Icons.Rounded.Pause, "Mettre en pause", Modifier.size(22.dp), tint = c.onPrimaryContainer)

                                else -> Icon(Icons.Rounded.PlayArrow, "Reprendre", Modifier.size(22.dp), tint = c.onPrimaryContainer)
                            }
                        }
                        Spacer(Modifier.width(4.dp))
                        Text(
                            when {
                                e.loading -> "Chargement…"
                                e.playing -> "Récitation en cours"
                                else -> "En pause"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    // Le même rond qu'en lecture : le bouton ne change pas de forme quand la récitation démarre.
                    else -> Row(
                        Modifier.clip(CircleShape).clickable(role = Role.Button) { ctx.recite(ref.surah, ref.verse, ref.verse) }
                            .padding(end = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val c = MaterialTheme.colorScheme
                        Box(
                            Modifier.minimumInteractiveComponentSize().size(40.dp).clip(CircleShape)
                                .background(c.primaryContainer.copy(alpha = 0.7f)),
                            contentAlignment = Alignment.Center
                        ) { Icon(Icons.Rounded.PlayArrow, null, Modifier.size(22.dp), tint = c.onPrimaryContainer) }
                        Spacer(Modifier.width(4.dp))
                        Text("Écouter", style = MaterialTheme.typography.labelLarge, color = c.primary)
                    }
                }
                if (ici) {
                    IconButton(onClick = { ctx.player.stop() }) {
                        Icon(Icons.Rounded.Stop, "Arrêter la récitation", tint = MaterialTheme.colorScheme.primary)
                    }
                }
                Spacer(Modifier.weight(1f))
                // Pas pendant une séance ou une partie : on ne quitte pas l'exercice en cours.
                // Pendant la lecture, la rangée est pleine : le bouton passe sur sa propre ligne, à droite.
                if (!ctx.nav.isInSessionOrGame && !ici) BoutonOuvrirDansLeCoran(ctx, ref, motId)
            }
            if (ici && !ctx.nav.isInSessionOrGame) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { BoutonOuvrirDansLeCoran(ctx, ref, motId) }
            }
            if (ici) {
                lecture?.error?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
private fun BoutonOuvrirDansLeCoran(ctx: AppContext, ref: Reference, motId: Int?) {
    TextButton(onClick = { ouvrirDansLeCoran(ctx, ref, motId) }) {
        Icon(Icons.AutoMirrored.Rounded.MenuBook, null, Modifier.size(18.dp))
        Spacer(Modifier.width(4.dp))
        Text("Ouvrir dans le Coran", maxLines = 1)
    }
}

/** Le texte arabe d'un verset, le mot [position] (compté à partir de 1) surligné. */
@Composable
fun VersetArabe(v: Verse, position: Int?, taille: Float = 22f) {
    val echelle = LocalDisplayOptions.current.arabicScale
    val accent = MaterialTheme.colorScheme.primary
    val fond = MaterialTheme.colorScheme.primaryContainer
    val texte = buildAnnotatedString {
        v.words.forEachIndexed { i, mot ->
            if (i > 0) append(' ')
            if (position == i + 1) {
                withStyle(SpanStyle(color = accent, background = fond, fontWeight = FontWeight.Bold)) { append(mot) }
            } else {
                append(mot)
            }
        }
    }
    Text(
        texte,
        modifier = Modifier.fillMaxWidth(),
        textAlign = TextAlign.Start,
        style = TextStyle(
            fontFamily = ArabicFont,
            fontSize = (taille * echelle).sp,
            lineHeight = (taille * echelle * 2f).sp,
            textDirection = TextDirection.Rtl,
            color = MaterialTheme.colorScheme.onSurface
        )
    )
}

// --------------------------------------------------------------------- tous les versets d'un mot

@Immutable
private class VersetsCharges(val versets: List<Verse>, val total: Int?)

/**
 * Tous les versets où apparaît un mot. Ils sont chargés hors du fil principal, par paquets ajoutés en bas de
 * la liste : chaque carte arrive entière, rien ne saute.
 */
@Composable
fun EcranVersets(motId: Int) {
    val ctx = LocalAppContext.current
    val mot = ctx.database.word(motId) ?: return
    val traduction = ctx.settings.current.translation.source
    val etat by produceState(VersetsCharges(emptyList(), null), motId, traduction) {
        // Un verset où le mot apparaît deux fois n'est montré qu'une fois (première place surlignée).
        val refs = withContext(Dispatchers.IO) { ctx.database.occurrences(motId).distinctBy { it.surah to it.verse } }
        val charges = ArrayList<Verse>(refs.size)
        value = VersetsCharges(emptyList(), refs.size)
        refs.chunked(30).forEach { paquet ->
            charges += withContext(Dispatchers.IO) { paquet.map { ctx.database.verse(it, traduction) } }
            value = VersetsCharges(charges.toList(), refs.size)
        }
    }
    // Position notée en continu : « Revenir » (après « Ouvrir dans le Coran ») rouvre la liste au même verset.
    val ecran = remember(motId) { Screen.Verses(motId) }
    val liste = rememberLazyListState()
    val aRetablir = remember(ecran) { ctx.pendingScrollPositions.remove(ecran) }
    var retabli by remember(ecran) { mutableStateOf(aRetablir == null) }
    LaunchedEffect(ecran) {
        snapshotFlow { liste.firstVisibleItemIndex * 100_000 + liste.firstVisibleItemScrollOffset.coerceAtMost(99_999) }
            .collect { if (retabli) ctx.scrollPositions[ecran] = it }
    }
    DisposableEffect(ecran) { onDispose { ctx.scrollPositions.remove(ecran) } }
    // Les versets arrivent par paquets : on attend que celui où on était soit chargé.
    val pret = aRetablir != null && !retabli && etat.versets.size >= aRetablir / 100_000
    LaunchedEffect(pret) {
        if (pret && aRetablir != null) {
            liste.scrollToItem(aRetablir / 100_000, aRetablir % 100_000)
            retabli = true
        }
    }
    Column(Modifier.fillMaxSize()) {
        BarreTitre("Dans le Coran") { ctx.nav.close() }
        LazyColumn(
            state = liste,
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = LocalBottomPadding.current),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "titre") { TitreVersets(mot, etat.total) }
            items(etat.versets, key = { "${it.reference.surah}:${it.reference.verse}" }) { v ->
                BlocVerset(v.reference, verset = v, ouvrable = true, motId = motId, fond = MaterialTheme.colorScheme.surfaceContainerHigh)
            }
            if (etat.total == null || etat.versets.size < etat.total!!) {
                item(key = "chargement") {
                    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                }
            }
        }
    }
}

/** Le mot en grand, son sens, et le nombre de versets, chacun sur sa ligne (l'arabe ne se mêle pas au français). */
@Composable
private fun TitreVersets(mot: Word, total: Int?) {
    Column(
        Modifier.fillMaxWidth().padding(bottom = 8.dp).semantics(mergeDescendants = true) { heading() },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ArabicText(mot.arabic, size = 40f, lineHeightFactor = 1.6f)
        Text(
            "« ${mot.meaning} »",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
        Text(
            if (total != null) "dans ${countLabel(total, "verset")} du Coran" else "Recherche des versets…",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Ouvre un e-mail déjà rempli vers l'adresse du projet (cahier des charges, §7). */
fun signalerErreur(context: Context, contact: String, mot: Word?, ref: Reference? = null) {
    val sujet = if (mot != null) "Erreur sur le mot ${mot.arabic} (n° ${mot.id})" else "Signalement Fahimtu"
    val corps = buildString {
        if (mot != null) appendLine("Mot : ${mot.arabic} (n° ${mot.id}), « ${mot.meaning} »")
        if (ref != null) appendLine("Verset : $ref")
        appendLine("Version de l'appli : ${BuildConfigLite.version(context)}")
        appendLine()
        appendLine("Ce qui ne va pas :")
        appendLine()
    }
    val intention = Intent(Intent.ACTION_SENDTO, "mailto:".toUri()).apply {
        putExtra(Intent.EXTRA_EMAIL, arrayOf(contact))
        putExtra(Intent.EXTRA_SUBJECT, sujet)
        putExtra(Intent.EXTRA_TEXT, corps)
    }
    try {
        context.startActivity(Intent.createChooser(intention, "Signaler une erreur"))
    } catch (_: Exception) {
        // Pas d'application d'e-mail : rien à faire.
    }
}
