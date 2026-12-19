package io.github.jibrilfr.fahimtu

import io.github.jibrilfr.fahimtu.audio.DownloadState
import io.github.jibrilfr.fahimtu.audio.Pack
import io.github.jibrilfr.fahimtu.audio.PackGroup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The syllables and the letter names are one row of « Sons hors ligne » (decision of 19/12/2026). */
class PackGroupTest {
    private fun pack(id: String, size: Long, version: Int = 1) = Pack(id, id, "", version, "https://example.org/$id.zip", size, null)

    private val alphabet = pack("alphabet", 300)
    private val names = pack("noms", 100)
    private val words = pack("mots", 5000)
    private val group = PackGroup(listOf(alphabet, names))

    @Test
    fun `the letter names join the alphabet, the words stay apart`() {
        val rows = PackGroup.of(listOf(alphabet, names, words))
        assertEquals(listOf(group, PackGroup(listOf(words))), rows)
        assertEquals(listOf("alphabet", "mots"), rows.map { it.id })
        assertEquals(400L, rows.first().size)
        // Whatever the order of packs.json, the row keeps the identifier of the alphabet.
        assertEquals("alphabet", PackGroup.of(listOf(names, words, alphabet)).first().id)
    }

    @Test
    fun `only what is missing or outdated is downloaded`() {
        assertEquals(listOf(alphabet, names), group.toDownload { null })
        // The alphabet installed before the letter names existed: only the names are left to download.
        assertEquals(listOf(names), group.toDownload { id -> 1.takeIf { id == "alphabet" } })
        assertTrue(group.toDownload { 1 }.isEmpty())
        val newer = PackGroup(listOf(pack("alphabet", 300, version = 2), names))
        assertEquals(listOf("alphabet"), newer.toDownload { 1 }.map { it.id })
    }

    @Test
    fun `the progress counts both packs by their size`() {
        val both = mapOf("alphabet" to DownloadState(0.5f, active = true), "noms" to DownloadState(0.1f, active = true))
        assertEquals(0.4f, group.state(both) { false }!!.progress, 0.001f)
        // The names are done: the bar goes on from there instead of going back.
        val one = mapOf("alphabet" to DownloadState(0.5f, active = true))
        assertEquals(0.625f, group.state(one) { it == "noms" }!!.progress, 0.001f)
    }

    @Test
    fun `an error shows once nothing is downloading any more`() {
        val error = DownloadState(error = "Pas de connexion")
        val stillActive = group.state(mapOf("noms" to error, "alphabet" to DownloadState(0.2f, active = true))) { false }
        assertTrue(stillActive!!.active)
        assertNull(stillActive.error)
        assertEquals(error, group.state(mapOf("noms" to error)) { it == "alphabet" })
        assertNull(group.state(emptyMap()) { true })
    }

    @Test
    fun `the row is paused only if all its downloads are`() {
        val waiting = DownloadState(active = true, waitingForWifi = true, offline = true)
        val paused = group.state(mapOf("alphabet" to waiting, "noms" to waiting)) { false }!!
        assertTrue(paused.waitingForWifi && paused.offline)
        val mixed = group.state(mapOf("alphabet" to waiting, "noms" to DownloadState(0.3f, active = true))) { false }!!
        assertFalse(mixed.waitingForWifi || mixed.offline)
    }
}
