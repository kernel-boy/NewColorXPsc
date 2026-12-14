package com.oneplus.newcolorxpsc.ui

import android.content.Context
import android.graphics.Color as AndroidColor
import android.graphics.Matrix
import android.graphics.Outline
import android.graphics.Paint
import android.graphics.SurfaceTexture
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.GradientDrawable
import android.media.MediaPlayer
import android.net.Uri
import android.view.Gravity
import android.view.Surface
import android.view.TextureView
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.GifBox
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.oneplus.coloros17.ui.bottombar.ColorOs17CardShape
import com.oneplus.coloros17.ui.bottombar.ColorOs17ScrollableScaffold
import com.oneplus.coloros17.ui.bottombar.ColorOsTopBarButton
import com.oneplus.coloros17.ui.components.SettingsDivider
import com.oneplus.coloros17.ui.components.SettingsGroup
import com.oneplus.coloros17.ui.components.SettingsSection
import com.oneplus.coloros17.ui.components.SettingsSwitchPreference
import com.oneplus.coloros17.ui.components.rememberHapticClick
import com.oneplus.coloros17.ui.components.rememberHapticTick
import com.oneplus.coloros17.ui.theme.ColorOS17Theme
import com.oneplus.newcolorxpsc.lsp.AodCustomMediaOverlay
import com.oneplus.newcolorxpsc.lsp.LspPrefs
import com.oneplus.newcolorxpsc.lsp.LspServiceBridge
import com.oneplus.newcolorxpsc.lsp.core.MediaSupport
import com.oneplus.newcolorxpsc.system.AodMediaStore
import com.oneplus.newcolorxpsc.ui.common.ModulePctSliderRow
import com.oneplus.newcolorxpsc.ui.common.StudioActionPill
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun AodEditorScreen(
    isLsposedConnected: Boolean,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val tokens = ColorOS17Theme.tokens
    val hapticClick = rememberHapticClick()
    val hapticTick = rememberHapticTick()
    val scope = rememberCoroutineScope()
    val lang = LocalAppLang.current

    var enabled by remember {
        mutableStateOf(LspServiceBridge.getBoolean(context, LspPrefs.KEY_AOD_MEDIA_LAYER_ENABLED, false))
    }
    var mediaType by remember {
        mutableStateOf(LspServiceBridge.getString(context, LspPrefs.KEY_AOD_MEDIA_LAYER_TYPE, ""))
    }
    var mediaVersion by remember {
        mutableStateOf(LspServiceBridge.getString(context, LspPrefs.KEY_AOD_MEDIA_LAYER_VERSION, ""))
    }
    var localFile by remember(mediaVersion) {
        mutableStateOf(AodMediaStore.getCurrentMediaFile(context))
    }
    var monochromeBw by remember {
        mutableStateOf(
            LspServiceBridge.getBoolean(
                context,
                LspPrefs.KEY_AOD_MEDIA_LAYER_BW,
                LspPrefs.DEFAULT_AOD_MEDIA_LAYER_BW,
            ),
        )
    }
    var contrastPct by remember {
        mutableIntStateOf(
            LspServiceBridge.getInt(
                context,
                LspPrefs.KEY_AOD_MEDIA_LAYER_CONTRAST_PCT,
                LspPrefs.DEFAULT_AOD_MEDIA_LAYER_CONTRAST_PCT,
            ),
        )
    }
    var posXPct by remember {
        mutableIntStateOf(
            LspServiceBridge.getInt(
                context,
                LspPrefs.KEY_AOD_MEDIA_LAYER_POS_X_PCT,
                LspPrefs.DEFAULT_AOD_MEDIA_LAYER_POS_X_PCT,
            ),
        )
    }
    var posYPct by remember {
        mutableIntStateOf(
            LspServiceBridge.getInt(
                context,
                LspPrefs.KEY_AOD_MEDIA_LAYER_POS_Y_PCT,
                LspPrefs.DEFAULT_AOD_MEDIA_LAYER_POS_Y_PCT,
            ),
        )
    }
    var scalePct by remember {
        mutableIntStateOf(
            LspServiceBridge.getInt(
                context,
                LspPrefs.KEY_AOD_MEDIA_LAYER_SCALE_PCT,
                LspPrefs.DEFAULT_AOD_MEDIA_LAYER_SCALE_PCT,
            ),
        )
    }
    var opacityPct by remember {
        mutableIntStateOf(
            LspServiceBridge.getInt(
                context,
                LspPrefs.KEY_AOD_MEDIA_LAYER_OPACITY_PCT,
                LspPrefs.DEFAULT_AOD_MEDIA_LAYER_OPACITY_PCT,
            ),
        )
    }
    var cornerDp by remember {
        mutableIntStateOf(
            LspServiceBridge.getInt(
                context,
                LspPrefs.KEY_AOD_MEDIA_LAYER_CORNER_DP,
                LspPrefs.DEFAULT_AOD_MEDIA_LAYER_CORNER_DP,
            ),
        )
    }
    var vignette by remember {
        mutableStateOf(
            LspServiceBridge.getBoolean(
                context,
                LspPrefs.KEY_AOD_MEDIA_LAYER_VIGNETTE,
                LspPrefs.DEFAULT_AOD_MEDIA_LAYER_VIGNETTE,
            ),
        )
    }
    var behindClock by remember {
        mutableStateOf(
            LspServiceBridge.getBoolean(
                context,
                LspPrefs.KEY_AOD_MEDIA_LAYER_BEHIND_CLOCK,
                LspPrefs.DEFAULT_AOD_MEDIA_LAYER_BEHIND_CLOCK,
            ),
        )
    }

    var importing by remember { mutableStateOf(false) }
    var isDragging by remember { mutableStateOf(false) }

    val handleImportUri: (Uri?) -> Unit = { uri ->
        if (uri != null && !importing) {
            importing = true
            scope.launch {
                val result = AodMediaStore.importUri(context, uri)
                importing = false
                if (result.ok) {
                    mediaType = result.mediaType
                    mediaVersion = LspServiceBridge.getString(
                        context,
                        LspPrefs.KEY_AOD_MEDIA_LAYER_VERSION,
                        System.currentTimeMillis().toString(),
                    )
                    enabled = true
                    localFile = result.file
                    hapticClick()
                    Toast.makeText(
                        context,
                        tr(lang, "Медиа прикреплено к AOD", "Media attached to AOD", "Медиа AOD-ҡа беркетелде", "已将媒体应用到息屏显示"),
                        Toast.LENGTH_SHORT,
                    ).show()
                } else {
                    Toast.makeText(
                        context,
                        result.error ?: tr(lang, "Не удалось загрузить файл", "Import failed", "Файлды тейәп булманы", "文件导入失败"),
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            }
        }
    }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = handleImportUri,
    )
    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = handleImportUri,
    )

    val isDark = tokens.surfacePage.luminance() < 0.5f
    val config = LocalConfiguration.current
    val mockupHeightDp = (config.screenHeightDp * 0.42f).roundToInt().coerceIn(210, 356).dp
    val screenAspectRatio = remember(context, config.screenWidthDp, config.screenHeightDp) {
        val dm = context.resources.displayMetrics
        val w = dm.widthPixels.coerceAtLeast(320).toFloat()
        val h = dm.heightPixels.coerceAtLeast(320).toFloat()
        (w / h).coerceIn(0.42f, 0.85f)
    }

    ColorOs17ScrollableScaffold(
        title = tr(lang, "Редактор AOD", "AOD Studio", "AOD мөхәррире", "息屏编辑器"),
        horizontalPadding = 0.dp,
        verticalSpacing = 12.dp,
        bottomContentPadding = 32.dp,
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        navigationIcon = {
            ColorOsTopBarButton(
                onClick = {
                    hapticClick()
                    onBack()
                },
                modifier = Modifier.padding(start = 8.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = null,
                    tint = tokens.textPrimary,
                    modifier = Modifier.size(20.dp),
                )
            }
        },
        actions = {
            ColorOsTopBarButton(
                onClick = {
                    if (!isLsposedConnected) return@ColorOsTopBarButton
                    hapticClick()
                    val next = !monochromeBw
                    monochromeBw = next
                    LspServiceBridge.setBoolean(LspPrefs.KEY_AOD_MEDIA_LAYER_BW, next)
                    Toast.makeText(
                        context,
                        if (next) {
                            tr(lang, "Ч/Б режим AOD включён", "B&W AOD filter on", "Ч/Б AOD режимы тоҡандырылды", "黑白 AOD 滤镜已开启")
                        } else {
                            tr(lang, "Оригинальный цвет", "Original color", "Төп төҫ", "还原原始色彩")
                        },
                        Toast.LENGTH_SHORT,
                    ).show()
                },
                modifier = Modifier.padding(end = 8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Contrast,
                    contentDescription = tr(lang, "Ч/Б AOD", "B&W AOD", "Ч/Б AOD", "黑白滤镜"),
                    tint = if (monochromeBw) tokens.primary else tokens.textPrimary,
                    modifier = Modifier.size(20.dp),
                )
            }
        },
    ) {
        // Interactive OnePlus AOD Canvas + ONextBox COUI telemetry strip
        item(key = "aod_canvas_mockup") {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val frameShape = remember { ColorOs17CardShape(30.dp, 30.dp, preferenceGroup = false) }
                val bezelColor = if (isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.22f)

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    val maxMockupW = (maxWidth * 0.82f).coerceAtLeast(120.dp)
                    BoxWithConstraints(
                        modifier = Modifier
                            .widthIn(max = maxMockupW)
                            .height(mockupHeightDp)
                            .aspectRatio(screenAspectRatio, matchHeightConstraintsFirst = true)
                            .clip(frameShape)
                            .background(Color.Black, frameShape)
                            .border(0.9.dp, bezelColor, frameShape),
                    ) {
                        val density = LocalDensity.current
                        val previewW = with(density) { maxWidth.toPx() }
                        val previewH = with(density) { maxHeight.toPx() }
                        val dm = context.resources.displayMetrics
                        val realShortPx = min(dm.widthPixels, dm.heightPixels).coerceAtLeast(720)
                        val previewShortPx = min(previewW, previewH)
                        val previewScaleFactor = previewShortPx / realShortPx.toFloat()

                    val aodMediaSlot: @Composable () -> Unit = {
                        val file = localFile
                        if (enabled && file != null && file.exists()) {
                            var dragStartX by remember { mutableFloatStateOf(0f) }
                            var dragStartY by remember { mutableFloatStateOf(0f) }
                            var snappedCenter by remember { mutableStateOf(false) }

                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .pointerInput(mediaVersion, previewW, previewH) {
                                        detectDragGestures(
                                            onDragStart = {
                                                isDragging = true
                                                dragStartX = posXPct.toFloat()
                                                dragStartY = posYPct.toFloat()
                                                snappedCenter = false
                                            },
                                            onDragEnd = {
                                                isDragging = false
                                                LspServiceBridge.setInt(LspPrefs.KEY_AOD_MEDIA_LAYER_POS_X_PCT, posXPct)
                                                LspServiceBridge.setInt(LspPrefs.KEY_AOD_MEDIA_LAYER_POS_Y_PCT, posYPct)
                                            },
                                            onDragCancel = {
                                                isDragging = false
                                            },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                val deltaXPct = (dragAmount.x / previewW.coerceAtLeast(1f)) * 100f
                                                val deltaYPct = (dragAmount.y / previewH.coerceAtLeast(1f)) * 100f
                                                dragStartX = (dragStartX + deltaXPct).coerceIn(-45f, 45f)
                                                dragStartY = (dragStartY + deltaYPct).coerceIn(-45f, 45f)
                                                val candX = dragStartX.roundToInt()
                                                val finalX = if (abs(candX) <= 2) {
                                                    if (!snappedCenter) {
                                                        hapticTick()
                                                        snappedCenter = true
                                                    }
                                                    0
                                                } else {
                                                    snappedCenter = false
                                                    candX
                                                }
                                                posXPct = finalX
                                                posYPct = dragStartY.roundToInt()
                                            },
                                        )
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    modifier = Modifier.offset {
                                        IntOffset(
                                            x = (previewW * (posXPct / 100f)).roundToInt(),
                                            y = (previewH * (posYPct / 100f)).roundToInt(),
                                        )
                                    },
                                ) {
                                    AodMediaPreviewWidget(
                                        file = file,
                                        mediaType = mediaType,
                                        version = mediaVersion,
                                        monochromeBw = monochromeBw,
                                        contrastPct = contrastPct,
                                        scalePct = scalePct,
                                        opacityPct = opacityPct,
                                        cornerDpScaled = cornerDp * previewScaleFactor,
                                        vignette = vignette,
                                        previewContainerW = previewW,
                                        previewContainerH = previewH,
                                    )
                                }
                            }
                        }
                    }

                    val aodClockHud: @Composable () -> Unit = {
                        AodMockupClockHud(previewHeightDp = maxHeight.value)
                    }

                    if (behindClock) {
                        aodMediaSlot()
                        aodClockHud()
                    } else {
                        aodClockHud()
                        aodMediaSlot()
                    }

                    // Center snap vertical guideline when dragging near center
                    if (isDragging && posXPct == 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .width(1.dp)
                                .height(maxHeight)
                                .background(tokens.primary.copy(alpha = 0.6f)),
                        )
                    }

                    // Clean frameless AOD empty prompt (no boxed phone-in-phone slop)
                    if (!enabled || localFile == null) {
                        Column(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(horizontal = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddPhotoAlternate,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.36f),
                                modifier = Modifier.size(28.dp),
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = tr(
                                    lang,
                                    "Выберите фото, GIF\nили видео ниже",
                                    "Choose Photo, GIF\nor Video below",
                                    "Аҫта фото, GIF\nйәки видео һайлағыҙ",
                                    "请在下方选择\n照片、GIF 或视频",
                                ),
                                color = Color.White.copy(alpha = 0.48f),
                                fontSize = 11.sp,
                                lineHeight = 14.sp,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }

                    if (importing) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.65f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(
                                color = tokens.primary,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                    }
                }

                // Clean COUI telemetry strip beneath mockup (zero fog)
                if (localFile != null) {
                    val file = localFile
                    val sizeKb = ((file?.length() ?: 0L) / 1024L).coerceAtLeast(1L)
                    val typeTag = when (mediaType) {
                        AodMediaStore.TYPE_GIF -> "GIF"
                        AodMediaStore.TYPE_VIDEO -> tr(lang, "Видео", "Video", "Видео", "视频")
                        else -> tr(lang, "Фото", "Photo", "Фото", "图片")
                    }
                    val sizeTag = if (sizeKb >= 1024L) "${sizeKb / 1024L} MB" else "$sizeKb KB"
                    val modeTag = if (monochromeBw) {
                        tr(lang, "Ч/Б", "B&W", "Ҡара-аҡ", "黑白")
                    } else {
                        tr(lang, "Цвет", "Color", "Төҫлө", "彩色")
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .padding(horizontal = 16.dp)
                            .clip(CircleShape)
                            .background(tokens.surfaceCard, CircleShape)
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = when (mediaType) {
                                AodMediaStore.TYPE_GIF -> Icons.Rounded.GifBox
                                AodMediaStore.TYPE_VIDEO -> Icons.Rounded.VideoLibrary
                                else -> Icons.Rounded.Image
                            },
                            contentDescription = null,
                            tint = tokens.primary,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = "$typeTag · $sizeTag · $modeTag · X ${posXPct}% Y ${posYPct}%",
                            color = tokens.textSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        // Media Source inside clean ONextBox COUI SettingsGroup
        item(key = "aod_media_source") {
            SettingsSection(title = tr(lang, "Источник медиа", "Media Source", "Медиа сығанағы", "媒体来源"))
            SettingsGroup(bottomPadding = 4.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StudioActionPill(
                        icon = Icons.Rounded.PhotoLibrary,
                        label = tr(lang, "Фото / GIF", "Photo / GIF", "Фото / GIF", "照片 / GIF"),
                        active = mediaType == AodMediaStore.TYPE_IMAGE || mediaType == AodMediaStore.TYPE_GIF,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            hapticClick()
                            imagePicker.launch(arrayOf("image/*"))
                        },
                    )
                    StudioActionPill(
                        icon = Icons.Rounded.VideoLibrary,
                        label = tr(lang, "Видео", "Video", "Видео", "视频"),
                        active = mediaType == AodMediaStore.TYPE_VIDEO,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            hapticClick()
                            videoPicker.launch(arrayOf("video/*"))
                        },
                    )
                    if (localFile != null) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color(0x1AE5484D))
                                .clickable {
                                    hapticClick()
                                    scope.launch {
                                        AodMediaStore.clearMedia(context)
                                        enabled = false
                                        mediaType = ""
                                        mediaVersion = System.currentTimeMillis().toString()
                                        localFile = null
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = tr(lang, "Убрать", "Remove", "Юйыу", "移除"),
                                tint = Color(0xFFE5484D),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }

        // Style & Monochrome Toggles
        item(key = "aod_style_behavior") {
            SettingsSection(title = tr(lang, "Оформление под стиль AOD", "AOD Style & Behavior", "AOD стилендә биҙәү", "息屏显示样式与行为"))
            SettingsGroup(bottomPadding = 4.dp) {
                    SettingsSwitchPreference(
                        title = tr(lang, "Отображать на Always-On Display", "Show on Always-On Display", "Always-On Display-ҙа күрһәтеү", "在息屏显示上启用"),
                        summary = tr(lang, "Включает прикреплённое медиа внутри системного AOD", "Renders attached media inside ColorOS AOD", "Система AOD-ы эсендә беркетелгән медианы күрһәтә", "在系统息屏界面渲染自定义媒体图层"),
                        checked = enabled,
                        enabled = isLsposedConnected && localFile != null,
                        onCheckedChange = {
                            enabled = it
                            LspServiceBridge.setBoolean(LspPrefs.KEY_AOD_MEDIA_LAYER_ENABLED, it)
                        },
                    )
                    SettingsDivider()
                    SettingsSwitchPreference(
                        title = tr(lang, "Чёрно-белый стиль AOD (B&W)", "Monochrome B&W AOD style", "Ҡара-аҡ AOD стиле (B&W)", "黑白极简息屏风格 (B&W)"),
                        summary = tr(lang, "Убирает цвет и углубляет тени в чистый OLED #000000", "Desaturates & blends shadows into OLED #000000", "Төҫтө ала һәм күләгәләрҙе таҙа OLED #000000-ға индерә", "去除色彩并将暗部融入纯黑 OLED #000000 背景"),
                        checked = monochromeBw,
                        enabled = isLsposedConnected,
                        onCheckedChange = {
                            monochromeBw = it
                            LspServiceBridge.setBoolean(LspPrefs.KEY_AOD_MEDIA_LAYER_BW, it)
                        },
                    )
                    SettingsDivider()
                    SettingsSwitchPreference(
                        title = tr(lang, "OLED-затухание краёв (виньетка)", "Soft OLED edge vignette", "Ситтәрҙең OLED-һүнеүе (виньетка)", "柔和 OLED 边缘暗角渐隐"),
                        summary = tr(lang, "Плавно растворяет края фото и видео в чёрный фон", "Smoothly fades edges into black AMOLED background", "Фото һәм видео ситтәрен ҡара фонға яйлап иретә", "将照片或视频边缘平滑过渡融合至纯黑背景"),
                        checked = vignette,
                        enabled = isLsposedConnected,
                        onCheckedChange = {
                            vignette = it
                            LspServiceBridge.setBoolean(LspPrefs.KEY_AOD_MEDIA_LAYER_VIGNETTE, it)
                        },
                    )
                    SettingsDivider()
                    SettingsSwitchPreference(
                        title = tr(lang, "Расположить под часами AOD", "Place behind AOD clock", "AOD сәғәте аҫтына урынлаштырыу", "置于息屏时钟下方图层"),
                        summary = tr(lang, "Часы и уведомления остаются читаемыми поверх медиа", "Keeps AOD clock & notification icons above media", "Сәғәт һәм белдереүҙәр медиа өҫтөндә асыҡ күренеп ҡала", "保持息屏时钟与通知图标清晰显示在媒体上方"),
                        checked = behindClock,
                        enabled = isLsposedConnected,
                        onCheckedChange = {
                            behindClock = it
                            LspServiceBridge.setBoolean(LspPrefs.KEY_AOD_MEDIA_LAYER_BEHIND_CLOCK, it)
                        },
                    )
            }
        }

        // Geometry & Contrast Sliders
        item(key = "aod_scale_shape") {
            SettingsSection(title = tr(lang, "Размер, свет и форма", "Scale, Contrast & Shape", "Үлсәм, яҡтылыҡ һәм форма", "缩放、对比度与圆角形状"))
            SettingsGroup(bottomPadding = 4.dp) {
                Column {
                    ModulePctSliderRow(
                        title = tr(lang, "Размер", "Scale", "Үлсәм", "显示大小"),
                        badge = "$scalePct%",
                        fraction = ((scalePct - 20) / 80f).coerceIn(0f, 1f),
                        enabled = isLsposedConnected,
                        onFractionChange = { frac ->
                            val snapped = (20 + (frac * 80f).roundToInt()).coerceIn(20, 100)
                            if (snapped != scalePct) {
                                hapticTick()
                                scalePct = snapped
                                LspServiceBridge.setInt(LspPrefs.KEY_AOD_MEDIA_LAYER_SCALE_PCT, snapped)
                            }
                        },
                    )
                    SettingsDivider()
                    ModulePctSliderRow(
                        title = tr(lang, "Прозрачность (яркость на OLED)", "Opacity", "Үтә күренеүсәнлек (OLED яҡтылығы)", "透明度（OLED 亮度）"),
                        badge = "$opacityPct%",
                        fraction = ((opacityPct - 15) / 85f).coerceIn(0f, 1f),
                        enabled = isLsposedConnected,
                        onFractionChange = { frac ->
                            val snapped = (15 + (frac * 85f).roundToInt()).coerceIn(15, 100)
                            if (snapped != opacityPct) {
                                hapticTick()
                                opacityPct = snapped
                                LspServiceBridge.setInt(LspPrefs.KEY_AOD_MEDIA_LAYER_OPACITY_PCT, snapped)
                            }
                        },
                    )
                    SettingsDivider()
                    ModulePctSliderRow(
                        title = tr(lang, "Контрастность (акцент B&W)", "AOD Contrast", "Контрастлыҡ (B&W акцент)", "画面对比度（黑白增强）"),
                        badge = "$contrastPct%",
                        fraction = ((contrastPct - 50) / 150f).coerceIn(0f, 1f),
                        enabled = isLsposedConnected,
                        onFractionChange = { frac ->
                            val snapped = (50 + ((frac * 150f / 5f).roundToInt() * 5)).coerceIn(50, 200)
                            if (snapped != contrastPct) {
                                hapticTick()
                                contrastPct = snapped
                                LspServiceBridge.setInt(LspPrefs.KEY_AOD_MEDIA_LAYER_CONTRAST_PCT, snapped)
                            }
                        },
                    )
                    SettingsDivider()
                    ModulePctSliderRow(
                        title = tr(lang, "Скругление углов", "Corner radius", "Мөйөштәрҙе түңәрәкләү", "边缘圆角半径"),
                        badge = if (cornerDp >= 170) tr(lang, "Круг", "Circle", "Түңәрәк", "正圆") else "${cornerDp}dp",
                        fraction = (cornerDp / 180f).coerceIn(0f, 1f),
                        enabled = isLsposedConnected,
                        onFractionChange = { frac ->
                            val snapped = ((frac * 180f / 4f).roundToInt() * 4).coerceIn(0, 180)
                            if (snapped != cornerDp) {
                                hapticTick()
                                cornerDp = snapped
                                LspServiceBridge.setInt(LspPrefs.KEY_AOD_MEDIA_LAYER_CORNER_DP, snapped)
                            }
                        },
                    )
                    SettingsDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = isLsposedConnected) {
                                hapticClick()
                                posXPct = 0
                                posYPct = LspPrefs.DEFAULT_AOD_MEDIA_LAYER_POS_Y_PCT
                                LspServiceBridge.setInt(LspPrefs.KEY_AOD_MEDIA_LAYER_POS_X_PCT, 0)
                                LspServiceBridge.setInt(
                                    LspPrefs.KEY_AOD_MEDIA_LAYER_POS_Y_PCT,
                                    LspPrefs.DEFAULT_AOD_MEDIA_LAYER_POS_Y_PCT,
                                )
                            }
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CenterFocusStrong,
                            contentDescription = null,
                            tint = tokens.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = tr(lang, "Выровнять медиа по центру", "Reset alignment to center", "Медианы уртаға тигеҙләү", "重置位置居中对齐"),
                            color = tokens.primary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AodMockupClockHud(previewHeightDp: Float) {
    var nowMs by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(15_000L)
        }
    }
    val clockStr = remember(nowMs) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(nowMs))
    }
    val dateStr = remember(nowMs) {
        SimpleDateFormat("EEE, d MMM", Locale.getDefault()).format(Date(nowMs))
    }
    val scale = (previewHeightDp / 344f).coerceIn(0.65f, 1.15f)
    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = (8f * scale).dp)
                .size((7f * scale).dp)
                .clip(CircleShape)
                .background(Color(0xFF14161A))
                .border(0.5.dp, Color.White.copy(alpha = 0.08f), CircleShape),
        )
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = (34f * scale).dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = clockStr,
                color = Color.White.copy(alpha = 0.94f),
                style = TextStyle(
                    fontSize = (33f * scale).sp,
                    fontWeight = FontWeight.ExtraLight,
                    letterSpacing = 1.sp,
                    fontFeatureSettings = "tnum",
                ),
            )
            Text(
                text = "$dateStr  ·  88%",
                color = Color.White.copy(alpha = 0.62f),
                fontSize = (9f * scale).sp,
                fontWeight = FontWeight.Medium,
            )
        }
        Icon(
            imageVector = Icons.Rounded.Fingerprint,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.48f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = (24f * scale).dp)
                .size((26f * scale).dp),
        )
    }
}

@Composable
private fun AodMediaPreviewWidget(
    file: File,
    mediaType: String,
    version: String,
    monochromeBw: Boolean,
    contrastPct: Int,
    scalePct: Int,
    opacityPct: Int,
    cornerDpScaled: Float,
    vignette: Boolean,
    previewContainerW: Float,
    previewContainerH: Float,
) {
    val context = LocalContext.current
    val previewHolder = remember { PreviewMediaHolder(context) }

    DisposableEffect(Unit) {
        onDispose { previewHolder.release() }
    }

    LaunchedEffect(file.absolutePath, mediaType, version) {
        previewHolder.load(file, mediaType, version)
    }

    LaunchedEffect(monochromeBw, contrastPct, scalePct, opacityPct, cornerDpScaled, vignette, previewContainerW, previewContainerH) {
        previewHolder.applyStyle(
            monochromeBw = monochromeBw,
            contrastPct = contrastPct,
            scalePct = scalePct,
            opacityPct = opacityPct,
            cornerDpScaled = cornerDpScaled,
            vignette = vignette,
            containerW = previewContainerW,
            containerH = previewContainerH,
        )
    }

    AndroidView(
        factory = { previewHolder.container },
        update = {
            previewHolder.applyStyle(
                monochromeBw = monochromeBw,
                contrastPct = contrastPct,
                scalePct = scalePct,
                opacityPct = opacityPct,
                cornerDpScaled = cornerDpScaled,
                vignette = vignette,
                containerW = previewContainerW,
                containerH = previewContainerH,
            )
        },
    )
}

private class PreviewMediaHolder(private val context: Context) {
    val container = FrameLayout(context).apply {
        clipToOutline = true
        outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(view: View, outline: Outline) {
                val density = view.resources.displayMetrics.density
                val r = cornerDpVal * density
                val maxR = min(view.width, view.height) / 2f
                outline.setRoundRect(0, 0, view.width, view.height, min(r, maxR))
            }
        }
    }
    private val imageView = ImageView(context).apply {
        scaleType = ImageView.ScaleType.CENTER_CROP
        visibility = View.GONE
    }
    private val textureView = TextureView(context).apply {
        visibility = View.GONE
    }
    private val vignetteView = View(context).apply {
        isClickable = false
        isFocusable = false
    }

    private var cornerDpVal: Float = 8f
    private var loadedVersion: String = ""
    private var mediaAspectRatio: Float = 1f
    private var videoW: Int = 0
    private var videoH: Int = 0
    private var animatedDrawable: AnimatedImageDrawable? = null
    private var mediaPlayer: MediaPlayer? = null
    private var videoFile: File? = null
    private var mediaSurface: Surface? = null
    private var mediaDataSource: AutoCloseable? = null
    private val videoPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private var currentType: String = ""
    private var lastStyleArgs: StyleArgs? = null

    private data class StyleArgs(
        val monochromeBw: Boolean,
        val contrastPct: Int,
        val scalePct: Int,
        val opacityPct: Int,
        val cornerDpScaled: Float,
        val vignette: Boolean,
        val containerW: Float,
        val containerH: Float,
    )

    init {
        container.addView(
            imageView,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT),
        )
        container.addView(
            textureView,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT),
        )
        container.addView(
            vignetteView,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT),
        )

        textureView.surfaceTextureListener = object : TextureView.SurfaceTextureListener {
            override fun onSurfaceTextureAvailable(st: SurfaceTexture, w: Int, h: Int) {
                mediaSurface?.release()
                mediaSurface = Surface(st)
                if (currentType == AodMediaStore.TYPE_VIDEO) {
                    startVideo()
                }
            }

            override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, w: Int, h: Int) {
                applyVideoCrop(w, h)
            }

            override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                stopVideo()
                mediaSurface?.release()
                mediaSurface = null
                return true
            }

            override fun onSurfaceTextureUpdated(st: SurfaceTexture) = Unit
        }
    }

    suspend fun load(file: File, type: String, version: String) {
        if (loadedVersion == version && currentType == type) return
        loadedVersion = version
        currentType = type

        animatedDrawable?.stop()
        animatedDrawable = null
        stopVideo()
        imageView.setImageDrawable(null)

        when (type) {
            AodMediaStore.TYPE_VIDEO -> {
                imageView.visibility = View.GONE
                textureView.visibility = View.VISIBLE
                videoFile = file
                val info = withContext(Dispatchers.IO) { MediaSupport.readVideoInfo(file) }
                videoW = info.width
                videoH = info.height
                mediaAspectRatio = info.aspectRatio
                startVideo()
            }
            AodMediaStore.TYPE_GIF -> {
                textureView.visibility = View.GONE
                imageView.visibility = View.VISIBLE
                val d = withContext(Dispatchers.IO) { MediaSupport.decodeBoundedDrawable(file, maxSidePx = 720) }
                if (d != null) {
                    mediaAspectRatio = d.intrinsicWidth.coerceAtLeast(1).toFloat() / d.intrinsicHeight.coerceAtLeast(1).toFloat()
                    imageView.setImageDrawable(d)
                    animatedDrawable = (d as? AnimatedImageDrawable)?.apply { start() }
                }
            }
            else -> {
                textureView.visibility = View.GONE
                imageView.visibility = View.VISIBLE
                val bmp = withContext(Dispatchers.IO) { MediaSupport.decodeBoundedBitmap(file, maxSidePx = 720) }
                if (bmp != null) {
                    mediaAspectRatio = bmp.width.toFloat() / bmp.height.coerceAtLeast(1).toFloat()
                    imageView.setImageBitmap(bmp)
                }
            }
        }
        lastStyleArgs?.let { s ->
            applyStyle(
                s.monochromeBw, s.contrastPct, s.scalePct, s.opacityPct,
                s.cornerDpScaled, s.vignette, s.containerW, s.containerH,
            )
        }
    }

    fun applyStyle(
        monochromeBw: Boolean,
        contrastPct: Int,
        scalePct: Int,
        opacityPct: Int,
        cornerDpScaled: Float,
        vignette: Boolean,
        containerW: Float,
        containerH: Float,
    ) {
        lastStyleArgs = StyleArgs(
            monochromeBw, contrastPct, scalePct, opacityPct,
            cornerDpScaled, vignette, containerW, containerH,
        )
        cornerDpVal = cornerDpScaled
        val filter = AodCustomMediaOverlay.buildColorFilter(monochromeBw, contrastPct)
        container.alpha = (opacityPct / 100f).coerceIn(0.15f, 1f)
        imageView.colorFilter = filter
        animatedDrawable?.colorFilter = filter
        videoPaint.colorFilter = filter
        if (textureView.visibility == View.VISIBLE) {
            textureView.setLayerType(View.LAYER_TYPE_HARDWARE, videoPaint)
            textureView.setLayerPaint(videoPaint)
        }

        val refShort = min(containerW, containerH).coerceAtLeast(64f)
        val targetW = (refShort * (scalePct / 100f)).roundToInt().coerceIn(32, containerW.roundToInt().coerceAtLeast(32))
        val ratio = mediaAspectRatio.coerceIn(0.45f, 2.2f)
        val maxH = (containerH * 0.90f).roundToInt().coerceAtLeast(32)
        val targetH = (targetW / ratio).roundToInt().coerceIn(32, maxH)
        val finalW = if (targetH == maxH && (targetW / ratio) > maxH) {
            (maxH * ratio).roundToInt().coerceIn(32, containerW.roundToInt().coerceAtLeast(32))
        } else {
            targetW
        }

        val lp = container.layoutParams as? FrameLayout.LayoutParams
        if (lp == null || lp.width != finalW || lp.height != targetH) {
            container.layoutParams = FrameLayout.LayoutParams(finalW, targetH, Gravity.CENTER)
        }
        if (currentType == AodMediaStore.TYPE_VIDEO) {
            applyVideoCrop(finalW, targetH)
        }

        if (vignette) {
            vignetteView.visibility = View.VISIBLE
            vignetteView.background = GradientDrawable().apply {
                gradientType = GradientDrawable.RADIAL_GRADIENT
                gradientRadius = finalW * 0.72f
                colors = intArrayOf(
                    AndroidColor.TRANSPARENT,
                    AndroidColor.TRANSPARENT,
                    0x99000000.toInt(),
                    AndroidColor.BLACK,
                )
            }
        } else {
            vignetteView.visibility = View.GONE
        }
        container.invalidateOutline()
    }

    fun release() {
        animatedDrawable?.stop()
        animatedDrawable = null
        imageView.setImageDrawable(null)
        stopVideo()
        mediaSurface?.release()
        mediaSurface = null
    }

    private fun startVideo() {
        val file = videoFile ?: return
        val surface = mediaSurface ?: return
        if (mediaPlayer != null) return
        var ds: AutoCloseable? = null
        runCatching {
            val mp = MediaPlayer()
            mediaPlayer = mp
            ds = MediaSupport.setMediaDataSource(mp, file)
            mediaDataSource = ds
            mp.setSurface(surface)
            mp.setVolume(0f, 0f)
            mp.isLooping = true
            mp.setOnVideoSizeChangedListener { _, w, h ->
                if (w > 0 && h > 0) {
                    videoW = w
                    videoH = h
                    mediaAspectRatio = w.toFloat() / h.toFloat()
                    container.post { applyVideoCrop(textureView.width, textureView.height) }
                }
            }
            mp.setOnPreparedListener { p ->
                p.start()
                applyVideoCrop(textureView.width, textureView.height)
            }
            mp.setOnErrorListener { _, _, _ ->
                stopVideo()
                true
            }
            mp.prepareAsync()
        }.onFailure {
            runCatching { ds?.close() }
            stopVideo()
        }
    }

    private fun stopVideo() {
        val mp = mediaPlayer
        val ds = mediaDataSource
        mediaPlayer = null
        mediaDataSource = null
        runCatching {
            if (mp != null) {
                if (mp.isPlaying) mp.stop()
                mp.reset()
                mp.release()
            }
        }
        runCatching { ds?.close() }
    }

    private fun applyVideoCrop(viewW: Int, viewH: Int) {
        if (viewW <= 0 || viewH <= 0 || videoW <= 0 || videoH <= 0) return
        val vr = viewW.toFloat() / viewH.toFloat()
        val mr = videoW.toFloat() / videoH.toFloat()
        val sx = if (mr > vr) mr / vr else 1f
        val sy = if (mr > vr) 1f else vr / mr
        val m = Matrix()
        m.setScale(sx, sy, viewW / 2f, viewH / 2f)
        textureView.setTransform(m)
    }
}
