package com.oneplus.newcolorxpsc.lsp

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.Choreographer
import android.view.View
import android.view.ViewGroup
import java.lang.ref.WeakReference
import java.util.WeakHashMap
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * Shared, allocation-free visual renderer & frame ticker for Settings festive effects:
 * - Multi-depth snowfall using pre-baked radial snowflake sprites
 * - Sculpted multi-layer translucent side snowdrifts with subtle ice sparkles
 * - Detailed swinging evergreen/tinsel garlands with capped glowing bulbs & wave shimmer
 * - Circular donut storage chart & linear bar progress calculator
 *
 * Used identically inside hooked `com.android.settings` AND live previews in `NewColorXPsc`.
 */
internal object SettingsVibeEngine {

    data class Config(
        val snowEnabled: Boolean = false,
        val snowDensityPct: Int = LspPrefs.DEFAULT_SETTINGS_SNOW_DENSITY_PCT,
        val snowSpeedPct: Int = LspPrefs.DEFAULT_SETTINGS_SNOW_SPEED_PCT,
        val garlandsEnabled: Boolean = false,
        val garlandsPalette: Int = LspPrefs.DEFAULT_SETTINGS_GARLANDS_PALETTE,
        val garlandsButtons: Boolean = LspPrefs.DEFAULT_SETTINGS_GARLANDS_BUTTONS,
    )

    data class RatioSegment(
        val category: Int,
        val color: Int,
        val ratio: Double,
    )

    @Volatile
    var config: Config = Config()
        private set

    @Volatile
    private var appInForeground: Boolean = true

    private val mainHandler = Handler(Looper.getMainLooper())
    private val activeListeners = WeakHashMap<View, Runnable>()
    private var running = false
    private var lastFrameNs = 0L
    var timeSec: Float = 0f
        private set

    fun setAppForeground(foreground: Boolean) {
        if (appInForeground == foreground) return
        appInForeground = foreground
        ensureTickerState()
        if (foreground) {
            invalidateAllRegistered()
        }
    }

    fun updateConfig(newConfig: Config) {
        config = newConfig
        if (!newConfig.garlandsEnabled) {
            mainHandler.post {
                if (!config.garlandsEnabled) {
                    GarlandArtist.releaseSprites()
                }
            }
        }
        ensureTickerState()
        invalidateAllRegistered()
    }

    fun registerTickerView(view: View, onTick: Runnable) {
        synchronized(activeListeners) {
            activeListeners[view] = onTick
            ensureTickerStateLocked()
        }
    }

    fun unregisterTickerView(view: View) {
        synchronized(activeListeners) {
            activeListeners.remove(view)
            if (activeListeners.isEmpty()) {
                stopTickerLocked()
            }
        }
    }

    fun invalidateAllRegistered() {
        val snapshot = synchronized(activeListeners) {
            activeListeners.keys.toList()
        }
        for (view in snapshot) {
            if (view.isAttachedToWindow) {
                view.postInvalidateOnAnimation()
            }
        }
    }

    private fun ensureTickerState() {
        synchronized(activeListeners) {
            ensureTickerStateLocked()
        }
    }

    private fun ensureTickerStateLocked() {
        val needsAnim = appInForeground && (config.snowEnabled || config.garlandsEnabled)
        if (needsAnim && activeListeners.isNotEmpty() && !running) {
            running = true
            // nanoTime is monotonic on every supported Android API level.
            lastFrameNs = System.nanoTime()
            Choreographer.getInstance().postFrameCallback(frameCallback)
        } else if ((!needsAnim || activeListeners.isEmpty()) && running) {
            stopTickerLocked()
        }
    }

    private fun stopTickerLocked() {
        running = false
        Choreographer.getInstance().removeFrameCallback(frameCallback)
    }

    private const val MIN_FRAME_INTERVAL_NS = 25_000_000L // ~40 fps cap eliminates 120Hz redraw churn

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (lastFrameNs != 0L && (frameTimeNanos - lastFrameNs) < MIN_FRAME_INTERVAL_NS) {
                val stillActive = synchronized(activeListeners) { running && activeListeners.isNotEmpty() }
                if (stillActive) Choreographer.getInstance().postFrameCallback(this)
                return
            }
            val dt = if (lastFrameNs == 0L) 0.025f else {
                ((frameTimeNanos - lastFrameNs) / 1_000_000_000f).coerceIn(0.008f, 0.064f)
            }
            lastFrameNs = frameTimeNanos
            timeSec = (timeSec + dt) % 10_000f

            val callbacks = synchronized(activeListeners) {
                if (!running || activeListeners.isEmpty()) {
                    running = false
                    emptyList()
                } else {
                    activeListeners.entries
                        .filter { it.key.isAttachedToWindow && it.key.isShown }
                        .map { it.value }
                }
            }

            if (callbacks.isNotEmpty()) {
                for (cb in callbacks) cb.run()
                Choreographer.getInstance().postFrameCallback(this)
            } else {
                synchronized(activeListeners) { running = false }
            }
        }
    }

    fun isDarkUi(context: Context): Boolean {
        val mode = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        return mode == Configuration.UI_MODE_NIGHT_YES
    }
}

/**
 * Shared pre-baked sprite cache and drawing helper for shimmering holiday garlands.
 * Zero per-frame Path/Paint/Bitmap allocations inside `drawGarland`.
 */
internal object GarlandArtist {
    private const val COLOR_COUNT = 5

    // Palette definitions: 0 = Classic Holiday, 1 = Warm Hearth, 2 = Icy Winter
    private val PALETTE_COLORS = arrayOf(
        intArrayOf(
            0xFFFF4D5A.toInt(), // Ruby Red
            0xFFFFD159.toInt(), // Champagne Gold
            0xFF3CE38E.toInt(), // Emerald Mint
            0xFF56CFFF.toInt(), // Glacier Blue
            0xFFFF8C42.toInt(), // Warm Tangerine
        ),
        intArrayOf(
            0xFFFFD66B.toInt(), // Warm Gold
            0xFFFFAA44.toInt(), // Honey Amber
            0xFFFFEAB5.toInt(), // Soft Ivory Candle
            0xFFFF7E47.toInt(), // Hearth Ember
            0xFFFFC145.toInt(), // Golden Bell
        ),
        intArrayOf(
            0xFF5CE1FF.toInt(), // Frost Cyan
            0xFFB68EFF.toInt(), // Aurora Violet
            0xFF6EF7D6.toInt(), // Ice Mint
            0xFFFFFFFF.toInt(), // Pure Crystal
            0xFF70A5FF.toInt(), // Sapphire Mist
        ),
    )

    private var cachedPaletteIdx: Int = -1
    private var cachedDensityDpi: Int = -1
    private val glowSprites = arrayOfNulls<Bitmap>(COLOR_COUNT)
    private val bulbSprites = arrayOfNulls<Bitmap>(COLOR_COUNT)

    fun releaseSprites() {
        cachedPaletteIdx = -1
        cachedDensityDpi = -1
        for (i in 0 until COLOR_COUNT) {
            glowSprites[i]?.recycle()
            glowSprites[i] = null
            bulbSprites[i]?.recycle()
            bulbSprites[i] = null
        }
    }

    private val cordShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val cordMainPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val needlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val capPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val spritePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val sharedPath = Path()
    private val dstRect = RectF()

    private fun ensureSprites(context: Context, paletteIdx: Int) {
        val density = context.resources.displayMetrics.density
        val dpiBucket = (density * 100f).roundToInt()
        val pIdx = paletteIdx.coerceIn(0, PALETTE_COLORS.lastIndex)
        if (cachedPaletteIdx == pIdx && cachedDensityDpi == dpiBucket && glowSprites[0] != null) return

        cachedPaletteIdx = pIdx
        cachedDensityDpi = dpiBucket

        val glowSize = (28f * density).roundToInt().coerceIn(28, 128)
        val bulbW = (14f * density).roundToInt().coerceIn(14, 56)
        val bulbH = (20f * density).roundToInt().coerceIn(20, 80)

        val colors = PALETTE_COLORS[pIdx]
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val glassPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val highlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xDDFDFEFF.toInt()
        }

        for (i in 0 until COLOR_COUNT) {
            val baseColor = colors[i % colors.size]
            val rgb = baseColor and 0x00FFFFFF

            // Soft radial glow halo sprite
            glowSprites[i]?.recycle()
            val gBmp = Bitmap.createBitmap(glowSize, glowSize, Bitmap.Config.ARGB_8888)
            val gc = Canvas(gBmp)
            val gr = glowSize * 0.5f
            glowPaint.shader = RadialGradient(
                gr, gr, gr,
                intArrayOf((0xCC shl 24) or rgb, (0x55 shl 24) or rgb, 0x00000000),
                floatArrayOf(0f, 0.42f, 1f),
                Shader.TileMode.CLAMP,
            )
            gc.drawCircle(gr, gr, gr, glowPaint)
            glowSprites[i] = gBmp

            // Glass teardrop bulb sprite with bright core
            bulbSprites[i]?.recycle()
            val bBmp = Bitmap.createBitmap(bulbW, bulbH, Bitmap.Config.ARGB_8888)
            val bc = Canvas(bBmp)
            val cx = bulbW * 0.5f
            val bulbPath = Path().apply {
                moveTo(cx, 0.5f)
                cubicTo(
                    bulbW * 0.88f, bulbH * 0.25f,
                    bulbW * 0.94f, bulbH * 0.72f,
                    cx, bulbH * 0.95f,
                )
                cubicTo(
                    bulbW * 0.06f, bulbH * 0.72f,
                    bulbW * 0.12f, bulbH * 0.25f,
                    cx, 0.5f,
                )
                close()
            }
            glassPaint.shader = RadialGradient(
                cx, bulbH * 0.55f, bulbH * 0.55f,
                intArrayOf(0xFFFFFFFF.toInt(), baseColor, darkenColor(baseColor, 0.62f)),
                floatArrayOf(0f, 0.52f, 1f),
                Shader.TileMode.CLAMP,
            )
            bc.drawPath(bulbPath, glassPaint)
            bc.save()
            bc.rotate(-18f, bulbW * 0.36f, bulbH * 0.42f)
            bc.drawOval(
                bulbW * 0.28f, bulbH * 0.26f,
                bulbW * 0.44f, bulbH * 0.56f,
                highlightPaint,
            )
            bc.restore()
            bulbSprites[i] = bBmp
        }
    }

    /**
     * Draws a detailed scalloped festive garland along the upper edge of [left..right] at [top].
     * Automatically adapts swag count, pine needles, bulb scale, and shimmer waves for compact
     * buttons vs. wide cards.
     */
    fun drawGarland(
        canvas: Canvas,
        context: Context,
        left: Float,
        top: Float,
        right: Float,
        timeSec: Float,
        paletteIdx: Int,
        phaseSeed: Float,
        compact: Boolean = false,
        isDark: Boolean = SettingsVibeEngine.isDarkUi(context),
    ) {
        val width = right - left
        if (width < 48f) return
        ensureSprites(context, paletteIdx)

        val density = context.resources.displayMetrics.density
        val edgePad = if (compact) 10f * density else 16f * density
        val span = (width - edgePad * 2f).coerceAtLeast(24f)
        val startX = left + edgePad

        val swagCount = when {
            compact -> if (span > 170f * density) 2 else 1
            span > 280f * density -> 3
            span > 155f * density -> 2
            else -> 1
        }
        val sag = if (compact) 4.5f * density else 9.5f * density
        val baseY = if (compact) top + 2.2f * density else top + 3.2f * density
        val swagW = span / swagCount

        // 1. Swinging cord + evergreen accents
        sharedPath.reset()
        for (s in 0 until swagCount) {
            val sx = startX + s * swagW
            val mx = sx + swagW * 0.5f
            val ex = sx + swagW
            if (s == 0) sharedPath.moveTo(sx, baseY)
            sharedPath.quadTo(mx, baseY + sag, ex, baseY)
        }

        cordShadowPaint.color = if (isDark) 0x55000000 else 0x260A1E14
        cordShadowPaint.strokeWidth = (if (compact) 2.2f else 3.2f) * density
        canvas.save()
        canvas.translate(0f, 1.1f * density)
        canvas.drawPath(sharedPath, cordShadowPaint)
        canvas.restore()

        cordMainPaint.color = when (paletteIdx) {
            1 -> if (isDark) 0xFF6B532B.toInt() else 0xFF534022.toInt()
            2 -> if (isDark) 0xFF2B4F66.toInt() else 0xFF25445A.toInt()
            else -> if (isDark) 0xFF245938.toInt() else 0xFF1A462B.toInt()
        }
        cordMainPaint.strokeWidth = (if (compact) 1.5f else 2.2f) * density
        canvas.drawPath(sharedPath, cordMainPaint)

        // Evergreen pine-needle tufts along the swags (lightweight precomputed step)
        needlePaint.color = when (paletteIdx) {
            1 -> 0xB8947539.toInt()
            2 -> 0xB85998B8.toInt()
            else -> if (isDark) 0xCC2E7D4F.toInt() else 0xCC1E5D38.toInt()
        }
        needlePaint.strokeWidth = 1.15f * density
        val needleLen = (if (compact) 3.0f else 4.6f) * density

        val bulbsTotal = max(if (compact) 4 else 5, (span / (if (compact) 28f * density else 36f * density)).roundToInt())
        val stepCount = bulbsTotal + 1

        for (i in 1 until stepCount) {
            val globalT = i.toFloat() / stepCount
            val swagPos = globalT * swagCount
            val sIdx = min(swagCount - 1, swagPos.toInt())
            val u = swagPos - sIdx

            val sx = startX + sIdx * swagW
            val mx = sx + swagW * 0.5f
            val ex = sx + swagW

            // Quadratic Bezier point & tangent
            val oneMinusU = 1f - u
            val bx = oneMinusU * oneMinusU * sx + 2f * oneMinusU * u * mx + u * u * ex
            val by = oneMinusU * oneMinusU * baseY + 2f * oneMinusU * u * (baseY + sag) + u * u * baseY
            val dx = 2f * oneMinusU * (mx - sx) + 2f * u * (ex - mx)
            val dy = 2f * oneMinusU * sag - 2f * u * sag
            val angleDeg = (atan2(dy.toDouble(), dx.toDouble()) * 180.0 / PI).toFloat()

            // Crisp twin pine-needles flanking socket
            canvas.drawLine(bx, by, bx - needleLen * 0.7f, by - needleLen * 0.85f, needlePaint)
            canvas.drawLine(bx, by, bx + needleLen * 0.7f, by - needleLen * 0.75f, needlePaint)
            if (!compact) {
                canvas.drawLine(bx, by, bx - needleLen * 0.45f, by + needleLen * 0.45f, needlePaint)
            }

            // Shimmer wave calculation (layered traveling wave + subtle sparkle)
            val wave1 = 0.5f + 0.5f * sin(timeSec * 3.1f - i * 0.92f + phaseSeed)
            val wave2 = 0.5f + 0.5f * cos(timeSec * 1.65f + i * 1.47f - phaseSeed * 0.7f)
            val shimmer = (0.34f + 0.66f * (wave1 * 0.65f + wave2 * 0.35f)).coerceIn(0.32f, 1f)

            val colorSlot = (i + paletteIdx) % COLOR_COUNT
            val gSprite = glowSprites[colorSlot]
            val bSprite = bulbSprites[colorSlot]
            val bW = (if (compact) 6.2f else 9.2f) * density
            val bH = (if (compact) 8.6f else 13.0f) * density
            val gR = (if (compact) 9.5f else 15.0f) * density * (0.78f + 0.34f * shimmer)

            // Draw glow first (screen-like aura)
            if (gSprite != null) {
                spritePaint.alpha = ((if (isDark) 235 else 190) * shimmer).roundToInt().coerceIn(0, 255)
                val gx = bx
                val gy = by + bH * 0.55f
                dstRect.set(gx - gR, gy - gR, gx + gR, gy + gR)
                canvas.drawBitmap(gSprite, null, dstRect, spritePaint)
            }

            canvas.save()
            // Bulb hangs down gently influenced slightly by chord slope
            canvas.rotate(angleDeg * 0.25f, bx, by)

            // Metallic socket cap
            val capW = bW * 0.44f
            val capH = (if (compact) 2.2f else 3.2f) * density
            capPaint.color = if (isDark) 0xFFCEA85B.toInt() else 0xFF7B602B.toInt()
            canvas.drawRoundRect(
                bx - capW * 0.5f, by - 0.5f * density,
                bx + capW * 0.5f, by + capH,
                density, density,
                capPaint,
            )

            // Glass teardrop bulb
            if (bSprite != null) {
                spritePaint.alpha = (165 + 90 * shimmer).roundToInt().coerceIn(0, 255)
                dstRect.set(
                    bx - bW * 0.5f,
                    by + capH * 0.7f,
                    bx + bW * 0.5f,
                    by + capH * 0.7f + bH,
                )
                canvas.drawBitmap(bSprite, null, dstRect, spritePaint)
            }
            canvas.restore()
        }
    }

    private fun darkenColor(color: Int, factor: Float): Int {
        val r = ((Color.red(color) * factor).roundToInt()).coerceIn(0, 255)
        val g = ((Color.green(color) * factor).roundToInt()).coerceIn(0, 255)
        val b = ((Color.blue(color) * factor).roundToInt()).coerceIn(0, 255)
        return Color.argb(Color.alpha(color), r, g, b)
    }
}

/**
 * Full-screen non-touch-blocking overlay rendering soft multi-depth falling snow
 * inside Settings activities and in-app live preview.
 */
internal class SettingsFestiveOverlayView(context: Context) : View(context) {
    private data class Flake(
        var x: Float = 0f,
        var y: Float = 0f,
        var radius: Float = 4f,
        var speedY: Float = 60f,
        var swayAmp: Float = 16f,
        var swayFreq: Float = 1.3f,
        var phase: Float = 0f,
        var alpha: Int = 180,
        var tier: Int = 0, // 0=small, 1=medium, 2=large soft
    )

    private val maxFlakes = 110
    private val flakes = Array(maxFlakes) { Flake() }
    private val sprites = arrayOfNulls<Bitmap>(3)
    private val flakePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val srcRect = Rect()
    private val dstRect = RectF()

    private var lastUpdateTime = 0f

    private val tickerRunnable = Runnable {
        if (SettingsVibeEngine.config.snowEnabled) {
            stepSnow()
            invalidate()
        }
    }

    init {
        isClickable = false
        isFocusable = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    private fun releaseSprites() {
        for (i in sprites.indices) {
            sprites[i]?.recycle()
            sprites[i] = null
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        lastUpdateTime = SettingsVibeEngine.timeSec
        SettingsVibeEngine.registerTickerView(this, tickerRunnable)
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        SettingsVibeEngine.unregisterTickerView(this)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w > 0 && h > 0) {
            seedFlakes(w, h)
        }
    }

    private fun ensureSprites() {
        if (sprites[0] != null) return
        val sizes = intArrayOf(14, 22, 34)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        for (idx in sizes.indices) {
            val sz = sizes[idx]
            val bmp = Bitmap.createBitmap(sz, sz, Bitmap.Config.ARGB_8888)
            val c = Canvas(bmp)
            val r = sz * 0.5f
            p.shader = RadialGradient(
                r, r, r,
                intArrayOf(0xFFFFFFFF.toInt(), 0xEEFFFFFF.toInt(), 0x55E2F5FF.toInt(), 0x00FFFFFF),
                floatArrayOf(0f, 0.42f, 0.72f, 1f),
                Shader.TileMode.CLAMP,
            )
            c.drawCircle(r, r, r, p)
            sprites[idx] = bmp
        }
    }

    private fun seedFlakes(w: Int, h: Int) {
        val density = resources.displayMetrics.density
        for (i in flakes.indices) {
            val tier = when {
                i % 9 == 0 -> 2
                i % 3 == 0 -> 1
                else -> 0
            }
            val r = when (tier) {
                2 -> Random.nextFloat() * 2.2f * density + 4.4f * density
                1 -> Random.nextFloat() * 1.4f * density + 2.6f * density
                else -> Random.nextFloat() * 1.0f * density + 1.4f * density
            }
            flakes[i] = Flake(
                x = Random.nextFloat() * w,
                y = Random.nextFloat() * h,
                radius = r,
                speedY = (when (tier) {
                    2 -> 74f + Random.nextFloat() * 34f
                    1 -> 50f + Random.nextFloat() * 28f
                    else -> 32f + Random.nextFloat() * 20f
                }) * density,
                swayAmp = (6f + tier * 5f + Random.nextFloat() * 8f) * density,
                swayFreq = 0.8f + Random.nextFloat() * 1.1f,
                phase = Random.nextFloat() * 6.283f,
                alpha = when (tier) {
                    2 -> Random.nextInt(150, 225)
                    1 -> Random.nextInt(130, 200)
                    else -> Random.nextInt(95, 165)
                },
                tier = tier,
            )
        }
    }

    private fun stepSnow() {
        val w = width
        val h = height
        if (w <= 0 || h <= 0) return

        val now = SettingsVibeEngine.timeSec
        var dt = now - lastUpdateTime
        if (dt < 0f || dt > 0.1f) dt = 0.016f
        lastUpdateTime = now

        val cfg = SettingsVibeEngine.config
        val speedScale = cfg.snowSpeedPct.coerceIn(30, 180) / 100f
        val activeCount = ((maxFlakes * cfg.snowDensityPct.coerceIn(25, 150)) / 120).coerceIn(18, maxFlakes)
        val density = resources.displayMetrics.density
        val wind = sin(now * 0.45f) * 9f * density

        for (i in 0 until activeCount) {
            val f = flakes[i]
            f.y += f.speedY * speedScale * dt
            f.x += (sin(now * f.swayFreq + f.phase) * f.swayAmp + wind) * dt
            if (f.y > h + f.radius * 2f) {
                f.y = -f.radius * 2f
                f.x = Random.nextFloat() * w
            }
            if (f.x < -f.radius * 3f) f.x = w + f.radius * 2f
            if (f.x > w + f.radius * 3f) f.x = -f.radius * 2f
        }
    }

    override fun onDraw(canvas: Canvas) {
        val cfg = SettingsVibeEngine.config
        if (!cfg.snowEnabled) {
            if (sprites[0] != null) releaseSprites()
            return
        }
        ensureSprites()

        val w = width
        val h = height
        if (w <= 0 || h <= 0) return

        val activeCount = ((maxFlakes * cfg.snowDensityPct.coerceIn(25, 150)) / 120).coerceIn(18, maxFlakes)
        val isDark = SettingsVibeEngine.isDarkUi(context)
        for (i in 0 until activeCount) {
            val f = flakes[i]
            val sprite = sprites[f.tier] ?: continue
            srcRect.set(0, 0, sprite.width, sprite.height)
            dstRect.set(f.x - f.radius, f.y - f.radius, f.x + f.radius, f.y + f.radius)
            flakePaint.alpha = if (isDark) f.alpha else (f.alpha * 0.78f).roundToInt()
            flakePaint.colorFilter = null
            canvas.drawBitmap(sprite, srcRect, dstRect, flakePaint)
        }
    }
}

/**
 * Custom animated Donut/Pie storage usage chart that replaces ColorfulRatioBar
 * in About Device (`DeviceInfoSquarePreference`) and Storage Dashboard (`VolumeUsagePreference`),
 * displaying true category segment colors + optional center percentage + inline legend.
 */
internal class SettingsStoragePieChartView(
    context: Context,
    private val compactSquareMode: Boolean,
) : View(context) {

    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.BUTT
    }
    private val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val centerPctPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    private val centerSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
    }
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val legendTextPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val arcBounds = RectF()

    private var segments: List<SettingsVibeEngine.RatioSegment> = emptyList()
    private var showCenterPct: Boolean = LspPrefs.DEFAULT_SETTINGS_STORAGE_PIE_CENTER_PCT
    private var animProgress: Float = 1f
    private var animStartMs: Long = 0L

    private val animTick = object : Runnable {
        override fun run() {
            val elapsed = (SystemClock.uptimeMillis() - animStartMs).coerceAtLeast(0L)
            val raw = (elapsed / 680f).coerceIn(0f, 1f)
            val inv = 1f - raw
            animProgress = 1f - inv * inv * inv
            invalidate()
            if (raw < 1f && isAttachedToWindow) {
                postOnAnimation(this)
            }
        }
    }

    fun setData(
        newSegments: List<SettingsVibeEngine.RatioSegment>,
        showPercent: Boolean,
        animate: Boolean = true,
    ) {
        segments = newSegments.filter { it.ratio > 0.0 && it.category != 21 }
        showCenterPct = showPercent
        removeCallbacks(animTick)
        if (animate && isAttachedToWindow) {
            animStartMs = SystemClock.uptimeMillis()
            animProgress = 0.05f
            postOnAnimation(animTick)
        } else {
            animProgress = 1f
            invalidate()
        }
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        removeCallbacks(animTick)
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val d = resources.displayMetrics.density
        val fontScale = resources.configuration.fontScale.coerceIn(0.85f, 1.35f)
        val isDark = SettingsVibeEngine.isDarkUi(context)

        val ringSize = if (compactSquareMode) {
            min(h - 6f * d, w * 0.44f).coerceAtLeast(44f * d)
        } else {
            min(h - 14f * d, w * 0.40f).coerceAtLeast(72f * d)
        }
        val strokeW = if (compactSquareMode) max(7.5f * d, ringSize * 0.17f) else max(11f * d, ringSize * 0.18f)
        val cx = if (compactSquareMode) ringSize * 0.5f + 2f * d else min(w * 0.25f, ringSize * 0.62f + 6f * d)
        val cy = h * 0.5f
        val r = (ringSize - strokeW) * 0.5f

        arcBounds.set(cx - r, cy - r, cx + r, cy + r)

        // Track ring (Free / Background)
        trackPaint.strokeWidth = strokeW
        trackPaint.color = if (isDark) 0x26FFFFFF else 0x16000000
        canvas.drawOval(arcBounds, trackPaint)

        arcPaint.strokeWidth = strokeW
        var startDeg = -90f
        var totalUsedRatio = 0.0
        val sweepAvailable = 360f * animProgress
        val segCount = segments.size
        val gapDeg = if (segCount > 1) 3.5f else 0f

        for (seg in segments) {
            totalUsedRatio += seg.ratio
            val rawSweep = (seg.ratio.toFloat() * sweepAvailable).coerceAtLeast(4f)
            val drawSweep = (rawSweep - gapDeg).coerceAtLeast(2.2f)
            arcPaint.color = seg.color
            canvas.drawArc(arcBounds, startDeg, drawSweep, false, arcPaint)
            startDeg += rawSweep
        }

        if (showCenterPct) {
            val lang = context.resources.configuration.locales[0]?.language?.lowercase().orEmpty()
            val labelText = if (segments.isEmpty()) "..." else "${(totalUsedRatio * 100.0).roundToInt().coerceIn(0, 100)}%"
            centerPctPaint.color = if (isDark) 0xFFF2F5FA.toInt() else 0xFF141820.toInt()
            val innerDia = (r * 2f - strokeW).coerceAtLeast(20f * d)
            val maxPctSize = innerDia * 0.38f
            centerPctPaint.textSize = min((if (compactSquareMode) 12.5f else 17.5f) * d * min(fontScale, 1.15f), maxPctSize)
            val showSub = !compactSquareMode && innerDia >= 52f * d
            val pctY = if (!showSub) {
                cy + centerPctPaint.textSize * 0.36f
            } else {
                cy + centerPctPaint.textSize * 0.14f
            }
            canvas.drawText(labelText, cx, pctY, centerPctPaint)

            if (showSub) {
                centerSubPaint.color = if (isDark) 0x99DCE4F2.toInt() else 0x80202632.toInt()
                centerSubPaint.textSize = min(9.5f * d * min(fontScale, 1.15f), innerDia * 0.2f)
                val usedWord = when (lang) {
                    "ru" -> "занято"
                    "ba" -> "тулған"
                    "zh" -> "已用"
                    else -> "used"
                }
                canvas.drawText(usedWord, cx, pctY + centerSubPaint.textSize * 1.25f, centerSubPaint)
            }
        }

        // Right-side clean proportion pills adapted to available height & width
        val legendLeft = cx + r + strokeW * 0.5f + (if (compactSquareMode) 10f * d else 18f * d)
        val legendAvailW = (w - legendLeft - 2f * d).coerceAtLeast(0f)
        if (legendAvailW > 24f * d && segments.isNotEmpty()) {
            val baseRowH = (if (compactSquareMode) 15.5f else 19.5f) * d
            val maxFitRows = (h / baseRowH).toInt().coerceIn(2, if (compactSquareMode) 4 else 5)
            val shown = segments.sortedByDescending { it.ratio }.take(maxFitRows)
            val rowH = min(baseRowH, (h - 4f * d) / shown.size.coerceAtLeast(1))
            val startY = cy - (shown.size * rowH) * 0.5f + rowH * 0.58f
            legendTextPaint.color = if (isDark) 0xCCDDE5F2.toInt() else 0xBF1E2430.toInt()
            val targetTextPx = (if (compactSquareMode) 10.2f else 12.0f) * d * min(fontScale, 1.12f)
            legendTextPaint.textSize = min(targetTextPx, rowH * 0.72f)

            val dotR = (if (compactSquareMode) 3.0f else 3.8f) * d
            for (idx in shown.indices) {
                val seg = shown[idx]
                val ry = startY + idx * rowH
                dotPaint.color = seg.color
                canvas.drawCircle(legendLeft + dotR, ry - legendTextPaint.textSize * 0.3f, dotR, dotPaint)

                val pctInt = max(1, (seg.ratio * 100.0).roundToInt())
                val fullLabel = if (legendAvailW > 72f * d) {
                    "${categoryShortName(seg.category)} · $pctInt%"
                } else {
                    "$pctInt%"
                }
                val textStartX = legendLeft + dotR * 2f + 5.5f * d
                val textMaxW = (w - textStartX - 2f * d).coerceAtLeast(0f)
                val finalLabel = if (legendTextPaint.measureText(fullLabel) <= textMaxW) fullLabel else "$pctInt%"
                canvas.drawText(finalLabel, textStartX, ry, legendTextPaint)
            }
        }
    }

    private fun categoryShortName(category: Int): String {
        val lang = context.resources.configuration.locales[0]?.language?.lowercase().orEmpty()
        return when (lang) {
            "ru" -> when (category) {
                17 -> "Прил."
                1 -> "Фото"
                4 -> "Видео"
                2 -> "Аудио"
                3 -> "Докум."
                16 -> "APK"
                26 -> "Архивы"
                23, 24, 25 -> "Корзина"
                19 -> "Сист."
                28 -> "ОС"
                18, 22, 27 -> "Прочее"
                else -> "Данные"
            }
            "ba" -> when (category) {
                17 -> "Ҡушым."
                1 -> "Фото"
                4 -> "Видео"
                2 -> "Аудио"
                3 -> "Докум."
                16 -> "APK"
                26 -> "Архив"
                23, 24, 25 -> "Сүплек"
                19 -> "Сист."
                28 -> "ОС"
                18, 22, 27 -> "Башҡа"
                else -> "Мәғл."
            }
            "zh" -> when (category) {
                17 -> "应用"
                1 -> "图片"
                4 -> "视频"
                2 -> "音频"
                3 -> "文档"
                16 -> "APK"
                26 -> "压缩包"
                23, 24, 25 -> "回收站"
                19 -> "系统"
                28 -> "系统数据"
                18, 22, 27 -> "其他"
                else -> "数据"
            }
            else -> when (category) {
                17 -> "Apps"
                1 -> "Images"
                4 -> "Videos"
                2 -> "Audio"
                3 -> "Docs"
                16 -> "APK"
                26 -> "Archives"
                23, 24, 25 -> "Trash"
                19 -> "System"
                28 -> "OS Data"
                18, 22, 27 -> "Other"
                else -> "Data"
            }
        }
    }
}
