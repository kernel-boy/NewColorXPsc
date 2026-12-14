package com.oneplus.newcolorxpsc.lsp

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Outline
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.SurfaceTexture
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.Gravity
import android.view.Surface
import android.view.TextureView
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.widget.FrameLayout
import android.widget.ImageView
import com.oneplus.newcolorxpsc.lsp.core.MediaSupport
import java.io.File
import java.lang.ref.WeakReference
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Renders custom user-attached Photos, Animated GIFs/WebPs, and looping Muted Videos
 * directly inside ColorOS 17 AOD (both AodRootLayout & Panoramic AOD) with real-time
 * Monochrome B&W AOD styling, OLED contrast/vignette, corner rounding, and minute-by-minute
 * burn-in pixel shift.
 */
internal object AodCustomMediaOverlay {
    private const val TAG = "NewColorXPsc-AodMedia"
    private const val LAYER_TAG = "NC_AOD_MEDIA_LAYER"
    private const val CACHE_SUBDIR = "nc_aod_media"
    private const val SLOT_KEY = "aod"

    @Volatile var enabled: Boolean = false
    @Volatile var mediaType: String = ""
    @Volatile var mediaMime: String = ""
    @Volatile var mediaVersion: String = ""
    @Volatile var monochromeBw: Boolean = LspPrefs.DEFAULT_AOD_MEDIA_LAYER_BW
    @Volatile var contrastPct: Int = LspPrefs.DEFAULT_AOD_MEDIA_LAYER_CONTRAST_PCT
    @Volatile var posXPct: Int = LspPrefs.DEFAULT_AOD_MEDIA_LAYER_POS_X_PCT
    @Volatile var posYPct: Int = LspPrefs.DEFAULT_AOD_MEDIA_LAYER_POS_Y_PCT
    @Volatile var scalePct: Int = LspPrefs.DEFAULT_AOD_MEDIA_LAYER_SCALE_PCT
    @Volatile var opacityPct: Int = LspPrefs.DEFAULT_AOD_MEDIA_LAYER_OPACITY_PCT
    @Volatile var cornerDp: Int = LspPrefs.DEFAULT_AOD_MEDIA_LAYER_CORNER_DP
    @Volatile var vignetteEnabled: Boolean = LspPrefs.DEFAULT_AOD_MEDIA_LAYER_VIGNETTE
    @Volatile var behindClock: Boolean = LspPrefs.DEFAULT_AOD_MEDIA_LAYER_BEHIND_CLOCK

    private val mainHandler = Handler(Looper.getMainLooper())

    private var classicLayerRef: WeakReference<CustomAodLayerView>? = null
    private var panoramicLayerRef: WeakReference<CustomAodLayerView>? = null
    private var activeSysUiContext: Context? = null

    private var burnInStepIndex: Int = 0
    private val burnInOffsetsDp = intArrayOf(0, 3, 5, 3, 0, -3, -5, -3)

    fun refreshConfig(prefs: SharedPreferences) {
        val prevVer = mediaVersion
        enabled = runCatching {
            prefs.getBoolean(LspPrefs.KEY_AOD_MEDIA_LAYER_ENABLED, false)
        }.getOrDefault(false)
        mediaType = runCatching {
            prefs.getString(LspPrefs.KEY_AOD_MEDIA_LAYER_TYPE, "").orEmpty()
        }.getOrDefault("")
        mediaMime = runCatching {
            prefs.getString(LspPrefs.KEY_AOD_MEDIA_LAYER_MIME, "").orEmpty()
        }.getOrDefault("")
        mediaVersion = runCatching {
            prefs.getString(LspPrefs.KEY_AOD_MEDIA_LAYER_VERSION, "").orEmpty()
        }.getOrDefault("")
        monochromeBw = runCatching {
            prefs.getBoolean(LspPrefs.KEY_AOD_MEDIA_LAYER_BW, LspPrefs.DEFAULT_AOD_MEDIA_LAYER_BW)
        }.getOrDefault(LspPrefs.DEFAULT_AOD_MEDIA_LAYER_BW)
        contrastPct = runCatching {
            prefs.getInt(
                LspPrefs.KEY_AOD_MEDIA_LAYER_CONTRAST_PCT,
                LspPrefs.DEFAULT_AOD_MEDIA_LAYER_CONTRAST_PCT,
            )
        }.getOrDefault(LspPrefs.DEFAULT_AOD_MEDIA_LAYER_CONTRAST_PCT).coerceIn(50, 200)
        posXPct = runCatching {
            prefs.getInt(
                LspPrefs.KEY_AOD_MEDIA_LAYER_POS_X_PCT,
                LspPrefs.DEFAULT_AOD_MEDIA_LAYER_POS_X_PCT,
            )
        }.getOrDefault(LspPrefs.DEFAULT_AOD_MEDIA_LAYER_POS_X_PCT).coerceIn(-45, 45)
        posYPct = runCatching {
            prefs.getInt(
                LspPrefs.KEY_AOD_MEDIA_LAYER_POS_Y_PCT,
                LspPrefs.DEFAULT_AOD_MEDIA_LAYER_POS_Y_PCT,
            )
        }.getOrDefault(LspPrefs.DEFAULT_AOD_MEDIA_LAYER_POS_Y_PCT).coerceIn(-45, 45)
        scalePct = runCatching {
            prefs.getInt(
                LspPrefs.KEY_AOD_MEDIA_LAYER_SCALE_PCT,
                LspPrefs.DEFAULT_AOD_MEDIA_LAYER_SCALE_PCT,
            )
        }.getOrDefault(LspPrefs.DEFAULT_AOD_MEDIA_LAYER_SCALE_PCT).coerceIn(20, 100)
        opacityPct = runCatching {
            prefs.getInt(
                LspPrefs.KEY_AOD_MEDIA_LAYER_OPACITY_PCT,
                LspPrefs.DEFAULT_AOD_MEDIA_LAYER_OPACITY_PCT,
            )
        }.getOrDefault(LspPrefs.DEFAULT_AOD_MEDIA_LAYER_OPACITY_PCT).coerceIn(15, 100)
        cornerDp = runCatching {
            prefs.getInt(
                LspPrefs.KEY_AOD_MEDIA_LAYER_CORNER_DP,
                LspPrefs.DEFAULT_AOD_MEDIA_LAYER_CORNER_DP,
            )
        }.getOrDefault(LspPrefs.DEFAULT_AOD_MEDIA_LAYER_CORNER_DP).coerceIn(0, 180)
        vignetteEnabled = runCatching {
            prefs.getBoolean(
                LspPrefs.KEY_AOD_MEDIA_LAYER_VIGNETTE,
                LspPrefs.DEFAULT_AOD_MEDIA_LAYER_VIGNETTE,
            )
        }.getOrDefault(LspPrefs.DEFAULT_AOD_MEDIA_LAYER_VIGNETTE)
        behindClock = runCatching {
            prefs.getBoolean(
                LspPrefs.KEY_AOD_MEDIA_LAYER_BEHIND_CLOCK,
                LspPrefs.DEFAULT_AOD_MEDIA_LAYER_BEHIND_CLOCK,
            )
        }.getOrDefault(LspPrefs.DEFAULT_AOD_MEDIA_LAYER_BEHIND_CLOCK)

        val ctx = activeSysUiContext
        if (ctx != null && enabled && mediaVersion.isNotBlank() &&
            (mediaVersion != prevVer || MediaSupport.getCachedSlotFile(ctx, CACHE_SUBDIR, SLOT_KEY, mediaVersion) == null)
        ) {
            syncMediaFromProviderAsync(ctx)
        }
        mainHandler.post {
            if (!enabled) {
                classicLayerRef?.get()?.releaseMediaResources()
                panoramicLayerRef?.get()?.releaseMediaResources()
            } else {
                classicLayerRef?.get()?.applyConfigOnly()
                panoramicLayerRef?.get()?.applyConfigOnly()
            }
        }
    }

    fun attachClassicLayer(rootLayout: ViewGroup, clockView: View?) {
        activeSysUiContext = rootLayout.context.applicationContext
        if (!enabled) {
            classicLayerRef?.get()?.releaseMediaResources()
            return
        }
        val layer = ensureLayer(rootLayout, isClassic = true, anchorView = clockView)
        classicLayerRef = WeakReference(layer)
        if (mediaVersion.isNotBlank()) {
            syncMediaFromProviderAsync(rootLayout.context.applicationContext)
        }
        layer.applyConfigOnly()
    }

    fun attachPanoramicLayer(shadeWindowView: ViewGroup) {
        activeSysUiContext = shadeWindowView.context.applicationContext
        if (!enabled) {
            panoramicLayerRef?.get()?.releaseMediaResources()
            return
        }
        val layer = ensureLayer(shadeWindowView, isClassic = false, anchorView = null)
        panoramicLayerRef = WeakReference(layer)
        if (mediaVersion.isNotBlank()) {
            syncMediaFromProviderAsync(shadeWindowView.context.applicationContext)
        }
        layer.applyConfigOnly()
    }

    private fun runOnMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            mainHandler.post(block)
        }
    }

    fun onAodShow(isPanoramic: Boolean) {
        if (!enabled) {
            if (classicLayerRef?.get() != null || panoramicLayerRef?.get() != null) {
                runOnMain {
                    classicLayerRef?.get()?.releaseMediaResources()
                    panoramicLayerRef?.get()?.releaseMediaResources()
                }
            }
            return
        }
        runOnMain {
            val ctx = activeSysUiContext
            if (ctx != null && enabled && mediaVersion.isNotBlank()) {
                syncMediaFromProviderAsync(ctx)
            }
            Log.i(
                TAG,
                "onAodShow(panoramic=$isPanoramic, enabled=$enabled, type=$mediaType, ver=$mediaVersion, hasClassic=${classicLayerRef?.get() != null})",
            )
            if (isPanoramic) {
                classicLayerRef?.get()?.hideMedia()
                panoramicLayerRef?.get()?.showMedia()
            } else {
                panoramicLayerRef?.get()?.hideMedia()
                classicLayerRef?.get()?.showMedia()
            }
        }
    }

    fun onAodHide() {
        if (classicLayerRef?.get() == null && panoramicLayerRef?.get() == null) return
        runOnMain {
            classicLayerRef?.get()?.hideMedia()
            panoramicLayerRef?.get()?.hideMedia()
        }
    }

    fun onBurnInTick() {
        if (!enabled) return
        burnInStepIndex = (burnInStepIndex + 1) % burnInOffsetsDp.size
        if (classicLayerRef?.get() == null && panoramicLayerRef?.get() == null) return
        mainHandler.post {
            classicLayerRef?.get()?.applyBurnInOffset()
            panoramicLayerRef?.get()?.applyBurnInOffset()
        }
    }

    private fun ensureLayer(parent: ViewGroup, isClassic: Boolean, anchorView: View?): CustomAodLayerView {
        val existing = parent.findViewWithTag<CustomAodLayerView>(LAYER_TAG)
        val layer = existing ?: CustomAodLayerView(parent.context).apply {
            tag = LAYER_TAG
            visibility = View.GONE
            isClickable = false
            isFocusable = false
        }
        val desiredIndex = if (isClassic) {
            if (behindClock) 0 else parent.childCount
        } else {
            // In NotificationShadeWindowView, sit above wallpaper/scrim (~index 1) and behind keyguard clock/shade
            if (behindClock) min(1, parent.childCount) else parent.childCount
        }
        if (layer.parent !== parent) {
            (layer.parent as? ViewGroup)?.removeView(layer)
            parent.addView(
                layer,
                desiredIndex.coerceIn(0, parent.childCount),
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                ),
            )
        } else if (isClassic && anchorView != null) {
            val layerIdx = parent.indexOfChild(layer)
            val clockIdx = parent.indexOfChild(anchorView)
            if (behindClock && clockIdx >= 0 && layerIdx > clockIdx) {
                parent.removeView(layer)
                parent.addView(layer, 0)
            } else if (!behindClock && clockIdx >= 0 && layerIdx < clockIdx) {
                parent.removeView(layer)
                parent.addView(layer, parent.childCount)
            }
        }
        return layer
    }

    private fun cachedMediaFile(context: Context): File? =
        MediaSupport.getCachedSlotFile(context, CACHE_SUBDIR, SLOT_KEY, mediaVersion)

    private fun syncMediaFromProviderAsync(context: Context) {
        val targetVer = mediaVersion
        if (targetVer.isBlank()) return
        val mimeHint = mediaMime.ifBlank {
            when (mediaType) {
                "gif" -> "image/gif"
                "video" -> "video/mp4"
                else -> "image/jpeg"
            }
        }
        MediaSupport.syncProviderSlotAsync(
            context = context,
            providerPath = "current",
            cacheSubDir = CACHE_SUBDIR,
            slotKey = SLOT_KEY,
            expectedVersion = targetVer,
            mime = mimeHint,
        ) { file ->
            if (file != null) {
                classicLayerRef?.get()?.reloadMediaIfShown()
                panoramicLayerRef?.get()?.reloadMediaIfShown()
            }
        }
    }

    internal fun buildColorFilter(bw: Boolean, contrastPct: Int): ColorMatrixColorFilter? {
        if (!bw && contrastPct == 100) return null
        val matrix = ColorMatrix()
        if (bw) {
            matrix.setSaturation(0f)
        }
        val c = contrastPct / 100f
        if (bw || contrastPct != 100) {
            // Subtle black-level shift in B&W blends shadows cleanly into OLED #000000
            val blackLift = if (bw) -10f else 0f
            val translate = (-0.5f * c + 0.5f) * 255f + blackLift
            val contrastMatrix = ColorMatrix(
                floatArrayOf(
                    c, 0f, 0f, 0f, translate,
                    0f, c, 0f, 0f, translate,
                    0f, 0f, c, 0f, translate,
                    0f, 0f, 0f, 1f, 0f,
                ),
            )
            matrix.postConcat(contrastMatrix)
        }
        return ColorMatrixColorFilter(matrix)
    }

    private class CustomAodLayerView(context: Context) : FrameLayout(context) {
        private val mediaCard = FrameLayout(context)
        private val imageView = ImageView(context).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            visibility = GONE
        }
        private val textureView = TextureView(context).apply {
            visibility = GONE
        }
        private val vignetteOverlay = View(context).apply {
            isClickable = false
            isFocusable = false
        }

        private var loadedVersion: String = ""
        private var loadedType: String = ""
        private var animatedDrawable: AnimatedImageDrawable? = null
        private var mediaPlayer: MediaPlayer? = null
        private var mediaSurface: Surface? = null
        private var mediaDataSource: AutoCloseable? = null
        private var currentVideoFile: File? = null
        private var lastVignetteWidth: Int = -1
        private var mediaAspectRatio: Float = 1f
        private var videoWidth: Int = 0
        private var videoHeight: Int = 0
        private var isShowingMedia: Boolean = false
        private val videoPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        init {
            clipChildren = false
            clipToPadding = false
            mediaCard.clipToOutline = true
            mediaCard.outlineProvider = object : ViewOutlineProvider() {
                override fun getOutline(view: View, outline: Outline) {
                    val density = view.resources.displayMetrics.density
                    val r = cornerDp * density
                    val maxR = min(view.width, view.height) / 2f
                    outline.setRoundRect(0, 0, view.width, view.height, min(r, maxR))
                }
            }
            mediaCard.addView(
                imageView,
                LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT),
            )
            mediaCard.addView(
                textureView,
                LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT),
            )
            mediaCard.addView(
                vignetteOverlay,
                LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT),
            )
            addView(
                mediaCard,
                LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER),
            )

            textureView.surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                override fun onSurfaceTextureAvailable(st: SurfaceTexture, width: Int, height: Int) {
                    mediaSurface?.release()
                    mediaSurface = Surface(st)
                    if (isShowingMedia && loadedType == "video") {
                        startVideoPlayback()
                    }
                }

                override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, width: Int, height: Int) {
                    applyVideoCenterCropTransform(width, height)
                }

                override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                    stopVideoPlayback()
                    mediaSurface?.release()
                    mediaSurface = null
                    return true
                }

                override fun onSurfaceTextureUpdated(st: SurfaceTexture) = Unit
            }
        }

        fun showMedia() {
            if (!enabled || mediaType.isBlank() || mediaVersion.isBlank()) {
                hideMedia()
                return
            }
            isShowingMedia = true
            visibility = VISIBLE
            ensureLoaded()
            applyConfigOnly()
            startActivePlayback()
        }

        fun hideMedia() {
            isShowingMedia = false
            stopActivePlayback()
            visibility = GONE
        }

        fun reloadMediaIfShown() {
            loadedVersion = ""
            if (isShowingMedia) {
                showMedia()
            }
        }

        fun releaseMediaResources() {
            hideMedia()
            loadedVersion = ""
            loadedType = ""
            currentVideoFile = null
            animatedDrawable = null
            imageView.setImageDrawable(null)
            imageView.visibility = GONE
            textureView.visibility = GONE
        }

        fun applyConfigOnly() {
            if (!enabled) {
                releaseMediaResources()
                return
            }
            val filter = buildColorFilter(monochromeBw, contrastPct)
            mediaCard.alpha = (opacityPct / 100f).coerceIn(0.15f, 1f)
            imageView.colorFilter = filter
            animatedDrawable?.colorFilter = filter
            videoPaint.colorFilter = filter
            if (textureView.visibility == VISIBLE) {
                textureView.setLayerType(LAYER_TYPE_HARDWARE, videoPaint)
                textureView.setLayerPaint(videoPaint)
            }
            if (vignetteEnabled) {
                vignetteOverlay.visibility = VISIBLE
            } else {
                vignetteOverlay.visibility = GONE
            }
            updateCardBounds()
            mediaCard.invalidateOutline()
            applyBurnInOffset()
        }

        fun applyBurnInOffset() {
            val dm = resources.displayMetrics
            val hostW = if (width > 0) width.toFloat() else dm.widthPixels.toFloat()
            val hostH = if (height > 0) height.toFloat() else dm.heightPixels.toFloat()
            val driftPx = burnInOffsetsDp[burnInStepIndex] * dm.density
            val baseX = hostW * (posXPct / 100f)
            val baseY = hostH * (posYPct / 100f)
            mediaCard.translationX = baseX + driftPx
            mediaCard.translationY = baseY + driftPx * 0.6f
        }

        private fun updateVignetteDrawable(cardW: Int) {
            val safeW = cardW.coerceAtLeast(120)
            if (lastVignetteWidth == safeW && vignetteOverlay.background != null) return
            lastVignetteWidth = safeW
            val grad = GradientDrawable().apply {
                gradientType = GradientDrawable.RADIAL_GRADIENT
                gradientRadius = safeW * 0.72f
                colors = intArrayOf(
                    Color.TRANSPARENT,
                    Color.TRANSPARENT,
                    0x99000000.toInt(),
                    Color.BLACK,
                )
            }
            vignetteOverlay.background = grad
        }

        private fun updateCardBounds() {
            val dm = resources.displayMetrics
            val hostW = (if (width > 0) width else dm.widthPixels).coerceAtLeast(320)
            val hostH = (if (height > 0) height else dm.heightPixels).coerceAtLeast(320)
            val refShortSide = min(hostW, hostH)
            val targetW = (refShortSide * (scalePct / 100f)).roundToInt().coerceIn(80, hostW)
            val ratio = mediaAspectRatio.coerceIn(0.45f, 2.2f)
            val maxH = (hostH * 0.90f).roundToInt().coerceAtLeast(80)
            var targetH = (targetW / ratio).roundToInt().coerceIn(80, maxH)
            val finalW = if (targetH == maxH && (targetW / ratio) > maxH) {
                (maxH * ratio).roundToInt().coerceIn(80, hostW)
            } else {
                targetW
            }
            if (vignetteEnabled) {
                updateVignetteDrawable(finalW)
            }
            val lp = mediaCard.layoutParams as? LayoutParams ?: return
            if (lp.width != finalW || lp.height != targetH) {
                lp.width = finalW
                lp.height = targetH
                lp.gravity = Gravity.CENTER
                mediaCard.layoutParams = lp
            }
            if (loadedType == "video") {
                applyVideoCenterCropTransform(finalW, targetH)
            }
        }

        private fun ensureLoaded() {
            val targetVer = mediaVersion
            if (targetVer == loadedVersion && loadedType == mediaType) return
            val file = cachedMediaFile(context) ?: return

            stopActivePlayback()
            animatedDrawable = null
            imageView.setImageDrawable(null)
            currentVideoFile = null

            loadedVersion = targetVer
            loadedType = mediaType

            when (mediaType) {
                "video" -> {
                    imageView.visibility = GONE
                    textureView.visibility = VISIBLE
                    currentVideoFile = file
                    val info = MediaSupport.readVideoInfo(file)
                    videoWidth = info.width
                    videoHeight = info.height
                    mediaAspectRatio = info.aspectRatio
                    textureView.setLayerType(LAYER_TYPE_HARDWARE, videoPaint)
                    textureView.setLayerPaint(videoPaint)
                }
                "gif" -> {
                    textureView.visibility = GONE
                    imageView.visibility = VISIBLE
                    val drawable = MediaSupport.decodeBoundedDrawable(file, maxSidePx = 1280)
                    if (drawable != null) {
                        val w = drawable.intrinsicWidth.coerceAtLeast(1)
                        val h = drawable.intrinsicHeight.coerceAtLeast(1)
                        mediaAspectRatio = w.toFloat() / h.toFloat()
                        imageView.setImageDrawable(drawable)
                        animatedDrawable = drawable as? AnimatedImageDrawable
                    } else {
                        Log.w(TAG, "Failed to decode animated AOD drawable")
                    }
                }
                else -> {
                    textureView.visibility = GONE
                    imageView.visibility = VISIBLE
                    val bmp = MediaSupport.decodeBoundedBitmap(file, maxSidePx = 1440)
                    if (bmp != null) {
                        mediaAspectRatio = bmp.width.toFloat() / bmp.height.coerceAtLeast(1).toFloat()
                        imageView.setImageBitmap(bmp)
                    } else {
                        Log.w(TAG, "Failed to decode static AOD bitmap")
                    }
                }
            }
        }

        private fun startActivePlayback() {
            if (!isShowingMedia) return
            when (loadedType) {
                "gif" -> animatedDrawable?.start()
                "video" -> startVideoPlayback()
            }
        }

        private fun stopActivePlayback() {
            animatedDrawable?.stop()
            stopVideoPlayback()
        }

        private fun startVideoPlayback() {
            val file = currentVideoFile ?: return
            val surface = mediaSurface ?: return
            val existing = mediaPlayer
            if (existing != null) {
                runCatching {
                    existing.setSurface(surface)
                    if (!existing.isPlaying) existing.start()
                }
                return
            }
            var ds: AutoCloseable? = null
            runCatching {
                val mp = MediaPlayer()
                mediaPlayer = mp
                ds = MediaSupport.setMediaDataSource(mp, file)
                mediaDataSource = ds
                mp.setSurface(surface)
                mp.setVolume(0f, 0f)
                mp.isLooping = true
                mp.setVideoScalingMode(MediaPlayer.VIDEO_SCALING_MODE_SCALE_TO_FIT_WITH_CROPPING)
                mp.setOnVideoSizeChangedListener { _, w, h ->
                    if (w > 0 && h > 0) {
                        videoWidth = w
                        videoHeight = h
                        mediaAspectRatio = w.toFloat() / h.toFloat()
                        mainHandler.post { updateCardBounds() }
                    }
                }
                mp.setOnPreparedListener { player ->
                    if (isShowingMedia) {
                        player.start()
                        applyVideoCenterCropTransform(textureView.width, textureView.height)
                    }
                }
                mp.setOnErrorListener { _, what, extra ->
                    Log.w(TAG, "AOD video MediaPlayer error ($what/$extra)")
                    stopVideoPlayback()
                    true
                }
                mp.prepareAsync()
            }.onFailure { err ->
                Log.w(TAG, "Failed to start AOD video MediaPlayer", err)
                runCatching { ds?.close() }
                stopVideoPlayback()
            }
        }

        private fun stopVideoPlayback() {
            val mp = mediaPlayer
            val ds = mediaDataSource
            mediaPlayer = null
            mediaDataSource = null
            runCatching {
                if (mp != null) {
                    if (mp.isPlaying) mp.stop()
                    mp.reset()
                    mp.release()
                }
            }
            runCatching { ds?.close() }
        }

        override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
            super.onSizeChanged(w, h, oldw, oldh)
            if (w > 0 && h > 0 && isShowingMedia) {
                updateCardBounds()
                applyBurnInOffset()
            }
        }

        private fun applyVideoCenterCropTransform(viewW: Int, viewH: Int) {
            if (viewW <= 0 || viewH <= 0 || videoWidth <= 0 || videoHeight <= 0) return
            val viewRatio = viewW.toFloat() / viewH.toFloat()
            val videoRatio = videoWidth.toFloat() / videoHeight.toFloat()
            val scaleX: Float
            val scaleY: Float
            if (videoRatio > viewRatio) {
                scaleX = videoRatio / viewRatio
                scaleY = 1f
            } else {
                scaleX = 1f
                scaleY = viewRatio / videoRatio
            }
            val matrix = Matrix()
            matrix.setScale(scaleX, scaleY, viewW / 2f, viewH / 2f)
            textureView.setTransform(matrix)
        }
    }
}
