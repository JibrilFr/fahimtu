package io.github.jibrilfr.fahimtu.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.jibrilfr.fahimtu.FahimtuApp
import io.github.jibrilfr.fahimtu.donnees.BaseMots
import io.github.jibrilfr.fahimtu.ui.composants.TexteArabe
import kotlin.math.ceil

/**
 * Premier lancement (cahier des charges, §5) : bienvenue, puis des questions directes.
 * L'écran « Télécharger les sons » viendra avec l'audio (phase 4).
 */
@Composable
fun EcranOnboarding(app: FahimtuApp, base: BaseMots) {
    var etape by rememberSaveable { mutableIntStateOf(0) }
    var alphabetConnu by rememberSaveable { mutableStateOf<Boolean?>(null) }
    var phonetique by rememberSaveable { mutableStateOf<Boolean?>(null) }
    var objectif by rememberSaveable { mutableStateOf<Int?>(null) }
    var rythme by rememberSaveable { mutableStateOf<Int?>(null) }
    var pluriels by rememberSaveable { mutableStateOf(false) }
    var formes by rememberSaveable { mutableStateOf(false) }

    val paliers = remember(base) {
        listOf(80, 90, 95).associateWith { p -> base.mots.count { (it.palier ?: 999) <= p } }
    }
    val derniere = 6

    fun terminer() {
        app.reglages.modifier {
            it.copy(
                onboardingFait = true,
                alphabetConnu = alphabetConnu == true,
                ongletAlphabet = alphabetConnu != true,
                phonetique = phonetique ?: (alphabetConnu != true),
                objectif = objectif ?: 80,
                rythme = rythme ?: 10,
                modulePluriels = pluriels,
                moduleFormes = formes,
            )
        }
    }

    BackHandler(enabled = etape > 0) { etape-- }

    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        if (etape > 0) {
            Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { etape-- }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Retour") }
                Spacer(Modifier.weight(1f))
                Points(etape - 1, derniere)
                Spacer(Modifier.weight(1f))
                Spacer(Modifier.width(48.dp))
            }
        }
        AnimatedContent(
            targetState = etape,
            transitionSpec = {
                val sens = if (targetState > initialState) 1 else -1
                slideInHorizontally { it * sens } togetherWith slideOutHorizontally { -it * sens }
            },
            modifier = Modifier.weight(1f),
            label = "etape",
        ) { e ->
            when (e) {
                0 -> Bienvenue(paliers[80] ?: 451) { etape = 1 }
                // Une réponse = un appui, qui passe à l'étape suivante. Rien n'est coché d'avance.
                1 -> Question(
                    "Tu connais déjà l'alphabet arabe ?",
                    "Non : un onglet Alphabet apparaît pour l'apprendre. Modifiable à tout moment.",
                    options = listOf(
                        Option("Oui, je sais lire l'arabe", null, alphabetConnu == true) { alphabetConnu = true; etape = 2 },
                        Option("Non, pas encore", null, alphabetConnu == false) { alphabetConnu = false; etape = 2 },
                    ),
                )

                2 -> Question(
                    "Afficher la phonétique ?",
                    "La phonétique, c'est l'arabe écrit avec nos lettres : كِتَاب se lit « kitâb ». Elle s'affiche avec la réponse, jamais quand tu dois deviner.",
                    options = listOf(
                        Option("Oui", "Ex. : kitâb", phonetique == true, recommande = alphabetConnu == false) { phonetique = true; etape = 3 },
                        Option("Non", "L'arabe seul", phonetique == false) { phonetique = false; etape = 3 },
                    ),
                )

                3 -> Question(
                    "Ton objectif",
                    "Les mots les plus fréquents d'abord : les premiers rapportent le plus.",
                    options = listOf(80, 90, 95).map { p ->
                        Option("Comprendre $p % des mots", "${paliers[p]} mots à apprendre", objectif == p, recommande = p == 80) {
                            objectif = p; etape = 4
                        }
                    },
                )

                4 -> Question(
                    "Ton rythme",
                    "Nouveaux mots par jour. C'est un objectif, pas une limite.",
                    options = listOf(5, 10, 15).map { r ->
                        Option("$r mots par jour", "Objectif atteint en ${duree(paliers[objectif ?: 80] ?: 0, r)}", rythme == r,
                            recommande = r == 10) { rythme = r; etape = 5 }
                    },
                )

                5 -> Question(
                    "Apprendre aussi les pluriels et les formes des verbes ?",
                    "Deux modules en option, pour reconnaître قُلُوب (cœurs) ou يَقُولُونَ (ils disent). Coche ceux que tu veux, ou aucun. " +
                        "Les mots outils (et, de, dans…) sont toujours inclus.",
                    // Marques \u2068…\u2069 : chaque mot arabe est isolé, la flèche se lit de gauche à droite.
                    options = listOf(
                        Option("Les pluriels", "\u2068قَلْب\u2069 → \u2068قُلُوب\u2069", pluriels, coche = true) { pluriels = !pluriels },
                        Option("Les formes des verbes", "\u2068قَالَ\u2069 → \u2068يَقُولُ\u2069, \u2068قُلْ\u2069…", formes, coche = true) { formes = !formes },
                    ),
                    bouton = "Continuer",
                    continuer = { etape = 6 },
                )

                else -> Question(
                    "Télécharger les sons pour le hors ligne ?",
                    "Les lettres de l'alphabet et les mots récités, environ 26 Mo. Sinon : Réglages → Sons hors ligne, quand tu veux.",
                    options = listOf(
                        Option("Oui, télécharger", "En arrière-plan, pendant que tu commences", false, recommande = true) {
                            app.telechargements.catalogue.value.forEach { app.telechargements.telechargerPack(it) }
                            terminer()
                        },
                        Option("Plus tard", null, false) { terminer() },
                    ),
                )
            }
        }
    }
}

private fun duree(mots: Int, rythme: Int): String {
    val jours = ceil(mots / rythme.toDouble()).toInt()
    return when {
        jours < 14 -> "$jours jours"
        jours < 60 -> "${ceil(jours / 7.0).toInt()} semaines environ"
        else -> "${ceil(jours / 30.0).toInt()} mois environ"
    }
}

@Composable
private fun Bienvenue(mots80: Int, continuer: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(28.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        TexteArabe("فَهِمْتُ", taille = 64f, couleur = MaterialTheme.colorScheme.primary)
        Text("Fahimtu", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
        Text("« j'ai compris »", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(48.dp))
        Text(
            "$mots80 mots suffisent pour comprendre 80 % des mots du Coran",
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(48.dp))
        Button(onClick = continuer, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
            Text("Commencer", style = MaterialTheme.typography.titleMedium)
        }
    }
}

private class Option(
    val titre: String,
    val detail: String?,
    val choisi: Boolean,
    val coche: Boolean = false,
    val recommande: Boolean = false,
    val action: () -> Unit,
)

@Composable
private fun Question(
    titre: String,
    sousTitre: String,
    options: List<Option>,
    bouton: String? = null,
    continuer: () -> Unit = {},
) {
    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp)) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Spacer(Modifier.height(24.dp))
            Text(titre, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(12.dp))
            Text(sousTitre, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(32.dp))
            options.forEach { o ->
                CarteOption(o)
                Spacer(Modifier.height(12.dp))
            }
        }
        // Seule la question à cases à cocher (modules) a un bouton pour valider.
        if (bouton != null) {
            Button(
                onClick = continuer,
                modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp).heightIn(min = 56.dp),
            ) { Text(bouton, style = MaterialTheme.typography.titleMedium) }
        }
    }
}

@Composable
private fun CarteOption(o: Option) {
    val c = MaterialTheme.colorScheme
    val forme = RoundedCornerShape(24.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(forme)
            .background(if (o.choisi) c.primaryContainer else c.surfaceContainerLow)
            .border(if (o.choisi) 2.dp else 0.dp, if (o.choisi) c.primary else c.surfaceContainerLow, forme)
            .clickable(onClick = o.action)
            .padding(20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            if (o.recommande) {
                Text(
                    "Recommandé",
                    Modifier.padding(bottom = 4.dp).clip(CircleShape).background(c.primary).padding(horizontal = 8.dp, vertical = 2.dp),
                    color = c.onPrimary, style = MaterialTheme.typography.labelSmall,
                )
            }
            Text(o.titre, style = MaterialTheme.typography.titleMedium, color = if (o.choisi) c.onPrimaryContainer else c.onSurface)
            if (o.detail != null) Text(o.detail, style = MaterialTheme.typography.bodyMedium,
                color = if (o.choisi) c.onPrimaryContainer else c.onSurfaceVariant)
        }
        if (o.coche) Box(
            Modifier.size(28.dp)
                .clip(if (o.coche) RoundedCornerShape(8.dp) else CircleShape)
                .background(if (o.choisi) c.primary else c.surfaceContainerHighest),
            contentAlignment = Alignment.Center,
        ) { if (o.choisi) Icon(Icons.Rounded.Check, null, tint = c.onPrimary, modifier = Modifier.size(18.dp)) }
    }
}

@Composable
private fun Points(actif: Int, total: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(total) { i ->
            Box(
                Modifier.height(6.dp).width(if (i == actif) 22.dp else 6.dp).clip(CircleShape)
                    .background(if (i <= actif) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest)
            )
        }
    }
}
