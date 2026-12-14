package com.oneplus.coloros17.ui.bottombar

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalWindowInfo
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

private class AuroraPreset(
    val points: FloatArray,
    val color0: FloatArray,
    val color1: FloatArray,
    val color2: FloatArray,
    val cycleDuration: Float,
    val lightOffset: Float,
    val saturateOffset: Float,
    val orbitRadius: Float,
)

private val AURORA_POINTS = floatArrayOf(
    0.8f, 0.2f, 1.0f,
    0.8f, 0.9f, 1.0f,
    0.2f, 0.9f, 1.0f,
    0.2f, 0.2f, 1.0f,
)

// ColorOS 17 ambient light & dark aurora presets for NewColorXPsc
private val LightAuroraPreset = AuroraPreset(
    points = AURORA_POINTS,
    color0 = floatArrayOf(
        1.0f, 0.9f, 0.94f, 1.0f,
        1.0f, 0.84f, 0.89f, 1.0f,
        0.97f, 0.73f, 0.82f, 1.0f,
        0.64f, 0.65f, 0.98f, 1.0f,
    ),
    color1 = floatArrayOf(
        0.58f, 0.74f, 1.0f, 1.0f,
        1.0f, 0.9f, 0.93f, 1.0f,
        0.74f, 0.76f, 1.0f, 1.0f,
        0.97f, 0.77f, 0.84f, 1.0f,
    ),
    color2 = floatArrayOf(
        0.98f, 0.86f, 0.9f, 1.0f,
        0.6f, 0.73f, 0.98f, 1.0f,
        0.92f, 0.93f, 1.0f, 1.0f,
        0.56f, 0.69f, 1.0f, 1.0f,
    ),
    cycleDuration = 5.0f,
    lightOffset = 0.1f,
    saturateOffset = 0.2f,
    orbitRadius = 0.2f,
)

private val DarkAuroraPreset = AuroraPreset(
    points = AURORA_POINTS,
    color0 = floatArrayOf(
        0.2f, 0.06f, 0.88f, 0.4f,
        0.3f, 0.14f, 0.55f, 0.5f,
        0.0f, 0.64f, 0.96f, 0.5f,
        0.11f, 0.16f, 0.83f, 0.4f,
    ),
    color1 = floatArrayOf(
        0.07f, 0.15f, 0.79f, 0.5f,
        0.62f, 0.21f, 0.67f, 0.5f,
        0.06f, 0.25f, 0.84f, 0.5f,
        0.0f, 0.2f, 0.78f, 0.5f,
    ),
    color2 = floatArrayOf(
        0.58f, 0.3f, 0.74f, 0.4f,
        0.27f, 0.18f, 0.6f, 0.5f,
        0.66f, 0.26f, 0.62f, 0.5f,
        0.12f, 0.16f, 0.7f, 0.6f,
    ),
    cycleDuration = 8.0f,
    lightOffset = 0.0f,
    saturateOffset = 0.17f,
    orbitRadius = 0.4f,
)

private const val FEATURE_AURORA_AGSL = """
    uniform vec2 uResolution;
    uniform float uAnimTime;
    uniform vec4 uBound;
    uniform float uTranslateY;
    uniform vec3 uPoints[4];
    uniform vec2 uPointsAnim[4];
    uniform vec4 uColors[4];
    uniform float uAlphaMulti;
    uniform float uNoiseScale;
    uniform float uPointRadiusMulti;
    uniform float uSaturateOffset;
    uniform float uLightOffset;

    vec3 rgb2hsv(vec3 c) {
        vec4 K = vec4(0.0, -1.0 / 3.0, 2.0 / 3.0, -1.0);
        vec4 p = mix(vec4(c.bg, K.wz), vec4(c.gb, K.xy), step(c.b, c.g));
        vec4 q = mix(vec4(p.xyw, c.r), vec4(c.r, p.yzx), step(p.x, c.r));
        float d = q.x - min(q.w, q.y);
        float e = 1.0e-10;
        return vec3(abs(q.z + (q.w - q.y) / (6.0 * d + e)), d / (q.x + e), q.x);
    }

    vec3 hsv2rgb(vec3 c) {
        vec4 K = vec4(1.0, 2.0 / 3.0, 1.0 / 3.0, 3.0);
        vec3 p = abs(fract(c.xxx + K.xyz) * 6.0 - K.www);
        return c.z * mix(K.xxx, clamp(p - K.xxx, 0.0, 1.0), c.y);
    }

    float hash(vec2 p) {
        vec3 p3 = fract(vec3(p.xyx) * 0.13);
        p3 += dot(p3, p3.yzx + 3.333);
        return fract((p3.x + p3.y) * p3.z);
    }

    float perlin(vec2 x) {
        vec2 i = floor(x);
        vec2 f = fract(x);
        float a = hash(i);
        float b = hash(i + vec2(1.0, 0.0));
        float c = hash(i + vec2(0.0, 1.0));
        float d = hash(i + vec2(1.0, 1.0));
        vec2 u = f * f * (3.0 - 2.0 * f);
        return mix(a, b, u.x) + (c - a) * u.y * (1.0 - u.x) +
            (d - b) * u.x * u.y;
    }

    float gradientNoise(vec2 uv) {
        return fract(52.9829189 * fract(dot(uv, vec2(0.06711056, 0.00583715))));
    }

    vec4 main(vec2 fragCoord) {
        vec2 vUv = fragCoord / uResolution;
        vUv.y = 1.0 - vUv.y;
        vec2 uv = vUv;
        uv -= vec2(0.0, uTranslateY);
        uv.xy -= uBound.xy;
        uv.xy /= uBound.zw;

        vec4 color = vec4(0.0);
        float noiseValue = perlin(vUv * uNoiseScale + vec2(-uAnimTime));
        for (int i = 0; i < 4; i++) {
            vec4 pointColor = uColors[i];
            pointColor.rgb *= pointColor.a;
            vec2 point = uPointsAnim[i];
            float radius = uPoints[i].z * uPointRadiusMulti;
            float distanceToPoint = distance(uv, point);
            float amount = smoothstep(radius, 0.0, distanceToPoint);
            color.rgb = mix(color.rgb, pointColor.rgb, amount);
            color.a = mix(color.a, pointColor.a, amount);
        }

        float oppositeNoise = smoothstep(0.0, 1.0, noiseValue);
        color.rgb /= max(color.a, 0.0001);
        vec3 hsv = rgb2hsv(color.rgb);
        hsv.y = mix(hsv.y, 0.0, oppositeNoise * uSaturateOffset);
        color.rgb = hsv2rgb(hsv);
        color.rgb += oppositeNoise * uLightOffset;
        color.a = clamp(color.a, 0.0, 1.0) * uAlphaMulti;
        color += (10.0 / 255.0) * gradientNoise(fragCoord) - (5.0 / 255.0);
        return vec4(color.rgb * color.a, color.a);
    }
"""

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private class AuroraShaderHolder {
    val shader: RuntimeShader = RuntimeShader(FEATURE_AURORA_AGSL).apply {
        setFloatUniform("uTranslateY", 0.0f)
        setFloatUniform("uNoiseScale", 1.5f)
        setFloatUniform("uPointRadiusMulti", 1.0f)
        setFloatUniform("uAlphaMulti", 1.0f)
    }
    val brush: ShaderBrush = ShaderBrush(shader)
    val resolution = FloatArray(2)
    val bound = FloatArray(4)
    val colors = FloatArray(16)
    val pointsAnim = FloatArray(8)
    var lastPreset: AuroraPreset? = null
    var lastDark: Boolean? = null
    var lastColorProgress = Float.NaN
    var lastWidth = Float.NaN
    var lastHeight = Float.NaN
    var lastBoundHeight = Float.NaN

    fun keyframe(preset: AuroraPreset, index: Int): FloatArray {
        val m = ((index % 4) + 4) % 4
        return when (m) {
            1 -> preset.color1
            3 -> preset.color2
            else -> preset.color0
        }
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private class FeatureAuroraNode(
    var holder: AuroraShaderHolder,
    var preset: AuroraPreset,
    var darkTheme: Boolean,
    var baseColor: Color,
    var active: Boolean,
) : Modifier.Node(), DrawModifierNode {

    private var tickerJob: Job? = null
    private var animTime: Float = 0f

    override fun onAttach() {
        syncTicker()
    }

    fun updateActive(isActive: Boolean) {
        if (active == isActive) return
        active = isActive
        syncTicker()
    }

    private fun syncTicker() {
        tickerJob?.cancel()
        tickerJob = null
        if (!active || !isAttached) return
        tickerJob = coroutineScope.launch {
            var startNs = 0L
            var lastDrawNs = 0L
            val startOffset = animTime
            while (isActive) {
                withFrameNanos { frameNs ->
                    if (startNs == 0L) startNs = frameNs
                    if (lastDrawNs == 0L || (frameNs - lastDrawNs) >= 42_000_000L) {
                        lastDrawNs = frameNs
                        animTime = ((frameNs - startNs) / 1.0e9f) + startOffset
                        invalidateDraw()
                    }
                }
            }
        }
    }

    override fun onDetach() {
        tickerJob?.cancel()
        tickerJob = null
    }

    override fun ContentDrawScope.draw() {
        drawRect(baseColor)

        val w = size.width
        val h = size.height
        if (w > 1f && h > 1f) {
            val boundHeight = h * 0.8f
            val s = holder

            if (s.resolution[0] != w || s.resolution[1] != h) {
                s.resolution[0] = w
                s.resolution[1] = h
                s.shader.setFloatUniform("uResolution", s.resolution)
            }

            if (s.lastBoundHeight != boundHeight || s.lastHeight != h || s.lastWidth != w) {
                val f = boundHeight / h
                if (w <= h) {
                    s.bound[0] = 0.0f
                    s.bound[1] = 1.0f - f
                    s.bound[2] = 1.0f
                    s.bound[3] = f
                } else {
                    val f2 = w / h
                    s.bound[0] = 0.0f
                    s.bound[1] = (1.0f - (f / 2.0f)) - (f2 / 2.0f)
                    s.bound[2] = 1.0f
                    s.bound[3] = f2
                }
                s.shader.setFloatUniform("uBound", s.bound)
                s.lastBoundHeight = boundHeight
                s.lastHeight = h
                s.lastWidth = w
            }

            val p = preset
            if (s.lastPreset !== p || s.lastDark != darkTheme) {
                s.shader.setFloatUniform("uPoints", p.points)
                s.shader.setFloatUniform("uLightOffset", p.lightOffset)
                s.shader.setFloatUniform("uSaturateOffset", p.saturateOffset)
                s.lastPreset = p
                s.lastDark = darkTheme
                s.lastColorProgress = Float.NaN
            }

            val t = animTime
            val hold = p.cycleDuration * 0.5f
            val stepDuration = hold + 1.15f
            val stepFloor = floor(t / stepDuration)
            val transitionFrac = (((t - (stepDuration * stepFloor)) - hold) / 1.15f).coerceIn(0f, 1f)
            val progress = ((3.0f - (transitionFrac * 2.0f)) * transitionFrac * transitionFrac) + stepFloor

            if (s.lastPreset !== p || s.lastColorProgress != progress) {
                val idx = progress.toInt()
                val frac = progress - idx
                val fromArr = s.keyframe(p, idx)
                val toArr = s.keyframe(p, idx + 1)
                val colors = s.colors
                for (i in colors.indices) {
                    val a = fromArr[i]
                    colors[i] = a + (toArr[i] - a) * frac
                }
                s.shader.setFloatUniform("uColors", colors)
                s.lastColorProgress = progress
            }

            val orbit = p.orbitRadius
            s.shader.setFloatUniform("uAnimTime", t)
            val animPts = s.pointsAnim
            val basePts = p.points
            for (i in 0 until 4) {
                val baseIdx = i * 3
                val px = basePts[baseIdx]
                val py = basePts[baseIdx + 1]
                val sx = (sin((t + py).toDouble()).toFloat() * orbit) + px
                val cy = (cos((t + sx).toDouble()).toFloat() * orbit) + py
                val outIdx = i * 2
                animPts[outIdx] = sx
                animPts[outIdx + 1] = cy
            }
            s.shader.setFloatUniform("uPointsAnim", animPts)

            drawRect(s.brush)
        }

        drawContent()
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private data class FeatureAuroraElement(
    val holder: AuroraShaderHolder,
    val preset: AuroraPreset,
    val darkTheme: Boolean,
    val baseColor: Color,
    val active: Boolean,
) : ModifierNodeElement<FeatureAuroraNode>() {
    override fun create(): FeatureAuroraNode = FeatureAuroraNode(holder, preset, darkTheme, baseColor, active)

    override fun update(node: FeatureAuroraNode) {
        node.holder = holder
        node.preset = preset
        node.darkTheme = darkTheme
        node.baseColor = baseColor
        node.updateActive(active)
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "featureAurora"
        properties["darkTheme"] = darkTheme
        properties["active"] = active
    }
}

/**
 * AGSL fluid aurora background shader tuned for ColorOS 17 theme surfaces.
 * Updates uniforms smoothly every 33ms without Compose recompositions, and automatically
 * suspends GPU shader ticks when the screen/tab is inactive or window focus is lost.
 */
@Composable
fun FeatureAuroraBackground(
    darkTheme: Boolean,
    baseColor: Color,
    modifier: Modifier = Modifier,
    active: Boolean = true,
) {
    val effects = LocalAppVisualEffects.current
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && effects.backgroundBlur) {
        val windowFocused = LocalWindowInfo.current.isWindowFocused
        val holder = remember { AuroraShaderHolder() }
        val preset = remember(darkTheme) { if (darkTheme) DarkAuroraPreset else LightAuroraPreset }
        Box(
            modifier = modifier.then(
                FeatureAuroraElement(
                    holder = holder,
                    preset = preset,
                    darkTheme = darkTheme,
                    baseColor = baseColor,
                    active = active && windowFocused,
                ),
            ),
        )
    } else {
        val fallbackStops = if (darkTheme) {
            listOf(Color(0xFF1A104F), Color(0xFF0A244D), baseColor)
        } else {
            listOf(Color(0xFFFFDCE8), Color(0xFFD6E4FF), baseColor)
        }
        Box(
            modifier = modifier.background(
                Brush.verticalGradient(colors = fallbackStops),
            ),
        )
    }
}
