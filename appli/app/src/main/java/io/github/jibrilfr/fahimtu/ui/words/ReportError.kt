package io.github.jibrilfr.fahimtu.ui.words

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import io.github.jibrilfr.fahimtu.AppLog
import io.github.jibrilfr.fahimtu.BuildConfigLite
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.data.Reference
import io.github.jibrilfr.fahimtu.data.Word

/** Opens a pre-filled e-mail to the project's address (specification, §7). */
fun reportError(context: Context, contact: String, word: Word?, reference: Reference? = null) {
    val subject = if (word != null) {
        context.getString(R.string.words_report_subject_word, word.arabic, word.id)
    } else {
        context.getString(R.string.words_report_subject)
    }
    val body = buildString {
        if (word != null) appendLine(context.getString(R.string.words_report_word, word.arabic, word.id, word.meaning))
        if (reference != null) appendLine(context.getString(R.string.words_report_verse, reference.toString()))
        appendLine(context.getString(R.string.words_report_version, BuildConfigLite.version(context)))
        appendLine()
        appendLine(context.getString(R.string.words_report_problem))
        appendLine()
    }
    val intent = Intent(Intent.ACTION_SENDTO, "mailto:".toUri()).apply {
        putExtra(Intent.EXTRA_EMAIL, arrayOf(contact))
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, body)
    }
    try {
        context.startActivity(Intent.createChooser(intent, context.getString(R.string.words_report_chooser)))
    } catch (e: ActivityNotFoundException) {
        // The chooser itself says when no app can send it: this only happens on very stripped-down phones.
        AppLog.warn("No app to send the error report", e)
    }
}
