package io.github.jibrilfr.fahimtu.ui.coran

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jibrilfr.fahimtu.ui.LocalContexte
import io.github.jibrilfr.fahimtu.ui.composants.TexteArabe
import io.github.jibrilfr.fahimtu.ui.mots.BarreTitre
import io.github.jibrilfr.fahimtu.ui.nombre
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Les 114 sourates : recherche, % compris pour chacune, dernière lue. */
@Composable
fun EcranSourates(enOnglet: Boolean = false) {
    val ctx = LocalContexte.current
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    val cartes by ctx.progression.cartes.collectAsStateWithLifecycle()
    var requete by rememberSaveable { mutableStateOf("") }
    var rechercheActive by remember { mutableStateOf(false) }
    // La vraie position de lecture : elle ne change qu'après avoir lu un peu (pas en ouvrant une sourate par erreur).
    val lue = PositionLecture.de(context).position
    val actuelle = lue?.sourate
    val index = remember(ctx.base) { ctx.base.sourates.map { RechercheSourates.indexer(it) } }
    val sourates = remember(requete, index) { RechercheSourates.chercher(index, requete) }
    // Le % de chaque sourate se calcule hors du fil principal (la première ouverture gelait l'écran).
    val pourcentages by produceState<Map<Int, Int>?>(null, cartes) {
        value = withContext(Dispatchers.Default) {
            ctx.base.sourates.associate { s ->
                s.numero to pourcentageCompris(ctx.base.lemmesParSourate[s.numero], cartes)
            }
        }
    }
    // Tant qu'aucun mot n'est appris, tout serait à 0 % : on ne montre pas le chiffre.
    val montrerPourcentages = pourcentages?.values?.any { it > 0 } == true
    val etat = rememberLazyListState(((actuelle ?: 1) - 3).coerceAtLeast(0))
    // Chaque recherche remonte la liste en haut ; une recherche vidée ramène à la sourate en cours.
    var premiereRecherche by remember { mutableStateOf(true) }
    LaunchedEffect(requete) {
        if (premiereRecherche) { premiereRecherche = false; return@LaunchedEffect }
        etat.scrollToItem(if (requete.isBlank()) ((actuelle ?: 1) - 3).coerceAtLeast(0) else 0)
    }
    // Toucher l'onglet Coran quand on y est déjà : retour en haut de la liste.
    if (enOnglet) io.github.jibrilfr.fahimtu.ui.AuRetourEnHaut { etat.animateScrollToItem(0) }
    // On ferme le clavier dès qu'on fait défiler la liste.
    LaunchedEffect(etat.isScrollInProgress) { if (etat.isScrollInProgress) focus.clearFocus() }
    // Les sourates déjà téléchargées pour le récitateur choisi (récitation hors ligne).
    val revision by ctx.telechargements.revision.collectAsStateWithLifecycle()
    val reglages by ctx.reglages.reglages.collectAsStateWithLifecycle()
    val recitateur = reglages.recitateur
    val telechargees by produceState(emptySet<Int>(), revision, recitateur) {
        value = withContext(Dispatchers.IO) {
            ctx.base.sourates.filter { ctx.telechargements.sourateTelechargee(recitateur, it.numero, it.nbVersets) }.map { it.numero }.toSet()
        }
    }
    Column(Modifier.fillMaxSize()) {
        if (enOnglet) {
            // L'onglet Coran s'ouvre ici : le titre, puis « Reprendre » là où on s'était arrêté (caché pendant la recherche).
            Column(Modifier.statusBarsPadding().padding(start = 16.dp, end = 16.dp, top = 12.dp)) {
                io.github.jibrilfr.fahimtu.ui.composants.TitreEcran("Coran", Modifier.padding(start = 4.dp))
                AnimatedVisibility(!rechercheActive) {
                    val s = ctx.base.sourates.getOrNull((lue?.sourate ?: 1) - 1)
                    if (s != null) {
                        Row(
                            Modifier.fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(24.dp))
                                .background(MaterialTheme.colorScheme.primary)
                                .clickable { ctx.ouvrirSourate(s.numero, lue?.verset ?: 0) }
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(if (lue != null) "Reprendre" else "Commencer par", style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimary)
                                Text(
                                    s.nom + if (lue != null && lue.verset > 0) ", verset ${lue.verset}" else "",
                                    style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimary,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = MaterialTheme.colorScheme.onPrimary)
                        }
                    }
                }
                Spacer(Modifier.size(10.dp))
            }
        } else {
            BarreTitre("Sourates") { ctx.nav.fermer() }
        }
        TextField(
            requete, { requete = it },
            Modifier.fillMaxWidth().padding(horizontal = 16.dp).onFocusChanged { rechercheActive = it.isFocused },
            placeholder = { Text("Nom, sens ou numéro") }, leadingIcon = { Icon(Icons.Rounded.Search, null) },
            trailingIcon = if (requete.isNotEmpty()) ({
                IconButton(onClick = { requete = "" }) { Icon(Icons.Rounded.Close, "Effacer la recherche") }
            }) else null,
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
            shape = CircleShape,
            colors = TextFieldDefaults.colors(
                focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            ),
        )
        LazyColumn(
            state = etat,
            contentPadding = PaddingValues(
                start = 16.dp, end = 16.dp, top = 12.dp,
                // Le bas de la liste reste visible au-dessus de la barre de lecture et des onglets.
                bottom = if (enOnglet) io.github.jibrilfr.fahimtu.ui.composants.LocalMargeBas.current else 16.dp,
            ),
        ) {
            if (montrerPourcentages && requete.isBlank()) {
                item(key = "explication") {
                    Text(
                        "Le % montre la part des mots de chaque sourate que tu comprends déjà.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
                    )
                }
            }
            if (sourates.isEmpty()) {
                item(key = "vide") {
                    Text(
                        "Aucune sourate ne correspond à « ${requete.trim()} ». Essaie son numéro (de 1 à 114) ou son sens en français.",
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 24.dp),
                    )
                }
            }
            itemsIndexed(sourates, key = { _, s -> s.numero }) { i, s ->
                val pct = pourcentages?.get(s.numero) ?: 0
                // Tuiles espacées, comme les réglages du Pixel : grands coins aux deux bouts de la liste.
                val haut = if (i == 0) 24.dp else 6.dp
                val bas = if (i == sourates.lastIndex) 24.dp else 6.dp
                val enCours = s.numero == actuelle
                // TalkBack lit la tuile en une seule phrase : « Sourate 2, Al-Baqara, La Vache, 286 versets, tu comprends 12 % ».
                val description = listOfNotNull(
                    "Sourate ${s.numero}", s.nom, s.sens, nombre(s.nbVersets, "verset"),
                    "tu comprends $pct %".takeIf { montrerPourcentages },
                    "récitation téléchargée".takeIf { s.numero in telechargees },
                    "dernière lue".takeIf { enCours },
                ).joinToString(", ")
                val ouvrir = { ctx.ouvrirSourate(s.numero, if (enCours) lue?.verset ?: 0 else 0) }
                Row(
                    Modifier.fillMaxWidth().padding(bottom = io.github.jibrilfr.fahimtu.ui.composants.ESPACE_TUILES)
                        .clip(RoundedCornerShape(haut, haut, bas, bas))
                        .background(if (enCours) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f) else MaterialTheme.colorScheme.surfaceContainer)
                        .clearAndSetSemantics {
                            contentDescription = description
                            role = Role.Button
                            onClick("Ouvrir la sourate") { ouvrir(); true }
                        }
                        // La sourate en cours se rouvre là où on en était.
                        .clickable { ouvrir() }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer), contentAlignment = Alignment.Center) {
                        Text("${s.numero}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSecondaryContainer)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(s.nom, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f, fill = false),
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (s.numero in telechargees) Icon(Icons.Rounded.DownloadDone, "Récitation téléchargée", Modifier.padding(start = 6.dp).size(16.dp),
                                tint = MaterialTheme.colorScheme.primary)
                        }
                        Text(
                            listOfNotNull(s.sens, nombre(s.nbVersets, "verset"), "dernière lue".takeIf { enCours }).joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                    }
                    s.nomArabe?.let { TexteArabe(it, taille = 20f, interligne = 1.25f, modifier = Modifier.padding(horizontal = 10.dp)) }
                    if (montrerPourcentages) {
                        Column(horizontalAlignment = Alignment.End) {
                            Text("$pct %", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            LinearProgressIndicator(
                                progress = { pct / 100f }, modifier = Modifier.width(48.dp).padding(top = 4.dp),
                                strokeCap = StrokeCap.Round, gapSize = 0.dp, drawStopIndicator = {},
                            )
                        }
                    }
                }
            }
        }
    }
}
