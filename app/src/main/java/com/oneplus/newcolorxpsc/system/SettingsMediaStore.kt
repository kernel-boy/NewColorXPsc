package com.oneplus.newcolorxpsc.system

import android.content.Context
import android.net.Uri
import com.oneplus.newcolorxpsc.lsp.LspPrefs
import com.oneplus.newcolorxpsc.lsp.LspServiceBridge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Manages user-selected media assets for Settings customizations:
 * - [Slot.ABOUT_BANNER]: custom photo / GIF / video for the ColorOS 17 About Device card.
 * - [Slot.ABOUT_HOLD]: custom photo / GIF / video for press-and-hold easter egg animation.
 * - [Slot.STORAGE_TIP]: custom photo / sticker / GIF pinned at the end of the storage usage bar.
 */
object SettingsMediaStore {
    enum class Slot(
        val id: String,
        val enabledKey: String,
        val typeKey: String,
        val mimeKey: String,
        val versionKey: String,
    ) {
        ABOUT_BANNER(
            id = "about_banner",
            enabledKey = LspPrefs.KEY_SETTINGS_ABOUT_BANNER_ENABLED,
            typeKey = LspPrefs.KEY_SETTINGS_ABOUT_BANNER_TYPE,
            mimeKey = LspPrefs.KEY_SETTINGS_ABOUT_BANNER_MIME,
            versionKey = LspPrefs.KEY_SETTINGS_ABOUT_BANNER_VERSION,
        ),
        ABOUT_HOLD(
            id = "about_hold",
            enabledKey = LspPrefs.KEY_SETTINGS_ABOUT_HOLD_ENABLED,
            typeKey = LspPrefs.KEY_SETTINGS_ABOUT_HOLD_TYPE,
            mimeKey = LspPrefs.KEY_SETTINGS_ABOUT_HOLD_MIME,
            versionKey = LspPrefs.KEY_SETTINGS_ABOUT_HOLD_VERSION,
        ),
        STORAGE_TIP(
            id = "storage_tip",
            enabledKey = LspPrefs.KEY_SETTINGS_STORAGE_TIP_PHOTO_ENABLED,
            typeKey = LspPrefs.KEY_SETTINGS_STORAGE_TIP_TYPE,
            mimeKey = LspPrefs.KEY_SETTINGS_STORAGE_TIP_MIME,
            versionKey = LspPrefs.KEY_SETTINGS_STORAGE_TIP_VERSION,
        );

        companion object {
            fun fromSegment(segment: String?): Slot? = entries.firstOrNull { it.id == segment }
        }
    }

    private const val DIR_NAME = "settings_media"

    fun contentUriFor(slot: Slot): Uri =
        Uri.parse("content://${AodMediaProvider.AUTHORITY}/settings/${slot.id}")

    fun getSlotFile(context: Context, slot: Slot): File? {
        val dir = File(context.applicationContext.filesDir, DIR_NAME)
        if (!dir.exists()) return null
        val prefix = "${slot.id}_"
        return dir.listFiles()
            ?.firstOrNull { it.isFile && it.name.startsWith(prefix) && it.length() > 0L }
    }

    suspend fun importUri(context: Context, slot: Slot, uri: Uri): AodMediaImportResult {
        val prefix = "${slot.id}_media"
        val result = AodMediaStore.importUriToSlotDir(
            context = context,
            uri = uri,
            dirName = DIR_NAME,
            filePrefix = prefix,
        )
        if (!result.ok) return result

        if (slot == Slot.STORAGE_TIP && result.mediaType == AodMediaStore.TYPE_VIDEO) {
            withContext(Dispatchers.IO) {
                result.file?.delete()
            }
            return AodMediaImportResult(
                ok = false,
                error = "Storage bar tip supports photos and GIFs only",
            )
        }

        val version = System.currentTimeMillis()
        LspServiceBridge.setString(slot.typeKey, result.mediaType)
        LspServiceBridge.setString(slot.mimeKey, result.mimeType)
        LspServiceBridge.setString(slot.versionKey, version.toString())
        LspServiceBridge.setBoolean(slot.enabledKey, true)
        return result
    }

    suspend fun clearSlot(context: Context, slot: Slot) = withContext(Dispatchers.IO) {
        val dir = File(context.applicationContext.filesDir, DIR_NAME)
        if (dir.exists()) {
            val prefix = "${slot.id}_"
            dir.listFiles()?.forEach { file ->
                if (file.name.startsWith(prefix)) file.delete()
            }
        }
        LspServiceBridge.setBoolean(slot.enabledKey, false)
        LspServiceBridge.setString(slot.typeKey, "")
        LspServiceBridge.setString(slot.mimeKey, "")
        LspServiceBridge.setString(slot.versionKey, System.currentTimeMillis().toString())
    }
}
