package com.oneplus.newcolorxpsc.lsp

import android.app.KeyguardManager
import android.content.Context
import android.content.SharedPreferences
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.drawable.Drawable
import android.os.Message
import android.os.PowerManager
import android.os.SystemClock
import android.service.notification.StatusBarNotification
import android.util.Log
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import com.oneplus.newcolorxpsc.lsp.core.ReflectCache
import io.github.libxposed.api.XposedInterface
import io.github.libxposed.api.XposedModule
import java.util.WeakHashMap
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.roundToInt

/**
 * ColorOS 17 SystemUI & Fluid Cloud hooks running inside com.android.systemui:
 * - Status Bar Clock Seconds (+ OTA reset guard)
 * - Network Speed 1s interval & <1 KB/s auto-hide
 * - Double-Tap Status Bar to Sleep
 * - Status Bar Icon Hider (VoLTE/Vo5G/HD+, VoWiFi, Alarm, Bluetooth, NFC, Headset, VPN)
 * - Fluid Cloud Media RUS Blacklist bypass
 * - Optical Fingerprint animation speed & custom tint
 * - Control Center / Shade Blur intensity scaler
 * - Disable ColorOS Forced Auto-Grouping
 */
internal object SystemUiHooks {
    private const val TAG = "NewColorXPsc-SysUI"
    private val installed = AtomicBoolean(false)

    @Volatile var clockSeconds: Boolean = false
    @Volatile var netSpeedFast: Boolean = false
    @Volatile var netSpeedHideZero: Boolean = false
    @Volatile var doubleTapSleep: Boolean = false
    @Volatile var hideVolte: Boolean = false
    @Volatile var hideVowifi: Boolean = false
    @Volatile var hideAlarm: Boolean = false
    @Volatile var hideBt: Boolean = false
    @Volatile var hideNfc: Boolean = false
    @Volatile var hideHeadset: Boolean = false
    @Volatile var hideVpn: Boolean = false
    @Volatile var fluidBypassBlacklist: Boolean = false
    @Volatile var fpFastAnim: Boolean = false
    @Volatile var fpCustomTint: Boolean = false
    @Volatile var fpTintColor: Int = LspPrefs.DEFAULT_SYSUI_FP_TINT_COLOR
    @Volatile var blurIntensityPct: Int = LspPrefs.DEFAULT_SYSUI_BLUR_INTENSITY_PCT
    @Volatile var disableAutoGroup: Boolean = false

    private val isInsideVisibilityCall = ThreadLocal.withInitial { false }

    fun refreshConfig(prefs: SharedPreferences) {
        clockSeconds = readBool(prefs, LspPrefs.KEY_SYSUI_CLOCK_SECONDS)
        netSpeedFast = readBool(prefs, LspPrefs.KEY_SYSUI_NETSPEED_FAST)
        netSpeedHideZero = readBool(prefs, LspPrefs.KEY_SYSUI_NETSPEED_HIDE_ZERO)
        doubleTapSleep = readBool(prefs, LspPrefs.KEY_SYSUI_DOUBLE_TAP_SLEEP)
        hideVolte = readBool(prefs, LspPrefs.KEY_SYSUI_HIDE_VOLTE)
        hideVowifi = readBool(prefs, LspPrefs.KEY_SYSUI_HIDE_VOWIFI)
        hideAlarm = readBool(prefs, LspPrefs.KEY_SYSUI_HIDE_ALARM)
        hideBt = readBool(prefs, LspPrefs.KEY_SYSUI_HIDE_BT)
        hideNfc = readBool(prefs, LspPrefs.KEY_SYSUI_HIDE_NFC)
        hideHeadset = readBool(prefs, LspPrefs.KEY_SYSUI_HIDE_HEADSET)
        hideVpn = readBool(prefs, LspPrefs.KEY_SYSUI_HIDE_VPN)
        fluidBypassBlacklist = readBool(prefs, LspPrefs.KEY_SYSUI_FLUID_BYPASS_BLACKLIST)
        fpFastAnim = readBool(prefs, LspPrefs.KEY_SYSUI_FP_FAST_ANIM)
        fpCustomTint = readBool(prefs, LspPrefs.KEY_SYSUI_FP_CUSTOM_TINT)
        fpTintColor = runCatching {
            prefs.getInt(LspPrefs.KEY_SYSUI_FP_TINT_COLOR, LspPrefs.DEFAULT_SYSUI_FP_TINT_COLOR)
        }.getOrDefault(LspPrefs.DEFAULT_SYSUI_FP_TINT_COLOR)
        blurIntensityPct = runCatching {
            prefs.getInt(LspPrefs.KEY_SYSUI_BLUR_INTENSITY_PCT, LspPrefs.DEFAULT_SYSUI_BLUR_INTENSITY_PCT)
        }.getOrDefault(LspPrefs.DEFAULT_SYSUI_BLUR_INTENSITY_PCT).coerceIn(0, 180)
        disableAutoGroup = readBool(prefs, LspPrefs.KEY_SYSUI_DISABLE_AUTO_GROUP)
    }

    private fun readBool(prefs: SharedPreferences, key: String, default: Boolean = false): Boolean =
        runCatching { prefs.getBoolean(key, default) }.getOrDefault(default)

    fun install(module: XposedModule, loader: ClassLoader) {
        if (!installed.compareAndSet(false, true)) return
        module.log(Log.INFO, TAG, "Installing SystemUI & Fluid Cloud hooks")

        installClockSecondsHooks(module, loader)
        installNetSpeedHooks(module, loader)
        installDoubleTapSleepHook(module, loader)
        installHideStatusBarIconsHooks(module, loader)
        installFluidCloudHooks(module, loader)
        installFingerprintHooks(module, loader)
        installBlurHooks(module, loader)
        installDisableAutoGroupHooks(module, loader)
    }

    private fun installClockSecondsHooks(module: XposedModule, loader: ClassLoader) {
        runCatching {
            val clockCls = ReflectCache.findClassOrNull("com.android.systemui.statusbar.policy.Clock", loader)
                ?: return
            val mShowSecondsField = ReflectCache.findField(clockCls, "mShowSeconds")
            val updateClockMethod = ReflectCache.findMethod(clockCls, "updateClock")
            val updateShowSecondsMethod = ReflectCache.findMethod(clockCls, "updateShowSeconds")

            ReflectCache.findMethod(clockCls, "onAttachedToWindow")?.let { onAttached ->
                module.hook(onAttached).intercept(
                    XposedInterface.Hooker { chain ->
                        val res = chain.proceed()
                        if (clockSeconds) {
                            val clockObj = chain.thisObject ?: return@Hooker res
                            runCatching {
                                mShowSecondsField?.setBoolean(clockObj, true)
                                updateClockMethod?.invoke(clockObj)
                                updateShowSecondsMethod?.invoke(clockObj)
                            }
                        }
                        res
                    },
                )
            }

            ReflectCache.findMethod(clockCls, "onTuningChanged", String::class.java, String::class.java)?.let { onTuning ->
                module.hook(onTuning).intercept(
                    XposedInterface.Hooker { chain ->
                        val args = chain.args.toTypedArray()
                        if (clockSeconds && args.isNotEmpty() && args[0] == "clock_seconds") {
                            args[1] = "1"
                            return@Hooker chain.proceed(args)
                        }
                        chain.proceed()
                    },
                )
            }
        }.onFailure { err ->
            Log.w(TAG, "Clock seconds hooks unavailable", err)
        }

        // Prevent OTA reset helper from clearing clock_seconds back to 0
        runCatching {
            val otaRunnableCls = Class.forName(
                "com.oplus.systemui.statusbar.proxy.StatusBarSettingsValueProxy\$checkValidity\$1",
                false,
                loader,
            )
            val runMethod = otaRunnableCls.getDeclaredMethod("run").apply { isAccessible = true }
            module.hook(runMethod).intercept(
                XposedInterface.Hooker { chain ->
                    if (clockSeconds) return@Hooker null
                    chain.proceed()
                },
            )
        }.onFailure { err ->
            Log.w(TAG, "StatusBarSettingsValueProxy OTA guard unavailable", err)
        }
    }

    private fun installNetSpeedHooks(module: XposedModule, loader: ClassLoader) {
        runCatching {
            val netCtrlCls = Class.forName(
                "com.oplus.systemui.statusbar.phone.netspeed.OplusNetworkSpeedControllerExImpl",
                false,
                loader,
            )
            val postDelayMethod = netCtrlCls.getDeclaredMethod(
                "postUpdateNetworkSpeedDelay",
                Long::class.javaPrimitiveType,
            ).apply { isAccessible = true }
            module.hook(postDelayMethod).intercept(
                XposedInterface.Hooker { chain ->
                    val args = chain.args.toTypedArray()
                    if (netSpeedFast && (args.getOrNull(0) as? Long) == 4000L) {
                        args[0] = 1000L
                        return@Hooker chain.proceed(args)
                    }
                    chain.proceed()
                },
            )
        }.onFailure { err ->
            Log.w(TAG, "NetSpeed postUpdateNetworkSpeedDelay hook unavailable", err)
        }

        runCatching {
            val uiHandlerCls = Class.forName(
                "com.oplus.systemui.statusbar.phone.netspeed.OplusNetworkSpeedControllerExImpl\$uiHandler\$1",
                false,
                loader,
            )
            val handleMsg = uiHandlerCls.getDeclaredMethod(
                "handleMessage",
                Message::class.java,
            ).apply { isAccessible = true }
            module.hook(handleMsg).intercept(
                XposedInterface.Hooker { chain ->
                    if (netSpeedHideZero) {
                        val msg = chain.args.getOrNull(0) as? Message
                        if (msg != null && msg.what == 100000 && msg.arg1 == 1) {
                            val bytesPerSec = (msg.obj as? Long) ?: 0L
                            if (bytesPerSec < 1024L) {
                                msg.arg1 = 0
                            }
                        }
                    }
                    chain.proceed()
                },
            )
        }.onFailure { err ->
            Log.w(TAG, "NetSpeed uiHandler hook unavailable", err)
        }
    }

    private fun installDoubleTapSleepHook(module: XposedModule, loader: ClassLoader) {
        runCatching {
            val psbvCls = Class.forName(
                "com.android.systemui.statusbar.phone.PhoneStatusBarView",
                false,
                loader,
            )
            val dispatchTouch = psbvCls.getDeclaredMethod(
                "dispatchTouchEvent",
                MotionEvent::class.java,
            ).apply { isAccessible = true }
            val goToSleep1 = ReflectCache.findMethod(PowerManager::class.java, "goToSleep", Long::class.javaPrimitiveType!!)
            val goToSleep3 = ReflectCache.findMethod(
                PowerManager::class.java,
                "goToSleep",
                Long::class.javaPrimitiveType!!,
                Int::class.javaPrimitiveType!!,
                Int::class.javaPrimitiveType!!,
            )
            val detectors = WeakHashMap<View, GestureDetector>()

            module.hook(dispatchTouch).intercept(
                XposedInterface.Hooker { chain ->
                    if (doubleTapSleep) {
                        val view = chain.thisObject as? View
                        val ev = chain.args.getOrNull(0) as? MotionEvent
                        if (view != null && ev != null && view.isAttachedToWindow &&
                            view.visibility == View.VISIBLE && view.alpha > 0.5f
                        ) {
                            val detector = synchronized(detectors) {
                                detectors.getOrPut(view) {
                                    GestureDetector(
                                        view.context,
                                        object : GestureDetector.SimpleOnGestureListener() {
                                            override fun onDoubleTap(e: MotionEvent): Boolean {
                                                if (!doubleTapSleep) return false
                                                if (view.height > 0 && e.y > view.height) return false
                                                val ctx = view.context
                                                val km = ctx.getSystemService(KeyguardManager::class.java)
                                                if (km != null && km.isKeyguardLocked) return false
                                                val pm = ctx.getSystemService(PowerManager::class.java)
                                                if (pm != null) {
                                                    val now = SystemClock.uptimeMillis()
                                                    val ok = runCatching {
                                                        if (goToSleep1 != null) {
                                                            goToSleep1.invoke(pm, now)
                                                            true
                                                        } else if (goToSleep3 != null) {
                                                            goToSleep3.invoke(pm, now, 0, 0)
                                                            true
                                                        } else false
                                                    }.getOrDefault(false)
                                                    return ok
                                                }
                                                return false
                                            }
                                        },
                                    )
                                }
                            }
                            detector.onTouchEvent(ev)
                        }
                    }
                    chain.proceed()
                },
            )
        }.onFailure { err ->
            Log.w(TAG, "Double-tap sleep hook unavailable", err)
        }
    }

    private fun anyIconHideEnabled(): Boolean =
        hideVolte || hideVowifi || hideAlarm || hideBt || hideNfc || hideHeadset || hideVpn

    @Volatile private var cachedAlarmSlot: String? = null
    @Volatile private var cachedBtSlot: String? = null

    private fun resolveFrameworkSlot(context: Context?, name: String): String? {
        if (context == null) return null
        return runCatching {
            val id = context.resources.getIdentifier(name, "string", "android")
            if (id != 0) context.resources.getString(id) else null
        }.getOrNull()
    }

    private fun shouldHideSlot(context: Context?, slot: String?): Boolean {
        if (slot.isNullOrEmpty() || !anyIconHideEnabled()) return false
        if (hideNfc && slot == "nfc") return true
        if (hideHeadset && slot == "headset") return true
        if (hideVpn && (slot == "vpn" || slot == "flavor_two_vpn")) return true
        if (hideAlarm) {
            if (slot == "alarm_clock") return true
            val resAlarm = cachedAlarmSlot ?: resolveFrameworkSlot(context, "status_bar_alarm_clock")
                ?.also { cachedAlarmSlot = it }
            if (slot == resAlarm) return true
        }
        if (hideBt) {
            if (slot == "bluetooth") return true
            val resBt = cachedBtSlot ?: resolveFrameworkSlot(context, "status_bar_bluetooth")
                ?.also { cachedBtSlot = it }
            if (slot == resBt) return true
        }
        val lower = slot.lowercase()
        if (hideVolte && (lower.contains("volte") || lower.contains("vo5g") || lower.contains("hd_plus") || lower == "hd")) {
            return true
        }
        if (hideVowifi && lower.contains("vowifi")) return true
        return false
    }

    private fun installHideStatusBarIconsHooks(module: XposedModule, loader: ClassLoader) {
        runCatching {
            val ctrlCls = ReflectCache.findFirstClassOrNull(
                loader,
                "com.android.systemui.statusbar.phone.ui.StatusBarIconControllerImpl",
                "com.android.systemui.statusbar.phone.StatusBarIconControllerImpl",
            ) ?: return@runCatching
            val mContextField = ReflectCache.findField(ctrlCls, "mContext")
            val setVisMethod = ReflectCache.findMethod(
                ctrlCls,
                "setIconVisibility",
                String::class.java,
                Boolean::class.javaPrimitiveType!!,
            ) ?: return@runCatching

            module.hook(setVisMethod).intercept(
                XposedInterface.Hooker { chain ->
                    if (isInsideVisibilityCall.get() != true && anyIconHideEnabled()) {
                        val args = chain.args.toTypedArray()
                        val slot = args.getOrNull(0) as? String
                        val visible = args.getOrNull(1) as? Boolean ?: false
                        val ctx = mContextField?.let { runCatching { it.get(chain.thisObject) as? Context }.getOrNull() }
                        if (visible && shouldHideSlot(ctx, slot)) {
                            args[1] = false
                            return@Hooker chain.proceed(args)
                        }
                    }
                    chain.proceed()
                },
            )

            ctrlCls.declaredMethods.filter { it.name == "setIcon" }.forEach { setIconMethod ->
                setIconMethod.isAccessible = true
                module.hook(setIconMethod).intercept(
                    XposedInterface.Hooker { chain ->
                        val res = chain.proceed()
                        if (anyIconHideEnabled() && isInsideVisibilityCall.get() != true) {
                            val slot = chain.args.getOrNull(0) as? String
                            val ctx = mContextField?.let {
                                runCatching { it.get(chain.thisObject) as? Context }.getOrNull()
                            }
                            if (shouldHideSlot(ctx, slot) && chain.thisObject != null) {
                                isInsideVisibilityCall.set(true)
                                try {
                                    runCatching { setVisMethod.invoke(chain.thisObject, slot, false) }
                                } finally {
                                    isInsideVisibilityCall.set(false)
                                }
                            }
                        }
                        res
                    },
                )
            }
        }.onFailure { err ->
            Log.w(TAG, "StatusBarIconControllerImpl icon hiding hooks unavailable", err)
        }

        // Also clear IMS / VoLTE / Vo5G / HD+ / VoWiFi icon resource IDs inside OplusStatusBarSignalPolicy
        runCatching {
            val policyCls = Class.forName(
                "com.oplus.systemui.statusbar.phone.signal.OplusStatusBarSignalPolicy",
                false,
                loader,
            )
            val hdField = policyCls.getDeclaredField("hdPlusNewIcon").apply { isAccessible = true }
            val vo5gField = policyCls.getDeclaredField("vo5GIcon").apply { isAccessible = true }
            val volteField = policyCls.getDeclaredField("volteIcon").apply { isAccessible = true }
            val vowifiField = policyCls.getDeclaredField("vowifiIcon").apply { isAccessible = true }

            policyCls.declaredMethods.filter {
                it.name == "access\$updateHDPlusNewIcon" ||
                    it.name == "access\$updateVo5GIcon" ||
                    it.name == "access\$updateVolteIcon" ||
                    it.name == "access\$updateVoWifiIcon" ||
                    it.name == "access\$updateNoVolteIcon"
            }.forEach { method ->
                method.isAccessible = true
                module.hook(method).intercept(
                    XposedInterface.Hooker { chain ->
                        val res = chain.proceed()
                        val policyObj = chain.args.getOrNull(0) ?: return@Hooker res
                        if (hideVolte) {
                            runCatching {
                                hdField.setInt(policyObj, 0)
                                vo5gField.setInt(policyObj, 0)
                                volteField.setInt(policyObj, 0)
                            }
                        }
                        if (hideVowifi) {
                            runCatching { vowifiField.setInt(policyObj, 0) }
                        }
                        res
                    },
                )
            }
        }.onFailure { err ->
            Log.w(TAG, "OplusStatusBarSignalPolicy IMS icon hooks unavailable", err)
        }
    }

    private fun installFluidCloudHooks(module: XposedModule, loader: ClassLoader) {
        runCatching {
            val cfgCls = Class.forName(
                "com.oplus.systemui.media.seedling.rus.MediaRusConfig",
                false,
                loader,
            )
            val getBlackList = cfgCls.getDeclaredMethod("getBlackList").apply { isAccessible = true }
            module.hook(getBlackList).intercept(
                XposedInterface.Hooker { chain ->
                    if (fluidBypassBlacklist) return@Hooker emptyList<String>()
                    chain.proceed()
                },
            )
        }.onFailure { err ->
            Log.w(TAG, "MediaRusConfig.getBlackList hook unavailable", err)
        }

        runCatching {
            val modelCls = Class.forName(
                "com.oplus.systemui.media.model.OplusMediaDataModelImpl",
                false,
                loader,
            )
            val setBlackList = modelCls.getDeclaredMethod(
                "setMediaControlBlackList",
                List::class.java,
            ).apply { isAccessible = true }
            module.hook(setBlackList).intercept(
                XposedInterface.Hooker { chain ->
                    if (fluidBypassBlacklist) {
                        val args = chain.args.toTypedArray()
                        // OplusMediaDataModelImpl skips empty lists, so replace with a harmless placeholder package
                        args[0] = listOf("com.newcolorxpsc.fluid_cloud.placeholder")
                        return@Hooker chain.proceed(args)
                    }
                    chain.proceed()
                },
            )
        }.onFailure { err ->
            Log.w(TAG, "OplusMediaDataModelImpl.setMediaControlBlackList hook unavailable", err)
        }
    }

    private fun installFingerprintHooks(module: XposedModule, loader: ClassLoader) {
        runCatching {
            val fpUiCls = Class.forName(
                "com.oplus.systemui.biometrics.finger.udfps.OnScreenFingerprintUiMech",
                false,
                loader,
            )
            val optionsCls = Class.forName(
                "com.oplus.systemui.keyguard.view.OplusAnimationDrawable\$Options",
                false,
                loader,
            )
            val mDurationField = optionsCls.getDeclaredField("mDuration").apply { isAccessible = true }
            val getOptionsMethod = fpUiCls.getDeclaredMethod(
                "getOptions",
                Int::class.javaPrimitiveType,
            ).apply { isAccessible = true }

            module.hook(getOptionsMethod).intercept(
                XposedInterface.Hooker { chain ->
                    val res = chain.proceed()
                    if (fpFastAnim && res != null) {
                        runCatching { mDurationField.setInt(res, 15) }
                    }
                    res
                },
            )

            val imMobileField = fpUiCls.getDeclaredField("imMobileDrawable").apply { isAccessible = true }
            val fadeInField = fpUiCls.getDeclaredField("fadeInAnimDrawable").apply { isAccessible = true }
            val fadeOutField = fpUiCls.getDeclaredField("fadeOutAnimDrawable").apply { isAccessible = true }
            val fpIconField = fpUiCls.getDeclaredField("fpIcon").apply { isAccessible = true }
            val updateFpColor = fpUiCls.getDeclaredMethod(
                "updateFpColor",
                Int::class.javaPrimitiveType,
            ).apply { isAccessible = true }

            module.hook(updateFpColor).intercept(
                XposedInterface.Hooker { chain ->
                    if (!fpCustomTint) return@Hooker chain.proceed()
                    val color = fpTintColor
                    val args = chain.args.toTypedArray()
                    args[0] = color
                    val res = chain.proceed(args)
                    val self = chain.thisObject ?: return@Hooker res
                    runCatching {
                        val filter = PorterDuffColorFilter(color, PorterDuff.Mode.SRC_ATOP)
                        val applyFilter: () -> Unit = {
                            (imMobileField.get(self) as? Drawable)?.colorFilter = filter
                            (fadeInField.get(self) as? Drawable)?.colorFilter = filter
                            (fadeOutField.get(self) as? Drawable)?.colorFilter = filter
                            (fpIconField.get(self) as? View)?.invalidate()
                        }
                        val iconView = fpIconField.get(self) as? View
                        if (iconView != null) {
                            iconView.post(applyFilter)
                        } else {
                            applyFilter()
                        }
                    }
                    res
                },
            )
        }.onFailure { err ->
            Log.w(TAG, "UDFPS fingerprint hooks unavailable", err)
        }
    }

    private fun installBlurHooks(module: XposedModule, loader: ClassLoader) {
        runCatching {
            val blurCfgCls = Class.forName(
                "com.oplusos.systemui.common.blurability.BlurConfig",
                false,
                loader,
            )
            val getBlurRadius = blurCfgCls.getDeclaredMethod("getBlurRadius").apply { isAccessible = true }
            val getMotionBlurRadius = blurCfgCls.getDeclaredMethod("getMotionBlurRadius").apply { isAccessible = true }

            val radiusScaler = XposedInterface.Hooker { chain ->
                val base = (chain.proceed() as? Int) ?: return@Hooker null
                val pct = blurIntensityPct
                if (pct == 100) return@Hooker base
                ((base * pct) / 100f).roundToInt().coerceIn(0, 220)
            }
            module.hook(getBlurRadius).intercept(radiusScaler)
            module.hook(getMotionBlurRadius).intercept(radiusScaler)

            val blurProxyCls = Class.forName(
                "com.oplusos.systemui.common.blurability.ViewBlurProxy",
                false,
                loader,
            )
            val setBlurAmount = blurProxyCls.getDeclaredMethod(
                "setBlurAmount",
                Float::class.javaPrimitiveType,
            ).apply { isAccessible = true }
            module.hook(setBlurAmount).intercept(
                XposedInterface.Hooker { chain ->
                    if (blurIntensityPct == 0) {
                        val args = chain.args.toTypedArray()
                        args[0] = 0f
                        return@Hooker chain.proceed(args)
                    }
                    chain.proceed()
                },
            )
        }.onFailure { err ->
            Log.w(TAG, "Shade blur intensity hooks unavailable", err)
        }
    }

    private fun installDisableAutoGroupHooks(module: XposedModule, loader: ClassLoader) {
        runCatching {
            val cls = Class.forName(
                "com.oplus.systemui.notification.data.forcegroup.OplusNotificationForceGroupExImpl",
                false,
                loader,
            )
            val getGroupKey = cls.getDeclaredMethod(
                "getGroupKey",
                StatusBarNotification::class.java,
            ).apply { isAccessible = true }
            module.hook(getGroupKey).intercept(
                XposedInterface.Hooker { chain ->
                    if (disableAutoGroup) {
                        val sbn = chain.args.getOrNull(0) as? StatusBarNotification
                        return@Hooker sbn?.groupKey
                    }
                    chain.proceed()
                },
            )

            val getSummary = cls.getDeclaredMethod(
                "getOplusAutoGroupSummary",
                StatusBarNotification::class.java,
            ).apply { isAccessible = true }
            module.hook(getSummary).intercept(
                XposedInterface.Hooker { chain ->
                    if (disableAutoGroup) return@Hooker null
                    chain.proceed()
                },
            )

            val startGroupNotifs = cls.getDeclaredMethod(
                "startGroupNotifs",
                List::class.java,
            ).apply { isAccessible = true }
            module.hook(startGroupNotifs).intercept(
                XposedInterface.Hooker { chain ->
                    if (disableAutoGroup) return@Hooker null
                    chain.proceed()
                },
            )
        }.onFailure { err ->
            Log.w(TAG, "OplusNotificationForceGroupExImpl hooks unavailable", err)
        }
    }
}
