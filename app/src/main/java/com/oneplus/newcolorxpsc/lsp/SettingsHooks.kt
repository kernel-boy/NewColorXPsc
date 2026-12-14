package com.oneplus.newcolorxpsc.lsp

import android.app.Activity
import android.content.SharedPreferences
import android.graphics.Canvas
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import com.oneplus.newcolorxpsc.lsp.core.ReflectCache
import io.github.libxposed.api.XposedInterface
import io.github.libxposed.api.XposedModule
import java.lang.ref.WeakReference
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.abs

/**
 * Xposed hooks (libxposed API 102) for `com.android.settings` (ColorOS 17):
 * 1. Custom Photo/GIF/Video banner & press-and-hold animation on About Device ColorOS 17 card.
 * 2. Circular Donut Pie Chart OR bar-tip photo badge on About Device & Storage screens.
 * 3. Optimized falling snow + separate side snowdrifts across Settings activities.
 * 4. Detailed twinkling garlands on cards, preference sections, and COUI buttons.
 */
internal object SettingsHooks {
    private const val TAG = "NewColorXPsc-Settings"
    private const val TAG_FESTIVE_OVERLAY = "NC_SETTINGS_FESTIVE_OVERLAY"
    private const val TAG_DECORATION_ATTACHED = 0x5E770201
    private const val TAG_CARD_POSITION = 0x5E770202
    private const val TAG_VIEW_TICKER_BOUND = 0x5E770203

    private val installed = AtomicBoolean(false)
    private val aboutHooksInstalled = AtomicBoolean(false)
    private val storageHooksInstalled = AtomicBoolean(false)
    private val festiveHooksInstalled = AtomicBoolean(false)

    @Volatile private var boundModule: XposedModule? = null
    @Volatile private var boundClassLoader: ClassLoader? = null
    @Volatile private var foregroundActivityCount: Int = 0

    private val attachedActivities = mutableListOf<WeakReference<Activity>>()

    fun refreshConfig(prefs: SharedPreferences) {
        val vibeCfg = SettingsVibeEngine.Config(
            snowEnabled = readBool(prefs, LspPrefs.KEY_SETTINGS_SNOW_ENABLED, false),
            snowDensityPct = readInt(prefs, LspPrefs.KEY_SETTINGS_SNOW_DENSITY_PCT, LspPrefs.DEFAULT_SETTINGS_SNOW_DENSITY_PCT).coerceIn(25, 150),
            snowSpeedPct = readInt(prefs, LspPrefs.KEY_SETTINGS_SNOW_SPEED_PCT, LspPrefs.DEFAULT_SETTINGS_SNOW_SPEED_PCT).coerceIn(30, 180),
            garlandsEnabled = readBool(prefs, LspPrefs.KEY_SETTINGS_GARLANDS_ENABLED, false),
            garlandsPalette = readInt(prefs, LspPrefs.KEY_SETTINGS_GARLANDS_PALETTE, LspPrefs.DEFAULT_SETTINGS_GARLANDS_PALETTE).coerceIn(0, 2),
            garlandsButtons = readBool(prefs, LspPrefs.KEY_SETTINGS_GARLANDS_BUTTONS, LspPrefs.DEFAULT_SETTINGS_GARLANDS_BUTTONS),
        )
        SettingsVibeEngine.updateConfig(vibeCfg)

        val customUiCfg = SettingsCustomUiConfig(
            aboutBannerEnabled = readBool(prefs, LspPrefs.KEY_SETTINGS_ABOUT_BANNER_ENABLED, false),
            aboutBannerType = readStr(prefs, LspPrefs.KEY_SETTINGS_ABOUT_BANNER_TYPE, ""),
            aboutBannerMime = readStr(prefs, LspPrefs.KEY_SETTINGS_ABOUT_BANNER_MIME, ""),
            aboutBannerVersion = readStr(prefs, LspPrefs.KEY_SETTINGS_ABOUT_BANNER_VERSION, ""),
            aboutBannerHideLogo = readBool(prefs, LspPrefs.KEY_SETTINGS_ABOUT_BANNER_HIDE_LOGO, false),
            aboutBannerDimPct = readInt(prefs, LspPrefs.KEY_SETTINGS_ABOUT_BANNER_DIM_PCT, LspPrefs.DEFAULT_SETTINGS_ABOUT_BANNER_DIM_PCT),
            aboutHoldEnabled = readBool(prefs, LspPrefs.KEY_SETTINGS_ABOUT_HOLD_ENABLED, false),
            aboutHoldType = readStr(prefs, LspPrefs.KEY_SETTINGS_ABOUT_HOLD_TYPE, ""),
            aboutHoldMime = readStr(prefs, LspPrefs.KEY_SETTINGS_ABOUT_HOLD_MIME, ""),
            aboutHoldVersion = readStr(prefs, LspPrefs.KEY_SETTINGS_ABOUT_HOLD_VERSION, ""),
            aboutHoldHideLogo = readBool(prefs, LspPrefs.KEY_SETTINGS_ABOUT_HOLD_HIDE_LOGO, false),
            storagePieEnabled = readBool(prefs, LspPrefs.KEY_SETTINGS_STORAGE_PIE_ENABLED, false),
            storagePieCenterPct = readBool(prefs, LspPrefs.KEY_SETTINGS_STORAGE_PIE_CENTER_PCT, LspPrefs.DEFAULT_SETTINGS_STORAGE_PIE_CENTER_PCT),
            storageTipPhotoEnabled = readBool(prefs, LspPrefs.KEY_SETTINGS_STORAGE_TIP_PHOTO_ENABLED, false),
            storageTipType = readStr(prefs, LspPrefs.KEY_SETTINGS_STORAGE_TIP_TYPE, ""),
            storageTipMime = readStr(prefs, LspPrefs.KEY_SETTINGS_STORAGE_TIP_MIME, ""),
            storageTipVersion = readStr(prefs, LspPrefs.KEY_SETTINGS_STORAGE_TIP_VERSION, ""),
            storageTipSizeDp = readInt(prefs, LspPrefs.KEY_SETTINGS_STORAGE_TIP_SIZE_DP, LspPrefs.DEFAULT_SETTINGS_STORAGE_TIP_SIZE_DP),
        )
        AboutDeviceCustomController.refreshAll(customUiCfg)
        StorageUiCustomController.refreshAll(customUiCfg)
        ensureEnabledHooks()
        syncOverlayOnActivities()
    }

    fun install(module: XposedModule, classLoader: ClassLoader) {
        if (!installed.compareAndSet(false, true)) return
        boundModule = module
        boundClassLoader = classLoader
        module.log(Log.INFO, TAG, "Installing Settings base hooks")

        hookActivityDecorOverlay(module)
        ensureEnabledHooks()
    }

    private fun ensureEnabledHooks() {
        val module = boundModule ?: return
        val classLoader = boundClassLoader ?: return
        val uiCfg = AboutDeviceCustomController.uiConfig
        val vibeCfg = SettingsVibeEngine.config

        if (uiCfg.aboutBannerEnabled || uiCfg.aboutHoldEnabled) {
            hookAboutDevicePreference(module, classLoader)
        }
        if (uiCfg.storagePieEnabled || uiCfg.storageTipPhotoEnabled) {
            hookStorageWidgets(module, classLoader)
        }
        if (vibeCfg.garlandsEnabled) {
            hookFestiveGarlandContainers(module, classLoader)
        }
    }

    private fun hookActivityDecorOverlay(module: XposedModule) {
        runCatching {
            val onPostResume = Activity::class.java.getDeclaredMethod("onPostResume").apply { isAccessible = true }
            module.hook(onPostResume).intercept(
                XposedInterface.Hooker { chain ->
                    val res = chain.proceed()
                    val act = chain.thisObject as? Activity
                    if (act != null && act.packageName == "com.android.settings") {
                        foregroundActivityCount++
                        SettingsVibeEngine.setAppForeground(true)
                        trackActivity(act)
                        ensureActivityOverlay(act)
                    }
                    res
                },
            )

            val onPause = Activity::class.java.getDeclaredMethod("onPause").apply { isAccessible = true }
            module.hook(onPause).intercept(
                XposedInterface.Hooker { chain ->
                    val res = chain.proceed()
                    val act = chain.thisObject as? Activity
                    if (act != null && act.packageName == "com.android.settings") {
                        foregroundActivityCount = (foregroundActivityCount - 1).coerceAtLeast(0)
                        if (foregroundActivityCount == 0) {
                            SettingsVibeEngine.setAppForeground(false)
                        }
                    }
                    res
                },
            )

            val onWindowFocus = Activity::class.java.getDeclaredMethod(
                "onWindowFocusChanged",
                Boolean::class.javaPrimitiveType,
            ).apply { isAccessible = true }
            module.hook(onWindowFocus).intercept(
                XposedInterface.Hooker { chain ->
                    val res = chain.proceed()
                    if (chain.args.getOrNull(0) == true) {
                        val act = chain.thisObject as? Activity
                        if (act != null && act.packageName == "com.android.settings") {
                            SettingsVibeEngine.setAppForeground(true)
                            ensureActivityOverlay(act)
                        }
                    }
                    res
                },
            )
        }.onFailure { err ->
            Log.w(TAG, "Activity overlay hook warning", err)
        }
    }

    private fun trackActivity(act: Activity) {
        synchronized(attachedActivities) {
            attachedActivities.removeAll { it.get() == null || it.get()?.isDestroyed == true }
            if (attachedActivities.none { it.get() === act }) {
                attachedActivities.add(WeakReference(act))
            }
        }
    }

    private fun syncOverlayOnActivities() {
        val snapshot = synchronized(attachedActivities) {
            attachedActivities.mapNotNull { it.get() }.filter { !it.isDestroyed }
        }
        for (act in snapshot) {
            act.window?.decorView?.post { ensureActivityOverlay(act) }
        }
    }

    private fun ensureActivityOverlay(act: Activity) {
        val decor = act.window?.decorView as? ViewGroup ?: return
        val cfg = SettingsVibeEngine.config
        val needsOverlay = cfg.snowEnabled
        var overlay = decor.findViewWithTag<SettingsFestiveOverlayView>(TAG_FESTIVE_OVERLAY)

        if (!needsOverlay) {
            if (overlay != null) {
                (overlay.parent as? ViewGroup)?.removeView(overlay)
            }
            return
        }

        if (overlay == null) {
            overlay = SettingsFestiveOverlayView(act).apply {
                tag = TAG_FESTIVE_OVERLAY
                elevation = 999f
            }
            decor.addView(
                overlay,
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                ),
            )
        } else {
            if (overlay.parent !== decor) {
                (overlay.parent as? ViewGroup)?.removeView(overlay)
                decor.addView(
                    overlay,
                    FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    ),
                )
            } else if (decor.indexOfChild(overlay) != decor.childCount - 1) {
                overlay.bringToFront()
            }
        }
        overlay.visibility = View.VISIBLE
        overlay.invalidate()
    }

    private fun hookAboutDevicePreference(module: XposedModule, classLoader: ClassLoader) {
        if (!aboutHooksInstalled.compareAndSet(false, true)) return
        runCatching {
            val prefClass = ReflectCache.findFirstClassOrNull(
                classLoader,
                "com.oplus.settings.widget.preference.AboutDeviceOtaUpdatePreference",
                "com.oplus.settings.feature.deviceinfo.aboutphone.OplusAboutDevicePreference",
                "com.oplus.settings.widget.preference.OtaCardPreference",
            ) ?: run {
                Log.i(TAG, "AboutDeviceOtaUpdatePreference not found on this ROM — skipped cleanly")
                return
            }
            val holderClass = ReflectCache.findClassOrNull(
                "androidx.preference.PreferenceViewHolder",
                classLoader,
            ) ?: return

            ReflectCache.findMethod(prefClass, "onBindViewHolder", holderClass)?.let { m ->
                module.hook(m).intercept(
                    XposedInterface.Hooker { chain ->
                        val res = chain.proceed()
                        val pref = chain.thisObject ?: return@Hooker res
                        val holder = chain.args.getOrNull(0) ?: return@Hooker res
                        val itemView = ReflectCache.getFieldValue(holder, "itemView") as? View ?: return@Hooker res
                        AboutDeviceCustomController.onBindPreference(pref, itemView)
                        res
                    },
                )
            }

            ReflectCache.findMethod(prefClass, "isSupportTopVideo")?.let { m ->
                module.hook(m).intercept(
                    XposedInterface.Hooker { chain ->
                        val cfg = AboutDeviceCustomController.uiConfig
                        if (cfg.aboutBannerEnabled && cfg.aboutBannerVersion.isNotBlank()) {
                            return@Hooker true
                        }
                        chain.proceed()
                    },
                )
            }

            ReflectCache.findMethod(prefClass, "isSupportEasterEggVideo")?.let { m ->
                module.hook(m).intercept(
                    XposedInterface.Hooker { chain ->
                        val cfg = AboutDeviceCustomController.uiConfig
                        if (cfg.aboutHoldEnabled && cfg.aboutHoldVersion.isNotBlank()) {
                            return@Hooker true
                        }
                        chain.proceed()
                    },
                )
            }

            val onEasterEggTrigger = XposedInterface.Hooker { chain ->
                val pref = chain.thisObject
                if (pref != null && AboutDeviceCustomController.onPlayEasterEgg(pref)) {
                    return@Hooker null
                }
                chain.proceed()
            }

            listOf("playTopVideoEasterEgg", "playTopVideoEasterOOS").forEach { methodName ->
                prefClass.declaredMethods
                    .filter { it.name == methodName }
                    .forEach { m ->
                        m.isAccessible = true
                        module.hook(m).intercept(onEasterEggTrigger)
                    }
            }

            ReflectCache.findMethod(prefClass, "showEasterEggVideo", Boolean::class.javaPrimitiveType!!)?.let { m ->
                module.hook(m).intercept(
                    XposedInterface.Hooker { chain ->
                        val pref = chain.thisObject
                        if (pref != null && AboutDeviceCustomController.isCustomHoldActive(pref)) {
                            return@Hooker null
                        }
                        val res = chain.proceed()
                        if (pref != null) {
                            AboutDeviceCustomController.onNativeEasterEggVisibility(
                                pref = pref,
                                visible = chain.args.getOrNull(0) == true,
                            )
                        }
                        res
                    },
                )
            }

            ReflectCache.findMethod(prefClass, "cleanup")?.let { m ->
                module.hook(m).intercept(
                    XposedInterface.Hooker { chain ->
                        chain.thisObject?.let { AboutDeviceCustomController.onPrefCleanup(it) }
                        chain.proceed()
                    },
                )
            }
        }.onFailure { err ->
            Log.w(TAG, "AboutDeviceOtaUpdatePreference hooks warning", err)
        }
    }

    private fun hookStorageWidgets(module: XposedModule, classLoader: ClassLoader) {
        if (!storageHooksInstalled.compareAndSet(false, true)) return
        val holderClass = ReflectCache.findClassOrNull("androidx.preference.PreferenceViewHolder", classLoader) ?: return

        runCatching {
            val deviceSquarePref = ReflectCache.findFirstClassOrNull(
                classLoader,
                "com.oplus.settings.widget.preference.DeviceInfoSquarePreference",
                "com.oplus.settings.feature.deviceinfo.aboutphone.DeviceInfoSquarePreference",
            )
            if (deviceSquarePref != null) {
                ReflectCache.findMethod(deviceSquarePref, "onBindViewHolder", holderClass)?.let { m ->
                    module.hook(m).intercept(
                        XposedInterface.Hooker { chain ->
                            val res = chain.proceed()
                            val pref = chain.thisObject ?: return@Hooker res
                            val bar = ReflectCache.getFirstFieldValue(pref, "mRatioBar", "ratioBar", "mColorfulRatioBar") as? View
                                ?: return@Hooker res
                            StorageUiCustomController.onBindRatioBarHolder(bar, compactSquareMode = true)
                            res
                        },
                    )
                }
            }
        }.onFailure { err -> Log.w(TAG, "DeviceInfoSquarePreference hook warning", err) }

        runCatching {
            val volumeUsagePref = ReflectCache.findFirstClassOrNull(
                classLoader,
                "com.oplus.settings.feature.storage.preferences.VolumeUsagePreference",
                "com.oplus.settings.feature.storage.VolumeUsagePreference",
            )
            if (volumeUsagePref != null) {
                ReflectCache.findMethod(volumeUsagePref, "onBindViewHolder", holderClass)?.let { m ->
                    module.hook(m).intercept(
                        XposedInterface.Hooker { chain ->
                            val res = chain.proceed()
                            val pref = chain.thisObject ?: return@Hooker res
                            val bar = ReflectCache.getFirstFieldValue(pref, "mRatioBar", "ratioBar", "mColorfulRatioBar") as? View
                                ?: return@Hooker res
                            StorageUiCustomController.onBindRatioBarHolder(bar, compactSquareMode = false)
                            res
                        },
                    )
                }
            }
        }.onFailure { err -> Log.w(TAG, "VolumeUsagePreference hook warning", err) }

        runCatching {
            val ratioBarClass = ReflectCache.findFirstClassOrNull(
                classLoader,
                "com.oplus.settings.feature.storage.widgets.ColorfulRatioBar",
                "com.oplus.settings.widget.ColorfulRatioBar",
            ) ?: return
            ReflectCache.findMethod(ratioBarClass, "showRatioInfo", List::class.java, Boolean::class.javaPrimitiveType!!)?.let { m ->
                module.hook(m).intercept(
                    XposedInterface.Hooker { chain ->
                        val res = chain.proceed()
                        val bar = chain.thisObject as? View ?: return@Hooker res
                        StorageUiCustomController.onShowRatioInfo(bar)
                        res
                    },
                )
            }
            ReflectCache.findMethod(ratioBarClass, "onDraw", Canvas::class.java)?.let { m ->
                module.hook(m).intercept(
                    XposedInterface.Hooker { chain ->
                        val res = chain.proceed()
                        val bar = chain.thisObject as? View ?: return@Hooker res
                        StorageUiCustomController.onRatioBarDraw(bar)
                        res
                    },
                )
            }
        }.onFailure { err -> Log.w(TAG, "ColorfulRatioBar hook warning", err) }
    }

    private fun hookFestiveGarlandContainers(module: XposedModule, classLoader: ClassLoader) {
        if (!festiveHooksInstalled.compareAndSet(false, true)) return
        // 1. Track card group position on ListSelectedItemLayout (HEAD=1, MIDDLE=2, TAIL=3, FULL=4)
        runCatching {
            val itemLayoutCls = Class.forName(
                "com.coui.appcompat.preference.ListSelectedItemLayout",
                false,
                classLoader,
            )
            ReflectCache.findMethod(itemLayoutCls, "setPositionInGroup", Int::class.javaPrimitiveType!!)?.let { m ->
                module.hook(m).intercept(
                    XposedInterface.Hooker { chain ->
                        val res = chain.proceed()
                        val view = chain.thisObject as? View
                        val pos = chain.args.getOrNull(0) as? Int
                        if (view != null && pos != null) {
                            view.setTag(TAG_CARD_POSITION, pos)
                        }
                        res
                    },
                )
            }
        }.onFailure { err -> Log.w(TAG, "ListSelectedItemLayout hook warning", err) }

        // 2. Draw twinkling garlands over visible card tops in every Settings RecyclerView
        runCatching {
            val rvClass = Class.forName("androidx.recyclerview.widget.RecyclerView", false, classLoader)
            rvClass.declaredMethods
                .filter { it.name == "setAdapter" && it.parameterTypes.size == 1 }
                .forEach { setAdapterMethod ->
                    setAdapterMethod.isAccessible = true
                    module.hook(setAdapterMethod).intercept(
                        XposedInterface.Hooker { chain ->
                            val res = chain.proceed()
                            val rv = chain.thisObject as? ViewGroup
                            if (rv != null && rv.getTag(TAG_DECORATION_ATTACHED) != true) {
                                rv.setTag(TAG_DECORATION_ATTACHED, true)
                                ensureViewTickerRegistered(rv)
                            }
                            res
                        },
                    )
                }

            ReflectCache.findMethod(rvClass, "draw", Canvas::class.java)?.let { drawMethod ->
                module.hook(drawMethod).intercept(
                    XposedInterface.Hooker { chain ->
                        val res = chain.proceed()
                        val cfg = SettingsVibeEngine.config
                        if (cfg.garlandsEnabled) {
                            val rv = chain.thisObject as? ViewGroup
                            val canvas = chain.args.getOrNull(0) as? Canvas
                            if (rv != null && canvas != null && rvClass.isInstance(rv)) {
                                ensureViewTickerRegistered(rv)
                                drawRecyclerGarlands(canvas, rv, cfg)
                            }
                        }
                        res
                    },
                )
            }
        }.onFailure { err -> Log.w(TAG, "RecyclerView garland hook warning", err) }

        // 3. Compact twinkling garlands along buttons (both COUIButton and styled android.widget.Button like "Clean up")
        runCatching {
            val drawMethod = android.widget.TextView::class.java.getDeclaredMethod("onDraw", Canvas::class.java).apply {
                isAccessible = true
            }
            module.hook(drawMethod).intercept(
                XposedInterface.Hooker { chain ->
                    val res = chain.proceed()
                    val cfg = SettingsVibeEngine.config
                    if (!cfg.garlandsEnabled || !cfg.garlandsButtons) return@Hooker res
                    val view = chain.thisObject
                    if (view !is android.widget.Button || view is android.widget.CompoundButton) return@Hooker res
                    if (view.background == null) return@Hooker res
                    val canvas = chain.args.getOrNull(0) as? Canvas ?: return@Hooker res
                    val d = view.resources.displayMetrics.density
                    if (!view.isShown || view.width < 56f * d || view.height < 28f * d) return@Hooker res
                    ensureViewTickerRegistered(view, topStripOnly = true)
                    GarlandArtist.drawGarland(
                        canvas = canvas,
                        context = view.context,
                        left = 0f,
                        top = 0f,
                        right = view.width.toFloat(),
                        timeSec = SettingsVibeEngine.timeSec,
                        paletteIdx = cfg.garlandsPalette,
                        phaseSeed = (view.id and 0xFF) * 0.37f,
                        compact = true,
                    )
                    res
                },
            )
        }.onFailure { err -> Log.w(TAG, "Button garland hook warning", err) }

        // 4. Standalone CardView instances outside RecyclerView (COUI, Material3, or AndroidX CardView)
        runCatching {
            val cardClass = ReflectCache.findFirstClassOrNull(
                classLoader,
                "com.coui.appcompat.cardview.COUICardView",
                "com.google.android.material.card.MaterialCardView",
                "androidx.cardview.widget.CardView",
            ) ?: return@runCatching
            val dispatchDraw = ViewGroup::class.java.getDeclaredMethod("dispatchDraw", Canvas::class.java).apply {
                isAccessible = true
            }
            module.hook(dispatchDraw).intercept(
                XposedInterface.Hooker { chain ->
                    val res = chain.proceed()
                    val cfg = SettingsVibeEngine.config
                    if (!cfg.garlandsEnabled) return@Hooker res
                    val v = chain.thisObject as? View ?: return@Hooker res
                    if (!cardClass.isInstance(v)) return@Hooker res
                    val canvas = chain.args.getOrNull(0) as? Canvas ?: return@Hooker res
                    val d = v.resources.displayMetrics.density
                    if (!v.isShown || v.width < 110f * d || v.height < 48f * d) return@Hooker res
                    if (isInsideOtaOrRecyclerCard(v)) return@Hooker res
                    ensureViewTickerRegistered(v, topStripOnly = true)
                    GarlandArtist.drawGarland(
                        canvas = canvas,
                        context = v.context,
                        left = 0f,
                        top = 0f,
                        right = v.width.toFloat(),
                        timeSec = SettingsVibeEngine.timeSec,
                        paletteIdx = cfg.garlandsPalette,
                        phaseSeed = (v.id and 0xFF) * 0.51f,
                        compact = v.height < 86f * d,
                    )
                    res
                },
            )
        }.onFailure { err -> Log.w(TAG, "Standalone CardView garland hook warning", err) }
    }

    private fun ensureViewTickerRegistered(view: View, topStripOnly: Boolean = false) {
        if (view.getTag(TAG_VIEW_TICKER_BOUND) == true) return
        view.setTag(TAG_VIEW_TICKER_BOUND, true)
        SettingsVibeEngine.registerTickerView(view) {
            if (SettingsVibeEngine.config.garlandsEnabled && view.isAttachedToWindow && view.isShown) {
                if (topStripOnly && view.width > 0 && view.height > 0) {
                    val bandH = (30f * view.resources.displayMetrics.density).toInt().coerceAtMost(view.height)
                    @Suppress("DEPRECATION")
                    view.invalidate(0, 0, view.width, bandH)
                } else {
                    view.invalidate()
                }
            }
        }
    }

    private fun drawRecyclerGarlands(canvas: Canvas, rv: ViewGroup, cfg: SettingsVibeEngine.Config) {
        val childCount = rv.childCount
        if (childCount <= 0) return

        val d = rv.resources.displayMetrics.density
        val timeSec = SettingsVibeEngine.timeSec
        val isDark = SettingsVibeEngine.isDarkUi(rv.context)

        var prevBottom = Float.NEGATIVE_INFINITY
        var prevTop = Float.NEGATIVE_INFINITY
        var prevWasCard = false

        for (i in 0 until childCount) {
            val child = rv.getChildAt(i) ?: continue
            if (child.visibility != View.VISIBLE || child.height <= (20f * d) || child.width <= (60f * d)) {
                continue
            }

            val top = child.y
            val bottom = top + child.height
            val innerCard = findPrimaryHeroCard(child, d)
            val isCardSurface = innerCard != null || isVisualCardSurface(child, d)

            if (innerCard != null) {
                var relX = 0f
                var relY = 0f
                var cur: View? = innerCard
                while (cur != null && cur !== child) {
                    relX += cur.x
                    relY += cur.y
                    cur = cur.parent as? View
                }
                val cl = child.x + relX
                val ct = top + relY
                GarlandArtist.drawGarland(
                    canvas = canvas,
                    context = rv.context,
                    left = cl,
                    top = ct,
                    right = cl + innerCard.width,
                    timeSec = timeSec,
                    paletteIdx = cfg.garlandsPalette,
                    phaseSeed = (i * 0.73f) + (child.top * 0.01f),
                    compact = false,
                    isDark = isDark,
                )
                prevWasCard = true
            } else if (isCardSurface) {
                val posInGroup = child.getTag(TAG_CARD_POSITION) as? Int
                val isSideTileInGrid = abs(top - prevTop) < 8f * d && child.width < rv.width * 0.72f
                val isSectionStart = when {
                    !prevWasCard -> true
                    posInGroup != null -> posInGroup == 1 || posInGroup == 4
                    isSideTileInGrid -> true
                    else -> (top - prevBottom) >= 7f * d
                }
                if (isSectionStart) {
                    val sideInset = extractCardHorizontalMargin(child, d)
                    val cl = child.x + sideInset
                    val cr = child.x + child.width - sideInset
                    if (cr - cl >= 56f * d) {
                        GarlandArtist.drawGarland(
                            canvas = canvas,
                            context = rv.context,
                            left = cl,
                            top = top,
                            right = cr,
                            timeSec = timeSec,
                            paletteIdx = cfg.garlandsPalette,
                            phaseSeed = (i * 0.87f) + ((child.id and 0x1F) * 0.29f),
                            compact = (cr - cl) < 200f * d,
                            isDark = isDark,
                        )
                    }
                }
                prevWasCard = true
            } else {
                prevWasCard = false
            }

            prevTop = top
            if (bottom > prevBottom) prevBottom = bottom
        }
    }

    private fun findPrimaryHeroCard(child: View, density: Float): View? {
        if (child !is ViewGroup) return null
        // Skip transparent storage/header blocks that hold a chart card wrapper
        if (child.findViewWithTag<View>("NC_STORAGE_PIE_CHART") != null) return null
        for (i in 0 until child.childCount) {
            val sub = child.getChildAt(i)
            if (sub.visibility == View.VISIBLE &&
                sub.javaClass.simpleName.contains("COUICardView") &&
                sub.height >= 165f * density &&
                sub.width > child.width * 0.65f
            ) {
                return sub
            }
        }
        return null
    }

    private fun isVisualCardSurface(view: View, density: Float): Boolean {
        if (view.height < 42f * density) return false
        val name = view.javaClass.name
        if ("ListSelectedItemLayout" in name || "COUICard" in name) {
            return true
        }
        val bg = view.background ?: return false
        return bg !is android.graphics.drawable.RippleDrawable &&
            bg !is android.graphics.drawable.ColorDrawable
    }

    private fun extractCardHorizontalMargin(view: View, density: Float): Float {
        val hm = ReflectCache.invokeNoArg(view, "getMarginHorizontal") as? Int
        if (hm != null && hm >= 0) return hm.toFloat()
        return if (view.paddingLeft > 0) view.paddingLeft.toFloat() else 12f * density
    }

    private fun isInsideOtaOrRecyclerCard(v: View): Boolean {
        var p = v.parent
        var depth = 0
        while (p is View && depth < 5) {
            val cn = p.javaClass.name
            if ("RecyclerView" in cn || "ListSelectedItemLayout" in cn) return true
            p = p.parent
            depth++
        }
        return false
    }

    private fun readBool(prefs: SharedPreferences, key: String, def: Boolean): Boolean =
        runCatching { prefs.getBoolean(key, def) }.getOrDefault(def)

    private fun readInt(prefs: SharedPreferences, key: String, def: Int): Int =
        runCatching { prefs.getInt(key, def) }.getOrDefault(def)

    private fun readStr(prefs: SharedPreferences, key: String, def: String): String =
        runCatching { prefs.getString(key, def).orEmpty() }.getOrDefault(def)
}
