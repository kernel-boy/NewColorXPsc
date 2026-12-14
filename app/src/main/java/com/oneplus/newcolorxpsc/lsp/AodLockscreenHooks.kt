package com.oneplus.newcolorxpsc.lsp

import android.animation.AnimatorSet
import android.content.Context
import android.content.SharedPreferences
import android.service.notification.StatusBarNotification
import android.util.Log
import android.view.View
import android.view.WindowManager
import com.oneplus.newcolorxpsc.lsp.core.ReflectCache
import io.github.libxposed.api.XposedInterface
import io.github.libxposed.api.XposedModule
import java.util.concurrent.atomic.AtomicBoolean

/**
 * ColorOS 17 Always-On Display & Lockscreen hooks running inside com.android.systemui:
 * - AOD Media Panel unlocked for all media apps (+ null semanticActions guard)
 * - AOD notification icon limit raised from 5 to 11 icons
 * - AOD Edge Lighting (CurvedDisplayManager) unlocked for all apps
 * - AOD Panoramic custom & silent notifications unlocked
 * - True Always-On AOD (bypass energy saving / 4h & night 5m timeout; burn-in shift preserved)
 * - AOD brightness boost slider
 * - Independent Lockscreen clutter toggles (carrier, lock icon, bottom shortcuts, charging tips, FP tips)
 * - Face Unlock skip swipe-up ("stay on lockscreen" bypass)
 * - Lockscreen brightness override
 * - ColorOS Personality Clocks / Big Clock / Style Widget / HDR Effect unlock
 */
internal object AodLockscreenHooks {
    private const val TAG = "NewColorXPsc-AOD"
    private val installed = AtomicBoolean(false)

    @Volatile var aodMediaAllApps: Boolean = false
    @Volatile var aodUnlimitedIcons: Boolean = false
    @Volatile var aodEdgeLightingAll: Boolean = false
    @Volatile var aodShowCustomSilent: Boolean = false
    @Volatile var aodTrueAlwaysOn: Boolean = false
    @Volatile var aodBrightnessPct: Int = LspPrefs.DEFAULT_AOD_BRIGHTNESS_PCT
    @Volatile var kgHideCarrier: Boolean = false
    @Volatile var kgHideLockIcon: Boolean = false
    @Volatile var kgHideBottomShortcuts: Boolean = false
    @Volatile var kgHideChargeTips: Boolean = false
    @Volatile var kgHideFpTips: Boolean = false
    @Volatile var kgFaceSkipSwipe: Boolean = false
    @Volatile var kgBrightnessOverridePct: Int = LspPrefs.DEFAULT_KG_BRIGHTNESS_OVERRIDE_PCT
    @Volatile var kgUnlockStyleFeatures: Boolean = false

    private val insideUpdateNotifView = ThreadLocal.withInitial { false }

    fun refreshConfig(prefs: SharedPreferences) {
        aodMediaAllApps = readBool(prefs, LspPrefs.KEY_AOD_MEDIA_ALL_APPS)
        aodUnlimitedIcons = readBool(prefs, LspPrefs.KEY_AOD_UNLIMITED_ICONS)
        aodEdgeLightingAll = readBool(prefs, LspPrefs.KEY_AOD_EDGE_LIGHTING_ALL)
        aodShowCustomSilent = readBool(prefs, LspPrefs.KEY_AOD_SHOW_CUSTOM_SILENT)
        aodTrueAlwaysOn = readBool(prefs, LspPrefs.KEY_AOD_TRUE_ALWAYS_ON)
        aodBrightnessPct = runCatching {
            prefs.getInt(LspPrefs.KEY_AOD_BRIGHTNESS_PCT, LspPrefs.DEFAULT_AOD_BRIGHTNESS_PCT)
        }.getOrDefault(LspPrefs.DEFAULT_AOD_BRIGHTNESS_PCT).coerceIn(100, 200)
        kgHideCarrier = readBool(prefs, LspPrefs.KEY_KG_HIDE_CARRIER)
        kgHideLockIcon = readBool(prefs, LspPrefs.KEY_KG_HIDE_LOCK_ICON)
        kgHideBottomShortcuts = readBool(prefs, LspPrefs.KEY_KG_HIDE_BOTTOM_SHORTCUTS)
        kgHideChargeTips = readBool(prefs, LspPrefs.KEY_KG_HIDE_CHARGE_TIPS)
        kgHideFpTips = readBool(prefs, LspPrefs.KEY_KG_HIDE_FP_TIPS)
        kgFaceSkipSwipe = readBool(prefs, LspPrefs.KEY_KG_FACE_SKIP_SWIPE)
        kgBrightnessOverridePct = runCatching {
            prefs.getInt(
                LspPrefs.KEY_KG_BRIGHTNESS_OVERRIDE_PCT,
                LspPrefs.DEFAULT_KG_BRIGHTNESS_OVERRIDE_PCT,
            )
        }.getOrDefault(LspPrefs.DEFAULT_KG_BRIGHTNESS_OVERRIDE_PCT).coerceIn(0, 100)
        kgUnlockStyleFeatures = readBool(prefs, LspPrefs.KEY_KG_UNLOCK_STYLE_FEATURES)
    }

    private fun readBool(prefs: SharedPreferences, key: String, default: Boolean = false): Boolean =
        runCatching { prefs.getBoolean(key, default) }.getOrDefault(default)

    fun install(module: XposedModule, loader: ClassLoader) {
        if (!installed.compareAndSet(false, true)) return
        module.log(Log.INFO, TAG, "Installing AOD & Lockscreen hooks")

        installAodMediaHooks(module, loader)
        installAodNotificationHooks(module, loader)
        installEdgeLightingHooks(module, loader)
        installAodCustomSilentHooks(module, loader)
        installTrueAlwaysOnHooks(module, loader)
        installAodBrightnessHooks(module, loader)
        installLockscreenClutterHooks(module, loader)
        installFaceSkipSwipeHooks(module, loader)
        installLockscreenBrightnessHook(module, loader)
        installLockscreenFeatureOptionHooks(module, loader)
        installCustomAodMediaHooks(module, loader)
    }

    private fun installAodMediaHooks(module: XposedModule, loader: ClassLoader) {
        runCatching {
            val compCls = Class.forName(
                "com.oplusos.systemui.aod.mediapanel.AodMediaDataListener\$Companion",
                false,
                loader,
            )
            val isSupport = compCls.getDeclaredMethod("isAodMediaSupport", String::class.java)
                .apply { isAccessible = true }
            val isSupportNoFeat = compCls.getDeclaredMethod(
                "isAodMediaSupportWithoutFeature",
                String::class.java,
            ).apply { isAccessible = true }

            val allowAll = XposedInterface.Hooker { chain ->
                if (aodMediaAllApps) return@Hooker true
                chain.proceed()
            }
            module.hook(isSupport).intercept(allowAll)
            module.hook(isSupportNoFeat).intercept(allowAll)
        }.onFailure { err ->
            Log.w(TAG, "AOD Media whitelist hooks unavailable", err)
        }

        // Crash guard: AodMediaControlPanel.bindPlayer reads semanticActions.getPlayOrPause() on L644
        runCatching {
            val panelCls = ReflectCache.findClassOrNull(
                "com.oplusos.systemui.aod.mediapanel.AodMediaControlPanel",
                loader,
            ) ?: return@runCatching
            val mediaDataCls = ReflectCache.findFirstClassOrNull(
                loader,
                "com.android.systemui.media.controls.shared.model.MediaData",
                "com.android.systemui.media.controls.models.player.MediaData",
                "com.android.systemui.media.MediaData",
            ) ?: return@runCatching
            val getSemantic = ReflectCache.findMethod(mediaDataCls, "getSemanticActions") ?: return@runCatching
            val bindPlayer = ReflectCache.findMethod(panelCls, "bindPlayer", mediaDataCls, String::class.java)
                ?: return@runCatching

            module.hook(bindPlayer).intercept(
                XposedInterface.Hooker { chain ->
                    if (aodMediaAllApps) {
                        val data = chain.args.getOrNull(0)
                        if (data != null && runCatching { getSemantic.invoke(data) }.getOrNull() == null) {
                            return@Hooker null
                        }
                    }
                    chain.proceed()
                },
            )
        }.onFailure { err ->
            Log.w(TAG, "AodMediaControlPanel.bindPlayer safety guard unavailable", err)
        }
    }

    private fun installAodNotificationHooks(module: XposedModule, loader: ClassLoader) {
        runCatching {
            val layoutCls = Class.forName(
                "com.oplus.systemui.aod.aodclock.off.notification.NotificationLayout",
                false,
                loader,
            )
            val listField = layoutCls.getDeclaredField("mHasShowNotificationList")
                .apply { isAccessible = true }
            val updateMethod = layoutCls.getDeclaredMethod(
                "updateNotificationView",
                StatusBarNotification::class.java,
            ).apply { isAccessible = true }

            module.hook(updateMethod).intercept(
                XposedInterface.Hooker { chain ->
                    val target = chain.thisObject ?: return@Hooker chain.proceed()
                    @Suppress("UNCHECKED_CAST")
                    val currentList = listField.get(target) as? ArrayList<String>
                    if (aodUnlimitedIcons && currentList != null && currentList !is UnlimitedAodList) {
                        listField.set(target, UnlimitedAodList(currentList))
                    }
                    insideUpdateNotifView.set(true)
                    try {
                        chain.proceed()
                    } finally {
                        insideUpdateNotifView.set(false)
                    }
                },
            )
        }.onFailure { err ->
            Log.w(TAG, "NotificationLayout AOD icon limit hook unavailable", err)
        }

        runCatching {
            val vmCls = Class.forName(
                "com.android.systemui.statusbar.notification.icon.ui.viewmodel.NotificationIconContainerAlwaysOnDisplayViewModel",
                false,
                loader,
            )
            val maxIconsField = vmCls.getDeclaredField("maxIcons").apply { isAccessible = true }
            vmCls.declaredConstructors.forEach { ctor ->
                ctor.isAccessible = true
                module.hook(ctor).intercept(
                    XposedInterface.Hooker { chain ->
                        val res = chain.proceed()
                        if (aodUnlimitedIcons && chain.thisObject != null) {
                            runCatching { maxIconsField.setInt(chain.thisObject, 12) }
                        }
                        res
                    },
                )
            }
        }.onFailure { err ->
            Log.w(TAG, "AOD ViewModel maxIcons hook unavailable", err)
        }
    }

    private class UnlimitedAodList(initial: Collection<String>) : ArrayList<String>(initial) {
        override val size: Int
            get() {
                val real = super.size
                return if (aodUnlimitedIcons && insideUpdateNotifView.get() == true && real in 5..11) {
                    4
                } else {
                    real
                }
            }
    }

    private class AllPackagesList(initial: Collection<String>) : ArrayList<String>(initial) {
        override fun contains(element: String): Boolean =
            aodEdgeLightingAll || super.contains(element)
    }

    private fun installEdgeLightingHooks(module: XposedModule, loader: ClassLoader) {
        runCatching {
            val curvedCls = Class.forName(
                "com.oplus.systemui.aod.common.CurvedDisplayManager",
                false,
                loader,
            )
            val packagesField = curvedCls.getDeclaredField("mPackages").apply { isAccessible = true }
            curvedCls.declaredConstructors.forEach { ctor ->
                ctor.isAccessible = true
                module.hook(ctor).intercept(
                    XposedInterface.Hooker { chain ->
                        val res = chain.proceed()
                        val self = chain.thisObject ?: return@Hooker res
                        @Suppress("UNCHECKED_CAST")
                        val orig = packagesField.get(self) as? ArrayList<String>
                        if (orig != null && orig !is AllPackagesList) {
                            runCatching { packagesField.set(self, AllPackagesList(orig)) }
                        }
                        res
                    },
                )
            }
        }.onFailure { err ->
            Log.w(TAG, "CurvedDisplayManager edge lighting hook unavailable", err)
        }
    }

    private fun installAodCustomSilentHooks(module: XposedModule, loader: ClassLoader) {
        runCatching {
            val coordCls = Class.forName(
                "com.oplus.systemui.statusbar.notification.collection.coordinator.AodNotificationCoordinator",
                false,
                loader,
            )
            val entryCls = Class.forName(
                "com.android.systemui.statusbar.notification.collection.NotificationEntry",
                false,
                loader,
            )
            val isHideCustom = coordCls.getDeclaredMethod(
                "isHidePanoramicAodCustomNotification",
                entryCls,
            ).apply { isAccessible = true }
            module.hook(isHideCustom).intercept(
                XposedInterface.Hooker { chain ->
                    if (aodShowCustomSilent) return@Hooker false
                    chain.proceed()
                },
            )
        }.onFailure { err ->
            Log.w(TAG, "AodNotificationCoordinator custom notification hook unavailable", err)
        }

        runCatching {
            val visCls = Class.forName(
                "com.oplus.systemui.statusbar.notification.interruption.OplusKeyguardNotificationVisibilityProviderExImpl",
                false,
                loader,
            )
            val pipeCls = Class.forName(
                "com.android.systemui.statusbar.notification.collection.PipelineEntry",
                false,
                loader,
            )
            val shouldHideSilent = visCls.getDeclaredMethod(
                "shouldHideSilentNotification",
                pipeCls,
            ).apply { isAccessible = true }
            module.hook(shouldHideSilent).intercept(
                XposedInterface.Hooker { chain ->
                    if (aodShowCustomSilent) return@Hooker false
                    chain.proceed()
                },
            )
        }.onFailure { err ->
            Log.w(TAG, "OplusKeyguardNotificationVisibilityProviderExImpl hook unavailable", err)
        }
    }

    private fun installTrueAlwaysOnHooks(module: XposedModule, loader: ClassLoader) {
        runCatching {
            val optsCls = Class.forName(
                "com.oplus.systemui.aod.aodclock.constant.AodOptionsManager",
                false,
                loader,
            )
            val getEnergy = optsCls.getDeclaredMethod("getCurrentEnergySavingOpen")
                .apply { isAccessible = true }
            module.hook(getEnergy).intercept(
                XposedInterface.Hooker { chain ->
                    if (aodTrueAlwaysOn) return@Hooker 0
                    chain.proceed()
                },
            )

            val isEnergy = optsCls.getDeclaredMethod("isCurrentEnergySavingOpen")
                .apply { isAccessible = true }
            module.hook(isEnergy).intercept(
                XposedInterface.Hooker { chain ->
                    if (aodTrueAlwaysOn) return@Hooker false
                    chain.proceed()
                },
            )
        }.onFailure { err ->
            Log.w(TAG, "AodOptionsManager always-on hooks unavailable", err)
        }

        runCatching {
            val updateCls = Class.forName(
                "com.oplus.systemui.aod.aodclock.off.AodUpdateManager",
                false,
                loader,
            )
            val needDisplay = updateCls.getDeclaredMethod("needDisplayAodInSpecialRule")
                .apply { isAccessible = true }
            module.hook(needDisplay).intercept(
                XposedInterface.Hooker { chain ->
                    if (aodTrueAlwaysOn) return@Hooker true
                    chain.proceed()
                },
            )
        }.onFailure { err ->
            Log.w(TAG, "AodUpdateManager.needDisplayAodInSpecialRule hook unavailable", err)
        }
    }

    private fun installAodBrightnessHooks(module: XposedModule, loader: ClassLoader) {
        runCatching {
            val dozeCls = Class.forName(
                "com.oplus.systemui.aod.OplusDozeServiceExImpl",
                false,
                loader,
            )
            val boostHook = XposedInterface.Hooker { chain ->
                val pct = aodBrightnessPct
                if (pct > 100) {
                    val args = chain.args.toTypedArray()
                    val orig = args.getOrNull(0) as? Float
                    if (orig != null) {
                        args[0] = (orig * (pct / 100f)).coerceIn(0.05f, 1.0f)
                        return@Hooker chain.proceed(args)
                    }
                }
                chain.proceed()
            }
            listOf("setDozeScreenBrightness", "setBrightnessForFallbackStrategy").forEach { name ->
                dozeCls.declaredMethods.firstOrNull {
                    it.name == name && it.parameterTypes.size == 1 &&
                        it.parameterTypes[0] == Float::class.javaPrimitiveType
                }?.apply { isAccessible = true }?.let { module.hook(it).intercept(boostHook) }
            }
        }.onFailure { err ->
            Log.w(TAG, "OplusDozeServiceExImpl brightness hook unavailable", err)
        }
    }

    private fun installLockscreenClutterHooks(module: XposedModule, loader: ClassLoader) {
        // 1) Carrier Text
        runCatching {
            val carrierCls = Class.forName(
                "com.oplus.systemui.statusbar.widget.OplusStatCarrierTextController",
                false,
                loader,
            )
            val mViewField = runCatching {
                carrierCls.superclass?.superclass?.getDeclaredField("mView")
                    ?: ReflectCache.findField(carrierCls, "mView")
            }.getOrNull()?.apply { isAccessible = true }

            val showCarrier = carrierCls.getDeclaredMethod("showCarrierInternal")
                .apply { isAccessible = true }
            module.hook(showCarrier).intercept(
                XposedInterface.Hooker { chain ->
                    if (kgHideCarrier) {
                        val v = mViewField?.get(chain.thisObject) as? View
                        v?.visibility = View.GONE
                        v?.alpha = 0f
                        return@Hooker null
                    }
                    chain.proceed()
                },
            )

            val setVisible = carrierCls.getDeclaredMethod(
                "setVisible",
                Boolean::class.javaPrimitiveType,
            ).apply { isAccessible = true }
            module.hook(setVisible).intercept(
                XposedInterface.Hooker { chain ->
                    if (kgHideCarrier) {
                        val args = chain.args.toTypedArray()
                        args[0] = false
                        val res = chain.proceed(args)
                        val v = mViewField?.get(chain.thisObject) as? View
                        v?.visibility = View.GONE
                        v?.alpha = 0f
                        return@Hooker res
                    }
                    chain.proceed()
                },
            )
        }.onFailure { err ->
            Log.w(TAG, "OplusStatCarrierTextController hide hook unavailable", err)
        }

        // 2) Lock Icon
        runCatching {
            val lockCls = Class.forName(
                "com.oplus.keyguard.OplusLockIconViewControllerExImpl",
                false,
                loader,
            )
            val lockViewField = lockCls.getDeclaredField("lockIconView").apply { isAccessible = true }
            val checkVis = lockCls.getDeclaredMethod("checkUpdateLockAreaVisibility")
                .apply { isAccessible = true }
            module.hook(checkVis).intercept(
                XposedInterface.Hooker { chain ->
                    val res = chain.proceed()
                    if (kgHideLockIcon && chain.thisObject != null) {
                        (lockViewField.get(chain.thisObject) as? View)?.visibility = View.GONE
                    }
                    res
                },
            )
        }.onFailure { err ->
            Log.w(TAG, "OplusLockIconViewControllerExImpl hide hook unavailable", err)
        }

        // 3) Bottom Shortcuts (Camera / Flashlight)
        runCatching {
            val bottomCls = Class.forName(
                "com.oplus.systemui.keyguard.OplusKeyguardBottomAreaController",
                false,
                loader,
            )
            val setVis = bottomCls.getDeclaredMethod(
                "setBottomAreaVisibility",
                Int::class.javaPrimitiveType,
            ).apply { isAccessible = true }
            module.hook(setVis).intercept(
                XposedInterface.Hooker { chain ->
                    if (kgHideBottomShortcuts) {
                        val args = chain.args.toTypedArray()
                        args[0] = 0
                        return@Hooker chain.proceed(args)
                    }
                    chain.proceed()
                },
            )
        }.onFailure { err ->
            Log.w(TAG, "OplusKeyguardBottomAreaController hide hook unavailable", err)
        }

        // 4) Charging & Lock Tips
        runCatching {
            val tipsCls = Class.forName(
                "com.oplus.systemui.keyguard.tips.LockIconTipsController",
                false,
                loader,
            )
            val tipsViewField = ReflectCache.findField(tipsCls, "tipsView")
            val displayTips = tipsCls.getDeclaredMethod(
                "displayKeyguardTips",
                Int::class.javaPrimitiveType,
            ).apply { isAccessible = true }
            module.hook(displayTips).intercept(
                XposedInterface.Hooker { chain ->
                    if (kgHideChargeTips && (chain.args.getOrNull(0) as? Int) != 0) {
                        (tipsViewField?.get(chain.thisObject) as? View)?.visibility = View.GONE
                        return@Hooker null
                    }
                    chain.proceed()
                },
            )
        }.onFailure { err ->
            Log.w(TAG, "LockIconTipsController hide hook unavailable", err)
        }

        // 5) Fingerprint Tips Text
        runCatching {
            val fpTipsCls = Class.forName(
                "com.oplus.systemui.keyguard.tips.FingerprintTipsController",
                false,
                loader,
            )
            val tipsViewField = ReflectCache.findField(fpTipsCls, "tipsView")
            val displayTipsAnim = fpTipsCls.getDeclaredMethod(
                "displayKeyguardTips",
                Int::class.javaPrimitiveType,
                AnimatorSet::class.java,
            ).apply { isAccessible = true }
            module.hook(displayTipsAnim).intercept(
                XposedInterface.Hooker { chain ->
                    if (kgHideFpTips && (chain.args.getOrNull(0) as? Int) != 0) {
                        (tipsViewField?.get(chain.thisObject) as? View)?.visibility = View.GONE
                        return@Hooker null
                    }
                    chain.proceed()
                },
            )
        }.onFailure { err ->
            Log.w(TAG, "FingerprintTipsController hide hook unavailable", err)
        }
    }

    private fun installFaceSkipSwipeHooks(module: XposedModule, loader: ClassLoader) {
        runCatching {
            val faceCls = Class.forName(
                "com.oplus.systemui.biometrics.face.KeyguardFaceUnlockHelper",
                false,
                loader,
            )
            val isStay = faceCls.getDeclaredMethod(
                "isFaceAuthStayOnKeyguard",
                Boolean::class.javaPrimitiveType,
            ).apply { isAccessible = true }
            module.hook(isStay).intercept(
                XposedInterface.Hooker { chain ->
                    if (kgFaceSkipSwipe) return@Hooker false
                    chain.proceed()
                },
            )
        }.onFailure { err ->
            Log.w(TAG, "KeyguardFaceUnlockHelper.isFaceAuthStayOnKeyguard hook unavailable", err)
        }
    }

    private fun installLockscreenBrightnessHook(module: XposedModule, loader: ClassLoader) {
        runCatching {
            val nswcCls = ReflectCache.findFirstClassOrNull(
                loader,
                "com.android.systemui.shade.NotificationShadeWindowControllerImpl",
                "com.android.systemui.statusbar.phone.NotificationShadeWindowControllerImpl",
            ) ?: return@runCatching
            val stateCls = ReflectCache.findFirstClassOrNull(
                loader,
                "com.android.systemui.shade.NotificationShadeWindowState",
                "com.android.systemui.statusbar.phone.NotificationShadeWindowState",
            ) ?: return@runCatching
            val mCurrentStateField = ReflectCache.findField(nswcCls, "mCurrentState") ?: return@runCatching
            val mLpChangedField = ReflectCache.findField(nswcCls, "mLpChanged") ?: return@runCatching
            val isKeyguardMethod = ReflectCache.findMethod(stateCls, "isKeyguardShowingAndNotOccluded")
                ?: return@runCatching
            val applyLp = ReflectCache.findMethod(nswcCls, "applyWindowLayoutParams") ?: return@runCatching

            module.hook(applyLp).intercept(
                XposedInterface.Hooker { chain ->
                    val pct = kgBrightnessOverridePct
                    val self = chain.thisObject
                    if (pct >= 30 && self != null) {
                        runCatching {
                            val state = mCurrentStateField.get(self)
                            val showingKeyguard = (isKeyguardMethod.invoke(state) as? Boolean) == true
                            val lp = mLpChangedField.get(self) as? WindowManager.LayoutParams
                            if (showingKeyguard && lp != null) {
                                lp.screenBrightness = (pct / 100f).coerceIn(0.30f, 1.0f)
                            }
                        }
                    }
                    chain.proceed()
                },
            )
        }.onFailure { err ->
            Log.w(TAG, "NotificationShadeWindowControllerImpl brightness hook unavailable", err)
        }
    }

    private fun installLockscreenFeatureOptionHooks(module: XposedModule, loader: ClassLoader) {
        runCatching {
            val featCls = Class.forName("com.oplus.keyguard.util.FeatureOption", false, loader)
            val unlockTrue = XposedInterface.Hooker { chain ->
                if (kgUnlockStyleFeatures) return@Hooker true
                chain.proceed()
            }
            val singleCtxMethods = listOf(
                "isPersonalityClocksEnable",
                "isSupportBigClock",
                "isSupportStyleWidget",
            )
            singleCtxMethods.forEach { name ->
                runCatching {
                    featCls.getDeclaredMethod(name, Context::class.java)
                        .apply { isAccessible = true }
                        .let { module.hook(it).intercept(unlockTrue) }
                }
            }
            val twoArgMethods = listOf(
                "isSupportBigClock",
                "isSupportDualClock",
                "isSupportHdrEffect",
            )
            twoArgMethods.forEach { name ->
                runCatching {
                    featCls.getDeclaredMethod(name, Context::class.java, String::class.java)
                        .apply { isAccessible = true }
                        .let { module.hook(it).intercept(unlockTrue) }
                }
            }
        }.onFailure { err ->
            Log.w(TAG, "Keyguard FeatureOption unlock hooks unavailable", err)
        }
    }

    private fun installCustomAodMediaHooks(module: XposedModule, loader: ClassLoader) {
        // 1) Classic / Workshop AOD root container
        runCatching {
            val baseCtrlCls = Class.forName(
                "com.oplus.systemui.aod.controller.BaseAodController",
                false,
                loader,
            )
            val getRootLayout = baseCtrlCls.getDeclaredMethod("getRootLayout")
                .apply { isAccessible = true }

            val clockCtrlCls = Class.forName(
                "com.oplus.systemui.aod.controller.BaseAodClockLayoutController",
                false,
                loader,
            )
            val getAodClockLayout = clockCtrlCls.getDeclaredMethod("getAodClockLayout")
                .apply { isAccessible = true }
            val initPrivate = clockCtrlCls.getDeclaredMethod(
                "initPrivateComponent",
                Boolean::class.javaPrimitiveType,
            ).apply { isAccessible = true }

            module.hook(initPrivate).intercept(
                XposedInterface.Hooker { chain ->
                    val res = chain.proceed()
                    val self = chain.thisObject ?: return@Hooker res
                    runCatching {
                        val root = getRootLayout.invoke(self) as? android.view.ViewGroup
                        val clock = getAodClockLayout.invoke(self) as? View
                        if (root != null) {
                            AodCustomMediaOverlay.attachClassicLayer(root, clock)
                        }
                    }
                    res
                },
            )

            val onStop = baseCtrlCls.getDeclaredMethod("onDreamingStopped")
                .apply { isAccessible = true }
            module.hook(onStop).intercept(
                XposedInterface.Hooker { chain ->
                    val res = chain.proceed()
                    AodCustomMediaOverlay.onAodHide()
                    res
                },
            )

            val onPerfUpdate = baseCtrlCls.getDeclaredMethod("performAodUpdate")
                .apply { isAccessible = true }
            module.hook(onPerfUpdate).intercept(
                XposedInterface.Hooker { chain ->
                    val res = chain.proceed()
                    AodCustomMediaOverlay.onBurnInTick()
                    res
                },
            )
        }.onFailure { err ->
            Log.w(TAG, "BaseAodController custom media hooks unavailable", err)
        }

        // 2) Classic & Workshop AodClockLayout visibility / lifecycle hooks
        runCatching {
            val clockLayoutCls = Class.forName(
                "com.oplus.systemui.aod.aodclock.off.AodClockLayout",
                false,
                loader,
            )
            val mHidingField = clockLayoutCls.getDeclaredField("mHiding")
                .apply { isAccessible = true }

            val setVisibility = clockLayoutCls.getDeclaredMethod(
                "setVisibility",
                Int::class.javaPrimitiveType,
            ).apply { isAccessible = true }
            module.hook(setVisibility).intercept(
                XposedInterface.Hooker { chain ->
                    val res = chain.proceed()
                    val self = chain.thisObject ?: return@Hooker res
                    val vis = chain.args.getOrNull(0) as? Int ?: return@Hooker res
                    val hiding = runCatching { mHidingField.getBoolean(self) }.getOrDefault(false)
                    if (vis == View.VISIBLE && !hiding) {
                        AodCustomMediaOverlay.onAodShow(isPanoramic = false)
                    } else if (vis != View.VISIBLE) {
                        AodCustomMediaOverlay.onAodHide()
                    }
                    res
                },
            )

            val performLayout = clockLayoutCls.getDeclaredMethod(
                "performLayoutUpdate",
                Boolean::class.javaPrimitiveType,
            ).apply { isAccessible = true }
            module.hook(performLayout).intercept(
                XposedInterface.Hooker { chain ->
                    val res = chain.proceed()
                    val view = chain.thisObject as? View ?: return@Hooker res
                    val hiding = runCatching { mHidingField.getBoolean(view) }.getOrDefault(false)
                    if (view.visibility == View.VISIBLE && !hiding) {
                        AodCustomMediaOverlay.onAodShow(isPanoramic = false)
                    }
                    res
                },
            )

            val showClock = clockLayoutCls.getDeclaredMethod("showClock", Int::class.javaPrimitiveType)
                .apply { isAccessible = true }
            module.hook(showClock).intercept(
                XposedInterface.Hooker { chain ->
                    val res = chain.proceed()
                    AodCustomMediaOverlay.onAodShow(isPanoramic = false)
                    res
                },
            )

            val hideClock = clockLayoutCls.getDeclaredMethod("hideClock", Int::class.javaPrimitiveType)
                .apply { isAccessible = true }
            module.hook(hideClock).intercept(
                XposedInterface.Hooker { chain ->
                    val res = chain.proceed()
                    AodCustomMediaOverlay.onAodHide()
                    res
                },
            )
        }.onFailure { err ->
            Log.w(TAG, "AodClockLayout show/hide hooks unavailable", err)
        }

        // 3) Panoramic AOD support
        runCatching {
            val shadeWinCls = Class.forName(
                "com.android.systemui.shade.NotificationShadeWindowView",
                false,
                loader,
            )
            val onAttached = shadeWinCls.getDeclaredMethod("onAttachedToWindow")
                .apply { isAccessible = true }
            module.hook(onAttached).intercept(
                XposedInterface.Hooker { chain ->
                    val res = chain.proceed()
                    val obj = chain.thisObject as? android.view.ViewGroup
                    if (obj != null) {
                        AodCustomMediaOverlay.attachPanoramicLayer(obj)
                    }
                    res
                },
            )

            val panCls = Class.forName(
                "com.oplus.systemui.aod.controller.PanoramicAodController",
                false,
                loader,
            )
            val baseCtrlCls = Class.forName(
                "com.oplus.systemui.aod.controller.BaseAodController",
                false,
                loader,
            )
            val getAodData = baseCtrlCls.getDeclaredMethod("getAodData").apply { isAccessible = true }
            val aodDataCls = Class.forName(
                "com.oplus.systemui.aod.aodclock.constant.AodData",
                false,
                loader,
            )
            val mAodIsInShowField = aodDataCls.getDeclaredField("mAodIsInShow")
                .apply { isAccessible = true }

            val startShow = panCls.getDeclaredMethod("startShow", Boolean::class.javaPrimitiveType)
                .apply { isAccessible = true }
            module.hook(startShow).intercept(
                XposedInterface.Hooker { chain ->
                    val res = chain.proceed()
                    val self = chain.thisObject ?: return@Hooker res
                    val showing = runCatching {
                        val data = getAodData.invoke(self)
                        mAodIsInShowField.getBoolean(data)
                    }.getOrDefault(false)
                    if (showing) {
                        AodCustomMediaOverlay.onAodShow(isPanoramic = true)
                    }
                    res
                },
            )

            val panHide = panCls.getDeclaredMethod("hideClock", Int::class.javaPrimitiveType)
                .apply { isAccessible = true }
            module.hook(panHide).intercept(
                XposedInterface.Hooker { chain ->
                    val res = chain.proceed()
                    AodCustomMediaOverlay.onAodHide()
                    res
                },
            )

            val panStop = panCls.getDeclaredMethod("onDreamingStopped")
                .apply { isAccessible = true }
            module.hook(panStop).intercept(
                XposedInterface.Hooker { chain ->
                    val res = chain.proceed()
                    AodCustomMediaOverlay.onAodHide()
                    res
                },
            )
        }.onFailure { err ->
            Log.w(TAG, "PanoramicAodController custom media hooks unavailable", err)
        }
    }
}
