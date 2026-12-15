package com.oneplus.newcolorxpsc

import android.content.Context
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.oneplus.coloros17.ui.theme.ColorOS17Theme
import com.oneplus.newcolorxpsc.system.DeviceCompatibility
import com.oneplus.newcolorxpsc.ui.AppLanguage
import com.oneplus.newcolorxpsc.ui.LocalAppLang
import com.oneplus.newcolorxpsc.ui.SoftwareUpdateContent
import com.oneplus.newcolorxpsc.ui.UpdateDownload
import com.oneplus.newcolorxpsc.ui.resolveLanguage
import com.oneplus.newcolorxpsc.ui.stringsFor

class SoftwareUpdateActivity : ComponentActivity() {
    private val download by viewModels<UpdateDownload>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        DeviceCompatibility.applyResponsiveOrientation(this)
        enableEdgeToEdge()
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.attributes = window.attributes.apply {
            layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }

        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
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

            ColorOS17Theme(darkTheme = true) {
                CompositionLocalProvider(LocalAppLang provides resolvedLang) {
                    SoftwareUpdateContent(
                        download = download,
                        strings = strings,
                        onBack = { finish() },
                    )
                }
            }
        }
    }
}
