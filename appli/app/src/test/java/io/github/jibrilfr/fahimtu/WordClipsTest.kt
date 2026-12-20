package io.github.jibrilfr.fahimtu

import io.github.jibrilfr.fahimtu.audio.WordClips
import org.junit.Assert.assertEquals
import org.junit.Test

class WordClipsTest {
    @Test
    fun `the place of each word is read from the manifest`() {
        val text = """{"version": "2", "fichiers": [
            {"fichier": "mots/1.mp3", "taille": 10, "mot_debut_ms": 1770, "mot_fin_ms": 2220},
            {"fichier": "mots/12.mp3", "taille": 10, "mot_debut_ms": 0, "mot_fin_ms": 640}]}"""
        assertEquals(mapOf(1 to 1770..2220, 12 to 0..640), WordClips.parse(text))
    }

    @Test
    fun `the first version of the pack holds only the words`() {
        val text = """{"version": "1", "fichiers": [{"fichier": "mots/1.mp3", "taille": 10}]}"""
        assertEquals(emptyMap<Int, IntRange>(), WordClips.parse(text))
    }
}
