package com.oneplus.newcolorxpsc.system

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import com.oneplus.newcolorxpsc.lsp.LspPrefs
import com.oneplus.newcolorxpsc.lsp.LspServiceBridge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStream
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.util.UUID
import java.util.concurrent.atomic.AtomicReference
import java.util.concurrent.TimeUnit

data class DeviceDiagnostics(
    val model: String,
    val marketName: String,
    val androidVersion: String,
    val apiLevel: Int,
    val colorOsVersion: String,
    val buildDisplayId: String,
    val kernelVersion: String,
    val rootStatus: String,
    val isRootAvailable: Boolean,
    val isLsposedConnected: Boolean,
)

object RootAndLspHelper {
    private const val SU_COMMAND_TIMEOUT_MS = 6_000L
    private const val SU_STREAM_TIMEOUT_MS = 6_000L
    private const val MAX_COMMAND_OUTPUT_CHARS = 64 * 1024

    /**
     * Standard LSPosed self-hook check. When the module is enabled in LSPosed,
     * the Xposed entry hook replaces this return value with `true`.
     */
    @JvmStatic
    fun isLsposedModuleActive(): Boolean = LspServiceBridge.isActive()

    fun getSystemProperty(key: String, default: String = ""): String {
        return try {
            val cls = Class.forName("android.os.SystemProperties")
            val get = cls.getMethod("get", String::class.java, String::class.java)
            (get.invoke(null, key, default) as? String).orEmpty().ifBlank { default }
        } catch (_: Throwable) {
            default
        }
    }

    fun readMarketName(): String =
        getSystemProperty("ro.vendor.oplus.market.name", "")
            .ifBlank { getSystemProperty("ro.oplus.market.name", "") }
            .ifBlank { Build.MODEL }

    fun readColorOsLabel(): String =
        getSystemProperty("ro.build.version.oplusrom", "")
            .ifBlank { getSystemProperty("ro.build.version.oplusrom.display", "") }
            .ifBlank { getSystemProperty("ro.build.version.opporom", "") }
            .ifBlank { getSystemProperty("ro.build.version.realmecustom", "") }
            .ifBlank { "Android ${Build.VERSION.RELEASE}" }

    suspend fun collectDiagnostics(): DeviceDiagnostics = withContext(Dispatchers.IO) {
        val rootResult = runSuCommand("id -u")
        val isRoot = rootResult.success && rootResult.output.lineSequence().firstOrNull()?.trim() == "0"
        val suVer = if (isRoot) {
            runSuCommand("su -v").output.lineSequence().firstOrNull { it.isNotBlank() }?.trim()
        } else {
            null
        }
        val rootLabel = when {
            isRoot && !suVer.isNullOrBlank() -> suVer
            isRoot -> "Root granted"
            else -> "Not granted"
        }

        DeviceDiagnostics(
            model = "${Build.MANUFACTURER} ${Build.MODEL}",
            marketName = readMarketName(),
            androidVersion = Build.VERSION.RELEASE,
            apiLevel = Build.VERSION.SDK_INT,
            colorOsVersion = readColorOsLabel(),
            buildDisplayId = Build.DISPLAY,
            kernelVersion = System.getProperty("os.version") ?: "Unknown",
            rootStatus = rootLabel,
            isRootAvailable = isRoot,
            isLsposedConnected = isLsposedModuleActive(),
        )
    }

    suspend fun restartSystemUi(): CommandResult = withContext(Dispatchers.IO) {
        runSuCommand("pkill -f com.android.systemui")
    }

    suspend fun restartSettings(): CommandResult = withContext(Dispatchers.IO) {
        runSuCommand("am force-stop com.android.settings")
    }

    @Volatile
    private var cachedWallpaperBitmap: Bitmap? = null

    fun getAppVersionName(context: Context): String = runCatching {
        val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0)
        }
        info.versionName.orEmpty().ifBlank { "1.1.0" }
    }.getOrDefault("1.1.0")

    fun getAppVersionCode(context: Context): Long = runCatching {
        val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0)
        }
        info.longVersionCode
    }.getOrDefault(2L)

    fun getAppVersionLabel(context: Context): String =
        "${getAppVersionName(context)} (${getAppVersionCode(context)})"

    /**
     * Launches LSPosed Manager directly via package launcher, shortcut intent, or root shell.
     * Returns `false` only if no LSPosed Manager entry point could be opened (parasitic mode without shortcut).
     */
    fun openLsposedManager(context: Context): Boolean {
        val candidates = listOf(
            Intent.ACTION_MAIN to ComponentName("org.lsposed.manager", "org.lsposed.manager.ui.activity.MainActivity"),
            Intent.ACTION_MAIN to ComponentName("io.github.libxposed.manager", "io.github.libxposed.manager.ui.activity.MainActivity"),
        )
        for (pkg in listOf("org.lsposed.manager", "io.github.libxposed.manager")) {
            val launch = context.packageManager.getLaunchIntentForPackage(pkg)
            if (launch != null) {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (runCatching { context.startActivity(launch) }.isSuccess) return true
            }
        }
        for ((action, cmp) in candidates) {
            val intent = Intent(action).setComponent(cmp).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (runCatching { context.startActivity(intent) }.isSuccess) return true
        }
        val rootLaunched = runCatching {
            runSuCommand("am start -a android.intent.action.MAIN -c org.lsposed.manager.LAUNCH_MANAGER").success ||
                runSuCommand("am start -n com.android.shell/.BugreportWarningActivity >/dev/null 2>&1; am start -n org.lsposed.manager/.ui.activity.MainActivity").success
        }.getOrDefault(false)
        return rootLaunched
    }

    fun getCachedWallpaper(): Bitmap? = cachedWallpaperBitmap?.takeUnless { it.isRecycled }

    suspend fun loadSystemWallpaper(maxSidePx: Int = 1920): Bitmap? = withContext(Dispatchers.IO) {
        cachedWallpaperBitmap?.takeUnless { it.isRecycled }?.let { return@withContext it }

        // Read the wallpaper through the existing root bridge. This avoids privileged
        // WallpaperManager calls and keeps the update screen deterministic on OEM builds.
        val paths = listOf(
            "/data/system/users/0/wallpaper_orig",
            "/data/system/users/0/wallpaper",
            "/data/system/users/0/wallpaper_lock_orig",
            "/data/system/users/0/wallpaper_lock",
        )
        for (path in paths) {
            val bmp = runCatching {
                val bounds = readSuStream(path) { input ->
                    BitmapFactory.Options().apply {
                        inJustDecodeBounds = true
                        BitmapFactory.decodeStream(input, null, this)
                    }
                } ?: return@runCatching null
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
                var sample = 1
                while (bounds.outWidth / sample > maxSidePx.coerceAtLeast(1) ||
                    bounds.outHeight / sample > maxSidePx.coerceAtLeast(1)
                ) {
                    sample *= 2
                }
                readSuStream(path) { input ->
                    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                    BitmapFactory.decodeStream(input, null, opts)
                }
            }.getOrNull()
            if (bmp != null) {
                cachedWallpaperBitmap = bmp
                return@withContext bmp
            }
        }
        null
    }

    /** Reads a root-owned file with a bounded reader, so a broken su/cat cannot block the UI. */
    private fun <T> readSuStream(path: String, block: (InputStream) -> T): T? {
        val process = runCatching {
            ProcessBuilder("su", "-c", "cat ${shellQuote(path)}")
                .redirectErrorStream(true)
                .start()
        }.getOrNull() ?: return null
        val result = AtomicReference<T?>()
        val reader = Thread({
            runCatching {
                process.inputStream.use { result.set(block(it)) }
            }
        }, "nc-su-stream").apply { isDaemon = true }
        reader.start()
        reader.join(SU_STREAM_TIMEOUT_MS)
        if (reader.isAlive) {
            process.destroyForcibly()
            runCatching { process.inputStream.close() }
            reader.interrupt()
            reader.join(250L)
            return null
        }
        if (!process.waitFor(250L, TimeUnit.MILLISECONDS)) {
            process.destroyForcibly()
            return null
        }
        return result.get().takeIf { process.exitValue() == 0 }
    }

    private fun shellQuote(value: String): String =
        "'${value.replace("'", "'\\''")}'"

    private fun appendOutput(output: StringBuilder, line: String) {
        if (output.length >= MAX_COMMAND_OUTPUT_CHARS) return
        if (output.isNotEmpty()) output.append('\n')
        val remaining = MAX_COMMAND_OUTPUT_CHARS - output.length
        output.append(line, 0, line.length.coerceAtMost(remaining))
    }

    private fun startProcessOutputReader(process: Process): Pair<StringBuilder, Thread> {
        val output = StringBuilder()
        val reader = Thread({
            runCatching {
                process.inputStream.bufferedReader().useLines { lines ->
                    lines.forEach { line ->
                        synchronized(output) { appendOutput(output, line) }
                    }
                }
            }
        }, "nc-su-output").apply { isDaemon = true }
        reader.start()
        return output to reader
    }

    private fun finishProcessOutput(output: StringBuilder, reader: Thread): String {
        reader.join(SU_COMMAND_TIMEOUT_MS)
        if (reader.isAlive) {
            reader.interrupt()
            reader.join(250L)
        }
        return synchronized(output) { output.toString().trim() }
    }

    fun shareBugReport(context: Context, diagnostics: DeviceDiagnostics) {
        val compatibility = DeviceCompatibility.detect(context)
        val report = buildString {
            appendLine("=== NewColorXPsc Bug Report ===")
            appendLine("Device: ${diagnostics.model} (${diagnostics.marketName})")
            appendLine("Android: ${diagnostics.androidVersion} (API ${diagnostics.apiLevel})")
            appendLine("ColorOS: ${diagnostics.colorOsVersion}")
            appendLine("Build: ${diagnostics.buildDisplayId}")
            appendLine("Kernel: ${diagnostics.kernelVersion}")
            appendLine("Root: ${diagnostics.rootStatus}")
            appendLine("LSPosed: ${if (diagnostics.isLsposedConnected) "Connected" else "Not connected"}")
            appendLine("Safe mode: ${if (LspServiceBridge.getBoolean(context, LspPrefs.KEY_SAFE_MODE, LspPrefs.DEFAULT_SAFE_MODE)) "Enabled" else "Disabled"}")
            appendLine("Oplus family: ${compatibility.isOplusFamily}")
            appendLine("OnePlus: ${compatibility.isOnePlus}")
            appendLine("ColorOS major: ${compatibility.colorOsMajor}")
            appendLine("AOD: ${compatibility.hasAodSupport}")
            appendLine("Panoramic AOD: ${compatibility.hasPanoramicAodSupport}")
            appendLine("UDFPS: ${compatibility.hasUdfps}")
            appendLine("Freeform: ${compatibility.hasFreeformFeature}")
            appendLine("Legacy/low-end: ${compatibility.isLegacyOrLowEnd}")
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "NewColorXPsc Bug Report")
            putExtra(Intent.EXTRA_TEXT, report)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, "Share bug report"))
    }

    data class CommandResult(val success: Boolean, val output: String)

    private val suLock = Any()
    private var suProcess: Process? = null
    private var suWriter: BufferedWriter? = null
    private var suReader: BufferedReader? = null

    private fun closeSuSessionLocked() {
        runCatching { suWriter?.close() }
        runCatching { suReader?.close() }
        runCatching { suProcess?.destroyForcibly() }
        suWriter = null
        suReader = null
        suProcess = null
    }

    private fun ensureSuSessionLocked(): Pair<BufferedWriter, BufferedReader>? {
        val p = suProcess
        val w = suWriter
        val r = suReader
        if (p != null && p.isAlive && w != null && r != null) {
            return w to r
        }
        closeSuSessionLocked()
        return runCatching {
            val proc = ProcessBuilder("su")
                .redirectErrorStream(true)
                .start()
            val writer = BufferedWriter(OutputStreamWriter(proc.outputStream))
            val reader = BufferedReader(InputStreamReader(proc.inputStream))
            suProcess = proc
            suWriter = writer
            suReader = reader
            writer to reader
        }.getOrNull()
    }

    /**
     * Executes [command] via a persistent interactive `su` shell session to avoid
     * process fork/exec overhead on repeated tweaks, with a bounded one-shot fallback.
     */
    internal fun runSuCommand(command: String): CommandResult {
        synchronized(suLock) {
            val session = ensureSuSessionLocked()
            if (session != null) {
                val (writer, reader) = session
                val sentinel = "__NC_END_${UUID.randomUUID().toString().replace("-", "")}__"
                val streamed = runCatching {
                    writer.write(command)
                    writer.newLine()
                    writer.write("echo $sentinel:$?")
                    writer.newLine()
                    writer.flush()

                    val out = StringBuilder()
                    var exitCode = -1
                    val deadlineNs = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(SU_COMMAND_TIMEOUT_MS)
                    while (System.nanoTime() < deadlineNs) {
                        if (!reader.ready()) {
                            if (suProcess?.isAlive != true) break
                            Thread.sleep(4L)
                            continue
                        }
                        val line = reader.readLine() ?: break
                        val markerIdx = line.indexOf(sentinel)
                        if (markerIdx >= 0) {
                            exitCode = line.substring(markerIdx + sentinel.length + 1).trim().toIntOrNull() ?: 0
                            break
                        }
                        appendOutput(out, line)
                    }
                    if (exitCode == -1) {
                        closeSuSessionLocked()
                        null
                    } else {
                        CommandResult(success = exitCode == 0, output = out.toString().trim())
                    }
                }.getOrNull()
                if (streamed != null) return streamed
                closeSuSessionLocked()
            }
        }

        return try {
            val process = ProcessBuilder("su", "-c", command)
                .redirectErrorStream(true)
                .start()
            val (output, outputReader) = startProcessOutputReader(process)
            val finished = process.waitFor(SU_COMMAND_TIMEOUT_MS, TimeUnit.MILLISECONDS)
            if (!finished) {
                process.destroyForcibly()
                runCatching { process.inputStream.close() }
                outputReader.interrupt()
                outputReader.join(250L)
                return CommandResult(success = false, output = "su command timed out")
            }
            val captured = finishProcessOutput(output, outputReader)
            CommandResult(success = process.exitValue() == 0, output = captured)
        } catch (t: Throwable) {
            CommandResult(success = false, output = t.message.orEmpty())
        }
    }
}
