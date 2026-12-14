package com.oneplus.newcolorxpsc.lsp

import android.content.Context
import android.graphics.Matrix
import android.graphics.drawable.Drawable
import android.media.MediaPlayer
import android.net.Uri
import com.oneplus.newcolorxpsc.lsp.core.MediaSupport
import java.io.File

/**
 * Process-local media cache & decoder inside `com.android.settings`, delegating shared
 * ContentProvider sync, bounded decoding, and center-crop scaling to [MediaSupport].
 */
internal object SettingsMediaCache {
    private const val PROVIDER_AUTHORITY = "com.oneplus.newcolorxpsc.aodmedia"
    private const val CACHE_SUBDIR = "nc_settings_media"

    fun providerUri(slotId: String): Uri = Uri.parse("content://$PROVIDER_AUTHORITY/settings/$slotId")

    fun getCachedFile(context: Context, slotId: String, expectedVersion: String): File? =
        MediaSupport.getCachedSlotFile(context, CACHE_SUBDIR, slotId, expectedVersion)

    fun syncSlotAsync(
        context: Context,
        slotId: String,
        expectedVersion: String,
        mime: String,
        onReady: (File?) -> Unit,
    ) {
        MediaSupport.syncProviderSlotAsync(
            context = context,
            providerPath = "settings/$slotId",
            cacheSubDir = CACHE_SUBDIR,
            slotKey = slotId,
            expectedVersion = expectedVersion,
            mime = mime,
            onReady = onReady,
        )
    }

    fun decodeDrawable(file: File, maxSizePx: Int = 1280): Drawable? =
        MediaSupport.decodeBoundedDrawable(file, maxSizePx)

    fun setMediaDataSource(player: MediaPlayer, file: File): AutoCloseable? =
        MediaSupport.setMediaDataSource(player, file)

    fun computeCenterCropMatrix(
        viewWidth: Int,
        viewHeight: Int,
        videoWidth: Int,
        videoHeight: Int,
    ): Matrix = MediaSupport.computeCenterCropMatrix(viewWidth, viewHeight, videoWidth, videoHeight)
}
