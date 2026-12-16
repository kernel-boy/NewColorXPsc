package com.oneplus.newcolorxpsc

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.oneplus.newcolorxpsc.lsp.LspServiceBridge
import com.oneplus.newcolorxpsc.system.DeviceCompatibility
import com.oneplus.newcolorxpsc.ui.NewColorXPscApp
import com.oneplus.newcolorxpsc.ui.common.AppIconLoader

class MainActivity : ComponentActivity() {
    override fun onResume() {
        super.onResume()
        (application as IconApplication).syncIcon(resources.configuration)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        DeviceCompatibility.applyResponsiveOrientation(this)
        LspServiceBridge.init(applicationContext)
        AppIconLoader.registerTrimCallbacks(applicationContext)
        enableEdgeToEdge()
        setContent {
            NewColorXPscApp()
        }
    }
}
