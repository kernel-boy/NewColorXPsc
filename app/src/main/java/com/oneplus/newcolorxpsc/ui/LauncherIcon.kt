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
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Path
import android.graphics.RectF
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposePath
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.oneplus.newcolorxpsc.R
import com.oneplus.newcolorxpsc.iconBits
import com.oneplus.newcolorxpsc.useDarkIcon
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal data class LauncherArtwork(val painter: Painter, val shape: Shape)

internal val LocalLauncherIcon = compositionLocalOf<LauncherArtwork> { error("Missing launcher icon") }

@Composable
internal fun rememberLauncherIcon(): LauncherArtwork {
    val context = LocalContext.current.applicationContext
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val config = LocalConfiguration.current
    val icon by produceState<LauncherArtwork?>(null, context, lifecycle, config) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            value = withContext(Dispatchers.IO) {
                runCatching { context.launcherPainter() }.getOrNull()
            }
        }
    }
    return icon ?: LauncherArtwork(painterResource(R.drawable.mascot_avatar), RoundedCornerShape(25))
}

private fun Context.launcherPainter(): LauncherArtwork {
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
    val adaptive = icon as? AdaptiveIconDrawable
    val shape = launcherShape(bits, adaptive)
    // Compose applies the shared mask once. Draw the layers without Android's outer mask.
    val bitmap = if (adaptive == null) icon.toBitmap(256, 256) else {
        Bitmap.createBitmap(256, 256, Bitmap.Config.ARGB_8888).also {
            val canvas = Canvas(it)
            adaptive.background?.mutate()?.apply {
                setBounds(0, 0, 256, 256)
                draw(canvas)
            }
            // The cube and orbits occupy the middle half of the padded foreground.
            adaptive.foreground?.mutate()?.apply {
                setBounds(-54, -56, 306, 304)
                draw(canvas)
            }
        }
    }
    return LauncherArtwork(BitmapPainter(bitmap.asImageBitmap()), shape)
}

private fun launcherShape(bits: Long?, icon: AdaptiveIconDrawable?): Shape {
    // Oplus stores the corner radius in units of 1/150 of the icon width.
    if (bits != null) {
        val radius = (bits ushr 48).toInt() and 0xfff
        if (radius == 75) return CircleShape
        val theme = (bits ushr 4).toInt() and 15
        val shape = (bits ushr 12).toInt() and 15
        if (theme == 3 && shape == 0 && radius < 75) {
            return RoundedCornerShape((radius * 100 + 75) / 150)
        }
    }
    if (icon == null) return RoundedCornerShape(25)
    icon.setBounds(0, 0, 256, 256)
    val mask = Path(icon.iconMask)
    if (mask.isEmpty) return RoundedCornerShape(25)
    val bounds = RectF().also { mask.computeBounds(it, true) }
    return GenericShape { size, _ ->
        val transform = Matrix().apply {
            setRectToRect(bounds, RectF(0f, 0f, size.width, size.height), Matrix.ScaleToFit.CENTER)
        }
        val scaled = Path()
        mask.transform(transform, scaled)
        addPath(scaled.asComposePath())
    }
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
