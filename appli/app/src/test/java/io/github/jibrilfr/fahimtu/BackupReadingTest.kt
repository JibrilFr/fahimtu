package io.github.jibrilfr.fahimtu

import io.github.jibrilfr.fahimtu.data.readBackupText
import io.github.jibrilfr.fahimtu.ui.settings.readBackup
import java.io.ByteArrayInputStream
import java.io.IOException
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Reading a backup chosen by the user: a bad file is refused with a logged cause, never silently. */
class BackupReadingTest {
    private val logged = mutableListOf<String>()
    private lateinit var previousSink: (Int, String, Throwable?) -> Unit

    @Before
    fun catchLogs() {
        previousSink = AppLog.sink
        AppLog.sink = { _, message, _ -> logged += message }
    }

    @After
    fun restoreLogs() {
        AppLog.sink = previousSink
    }

    private val validBackup = """
        {"format": "fahimtu-progression", "version": 1, "exporte_le": 1765900000000,
         "cartes": [{"mot_id": 1, "vu_le": 20400, "repetitions": 2}, {"mot_id": 2, "connu": true}, {"mot_id": 3}],
         "reponses": [{"moment": 1765900000000, "jour": 20400, "mot_id": 1, "note": 3, "type": "carte"}],
         "seances": [{"debut": 1765900000000, "jour": 20400}],
         "jours_actifs": [20400], "lecons": ["alphabet-1"]}
    """.trimIndent()

    @Test
    fun `a valid backup is read with its number of words seen`() {
        val backup = readBackup { validBackup }
        assertNotNull(backup)
        assertEquals(2, backup!!.seenWords)
        assertEquals(1765900000000L, backup.exportedAt)
        assertTrue(logged.isEmpty())
    }

    @Test
    fun `a backup cut in the middle is refused and logged`() {
        assertNull(readBackup { validBackup.take(validBackup.length / 2) })
        assertEquals(1, logged.size)
    }

    @Test
    fun `another JSON file is refused and logged`() {
        assertNull(readBackup { """{"format": "autre-chose", "cartes": []}""" })
        assertNull(readBackup { "[1, 2, 3]" })
        assertEquals(2, logged.size)
    }

    @Test
    fun `a damaged card is refused before anything is replaced`() {
        assertNull(readBackup { validBackup.replace("\"mot_id\": 1,", "\"mot_id\": \"un\",") })
        assertEquals(1, logged.size)
    }

    @Test
    fun `a file that cannot be opened is refused and logged`() {
        assertNull(readBackup { throw IOException("missing") })
        assertNull(readBackup { throw SecurityException("permission lost") })
        assertEquals(2, logged.size)
    }

    @Test
    fun `a file too large to be a backup is refused`() {
        val big = ByteArrayInputStream(ByteArray(2_000))
        assertTrue(runCatching { readBackupText(big, maxBytes = 1_000) }.exceptionOrNull() is IOException)
        assertNull(readBackup { readBackupText(ByteArrayInputStream(ByteArray(2_000)), maxBytes = 1_000) })
    }

    @Test
    fun `a file within the limit is read whole`() {
        val text = "é".repeat(100_000)
        assertEquals(text, readBackupText(ByteArrayInputStream(text.toByteArray()), maxBytes = 1_000_000))
    }
}
