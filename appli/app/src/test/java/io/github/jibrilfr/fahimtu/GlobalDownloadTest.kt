package io.github.jibrilfr.fahimtu

import io.github.jibrilfr.fahimtu.audio.DownloadKind
import io.github.jibrilfr.fahimtu.audio.DownloadState
import io.github.jibrilfr.fahimtu.audio.GlobalDownload
import io.github.jibrilfr.fahimtu.data.UpdateDownloadState
import io.github.jibrilfr.fahimtu.data.UpdateNotification
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The Home download button and the update notification (decisions of 17/12/2026 in the evening). */
class GlobalDownloadTest {
    @Test
    fun `nothing downloading, no button`() {
        assertNull(GlobalDownload.of(emptyMap(), UpdateDownloadState.Idle))
        // Finished or stopped downloads do not count, nor an update already downloaded.
        assertNull(GlobalDownload.of(mapOf("mots" to DownloadState(progress = 1f)), UpdateDownloadState.Ready("0.3.0")))
    }

    @Test
    fun `the sounds show the least advanced download`() {
        val d = GlobalDownload.of(
            mapOf("mots" to DownloadState(0.8f, active = true), "alphabet" to DownloadState(0.45f, active = true)),
            UpdateDownloadState.Idle
        )
        assertEquals(DownloadKind.SOUNDS, d?.kind)
        assertEquals(45, d?.percent)
        assertEquals(R.string.cd_audio_download_in_progress, d?.descriptionRes)
    }

    @Test
    fun `the full recitation counts its own progress`() {
        val sounds = mapOf(
            "rec:ALAFASY:tout" to DownloadState(0.3f, active = true),
            "rec:ALAFASY:2" to DownloadState(0.05f, active = true)
        )
        assertEquals(0.3f, GlobalDownload.soundsProgress(sounds), 0.0001f)
    }

    @Test
    fun `the sounds come before the update, which shows alone otherwise`() {
        val update = UpdateDownloadState.InProgress("0.3.0", 0.6f)
        assertEquals(DownloadKind.SOUNDS, GlobalDownload.of(mapOf("mots" to DownloadState(0.1f, active = true)), update)?.kind)
        val alone = GlobalDownload.of(emptyMap(), update)
        assertEquals(DownloadKind.UPDATE, alone?.kind)
        assertEquals(60, alone?.percent)
    }

    @Test
    fun `sounds waiting for the wifi are said paused`() {
        val d = GlobalDownload.of(mapOf("mots" to DownloadState(0.2f, active = true, waitingForWifi = true)), UpdateDownloadState.Idle)
        assertTrue(d?.paused == true)
        assertEquals(20, d?.percent)
        assertEquals(R.string.cd_audio_download_paused, d?.descriptionRes)
    }

    @Test
    fun `the update notification shows the progress, then that it is ready`() {
        val inProgress = UpdateNotification.contentOf(UpdateDownloadState.InProgress("0.3.0", 0.45f))
        assertEquals(R.string.notif_update_text_downloading, inProgress?.text)
        assertEquals(45, inProgress?.textArgument)
        assertEquals(45, inProgress?.percent)
        val ready = UpdateNotification.contentOf(UpdateDownloadState.Ready("0.3.0"))
        assertEquals(R.string.notif_update_text_ready, ready?.text)
        assertEquals("0.3.0", ready?.textArgument)
        assertNull(ready?.percent)
        assertNull(UpdateNotification.contentOf(UpdateDownloadState.Failed("0.3.0")))
        assertNull(UpdateNotification.contentOf(UpdateDownloadState.Idle))
    }
}
