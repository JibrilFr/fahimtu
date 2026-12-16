package io.github.jibrilfr.fahimtu

import android.content.Context

/** Version de l'appli lue dans le paquet installé (évite d'activer BuildConfig pour une seule valeur). */
object BuildConfigLite {
    fun version(context: Context): String =
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "?"
}
