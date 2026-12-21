package io.github.jibrilfr.fahimtu.audio

import android.app.PendingIntent
import android.content.Intent
import android.os.Bundle
import androidx.annotation.OptIn
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.CommandButton
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.app

/**
 * The recitation service (specification, §16): it keeps playback alive when the app is left
 * and shows the playback notification (also on the lock screen) with Pause / Resume,
 * previous / next verse and Stop. Media3 takes care of the foreground state and of the notification.
 */
@OptIn(UnstableApi::class)
class RecitationService : MediaSessionService() {
    private var session: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        // The small icon of the app in the status bar, like its other notifications (not the one of Media3).
        setMediaNotificationProvider(
            DefaultMediaNotificationProvider.Builder(this).build().apply { setSmallIcon(R.drawable.ic_notification) }
        )
        // Restarted by the system without a recitation in progress (after the process ended, for example): nothing to do.
        val player = app.player?.takeIf { it.hasExoPlayer && it.exoPlayer.mediaItemCount > 0 } ?: run {
            stopSelf()
            return
        }
        val openApp = packageManager.getLaunchIntentForPackage(packageName)?.let {
            PendingIntent.getActivity(this, 0, it, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        }
        val stopButton = CommandButton.Builder(CommandButton.ICON_STOP)
            .setDisplayName(getString(R.string.notif_recitation_stop))
            .setSessionCommand(SessionCommand(STOP_COMMAND, Bundle.EMPTY))
            .build()
        session = MediaSession.Builder(this, player.exoPlayer)
            // One id per service: never a conflict if the old service has not finished stopping yet.
            .setId("recitation-${System.nanoTime()}")
            .apply { openApp?.let { setSessionActivity(it) } }
            .setMediaButtonPreferences(ImmutableList.of(stopButton))
            .setCallback(
                object : MediaSession.Callback {
                    override fun onConnect(session: MediaSession, controller: MediaSession.ControllerInfo): MediaSession.ConnectionResult {
                        val commands = MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS.buildUpon()
                            .add(SessionCommand(STOP_COMMAND, Bundle.EMPTY))
                            .build()
                        return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                            .setAvailableSessionCommands(commands)
                            .build()
                    }

                    override fun onCustomCommand(
                        session: MediaSession,
                        controller: MediaSession.ControllerInfo,
                        customCommand: SessionCommand,
                        args: Bundle
                    ): ListenableFuture<SessionResult> {
                        if (customCommand.customAction == STOP_COMMAND) {
                            player.stop()
                            return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                        }
                        return super.onCustomCommand(session, controller, customCommand, args)
                    }
                }
            )
            .build()
            // No other app necessarily connects to the service: hand it the session ourselves,
            // so that it shows the notification and goes to the foreground during playback.
            .also { addSession(it) }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    /** The app is removed from the recent apps: keep the recitation if it is playing, otherwise stop. */
    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = session?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0 || player.playbackState == Player.STATE_ENDED) {
            app.player?.stop()
            stopSelf()
        }
    }

    override fun onDestroy() {
        // The player belongs to the app (it is used again when coming back): only the session is released.
        session?.release()
        session = null
        super.onDestroy()
    }

    companion object {
        const val STOP_COMMAND = "fahimtu.ARRETER"
    }
}
