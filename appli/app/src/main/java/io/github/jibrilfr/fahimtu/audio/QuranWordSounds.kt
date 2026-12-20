package io.github.jibrilfr.fahimtu.audio

import android.content.Context
import io.github.jibrilfr.fahimtu.data.WordDatabase
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The Quran read word by word (QuranHive, CC BY 4.0): each word said on its own, as it is written in its verse.
 *
 * All the words would take more than 500 MB, so only those that are listened to are downloaded: one file per surah is
 * published, the words one after the other, and the app asks for the bytes it needs. Their sizes are in the app
 * (`mots_coran.idx`, written by pipeline/audio/quran_words.py). The words already heard stay in the cache of the phone.
 */
class QuranWordSounds(private val context: Context, private val database: WordDatabase) {
    private val sizes: IntArray by lazy { readSizes(context.assets.open(INDEX_FILE).use { it.readBytes() }) }

    private fun file(surah: Int, verse: Int, position: Int) =
        File(context.cacheDir, "mots-coran/%03d/%03d_%03d.mp3".format(Locale.ROOT, surah, verse, position))

    /**
     * The sounds of the words [range] of a verse, by position (from 1), downloaded if needed. Words without a sound are left
     * out. Null if they are not on the phone and may not be downloaded ([mayDownload] false).
     */
    @Throws(IOException::class)
    suspend fun files(surah: Int, verse: Int, range: IntRange, mayDownload: Boolean): Map<Int, File>? = withContext(Dispatchers.IO) {
        val surahStart = database.wordCountBefore(surah, 1)
        val verseStart = database.wordCountBefore(surah, verse)
        val places = range.associateWith { placeOf(sizes, surahStart, verseStart + it - 1) }.filterValues { !it.isEmpty() }
        val missing = places.keys.filter { !file(surah, verse, it).exists() }
        if (missing.isNotEmpty()) {
            if (!mayDownload) return@withContext null
            // One request from the first to the last missing word: they follow each other in the file.
            val first = places.getValue(missing.first()).first
            val data = download(surah, first..places.getValue(missing.last()).last)
            missing.forEach { p ->
                val place = places.getValue(p)
                val target = file(surah, verse, p)
                target.parentFile?.mkdirs()
                val partial = File(target.path + ".part")
                partial.writeBytes(data.copyOfRange((place.first - first).toInt(), (place.last - first + 1).toInt()))
                if (!partial.renameTo(target)) throw IOException("renommage impossible")
            }
        }
        places.mapValues { (p, _) -> file(surah, verse, p) }
    }

    private fun download(surah: Int, bytes: LongRange): ByteArray {
        var address = BASE_URL.format(Locale.ROOT, surah)
        // GitHub redirects the Releases to another domain.
        repeat(MAX_HOPS) {
            val connection = (URL(address).openConnection() as HttpURLConnection).apply {
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                instanceFollowRedirects = false
                setRequestProperty("User-Agent", "Fahimtu")
                setRequestProperty("Range", "bytes=${bytes.first}-${bytes.last}")
            }
            try {
                val code = connection.responseCode
                if (code in 300..399) {
                    address = connection.getHeaderField("Location") ?: throw IOException("redirection sans adresse")
                } else {
                    // 200 would be the whole surah: refused.
                    if (code != HttpURLConnection.HTTP_PARTIAL) throw IOException("réponse $code")
                    val data = connection.inputStream.use { it.readBytes() }
                    if (data.size.toLong() != bytes.last - bytes.first + 1) throw IOException("réponse incomplète")
                    return data
                }
            } finally {
                connection.disconnect()
            }
        }
        throw IOException("trop de redirections")
    }

    companion object {
        private const val INDEX_FILE = "mots_coran.idx"

        /** The sizes of the index go with this release: a new one needs a new index. */
        private const val BASE_URL = "https://github.com/JibrilFr/fahimtu-audio/releases/download/mots-coran-v1/%03d.mp3s"
        private const val TIMEOUT_MS = 10_000
        private const val MAX_HOPS = 5

        /** The index: 3 bytes per word of the Quran, big-endian (0: no sound). */
        fun readSizes(data: ByteArray): IntArray = IntArray(data.size / 3) { i ->
            (0..2).fold(0) { size, b -> (size shl 8) or (data[3 * i + b].toInt() and 0xFF) }
        }

        /** The bytes of the word number [word] (from 0, in the whole Quran) in the file of its surah; empty without a sound. */
        fun placeOf(sizes: IntArray, surahStart: Int, word: Int): LongRange {
            var start = 0L
            for (i in surahStart until word) start += sizes[i]
            return start until start + sizes[word]
        }
    }
}
