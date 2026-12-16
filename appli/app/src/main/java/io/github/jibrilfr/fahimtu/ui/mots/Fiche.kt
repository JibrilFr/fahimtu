package io.github.jibrilfr.fahimtu.ui.mots

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.chrisbanes.haze.HazeState
import io.github.jibrilfr.fahimtu.donnees.Forme
import io.github.jibrilfr.fahimtu.donnees.Mot
import io.github.jibrilfr.fahimtu.donnees.Racine
import io.github.jibrilfr.fahimtu.donnees.Reference
import io.github.jibrilfr.fahimtu.donnees.SensContexte
import io.github.jibrilfr.fahimtu.donnees.Statut
import io.github.jibrilfr.fahimtu.revision.Carte
import io.github.jibrilfr.fahimtu.ui.Ecran
import io.github.jibrilfr.fahimtu.ui.LocalContexte
import io.github.jibrilfr.fahimtu.ui.composants.JaugeMaitrise
import io.github.jibrilfr.fahimtu.ui.composants.LocalAffichage
import io.github.jibrilfr.fahimtu.ui.composants.PastilleStatut
import io.github.jibrilfr.fahimtu.ui.composants.TexteArabe
import io.github.jibrilfr.fahimtu.ui.composants.TitreBloc
import io.github.jibrilfr.fahimtu.ui.composants.verre
import io.github.jibrilfr.fahimtu.ui.theme.LocalCouleurs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/**
 * Le panneau en verre qui monte du bas de l'écran avec la fiche d'un mot (cahier des charges, §7).
 * On le ferme en tirant la poignée vers le bas, ou en touchant à côté.
 */
@Composable
fun PanneauFiche(motId: Int, depuis: Reference?, etatFlou: HazeState?, surFermer: () -> Unit) {
    val scope = rememberCoroutineScope()
    val densite = LocalDensity.current
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val hauteur = constraints.maxHeight.toFloat()
        val haut = with(densite) { WindowInsets.statusBars.getTop(this) + 8.dp.toPx() }
        val decalage = remember { Animatable(hauteur) }
        val ressort = spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
        // Ouverte depuis le Coran : d'abord un aperçu réduit (le verset reste visible), on tire la poignée pour la fiche complète.
        val apercu: Float? = remember(depuis != null, hauteur) { if (depuis != null) hauteur * 0.5f else null }
        LaunchedEffect(Unit) { decalage.animateTo(apercu ?: haut, ressort) }

        fun fermer() {
            scope.launch {
                decalage.animateTo(hauteur, spring(stiffness = Spring.StiffnessMedium))
                surFermer()
            }
        }

        val ouverture = ((hauteur - decalage.value) / (hauteur - haut)).coerceIn(0f, 1f)
        Box(
            Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f * ouverture))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { fermer() }
        )
        val etatGlisse = rememberDraggableState { d -> scope.launch { decalage.snapTo((decalage.value + d).coerceAtLeast(haut)) } }
        // Se ferme seulement si on l'a descendue au-delà de la moitié de l'écran (ou lancée fort et déjà bien descendue) :
        // un petit glissement involontaire la fait simplement remonter.
        fun relacher(vitesse: Float) {
            val pos = decalage.value
            if (apercu == null) {
                val descente = (pos - haut) / (hauteur - haut)
                if (descente > 0.5f || (vitesse > 3000f && descente > 0.2f)) fermer()
                else scope.launch { decalage.animateTo(haut, ressort) }
                return
            }
            val sousApercu = (pos - apercu) / (hauteur - apercu)
            val cible = when {
                sousApercu > 0.5f || (vitesse > 3000f && sousApercu > 0.15f) -> null
                pos >= apercu -> apercu
                vitesse < -800f -> haut
                vitesse > 800f -> apercu
                pos - haut < apercu - pos -> haut
                else -> apercu
            }
            if (cible == null) fermer() else scope.launch { decalage.animateTo(cible, ressort) }
        }
        // Glisser vers le bas n'importe où sur la fiche : le contenu remonte d'abord, puis le panneau descend.
        val defilementImbrique = remember(hauteur, haut, apercu) {
            object : NestedScrollConnection {
                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                    // Le panneau est descendu et on remonte le doigt : on remonte d'abord le panneau.
                    if (available.y < 0 && decalage.value > haut) {
                        val avant = decalage.value
                        val apres = (avant + available.y).coerceAtLeast(haut)
                        scope.launch { decalage.snapTo(apres) }
                        return Offset(0f, apres - avant)
                    }
                    return Offset.Zero
                }

                override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                    // Le contenu est tout en haut et on tire encore vers le bas : le panneau suit le doigt.
                    if (available.y > 0 && source == NestedScrollSource.UserInput) {
                        scope.launch { decalage.snapTo(decalage.value + available.y) }
                        return Offset(0f, available.y)
                    }
                    return Offset.Zero
                }

                override suspend fun onPreFling(available: Velocity): Velocity {
                    if (decalage.value > haut + 1f) {
                        relacher(available.y)
                        return available
                    }
                    return Velocity.Zero
                }
            }
        }
        Column(
            Modifier
                .offset { IntOffset(0, decalage.value.roundToInt()) }
                .fillMaxWidth()
                .height(with(densite) { (hauteur - haut).toDp() })
                .verre(etatFlou, RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp), opacite = 0.86f)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { }
                .nestedScroll(defilementImbrique)
        ) {
            // Poignée : on tire vers le bas pour fermer.
            Box(
                Modifier.fillMaxWidth().height(32.dp).draggable(
                    etatGlisse,
                    Orientation.Vertical,
                    onDragStopped = { vitesse -> relacher(vitesse) },
                ),
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.width(40.dp).height(5.dp).clip(CircleShape).background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)))
            }
            // Mot suivant du verset : nouveau contenu, défilement remis en haut.
            androidx.compose.runtime.key(motId, depuis) { ContenuFiche(motId, depuis, Modifier.weight(1f)) }
        }
    }
}

private class DonneesFiche(
    val sensContexte: List<SensContexte>,
    val formes: List<Forme>,
    val racine: Racine?,
    val famille: List<Mot>,
    val occurrences: List<Reference>,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ContenuFiche(motId: Int, depuis: Reference? = null, modifier: Modifier = Modifier) {
    val ctx = LocalContexte.current
    val mot = ctx.base.mot(motId) ?: return
    val cartes by ctx.progression.cartes.collectAsStateWithLifecycle()
    val reglages by ctx.reglages.reglages.collectAsStateWithLifecycle()
    val carte = cartes[motId] ?: Carte(motId)
    val affichage = LocalAffichage.current
    val couleurNature = LocalCouleurs.current.nature(mot.categorie)
    val donnees by produceState<DonneesFiche?>(null, motId) {
        value = withContext(Dispatchers.IO) {
            DonneesFiche(
                sensContexte = ctx.base.sensContexte(motId),
                formes = ctx.base.formes(motId),
                racine = mot.racineId?.let { ctx.base.racine(it) },
                famille = mot.racineId?.let { r -> ctx.base.famille(r).filter { it.id != motId } } ?: emptyList(),
                occurrences = ctx.base.occurrences(motId),
            )
        }
    }
    val context = LocalContext.current

    Column(modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 48.dp)) {
        // ---------------------------------------------------------------- le mot tel qu'il est écrit dans le verset
        if (depuis != null) {
            io.github.jibrilfr.fahimtu.ui.coran.BlocMotDuVerset(depuis)
            TitreBloc("Forme de base")
        }
        // ---------------------------------------------------------------- forme de base
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TexteArabe(mot.arabe, taille = 52f, couleur = couleurNature)
                // Écouter le mot ; sans pack son, une petite icône de téléchargement dit pourquoi ça ne joue pas.
                val sonDispo = ctx.audioMotsDisponible()
                androidx.compose.material3.IconButton(onClick = {
                    if (sonDispo) ctx.jouerMot(motId) else ctx.nav.ouvrir(Ecran.Telechargements)
                }) {
                    Icon(
                        if (sonDispo) Icons.Filled.VolumeUp else Icons.Outlined.CloudDownload,
                        if (sonDispo) "Écouter" else "Télécharger les sons",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            if (affichage.phonetique) {
                Text(
                    if (affichage.phonetiqueAcademique) mot.phonetiqueAcad else mot.phonetiqueFr,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(mot.sens, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    mot.categorie.libelle,
                    Modifier.clip(CircleShape).background(couleurNature.copy(alpha = 0.16f)).padding(horizontal = 10.dp, vertical = 3.dp),
                    color = couleurNature, style = MaterialTheme.typography.labelMedium,
                )
                PastilleStatut(carte.statut)
                if (carte.statut != Statut.NOUVEAU) JaugeMaitrise(carte.maitrise, Modifier.width(48.dp))
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "${mot.occurrences} fois dans le Coran · n° ${mot.rang} des plus fréquents",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        // ---------------------------------------------------------------- actions
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(onClick = { ctx.garder(motId) }, modifier = Modifier.weight(1f)) {
                Icon(if (carte.garde) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (carte.garde) "Gardé" else "Garder")
            }
            OutlinedButton(onClick = { ctx.connaitreDeja(motId) }, modifier = Modifier.weight(1f)) {
                Icon(if (carte.connu) Icons.Filled.CheckCircle else Icons.Outlined.CheckCircle, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (carte.connu) "Déjà connu" else "Je le connais", maxLines = 1)
            }
        }

        // ---------------------------------------------------------------- aides-mémoire
        mot.dejaConnuFr?.let { AideMemoire("Tu connais sûrement déjà ce mot : $it") }
        mot.note?.let { note ->
            Spacer(Modifier.height(12.dp))
            Text(note, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        val d = donnees ?: return@Column

        // ---------------------------------------------------------------- sens selon le contexte
        if (d.sensContexte.size > 1) {
            TitreBloc("Sens selon le contexte")
            d.sensContexte.forEach { s ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(s.sens, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                    Text("${(s.part * 100).roundToInt()} %", style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                s.exemple?.let { ex ->
                    val pos = d.occurrences.firstOrNull { it.sourate == ex.sourate && it.verset == ex.verset }?.position
                    BlocVerset(ex.copy(position = pos), Modifier.padding(top = 6.dp, bottom = 12.dp), tailleArabe = 20f)
                }
            }
        }

        // ---------------------------------------------------------------- formes rencontrées
        if ((reglages.modulePluriels || reglages.moduleFormes) && d.formes.size > 1) {
            TitreBloc("Formes rencontrées")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                d.formes.forEach { f ->
                    Column(
                        Modifier.clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        TexteArabe(f.forme, taille = 22f)
                        Text("${io.github.jibrilfr.fahimtu.ui.jeux.etiquetteForme(f.description)} · ${f.occurrences}", style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        // ---------------------------------------------------------------- racine et famille
        d.racine?.let { r ->
            TitreBloc("Racine")
            Row(verticalAlignment = Alignment.CenterVertically) {
                TexteArabe(r.lettres, taille = 28f, couleur = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(16.dp))
                Text(r.sens ?: "", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            }
            if (d.famille.isNotEmpty()) {
                TitreBloc("Famille de la racine")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    d.famille.take(24).forEach { m ->
                        val c = LocalCouleurs.current.nature(m.categorie)
                        Column(
                            Modifier.clip(RoundedCornerShape(16.dp)).background(c.copy(alpha = 0.12f))
                                .clickable { ctx.nav.ouvrir(Ecran.Fiche(m.id)) }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            TexteArabe(m.arabe, taille = 22f, couleur = c)
                            Text(m.sens.take(28), style = MaterialTheme.typography.labelSmall)
                            Text("${m.occurrences} fois", style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                if (d.famille.size > 24) Text("… et ${d.famille.size - 24} autres", style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 6.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        // ---------------------------------------------------------------- dans le Coran
        TitreBloc("Dans le Coran")
        d.occurrences.distinctBy { it.sourate to it.verset }.take(3).forEach { ref ->
            BlocVerset(ref, Modifier.padding(bottom = 10.dp), tailleArabe = 20f)
        }
        if (d.occurrences.size > 3) {
            TextButton(onClick = { ctx.nav.ouvrir(Ecran.Versets(motId)) }) {
                Text("Voir les ${d.occurrences.distinctBy { it.sourate to it.verset }.size} versets")
            }
        }

        // ---------------------------------------------------------------- note personnelle
        TitreBloc("Ma note")
        NotePerso(carte) { texte -> ctx.progression.enregistrer(ctx.progression.carte(motId).copy(notePerso = texte.ifBlank { null })) }

        Spacer(Modifier.height(16.dp))
        TextButton(onClick = { signalerErreur(context, ctx.base.contact, mot) }) {
            Icon(Icons.Outlined.Flag, null, Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Signaler une erreur")
        }
    }
}

@Composable
fun AideMemoire(texte: String) {
    Spacer(Modifier.height(12.dp))
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.tertiaryContainer).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.Lightbulb, null, tint = MaterialTheme.colorScheme.onTertiaryContainer, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Text(texte, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onTertiaryContainer)
    }
}

@Composable
private fun NotePerso(carte: Carte, enregistrer: (String) -> Unit) {
    var texte by remember(carte.motId) { mutableStateOf(carte.notePerso ?: "") }
    OutlinedTextField(
        value = texte,
        onValueChange = { texte = it; enregistrer(it) },
        modifier = Modifier.fillMaxWidth(),
        placeholder = { Text("Une astuce pour t'en souvenir…") },
        shape = RoundedCornerShape(16.dp),
    )
}
