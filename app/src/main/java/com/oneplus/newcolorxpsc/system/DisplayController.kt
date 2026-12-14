package com.oneplus.newcolorxpsc.system

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * Root-backed Display & SurfaceFlinger controls for ColorOS 17 / Android.
 */
object DisplayController {
    suspend fun setForceRefreshRate(hz: Int?, lockConstant: Boolean): Boolean = withContext(Dispatchers.IO) {
        val cmd = if (hz == null) {
            "settings delete system min_refresh_rate; " +
                "settings delete system peak_refresh_rate; " +
                "settings delete secure choice_mode_rate"
        } else {
            val minHz = if (lockConstant) hz.toFloat() else 0f
            "settings put system peak_refresh_rate ${hz.toFloat()}; " +
                "settings put system min_refresh_rate $minHz; " +
                "settings put secure choice_mode_rate $hz"
        }
        RootAndLspHelper.runSuCommand(cmd).success
    }

    suspend fun setRefreshRateOverlay(enabled: Boolean): Boolean = withContext(Dispatchers.IO) {
        val v = if (enabled) 1 else 0
        val r1 = RootAndLspHelper.runSuCommand(
            "service call SurfaceFlinger 1034 i32 $v; settings put system show_refresh_rate $v",
        )
        r1.success
    }

    suspend fun setTouchBoost(enabled: Boolean): Boolean = withContext(Dispatchers.IO) {
        val v = if (enabled) 1 else 0
        RootAndLspHelper.runSuCommand(
            "settings put system touch_rate_override $v; " +
                "settings put secure game_touch_boost $v",
        ).success
    }

    suspend fun setManualHbm(enabled: Boolean): Boolean = withContext(Dispatchers.IO) {
        val v = if (enabled) 1 else 0
        RootAndLspHelper.runSuCommand("settings put system oplus.display.hbm.status $v").success
    }

    suspend fun setExtraDim(enabled: Boolean, level: Int): Boolean = withContext(Dispatchers.IO) {
        val v = if (enabled) 1 else 0
        val clamped = level.coerceIn(0, 95)
        RootAndLspHelper.runSuCommand(
            "settings put secure reduce_bright_colors_activated $v; " +
                "settings put secure reduce_bright_colors_level $clamped",
        ).success
    }

    suspend fun setDcDimming(enabled: Boolean): Boolean = withContext(Dispatchers.IO) {
        val v = if (enabled) 1 else 0
        RootAndLspHelper.runSuCommand(
            "settings put secure display_single_pulse_eyeprotection_switch $v",
        ).success
    }

    suspend fun setThermalDisplayBypass(enabled: Boolean): Boolean = withContext(Dispatchers.IO) {
        val v = if (enabled) 0 else 1
        RootAndLspHelper.runSuCommand(
            "settings put secure customize_power_temperature_control_hbm $v; " +
                "settings put secure customize_power_temperature_control_osie $v",
        ).success
    }

    suspend fun setColorMatrix(r: Float, g: Float, b: Float, saturation: Float): Boolean =
        withContext(Dispatchers.IO) {
            // SurfaceFlinger transaction 1015 applies a 4x4 color matrix (16 floats).
            // Combine per-channel gain with saturation around luminance weights.
            val sr = 0.3086f * (1f - saturation)
            val sg = 0.6094f * (1f - saturation)
            val sb = 0.0820f * (1f - saturation)
            val m00 = (sr + saturation) * r
            val m01 = sg * r
            val m02 = sb * r
            val m10 = sr * g
            val m11 = (sg + saturation) * g
            val m12 = sb * g
            val m20 = sr * b
            val m21 = sg * b
            val m22 = (sb + saturation) * b
            val f = { v: Float -> String.format(Locale.US, "f %.4f", v) }
            val isIdentity = r == 1f && g == 1f && b == 1f && saturation == 1f
            val cmd = if (isIdentity) {
                "service call SurfaceFlinger 1015 i32 0"
            } else {
                "service call SurfaceFlinger 1015 i32 1 " +
                    "${f(m00)} ${f(m01)} ${f(m02)} f 0.0 " +
                    "${f(m10)} ${f(m11)} ${f(m12)} f 0.0 " +
                    "${f(m20)} ${f(m21)} ${f(m22)} f 0.0 " +
                    "f 0.0 f 0.0 f 0.0 f 1.0"
            }
            RootAndLspHelper.runSuCommand(cmd).success
        }

    suspend fun setColorMode(modeId: Int): Boolean = withContext(Dispatchers.IO) {
        RootAndLspHelper.runSuCommand("settings put system display_color_mode $modeId").success
    }

    suspend fun setMonochromeMode(enabled: Boolean): Boolean = withContext(Dispatchers.IO) {
        if (enabled) {
            RootAndLspHelper.runSuCommand(
                "settings put secure accessibility_display_daltonizer_enabled 1; " +
                    "settings put secure accessibility_display_daltonizer 0",
            ).success
        } else {
            RootAndLspHelper.runSuCommand(
                "settings put secure accessibility_display_daltonizer_enabled 0",
            ).success
        }
    }

    suspend fun setOsieHdrBoost(enabled: Boolean): Boolean = withContext(Dispatchers.IO) {
        val v = if (enabled) 1 else 0
        RootAndLspHelper.runSuCommand("settings put secure customize_multimedia_osie $v").success
    }

    suspend fun setEyeComfort(enabled: Boolean): Boolean = withContext(Dispatchers.IO) {
        val v = if (enabled) 1 else 0
        RootAndLspHelper.runSuCommand(
            "settings put system oplus_customize_eye_protect_enable $v; " +
                "settings put secure night_display_activated $v",
        ).success
    }

    suspend fun setResolution(option: DisplayResolutionOption?): Boolean = withContext(Dispatchers.IO) {
        val cmd = if (option == null) "wm size reset" else "wm size ${option.wmSizeArg}"
        RootAndLspHelper.runSuCommand(cmd).success
    }

    suspend fun setDensity(dpi: Int?): Boolean = withContext(Dispatchers.IO) {
        val cmd = if (dpi == null) "wm density reset" else "wm density $dpi"
        RootAndLspHelper.runSuCommand(cmd).success
    }

    suspend fun setVirtualOverlayDisplay(spec: String?): Boolean = withContext(Dispatchers.IO) {
        val cmd = if (spec.isNullOrBlank()) {
            "settings delete global overlay_display_devices"
        } else {
            "settings put global overlay_display_devices \"$spec\""
        }
        RootAndLspHelper.runSuCommand(cmd).success
    }

    suspend fun setAnimationScale(scale: Float): Boolean = withContext(Dispatchers.IO) {
        val formatted = String.format(Locale.US, "%.2f", scale)
        RootAndLspHelper.runSuCommand(
            "settings put global window_animation_scale $formatted; " +
                "settings put global transition_animation_scale $formatted; " +
                "settings put global animator_duration_scale $formatted",
        ).success
    }

    suspend fun setSuppressWakeOnNotifications(enabled: Boolean): Boolean = withContext(Dispatchers.IO) {
        val v = if (enabled) 0 else 1
        RootAndLspHelper.runSuCommand(
            "settings put secure doze_enabled $v; " +
                "settings put secure wake_gesture_enabled $v",
        ).success
    }
}
