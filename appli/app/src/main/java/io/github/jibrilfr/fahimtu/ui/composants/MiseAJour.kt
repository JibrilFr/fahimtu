package io.github.jibrilfr.fahimtu.ui.composants

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jibrilfr.fahimtu.data.NewVersion
import io.github.jibrilfr.fahimtu.data.UpdateDownloadState
import io.github.jibrilfr.fahimtu.ui.LocalContexte
import kotlinx.coroutines.launch

/** Ouvre une adresse dans le navigateur (rien ne se passe si aucun navigateur n'est installé). */
fun ouvrirLien(context: Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
    } catch (_: Exception) {}
}

/**
 * Une nouvelle version est publiée sur GitHub (décision du 17/12/2026) : une petite carte discrète sur l'Accueil.
 * Le bouton télécharge puis installe (voir [ActionsMiseAJour]) ; la croix la cache jusqu'à la version suivante.
 */
@Composable
fun CarteMiseAJour(verificationActive: Boolean) {
    val ctx = LocalContexte.current
    val nouvelle by ctx.app.updater.available.collectAsStateWithLifecycle()
    val n = nouvelle ?: return
    if (!verificationActive) return
    val c = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().padding(bottom = 12.dp).clip(RoundedCornerShape(20.dp))
            .background(c.surfaceContainerLow)
            .padding(start = 16.dp, top = 10.dp, bottom = 4.dp, end = 4.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(Icons.Rounded.SystemUpdate, null, tint = c.primary, modifier = Modifier.padding(top = 2.dp).size(22.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("Nouvelle version ${n.version} disponible", style = MaterialTheme.typography.bodyMedium)
            // Le texte des boutons s'aligne sur le titre.
            ActionsMiseAJour(n, Modifier.offset(x = (-12).dp))
        }
        IconButton(onClick = { ctx.app.updater.dismiss(n.version) }) {
            Icon(Icons.Rounded.Close, "Plus tard", tint = c.onSurfaceVariant)
        }
    }
}

/**
 * Le bouton de la mise à jour, sur l'Accueil comme dans les Réglages : « Télécharger », puis
 * « Téléchargement… 45 % », puis l'installeur d'Android s'ouvre. Si l'installation est annulée, le bouton reste
 * sur « Installer » et relance l'installeur avec le fichier déjà téléchargé. En cas d'échec : « Réessayer », ou
 * la page de la version sur GitHub, à ouvrir dans le navigateur.
 */
@Composable
fun ActionsMiseAJour(n: NewVersion, modifier: Modifier = Modifier) {
    val ctx = LocalContexte.current
    val context = LocalContext.current
    val maj = ctx.app.updater
    val portee = rememberCoroutineScope()
    val etat by maj.downloadState.collectAsStateWithLifecycle()
    // La version à installer quand Android aura donné son accord (écran « Installer des applis inconnues »).
    var autorisation by remember { mutableStateOf<String?>(null) }
    var enAttente by remember { mutableStateOf<String?>(null) }
    var introuvable by remember { mutableStateOf(false) }

    fun installer(version: String) {
        if (!maj.canInstall()) {
            autorisation = version
            return
        }
        introuvable = !maj.install(context, version)
    }

    // Retour de l'écran d'autorisation d'Android : si c'est accordé, l'installation reprend tout de suite.
    LifecycleResumeEffect(Unit) {
        val v = enAttente
        if (v != null) {
            enAttente = null
            if (maj.canInstall()) introuvable = !maj.install(context, v)
        }
        onPauseOrDispose {}
    }

    val pourCetteVersion = etat.takeIf { it.version == n.version }
    Column(modifier) {
        if (n.apk == null) {
            // Pas d'APK dans la version publiée : seule la page de GitHub reste.
            TextButton(onClick = { ouvrirLien(context, n.page) }) { Text("Voir sur GitHub") }
            return@Column
        }
        when (pourCetteVersion) {
            is UpdateDownloadState.InProgress -> TextButton(onClick = {}, enabled = false) {
                Text("Téléchargement… ${(pourCetteVersion.progress * 100).toInt()} %")
            }

            is UpdateDownloadState.Ready -> TextButton(onClick = { installer(n.version) }) { Text("Installer") }

            is UpdateDownloadState.Failed -> {
                Text(
                    "Le téléchargement n’a pas abouti. Vérifie ta connexion, ou télécharge-la depuis GitHub.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(start = 12.dp, top = 4.dp)
                )
                Row {
                    TextButton(onClick = { telechargerPuisInstaller(n, maj, portee, ::installer) }) { Text("Réessayer") }
                    TextButton(onClick = { ouvrirLien(context, n.page) }) { Text("Ouvrir sur GitHub") }
                }
            }

            else -> TextButton(onClick = { telechargerPuisInstaller(n, maj, portee, ::installer) }) { Text("Télécharger") }
        }
        if (introuvable) {
            Text(
                "L’installeur n’a pas pu s’ouvrir. Télécharge la version depuis GitHub.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(start = 12.dp)
            )
            TextButton(onClick = { ouvrirLien(context, n.page) }) { Text("Ouvrir sur GitHub") }
        }
    }

    autorisation?.let { v ->
        AlertDialog(
            onDismissRequest = { autorisation = null },
            title = { Text("Autoriser l’installation") },
            text = {
                Text(
                    "Pour installer la mise à jour, Android doit autoriser Fahimtu à installer des applis : " +
                        "active « Autoriser cette source », puis reviens ici."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    autorisation = null
                    enAttente = v
                    maj.openInstallPermission(context)
                }) { Text("Ouvrir les réglages") }
            },
            dismissButton = { TextButton(onClick = { autorisation = null }) { Text("Annuler") } }
        )
    }
}

/** Lance le téléchargement ; une fois le fichier vérifié, ouvre l'installeur (si l'écran est encore là). */
private fun telechargerPuisInstaller(
    n: NewVersion,
    maj: io.github.jibrilfr.fahimtu.data.AppUpdater,
    portee: kotlinx.coroutines.CoroutineScope,
    installer: (String) -> Unit
) {
    portee.launch {
        maj.download(n).join()
        val etat = maj.downloadState.value
        if (etat is UpdateDownloadState.Ready && etat.version == n.version) installer(n.version)
    }
}
