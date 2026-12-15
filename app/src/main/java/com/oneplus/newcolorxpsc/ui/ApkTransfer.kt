package com.oneplus.newcolorxpsc.ui

import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

internal fun validAsset(bytes: Long, digest: String): Boolean =
    bytes in 1..256L * 1024 * 1024 && digest.matches(Regex("[a-f0-9]{64}"))

internal class InvalidPackage : IOException()

internal fun matchesDigest(file: File, expected: String): Boolean {
    val digest = MessageDigest.getInstance("SHA-256")
    file.inputStream().buffered().use { input ->
        val buffer = ByteArray(64 * 1024)
        while (true) {
            val n = input.read(buffer)
            if (n < 0) break
            digest.update(buffer, 0, n)
        }
    }
    return digest.digest().joinToString("") { "%02x".format(it) } == expected
}

// A server can ignore Range. Only append when the response starts exactly at our offset.
internal suspend fun receiveApk(
    file: File,
    total: Long,
    status: Int,
    contentRange: String?,
    input: InputStream,
    progress: (Long) -> Unit,
) {
    val offset = file.length()
    val append = when (status) {
        200 -> false
        206 -> {
            if (contentRange != "bytes $offset-${total - 1}/$total") throw IOException("Unexpected range")
            true
        }
        else -> throw IOException("HTTP $status")
    }
    val job = currentCoroutineContext()
    job.ensureActive()
    FileOutputStream(file, append).use { output ->
        var bytes = if (append) offset else 0L
        val buffer = ByteArray(64 * 1024)
        var lastUpdate = 0L
        while (bytes < total) {
            job.ensureActive()
            val n = input.read(buffer)
            job.ensureActive()
            if (n < 0) throw IOException("Incomplete APK")
            if (n > total - bytes) throw InvalidPackage()
            output.write(buffer, 0, n)
            bytes += n
            val now = System.nanoTime()
            if (now - lastUpdate >= 50_000_000L || bytes == total) {
                progress(bytes)
                lastUpdate = now
            }
        }
    }
}

internal suspend fun downloadApk(release: ReleaseResult, file: File, progress: (Long) -> Unit) {
    val url = URL("$RELEASES/download/build-${release.number}/NewColorXPsc.apk")
    val connection = url.openConnection() as HttpURLConnection
    try {
        connection.connectTimeout = 8000
        connection.readTimeout = 12000
        connection.useCaches = false
        connection.setRequestProperty("Accept-Encoding", "identity")
        if (file.length() > 0) connection.setRequestProperty("Range", "bytes=${file.length()}-")
        val status = connection.responseCode
        if (connection.url.protocol != "https") throw IOException("HTTPS required")
        connection.inputStream.use {
            receiveApk(file, release.bytes, status, connection.getHeaderField("Content-Range"), it, progress)
        }
    } finally {
        connection.disconnect()
    }
}
