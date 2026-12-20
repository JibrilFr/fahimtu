package io.github.jibrilfr.fahimtu.audio

import io.github.jibrilfr.fahimtu.AppLog
import java.io.File
import java.io.IOException
import org.json.JSONException
import org.json.JSONObject

/**
 * Where each word is in its clip of the « Mots » pack: since version 2, a clip also holds the 2 words before and the word
 * after. The listening game plays only the word, otherwise one could not tell which one to guess.
 */
class WordClips(private val manifest: File) {
    private var readVersion = 0L
    private var bounds: Map<Int, IntRange> = emptyMap()

    /** Start and end of the word in its clip (ms); null if the clip holds only the word (version 1). Reads a file. */
    @Synchronized
    fun boundsOf(wordId: Int): IntRange? {
        val version = manifest.lastModified()
        if (version != readVersion) {
            bounds = read()
            readVersion = version
        }
        return bounds[wordId]
    }

    private fun read(): Map<Int, IntRange> = try {
        if (manifest.exists()) parse(manifest.readText()) else emptyMap()
    } catch (e: IOException) {
        AppLog.warn("Manifest of the words pack could not be read", e)
        emptyMap()
    } catch (e: JSONException) {
        AppLog.warn("Manifest of the words pack is damaged", e)
        emptyMap()
    }

    companion object {
        /** The keys are those of the manifest written by pipeline/audio/pack_words.py (in French). */
        fun parse(text: String): Map<Int, IntRange> {
            val files = JSONObject(text).getJSONArray("fichiers")
            return buildMap {
                for (i in 0 until files.length()) {
                    val f = files.getJSONObject(i)
                    val id = f.getString("fichier").substringAfterLast('/').substringBefore('.').toIntOrNull() ?: continue
                    if (f.has("mot_debut_ms") && f.has("mot_fin_ms")) put(id, f.getInt("mot_debut_ms")..f.getInt("mot_fin_ms"))
                }
            }
        }
    }
}
