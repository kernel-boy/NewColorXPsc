package com.oneplus.newcolorxpsc.lsp

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.app.Activity
import android.content.SharedPreferences
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.DrawableWrapper
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.os.Build
import android.os.Environment
import android.os.SystemClock
import android.text.InputFilter
import android.text.Spanned
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.view.ViewStub
import android.view.ViewTreeObserver
import android.view.WindowManager
import android.view.animation.OvershootInterpolator
import android.view.animation.PathInterpolator
import android.webkit.WebView
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.core.graphics.ColorUtils
import com.oneplus.newcolorxpsc.lsp.core.IdleIoPool
import io.github.libxposed.api.XposedInterface
import io.github.libxposed.api.XposedModule
import java.io.File
import java.lang.ref.WeakReference
import java.util.Collections
import java.util.WeakHashMap
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Modular LSPosed hooks for ColorOS 17 system apps with lazy installation and zero-overhead idle paths:
 * - Calculator: classic "1+" Never Settle Easter Egg & OLED #000000 theme
 * - Gallery: ProXDR/HDR night brightness bypass & 15-photo Deleted Vault capture
 * - App Market / Game Center / Weather: ad-view & ad-URL blocking
 * - Translator: remove text length filter limit
 * - Notes: OLED #000000 background & Breeno banner hiding
 */
internal object SystemAppHooks {
    private const val TAG = "NewColorXPsc-SysApps"
    private val WHITESPACE_REGEX = Regex("\\s+")
    private const val ROLE_UNKNOWN = 0
    private const val ROLE_FORMULA = 1
    private const val ROLE_RESULT = 2
    private const val ROLE_EQUALS = 3
    private const val ROLE_OTHER = 4

    private val hookedCalcTextViews = Collections.synchronizedSet(
        Collections.newSetFromMap(WeakHashMap<TextView, Boolean>()),
    )
    private val viewRoleCache = ConcurrentHashMap<Int, Int>()
    private val bannerClassCache = ConcurrentHashMap<Class<*>, Boolean>()
    private val adClassCache = ConcurrentHashMap<Class<*>, Boolean>()

    private val adKeywords = listOf(
        "adview", "splashad", "bannerad", "nativead", "interstitial",
        "heytap.msp", "opos.mobad", "openadsdk", "gdt", "kwad", "ad_container",
    )

    @Volatile private var boundModule: XposedModule? = null
    @Volatile private var boundLoader: ClassLoader? = null
    @Volatile private var boundPackage: String = ""

    @Volatile private var calcEasterEggEnabled = true
    @Volatile private var calcOledEnabled = false
    @Volatile private var galleryDisableHdrEnabled = false
    @Volatile private var galleryVaultEnabled = true
    @Volatile private var noteOledEnabled = false
    @Volatile private var noteNoAiBannersEnabled = false
    @Volatile private var adBlockingEnabled = false
    @Volatile private var transNoCharLimitEnabled = false
    @Volatile private var activeOledPrefEnabled = false

    private val calcEggHookInstalled = AtomicBoolean(false)
    private val galleryHdrHookInstalled = AtomicBoolean(false)
    private val galleryVaultHookInstalled = AtomicBoolean(false)
    private val noteBannerHookInstalled = AtomicBoolean(false)
    private val adHookInstalled = AtomicBoolean(false)
    private val transHookInstalled = AtomicBoolean(false)
    private val oledHookInstalled = AtomicBoolean(false)

    fun isSupportedPackage(packageName: String): Boolean = when (packageName) {
        "com.coloros.calculator", "com.oneplus.calculator", "com.oplus.calculator",
        "com.coloros.gallery3d", "com.oneplus.gallery", "com.oplus.gallery",
        "com.coloros.note", "com.oneplus.note", "com.oplus.note",
        "com.heytap.market", "com.oplus.market",
        "com.nearme.gamecenter", "com.oplus.games", "com.coloros.gamespace",
        "com.coloros.weather.service", "com.coloros.weather2", "net.oneplus.weather",
        "com.coloros.translate", "com.oplus.translate",
        -> true
        else -> false
    }

    fun onPackageReady(
        module: XposedModule,
        packageName: String,
        classLoader: ClassLoader,
        prefsProvider: () -> SharedPreferences?,
    ) {
        if (!isSupportedPackage(packageName)) return
        boundModule = module
        boundLoader = classLoader
        boundPackage = packageName
        prefsProvider()?.let { refreshConfig(packageName, it) }
        ensureHooksForPackage(packageName, module, classLoader)
    }

    fun refreshConfig(packageName: String, prefs: SharedPreferences) {
        when (packageName) {
            "com.coloros.calculator", "com.oneplus.calculator", "com.oplus.calculator" -> {
                calcEasterEggEnabled = readBool(prefs, "calc_oneplus_easter_egg", true)
                calcOledEnabled = readBool(prefs, "calc_oled_black", false)
                activeOledPrefEnabled = calcOledEnabled
            }
            "com.coloros.gallery3d", "com.oneplus.gallery", "com.oplus.gallery" -> {
                galleryDisableHdrEnabled = readBool(prefs, "gallery_disable_hdr_boost", false)
                galleryVaultEnabled = readBool(prefs, "gallery_deleted_vault", true)
            }
            "com.coloros.note", "com.oneplus.note", "com.oplus.note" -> {
                noteOledEnabled = readBool(prefs, "note_oled_black", false)
                noteNoAiBannersEnabled = readBool(prefs, "note_no_ai_banners", false)
                activeOledPrefEnabled = noteOledEnabled
            }
            "com.heytap.market", "com.oplus.market" -> adBlockingEnabled = readBool(prefs, "market_no_ads", false)
            "com.nearme.gamecenter", "com.oplus.games", "com.coloros.gamespace" -> adBlockingEnabled = readBool(prefs, "games_no_ads", false)
            "com.coloros.weather.service", "com.coloros.weather2", "net.oneplus.weather" -> adBlockingEnabled = readBool(prefs, "weather_no_ads", false)
            "com.coloros.translate", "com.oplus.translate" -> transNoCharLimitEnabled = readBool(prefs, "trans_no_char_limit", false)
        }
        val m = boundModule
        val loader = boundLoader
        if (m != null && loader != null && boundPackage == packageName) {
            ensureHooksForPackage(packageName, m, loader)
        }
    }

    private fun ensureHooksForPackage(packageName: String, module: XposedModule, classLoader: ClassLoader) {
        when (packageName) {
            "com.coloros.calculator", "com.oneplus.calculator", "com.oplus.calculator" -> {
                if (calcEasterEggEnabled) installCalculatorEggHooks(module, classLoader)
                if (calcOledEnabled) installActivityOledBlack(module)
            }
            "com.coloros.gallery3d", "com.oneplus.gallery", "com.oplus.gallery" -> {
                if (galleryDisableHdrEnabled) installGalleryHdrHook(module, classLoader)
                if (galleryVaultEnabled) installGalleryVaultHook(module)
            }
            "com.coloros.note", "com.oneplus.note", "com.oplus.note" -> {
                if (noteOledEnabled) installActivityOledBlack(module)
                if (noteNoAiBannersEnabled) installNotesBannerHook(module)
            }
            "com.heytap.market", "com.oplus.market",
            "com.nearme.gamecenter", "com.oplus.games", "com.coloros.gamespace",
            "com.coloros.weather.service", "com.coloros.weather2", "net.oneplus.weather",
            -> {
                if (adBlockingEnabled) installAdBlockingHooks(module)
            }
            "com.coloros.translate", "com.oplus.translate" -> {
                if (transNoCharLimitEnabled) installTranslatorHook(module)
            }
        }
    }

    private fun readBool(prefs: SharedPreferences, key: String, default: Boolean): Boolean =
        runCatching { prefs.getBoolean(key, default) }.getOrDefault(default)

    @Volatile
    private var lastFormulaText: String = ""

    @Volatile
    private var onePlusArmedUntilMs: Long = 0L

    @Volatile
    private var activeEasterContainerRef: WeakReference<FrameLayout>? = null

    @Volatile
    private var activeCalcFrameRef: WeakReference<View>? = null

    @Volatile
    private var lastFormulaViewRef: WeakReference<TextView>? = null

    private const val TAG_KEY_AMOLED_LISTENER = 0x5A170001
    private const val TAG_KEY_AMOLED_COUNT = 0x5A170002

    private fun normalizeCalcText(raw: CharSequence?): String =
        raw?.toString()
            ?.replace(WHITESPACE_REGEX, "")
            ?.replace('\uFF0B', '+')
            ?.replace('\uFF1D', '=')
            .orEmpty()

    private fun viewEntryName(view: View): String = runCatching {
        if (view.id != View.NO_ID) view.resources.getResourceEntryName(view.id).lowercase() else ""
    }.getOrDefault("")

    private fun resolveViewRole(view: View): Int {
        val id = view.id
        if (id != View.NO_ID) {
            viewRoleCache[id]?.let { return it }
        }
        val name = viewEntryName(view)
        val role = when {
            name == "formula" || name.endsWith("formula") -> ROLE_FORMULA
            name == "result" || name.endsWith("result") -> ROLE_RESULT
            name == "eq" || name == "img_eq" || name == "eq_frame" -> ROLE_EQUALS
            else -> ROLE_OTHER
        }
        if (id != View.NO_ID) {
            if (viewRoleCache.size < 256) viewRoleCache[id] = role
        }
        return role
    }

    private fun isFormulaTextView(tv: TextView): Boolean = resolveViewRole(tv) == ROLE_FORMULA

    private fun isResultTextView(tv: TextView): Boolean = resolveViewRole(tv) == ROLE_RESULT

    private fun isEqualsButton(view: View): Boolean {
        if (resolveViewRole(view) == ROLE_EQUALS) return true
        val txt = (view as? TextView)?.text?.toString()?.trim()
        return txt == "=" || txt == "\uFF1D"
    }

    private fun isErrorOrEqualsText(raw: CharSequence?): Boolean {
        val t = normalizeCalcText(raw)
        if (t == "1+=" || t == "1+") return true
        val lower = t.lowercase()
        return lower.contains("error") ||
            lower.contains("ошиб") ||
            lower.contains("формат") ||
            lower.contains("неверн") ||
            lower.contains("malformed") ||
            lower.contains("错误") ||
            lower.contains("表达式")
    }

    private fun findViewByEntryName(root: View?, targetName: String): View? {
        if (root == null) return null
        val ctx = root.context ?: return null
        val id = runCatching {
            ctx.resources.getIdentifier(targetName, "id", ctx.packageName)
        }.getOrDefault(0)
        if (id != 0) {
            root.findViewById<View>(id)?.let { return it }
        }
        if (viewEntryName(root) == targetName) return root
        if (root is ViewGroup) {
            for (i in 0 until root.childCount) {
                findViewByEntryName(root.getChildAt(i), targetName)?.let { return it }
            }
        }
        return null
    }

    private fun dismissEasterEgg(container: FrameLayout? = activeEasterContainerRef?.get()) {
        val frame = container ?: return
        val calcFrame = activeCalcFrameRef?.get()
        if (calcFrame != null && calcFrame.alpha < 1f) {
            calcFrame.animate().cancel()
            calcFrame.animate()
                .alpha(1f)
                .setDuration(220L)
                .setInterpolator(PathInterpolator(0.33f, 0f, 0.67f, 1f))
                .start()
        }
        if (frame.childCount == 0 && frame.visibility != View.VISIBLE) return
        frame.animate().cancel()
        ObjectAnimator.ofFloat(frame, View.ALPHA, frame.alpha, 0f).apply {
            duration = 275L
            interpolator = PathInterpolator(0.33f, 0f, 0.67f, 1f)
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    frame.removeAllViews()
                    frame.visibility = View.GONE
                    frame.alpha = 1f
                }
            })
            start()
        }
    }

    private fun playFallbackOnePlusAnimation(frame: FrameLayout, resultTv: TextView?) {
        val ctx = frame.context
        val badge = TextView(ctx).apply {
            text = "1+  NEVER SETTLE"
            textSize = 26f
            setTextColor(0xFFEB0028.toInt())
            gravity = android.view.Gravity.CENTER
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            letterSpacing = 0.08f
            alpha = 0f
            scaleX = 0.72f
            scaleY = 0.72f
        }
        frame.removeAllViews()
        frame.addView(
            badge,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                (160 * ctx.resources.displayMetrics.density).toInt(),
            ),
        )
        frame.visibility = View.VISIBLE
        frame.alpha = 1f
        frame.bringToFront()
        badge.animate()
            .scaleX(1f)
            .scaleY(1f)
            .alpha(1f)
            .setDuration(420L)
            .setInterpolator(OvershootInterpolator(1.6f))
            .start()
        resultTv?.post {
            resultTv.text = "Never Settle"
            resultTv.setTextColor(0xFFEB0028.toInt())
        }
        frame.postDelayed({ dismissEasterEgg(frame) }, 3200L)
    }

    private fun playAuthenticOnePlusEasterEgg(
        anchor: View,
        classLoader: ClassLoader,
    ) {
        val root = anchor.rootView ?: return
        val existingContainer = findViewByEntryName(root, "easter_egg_layout") as? FrameLayout
        val stub = findViewByEntryName(root, "easter_egg_layout_stub") as? ViewStub
        val frame = existingContainer ?: runCatching { stub?.inflate() as? FrameLayout }.getOrNull() ?: return
        activeEasterContainerRef = WeakReference(frame)
        val resultTv = findViewByEntryName(root, "result") as? TextView
        val calcFrame = findViewByEntryName(root, "calculator_frame")
            ?: findViewByEntryName(root, "original_display")
            ?: resultTv?.parent as? View
        activeCalcFrameRef = calcFrame?.let { WeakReference(it) }
        calcFrame?.animate()?.cancel()
        calcFrame?.animate()?.alpha(0f)?.setDuration(140L)?.start()

        val ctx = frame.context
        val isNight = (ctx.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val assetCandidates = if (isNight) {
            listOf("never_settle_animation_oos16_dark.json", "never_settle_animation.json")
        } else {
            listOf("never_settle_animation_oos16_light.json", "never_settle_animation.json")
        }

        val lottieStarted = runCatching {
            val lottieCls = classLoader.loadClass("com.airbnb.lottie.LottieAnimationView")
            val ctor = lottieCls.getConstructor(android.content.Context::class.java)
            val lottieView = ctor.newInstance(ctx) as ImageView
            val density = ctx.resources.displayMetrics.density
            lottieView.scaleType = ImageView.ScaleType.FIT_CENTER
            val assetName = assetCandidates.firstOrNull { name ->
                runCatching { ctx.assets.open(name).close(); true }.getOrDefault(false)
            } ?: "never_settle_animation.json"

            lottieCls.getMethod("setAnimation", String::class.java).invoke(lottieView, assetName)
            lottieCls.getMethod("setRepeatCount", Int::class.javaPrimitiveType).invoke(lottieView, 0)

            frame.removeAllViews()
            frame.addView(
                lottieView,
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    (220f * density).toInt(),
                ),
            )
            frame.visibility = View.VISIBLE
            frame.alpha = 1f
            frame.bringToFront()
            frame.setOnClickListener { dismissEasterEgg(frame) }
            lottieCls.getMethod("playAnimation").invoke(lottieView)

            resultTv?.post {
                resultTv.text = "Never Settle"
            }

            val rawDuration = runCatching {
                (lottieCls.getMethod("getDuration").invoke(lottieView) as? Long) ?: 4000L
            }.getOrDefault(4000L)
            val dismissDelay = rawDuration.coerceIn(3200L, 4600L)
            frame.postDelayed({ dismissEasterEgg(frame) }, dismissDelay)
            true
        }.getOrElse { false }

        if (!lottieStarted) {
            playFallbackOnePlusAnimation(frame, resultTv)
        }
    }

    private fun installCalculatorEggHooks(
        module: XposedModule,
        classLoader: ClassLoader,
    ) {
        if (!calcEggHookInstalled.compareAndSet(false, true)) return
        module.log(Log.INFO, TAG, "Installing Calculator Never Settle Easter Egg hooks")

        // Strictly track "=" click only when formula already equals "1+"
        runCatching {
            val performClick = View::class.java.getDeclaredMethod("performClick")
            module.hook(performClick).intercept(
                XposedInterface.Hooker { chain ->
                    if (calcEasterEggEnabled) {
                        val v = chain.thisObject as? View
                        if (v != null && isEqualsButton(v)) {
                            val root = v.rootView
                            val formulaTv = (findViewByEntryName(root, "formula") as? TextView)
                                ?: lastFormulaViewRef?.get()
                            val formulaText = normalizeCalcText(formulaTv?.text).ifEmpty { lastFormulaText }
                            if (formulaText == "1+") {
                                onePlusArmedUntilMs = System.currentTimeMillis() + 1000L
                                v.post { playAuthenticOnePlusEasterEgg(v, classLoader) }
                            }
                        }
                    }
                    chain.proceed()
                },
            )
        }

        // Update tracked formula & replace any error output during armed "=" press only
        runCatching {
            val setTextMethod = TextView::class.java.getDeclaredMethod(
                "setText",
                CharSequence::class.java,
                TextView.BufferType::class.java,
            )
            module.hook(setTextMethod).intercept(
                XposedInterface.Hooker { chain ->
                    if (!calcEasterEggEnabled) return@Hooker chain.proceed()
                    val tv = chain.thisObject as? TextView ?: return@Hooker chain.proceed()
                    val raw = chain.args.getOrNull(0) as? CharSequence
                    if (isFormulaTextView(tv)) {
                        lastFormulaViewRef = WeakReference(tv)
                        val normalized = normalizeCalcText(raw)
                        lastFormulaText = normalized
                        if (normalized != "1+" && System.currentTimeMillis() > onePlusArmedUntilMs) {
                            tv.post { dismissEasterEgg() }
                        }
                    } else if (isResultTextView(tv) &&
                        System.currentTimeMillis() <= onePlusArmedUntilMs &&
                        isErrorOrEqualsText(raw)
                    ) {
                        val args = chain.args.toTypedArray()
                        args[0] = "Never Settle"
                        return@Hooker chain.proceed(args)
                    }
                    chain.proceed()
                },
            )
        }.onFailure { err ->
            Log.w(TAG, "Calculator setText hook skipped", err)
        }

        // Track formula text changes strictly (NEVER trigger before "=" is pressed!)
        runCatching {
            val onTextChanged = TextView::class.java.getDeclaredMethod(
                "onTextChanged",
                CharSequence::class.java,
                Int::class.javaPrimitiveType,
                Int::class.javaPrimitiveType,
                Int::class.javaPrimitiveType,
            )
            module.hook(onTextChanged).intercept(
                XposedInterface.Hooker { chain ->
                    val res = chain.proceed()
                    if (!calcEasterEggEnabled) return@Hooker res
                    val tv = chain.thisObject as? TextView ?: return@Hooker res
                    val text = chain.args.getOrNull(0) as? CharSequence
                    if (isFormulaTextView(tv)) {
                        lastFormulaViewRef = WeakReference(tv)
                        val normalized = normalizeCalcText(text)
                        lastFormulaText = normalized
                        if (normalized != "1+" && System.currentTimeMillis() > onePlusArmedUntilMs) {
                            tv.post { dismissEasterEgg() }
                        }
                    }
                    res
                },
            )
        }.onFailure { err ->
            Log.w(TAG, "Calculator onTextChanged hook skipped", err)
        }
    }

    private fun installGalleryHdrHook(
        module: XposedModule,
        classLoader: ClassLoader,
    ) {
        if (!galleryHdrHookInstalled.compareAndSet(false, true)) return
        module.log(Log.INFO, TAG, "Installing Gallery HDR limit hook")
        runCatching {
            val windowClass = Class.forName("android.view.Window", false, classLoader)
            val setAttrs = windowClass.getDeclaredMethod("setAttributes", WindowManager.LayoutParams::class.java)
            module.hook(setAttrs).intercept(
                XposedInterface.Hooker { chain ->
                    if (galleryDisableHdrEnabled) {
                        val lp = chain.args.getOrNull(0) as? WindowManager.LayoutParams
                        if (lp != null) {
                            if (lp.screenBrightness > 0.85f) {
                                lp.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                            }
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                                lp.colorMode != ActivityInfo.COLOR_MODE_DEFAULT
                            ) {
                                lp.colorMode = ActivityInfo.COLOR_MODE_DEFAULT
                            }
                        }
                    }
                    chain.proceed()
                },
            )
        }.onFailure { err ->
            Log.w(TAG, "Gallery HDR brightness hook skipped", err)
        }
    }

    private fun isGalleryImagePath(file: File): Boolean {
        val name = file.name
        val isImage = name.endsWith(".jpg", ignoreCase = true) ||
            name.endsWith(".jpeg", ignoreCase = true) ||
            name.endsWith(".png", ignoreCase = true) ||
            name.endsWith(".heic", ignoreCase = true) ||
            name.endsWith(".webp", ignoreCase = true)
        if (!isImage) return false
        val path = file.absolutePath
        return (path.contains("/dcim/", ignoreCase = true) || path.contains("/pictures/", ignoreCase = true)) &&
            !path.contains("NewColorXPsc_Vault", ignoreCase = true)
    }

    private fun installGalleryVaultHook(module: XposedModule) {
        if (!galleryVaultHookInstalled.compareAndSet(false, true)) return
        module.log(Log.INFO, TAG, "Installing Gallery Deleted Vault hook")
        runCatching {
            val deleteMethod = File::class.java.getDeclaredMethod("delete")
            module.hook(deleteMethod).intercept(
                XposedInterface.Hooker { chain ->
                    val file = chain.thisObject as? File
                    if (galleryVaultEnabled && file != null && isGalleryImagePath(file) && file.exists() && file.isFile) {
                        runCatching {
                            val pics = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
                            val vaultStage = File(pics, ".NewColorXPsc_Vault")
                            if (!vaultStage.exists()) vaultStage.mkdirs()
                            val dest = File(vaultStage, "${System.currentTimeMillis()}_${file.name}")
                            file.copyTo(dest, overwrite = true)
                            IdleIoPool.execute {
                                runCatching {
                                    val files = vaultStage.listFiles()
                                        ?.filter { it.isFile }
                                        ?.sortedByDescending { it.lastModified() }
                                        .orEmpty()
                                    if (files.size > 15) {
                                        files.drop(15).forEach { it.delete() }
                                    }
                                }
                            }
                        }
                    }
                    chain.proceed()
                },
            )
        }.onFailure { err ->
            Log.w(TAG, "Gallery deleted vault hook skipped", err)
        }
    }

    private fun isBannerClass(viewClass: Class<*>): Boolean =
        bannerClassCache.getOrPut(viewClass) {
            val cls = viewClass.name.lowercase()
            cls.contains("breeno") || cls.contains("aibanner") || cls.contains("cloudbanner")
        }

    private fun isAdViewClass(viewClass: Class<*>): Boolean =
        adClassCache.getOrPut(viewClass) {
            val cls = viewClass.name.lowercase()
            adKeywords.any { cls.contains(it) }
        }

    private fun installNotesBannerHook(module: XposedModule) {
        if (!noteBannerHookInstalled.compareAndSet(false, true)) return
        module.log(Log.INFO, TAG, "Installing Notes AI banner hook")
        runCatching {
            val setVis = View::class.java.getDeclaredMethod("setVisibility", Int::class.javaPrimitiveType)
            module.hook(setVis).intercept(
                XposedInterface.Hooker { chain ->
                    if (noteNoAiBannersEnabled) {
                        val vis = chain.args.getOrNull(0) as? Int
                        val view = chain.thisObject as? View
                        if (view != null && vis == View.VISIBLE && isBannerClass(view.javaClass)) {
                            val args = chain.args.toTypedArray()
                            args[0] = View.GONE
                            return@Hooker chain.proceed(args)
                        }
                    }
                    chain.proceed()
                },
            )
        }
    }

    private fun installAdBlockingHooks(module: XposedModule) {
        if (!adHookInstalled.compareAndSet(false, true)) return
        module.log(Log.INFO, TAG, "Installing Ad-Blocking hooks")
        runCatching {
            val setVis = View::class.java.getDeclaredMethod("setVisibility", Int::class.javaPrimitiveType)
            module.hook(setVis).intercept(
                XposedInterface.Hooker { chain ->
                    if (adBlockingEnabled) {
                        val vis = chain.args.getOrNull(0) as? Int
                        val view = chain.thisObject as? View
                        if (view != null && vis == View.VISIBLE && isAdViewClass(view.javaClass)) {
                            val args = chain.args.toTypedArray()
                            args[0] = View.GONE
                            return@Hooker chain.proceed(args)
                        }
                    }
                    chain.proceed()
                },
            )
        }
        runCatching {
            val loadUrl = WebView::class.java.getDeclaredMethod("loadUrl", String::class.java)
            module.hook(loadUrl).intercept(
                XposedInterface.Hooker { chain ->
                    if (adBlockingEnabled) {
                        val url = chain.args.getOrNull(0) as? String
                        if (url != null && (
                                url.contains("ad.", ignoreCase = true) ||
                                    url.contains("/ads", ignoreCase = true) ||
                                    url.contains("mobad", ignoreCase = true) ||
                                    url.contains("splash", ignoreCase = true)
                                )
                        ) {
                            return@Hooker null
                        }
                    }
                    chain.proceed()
                },
            )
        }
    }

    private fun installTranslatorHook(module: XposedModule) {
        if (!transHookInstalled.compareAndSet(false, true)) return
        module.log(Log.INFO, TAG, "Installing Translator char-limit hook")
        runCatching {
            val filterMethod = InputFilter.LengthFilter::class.java.getDeclaredMethod(
                "filter",
                CharSequence::class.java,
                Int::class.javaPrimitiveType,
                Int::class.javaPrimitiveType,
                Spanned::class.java,
                Int::class.javaPrimitiveType,
                Int::class.javaPrimitiveType,
            )
            module.hook(filterMethod).intercept(
                XposedInterface.Hooker { chain ->
                    if (transNoCharLimitEnabled) {
                        return@Hooker null
                    }
                    chain.proceed()
                },
            )
        }.onFailure { err ->
            Log.w(TAG, "Translator length filter hook skipped", err)
        }
    }

    private fun isDarkGrayColor(color: Int, minAlpha: Int = 24): Boolean {
        val alpha = Color.alpha(color)
        if (alpha < minAlpha || color == Color.BLACK) return false
        val r = Color.red(color)
        val g = Color.green(color)
        val b = Color.blue(color)
        val maxCh = maxOf(r, maxOf(g, b))
        val minCh = minOf(r, minOf(g, b))
        // Preserve colored accents such as OnePlus red "="
        if (maxCh - minCh > 24) return false
        return ColorUtils.calculateLuminance(color) < 0.20
    }

    private fun darkenDrawableForAmoled(
        drawable: Drawable?,
        idName: String,
        isButton: Boolean,
        isDigitButton: Boolean,
    ) {
        if (drawable == null) return
        if (idName == "eq" || idName == "img_eq" || idName == "eq_frame") return
        when (drawable) {
            is ColorDrawable -> {
                val c = drawable.color
                if (idName == "transformation_view") {
                    drawable.color = Color.TRANSPARENT
                } else if (isDarkGrayColor(c, minAlpha = if (isButton) 12 else 180)) {
                    drawable.color = when {
                        isDigitButton -> 0xFF0A0A0C.toInt()
                        isButton -> 0xFF141418.toInt()
                        else -> Color.BLACK
                    }
                }
            }
            is GradientDrawable -> {
                if (idName == "transformation_view") {
                    drawable.colors = intArrayOf(Color.BLACK, 0x80000000.toInt(), Color.TRANSPARENT)
                    return
                }
                val stops = drawable.colors
                if (stops != null && stops.isNotEmpty()) {
                    val hasColoredAccent = stops.any { c ->
                        val mx = maxOf(Color.red(c), maxOf(Color.green(c), Color.blue(c)))
                        val mn = minOf(Color.red(c), minOf(Color.green(c), Color.blue(c)))
                        mx - mn > 24 && Color.alpha(c) > 64
                    }
                    if (!hasColoredAccent) {
                        val darkened = stops.map { c ->
                            when {
                                Color.alpha(c) == 0 -> Color.TRANSPARENT
                                isDigitButton -> 0xFF09090B.toInt()
                                isButton -> 0xFF131317.toInt()
                                isDarkGrayColor(c, minAlpha = 32) -> Color.argb(Color.alpha(c), 0, 0, 0)
                                else -> c
                            }
                        }.toIntArray()
                        drawable.colors = darkened
                    }
                } else {
                    val solid = drawable.color?.defaultColor
                    if (solid != null && isDarkGrayColor(solid, minAlpha = if (isButton) 8 else 140)) {
                        val nextColor = when {
                            isDigitButton -> 0xFF0A0A0C.toInt()
                            isButton -> if (Color.alpha(solid) < 40) Color.argb(Color.alpha(solid), 255, 255, 255) else 0xFF141418.toInt()
                            else -> Color.argb(Color.alpha(solid), 0, 0, 0)
                        }
                        drawable.setColor(nextColor)
                    }
                }
            }
            is LayerDrawable -> {
                for (i in 0 until drawable.numberOfLayers) {
                    darkenDrawableForAmoled(drawable.getDrawable(i), idName, isButton, isDigitButton)
                }
            }
            is DrawableWrapper -> {
                darkenDrawableForAmoled(drawable.drawable, idName, isButton, isDigitButton)
            }
        }
    }

    private fun applyAmoledRecursive(view: View) {
        val idName = viewEntryName(view)
        if (idName == "easter_egg_layout" || idName == "eq" || idName == "img_eq" || idName == "eq_frame") {
            return
        }
        val clsName = view.javaClass.simpleName.lowercase()
        val isButton = view is Button ||
            clsName.contains("couibutton") ||
            clsName.contains("framebutton") ||
            idName.startsWith("digit_") ||
            idName.startsWith("op_") ||
            idName.startsWith("fun_") ||
            idName == "clr" ||
            idName == "del" ||
            idName == "dec_point" ||
            idName == "lparen" ||
            idName == "rparen" ||
            idName == "toggle_inv" ||
            idName.startsWith("const_")
        val isDigitButton = idName.startsWith("digit_") || idName == "dec_point"
        val isStripOrFade = idName == "transformation_view"

        val childCount = (view as? ViewGroup)?.childCount ?: -1
        val bgHash = view.background?.hashCode() ?: 0
        val stateKey = (childCount.toLong() shl 32) xor (bgHash.toLong() and 0xFFFFFFFFL)
        if (view.getTag(TAG_KEY_AMOLED_COUNT) == stateKey) {
            if (view is ViewGroup) {
                for (i in 0 until view.childCount) {
                    applyAmoledRecursive(view.getChildAt(i))
                }
            }
            return
        }
        view.setTag(TAG_KEY_AMOLED_COUNT, stateKey)

        if (isStripOrFade) {
            val bg = view.background
            if (bg is GradientDrawable) {
                darkenDrawableForAmoled(bg, idName, isButton = false, isDigitButton = false)
            } else if ((bg as? ColorDrawable)?.color != Color.BLACK) {
                view.setBackgroundColor(Color.BLACK)
            }
        } else {
            darkenDrawableForAmoled(view.background, idName, isButton, isDigitButton)
        }

        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                applyAmoledRecursive(view.getChildAt(i))
            }
        }
    }

    private fun installActivityOledBlack(module: XposedModule) {
        if (!oledHookInstalled.compareAndSet(false, true)) return
        module.log(Log.INFO, TAG, "Installing OLED black theme hooks")
        runCatching {
            val setBgColor = View::class.java.getDeclaredMethod("setBackgroundColor", Int::class.javaPrimitiveType)
            module.hook(setBgColor).intercept(
                XposedInterface.Hooker { chain ->
                    if (activeOledPrefEnabled) {
                        val color = chain.args.getOrNull(0) as? Int
                        if (color != null && isDarkGrayColor(color, 180)) {
                            val args = chain.args.toTypedArray()
                            args[0] = Color.BLACK
                            return@Hooker chain.proceed(args)
                        }
                    }
                    chain.proceed()
                },
            )
        }
        runCatching {
            val onResume = Activity::class.java.getDeclaredMethod("onResume")
            module.hook(onResume).intercept(
                XposedInterface.Hooker { chain ->
                    val res = chain.proceed()
                    val activity = chain.thisObject as? Activity
                    if (activity != null && activeOledPrefEnabled) {
                        val night = (activity.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                            Configuration.UI_MODE_NIGHT_YES
                        if (night) {
                            activity.window?.setBackgroundDrawable(ColorDrawable(Color.BLACK))
                            val decor = activity.window?.decorView
                            if (decor != null) {
                                decor.setBackgroundColor(Color.BLACK)
                                applyAmoledRecursive(decor)
                                if (decor.getTag(TAG_KEY_AMOLED_LISTENER) == null) {
                                    val weakDecor = WeakReference(decor)
                                    var scheduled = false
                                    var lastPassMs = SystemClock.uptimeMillis()
                                    val passRunnable = Runnable {
                                        scheduled = false
                                        lastPassMs = SystemClock.uptimeMillis()
                                        val d = weakDecor.get() ?: return@Runnable
                                        if (activeOledPrefEnabled && d.isAttachedToWindow) {
                                            applyAmoledRecursive(d)
                                        }
                                    }
                                    decor.setTag(TAG_KEY_AMOLED_LISTENER, passRunnable)
                                    decor.viewTreeObserver?.addOnGlobalLayoutListener(
                                        ViewTreeObserver.OnGlobalLayoutListener {
                                            val d = weakDecor.get() ?: return@OnGlobalLayoutListener
                                            if (!activeOledPrefEnabled || scheduled) return@OnGlobalLayoutListener
                                            val elapsed = SystemClock.uptimeMillis() - lastPassMs
                                            val delay = if (elapsed >= 350L) 64L else (350L - elapsed)
                                            scheduled = true
                                            d.postDelayed(passRunnable, delay)
                                        },
                                    )
                                }
                            }
                            @Suppress("DEPRECATION")
                            activity.window?.statusBarColor = Color.BLACK
                            @Suppress("DEPRECATION")
                            activity.window?.navigationBarColor = Color.BLACK
                        }
                    }
                    res
                },
            )
        }
    }
}
