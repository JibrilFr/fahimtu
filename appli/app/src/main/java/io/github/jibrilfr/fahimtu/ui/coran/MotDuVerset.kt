package io.github.jibrilfr.fahimtu.ui.coran

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.ResolvedTextDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jibrilfr.fahimtu.audio.AudioPlayer
import io.github.jibrilfr.fahimtu.audio.WordPlayback
import io.github.jibrilfr.fahimtu.data.Morpheme
import io.github.jibrilfr.fahimtu.data.QuranWord
import io.github.jibrilfr.fahimtu.data.Reference
import io.github.jibrilfr.fahimtu.data.Word
import io.github.jibrilfr.fahimtu.data.WordPart
import io.github.jibrilfr.fahimtu.ui.LocalAppContext
import io.github.jibrilfr.fahimtu.ui.Screen
import io.github.jibrilfr.fahimtu.ui.components.ArabicText
import io.github.jibrilfr.fahimtu.ui.components.LocalDisplayOptions
import io.github.jibrilfr.fahimtu.ui.isolateArabic
import io.github.jibrilfr.fahimtu.ui.theme.ArabicFont
import io.github.jibrilfr.fahimtu.ui.theme.LocalAppColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Le mot du verset, avec tous les mots de sa sourate (pour avancer mot par mot) et sa place dans le verset. */
class MotDuVersetCharge(val mot: QuranWord, private val tous: List<QuranWord>, val dernierDuVerset: Boolean) {
    private val index = tous.indexOf(mot)
    val suivant: QuranWord? get() = tous.getOrNull(index + 1)
    val precedent: QuranWord? get() = tous.getOrNull(index - 1)
}

/** Charge le mot [ref] du verset, hors du fil principal (la sourate lue est déjà en mémoire : c'est immédiat). */
@Composable
fun chargerMotDuVerset(ref: Reference?): MotDuVersetCharge? {
    val ctx = LocalAppContext.current
    val donnees by produceState<MotDuVersetCharge?>(null, ref) {
        value = ref?.let {
            withContext(Dispatchers.IO) {
                val versets = ctx.database.surahWords(ref.surah)
                val tous = versets.flatten()
                tous.firstOrNull { it.reference.verse == ref.verse && it.reference.position == ref.position }?.let { m ->
                    MotDuVersetCharge(m, tous, versets.getOrNull(ref.verse - 1)?.lastOrNull() == m)
                }
            }
        }
    }
    return donnees
}

/** La couleur d'un morceau : les préfixes, les suffixes, et le mot de base dans la couleur de sa nature. */
@Composable
fun couleurPiece(p: WordPart, motId: Int): Color {
    val ctx = LocalAppContext.current
    val c = MaterialTheme.colorScheme
    val couleurs = LocalAppColors.current
    return when (p.role) {
        "prefixe" -> c.tertiary

        "suffixe" -> c.secondary

        else -> (p.wordId?.let { ctx.database.word(it) } ?: ctx.database.word(motId))?.let { couleurs.categoryColor(it.category) }
            ?: c.primary
    }
}

/**
 * Le mot tel qu'il est écrit dans le verset, ses morceaux colorés dans le mot même.
 *
 * Le mot est mis en forme d'un seul bloc, d'une seule couleur, comme un mot ordinaire : les lettres restent liées
 * et les voyelles à leur place. (Des couleurs posées sur des bouts du texte le feraient mettre en forme bout par
 * bout, et les voyelles se détacheraient : le signe au-dessus du بِسْمِ de la basmala.) La couleur vient ensuite,
 * au dessin : le même texte est repeint une fois par morceau, limité à la bande verticale qu'occupe ce morceau.
 * Si le découpage ne correspond pas exactement au mot, il reste d'une seule couleur.
 */
@Composable
fun MotColore(mot: QuranWord, taille: Float, modifier: Modifier = Modifier) {
    val echelle = LocalDisplayOptions.current.arabicScale
    val couleurs = mot.parts.map { couleurPiece(it, mot.wordId) }
    val indexBase = mot.parts.indexOfFirst { it.role == "mot" }.coerceAtLeast(0)
    val couleurUnie = couleurs.getOrNull(indexBase) ?: MaterialTheme.colorScheme.primary
    val decoupable = mot.parts.size > 1 && couleurs.distinct().size > 1 &&
        mot.parts.joinToString("") { it.form } == mot.form
    var mise by remember(mot) { mutableStateOf<TextLayoutResult?>(null) }
    Text(
        mot.form,
        modifier = modifier.then(
            if (!decoupable) {
                Modifier
            } else {
                Modifier.drawWithContent {
                    val m = mise
                    if (m == null || m.layoutInput.text.text != mot.form || m.lineCount != 1) {
                        drawContent()
                        return@drawWithContent
                    }
                    val loin = 100_000f
                    val rtl = m.getParagraphDirection(0) == ResolvedTextDirection.Rtl
                    val fin = mot.form.length

                    // Position horizontale d'une frontière entre deux morceaux ; les bords du mot vont jusqu'au bout,
                    // pour qu'une voyelle qui dépasse du mot ne soit jamais coupée.
                    fun x(offset: Int): Float = when (offset) {
                        0 -> if (rtl) loin else -loin
                        fin -> if (rtl) -loin else loin
                        else -> m.getHorizontalPosition(offset, usePrimaryDirection = true)
                    }
                    var debut = 0
                    mot.parts.forEachIndexed { i, p ->
                        val a = x(debut)
                        val b = x(debut + p.form.length)
                        debut += p.form.length
                        clipRect(left = minOf(a, b), top = -loin, right = maxOf(a, b), bottom = loin) {
                            drawIntoCanvas { canvas -> m.multiParagraph.paint(canvas, color = couleurs[i]) }
                        }
                    }
                }
            }
        ),
        color = couleurUnie,
        onTextLayout = { mise = it },
        style = TextStyle(
            fontFamily = ArabicFont,
            fontSize = (taille * echelle).sp,
            lineHeight = (taille * echelle * 1.9f).sp,
            textDirection = TextDirection.Rtl
        )
    )
}

/**
 * Le haut de la carte grise de la fiche ouverte depuis le Coran : le mot tel qu'il est dans le verset (ses morceaux
 * colorés), sa prononciation ici, son sens ici en gros, et le sens de la forme de base en petit.
 */
@Composable
fun ContenuMotDuVerset(d: MotDuVersetCharge, base: Word?) {
    val affichage = LocalDisplayOptions.current
    val c = MaterialTheme.colorScheme
    val mot = d.mot
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        MotColore(mot, taille = 46f)
        // La prononciation du mot tel qu'il est dans le verset (pas celle de la forme de base).
        if (affichage.phonetics) {
            val r = mot.reference
            val prononciation = remember(mot, affichage.academicPhonetics) {
                PhonetiqueVerset.transcrire(
                    mot.form,
                    affichage.academicPhonetics,
                    pause = d.dernierDuVerset,
                    lettresIsolees = r.position == 1 && (r.verse == 1 || (r.surah == 42 && r.verse == 2))
                )
            }
            Text(prononciation, style = MaterialTheme.typography.titleMedium, color = c.onSurfaceVariant, textAlign = TextAlign.Center)
        }
        val ici = mot.meaningHere?.trimEnd(',', ';', '.', ' ')?.takeIf { it.isNotBlank() }
        Spacer(Modifier.height(6.dp))
        Text(
            if (ici != null) "« $ici »" else base?.meaning.orEmpty(),
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center
        )
        // Le mot à mot peut différer du sens courant (« Tous les compliments » contre « louange ») : on donne les deux.
        if (ici != null && base != null) {
            Text(
                "Sens de base : ${base.meaning}".isolateArabic(),
                style = MaterialTheme.typography.bodyMedium,
                color = c.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

/** Le bouton son du mot tel qu'il est récité dans le verset (repli sur la forme de base s'il n'a pas de minutage). */
@Composable
fun BoutonSonDuVerset(ref: Reference, motId: Int, taille: Dp = 40.dp) {
    val ctx = LocalAppContext.current
    val c = MaterialTheme.colorScheme
    val portee = rememberCoroutineScope()
    // Le même rond que le bouton son de l'appli (SoundButton), qui joue ici le mot découpé dans la récitation.
    Box(
        Modifier.minimumInteractiveComponentSize().size(taille).clip(CircleShape)
            .background(c.primaryContainer.copy(alpha = 0.7f))
            .clickable(role = Role.Button) {
                portee.launch {
                    when (ctx.player.playWordInVerse(ref, ctx.settings.current.reciter)) {
                        WordPlayback.STARTED -> Unit

                        WordPlayback.OFFLINE -> ctx.showMessage(AudioPlayer.NO_CONNECTION, "Ouvrir") { ctx.openSoundDownloads() }

                        WordPlayback.NO_TIMING -> {
                            ctx.playWord(motId)
                            ctx.showMessage("Ce mot n'a pas de minutage : tu entends sa forme de base")
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            Icons.AutoMirrored.Rounded.VolumeUp,
            "Écouter ce mot dans le verset",
            tint = c.onPrimaryContainer,
            modifier = Modifier.size(taille * 0.55f)
        )
    }
}

/** Le rôle d'un morceau, en un mot : Article, Préposition, Pronom… (le mot de base : sa nature). */
private fun rolePiece(p: WordPart, morceau: Morpheme?, motPiece: Word?): String = when (p.role) {
    "prefixe" -> when (p.key?.substringAfter('|')) {
        "DET" -> "Article"
        "P" -> if (morceau?.name?.contains("serment") == true) "Serment" else "Préposition"
        "COM" -> "Préposition"
        "CONJ", "REM", "CIRC" -> "Liaison"
        "SUP" -> "Renfort"
        "PRP" -> "But"
        "EMPH" -> "Insistance"
        "IMPV" -> "Ordre"
        "RSLT", "CAUS" -> "Conséquence"
        "FUT" -> "Futur"
        "INTG" -> "Question"
        "EQ" -> "Alternative"
        "VOC" -> "Appel"
        "ATT" -> "Attention"
        else -> "Préfixe"
    }

    "suffixe" -> when {
        p.key?.startsWith("PRON") == true -> "Pronom"
        p.key == "ADDR" -> "Adresse"
        p.key == "DIST" -> "Éloignement"
        p.key == "EMPH" -> "Insistance"
        p.key == "ATT" -> "Attention"
        p.key == "VOC" -> "Appel"
        else -> "Suffixe"
    }

    else -> (motPiece?.category?.label ?: "mot").replaceFirstChar(Char::uppercase)
}

/**
 * Les morceaux du mot côte à côte, dans le sens de lecture de l'arabe (le premier morceau à droite) : chacun en arabe
 * dans sa couleur, son rôle et son sens court. Rien quand le mot n'a qu'un morceau.
 */
@Composable
fun TuilesMorceaux(mot: QuranWord, modifier: Modifier = Modifier) {
    if (mot.parts.size < 2) return
    val ctx = LocalAppContext.current
    val parCle = remember(ctx.database) { ctx.database.morphemes.associateBy { it.key } }
    Row(
        modifier.fillMaxWidth().height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        mot.parts.asReversed().forEach { p ->
            val couleur = couleurPiece(p, mot.wordId)
            val motPiece = if (p.role == "mot") (p.wordId?.let { ctx.database.word(it) } ?: ctx.database.word(mot.wordId)) else null
            val morceau = p.key?.let { parCle[it] }?.takeIf { p.role != "mot" }
            val sens = if (p.role == "mot") motPiece?.meaning else morceau?.name
            Column(
                Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(16.dp)).background(couleur.copy(alpha = 0.10f))
                    .padding(horizontal = 6.dp, vertical = 6.dp)
                    .semantics(mergeDescendants = true) { },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                ArabicText(p.form, size = 26f, color = couleur, lineHeightFactor = 1.6f)
                Text(
                    rolePiece(p, morceau, motPiece),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                sens?.let {
                    Text(
                        it.isolateArabic(),
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * « Comprendre le mot » : une phrase par petit mot collé (et par marque du mot de base : pluriel, passé…), avec un
 * lien vers la leçon. Rien quand le mot n'a rien de collé. [titre] : le titre de la section, posé au-dessus.
 */
@Composable
fun ComprendreLeMot(mot: QuranWord, titre: @Composable () -> Unit) {
    val ctx = LocalAppContext.current
    val parCle = remember(ctx.database) { ctx.database.morphemes.associateBy { it.key } }
    val lignes: List<Pair<WordPart, String>> = mot.parts.flatMap { p ->
        if (p.role == "mot") {
            // Les marques du mot de base (« PERF+PASS » : passé, passif).
            p.key.orEmpty().split('+').mapNotNull { k -> parCle[k] }.map { m ->
                p to "${m.name.replaceFirstChar(Char::uppercase)} : ${m.explanation}"
            }
        } else {
            listOfNotNull(p.key?.let { parCle[it] }?.let { m -> p to "« ${m.name} » : ${m.explanation}" })
        }
    }
    if (lignes.isEmpty()) return
    titre()
    lignes.forEach { (p, explication) ->
        val couleur = couleurPiece(p, mot.wordId)
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.widthIn(min = 56.dp).clip(RoundedCornerShape(12.dp)).background(couleur.copy(alpha = 0.10f))
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center
            ) { ArabicText(p.form, size = 22f, color = couleur, lineHeightFactor = 1.6f) }
            Spacer(Modifier.width(12.dp))
            Text(explication.isolateArabic(), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        }
    }
    if (mot.parts.any { it.role != "mot" }) {
        // L'astuce de départ : même nom et même ampoule que sur l'Accueil et dans Ma progression.
        val lecons by ctx.progress.lessons.collectAsStateWithLifecycle()
        val vue = io.github.jibrilfr.fahimtu.ui.words.ATTACHED_WORDS_LESSON in lecons
        TextButton(onClick = { ctx.nav.open(Screen.AttachedWordsLesson) }) {
            Icon(io.github.jibrilfr.fahimtu.ui.words.TipIcon, null, Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("${if (vue) "Revoir" else "Voir"} l’astuce « ${io.github.jibrilfr.fahimtu.ui.words.TIP_NAME} »")
        }
    }
}
