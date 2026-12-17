package io.github.jibrilfr.fahimtu.reminder

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ActivityNotFoundException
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
import androidx.core.content.edit
import io.github.jibrilfr.fahimtu.AppLog
import io.github.jibrilfr.fahimtu.MainActivity
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.app
import io.github.jibrilfr.fahimtu.review.StudyDay
import io.github.jibrilfr.fahimtu.ui.quantityText
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/**
 * Daily reminder (specification, §11): only one per day, never if today's session is done.
 * Automatic time: the median of the session starts of the last two weeks, 6 pm before 3 sessions.
 */
object Reminder {
    /** Notification channel id: stored by Android with the user's choices, it must not change. */
    private const val CHANNEL_ID = "rappel_quotidien"
    private const val DEFAULT_TIME = 18 * 60

    /** Preference key (in "rappel") of the last day a reminder was shown: stored value, must not change. */
    private const val KEY_LAST_REMINDER = "dernier_rappel"

    /** Reminder time in minutes after midnight. */
    fun timeOfDay(context: Context): Int {
        context.app.settings.current.reminderFixedTime?.let { return it }
        val since = System.currentTimeMillis() - 14L * 24 * 3600 * 1000
        val minutes = context.app.progress.sessionStarts(since).map {
            val t = LocalDateTime.ofInstant(Instant.ofEpochMilli(it), ZoneId.systemDefault())
            // A session at 1 am counts as "late in the evening" (25 h) for the median.
            val m = t.hour * 60 + t.minute
            if (t.hour < StudyDay.ROLLOVER_HOUR) m + 24 * 60 else m
        }.sorted()
        if (minutes.size < 3) return DEFAULT_TIME
        val median = if (minutes.size % 2 == 1) {
            minutes[minutes.size / 2]
        } else {
            (minutes[minutes.size / 2 - 1] + minutes[minutes.size / 2]) / 2
        }
        return median % (24 * 60)
    }

    /** (Re)schedules the next reminder, or cancels it if it is turned off. */
    fun schedule(context: Context) {
        val alarms = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = pendingIntent(context)
        alarms.cancel(intent)
        if (!context.app.settings.current.reminderEnabled) return
        val h = timeOfDay(context)
        val zone = ZoneId.systemDefault()
        var time = LocalDate.now().atTime(LocalTime.of(h / 60, h % 60))
        val alreadyShown = prefs(context).getLong(KEY_LAST_REMINDER, -1) == LocalDate.now().toEpochDay()
        if (!time.isAfter(LocalDateTime.now()) || alreadyShown) time = time.plusDays(1)
        val ms = time.atZone(zone).toInstant().toEpochMilli()
        // An alarm allowed in deep sleep (Doze), without the exact-alarm permission: Android may shift it by
        // a few minutes to batch wake-ups, but no longer until the end of the sleep (setWindow).
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, intent)
    }

    fun createChannel(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notif_channel_reminder),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.notif_channel_reminder_description)
        }
        context.getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
    }

    /**
     * Can the reminder really be shown? Permission granted (Android 13 and later), app notifications
     * on, and the « Rappel quotidien » channel not turned off in the phone settings.
     */
    fun notificationsAllowed(context: Context): Boolean {
        val permission = Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (!permission || !NotificationManagerCompat.from(context).areNotificationsEnabled()) return false
        val channel = context.getSystemService(NotificationManager::class.java)?.getNotificationChannel(CHANNEL_ID)
        return channel == null || channel.importance != NotificationManager.IMPORTANCE_NONE
    }

    /** Opens the app's notification settings, in the phone settings. */
    fun openNotificationSettings(context: Context) {
        val notifications = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(notifications)
        } catch (e: ActivityNotFoundException) {
            // Some phones lack this screen: fall back on the app's page in the phone settings.
            AppLog.warn("App notification settings missing, opening the app details", e)
            try {
                context.startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            } catch (e2: ActivityNotFoundException) {
                // Nothing else to open: the switch stays as it is and the user can go through the phone settings.
                AppLog.warn("App details settings missing too", e2)
            }
        }
    }

    internal fun showIfDue(context: Context) {
        val app = context.app
        val today = StudyDay.today()
        // Only one reminder per day, even if the time changes in the meantime.
        if (prefs(context).getLong(KEY_LAST_REMINDER, -1) == LocalDate.now().toEpochDay()) return
        prefs(context).edit { putLong(KEY_LAST_REMINDER, LocalDate.now().toEpochDay()) }
        if (today in app.progress.activeDays.value) return
        if (!notificationsAllowed(context)) return
        val due = app.progress.cards.value.values.count { it.isDue(today) }
        val text = if (due > 0) {
            context.resources.quantityText(R.plurals.notif_reminder_text_due, due, due)
        } else {
            context.getString(R.string.notif_reminder_text_new)
        }
        createChannel(context)
        // Like a tap on the app icon: brings back the already open app, without opening a second copy.
        val open = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).setAction(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.notif_reminder_title))
            .setContentText(text)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(1, notification)
        } catch (e: SecurityException) {
            // Permission removed in the meantime: no reminder today, the Settings switch shows notifications are off.
            AppLog.debug("Reminder not shown", e)
        }
    }

    /** The "rappel" preferences file: its name must not change. */
    private fun prefs(context: Context) = context.getSharedPreferences("rappel", Context.MODE_PRIVATE)

    private fun pendingIntent(context: Context) = PendingIntent.getBroadcast(
        context,
        0,
        Intent(context, ReminderReceiver::class.java),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )
}

/** Shows the reminder when the alarm rings, then schedules the next one. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Reminder.showIfDue(context)
        Reminder.schedule(context)
    }
}

/**
 * Schedules the reminder again after a phone restart (alarms are lost) and after an app update
 * (an alarm set by an older version may target a receiver that no longer exists under that name).
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED || intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            Reminder.schedule(context)
        }
    }
}
