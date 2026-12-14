package com.oneplus.coloros17.ui.bottombar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import io.github.suqi8.coui.kmp.basic.COUIScrollBehavior
import io.github.suqi8.coui.kmp.basic.Scaffold
import io.github.suqi8.coui.kmp.basic.TopAppBar
import io.github.suqi8.coui.kmp.basic.rememberTopAppBarState
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.utils.overScrollVertical
import kotlin.math.roundToInt

/**
 * Collapsing TopAppBar with progressive top blur and COUI overscroll scrollable scaffold.
 */
@Composable
fun ColorOs17ScrollableScaffold(
    title: String,
    modifier: Modifier = Modifier,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    horizontalPadding: Dp = 0.dp,
    verticalSpacing: Dp = 0.dp,
    bottomContentPadding: Dp = 104.dp,
    maxContentWidth: Dp = 760.dp,
    containerColor: Color = Color.Unspecified,
    listState: LazyListState = rememberLazyListState(),
    content: LazyListScope.() -> Unit,
) {
    val topAppBarState = rememberTopAppBarState()
    val scrollBehavior = COUIScrollBehavior(state = topAppBarState)
    val effects = LocalAppVisualEffects.current
    val resolvedSurface = if (containerColor != Color.Unspecified) containerColor else COUITheme.colorScheme.surface
    val useNativeAppBarBlur = remember(effects.backgroundBlur) {
        effects.backgroundBlur && ColorOsAppBarBlurView.isSupported()
    }

    val chromeBlurAlpha by remember(topAppBarState, effects.backgroundBlur) {
        derivedStateOf {
            if (!effects.backgroundBlur) {
                0f
            } else {
                val scrolled = (-topAppBarState.contentOffset).coerceAtLeast(0f)
                (scrolled / 48f).coerceIn(0f, 1f)
            }
        }
    }

    val homepageBlurExtension by remember(topAppBarState) {
        derivedStateOf {
            if (topAppBarState.collapsedFraction == 1f) 14.dp else 0.dp
        }
    }

    Scaffold(
        modifier = modifier
            .background(resolvedSurface)
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = resolvedSurface,
        popupHost = {},
        topBar = {
            BlurredChromeBar(
                useNativeAppBarBlur = useNativeAppBarBlur,
                effectAlpha = chromeBlurAlpha,
                effectExtension = homepageBlurExtension,
                effectTopOffsetPx = { topAppBarState.heightOffset },
            ) {
                TopAppBar(
                    title = title,
                    largeTitle = title,
                    scrollBehavior = scrollBehavior,
                    color = if (useNativeAppBarBlur || chromeBlurAlpha > 0f) Color.Transparent else resolvedSurface,
                    showDivider = false,
                    navigationIcon = navigationIcon,
                    actions = actions,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
    ) { innerPadding ->
        val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val safeHorizontal = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(safeHorizontal)
                .imePadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = maxContentWidth)
                    .overScrollVertical(),
                contentPadding = PaddingValues(
                    start = horizontalPadding,
                    top = innerPadding.calculateTopPadding() + 12.dp,
                    end = horizontalPadding,
                    bottom = bottomContentPadding + navBottom,
                ),
                verticalArrangement = Arrangement.spacedBy(verticalSpacing),
                content = content,
            )
        }
    }
}

@Composable
private fun BlurredChromeBar(
    useNativeAppBarBlur: Boolean,
    modifier: Modifier = Modifier,
    effectAlpha: Float = 1f,
    effectExtension: Dp = 0.dp,
    effectTopOffsetPx: () -> Float = { 0f },
    content: @Composable () -> Unit,
) {
    val surface = COUITheme.colorScheme.surface
    val isDark = surface.luminance() < 0.5f
    val nativeToolbarBase = if (isDark) Color.Black else Color(0xFFF0F1F2)
    val tintBrush = remember(isDark, surface) {
        if (isDark) {
            Brush.verticalGradient(
                0f to nativeToolbarBase.copy(alpha = 0.88f),
                0.7f to nativeToolbarBase.copy(alpha = 0.52f),
                1f to nativeToolbarBase.copy(alpha = 0f),
            )
        } else {
            Brush.verticalGradient(
                0f to nativeToolbarBase.copy(alpha = 0.94f),
                0.65f to nativeToolbarBase.copy(alpha = 0.72f),
                1f to nativeToolbarBase.copy(alpha = 0f),
            )
        }
    }

    Box(modifier = modifier) {
        if (effectAlpha > 0f) {
            val effectModifier = Modifier
                .matchParentSize()
                .appBarEffectBounds(effectExtension, effectTopOffsetPx)
            if (useNativeAppBarBlur) {
                AndroidView(
                    factory = { context ->
                        ColorOsAppBarBlurView(
                            context = context,
                            darkTheme = isDark,
                            baseColor = surface.toArgb(),
                        ).apply {
                            updateAppearance(isDark, surface.toArgb(), effectAlpha)
                        }
                    },
                    update = { view ->
                        view.updateAppearance(isDark, surface.toArgb(), effectAlpha)
                    },
                    modifier = effectModifier,
                )
            } else {
                // Lightweight translucent COUI scrim without offscreen RenderEffect double-pass on ColorOS 13-16 (Ace 2)
                Box(
                    modifier = effectModifier
                        .graphicsLayer { alpha = effectAlpha.coerceIn(0f, 1f) }
                        .background(tintBrush),
                )
            }
        }
        content()
    }
}

private fun Modifier.appBarEffectBounds(
    extension: Dp,
    topOffsetPx: () -> Float,
): Modifier = layout { measurable, constraints ->
    val extensionPx = extension.roundToPx()
    val baseHeight = if (constraints.hasBoundedHeight) constraints.maxHeight else constraints.minHeight
    val offsetPx = topOffsetPx().roundToInt().coerceAtMost(0)
    val extendedHeight = (baseHeight - offsetPx + extensionPx).coerceAtLeast(0)
    val placeable = measurable.measure(
        constraints.copy(
            minHeight = extendedHeight,
            maxHeight = extendedHeight,
        ),
    )
    layout(
        width = constraints.maxWidth,
        height = baseHeight,
    ) {
        placeable.placeRelative(0, offsetPx)
    }
}
