package com.oneplus.newcolorxpsc

import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.oneplus.coloros17.ui.theme.ColorOS17Theme
import com.oneplus.newcolorxpsc.system.DeviceCompatibility
import com.oneplus.newcolorxpsc.system.DeviceDiagnostics
import com.oneplus.newcolorxpsc.system.RootAndLspHelper
import com.oneplus.newcolorxpsc.ui.AppLanguage
import com.oneplus.newcolorxpsc.ui.LocalAppLang
import com.oneplus.newcolorxpsc.ui.SoftwareUpdateContent
import com.oneplus.newcolorxpsc.ui.resolveLanguage
import com.oneplus.newcolorxpsc.ui.stringsFor

class SoftwareUpdateActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        DeviceCompatibility.applyResponsiveOrientation(this)
        enableEdgeToEdge()
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.attributes = window.attributes.apply {
            layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }

        val isLegacyOrLowEnd = DeviceCompatibility.detect(this).isLegacyOrLowEnd
        window.setBackgroundDrawable(
            android.graphics.drawable.ColorDrawable(
                if (isLegacyOrLowEnd) android.graphics.Color.WHITE else android.graphics.Color.BLACK,
            ),
        )

        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = isLegacyOrLowEnd
            isAppearanceLightNavigationBars = isLegacyOrLowEnd
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.statusBars())
        }

        setContent {
            val prefs = remember { getSharedPreferences("newcolorxpsc_prefs", Context.MODE_PRIVATE) }
            val langName = intent.getStringExtra("language")
                ?: prefs.getString("language", AppLanguage.SYSTEM.name)
            val lang = AppLanguage.entries.firstOrNull { it.name == langName } ?: AppLanguage.SYSTEM
            val resolvedLang = remember(lang) { resolveLanguage(lang) }
            val strings = remember(lang) { stringsFor(lang) }

            var wallpaperBitmap by remember(isLegacyOrLowEnd) {
                mutableStateOf(
                    if (isLegacyOrLowEnd) null else RootAndLspHelper.getCachedWallpaper(),
                )
            }
            var diagnostics by remember {
                mutableStateOf(
                    DeviceDiagnostics(
                        model = "${Build.MANUFACTURER} ${Build.MODEL}",
                        marketName = RootAndLspHelper.getSystemProperty("ro.vendor.oplus.market.name", Build.MODEL),
                        androidVersion = Build.VERSION.RELEASE,
                        apiLevel = Build.VERSION.SDK_INT,
                        colorOsVersion = RootAndLspHelper.getSystemProperty("ro.build.version.oplusrom", "V17.0.0"),
                        buildDisplayId = Build.DISPLAY,
                        kernelVersion = System.getProperty("os.version") ?: "Unknown",
                        rootStatus = "...",
                        isRootAvailable = false,
                        isLsposedConnected = RootAndLspHelper.isLsposedModuleActive(),
                    ),
                )
            }

            LaunchedEffect(isLegacyOrLowEnd) {
                diagnostics = RootAndLspHelper.collectDiagnostics()
                if (!isLegacyOrLowEnd && wallpaperBitmap == null) {
                    wallpaperBitmap = RootAndLspHelper.loadSystemWallpaper()
                }
            }

            ColorOS17Theme(darkTheme = !isLegacyOrLowEnd) {
                CompositionLocalProvider(LocalAppLang provides resolvedLang) {
                    SoftwareUpdateContent(
                        strings = strings,
                        diagnostics = diagnostics,
                        wallpaperBitmap = wallpaperBitmap,
                        useWhiteFallbackBg = isLegacyOrLowEnd,
                        onBack = { finish() },
                    )
                }
            }
        }
    }
}
