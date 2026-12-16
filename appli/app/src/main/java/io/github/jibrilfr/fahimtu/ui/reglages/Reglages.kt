package io.github.jibrilfr.fahimtu.ui.reglages

import android.Manifest
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Notifications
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jibrilfr.fahimtu.donnees.Mode
import io.github.jibrilfr.fahimtu.donnees.Palette
import io.github.jibrilfr.fahimtu.donnees.StylePhonetique
import io.github.jibrilfr.fahimtu.donnees.Traduction
import io.github.jibrilfr.fahimtu.rappel.Rappel
import io.github.jibrilfr.fahimtu.ui.Ecran
import io.github.jibrilfr.fahimtu.ui.LocalContexte
import io.github.jibrilfr.fahimtu.ui.composants.Groupe
import io.github.jibrilfr.fahimtu.ui.composants.PanneauChoix
import io.github.jibrilfr.fahimtu.ui.composants.TexteArabe
import io.github.jibrilfr.fahimtu.ui.mots.BarreTitre
import io.github.jibrilfr.fahimtu.ui.mots.signalerErreur
import java.time.LocalDate
import kotlin.math.roundToInt

/** Réglages (cahier des charges, §11), en groupes arrondis. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EcranReglages() {
    val ctx = LocalContexte.current
    val r by ctx.reglages.reglages.collectAsStateWithLifecycle()
    val context = LocalContext.current
    fun modifier(f: (io.github.jibrilfr.fahimtu.donnees.Reglages) -> io.github.jibrilfr.fahimtu.donnees.Reglages) = ctx.reglages.modifier(f)

    var dialogue by remember { mutableStateOf<String?>(null) }
    var fichierAImporter by remember { mutableStateOf<Uri?>(null) }

    // ---------------------------------------------------------------- export / import (fichier choisi par l'utilisateur)
    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            try {
                val texte = ctx.progression.exporter(ctx.reglages.enJson())
                context.contentResolver.openOutputStream(uri)?.use { it.write(texte.toByteArray()) }
                ctx.message("Progression exportée")
            } catch (e: Exception) {
                ctx.message("Export impossible : ${e.message}")
            }
        }
    }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> fichierAImporter = uri }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        modifier { it.copy(rappelActif = ok, rappelPropose = true) }
        Rappel.programmer(context)
    }

    Column(Modifier.fillMaxSize()) {
        BarreTitre("Réglages") { ctx.nav.fermer() }
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 48.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // 1. Ce qui change l'apprentissage, rappel compris.
            Groupe(titre = "Mon apprentissage") {
                Ligne("Objectif", "Comprendre ${r.objectif} % des mots du Coran", Icons.Rounded.Flag, dessous = {
                    Choix(listOf("80 %", "90 %", "95 %"), listOf(80, 90, 95).indexOf(r.objectif)) { i ->
                        modifier { it.copy(objectif = listOf(80, 90, 95)[i]) }
                    }
                })
                val rythmes = listOf(5, 10, 15)
                Ligne("Rythme", "${r.rythme} nouveaux mots par jour", Icons.Rounded.Speed, dessous = {
                    Choix(listOf("5", "10", "15", if (r.rythme in rythmes) "Autre…" else "${r.rythme}"), rythmes.indexOf(r.rythme).let { if (it < 0) 3 else it }) { i ->
                        if (i < 3) modifier { it.copy(rythme = rythmes[i]) } else dialogue = "rythme"
                    }
                })
                Ligne("Les pluriels", "Reconnaître les pluriels (cœur → cœurs)", Icons.Rounded.Extension,
                    interrupteur = r.modulePluriels, surInterrupteur = { v -> modifier { it.copy(modulePluriels = v) } })
                Ligne("Les formes des verbes", "Reconnaître les formes (dire → ils disent)", Icons.Rounded.Extension,
                    interrupteur = r.moduleFormes, surInterrupteur = { v -> modifier { it.copy(moduleFormes = v) } })
                Ligne("Rappel quotidien", "Un par jour, jamais si ta séance est faite", Icons.Rounded.Notifications,
                    interrupteur = r.rappelActif, surInterrupteur = { v ->
                        if (v && Build.VERSION.SDK_INT >= 33 && !Rappel.notificationsPermises(context)) {
                            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            modifier { it.copy(rappelActif = v, rappelPropose = true) }
                            Rappel.programmer(context)
                        }
                    }, dessous = if (!r.rappelActif) null else {
                    {
                        // Automatique par défaut ; « Heure fixe » fait apparaître l'heure, qu'on touche pour la changer.
                        Choix(listOf("Automatique", "Heure fixe"), if (r.rappelHeureFixe == null) 0 else 1) { i ->
                            modifier { it.copy(rappelHeureFixe = if (i == 0) null else (it.rappelHeureFixe ?: Rappel.heure(context))) }
                            Rappel.programmer(context)
                        }
                    }
                })
                if (r.rappelActif) {
                    val h = Rappel.heure(context)
                    val heure = "%d h %02d".format(h / 60, h % 60)
                    if (r.rappelHeureFixe == null) {
                        Ligne("Vers $heure", "Calculée d'après l'heure de tes séances (18 h au début)", Icons.Rounded.Schedule)
                    } else {
                        Ligne(heure, "Touche pour changer l'heure", Icons.Rounded.Schedule, onClick = { dialogue = "heure" })
                    }
                }
            }

            // 2. Ce qu'on voit.
            Groupe(titre = "Affichage") {
                Ligne("Palette", r.palette.libelle, Icons.Rounded.Palette, onClick = { dialogue = "palette" })
                Ligne("Mode", null, Icons.Rounded.DarkMode, dessous = {
                    Choix(Mode.entries.map { it.libelle }, r.mode.ordinal) { i -> modifier { it.copy(mode = Mode.entries[i]) } }
                })
                Ligne("Taille de l'arabe", "${(r.tailleArabe * 100).roundToInt()} %", Icons.Rounded.Translate, dessous = {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Slider(r.tailleArabe, { v -> modifier { it.copy(tailleArabe = (v * 20).roundToInt() / 20f) } }, valueRange = 0.8f..1.6f,
                            modifier = Modifier.weight(1f))
                        Spacer(Modifier.size(12.dp))
                        TexteArabe("كِتَاب", taille = 22f)
                    }
                })
                Ligne("Phonétique", "Avec la réponse, jamais quand tu dois deviner", Icons.Rounded.RecordVoiceOver,
                    interrupteur = r.phonetique, surInterrupteur = { v -> modifier { it.copy(phonetique = v) } },
                    dessous = if (!r.phonetique) null else {
                    {
                        Choix(StylePhonetique.entries.map { it.libelle + if (it == StylePhonetique.FRANCAISE) " (kitâb)" else " (kitāb)" },
                            r.stylePhonetique.ordinal) { i -> modifier { it.copy(stylePhonetique = StylePhonetique.entries[i]) } }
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
                Ligne("Crédits et licences", "Sources des données, polices, code", Icons.Rounded.Info, onClick = { ctx.nav.ouvrir(Ecran.APropos) })
                Ligne("Signaler une erreur", ctx.base.contact, Icons.Rounded.Flag, onClick = { signalerErreur(context, ctx.base.contact, null) })
            }

            // Ce qu'on ne change presque jamais, en dernier.
            Groupe(titre = "Avancé") {
                Ligne("Onglet Alphabet", "Pour apprendre à lire", Icons.Rounded.TextFields,
                    interrupteur = r.ongletAlphabet, surInterrupteur = { v -> modifier { it.copy(ongletAlphabet = v) } })
                Ligne(
                    "Effets de flou",
                    if (Build.VERSION.SDK_INT < 31) "À partir d'Android 12" else "Coupés en économie d'énergie",
                    Icons.Rounded.BlurOn,
                    interrupteur = r.flou, surInterrupteur = { v -> modifier { it.copy(flou = v) } },
                    interrupteurActif = Build.VERSION.SDK_INT >= 31,
                )
            }
        }
    }

    // ---------------------------------------------------------------- dialogues
    when (dialogue) {
        "traduction" -> PanneauChoix("Traduction du Coran", Traduction.entries.map { it.libelle to null }, r.traduction.ordinal, { dialogue = null }) { i ->
            modifier { it.copy(traduction = Traduction.entries[i]) }
        }
        "rythme" -> {
            var valeur by remember { mutableStateOf(r.rythme.toFloat()) }
            AlertDialog(
                onDismissRequest = { dialogue = null },
                title = { Text("Nouveaux mots par jour") },
                text = {
                    Column {
                        Text("${valeur.roundToInt()} mots", style = MaterialTheme.typography.headlineSmall)
                        Slider(valeur, { valeur = it }, valueRange = 1f..40f, steps = 0)
                    }
                },
                confirmButton = {
                    TextButton(onClick = { modifier { it.copy(rythme = valeur.roundToInt()) }; dialogue = null }) { Text("OK") }
                },
                dismissButton = { TextButton(onClick = { dialogue = null }) { Text("Annuler") } },
            )
        }
        "recitateur" -> PanneauChoix(
            "Récitateur",
            io.github.jibrilfr.fahimtu.audio.Recitateur.entries.map { it.libelle to null },
            r.recitateur.ordinal, { dialogue = null },
        ) { i -> modifier { it.copy(recitateur = io.github.jibrilfr.fahimtu.audio.Recitateur.entries[i]) } }
        "palette" -> {
            val palettes = Palette.entries.filter { it != Palette.TELEPHONE || Build.VERSION.SDK_INT >= 31 }
            PanneauChoix("Palette", palettes.map { it.libelle to null }, palettes.indexOf(r.palette), { dialogue = null },
                pastilles = palettes.map { p -> when (p) { Palette.OR -> Color(0xFFD9B26A); Palette.EMERAUDE -> Color(0xFF1F8A62); Palette.TELEPHONE -> null } },
            ) { i -> modifier { it.copy(palette = palettes[i]) } }
        }
        "heure" -> {
            val h = Rappel.heure(context)
            val etat = rememberTimePickerState(h / 60, h % 60, is24Hour = true)
            AlertDialog(
                onDismissRequest = { dialogue = null },
                title = { Text("Heure du rappel") },
                text = { TimePicker(etat) },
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
                    try {
                        val texte = context.contentResolver.openInputStream(uri)?.use { it.readBytes().decodeToString() } ?: error("Fichier illisible")
                        ctx.progression.importer(texte)?.let { ctx.reglages.depuisJson(it) }
                        Rappel.programmer(context)
                        ctx.message("Progression importée")
                    } catch (e: Exception) {
                        ctx.message("Import impossible : ${e.message}")
                    }
                }) { Text("Remplacer") }
            },
            dismissButton = { TextButton(onClick = { fichierAImporter = null }) { Text("Annuler") } },
        )
    }
}

@Composable
private fun Choix(options: List<String>, choisi: Int, choisir: (Int) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 12.dp)) {
        options.forEachIndexed { i, o ->
            SegmentedButton(choisi == i, { choisir(i) }, SegmentedButtonDefaults.itemShape(i, options.size)) { Text(o, maxLines = 1) }
        }
    }
}

