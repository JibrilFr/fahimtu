package io.github.jibrilfr.fahimtu.data

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.content.edit
import androidx.core.net.toUri
import io.github.jibrilfr.fahimtu.AppLog
import io.github.jibrilfr.fahimtu.BuildConfigLite
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONException
import org.json.JSONObject

/**
 * A version published on GitHub, newer than the installed one.
 * [apk]: the address of the `app-release.apk` file (null if missing); [page]: the release page, as a fallback;
 * [size]: the announced APK size (0 if unknown); [digest]: GitHub's `digest` field (« sha256:… »).
 */
data class NewVersion(val version: String, val apk: String?, val page: String, val size: Long = 0, val digest: String? = null)

/** The answer of an update check. */
sealed interface UpdateCheckResult {
    data object UpToDate : UpdateCheckResult

    data class Available(val newVersion: NewVersion) : UpdateCheckResult

    /** No network (the phone cannot reach GitHub). */
    data object Offline : UpdateCheckResult

    /** GitHub answered, but not as expected (outage, rate limit…). */
    data object Unavailable : UpdateCheckResult
}

/** Where the download of the APK of [version] stands. */
sealed interface UpdateDownloadState {
    val version: String?

    data object Idle : UpdateDownloadState {
        override val version: String? = null
    }

    data class InProgress(override val version: String, val progress: Float) : UpdateDownloadState

    /** The file is there and verified: the button offers « Installer », without downloading again. */
    data class Ready(override val version: String) : UpdateDownloadState

    data class Failed(override val version: String) : UpdateDownloadState
}

/** Version numbers: « v0.3.0 », « 0.2.0-dev »… compared part by part. */
object Versions {
    /** « v0.3.0 » → « 0.3.0 »; « 0.2.0-dev » → « 0.2.0 ». */
    fun clean(version: String): String = version.trim().removePrefix("v").removePrefix("V").substringBefore('-').substringBefore('+')

    /** Negative if [a] is older than [b], zero if equal, positive if newer. 0.10.0 > 0.9.0. */
    fun compare(a: String, b: String): Int {
        val pa = parts(a)
        val pb = parts(b)
        for (i in 0 until maxOf(pa.size, pb.size)) {
            val c = pa.getOrElse(i) { 0 }.compareTo(pb.getOrElse(i) { 0 })
            if (c != 0) return c
        }
        return 0
    }

    fun isNewer(published: String, installed: String): Boolean = compare(published, installed) > 0

    private fun parts(v: String): List<Long> = clean(v).split('.').map { m -> m.takeWhile { it.isDigit() }.toLongOrNull() ?: 0L }
}

/** When to ask GitHub for a new version. */
object UpdateSchedule {
    private const val CHECK_INTERVAL_MS = 4L * 60 * 60 * 1000

    /** A check is due 4 hours after the [last] one, or if the clock of the phone went back. */
    fun isCheckDue(last: Long, now: Long): Boolean = now - last !in 0 until CHECK_INTERVAL_MS
}

/** Verification of the downloaded APK: its size and its SHA-256 digest, when GitHub gives them. */
object Integrity {
    /** « sha256:AB12… » → « ab12… »; null for another algorithm or an empty field (nothing to compare). */
    fun expectedSha256(digest: String?): String? {
        val d = digest?.trim() ?: return null
        if (!d.startsWith("sha256:", ignoreCase = true)) return null
        return d.substringAfter(':').lowercase().takeIf { it.length == 64 && it.all { c -> c in '0'..'9' || c in 'a'..'f' } }
    }

    fun hex(bytes: ByteArray): String = bytes.joinToString("") { "%02x".format(it) }

    /** True if the downloaded file matches what GitHub announces (a missing value does not block). */
    fun matches(sizeRead: Long, sha256Read: String, announcedSize: Long, digest: String?): Boolean {
        if (announcedSize > 0 && sizeRead != announcedSize) return false
        val expected = expectedSha256(digest) ?: return true
        return sha256Read.equals(expected, ignoreCase = true)
    }
}

/**
 * Checking for new versions published on GitHub, download and installation (decisions of 17/12/2026).
 *
 * At launch, if the last check is more than 4 hours old, the app asks GitHub for the latest published version: a single request,
 * without an account, without any data about the user. The result is kept: the Home card also shows
 * on the following launches, until the update or until the user closes it.
 * « Télécharger » fetches the APK into the app cache, checks its size and digest, then opens
 * the Android installer. The file stays there as long as the version is not installed: « Installer » opens it again.
 * The test build (« -dev ») never looks for updates of the official app, neither on its own nor on
 * request, and downloads nothing: it is never published and is updated by hand.
 */
class AppUpdater(private val context: Context, private val settings: SettingsRepository) {
    private val prefs: SharedPreferences = context.getSharedPreferences("mises_a_jour", Context.MODE_PRIVATE)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** The installed version, as displayed (« 0.2.0 » or « 0.2.0-dev »). */
    val installedVersion: String by lazy { BuildConfigLite.version(context) }

    /** True for the test build installed from the computer. */
    val isDevBuild: Boolean get() = installedVersion.endsWith("-dev") || context.packageName.endsWith(".dev")

    /** The folder of the downloaded APKs (in the cache: not copied into the phone backups). */
    private val directory: File get() = File(context.cacheDir, DIRECTORY)

    private val mutableAvailable = MutableStateFlow(readAvailable())

    /** The new version to offer on Home, or null (up to date, closed with « Plus tard », test build…). */
    val available: StateFlow<NewVersion?> = mutableAvailable.asStateFlow()

    private val mutableDownloadState = MutableStateFlow<UpdateDownloadState>(UpdateDownloadState.Idle)

    /** The download of the latest published version. */
    val downloadState: StateFlow<UpdateDownloadState> = mutableDownloadState.asStateFlow()

    private var job: Job? = null

    init {
        // An APK already downloaded (and verified) during a previous launch: « Installer » right away.
        readPublished()?.let { n -> if (apkFile(n.version).exists()) mutableDownloadState.value = UpdateDownloadState.Ready(n.version) }
        followInNotification()
    }

    /**
     * The silent notification follows the download (see [UpdateNotification]). « Prête » only right after a download,
     * not at each launch; at most about two updates a second (Android drops the faster ones).
     */
    private fun followInNotification() {
        val notification = UpdateNotification(context)
        scope.launch {
            var previous: UpdateDownloadState? = null
            downloadState.collect { s ->
                if (s !is UpdateDownloadState.Ready || previous is UpdateDownloadState.InProgress) notification.show(s)
                previous = s
                if (s is UpdateDownloadState.InProgress) delay(NOTIFICATION_INTERVAL_MS)
            }
        }
    }

    /** At launch: cleans up old APKs, then checks in the background if allowed and if the last check is old enough ([UpdateSchedule]). */
    fun checkIfDue() {
        scope.launch { cleanUp() }
        if (isDevBuild || !settings.current.checkForUpdates) return
        val last = prefs.getLong(KEY_LAST_CHECK, 0L)
        if (!UpdateSchedule.isCheckDue(last, System.currentTimeMillis())) return
        scope.launch {
            delay(3_000) // let the app open first
            check()
        }
    }

    /** Asks GitHub for the latest version. Never throws: a failure gives [UpdateCheckResult.Offline] or [UpdateCheckResult.Unavailable]. */
    suspend fun check(): UpdateCheckResult = withContext(Dispatchers.IO) {
        // The test build asks GitHub nothing.
        if (isDevBuild) return@withContext UpdateCheckResult.Unavailable
        val result = try {
            val json = fetchJson(LATEST_RELEASE_URL)
            if (json == null) UpdateCheckResult.Unavailable else parseRelease(json)
        } catch (e: IOException) {
            // No network: said on request (Settings), tried again at the next launch otherwise.
            AppLog.debug("Update check: GitHub unreachable", e)
            UpdateCheckResult.Offline
        } catch (e: JSONException) {
            AppLog.warn("Update check: unexpected answer from GitHub", e)
            UpdateCheckResult.Unavailable
        }
        when (result) {
            is UpdateCheckResult.Available -> {
                val n = result.newVersion
                prefs.edit {
                    putLong(KEY_LAST_CHECK, System.currentTimeMillis())
                    putString(KEY_VERSION, n.version)
                    putString(KEY_APK, n.apk)
                    putString(KEY_PAGE, n.page)
                    putLong(KEY_SIZE, n.size)
                    putString(KEY_DIGEST, n.digest)
                }
                // An even newer version replaces an APK downloaded before.
                val state = mutableDownloadState.value
                if (state.version != null && state.version != n.version && state !is UpdateDownloadState.InProgress) {
                    mutableDownloadState.value = UpdateDownloadState.Idle
                }
                if (mutableDownloadState.value == UpdateDownloadState.Idle && apkFile(n.version).exists()) {
                    mutableDownloadState.value = UpdateDownloadState.Ready(n.version)
                }
            }

            UpdateCheckResult.UpToDate -> prefs.edit {
                putLong(KEY_LAST_CHECK, System.currentTimeMillis())
                listOf(KEY_VERSION, KEY_APK, KEY_PAGE, KEY_SIZE, KEY_DIGEST).forEach { remove(it) }
            }

            // No answer: try again at the next launch.
            else -> {}
        }
        mutableAvailable.value = readAvailable()
        cleanUp()
        result
    }

    /** « Plus tard »: the card disappears until the next version. */
    fun dismiss(version: String) {
        prefs.edit { putString(KEY_DISMISSED, version) }
        mutableAvailable.value = readAvailable()
    }

    /**
     * Downloads the APK of [n] (does nothing if it is already there or in progress). The download continues even if
     * the screen changes: the work belongs to the app, not to the screen.
     */
    fun download(n: NewVersion): Job {
        // The test build never downloads the official app.
        if (isDevBuild) return Job().apply { complete() }
        val state = mutableDownloadState.value
        job?.let { if (it.isActive && state is UpdateDownloadState.InProgress && state.version == n.version) return it }
        job?.cancel()
        return scope.launch {
            if (apkFile(n.version).exists()) {
                mutableDownloadState.value = UpdateDownloadState.Ready(n.version)
                return@launch
            }
            mutableDownloadState.value = UpdateDownloadState.InProgress(n.version, 0f)
            val ok = try {
                n.apk != null && downloadApk(n)
            } catch (e: IOException) {
                // Shown on the card and in Settings (« Réessayer », or the page on GitHub).
                AppLog.warn("Update ${n.version} not downloaded", e)
                false
            }
            mutableDownloadState.value = if (ok) UpdateDownloadState.Ready(n.version) else UpdateDownloadState.Failed(n.version)
        }.also { job = it }
    }

    /** Does Android allow Fahimtu to install apps? Otherwise, [openInstallPermission] must be opened. */
    fun canInstall(): Boolean = context.packageManager.canRequestPackageInstalls()

    /** Opens the Android screen « Installer des applis inconnues » for Fahimtu. False if it could not be opened. */
    fun openInstallPermission(from: Context): Boolean {
        val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, "package:${context.packageName}".toUri())
        return startActivity(from, intent)
    }

    /** Opens the Android installer with the already downloaded APK of [version]. False if the file is gone. */
    fun install(from: Context, version: String): Boolean {
        val f = apkFile(version)
        if (!f.exists()) {
            mutableDownloadState.value = UpdateDownloadState.Idle
            return false
        }
        // The FileProvider authority is declared in the manifest (`${applicationId}.mise-a-jour`).
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.mise-a-jour", f)
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        return startActivity(from, intent)
    }

    /** False if Android could not open the screen: the caller then offers the version's page on GitHub. */
    private fun startActivity(from: Context, intent: Intent): Boolean = try {
        if (from !is Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        from.startActivity(intent)
        true
    } catch (e: ActivityNotFoundException) {
        AppLog.warn("No app to open ${intent.action}", e)
        false
    } catch (e: SecurityException) {
        AppLog.warn("Not allowed to open ${intent.action}", e)
        false
    }

    private fun apkFile(version: String) = File(directory, "fahimtu-$version.apk")

    /**
     * Deletes the useless APKs: the one of a version already installed (or older), those of a version
     * superseded by a newer one, and the parts of an interrupted download.
     */
    private fun cleanUp() {
        val keep = readPublished()?.version?.takeIf { Versions.isNewer(it, installedVersion) }?.let { apkFile(it).name }
        val inProgress = (mutableDownloadState.value as? UpdateDownloadState.InProgress)?.version
        directory.listFiles()?.forEach { f ->
            val downloading = inProgress != null && f.name.startsWith("fahimtu-$inProgress.apk")
            if (f.name != keep && !downloading) f.delete()
        }
        val state = mutableDownloadState.value
        if (state is UpdateDownloadState.Ready && !apkFile(state.version).exists()) mutableDownloadState.value = UpdateDownloadState.Idle
    }

    /** Downloads into a temporary file, checks the size and the digest, then renames it. */
    private fun downloadApk(n: NewVersion): Boolean {
        directory.mkdirs()
        val temporary = File(directory, apkFile(n.version).name + ".part")
        val connection = openConnection(n.apk ?: return false, 15_000, 30_000)
        try {
            if (connection.responseCode != HttpURLConnection.HTTP_OK) return false
            val total = n.size.takeIf { it > 0 } ?: connection.contentLengthLong
            val sha = MessageDigest.getInstance("SHA-256")
            var read = 0L
            var lastPercent = -1
            connection.inputStream.use { input ->
                temporary.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val k = input.read(buffer)
                        if (k < 0) break
                        output.write(buffer, 0, k)
                        sha.update(buffer, 0, k)
                        read += k
                        if (total > 0) {
                            val pct = (read * 100 / total).toInt().coerceIn(0, 100)
                            if (pct != lastPercent) {
                                lastPercent = pct
                                mutableDownloadState.value = UpdateDownloadState.InProgress(n.version, pct / 100f)
                            }
                        }
                    }
                }
            }
            if (!Integrity.matches(read, Integrity.hex(sha.digest()), n.size, n.digest)) {
                temporary.delete()
                return false
            }
            return temporary.renameTo(apkFile(n.version))
        } finally {
            connection.disconnect()
            if (temporary.exists()) temporary.delete()
        }
    }

    private fun readAvailable(): NewVersion? {
        if (isDevBuild) return null
        val n = readPublished() ?: return null
        // Already installed (the user did the update) or closed with « Plus tard ».
        if (!Versions.isNewer(n.version, installedVersion)) return null
        val dismissed = prefs.getString(KEY_DISMISSED, null)
        if (dismissed != null && !Versions.isNewer(n.version, dismissed)) return null
        return n
    }

    /** The latest published version seen on GitHub (kept from one launch to the next). */
    private fun readPublished(): NewVersion? {
        val version = prefs.getString(KEY_VERSION, null) ?: return null
        val page = prefs.getString(KEY_PAGE, null) ?: RELEASES_PAGE
        return NewVersion(version, prefs.getString(KEY_APK, null), page, prefs.getLong(KEY_SIZE, 0L), prefs.getString(KEY_DIGEST, null))
    }

    private fun openConnection(address: String, connectMs: Int, readMs: Int): HttpURLConnection =
        (URL(address).openConnection() as HttpURLConnection).apply {
            connectTimeout = connectMs
            readTimeout = readMs
            useCaches = false
            // GitHub requires a User-Agent: only the app name is put there, nothing else is sent.
            setRequestProperty("User-Agent", "Fahimtu")
        }

    /** The JSON of the latest published version, or null if GitHub answers anything other than 200. */
    private fun fetchJson(address: String): JSONObject? {
        val connection = openConnection(address, 8_000, 8_000)
        try {
            connection.setRequestProperty("Accept", "application/vnd.github+json")
            if (connection.responseCode != HttpURLConnection.HTTP_OK) return null
            return JSONObject(connection.inputStream.use { it.readBytes().decodeToString() })
        } finally {
            connection.disconnect()
        }
    }

    private fun parseRelease(json: JSONObject): UpdateCheckResult {
        val tag = json.optString("tag_name").takeIf { it.isNotBlank() } ?: return UpdateCheckResult.Unavailable
        val version = Versions.clean(tag)
        if (!Versions.isNewer(version, installedVersion)) return UpdateCheckResult.UpToDate
        val assets = json.optJSONArray("assets")
        val apk = (0 until (assets?.length() ?: 0)).asSequence()
            .mapNotNull { assets?.optJSONObject(it) }
            .firstOrNull { it.optString("name") == APK_NAME }
        val page = json.optString("html_url").takeIf { it.startsWith("https://") } ?: RELEASES_PAGE
        return UpdateCheckResult.Available(
            NewVersion(
                version = version,
                apk = apk?.optString("browser_download_url")?.takeIf { it.startsWith("https://") },
                page = page,
                size = apk?.optLong("size", 0L) ?: 0L,
                digest = apk?.optString("digest")?.takeIf { it.isNotBlank() && it != "null" }
            )
        )
    }

    private companion object {
        const val LATEST_RELEASE_URL = "https://api.github.com/repos/JibrilFr/fahimtu/releases/latest"
        const val RELEASES_PAGE = "https://github.com/JibrilFr/fahimtu/releases"
        const val APK_NAME = "app-release.apk"

        /** Folder in the cache (and FileProvider path, see `res/xml/update_paths.xml`): must not change. */
        const val DIRECTORY = "mise-a-jour"
        const val NOTIFICATION_INTERVAL_MS = 500L

        // Keys of the "mises_a_jour" preferences: stored values, they must not change.
        const val KEY_LAST_CHECK = "derniere_verification"
        const val KEY_VERSION = "version_publiee"
        const val KEY_APK = "apk_version_publiee"
        const val KEY_PAGE = "page_version_publiee"
        const val KEY_SIZE = "taille_apk"
        const val KEY_DIGEST = "empreinte_apk"
        const val KEY_DISMISSED = "version_ignoree"
    }
}
