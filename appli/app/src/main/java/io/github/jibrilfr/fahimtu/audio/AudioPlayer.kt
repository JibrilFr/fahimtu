package io.github.jibrilfr.fahimtu.audio

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes as AndroidAudioAttributes
import android.media.MediaPlayer
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import androidx.annotation.OptIn
import androidx.annotation.StringRes
import androidx.core.net.toUri
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import androidx.media3.extractor.DefaultExtractorsFactory
import io.github.jibrilfr.fahimtu.AppLog
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.data.Reference
import io.github.jibrilfr.fahimtu.data.VerseTiming
import io.github.jibrilfr.fahimtu.data.WordDatabase
import java.io.File
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Where the recitation stands: current verse and word. */
data class RecitationState(
    val surah: Int,
    val verse: Int,
    val word: Int? = null,
    val playing: Boolean = false,
    val loading: Boolean = false,
    val error: String? = null,
    /** The error comes from the network: offer to download the recitation. */
    val offline: Boolean = false,
    /** The reciter being heard (it may differ from the setting if it was changed during playback). */
    val reciter: Reciter = Reciter.ALAFASY
)

/** Result of a request to hear a word in its verse. */
enum class WordPlayback { STARTED, OFFLINE, NO_TIMING }

/**
 * Verse-by-verse recitation, "like a music app" (specification, §16): a Media3 player
 * that chains the verses without gaps, keeps the audio focus (pause during a call or when another app
 * plays sound), pauses if the headphones are unplugged, and keeps going once the app is left thanks to
 * [RecitationService] (notification Pause / Resume, previous / next verse, Stop, also on the lock screen).
 *
 * Downloaded file if it exists, otherwise online playback. Everything happens on the main thread.
 */
@OptIn(UnstableApi::class)
class AudioPlayer(private val context: Context, private val database: WordDatabase) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val mutableState = MutableStateFlow<RecitationState?>(null)
    val state: StateFlow<RecitationState?> = mutableState.asStateFlow()

    private var reciter = Reciter.ALAFASY
    private var surah = 0

    /** First verse of the playlist: item i of the player is verse firstVerse + i. */
    private var firstVerse = 1
    private var lastVerse = 1
    private var timings: Map<Int, VerseTiming> = emptyMap()
    private var tracking: Job? = null
    private var startJob: Job? = null

    /** Pause tapped before the player received its verses. */
    private var pausedBeforeStart = false

    /**
     * Called for each verse really heard (playing, not loading nor in error), wherever one is
     * in the app: « Reprendre » (Quran tab) thus follows the listening, even from another tab or with the app left.
     *
     * Specific to one recitation: [play] resets it to null (a verse heard from a word's page does not move
     * « Reprendre »). The Quran tab sets it right after starting its own; « Réessayer » keeps it.
     */
    var onVerseHeard: ((surah: Int, verse: Int) -> Unit)? = null

    /** The last verse reported to [onVerseHeard]; reset on each pause (resuming counts again). */
    private var reportedVerse: Pair<Int, Int>? = null

    private fun reportVerse() {
        val p = exoPlayerOrNull ?: return
        if (!p.isPlaying || p.mediaItemCount == 0 || mutableState.value?.error != null) return
        val v = surah to currentVerse()
        if (v == reportedVerse) return
        reportedVerse = v
        onVerseHeard?.invoke(v.first, v.second)
    }

    /** The Media3 player, created on first use on the main thread (the only one allowed to touch it). */
    private var exoPlayerOrNull: ExoPlayer? = null
    val exoPlayer: ExoPlayer
        get() = exoPlayerOrNull ?: createExoPlayer(focus = true).also {
            it.addListener(listener)
            exoPlayerOrNull = it
        }

    /** True if the player already exists (the service does not create it for nothing). */
    val hasExoPlayer: Boolean get() = exoPlayerOrNull != null

    private fun createExoPlayer(focus: Boolean): ExoPlayer {
        // Short timeouts: without network, warn within a few seconds instead of 40 s of silence.
        val http = DefaultHttpDataSource.Factory()
            .setConnectTimeoutMs(NETWORK_TIMEOUT_MS).setReadTimeoutMs(NETWORK_TIMEOUT_MS)
            .setUserAgent("Fahimtu")
        val extractors = DefaultExtractorsFactory().setConstantBitrateSeekingEnabled(true)
        val sources = DefaultMediaSourceFactory(DefaultDataSource.Factory(context, http), extractors)
            .setLoadErrorHandlingPolicy(DefaultLoadErrorHandlingPolicy(1))
        return ExoPlayer.Builder(context)
            .setMediaSourceFactory(sources)
            .setAudioAttributes(
                AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_SPEECH).build(),
                focus
            )
            .setHandleAudioBecomingNoisy(focus)
            .setWakeMode(if (focus) C.WAKE_MODE_NETWORK else C.WAKE_MODE_NONE)
            .build()
    }

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            if (player.playbackState == Player.STATE_ENDED) {
                stop()
                return
            }
            if (events.contains(Player.EVENT_IS_PLAYING_CHANGED)) {
                if (player.isPlaying) {
                    track()
                } else {
                    tracking?.cancel()
                    reportedVerse = null
                }
            }
            updateState()
            reportVerse()
        }

        override fun onPlayerError(error: PlaybackException) {
            tracking?.cancel()
            val network = error.errorCode in NETWORK_ERRORS
            val s = mutableState.value ?: return
            mutableState.value = s.copy(
                verse = currentVerse(),
                word = null,
                playing = false,
                loading = false,
                offline = network,
                error = context.getString(if (network) NO_CONNECTION else R.string.audio_recitation_failed)
            )
        }
    }

    private fun currentVerse(): Int = firstVerse + (exoPlayerOrNull?.currentMediaItemIndex ?: 0)

    private fun updateState() {
        val p = exoPlayerOrNull ?: return
        val s = mutableState.value ?: return
        if (s.error != null || p.mediaItemCount == 0) return
        val v = currentVerse()
        mutableState.value = s.copy(
            verse = v,
            word = if (v == s.verse) s.word else null,
            playing = p.playWhenReady,
            loading = p.playWhenReady && p.playbackState == Player.STATE_BUFFERING
        )
    }

    /** Recites from [from] to [to] (included). */
    fun play(surah: Int, from: Int, to: Int, reciter: Reciter) {
        // Keep the service (and its notification): the new playback takes it over right away.
        stop(service = false)
        stopShortSounds()
        this.reciter = reciter
        this.surah = surah
        this.firstVerse = from
        this.lastVerse = to
        pausedBeforeStart = false
        reportedVerse = null
        onVerseHeard = null
        val allLocal = (from..to).all { localFile(it) != null }
        // No network and no download: say so right away.
        if (!allLocal && !isOnline()) {
            stopRecitationService()
            mutableState.value = RecitationState(surah, from, error = context.getString(NO_CONNECTION), offline = true, reciter = reciter)
            return
        }
        mutableState.value = RecitationState(surah, from, playing = true, loading = true, reciter = reciter)
        val name = database.surahs.getOrNull(surah - 1)?.name ?: context.getString(R.string.audio_surah_fallback, surah)
        val items = (from..to).map { v ->
            val title = context.getString(R.string.audio_media_title, name, v)
            MediaItem.Builder()
                .setMediaId("$surah:$v")
                .setUri(localFile(v)?.let { Uri.fromFile(it) } ?: reciter.url(surah, v).toUri())
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(title)
                        .setArtist(reciter.label)
                        .setAlbumTitle("Fahimtu")
                        .setDisplayTitle(title)
                        .build()
                )
                .build()
        }
        startJob = scope.launch {
            timings = reciter.timingKey?.let { r -> withContext(Dispatchers.IO) { database.timings(r, surah) } } ?: emptyMap()
            val p = exoPlayer
            p.setMediaItems(items)
            p.prepare()
            p.playWhenReady = !pausedBeforeStart
            // The service keeps the recitation alive once the app is left and shows the notification.
            startRecitationService()
        }
    }

    fun pause() {
        // Pause requested during preparation (timing being read): the player does not have its
        // verses yet, it will start paused instead of ignoring the request.
        if (startJob?.isActive == true) {
            pausedBeforeStart = true
            mutableState.value = mutableState.value?.copy(playing = false, loading = false)
            return
        }
        exoPlayerOrNull?.pause()
        updateState()
    }

    fun resume() {
        if (startJob?.isActive == true) {
            pausedBeforeStart = false
            mutableState.value = mutableState.value?.copy(playing = true, loading = true)
            return
        }
        val p = exoPlayerOrNull ?: return
        val s = mutableState.value ?: return
        if (s.error != null) {
            retry()
            return
        }
        stopShortSounds()
        if (p.playbackState == Player.STATE_IDLE) p.prepare()
        p.play()
    }

    /** After an error: resumes at the verse that failed (not at the start), up to the same last verse. */
    fun retry() {
        val s = mutableState.value ?: return
        val callback = onVerseHeard
        play(s.surah, s.verse, maxOf(lastVerse, s.verse), s.reciter)
        onVerseHeard = callback
    }

    /** Stops the recitation; [service]: also closes the service and its notification. */
    fun stop(service: Boolean = true) {
        startJob?.cancel()
        tracking?.cancel()
        exoPlayerOrNull?.let {
            it.stop()
            it.clearMediaItems()
        }
        mutableState.value = null
        if (service) stopRecitationService()
    }

    private fun startRecitationService() {
        try {
            context.startService(Intent(context, RecitationService::class.java))
        } catch (e: IllegalStateException) {
            // Android refuses when the app is in the background: the recitation still plays, without its notification.
            AppLog.warn("Recitation service not started", e)
        } catch (e: SecurityException) {
            AppLog.warn("Recitation service not started", e)
        }
    }

    private fun stopRecitationService() {
        try {
            context.stopService(Intent(context, RecitationService::class.java))
        } catch (e: SecurityException) {
            // Nothing to undo: the service stops with the app anyway.
            AppLog.warn("Recitation service not stopped", e)
        }
    }

    /** The downloaded file of a verse, if it exists. */
    private fun localFile(v: Int): File? = reciter.file(context, surah, v).takeIf { it.exists() && it.length() > 0 }

    /** Is an Internet connection available? */
    fun isOnline(): Boolean {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return true
        val network = cm.activeNetwork ?: return false
        return cm.getNetworkCapabilities(network)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
    }

    /** Follows the playback position to light up the recited word. */
    private fun track() {
        tracking?.cancel()
        tracking = scope.launch {
            while (isActive) {
                val p = exoPlayerOrNull
                if (p != null && p.isPlaying) {
                    val v = currentVerse()
                    val pos = p.currentPosition
                    val word = timings[v]?.words?.firstOrNull { pos in it.second..it.third }?.first
                    val s = mutableState.value
                    if (s != null && s.error == null && (s.word != word || s.verse != v)) {
                        mutableState.value = s.copy(verse = v, word = word, loading = false)
                    }
                    reportVerse()
                }
                delay(50)
            }
        }
    }

    // ------------------------------------------------------------------ a word as it is recited in its verse

    private var clip: ExoPlayer? = null

    /** The request (see [shortSoundGeneration]) that [clip] is playing: its end must not hide the sound that followed it. */
    private var clipGeneration = 0

    private val mutableShortSound = MutableStateFlow<ShortSound?>(null)

    /** The short sound being played, null when there is none. */
    val shortSound: StateFlow<ShortSound?> = mutableShortSound.asStateFlow()

    private val clipListener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            val over = player.playbackState == Player.STATE_ENDED || player.playerError != null
            if (over && clipGeneration == shortSoundGeneration) mutableShortSound.value = null
        }
    }

    /**
     * Changes on each stop of the short sounds: a word requested just before leaving the app (timing still
     * being read) does not start once the app is in the background.
     */
    private var shortSoundGeneration = 0

    /**
     * Immediately stops the short sounds (word, word cut out of the verse, alphabet letter). Called when
     * leaving the app: they are not media, they do not continue in the background. The recitation does continue
     * (its service and its notification keep it alive).
     */
    fun stopShortSounds() {
        shortSoundGeneration++
        clip?.stop()
        wordPlayer?.release()
        wordPlayer = null
        mutableShortSound.value = null
    }

    /** Only one sound at a time: the recitation pauses, the previous short sound stops. */
    private fun begin(sound: ShortSound) {
        if (mutableState.value?.playing == true) pause()
        stopShortSounds()
        mutableShortSound.value = sound
    }

    private fun playClip(source: Uri, startMs: Int, endMs: Int) {
        val p = clip ?: createExoPlayer(focus = false).also {
            it.addListener(clipListener)
            clip = it
        }
        clipGeneration = shortSoundGeneration
        val part = MediaItem.ClippingConfiguration.Builder()
            .setStartPositionMs(startMs.toLong()).setEndPositionMs(endMs.toLong()).build()
        p.setMediaItem(MediaItem.Builder().setUri(source).setClippingConfiguration(part).build())
        p.prepare()
        p.play()
    }

    /**
     * Plays a word of the verse, cut out of the recitation thanks to the word-by-word timing, with the words around it
     * (see [partAround]): the word is heard exactly as in the verse (and not its base form).
     */
    suspend fun playWordInVerse(ref: Reference, reciter: Reciter): WordPlayback {
        val position = ref.position ?: return WordPlayback.NO_TIMING
        val key = reciter.timingKey ?: return WordPlayback.NO_TIMING
        val generation = ++shortSoundGeneration
        val part = withContext(Dispatchers.IO) { database.timings(key, ref.surah)[ref.verse] }?.partAround(position)
            ?: return WordPlayback.NO_TIMING
        val f = reciter.file(context, ref.surah, ref.verse).takeIf { it.exists() && it.length() > 0 }
        if (f == null && !isOnline()) return WordPlayback.OFFLINE
        // The app was left, or another sound was asked for, while the timing was being read: play nothing any more.
        if (generation != shortSoundGeneration) return WordPlayback.STARTED
        begin(ShortSound.VerseWord(ref))
        // A breath of margin at the end: the last word is not cut sharply.
        playClip(f?.let { Uri.fromFile(it) } ?: reciter.url(ref.surah, ref.verse).toUri(), part.first, part.last + 120)
        return WordPlayback.STARTED
    }

    // ------------------------------------------------------------------ the sound of a word (« Mots » pack)

    private var wordPlayer: MediaPlayer? = null

    /** The sound of a word in the « Mots » pack (folder `packs/mots/` on the phone: must not change). */
    fun wordFile(wordId: Int) = File(context.filesDir, "packs/mots/$wordId.mp3")

    private val wordClips = WordClips(File(context.filesDir, "packs/mots/manifest.json"))

    /** [wordOnly]: without the words around it (see [WordClips]). */
    fun playWord(wordId: Int, wordOnly: Boolean = false): Boolean {
        val f = wordFile(wordId)
        if (!f.exists()) return false
        begin(ShortSound.Word(wordId, wordOnly))
        if (wordOnly) playOnlyWord(f, wordId) else playWholeClip(f)
        return true
    }

    private fun playOnlyWord(f: File, wordId: Int) {
        val generation = shortSoundGeneration
        scope.launch {
            val bounds = withContext(Dispatchers.IO) { wordClips.boundsOf(wordId) }
            // Another sound was asked for, or the app was left, while the bounds were being read.
            if (generation != shortSoundGeneration) return@launch
            if (bounds == null) playWholeClip(f) else playClip(Uri.fromFile(f), bounds.first, bounds.last)
        }
    }

    private fun playWholeClip(f: File) {
        wordPlayer = shortSoundPlayer(f) {
            setAudioAttributes(AndroidAudioAttributes.Builder().setUsage(AndroidAudioAttributes.USAGE_MEDIA).build())
        }
        if (wordPlayer == null) mutableShortSound.value = null
    }

    /** Plays any sound file (alphabet sounds). */
    fun playFile(f: File) {
        if (!f.exists()) return
        begin(ShortSound.LetterSound(f.path))
        wordPlayer = shortSoundPlayer(f)
        if (wordPlayer == null) mutableShortSound.value = null
    }

    /**
     * A player for a short sound file, started as soon as it is ready and released at the end. Null if the file cannot
     * be read (damaged download): the sound is skipped, the rest of the screen keeps working.
     */
    private fun shortSoundPlayer(f: File, configure: MediaPlayer.() -> Unit = {}): MediaPlayer? {
        val p = MediaPlayer()
        return try {
            p.configure()
            p.setDataSource(f.path)
            p.setOnCompletionListener {
                it.release()
                if (wordPlayer == it) {
                    wordPlayer = null
                    mutableShortSound.value = null
                }
            }
            // Without its own answer, MediaPlayer then calls the completion listener, which releases it.
            p.setOnErrorListener { _, what, extra ->
                AppLog.warn("Sound ${f.name} could not be played ($what, $extra)")
                false
            }
            p.setOnPreparedListener { it.start() }
            p.prepareAsync()
            p
        } catch (e: IOException) {
            AppLog.warn("Sound ${f.name} could not be read", e)
            p.release()
            null
        } catch (e: IllegalStateException) {
            AppLog.warn("Sound ${f.name} could not be prepared", e)
            p.release()
            null
        }
    }

    companion object {
        /** The message without a connection (also shown by the sound button of a verse word). */
        @StringRes
        val NO_CONNECTION = R.string.audio_no_connection
        private const val NETWORK_TIMEOUT_MS = 8_000

        private val NETWORK_ERRORS = setOf(
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT,
            PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS,
            PlaybackException.ERROR_CODE_TIMEOUT,
            PlaybackException.ERROR_CODE_IO_UNSPECIFIED
        )
    }
}
