package io.github.jibrilfr.fahimtu.data

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import io.github.jibrilfr.fahimtu.AppLog
import io.github.jibrilfr.fahimtu.MainActivity
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.audio.DownloadService
import kotlin.math.roundToInt

/**
 * The notification of the download of a new version (decision of 17/12/2026 in the evening): silent, in the
 * « Téléchargements » channel (low importance: neither sound nor vibration), with the progress
 * (« Téléchargement de la mise à jour · 45 % »). Once the file is ready, it says so; on failure or cancellation, it
 * disappears. Without the notification permission, nothing shows: the Home button and card still give the progress.
 */
class UpdateNotification(private val context: Context) {

    fun show(state: UpdateDownloadState) {
        val manager = NotificationManagerCompat.from(context)
        val content = contentOf(state)
        if (content == null) {
            manager.cancel(NOTIFICATION_ID)
            return
        }
        DownloadService.createChannel(context)
        val open = PendingIntent.getActivity(
            context,
            REQUEST_CODE,
            Intent(context, MainActivity::class.java).setAction(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val builder = NotificationCompat.Builder(context, DownloadService.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(content.title)
            .setContentText(content.text)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setContentIntent(open)
        if (content.percent != null) {
            builder.setProgress(100, content.percent, content.percent == 0)
                .setOngoing(true)
                .setCategory(NotificationCompat.CATEGORY_PROGRESS)
        } else {
            builder.setAutoCancel(true)
        }
        try {
            manager.notify(NOTIFICATION_ID, builder.build())
        } catch (e: SecurityException) {
            // Notifications refused: the Home button and card show the progress.
            AppLog.debug("Update notification not shown", e)
        }
    }

    /** What the notification says; [percent] null: no progress bar (download finished). */
    data class Content(val title: String, val text: String, val percent: Int?)

    companion object {
        /** Number of the notification (the reminder is 1, the sound downloads 2). */
        private const val NOTIFICATION_ID = 3
        private const val REQUEST_CODE = 3

        /** The texts for [state]; null when there is nothing to show (no download, failure). */
        fun contentOf(state: UpdateDownloadState): Content? = when (state) {
            is UpdateDownloadState.InProgress -> {
                val percent = (state.progress * 100).roundToInt().coerceIn(0, 100)
                Content("Fahimtu télécharge…", "Téléchargement de la mise à jour · $percent %", percent)
            }

            is UpdateDownloadState.Ready -> Content(
                "Mise à jour prête",
                "Touche pour ouvrir Fahimtu et installer la version ${state.version}",
                null
            )

            else -> null
        }
    }
}
