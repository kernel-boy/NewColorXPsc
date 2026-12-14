package com.oneplus.coloros17.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.oneplus.coloros17.ui.bottombar.ColorOs17CardShape
import io.github.suqi8.coui.kmp.basic.BasicComponent
import io.github.suqi8.coui.kmp.basic.CardDefaults
import io.github.suqi8.coui.kmp.basic.HorizontalDivider
import io.github.suqi8.coui.kmp.basic.SmallTitle
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.theme.LocalContentColor

object ColorOsSettingsTokens {
    val RowInsideMargin = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
    val DividerThickness = 0.33.dp
    val DividerCardInset = 16.dp
    val PreferenceCardCornerRadius = 24.dp
}

@Composable
fun SettingsSection(title: String) {
    SmallTitle(text = title)
}

@Composable
fun SettingsGroup(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = ColorOsSettingsTokens.PreferenceCardCornerRadius,
    bottomPadding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = CardDefaults.defaultColors()
    val shape = remember(cornerRadius) { ColorOs17CardShape(cornerRadius, cornerRadius, preferenceGroup = true) }
    CompositionLocalProvider(LocalContentColor provides colors.contentColor) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = bottomPadding)
                .clip(shape)
                .background(colors.color, shape),
            content = content,
        )
    }
}

@Composable
fun SettingsDivider() {
    val dividerColor = if (COUITheme.colorScheme.background.luminance() < 0.5f) {
        Color(0x33FFFFFF)
    } else {
        Color(0x1A000000)
    }
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = ColorOsSettingsTokens.DividerCardInset),
        thickness = ColorOsSettingsTokens.DividerThickness,
        color = dividerColor,
    )
}

@Composable
fun SettingsCardRow(
    title: String,
    summary: String = "",
    trailing: String? = null,
    onClick: (() -> Unit)? = null,
    showArrow: Boolean = false,
    leadingContent: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
) {
    val rowModifier = if (enabled) {
        Modifier
    } else {
        Modifier.semantics(mergeDescendants = true) { disabled() }
    }
    val rowSummary = summary.takeIf { it.isNotBlank() }
    val hapticClick = rememberHapticClick()
    val wrappedClick: (() -> Unit)? = onClick?.let { cb ->
        {
            hapticClick()
            cb()
        }
    }
    val startAction = leadingContent?.let { content ->
        @Composable { content() }
    }

    when {
        trailing != null -> BasicComponent(
            modifier = rowModifier,
            enabled = enabled,
            title = title,
            summary = rowSummary,
            startAction = startAction,
            insideMargin = ColorOsSettingsTokens.RowInsideMargin,
            endActions = {
                Text(text = trailing, color = COUITheme.colorScheme.onSurfaceVariantActions)
                if (showArrow) {
                    Spacer(Modifier.width(8.dp))
                    SettingsJumpArrow(enabled = enabled)
                }
            },
            onClick = wrappedClick,
        )
        showArrow -> BasicComponent(
            modifier = rowModifier,
            enabled = enabled,
            title = title,
            summary = rowSummary,
            startAction = startAction,
            insideMargin = ColorOsSettingsTokens.RowInsideMargin,
            endActions = { SettingsJumpArrow(enabled = enabled) },
            onClick = wrappedClick,
        )
        else -> BasicComponent(
            modifier = rowModifier,
            enabled = enabled,
            title = title,
            summary = rowSummary,
            startAction = startAction,
            insideMargin = ColorOsSettingsTokens.RowInsideMargin,
            onClick = wrappedClick,
        )
    }
}

@Composable
fun SettingsSwitchPreference(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    title: String,
    modifier: Modifier = Modifier,
    summary: String? = null,
    startAction: @Composable (() -> Unit)? = null,
    endActions: @Composable RowScope.() -> Unit = {},
    holdDownState: Boolean = false,
    enabled: Boolean = true,
) {
    var switchPressed by remember { mutableStateOf(false) }
    val currentOnCheckedChange = rememberHapticToggle(onCheckedChange)

    BasicComponent(
        modifier = modifier,
        insideMargin = ColorOsSettingsTokens.RowInsideMargin,
        title = title,
        summary = summary?.takeIf { it.isNotBlank() },
        startAction = startAction,
        endActions = {
            Row(
                modifier = Modifier
                    .padding(end = 8.dp)
                    .align(Alignment.CenterVertically)
                    .weight(1f, fill = false),
            ) {
                endActions()
            }
            ColorOsSwitch(
                checked = checked,
                onCheckedChange = currentOnCheckedChange.takeIf { enabled },
                enabled = enabled,
                onPressStateChange = { switchPressed = it },
            )
        },
        onClick = { if (enabled) currentOnCheckedChange(!checked) },
        role = Role.Switch,
        holdDownState = holdDownState || switchPressed,
        enabled = enabled,
    )
}

@Composable
private fun SettingsJumpArrow(enabled: Boolean = true) {
    val direction = LocalLayoutDirection.current
    val tint = COUITheme.colorScheme.onSurfaceVariantActions.let {
        if (enabled) it else it.copy(alpha = it.alpha * 0.38f)
    }
    Canvas(
        modifier = Modifier
            .size(width = 12.dp, height = 24.dp)
            .graphicsLayer(scaleX = if (direction == LayoutDirection.Rtl) -1f else 1f),
    ) {
        val scaleX = size.width / 12f
        val scaleY = size.height / 24f
        val path = Path().apply {
            moveTo(5f * scaleX, 6f * scaleY)
            lineTo(10.646f * scaleX, 11.646f * scaleY)
            cubicTo(
                10.842f * scaleX,
                11.842f * scaleY,
                10.842f * scaleX,
                12.158f * scaleY,
                10.646f * scaleX,
                12.354f * scaleY,
            )
            lineTo(5f * scaleX, 18f * scaleY)
        }
        drawPath(
            path = path,
            color = tint,
            style = Stroke(
                width = 1.4.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
        )
    }
}
