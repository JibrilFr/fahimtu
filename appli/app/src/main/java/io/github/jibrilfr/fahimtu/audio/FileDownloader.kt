package io.github.jibrilfr.fahimtu.audio

import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/**
 * Downloads one file for [Downloads], checking with [networkAllowed] (download key → allowed?) before and during
 * the transfer that « Wi-Fi uniquement » is respected.
 */
internal class FileDownloader(private val networkAllowed: (networkKey: String) -> Boolean) {

    /** Downloads into `target.part`, checks the size, then renames: `target` only exists if the file is whole. */
    suspend fun downloadFile(url: String, target: File, networkKey: String, onProgress: (Float) -> Unit) {
        val partial = File(target.path + ".part")
        try {
            fetch(url, partial, networkKey, onProgress)
            target.delete()
            if (!partial.renameTo(target)) throw IOException("renommage impossible")
        } finally {
            partial.delete()
        }
    }

    private suspend fun fetch(url: String, target: File, networkKey: String, onProgress: (Float) -> Unit) = withContext(Dispatchers.IO) {
        if (!networkAllowed(networkKey)) throw NoWifiException()
        var address = url
        var connection: HttpURLConnection
        // GitHub redirects the Releases to another domain: follow the redirections by hand (https → https).
        var hops = 0
        while (true) {
            connection = (URL(address).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15000
                readTimeout = 20000
                instanceFollowRedirects = false
                setRequestProperty("User-Agent", "Fahimtu")
            }
            val code = connection.responseCode
            if (code in 300..399 && hops < 5) {
                val next = connection.getHeaderField("Location")
                connection.disconnect()
                address = next ?: throw ServerErrorException(code)
                hops++
                continue
            }
            if (code != 200) {
                connection.disconnect()
                throw ServerErrorException(code)
            }
            break
        }
        try {
            val total = connection.contentLengthLong
            target.parentFile?.mkdirs()
            var read = 0L
            connection.inputStream.use { input ->
                target.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var lastReport = 0L
                    var lastNetworkCheck = 0L
                    while (true) {
                        ensureActive()
                        val n = input.read(buffer)
                        if (n < 0) break
                        output.write(buffer, 0, n)
                        read += n
                        // The Wi-Fi dropped and the phone switched to mobile data: stop here.
                        if (read - lastNetworkCheck >= 1_000_000) {
                            lastNetworkCheck = read
                            if (!networkAllowed(networkKey)) throw NoWifiException()
                        }
                        if (total > 0 && read - lastReport > 256 * 1024) {
                            lastReport = read
                            onProgress(read / total.toFloat())
                        }
                    }
                }
            }
            // Connection closed too early: the file is incomplete.
            if (read == 0L || (total > 0 && read != total)) throw CorruptFileException()
        } finally {
            connection.disconnect()
        }
    }

    companion object {
        /** SHA-256 digest of a file, in lower-case hexadecimal. */
        fun sha256Of(f: File): String {
            val md = MessageDigest.getInstance("SHA-256")
            f.inputStream().use { input ->
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    val n = input.read(buffer)
                    if (n < 0) break
                    md.update(buffer, 0, n)
                }
            }
            return md.digest().joinToString("") { "%02x".format(it) }
        }
    }
}
