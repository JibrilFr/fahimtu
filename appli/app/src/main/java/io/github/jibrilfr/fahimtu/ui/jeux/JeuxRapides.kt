package io.github.jibrilfr.fahimtu.ui.jeux

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.jibrilfr.fahimtu.donnees.Mot
import io.github.jibrilfr.fahimtu.ui.LocalContexte
import io.github.jibrilfr.fahimtu.ui.composants.LocalAffichage
import io.github.jibrilfr.fahimtu.ui.composants.TexteArabe
import io.github.jibrilfr.fahimtu.ui.theme.LocalCouleurs
import kotlinx.coroutines.delay
import kotlin.random.Random

// ====================================================================== Cartes (dans les deux sens)

@Composable
fun JeuCartes(mots: List<Mot>, terminer: (FinPartie) -> Unit, quitter: () -> Unit) {
    var index by remember { mutableIntStateOf(0) }
    val resultats = remember { mutableStateListOf<Resultat>() }
    if (mots.isEmpty()) { quitter(); return }
    val mot = mots[index]
    // Une carte sur deux dans l'autre sens : français → arabe.
    val versArabe = index % 2 == 1
    var retournee by remember(index) { mutableStateOf(false) }
    val rotation by animateFloatAsState(if (retournee) 180f else 0f, tween(420), label = "retournement")
    val affichage = LocalAffichage.current
    val couleurs = LocalCouleurs.current

    fun repondre(su: Boolean) {
        resultats.add(Resultat(mot.id, su))
        if (index + 1 < mots.size) index++
        else terminer(FinPartie(resultats.toList(), "${resultats.count { it.reussi }} / ${mots.size}"))
    }

    CadreJeu(TypeJeu.CARTES.titre, index / mots.size.toFloat(), quitter, droite = "${index + 1} / ${mots.size}") {
        Box(
            Modifier.weight(1f).fillMaxWidth().padding(vertical = 8.dp)
                .graphicsLayer { rotationY = rotation; cameraDistance = 14f * density }
                .clip(RoundedCornerShape(32.dp)).background(MaterialTheme.colorScheme.surfaceContainerLow)
                .clickable(remember { MutableInteractionSource() }, null, enabled = !retournee) { retournee = true },
            contentAlignment = Alignment.Center,
        ) {
            if (rotation <= 90f) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                    if (versArabe) Text(mot.sens, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                    else TexteArabe(mot.arabe, taille = 60f)
                    Spacer(Modifier.height(20.dp))
                    Text(if (versArabe) "Quel est le mot arabe ?" else "Que veut dire ce mot ?",
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                Column(
                    Modifier.graphicsLayer { rotationY = 180f }.verticalScroll(rememberScrollState()).padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    TexteArabe(mot.arabe, taille = 52f, couleur = couleurs.nature(mot.categorie))
                    io.github.jibrilfr.fahimtu.ui.composants.Prononciation(mot, auto = true)
                    Spacer(Modifier.height(8.dp))
                    Text(mot.sens, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                }
            }
        }
        if (!retournee) {
            Button({ retournee = true }, Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(bottom = 8.dp)) {
                Text("Voir la réponse", style = MaterialTheme.typography.titleMedium)
            }
        } else {
            Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                GrosBouton("Pas su", MaterialTheme.colorScheme.errorContainer, Modifier.weight(1f)) { repondre(false) }
                GrosBouton("Su", couleurs.succes.copy(alpha = 0.22f), Modifier.weight(1f)) { repondre(true) }
            }
        }
    }
}

@Composable
private fun GrosBouton(texte: String, fond: Color, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier.heightIn(min = 64.dp).clip(RoundedCornerShape(24.dp)).background(fond).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(texte, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) }
}

// ====================================================================== Paires

/**
 * Paires : relier 5 mots arabes à leur sens, par manches de 5. Le record est le temps total (en dixièmes de seconde).
 */
@Composable
fun JeuPaires(tous: List<Mot>, nombre: Int, terminer: (FinPartie) -> Unit, quitter: () -> Unit) {
    val manches = remember { tous.take(nombre.coerceAtLeast(5)).chunked(5).filter { it.size == 5 }.ifEmpty { listOf(tous.take(5)) } }
    var manche by remember { mutableIntStateOf(0) }
    val resultats = remember { mutableStateListOf<Resultat>() }
    val debut = remember { System.currentTimeMillis() }
    var maintenant by remember { mutableLongStateOf(debut) }
    LaunchedEffect(Unit) { while (true) { delay(100); maintenant = System.currentTimeMillis() } }

    val mots = manches[manche]
    val gauche = remember(manche) { mots.shuffled() }
    val droite = remember(manche) { mots.shuffled() }
    val trouves = remember(manche) { mutableStateListOf<Int>() }
    var choixGauche by remember(manche) { mutableStateOf<Int?>(null) }
    var erreur by remember(manche) { mutableStateOf<Pair<Int, Int>?>(null) }
    val rates = remember(manche) { mutableStateListOf<Int>() }
    val couleurs = LocalCouleurs.current

    LaunchedEffect(erreur) { if (erreur != null) { delay(500); erreur = null } }
    LaunchedEffect(trouves.size) {
        if (trouves.size == mots.size) {
            mots.forEach { m -> resultats.add(Resultat(m.id, m.id !in rates)) }
            delay(350)
            if (manche + 1 < manches.size) manche++
            else {
                val dixiemes = ((System.currentTimeMillis() - debut) / 100).toInt()
                terminer(FinPartie(resultats.toList(), Jeux.formaterRecord(TypeJeu.PAIRES, dixiemes), dixiemes))
            }
        }
    }

    fun toucherDroite(id: Int) {
        val g = choixGauche ?: return
        if (g == id) { trouves.add(id); choixGauche = null }
        else { if (g !in rates) rates.add(g); erreur = g to id; choixGauche = null }
    }

    val ecoule = (maintenant - debut) / 100
    CadreJeu(TypeJeu.PAIRES.titre, manche / manches.size.toFloat(), quitter, droite = "%d,%d s".format(ecoule / 10, ecoule % 10)) {
        Text("Relie chaque mot à son sens", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(vertical = 12.dp))
        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                gauche.forEach { m ->
                    CasePaire(
                        trouve = m.id in trouves, choisi = choixGauche == m.id, faux = erreur?.first == m.id,
                        onClick = { choixGauche = m.id },
                    ) { TexteArabe(m.arabe, taille = 28f, couleur = couleurs.nature(m.categorie)) }
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                droite.forEach { m ->
                    CasePaire(trouve = m.id in trouves, choisi = false, faux = erreur?.second == m.id, onClick = { toucherDroite(m.id) }) {
                        Text(m.sens, style = MaterialTheme.typography.bodyMedium, maxLines = 3, overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
}

@Composable
private fun CasePaire(trouve: Boolean, choisi: Boolean, faux: Boolean, onClick: () -> Unit, contenu: @Composable () -> Unit) {
    val c = MaterialTheme.colorScheme
    val fond by animateColorAsState(
        when {
            trouve -> LocalCouleurs.current.succes.copy(alpha = 0.18f)
            faux -> c.errorContainer
            choisi -> c.primaryContainer
            else -> c.surfaceContainerLow
        }, label = "case",
    )
    Box(
        Modifier.fillMaxWidth().heightIn(min = 72.dp).alpha(if (trouve) 0.45f else 1f).clip(RoundedCornerShape(20.dp))
            .background(fond).border(if (choisi) 2.dp else 0.dp, if (choisi) c.primary else Color.Transparent, RoundedCornerShape(20.dp))
            .clickable(enabled = !trouve, onClick = onClick).padding(8.dp),
        contentAlignment = Alignment.Center,
    ) { contenu() }
}

// ====================================================================== Sprint

/** Sprint : 60 secondes de vrai ou faux. Le score (bonnes réponses) est le record. */
@Composable
fun JeuSprint(mots: List<Mot>, hasard: Random, terminer: (FinPartie) -> Unit, quitter: () -> Unit) {
    if (mots.isEmpty()) { quitter(); return }
    // « 3, 2, 1 » avant de lancer le chrono.
    var compte by remember { mutableIntStateOf(3) }
    LaunchedEffect(Unit) { while (compte > 0) { delay(700); compte-- } }
    if (compte > 0) {
        CadreJeu(TypeJeu.SPRINT.titre, null, quitter) {
            Column(Modifier.weight(1f).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Text("Vrai ou faux, le plus vite possible", style = MaterialTheme.typography.titleMedium)
                Text("$compte", style = MaterialTheme.typography.displayLarge, color = MaterialTheme.colorScheme.primary)
            }
        }
        return
    }
    JeuSprintLance(mots, hasard, terminer, quitter)
}

@Composable
private fun JeuSprintLance(mots: List<Mot>, hasard: Random, terminer: (FinPartie) -> Unit, quitter: () -> Unit) {
    val ctx = LocalContexte.current
    val retour = androidx.compose.ui.platform.LocalHapticFeedback.current
    val duree = 60_000L
    val debut = remember { System.currentTimeMillis() }
    var maintenant by remember { mutableLongStateOf(debut) }
    val resultats = remember { mutableStateListOf<Resultat>() }
    var index by remember { mutableIntStateOf(0) }
    var flash by remember { mutableStateOf<Boolean?>(null) }

    // La question : un mot et un sens, juste une fois sur deux.
    val question = remember(index) {
        val mot = mots[index % mots.size]
        val juste = hasard.nextBoolean()
        val sens = if (juste) mot.sens else Jeux.leurres(ctx.base, mot, hasard, 1).firstOrNull()?.sens ?: mot.sens
        Triple(mot, sens, juste || sens == mot.sens)
    }
    val fini = maintenant - debut >= duree
    LaunchedEffect(Unit) { while (System.currentTimeMillis() - debut < duree) { delay(100); maintenant = System.currentTimeMillis() } }
    LaunchedEffect(fini) {
        if (fini) {
            val score = resultats.count { it.reussi }
            terminer(FinPartie(resultats.toList(), "$score", score))
        }
    }
    LaunchedEffect(flash) { if (flash != null) { delay(250); flash = null } }

    fun repondre(vrai: Boolean) {
        if (fini) return
        val bon = vrai == question.third
        retour.performHapticFeedback(if (bon) androidx.compose.ui.hapticfeedback.HapticFeedbackType.Confirm else androidx.compose.ui.hapticfeedback.HapticFeedbackType.Reject)
        resultats.add(Resultat(question.first.id, bon))
        flash = bon
        index++
    }

    val restant = ((duree - (maintenant - debut)).coerceAtLeast(0) / 1000)
    val couleurs = LocalCouleurs.current
    CadreJeu(TypeJeu.SPRINT.titre, (maintenant - debut) / duree.toFloat(), quitter, droite = "${restant} s · ${resultats.count { it.reussi }} pts") {
        Column(
            Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(32.dp))
                .background(
                    when (flash) {
                        true -> couleurs.succes.copy(alpha = 0.18f)
                        false -> MaterialTheme.colorScheme.errorContainer
                        null -> MaterialTheme.colorScheme.surfaceContainerLow
                    }
                ).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            TexteArabe(question.first.arabe, taille = 56f)
            Spacer(Modifier.height(20.dp))
            Text("veut dire", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            Text(question.second, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            GrosBouton("Faux", MaterialTheme.colorScheme.errorContainer, Modifier.weight(1f)) { repondre(false) }
            GrosBouton("Vrai", couleurs.succes.copy(alpha = 0.22f), Modifier.weight(1f)) { repondre(true) }
        }
    }
}
