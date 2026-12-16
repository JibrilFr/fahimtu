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
import androidx.compose.material.icons.rounded.Close
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.text.style.TextAlign
import io.github.jibrilfr.fahimtu.ui.seance.ChoixReponse
import io.github.jibrilfr.fahimtu.ui.seance.EtatReponse
import io.github.jibrilfr.fahimtu.ui.seance.Verdict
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
 * C'est la première leçon du parcours. Elle n'est validée qu'avec au moins [SEUIL_LECON] bonnes réponses sur 5.
 *
 * [surFin] : la leçon est réussie (dans une séance, on passe aux mots). [surPlusTard] : dans une séance,
 * « Plus tard » remet la leçon à un autre jour et lance la séance.
 */
@Composable
fun EcranLeconPetitsMots(surFin: (() -> Unit)? = null, surPlusTard: (() -> Unit)? = null) {
    val ctx = LocalContexte.current
    // Une sélection des morceaux les plus utiles, dans l'ordre où on les rencontre.
    val prefixes = listOf("و|CONJ", "ف|REM", "ب|P", "ل|P", "ك|P", "س|FUT", "ال|DET", "أ|INTG", "ي|VOC")
    val suffixes = listOf("PRON|3MS", "PRON|3FS", "PRON|3MP", "PRON|2MS", "PRON|2MP", "PRON|1S", "PRON|1P")
    val parCle = ctx.base.morceaux.associateBy { it.cle }
    val pronoms = ctx.base.mots.filter { it.leconPetitsMots }
    val lecons by ctx.progression.lecons.collectAsStateWithLifecycle()
    var exercices by remember { mutableStateOf(false) }
    val quitter: () -> Unit = surPlusTard ?: { ctx.nav.fermer() }
    if (exercices) {
        // Le retour ramène à la leçon, sans tout fermer.
        BackHandler { exercices = false }
        ExercicesPetitsMots(
            prefixes.mapNotNull { parCle[it] } + suffixes.mapNotNull { parCle[it] },
            revoirLecon = { exercices = false },
            plusTard = surPlusTard,
            terminer = { if (surFin != null) surFin() else ctx.nav.fermer() },
        )
        return
    }

    Column(Modifier.fillMaxSize()) {
        BarreTitre("Les petits mots collés", quitter)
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
                            "Tu les apprendras au fil de tes premières séances.",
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
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp)
                .padding(bottom = WindowInsets.safeDrawing.asPaddingValues().calculateBottomPadding() + 12.dp),
        ) {
            Button(onClick = { exercices = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                Text(if (LECON_PETITS_MOTS in lecons) "Refaire les exercices" else "J'ai compris : 5 questions", style = MaterialTheme.typography.titleMedium)
            }
            if (surPlusTard != null) {
                TextButton(onClick = surPlusTard, modifier = Modifier.fillMaxWidth()) { Text("Plus tard : aller à la séance") }
            }
        }
    }
}

/** Bonnes réponses sur 5 pour valider la leçon. */
private const val SEUIL_LECON = 4

@Composable
private fun LigneMorceau(m: Morceau) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.widthIn(min = 84.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.secondaryContainer)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center,
        ) { TexteArabe(m.arabe ?: "", taille = 24f, couleur = MaterialTheme.colorScheme.onSecondaryContainer, interligne = 1.7f) }
        Spacer(Modifier.width(16.dp))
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

/** 5 questions : un petit mot collé, que veut-il dire ? La leçon est validée dès l'écran de score, si le score suffit. */
@Composable
private fun ExercicesPetitsMots(
    morceaux: List<Morceau>,
    revoirLecon: () -> Unit,
    plusTard: (() -> Unit)?,
    terminer: () -> Unit,
) {
    val ctx = LocalContexte.current
    // Chaque essai tire de nouvelles questions.
    var essai by remember { mutableIntStateOf(0) }
    val questions = remember(essai) {
        val h = kotlin.random.Random(System.nanoTime())
        morceaux.shuffled(h).take(5).map { m ->
            val choix = (morceaux.filter { it.nom != m.nom }.shuffled(h).take(3) + m).shuffled(h)
            m to choix
        }
    }
    var index by remember(essai) { mutableIntStateOf(0) }
    var choisi by remember(essai) { mutableStateOf<Int?>(null) }
    var justes by remember(essai) { mutableIntStateOf(0) }
    val fini = index >= questions.size
    val reussie = fini && justes >= SEUIL_LECON

    // Enregistrée dès l'arrivée sur l'écran de score : sortir par « retour » ne la fait pas perdre.
    LaunchedEffect(reussie) { if (reussie) ctx.progression.marquerLecon(LECON_PETITS_MOTS) }

    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = revoirLecon) { Icon(Icons.Rounded.Close, "Revenir à la leçon") }
            io.github.jibrilfr.fahimtu.ui.seance.Avancement(
                if (fini) 1f else index / questions.size.toFloat(), Modifier.weight(1f).padding(horizontal = 8.dp),
            )
            Text(if (fini) "" else "${index + 1} / ${questions.size}", style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(end = 12.dp))
        }
        Column(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp)) {
            if (fini) {
                Column(
                    Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                ) {
                    Text("$justes / ${questions.size}", style = MaterialTheme.typography.displayMedium, color = MaterialTheme.colorScheme.primary)
                    Text(if (reussie) "Bravo, leçon réussie !" else "Pas encore tout à fait",
                        style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (reussie) "Tu reconnais les petits mots collés : ils vont t'aider dans presque chaque verset."
                        else "Il faut $SEUIL_LECON bonnes réponses sur ${questions.size} pour valider la leçon. Relis-la ou réessaie.",
                        style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
                if (reussie) {
                    Button(onClick = terminer, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                        Text(if (plusTard != null) "Commencer la séance" else "Continuer", style = MaterialTheme.typography.titleMedium)
                    }
                } else {
                    Button(onClick = { essai++ }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                        Text("Recommencer", style = MaterialTheme.typography.titleMedium)
                    }
                    OutlinedButton(onClick = revoirLecon, modifier = Modifier.fillMaxWidth().padding(top = 8.dp).heightIn(min = 48.dp)) {
                        Text("Revoir la leçon")
                    }
                    if (plusTard != null) {
                        TextButton(onClick = plusTard, modifier = Modifier.fillMaxWidth()) { Text("Plus tard : aller à la séance") }
                    }
                }
                Spacer(Modifier.height(8.dp))
            } else {
                val (bon, choix) = questions[index]
                Column(
                    Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Spacer(Modifier.height(16.dp))
                    TexteArabe(bon.arabe ?: "", taille = 56f)
                    Text("Que veut dire ce petit mot collé ?", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(vertical = 12.dp))
                    choix.forEachIndexed { i, m ->
                        val etat = when {
                            choisi == null -> EtatReponse.NEUTRE
                            m == bon -> EtatReponse.BON
                            i == choisi -> EtatReponse.FAUX
                            else -> EtatReponse.ETEINT
                        }
                        ChoixReponse(m.nom, etat) { if (choisi == null) { choisi = i; if (m == bon) justes++ } }
                    }
                    choisi?.let { c ->
                        Verdict(choix[c] == bon, bon.nom)
                        Text(bon.explication, style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
                    }
                    Spacer(Modifier.height(12.dp))
                }
                if (choisi != null) {
                    Button(onClick = { index++; choisi = null }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(bottom = 8.dp)) {
                        Text("Suivant", style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
    }
}
