package io.github.jibrilfr.fahimtu.ui

import android.annotation.SuppressLint
import android.content.res.Configuration
import android.content.res.Resources
import androidx.annotation.PluralsRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalResources
import io.github.jibrilfr.fahimtu.R
import java.util.Locale
import java.util.WeakHashMap

/**
 * Number agreement (`<plurals>` of strings.xml) with the rules of the language the texts are written in
 * ([R.string.app_text_language]), not the phone's. Android chooses the form with the phone's language: on a phone
 * set to English, « 0 » would take the plural (« 0 mots »), whereas in French 0 and 1 are singular (« 0 mot »).
 * Use [pluralText] in Compose and [quantityText] elsewhere, never `pluralStringResource`/`getQuantityString`.
 */
fun Resources.quantityText(@PluralsRes id: Int, count: Int, vararg args: Any): String = inTextLanguage().getQuantityString(id, count, *args)

/** [quantityText] for Compose: `pluralText(R.plurals.x, n, n)`. */
@Composable
fun pluralText(@PluralsRes id: Int, count: Int, vararg args: Any): String = LocalResources.current.quantityText(id, count, *args)

private val textLanguageResources = WeakHashMap<Configuration, Resources>()

/**
 * These resources, seen with the language of the texts (themselves if the phone already uses it).
 * The language is only used to choose the plural form, nothing is downloaded: Lint's warning about app bundles does not apply.
 */
@SuppressLint("AppBundleLocaleChanges")
private fun Resources.inTextLanguage(): Resources {
    val language = getString(R.string.app_text_language)
    if (configuration.locales[0].language == language) return this
    return synchronized(textLanguageResources) {
        textLanguageResources.getOrPut(Configuration(configuration)) {
            val textConfiguration = Configuration(configuration).apply { setLocale(Locale.forLanguageTag(language)) }
            // Only used to choose the plural form: the texts themselves are the same.
            @Suppress("DEPRECATION")
            Resources(assets, displayMetrics, textConfiguration)
        }
    }
}
