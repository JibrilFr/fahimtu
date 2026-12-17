package io.github.jibrilfr.fahimtu.ui.settings

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.jibrilfr.fahimtu.AppLog
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.ui.LocalAppContext
import java.io.IOException
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** A backup read and checked, ready to import, with what is needed to summarize it. */
internal class ParsedBackup(val json: String, val seenWords: Int, val exportedAt: Long?)

/**
 * Reads the file chosen by the user with [read], then checks it with [parseBackup]. Null if it cannot be read or is
 * not a complete Fahimtu backup (the screen then says so): the cause is logged, the progress is untouched.
 */
internal fun readBackup(read: () -> String): ParsedBackup? = try {
    parseBackup(read())
} catch (e: IOException) {
    AppLog.warn("Backup file could not be read", e)
    null
} catch (e: SecurityException) {
    AppLog.warn("Backup file not accessible", e)
    null
} catch (e: JSONException) {
    AppLog.warn("Backup file is not valid JSON", e)
    null
} catch (e: IllegalArgumentException) {
    AppLog.warn("Backup file is not a Fahimtu backup", e)
    null
}

/**
 * Reads and checks a backup, without changing anything: the format, then each element the import will read.
 * Throws an exception if the file is not a complete and readable Fahimtu backup.
 */
internal fun parseBackup(json: String): ParsedBackup {
    // The JSON field names are those of the backup file: never change them.
    val root = JSONObject(json)
    require(root.optString("format") == "fahimtu-progression")

    fun JSONObject.numberOrNull(key: String) {
        if (has(key) && !isNull(key)) getDouble(key)
    }

    fun JSONArray?.objects(): List<JSONObject> = if (this == null) emptyList() else (0 until length()).map { getJSONObject(it) }
    var seenWords = 0
    root.optJSONArray("cartes").objects().forEach { o ->
        o.getInt("mot_id")
        listOf("stabilite", "difficulte", "echeance", "dernier_jour", "vu_le", "garde_le").forEach { o.numberOrNull(it) }
        val seen = (o.has("vu_le") && !o.isNull("vu_le")) || o.optBoolean("connu")
        if (seen) seenWords++
    }
    root.optJSONArray("reponses").objects().forEach { o ->
        o.getLong("moment")
        o.getLong("jour")
        o.getInt("mot_id")
        o.getInt("note")
    }
    root.optJSONArray("seances").objects().forEach { o ->
        o.getLong("debut")
        o.getLong("jour")
    }
    root.optJSONArray("jours_actifs")?.let { a -> for (i in 0 until a.length()) a.getLong(i) }
    root.optJSONArray("lecons")?.let { a -> for (i in 0 until a.length()) a.getString(i) }
    val exportedAt = if (root.has("exporte_le") && !root.isNull("exporte_le")) root.getLong("exporte_le") else null
    return ParsedBackup(json, seenWords, exportedAt)
}

/** « La sauvegarde du 12 décembre 2026 contient 340 mots déjà vus ; tu en as 120 en ce moment… » */
@Composable
private fun importSummary(backup: ParsedBackup, currentSeenWords: Int): String {
    val date = backup.exportedAt?.let {
        val day = Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate()
        val month = day.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.FRENCH))
        if (day.dayOfMonth == 1) {
            stringResource(R.string.settings_import_date_first_day, month)
        } else {
            stringResource(R.string.settings_import_date_day, day.dayOfMonth, month)
        }
    }
    val content = if (backup.seenWords == 0) {
        stringResource(R.string.settings_import_backup_no_words)
    } else {
        pluralStringResource(R.plurals.settings_import_backup_words, backup.seenWords, backup.seenWords)
    }
    val current = if (currentSeenWords == 0) {
        stringResource(R.string.settings_import_current_no_words)
    } else {
        pluralStringResource(R.plurals.settings_import_current_words, currentSeenWords, currentSeenWords)
    }
    return if (date != null) {
        stringResource(R.string.settings_import_backup_dated, date, content, current)
    } else {
        stringResource(R.string.settings_import_backup, content, current)
    }
}

/** « Remplacer ta progression ? »: compares the backup with the current progress before replacing it. */
@Composable
internal fun ImportBackupDialog(backup: ParsedBackup, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    val ctx = LocalAppContext.current
    val currentSeenWords = remember { ctx.progress.cards.value.values.count { it.seen } }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_import_dialog_title)) },
        text = { Text(importSummary(backup, currentSeenWords)) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(R.string.settings_import_dialog_confirm)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) } }
    )
}
