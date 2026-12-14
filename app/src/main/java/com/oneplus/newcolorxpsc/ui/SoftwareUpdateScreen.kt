package com.oneplus.newcolorxpsc.ui

import android.app.WallpaperColors
import android.app.WallpaperManager
import android.graphics.Bitmap
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.oneplus.coloros17.ui.bottombar.ColorOsDropdownPopup
import com.oneplus.coloros17.ui.bottombar.ColorOsTopBarButton
import com.oneplus.coloros17.ui.components.rememberHapticClick
import com.oneplus.coloros17.ui.theme.ColorOS17Theme
import com.oneplus.newcolorxpsc.system.DeviceDiagnostics
import com.oneplus.newcolorxpsc.system.RootAndLspHelper
import io.github.suqi8.coui.kmp.basic.DropdownEntry
import io.github.suqi8.coui.kmp.basic.DropdownItem

private data class WallpaperGlassStyle(
    val fillBrush: Brush,
    val borderBrush: Brush,
)

@Composable
private fun rememberWallpaperGlassStyle(useWhiteFallbackBg: Boolean): WallpaperGlassStyle {
    val context = LocalContext.current
    return remember(context, useWhiteFallbackBg) {
        if (useWhiteFallbackBg) {
            return@remember WallpaperGlassStyle(
                fillBrush = Brush.verticalGradient(listOf(Color(0xFFF2F3F5), Color(0xFFE7E9EE))),
                borderBrush = Brush.linearGradient(listOf(Color(0x18000000), Color(0x10000000))),
            )
        }
        val colors = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                val wm = WallpaperManager.getInstance(context)
                wm.getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
                    ?: wm.getWallpaperColors(WallpaperManager.FLAG_LOCK)
            } else {
                null
            }
        }.getOrNull()

        val primary = colors?.primaryColor?.toArgb()?.let(::Color) ?: Color(0xFF5C6BC0)
        val secondary = colors?.secondaryColor?.toArgb()?.let(::Color) ?: primary
        val isLightWallpaper = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1 && colors != null) {
            (colors.colorHints and WallpaperColors.HINT_SUPPORTS_DARK_TEXT) != 0
        } else {
            false
        }

        val glassTop = lerp(primary, if (isLightWallpaper) Color.White else Color(0xFF1F232C), 0.36f)
            .copy(alpha = if (isLightWallpaper) 0.44f else 0.36f)
        val glassBottom = lerp(secondary, if (isLightWallpaper) Color.White else Color(0xFF10131A), 0.46f)
            .copy(alpha = if (isLightWallpaper) 0.34f else 0.28f)

        val rimStart = Color.White.copy(alpha = if (isLightWallpaper) 0.75f else 0.56f)
        val rimMid = lerp(primary, Color.White, 0.55f).copy(alpha = 0.24f)
        val rimEnd = Color.White.copy(alpha = if (isLightWallpaper) 0.45f else 0.30f)

        WallpaperGlassStyle(
            fillBrush = Brush.verticalGradient(listOf(glassTop, glassBottom)),
            borderBrush = Brush.linearGradient(listOf(rimStart, rimMid, rimEnd)),
        )
    }
}

/**
 * ColorOS 17 Software Update screen.
 * Uses an opaque wallpaper image layer (or clean white background on legacy/low-end devices)
 * so exiting the activity never exposes the launcher desktop behind a translucent window.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SoftwareUpdateContent(
    strings: AppStrings,
    diagnostics: DeviceDiagnostics,
    wallpaperBitmap: Bitmap? = null,
    useWhiteFallbackBg: Boolean = false,
    hasUpdate: Boolean = false,
    onDownloadPackage: () -> Unit = {},
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val tokens = ColorOS17Theme.tokens
    val hapticClick = rememberHapticClick()
    val glassStyle = rememberWallpaperGlassStyle(useWhiteFallbackBg)
    var showMenuPopup by remember { mutableStateOf(false) }

    val isTablet = LocalConfiguration.current.smallestScreenWidthDp >= 600
    val versionLabel = remember(context) { RootAndLspHelper.getAppVersionLabel(context) }
    val wallpaperImage: ImageBitmap? = remember(wallpaperBitmap) {
        wallpaperBitmap?.asImageBitmap()
    }

    BackHandler {
        onBack()
    }

    val popupEntries = remember(strings, diagnostics, versionLabel) {
        DropdownEntry(
            items = listOf(
                DropdownItem(text = "NewColorXPsc $versionLabel", enabled = true, selected = false),
                DropdownItem(text = diagnostics.buildDisplayId, enabled = true, selected = false),
                DropdownItem(text = "ColorOS ${diagnostics.colorOsVersion}", enabled = true, selected = false),
                DropdownItem(text = diagnostics.marketName, enabled = true, selected = false),
                DropdownItem(text = "Android ${diagnostics.androidVersion} (API ${diagnostics.apiLevel})", enabled = true, selected = false),
                DropdownItem(text = strings.softwareUpdateTitle, enabled = true, selected = false),
            ),
        )
    }

    val primaryTextColor = if (useWhiteFallbackBg) Color(0xFF1A1C1E) else Color.White
    val secondaryTextColor = if (useWhiteFallbackBg) Color(0xFF5F6368) else Color.White.copy(alpha = 0.84f)
    val textShadow = remember(useWhiteFallbackBg) {
        if (useWhiteFallbackBg) {
            Shadow.None
        } else {
            Shadow(
                color = Color.Black.copy(alpha = 0.28f),
                offset = Offset(0f, 2f),
                blurRadius = 10f,
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                if (useWhiteFallbackBg) {
                    Color.White
                } else {
                    Color(0xFF0E1320)
                },
            ),
    ) {
        if (!useWhiteFallbackBg) {
            if (wallpaperImage != null) {
                Image(
                    bitmap = wallpaperImage,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color(0xFF162447),
                                0.5f to Color(0xFF1F4068),
                                1f to Color(0xFF0E1320),
                            ),
                        ),
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.14f),
                            0.55f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.46f),
                        ),
                    ),
            )
        }

        CompositionLocalProvider(
            LocalTextStyle provides LocalTextStyle.current.copy(shadow = textShadow),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.statusBarsIgnoringVisibility)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                    .navigationBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (isTablet) Modifier.widthIn(max = 840.dp) else Modifier)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ColorOsTopBarButton(
                            onClick = {
                                hapticClick()
                                onBack()
                            },
                            background = {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                        .background(glassStyle.fillBrush, CircleShape)
                                        .border(1.1.dp, glassStyle.borderBrush, CircleShape),
                                )
                            },
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = null,
                                tint = primaryTextColor,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Text(
                            text = strings.softwareUpdateTitle,
                            color = primaryTextColor,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(start = 14.dp),
                        )
                    }

                    Box {
                        ColorOsTopBarButton(
                            onClick = {
                                hapticClick()
                                showMenuPopup = !showMenuPopup
                            },
                            background = {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                        .background(glassStyle.fillBrush, CircleShape)
                                        .border(1.1.dp, glassStyle.borderBrush, CircleShape),
                                )
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = null,
                                tint = primaryTextColor,
                                modifier = Modifier.size(20.dp),
                            )
                        }

                        ColorOsDropdownPopup(
                            show = showMenuPopup,
                            entry = popupEntries,
                            maxHeight = 188.dp,
                            selectionMenu = false,
                            onDismissRequest = { showMenuPopup = false },
                            onItemClick = {
                                hapticClick()
                                showMenuPopup = false
                            },
                        )
                    }
                }

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (isTablet) Modifier.widthIn(max = 640.dp) else Modifier)
                        .weight(1f),
                ) {
                    val isNarrowPhone = !isTablet && maxWidth < 340.dp
                    val heroTopPadding = when {
                        isTablet -> 64.dp
                        isNarrowPhone -> 32.dp
                        else -> 44.dp
                    }
                    val heroNumberSize = when {
                        isTablet -> 128.sp
                        isNarrowPhone -> 92.sp
                        else -> 112.sp
                    }
                    val heroLineHeight = when {
                        isTablet -> 118.sp
                        isNarrowPhone -> 86.sp
                        else -> 104.sp
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = maxHeight)
                            .then(if (isTablet) Modifier.verticalScroll(rememberScrollState()) else Modifier),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = heroTopPadding),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = "17",
                                color = primaryTextColor,
                                fontSize = heroNumberSize,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = (-4).sp,
                                lineHeight = heroLineHeight,
                            )
                            Text(
                                text = "NewColorXPsc",
                                color = primaryTextColor,
                                fontSize = if (isTablet) 32.sp else if (isNarrowPhone) 24.sp else 28.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = (-0.5).sp,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = diagnostics.marketName,
                                color = secondaryTextColor,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Normal,
                                textAlign = TextAlign.Center,
                            )
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    horizontal = 24.dp,
                                    vertical = if (isTablet) 32.dp else 28.dp,
                                ),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = strings.softwareUpdateVersionTitle,
                                color = primaryTextColor,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${diagnostics.buildDisplayId} · $versionLabel",
                                color = secondaryTextColor,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center,
                            )

                            if (hasUpdate) {
                                Spacer(modifier = Modifier.height(20.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .widthIn(max = 360.dp)
                                        .height(50.dp)
                                        .clip(CircleShape)
                                        .background(tokens.primary, CircleShape)
                                        .clickable {
                                            hapticClick()
                                            onDownloadPackage()
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = strings.softwareUpdateDownloadPackage,
                                        color = Color.White,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Medium,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
