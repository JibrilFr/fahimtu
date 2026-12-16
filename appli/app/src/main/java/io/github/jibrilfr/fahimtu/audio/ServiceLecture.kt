package io.github.jibrilfr.fahimtu.audio

import android.app.PendingIntent
import android.content.Intent
import android.os.Bundle
import androidx.annotation.OptIn
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.CommandButton
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import io.github.jibrilfr.fahimtu.appli

/**
 * Le service de la récitation (cahier des charges, §16) : il garde la lecture en vie quand on quitte l'appli
 * et affiche la notification de lecture (aussi sur l'écran verrouillé) avec Pause / Reprendre,
 * verset précédent / suivant et Arrêter. Media3 s'occupe du premier plan et de la notification.
 */
@OptIn(UnstableApi::class)
class ServiceLecture : MediaSessionService() {
    private var session: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        // Relancé par le système sans récitation en cours (après la fin du processus, par exemple) : rien à faire.
        val lecteur = appli.lecteur?.takeIf { it.joueurCree && it.joueur.mediaItemCount > 0 } ?: run { stopSelf(); return }
        val ouvrirAppli = packageManager.getLaunchIntentForPackage(packageName)?.let {
            PendingIntent.getActivity(this, 0, it, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        }
        val arreter = CommandButton.Builder(CommandButton.ICON_STOP)
            .setDisplayName("Arrêter")
            .setSessionCommand(SessionCommand(COMMANDE_ARRETER, Bundle.EMPTY))
            .build()
        session = MediaSession.Builder(this, lecteur.joueur)
            // Un identifiant par service : jamais de conflit si l'ancien service n'a pas encore fini de s'arrêter.
            .setId("recitation-${System.nanoTime()}")
            .apply { ouvrirAppli?.let { setSessionActivity(it) } }
            .setMediaButtonPreferences(ImmutableList.of(arreter))
            .setCallback(object : MediaSession.Callback {
                override fun onConnect(session: MediaSession, controller: MediaSession.ControllerInfo): MediaSession.ConnectionResult {
                    val commandes = MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS.buildUpon()
                        .add(SessionCommand(COMMANDE_ARRETER, Bundle.EMPTY))
                        .build()
                    return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                        .setAvailableSessionCommands(commandes)
                        .build()
                }

                override fun onCustomCommand(
                    session: MediaSession, controller: MediaSession.ControllerInfo, customCommand: SessionCommand, args: Bundle,
                ): ListenableFuture<SessionResult> {
                    if (customCommand.customAction == COMMANDE_ARRETER) {
                        lecteur.arreter()
                        return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                    }
                    return super.onCustomCommand(session, controller, customCommand, args)
                }
            })
            .build()
            // Aucune autre appli ne se connecte forcément au service : on lui confie la session nous-mêmes,
            // pour qu'il affiche la notification et passe au premier plan pendant la lecture.
            .also { addSession(it) }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    /** L'appli est retirée des applis récentes : on garde la récitation si elle joue, sinon on s'arrête. */
    override fun onTaskRemoved(rootIntent: Intent?) {
        val joueur = session?.player
        if (joueur == null || !joueur.playWhenReady || joueur.mediaItemCount == 0 || joueur.playbackState == Player.STATE_ENDED) {
            appli.lecteur?.arreter()
            stopSelf()
        }
    }

    override fun onDestroy() {
        // Le lecteur appartient à l'appli (il sert encore quand on revient) : on ne libère que la session.
        session?.release()
        session = null
        super.onDestroy()
    }

    companion object {
        const val COMMANDE_ARRETER = "fahimtu.ARRETER"
    }
}
