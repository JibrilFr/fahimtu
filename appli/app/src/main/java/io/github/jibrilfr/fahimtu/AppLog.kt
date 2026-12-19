package io.github.jibrilfr.fahimtu

import android.util.Log

/**
 * The app's logs, all under the same tag (in Logcat: `tag:Fahimtu`).
 *
 * Project rule (CONTRIBUTING.md): no error is swallowed in silence. When the app deliberately goes past an error (no network,
 * optional file missing, best-effort cleanup…), it records it here, with what failed and why it can continue.
 */
object AppLog {
    const val TAG = "Fahimtu"

    /** Where the lines go: Logcat. The unit tests replace it (android.util.Log does not run outside Android). */
    @Volatile
    internal var sink: (priority: Int, message: String, error: Throwable?) -> Unit = { priority, message, error ->
        when (priority) {
            Log.ERROR -> Log.e(TAG, message, error)
            Log.WARN -> Log.w(TAG, message, error)
            else -> Log.d(TAG, message, error)
        }
    }

    /** An error the app goes past on purpose: the user loses nothing, but it is worth knowing about. */
    fun warn(message: String, error: Throwable? = null) = sink(Log.WARN, message, error)

    /** An expected event that interrupts the normal path (network lost, Wi-Fi awaited…). */
    fun debug(message: String, error: Throwable? = null) = sink(Log.DEBUG, message, error)

    /** A failure the user is told about (message on screen), recorded with its cause. */
    fun error(message: String, error: Throwable? = null) = sink(Log.ERROR, message, error)
}
