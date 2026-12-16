package io.github.jibrilfr.fahimtu.ui.mots

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.clickable
import androidx.compose.ui.Alignment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import io.github.jibrilfr.fahimtu.BuildConfigLite
import io.github.jibrilfr.fahimtu.donnees.Mot
import io.github.jibrilfr.fahimtu.donnees.Reference
import io.github.jibrilfr.fahimtu.donnees.Verset
import io.github.jibrilfr.fahimtu.ui.LocalContexte
import io.github.jibrilfr.fahimtu.ui.composants.LocalAffichage
import io.github.jibrilfr.fahimtu.ui.theme.PoliceArabe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Charge un verset (texte arabe et traduction choisie) hors du fil principal. */
@Composable
fun chargerVerset(ref: Reference?): Verset? {
    val ctx = LocalContexte.current
    val traduction = ctx.reglages.valeur.traduction.source
    val v by produceState<Verset?>(null, ref, traduction) {
        value = ref?.let { withContext(Dispatchers.IO) { ctx.base.verset(it, traduction) } }
    }
    return v
}

/** Un verset avec un mot surligné, sa référence et sa traduction. */
@Composable
fun BlocVerset(
    ref: Reference,
    modifier: Modifier = Modifier,
    tailleArabe: Float = 22f,
    avecTraduction: Boolean = true,
    /** Toucher le verset l'ouvre dans l'onglet Coran, avec un bouton pour l'écouter. */
    ouvrable: Boolean = false,
) {
    val v = chargerVerset(ref)
    val ctx = LocalContexte.current
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.7f))
            .then(if (ouvrable) Modifier.clickable { ctx.ouvrirSourate(ref.sourate, ref.verset) } else Modifier)
            .padding(16.dp)
    ) {
        if (v != null) {
            VersetArabe(v, ref.position, tailleArabe)
            if (avecTraduction && v.traduction != null) {
                Text(v.traduction, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 8.dp))
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
            Text(
                "Sourate ${ref.sourate}, verset ${ref.verset}" + if (ouvrable) " · ouvrir dans le Coran" else "",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            if (ouvrable) {
                androidx.compose.material3.IconButton(onClick = { ctx.reciter(ref.sourate, ref.verset, ref.verset) }) {
                    androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Rounded.PlayArrow, "Écouter ce verset",
                        tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

/** Le texte arabe d'un verset, le mot [position] (compté à partir de 1) surligné. */
@Composable
fun VersetArabe(v: Verset, position: Int?, taille: Float = 22f) {
    val echelle = LocalAffichage.current.tailleArabe
    val accent = MaterialTheme.colorScheme.primary
    val fond = MaterialTheme.colorScheme.primaryContainer
    val texte = buildAnnotatedString {
        v.mots.forEachIndexed { i, mot ->
            if (i > 0) append(' ')
            if (position == i + 1) withStyle(SpanStyle(color = accent, background = fond, fontWeight = FontWeight.Bold)) { append(mot) }
            else append(mot)
        }
    }
    Text(
        texte,
        modifier = Modifier.fillMaxWidth(),
        textAlign = TextAlign.Start,
        style = TextStyle(
            fontFamily = PoliceArabe,
            fontSize = (taille * echelle).sp,
            lineHeight = (taille * echelle * 2f).sp,
            textDirection = TextDirection.Rtl,
            color = MaterialTheme.colorScheme.onSurface,
        ),
    )
}

/** Ouvre un e-mail déjà rempli vers l'adresse du projet (cahier des charges, §7). */
fun signalerErreur(context: Context, contact: String, mot: Mot?, ref: Reference? = null) {
    val sujet = if (mot != null) "Erreur sur le mot ${mot.arabe} (n° ${mot.id})" else "Signalement Fahimtu"
    val corps = buildString {
        if (mot != null) appendLine("Mot : ${mot.arabe} (n° ${mot.id}), « ${mot.sens} »")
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
