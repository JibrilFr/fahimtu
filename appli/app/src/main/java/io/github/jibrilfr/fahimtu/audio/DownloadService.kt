package io.github.jibrilfr.fahimtu.audio

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import io.github.jibrilfr.fahimtu.AppLog
import io.github.jibrilfr.fahimtu.MainActivity
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.app
import io.github.jibrilfr.fahimtu.ui.quantityText
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Foreground service during downloads: a long download (the full recitation, more than an
 * hour) continues if the app is left. It shows the « Fahimtu télécharge… » notification with the progress and a
 * « Arrêter » button, then stops on its own when nothing is downloading any more.
 *
 * The work itself is done by [Downloads]: the service only keeps the app alive and informs.
 */
class DownloadService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var tracking: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val downloads = app.downloads
        if (intent?.action == ACTION_STOP) downloads.stopAll()
        createChannel(this)
        try {
            val type = if (Build.VERSION.SDK_INT >= 29) ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC else 0
            ServiceCompat.startForeground(this, NOTIFICATION_ID, notification(downloads.states.value), type)
        } catch (e: IllegalStateException) {
            // Android sometimes refuses a foreground service (ForegroundServiceStartNotAllowedException, Android 12+):
            // the download continues as long as the app is open.
            return foregroundRefused(e)
        } catch (e: SecurityException) {
            return foregroundRefused(e)
        }
        if (tracking?.isActive != true) {
            tracking = scope.launch {
                while (true) {
                    val states = downloads.states.value
                    if (states.values.none { it.active }) {
                        ServiceCompat.stopForeground(this@DownloadService, ServiceCompat.STOP_FOREGROUND_REMOVE)
                        stopSelf()
                        break
                    }
                    try {
                        NotificationManagerCompat.from(this@DownloadService).notify(NOTIFICATION_ID, notification(states))
                    } catch (e: SecurityException) {
                        // Notifications refused: the download continues without them (the Home button shows it).
                        AppLog.debug("Download notification not shown", e)
                    }
                    delay(1000)
                }
            }
        }
        return START_NOT_STICKY
    }

    private fun foregroundRefused(e: RuntimeException): Int {
        AppLog.warn("Download service refused by Android: downloads continue while the app is open", e)
        stopSelf()
        return START_NOT_STICKY
    }

    /** Android 15 and later limits the duration of this type of service: stop cleanly, nothing is lost. */
    override fun onTimeout(startId: Int, fgsType: Int) {
        stopSelf()
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun notification(states: Map<String, DownloadState>): Notification {
        val active = states.filterValues { it.active }
        val full = active.entries.firstOrNull { it.key.endsWith(":tout") }?.value
        val paused = active.values.any { it.waitingForWifi }
        // In airplane mode, do not talk about Wi-Fi: there is no connection at all.
        val offline = paused && active.values.filter { it.waitingForWifi }.all { it.offline }
        val (text, progress) = when {
            full != null -> getString(
                R.string.notif_download_recitation,
                full.done,
                full.total,
                (full.progress * 100).roundToInt()
            ) to full.progress

            active.keys.any { it.startsWith("rec:") } -> {
                val n = active.keys.count { it.startsWith("rec:") }
                resources.quantityText(R.plurals.notif_download_surahs, n, n) to
                    active.filterKeys { it.startsWith("rec:") }.values.minOf { it.progress }
            }

            active.isNotEmpty() -> {
                getString(R.string.notif_download_sounds, (active.values.minOf { it.progress } * 100).roundToInt()) to
                    active.values.minOf { it.progress }
            }

            else -> getString(R.string.notif_download_preparing) to 0f
        }
        val open = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).setAction(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stop = PendingIntent.getService(
            this,
            1,
            Intent(this, DownloadService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val percent = (progress * 100).roundToInt().coerceIn(0, 100)
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(
                when {
                    offline -> getString(R.string.notif_download_title_offline)
                    paused -> getString(R.string.notif_download_title_wifi)
                    else -> getString(R.string.notif_download_title)
                }
            )
            .setContentText(
                when {
                    offline -> getString(R.string.notif_download_text_offline)
                    paused -> getString(R.string.notif_download_text_wifi)
                    else -> text
                }
            )
            .setProgress(100, percent, !paused && percent == 0)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setContentIntent(open)
            .addAction(0, getString(R.string.notif_download_stop), stop)
            .build()
    }

    companion object {
        /**
         * Notification channel id: stored by Android with the user's choices, it must not change. Low importance:
         * silent (neither sound nor vibration). Also used by the update download (see `UpdateNotification`).
         */
        internal const val CHANNEL_ID = "telechargements"
        private const val NOTIFICATION_ID = 2
        private const val ACTION_STOP = "io.github.jibrilfr.fahimtu.ARRETER_TELECHARGEMENTS"

        /** Starts the service (no effect if it is already running). To call when a download starts. */
        fun start(context: Context) {
            try {
                ContextCompat.startForegroundService(context, Intent(context, DownloadService::class.java))
            } catch (e: IllegalStateException) {
                // App in the background: Android refuses; the download continues anyway, without notification.
                AppLog.warn("Download service not started", e)
            } catch (e: SecurityException) {
                AppLog.warn("Download service not started", e)
            }
        }

        internal fun createChannel(context: Context) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notif_channel_downloads),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = context.getString(R.string.notif_channel_downloads_description)
                setShowBadge(false)
                setSound(null, null)
                enableVibration(false)
            }
            context.getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }
    }
}
