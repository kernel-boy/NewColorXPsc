package com.oneplus.coloros17.ui.components

import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.oneplus.coloros17.ui.bottombar.ColorOsTopBarButton
import com.oneplus.coloros17.ui.glass.LiquidGlassShaders
import com.oneplus.coloros17.ui.theme.ColorOS17Theme
import io.github.suqi8.coui.kmp.basic.Switch as CouiSwitch

/**
 * ColorOS 17 Large Title Top Bar with circular glass action buttons.
 */
@Composable
fun ColorOS17TopBar(
    title: String,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val tokens = ColorOS17Theme.tokens
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 20.dp, end = 16.dp, top = 14.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = title,
            color = tokens.textPrimary,
            fontSize = 30.sp,
            fontWeight = FontWeight.Normal,
            letterSpacing = (-0.5).sp,
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = actions,
        )
    }
}

/**
 * Circular glass icon button for top app bar actions.
 */
@Composable
fun ColorOS17GlassIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = ColorOS17Theme.tokens.textPrimary,
) {
    ColorOsTopBarButton(
        onClick = onClick,
        modifier = modifier,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(20.dp),
        )
    }
}

/**
 * Pill-shaped ColorOS 17 Search Bar.
 */
@Composable
fun ColorOS17SearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    val tokens = ColorOS17Theme.tokens
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(CircleShape)
            .background(tokens.surfaceCard, CircleShape)
            .border(0.5.dp, tokens.divider, CircleShape)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = null,
            tint = tokens.textSummary,
            modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (query.isEmpty()) {
                Text(
                    text = placeholder,
                    color = tokens.textSummary,
                    fontSize = 15.sp,
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = TextStyle(
                    color = tokens.textPrimary,
                    fontSize = 15.sp,
                ),
                cursorBrush = SolidColor(tokens.primary),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/**
 * ColorOS 17 Switch with tail-drag thumb stretch and 383ms CubicBezier(0.3, 0, 0.1, 1) easing.
 */
@Composable
fun ColorOS17Switch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    CouiSwitch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        enabled = enabled,
    )
}

/**
 * ColorOS 17 SeekBar (C17SeekBar) with AGSL SpotLight shader that follows finger touch & drag,
 * plus track-grow (183ms) and thumb-scale spring (dampingRatio = 1f, stiffness = 987f).
 */
@Composable
fun ColorOS17SpotlightSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val tokens = ColorOS17Theme.tokens
    val clampedValue = value.coerceIn(0f, 1f)

    var isPressed by remember { mutableStateOf(false) }
    var touchX by remember { mutableFloatStateOf(0f) }

    val animatedProgress by animateFloatAsState(
        targetValue = clampedValue,
        animationSpec = spring(
            dampingRatio = 0.96f,
            stiffness = if (isPressed) 1755f else 322f,
        ),
        label = "C17SeekBarValue",
    )
    val trackGrow by animateFloatAsState(
        targetValue = if (isPressed) 1f else 0f,
        animationSpec = tween(durationMillis = 183),
        label = "C17SeekBarTrackGrow",
    )
    val thumbScale by animateFloatAsState(
        targetValue = if (isPressed) 1.3333334f else 1f,
        animationSpec = spring(dampingRatio = 1f, stiffness = 987f),
        label = "C17SeekBarThumbScale",
    )
    val spotLightAlpha by animateFloatAsState(
        targetValue = if (enabled && isPressed) 1f else 0f,
        animationSpec = spring(
            dampingRatio = 1f,
            stiffness = if (isPressed) 1755f else 247f,
        ),
        label = "C17SeekBarSpotLight",
    )
    val activeColor by animateColorAsState(
        targetValue = if (enabled) tokens.primary else tokens.primary.copy(alpha = 0.35f),
        animationSpec = tween(183),
        label = "C17SeekBarFg",
    )

    val spotLightShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(LiquidGlassShaders.SPOTLIGHT_AGSL) }.getOrNull()
        } else {
            null
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .then(
                if (enabled) {
                    Modifier.pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            isPressed = true
                            touchX = down.position.x
                            onValueChange((down.position.x / size.width).coerceIn(0f, 1f))
                            drag(down.id) { change ->
                                change.consume()
                                touchX = change.position.x
                                onValueChange((change.position.x / size.width).coerceIn(0f, 1f))
                            }
                            isPressed = false
                        }
                    }
                } else {
                    Modifier
                },
            ),
    ) {
        val trackHeight = (6.dp.toPx() + 6.dp.toPx() * trackGrow)
        val trackTop = (size.height - trackHeight) * 0.5f
        val corner = CornerRadius(trackHeight * 0.5f, trackHeight * 0.5f)

        // Inactive track
        drawRoundRect(
            color = tokens.surfaceCard,
            topLeft = Offset(0f, trackTop),
            size = Size(size.width, trackHeight),
            cornerRadius = corner,
        )

        // Active fill
        val activeWidth = (size.width * animatedProgress).coerceAtLeast(trackHeight)
        drawRoundRect(
            color = activeColor,
            topLeft = Offset(0f, trackTop),
            size = Size(activeWidth, trackHeight),
            cornerRadius = corner,
        )

        // Touch-reactive AGSL SpotLight overlay
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            spotLightShader != null &&
            spotLightAlpha > 0.01f
        ) {
            spotLightShader.setFloatUniform(
                "u_lightPosAndHeight",
                touchX,
                size.height * 0.5f,
                size.height * 2.2f,
                spotLightAlpha,
            )
            spotLightShader.setFloatUniform("u_lightColorAndAmbient", 1f, 1f, 1f, 0.18f)
            spotLightShader.setFloatUniform("u_lightingParams", 0.85f, 32f, 0.04f, 1f)
            spotLightShader.setFloatUniform("resolution", size.width, size.height)
            drawRoundRect(
                brush = ShaderBrush(spotLightShader),
                topLeft = Offset(0f, trackTop),
                size = Size(size.width, trackHeight),
                cornerRadius = corner,
            )
        }

        // Thumb
        val thumbRadius = 9.dp.toPx() * thumbScale
        val thumbX = (size.width * animatedProgress).coerceIn(thumbRadius, size.width - thumbRadius)
        val center = Offset(thumbX, size.height * 0.5f)
        drawCircle(Color.White, thumbRadius, center)
        if (!tokens.isDark) {
            val rim = 1.dp.toPx()
            drawCircle(
                color = Color(0xFFBEC4CC),
                radius = thumbRadius - rim / 2,
                center = center,
                style = androidx.compose.ui.graphics.drawscope.Stroke(rim),
            )
        }
    }
}
