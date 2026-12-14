package com.oneplus.newcolorxpsc.system

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Environment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class BrenoAiStatus(
    val installedCount: Int,
    val enabledCount: Int,
    val packages: List<String>,
) {
    val isActive: Boolean get() = enabledCount > 0
}

data class VaultPhoto(
    val id: String,
    val file: File,
    val timestamp: Long,
    val sizeBytes: Long,
)

object SystemAppManager {
    private val brenoPackages = listOf(
        "com.oplus.ovoicemanager",
        "com.oplus.ovoicemanager.wakeup",
        "com.oplus.aiwidgets",
        "com.oplus.aiunit",
        "com.oplus.aicall",
        "com.coloros.accessibilityassistant",
        "com.heytap.speechassist",
        "com.coloros.assistantscreen",
    )

    private const val MAX_VAULT_PHOTOS = 15

    suspend fun getBrenoAiStatus(context: Context): BrenoAiStatus = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        var installed = 0
        var enabled = 0
        val found = mutableListOf<String>()
        for (pkg in brenoPackages) {
            val info = runCatching { pm.getApplicationInfo(pkg, 0) }.getOrNull()
            if (info != null) {
                installed++
                found.add(pkg)
                if (info.enabled) enabled++
            }
        }
        BrenoAiStatus(installedCount = installed, enabledCount = enabled, packages = found)
    }

    suspend fun removeBrenoAiCompletely(): Boolean = withContext(Dispatchers.IO) {
        val cmds = brenoPackages.joinToString("; ") { pkg ->
            "pm disable-user --user 0 $pkg 2>/dev/null; pm uninstall --user 0 $pkg 2>/dev/null"
        } + "; true"
        RootAndLspHelper.runSuCommand(cmds).success
    }

    suspend fun restoreBrenoAi(): Boolean = withContext(Dispatchers.IO) {
        val cmds = brenoPackages.joinToString("; ") { pkg ->
            "pm install-existing --user 0 $pkg 2>/dev/null; pm enable $pkg 2>/dev/null"
        } + "; true"
        RootAndLspHelper.runSuCommand(cmds).success
    }

    private fun vaultDir(context: Context): File {
        val dir = File(context.filesDir, "deleted_vault")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun vaultStageDir(): File {
        val pics = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
        return File(pics, ".NewColorXPsc_Vault")
    }

    private fun vaultRestoreDir(): File {
        val pics = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
        return File(pics, "RestoredFromVault")
    }

    private fun apkExportDir(): File {
        val dl = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        return File(dl, "NewColorXPsc_APKs")
    }

    suspend fun loadVaultPhotos(context: Context): List<VaultPhoto> = withContext(Dispatchers.IO) {
        val dir = vaultDir(context)
        val stageDir = vaultStageDir()
        val stagePath = stageDir.absolutePath
        val directFiles = stageDir.listFiles()?.filter { it.isFile }.orEmpty()
        if (directFiles.isNotEmpty()) {
            directFiles.forEach { staged ->
                val dest = File(dir, staged.name)
                if (!dest.exists()) {
                    runCatching { staged.copyTo(dest, overwrite = false) }
                }
                staged.delete()
            }
            enforceVaultLimit(dir)
        } else {
            // Fallback via root when app lacks scoped storage permission for /sdcard/Pictures
            RootAndLspHelper.runSuCommand(
                "if [ -d '$stagePath' ] && [ \"\$(ls -A '$stagePath' 2>/dev/null)\" ]; then " +
                    "mv '$stagePath'/* '${dir.absolutePath}/' 2>/dev/null; " +
                    "chmod 600 '${dir.absolutePath}'/* 2>/dev/null; " +
                    "fi; true",
            )
            enforceVaultLimit(dir)
        }
        dir.listFiles()
            ?.filter { it.isFile }
            ?.sortedByDescending { it.lastModified() }
            ?.map { file ->
                VaultPhoto(
                    id = file.name,
                    file = file,
                    timestamp = file.lastModified(),
                    sizeBytes = file.length(),
                )
            }
            .orEmpty()
    }

    suspend fun addToVault(context: Context, sourcePath: String): Boolean = withContext(Dispatchers.IO) {
        val src = File(sourcePath)
        if (!src.exists() || !src.isFile) return@withContext false
        val dir = vaultDir(context)
        val dest = File(dir, "${System.currentTimeMillis()}_${src.name}")
        runCatching {
            src.copyTo(dest, overwrite = true)
            enforceVaultLimit(dir)
            true
        }.getOrDefault(false)
    }

    suspend fun restoreFromVault(context: Context, photo: VaultPhoto): Boolean = withContext(Dispatchers.IO) {
        val outDir = vaultRestoreDir()
        val target = File(outDir, photo.file.name)
        val cmd = "mkdir -p '${outDir.absolutePath}' && cp '${photo.file.absolutePath}' '${target.absolutePath}' && chmod 644 '${target.absolutePath}' && am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d 'file://${target.absolutePath}' >/dev/null 2>&1"
        val ok = RootAndLspHelper.runSuCommand(cmd).success
        if (ok) photo.file.delete()
        ok
    }

    suspend fun clearVault(context: Context) = withContext(Dispatchers.IO) {
        vaultDir(context).listFiles()?.forEach { it.delete() }
    }

    private fun enforceVaultLimit(dir: File) {
        val files = dir.listFiles()?.filter { it.isFile }?.sortedByDescending { it.lastModified() }.orEmpty()
        if (files.size > MAX_VAULT_PHOTOS) {
            files.drop(MAX_VAULT_PHOTOS).forEach { it.delete() }
        }
    }

    fun decodeVaultThumbnail(file: File, maxSizePx: Int = 256): Bitmap? {
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            var sampleSize = 1
            while (bounds.outWidth / sampleSize > maxSizePx || bounds.outHeight / sampleSize > maxSizePx) {
                sampleSize *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            BitmapFactory.decodeFile(file.absolutePath, opts)
        }.getOrNull()
    }

    suspend fun extractAppToApk(context: Context, packageName: String): String? = withContext(Dispatchers.IO) {
        val info = runCatching { context.packageManager.getApplicationInfo(packageName, 0) }.getOrNull()
            ?: return@withContext null
        val src = info.sourceDir ?: return@withContext null
        val outDir = apkExportDir()
        val outFile = File(outDir, "${packageName}.apk")
        val ok = RootAndLspHelper.runSuCommand(
            "mkdir -p '${outDir.absolutePath}' && cp '$src' '${outFile.absolutePath}' && chmod 644 '${outFile.absolutePath}'",
        ).success
        if (ok) outFile.absolutePath else null
    }
}
