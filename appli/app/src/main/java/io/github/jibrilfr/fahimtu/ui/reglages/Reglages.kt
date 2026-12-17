package io.github.jibrilfr.fahimtu.ui.reglages

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Abc
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Feedback
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.SettingsBackupRestore
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material.icons.rounded.Transform
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Update
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jibrilfr.fahimtu.data.Palette
import io.github.jibrilfr.fahimtu.data.PhoneticStyle
import io.github.jibrilfr.fahimtu.data.ThemeMode
import io.github.jibrilfr.fahimtu.data.Translation
import io.github.jibrilfr.fahimtu.data.UpdateCheckResult
import io.github.jibrilfr.fahimtu.data.Versions
import io.github.jibrilfr.fahimtu.reminder.Reminder
import io.github.jibrilfr.fahimtu.ui.AppContext
import io.github.jibrilfr.fahimtu.ui.LocalAppContext
import io.github.jibrilfr.fahimtu.ui.Screen
import io.github.jibrilfr.fahimtu.ui.components.ArabicText
import io.github.jibrilfr.fahimtu.ui.components.ChoiceSheet
import io.github.jibrilfr.fahimtu.ui.components.LocalBottomPadding
import io.github.jibrilfr.fahimtu.ui.components.TileGroup
import io.github.jibrilfr.fahimtu.ui.components.TitleBar
import io.github.jibrilfr.fahimtu.ui.components.UpdateActions
import io.github.jibrilfr.fahimtu.ui.countLabel
import io.github.jibrilfr.fahimtu.ui.words.reportError
import java.io.IOException
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/** Les pages des Réglages, chacune ouverte depuis la liste (comme les réglages des Pixel). */
enum class SectionReglages(val titre: String) {
    APPRENTISSAGE("Mon apprentissage"),
    AFFICHAGE("Affichage et thème"),
    CORAN("Coran et sons"),
    DONNEES("Mes données"),
    A_PROPOS("À propos")
}

/** Les réglages qu'un autre écran peut montrer : la bonne page s'ouvre et la ligne clignote (voir [ouvrirReglage]). */
enum class Reglage(val section: SectionReglages) {
    OBJECTIF(SectionReglages.APPRENTISSAGE),
    RYTHME(SectionReglages.APPRENTISSAGE),
    PLURIELS(SectionReglages.APPRENTISSAGE),
    FORMES(SectionReglages.APPRENTISSAGE),
    ONGLET_ALPHABET(SectionReglages.APPRENTISSAGE),
    RAPPEL(SectionReglages.APPRENTISSAGE),
    PALETTE(SectionReglages.AFFICHAGE),
    MODE(SectionReglages.AFFICHAGE),
    TAILLE_ARABE(SectionReglages.AFFICHAGE),
    PHONETIQUE(SectionReglages.AFFICHAGE),
    NOMS_ONGLETS(SectionReglages.AFFICHAGE),
    FLOU(SectionReglages.AFFICHAGE),
    TRADUCTION(SectionReglages.CORAN),
    RECITATEUR(SectionReglages.CORAN)
}

/** Le réglage à montrer à la prochaine ouverture des Réglages. Lu une seule fois, puis oublié. */
private var reglageDemande: Reglage? = null

/** Ouvre les Réglages directement sur la page de [reglage], dont la ligne clignote quelques fois. */
fun AppContext.ouvrirReglage(reglage: Reglage) {
    reglageDemande = reglage
    nav.open(Screen.Settings)
}

/**
 * Réglages (cahier des charges, §11) : une liste de sections, chacune avec le résumé de ses réglages ;
 * toucher une section ouvre sa page, le retour ramène à la liste.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EcranReglages() {
    val ctx = LocalAppContext.current
    val r by ctx.settings.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val portee = rememberCoroutineScope()

    fun modifier(f: (io.github.jibrilfr.fahimtu.data.AppSettings) -> io.github.jibrilfr.fahimtu.data.AppSettings) = ctx.settings.update(f)

    // Ouvert par un autre écran sur un réglage précis : on ouvre sa page, puis sa ligne clignote.
    val demande = remember { reglageDemande.also { reglageDemande = null } }
    var section by rememberSaveable { mutableStateOf(demande?.section) }
    var clignote by remember { mutableStateOf<Reglage?>(null) }
    LaunchedEffect(demande) {
        if (demande == null) return@LaunchedEffect
        delay(350) // le temps que la page s'affiche
        repeat(3) {
            clignote = demande
            delay(450)
            clignote = null
            delay(300)
        }
    }
    // Ouvert directement sur une page (raccourci depuis un autre écran) : le retour ramène à cet écran,
    // pas à la liste des sections.
    val ouvertSurPage = rememberSaveable { demande != null }
    // Le retour du téléphone ramène d'abord d'une page à la liste. Pendant le geste, la page suit
    // (elle glisse un peu et pâlit), comme les autres écrans ; relâcher la ferme, annuler la remet.
    val retour = remember { Animatable(0f) }
    var depuisDroite by remember { mutableStateOf(false) }
    LaunchedEffect(section) { if (section != null) retour.snapTo(0f) }
    PredictiveBackHandler(enabled = section != null && !ouvertSurPage) { geste ->
        try {
            geste.collect { e ->
                depuisDroite = e.swipeEdge == BackEventCompat.EDGE_RIGHT
                retour.snapTo(e.progress)
            }
            // La page part depuis là où le geste l'a laissée (pas de saut en arrière).
            section = null
        } catch (annule: kotlin.coroutines.cancellation.CancellationException) {
            portee.launch { retour.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow)) }
            throw annule
        }
    }

    var dialogue by remember { mutableStateOf<String?>(null) }
    var sauvegardeAImporter by remember { mutableStateOf<SauvegardeLue?>(null) }

    // ---------------------------------------------------------------- export / import (fichier choisi par l'utilisateur)
    // Lire et écrire toute la progression prend du temps après quelques mois : hors du fil principal.
    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            portee.launch {
                try {
                    withContext(Dispatchers.IO) {
                        val texte = ctx.progress.exportJson(ctx.settings.toJson())
                        context.contentResolver.openOutputStream(uri)?.use { it.write(texte.toByteArray()) } ?: throw IOException()
                    }
                    ctx.showMessage("Progression exportée")
                } catch (_: Exception) {
                    ctx.showMessage("Le fichier n’a pas pu être enregistré. Réessaie, ou choisis un autre endroit.")
                }
            }
        }
    }
    // Le fichier est lu et vérifié avant toute question : un mauvais fichier est signalé tout de suite.
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            portee.launch {
                val lue = withContext(Dispatchers.IO) {
                    runCatching {
                        val texte =
                            context.contentResolver.openInputStream(uri)?.use { it.readBytes().decodeToString() } ?: throw IOException()
                        lireSauvegarde(texte)
                    }.getOrNull()
                }
                if (lue == null) {
                    ctx.showMessage("Ce fichier n’est pas une sauvegarde Fahimtu, ou il est abîmé. Ta progression n’a pas changé.")
                } else {
                    sauvegardeAImporter = lue
                }
            }
        }
    }

    // ---------------------------------------------------------------- rappel et notifications
    // Sans notifications, l'interrupteur ne doit pas paraître actif : on le vérifie à chaque retour sur l'écran.
    var permis by remember { mutableStateOf(Reminder.notificationsAllowed(context)) }
    // L'utilisateur a voulu le rappel, mais les notifications sont coupées : on l'active dès qu'elles reviennent.
    var enAttente by remember { mutableStateOf(false) }

    fun activerRappel() {
        enAttente = false
        modifier { it.copy(reminderEnabled = true, reminderOffered = true) }
        Reminder.schedule(context)
    }
    LifecycleResumeEffect(Unit) {
        permis = Reminder.notificationsAllowed(context)
        if (enAttente && permis) activerRappel()
        onPauseOrDispose {}
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        permis = Reminder.notificationsAllowed(context)
        if (ok && permis) activerRappel() else enAttente = true
    }

    fun basculerRappel(v: Boolean) {
        if (!v) {
            enAttente = false
            modifier { it.copy(reminderEnabled = false, reminderOffered = true) }
            Reminder.schedule(context)
            return
        }
        permis = Reminder.notificationsAllowed(context)
        when {
            permis -> activerRappel()

            // Android 13 et plus : on demande la permission ; un refus définitif répond « non » tout de suite.
            Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED ->
                permission.launch(Manifest.permission.POST_NOTIFICATIONS)

            // Notifications coupées dans les réglages du téléphone : seul l'utilisateur peut les rallumer.
            else -> enAttente = true
        }
    }
    val rappelVisible = r.reminderEnabled && permis
    // Une requête en base : seulement quand l'heure peut avoir changé, pas à chaque image.
    val heureRappel = remember(r.reminderFixedTime, rappelVisible) { Reminder.timeOfDay(context) }
    val texteHeure = "%d h %02d".format(heureRappel / 60, heureRappel % 60)
    val pctArabe = (r.arabicSize * 100).roundToInt()
    val flouPossible = Build.VERSION.SDK_INT >= 31

    Column(Modifier.fillMaxSize()) {
        TitleBar(section?.titre ?: "Réglages", onBack = { if (section != null && !ouvertSurPage) section = null else ctx.nav.close() })
        AnimatedContent(
            targetState = section,
            transitionSpec = {
                // Vers une page : elle arrive de la droite ; retour à la liste : de la gauche.
                // Après un geste retour parti du bord droit, la page continue vers la gauche, du côté du doigt.
                val versPage = targetState != null
                val s = if (!versPage && depuisDroite && retour.value > 0f) -1 else 1
                (slideInHorizontally(tween(260)) { if (versPage) it / 5 else -s * it / 5 } + fadeIn(tween(220))) togetherWith
                    (slideOutHorizontally(tween(200)) { if (versPage) -it / 5 else s * it / 5 } + fadeOut(tween(120)))
            },
            label = "section"
        ) { page ->
            Column(
                Modifier.fillMaxSize()
                    .graphicsLayer {
                        // Seule une page de section suit le geste retour (la liste reste en place).
                        val p = if (page != null) retour.value else 0f
                        if (p > 0f) {
                            translationX = (if (depuisDroite) -1f else 1f) * p * size.width / 8f
                            alpha = 1f - 0.4f * p
                        }
                    }
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp).padding(top = 8.dp, bottom = LocalBottomPadding.current + 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                when (page) {
                    // ------------------------------------------------------------ la liste des sections
                    null -> {
                        TileGroup {
                            val rappel = when {
                                !rappelVisible -> "sans rappel"
                                r.reminderFixedTime == null -> "rappel vers $texteHeure"
                                else -> "rappel à $texteHeure"
                            }
                            TileRow(
                                "Mon apprentissage",
                                "Objectif ${r.goal} % · ${countLabel(r.pace, "mot")} par jour · $rappel",
                                Icons.Rounded.School,
                                onClick = { section = SectionReglages.APPRENTISSAGE }
                            )
                            val theme = when (r.themeMode) {
                                ThemeMode.AUTO -> "thème auto"
                                ThemeMode.LIGHT -> "thème clair"
                                ThemeMode.DARK -> "thème sombre"
                            }
                            TileRow(
                                "Affichage et thème",
                                "${r.palette.label} · $theme · arabe à $pctArabe %",
                                Icons.Rounded.Palette,
                                onClick = { section = SectionReglages.AFFICHAGE }
                            )
                            TileRow(
                                "Coran et sons",
                                "${r.translation.label} · ${r.reciter.label}",
                                Icons.Rounded.AutoStories,
                                onClick = { section = SectionReglages.CORAN }
                            )
                            TileRow(
                                "Sons hors ligne",
                                "Alphabet, mots récités, récitation du Coran",
                                Icons.Rounded.CloudDownload,
                                onClick = { ctx.nav.open(Screen.Downloads) }
                            )
                        }
                        TileGroup {
                            TileRow(
                                "Mes données",
                                "Exporter ou importer ta progression",
                                Icons.Rounded.SettingsBackupRestore,
                                onClick = { section = SectionReglages.DONNEES }
                            )
                            TileRow(
                                "À propos",
                                "Version ${Versions.clean(ctx.app.updater.installedVersion)}, crédits et licences, signaler une erreur",
                                Icons.Rounded.Info,
                                onClick = { section = SectionReglages.A_PROPOS }
                            )
                        }
                    }

                    // ------------------------------------------------------------ ce qui change l'apprentissage
                    SectionReglages.APPRENTISSAGE -> {
                        TileGroup {
                            Montrable(Reglage.OBJECTIF, clignote) { enAvant ->
                                TileRow("Objectif", "Comprendre ${r.goal} % des mots du Coran", Icons.Rounded.Flag, highlighted = enAvant, below = {
                                    Choix(listOf("80 %", "90 %", "95 %"), listOf(80, 90, 95).indexOf(r.goal)) { i ->
                                        modifier { it.copy(goal = listOf(80, 90, 95)[i]) }
                                    }
                                })
                            }
                            val rythmes = listOf(5, 10, 15)
                            Montrable(Reglage.RYTHME, clignote) { enAvant ->
                                TileRow("Rythme", countLabel(r.pace, "nouveau mot", "nouveaux mots") + " par jour", Icons.Rounded.Speed, highlighted = enAvant, below = {
                                    Choix(listOf("5", "10", "15", "Autre…"), rythmes.indexOf(r.pace).let { if (it < 0) 3 else it }) { i ->
                                        if (i < 3) modifier { it.copy(pace = rythmes[i]) } else dialogue = "rythme"
                                    }
                                })
                            }
                        }
                        // Les deux options facultatives, à part : ce n'est pas une leçon, elles enrichissent les séances,
                        // les jeux et la fiche des mots.
                        Column {
                            Text(
                                "Aller plus loin",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(start = 20.dp, top = 8.dp).semantics { heading() }
                            )
                            Text(
                                "Ces formes s’ajoutent à tes séances, aux jeux et à la fiche des mots.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 2.dp, bottom = 8.dp)
                            )
                            TileGroup {
                                Montrable(Reglage.PLURIELS, clignote) { enAvant ->
                                    TileRow(
                                        "Les pluriels",
                                        "cœur → cœurs",
                                        Icons.Rounded.Layers,
                                        highlighted = enAvant,
                                        checked = r.pluralsModule,
                                        onCheckedChange = { v -> modifier { it.copy(pluralsModule = v) } }
                                    )
                                }
                                Montrable(Reglage.FORMES, clignote) { enAvant ->
                                    TileRow(
                                        "Les formes des verbes",
                                        "il a dit → il dit",
                                        Icons.Rounded.Transform,
                                        highlighted = enAvant,
                                        checked = r.formsModule,
                                        onCheckedChange = { v -> modifier { it.copy(formsModule = v) } }
                                    )
                                }
                            }
                        }
                        TileGroup {
                            // Décision du 16/12/2026 : ici plutôt que dans « Avancé », pour qu'un débutant le trouve.
                            Montrable(Reglage.ONGLET_ALPHABET, clignote) { enAvant ->
                                TileRow(
                                    "Onglet Alphabet",
                                    "Pour apprendre à lire l’arabe, lettre par lettre",
                                    Icons.Rounded.TextFields,
                                    highlighted = enAvant,
                                    checked = r.alphabetTab,
                                    onCheckedChange = { v -> modifier { it.copy(alphabetTab = v) } }
                                )
                            }
                            Montrable(Reglage.RAPPEL, clignote) { enAvant ->
                                TileRow(
                                    "Rappel quotidien",
                                    "Un par jour, jamais si ta séance est faite",
                                    Icons.Rounded.Notifications,
                                    highlighted = enAvant,
                                    checked = rappelVisible,
                                    onCheckedChange = { v -> basculerRappel(v) },
                                    below = if (!rappelVisible) {
                                        null
                                    } else {
                                        {
                                            // Automatique par défaut ; « Heure fixe » ouvre tout de suite le choix de l'heure.
                                            Choix(listOf("Auto", "Heure fixe"), if (r.reminderFixedTime == null) 0 else 1) { i ->
                                                if (i == 0) {
                                                    modifier { it.copy(reminderFixedTime = null) }
                                                    Reminder.schedule(context)
                                                } else {
                                                    dialogue = "heure"
                                                }
                                            }
                                        }
                                    }
                                )
                            }
                            if ((r.reminderEnabled || enAttente) && !permis) {
                                // Le bouton sous le texte, pas à côté : le titre tient sur une ligne.
                                TileRow(
                                    "Les notifications sont coupées",
                                    "Sans elles, le rappel ne peut pas sonner. Autorise-les dans les réglages du téléphone.",
                                    Icons.Rounded.NotificationsOff,
                                    iconColor = MaterialTheme.colorScheme.error,
                                    below = {
                                        TextButton(
                                            onClick = { Reminder.openNotificationSettings(context) },
                                            modifier = Modifier.padding(start = 56.dp, bottom = 6.dp)
                                        ) { Text("Ouvrir les réglages du téléphone") }
                                    }
                                )
                            }
                            if (rappelVisible) {
                                if (r.reminderFixedTime == null) {
                                    TileRow(
                                        "Vers $texteHeure",
                                        "Calculée d’après l’heure de tes séances (18 h au début)",
                                        Icons.Rounded.Schedule
                                    )
                                } else {
                                    TileRow(
                                        "À $texteHeure",
                                        "Touche pour changer l’heure",
                                        Icons.Rounded.Schedule,
                                        onClick = { dialogue = "heure" }
                                    )
                                }
                            }
                        }
                    }

                    // ------------------------------------------------------------ ce qu'on voit
                    SectionReglages.AFFICHAGE -> TileGroup {
                        Montrable(Reglage.PALETTE, clignote) { enAvant ->
                            TileRow(
                                "Palette",
                                r.palette.label,
                                Icons.Rounded.Palette,
                                highlighted = enAvant,
                                onClick = { dialogue = "palette" }
                            )
                        }
                        val explicationMode = when (r.themeMode) {
                            ThemeMode.AUTO -> "Auto : suit le réglage du téléphone"
                            ThemeMode.LIGHT -> "Toujours clair"
                            ThemeMode.DARK -> "Toujours sombre"
                        }
                        Montrable(Reglage.MODE, clignote) { enAvant ->
                            TileRow("Mode", explicationMode, Icons.Rounded.DarkMode, highlighted = enAvant, below = {
                                Choix(listOf("Auto", "Clair", "Sombre"), r.themeMode.ordinal) { i ->
                                    modifier { it.copy(themeMode = ThemeMode.entries[i]) }
                                }
                            })
                        }
                        Montrable(Reglage.TAILLE_ARABE, clignote) { enAvant ->
                            TileRow("Taille de l’arabe", "$pctArabe %", Icons.Rounded.Translate, highlighted = enAvant, below = {
                                Row(
                                    Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Slider(
                                        r.arabicSize,
                                        { v -> modifier { it.copy(arabicSize = (v * 20).roundToInt() / 20f) } },
                                        valueRange = 0.8f..1.6f,
                                        steps = 15,
                                        // TalkBack lirait la position sur la barre (« 25 % ») : on lui donne la vraie taille.
                                        modifier = Modifier.weight(1f).semantics { stateDescription = "$pctArabe %" }
                                    )
                                    Spacer(Modifier.size(12.dp))
                                    ArabicText("كِتَاب", size = 22f)
                                }
                            })
                        }
                        Montrable(Reglage.PHONETIQUE, clignote) { enAvant ->
                            TileRow(
                                "Phonétique",
                                "Avec la réponse, jamais quand tu dois deviner",
                                Icons.Rounded.Abc,
                                highlighted = enAvant,
                                checked = r.phonetics,
                                onCheckedChange = { v -> modifier { it.copy(phonetics = v) } },
                                below = if (!r.phonetics) {
                                    null
                                } else {
                                    {
                                        Choix(PhoneticStyle.entries.map { it.label }, r.phoneticStyle.ordinal) { i ->
                                            modifier { it.copy(phoneticStyle = PhoneticStyle.entries[i]) }
                                        }
                                        // Deux mots où les deux écritures diffèrent vraiment (« ou » / « u », « dj » / « ǧ »).
                                        Text(
                                            if (r.phoneticStyle ==
                                                PhoneticStyle.FRENCH
                                            ) {
                                                "Exemple : « rasoûl » (messager), « djanna » (paradis). Avec les sons du français."
                                            } else {
                                                "Exemple : « rasūl » (messager), « ǧanna » (paradis). L’écriture des spécialistes."
                                            },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 12.dp)
                                        )
                                    }
                                }
                            )
                        }
                        Montrable(Reglage.NOMS_ONGLETS, clignote) { enAvant ->
                            TileRow(
                                "Noms sous les icônes",
                                "Dans la barre du bas",
                                Icons.Rounded.Title,
                                highlighted = enAvant,
                                checked = r.tabLabels,
                                onCheckedChange = { v -> modifier { it.copy(tabLabels = v) } }
                            )
                        }
                        // Décision du 16/12/2026 au soir : l'effet de flou rejoint « Affichage et thème » (plus de groupe « Avancé »).
                        Montrable(Reglage.FLOU, clignote) { enAvant ->
                            TileRow(
                                "Effets de flou",
                                if (!flouPossible) "À partir d’Android 12" else "Coupés en économie d’énergie",
                                Icons.Rounded.BlurOn,
                                highlighted = enAvant,
                                // Avant Android 12, le flou n'existe pas : l'interrupteur ne doit pas paraître allumé.
                                checked = r.blur && flouPossible,
                                onCheckedChange = { v -> modifier { it.copy(blur = v) } },
                                switchEnabled = flouPossible
                            )
                        }
                    }

                    // ------------------------------------------------------------ tout ce qui touche au Coran et aux sons
                    SectionReglages.CORAN -> TileGroup {
                        Montrable(Reglage.TRADUCTION, clignote) { enAvant ->
                            TileRow(
                                "Traduction",
                                r.translation.label,
                                Icons.Rounded.AutoStories,
                                highlighted = enAvant,
                                onClick = { dialogue = "traduction" }
                            )
                        }
                        Montrable(Reglage.RECITATEUR, clignote) { enAvant ->
                            TileRow(
                                "Récitateur",
                                r.reciter.label,
                                Icons.Rounded.RecordVoiceOver,
                                highlighted = enAvant,
                                onClick = { dialogue = "recitateur" }
                            )
                        }
                        TileRow(
                            "Sons hors ligne",
                            "Alphabet, mots récités, récitation du Coran",
                            Icons.Rounded.CloudDownload,
                            onClick = { ctx.nav.open(Screen.Downloads) }
                        )
                    }

                    SectionReglages.DONNEES -> TileGroup {
                        TileRow("Exporter ma progression", "Dans un fichier, pour la garder ou changer de téléphone", Icons.Rounded.Upload, onClick = {
                            exporter.launch("fahimtu-progression-${LocalDate.now()}.json")
                        })
                        TileRow("Importer une progression", "Remplace la progression actuelle", Icons.Rounded.Download, onClick = {
                            importer.launch(arrayOf("application/json", "application/octet-stream", "text/plain"))
                        })
                    }

                    SectionReglages.A_PROPOS -> {
                        GroupeVersion()
                        TileGroup {
                            TileRow(
                                "Crédits et licences",
                                "Sources des textes et des sons, polices, code",
                                Icons.Rounded.Info,
                                onClick = { ctx.nav.open(Screen.About) }
                            )
                            TileRow(
                                "Signaler une erreur",
                                ctx.database.contact,
                                Icons.Rounded.Feedback,
                                onClick = { reportError(context, ctx.database.contact, null) }
                            )
                        }
                    }
                }
            }
        }
    }

    // ---------------------------------------------------------------- dialogues
    when (dialogue) {
        "traduction" -> ChoiceSheet(
            "Traduction du Coran",
            Translation.entries.map { it.label to descriptionTraduction(it) },
            r.translation.ordinal,
            { dialogue = null }
        ) { i -> modifier { it.copy(translation = Translation.entries[i]) } }

        "rythme" -> {
            var valeur by remember { mutableStateOf(r.pace.toFloat()) }
            val n = valeur.roundToInt()
            AlertDialog(
                onDismissRequest = { dialogue = null },
                title = { Text("Nouveaux mots par jour") },
                text = {
                    Column {
                        Text(countLabel(n, "mot"), style = MaterialTheme.typography.headlineSmall)
                        Slider(
                            valeur,
                            { valeur = it },
                            valueRange = 1f..40f,
                            steps = 38,
                            modifier = Modifier.semantics { stateDescription = countLabel(n, "mot") }
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        modifier { it.copy(pace = n) }
                        dialogue = null
                    }) { Text("OK") }
                },
                dismissButton = { TextButton(onClick = { dialogue = null }) { Text("Annuler") } }
            )
        }

        "recitateur" -> ChoiceSheet(
            "Récitateur",
            io.github.jibrilfr.fahimtu.audio.Reciter.entries.map { it.label to descriptionRecitateur(it) },
            r.reciter.ordinal,
            { dialogue = null }
        ) { i -> modifier { it.copy(reciter = io.github.jibrilfr.fahimtu.audio.Reciter.entries[i]) } }

        "palette" -> {
            val palettes = Palette.entries.filter { it != Palette.SYSTEM || Build.VERSION.SDK_INT >= 31 }
            ChoiceSheet(
                "Palette",
                palettes.map { it.label to null },
                palettes.indexOf(r.palette),
                { dialogue = null },
                dots = palettes.map { p ->
                    when (p) {
                        Palette.GOLD -> Color(0xFFD9B26A);
                        Palette.EMERALD -> Color(0xFF1F8A62);
                        Palette.SYSTEM -> null
                    }
                }
            ) { i -> modifier { it.copy(palette = palettes[i]) } }
        }

        "heure" -> {
            val h = remember { Reminder.timeOfDay(context) }
            val etat = rememberTimePickerState(h / 60, h % 60, is24Hour = true)
            var clavier by remember { mutableStateOf(false) }
            AlertDialog(
                onDismissRequest = { dialogue = null },
                title = { Text("Heure du rappel") },
                text = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (clavier) TimeInput(etat) else TimePicker(etat)
                        TextButton(onClick = { clavier = !clavier }) {
                            Text(if (clavier) "Choisir sur le cadran" else "Taper l’heure au clavier")
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        modifier { it.copy(reminderFixedTime = etat.hour * 60 + etat.minute) }
                        Reminder.schedule(context)
                        dialogue = null
                    }) { Text("OK") }
                },
                dismissButton = { TextButton(onClick = { dialogue = null }) { Text("Annuler") } }
            )
        }
    }

    sauvegardeAImporter?.let { s ->
        val motsActuels = remember { ctx.progress.cards.value.values.count { it.seen } }
        AlertDialog(
            onDismissRequest = { sauvegardeAImporter = null },
            title = { Text("Remplacer ta progression ?") },
            text = { Text(texteImport(s, motsActuels)) },
            confirmButton = {
                TextButton(onClick = {
                    sauvegardeAImporter = null
                    portee.launch {
                        try {
                            val reglagesDuFichier = withContext(Dispatchers.IO) { ctx.progress.importJson(s.texte) }
                            reglagesDuFichier?.let { ctx.settings.loadJson(it) }
                            withContext(Dispatchers.IO) { Reminder.schedule(context) }
                            ctx.showMessage("Progression importée")
                        } catch (_: Exception) {
                            // L'import se fait d'un bloc : en cas d'échec, rien n'a été remplacé.
                            ctx.showMessage("Ce fichier n’est pas une sauvegarde Fahimtu, ou il est abîmé. Ta progression n’a pas changé.")
                        }
                    }
                }) { Text("Remplacer") }
            },
            dismissButton = { TextButton(onClick = { sauvegardeAImporter = null }) { Text("Annuler") } }
        )
    }
}

/**
 * La version installée et la vérification des mises à jour (décision du 17/12/2026) : l'interrupteur de la
 * vérification quotidienne et « Vérifier maintenant », avec une réponse claire. La version de test ne cherche
 * jamais les mises à jour de l'appli officielle (ni bouton, ni téléchargement) : elle se met à jour à la main.
 */
@Composable
private fun GroupeVersion() {
    val ctx = LocalAppContext.current
    val r by ctx.settings.settings.collectAsStateWithLifecycle()
    val maj = ctx.app.updater
    val portee = rememberCoroutineScope()
    var resultat by remember { mutableStateOf<UpdateCheckResult?>(null) }
    var enCours by remember { mutableStateOf(false) }
    if (maj.isDevBuild) {
        TileGroup {
            TileRow(
                "Version ${Versions.clean(maj.installedVersion)}",
                "Version de test : elle se met à jour à la main.",
                Icons.Rounded.NewReleases
            )
        }
        return
    }
    TileGroup {
        TileRow(
            "Version ${Versions.clean(maj.installedVersion)}",
            null,
            Icons.Rounded.NewReleases,
            below = {
                TextButton(
                    enabled = !enCours,
                    onClick = {
                        enCours = true
                        portee.launch {
                            resultat = maj.check()
                            enCours = false
                        }
                    },
                    modifier = Modifier.padding(start = 56.dp)
                ) { Text(if (enCours) "Vérification…" else "Vérifier maintenant") }
                val reponse = resultat
                if (!enCours && reponse != null) {
                    Column(Modifier.fillMaxWidth().padding(start = 68.dp, end = 16.dp, bottom = 10.dp)) {
                        Text(
                            when (reponse) {
                                UpdateCheckResult.UpToDate -> "Tu as la dernière version."
                                is UpdateCheckResult.Available -> "Nouvelle version ${reponse.newVersion.version} disponible."
                                UpdateCheckResult.Offline -> "Impossible de vérifier : pas de connexion."
                                UpdateCheckResult.Unavailable -> "Impossible de vérifier : GitHub ne répond pas. Réessaie plus tard."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (reponse is UpdateCheckResult.Available) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                        // Télécharger, puis installer : le même bouton que la carte de l'Accueil.
                        if (reponse is UpdateCheckResult.Available) {
                            UpdateActions(reponse.newVersion, Modifier.offset(x = (-12).dp))
                        }
                    }
                } else {
                    Spacer(Modifier.size(4.dp))
                }
            }
        )
        TileRow(
            "Vérifier les mises à jour",
            "Une fois par jour, l’appli demande à GitHub s’il existe une nouvelle version. Rien d’autre n’est envoyé.",
            Icons.Rounded.Update,
            checked = r.checkForUpdates,
            onCheckedChange = { v -> ctx.settings.update { it.copy(checkForUpdates = v) } }
        )
    }
}

/**
 * Une ligne qu'un autre écran peut montrer (voir [ouvrirReglage]) : quand elle clignote, la page défile
 * jusqu'à elle. [contenu] reçoit « en avant ou non », à passer à la ligne.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Montrable(reglage: Reglage, clignote: Reglage?, contenu: @Composable (Boolean) -> Unit) {
    val demande = remember { BringIntoViewRequester() }
    val enAvant = clignote == reglage
    LaunchedEffect(enAvant) { if (enAvant) demande.bringIntoView() }
    Box(Modifier.bringIntoViewRequester(demande)) { contenu(enAvant) }
}

/** Une sauvegarde lue et vérifiée, prête à importer, avec de quoi la résumer. */
internal class SauvegardeLue(val texte: String, val motsVus: Int, val exporteLe: Long?)

/**
 * Lit et vérifie une sauvegarde, sans rien changer : le format, puis chaque élément que l'import lira.
 * Lève une exception si le fichier n'est pas une sauvegarde Fahimtu complète et lisible.
 */
internal fun lireSauvegarde(texte: String): SauvegardeLue {
    val racine = JSONObject(texte)
    require(racine.optString("format") == "fahimtu-progression")

    fun JSONObject.nombreOuRien(cle: String) {
        if (has(cle) && !isNull(cle)) getDouble(cle)
    }

    fun JSONArray?.objets(): List<JSONObject> = if (this == null) emptyList() else (0 until length()).map { getJSONObject(it) }
    var motsVus = 0
    racine.optJSONArray("cartes").objets().forEach { o ->
        o.getInt("mot_id")
        listOf("stabilite", "difficulte", "echeance", "dernier_jour", "vu_le", "garde_le").forEach { o.nombreOuRien(it) }
        val vu = (o.has("vu_le") && !o.isNull("vu_le")) || o.optBoolean("connu")
        if (vu) motsVus++
    }
    racine.optJSONArray("reponses").objets().forEach { o ->
        o.getLong("moment")
        o.getLong("jour")
        o.getInt("mot_id")
        o.getInt("note")
    }
    racine.optJSONArray("seances").objets().forEach { o ->
        o.getLong("debut")
        o.getLong("jour")
    }
    racine.optJSONArray("jours_actifs")?.let { a -> for (i in 0 until a.length()) a.getLong(i) }
    racine.optJSONArray("lecons")?.let { a -> for (i in 0 until a.length()) a.getString(i) }
    val exporteLe = if (racine.has("exporte_le") && !racine.isNull("exporte_le")) racine.getLong("exporte_le") else null
    return SauvegardeLue(texte, motsVus, exporteLe)
}

/** « La sauvegarde du 12 décembre 2026 contient 340 mots déjà vus ; tu en as 120 en ce moment… » */
private fun texteImport(s: SauvegardeLue, motsActuels: Int): String {
    val date = s.exporteLe?.let {
        val jour = Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate()
        val mois = jour.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.FRENCH))
        " du ${if (jour.dayOfMonth == 1) "1er" else jour.dayOfMonth.toString()} $mois"
    } ?: ""
    val contenu = if (s.motsVus == 0) {
        "ne contient encore aucun mot vu"
    } else {
        "contient ${countLabel(s.motsVus, "mot déjà vu", "mots déjà vus")}"
    }
    val actuels = if (motsActuels == 0) "tu n’en as encore aucun" else "tu en as $motsActuels en ce moment"
    return "La sauvegarde$date $contenu ; $actuels. Elle remplacera ta progression actuelle : " +
        "pense à l’exporter d’abord si tu veux la garder."
}

/** Une ligne par traduction, pour choisir sans connaître les noms. */
private fun descriptionTraduction(t: Translation): String? = when (t) {
    Translation.HAMIDULLAH -> "La plus connue, en français classique"
    Translation.MAACH -> "Récente, en français simple"
    Translation.MONTADA -> "Récente, en français courant"
    Translation.MUKHTASAR -> "Explique le sens de chaque verset, plus long à lire"
}

/**
 * Un choix parmi quelques options, en boutons collés. Avec une grande police, les options s'empilent
 * (bouton radio par ligne) au lieu d'être coupées (« Automatiq »).
 */
@Composable
private fun Choix(options: List<String>, choisi: Int, choisir: (Int) -> Unit) {
    val grandePolice = LocalDensity.current.fontScale >= 1.3f
    if (grandePolice && options.any { it.length > 5 }) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(bottom = 8.dp).selectableGroup()) {
            options.forEachIndexed { i, o ->
                Row(
                    Modifier.fillMaxWidth()
                        .selectable(selected = choisi == i, role = Role.RadioButton, onClick = { choisir(i) })
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(selected = choisi == i, onClick = null)
                    Spacer(Modifier.size(12.dp))
                    Text(o, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
        return
    }
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 12.dp)) {
        options.forEachIndexed { i, o ->
            SegmentedButton(choisi == i, { choisir(i) }, SegmentedButtonDefaults.itemShape(i, options.size)) {
                Text(o, maxLines = 2, textAlign = TextAlign.Center)
            }
        }
    }
}
