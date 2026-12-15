package com.oneplus.newcolorxpsc.ui

import android.app.WallpaperColors
import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.UserManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.withResumed
import com.oneplus.newcolorxpsc.system.DeviceCompatibility
import com.oneplus.newcolorxpsc.system.RootAndLspHelper
import java.io.File
import java.io.FileDescriptor
import java.io.FileInputStream
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal data class UpdateBackdrop(val colors: WallpaperColors? = null, val image: ImageBitmap? = null)

/** Never attach the launcher wallpaper surface to the activity during an exit transition. */
@Composable
internal fun rememberUpdateBackdrop(): State<UpdateBackdrop> {
    val context = LocalContext.current.applicationContext
    val owner = LocalLifecycleOwner.current
    return produceState(UpdateBackdrop(), context, owner) {
        val loaded = withContext(Dispatchers.IO) {
            val manager = WallpaperManager.getInstance(context)
            val colors = runCatching { manager.getWallpaperColors(WallpaperManager.FLAG_SYSTEM) }.getOrNull()
            val limit = if (DeviceCompatibility.isLegacyOrLowEndFast(context)) 1080 else 2048
            val bitmap = runCatching {
                val ownerProfile = context.getSystemService(UserManager::class.java)?.isSystemUser == true
                if (ownerProfile && RootAndLspHelper.rootConfirmed && manager.wallpaperInfo == null) {
                    readOwnerWallpaper(context, limit)
                } else null
            }.getOrNull()
            UpdateBackdrop(colors, bitmap?.asImageBitmap())
        }
        // A slow read must not change the background halfway through a back gesture.
        owner.lifecycle.withResumed { value = loaded }
    }
}

private fun decodeWallpaper(fd: FileDescriptor, limit: Int): Bitmap? {
    val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFileDescriptor(fd, null, options)
    if (options.outWidth <= 0 || options.outHeight <= 0) return null
    options.inSampleSize = wallpaperSample(options.outWidth, options.outHeight, limit)
    options.inJustDecodeBounds = false
    return BitmapFactory.decodeFileDescriptor(fd, null, options)?.apply { prepareToDraw() }
}

// Only the primary user's home wallpaper, after successful root diagnostics.
// Unlink the private temporary file before reading. Both open descriptors stay valid.
private fun readOwnerWallpaper(context: Context, limit: Int): Bitmap? {
    val temp = File.createTempFile("wallpaper-", ".tmp", context.cacheDir)
    try {
        FileInputStream(temp).use { input ->
            val process = ProcessBuilder("su", "-c",
                "cat /data/system/users/0/wallpaper 2>/dev/null || cat /data/system/users/0/wallpaper_orig")
                .redirectOutput(temp).start()
            try {
                temp.delete()
                if (!process.waitFor(2500, TimeUnit.MILLISECONDS) || process.exitValue() != 0) return null
                return decodeWallpaper(input.fd, limit)
            } finally {
                if (process.isAlive) process.destroyForcibly()
                process.errorStream.close()
                process.outputStream.close()
            }
        }
    } finally {
        temp.delete()
    }
}
