package io.github.jibrilfr.fahimtu.rappel

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import io.github.jibrilfr.fahimtu.MainActivity
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.appli
import io.github.jibrilfr.fahimtu.revision.Jour
import io.github.jibrilfr.fahimtu.ui.nombre
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/**
 * Rappel quotidien (cahier des charges, §11) : un seul par jour, jamais si la séance du jour est faite.
 * Heure automatique : la médiane des débuts de séance des deux dernières semaines, 18 h avant 3 séances.
 */
object Rappel {
    private const val CANAL = "rappel_quotidien"
    private const val HEURE_PAR_DEFAUT = 18 * 60

    /** Heure du rappel en minutes après minuit. */
    fun heure(context: Context): Int {
        context.appli.reglages.valeur.rappelHeureFixe?.let { return it }
        val depuis = System.currentTimeMillis() - 14L * 24 * 3600 * 1000
        val minutes = context.appli.progression.debutsDeSeance(depuis).map {
            val t = LocalDateTime.ofInstant(Instant.ofEpochMilli(it), ZoneId.systemDefault())
            // Une séance à 1 h du matin compte comme « tard le soir » (25 h) pour la médiane.
            val m = t.hour * 60 + t.minute
            if (t.hour < Jour.HEURE_DE_BASCULE) m + 24 * 60 else m
        }.sorted()
        if (minutes.size < 3) return HEURE_PAR_DEFAUT
        val mediane = if (minutes.size % 2 == 1) minutes[minutes.size / 2]
        else (minutes[minutes.size / 2 - 1] + minutes[minutes.size / 2]) / 2
        return mediane % (24 * 60)
    }

    /** (Re)programme le prochain rappel, ou l'annule s'il est désactivé. */
    fun programmer(context: Context) {
        val alarmes = context.getSystemService(AlarmManager::class.java) ?: return
        val intention = intention(context)
        alarmes.cancel(intention)
        if (!context.appli.reglages.valeur.rappelActif) return
        val h = heure(context)
        val zone = ZoneId.systemDefault()
        var moment = LocalDate.now().atTime(LocalTime.of(h / 60, h % 60))
        val dejaSonne = prefs(context).getLong("dernier_rappel", -1) == LocalDate.now().toEpochDay()
        if (!moment.isAfter(LocalDateTime.now()) || dejaSonne) moment = moment.plusDays(1)
        val ms = moment.atZone(zone).toInstant().toEpochMilli()
        // Une alarme autorisée en veille profonde (Doze), sans la permission des alarmes exactes : Android peut la
        // décaler de quelques minutes pour regrouper les réveils, mais plus jusqu'à la fin de la veille (setWindow).
        alarmes.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, intention)
    }

    fun creerCanal(context: Context) {
        val canal = NotificationChannel(CANAL, "Rappel quotidien", NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = "Un rappel par jour pour ta séance de mots"
        }
        context.getSystemService(NotificationManager::class.java)?.createNotificationChannel(canal)
    }

    /**
     * Le rappel peut-il vraiment s'afficher ? Permission accordée (Android 13 et plus), notifications de l'appli
     * allumées, et canal « Rappel quotidien » pas coupé dans les réglages du téléphone.
     */
    fun notificationsPermises(context: Context): Boolean {
        val permission = Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (!permission || !NotificationManagerCompat.from(context).areNotificationsEnabled()) return false
        val canal = context.getSystemService(NotificationManager::class.java)?.getNotificationChannel(CANAL)
        return canal == null || canal.importance != NotificationManager.IMPORTANCE_NONE
    }

    /** Ouvre les réglages de notifications de l'appli, dans les réglages du téléphone. */
    fun ouvrirReglages(context: Context) {
        val notifications = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(notifications)
        } catch (_: Exception) {
            try {
                context.startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            } catch (_: Exception) {
            }
        }
    }

    internal fun notifier(context: Context) {
        val app = context.appli
        val aujourdhui = Jour.aujourdhui()
        // Un seul rappel par jour, même si l'heure change entre-temps.
        if (prefs(context).getLong("dernier_rappel", -1) == LocalDate.now().toEpochDay()) return
        prefs(context).edit().putLong("dernier_rappel", LocalDate.now().toEpochDay()).apply()
        if (aujourdhui in app.progression.joursActifs.value) return
        if (!notificationsPermises(context)) return
        val aReviser = app.progression.cartes.value.values.count { it.aReviser(aujourdhui) }
        val texte = if (aReviser > 0) "${nombre(aReviser, "mot")} à revoir, et de nouveaux mots à découvrir."
        else "De nouveaux mots t’attendent."
        creerCanal(context)
        // Comme un toucher sur l'icône de l'appli : ramène l'appli déjà ouverte, sans en ouvrir une deuxième copie.
        val ouvrir = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java).setAction(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notif = NotificationCompat.Builder(context, CANAL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("C’est l’heure de ta séance")
            .setContentText(texte)
            .setContentIntent(ouvrir)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(1, notif)
        } catch (_: SecurityException) {
            // Permission retirée entre-temps : on ne fait rien.
        }
    }

    private fun prefs(context: Context) = context.getSharedPreferences("rappel", Context.MODE_PRIVATE)

    private fun intention(context: Context) = PendingIntent.getBroadcast(
        context, 0, Intent(context, RecepteurRappel::class.java),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )
}

class RecepteurRappel : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Rappel.notifier(context)
        Rappel.programmer(context)
    }
}

class RecepteurDemarrage : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) Rappel.programmer(context)
    }
}
