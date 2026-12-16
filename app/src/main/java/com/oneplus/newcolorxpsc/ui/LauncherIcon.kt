package com.oneplus.newcolorxpsc.ui

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.ColorDrawable
import android.provider.Settings
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.oneplus.newcolorxpsc.R
import com.oneplus.newcolorxpsc.iconBits
import com.oneplus.newcolorxpsc.useDarkIcon
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal val LocalLauncherIcon = compositionLocalOf<Painter> { error("Missing launcher icon") }

@Composable
internal fun rememberLauncherIcon(): Painter {
    val context = LocalContext.current.applicationContext
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val config = LocalConfiguration.current
    val icon by produceState<Painter?>(null, context, lifecycle, config) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            value = withContext(Dispatchers.IO) {
                runCatching { context.launcherPainter() }.getOrNull()
            }
        }
    }
    return icon ?: painterResource(R.drawable.mascot_avatar)
}

private fun Context.launcherPainter(): Painter {
    val night = ComponentName(this, "$packageName.DarkLauncher")
    val dark = packageManager.getComponentEnabledSetting(night) == PackageManager.COMPONENT_ENABLED_STATE_ENABLED
    val active = if (dark) night else ComponentName(this, "$packageName.LightLauncher")
    val config = resources.configuration
    val bits = config.iconBits()
    val theme = bits?.let { (it ushr 4).toInt() and 15 }
    val icon = if (bits != null && (theme == 3 || theme == 8)) {
        val useNight = useDarkIcon(bits, config.isNightModeActive)
        val palette = if (bits and (1L shl 60) != 0L) {
            val raw = runCatching {
                Settings.System.getString(contentResolver, "icon_material_style_and_seed_color")
            }.getOrNull()
            wallpaperIconColors(raw, useNight)
        } else null
        val accent = getColor(android.R.color.system_accent1_100)
        val background = palette?.first ?: if (useNight) getColor(android.R.color.system_neutral1_800) else accent
        val foreground = palette?.second ?: if (useNight) accent else getColor(android.R.color.system_neutral2_700)
        val mark = requireNotNull(getDrawable(R.drawable.ic_launcher_foreground)).mutate()
        mark.setTint(foreground)
        AdaptiveIconDrawable(ColorDrawable(background), mark)
    } else {
        packageManager.getActivityIcon(active)
    }
    return BitmapPainter(icon.toBitmap(256, 256).asImageBitmap())
}

// ColorOS stores two metadata fields, then foreground/background for day and night.
internal fun wallpaperIconColors(raw: String?, dark: Boolean): Pair<Int, Int>? {
    val fields = raw?.split(',') ?: return null
    if (fields.size < 6) return null
    val index = if (dark) 4 else 2
    val foreground = fields[index].trim().toIntOrNull() ?: return null
    val background = fields[index + 1].trim().toIntOrNull() ?: return null
    return background to foreground
}
