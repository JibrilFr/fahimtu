package io.github.jibrilfr.fahimtu.ui.alphabet

import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.jibrilfr.fahimtu.donnees.Categorie
import io.github.jibrilfr.fahimtu.ui.Contexte
import io.github.jibrilfr.fahimtu.ui.LocalContexte
import io.github.jibrilfr.fahimtu.ui.composants.TexteArabe
import io.github.jibrilfr.fahimtu.ui.jeux.BoutonChoix
import io.github.jibrilfr.fahimtu.ui.jeux.CadreJeu
import io.github.jibrilfr.fahimtu.ui.jeux.EtatChoix
import java.io.File
import kotlin.random.Random

/** Une question d'exercice d'alphabet : un son à entendre ou un texte à lire, et 4 choix. */
data class QAlphabet(
    val son: File?,
    val arabe: String?,
    val consigne: String,
    val choix: List<String>,
    val choixArabes: Boolean,
    val bon: Int,
    val apres: String? = null,
)

/** Une leçon de l'onglet Alphabet : une famille de lettres, les voyelles et signes, ou la lecture de mots. */
@Composable
fun EcranLeconAlphabet(cle: String) {
    val ctx = LocalContexte.current
    val famille = FAMILLES.firstOrNull { it.cle == cle }
    var exercices by remember { mutableStateOf(false) }
    val cleLecon = famille?.let { cleFamille(it) } ?: if (cle == "voyelles") LECON_VOYELLES else LECON_MOTS
    val questions = remember(exercices) {
        val h = Random(System.nanoTime())
        when {
            famille != null -> exercicesFamille(ctx, famille, h)
            cle == "voyelles" -> exercicesVoyelles(h)
            else -> exercicesMots(ctx, h)
        }
    }
    if (exercices || cle == "mots") {
        Exercices(
            titre = famille?.titre ?: if (cle == "voyelles") "Voyelles et signes" else "Lire des mots",
            questions = questions,
            terminer = { ctx.progression.marquerLecon(cleLecon); ctx.message("Leçon terminée"); ctx.nav.fermer() },
            quitter = { ctx.nav.fermer() },
        )
        return
    }
    CadreJeu(famille?.let { "Lettres ${it.titre}" } ?: "Voyelles et signes", null, { ctx.nav.fermer() }) {
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
            if (famille != null) {
                Text(famille.explication, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(vertical = 8.dp))
                famille.lettres.map(::lettre).forEach { CarteLettre(it) }
            } else {
                PageVoyelles()
            }
        }
        Button(onClick = { exercices = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(bottom = 8.dp)) {
            Text("Exercices", style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun CarteLettre(l: Lettre) {
    val ctx = LocalContexte.current
    Column(
        Modifier.fillMaxWidth().padding(vertical = 8.dp).clip(RoundedCornerShape(28.dp)).background(MaterialTheme.colorScheme.surfaceContainerLow).padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        TexteArabe(l.arabe, taille = 72f, couleur = MaterialTheme.colorScheme.primary, interligne = 1.3f)
        Text("${l.nom} · « ${l.son.ifEmpty { "—" }} »", style = MaterialTheme.typography.titleMedium)
        Text(l.astuce, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 8.dp))
        // Les sons : la lettre avec a, i, ou.
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Voyelle.entries.forEach { v ->
                FilledTonalButton(
                    onClick = { ctx.jouerSyllabe(l, v) }, modifier = Modifier.weight(1f),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp),
                ) {
                    Icon(Icons.Rounded.VolumeUp, null, Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    TexteArabe(l.syllabe(v), taille = 20f)
                    Spacer(Modifier.size(4.dp))
                    Text(l.transcription(v), maxLines = 1, softWrap = false)
                }
            }
        }
        // Les formes : la lettre change selon sa place dans le mot.
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            listOf("seule" to l.isolee, "début" to l.debut, "milieu" to l.milieu, "fin" to l.fin).forEach { (nom, forme) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    TexteArabe(forme, taille = 32f)
                    Text(nom, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        if (!l.lieeApres) {
            Text("Ne se lie pas à la lettre suivante : pas de forme « début » ni « milieu » distincte.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun PageVoyelles() {
    val ctx = LocalContexte.current
    val b = lettre(2)
    @Composable
    fun Section(titre: String, texte: String, exemples: List<Pair<String, String>>, sons: List<Voyelle> = emptyList()) {
        Column(
            Modifier.fillMaxWidth().padding(vertical = 8.dp).clip(RoundedCornerShape(24.dp)).background(MaterialTheme.colorScheme.surfaceContainerLow).padding(18.dp),
        ) {
            Text(titre, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(texte, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                exemples.forEach { (ar, fr) ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        TexteArabe(ar, taille = 34f)
                        Text(fr, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
            if (sons.isNotEmpty()) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                sons.forEach { v -> FilledTonalIconButton(onClick = { ctx.jouerSyllabe(b, v) }) { Icon(Icons.Rounded.VolumeUp, "Écouter ${b.transcription(v)}") } }
            }
        }
    }
    Text("En arabe, on écrit surtout les consonnes. Les voyelles sont de petits signes au-dessus ou au-dessous des lettres : le Coran les écrit toutes.",
        style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(vertical = 8.dp))
    Section("Les voyelles courtes", "Fatha (trait dessus) : a. Kasra (trait dessous) : i. Damma (petit و dessus) : ou.",
        listOf("بَ" to "ba", "بِ" to "bi", "بُ" to "bou"), Voyelle.entries)
    Section("Les voyelles longues", "Une voyelle suivie de ا, ي ou و s'allonge : â, î, oû.",
        listOf("بَا" to "bâ", "بِي" to "bî", "بُو" to "boû"))
    Section("Le soukoun", "Un petit rond sur la lettre : pas de voyelle après elle.",
        listOf("مِنْ" to "min", "قُلْ" to "qoul", "لَمْ" to "lam"))
    Section("La shadda", "Un petit w sur la lettre : elle est doublée.",
        listOf("رَبّ" to "rabb", "إِنَّ" to "inna", "ثُمَّ" to "thoumma"))
    Section("Le tanwin", "La voyelle doublée en fin de mot : on ajoute un « n ».",
        listOf("كِتَابًا" to "kitâban", "كِتَابٍ" to "kitâbin", "كِتَابٌ" to "kitâboun"))
}

// ====================================================================== exercices

private fun exercicesFamille(ctx: Contexte, f: Famille, h: Random): List<QAlphabet> {
    val ici = f.lettres.map(::lettre)
    // Des lettres proches pour les leurres : la famille d'abord, complétée par les familles voisines.
    val voisines = (ici + LETTRES.filter { it.numero !in f.lettres && kotlin.math.abs(it.numero - f.lettres.first()) <= 6 }).distinct()
    val questions = mutableListOf<QAlphabet>()
    repeat(6) { i ->
        val l = ici[i % ici.size]
        val v = Voyelle.entries[h.nextInt(3)]
        val autres = voisines.filter { it != l }.shuffled(h).take(3)
        val choix = (autres + l).shuffled(h)
        val son = ctx.sonSyllabe(l, v)
        questions += if (i % 2 == 0 && son != null) {
            QAlphabet(son, null, "Quelle syllabe entends-tu ?", choix.map { it.syllabe(v) }, true, choix.indexOf(l),
                apres = "${l.syllabe(v)} : ${l.transcription(v)} (${l.nom})")
        } else {
            QAlphabet(null, l.syllabe(v), "Comment se lit cette syllabe ?", choix.map { it.transcription(v) }, false, choix.indexOf(l),
                apres = "${l.nom} : ${l.astuce}")
        }
    }
    return questions
}

private fun exercicesVoyelles(h: Random): List<QAlphabet> {
    val items = listOf(
        "بَ" to "ba", "بِ" to "bi", "بُ" to "bou", "بَا" to "bâ", "بِي" to "bî", "بُو" to "boû",
        "مِنْ" to "min", "رَبّ" to "rabb", "كِتَابٌ" to "kitâboun", "قُلْ" to "qoul", "نُورٌ" to "noûroun", "دِينِ" to "dîni",
    )
    return items.shuffled(h).take(8).map { (ar, fr) ->
        val autres = items.map { it.second }.filter { it != fr }.shuffled(h).take(3)
        val choix = (autres + fr).shuffled(h)
        QAlphabet(null, ar, "Comment se lit ceci ?", choix, false, choix.indexOf(fr))
    }
}

/** Lire de vrais mots : des noms fréquents de la liste de vocabulaire, à lire à voix basse puis à reconnaître. */
private fun exercicesMots(ctx: Contexte, h: Random): List<QAlphabet> {
    val mots = ctx.base.mots.filter { it.categorie == Categorie.NOM && (it.palier ?: 999) <= 80 && it.phonetiqueFr.isNotBlank() }
    return mots.shuffled(h).take(10).map { m ->
        val autres = mots.filter { it.id != m.id }.shuffled(h).take(3)
        val choix = (autres + m).shuffled(h)
        QAlphabet(null, m.arabe, "Comment se lit ce mot ?", choix.map { it.phonetiqueFr }, false, choix.indexOf(m),
            apres = "${m.arabe} : ${m.phonetiqueFr}, « ${m.sens} »")
    }
}

@Composable
private fun Exercices(titre: String, questions: List<QAlphabet>, terminer: () -> Unit, quitter: () -> Unit) {
    val ctx = LocalContexte.current
    var index by remember { mutableIntStateOf(0) }
    var choisi by remember { mutableStateOf<Int?>(null) }
    val justes = remember { mutableStateListOf<Boolean>() }
    if (index >= questions.size) {
        CadreJeu(titre, 1f, quitter) {
            Column(Modifier.weight(1f).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Text("${justes.count { it }} / ${questions.size}", style = MaterialTheme.typography.displayMedium, color = MaterialTheme.colorScheme.primary)
                Text("Leçon terminée", style = MaterialTheme.typography.titleLarge)
            }
            Button(onClick = terminer, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(bottom = 8.dp)) { Text("Continuer") }
        }
        return
    }
    val q = questions[index]
    LaunchedEffect(index) { q.son?.let { ctx.lecteur.jouerFichier(it) } }
    CadreJeu(titre, index / questions.size.toFloat(), quitter, droite = "${index + 1} / ${questions.size}") {
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(16.dp))
            if (q.son != null) {
                FilledTonalIconButton(onClick = { ctx.lecteur.jouerFichier(q.son) }, modifier = Modifier.size(88.dp)) {
                    Icon(Icons.Rounded.VolumeUp, "Réécouter", Modifier.size(40.dp))
                }
            }
            q.arabe?.let { TexteArabe(it, taille = 60f) }
            Spacer(Modifier.height(8.dp))
            Text(q.consigne, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(16.dp))
            q.choix.forEachIndexed { i, t ->
                val etat = when {
                    choisi == null -> EtatChoix.NEUTRE
                    i == q.bon -> EtatChoix.BON
                    i == choisi -> EtatChoix.FAUX
                    else -> EtatChoix.ETEINT
                }
                BoutonChoix(t, q.choixArabes, etat) { choisi = i; justes.add(i == q.bon) }
            }
            if (choisi != null && q.apres != null) {
                Box(Modifier.padding(top = 8.dp)) { Text(q.apres, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
        }
        if (choisi != null) {
            Button(onClick = { index++; choisi = null }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(bottom = 8.dp)) {
                Text(if (choisi == q.bon) "Bien joué !" else "Continuer")
            }
        }
    }
}
