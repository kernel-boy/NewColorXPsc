package com.oneplus.coloros17.ui.glass

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.oneplus.coloros17.ui.bottombar.ColorOs17CardShape
import com.oneplus.coloros17.ui.bottombar.LocalAppVisualEffects
import io.github.suqi8.coui.kmp.basic.CardDefaults
import io.github.suqi8.coui.kmp.theme.COUITheme

/**
 * Clean ONextBox / ColorOS 17 surface without heavy frosted white fogging:
 * - Neutral surfaces match COUI CardDefaults container colors cleanly
 * - Tinted chips use crisp low-opacity accent fill without milky top haze
 * - Floating elements use hairline optical rim and subtle optional AGSL edge refraction
 */
@Composable
fun ColorOsLiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = ColorOs17CardShape(22.dp, 22.dp, preferenceGroup = false),
    tintColor: Color? = null,
    borderWidth: Dp = 0.55.dp,
    enableRefraction: Boolean = false,
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable BoxScope.() -> Unit,
) {
    val isDark = COUITheme.colorScheme.background.luminance() < 0.5f
    val effects = LocalAppVisualEffects.current
    val couiCardColor = CardDefaults.defaultColors().color
    val density = LocalDensity.current
    var sizePx by remember { mutableStateOf(IntSize.Zero) }

    val baseFill = remember(isDark, tintColor, couiCardColor, enableRefraction) {
        when {
            tintColor != null && isDark -> tintColor.copy(alpha = 0.16f)
            tintColor != null && !isDark -> tintColor.copy(alpha = 0.11f)
            enableRefraction && isDark -> Color(0xD818181B)
            enableRefraction && !isDark -> Color(0xEDFFFFFF)
            else -> couiCardColor
        }
    }

    val hairlineColor = remember(isDark, tintColor, effects.outline) {
        when {
            tintColor != null -> tintColor.copy(alpha = if (isDark) 0.24f else 0.18f)
            enableRefraction && effects.outline -> Color.White.copy(alpha = if (isDark) 0.09f else 0.55f)
            effects.outline -> if (isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.05f)
            else -> Color.Transparent
        }
    }

    val refractionModifier = if (enableRefraction &&
        effects.backgroundBlur &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        sizePx.width > 0 &&
        sizePx.height > 0
    ) {
        val cornerPx = with(density) { 22.dp.toPx() }
        val rHeightPx = with(density) { 6.dp.toPx() }
        val rAmountPx = with(density) { 1.5.dp.toPx() }
        Modifier.graphicsLayer {
            renderEffect = LiquidGlassShaders.createRefractionRenderEffect(
                widthPx = sizePx.width.toFloat(),
                heightPx = sizePx.height.toFloat(),
                cornerRadiusPx = cornerPx,
                refractionHeightPx = rHeightPx,
                refractionAmountPx = rAmountPx,
                depthEffect = 0.03f,
                chromaticAberration = 0.06f,
            )
        }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .onSizeChanged { sizePx = it }
            .clip(shape)
            .then(refractionModifier)
            .background(baseFill, shape)
            .then(
                if (hairlineColor.alpha > 0f && borderWidth > 0.dp) {
                    Modifier.border(width = borderWidth, color = hairlineColor, shape = shape)
                } else {
                    Modifier
                },
            ),
        contentAlignment = contentAlignment,
        content = content,
    )
}

/**
 * Clean COUI / ONextBox capsule pill button (no heavy milky white gradient or bright ring).
 */
@Composable
fun ColorOsLiquidPill(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    enabled: Boolean = true,
    accentColor: Color = COUITheme.colorScheme.primary,
    contentPaddingHorizontal: Dp = 14.dp,
    contentPaddingVertical: Dp = 9.dp,
    content: @Composable RowScope.() -> Unit,
) {
    val isDark = COUITheme.colorScheme.background.luminance() < 0.5f
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.95f else 1f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 520f),
        label = "couiPillScale",
    )

    val fillColor = remember(active, isDark, accentColor, enabled) {
        when {
            active -> accentColor.copy(alpha = if (enabled) 1f else 0.45f)
            isDark -> Color(0x16FFFFFF)
            else -> Color(0x0D000000)
        }
    }

    val hairlineColor = remember(active, isDark) {
        if (active) Color.Transparent else if (isDark) Color(0x12FFFFFF) else Color(0x0F000000)
    }

    Row(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else 0.50f
            }
            .clip(CircleShape)
            .background(fillColor, CircleShape)
            .then(
                if (hairlineColor.alpha > 0f) {
                    Modifier.border(width = 0.5.dp, color = hairlineColor, shape = CircleShape)
                } else {
                    Modifier
                },
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick,
            )
            .padding(horizontal = contentPaddingHorizontal, vertical = contentPaddingVertical),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

/**
 * Crisp ColorOS 17 / ONextBox squircle icon tile without white plastic sheen or bright rim.
 */
@Composable
fun ColorOsLiquidIconBadge(
    tintColor: Color,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 11.dp,
    softTinted: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    val isDark = COUITheme.colorScheme.background.luminance() < 0.5f
    val shape = remember(cornerRadius) { ColorOs17CardShape(cornerRadius, cornerRadius, preferenceGroup = false) }
    val fillBrush = remember(tintColor, isDark, softTinted) {
        if (softTinted) {
            Brush.linearGradient(
                listOf(
                    tintColor.copy(alpha = if (isDark) 0.16f else 0.12f),
                    tintColor.copy(alpha = if (isDark) 0.16f else 0.12f),
                ),
            )
        } else {
            Brush.linearGradient(
                listOf(
                    tintColor,
                    tintColor.copy(alpha = 0.88f),
                ),
            )
        }
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(fillBrush, shape),
        contentAlignment = Alignment.Center,
        content = content,
    )
}
