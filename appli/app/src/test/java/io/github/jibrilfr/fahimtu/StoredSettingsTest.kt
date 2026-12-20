package io.github.jibrilfr.fahimtu

import io.github.jibrilfr.fahimtu.data.AppSettings
import io.github.jibrilfr.fahimtu.data.Palette
import io.github.jibrilfr.fahimtu.data.StoredSettings
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** A setting of the wrong type (backup edited by hand…) gives its default value, logged: never a crash at launch. */
class StoredSettingsTest {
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

    @Test
    fun `stored values of the right type are read`() {
        val s = StoredSettings.read(mapOf("objectif" to 120, "flou" to false, "taille_arabe" to 1.3f, "palette" to "EMERAUDE"))
        assertEquals(120, s.goal)
        assertFalse(s.blur)
        assertEquals(1.3f, s.arabicSize)
        assertEquals(Palette.EMERALD, s.palette)
        assertTrue(logged.isEmpty())
    }

    @Test
    fun `a stored value of the wrong type gives the default value, logged`() {
        val s = StoredSettings.read(mapOf("objectif" to "80", "flou" to 1, "palette" to 3, "rappel_heure_fixe" to 2.5f))
        val defaults = AppSettings()
        assertEquals(defaults.goal, s.goal)
        assertEquals(defaults.blur, s.blur)
        assertEquals(defaults.palette, s.palette)
        assertEquals(null, s.reminderFixedTime)
        assertEquals(4, logged.size)
    }

    @Test
    fun `a backup keeps only known settings with the right type`() {
        val backup = JSONObject(
            """{"objectif": "80", "rythme": 15, "taille_arabe": 1, "flou": "oui", "palette": "OR",
               "astuce_petits_mots_reportee_le": 20400, "rappel_heure_fixe": 7.5, "cle_inconnue": true, "mode": null}"""
        )
        val values = StoredSettings.fromBackup(backup)
        assertEquals(mapOf("rythme" to 15, "taille_arabe" to 1f, "palette" to "OR", "astuce_petits_mots_reportee_le" to 20400), values)
        // objectif, flou, rappel_heure_fixe, cle_inconnue, mode
        assertEquals(5, logged.size)
    }

    @Test
    fun `a backup read back gives the same settings`() {
        val values = StoredSettings.fromBackup(JSONObject("""{"objectif": 150, "taille_arabe": 1.2, "lecture_auto_sons": true}"""))
        val s = StoredSettings.read(values)
        assertEquals(150, s.goal)
        assertEquals(1.2f, s.arabicSize)
        assertTrue(s.autoPlaySounds)
    }

    @Test
    fun `the games whose rules were seen are read back`() {
        assertEquals(emptySet<String>(), StoredSettings.read(emptyMap<String, Any>()).gameRulesSeen)
        assertEquals(emptySet<String>(), StoredSettings.read(mapOf("regles_jeux_vues" to "")).gameRulesSeen)
        assertEquals(setOf("QUIZ", "PAIRES"), StoredSettings.read(mapOf("regles_jeux_vues" to "PAIRES,QUIZ")).gameRulesSeen)
    }

    @Test
    fun `the size of the Quran text follows the Arabic size until it has its own`() {
        assertEquals(1f, StoredSettings.read(emptyMap<String, Any>()).quranTextSize)
        assertEquals(1.3f, StoredSettings.read(mapOf("taille_arabe" to 1.3f)).quranTextSize)
        assertEquals(0.9f, StoredSettings.read(mapOf("taille_arabe" to 1.3f, "taille_coran" to 0.9f)).quranTextSize)
    }
}
