package io.github.jibrilfr.fahimtu.audio

/**
 * A sound pack published in the Releases of the audio repository (specification, §11 and §14).
 * [id] is also the folder name on the phone (`packs/<id>/`) and the key of its installed version: it must not change.
 */
data class Pack(
    val id: String,
    val title: String,
    val description: String,
    val version: Int,
    val url: String,
    val size: Long,
    val sha256: String?
)

/**
 * What is happening for a download.
 * - [progress] from 0 to 1; [active] as long as it is neither finished, nor stopped, nor in error;
 * - [error]: a short sentence, in simple French, to display under the name;
 * - [waitingForWifi]: paused, it waits for an allowed network (Wi-Fi with « Wi-Fi uniquement ») and will resume on its own;
 * - [offline]: during this pause, there is no network at all (airplane mode…): we say « Pas de connexion »,
 *   and mobile data is not offered;
 * - [done] / [total]: for « Toute la récitation », the number of surahs on the phone.
 */
data class DownloadState(
    val progress: Float = 0f,
    val active: Boolean = false,
    val error: String? = null,
    val waitingForWifi: Boolean = false,
    val done: Int = 0,
    val total: Int = 0,
    val offline: Boolean = false
)

/**
 * What a reciter's folder contains (surah number → bytes): the complete surahs, and those
 * started then stopped, whose verses already received are kept to resume.
 */
class RecitationOnDevice(val complete: Map<Int, Long>, val started: Map<Int, Long>)

/** The Wi-Fi dropped (or is not there) while « Wi-Fi uniquement » is on: wait, then resume. */
internal class NoWifiException : Exception()

/** The file received is shorter than expected, or its digest does not match: it is never kept. */
internal class CorruptFileException : Exception()

/** The server answered something other than « 200 OK ». */
internal class ServerErrorException(val code: Int) : Exception()
