package io.github.jibrilfr.fahimtu.ui.coran

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jibrilfr.fahimtu.audio.Reciter
import io.github.jibrilfr.fahimtu.ui.LocalAppContext
import io.github.jibrilfr.fahimtu.ui.components.ArabicText
import io.github.jibrilfr.fahimtu.ui.countLabel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Les sourates téléchargées, gardées en mémoire par récitateur et par état du disque (`revision` des téléchargements) :
 * revenir sur la liste les montre tout de suite, sans attendre une nouvelle lecture du dossier.
 */
private object SouratesTelechargees {
    private var cle: Pair<Reciter, Int>? = null
    private var derniere: Pair<Reciter, Set<Int>>? = null

    /** Ce qu'on sait déjà (même un peu ancien) pour ce récitateur ; null si rien. */
    fun connues(r: Reciter): Set<Int>? = derniere?.takeIf { it.first == r }?.second

    fun aJour(r: Reciter, revision: Int): Boolean = cle == (r to revision)

    fun noter(r: Reciter, revision: Int, sourates: Set<Int>) {
        cle = r to revision
        derniere = r to sourates
    }
}

/**
 * L'onglet Coran quand aucune sourate n'est ouverte : les 114 sourates, recherche, % compris pour chacune,
 * dernière lue.
 */
@Composable
fun EcranSourates() {
    val ctx = LocalAppContext.current
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    val cartes by ctx.progress.cards.collectAsStateWithLifecycle()
    var requete by rememberSaveable { mutableStateOf("") }
    var rechercheActive by remember { mutableStateOf(false) }
    // La vraie position de lecture : elle ne change qu'après avoir lu un peu (pas en ouvrant une sourate par erreur).
    val lue = PositionLecture.de(context).position
    val actuelle = lue?.surah
    val index = remember(ctx.database) { ctx.database.surahs.map { RechercheSourates.indexer(it) } }
    val sourates = remember(requete, index) { RechercheSourates.chercher(index, requete) }
    // Le % de chaque sourate se calcule hors du fil principal (la première ouverture gelait l'écran).
    val pourcentages by produceState<Map<Int, Int>?>(null, cartes) {
        value = withContext(Dispatchers.Default) {
            ctx.database.surahs.associate { s ->
                s.number to pourcentageCompris(ctx.database.lemmasBySurah[s.number], cartes)
            }
        }
    }
    // Tant qu'aucun mot n'est appris, tout serait à 0 % : on ne montre pas le chiffre.
    val montrerPourcentages = pourcentages?.values?.any { it > 0 } == true
    // La liste s'ouvre tout en haut : le titre, puis « Reprendre » (qui rouvre la sourate en cours).
    val etat = rememberLazyListState()
    // Chaque recherche (ou recherche vidée) remonte la liste en haut.
    var premiereRecherche by remember { mutableStateOf(true) }
    LaunchedEffect(requete) {
        if (premiereRecherche) {
            premiereRecherche = false
            return@LaunchedEffect
        }
        etat.scrollToItem(0)
    }
    // Toucher l'onglet Coran quand on y est déjà : retour en haut de la liste.
    io.github.jibrilfr.fahimtu.ui.ScrollToTopEffect { etat.animateScrollToItem(0) }
    // On ferme le clavier dès qu'on fait défiler la liste.
    LaunchedEffect(etat.isScrollInProgress) { if (etat.isScrollInProgress) focus.clearFocus() }
    // Les sourates déjà téléchargées pour le récitateur choisi (récitation hors ligne).
    val revision by ctx.downloads.diskVersion.collectAsStateWithLifecycle()
    val reglages by ctx.settings.settings.collectAsStateWithLifecycle()
    val recitateur = reglages.reciter
    // Lu une fois puis gardé en mémoire : l'icône « téléchargée » est là dès l'affichage, sans retard.
    val telechargees by produceState(SouratesTelechargees.connues(recitateur) ?: emptySet(), revision, recitateur) {
        SouratesTelechargees.connues(recitateur)?.let { value = it }
        if (SouratesTelechargees.aJour(recitateur, revision)) return@produceState
        val lues = withContext(Dispatchers.IO) {
            // Une seule lecture du dossier, bien plus rapide que de tester chaque verset.
            ctx.downloads.surahsOnDevice(recitateur, ctx.database.surahs.map { it.number to it.verseCount }).keys
        }
        SouratesTelechargees.noter(recitateur, revision, lues)
        value = lues
    }
    // Le champ de recherche se fait plus fin quand on descend dans la liste, et reprend sa taille dès qu'on remonte un peu.
    val densite = LocalDensity.current
    val compacteVoulue = remember { mutableStateOf(false) }
    val sensDuDefilement = remember(densite) {
        val seuil = with(densite) { 12.dp.toPx() }
        object : NestedScrollConnection {
            private var cumul = 0f

            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val dy = available.y
                if (dy == 0f) return Offset.Zero
                // On compte le chemin parcouru dans le même sens : un petit tremblement du doigt ne change rien.
                if ((dy < 0f) != (cumul < 0f)) cumul = 0f
                cumul += dy
                if (cumul < -seuil) {
                    compacteVoulue.value = true
                } else if (cumul > seuil) {
                    compacteVoulue.value = false
                }
                return Offset.Zero
            }
        }
    }

    // Où se trouve, dans la liste, la place réservée au champ de recherche (0 = collé en haut).
    fun positionRecherche(): Int {
        val infos = etat.layoutInfo
        val place = infos.visibleItemsInfo.firstOrNull { it.key == CLE_RECHERCHE } ?: return 0
        return (place.offset - infos.viewportStartOffset).coerceAtLeast(0)
    }
    val colle by remember { derivedStateOf { etat.canScrollBackward && positionRecherche() == 0 } }
    val compacite by animateFloatAsState(
        if (colle && compacteVoulue.value && !rechercheActive) 1f else 0f,
        tween(220),
        label = "compacite"
    )
    val ombre by animateFloatAsState(if (colle) 1f else 0f, tween(150), label = "ombre")
    val fond = MaterialTheme.colorScheme.background
    Box(Modifier.fillMaxSize().statusBarsPadding().nestedScroll(sensDuDefilement)) {
        // Le champ de recherche, posé au-dessus de la liste : il suit sa place réservée dans la liste, puis reste collé
        // en haut quand elle passe au-dessus. Son fond masque les tuiles qui défilent dessous.
        Column(Modifier.zIndex(1f).fillMaxWidth().offset { IntOffset(0, positionRecherche()) }) {
            Box(Modifier.fillMaxWidth().background(fond).padding(horizontal = 16.dp, vertical = MARGE_CHAMP)) {
                ChampRecherche(
                    requete,
                    { requete = it },
                    compacite,
                    Modifier.onFocusChanged { rechercheActive = it.isFocused }
                )
            }
            // Un léger dégradé sous le champ collé, pour que les tuiles ne soient pas coupées net.
            Box(
                Modifier.fillMaxWidth().height(12.dp).graphicsLayer { alpha = ombre }
                    .background(Brush.verticalGradient(listOf(fond, fond.copy(alpha = 0f))))
            )
        }
        LazyColumn(
            state = etat,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                // Le bas de la liste reste visible au-dessus de la barre de lecture et des onglets.
                bottom = io.github.jibrilfr.fahimtu.ui.components.LocalBottomPadding.current
            )
        ) {
            // L'onglet Coran s'ouvre ici : le titre, puis « Reprendre » là où on s'était arrêté (caché pendant la
            // recherche). Les deux défilent avec la liste : on ne les voit en grand que tout en haut de la page.
            item(key = "titre") {
                io.github.jibrilfr.fahimtu.ui.components.ScreenTitle("Coran", Modifier.padding(start = 4.dp, top = 12.dp))
            }
            item(key = "reprendre") {
                AnimatedVisibility(!rechercheActive && requete.isBlank()) {
                    ctx.database.surahs.getOrNull((lue?.surah ?: 1) - 1)?.let { s ->
                        CarteReprendre(
                            s.name,
                            lue?.verse ?: 0,
                            dejaLue = lue != null,
                            lire = { v -> ctx.openSurah(s.number, v) },
                            ecouter = { v -> ctx.reprendreEnEcoutant(s.number, v, s.verseCount) }
                        )
                    }
                }
            }
            // La place du champ de recherche (dessiné par-dessus, voir plus haut).
            item(key = CLE_RECHERCHE) { Spacer(Modifier.fillMaxWidth().height(HAUTEUR_CHAMP + MARGE_CHAMP * 2)) }
            // Ce que veulent dire le % et la petite icône des sourates téléchargées. La ligne est toujours là, vide
            // au besoin, pour que la liste ne saute pas quand les % (ou la liste des téléchargements) arrivent.
            val legendeTelechargees = telechargees.isNotEmpty()
            item(key = "explication") {
                if ((montrerPourcentages || legendeTelechargees) && requete.isBlank()) {
                    Column(Modifier.padding(start = 4.dp, bottom = 8.dp)) {
                        if (montrerPourcentages) {
                            Text(
                                "Le % montre la part des mots de chaque sourate que tu comprends déjà.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (legendeTelechargees) {
                            Row(
                                Modifier.padding(top = if (montrerPourcentages) 4.dp else 0.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.DownloadDone, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    "Récitation téléchargée : elle s’écoute sans connexion.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
            if (sourates.isEmpty()) {
                item(key = "vide") {
                    Text(
                        "Aucune sourate ne correspond à « ${requete.trim()} ». Essaie son numéro (de 1 à 114) ou son sens en français.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 24.dp)
                    )
                }
            }
            itemsIndexed(sourates, key = { _, s -> s.number }) { i, s ->
                val pct = pourcentages?.get(s.number) ?: 0
                // Tuiles espacées, comme les réglages du Pixel : grands coins aux deux bouts de la liste.
                val haut = if (i == 0) 24.dp else 6.dp
                val bas = if (i == sourates.lastIndex) 24.dp else 6.dp
                val enCours = s.number == actuelle
                // TalkBack lit la tuile en une seule phrase : « Sourate 2, Al-Baqara, La Vache, 286 versets, tu comprends 12 % ».
                val description = listOfNotNull(
                    "Sourate ${s.number}",
                    s.name,
                    s.meaning,
                    countLabel(s.verseCount, "verset"),
                    "tu comprends $pct %".takeIf { montrerPourcentages },
                    "récitation téléchargée".takeIf { s.number in telechargees },
                    "dernière lue".takeIf { enCours }
                ).joinToString(", ")
                val ouvrir = { ctx.openSurah(s.number, if (enCours) lue?.verse ?: 0 else 0) }
                Row(
                    Modifier.fillMaxWidth().padding(bottom = io.github.jibrilfr.fahimtu.ui.components.TILE_SPACING)
                        .clip(RoundedCornerShape(haut, haut, bas, bas))
                        .background(
                            if (enCours) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f) else MaterialTheme.colorScheme.surfaceContainer
                        )
                        .clearAndSetSemantics {
                            contentDescription = description
                            role = Role.Button
                            onClick("Ouvrir la sourate") {
                                ouvrir()
                                true
                            }
                        }
                        // La sourate en cours se rouvre là où on en était.
                        .clickable { ouvrir() }
                        // Mêmes marges intérieures que les autres tuiles de l'appli (réglages, groupes).
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "${s.number}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        // Le nom arabe est sur la ligne du nom français, posé sur la même ligne de base (avant, il était
                        // centré sur toute la tuile, donc plus bas que le nom français).
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Row(Modifier.weight(1f).alignByBaseline(), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    s.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.weight(1f, fill = false),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (s.number in
                                    telechargees
                                ) {
                                    Icon(
                                        Icons.Rounded.DownloadDone,
                                        "Récitation téléchargée",
                                        Modifier.padding(start = 6.dp).size(16.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            s.arabicName?.let {
                                ArabicText(
                                    it,
                                    size = 20f,
                                    lineHeightFactor = 1.25f,
                                    modifier = Modifier.padding(start = 10.dp).alignByBaseline()
                                )
                            }
                        }
                        Text(
                            listOfNotNull(s.meaning, countLabel(s.verseCount, "verset"), "dernière lue".takeIf { enCours }).joinToString(
                                " · "
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (montrerPourcentages) {
                        Column(Modifier.padding(start = 12.dp), horizontalAlignment = Alignment.End) {
                            Text("$pct %", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            LinearProgressIndicator(
                                progress = { pct / 100f },
                                modifier = Modifier.width(48.dp).padding(top = 4.dp),
                                strokeCap = StrokeCap.Round,
                                gapSize = 0.dp,
                                drawStopIndicator = {}
                            )
                        }
                    }
                }
            }
        }
    }
}

/** La clé, dans la liste, de la place réservée au champ de recherche. */
private const val CLE_RECHERCHE = "recherche"

/** La hauteur normale du champ de recherche, et sa hauteur quand il se fait fin (liste défilée vers le bas). */
private val HAUTEUR_CHAMP = 56.dp
private val HAUTEUR_CHAMP_COMPACT = 44.dp

/** L'espace au-dessus et au-dessous du champ de recherche. */
private val MARGE_CHAMP = 8.dp

/** La carte en haut de la liste : reprendre la lecture là où on s'était arrêté, en lisant ou en écoutant. */
@Composable
private fun CarteReprendre(nom: String, verset: Int, dejaLue: Boolean, lire: (Int) -> Unit, ecouter: (Int) -> Unit) {
    val c = MaterialTheme.colorScheme
    // Deux façons de reprendre au même endroit : lire, ou écouter la récitation à partir de ce verset.
    Column(
        Modifier.fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(24.dp))
            .background(c.primary)
            .padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 10.dp)
    ) {
        Text(
            if (dejaLue) "Reprendre" else "Commencer par",
            style = MaterialTheme.typography.labelLarge,
            color = c.onPrimary
        )
        Text(
            nom + if (verset > 0) " · verset $verset" else "",
            style = MaterialTheme.typography.titleMedium,
            color = c.onPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { lire(verset) },
                colors = ButtonDefaults.buttonColors(containerColor = c.onPrimary, contentColor = c.primary),
                contentPadding = ButtonDefaults.ButtonWithIconContentPadding
            ) {
                Icon(Icons.AutoMirrored.Rounded.MenuBook, null, Modifier.size(ButtonDefaults.IconSize))
                Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                Text("Lire")
            }
            OutlinedButton(
                onClick = { ecouter(verset) },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = c.onPrimary),
                border = BorderStroke(1.dp, c.onPrimary.copy(alpha = 0.6f)),
                contentPadding = ButtonDefaults.ButtonWithIconContentPadding
            ) {
                Icon(Icons.Rounded.PlayArrow, null, Modifier.size(ButtonDefaults.IconSize))
                Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                Text("Écouter")
            }
        }
    }
}

/**
 * Le champ de recherche des sourates, en pilule. [compacite] va de 0 (taille normale) à 1 (plus fin : moins haut,
 * texte et icônes un peu plus petits), pour laisser plus de place à la liste quand on la fait défiler.
 */
@Composable
private fun ChampRecherche(requete: String, changer: (String) -> Unit, compacite: Float, modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    val focus = LocalFocusManager.current
    val normal = MaterialTheme.typography.bodyLarge
    val petit = MaterialTheme.typography.bodyMedium
    val style = normal.copy(
        fontSize = lerp(normal.fontSize, petit.fontSize, compacite),
        lineHeight = lerp(normal.lineHeight, petit.lineHeight, compacite),
        color = c.onSurface
    )
    val icone = lerp(24.dp, 20.dp, compacite)
    BasicTextField(
        requete, changer,
        modifier.fillMaxWidth().height(lerp(HAUTEUR_CHAMP, HAUTEUR_CHAMP_COMPACT, compacite)),
        textStyle = style,
        singleLine = true,
        cursorBrush = SolidColor(c.primary),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
        decorationBox = { champ ->
            Row(
                Modifier.fillMaxSize().clip(CircleShape).background(c.surfaceContainerHigh)
                    .padding(start = lerp(16.dp, 14.dp, compacite), end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Search, null, Modifier.size(icone), tint = c.onSurfaceVariant)
                Spacer(Modifier.width(lerp(12.dp, 10.dp, compacite)))
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (requete.isEmpty()) {
                        Text(
                            "Nom, sens ou numéro",
                            style = style,
                            color = c.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    champ()
                }
                if (requete.isNotEmpty()) {
                    IconButton(onClick = { changer("") }) {
                        Icon(Icons.Rounded.Close, "Effacer la recherche", Modifier.size(icone), tint = c.onSurfaceVariant)
                    }
                }
            }
        }
    )
}
