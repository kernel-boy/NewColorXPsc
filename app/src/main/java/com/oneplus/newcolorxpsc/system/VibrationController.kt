package com.oneplus.newcolorxpsc.system

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class VibrationCapabilities(
    val hasVibrator: Boolean,
    val hasAmplitudeControl: Boolean,
    val isOplusDevice: Boolean,
)

object VibrationCapabilitiesDetector {
    @Volatile
    private var cachedCaps: VibrationCapabilities? = null

    fun detect(context: Context, forceRefresh: Boolean = false): VibrationCapabilities {
        if (!forceRefresh) {
            cachedCaps?.let { return it }
        }
        val vibrator = getVibrator(context)
        val oplusRom = RootAndLspHelper.getSystemProperty("ro.build.version.oplusrom", "")
        return VibrationCapabilities(
            hasVibrator = vibrator?.hasVibrator() == true,
            hasAmplitudeControl = vibrator?.hasAmplitudeControl() == true,
            isOplusDevice = oplusRom.isNotBlank(),
        ).also { cachedCaps = it }
    }

    fun getVibrator(context: Context): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }
}

object VibrationController {
    fun playPredefined(context: Context, effectId: Int) {
        val vibrator = VibrationCapabilitiesDetector.getVibrator(context) ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                vibrator.vibrate(VibrationEffect.createPredefined(effectId))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(18)
            }
        }
    }

    fun playCustomPulse(context: Context, durationMs: Long, amplitude: Int) {
        val vibrator = VibrationCapabilitiesDetector.getVibrator(context) ?: return
        val amp = amplitude.coerceIn(1, 255)
        runCatching {
            vibrator.vibrate(VibrationEffect.createOneShot(durationMs.coerceIn(4L, 400L), amp))
        }
    }

    fun playPattern(context: Context, timings: LongArray, amplitudes: IntArray) {
        val vibrator = VibrationCapabilitiesDetector.getVibrator(context) ?: return
        runCatching {
            vibrator.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
        }
    }

    suspend fun applySystemIntensities(
        touchLevel: Int,
        ringLevel: Int,
        notifLevel: Int,
        alarmLevel: Int,
    ): Boolean = withContext(Dispatchers.IO) {
        RootAndLspHelper.runSuCommand(
            "settings put system haptic_feedback_intensity $touchLevel; " +
                "settings put system ring_vibration_intensity $ringLevel; " +
                "settings put system notification_vibration_intensity $notifLevel; " +
                "settings put system alarm_vibration_intensity $alarmLevel",
        ).success
    }

    suspend fun setGlobalOplusHapticStrength(percent: Int): Boolean = withContext(Dispatchers.IO) {
        val scaledOplus = (percent * 24).coerceIn(400, 3200)
        val aospLevel = when {
            percent <= 45 -> 1
            percent <= 90 -> 2
            else -> 3
        }
        RootAndLspHelper.runSuCommand(
            "settings put system haptic_feedback_enabled 1; " +
                "settings put system haptic_feedback_intensity $aospLevel; " +
                "settings put system oplus_haptic_feedback_intensity $scaledOplus",
        ).success
    }
}
