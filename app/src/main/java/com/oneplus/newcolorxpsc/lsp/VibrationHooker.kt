package com.oneplus.newcolorxpsc.lsp

import android.os.CombinedVibration
import android.os.SystemClock
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.util.Log
import io.github.libxposed.api.XposedInterface
import io.github.libxposed.api.XposedModule
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.roundToInt

data class VibrationHookConfig(
    val globalIntensityPct: Int,
    val sharpMode: Boolean,
    val replaceLegacyLong: Boolean,
    val cooldownMs: Int,
    val blacklistPackages: Set<String>,
)

/**
 * system_server VibratorManagerService hook:
 * - Blacklist specific apps from vibrating (#36)
 * - Anti-spam vibration cooldown per package (#34)
 * - Replace legacy long buzzes with crisp linear clicks (#37)
 * - Global intensity multiplier (#1) & sharp curve (#2)
 */
internal object VibrationHooker {
    private const val TAG = "NewColorXPsc-Vibration"
    private val installed = AtomicBoolean(false)
    private val lastVibrateByPkg = ConcurrentHashMap<String, Long>()
    private val DURATION_REGEX = Regex("mDuration=(\\d+)")
    private val AMPLITUDE_REGEX = Regex("mAmplitude=(-?\\d+)")

    private fun isNoOp(cfg: VibrationHookConfig): Boolean =
        cfg.globalIntensityPct == 100 &&
            !cfg.replaceLegacyLong &&
            cfg.cooldownMs <= 0 &&
            cfg.blacklistPackages.isEmpty()

    fun install(
        module: XposedModule,
        loader: ClassLoader,
        configProvider: () -> VibrationHookConfig,
    ) {
        if (!installed.compareAndSet(false, true)) return

        runCatching {
            val vmsClass = Class.forName(
                "com.android.server.vibrator.VibratorManagerService",
                false,
                loader,
            )
            val monoClass = runCatching {
                Class.forName("android.os.CombinedVibration\$Mono", false, loader)
            }.getOrNull()
            val getEffectMethod = monoClass?.let { cls ->
                runCatching {
                    cls.getDeclaredMethod("getEffect").apply { isAccessible = true }
                }.getOrNull()
            }

            val vibrateInternalMethods = vmsClass.declaredMethods.filter {
                it.name == "vibrateInternal" && it.parameterTypes.size >= 5
            }

            vibrateInternalMethods.forEach { method ->
                method.isAccessible = true
                module.hook(method).intercept(
                    XposedInterface.Hooker { chain ->
                        val cfg = configProvider()
                        if (isNoOp(cfg)) {
                            return@Hooker chain.proceed()
                        }

                        val rawArgs = chain.args
                        var pkg: String? = null
                        var effectIdx = -1
                        var attrs: VibrationAttributes? = null
                        for (i in rawArgs.indices) {
                            when (val arg = rawArgs[i]) {
                                is String -> if (pkg == null) pkg = arg
                                is CombinedVibration -> if (effectIdx < 0) effectIdx = i
                                is VibrationAttributes -> if (attrs == null) attrs = arg
                            }
                        }

                        if (pkg != null && pkg in cfg.blacklistPackages) {
                            return@Hooker null
                        }

                        if (pkg != null && cfg.cooldownMs > 0) {
                            val now = SystemClock.elapsedRealtime()
                            val prev = lastVibrateByPkg[pkg] ?: 0L
                            if (now - prev < cfg.cooldownMs) {
                                return@Hooker null
                            }
                            if (lastVibrateByPkg.size > 64) {
                                lastVibrateByPkg.entries.removeIf { now - it.value > 60_000L }
                            }
                            lastVibrateByPkg[pkg] = now
                        }

                        val needsTransform = cfg.replaceLegacyLong || cfg.globalIntensityPct != 100
                        val isAlarmOrRing = attrs != null && (
                            attrs.usage == VibrationAttributes.USAGE_RINGTONE ||
                                attrs.usage == VibrationAttributes.USAGE_ALARM
                            )

                        if (needsTransform && effectIdx >= 0 && !isAlarmOrRing && monoClass != null && getEffectMethod != null) {
                            val combined = rawArgs[effectIdx] as? CombinedVibration
                            if (combined != null && monoClass.isInstance(combined)) {
                                val rawEffect = getEffectMethod.invoke(combined) as? VibrationEffect
                                if (rawEffect != null) {
                                    val patched = transformEffect(rawEffect, cfg)
                                    if (patched != null && patched !== rawEffect) {
                                        val mutableArgs = rawArgs.toTypedArray()
                                        mutableArgs[effectIdx] = CombinedVibration.createParallel(patched)
                                        return@Hooker chain.proceed(mutableArgs)
                                    }
                                }
                            }
                        }

                        chain.proceed()
                    },
                )
            }
            Log.i(TAG, "Installed VibratorManagerService hooks (${vibrateInternalMethods.size} overloads)")
        }.onFailure { err ->
            Log.w(TAG, "Failed to install VibratorManagerService hooks", err)
        }
    }

    private fun transformEffect(effect: VibrationEffect, cfg: VibrationHookConfig): VibrationEffect? {
        val desc by lazy(LazyThreadSafetyMode.NONE) { effect.toString() }

        if (cfg.replaceLegacyLong) {
            val text = desc
            if (text.contains("OneShot") && !text.contains("mDuration=10,") && !text.contains("mDuration=12,")) {
                val durMatch = DURATION_REGEX.find(text)?.groupValues?.getOrNull(1)?.toLongOrNull()
                if (durMatch != null && durMatch in 18L..140L) {
                    val amp = ((if (cfg.sharpMode) 220 else 170) * (cfg.globalIntensityPct / 100f))
                        .roundToInt()
                        .coerceIn(1, 255)
                    return VibrationEffect.createOneShot(12L, amp)
                }
            }
        }

        if (cfg.globalIntensityPct != 100) {
            val text = desc
            val durMatch = DURATION_REGEX.find(text)?.groupValues?.getOrNull(1)?.toLongOrNull()
            val ampMatch = AMPLITUDE_REGEX.find(text)?.groupValues?.getOrNull(1)?.toIntOrNull()
            if (durMatch != null && ampMatch != null && ampMatch > 0) {
                val scaledAmp = (ampMatch * (cfg.globalIntensityPct / 100f)).roundToInt().coerceIn(1, 255)
                val targetDur = if (cfg.sharpMode && durMatch > 15L) (durMatch * 0.75f).toLong().coerceAtLeast(8L) else durMatch
                return VibrationEffect.createOneShot(targetDur, scaledAmp)
            }
        }
        return effect
    }
}
