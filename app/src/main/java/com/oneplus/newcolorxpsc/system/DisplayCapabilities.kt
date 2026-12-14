package com.oneplus.newcolorxpsc.system

import android.content.Context
import android.hardware.display.DisplayManager
import android.view.Display
import kotlin.math.roundToInt

data class DisplayResolutionOption(
    val width: Int,
    val height: Int,
) {
    val label: String get() = "${width}×${height}"
    val wmSizeArg: String get() = "${width}x${height}"
}

data class DisplayCapabilities(
    val currentHz: Int,
    val maxHz: Int,
    val supportedHzList: List<Int>,
    val resolutions: List<DisplayResolutionOption>,
    val currentWidth: Int,
    val currentHeight: Int,
    val currentDpi: Int,
    val isOplusDevice: Boolean,
    val supportsMultiResolution: Boolean,
    val supportsHighRefreshRate: Boolean,
    val supportsHbm: Boolean,
    val supportsDcDimming: Boolean,
    val supportsOsieHdr: Boolean,
    val supportsExtraDim: Boolean,
    val supportsTouchBoost: Boolean,
)

object DisplayCapabilitiesDetector {
    @Volatile
    private var cachedCaps: DisplayCapabilities? = null

    fun detect(context: Context, forceRefresh: Boolean = false): DisplayCapabilities {
        if (!forceRefresh) {
            cachedCaps?.let { return it }
        }
        val dm = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
        val display = dm?.getDisplay(Display.DEFAULT_DISPLAY)
        val activeMode = display?.mode
        val modes = display?.supportedModes?.toList().orEmpty()

        val hzValues = modes
            .map { it.refreshRate.roundToInt() }
            .filter { it >= 50 }
            .distinct()
            .sorted()
            .ifEmpty { listOf(60) }

        val maxHz = hzValues.maxOrNull() ?: 60
        val currentHz = activeMode?.refreshRate?.roundToInt() ?: 60

        val resolutions = modes
            .map { DisplayResolutionOption(it.physicalWidth, it.physicalHeight) }
            .distinct()
            .sortedByDescending { it.width * it.height }

        val oplusRom = RootAndLspHelper.getSystemProperty("ro.build.version.oplusrom", "")
            .ifBlank { RootAndLspHelper.getSystemProperty("ro.build.version.oplusrom.display", "") }
        val isOplus = oplusRom.isNotBlank() ||
            RootAndLspHelper.getSystemProperty("ro.vendor.oplus.market.name", "").isNotBlank() ||
            RootAndLspHelper.getSystemProperty("ro.oplus.market.name", "").isNotBlank() ||
            RootAndLspHelper.getSystemProperty("persist.sys.brand.oplus", "") == "true" ||
            DeviceCompatibility.detect(context).isOplusFamily

        val pm = context.packageManager
        val hasHbm = isOplus && hasSettingOrProp(context, "system", "oplus.display.hbm.status")
        val hasDcDimming = isOplus && hasSettingOrProp(context, "secure", "display_single_pulse_eyeprotection_switch")
        val hasOsie = isOplus && (
            hasSettingOrProp(context, "secure", "customize_multimedia_osie") ||
                pm.hasSystemFeature("oplus.software.video.osie_support")
            )
        val hasExtraDim = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S
        val hasTouchBoost = isOplus && (
            hasSettingOrProp(context, "system", "touch_rate_override") ||
                hasSettingOrProp(context, "secure", "game_touch_boost")
            )

        return DisplayCapabilities(
            currentHz = currentHz,
            maxHz = maxHz,
            supportedHzList = hzValues,
            resolutions = resolutions,
            currentWidth = activeMode?.physicalWidth ?: context.resources.displayMetrics.widthPixels,
            currentHeight = activeMode?.physicalHeight ?: context.resources.displayMetrics.heightPixels,
            currentDpi = context.resources.displayMetrics.densityDpi,
            isOplusDevice = isOplus,
            supportsMultiResolution = resolutions.size > 1,
            supportsHighRefreshRate = maxHz > 60,
            supportsHbm = hasHbm,
            supportsDcDimming = hasDcDimming,
            supportsOsieHdr = hasOsie,
            supportsExtraDim = hasExtraDim,
            supportsTouchBoost = hasTouchBoost,
        ).also { cachedCaps = it }
    }

    private fun hasSettingOrProp(context: Context, table: String, key: String): Boolean {
        return runCatching {
            val value = when (table) {
                "system" -> android.provider.Settings.System.getString(context.contentResolver, key)
                "secure" -> android.provider.Settings.Secure.getString(context.contentResolver, key)
                "global" -> android.provider.Settings.Global.getString(context.contentResolver, key)
                else -> null
            }
            value != null
        }.getOrDefault(false)
    }
}
