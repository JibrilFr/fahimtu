package io.github.jibrilfr.fahimtu

import android.content.Context

/** App version read from the installed package (avoids turning on BuildConfig for a single value). */
object BuildConfigLite {
    fun version(context: Context): String = context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "?"
}
