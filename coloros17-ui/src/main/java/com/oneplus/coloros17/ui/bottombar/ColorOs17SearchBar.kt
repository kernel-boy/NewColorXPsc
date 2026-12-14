package com.oneplus.coloros17.ui.bottombar

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.oneplus.coloros17.ui.components.rememberHapticClick
import com.oneplus.coloros17.ui.theme.ColorOS17Theme
import io.github.suqi8.coui.kmp.theme.COUITheme
import kotlin.math.roundToInt

/**
 * ColorOS 17 Liquid Glass SearchBar:
 * - 40.dp capsule height with continuous spotlight and stretch spring feedback
 * - Inner 36.dp search glyph (0.541 alpha) and animated clear button when query is non-empty
 * - Smooth sliding circular Close capsule in a single custom Layout pass without animateContentSize jank.
 */
@Composable
fun ColorOs17SearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    cancelText: String = "Cancel",
) {
    val tokens = ColorOS17Theme.tokens
    val effects = LocalAppVisualEffects.current
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val hapticClick = rememberHapticClick()
    val darkTheme = COUITheme.colorScheme.background.luminance() < 0.5f
    val fallbackColor = ColorOsToolbarGlass.fallbackColor(
        COUITheme.colorScheme.surfaceContainer,
        COUITheme.colorScheme.surface,
    )
    val host = LocalView.current
    val density = LocalDensity.current.density

    val searchMotion = remember(density) { ColorOsTopBarMotion(density) }
    val searchRedraw = remember { mutableIntStateOf(0) }
    val searchSpotlight = remember(host) {
        ColorOsSpotlightRenderer(host, ColorOsSpotlightRenderer.Style.SearchBar, darkTheme) {
            searchRedraw.intValue++
        }
    }

    val cancelMotion = remember(density) { ColorOsTopBarMotion(density) }
    val cancelRedraw = remember { mutableIntStateOf(0) }
    val cancelSpotlight = remember(host) {
        ColorOsSpotlightRenderer(host, ColorOsSpotlightRenderer.Style.TopBarButton, darkTheme) {
            cancelRedraw.intValue++
        }
    }

    SideEffect {
        searchSpotlight.updateAppearance(darkTheme = darkTheme)
        cancelSpotlight.updateAppearance(darkTheme = darkTheme)
    }
    DisposableEffect(searchMotion, searchSpotlight, cancelMotion, cancelSpotlight) {
        onDispose {
            searchMotion.dispose()
            searchSpotlight.cancel()
            cancelMotion.dispose()
            cancelSpotlight.cancel()
        }
    }

    var isFocused by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val showCancel = isFocused || query.isNotEmpty()
    val cancelProgress by animateFloatAsState(
        targetValue = if (showCancel) 1f else 0f,
        animationSpec = spring(
            dampingRatio = 0.75f,
            stiffness = 157.91367f,
            visibilityThreshold = 1e-6f,
        ),
        label = "searchCancelProgress",
    )

    val secondaryTint = if (darkTheme) {
        Color.White.copy(alpha = 0.541f)
    } else {
        Color.Black.copy(alpha = 0.541f)
    }
    val cancelSlideOffsetPx = with(LocalDensity.current) { 20.dp.toPx() }

    Layout(
        modifier = modifier
            .fillMaxWidth()
            .height(40.dp),
        content = {
            // Child 0: Liquid Glass Search Capsule
            Box(
                modifier = Modifier
                    .height(40.dp)
                    .graphicsLayer {
                        scaleX = searchMotion.scaleX
                        scaleY = searchMotion.scaleY
                        translationX = searchMotion.translationX
                        translationY = searchMotion.translationY
                    }
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {
                        focusRequester.requestFocus()
                        keyboard?.show()
                    }
                    .pointerInput(searchMotion, searchSpotlight) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                            val tracker = VelocityTracker()
                            tracker.addPosition(down.uptimeMillis, down.position)
                            var lastPosition = down.position
                            var releasedNormally = false
                            searchMotion.begin()
                            searchSpotlight.onDown(down.position.x, down.position.y)
                            try {
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    lastPosition = change.position
                                    tracker.addPosition(change.uptimeMillis, lastPosition)
                                    if (!change.pressed) {
                                        releasedNormally = true
                                        searchSpotlight.onUp(lastPosition.x, lastPosition.y)
                                        break
                                    }
                                    val delta = lastPosition - down.position
                                    searchMotion.move(delta, size)
                                    searchSpotlight.onMove(lastPosition.x, lastPosition.y)
                                }
                            } finally {
                                val velocity = if (releasedNormally) tracker.calculateVelocity() else null
                                searchMotion.release(
                                    size,
                                    velocity?.let { Offset(it.x, it.y) } ?: Offset.Zero,
                                )
                                searchSpotlight.onUp(lastPosition.x, lastPosition.y)
                            }
                        }
                    },
                contentAlignment = Alignment.CenterStart,
            ) {
                AndroidView(
                    factory = { context ->
                        ColorOsTopBarMaterialView(
                            context = context,
                            darkTheme = darkTheme,
                            fallbackColor = fallbackColor.toArgb(),
                            searchCapsule = true,
                            nativeBlurEnabled = effects.backgroundBlur,
                            outlineEnabled = effects.outline,
                        )
                    },
                    update = { view ->
                        view.updateAppearance(darkTheme, fallbackColor.toArgb(), effects.backgroundBlur)
                    },
                    modifier = Modifier.fillMaxSize(),
                )

                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 8.dp, end = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier.size(32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = secondaryTint,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 2.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (query.isEmpty()) {
                            Text(
                                text = placeholder,
                                color = secondaryTint,
                                fontSize = 15.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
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
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester)
                                .onFocusChanged { isFocused = it.isFocused },
                        )
                    }
                }

                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .onSizeChanged { searchSpotlight.onSizeChanged(it.width, it.height) },
                ) {
                    searchRedraw.intValue
                    if (effects.backgroundBlur) searchSpotlight.draw(drawContext.canvas.nativeCanvas)
                }
            }

            // Child 1: Compact circular Liquid Glass Close button (40.dp)
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .graphicsLayer {
                        val p = cancelProgress.coerceIn(0f, 1f)
                        val s = (p * 0.5f) + 0.5f
                        translationX = (1f - p) * cancelSlideOffsetPx + cancelMotion.translationX
                        translationY = cancelMotion.translationY
                        scaleX = s * cancelMotion.scaleX
                        scaleY = s * cancelMotion.scaleY
                        alpha = p
                    }
                    .clip(CircleShape)
                    .clickable(
                        enabled = cancelProgress > 0.05f,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {
                        hapticClick()
                        onQueryChange("")
                        focusManager.clearFocus()
                        keyboard?.hide()
                    }
                    .pointerInput(cancelMotion, cancelSpotlight) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                            val tracker = VelocityTracker()
                            tracker.addPosition(down.uptimeMillis, down.position)
                            var lastPosition = down.position
                            var releasedNormally = false
                            cancelMotion.begin()
                            cancelSpotlight.onDown(down.position.x, down.position.y)
                            try {
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    lastPosition = change.position
                                    tracker.addPosition(change.uptimeMillis, lastPosition)
                                    if (!change.pressed) {
                                        releasedNormally = true
                                        cancelSpotlight.onUp(lastPosition.x, lastPosition.y)
                                        break
                                    }
                                    val delta = lastPosition - down.position
                                    cancelMotion.move(delta, size)
                                    cancelSpotlight.onMove(lastPosition.x, lastPosition.y)
                                }
                            } finally {
                                val velocity = if (releasedNormally) tracker.calculateVelocity() else null
                                cancelMotion.release(
                                    size,
                                    velocity?.let { Offset(it.x, it.y) } ?: Offset.Zero,
                                )
                                cancelSpotlight.onUp(lastPosition.x, lastPosition.y)
                            }
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                AndroidView(
                    factory = { context ->
                        ColorOsTopBarMaterialView(
                            context = context,
                            darkTheme = darkTheme,
                            fallbackColor = fallbackColor.toArgb(),
                            searchCapsule = false,
                            nativeBlurEnabled = effects.backgroundBlur,
                            outlineEnabled = effects.outline,
                        )
                    },
                    update = { view ->
                        view.updateAppearance(darkTheme, fallbackColor.toArgb(), effects.backgroundBlur)
                    },
                    modifier = Modifier.fillMaxSize(),
                )
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = cancelText,
                    tint = tokens.textPrimary,
                    modifier = Modifier.size(20.dp),
                )
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .onSizeChanged { cancelSpotlight.onSizeChanged(it.width, it.height) },
                ) {
                    cancelRedraw.intValue
                    if (effects.backgroundBlur) cancelSpotlight.draw(drawContext.canvas.nativeCanvas)
                }
            }
        },
    ) { measurables, constraints ->
        val totalWidth = constraints.maxWidth
        val heightPx = 40.dp.roundToPx()
        val gapPx = 10.dp.roundToPx()

        val cancelPlaceable = measurables[1].measure(Constraints.fixed(heightPx, heightPx))
        val p = cancelProgress.coerceIn(0f, 1f)
        val reservedPx = ((cancelPlaceable.width + gapPx) * p).roundToInt()
        val searchWidth = (totalWidth - reservedPx).coerceAtLeast(1)
        val searchPlaceable = measurables[0].measure(
            Constraints.fixed(width = searchWidth, height = heightPx),
        )

        layout(totalWidth, heightPx) {
            searchPlaceable.placeRelative(0, 0)
            if (p > 0.001f) {
                cancelPlaceable.placeRelative(searchWidth + gapPx, 0)
            }
        }
    }
}
