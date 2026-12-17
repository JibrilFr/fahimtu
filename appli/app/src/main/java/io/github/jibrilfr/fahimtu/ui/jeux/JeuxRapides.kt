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
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.jibrilfr.fahimtu.data.Status
import io.github.jibrilfr.fahimtu.data.Word
import io.github.jibrilfr.fahimtu.ui.AppContext
import io.github.jibrilfr.fahimtu.ui.LocalAppContext
import io.github.jibrilfr.fahimtu.ui.components.ArabicText
import io.github.jibrilfr.fahimtu.ui.components.CardFront
import io.github.jibrilfr.fahimtu.ui.components.CardShape
import io.github.jibrilfr.fahimtu.ui.components.RecallButtons
import io.github.jibrilfr.fahimtu.ui.components.WordCardContent
import io.github.jibrilfr.fahimtu.ui.countLabel
import io.github.jibrilfr.fahimtu.ui.theme.LocalAppColors
import kotlin.random.Random
import kotlinx.coroutines.delay

// ====================================================================== Cartes (dans les deux sens)

@Composable
fun JeuCartes(mots: List<Word>, noter: (Resultat) -> Unit, terminer: (FinPartie) -> Unit, quitter: () -> Unit) {
    val ctx = LocalAppContext.current
    var index by remember { mutableIntStateOf(0) }
    val resultats = remember { mutableStateListOf<Resultat>() }
    if (mots.isEmpty()) {
        PartieVide(TypeJeu.CARTES.titre, quitter)
        return
    }
    val mot = mots[index]
    // Une carte sur deux dans l'autre sens : français → arabe.
    val versArabe = index % 2 == 1

    fun repondre(su: Boolean) {
        val r = Resultat(mot.id, su)
        resultats.add(r)
        noter(r)
        if (index + 1 < mots.size) {
            index++
        } else {
            terminer(FinPartie(resultats.toList(), "${resultats.count { it.reussi }} / ${mots.size}", detail = "mots sus"))
        }
    }

    CadreJeu(TypeJeu.CARTES.titre, index / mots.size.toFloat(), quitter, droite = "${index + 1} / ${mots.size}") {
        // Une carte neuve à chaque mot : elle arrive face cachée, sans jamais montrer sa réponse pendant l'animation.
        key(index, mot.id) {
            var retournee by remember { mutableStateOf(false) }
            val rotation by animateFloatAsState(if (retournee) 180f else 0f, tween(420), label = "retournement")
            Box(
                Modifier.weight(1f).fillMaxWidth().padding(vertical = 8.dp)
                    .graphicsLayer {
                        rotationY = rotation
                        cameraDistance = 14f * density
                    }
                    .clip(CardShape).background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .clickable(remember { MutableInteractionSource() }, null, enabled = !retournee) { retournee = true },
                contentAlignment = Alignment.Center
            ) {
                val carte = ctx.progress.card(mot.id)
                val pastille = carte.status.label
                if (rotation <= 90f) {
                    CardFront(
                        {
                            if (versArabe) {
                                Text(
                                    mot.meaning,
                                    fontSize = 30.sp,
                                    lineHeight = 36.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center
                                )
                            } else {
                                ArabicText(mot.arabic, size = 72f, lineHeightFactor = 1.4f)
                            }
                        },
                        if (versArabe) "Quel est le mot arabe ? Touche pour voir" else "Que veut dire ce mot ? Touche pour voir",
                        mot.id,
                        pastille
                    )
                } else {
                    Box(Modifier.fillMaxSize().graphicsLayer { rotationY = 180f }) {
                        // « Je le connais déjà » seulement pour un mot qui n'est pas déjà su (sinon le lien le retirerait).
                        val dejaSu = carte.alreadyKnown || carte.status == Status.LEARNED
                        WordCardContent(
                            mot,
                            pastille,
                            onKnowAlready = if (dejaSu) {
                                null
                            } else {
                                {
                                    marquerConnu(ctx, mot.id)
                                    repondre(true)
                                }
                            }
                        )
                    }
                }
            }
            if (!retournee) {
                Button({ retournee = true }, Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(bottom = 8.dp)) {
                    Text("Voir la réponse", style = MaterialTheme.typography.titleMedium)
                }
            } else {
                // Dans les jeux, seuls les ratés comptent : pas de « revient dans… ».
                RecallButtons(
                    null,
                    null,
                    onDontKnow = { repondre(false) },
                    onKnow = { repondre(true) },
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }
        }
    }
}

/**
 * « Je le connais déjà » pendant une partie : le mot compte comme su. « Annuler » ne remet que ce choix, pas toute
 * la carte d'avant : la réponse de la partie, enregistrée juste après, est gardée.
 */
private fun marquerConnu(ctx: AppContext, motId: Int) {
    val avant = ctx.progress.card(motId).alreadyKnown
    ctx.progress.save(ctx.progress.card(motId).copy(alreadyKnown = true))
    ctx.showMessage("Marqué comme su") { ctx.progress.save(ctx.progress.card(motId).copy(alreadyKnown = avant)) }
}

/** Un gros bouton de réponse (Sprint), avec une icône pour ne pas compter que sur la couleur. */
@Composable
private fun GrosBouton(texte: String, icone: ImageVector, fond: Color, teinte: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Row(
        modifier.heightIn(min = 64.dp).clip(RoundedCornerShape(24.dp)).background(fond).clickable(onClick = onClick).padding(
            horizontal = 8.dp
        ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(icone, null, tint = teinte)
        Spacer(Modifier.width(8.dp))
        Text(texte, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
    }
}

// ====================================================================== Paires

/** Un côté de Paires : les mots arabes à gauche, les sens à droite. */
private enum class Cote { ARABE, SENS }

/**
 * Paires : relier 5 mots arabes à leur sens, par manches de 5. On peut commencer par n'importe quel côté.
 * Jamais deux cases avec le même sens. Le record est le temps total (en dixièmes de seconde), un par nombre de paires.
 */
@Composable
fun JeuPaires(
    tous: List<Word>,
    nombre: Int,
    enPause: Boolean,
    noter: (Resultat) -> Unit,
    terminer: (FinPartie) -> Unit,
    quitter: () -> Unit
) {
    val manches = remember {
        val uniques = Jeux.motsPaires(tous)
        uniques.take(nombre.coerceAtLeast(5)).chunked(5).filter { it.size == 5 }.ifEmpty { listOf(uniques.take(5)) }
    }
    if (manches.first().size < 2) {
        PartieVide(TypeJeu.PAIRES.titre, quitter)
        return
    }
    var manche by remember { mutableIntStateOf(0) }
    val resultats = remember { mutableStateListOf<Resultat>() }
    val chrono by rememberChrono(enPause)

    val mots = manches[manche]
    val gauche = remember(manche) { mots.shuffled() }
    val droite = remember(manche) { mots.shuffled() }
    val trouves = remember(manche) { mutableStateListOf<Int>() }
    var choix by remember(manche) { mutableStateOf<Pair<Cote, Int>?>(null) }
    var erreur by remember(manche) { mutableStateOf<Pair<Int, Int>?>(null) }
    val rates = remember(manche) { mutableStateListOf<Int>() }
    val total = manches.sumOf { it.size }

    LaunchedEffect(erreur) {
        if (erreur != null) {
            delay(500)
            erreur = null
        }
    }
    LaunchedEffect(trouves.size) {
        if (trouves.size == mots.size) {
            delay(350)
            if (manche + 1 < manches.size) {
                manche++
            } else {
                val dixiemes = (chrono / 100).toInt()
                terminer(
                    FinPartie(
                        resultats.toList(),
                        Jeux.formaterRecord(TypeJeu.PAIRES, dixiemes),
                        dixiemes,
                        detail = "pour relier ${countLabel(total, "paire")}",
                        tailleRecord = total
                    )
                )
            }
        }
    }

    fun toucher(cote: Cote, id: Int) {
        val c = choix
        when {
            // Rien de choisi, ou on change d'avis sur le même côté : on (re)choisit.
            c == null || c.first == cote -> choix = cote to id

            // Une case de chaque côté : bonne paire ou erreur. Le mot raté est celui touché en premier.
            c.second == id -> {
                trouves.add(id)
                choix = null
                val r = Resultat(id, id !in rates)
                resultats.add(r)
                noter(r)
            }

            else -> {
                if (c.second !in rates) rates.add(c.second)
                erreur = if (cote == Cote.SENS) c.second to id else id to c.second
                choix = null
            }
        }
    }

    val dixiemes = chrono / 100
    CadreJeu(
        TypeJeu.PAIRES.titre,
        (manche * 5 + trouves.size) / total.toFloat(),
        quitter,
        droite = "%d,%d s".format(dixiemes / 10, dixiemes % 10)
    ) {
        Text(
            "Relie chaque mot à son sens, en commençant par le côté que tu veux",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(vertical = 12.dp)
        )
        // Une rangée par paire de cases : les deux colonnes restent alignées.
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            gauche.indices.forEach { i ->
                val g = gauche[i]
                val d = droite[i]
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CasePaire(
                        trouve = g.id in trouves,
                        choisi = choix == (Cote.ARABE to g.id),
                        faux = erreur?.first == g.id,
                        modifier = Modifier.weight(1f),
                        onClick = { toucher(Cote.ARABE, g.id) }
                    ) { ArabicText(g.arabic, size = 28f, lineHeightFactor = 1.6f) }
                    CasePaire(
                        trouve = d.id in trouves,
                        choisi = choix == (Cote.SENS to d.id),
                        faux = erreur?.second == d.id,
                        modifier = Modifier.weight(1f),
                        onClick = { toucher(Cote.SENS, d.id) }
                    ) {
                        Text(
                            d.meaning,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CasePaire(
    trouve: Boolean,
    choisi: Boolean,
    faux: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    contenu: @Composable () -> Unit
) {
    val c = MaterialTheme.colorScheme
    val succes = LocalAppColors.current.success
    // Une paire trouvée s'efface (contour vert, sans fond) : les cases encore à jouer restent les plus visibles.
    val fond by animateColorAsState(
        when {
            trouve -> Color.Transparent
            faux -> c.error.copy(alpha = 0.14f)
            choisi -> c.primaryContainer
            else -> c.surfaceContainerHigh
        },
        label = "case"
    )
    val bord = when {
        trouve -> succes.copy(alpha = 0.6f)
        faux -> c.error
        choisi -> c.primary
        else -> Color.Transparent
    }
    Box(
        modifier.fillMaxHeight().heightIn(min = 72.dp).clip(RoundedCornerShape(20.dp))
            .background(fond).border(if (trouve) 1.dp else 2.dp, bord, RoundedCornerShape(20.dp))
            .clickable(enabled = !trouve, onClick = onClick).padding(8.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(Modifier.alpha(if (trouve) 0.5f else 1f)) { contenu() }
        if (faux) Icon(Icons.Rounded.Close, "Pas la bonne paire", tint = c.error, modifier = Modifier.align(Alignment.TopEnd).size(18.dp))
        if (trouve) Icon(Icons.Rounded.Check, "Paire trouvée", tint = succes, modifier = Modifier.align(Alignment.TopEnd).size(18.dp))
    }
}

// ====================================================================== Sprint

/** Sprint : 60 secondes de vrai ou faux. Le score (bonnes réponses) est le record. */
@Composable
fun JeuSprint(
    mots: List<Word>,
    hasard: Random,
    enPause: Boolean,
    noter: (Resultat) -> Unit,
    terminer: (FinPartie) -> Unit,
    quitter: () -> Unit
) {
    if (mots.isEmpty()) {
        PartieVide(TypeJeu.SPRINT.titre, quitter)
        return
    }
    // « 3, 2, 1 » avant de lancer le chrono.
    var compte by remember { mutableIntStateOf(3) }
    LaunchedEffect(Unit) {
        while (compte > 0) {
            delay(700)
            compte--
        }
    }
    if (compte > 0) {
        CadreJeu(TypeJeu.SPRINT.titre, null, quitter) {
            Column(
                Modifier.weight(1f).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("Vrai ou faux, le plus vite possible", style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                Text("$compte", style = MaterialTheme.typography.displayLarge, color = MaterialTheme.colorScheme.primary)
            }
        }
        return
    }
    JeuSprintLance(mots, hasard, enPause, noter, terminer, quitter)
}

@Composable
private fun JeuSprintLance(
    mots: List<Word>,
    hasard: Random,
    enPause: Boolean,
    noter: (Resultat) -> Unit,
    terminer: (FinPartie) -> Unit,
    quitter: () -> Unit
) {
    val ctx = LocalAppContext.current
    val retour = LocalHapticFeedback.current
    val duree = 60_000L
    // Le chrono s'arrête quand l'appli passe en arrière-plan (et pendant « Arrêter la partie ? »).
    val ecoule by rememberChrono(enPause)
    val resultats = remember { mutableStateListOf<Resultat>() }
    var index by remember { mutableIntStateOf(0) }
    // La réponse précédente : juste, ou ratée avec le vrai sens. Affichée au-dessus, sans colorer la question suivante.
    var precedente by remember { mutableStateOf<Pair<Boolean, Word>?>(null) }

    // La question : un mot et un sens, juste une fois sur deux.
    val question = remember(index) {
        val mot = mots[index % mots.size]
        val juste = hasard.nextBoolean()
        val sens = if (juste) mot.meaning else Jeux.leurres(ctx.database, mot, hasard, 1).firstOrNull()?.meaning ?: mot.meaning
        Triple(mot, sens, juste || sens == mot.meaning)
    }
    val fini = ecoule >= duree
    LaunchedEffect(fini) {
        if (fini) {
            val score = resultats.count { it.reussi }
            terminer(FinPartie(resultats.toList(), countLabel(score, "point"), score, detail = "bonnes réponses en 60 secondes"))
        }
    }

    fun repondre(vrai: Boolean) {
        if (fini) return
        val bon = vrai == question.third
        retour.performHapticFeedback(if (bon) HapticFeedbackType.Confirm else HapticFeedbackType.Reject)
        val r = Resultat(question.first.id, bon)
        resultats.add(r)
        noter(r)
        precedente = bon to question.first
        index++
    }

    val restant = (duree - ecoule).coerceAtLeast(0) / 1000
    val couleurs = LocalAppColors.current
    val c = MaterialTheme.colorScheme
    CadreJeu(
        TypeJeu.SPRINT.titre,
        ecoule / duree.toFloat(),
        quitter,
        droite = "$restant s · ${countLabel(resultats.count { it.reussi }, "point")}"
    ) {
        // Place réservée : la ligne ne fait rien bouger quand elle apparaît.
        Box(Modifier.fillMaxWidth().heightIn(min = 36.dp).padding(vertical = 4.dp), contentAlignment = Alignment.CenterStart) {
            precedente?.let { (bon, m) ->
                key(index) {
                    MessageReponse(bon, if (bon) "Juste !" else "Raté : ce mot voulait dire « ${m.meaning} »")
                }
            }
        }
        Column(
            Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(32.dp)).background(c.surfaceContainerHigh).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            ArabicText(question.first.arabic, size = 56f)
            Spacer(Modifier.height(20.dp))
            Text("veut dire", color = c.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            Text(
                question.second,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            GrosBouton("Faux", Icons.Rounded.Close, c.error.copy(alpha = 0.14f), c.error, Modifier.weight(1f)) { repondre(false) }
            GrosBouton("Vrai", Icons.Rounded.Check, couleurs.success.copy(alpha = 0.18f), couleurs.success, Modifier.weight(1f)) {
                repondre(true)
            }
        }
    }
}
