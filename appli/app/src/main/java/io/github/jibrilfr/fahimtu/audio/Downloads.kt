package io.github.jibrilfr.fahimtu.audio

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.StatFs
import androidx.core.content.edit
import io.github.jibrilfr.fahimtu.AppLog
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.app
import java.io.File
import java.io.IOException
import java.net.URL
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import java.util.zip.ZipException
import java.util.zip.ZipInputStream
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONException
import org.json.JSONObject

/**
 * Downloads: the Alphabet packs (with the one of the letter names) and Mots (repository `JibrilFr/fahimtu-audio`),
 * and the full recitation surah by surah, directly from EveryAyah. Everything stays on the phone.
 *
 * Rules (audit of 16/12/2026):
 * - each file first arrives in a temporary file (`.part`), its size is checked (and its digest
 *   when it is known), then it is renamed: a file cut off on the way is never counted as good;
 * - « Wi-Fi uniquement »: the network is checked before each file and during the download; without an
 *   unmetered network, the download pauses and resumes on its own when the Wi-Fi comes back;
 * - « Arrêter » only stops: what is already downloaded stays;
 * - a foreground service ([DownloadService]) keeps the downloads alive if the app is left.
 *
 * The folders on the phone (`packs/`, `recitation/`) and the "packs" preferences (installed version of each pack)
 * come from the first version: they must not change.
 */
class Downloads(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val prefs = context.getSharedPreferences("packs", Context.MODE_PRIVATE)
    private val jobs = ConcurrentHashMap<String, Job>()

    /** The downloads allowed on mobile data this time only (« Télécharger quand même »). */
    private val mobileAllowed: MutableSet<String> = ConcurrentHashMap.newKeySet()

    /** The surahs deleted during « Toute la récitation »: skipped until the end of that download. */
    private val skippedSurahs = ConcurrentHashMap<String, MutableSet<Int>>()

    /** Incremented to wake up right away the downloads waiting for the Wi-Fi. */
    private val wakeUpSignal = MutableStateFlow(0)

    /** The built-in catalog, with its titles in the language of the phone. */
    private val defaultCatalog = builtInCatalog(context)

    private val mutableCatalog = MutableStateFlow(defaultCatalog)
    val catalog: StateFlow<List<Pack>> = mutableCatalog.asStateFlow()

    private val mutableStates = MutableStateFlow<Map<String, DownloadState>>(emptyMap())
    val states: StateFlow<Map<String, DownloadState>> = mutableStates.asStateFlow()

    /** Incremented on each change on the disk, to refresh the display. */
    private val fileDownloader = FileDownloader(::networkAllowed)

    private val mutableDiskVersion = MutableStateFlow(0)
    val diskVersion: StateFlow<Int> = mutableDiskVersion.asStateFlow()

    fun packDirectory(id: String) = File(context.filesDir, "packs/$id")

    fun installedVersion(id: String): Int? = prefs.getInt(id, -1).takeIf { it > 0 && packDirectory(id).exists() }

    fun isInstalled(id: String) = installedVersion(id) != null

    private val mutablePostponed = MutableStateFlow(System.currentTimeMillis() < prefs.getLong(POSTPONED_UNTIL, 0))

    /** « Plus tard » on the card of the corrected sounds: hidden for a few days. */
    val correctionsPostponed: StateFlow<Boolean> = mutablePostponed.asStateFlow()

    fun postponeCorrections() {
        prefs.edit { putLong(POSTPONED_UNTIL, System.currentTimeMillis() + POSTPONED_MS) }
        mutablePostponed.value = true
    }

    /** When the app opens: are there corrected sounds? Asked only if sounds are on the phone. */
    fun checkCorrections() {
        mutablePostponed.value = System.currentTimeMillis() < prefs.getLong(POSTPONED_UNTIL, 0)
        if (defaultCatalog.any { isInstalled(it.id) }) refreshCatalog()
    }

    /** Reads `packs-2.json` of the audio repository to know the latest versions (otherwise, the built-in catalog is kept). */
    fun refreshCatalog() {
        scope.launch {
            try {
                val text = URL(INDEX_URL).openConnection().apply {
                    connectTimeout = 8000
                    readTimeout = 8000
                }.getInputStream().use { it.readBytes().decodeToString() }
                val a = JSONObject(text).getJSONArray("packs")
                val packs = (0 until a.length()).map { i ->
                    val o = a.getJSONObject(i)
                    val default = defaultCatalog.firstOrNull { it.id == o.getString("id") }
                    // The field names of packs.json are those of the audio repository (in French).
                    Pack(
                        o.getString("id"),
                        o.optString("titre", default?.title ?: o.getString("id")),
                        o.optString("description", default?.description ?: ""),
                        o.getInt("version"),
                        o.getString("url"),
                        o.optLong("taille", 0),
                        o.optString("sha256").takeIf { it.isNotBlank() }
                    )
                }
                mutableCatalog.value = mergedCatalog(defaultCatalog, packs)
            } catch (e: IOException) {
                // No network: the built-in catalog stays, the next opening of the screen tries again.
                AppLog.debug("Sound catalog not refreshed (network)", e)
            } catch (e: JSONException) {
                // packs.json unreadable: the built-in catalog stays (its versions are always installable).
                AppLog.warn("Sound catalog unreadable, built-in catalog kept", e)
            }
        }
    }

    // ------------------------------------------------------------------ network

    /** True on an unmetered network (home Wi-Fi, Ethernet). A tethered connection does not count. */
    fun isOnWifi(): Boolean = try {
        isUnmeteredNetwork()
    } catch (e: SecurityException) {
        // Some phones refuse to describe the network. Unknown counts as mobile data: « Wi-Fi uniquement » is respected,
        // and « Télécharger quand même » stays possible.
        AppLog.warn("Network type unknown, counted as mobile data", e)
        false
    }

    private fun isUnmeteredNetwork(): Boolean {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return false
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
    }

    /** True if there is a network, whatever it is. False in airplane mode or without any connection. */
    fun isConnected(): Boolean = try {
        val cm = context.getSystemService(ConnectivityManager::class.java)
        cm == null || cm.activeNetwork?.let { cm.getNetworkCapabilities(it) } != null
    } catch (e: SecurityException) {
        // Some phones refuse to describe the network: try anyway, a real absence of network gives a clear error.
        AppLog.warn("Network state unknown, counted as connected", e)
        true
    }

    /**
     * May this download use the current network? Without any network, no: it pauses
     * (« Pas de connexion ») and resumes on its own, instead of stopping on an error.
     */
    private fun networkAllowed(networkKey: String): Boolean =
        isConnected() && (!context.app.settings.current.wifiOnly || networkKey in mobileAllowed || isOnWifi())

    /** « Télécharger quand même »: this download may go through mobile data, this time only. */
    fun allowMobileData(key: String) {
        mobileAllowed += key
        wakeUpSignal.update { it + 1 }
    }

    /** Wakes up the paused downloads (after a setting change, for example). */
    fun wakeUp() = wakeUpSignal.update { it + 1 }

    /**
     * Waits for an allowed network. [onPause] is called back on each check, with "no network" or not:
     * the screen goes from « Pas de connexion » to « En attente du Wi-Fi » when airplane mode is turned off.
     */
    private suspend fun awaitNetwork(networkKey: String, onPause: (offline: Boolean) -> Unit) {
        while (!networkAllowed(networkKey)) {
            onPause(!isConnected())
            val before = wakeUpSignal.value
            withTimeoutOrNull(3000) { wakeUpSignal.first { it != before } }
        }
    }

    /**
     * Does [block] (one file) while respecting « Wi-Fi uniquement »: without an allowed network, calls [onPause] and waits
     * for it to come back. If the network drops during the file, wait, then start this file again.
     */
    private suspend fun withResume(networkKey: String, onPause: (offline: Boolean) -> Unit, block: suspend () -> Unit) {
        while (true) {
            if (!networkAllowed(networkKey)) awaitNetwork(networkKey, onPause)
            try {
                block()
                return
            } catch (e: NoWifiException) {
                // Wait for the Wi-Fi on the next round.
                AppLog.debug("Download $networkKey paused: no allowed network", e)
            } catch (e: IOException) {
                // A network drop with no Wi-Fi behind it: it is a pause, not an error.
                if (e is ZipException || networkAllowed(networkKey)) throw e
                AppLog.debug("Download $networkKey paused: network lost", e)
            }
        }
    }

    // ------------------------------------------------------------------ states and jobs

    private fun setState(id: String, s: DownloadState?) {
        mutableStates.update { if (s == null) it - id else it + (id to s) }
    }

    private fun diskChanged() = mutableDiskVersion.update { it + 1 }

    /** Launches [block] under the key [key], unless a download of the same name is already running. */
    private fun launchJob(key: String, block: suspend CoroutineScope.() -> Unit) {
        synchronized(jobs) {
            if (jobs[key]?.isActive == true) return
            // The "active" state is set right away: the service and the screen see it before the first byte.
            setState(key, DownloadState(active = true))
            val job = scope.launch(start = CoroutineStart.LAZY, block = block)
            jobs[key] = job
            job.invokeOnCompletion {
                jobs.remove(key, job)
                mobileAllowed -= key
            }
            job.start()
        }
        DownloadService.start(context)
    }

    /** Stops a download (pack or surah). What is already on the phone stays. */
    fun cancel(key: String) {
        jobs[key]?.cancel()
        setState(key, null)
    }

    /** Stops everything (« Arrêter » button of the notification). Nothing is deleted. */
    fun stopAll() {
        jobs.values.forEach { it.cancel() }
        mutableStates.update { s -> s.filterValues { !it.active } }
    }

    /** Short error message, in simple French, never technical. */
    private fun errorMessage(e: Throwable): String {
        val detail = e.message.orEmpty()
        return when {
            e is CorruptFileException || e is ZipException -> context.getString(R.string.audio_error_corrupt_file)
            detail.contains("ENOSPC") || detail.contains("No space", ignoreCase = true) -> context.getString(R.string.audio_error_no_space)
            e is ServerErrorException -> context.getString(R.string.audio_error_server)
            e is IOException -> context.getString(R.string.audio_error_no_connection)
            else -> context.getString(R.string.audio_error_failed)
        }
    }

    // ------------------------------------------------------------------ packs

    fun downloadPack(pack: Pack) {
        launchJob(pack.id) {
            val zip = File(context.cacheDir, "${pack.id}.zip")
            try {
                withResume(
                    pack.id,
                    onPause = { off -> setState(pack.id, DownloadState(active = true, waitingForWifi = true, offline = off)) }
                ) {
                    setState(pack.id, DownloadState(active = true))
                    fileDownloader.downloadFile(pack.url, zip, pack.id) { p -> setState(pack.id, DownloadState(p * 0.9f, true)) }
                }
                pack.sha256?.let { expected -> if (FileDownloader.sha256Of(zip) != expected) throw CorruptFileException() }
                val directory = packDirectory(pack.id)
                val temporary = File(directory.path + ".tmp")
                temporary.deleteRecursively()
                temporary.mkdirs()
                ZipInputStream(zip.inputStream().buffered()).use { z ->
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val entry = z.nextEntry ?: break
                        if (entry.isDirectory) continue
                        // The files are stored flat (name only): the folders of the zip are ignored.
                        val target = File(temporary, entry.name.substringAfterLast('/'))
                        if (!target.canonicalPath.startsWith(temporary.canonicalPath)) continue
                        target.outputStream().use { z.copyTo(it) }
                    }
                }
                currentCoroutineContext().ensureActive()
                directory.deleteRecursively()
                if (!temporary.renameTo(directory)) throw IOException("renommage impossible")
                prefs.edit { putInt(pack.id, pack.version) }
                setState(pack.id, null)
            } catch (e: CancellationException) {
                File(packDirectory(pack.id).path + ".tmp").deleteRecursively()
                setState(pack.id, null)
                throw e
            } catch (e: Exception) {
                // Any failure ends in a clear message on the pack's row (« Réessayer »): nothing half-installed stays.
                AppLog.error("Pack ${pack.id} not downloaded", e)
                File(packDirectory(pack.id).path + ".tmp").deleteRecursively()
                setState(pack.id, DownloadState(error = errorMessage(e)))
            } finally {
                zip.delete()
                diskChanged()
            }
        }
    }

    fun deletePack(id: String) {
        jobs[id]?.cancel()
        packDirectory(id).deleteRecursively()
        prefs.edit { remove(id) }
        setState(id, null)
        diskChanged()
    }

    // ------------------------------------------------------------------ recitation, surah by surah

    fun recitationKey(r: Reciter, surah: Int) = "rec:${r.name}:$surah"

    fun fullRecitationKey(r: Reciter) = "rec:${r.name}:tout"

    fun recitationDirectory(r: Reciter) = File(context.filesDir, "recitation/${r.directory}")

    /** A surah is downloaded when all its verses are there (a file only appears once verified). */
    fun isSurahDownloaded(r: Reciter, surah: Int, verseCount: Int): Boolean =
        (1..verseCount).all { r.file(context, surah, it).let { f -> f.exists() && f.length() > 0 } }

    /**
     * The complete surahs on the phone and the space they take (number → bytes).
     * A single read of the folder: much faster than testing 6,236 files one by one. To call off the main thread.
     */
    fun surahsOnDevice(r: Reciter, surahs: List<Pair<Int, Int>>): Map<Int, Long> = recitationOnDevice(r, surahs).complete

    /**
     * The complete surahs and the started surahs (verses already received, and part of a verse left by
     * a sudden stop of the app). A single read of the folder. To call off the main thread.
     */
    fun recitationOnDevice(r: Reciter, surahs: List<Pair<Int, Int>>): RecitationOnDevice {
        val files = recitationDirectory(r).listFiles()?.filter { it.isFile }?.associate { it.name to it.length() }
            ?: return RecitationOnDevice(emptyMap(), emptyMap())
        return RecitationFiles.summary(files, surahs)
    }

    /** Downloads a single surah. */
    fun downloadSurah(r: Reciter, surah: Int, verseCount: Int) {
        val key = recitationKey(r, surah)
        launchJob(key) { downloadSurahNow(r, surah, verseCount, networkKey = key) }
    }

    /**
     * « Toute la récitation »: the [surahs] (number, number of verses) one after the other; those already there are
     * skipped. The overall progress (N / 114, percentage of verses) is in the state of [fullRecitationKey].
     * At the first error, stop: « Réessayer » resumes where it was.
     */
    fun downloadRecitation(r: Reciter, surahs: List<Pair<Int, Int>>) {
        val fullKey = fullRecitationKey(r)
        launchJob(fullKey) {
            val skipped: MutableSet<Int> = ConcurrentHashMap.newKeySet()
            skippedSurahs[fullKey] = skipped
            val totalVerses = surahs.sumOf { it.second }.coerceAtLeast(1)
            val present = surahsOnDevice(r, surahs)
            val done = AtomicInteger(present.size)
            // The verses already there (including those of a started surah) count in the percentage.
            val verses = AtomicInteger(
                surahs.sumOf { (s, n) -> (1..n).count { v -> r.file(context, s, v).let { it.exists() && it.length() > 0 } } }
            )
            var paused = false
            var offline = false

            fun update() = setState(
                fullKey,
                DownloadState(
                    verses.get() / totalVerses.toFloat(),
                    true,
                    waitingForWifi = paused,
                    done = done.get(),
                    total = surahs.size,
                    offline = paused && offline
                )
            )
            update()
            var error: String? = null
            try {
                for ((s, n) in surahs) {
                    currentCoroutineContext().ensureActive()
                    if (s in present || s in skipped) continue
                    val key = recitationKey(r, s)
                    // The surah is already on its way, launched alone: wait for it to finish.
                    jobs[key]?.takeIf { it.isActive }?.join()
                    if (!isSurahDownloaded(r, s, n)) {
                        val ok = coroutineScope {
                            var result = false
                            val child = launch {
                                result = downloadSurahNow(
                                    r,
                                    s,
                                    n,
                                    networkKey = fullKey,
                                    onPause = { off ->
                                        paused = true
                                        offline = off
                                        update()
                                    },
                                    onVerse = {
                                        verses.incrementAndGet()
                                        paused = false
                                        update()
                                    }
                                )
                            }
                            jobs[key] = child
                            child.invokeOnCompletion { jobs.remove(key, child) }
                            child.join()
                            // Stopped or deleted by hand (the cross of its row): not an error, move on to the next one.
                            result || child.isCancelled
                        }
                        if (!ok) {
                            error = states.value[key]?.error ?: context.getString(R.string.audio_error_failed)
                            break
                        }
                    }
                    if (isSurahDownloaded(r, s, n)) done.incrementAndGet()
                    update()
                }
                setState(fullKey, error?.let { DownloadState(error = it, done = done.get(), total = surahs.size) })
            } catch (e: CancellationException) {
                setState(fullKey, null)
                throw e
            } finally {
                skippedSurahs.remove(fullKey)
                mobileAllowed.removeAll { it.startsWith("rec:${r.name}:") }
                diskChanged()
            }
        }
    }

    /** Downloads the missing verses of a surah. Returns true if it is complete. */
    private suspend fun downloadSurahNow(
        r: Reciter,
        surah: Int,
        verseCount: Int,
        networkKey: String,
        onPause: (offline: Boolean) -> Unit = {},
        onVerse: () -> Unit = {}
    ): Boolean {
        val key = recitationKey(r, surah)
        setState(key, DownloadState(active = true))
        try {
            for (v in 1..verseCount) {
                currentCoroutineContext().ensureActive()
                val f = r.file(context, surah, v)
                if (!(f.exists() && f.length() > 0)) {
                    val before = (v - 1) / verseCount.toFloat()
                    withResume(networkKey, onPause = { off ->
                        setState(key, DownloadState(before, true, waitingForWifi = true, offline = off))
                        onPause(off)
                    }) {
                        setState(key, DownloadState(before, true))
                        fileDownloader.downloadFile(r.url(surah, v), f, networkKey) {}
                    }
                    onVerse()
                }
                setState(key, DownloadState(v / verseCount.toFloat(), true))
            }
            setState(key, null)
            return true
        } catch (e: CancellationException) {
            setState(key, null)
            throw e
        } catch (e: Exception) {
            // Any failure ends in a clear message on the surah's row (« Réessayer » resumes where it stopped).
            AppLog.error("Surah $surah ($r) not downloaded", e)
            setState(key, DownloadState(error = errorMessage(e)))
            return false
        } finally {
            diskChanged()
        }
    }

    /**
     * Deletes a surah, complete or only started (and stops it if it is on its way).
     * During « Toute la récitation », it is skipped.
     */
    fun deleteSurah(r: Reciter, surah: Int, verseCount: Int) {
        jobs[recitationKey(r, surah)]?.cancel()
        skippedSurahs[fullRecitationKey(r)]?.add(surah)
        setState(recitationKey(r, surah), null)
        (1..verseCount).forEach {
            val f = r.file(context, surah, it)
            f.delete()
            File(f.path + ".part").delete()
        }
        diskChanged()
    }

    /** Stops all the downloads of this reciter. The surahs already downloaded stay. */
    fun stopRecitation(r: Reciter) {
        jobs.filterKeys { it.startsWith("rec:${r.name}:") }.values.forEach { it.cancel() }
        mutableStates.update { s -> s.filterKeys { !it.startsWith("rec:${r.name}:") } }
    }

    /** Deletes the whole recitation of this reciter (after confirmation: see the « Sons hors ligne » screen). */
    fun deleteRecitation(r: Reciter) {
        stopRecitation(r)
        recitationDirectory(r).deleteRecursively()
        diskChanged()
    }

    // ------------------------------------------------------------------ sizes and space

    /** Space taken by a folder, in bytes. */
    fun sizeOf(directory: File): Long = directory.walkTopDown().filter { it.isFile }.sumOf { it.length() }

    fun totalUsedSpace(): Long = sizeOf(File(context.filesDir, "packs")) + sizeOf(File(context.filesDir, "recitation"))

    /** Free space on the phone, where the sounds are stored. */
    fun freeSpace(): Long = try {
        StatFs(context.filesDir.path).availableBytes
    } catch (e: IllegalArgumentException) {
        // Space unknown: do not block the download; a full phone then gives « Plus assez de place ».
        AppLog.warn("Free space unknown", e)
        Long.MAX_VALUE
    }

    /** What is missing to store [bytes] (with a safety margin), or 0 if there is room. */
    fun missingSpace(bytes: Long): Long = (bytes + SAFETY_MARGIN - freeSpace()).coerceAtLeast(0)

    /** Space to plan for these packs: the zips, then their unzipped files. */
    fun spaceNeeded(packs: List<Pack>): Long = packs.sumOf { it.size } * 2

    companion object {
        private const val AUDIO_REPO = "https://github.com/JibrilFr/fahimtu-audio"

        /** The packs of the Alphabet tab: the syllables (a, i, ou) and the letter names, shown as one (see [PackGroup]). */
        const val ALPHABET = "alphabet"
        const val LETTER_NAMES = "noms"

        /** `packs.json` stays for the versions up to 0.6.0: their listening game would play the whole clips of the words pack 2. */
        private const val INDEX_URL = "https://raw.githubusercontent.com/JibrilFr/fahimtu-audio/main/packs-2.json"

        /** Margin kept free on the phone after a download. */
        private const val SAFETY_MARGIN = 100_000_000L

        /** Built-in catalog, if `packs-2.json` cannot be reached (same sizes and digests). */
        fun builtInCatalog(context: Context) = listOf(
            Pack(
                "alphabet",
                context.getString(R.string.audio_pack_alphabet_title),
                context.getString(R.string.audio_pack_alphabet_description),
                1,
                "$AUDIO_REPO/releases/download/alphabet-v1/pack-alphabet-v1.zip",
                494_145,
                "dfbd0ad7ab738565bfd3c3d40a13ba325e97b4f21ce84e8eb0accbad136d1826"
            ),
            // Voice of Ibraheem alex (Arabic Wikipedia, Wikimedia Commons), GFDL license: see CREDITS.md.
            Pack(
                "noms",
                context.getString(R.string.audio_pack_letter_names_title),
                context.getString(R.string.audio_pack_letter_names_description),
                1,
                "$AUDIO_REPO/releases/download/noms-v1/pack-noms-v1.zip",
                240_931,
                "2969894c1e0f92161d1caa6f33196e5f1ee5ad7f790203dfa641373579ee2041"
            ),
            Pack(
                "mots",
                context.getString(R.string.audio_pack_words_title),
                context.getString(R.string.audio_pack_words_description),
                3,
                "$AUDIO_REPO/releases/download/mots-v3/pack-mots-v3.zip",
                95_600_456,
                "a87c1d0e891b34dc1de287f55698526486a9dc3457fa08d0e5c10382fc90680b"
            )
        )

        /** « Plus tard » on the card of the corrected sounds (next to the versions of the packs: not the name of a pack). */
        private const val POSTPONED_UNTIL = "corrections_reportees"
        private const val POSTPONED_MS = 3 * 24 * 3600 * 1000L

        /** The packs of the [index] replace the [builtIn] ones, except older versions (index not updated yet); the others stay. */
        fun mergedCatalog(builtIn: List<Pack>, index: List<Pack>): List<Pack> =
            builtIn.map { d -> index.firstOrNull { it.id == d.id && it.version >= d.version } ?: d } +
                index.filter { p -> builtIn.none { it.id == p.id } }

        /** The packs of the phone that have a newer version. */
        fun corrected(catalog: List<Pack>, installedVersion: (String) -> Int?): List<Pack> =
            catalog.filter { p -> installedVersion(p.id)?.let { it < p.version } == true }

        fun formatSize(bytes: Long): String = when {
            bytes >= 1_000_000_000 -> String.format(Locale.FRANCE, "%.1f Go", bytes / 1e9)
            bytes >= 1_000_000 -> String.format(Locale.FRANCE, "%.0f Mo", bytes / 1e6)
            else -> String.format(Locale.FRANCE, "%.0f Ko", (bytes / 1e3).coerceAtLeast(1.0))
        }
    }
}
