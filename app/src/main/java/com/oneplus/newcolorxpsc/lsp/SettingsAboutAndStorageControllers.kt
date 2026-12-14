package com.oneplus.newcolorxpsc.lsp

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.content.Context
import android.graphics.Color
import android.graphics.Outline
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.util.TypedValue
import android.view.Gravity
import android.view.Surface
import android.view.TextureView
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.RelativeLayout
import com.oneplus.newcolorxpsc.lsp.core.ReflectCache
import java.io.File
import java.lang.ref.WeakReference
import kotlin.math.roundToInt

/**
 * Runtime config snapshot for About Device ColorOS 17 card & Storage bar/pie customizations.
 */
internal data class SettingsCustomUiConfig(
    val aboutBannerEnabled: Boolean = false,
    val aboutBannerType: String = "",
    val aboutBannerMime: String = "",
    val aboutBannerVersion: String = "",
    val aboutBannerHideLogo: Boolean = false,
    val aboutBannerDimPct: Int = LspPrefs.DEFAULT_SETTINGS_ABOUT_BANNER_DIM_PCT,
    val aboutHoldEnabled: Boolean = false,
    val aboutHoldType: String = "",
    val aboutHoldMime: String = "",
    val aboutHoldVersion: String = "",
    val aboutHoldHideLogo: Boolean = false,
    val storagePieEnabled: Boolean = false,
    val storagePieCenterPct: Boolean = LspPrefs.DEFAULT_SETTINGS_STORAGE_PIE_CENTER_PCT,
    val storageTipPhotoEnabled: Boolean = false,
    val storageTipType: String = "",
    val storageTipMime: String = "",
    val storageTipVersion: String = "",
    val storageTipSizeDp: Int = LspPrefs.DEFAULT_SETTINGS_STORAGE_TIP_SIZE_DP,
)

/**
 * Attaches custom Photo / GIF / Video banner and press-and-hold easter egg layers inside
 * ColorOS 17 `AboutDeviceOtaUpdatePreference` (and can also be driven inside an in-app preview).
 */
internal object AboutDeviceCustomController {
    private const val TAG = "NewColorXPsc-AboutCard"
    private const val TAG_BANNER_LAYER = "NC_ABOUT_BANNER_LAYER"
    private const val TAG_HOLD_LAYER = "NC_ABOUT_HOLD_LAYER"

    @Volatile
    var uiConfig: SettingsCustomUiConfig = SettingsCustomUiConfig()

    private val activeHosts = mutableListOf<WeakReference<HostBinding>>()
    private val mainHandler = Handler(Looper.getMainLooper())

    private class HostBinding(
        val prefRef: WeakReference<Any>,
        val cardView: ViewGroup,
        val topBgView: View?,
        val topVideoBg: View?,
        val topMaskView: View?,
        val logoView: View?,
        val modelName: View?,
        val aiPhone: View?,
        val buildNumber: View?,
        val updateTxt: View?,
        val updateFind: View?,
        val easterEggLogo: View?,
    ) {
        var isHoldingActive: Boolean = false
        var isNativeEasterEggActive: Boolean = false
        var autoRestoreRunnable: Runnable? = null
        var completeHoldRunnable: Runnable? = null
        var activeHoldAnimator: AnimatorSet? = null
        var activeBannerVersion: String = ""
        var bannerPlayer: MediaPlayer? = null
        var bannerSurface: Surface? = null
        var bannerDataSource: AutoCloseable? = null
        var holdPlayer: MediaPlayer? = null
        var holdSurface: Surface? = null
        var holdDataSource: AutoCloseable? = null
    }

    fun refreshAll(newConfig: SettingsCustomUiConfig) {
        uiConfig = newConfig
        mainHandler.post {
            val snapshot = synchronized(activeHosts) {
                activeHosts.removeAll {
                    val b = it.get()
                    b == null || !b.cardView.isAttachedToWindow
                }
                activeHosts.mapNotNull { it.get() }
            }
            for (binding in snapshot) {
                applyBannerState(binding)
                preSyncHoldMedia(binding.cardView.context)
            }
        }
    }

    fun onBindPreference(pref: Any, holderItemView: View) {
        val topCard = resolveTopCard(pref, holderItemView) ?: return
        val binding = getOrCreateBinding(pref, topCard, holderItemView)
        applyBannerState(binding)
        preSyncHoldMedia(topCard.context)
    }

    private fun resolveTopCard(pref: Any, holderItemView: View? = null): ViewGroup? {
        (ReflectCache.getFirstFieldValue(pref, "mTopVideoCard", "mOtaUpdateCard", "mTopCard", "mCardView") as? ViewGroup)
            ?.let { return it }
        if (holderItemView != null) {
            findViewByEntryNames(holderItemView, "top_video_card", "about_device_top_card", "ota_card", "card_view")
                ?.let { if (it is ViewGroup) return it }
            findLargestHeroCardView(holderItemView)?.let { return it }
        }
        return null
    }

    private fun findLargestHeroCardView(root: View): ViewGroup? {
        if (root !is ViewGroup) return null
        val minH = (110f * root.resources.displayMetrics.density).roundToInt()
        for (i in 0 until root.childCount) {
            val child = root.getChildAt(i)
            val clsName = child.javaClass.simpleName
            if (child is ViewGroup && ("CardView" in clsName || "VideoCard" in clsName) && child.height >= minH) {
                return child
            }
            findLargestHeroCardView(child)?.let { return it }
        }
        return null
    }

    private fun findViewByEntryNames(root: View, vararg names: String): View? {
        val ctx = root.context ?: return null
        val pkg = ctx.packageName
        for (name in names) {
            val id = runCatching { ctx.resources.getIdentifier(name, "id", pkg) }.getOrDefault(0)
            if (id != 0) {
                root.findViewById<View>(id)?.let { return it }
            }
        }
        return null
    }

    private fun findBindingForPref(pref: Any): HostBinding? {
        val directCard = resolveTopCard(pref)
        return synchronized(activeHosts) {
            if (directCard != null) {
                activeHosts.firstOrNull { it.get()?.cardView === directCard }?.get()
            } else {
                activeHosts.firstOrNull { it.get()?.prefRef?.get() === pref }?.get()
            }
        }
    }

    private fun getOrCreateBinding(pref: Any, topCard: ViewGroup, holderItemView: View? = null): HostBinding {
        val existing = synchronized(activeHosts) {
            activeHosts.removeAll { it.get() == null || (it.get()?.cardView === topCard && it.get()?.prefRef?.get() !== pref) }
            activeHosts.firstOrNull { it.get()?.cardView === topCard }?.get()
        }
        return existing ?: HostBinding(
            prefRef = WeakReference(pref),
            cardView = topCard,
            topBgView = getViewField(pref, holderItemView, "mAboutDeviceTopBg", "mTopBg") ,
            topVideoBg = getViewField(pref, holderItemView, "mAboutDeviceTopVideoBg", "mTopVideoBg"),
            topMaskView = getViewField(pref, holderItemView, "mAboutDeviceVideoMask", "mVideoMask"),
            logoView = getViewField(pref, holderItemView, "mAboutDeviceLogo", "mLogoView"),
            modelName = getViewField(pref, holderItemView, "mModelName"),
            aiPhone = getViewField(pref, holderItemView, "mAiPhone"),
            buildNumber = getViewField(pref, holderItemView, "mModelBuildNumber", "mBuildNumber"),
            updateTxt = getViewField(pref, holderItemView, "mUpdateTxt"),
            updateFind = getViewField(pref, holderItemView, "mUpdateFind"),
            easterEggLogo = getViewField(pref, holderItemView, "mColorEasterEggLogo", "mEasterEggLogo"),
        ).also { created ->
            synchronized(activeHosts) { activeHosts.add(WeakReference(created)) }
        }
    }

    private fun preSyncHoldMedia(context: Context) {
        val cfg = uiConfig
        if (!cfg.aboutHoldEnabled || cfg.aboutHoldVersion.isBlank()) return
        if (SettingsMediaCache.getCachedFile(context, "about_hold", cfg.aboutHoldVersion) != null) return
        SettingsMediaCache.syncSlotAsync(
            context = context,
            slotId = "about_hold",
            expectedVersion = cfg.aboutHoldVersion,
            mime = cfg.aboutHoldMime,
        ) { }
    }

    fun isCustomHoldActive(pref: Any): Boolean =
        findBindingForPref(pref)?.isHoldingActive == true

    fun onNativeEasterEggVisibility(pref: Any, visible: Boolean) {
        val binding = findBindingForPref(pref) ?: return
        val topCard = binding.cardView
        binding.isNativeEasterEggActive = visible
        val bannerLayer = topCard.findViewWithTag<View>(TAG_BANNER_LAYER)
        val cfg = uiConfig
        if (visible) {
            bannerLayer?.animate()?.setListener(null)?.cancel()
            bannerLayer?.animate()?.alpha(0f)?.setDuration(180L)?.start()
        } else if (cfg.aboutBannerEnabled && cfg.aboutBannerVersion.isNotBlank() && !binding.isHoldingActive) {
            bannerLayer?.animate()?.setListener(null)?.cancel()
            bannerLayer?.animate()?.alpha(1f)?.setDuration(220L)?.start()
            binding.topBgView?.visibility = View.INVISIBLE
            binding.topVideoBg?.visibility = View.INVISIBLE
            binding.topMaskView?.visibility = View.GONE
            binding.logoView?.visibility = if (cfg.aboutBannerHideLogo) View.INVISIBLE else View.VISIBLE
        }
    }

    fun onPrefCleanup(pref: Any) {
        val binding = findBindingForPref(pref) ?: return
        cancelHoldLayer(binding, immediate = true)
        releaseBannerPlayer(binding)
    }

    /**
     * Called when user long-presses About Device card (`playTopVideoEasterEgg`).
     * Returns true if our custom Hold Photo/GIF/Video handled the interaction.
     */
    fun onPlayEasterEgg(pref: Any): Boolean {
        val cfg = uiConfig
        if (!cfg.aboutHoldEnabled || cfg.aboutHoldVersion.isBlank()) return false

        val existing = findBindingForPref(pref)
        val topCard = existing?.cardView ?: resolveTopCard(pref) ?: return false
        val binding = existing ?: getOrCreateBinding(pref, topCard)

        if (binding.isHoldingActive) {
            cancelHoldLayer(binding, immediate = false)
            return true
        }

        val holdLayer = ensureOverlayLayer(topCard, TAG_HOLD_LAYER)
        val cached = SettingsMediaCache.getCachedFile(topCard.context, "about_hold", cfg.aboutHoldVersion)
        if (cached != null) {
            startCustomHoldPresentation(binding, holdLayer, cached, cfg)
            return true
        }

        SettingsMediaCache.syncSlotAsync(
            context = topCard.context,
            slotId = "about_hold",
            expectedVersion = cfg.aboutHoldVersion,
            mime = cfg.aboutHoldMime,
        ) { file ->
            if (file == null || !topCard.isAttachedToWindow) {
                return@syncSlotAsync
            }
            startCustomHoldPresentation(binding, holdLayer, file, cfg)
        }
        return true
    }

    private fun applyBannerState(binding: HostBinding) {
        val cfg = uiConfig
        val card = binding.cardView
        val layer = card.findViewWithTag<FrameLayout>(TAG_BANNER_LAYER)

        if (!cfg.aboutBannerEnabled || cfg.aboutBannerVersion.isBlank()) {
            releaseBannerPlayer(binding)
            binding.activeBannerVersion = ""
            layer?.visibility = View.GONE
            if (!binding.isHoldingActive && !binding.isNativeEasterEggActive) {
                binding.topBgView?.visibility = View.VISIBLE
                binding.topVideoBg?.visibility = View.VISIBLE
                binding.logoView?.visibility = View.VISIBLE
            }
            return
        }

        val bannerLayer = ensureOverlayLayer(card, TAG_BANNER_LAYER)
        // Place bannerLayer above all native card background layers inside mTopVideoCard,
        // staying underneath holdLayer if holdLayer is currently attached.
        val holdIdx = card.findViewWithTag<View>(TAG_HOLD_LAYER)?.let { card.indexOfChild(it) } ?: -1
        val targetIdx = if (holdIdx >= 0) holdIdx else card.childCount
        if (bannerLayer.parent !== card) {
            (bannerLayer.parent as? ViewGroup)?.removeView(bannerLayer)
            card.addView(
                bannerLayer,
                targetIdx.coerceIn(0, card.childCount),
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                ),
            )
        } else if (holdIdx in 0 until card.indexOfChild(bannerLayer)) {
            card.removeView(bannerLayer)
            card.addView(
                bannerLayer,
                card.indexOfChild(card.findViewWithTag(TAG_HOLD_LAYER)).coerceIn(0, card.childCount),
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                ),
            )
        }
        bannerLayer.visibility = View.VISIBLE
        if (!binding.isHoldingActive && !binding.isNativeEasterEggActive) {
            bannerLayer.alpha = 1f
            binding.topBgView?.visibility = View.INVISIBLE
            binding.topVideoBg?.visibility = View.INVISIBLE
            binding.topMaskView?.visibility = View.GONE
            binding.logoView?.visibility = if (cfg.aboutBannerHideLogo) View.INVISIBLE else View.VISIBLE
        }

        updateDimScrim(bannerLayer, cfg.aboutBannerDimPct)

        val renderKey = "${cfg.aboutBannerVersion}:${cfg.aboutBannerType}"
        if (binding.activeBannerVersion != renderKey) {
            binding.activeBannerVersion = renderKey
            SettingsMediaCache.syncSlotAsync(
                context = card.context,
                slotId = "about_banner",
                expectedVersion = cfg.aboutBannerVersion,
                mime = cfg.aboutBannerMime,
            ) { file ->
                if (file == null || !card.isAttachedToWindow) return@syncSlotAsync
                bindMediaIntoLayer(
                    layer = bannerLayer,
                    file = file,
                    mediaType = cfg.aboutBannerType,
                    looping = true,
                    onMediaPlayerCreated = { mp, surf, ds ->
                        releaseBannerPlayer(binding)
                        binding.bannerPlayer = mp
                        binding.bannerSurface = surf
                        binding.bannerDataSource = ds
                    },
                    onVideoCompleted = null,
                    onVideoFailed = {
                        binding.activeBannerVersion = ""
                    },
                )
            }
        }
    }

    private fun startCustomHoldPresentation(
        binding: HostBinding,
        holdLayer: FrameLayout,
        file: File,
        cfg: SettingsCustomUiConfig,
    ) {
        val card = binding.cardView
        binding.autoRestoreRunnable?.let { mainHandler.removeCallbacks(it) }
        binding.completeHoldRunnable?.let { mainHandler.removeCallbacks(it) }
        binding.completeHoldRunnable = null
        binding.activeHoldAnimator?.cancel()
        binding.activeHoldAnimator = null

        holdLayer.animate().setListener(null).cancel()
        val bannerLayer = card.findViewWithTag<View>(TAG_BANNER_LAYER)
        bannerLayer?.animate()?.setListener(null)?.cancel()

        binding.isHoldingActive = true
        binding.isNativeEasterEggActive = false

        // Hide banner & card overlay UI during hold animation
        setHoldOverlayHidden(binding, hidden = true, hideEasterLogo = cfg.aboutHoldHideLogo)
        bannerLayer?.animate()?.alpha(0f)?.setDuration(220L)?.start()

        // Ensure hold layer sits at the very top inside mTopVideoCard;
        // mColorEasterEggLogo is a sibling in parent RelativeLayout above mTopVideoCard.
        if (holdLayer.parent !== card) {
            (holdLayer.parent as? ViewGroup)?.removeView(holdLayer)
            card.addView(
                holdLayer,
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                ),
            )
        } else if (card.indexOfChild(holdLayer) != card.childCount - 1) {
            holdLayer.bringToFront()
        }

        holdLayer.isClickable = true
        holdLayer.setOnClickListener {
            cancelHoldLayer(binding, immediate = false)
        }
        holdLayer.setBackgroundColor(if (cfg.aboutHoldType == "video") 0xFF060912.toInt() else Color.TRANSPARENT)
        holdLayer.visibility = View.VISIBLE
        holdLayer.alpha = 0f
        holdLayer.scaleX = 0.93f
        holdLayer.scaleY = 0.93f

        bindMediaIntoLayer(
            layer = holdLayer,
            file = file,
            mediaType = cfg.aboutHoldType,
            looping = cfg.aboutHoldType != "video",
            onMediaPlayerCreated = { mp, surf, ds ->
                releaseHoldPlayer(binding)
                binding.holdPlayer = mp
                binding.holdSurface = surf
                binding.holdDataSource = ds
            },
            onVideoCompleted = { durationMs ->
                // Hold short videos slightly so user appreciates the animation, then restore smoothly
                val remain = if (durationMs in 1..1500) 1400L else 120L
                val completeTask = Runnable {
                    if (binding.isHoldingActive && card.isAttachedToWindow) {
                        cancelHoldLayer(binding, immediate = false)
                    }
                }
                binding.completeHoldRunnable?.let { mainHandler.removeCallbacks(it) }
                binding.completeHoldRunnable = completeTask
                mainHandler.postDelayed(completeTask, remain)
            },
            onVideoFailed = {
                mainHandler.post { cancelHoldLayer(binding, immediate = false) }
            },
        )

        val alphaIn = ObjectAnimator.ofFloat(holdLayer, View.ALPHA, 0f, 1f).apply {
            duration = 260L
            interpolator = DecelerateInterpolator()
        }
        val sx = ObjectAnimator.ofFloat(holdLayer, View.SCALE_X, 0.93f, 1.02f, 1f).apply {
            duration = 460L
            interpolator = OvershootInterpolator(0.9f)
        }
        val sy = ObjectAnimator.ofFloat(holdLayer, View.SCALE_Y, 0.93f, 1.02f, 1f).apply {
            duration = 460L
            interpolator = OvershootInterpolator(0.9f)
        }
        binding.activeHoldAnimator = AnimatorSet().apply {
            playTogether(alphaIn, sx, sy)
            start()
        }

        val maxHoldMs = if (cfg.aboutHoldType == "video") 14_000L else 3_800L
        val restoreTask = Runnable { cancelHoldLayer(binding, immediate = false) }
        binding.autoRestoreRunnable = restoreTask
        mainHandler.postDelayed(restoreTask, maxHoldMs)
    }

    private fun cancelHoldLayer(binding: HostBinding, immediate: Boolean) {
        binding.autoRestoreRunnable?.let { mainHandler.removeCallbacks(it) }
        binding.autoRestoreRunnable = null
        binding.completeHoldRunnable?.let { mainHandler.removeCallbacks(it) }
        binding.completeHoldRunnable = null
        binding.activeHoldAnimator?.cancel()
        binding.activeHoldAnimator = null
        if (!binding.isHoldingActive) return
        binding.isHoldingActive = false

        val card = binding.cardView
        val holdLayer = card.findViewWithTag<FrameLayout>(TAG_HOLD_LAYER)
        val bannerLayer = card.findViewWithTag<View>(TAG_BANNER_LAYER)
        val cfg = uiConfig

        holdLayer?.animate()?.setListener(null)?.cancel()
        bannerLayer?.animate()?.setListener(null)?.cancel()

        val finishCleanup = {
            releaseHoldPlayer(binding)
            holdLayer?.setOnClickListener(null)
            holdLayer?.isClickable = false
            holdLayer?.setBackgroundColor(Color.TRANSPARENT)
            holdLayer?.visibility = View.GONE
            holdLayer?.removeAllViews()
            bannerLayer?.alpha = 1f
            setHoldOverlayHidden(binding, hidden = false, hideEasterLogo = true)
            if (cfg.aboutBannerEnabled && cfg.aboutBannerVersion.isNotBlank()) {
                binding.topBgView?.visibility = View.INVISIBLE
                binding.topVideoBg?.visibility = View.INVISIBLE
                binding.topMaskView?.visibility = View.GONE
                binding.logoView?.visibility = if (cfg.aboutBannerHideLogo) View.INVISIBLE else View.VISIBLE
            }
        }

        if (immediate || holdLayer == null || !card.isAttachedToWindow) {
            finishCleanup()
            return
        }

        bannerLayer?.animate()?.alpha(1f)?.setDuration(260L)?.start()
        holdLayer.animate()
            .alpha(0f)
            .scaleX(0.96f)
            .scaleY(0.96f)
            .setDuration(260L)
            .setListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    holdLayer.animate().setListener(null)
                    if (!binding.isHoldingActive) {
                        finishCleanup()
                    }
                }
            })
            .start()
    }

    private fun setHoldOverlayHidden(binding: HostBinding, hidden: Boolean, hideEasterLogo: Boolean) {
        val textVis = if (hidden) View.INVISIBLE else View.VISIBLE
        binding.logoView?.visibility = if (hidden || uiConfig.aboutBannerHideLogo && uiConfig.aboutBannerEnabled) {
            View.INVISIBLE
        } else {
            View.VISIBLE
        }
        binding.modelName?.visibility = textVis
        binding.aiPhone?.visibility = textVis
        binding.buildNumber?.visibility = textVis
        binding.updateTxt?.visibility = textVis
        binding.updateFind?.visibility = textVis
        binding.easterEggLogo?.visibility = if (hidden && !hideEasterLogo) View.VISIBLE else View.GONE
    }

    private fun ensureOverlayLayer(parent: ViewGroup, tag: String): FrameLayout {
        parent.findViewWithTag<FrameLayout>(tag)?.let { return it }
        return FrameLayout(parent.context).apply {
            this.tag = tag
            clipChildren = true
            clipToPadding = true
            isClickable = false
            isFocusable = false
        }
    }

    private fun updateDimScrim(layer: FrameLayout, dimPct: Int) {
        val scrimTag = "NC_DIM_SCRIM"
        var scrim = layer.findViewWithTag<View>(scrimTag)
        val alphaMax = (dimPct.coerceIn(0, 70) * 255 / 100f).roundToInt()
        if (alphaMax <= 0) {
            scrim?.visibility = View.GONE
            return
        }
        if (scrim == null) {
            scrim = View(layer.context).apply { this.tag = scrimTag }
            layer.addView(
                scrim,
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                ),
            )
        }
        scrim.visibility = View.VISIBLE
        scrim.background = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(
                Color.argb((alphaMax * 0.55f).roundToInt(), 0, 0, 0),
                Color.argb((alphaMax * 0.12f).roundToInt(), 0, 0, 0),
                Color.argb(alphaMax, 0, 0, 0),
            ),
        )
    }

    private fun bindMediaIntoLayer(
        layer: FrameLayout,
        file: File,
        mediaType: String,
        looping: Boolean,
        onMediaPlayerCreated: (MediaPlayer, Surface, AutoCloseable?) -> Unit,
        onVideoCompleted: ((Int) -> Unit)?,
        onVideoFailed: (() -> Unit)?,
    ) {
        val scrim = layer.findViewWithTag<View>("NC_DIM_SCRIM")
        layer.removeAllViews()

        if (mediaType == "video") {
            val textureView = TextureView(layer.context)
            textureView.surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                private var videoW = 0
                private var videoH = 0
                private var localPlayer: MediaPlayer? = null
                private var localSurface: Surface? = null
                private var localDataSource: AutoCloseable? = null
                private var destroyed = false

                private fun updateCrop(viewW: Int, viewH: Int) {
                    if (videoW > 0 && videoH > 0 && viewW > 0 && viewH > 0) {
                        textureView.setTransform(
                            SettingsMediaCache.computeCenterCropMatrix(viewW, viewH, videoW, videoH),
                        )
                    }
                }

                override fun onSurfaceTextureAvailable(st: android.graphics.SurfaceTexture, w: Int, h: Int) {
                    destroyed = false
                    var mp: MediaPlayer? = null
                    var surface: Surface? = null
                    var dataSource: AutoCloseable? = null
                    runCatching {
                        val createdSurface = Surface(st).also { surface = it }
                        val createdMp = MediaPlayer().apply {
                            mp = this
                            dataSource = SettingsMediaCache.setMediaDataSource(this, file)
                            setSurface(createdSurface)
                            setVolume(0f, 0f)
                            isLooping = looping
                            setOnVideoSizeChangedListener { _, vw, vh ->
                                videoW = vw
                                videoH = vh
                                updateCrop(textureView.width, textureView.height)
                            }
                            setOnPreparedListener { player ->
                                if (destroyed) return@setOnPreparedListener
                                videoW = player.videoWidth
                                videoH = player.videoHeight
                                updateCrop(textureView.width, textureView.height)
                                player.start()
                            }
                            setOnCompletionListener { player ->
                                if (!looping) {
                                    onVideoCompleted?.invoke(runCatching { player.duration }.getOrDefault(0))
                                }
                            }
                            setOnErrorListener { _, what, extra ->
                                Log.w(TAG, "Video MediaPlayer error ($what/$extra) for ${file.name}")
                                releasePlayerQuietly(localPlayer, localSurface, localDataSource)
                                localPlayer = null
                                localSurface = null
                                localDataSource = null
                                onVideoFailed?.invoke()
                                true
                            }
                            prepareAsync()
                        }
                        localPlayer = createdMp
                        localSurface = createdSurface
                        localDataSource = dataSource
                        onMediaPlayerCreated(createdMp, createdSurface, dataSource)
                    }.onFailure { err ->
                        Log.w(TAG, "Failed to bind custom video: ${err.message}")
                        releasePlayerQuietly(mp, surface, dataSource)
                        onVideoFailed?.invoke()
                    }
                }

                override fun onSurfaceTextureSizeChanged(st: android.graphics.SurfaceTexture, w: Int, h: Int) {
                    updateCrop(w, h)
                }

                override fun onSurfaceTextureUpdated(st: android.graphics.SurfaceTexture) = Unit

                override fun onSurfaceTextureDestroyed(st: android.graphics.SurfaceTexture): Boolean {
                    destroyed = true
                    releasePlayerQuietly(localPlayer, localSurface, localDataSource)
                    localPlayer = null
                    localSurface = null
                    localDataSource = null
                    return true
                }
            }
            layer.addView(
                textureView,
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                ),
            )
        } else {
            val drawable: Drawable? = SettingsMediaCache.decodeDrawable(file, maxSizePx = 1280)
            if (drawable != null) {
                val imageView = ImageView(layer.context).apply {
                    scaleType = ImageView.ScaleType.CENTER_CROP
                    setImageDrawable(drawable)
                }
                layer.addView(
                    imageView,
                    FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    ),
                )
            }
        }

        if (scrim != null) {
            (scrim.parent as? ViewGroup)?.removeView(scrim)
            layer.addView(
                scrim,
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                ),
            )
        }
    }

    private fun releaseBannerPlayer(binding: HostBinding) {
        releasePlayerQuietly(binding.bannerPlayer, binding.bannerSurface, binding.bannerDataSource)
        binding.bannerPlayer = null
        binding.bannerSurface = null
        binding.bannerDataSource = null
    }

    private fun releaseHoldPlayer(binding: HostBinding) {
        releasePlayerQuietly(binding.holdPlayer, binding.holdSurface, binding.holdDataSource)
        binding.holdPlayer = null
        binding.holdSurface = null
        binding.holdDataSource = null
    }

    private fun releasePlayerQuietly(mp: MediaPlayer?, surface: Surface?, dataSource: AutoCloseable? = null) {
        runCatching { mp?.stop() }
        runCatching { mp?.reset() }
        runCatching { mp?.release() }
        runCatching { dataSource?.close() }
        runCatching { surface?.release() }
    }

    private fun getViewField(target: Any, holderItemView: View?, vararg names: String): View? {
        (ReflectCache.getFirstFieldValue(target, *names) as? View)?.let { return it }
        if (holderItemView != null) {
            for (fieldName in names) {
                val snake = fieldName.removePrefix("m").replace(Regex("([a-z])([A-Z])"), "$1_$2").lowercase()
                findViewByEntryNames(holderItemView, snake)?.let { return it }
            }
        }
        return null
    }
}

/**
 * Handles replacing `ColorfulRatioBar` with a sleek animated Donut Pie Chart OR attaching
 * a custom rounded Photo / GIF badge tracking the tip of the standard linear bar inside both:
 * - About Device storage tile (`DeviceInfoSquarePreference`)
 * - Storage Dashboard top header (`VolumeUsagePreference`)
 */
internal object StorageUiCustomController {
    private const val TAG_PIE_VIEW = "NC_STORAGE_PIE_CHART"
    private const val TAG_TIP_BADGE = "NC_STORAGE_TIP_BADGE"
    private const val TAG_ORIG_HEIGHT = 0x5E770101
    private const val TAG_ORIG_RADIUS = 0x5E770102

    @Volatile
    var uiConfig: SettingsCustomUiConfig = SettingsCustomUiConfig()

    private val activeBars = mutableListOf<WeakReference<BarBinding>>()
    private val mainHandler = Handler(Looper.getMainLooper())

    private var cachedTipDrawableVersion: String = ""
    private var cachedTipDrawable: Drawable? = null

    private class BarBinding(
        val ratioBar: View,
        val compactSquareMode: Boolean,
        val cardWrapper: ViewGroup?,
        val relativeWrapper: ViewGroup?,
    )

    fun refreshAll(newConfig: SettingsCustomUiConfig) {
        val oldTipVer = uiConfig.storageTipVersion
        uiConfig = newConfig
        if (oldTipVer != newConfig.storageTipVersion || !newConfig.storageTipPhotoEnabled) {
            cachedTipDrawable = null
            cachedTipDrawableVersion = ""
        }
        mainHandler.post {
            val snapshot = synchronized(activeBars) {
                activeBars.removeAll {
                    val b = it.get()
                    b == null || !b.ratioBar.isAttachedToWindow
                }
                activeBars.mapNotNull { it.get() }
            }
            for (b in snapshot) {
                applyStorageCustomization(b, animatePie = false)
            }
        }
    }

    fun onBindRatioBarHolder(ratioBar: View, compactSquareMode: Boolean) {
        val relative = ratioBar.parent as? ViewGroup
        val card = relative?.parent as? ViewGroup
        val binding = synchronized(activeBars) {
            activeBars.removeAll {
                val existing = it.get()
                existing == null ||
                    (!existing.ratioBar.isAttachedToWindow && existing.ratioBar !== ratioBar)
            }
            activeBars.firstOrNull { it.get()?.ratioBar === ratioBar }?.get()
                ?: BarBinding(ratioBar, compactSquareMode, card, relative).also {
                    activeBars.add(WeakReference(it))
                }
        }
        applyStorageCustomization(binding, animatePie = true)
    }

    fun onShowRatioInfo(ratioBar: View) {
        val existing = synchronized(activeBars) {
            activeBars.firstOrNull { it.get()?.ratioBar === ratioBar }?.get()
        }
        if (existing != null) {
            applyStorageCustomization(existing, animatePie = true)
            return
        }
        // Fallback detection if showRatioInfo fires before onBindViewHolder
        val parentCard = (ratioBar.parent as? ViewGroup)?.parent as? ViewGroup
        val origH = parentCard?.layoutParams?.height ?: 0
        val density = ratioBar.resources.displayMetrics.density
        val compact = origH in 1..(24f * density).roundToInt()
        onBindRatioBarHolder(ratioBar, compactSquareMode = compact)
    }

    fun onRatioBarDraw(ratioBar: View) {
        val cfg = uiConfig
        if (cfg.storagePieEnabled || !cfg.storageTipPhotoEnabled) return
        val binding = synchronized(activeBars) {
            activeBars.firstOrNull { it.get()?.ratioBar === ratioBar }?.get()
        } ?: return
        val badge = binding.relativeWrapper?.findViewWithTag<View>(TAG_TIP_BADGE) ?: return
        positionTipBadge(binding.ratioBar, badge)
    }

    private fun applyStorageCustomization(binding: BarBinding, animatePie: Boolean) {
        val cfg = uiConfig
        val bar = binding.ratioBar
        val card = binding.cardWrapper ?: return
        val container = binding.relativeWrapper ?: return
        val density = bar.resources.displayMetrics.density

        // Record original wrapper height & corner radius once
        if (card.getTag(TAG_ORIG_HEIGHT) == null && card.layoutParams != null) {
            card.setTag(TAG_ORIG_HEIGHT, card.layoutParams.height)
            val origRadius = (ReflectCache.invokeNoArg(card, "getRadius") as? Float) ?: (10f * density)
            card.setTag(TAG_ORIG_RADIUS, origRadius)
        }
        val origHeight = (card.getTag(TAG_ORIG_HEIGHT) as? Int) ?: ViewGroup.LayoutParams.WRAP_CONTENT
        val origRadius = (card.getTag(TAG_ORIG_RADIUS) as? Float) ?: (10f * density)

        val pieView = container.findViewWithTag<SettingsStoragePieChartView>(TAG_PIE_VIEW)
        val badgeView = container.findViewWithTag<ImageView>(TAG_TIP_BADGE)

        if (cfg.storagePieEnabled) {
            badgeView?.visibility = View.GONE
            // Keep bar INVISIBLE (never GONE) so ColorfulRatioBar finishes onLayout() and triggers VolumeUsagePreference.updateUiInternal()
            bar.visibility = View.INVISIBLE
            bar.alpha = 0f

            val targetCardHeight = if (binding.compactSquareMode) {
                (86f * density).roundToInt()
            } else {
                (150f * density).roundToInt()
            }
            updateCardHeightAndClips(card, targetCardHeight, cornerRadius = 0f, clipOutline = false)
            container.clipChildren = false
            container.clipToPadding = false

            val chart = pieView ?: SettingsStoragePieChartView(bar.context, binding.compactSquareMode).apply {
                tag = TAG_PIE_VIEW
                container.addView(
                    this,
                    RelativeLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    ),
                )
            }
            chart.visibility = View.VISIBLE
            val segments = extractSegments(bar)
            chart.setData(segments, showPercent = cfg.storagePieCenterPct, animate = animatePie)
            return
        }

        // Standard bar mode (either plain stock bar OR stock bar + photo badge at the tip)
        pieView?.visibility = View.GONE
        bar.visibility = View.VISIBLE
        bar.alpha = 1f

        if (cfg.storageTipPhotoEnabled && cfg.storageTipVersion.isNotBlank()) {
            val badgePx = (cfg.storageTipSizeDp.coerceIn(22, 44) * density).roundToInt()
            val barH = if (binding.compactSquareMode) (10f * density).roundToInt() else (34f * density).roundToInt()
            val wrapperH = maxOf(origHeight, badgePx + (6f * density).roundToInt())

            updateCardHeightAndClips(card, wrapperH, cornerRadius = 0f, clipOutline = false)
            card.clipChildren = false
            card.clipToPadding = false
            container.clipChildren = false
            container.clipToPadding = false

            (bar.layoutParams as? RelativeLayout.LayoutParams)?.apply {
                height = barH
                addRule(RelativeLayout.CENTER_VERTICAL, RelativeLayout.TRUE)
                bar.layoutParams = this
            }

            val badge = badgeView ?: ImageView(bar.context).apply {
                tag = TAG_TIP_BADGE
                scaleType = ImageView.ScaleType.CENTER_CROP
                elevation = 4f * density
                val strokeColor = if (SettingsVibeEngine.isDarkUi(context)) 0xFFE8EEF8.toInt() else 0xFFFFFFFF.toInt()
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(0xFF1F242D.toInt())
                    setStroke((2f * density).roundToInt(), strokeColor)
                }
                val pad = (2f * density).roundToInt()
                setPadding(pad, pad, pad, pad)
                clipToOutline = true
                outlineProvider = object : ViewOutlineProvider() {
                    override fun getOutline(v: View, outline: Outline) {
                        outline.setOval(0, 0, v.width, v.height)
                    }
                }
                container.addView(
                    this,
                    RelativeLayout.LayoutParams(badgePx, badgePx).apply {
                        addRule(RelativeLayout.CENTER_VERTICAL, RelativeLayout.TRUE)
                    },
                )
            }

            badge.layoutParams = (badge.layoutParams as RelativeLayout.LayoutParams).apply {
                width = badgePx
                height = badgePx
                addRule(RelativeLayout.CENTER_VERTICAL, RelativeLayout.TRUE)
            }
            badge.visibility = View.VISIBLE
            bindTipBadgeDrawable(badge, cfg)
            positionTipBadge(bar, badge)
        } else {
            badgeView?.visibility = View.GONE
            updateCardHeightAndClips(card, origHeight, cornerRadius = origRadius, clipOutline = true)
            (bar.layoutParams as? RelativeLayout.LayoutParams)?.apply {
                height = ViewGroup.LayoutParams.MATCH_PARENT
                bar.layoutParams = this
            }
        }
    }

    private fun updateCardHeightAndClips(
        card: ViewGroup,
        heightPx: Int,
        cornerRadius: Float,
        clipOutline: Boolean,
    ) {
        val lp = card.layoutParams
        if (lp != null && lp.height != heightPx) {
            lp.height = heightPx
            card.layoutParams = lp
        }
        runCatching {
            ReflectCache.findMethod(card.javaClass, "setRadius", Float::class.javaPrimitiveType!!)
                ?.invoke(card, cornerRadius)
        }
        runCatching { card.clipToOutline = clipOutline }
    }

    private fun bindTipBadgeDrawable(badge: ImageView, cfg: SettingsCustomUiConfig) {
        val cached = cachedTipDrawable
        if (cached != null && cachedTipDrawableVersion == cfg.storageTipVersion) {
            badge.setImageDrawable(cached)
            return
        }
        SettingsMediaCache.syncSlotAsync(
            context = badge.context,
            slotId = "storage_tip",
            expectedVersion = cfg.storageTipVersion,
            mime = cfg.storageTipMime,
        ) { file ->
            if (file == null || !badge.isAttachedToWindow) return@syncSlotAsync
            val drawable = SettingsMediaCache.decodeDrawable(file, maxSizePx = 256) ?: return@syncSlotAsync
            cachedTipDrawable = drawable
            cachedTipDrawableVersion = cfg.storageTipVersion
            badge.setImageDrawable(drawable)
            if (drawable is AnimatedImageDrawable) drawable.start()
        }
    }

    private fun positionTipBadge(bar: View, badge: View) {
        val barW = bar.width
        val badgeW = badge.layoutParams?.width ?: badge.width
        if (barW <= 0 || badgeW <= 0) {
            bar.post { if (bar.width > 0) positionTipBadge(bar, badge) }
            return
        }
        val totalRatioW = (ReflectCache.getFirstFieldValue(bar, "mTotalRatioWidth", "mTotalWidth", "totalRatioWidth") as? Int) ?: 0
        val ratioStart = (ReflectCache.getFirstFieldValue(bar, "mRatioStart", "mStart", "ratioStart") as? Int) ?: 0
        val isRtl = bar.layoutDirection == View.LAYOUT_DIRECTION_RTL
        val tipX = if (isRtl) {
            (ratioStart - totalRatioW - badgeW * 0.5f).coerceIn(0f, (barW - badgeW).toFloat())
        } else {
            (ratioStart + totalRatioW - badgeW * 0.5f).coerceIn(0f, (barW - badgeW).toFloat())
        }
        badge.translationX = tipX
    }

    @Suppress("UNCHECKED_CAST")
    private fun extractSegments(ratioBar: View): List<SettingsVibeEngine.RatioSegment> {
        val list = (ReflectCache.getFirstFieldValue(ratioBar, "mRatioInfos", "mInfos", "mRatioList", "mDataList") as? List<Any>).orEmpty()
        return list.mapNotNull { info ->
            runCatching {
                val category = (ReflectCache.getFirstFieldValue(info, "category", "mCategory", "type") as? Int) ?: return@runCatching null
                val color = (ReflectCache.getFirstFieldValue(info, "color", "mColor") as? Int) ?: return@runCatching null
                val ratioNum = ReflectCache.getFirstFieldValue(info, "ratio", "mRatio") as? Number ?: return@runCatching null
                SettingsVibeEngine.RatioSegment(category = category, color = color, ratio = ratioNum.toDouble())
            }.getOrNull()
        }
    }
}
