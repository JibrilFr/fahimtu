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
import io.github.jibrilfr.fahimtu.MainActivity
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.appli
import io.github.jibrilfr.fahimtu.ui.nombre
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Service de premier plan pendant les téléchargements : un long téléchargement (la récitation complète, plus d'une
 * heure) continue si on quitte l'appli. Il affiche la notification « Fahimtu télécharge… » avec l'avancement et un
 * bouton « Arrêter », puis s'arrête tout seul quand plus rien ne se télécharge.
 *
 * Le travail lui-même est fait par [Telechargements] : le service ne fait que garder l'appli en vie et informer.
 */
class ServiceTelechargement : Service() {
    private val portee = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var suivi: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val t = appli.telechargements
        if (intent?.action == ACTION_ARRETER) t.toutArreter()
        creerCanal(this)
        try {
            val type = if (Build.VERSION.SDK_INT >= 29) ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC else 0
            ServiceCompat.startForeground(this, ID, notification(t.etats.value), type)
        } catch (_: Exception) {
            // Android refuse parfois un service de premier plan : le téléchargement continue tant que l'appli est ouverte.
            stopSelf()
            return START_NOT_STICKY
        }
        if (suivi?.isActive != true) suivi = portee.launch {
            while (true) {
                val etats = t.etats.value
                if (etats.values.none { it.enCours }) {
                    ServiceCompat.stopForeground(this@ServiceTelechargement, ServiceCompat.STOP_FOREGROUND_REMOVE)
                    stopSelf()
                    break
                }
                try {
                    NotificationManagerCompat.from(this@ServiceTelechargement).notify(ID, notification(etats))
                } catch (_: SecurityException) {
                    // Notifications refusées : le téléchargement continue sans elles.
                }
                delay(1000)
            }
        }
        return START_NOT_STICKY
    }

    /** Android 15 et plus limite la durée de ce type de service : on s'arrête proprement, rien n'est perdu. */
    override fun onTimeout(startId: Int, fgsType: Int) {
        stopSelf()
    }

    override fun onDestroy() {
        portee.cancel()
        super.onDestroy()
    }

    private fun notification(etats: Map<String, EtatTelechargement>): Notification {
        val actifs = etats.filterValues { it.enCours }
        val tout = actifs.entries.firstOrNull { it.key.endsWith(":tout") }?.value
        val pause = actifs.values.any { it.attenteWifi }
        // En mode avion, on ne parle pas de Wi-Fi : il n'y a aucune connexion.
        val sansConnexion = pause && actifs.values.filter { it.attenteWifi }.all { it.sansConnexion }
        val (texte, avancement) = when {
            tout != null -> "Récitation : ${tout.fait} / ${tout.total} sourates · ${(tout.avancement * 100).roundToInt()} %" to tout.avancement
            actifs.keys.any { it.startsWith("rec:") } -> {
                val n = actifs.keys.count { it.startsWith("rec:") }
                nombre(n, "sourate") + " en cours" to actifs.filterKeys { it.startsWith("rec:") }.values.minOf { it.avancement }
            }
            actifs.isNotEmpty() -> "Sons de l'appli · ${(actifs.values.minOf { it.avancement } * 100).roundToInt()} %" to actifs.values.minOf { it.avancement }
            else -> "Préparation…" to 0f
        }
        val ouvrir = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java).setAction(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val arreter = PendingIntent.getService(
            this, 1, Intent(this, ServiceTelechargement::class.java).setAction(ACTION_ARRETER),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val pourcent = (avancement * 100).roundToInt().coerceIn(0, 100)
        return NotificationCompat.Builder(this, CANAL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(
                when {
                    sansConnexion -> "Fahimtu attend une connexion"
                    pause -> "Fahimtu attend le Wi-Fi"
                    else -> "Fahimtu télécharge…"
                },
            )
            .setContentText(
                when {
                    sansConnexion -> "Pas de connexion : le téléchargement reprendra tout seul"
                    pause -> "En pause : le téléchargement reprendra en Wi-Fi"
                    else -> texte
                },
            )
            .setProgress(100, pourcent, !pause && pourcent == 0)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setContentIntent(ouvrir)
            .addAction(0, "Arrêter", arreter)
            .build()
    }

    companion object {
        private const val CANAL = "telechargements"
        private const val ID = 2
        private const val ACTION_ARRETER = "io.github.jibrilfr.fahimtu.ARRETER_TELECHARGEMENTS"

        /** Démarre le service (sans effet s'il tourne déjà). À appeler quand un téléchargement commence. */
        fun demarrer(context: Context) {
            try {
                ContextCompat.startForegroundService(context, Intent(context, ServiceTelechargement::class.java))
            } catch (_: Exception) {
                // Appli en arrière-plan : Android refuse ; le téléchargement continue quand même, sans notification.
            }
        }

        private fun creerCanal(context: Context) {
            val canal = NotificationChannel(CANAL, "Téléchargements", NotificationManager.IMPORTANCE_LOW).apply {
                description = "L'avancement des sons en cours de téléchargement"
                setShowBadge(false)
            }
            context.getSystemService(NotificationManager::class.java)?.createNotificationChannel(canal)
        }
    }
}
