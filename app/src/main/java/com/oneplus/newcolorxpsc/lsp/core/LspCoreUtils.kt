package com.oneplus.newcolorxpsc.lsp.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.Drawable
import android.media.MediaDataSource
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.util.Log
import java.io.File
import java.io.RandomAccessFile
import java.lang.reflect.Field
import java.lang.reflect.Method
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.ThreadFactory
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Process-safe reflection lookup cache eliminating repeated `while (cls != null)` hierarchy walks
 * and `NoSuchFieldException`/`NoSuchMethodException` churn across hot paths.
 */
internal object ReflectCache {
    private data class ClassKey(val loader: ClassLoader, val name: String)
    private data class FieldKey(val owner: Class<*>, val name: String)
    private data class MethodKey(
        val owner: Class<*>,
        val name: String,
        val parameterTypes: List<Class<*>>,
    )

    private val classCache = ConcurrentHashMap<ClassKey, Any>()
    private val fieldCache = ConcurrentHashMap<FieldKey, Any>()
    private val methodCache = ConcurrentHashMap<MethodKey, Any>()
    private val MISSING = Any()

    fun findClassOrNull(name: String, loader: ClassLoader): Class<*>? {
        val key = ClassKey(loader, name)
        val cached = classCache[key]
        if (cached != null) return if (cached === MISSING) null else cached as Class<*>
        val cls = runCatching { Class.forName(name, false, loader) }.getOrNull()
        classCache[key] = cls ?: MISSING
        return cls
    }

    fun findFirstClassOrNull(loader: ClassLoader, vararg names: String): Class<*>? {
        for (name in names) {
            findClassOrNull(name, loader)?.let { return it }
        }
        return null
    }

    fun findFirstField(startClass: Class<*>, vararg names: String): Field? {
        for (name in names) {
            findField(startClass, name)?.let { return it }
        }
        return null
    }

    fun getFirstFieldValue(target: Any, vararg fieldNames: String): Any? = runCatching {
        findFirstField(target.javaClass, *fieldNames)?.get(target)
    }.getOrNull()

    fun findField(startClass: Class<*>, name: String): Field? {
        val key = FieldKey(startClass, name)
        val cached = fieldCache[key]
        if (cached != null) return if (cached === MISSING) null else cached as Field

        var cur: Class<*>? = startClass
        while (cur != null) {
            try {
                val f = cur.getDeclaredField(name).apply { isAccessible = true }
                fieldCache[key] = f
                return f
            } catch (_: NoSuchFieldException) {
                cur = cur.superclass
            }
        }
        fieldCache[key] = MISSING
        return null
    }

    fun findMethod(startClass: Class<*>, name: String, vararg paramTypes: Class<*>): Method? {
        val key = MethodKey(startClass, name, paramTypes.toList())
        val cached = methodCache[key]
        if (cached != null) return if (cached === MISSING) null else cached as Method

        var cur: Class<*>? = startClass
        while (cur != null) {
            try {
                val m = cur.getDeclaredMethod(name, *paramTypes).apply { isAccessible = true }
                methodCache[key] = m
                return m
            } catch (_: NoSuchMethodException) {
                cur = cur.superclass
            }
        }
        methodCache[key] = MISSING
        return null
    }

    fun getFieldValue(target: Any, fieldName: String): Any? = runCatching {
        findField(target.javaClass, fieldName)?.get(target)
    }.getOrNull()

    fun invokeNoArg(target: Any, methodName: String): Any? = runCatching {
        findMethod(target.javaClass, methodName)?.invoke(target)
    }.getOrNull()
}

/**
 * Self-reclaiming background single-worker pool (coreSize = 0, 12s keep-alive)
 * so hooked system processes keep zero idle worker threads when inactive.
 */
internal object IdleIoPool {
    private val threadCounter = AtomicInteger(1)
    private val executor = ThreadPoolExecutor(
        0,
        1,
        12L,
        TimeUnit.SECONDS,
        LinkedBlockingQueue(),
        ThreadFactory { runnable ->
            Thread(runnable, "nc-idle-io-${threadCounter.getAndIncrement()}").apply {
                isDaemon = true
                priority = Thread.MIN_PRIORITY
            }
        },
    ).apply {
        allowCoreThreadTimeOut(true)
    }

    fun execute(block: () -> Unit) {
        executor.execute(block)
    }
}

/**
 * Shared media decoding, video geometry, and provider-to-process DE/CE sync helpers
 * reused across AOD, Settings hooks, and in-app interactive previews.
 */
internal object MediaSupport {
    private const val TAG = "NewColorXPsc-MediaCore"
    private const val PROVIDER_AUTHORITY = "com.oneplus.newcolorxpsc.aodmedia"

    private val mainHandler = Handler(Looper.getMainLooper())
    private val inFlight = ConcurrentHashMap.newKeySet<String>()

    fun decodeBoundedDrawable(file: File, maxSidePx: Int = 1280): Drawable? = runCatching {
        val src = ImageDecoder.createSource(file)
        ImageDecoder.decodeDrawable(src) { decoder, info, _ ->
            val srcW = info.size.width
            val srcH = info.size.height
            val longest = max(srcW, srcH)
            if (longest > maxSidePx && longest > 0) {
                val scale = maxSidePx.toFloat() / longest.toFloat()
                decoder.setTargetSize(
                    (srcW * scale).roundToInt().coerceAtLeast(1),
                    (srcH * scale).roundToInt().coerceAtLeast(1),
                )
            }
        }.also { drawable ->
            if (drawable is AnimatedImageDrawable) {
                drawable.repeatCount = AnimatedImageDrawable.REPEAT_INFINITE
                drawable.start()
            }
        }
    }.getOrNull()

    fun decodeBoundedBitmap(file: File, maxSidePx: Int = 1440): Bitmap? = runCatching {
        val src = ImageDecoder.createSource(file)
        ImageDecoder.decodeBitmap(src) { decoder, info, _ ->
            val srcW = info.size.width
            val srcH = info.size.height
            val longest = max(srcW, srcH)
            if (longest > maxSidePx && longest > 0) {
                val scale = maxSidePx.toFloat() / longest.toFloat()
                decoder.setTargetSize(
                    (srcW * scale).roundToInt().coerceAtLeast(1),
                    (srcH * scale).roundToInt().coerceAtLeast(1),
                )
            }
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
    }.getOrNull()

    data class VideoInfo(
        val width: Int,
        val height: Int,
        val aspectRatio: Float,
    )

    /**
     * Thread-safe file-backed [MediaDataSource] streaming media chunks over Binder `IDataSource`
     * without transferring a file descriptor across SELinux boundaries (required when `system_app`
     * plays private `system_app_data_file` media via `mediaserver`).
     */
    private class FileMediaDataSource(file: File) : MediaDataSource() {
        private val raf = RandomAccessFile(file, "r")
        private val totalSize = file.length().coerceAtLeast(0L)
        @Volatile
        private var closed = false

        @Synchronized
        override fun readAt(position: Long, buffer: ByteArray, offset: Int, size: Int): Int {
            if (closed || position < 0L || position >= totalSize || size <= 0) return -1
            raf.seek(position)
            val remaining = totalSize - position
            val target = min(size.toLong(), remaining).toInt()
            var totalRead = 0
            while (totalRead < target) {
                val read = raf.read(buffer, offset + totalRead, target - totalRead)
                if (read <= 0) break
                totalRead += read
            }
            return if (totalRead > 0) totalRead else -1
        }

        @Synchronized
        override fun getSize(): Long = if (closed) -1L else totalSize

        @Synchronized
        override fun close() {
            if (closed) return
            closed = true
            runCatching { raf.close() }
        }
    }

    /**
     * Attaches [file] to [player] using [FileMediaDataSource] first so privileged processes like
     * `com.android.settings` never fail `binder_translate_fd` on `system_app_data_file`.
     * Returns an [AutoCloseable] data source handle when active, or `null` if path fallback ran.
     */
    fun setMediaDataSource(player: MediaPlayer, file: File): AutoCloseable? {
        val ds = runCatching { FileMediaDataSource(file) }.getOrNull()
        if (ds != null) {
            val attached = runCatching {
                player.setDataSource(ds)
                true
            }.getOrDefault(false)
            if (attached) return ds
            runCatching { ds.close() }
        }
        player.setDataSource(file.absolutePath)
        return null
    }

    fun readVideoInfo(file: File): VideoInfo {
        val retriever = MediaMetadataRetriever()
        var ds: FileMediaDataSource? = null
        return try {
            val openedPath = runCatching {
                retriever.setDataSource(file.absolutePath)
                true
            }.getOrDefault(false)
            if (!openedPath) {
                ds = FileMediaDataSource(file)
                retriever.setDataSource(ds)
            }
            val w = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
            val h = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
            val rot = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
            if (w > 0 && h > 0) {
                val adjW = if (rot == 90 || rot == 270) h else w
                val adjH = if (rot == 90 || rot == 270) w else h
                VideoInfo(adjW, adjH, adjW.toFloat() / adjH.toFloat())
            } else {
                VideoInfo(0, 0, 1f)
            }
        } catch (_: Throwable) {
            VideoInfo(0, 0, 1f)
        } finally {
            runCatching { ds?.close() }
            runCatching { retriever.release() }
        }
    }

    fun computeCenterCropMatrix(
        viewWidth: Int,
        viewHeight: Int,
        contentWidth: Int,
        contentHeight: Int,
    ): Matrix {
        val matrix = Matrix()
        if (viewWidth <= 0 || viewHeight <= 0 || contentWidth <= 0 || contentHeight <= 0) return matrix
        val viewRatio = viewWidth.toFloat() / viewHeight.toFloat()
        val contentRatio = contentWidth.toFloat() / contentHeight.toFloat()
        val scaleX: Float
        val scaleY: Float
        if (contentRatio > viewRatio) {
            scaleX = contentRatio / viewRatio
            scaleY = 1f
        } else {
            scaleX = 1f
            scaleY = viewRatio / contentRatio
        }
        matrix.setScale(scaleX, scaleY, viewWidth * 0.5f, viewHeight * 0.5f)
        return matrix
    }

    fun syncProviderSlotAsync(
        context: Context,
        providerPath: String,
        cacheSubDir: String,
        slotKey: String,
        expectedVersion: String,
        mime: String,
        onReady: (File?) -> Unit,
    ) {
        if (expectedVersion.isBlank()) {
            onReady(null)
            return
        }
        getCachedSlotFile(context, cacheSubDir, slotKey, expectedVersion)?.let { cached ->
            onReady(cached)
            return
        }
        val key = "$cacheSubDir/$slotKey:$expectedVersion"
        if (!inFlight.add(key)) return

        val appCtx = context.applicationContext
        IdleIoPool.execute {
            var resolved: File? = null
            try {
                val uri = Uri.parse("content://$PROVIDER_AUTHORITY/$providerPath")
                val dir = resolveStorageDir(appCtx, cacheSubDir)
                val ext = extensionForMime(mime)
                val tmp = File(dir, "${slotKey}_tmp_${System.currentTimeMillis()}.$ext")
                val copied = appCtx.contentResolver.openInputStream(uri)?.use { input ->
                    tmp.outputStream().use { out ->
                        input.copyTo(out, bufferSize = 64 * 1024)
                    }
                    true
                } ?: false

                if (copied && tmp.exists() && tmp.length() > 0L) {
                    dir.listFiles()?.forEach { old ->
                        if (old.name.startsWith("${slotKey}_media")) old.delete()
                    }
                    val dest = File(dir, "${slotKey}_media.$ext")
                    if (!tmp.renameTo(dest)) {
                        tmp.copyTo(dest, overwrite = true)
                        tmp.delete()
                    }
                    File(dir, "$slotKey.ver").writeText(expectedVersion)
                    resolved = dest
                    Log.i(TAG, "Synced $providerPath ver=$expectedVersion (${dest.length()}B)")
                } else {
                    tmp.delete()
                }
            } catch (t: Throwable) {
                Log.w(TAG, "syncProviderSlotAsync($providerPath) failed: ${t.message}")
            } finally {
                inFlight.remove(key)
                val out = resolved
                mainHandler.post { onReady(out) }
            }
        }
    }

    fun getCachedSlotFile(
        context: Context,
        cacheSubDir: String,
        slotKey: String,
        expectedVersion: String,
    ): File? {
        if (expectedVersion.isBlank()) return null
        val dir = resolveStorageDir(context, cacheSubDir)
        val verFile = File(dir, "$slotKey.ver")
        val mediaFile = dir.listFiles()
            ?.firstOrNull { it.isFile && it.name.startsWith("${slotKey}_media") && it.length() > 0L }
            ?: return null
        val localVer = runCatching {
            if (verFile.exists()) verFile.readText().trim() else ""
        }.getOrDefault("")
        return if (localVer == expectedVersion) mediaFile else null
    }

    private fun resolveStorageDir(context: Context, subDir: String): File {
        val base = runCatching {
            context.createDeviceProtectedStorageContext()?.filesDir ?: context.filesDir
        }.getOrElse { context.filesDir }
        return File(base, subDir).apply { mkdirs() }
    }

    private fun extensionForMime(mime: String): String {
        val m = mime.lowercase()
        return when {
            "gif" in m -> "gif"
            "webp" in m -> "webp"
            "png" in m -> "png"
            "webm" in m -> "webm"
            "quicktime" in m || "mov" in m -> "mov"
            "video" in m || "mp4" in m -> "mp4"
            else -> "bin"
        }
    }
}
