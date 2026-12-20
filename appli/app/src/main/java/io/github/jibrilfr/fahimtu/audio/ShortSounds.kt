package io.github.jibrilfr.fahimtu.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import androidx.annotation.OptIn
import androidx.core.net.toUri
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.SilenceMediaSource
import io.github.jibrilfr.fahimtu.AppLog
import io.github.jibrilfr.fahimtu.data.Reference
import io.github.jibrilfr.fahimtu.data.WordDatabase
import java.io.File
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The short sounds: a word (in its verse or on its own), a verse said word by word, a letter. One at a time, and never
 * over the recitation ([pauseRecitation]). Everything happens on the main thread ([scope]).
 */
@OptIn(UnstableApi::class)
class ShortSounds(
    private val context: Context,
    private val database: WordDatabase,
    private val scope: CoroutineScope,
    private val createPlayer: () -> ExoPlayer,
    private val isOnline: () -> Boolean,
    private val pauseRecitation: () -> Unit
) {
    private val quranWords = QuranWordSounds(context, database)

    private val mutableCurrent = MutableStateFlow<ShortSound?>(null)

    /** The short sound being played, null when there is none. */
    val current: StateFlow<ShortSound?> = mutableCurrent.asStateFlow()

    private val mutableSpokenPosition = MutableStateFlow<Int?>(null)

    /** In a verse said word by word, the position of the word being heard. */
    val spokenPosition: StateFlow<Int?> = mutableSpokenPosition.asStateFlow()

    /**
     * Changes on each request and each stop: a sound still being read or downloaded when another one is asked for, or
     * when the app is left, does not start afterwards.
     */
    private var generation = 0

    private var clip: ExoPlayer? = null

    /** The request that [clip] is playing: its end must not hide the sound that followed it. */
    private var clipGeneration = 0

    /** The positions of the words of the playlist, for a verse said word by word. */
    private var positions: List<Int> = emptyList()

    private val clipListener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            if (clipGeneration != generation) return
            if (player.playbackState == Player.STATE_ENDED || player.playerError != null) {
                stop()
            } else if (positions.isNotEmpty()) {
                // One silence out of two items: the word stays lit up during the silence that follows it.
                mutableSpokenPosition.value = positions.getOrNull(player.currentMediaItemIndex / 2)
            }
        }
    }

    /**
     * Immediately stops the short sounds. Also called when leaving the app: they are not media, they do not continue in
     * the background (the recitation does, with its notification).
     */
    fun stop() {
        generation++
        clip?.stop()
        wordPlayer?.release()
        wordPlayer = null
        positions = emptyList()
        mutableSpokenPosition.value = null
        mutableCurrent.value = null
    }

    /** Only one sound at a time: the recitation pauses, the previous short sound stops. Returns the number of the request. */
    private fun begin(sound: ShortSound): Int {
        pauseRecitation()
        stop()
        mutableCurrent.value = sound
        return generation
    }

    private fun play(sources: List<MediaSource>) {
        val p = clip ?: createPlayer().also {
            it.addListener(clipListener)
            clip = it
        }
        clipGeneration = generation
        p.setMediaSources(sources)
        p.prepare()
        p.play()
    }

    private val sourceFactory by lazy { DefaultMediaSourceFactory(context) }

    private fun source(item: MediaItem): MediaSource = sourceFactory.createMediaSource(item)

    private fun part(source: Uri, startMs: Int, endMs: Int): MediaItem = MediaItem.Builder().setUri(source).setClippingConfiguration(
        MediaItem.ClippingConfiguration.Builder().setStartPositionMs(startMs.toLong()).setEndPositionMs(endMs.toLong()).build()
    ).build()

    // ------------------------------------------------------------------ the words of the Quran

    /** Plays the word at [ref] on its own, exactly as it is written in the verse. From the Internet the first time. */
    suspend fun playSingleWord(ref: Reference): WordPlayback {
        val position = ref.position ?: return WordPlayback.NO_TIMING
        return playQuranWords(ShortSound.SingleWord(ref), ref, position..position)
    }

    /** Plays a whole verse word by word, with a short silence between the words. */
    suspend fun playWordByWord(surah: Int, verse: Int, wordCount: Int): WordPlayback =
        playQuranWords(ShortSound.WordByWord(surah, verse), Reference(surah, verse), 1..wordCount)

    private suspend fun playQuranWords(sound: ShortSound, verse: Reference, range: IntRange): WordPlayback {
        // The button becomes a square right away, even while the sound is being downloaded.
        val request = begin(sound)
        val files = try {
            quranWords.files(verse.surah, verse.verse, range, mayDownload = isOnline())
        } catch (e: IOException) {
            AppLog.warn("Words of ${verse.surah}:${verse.verse} not downloaded", e)
            null
        }
        if (request != generation) return WordPlayback.STARTED
        if (files.isNullOrEmpty()) {
            stop()
            return if (files == null) WordPlayback.OFFLINE else WordPlayback.NO_TIMING
        }
        positions = if (sound is ShortSound.WordByWord) files.keys.toList() else emptyList()
        play(
            files.values.flatMapIndexed { i, f ->
                // The silence is part of the playlist: stopping and starting the player again would double the gap.
                val silence = if (i > 0) listOf(SilenceMediaSource(WORD_GAP_US)) else emptyList()
                silence + source(MediaItem.fromUri(Uri.fromFile(f)))
            }
        )
        return WordPlayback.STARTED
    }

    /**
     * Plays a word of the verse, cut out of the recitation thanks to the word-by-word timing, with the words around it
     * (see [partAround]): the word is heard exactly as in the verse (and not its base form).
     */
    suspend fun playWordInVerse(ref: Reference, reciter: Reciter): WordPlayback {
        val position = ref.position ?: return WordPlayback.NO_TIMING
        val key = reciter.timingKey ?: return WordPlayback.NO_TIMING
        val request = ++generation
        val bounds = withContext(Dispatchers.IO) { database.timings(key, ref.surah)[ref.verse] }?.partAround(position)
            ?: return WordPlayback.NO_TIMING
        val f = reciter.file(context, ref.surah, ref.verse).takeIf { it.exists() && it.length() > 0 }
        if (f == null && !isOnline()) return WordPlayback.OFFLINE
        if (request != generation) return WordPlayback.STARTED
        begin(ShortSound.VerseWord(ref))
        val address = f?.let { Uri.fromFile(it) } ?: reciter.url(ref.surah, ref.verse).toUri()
        // A breath of margin at the end: the last word is not cut sharply.
        play(listOf(source(part(address, bounds.first, bounds.last + 120))))
        return WordPlayback.STARTED
    }

    // ------------------------------------------------------------------ the « Mots » pack

    private var wordPlayer: MediaPlayer? = null

    /** The sound of a word in the « Mots » pack (folder `packs/mots/` on the phone: must not change). */
    fun wordFile(wordId: Int) = File(context.filesDir, "packs/mots/$wordId.mp3")

    /** The same word said on its own: since version 3 of the pack. */
    fun singleWordFile(wordId: Int) = File(context.filesDir, "packs/mots/$wordId-seul.mp3")

    private val wordClips = WordClips(File(context.filesDir, "packs/mots/manifest.json"))

    /** [wordOnly]: on its own, without the words around it. False if the word has no sound. */
    fun playWord(wordId: Int, wordOnly: Boolean = false): Boolean {
        val f = wordFile(wordId)
        if (!f.exists()) return false
        begin(ShortSound.Word(wordId, wordOnly))
        val single = singleWordFile(wordId)
        when {
            !wordOnly -> playWholeFile(f)
            single.exists() -> playWholeFile(single)
            else -> playOnlyWord(f, wordId)
        }
        return true
    }

    /** With an older pack: the word cut out of its clip (see [WordClips]). */
    private fun playOnlyWord(f: File, wordId: Int) {
        val request = generation
        scope.launch {
            val bounds = withContext(Dispatchers.IO) { wordClips.boundsOf(wordId) }
            if (request != generation) return@launch
            if (bounds == null) playWholeFile(f) else play(listOf(source(part(Uri.fromFile(f), bounds.first, bounds.last))))
        }
    }

    /** Plays any sound file (alphabet sounds). */
    fun playFile(f: File) {
        if (!f.exists()) return
        begin(ShortSound.LetterSound(f.path))
        playWholeFile(f)
    }

    /**
     * Plays a sound file as soon as it is ready. If it cannot be read (damaged download), the sound is skipped, the rest
     * of the screen keeps working.
     */
    private fun playWholeFile(f: File) {
        val p = MediaPlayer()
        wordPlayer = p
        try {
            p.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build())
            p.setDataSource(f.path)
            p.setOnCompletionListener { if (wordPlayer == it) stop() else it.release() }
            // Without its own answer, MediaPlayer then calls the completion listener, which releases it.
            p.setOnErrorListener { _, what, extra ->
                AppLog.warn("Sound ${f.name} could not be played ($what, $extra)")
                false
            }
            p.setOnPreparedListener { it.start() }
            p.prepareAsync()
        } catch (e: IOException) {
            AppLog.warn("Sound ${f.name} could not be read", e)
            stop()
        } catch (e: IllegalStateException) {
            AppLog.warn("Sound ${f.name} could not be prepared", e)
            stop()
        }
    }

    private companion object {
        /** The silence between two words of a verse said word by word. */
        const val WORD_GAP_US = 500_000L
    }
}
