package com.oneplus.newcolorxpsc.system

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.Binder
import android.os.ParcelFileDescriptor
import android.os.Process
import com.oneplus.newcolorxpsc.lsp.LspPrefs
import com.oneplus.newcolorxpsc.lsp.LspServiceBridge
import java.io.FileNotFoundException

/**
 * Exposes custom AOD and Settings media files solely to trusted system processes
 * (`com.android.systemui`, `com.android.settings`, system UID, self) so hooked apps
 * can cache and render user media safely under strict SELinux policies.
 */
class AodMediaProvider : ContentProvider() {
    companion object {
        const val AUTHORITY = "com.oneplus.newcolorxpsc.aodmedia"
        val CURRENT_MEDIA_URI: Uri = Uri.parse("content://$AUTHORITY/current")

        private val TRUSTED_PACKAGES = setOf(
            "com.android.systemui",
            "com.android.settings",
        )
    }

    override fun onCreate(): Boolean = true

    private fun enforceTrustedCaller() {
        val uid = Binder.getCallingUid()
        if (uid == Process.myUid() || uid == Process.SYSTEM_UID) return
        val ctx = context ?: throw SecurityException("Provider context unavailable")
        val pkgs = ctx.packageManager.getPackagesForUid(uid).orEmpty()
        if (pkgs.none { it in TRUSTED_PACKAGES }) {
            throw SecurityException("Caller uid=$uid not authorized for NewColorXPsc media access")
        }
    }

    private sealed interface MediaRoute {
        data object AodCurrent : MediaRoute
        data class SettingsSlot(val slot: SettingsMediaStore.Slot) : MediaRoute
    }

    private fun resolveRoute(uri: Uri): MediaRoute {
        val segments = uri.pathSegments
        if (segments.size == 1 && segments[0] == "current") {
            return MediaRoute.AodCurrent
        }
        if (segments.size == 2 && segments[0] == "settings") {
            val slot = SettingsMediaStore.Slot.fromSegment(segments[1])
                ?: throw FileNotFoundException("Unknown settings media slot: ${segments[1]}")
            return MediaRoute.SettingsSlot(slot)
        }
        throw FileNotFoundException("Unknown media URI: $uri")
    }

    override fun getType(uri: Uri): String? {
        enforceTrustedCaller()
        val ctx = context ?: return null
        val mimeKey = when (val route = runCatching { resolveRoute(uri) }.getOrNull()) {
            is MediaRoute.SettingsSlot -> route.slot.mimeKey
            MediaRoute.AodCurrent -> LspPrefs.KEY_AOD_MEDIA_LAYER_MIME
            null -> return null
        }
        return LspServiceBridge.getString(ctx, mimeKey, "").takeIf { it.isNotBlank() }
    }

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        enforceTrustedCaller()
        if (mode != "r") throw SecurityException("Read-only provider")
        val ctx = context ?: throw FileNotFoundException("No context")
        val file = when (val route = resolveRoute(uri)) {
            MediaRoute.AodCurrent -> AodMediaStore.getCurrentMediaFile(ctx)
            is MediaRoute.SettingsSlot -> SettingsMediaStore.getSlotFile(ctx, route.slot)
        } ?: throw FileNotFoundException("No media configured for $uri")
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
    }

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor {
        enforceTrustedCaller()
        val ctx = context
        val cursor = MatrixCursor(arrayOf("type", "mime", "version", "size"))
        if (ctx != null) {
            when (val route = resolveRoute(uri)) {
                MediaRoute.AodCurrent -> {
                    val file = AodMediaStore.getCurrentMediaFile(ctx)
                    val type = LspServiceBridge.getString(ctx, LspPrefs.KEY_AOD_MEDIA_LAYER_TYPE, "")
                    val mime = LspServiceBridge.getString(ctx, LspPrefs.KEY_AOD_MEDIA_LAYER_MIME, "")
                    val version = LspServiceBridge.getString(ctx, LspPrefs.KEY_AOD_MEDIA_LAYER_VERSION, "")
                    cursor.addRow(arrayOf<Any>(type, mime, version, file?.length() ?: 0L))
                }
                is MediaRoute.SettingsSlot -> {
                    val file = SettingsMediaStore.getSlotFile(ctx, route.slot)
                    val type = LspServiceBridge.getString(ctx, route.slot.typeKey, "")
                    val mime = LspServiceBridge.getString(ctx, route.slot.mimeKey, "")
                    val version = LspServiceBridge.getString(ctx, route.slot.versionKey, "")
                    cursor.addRow(arrayOf<Any>(type, mime, version, file?.length() ?: 0L))
                }
            }
        }
        return cursor
    }

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0
    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?,
    ): Int = 0
}
