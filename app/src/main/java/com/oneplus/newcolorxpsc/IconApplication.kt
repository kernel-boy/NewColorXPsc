package com.oneplus.newcolorxpsc

import android.app.Application
import android.content.ComponentName
import android.content.pm.PackageManager
import android.content.res.Configuration

class IconApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        syncIcon(resources.configuration)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        syncIcon(newConfig)
    }

    internal fun syncIcon(config: Configuration) {
        // OplusLauncher IconConfigParser. Leave the current alias alone on unsupported ROMs.
        val bits = runCatching {
            val extra = config.javaClass.getMethod("getOplusExtraConfiguration").invoke(config)!!
            extra.javaClass.getField("mUxIconConfig").getLong(extra)
        }.getOrNull() ?: return
        if (bits == -1L) return
        val dark = useDarkIcon(bits, config.isNightModeActive)
        val night = ComponentName(this, "$packageName.DarkLauncher")
        val light = ComponentName(this, "$packageName.LightLauncher")
        val pm = packageManager
        if ((pm.getComponentEnabledSetting(night) == PackageManager.COMPONENT_ENABLED_STATE_ENABLED) == dark) return
        fun setting(component: ComponentName, enabled: Boolean) = PackageManager.ComponentEnabledSetting(
            component,
            if (enabled) PackageManager.COMPONENT_ENABLED_STATE_ENABLED else PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            PackageManager.DONT_KILL_APP,
        )
        pm.setComponentEnabledSettings(listOf(setting(light, !dark), setting(night, dark)))
    }
}

internal fun useDarkIcon(bits: Long, nightMode: Boolean): Boolean {
    val alwaysDark = bits and (1L shl 10) != 0L
    val followSystem = bits and (1L shl 61) != 0L
    return alwaysDark || (followSystem && nightMode)
}
