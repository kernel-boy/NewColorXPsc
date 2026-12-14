package com.oneplus.coloros17.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.theme.darkColorScheme
import io.github.suqi8.coui.kmp.theme.lightColorScheme

val LocalColorOS17Tokens = staticCompositionLocalOf { ColorOS17DarkTokens }

object ColorOS17Theme {
    val tokens: ColorOS17Tokens
        @Composable
        @ReadOnlyComposable
        get() = LocalColorOS17Tokens.current
}

@Composable
fun ColorOS17Theme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val tokens = if (darkTheme) ColorOS17DarkTokens else ColorOS17LightTokens
    val couiColors = if (darkTheme) {
        darkColorScheme(
            primary = tokens.primary,
            onPrimary = tokens.onPrimary,
            surface = tokens.surfacePage,
            surfaceVariant = tokens.surfaceCard,
            surfaceContainer = tokens.surfaceCard,
            dividerLine = tokens.divider,
        )
    } else {
        lightColorScheme(
            primary = tokens.primary,
            onPrimary = tokens.onPrimary,
            surface = tokens.surfacePage,
            surfaceVariant = tokens.surfaceCard,
            surfaceContainer = tokens.surfaceCard,
            dividerLine = tokens.divider,
        )
    }

    CompositionLocalProvider(LocalColorOS17Tokens provides tokens) {
        COUITheme(colors = couiColors, content = content)
    }
}
