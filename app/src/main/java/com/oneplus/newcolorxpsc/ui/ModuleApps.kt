package com.oneplus.newcolorxpsc.ui

import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shop
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.oneplus.newcolorxpsc.ui.common.AppIconLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// One catalog drives both preloading and display, including vendor-specific fallback packages.
@Composable
internal fun rememberModuleApps(strings: AppStrings, lang: ResolvedLang): List<ResolvedModuleApp> {
    val context = LocalContext.current.applicationContext
    val entries = remember(strings, lang) {
        listOf(
            ModuleAppEntry(
                page = ModuleAppPage.SMALL_WINDOWS,
                fallbackLabel = strings.modulesSectionSmallWindows,
                iconGlyph = Icons.Rounded.PictureInPictureAlt,
                packageCandidates = listOf("com.coloros.smartsidebar", "com.coloros.floatassistant", "com.oplus.screenrecorder"),
                useSystemLabel = false,
            ),
            ModuleAppEntry(
                page = ModuleAppPage.DISPLAY,
                fallbackLabel = strings.modulesSectionDisplay,
                iconGlyph = Icons.Rounded.Brightness6,
                packageCandidates = listOf("com.oplus.wallpapers", "com.oplus.aod", "com.oplus.eyeprotect", "com.android.settings"),
                useSystemLabel = false,
            ),
            ModuleAppEntry(
                page = ModuleAppPage.VIBRATION,
                fallbackLabel = strings.modulesSectionVibration,
                iconGlyph = Icons.Rounded.Vibration,
                packageCandidates = listOf("com.coloros.soundrecorder", "com.oplus.melody", "com.oplus.audio.effectcenter", "com.android.settings"),
                badge = strings.badgeUnstable,
                useSystemLabel = false,
            ),
            ModuleAppEntry(
                page = ModuleAppPage.SYSTEM_UI,
                fallbackLabel = tr(lang, "SystemUI и Cloud", "SystemUI", "SystemUI һәм Cloud", "系统界面与流体云"),
                iconGlyph = Icons.Rounded.Widgets,
                packageCandidates = listOf("com.oplus.notificationmanager", "com.android.systemui", "com.android.settings"),
                useSystemLabel = false,
            ),
            ModuleAppEntry(
                page = ModuleAppPage.AOD_LOCKSCREEN,
                fallbackLabel = tr(lang, "AOD и Экран", "AOD & Lock", "AOD һәм Экран", "息屏与锁屏"),
                iconGlyph = Icons.Rounded.Bedtime,
                packageCandidates = listOf("com.oplus.aod", "com.oplus.keyguard.clock.base", "com.oplus.wallpapers"),
                useSystemLabel = false,
            ),
            ModuleAppEntry(
                page = ModuleAppPage.SETTINGS,
                fallbackLabel = tr(lang, "Настройки", "Settings", "Көйләүҙәр", "系统设置"),
                iconGlyph = Icons.Rounded.Settings,
                packageCandidates = listOf("com.android.settings"),
            ),
            ModuleAppEntry(
                page = ModuleAppPage.NOTES,
                fallbackLabel = tr(lang, "Заметки", "Notes", "Яҙмалар", "便签"),
                iconGlyph = Icons.Rounded.Description,
                packageCandidates = listOf("com.coloros.note", "com.oneplus.note", "com.oplus.note"),
            ),
            ModuleAppEntry(
                page = ModuleAppPage.CALCULATOR,
                fallbackLabel = tr(lang, "Калькулятор", "Calculator", "Калькулятор", "计算器"),
                iconGlyph = Icons.Rounded.Calculate,
                packageCandidates = listOf("com.coloros.calculator", "com.oneplus.calculator", "com.oplus.calculator"),
            ),
            ModuleAppEntry(
                page = ModuleAppPage.BRENO_AI,
                fallbackLabel = "BrenoAI",
                iconGlyph = Icons.Rounded.GraphicEq,
                packageCandidates = listOf("com.heytap.speechassist", "com.oplus.aiwidgets", "com.oplus.ovoicemanager", "com.oplus.aiunit"),
                useSystemLabel = false,
            ),
            ModuleAppEntry(
                page = ModuleAppPage.GALLERY,
                fallbackLabel = tr(lang, "Галерея", "Gallery", "Галерея", "相册"),
                iconGlyph = Icons.Rounded.PhotoLibrary,
                packageCandidates = listOf("com.coloros.gallery3d", "com.oneplus.gallery"),
            ),
            ModuleAppEntry(
                page = ModuleAppPage.APP_MARKET,
                fallbackLabel = tr(lang, "App Market", "App Market", "App Market", "应用商店"),
                iconGlyph = Icons.Rounded.Shop,
                packageCandidates = listOf("com.heytap.market", "com.oplus.market"),
            ),
            ModuleAppEntry(
                page = ModuleAppPage.GAME_CENTER,
                fallbackLabel = tr(lang, "Game Center", "Game Center", "Game Center", "游戏中心"),
                iconGlyph = Icons.Rounded.SportsEsports,
                packageCandidates = listOf("com.nearme.gamecenter", "com.oplus.games", "com.coloros.gamespace"),
            ),
            ModuleAppEntry(
                page = ModuleAppPage.TRANSLATOR,
                fallbackLabel = tr(lang, "Переводчик", "Translate", "Тәржемәсе", "翻译"),
                iconGlyph = Icons.Rounded.Translate,
                packageCandidates = listOf("com.coloros.translate", "com.oplus.translate"),
            ),
            ModuleAppEntry(
                page = ModuleAppPage.WEATHER,
                fallbackLabel = tr(lang, "Погода", "Weather", "Һауа торошо", "天气"),
                iconGlyph = Icons.Rounded.WbSunny,
                packageCandidates = listOf("com.coloros.weather.service", "com.coloros.weather2", "net.oneplus.weather"),
            ),
        )
    }

    var resolved by remember(entries) {
        mutableStateOf(entries.map { ResolvedModuleApp(it, it.fallbackLabel, null) })
    }
    LaunchedEffect(entries, context) {
        resolved = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val lookup = mutableMapOf<String, ApplicationInfo?>()
            entries.map { entry ->
                val info = pm.resolveApp(entry.packageCandidates, lookup)
                val label = if (entry.useSystemLabel && info != null) {
                    runCatching { pm.getApplicationLabel(info).toString() }.getOrNull()?.takeIf { it.isNotBlank() }
                } else null
                ResolvedModuleApp(entry, label ?: entry.fallbackLabel, info?.let {
                    AppIconLoader.loadIcon(context, it, 128)
                })
            }
        }
    }
    return resolved
}

private fun PackageManager.resolveApp(
    candidates: List<String>,
    lookup: MutableMap<String, ApplicationInfo?>,
): ApplicationInfo? {
    var fallback: ApplicationInfo? = null
    for (name in candidates) {
        if (name !in lookup) {
            lookup[name] = runCatching { getApplicationInfo(name, 0) }.getOrNull()
        }
        val info = lookup[name] ?: continue
        if (info.icon != 0) return info
        if (fallback == null) fallback = info
    }
    return fallback
}
