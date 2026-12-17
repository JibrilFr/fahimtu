package io.github.jibrilfr.fahimtu.ui.jeux

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jibrilfr.fahimtu.data.Category
import io.github.jibrilfr.fahimtu.ui.LocalAppContext
import io.github.jibrilfr.fahimtu.ui.Screen
import io.github.jibrilfr.fahimtu.ui.SessionType
import io.github.jibrilfr.fahimtu.ui.components.ChoiceList
import io.github.jibrilfr.fahimtu.ui.components.LocalBottomPadding
import io.github.jibrilfr.fahimtu.ui.components.ScreenTitle
import io.github.jibrilfr.fahimtu.ui.countLabel
import io.github.jibrilfr.fahimtu.ui.reglages.ouvrirReglage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

fun TypeJeu.icone(): ImageVector = when (this) {
    TypeJeu.CARTES -> Icons.Rounded.Style
    TypeJeu.QUIZ -> Icons.Rounded.Quiz
    TypeJeu.PAIRES -> Icons.Rounded.SwapHoriz
    TypeJeu.SPRINT -> Icons.Rounded.Bolt
    TypeJeu.CONTEXTE -> Icons.Rounded.AutoStories
    TypeJeu.RACINES -> Icons.Rounded.AccountTree
    TypeJeu.ECOUTE -> Icons.Rounded.Headphones
    TypeJeu.PLURIELS -> Icons.Rounded.Layers
    TypeJeu.FORMES -> Icons.Rounded.Extension
}

/** Pourquoi un jeu ne se lance pas, et ce que fait sa tuile au toucher. */
private sealed interface Blocage {
    val raison: String

    /** Il manque quelque chose à télécharger ou à activer : la tuile y mène. */
    data class AFaire(override val raison: String, val action: () -> Unit) : Blocage

    /** Il manque des mots : la tuile le redit et propose « Tous les mots ». */
    data class Mots(override val raison: String) : Blocage
}

/**
 * Onglet Jeux (cahier des charges, §8 et §16) : le titre « Choisis un jeu », la puce « Avec : Mes mots ▾ » qui ouvre
 * le panneau des choix (mots, filtre, nombre de questions), puis une tuile par jeu.
 */
@Composable
fun EcranJeux() {
    val ctx = LocalAppContext.current
    val context = LocalContext.current
    val cartes by ctx.progress.cards.collectAsStateWithLifecycle()
    val reglages by ctx.settings.settings.collectAsStateWithLifecycle()
    // Suit les téléchargements : la tuile Écoute se débloque dès que le pack son est installé.
    val revisionSons by ctx.downloads.diskVersion.collectAsStateWithLifecycle()
    var source by rememberSaveable { mutableStateOf("mes") }
    var nombre by rememberSaveable { mutableStateOf(10) }
    var panneau by rememberSaveable { mutableStateOf(false) }
    val mots = remember(source, cartes) { SourceMots.mots(source, ctx.database, cartes) }
    val themes = remember(ctx.database) { ctx.database.words.mapNotNull { it.theme }.distinct().sorted() }
    val audio = remember(revisionSons) { ctx.isWordAudioAvailable() }
    // Les jeux qui manquent de mots jouables (racine, pluriel, son…), calculés hors du fil principal.
    val manques by produceState<Map<TypeJeu, String>>(emptyMap(), mots, audio) {
        value = withContext(Dispatchers.IO) {
            TypeJeu.entries.mapNotNull { jeu ->
                Jeux.manque(jeu, mots, ctx.database) { id -> audio && ctx.player.wordFile(id).exists() }?.let { jeu to it }
            }.toMap()
        }
    }
    val tousSansFiltre = SourceMots.base(source) == "tous" && SourceMots.filtre(source) == null

    fun blocage(jeu: TypeJeu): Blocage? = when {
        jeu == TypeJeu.ECOUTE && !audio -> Blocage.AFaire("Télécharge le pack son « Mots » : touche ici") { ctx.openSoundDownloads("mots") }

        jeu == TypeJeu.PLURIELS && !reglages.pluralsModule ->
            Blocage.AFaire("Active le module Pluriels dans les Réglages : touche ici") {
                ctx.ouvrirReglage(io.github.jibrilfr.fahimtu.ui.reglages.Reglage.PLURIELS)
            }

        jeu == TypeJeu.FORMES && !reglages.formsModule ->
            Blocage.AFaire("Active le module Formes des verbes dans les Réglages : touche ici") {
                ctx.ouvrirReglage(io.github.jibrilfr.fahimtu.ui.reglages.Reglage.FORMES)
            }

        mots.size < MOTS_MINIMUM -> Blocage.Mots("Il te faut au moins $MOTS_MINIMUM mots")

        else -> manques[jeu]?.let { Blocage.Mots(it) }
    }

    // Les jeux disponibles d'abord, puis ceux qui ne le sont pas.
    val jeux = TypeJeu.entries.map { it to blocage(it) }.sortedBy { it.second != null }
    val etatListe = androidx.compose.foundation.lazy.rememberLazyListState()
    io.github.jibrilfr.fahimtu.ui.ScrollToTopEffect { etatListe.animateScrollToItem(0) }

    LazyColumn(
        state = etatListe,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 16.dp,
            bottom = LocalBottomPadding.current
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { ScreenTitle("Choisis un jeu", Modifier.padding(start = 4.dp)) }
        item { PuceSource(source, nombre, mots.size) { panneau = true } }
        if (mots.size < MOTS_MINIMUM) item { PasAssezDeMots(source, mots.size) { source = it } }
        // Deux tuiles par rangée, de même hauteur.
        items(jeux.chunked(2)) { rangee ->
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                rangee.forEach { (jeu, b) ->
                    val taille = if (jeu == TypeJeu.PAIRES) nombre else 0
                    val record = if (jeu == TypeJeu.SPRINT || jeu == TypeJeu.PAIRES) Jeux.record(context, jeu, taille) else null
                    Tuile(jeu, nombre, b, record, Modifier.weight(1f)) {
                        when (b) {
                            null -> ctx.nav.open(Screen.Game(jeu, source, nombre))

                            is Blocage.AFaire -> b.action()

                            is Blocage.Mots ->
                                if (tousSansFiltre) {
                                    ctx.showMessage(b.raison)
                                } else {
                                    ctx.showMessage("${b.raison} parmi ces mots", "Tous les mots") { source = "tous" }
                                }
                        }
                    }
                }
                if (rangee.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }

    if (panneau) {
        PanneauSource(
            source,
            nombre,
            themes,
            choisirSource = { source = it },
            choisirNombre = { nombre = it },
            fermer = { panneau = false }
        )
    }
}

/** Durée indicative d'une partie. */
private fun TypeJeu.duree(nombre: Int): String {
    val facteur = if (nombre >= 20) 2 else 1
    return when (this) {
        TypeJeu.SPRINT -> "1 min"
        TypeJeu.PAIRES -> "~$facteur min"
        TypeJeu.CARTES, TypeJeu.CONTEXTE -> "~${3 * facteur} min"
        else -> "~${2 * facteur} min"
    }
}

/** La puce « Avec : Mes mots ▾ » : ce qu'on a choisi, en clair, sur des lignes qui peuvent passer à la ligne. */
@Composable
private fun PuceSource(source: String, nombreQuestions: Int, nombreMots: Int, ouvrir: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Row(
        Modifier.clip(RoundedCornerShape(20.dp)).background(c.secondaryContainer)
            .clickable(onClickLabel = "Changer les mots du jeu", onClick = ouvrir)
            .padding(start = 16.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f, fill = false)) {
            Text("Avec : " + SourceMots.libelle(source), style = MaterialTheme.typography.titleSmall, color = c.onSecondaryContainer)
            Text(
                "${countLabel(nombreMots, "mot")} · ${countLabel(nombreQuestions, "question")}",
                style = MaterialTheme.typography.bodySmall,
                color = c.onSecondaryContainer
            )
        }
        Spacer(Modifier.width(4.dp))
        Icon(Icons.Rounded.ArrowDropDown, null, tint = c.onSecondaryContainer)
    }
}

/** Le panneau de la puce : avec quels mots (expliqués), le nombre de questions, puis un filtre en option. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun PanneauSource(
    source: String,
    nombre: Int,
    themes: List<String>,
    choisirSource: (String) -> Unit,
    choisirNombre: (Int) -> Unit,
    fermer: () -> Unit
) {
    val filtre = SourceMots.filtre(source)

    fun avecFiltre(f: String?) = SourceMots.base(source) + (f?.let { "|$it" } ?: "")
    ModalBottomSheet(onDismissRequest = fermer) {
        LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp)) {
            item {
                Text(
                    "Avec quels mots ?",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(start = 4.dp, bottom = 16.dp)
                )
                val bases = SourceMots.BASES
                val choisi = bases.indexOfFirst { it.first == SourceMots.base(source) }.coerceAtLeast(0)
                ChoiceList(bases.map { it.second to it.third }, choisi, onSelect = { i ->
                    choisirSource(bases[i].first + (filtre?.let { "|$it" } ?: ""))
                })
            }
            item {
                TitrePanneau("Nombre de questions")
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    listOf(10, 20).forEachIndexed { i, n ->
                        SegmentedButton(nombre == n, { choisirNombre(n) }, SegmentedButtonDefaults.itemShape(i, 2), Modifier.weight(1f)) {
                            Text("$n questions")
                        }
                    }
                }
                Text(
                    "Le Sprint dure toujours 1 minute.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp, top = 6.dp)
                )
            }
            item {
                TitrePanneau("Filtrer (si tu veux)")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = filtre == null, onClick = { choisirSource(avecFiltre(null)) }, label = { Text("Aucun filtre") })
                }
            }

            fun section(titre: String, explication: String?, cles: List<String>) {
                item {
                    TitrePanneau(titre, petit = true)
                    if (explication != null) {
                        Text(
                            explication,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
                        )
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        cles.forEach { k ->
                            FilterChip(
                                selected = k == filtre,
                                onClick = { choisirSource(avecFiltre(k)) },
                                label = { Text(SourceMots.libelleCourt(k)) }
                            )
                        }
                    }
                }
            }
            section(
                "Les mots les plus fréquents",
                "Les mots qui, à eux seuls, font 80 %, 90 % ou 95 % du texte du Coran",
                listOf("p80", "p90", "p95")
            )
            section("Par nature", null, Category.entries.map { "c:${it.storedName}" })
            section("Par thème", null, themes.map { "t:$it" })
            item {
                Button(onClick = fermer, modifier = Modifier.fillMaxWidth().padding(top = 20.dp).heightIn(min = 52.dp)) {
                    Text("C’est bon")
                }
            }
        }
    }
}

@Composable
private fun TitrePanneau(texte: String, petit: Boolean = false) {
    Text(
        texte,
        style = if (petit) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = if (petit) 12.dp else 20.dp, bottom = 6.dp, start = 4.dp)
    )
}

/** Pas assez de mots : on dit pourquoi, et on propose quoi faire (boutons l'un sous l'autre, en pleine largeur). */
@Composable
private fun PasAssezDeMots(source: String, n: Int, changer: (String) -> Unit) {
    val ctx = LocalAppContext.current
    val base = SourceMots.base(source)
    val filtre = SourceMots.filtre(source)
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(MaterialTheme.colorScheme.secondaryContainer).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            when {
                base == "mes" && filtre == null -> "Tu n’as pas encore vu assez de mots pour jouer (il en faut $MOTS_MINIMUM)."
                base == "garde" && filtre == null -> "Tu as gardé ${countLabel(n, "mot")} : il en faut au moins $MOTS_MINIMUM pour jouer."
                else -> "Seulement ${countLabel(n, "mot")} avec ce choix : il en faut au moins $MOTS_MINIMUM."
            },
            color = MaterialTheme.colorScheme.onSecondaryContainer
        )
        if (base == "mes" && filtre == null) {
            Button(onClick = { ctx.nav.open(Screen.Session(SessionType.ALL)) }, Modifier.fillMaxWidth()) { Text("Faire une séance") }
        }
        if (base != "tous") {
            OutlinedButton(onClick = { changer("tous" + (filtre?.let { "|$it" } ?: "")) }, Modifier.fillMaxWidth()) {
                Text("Jouer avec tous les mots")
            }
        } else if (filtre != null) {
            OutlinedButton(onClick = { changer("tous") }, Modifier.fillMaxWidth()) { Text("Jouer avec tous les mots, sans filtre") }
        }
    }
}

/**
 * La tuile d'un jeu. Disponible : pleine, en couleur. Indisponible : nettement grisée (sans fond, contour, cadenas),
 * avec sa raison bien lisible (couleur « onSurfaceVariant », pas de transparence : contraste ≥ 4,5:1).
 */
@Composable
private fun Tuile(jeu: TypeJeu, nombre: Int, blocage: Blocage?, record: Int?, modifier: Modifier = Modifier, toucher: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val dispo = blocage == null
    val forme = RoundedCornerShape(28.dp)
    Column(
        modifier.fillMaxHeight().heightIn(min = 150.dp).clip(forme)
            .then(if (dispo) Modifier.background(c.surfaceContainerHigh) else Modifier.border(1.dp, c.outline, forme))
            .clickable(role = Role.Button, onClickLabel = if (dispo) "Jouer" else null, onClick = toucher)
            .semantics { if (!dispo) stateDescription = "Indisponible" }
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(
                    if (dispo) c.primaryContainer else c.surfaceContainerHighest
                ),
                contentAlignment = Alignment.Center
            ) { Icon(jeu.icone(), null, tint = if (dispo) c.onPrimaryContainer else c.onSurfaceVariant) }
            if (!dispo) {
                Spacer(Modifier.weight(1f))
                Icon(Icons.Rounded.Lock, null, tint = c.onSurfaceVariant, modifier = Modifier.size(18.dp))
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(jeu.titre, style = MaterialTheme.typography.titleMedium, color = if (dispo) c.onSurface else c.onSurfaceVariant)
        if (blocage == null) {
            Text(jeu.description, style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
            Text(jeu.duree(nombre), style = MaterialTheme.typography.labelSmall, color = c.primary, modifier = Modifier.padding(top = 4.dp))
        } else {
            Text(blocage.raison, style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
        }
        if (record != null) {
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.EmojiEvents, null, Modifier.size(16.dp), tint = c.primary)
                Spacer(Modifier.width(4.dp))
                Text(
                    "Record : " + Jeux.formaterRecord(jeu, record),
                    style = MaterialTheme.typography.labelMedium,
                    color = c.primary,
                    textAlign = TextAlign.Start
                )
            }
        }
    }
}
