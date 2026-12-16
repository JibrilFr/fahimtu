package io.github.jibrilfr.fahimtu.ui.reglages

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Feedback
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material.icons.rounded.Translate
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jibrilfr.fahimtu.donnees.Mode
import io.github.jibrilfr.fahimtu.donnees.Palette
import io.github.jibrilfr.fahimtu.donnees.StylePhonetique
import io.github.jibrilfr.fahimtu.donnees.Traduction
import io.github.jibrilfr.fahimtu.rappel.Rappel
import io.github.jibrilfr.fahimtu.ui.Ecran
import io.github.jibrilfr.fahimtu.ui.LocalContexte
import io.github.jibrilfr.fahimtu.ui.composants.Groupe
import io.github.jibrilfr.fahimtu.ui.composants.LocalMargeBas
import io.github.jibrilfr.fahimtu.ui.composants.PanneauChoix
import io.github.jibrilfr.fahimtu.ui.composants.TexteArabe
import io.github.jibrilfr.fahimtu.ui.mots.BarreTitre
import io.github.jibrilfr.fahimtu.ui.mots.signalerErreur
import io.github.jibrilfr.fahimtu.ui.nombre
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.time.LocalDate
import kotlin.math.roundToInt

/** Réglages (cahier des charges, §11), en groupes arrondis. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EcranReglages() {
    val ctx = LocalContexte.current
    val r by ctx.reglages.reglages.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val portee = rememberCoroutineScope()
    fun modifier(f: (io.github.jibrilfr.fahimtu.donnees.Reglages) -> io.github.jibrilfr.fahimtu.donnees.Reglages) = ctx.reglages.modifier(f)

    var dialogue by remember { mutableStateOf<String?>(null) }
    var fichierAImporter by remember { mutableStateOf<Uri?>(null) }

    // ---------------------------------------------------------------- export / import (fichier choisi par l'utilisateur)
    // Lire et écrire toute la progression prend du temps après quelques mois : hors du fil principal.
    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) portee.launch {
            try {
                withContext(Dispatchers.IO) {
                    val texte = ctx.progression.exporter(ctx.reglages.enJson())
                    context.contentResolver.openOutputStream(uri)?.use { it.write(texte.toByteArray()) } ?: throw IOException()
                }
                ctx.message("Progression exportée")
            } catch (_: Exception) {
                ctx.message("Le fichier n'a pas pu être enregistré. Réessaie, ou choisis un autre endroit.")
            }
        }
    }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> fichierAImporter = uri }

    // ---------------------------------------------------------------- rappel et notifications
    // Sans notifications, l'interrupteur ne doit pas paraître actif : on le vérifie à chaque retour sur l'écran.
    var permis by remember { mutableStateOf(Rappel.notificationsPermises(context)) }
    // L'utilisateur a voulu le rappel, mais les notifications sont coupées : on l'active dès qu'elles reviennent.
    var enAttente by remember { mutableStateOf(false) }
    fun activerRappel() {
        enAttente = false
        modifier { it.copy(rappelActif = true, rappelPropose = true) }
        Rappel.programmer(context)
    }
    LifecycleResumeEffect(Unit) {
        permis = Rappel.notificationsPermises(context)
        if (enAttente && permis) activerRappel()
        onPauseOrDispose {}
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        permis = Rappel.notificationsPermises(context)
        if (ok && permis) activerRappel() else enAttente = true
    }
    fun basculerRappel(v: Boolean) {
        if (!v) {
            enAttente = false
            modifier { it.copy(rappelActif = false, rappelPropose = true) }
            Rappel.programmer(context)
            return
        }
        permis = Rappel.notificationsPermises(context)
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
    val rappelVisible = r.rappelActif && permis

    Column(Modifier.fillMaxSize()) {
        BarreTitre("Réglages") { ctx.nav.fermer() }
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = LocalMargeBas.current + 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // 1. Ce qui change l'apprentissage, rappel et onglet Alphabet compris.
            Groupe(titre = "Mon apprentissage") {
                Ligne("Objectif", "Comprendre ${r.objectif} % des mots du Coran", Icons.Rounded.Flag, dessous = {
                    Choix(listOf("80 %", "90 %", "95 %"), listOf(80, 90, 95).indexOf(r.objectif)) { i ->
                        modifier { it.copy(objectif = listOf(80, 90, 95)[i]) }
                    }
                })
                val rythmes = listOf(5, 10, 15)
                Ligne("Rythme", nombre(r.rythme, "nouveau mot", "nouveaux mots") + " par jour", Icons.Rounded.Speed, dessous = {
                    Choix(listOf("5", "10", "15", "Autre…"), rythmes.indexOf(r.rythme).let { if (it < 0) 3 else it }) { i ->
                        if (i < 3) modifier { it.copy(rythme = rythmes[i]) } else dialogue = "rythme"
                    }
                })
                Ligne("Les pluriels", "Reconnaître les pluriels (cœur → cœurs)", Icons.Rounded.Extension,
                    interrupteur = r.modulePluriels, surInterrupteur = { v -> modifier { it.copy(modulePluriels = v) } })
                Ligne("Les formes des verbes", "Reconnaître les formes (dire → ils disent)", Icons.Rounded.Extension,
                    interrupteur = r.moduleFormes, surInterrupteur = { v -> modifier { it.copy(moduleFormes = v) } })
                // Décision du 16/12/2026 : ici plutôt que dans « Avancé », pour qu'un débutant le trouve.
                Ligne("Onglet Alphabet", "Pour apprendre à lire l'arabe, lettre par lettre", Icons.Rounded.TextFields,
                    interrupteur = r.ongletAlphabet, surInterrupteur = { v -> modifier { it.copy(ongletAlphabet = v) } })
                Ligne("Rappel quotidien", "Un par jour, jamais si ta séance est faite", Icons.Rounded.Notifications,
                    interrupteur = rappelVisible, surInterrupteur = { v -> basculerRappel(v) }, dessous = if (!rappelVisible) null else {
                    {
                        // Automatique par défaut ; « Heure fixe » ouvre tout de suite le choix de l'heure.
                        Choix(listOf("Auto", "Heure fixe"), if (r.rappelHeureFixe == null) 0 else 1) { i ->
                            if (i == 0) {
                                modifier { it.copy(rappelHeureFixe = null) }
                                Rappel.programmer(context)
                            } else {
                                dialogue = "heure"
                            }
                        }
                    }
                })
                if ((r.rappelActif || enAttente) && !permis) {
                    Ligne(
                        "Les notifications sont coupées",
                        "Sans elles, le rappel ne peut pas sonner. Autorise-les dans les réglages du téléphone.",
                        Icons.Rounded.NotificationsOff,
                        couleurIcone = MaterialTheme.colorScheme.error,
                    ) {
                        TextButton(onClick = { Rappel.ouvrirReglages(context) }) { Text("Ouvrir les réglages") }
                    }
                }
                if (rappelVisible) {
                    // Une requête en base : seulement quand l'heure peut avoir changé, pas à chaque image.
                    val h = remember(r.rappelHeureFixe) { Rappel.heure(context) }
                    val heure = "%d h %02d".format(h / 60, h % 60)
                    if (r.rappelHeureFixe == null) {
                        Ligne("Vers $heure", "Calculée d'après l'heure de tes séances (18 h au début)", Icons.Rounded.Schedule)
                    } else {
                        Ligne("À $heure", "Touche pour changer l'heure", Icons.Rounded.Schedule, onClick = { dialogue = "heure" })
                    }
                }
            }

            // 2. Ce qu'on voit.
            Groupe(titre = "Affichage") {
                Ligne("Palette", r.palette.libelle, Icons.Rounded.Palette, onClick = { dialogue = "palette" })
                val explicationMode = when (r.mode) {
                    Mode.AUTO -> "Auto : suit le réglage du téléphone"
                    Mode.CLAIR -> "Toujours clair"
                    Mode.SOMBRE -> "Toujours sombre"
                }
                Ligne("Mode", explicationMode, Icons.Rounded.DarkMode, dessous = {
                    Choix(listOf("Auto", "Clair", "Sombre"), r.mode.ordinal) { i -> modifier { it.copy(mode = Mode.entries[i]) } }
                })
                val pctArabe = (r.tailleArabe * 100).roundToInt()
                Ligne("Taille de l'arabe", "$pctArabe %", Icons.Rounded.Translate, dessous = {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Slider(
                            r.tailleArabe, { v -> modifier { it.copy(tailleArabe = (v * 20).roundToInt() / 20f) } },
                            valueRange = 0.8f..1.6f, steps = 15,
                            // TalkBack lirait la position sur la barre (« 25 % ») : on lui donne la vraie taille.
                            modifier = Modifier.weight(1f).semantics { stateDescription = "$pctArabe %" },
                        )
                        Spacer(Modifier.size(12.dp))
                        TexteArabe("كِتَاب", taille = 22f)
                    }
                })
                Ligne("Phonétique", "Avec la réponse, jamais quand tu dois deviner", Icons.Rounded.Abc,
                    interrupteur = r.phonetique, surInterrupteur = { v -> modifier { it.copy(phonetique = v) } },
                    dessous = if (!r.phonetique) null else {
                    {
                        Choix(StylePhonetique.entries.map { it.libelle }, r.stylePhonetique.ordinal) { i ->
                            modifier { it.copy(stylePhonetique = StylePhonetique.entries[i]) }
                        }
                        // Deux mots où les deux écritures diffèrent vraiment (« ou » / « u », « dj » / « ǧ »).
                        Text(
                            if (r.stylePhonetique == StylePhonetique.FRANCAISE) "Exemple : « rasoûl » (messager), « djanna » (paradis). Avec les sons du français."
                            else "Exemple : « rasūl » (messager), « ǧanna » (paradis). L'écriture des spécialistes.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 12.dp),
                        )
                    }
                })
                Ligne("Noms sous les icônes", "Dans la barre du bas", Icons.Rounded.Title,
                    interrupteur = r.nomsOnglets, surInterrupteur = { v -> modifier { it.copy(nomsOnglets = v) } })
            }

            // 3. Tout ce qui touche au Coran et aux sons, au même endroit.
            Groupe(titre = "Coran et sons") {
                Ligne("Traduction", r.traduction.libelle, Icons.Rounded.AutoStories, onClick = { dialogue = "traduction" })
                Ligne("Récitateur", r.recitateur.libelle, Icons.Rounded.RecordVoiceOver, onClick = { dialogue = "recitateur" })
                Ligne("Sons hors ligne", "Alphabet, mots récités, récitation du Coran", Icons.Rounded.CloudDownload,
                    onClick = { ctx.nav.ouvrir(Ecran.Telechargements) })
            }

            Groupe(titre = "Mes données") {
                Ligne("Exporter ma progression", "Dans un fichier, pour la garder ou changer de téléphone", Icons.Rounded.Upload, onClick = {
                    exporter.launch("fahimtu-progression-${LocalDate.now()}.json")
                })
                Ligne("Importer une progression", "Remplace la progression actuelle", Icons.Rounded.Download, onClick = {
                    importer.launch(arrayOf("application/json", "application/octet-stream", "text/plain"))
                })
            }

            Groupe(titre = "À propos") {
                Ligne("Crédits et licences", "Sources des textes et des sons, polices, code", Icons.Rounded.Info, onClick = { ctx.nav.ouvrir(Ecran.APropos) })
                Ligne("Signaler une erreur", ctx.base.contact, Icons.Rounded.Feedback, onClick = { signalerErreur(context, ctx.base.contact, null) })
            }

            // Ce qu'on ne change presque jamais, en dernier.
            Groupe(titre = "Avancé") {
                val flouPossible = Build.VERSION.SDK_INT >= 31
                Ligne(
                    "Effets de flou",
                    if (!flouPossible) "À partir d'Android 12" else "Coupés en économie d'énergie",
                    Icons.Rounded.BlurOn,
                    // Avant Android 12, le flou n'existe pas : l'interrupteur ne doit pas paraître allumé.
                    interrupteur = r.flou && flouPossible, surInterrupteur = { v -> modifier { it.copy(flou = v) } },
                    interrupteurActif = flouPossible,
                )
            }
        }
    }

    // ---------------------------------------------------------------- dialogues
    when (dialogue) {
        "traduction" -> PanneauChoix(
            "Traduction du Coran", Traduction.entries.map { it.libelle to descriptionTraduction(it) }, r.traduction.ordinal, { dialogue = null },
        ) { i -> modifier { it.copy(traduction = Traduction.entries[i]) } }
        "rythme" -> {
            var valeur by remember { mutableStateOf(r.rythme.toFloat()) }
            val n = valeur.roundToInt()
            AlertDialog(
                onDismissRequest = { dialogue = null },
                title = { Text("Nouveaux mots par jour") },
                text = {
                    Column {
                        Text(nombre(n, "mot"), style = MaterialTheme.typography.headlineSmall)
                        Slider(valeur, { valeur = it }, valueRange = 1f..40f, steps = 38,
                            modifier = Modifier.semantics { stateDescription = nombre(n, "mot") })
                    }
                },
                confirmButton = {
                    TextButton(onClick = { modifier { it.copy(rythme = n) }; dialogue = null }) { Text("OK") }
                },
                dismissButton = { TextButton(onClick = { dialogue = null }) { Text("Annuler") } },
            )
        }
        "recitateur" -> PanneauChoix(
            "Récitateur",
            io.github.jibrilfr.fahimtu.audio.Recitateur.entries.map { it.libelle to descriptionRecitateur(it) },
            r.recitateur.ordinal, { dialogue = null },
        ) { i -> modifier { it.copy(recitateur = io.github.jibrilfr.fahimtu.audio.Recitateur.entries[i]) } }
        "palette" -> {
            val palettes = Palette.entries.filter { it != Palette.TELEPHONE || Build.VERSION.SDK_INT >= 31 }
            PanneauChoix("Palette", palettes.map { it.libelle to null }, palettes.indexOf(r.palette), { dialogue = null },
                pastilles = palettes.map { p -> when (p) { Palette.OR -> Color(0xFFD9B26A); Palette.EMERAUDE -> Color(0xFF1F8A62); Palette.TELEPHONE -> null } },
            ) { i -> modifier { it.copy(palette = palettes[i]) } }
        }
        "heure" -> {
            val h = remember { Rappel.heure(context) }
            val etat = rememberTimePickerState(h / 60, h % 60, is24Hour = true)
            var clavier by remember { mutableStateOf(false) }
            AlertDialog(
                onDismissRequest = { dialogue = null },
                title = { Text("Heure du rappel") },
                text = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (clavier) TimeInput(etat) else TimePicker(etat)
                        TextButton(onClick = { clavier = !clavier }) { Text(if (clavier) "Choisir sur le cadran" else "Taper l'heure au clavier") }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        modifier { it.copy(rappelHeureFixe = etat.hour * 60 + etat.minute) }
                        Rappel.programmer(context); dialogue = null
                    }) { Text("OK") }
                },
                dismissButton = { TextButton(onClick = { dialogue = null }) { Text("Annuler") } },
            )
        }
    }

    fichierAImporter?.let { uri ->
        AlertDialog(
            onDismissRequest = { fichierAImporter = null },
            title = { Text("Remplacer ta progression ?") },
            text = { Text("Ta progression actuelle sera remplacée par celle du fichier. Pense à l'exporter d'abord si tu veux la garder.") },
            confirmButton = {
                TextButton(onClick = {
                    fichierAImporter = null
                    portee.launch {
                        try {
                            val reglagesDuFichier = withContext(Dispatchers.IO) {
                                val texte = context.contentResolver.openInputStream(uri)?.use { it.readBytes().decodeToString() } ?: throw IOException()
                                ctx.progression.importer(texte)
                            }
                            reglagesDuFichier?.let { ctx.reglages.depuisJson(it) }
                            withContext(Dispatchers.IO) { Rappel.programmer(context) }
                            ctx.message("Progression importée")
                        } catch (_: Exception) {
                            // L'import se fait d'un bloc : en cas d'échec, rien n'a été remplacé.
                            ctx.message("Ce fichier n'est pas une sauvegarde Fahimtu, ou il est abîmé. Ta progression n'a pas changé.")
                        }
                    }
                }) { Text("Remplacer") }
            },
            dismissButton = { TextButton(onClick = { fichierAImporter = null }) { Text("Annuler") } },
        )
    }
}

/** Une ligne par traduction, pour choisir sans connaître les noms. */
private fun descriptionTraduction(t: Traduction): String? = when (t) {
    Traduction.HAMIDULLAH -> "La plus connue, en français classique"
    Traduction.MAACH -> "Récente, en français simple"
    Traduction.MONTADA -> "Récente, en français courant"
    Traduction.MUKHTASAR -> "Explique le sens de chaque verset, plus long à lire"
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
                    verticalAlignment = Alignment.CenterVertically,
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
