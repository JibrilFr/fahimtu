package io.github.jibrilfr.fahimtu.audio

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.data.UpdateDownloadState
import kotlin.math.roundToInt

/** What is being downloaded: the offline sounds, or the new version of the app. */
enum class DownloadKind { SOUNDS, UPDATE }

/**
 * A download in progress somewhere in the app, for the round button of the Home screen (decision of 17/12/2026 in
 * the evening). [progress] from 0 to 1; [paused]: the sounds wait for the Wi-Fi or a connection.
 */
data class GlobalDownload(val kind: DownloadKind, val progress: Float, val paused: Boolean = false) {
    val percent: Int get() = (progress * 100).roundToInt().coerceIn(0, 100)

    /** What TalkBack says: « Téléchargement en cours, 45 % » (with [percent] as argument). */
    @get:StringRes
    val descriptionRes: Int
        get() = if (paused) R.string.cd_audio_download_paused else R.string.cd_audio_download_in_progress

    val description: String
        @Composable @ReadOnlyComposable
        get() = stringResource(descriptionRes, percent)

    companion object {
        /**
         * The download to show, or null if nothing is downloading. The sounds come first (they can last more than an
         * hour, and the update card is already at the top of the Home screen); otherwise the update.
         */
        fun of(sounds: Map<String, DownloadState>, update: UpdateDownloadState): GlobalDownload? {
            val active = sounds.values.filter { it.active }
            if (active.isNotEmpty()) {
                return GlobalDownload(DownloadKind.SOUNDS, soundsProgress(sounds), paused = active.all { it.waitingForWifi })
            }
            if (update is UpdateDownloadState.InProgress) return GlobalDownload(DownloadKind.UPDATE, update.progress)
            return null
        }

        /**
         * The progress of the sounds: that of « Toute la récitation » if it is downloading (its own progress counts
         * the surahs), otherwise the least advanced download, as in the notification.
         */
        fun soundsProgress(sounds: Map<String, DownloadState>): Float {
            val active = sounds.filterValues { it.active }
            if (active.isEmpty()) return 0f
            active.entries.firstOrNull { it.key.endsWith(FULL_RECITATION_SUFFIX) }?.let { return it.value.progress }
            return active.values.minOf { it.progress }
        }

        /** The end of the key of the download « Toute la récitation » (stored value, see [Downloads]). */
        const val FULL_RECITATION_SUFFIX = ":tout"
    }
}
