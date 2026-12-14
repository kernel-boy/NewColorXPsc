package com.oneplus.newcolorxpsc.ui.common

import android.content.ComponentCallbacks2
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.res.Configuration
import android.util.LruCache
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.oneplus.coloros17.ui.components.ColorOS17SpotlightSlider
import com.oneplus.coloros17.ui.glass.ColorOsLiquidPill
import com.oneplus.coloros17.ui.theme.ColorOS17Theme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal data class InstalledAppEntry(
    val packageName: String,
    val label: String,
    val icon: ImageBitmap?,
)

/**
 * Shared memory-bounded LRU app icon loader & user-app query helper.
 * Caps decoded icon size (default 96x96) instead of keeping unscaled 432x432 launcher icons in RAM,
 * executes PackageManager queries off the main thread, and drops entries under memory pressure.
 */
internal object AppIconLoader {
    private val cache = LruCache<String, ImageBitmap>(64)

    @Volatile
    private var trimHookRegistered = false

    fun loadIcon(context: Context, info: ApplicationInfo, sizePx: Int = 96): ImageBitmap? {
        ensureTrimHook(context)
        val key = "${info.packageName}:$sizePx"
        cache.get(key)?.let { return it }
        val bmp = runCatching {
            context.packageManager.getApplicationIcon(info)
                .toBitmap(width = sizePx, height = sizePx)
                .asImageBitmap()
        }.getOrNull()
        if (bmp != null) cache.put(key, bmp)
        return bmp
    }

    suspend fun loadUserApps(
        context: Context,
        limit: Int = 24,
        iconSizePx: Int = 96,
    ): List<InstalledAppEntry> = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        val pm = appCtx.packageManager
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        pm.queryIntentActivities(launcherIntent, 0)
            .asSequence()
            .mapNotNull { it.activityInfo?.applicationInfo }
            .distinctBy { it.packageName }
            .filter { (it.flags and ApplicationInfo.FLAG_SYSTEM) == 0 }
            .map { info -> info to pm.getApplicationLabel(info).toString() }
            .sortedBy { it.second.lowercase() }
            .take(limit)
            .map { (info, label) ->
                InstalledAppEntry(
                    packageName = info.packageName,
                    label = label,
                    icon = loadIcon(appCtx, info, iconSizePx),
                )
            }
            .toList()
    }

    fun registerTrimCallbacks(context: Context) {
        ensureTrimHook(context)
    }

    fun clear() {
        cache.evictAll()
    }

    private fun ensureTrimHook(context: Context) {
        if (trimHookRegistered) return
        trimHookRegistered = true
        runCatching {
            context.applicationContext.registerComponentCallbacks(
                object : ComponentCallbacks2 {
                    override fun onTrimMemory(level: Int) {
                        if (level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND) {
                            cache.evictAll()
                        }
                    }

                    override fun onConfigurationChanged(newConfig: Configuration) = Unit
                    @Suppress("OVERRIDE_DEPRECATION")
                    override fun onLowMemory() {
                        cache.evictAll()
                    }
                },
            )
        }
    }
}

@Composable
internal fun ModulePctSliderRow(
    title: String,
    summary: String? = null,
    badge: String,
    fraction: Float,
    enabled: Boolean,
    onFractionChange: (Float) -> Unit,
) {
    val tokens = ColorOS17Theme.tokens
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = tokens.textPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                )
                if (!summary.isNullOrBlank()) {
                    Text(
                        text = summary,
                        color = tokens.textSummary,
                        fontSize = 12.sp,
                    )
                }
            }
            Text(
                text = badge,
                color = tokens.primary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(start = 12.dp),
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        ColorOS17SpotlightSlider(
            value = fraction,
            onValueChange = onFractionChange,
            enabled = enabled,
        )
    }
}

@Composable
internal fun StudioActionPill(
    label: String,
    icon: ImageVector,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val tokens = ColorOS17Theme.tokens
    ColorOsLiquidPill(
        onClick = onClick,
        modifier = modifier.defaultMinSize(minHeight = 40.dp),
        active = active,
        enabled = enabled,
        accentColor = tokens.primary,
        contentPaddingHorizontal = 12.dp,
        contentPaddingVertical = 10.dp,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (active) tokens.onPrimary else tokens.textPrimary,
            modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            color = if (active) tokens.onPrimary else tokens.textPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
