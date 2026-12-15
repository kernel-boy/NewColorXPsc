package com.oneplus.newcolorxpsc.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AddToHomeScreen
import androidx.compose.material3.Icon
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.oneplus.coloros17.ui.components.SettingsCardRow
import com.oneplus.coloros17.ui.components.SettingsGroup
import com.oneplus.coloros17.ui.components.SettingsDivider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

private data class OptionalIcon(val id: String, val label: String, val file: String, val sha256: String)

private val optionalIcons = listOf(
    OptionalIcon("space", "Космос", "icon-space.png", "91c5a501963ec763b19a2f8971d844e94f37f57e9fc57e8a4172e07b1218ca3e"),
    OptionalIcon("insight", "Идея", "icon-insight.png", "6839f241bc4d7e248e32ad50af9b1ebefc135f9190033051a46586884e2ee56d"),
    OptionalIcon("green", "Зелёный куб", "icon-green.png", "10e132c05e6b00b9222fd6ae7e4adc6a52e7d4070bd61381bf6b6be42258d9af"),
)

@Composable
internal fun ProjectIconPicker() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var loading by remember { mutableStateOf<String?>(null) }
    SettingsGroup(cornerRadius = 20.dp) {
        SettingsCardRow(
            title = "Иконки NewColorXPsc",
            summary = "Основная иконка · по умолчанию",
            leadingContent = {
                Icon(Icons.Rounded.Apps, contentDescription = null, modifier = Modifier.size(28.dp))
            },
            enabled = false,
        )
        optionalIcons.forEachIndexed { index, option ->
            SettingsDivider()
            SettingsCardRow(
                title = option.label,
                summary = if (loading == option.id) "Загрузка…" else "Скачать и добавить ярлык на экран",
                showArrow = true,
                leadingContent = {
                    Icon(Icons.Rounded.AddToHomeScreen, contentDescription = null, modifier = Modifier.size(24.dp))
                },
                onClick = {
                    if (loading != null) return@SettingsCardRow
                    scope.launch {
                        loading = option.id
                        val icon = runCatching { downloadIcon(option) }.getOrNull()
                        loading = null
                        if (icon == null) {
                            Toast.makeText(context, "Не удалось загрузить иконку", Toast.LENGTH_LONG).show()
                        } else requestPinnedIcon(context, option, icon)
                    }
                },
            )
        }
    }
}

private suspend fun downloadIcon(option: OptionalIcon): Bitmap? = withContext(Dispatchers.IO) {
    val connection = URL("https://github.com/kernel-boy/NewColorXPsc/releases/latest/download/${option.file}")
        .openConnection() as HttpURLConnection
    try {
        connection.connectTimeout = 8000
        connection.readTimeout = 12000
        connection.setRequestProperty("Accept-Encoding", "identity")
        if (connection.responseCode != HttpURLConnection.HTTP_OK || connection.contentLengthLong !in 1..1_000_000) {
            return@withContext null
        }
        val bytes = connection.inputStream.use { it.readNBytes(1_000_001) }
        if (bytes.size !in 1..1_000_000) return@withContext null
        val hash = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
        if (hash != option.sha256) return@withContext null
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.takeIf { it.width in 1..1024 && it.height in 1..1024 }
    } finally {
        connection.disconnect()
    }
}

private fun requestPinnedIcon(context: Context, option: OptionalIcon, bitmap: Bitmap) {
    if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) {
        Toast.makeText(context, "Этот экран запуска не поддерживает ярлыки приложений", Toast.LENGTH_LONG).show()
        return
    }
    val intent = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return
    val shortcut = ShortcutInfoCompat.Builder(context, "newcolorxpsc-icon-${option.id}")
        .setShortLabel("NewColorXPsc · ${option.label}")
        .setLongLabel("NewColorXPsc · ${option.label}")
        .setIcon(IconCompat.createWithAdaptiveBitmap(bitmap))
        .setIntent(intent)
        .build()
    ShortcutManagerCompat.requestPinShortcut(context, shortcut, null)
}
