package com.oneplus.newcolorxpsc.system

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.oneplus.newcolorxpsc.lsp.LspPrefs
import com.oneplus.newcolorxpsc.lsp.LspServiceBridge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption.ATOMIC_MOVE

data class AodMediaImportResult(
    val ok: Boolean,
    val mediaType: String = "",
    val mimeType: String = "",
    val file: File? = null,
    val error: String? = null,
)

/**
 * Manages user-selected AOD media (photos, animated GIFs/WebPs, videos) stored cleanly
 * inside app filesDir and synchronized to SystemUI via [AodMediaProvider] + [LspServiceBridge].
 */
object AodMediaStore {
    const val TYPE_IMAGE = "image"
    const val TYPE_GIF = "gif"
    const val TYPE_VIDEO = "video"

    private const val DIR_NAME = "aod_media"
    private const val FILE_PREFIX = "current_media"

    fun mediaDir(context: Context): File = File(context.filesDir, DIR_NAME).apply { mkdirs() }

    fun getCurrentMediaFile(context: Context): File? {
        val dir = File(context.filesDir, DIR_NAME)
        if (!dir.exists()) return null
        return dir.listFiles()
            ?.firstOrNull { it.isFile && it.name.startsWith(FILE_PREFIX) && it.length() > 0L }
    }

    suspend fun importUri(context: Context, uri: Uri): AodMediaImportResult {
        val result = importUriToSlotDir(
            context = context,
            uri = uri,
            dirName = DIR_NAME,
            filePrefix = FILE_PREFIX,
        )
        if (!result.ok) return result

        val version = System.currentTimeMillis()
        LspServiceBridge.setString(LspPrefs.KEY_AOD_MEDIA_LAYER_TYPE, result.mediaType)
        LspServiceBridge.setString(LspPrefs.KEY_AOD_MEDIA_LAYER_MIME, result.mimeType)
        LspServiceBridge.setString(LspPrefs.KEY_AOD_MEDIA_LAYER_VERSION, version.toString())
        LspServiceBridge.setBoolean(LspPrefs.KEY_AOD_MEDIA_LAYER_ENABLED, true)
        return result
    }

    internal suspend fun importUriToSlotDir(
        context: Context,
        uri: Uri,
        dirName: String,
        filePrefix: String,
        allowVideo: Boolean = true,
    ): AodMediaImportResult = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        val cr = appCtx.contentResolver
        val rawMime = runCatching { cr.getType(uri) }.getOrNull()?.lowercase().orEmpty()
        val displayName = runCatching {
            cr.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull().orEmpty().lowercase()

        importStream(File(appCtx.filesDir, dirName), filePrefix, rawMime, displayName, allowVideo) {
            cr.openInputStream(uri)
        }
    }

    internal fun importStream(
        dir: File,
        filePrefix: String,
        rawMime: String,
        displayName: String,
        allowVideo: Boolean,
        open: () -> InputStream?,
    ): AodMediaImportResult {
        return try {
            dir.mkdirs()
            val temp = File.createTempFile("import_tmp_", ".tmp", dir)
            try {
                val input = open() ?: throw IOException("Unable to open selected file")
                input.use { source ->
                    temp.outputStream().use { source.copyTo(it, bufferSize = 64 * 1024) }
                }
                if (temp.length() == 0L) throw IOException("Selected file is empty")
                val (type, mime, ext) = classifyMedia(temp, rawMime, displayName)
                if (!allowVideo && type == TYPE_VIDEO) {
                    return AodMediaImportResult(false, error = "Storage bar tip supports photos and GIFs only")
                }

                // Publish only a complete file. Keep the old format until the move succeeds.
                val dest = File(dir, "$filePrefix.$ext")
                synchronized(this) {
                    Files.move(temp.toPath(), dest.toPath(), ATOMIC_MOVE)
                    dir.listFiles()?.forEach { old ->
                        if (old != dest && old.name.startsWith("$filePrefix.")) old.delete()
                    }
                }
                AodMediaImportResult(true, type, mime, dest)
            } finally {
                temp.delete()
            }
        } catch (e: IOException) {
            AodMediaImportResult(false, error = e.message ?: "Read error")
        } catch (e: RuntimeException) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            AodMediaImportResult(false, error = e.message ?: "Media import failed")
        }
    }

    suspend fun clearMedia(context: Context) = withContext(Dispatchers.IO) {
        val dir = File(context.applicationContext.filesDir, DIR_NAME)
        if (dir.exists()) {
            dir.listFiles()?.forEach { it.delete() }
        }
        LspServiceBridge.setBoolean(LspPrefs.KEY_AOD_MEDIA_LAYER_ENABLED, false)
        LspServiceBridge.setString(LspPrefs.KEY_AOD_MEDIA_LAYER_TYPE, "")
        LspServiceBridge.setString(LspPrefs.KEY_AOD_MEDIA_LAYER_MIME, "")
        LspServiceBridge.setString(LspPrefs.KEY_AOD_MEDIA_LAYER_VERSION, System.currentTimeMillis().toString())
    }

    private fun classifyMedia(file: File, rawMime: String, displayName: String): Triple<String, String, String> {
        val header = ByteArray(32)
        val readCount = runCatching {
            file.inputStream().use { it.read(header) }
        }.getOrDefault(0)
        val headAscii = if (readCount > 0) String(header, 0, readCount, Charsets.US_ASCII) else ""

        if (headAscii.startsWith("GIF87a") || headAscii.startsWith("GIF89a") ||
            rawMime == "image/gif" || displayName.endsWith(".gif")
        ) {
            return Triple(TYPE_GIF, "image/gif", "gif")
        }

        val isWebp = readCount >= 12 && headAscii.startsWith("RIFF") && headAscii.substring(8, 12) == "WEBP"
        if (isWebp || rawMime == "image/webp" || displayName.endsWith(".webp")) {
            val isAnimWebp = headAscii.contains("ANIM") || isAnimatedWebpHeader(file)
            return if (isAnimWebp) {
                Triple(TYPE_GIF, "image/webp", "webp")
            } else {
                Triple(TYPE_IMAGE, "image/webp", "webp")
            }
        }

        // HEIF and AVIF share the ISO base media container with MP4.
        val hasFtyp = readCount >= 8 && headAscii.substring(4, 8) == "ftyp"
        if (hasFtyp && readCount >= 12) {
            when (headAscii.substring(8, 12)) {
                "heic", "heix", "hevc", "hevx" -> return Triple(TYPE_IMAGE, "image/heic", "heic")
                "mif1", "msf1" -> return Triple(TYPE_IMAGE, "image/heif", "heif")
                "avif", "avis" -> return Triple(TYPE_IMAGE, "image/avif", "avif")
            }
        }
        val isEbml = readCount >= 4 && header[0] == 0x1A.toByte() && header[1] == 0x45.toByte() &&
            header[2] == 0xDF.toByte() && header[3] == 0xA3.toByte()
        if (rawMime.startsWith("video/") || hasFtyp || isEbml ||
            displayName.endsWith(".mp4") || displayName.endsWith(".mov") ||
            displayName.endsWith(".mkv") || displayName.endsWith(".webm")
        ) {
            val ext = when {
                rawMime.contains("webm") || isEbml || displayName.endsWith(".webm") -> "webm"
                displayName.endsWith(".mov") -> "mov"
                else -> "mp4"
            }
            val mime = if (rawMime.startsWith("video/")) rawMime else "video/$ext"
            return Triple(TYPE_VIDEO, mime, ext)
        }

        val isPng = readCount >= 4 && header[0] == 0x89.toByte() && header[1] == 0x50.toByte()
        val ext = when {
            isPng || rawMime == "image/png" || displayName.endsWith(".png") -> "png"
            rawMime == "image/heic" || rawMime == "image/heif" -> "heic"
            else -> "jpg"
        }
        val mime = if (rawMime.startsWith("image/")) rawMime else "image/$ext"
        return Triple(TYPE_IMAGE, mime, ext)
    }

    private fun isAnimatedWebpHeader(file: File): Boolean {
        return runCatching {
            val buf = ByteArray(512)
            val n = file.inputStream().use { it.read(buf) }
            if (n <= 16) return false
            val s = String(buf, 0, n, Charsets.US_ASCII)
            s.contains("ANIM")
        }.getOrDefault(false)
    }
}
