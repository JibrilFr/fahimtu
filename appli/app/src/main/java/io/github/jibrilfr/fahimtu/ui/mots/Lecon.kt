package io.github.jibrilfr.fahimtu.ui.mots

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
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
import androidx.compose.runtime.setValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jibrilfr.fahimtu.donnees.Morceau
import io.github.jibrilfr.fahimtu.donnees.Reference
import io.github.jibrilfr.fahimtu.ui.Ecran
import io.github.jibrilfr.fahimtu.ui.LocalContexte
import io.github.jibrilfr.fahimtu.ui.composants.TexteArabe
import io.github.jibrilfr.fahimtu.ui.composants.TitreBloc
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

const val LECON_PETITS_MOTS = "petits_mots"

/** Barre de titre des écrans plein écran : retour + titre. */
@Composable
fun BarreTitre(titre: String, surRetour: () -> Unit) {
    Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = surRetour) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Retour") }
        Text(titre, style = MaterialTheme.typography.titleLarge)
    }
}

/**
 * Leçon « Les petits mots collés » (cahier des charges, §6) : les préfixes et les pronoms qui se collent aux mots.
 * C'est la première leçon du parcours.
 */
@Composable
fun EcranLeconPetitsMots(surFin: (() -> Unit)? = null) {
    val ctx = LocalContexte.current
    // Une sélection des morceaux les plus utiles, dans l'ordre où on les rencontre.
    val prefixes = listOf("و|CONJ", "ف|REM", "ب|P", "ل|P", "ك|P", "س|FUT", "ال|DET", "أ|INTG", "ي|VOC")
    val suffixes = listOf("PRON|3MS", "PRON|3FS", "PRON|3MP", "PRON|2MS", "PRON|2MP", "PRON|1S", "PRON|1P")
    val parCle = ctx.base.morceaux.associateBy { it.cle }
    val pronoms = ctx.base.mots.filter { it.leconPetitsMots }
    val lecons by ctx.progression.lecons.collectAsStateWithLifecycle()
    var exercices by remember { mutableStateOf(false) }
    if (exercices) {
        ExercicesPetitsMots(prefixes.mapNotNull { parCle[it] } + suffixes.mapNotNull { parCle[it] }) {
            ctx.progression.marquerLecon(LECON_PETITS_MOTS); ctx.message("Leçon terminée")
            if (surFin != null) surFin() else ctx.nav.fermer()
        }
        return
    }

    Column(Modifier.fillMaxSize()) {
        BarreTitre("Les petits mots collés") { ctx.nav.fermer() }
        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
        ) {
            item {
                Text(
                    "En arabe, beaucoup de petits mots s'écrivent collés au mot suivant ou au mot précédent. " +
                        "Par exemple وَٱلْكِتَٰبِ, c'est وَ (et) + ٱلْ (le) + كِتَٰب (livre) : « et le Livre ». " +
                        "Les reconnaître, c'est comprendre beaucoup de mots d'un coup.",
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
            item { TitreBloc("Collés au début du mot") }
            items(prefixes.mapNotNull { parCle[it] }) { LigneMorceau(it) }
            item { TitreBloc("Collés à la fin du mot") }
            items(suffixes.mapNotNull { parCle[it] }) { LigneMorceau(it) }
            if (pronoms.isNotEmpty()) {
                item { TitreBloc("Les pronoms à apprendre") }
                item {
                    Text(
                        "Après une préposition (لَهُ « pour lui », بِهِمْ « par eux »), ces pronoms comptent comme des mots. " +
                            "Ce sont les premiers mots de ton parcours.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                }
                items(pronoms, key = { it.id }) { m ->
                    LigneMot(m, ctx.progression.carte(m.id)) { ctx.nav.ouvrir(Ecran.Fiche(m.id)) }
                }
            }
        }
        run {
            Button(
                onClick = { exercices = true },
                modifier = Modifier.fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = WindowInsets.safeDrawing.asPaddingValues().calculateBottomPadding() + 12.dp)
                    .heightIn(min = 56.dp),
            ) { Text(if (LECON_PETITS_MOTS in lecons) "Refaire les exercices" else "J'ai compris : 5 questions", style = MaterialTheme.typography.titleMedium) }
        }
    }
}

@Composable
private fun LigneMorceau(m: Morceau) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.widthIn(min = 84.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.secondaryContainer)
                .padding(horizontal = 10.dp, vertical = 2.dp),
            contentAlignment = Alignment.Center,
        ) { TexteArabe(m.arabe ?: "", taille = 24f, couleur = MaterialTheme.colorScheme.onSecondaryContainer) }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(m.nom, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(m.explication, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Tous les versets où apparaît un mot. */
@Composable
fun EcranVersets(motId: Int) {
    val ctx = LocalContexte.current
    val mot = ctx.base.mot(motId) ?: return
    val refs by produceState<List<Reference>>(emptyList(), motId) {
        value = withContext(Dispatchers.IO) { ctx.base.occurrences(motId) }
    }
    Column(Modifier.fillMaxSize()) {
        BarreTitre("${mot.arabe} · ${refs.distinctBy { it.sourate to it.verset }.size} versets") { ctx.nav.fermer() }
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Un verset où le mot apparaît deux fois n'est montré qu'une fois (première place surlignée).
            items(refs.distinctBy { it.sourate to it.verset }, key = { "${it.sourate}:${it.verset}" }) { ref -> BlocVerset(ref, ouvrable = true) }
            item { Spacer(Modifier.height(8.dp)) }
        }
    }
}

/** 5 questions : un petit mot collé, que veut-il dire ? */
@Composable
private fun ExercicesPetitsMots(morceaux: List<Morceau>, terminer: () -> Unit) {
    val ctx = LocalContexte.current
    val questions = remember {
        val h = kotlin.random.Random(System.nanoTime())
        morceaux.shuffled(h).take(5).map { m ->
            val choix = (morceaux.filter { it.nom != m.nom }.shuffled(h).take(3) + m).shuffled(h)
            m to choix
        }
    }
    var index by remember { mutableIntStateOf(0) }
    var choisi by remember { mutableStateOf<Int?>(null) }
    var justes by remember { mutableIntStateOf(0) }
    if (index >= questions.size) {
        io.github.jibrilfr.fahimtu.ui.jeux.CadreJeu("Les petits mots collés", 1f, { ctx.nav.fermer() }) {
            Column(Modifier.weight(1f).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Text("$justes / ${questions.size}", style = MaterialTheme.typography.displayMedium, color = MaterialTheme.colorScheme.primary)
                Text("Leçon terminée", style = MaterialTheme.typography.titleLarge)
            }
            Button(onClick = terminer, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(bottom = 8.dp)) { Text("Continuer") }
        }
        return
    }
    val (bon, choix) = questions[index]
    io.github.jibrilfr.fahimtu.ui.jeux.CadreJeu("Les petits mots collés", index / questions.size.toFloat(), { ctx.nav.fermer() },
        droite = "${index + 1} / ${questions.size}") {
        Column(Modifier.weight(1f).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(16.dp))
            TexteArabe(bon.arabe ?: "", taille = 56f)
            Text("Que veut dire ce petit mot collé ?", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(vertical = 12.dp))
            choix.forEachIndexed { i, m ->
                val etat = when {
                    choisi == null -> io.github.jibrilfr.fahimtu.ui.jeux.EtatChoix.NEUTRE
                    m == bon -> io.github.jibrilfr.fahimtu.ui.jeux.EtatChoix.BON
                    i == choisi -> io.github.jibrilfr.fahimtu.ui.jeux.EtatChoix.FAUX
                    else -> io.github.jibrilfr.fahimtu.ui.jeux.EtatChoix.ETEINT
                }
                io.github.jibrilfr.fahimtu.ui.jeux.BoutonChoix(m.nom, false, etat) { choisi = i; if (m == bon) justes++ }
            }
            if (choisi != null) Text(bon.explication, style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
        }
        if (choisi != null) Button(onClick = { index++; choisi = null }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(bottom = 8.dp)) {
            Text("Continuer")
        }
    }
}
