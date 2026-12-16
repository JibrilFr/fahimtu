package io.github.jibrilfr.fahimtu.ui.coran

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material.icons.outlined.SubtitlesOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.derivedStateOf
import androidx.compose.material3.FilledTonalButton
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jibrilfr.fahimtu.audio.EtatLecture
import io.github.jibrilfr.fahimtu.donnees.MotCoran
import io.github.jibrilfr.fahimtu.donnees.Reference
import io.github.jibrilfr.fahimtu.revision.Carte
import io.github.jibrilfr.fahimtu.ui.Ecran
import io.github.jibrilfr.fahimtu.ui.LocalContexte
import io.github.jibrilfr.fahimtu.ui.composants.LocalAffichage
import io.github.jibrilfr.fahimtu.ui.composants.TexteArabe
import io.github.jibrilfr.fahimtu.ui.theme.LocalCouleurs
import io.github.jibrilfr.fahimtu.ui.theme.PoliceArabe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.withContext
import androidx.compose.runtime.CompositionLocalProvider
import kotlin.math.roundToInt

const val BASMALA = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ"

/** Part des mots d'une sourate que l'utilisateur comprend (mots déjà vus). */
fun pourcentageCompris(lemmes: IntArray?, cartes: Map<Int, Carte>): Int {
    if (lemmes == null || lemmes.isEmpty()) return 0
    return (lemmes.count { cartes[it]?.vu == true } * 100.0 / lemmes.size).roundToInt()
}

/** Onglet Coran (cahier des charges, §9) : lecture verset par verset, mots qu'on touche, récitation. */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun EcranCoran() {
    val ctx = LocalContexte.current
    val reglages by ctx.reglages.reglages.collectAsStateWithLifecycle()
    val cartes by ctx.progression.cartes.collectAsStateWithLifecycle()
    val lecture by ctx.lecteur.etat.collectAsStateWithLifecycle()
    val position = ctx.positionCoran
    val sourate = position.sourate
    val infos = ctx.base.sourates.getOrNull(sourate - 1) ?: return

    val versets by produceState<List<List<MotCoran>>?>(null, sourate) {
        value = null
        value = withContext(Dispatchers.IO) { ctx.base.motsDeSourate(sourate) }
    }
    val traductions by produceState<Map<Int, String>>(emptyMap(), sourate, reglages.traduction) {
        value = withContext(Dispatchers.IO) { ctx.base.traductionSourate(sourate, reglages.traduction.source) }
    }
    val compris = remember(sourate, cartes) { pourcentageCompris(ctx.base.lemmesParSourate[sourate], cartes) }

    val v = versets
    val l = lecture
    if (v == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { LoadingIndicator() }
        return
    }
    // L'appli rouvre là où on s'était arrêté. Index 0 = en-tête ; le verset v est à l'index v.
    // La liste n'est créée qu'une fois les versets chargés (sinon la position serait ramenée au début),
    // et elle repart à zéro à chaque sourate ou verset demandé (depuis la liste des sourates, par exemple).
    key(sourate, ctx.demandesCoran) {
    val liste = rememberLazyListState(initialFirstVisibleItemIndex = position.verset.coerceIn(0, v.size))
    LaunchedEffect(liste, sourate) {
        snapshotFlow { liste.firstVisibleItemIndex }.distinctUntilChanged().collect { i -> ctx.memoriserPositionCoran(sourate, i) }
    }
    // Pendant la récitation, l'écran suit le verset récité.
    LaunchedEffect(l?.verset, l?.sourate) {
        if (l != null && l.sourate == sourate && l.enLecture) {
            val visible = liste.layoutInfo.visibleItemsInfo.map { it.index }
            if (l.verset !in visible.drop(1).dropLast(1)) liste.animateScrollToItem(l.verset)
        }
    }

    val enteteCache by remember { derivedStateOf { liste.firstVisibleItemIndex > 0 } }
    Box(Modifier.fillMaxSize()) {
    LazyColumn(
        state = liste,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp, end = 16.dp,
            top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 8.dp, bottom = 200.dp,
        ),
    ) {
        item(key = "entete") {
            EnTete(
                numero = sourate, nom = infos.nom, sens = infos.sens, nbVersets = infos.nbVersets, compris = compris,
                lecture = l?.takeIf { it.sourate == sourate },
                surligner = reglages.surlignerConnus,
                traductions = reglages.traductionsVisibles,
            )
        }
        run {
            itemsIndexed(v, key = { i, _ -> "$sourate:${i + 1}" }) { i, mots ->
                Verset(
                    numero = i + 1, mots = mots, traduction = traductions[i + 1].takeIf { reglages.traductionsVisibles },
                    cartes = cartes, surligner = reglages.surlignerConnus,
                    recite = l?.takeIf { it.sourate == sourate && it.verset == i + 1 },
                )
            }
        }
        // Fin de la sourate : on passe à la suivante d'un geste.
        ctx.base.sourates.getOrNull(sourate)?.let { suivante ->
            item(key = "suivante") {
                FilledTonalButton(
                    onClick = { ctx.ouvrirSourate(suivante.numero, 0) },
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                ) { Text("Sourate suivante : ${suivante.numero}. ${suivante.nom}") }
            }
        }
    }
    // L'en-tête a défilé : un en-tête compact reste en haut (nom de la sourate, lecture).
    androidx.compose.animation.AnimatedVisibility(
        enteteCache, enter = androidx.compose.animation.fadeIn(), exit = androidx.compose.animation.fadeOut(),
    ) {
        EnTeteCompact(sourate, infos.nom, infos.nbVersets, l?.takeIf { it.sourate == sourate })
    }
    }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun EnTete(
    numero: Int, nom: String, sens: String?, nbVersets: Int, compris: Int, lecture: EtatLecture?, surligner: Boolean, traductions: Boolean,
) {
    val ctx = LocalContexte.current
    Column(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(
                Modifier.weight(1f).clip(RoundedCornerShape(20.dp)).clickable { ctx.nav.ouvrir(Ecran.Sourates) }.padding(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(nom, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
                    Icon(Icons.Outlined.ExpandMore, "Choisir une sourate")
                }
                Text("${sens ?: ""} · sourate $numero · $nbVersets versets", style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (lecture != null) {
                IconButton(onClick = { ctx.lecteur.arreter() }) { Icon(Icons.Filled.Stop, "Arrêter la récitation") }
            }
            IconButton(onClick = { ctx.reglages.modifier { it.copy(traductionsVisibles = !it.traductionsVisibles) } }) {
                Icon(if (traductions) Icons.Outlined.Subtitles else Icons.Outlined.SubtitlesOff,
                    if (traductions) "Cacher les traductions" else "Afficher les traductions")
            }
            FilledIconButton(
                onClick = {
                    when {
                        lecture == null || lecture.erreur != null -> ctx.reciter(numero, ctx.positionCoran.verset.coerceAtLeast(1), nbVersets)
                        lecture.chargement -> Unit
                        lecture.enLecture -> ctx.lecteur.pause()
                        else -> ctx.lecteur.reprendre()
                    }
                },
                modifier = Modifier.size(52.dp),
            ) {
                if (lecture?.chargement == true) LoadingIndicator(Modifier.size(28.dp))
                else Icon(if (lecture?.enLecture == true) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    if (lecture?.enLecture == true) "Pause" else "Écouter la sourate")
            }
        }
        lecture?.erreur?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(start = 8.dp)) }
        Row(
            Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLow).padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Tu comprends $compris % des mots", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            Text("surligner", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(8.dp))
            Switch(surligner, { v -> ctx.reglages.modifier { it.copy(surlignerConnus = v) } })
        }
        if (numero != 1 && numero != 9) {
            TexteArabe(BASMALA, taille = 26f, modifier = Modifier.fillMaxWidth().padding(top = 16.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Verset(
    numero: Int,
    mots: List<MotCoran>,
    traduction: String?,
    cartes: Map<Int, Carte>,
    surligner: Boolean,
    recite: EtatLecture?,
) {
    val ctx = LocalContexte.current
    val context = LocalContext.current
    val echelle = LocalAffichage.current.tailleArabe
    val couleurs = LocalCouleurs.current
    val c = MaterialTheme.colorScheme
    var menu by remember { mutableStateOf(false) }
    val fondVerset by animateColorAsState(if (recite != null) c.primaryContainer.copy(alpha = 0.35f) else Color.Transparent, label = "verset")
    val style = TextStyle(fontFamily = PoliceArabe, fontSize = (27 * echelle).sp, lineHeight = (27 * echelle * 1.9f).sp,
        textDirection = TextDirection.Rtl, color = c.onSurface)

    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(24.dp)).background(fondVerset).padding(vertical = 10.dp, horizontal = 4.dp)) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalArrangement = Arrangement.Center) {
                mots.forEach { m ->
                    val connu = cartes[m.motId]?.vu == true
                    val enCours = recite?.mot == m.reference.position
                    val fond = when {
                        enCours -> c.primary.copy(alpha = 0.3f)
                        surligner && connu -> couleurs.succes.copy(alpha = 0.16f)
                        else -> Color.Transparent
                    }
                    Text(
                        m.forme,
                        style = style,
                        modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(fond)
                            .clickable { ctx.nav.ouvrir(Ecran.Fiche(m.motId, m.reference)) }
                            .padding(horizontal = 3.dp),
                    )
                }
                // Numéro du verset : petit menu (écouter, lire depuis ici, copier).
                Box {
                    Box(
                        Modifier.padding(horizontal = 6.dp, vertical = 10.dp).size(34.dp).clip(CircleShape)
                            .background(c.secondaryContainer).clickable { menu = true },
                        contentAlignment = Alignment.Center,
                    ) { Text("$numero", style = MaterialTheme.typography.labelMedium, color = c.onSecondaryContainer) }
                    DropdownMenu(menu, { menu = false }) {
                        val r = mots.firstOrNull()?.reference ?: Reference(0, numero)
                        DropdownMenuItem({ Text("Écouter ce verset") }, { menu = false; ctx.reciter(r.sourate, numero, numero) })
                        DropdownMenuItem({ Text("Lire depuis ici") }, {
                            menu = false
                            ctx.reciter(r.sourate, numero, ctx.base.sourates[r.sourate - 1].nbVersets)
                        })
                        DropdownMenuItem({ Text("Copier") }, {
                            menu = false
                            val texte = mots.joinToString(" ") { it.forme } + (traduction?.let { "\n$it" } ?: "") + "\n(${r.sourate}:$numero)"
                            (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager)
                                .setPrimaryClip(ClipData.newPlainText("Verset ${r.sourate}:$numero", texte))
                            ctx.message("Verset copié")
                        })
                    }
                }
            }
        }
        if (traduction != null) {
            Text(traduction, style = MaterialTheme.typography.bodyMedium, color = c.onSurfaceVariant,
                modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 4.dp))
        }
        Spacer(Modifier.height(2.dp))
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun EnTeteCompact(numero: Int, nom: String, nbVersets: Int, lecture: EtatLecture?) {
    val ctx = LocalContexte.current
    Row(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background.copy(alpha = 0.96f))
            .padding(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding())
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).clickable { ctx.nav.ouvrir(Ecran.Sourates) }.padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("$numero. $nom", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Icon(Icons.Outlined.ExpandMore, "Choisir une sourate")
        }
        if (lecture == null) {
            IconButton(onClick = { ctx.reciter(numero, ctx.positionCoran.verset.coerceAtLeast(1), nbVersets) }) {
                Icon(Icons.Filled.PlayArrow, "Écouter depuis ici")
            }
        }
    }
}
