package com.oneplus.newcolorxpsc.ui

import android.app.WallpaperColors
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.oneplus.coloros17.ui.bottombar.ColorOsDropdownPopup
import com.oneplus.coloros17.ui.bottombar.ColorOsTopBarButton
import com.oneplus.coloros17.ui.components.rememberHapticClick
import com.oneplus.newcolorxpsc.system.RootAndLspHelper
import io.github.suqi8.coui.kmp.basic.DropdownEntry
import io.github.suqi8.coui.kmp.basic.DropdownItem

internal data class WallpaperGlassStyle(
    val fillBrush: Brush,
    val borderBrush: Brush,
)

@Composable
private fun rememberWallpaperGlassStyle(colors: WallpaperColors?): WallpaperGlassStyle {
    return remember(colors) {
        val primary = colors?.primaryColor?.toArgb()?.let(::Color) ?: Color(0xFF5C6BC0)
        val secondary = colors?.secondaryColor?.toArgb()?.let(::Color) ?: primary
        val isLightWallpaper = if (colors != null) {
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SoftwareUpdateContent(
    download: UpdateDownload,
    strings: AppStrings,
    onBack: () -> Unit,
) {
    val marketName = remember { RootAndLspHelper.readMarketName() }
    val hapticClick = rememberHapticClick()
    val backdrop by rememberUpdateBackdrop()
    val glassStyle = rememberWallpaperGlassStyle(backdrop.colors)
    var showMenuPopup by remember { mutableStateOf(false) }

    val fontScale = LocalConfiguration.current.fontScale
    val versionLabel = RootAndLspHelper.appVersionLabel
    BackHandler {
        onBack()
    }

    val popupEntries = remember(strings, marketName, versionLabel) {
        DropdownEntry(
            items = listOf(
                DropdownItem(text = "NewColorXPsc $versionLabel", enabled = true, selected = false),
                DropdownItem(text = Build.DISPLAY, enabled = true, selected = false),
                DropdownItem(text = "ColorOS ${RootAndLspHelper.readColorOsLabel()}", enabled = true, selected = false),
                DropdownItem(text = marketName, enabled = true, selected = false),
                DropdownItem(text = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})", enabled = true, selected = false),
                DropdownItem(text = strings.softwareUpdateTitle, enabled = true, selected = false),
            ),
        )
    }

    val primaryTextColor = Color.White
    val secondaryTextColor = Color.White.copy(alpha = 0.88f)
    val textShadow = remember {
        Shadow(color = Color.Black.copy(alpha = 0.4f), offset = Offset(0f, 2f), blurRadius = 10f)
    }
    val fallback = remember(backdrop.colors) {
        val tint = backdrop.colors?.primaryColor?.toArgb()?.let(::Color) ?: Color(0xFF36578B)
        Brush.verticalGradient(listOf(lerp(Color(0xFF101522), tint.copy(alpha = 1f), .68f), Color(0xFF101522)))
    }
    val scrim = remember {
        Brush.verticalGradient(
            0f to Color.Black.copy(alpha = 0.32f),
            0.5f to Color.Black.copy(alpha = 0.20f),
            1f to Color.Black.copy(alpha = 0.62f),
        )
    }
    Box(modifier = Modifier.fillMaxSize().background(fallback)) {
        backdrop.image?.let {
            Image(it, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
        Box(Modifier.fillMaxSize().background(scrim))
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
                        .widthIn(max = 840.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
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
                                contentDescription = lStr("Назад", "Back", "Артҡа", "返回"),
                                tint = primaryTextColor,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Text(
                            text = strings.softwareUpdateTitle,
                            color = primaryTextColor,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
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
                                contentDescription = lStr("Сведения", "Details", "Мәғлүмәт", "详情"),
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
                        .widthIn(max = 640.dp)
                        .fillMaxWidth()
                        .weight(1f),
                ) {
                    val panelPadding = if (maxHeight < 420.dp) 12.dp else 28.dp
                    val layout = updateLayout(maxWidth.value.toInt(), maxHeight.value.toInt(), fontScale)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .heightIn(min = maxHeight),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = layout.topDp.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = "17",
                                color = primaryTextColor,
                                fontSize = layout.numberSp.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = (-4).sp,
                                lineHeight = (layout.numberSp + 4).sp,
                            )
                            Text(
                                text = "NewColorXPsc",
                                color = primaryTextColor,
                                fontSize = layout.nameSp.sp,
                                textAlign = TextAlign.Center,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = (-0.5).sp,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = marketName,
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
                                    vertical = panelPadding,
                                ),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            UpdatePanel(strings, download, primaryTextColor, secondaryTextColor, glassStyle)
                        }
                    }
                }
            }
        }
    }
}
