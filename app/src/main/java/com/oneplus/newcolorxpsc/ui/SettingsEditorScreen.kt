package com.oneplus.newcolorxpsc.ui

import android.content.Intent
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.Outline
import android.graphics.Paint as AndroidPaint
import android.graphics.SurfaceTexture
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.GradientDrawable
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.provider.Settings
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
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DonutLarge
import androidx.compose.material.icons.rounded.GifBox
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.oneplus.coloros17.ui.bottombar.ColorOs17CardShape
import com.oneplus.coloros17.ui.bottombar.ColorOs17ScrollableScaffold
import com.oneplus.coloros17.ui.bottombar.ColorOsTopBarButton
import com.oneplus.coloros17.ui.components.SettingsCardRow
import com.oneplus.coloros17.ui.components.SettingsDivider
import com.oneplus.coloros17.ui.components.SettingsGroup
import com.oneplus.coloros17.ui.components.SettingsSection
import com.oneplus.coloros17.ui.components.SettingsSwitchPreference
import com.oneplus.coloros17.ui.components.rememberHapticClick
import com.oneplus.coloros17.ui.components.rememberHapticTick
import com.oneplus.coloros17.ui.glass.ColorOsLiquidIconBadge
import com.oneplus.coloros17.ui.glass.ColorOsLiquidPill
import com.oneplus.coloros17.ui.theme.ColorOS17Theme
import com.oneplus.newcolorxpsc.system.DeviceCompatibility
import com.oneplus.newcolorxpsc.ui.common.ModulePctSliderRow
import com.oneplus.newcolorxpsc.ui.common.StudioActionPill
import com.oneplus.newcolorxpsc.lsp.GarlandArtist
import com.oneplus.newcolorxpsc.lsp.LspPrefs
import com.oneplus.newcolorxpsc.lsp.LspServiceBridge
import com.oneplus.newcolorxpsc.lsp.SettingsFestiveOverlayView
import com.oneplus.newcolorxpsc.lsp.SettingsMediaCache
import com.oneplus.newcolorxpsc.lsp.SettingsStoragePieChartView
import com.oneplus.newcolorxpsc.lsp.SettingsVibeEngine
import com.oneplus.newcolorxpsc.lsp.core.MediaSupport
import com.oneplus.newcolorxpsc.system.RootAndLspHelper
import com.oneplus.newcolorxpsc.system.SettingsMediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

private val sampleStorageSegments = listOf(
    SettingsVibeEngine.RatioSegment(category = 17, color = 0xFF3E7BFA.toInt(), ratio = 0.24), // Apps
    SettingsVibeEngine.RatioSegment(category = 1, color = 0xFF28C76F.toInt(), ratio = 0.14),  // Images
    SettingsVibeEngine.RatioSegment(category = 4, color = 0xFFFF9F43.toInt(), ratio = 0.12),  // Videos
    SettingsVibeEngine.RatioSegment(category = 19, color = 0xFF8C7AE6.toInt(), ratio = 0.11), // System
    SettingsVibeEngine.RatioSegment(category = 26, color = 0xFF00CFE8.toInt(), ratio = 0.05), // Archives
)

@Composable
internal fun SettingsModulesPage(
    title: String,
    strings: AppStrings,
    isLsposedConnected: Boolean,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val tokens = ColorOS17Theme.tokens
    val hapticClick = rememberHapticClick()
    val hapticTick = rememberHapticTick()
    val scope = rememberCoroutineScope()
    val lang = LocalAppLang.current
    val compat = remember(context) { DeviceCompatibility.detect(context) }
    val oplusSettingsSupported = compat.isOplusFamily

    var showEditor by remember { mutableStateOf(false) }

    // Live reactive state mirrored with LspServiceBridge so preview updates in real-time
    var bannerEnabled by remember { mutableStateOf(LspServiceBridge.getBoolean(context, LspPrefs.KEY_SETTINGS_ABOUT_BANNER_ENABLED, false)) }
    var bannerType by remember { mutableStateOf(LspServiceBridge.getString(context, LspPrefs.KEY_SETTINGS_ABOUT_BANNER_TYPE, "")) }
    var bannerVersion by remember { mutableStateOf(LspServiceBridge.getString(context, LspPrefs.KEY_SETTINGS_ABOUT_BANNER_VERSION, "")) }
    var bannerHideLogo by remember { mutableStateOf(LspServiceBridge.getBoolean(context, LspPrefs.KEY_SETTINGS_ABOUT_BANNER_HIDE_LOGO, false)) }
    var bannerDimPct by remember { mutableIntStateOf(LspServiceBridge.getInt(context, LspPrefs.KEY_SETTINGS_ABOUT_BANNER_DIM_PCT, LspPrefs.DEFAULT_SETTINGS_ABOUT_BANNER_DIM_PCT)) }

    var holdEnabled by remember { mutableStateOf(LspServiceBridge.getBoolean(context, LspPrefs.KEY_SETTINGS_ABOUT_HOLD_ENABLED, false)) }
    var holdType by remember { mutableStateOf(LspServiceBridge.getString(context, LspPrefs.KEY_SETTINGS_ABOUT_HOLD_TYPE, "")) }
    var holdVersion by remember { mutableStateOf(LspServiceBridge.getString(context, LspPrefs.KEY_SETTINGS_ABOUT_HOLD_VERSION, "")) }
    var holdHideLogo by remember { mutableStateOf(LspServiceBridge.getBoolean(context, LspPrefs.KEY_SETTINGS_ABOUT_HOLD_HIDE_LOGO, false)) }

    var storagePieEnabled by remember { mutableStateOf(LspServiceBridge.getBoolean(context, LspPrefs.KEY_SETTINGS_STORAGE_PIE_ENABLED, false)) }
    var storagePieCenterPct by remember { mutableStateOf(LspServiceBridge.getBoolean(context, LspPrefs.KEY_SETTINGS_STORAGE_PIE_CENTER_PCT, LspPrefs.DEFAULT_SETTINGS_STORAGE_PIE_CENTER_PCT)) }
    var storageTipEnabled by remember { mutableStateOf(LspServiceBridge.getBoolean(context, LspPrefs.KEY_SETTINGS_STORAGE_TIP_PHOTO_ENABLED, false)) }
    var storageTipType by remember { mutableStateOf(LspServiceBridge.getString(context, LspPrefs.KEY_SETTINGS_STORAGE_TIP_TYPE, "")) }
    var storageTipVersion by remember { mutableStateOf(LspServiceBridge.getString(context, LspPrefs.KEY_SETTINGS_STORAGE_TIP_VERSION, "")) }
    var storageTipSizeDp by remember { mutableIntStateOf(LspServiceBridge.getInt(context, LspPrefs.KEY_SETTINGS_STORAGE_TIP_SIZE_DP, LspPrefs.DEFAULT_SETTINGS_STORAGE_TIP_SIZE_DP)) }

    var snowEnabled by remember { mutableStateOf(LspServiceBridge.getBoolean(context, LspPrefs.KEY_SETTINGS_SNOW_ENABLED, false)) }
    var snowDensityPct by remember { mutableIntStateOf(LspServiceBridge.getInt(context, LspPrefs.KEY_SETTINGS_SNOW_DENSITY_PCT, LspPrefs.DEFAULT_SETTINGS_SNOW_DENSITY_PCT)) }
    var snowSpeedPct by remember { mutableIntStateOf(LspServiceBridge.getInt(context, LspPrefs.KEY_SETTINGS_SNOW_SPEED_PCT, LspPrefs.DEFAULT_SETTINGS_SNOW_SPEED_PCT)) }

    var garlandsEnabled by remember { mutableStateOf(LspServiceBridge.getBoolean(context, LspPrefs.KEY_SETTINGS_GARLANDS_ENABLED, false)) }
    var garlandsPalette by remember { mutableIntStateOf(LspServiceBridge.getInt(context, LspPrefs.KEY_SETTINGS_GARLANDS_PALETTE, LspPrefs.DEFAULT_SETTINGS_GARLANDS_PALETTE)) }
    var garlandsButtons by remember { mutableStateOf(LspServiceBridge.getBoolean(context, LspPrefs.KEY_SETTINGS_GARLANDS_BUTTONS, LspPrefs.DEFAULT_SETTINGS_GARLANDS_BUTTONS)) }

    fun reloadAllFromBridge() {
        bannerEnabled = LspServiceBridge.getBoolean(context, LspPrefs.KEY_SETTINGS_ABOUT_BANNER_ENABLED, false)
        bannerType = LspServiceBridge.getString(context, LspPrefs.KEY_SETTINGS_ABOUT_BANNER_TYPE, "")
        bannerVersion = LspServiceBridge.getString(context, LspPrefs.KEY_SETTINGS_ABOUT_BANNER_VERSION, "")
        bannerHideLogo = LspServiceBridge.getBoolean(context, LspPrefs.KEY_SETTINGS_ABOUT_BANNER_HIDE_LOGO, false)
        bannerDimPct = LspServiceBridge.getInt(context, LspPrefs.KEY_SETTINGS_ABOUT_BANNER_DIM_PCT, LspPrefs.DEFAULT_SETTINGS_ABOUT_BANNER_DIM_PCT)

        holdEnabled = LspServiceBridge.getBoolean(context, LspPrefs.KEY_SETTINGS_ABOUT_HOLD_ENABLED, false)
        holdType = LspServiceBridge.getString(context, LspPrefs.KEY_SETTINGS_ABOUT_HOLD_TYPE, "")
        holdVersion = LspServiceBridge.getString(context, LspPrefs.KEY_SETTINGS_ABOUT_HOLD_VERSION, "")
        holdHideLogo = LspServiceBridge.getBoolean(context, LspPrefs.KEY_SETTINGS_ABOUT_HOLD_HIDE_LOGO, false)

        storagePieEnabled = LspServiceBridge.getBoolean(context, LspPrefs.KEY_SETTINGS_STORAGE_PIE_ENABLED, false)
        storagePieCenterPct = LspServiceBridge.getBoolean(context, LspPrefs.KEY_SETTINGS_STORAGE_PIE_CENTER_PCT, LspPrefs.DEFAULT_SETTINGS_STORAGE_PIE_CENTER_PCT)
        storageTipEnabled = LspServiceBridge.getBoolean(context, LspPrefs.KEY_SETTINGS_STORAGE_TIP_PHOTO_ENABLED, false)
        storageTipType = LspServiceBridge.getString(context, LspPrefs.KEY_SETTINGS_STORAGE_TIP_TYPE, "")
        storageTipVersion = LspServiceBridge.getString(context, LspPrefs.KEY_SETTINGS_STORAGE_TIP_VERSION, "")
        storageTipSizeDp = LspServiceBridge.getInt(context, LspPrefs.KEY_SETTINGS_STORAGE_TIP_SIZE_DP, LspPrefs.DEFAULT_SETTINGS_STORAGE_TIP_SIZE_DP)
    }

    // Push current festive config into the local preview engine
    LaunchedEffect(snowEnabled, snowDensityPct, snowSpeedPct, garlandsEnabled, garlandsPalette, garlandsButtons) {
        SettingsVibeEngine.updateConfig(
            SettingsVibeEngine.Config(
                snowEnabled = snowEnabled,
                snowDensityPct = snowDensityPct,
                snowSpeedPct = snowSpeedPct,
                garlandsEnabled = garlandsEnabled,
                garlandsPalette = garlandsPalette,
                garlandsButtons = garlandsButtons,
            ),
        )
    }

    val storageTipPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val res = SettingsMediaStore.importUri(context, SettingsMediaStore.Slot.STORAGE_TIP, uri)
            if (res.ok) {
                if (storagePieEnabled) {
                    storagePieEnabled = false
                    LspServiceBridge.setBoolean(LspPrefs.KEY_SETTINGS_STORAGE_PIE_ENABLED, false)
                }
                reloadAllFromBridge()
                Toast.makeText(
                    context,
                    tr(
                        lang,
                        "Стикер добавлен на конец полосы памяти",
                        "Badge attached to storage bar tip",
                        "Хәтер һыҙаты осона стикер өҫтәлде",
                        "已将贴纸固定在存储进度条末端",
                    ),
                    Toast.LENGTH_SHORT,
                ).show()
            } else {
                Toast.makeText(context, res.error ?: "Import error", Toast.LENGTH_SHORT).show()
            }
        }
    }

    AnimatedContent(
        targetState = showEditor,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "settingsStudioTransition",
    ) { editorOpen ->
        if (editorOpen) {
            SettingsAboutAndStorageEditorScreen(
                isLsposedConnected = isLsposedConnected,
                onBack = {
                    reloadAllFromBridge()
                    showEditor = false
                },
            )
            return@AnimatedContent
        }

        ColorOs17ScrollableScaffold(
            title = title,
            horizontalPadding = 0.dp,
            verticalSpacing = 12.dp,
            bottomContentPadding = 32.dp,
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
                        hapticClick()
                        scope.launch {
                            val r = RootAndLspHelper.restartSettings()
                            Toast.makeText(
                                context,
                                if (r.success) {
                                    tr(lang, "Настройки перезапущены", "Settings restarted", "Көйләүҙәр яңынан башланды", "设置进程已重启")
                                } else {
                                    tr(lang, "Не удалось перезапустить", "Restart failed", "Яңынан башлап булманы", "重启失败")
                                },
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    },
                    modifier = Modifier.padding(end = 8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = tr(lang, "Перезапустить Настройки", "Restart Settings", "Көйләүҙәрҙе яңынан башлау", "重启系统设置"),
                        tint = tokens.textPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            },
        ) {
            // 1. Live Interactive Showcase combining About Device + Storage + Snow + Garlands + Side Snowdrifts
            item(key = "settings_live_showcase") {
                SettingsSection(
                    title = tr(lang, "Живой пример в приложении", "Live interactive preview", "Ҡушымта эсендә тере миҫал", "应用内实时交互预览"),
                )
                LiveSettingsShowcaseCard(
                    bannerEnabled = bannerEnabled,
                    bannerType = bannerType,
                    bannerVersion = bannerVersion,
                    bannerHideLogo = bannerHideLogo,
                    bannerDimPct = bannerDimPct,
                    holdEnabled = holdEnabled,
                    holdType = holdType,
                    holdVersion = holdVersion,
                    holdHideLogo = holdHideLogo,
                    storagePieEnabled = storagePieEnabled,
                    storagePieCenterPct = storagePieCenterPct,
                    storageTipEnabled = storageTipEnabled,
                    storageTipType = storageTipType,
                    storageTipVersion = storageTipVersion,
                    storageTipSizeDp = storageTipSizeDp,
                    snowEnabled = snowEnabled,
                    snowDensityPct = snowDensityPct,
                    snowSpeedPct = snowSpeedPct,
                    garlandsEnabled = garlandsEnabled,
                    garlandsPalette = garlandsPalette,
                    garlandsButtons = garlandsButtons,
                    onOpenEditor = {
                        hapticClick()
                        showEditor = true
                    },
                )
            }

            // 2. Entry point to full About Device & Hold Visual Studio (ONextBox native preference row)
            item(key = "settings_about_card_studio") {
                SettingsSection(
                    title = tr(
                        lang,
                        "Плашка ColorOS 17 и анимация зажатия",
                        "ColorOS 17 Card & Hold Animation",
                        "ColorOS 17 карточкаһы һәм баҫып тотоу анимацияһы",
                        "ColorOS 17 卡片与长按动效",
                    ),
                )
                SettingsGroup(bottomPadding = 4.dp) {
                    SettingsCardRow(
                        title = tr(lang, "Редактор плашки ColorOS 17", "ColorOS 17 Card Studio", "ColorOS 17 карточка мөхәррире", "ColorOS 17 卡片工作室"),
                        summary = if (!oplusSettingsSupported) {
                            tr(
                                lang,
                                "Только для ColorOS / Oplus Настроек",
                                "Oplus Settings cards unavailable",
                                "Бары ColorOS / Oplus Көйләүҙәре өсөн",
                                "仅限 ColorOS / Oplus 系统设置页面",
                            )
                        } else {
                            buildAboutStatusSummary(
                                lang = lang,
                                bannerEnabled = bannerEnabled,
                                bannerType = bannerType,
                                holdEnabled = holdEnabled,
                                holdType = holdType,
                            )
                        },
                        showArrow = true,
                        enabled = isLsposedConnected && oplusSettingsSupported,
                        leadingContent = {
                            ColorOsLiquidIconBadge(
                                tintColor = tokens.primary,
                                cornerRadius = 11.dp,
                                softTinted = true,
                                modifier = Modifier.size(38.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Tune,
                                    contentDescription = null,
                                    tint = tokens.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        },
                        onClick = { showEditor = true },
                    )
                }
            }

            // 3. Storage Chart Customization (Pie Chart / Linear Bar End Photo)
            item(key = "settings_storage_customization") {
                SettingsSection(
                    title = tr(
                        lang,
                        "Диаграмма памяти (Об устройстве и Хранилище)",
                        "Storage Chart (About Device & Storage)",
                        "Хәтер диаграммаһы (Ҡоролма тураһында һәм Һаҡлағыс)",
                        "存储图表（关于本机与存储空间）",
                    ),
                )
                SettingsGroup(bottomPadding = 4.dp) {
                    SettingsSwitchPreference(
                        title = tr(
                            lang,
                            "Круговая диаграмма вместо полосы памяти",
                            "Circular Donut Chart instead of bar",
                            "Хәтер һыҙаты урынына түңәрәк диаграмма",
                            "用环形饼图替代线形存储条",
                        ),
                        summary = if (!oplusSettingsSupported) {
                            tr(lang, "Недоступно вне прошивки ColorOS / Oplus", "Unavailable outside ColorOS / Oplus", "ColorOS / Oplus системаһынан тыш эшләмәй", "非 ColorOS / Oplus 固件不可用")
                        } else {
                            tr(
                                lang,
                                "Кольцевая диаграмма с разбивкой по категориям и процентом в центре",
                                "Segmented ring chart with category breakdown & center percentage",
                                "Категорияларға бүленгән һәм уртаһында проценты булған түңәрәк диаграмма",
                                "带分类占比着色和中心百分比的分段圆环图",
                            )
                        },
                        checked = storagePieEnabled && oplusSettingsSupported,
                        enabled = isLsposedConnected && oplusSettingsSupported,
                        onCheckedChange = { checked ->
                            hapticTick()
                            storagePieEnabled = checked
                            LspServiceBridge.setBoolean(LspPrefs.KEY_SETTINGS_STORAGE_PIE_ENABLED, checked)
                            if (checked && storageTipEnabled) {
                                storageTipEnabled = false
                                LspServiceBridge.setBoolean(LspPrefs.KEY_SETTINGS_STORAGE_TIP_PHOTO_ENABLED, false)
                            }
                        },
                    )
                    if (storagePieEnabled) {
                        SettingsDivider()
                        SettingsSwitchPreference(
                            title = tr(
                                lang,
                                "Показывать процент в центре кольца",
                                "Show usage % inside ring center",
                                "Түңәрәк уртаһында процентты күрһәтеү",
                                "在圆环中心显示已用百分比",
                            ),
                            checked = storagePieCenterPct,
                            enabled = isLsposedConnected && oplusSettingsSupported,
                            onCheckedChange = { checked ->
                                hapticTick()
                                storagePieCenterPct = checked
                                LspServiceBridge.setBoolean(LspPrefs.KEY_SETTINGS_STORAGE_PIE_CENTER_PCT, checked)
                            },
                        )
                    }
                    SettingsDivider()
                    SettingsSwitchPreference(
                        title = tr(
                            lang,
                            "Фото / GIF на конце стандартной полосы",
                            "Photo / GIF sticker at linear bar tip",
                            "Ғәҙәти һыҙат осонда фото / GIF",
                            "在标准进度条末端显示照片 / GIF 贴纸",
                        ),
                        summary = if (!oplusSettingsSupported) {
                            tr(lang, "Недоступно вне прошивки ColorOS / Oplus", "Unavailable outside ColorOS / Oplus", "ColorOS / Oplus системаһынан тыш эшләмәй", "非 ColorOS / Oplus 固件不可用")
                        } else {
                            tr(
                                lang,
                                "Крепит миниатюру ровно на край заполненной шкалы памяти (отключает круговую)",
                                "Pins a rounded photo/GIF tracking the filled bar edge (disables pie chart)",
                                "Тултырылған хәтер шкалаһы ситенә миниатюра беркетә (түңәрәкте һүндерә)",
                                "将圆形图片/GIF 贴纸跟随固定在已用存储进度末端（会关闭环形图）",
                            )
                        },
                        checked = storageTipEnabled && oplusSettingsSupported,
                        enabled = isLsposedConnected && oplusSettingsSupported,
                        onCheckedChange = { checked ->
                            hapticTick()
                            storageTipEnabled = checked
                            LspServiceBridge.setBoolean(LspPrefs.KEY_SETTINGS_STORAGE_TIP_PHOTO_ENABLED, checked)
                            if (checked && storagePieEnabled) {
                                storagePieEnabled = false
                                LspServiceBridge.setBoolean(LspPrefs.KEY_SETTINGS_STORAGE_PIE_ENABLED, false)
                            }
                        },
                    )
                    SettingsDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        StudioActionPill(
                            label = tr(lang, "Выбрать фото / GIF", "Pick Photo / GIF", "Фото / GIF һайлау", "选择照片 / GIF"),
                            icon = Icons.Rounded.Image,
                            active = storageTipVersion.isNotBlank(),
                            onClick = {
                                hapticClick()
                                storageTipPicker.launch(arrayOf("image/*"))
                            },
                            modifier = Modifier.weight(1f),
                        )
                        if (storageTipVersion.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(Color(0x1AE53935))
                                    .clickable {
                                        hapticClick()
                                        scope.launch {
                                            SettingsMediaStore.clearSlot(context, SettingsMediaStore.Slot.STORAGE_TIP)
                                            reloadAllFromBridge()
                                        }
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = tr(lang, "Очистить", "Clear", "Таҙартыу", "清除"),
                                    tint = Color(0xFFE53935),
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                    if (storageTipEnabled) {
                        SettingsDivider()
                        ModulePctSliderRow(
                            title = tr(lang, "Размер фото-значка", "Tip sticker size", "Фото-тамға үлсәме", "末端贴纸大小"),
                            badge = "${storageTipSizeDp}dp",
                            fraction = ((storageTipSizeDp - 22) / 22f).coerceIn(0f, 1f),
                            enabled = isLsposedConnected,
                            onFractionChange = { f ->
                                val v = (22 + (f * 22f).roundToInt()).coerceIn(22, 44)
                                if (v != storageTipSizeDp) {
                                    hapticTick()
                                    storageTipSizeDp = v
                                    LspServiceBridge.setInt(LspPrefs.KEY_SETTINGS_STORAGE_TIP_SIZE_DP, v)
                                }
                            },
                        )
                    }
                }
            }

            // 4. Falling Snow in Settings
            item(key = "settings_snowfall") {
                SettingsSection(
                    title = tr(lang, "Зимняя атмосфера: Снег", "Winter Vibe: Snowfall", "Ҡышҡы атмосфера: Ҡар", "冬日氛围：飘雪特效"),
                )
                SettingsGroup(bottomPadding = 4.dp) {
                    SettingsSwitchPreference(
                        title = tr(lang, "Снег в Настройках для вайба", "Falling snow across Settings", "Көйләүҙәрҙә ҡышҡы ҡар эффекты", "在系统设置界面开启飘雪效果"),
                        summary = tr(
                            lang,
                            "Оптимизированный многослойный снегопад со спрайтами, пауза вне экрана",
                            "Lightweight multi-depth sprite snowfall, auto-paused offscreen",
                            "Спрайттар менән оптималләштерелгән күп ҡатламлы ҡар, экрандан ситтә туҡтай",
                            "轻量级多层精灵飘雪粒子效果，页面不可见时自动暂停以省电",
                        ),
                        checked = snowEnabled,
                        enabled = isLsposedConnected,
                        onCheckedChange = { checked ->
                            hapticTick()
                            snowEnabled = checked
                            LspServiceBridge.setBoolean(LspPrefs.KEY_SETTINGS_SNOW_ENABLED, checked)
                        },
                    )
                    if (snowEnabled) {
                        SettingsDivider()
                        ModulePctSliderRow(
                            title = tr(lang, "Плотность снега", "Snow density", "Ҡар тығыҙлығы", "雪花密度"),
                            badge = "$snowDensityPct%",
                            fraction = ((snowDensityPct - 30) / 120f).coerceIn(0f, 1f),
                            enabled = isLsposedConnected,
                            onFractionChange = { f ->
                                val v = (((30 + f * 120f) / 5f).roundToInt() * 5).coerceIn(30, 150)
                                if (v != snowDensityPct) {
                                    hapticTick()
                                    snowDensityPct = v
                                    LspServiceBridge.setInt(LspPrefs.KEY_SETTINGS_SNOW_DENSITY_PCT, v)
                                }
                            },
                        )
                        SettingsDivider()
                        ModulePctSliderRow(
                            title = tr(lang, "Скорость падения", "Fall speed", "Яуыу тиҙлеге", "下落速度"),
                            badge = "$snowSpeedPct%",
                            fraction = ((snowSpeedPct - 40) / 120f).coerceIn(0f, 1f),
                            enabled = isLsposedConnected,
                            onFractionChange = { f ->
                                val v = (((40 + f * 120f) / 5f).roundToInt() * 5).coerceIn(40, 160)
                                if (v != snowSpeedPct) {
                                    hapticTick()
                                    snowSpeedPct = v
                                    LspServiceBridge.setInt(LspPrefs.KEY_SETTINGS_SNOW_SPEED_PCT, v)
                                }
                            },
                        )
                    }
                }
            }

            // 5. Shimmering Garlands
            item(key = "settings_garlands") {
                SettingsSection(
                    title = tr(lang, "Переливающиеся гирлянды", "Twinkling Garlands", "Йымылдаусы гирляндалар", "霓虹闪耀装饰灯串"),
                )
                SettingsGroup(bottomPadding = 4.dp) {
                    SettingsSwitchPreference(
                        title = tr(lang, "Переливающиеся гирлянды на плашках и карточках", "Twinkling garlands on cards & tiles", "Карточкаларҙа йымылдаусы гирляндалар", "在设置卡片顶部挂上闪耀灯串"),
                        summary = tr(
                            lang,
                            "Еловые ветви с переливающимися огоньками вдоль верхнего края карточек",
                            "Evergreen swags with capped glowing bulbs shimmering along card tops",
                            "Карточкаларҙың өҫкө ситендә яҡтыртылған шыршы ботаҡтары",
                            "沿设置卡片顶部悬挂带柔和发光灯泡的松枝灯串",
                        ),
                        checked = garlandsEnabled,
                        enabled = isLsposedConnected,
                        onCheckedChange = { checked ->
                            hapticTick()
                            garlandsEnabled = checked
                            LspServiceBridge.setBoolean(LspPrefs.KEY_SETTINGS_GARLANDS_ENABLED, checked)
                        },
                    )
                    if (garlandsEnabled) {
                        SettingsDivider()
                        SettingsSwitchPreference(
                            title = tr(lang, "Вешать гирлянды и на кнопки", "Also hang garlands on buttons", "Гирляндаларҙы төймәләргә лә эләү", "同时也挂在操作按钮上"),
                            checked = garlandsButtons,
                            enabled = isLsposedConnected,
                            onCheckedChange = { checked ->
                                hapticTick()
                                garlandsButtons = checked
                                LspServiceBridge.setBoolean(LspPrefs.KEY_SETTINGS_GARLANDS_BUTTONS, checked)
                            },
                        )
                        SettingsDivider()
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 14.dp),
                        ) {
                            Text(
                                text = tr(lang, "Палитра огоньков", "Light palette", "Уттар палитраһы", "灯光色彩方案"),
                                color = tokens.textPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            @OptIn(ExperimentalLayoutApi::class)
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                maxItemsInEachRow = 3,
                            ) {
                                val palettes = when (lang) {
                                    ResolvedLang.RU -> listOf("Классика", "Тёплый свет", "Ледяной")
                                    ResolvedLang.BA -> listOf("Классик", "Йылы яҡтылыҡ", "Боҙло")
                                    ResolvedLang.ZH -> listOf("经典彩色", "暖心金黄", "冰雪霓虹")
                                    ResolvedLang.EN -> listOf("Classic", "Warm Hearth", "Icy Neon")
                                }
                                palettes.forEachIndexed { idx, label ->
                                    val selected = garlandsPalette == idx
                                    ColorOsLiquidPill(
                                        onClick = {
                                            hapticClick()
                                            garlandsPalette = idx
                                            LspServiceBridge.setInt(LspPrefs.KEY_SETTINGS_GARLANDS_PALETTE, idx)
                                        },
                                        active = selected,
                                        enabled = isLsposedConnected,
                                        modifier = Modifier.weight(1f),
                                        contentPaddingHorizontal = 8.dp,
                                        contentPaddingVertical = 9.dp,
                                    ) {
                                        Text(
                                            text = label,
                                            color = if (selected) tokens.onPrimary else tokens.textPrimary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 6. Quick Actions: Apply cleanly / Open real Settings
            item(key = "settings_quick_actions") {
                SettingsGroup(bottomPadding = 4.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        StudioActionPill(
                            label = tr(lang, "Перезапустить Настройки", "Restart Settings", "Көйләүҙәрҙе яңынан башлау", "重启系统设置"),
                            icon = Icons.Rounded.Refresh,
                            active = false,
                            onClick = {
                                hapticClick()
                                scope.launch {
                                    val res = RootAndLspHelper.restartSettings()
                                    Toast.makeText(
                                        context,
                                        if (res.success) {
                                            tr(lang, "Процесс Настроек перезапущен", "Settings process restarted", "Көйләүҙәр процесы яңынан башланды", "设置进程已重启")
                                        } else {
                                            tr(lang, "Не удалось перезапустить", "Restart failed", "Яңынан башлап булманы", "重启失败")
                                        },
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                }
                            },
                            modifier = Modifier.weight(1f),
                        )
                        StudioActionPill(
                            label = tr(lang, "Открыть Настройки", "Open Settings", "Көйләүҙәрҙе асыу", "打开系统设置"),
                            icon = Icons.AutoMirrored.Rounded.OpenInNew,
                            active = true,
                            onClick = {
                                hapticClick()
                                runCatching {
                                    context.startActivity(
                                        Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                    )
                                }
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Interactive full-screen Studio for customizing ColorOS 17 About Device card (Banner & Hold media)
 * and Storage Pie Chart / Linear Bar tip photo with real press-and-hold playback inside the app!
 */
@Composable
internal fun SettingsAboutAndStorageEditorScreen(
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

    var bannerEnabled by remember { mutableStateOf(LspServiceBridge.getBoolean(context, LspPrefs.KEY_SETTINGS_ABOUT_BANNER_ENABLED, false)) }
    var bannerType by remember { mutableStateOf(LspServiceBridge.getString(context, LspPrefs.KEY_SETTINGS_ABOUT_BANNER_TYPE, "")) }
    var bannerVersion by remember { mutableStateOf(LspServiceBridge.getString(context, LspPrefs.KEY_SETTINGS_ABOUT_BANNER_VERSION, "")) }
    var bannerHideLogo by remember { mutableStateOf(LspServiceBridge.getBoolean(context, LspPrefs.KEY_SETTINGS_ABOUT_BANNER_HIDE_LOGO, false)) }
    var bannerDimPct by remember { mutableIntStateOf(LspServiceBridge.getInt(context, LspPrefs.KEY_SETTINGS_ABOUT_BANNER_DIM_PCT, LspPrefs.DEFAULT_SETTINGS_ABOUT_BANNER_DIM_PCT)) }

    var holdEnabled by remember { mutableStateOf(LspServiceBridge.getBoolean(context, LspPrefs.KEY_SETTINGS_ABOUT_HOLD_ENABLED, false)) }
    var holdType by remember { mutableStateOf(LspServiceBridge.getString(context, LspPrefs.KEY_SETTINGS_ABOUT_HOLD_TYPE, "")) }
    var holdVersion by remember { mutableStateOf(LspServiceBridge.getString(context, LspPrefs.KEY_SETTINGS_ABOUT_HOLD_VERSION, "")) }
    var holdHideLogo by remember { mutableStateOf(LspServiceBridge.getBoolean(context, LspPrefs.KEY_SETTINGS_ABOUT_HOLD_HIDE_LOGO, false)) }

    var storagePieEnabled by remember { mutableStateOf(LspServiceBridge.getBoolean(context, LspPrefs.KEY_SETTINGS_STORAGE_PIE_ENABLED, false)) }
    var storagePieCenterPct by remember { mutableStateOf(LspServiceBridge.getBoolean(context, LspPrefs.KEY_SETTINGS_STORAGE_PIE_CENTER_PCT, LspPrefs.DEFAULT_SETTINGS_STORAGE_PIE_CENTER_PCT)) }
    var storageTipEnabled by remember { mutableStateOf(LspServiceBridge.getBoolean(context, LspPrefs.KEY_SETTINGS_STORAGE_TIP_PHOTO_ENABLED, false)) }
    var storageTipType by remember { mutableStateOf(LspServiceBridge.getString(context, LspPrefs.KEY_SETTINGS_STORAGE_TIP_TYPE, "")) }
    var storageTipVersion by remember { mutableStateOf(LspServiceBridge.getString(context, LspPrefs.KEY_SETTINGS_STORAGE_TIP_VERSION, "")) }
    var storageTipSizeDp by remember { mutableIntStateOf(LspServiceBridge.getInt(context, LspPrefs.KEY_SETTINGS_STORAGE_TIP_SIZE_DP, LspPrefs.DEFAULT_SETTINGS_STORAGE_TIP_SIZE_DP)) }

    var triggerHoldSequence by remember { mutableIntStateOf(0) }
    var isHoldPreviewPlaying by remember { mutableStateOf(false) }

    fun refreshLocalState() {
        bannerEnabled = LspServiceBridge.getBoolean(context, LspPrefs.KEY_SETTINGS_ABOUT_BANNER_ENABLED, false)
        bannerType = LspServiceBridge.getString(context, LspPrefs.KEY_SETTINGS_ABOUT_BANNER_TYPE, "")
        bannerVersion = LspServiceBridge.getString(context, LspPrefs.KEY_SETTINGS_ABOUT_BANNER_VERSION, "")
        holdEnabled = LspServiceBridge.getBoolean(context, LspPrefs.KEY_SETTINGS_ABOUT_HOLD_ENABLED, false)
        holdType = LspServiceBridge.getString(context, LspPrefs.KEY_SETTINGS_ABOUT_HOLD_TYPE, "")
        holdVersion = LspServiceBridge.getString(context, LspPrefs.KEY_SETTINGS_ABOUT_HOLD_VERSION, "")
        storagePieEnabled = LspServiceBridge.getBoolean(context, LspPrefs.KEY_SETTINGS_STORAGE_PIE_ENABLED, false)
        storageTipEnabled = LspServiceBridge.getBoolean(context, LspPrefs.KEY_SETTINGS_STORAGE_TIP_PHOTO_ENABLED, false)
        storageTipType = LspServiceBridge.getString(context, LspPrefs.KEY_SETTINGS_STORAGE_TIP_TYPE, "")
        storageTipVersion = LspServiceBridge.getString(context, LspPrefs.KEY_SETTINGS_STORAGE_TIP_VERSION, "")
    }

    val pickBannerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val res = SettingsMediaStore.importUri(context, SettingsMediaStore.Slot.ABOUT_BANNER, uri)
            if (res.ok) refreshLocalState()
            else Toast.makeText(context, res.error ?: "Import failed", Toast.LENGTH_SHORT).show()
        }
    }

    val pickHoldLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val res = SettingsMediaStore.importUri(context, SettingsMediaStore.Slot.ABOUT_HOLD, uri)
            if (res.ok) {
                refreshLocalState()
                triggerHoldSequence++
            } else {
                Toast.makeText(context, res.error ?: "Import failed", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val pickTipLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val res = SettingsMediaStore.importUri(context, SettingsMediaStore.Slot.STORAGE_TIP, uri)
            if (res.ok) {
                if (storagePieEnabled) {
                    storagePieEnabled = false
                    LspServiceBridge.setBoolean(LspPrefs.KEY_SETTINGS_STORAGE_PIE_ENABLED, false)
                }
                refreshLocalState()
            } else {
                Toast.makeText(context, res.error ?: "Import failed", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val screenHeightDp = LocalConfiguration.current.screenHeightDp
    val editorCardHeightDp = (screenHeightDp * 0.27f).roundToInt().coerceIn(184, 256)

    ColorOs17ScrollableScaffold(
        title = tr(lang, "Студия About Device", "About Device Studio", "About Device студияһы", "关于本机卡片工作室"),
        horizontalPadding = 0.dp,
        verticalSpacing = 12.dp,
        bottomContentPadding = 32.dp,
        modifier = Modifier.navigationBarsPadding(),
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
                    hapticClick()
                    triggerHoldSequence++
                },
                modifier = Modifier.padding(end = 8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = tr(lang, "Тест удержания", "Test hold", "Баҫып тотоу тесты", "测试长按动画"),
                    tint = tokens.primary,
                    modifier = Modifier.size(22.dp),
                )
            }
        },
    ) {
        // Interactive ColorOS 17 About Device Card + Storage tile inside unified COUI card
        item(key = "editor_interactive_mockup") {
            SettingsGroup(cornerRadius = 24.dp, bottomPadding = 4.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    InteractiveColorOs17CardMockup(
                        cardHeightDp = editorCardHeightDp,
                        bannerEnabled = bannerEnabled,
                        bannerType = bannerType,
                        bannerVersion = bannerVersion,
                        bannerHideLogo = bannerHideLogo,
                        bannerDimPct = bannerDimPct,
                        holdEnabled = holdEnabled,
                        holdType = holdType,
                        holdVersion = holdVersion,
                        holdHideLogo = holdHideLogo,
                        garlandsEnabled = false,
                        garlandsPalette = 0,
                        garlandsButtons = false,
                        externalHoldTrigger = triggerHoldSequence,
                        onHoldPlayingChange = { isHoldPreviewPlaying = it },
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (isHoldPreviewPlaying) {
                                tr(lang, "Проигрывается анимация зажатия...", "Playing hold animation...", "Баҫып тотоу анимацияһы уйнай...", "正在播放长按动画...")
                            } else {
                                tr(lang, "Зажмите карточку ColorOS 17 для проверки", "Long-press ColorOS 17 card to preview", "Тикшереү өсөн ColorOS 17 карточкаһын баҫып тотоғоҙ", "长按 ColorOS 17 卡片预览动效")
                            },
                            color = if (isHoldPreviewPlaying) tokens.primary else tokens.textSummary,
                            fontSize = 12.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp),
                        )
                        ColorOsLiquidPill(
                            onClick = {
                                hapticClick()
                                triggerHoldSequence++
                            },
                            active = isHoldPreviewPlaying,
                            accentColor = tokens.primary,
                            contentPaddingHorizontal = 12.dp,
                            contentPaddingVertical = 6.dp,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = if (isHoldPreviewPlaying) tokens.onPrimary else tokens.textPrimary,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = tr(lang, "Проверить", "Test hold", "Тикшереү", "测试长按"),
                                color = if (isHoldPreviewPlaying) tokens.onPrimary else tokens.textPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }

                    // Live Storage tile mockup directly matching DeviceInfoSquarePreference
                    StorageTilePreviewCard(
                        pieEnabled = storagePieEnabled,
                        pieCenterPct = storagePieCenterPct,
                        tipEnabled = storageTipEnabled,
                        tipType = storageTipType,
                        tipVersion = storageTipVersion,
                        tipSizeDp = storageTipSizeDp,
                    )
                }
            }
        }

        // Section 1: Card Background (Photo / GIF / Video)
        item(key = "editor_banner_controls") {
            SettingsSection(title = tr(lang, "1. Фон карточки ColorOS 17", "1. ColorOS 17 Card Background", "1. ColorOS 17 карточкаһы фоны", "1. ColorOS 17 卡片背景"))
            SettingsGroup(bottomPadding = 4.dp) {
                SettingsSwitchPreference(
                    title = tr(lang, "Кастомный фон плашки ColorOS 17", "Enable custom card background", "ColorOS 17 карточкаһының үҙ фоны", "启用卡片自定义背景"),
                    checked = bannerEnabled,
                    enabled = isLsposedConnected,
                    onCheckedChange = { checked ->
                        hapticTick()
                        bannerEnabled = checked
                        LspServiceBridge.setBoolean(LspPrefs.KEY_SETTINGS_ABOUT_BANNER_ENABLED, checked)
                    },
                )
                SettingsDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StudioActionPill(
                        label = tr(lang, "Фото / GIF", "Photo / GIF", "Фото / GIF", "图片 / GIF"),
                        icon = Icons.Rounded.Image,
                        active = bannerType == "image" || bannerType == "gif",
                        onClick = {
                            hapticClick()
                            pickBannerLauncher.launch(arrayOf("image/*"))
                        },
                        modifier = Modifier.weight(1f),
                    )
                    StudioActionPill(
                        label = tr(lang, "Видео MP4", "Video MP4", "Видео MP4", "视频 MP4"),
                        icon = Icons.Rounded.VideoLibrary,
                        active = bannerType == "video",
                        onClick = {
                            hapticClick()
                            pickBannerLauncher.launch(arrayOf("video/*"))
                        },
                        modifier = Modifier.weight(1f),
                    )
                    if (bannerVersion.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color(0x1AE53935))
                                .clickable {
                                    hapticClick()
                                    scope.launch {
                                        SettingsMediaStore.clearSlot(context, SettingsMediaStore.Slot.ABOUT_BANNER)
                                        refreshLocalState()
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = Color(0xFFE53935),
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                }
                SettingsDivider()
                SettingsSwitchPreference(
                    title = tr(lang, "Скрыть логотип «ColorOS 17»", "Hide «ColorOS 17» logo", "«ColorOS 17» логотибын йәшереү", "隐藏「ColorOS 17」文字标识"),
                    checked = bannerHideLogo,
                    enabled = isLsposedConnected,
                    onCheckedChange = { checked ->
                        hapticTick()
                        bannerHideLogo = checked
                        LspServiceBridge.setBoolean(LspPrefs.KEY_SETTINGS_ABOUT_BANNER_HIDE_LOGO, checked)
                    },
                )
                SettingsDivider()
                ModulePctSliderRow(
                    title = tr(lang, "Мягкое затемнение под текст", "Backdrop scrim for text", "Текст аҫтында йомшаҡ ҡараңғылатыу", "文字底层渐变暗角"),
                    badge = "$bannerDimPct%",
                    fraction = (bannerDimPct / 70f).coerceIn(0f, 1f),
                    enabled = isLsposedConnected,
                    onFractionChange = { f ->
                        val v = (((f * 70f) / 2f).roundToInt() * 2).coerceIn(0, 70)
                        if (v != bannerDimPct) {
                            hapticTick()
                            bannerDimPct = v
                            LspServiceBridge.setInt(LspPrefs.KEY_SETTINGS_ABOUT_BANNER_DIM_PCT, v)
                        }
                    },
                )
            }
        }

        // Section 2: Press-and-Hold Animation (Easter Egg)
        item(key = "editor_hold_controls") {
            SettingsSection(title = tr(lang, "2. Анимация при зажатии (Easter Egg)", "2. Press-and-Hold Animation", "2. Баҫып тотоу анимацияһы (Easter Egg)", "2. 长按彩蛋动画"))
            SettingsGroup(bottomPadding = 4.dp) {
                SettingsSwitchPreference(
                    title = tr(lang, "Кастомная анимация при удержании", "Enable custom hold animation", "Баҫып тотоуҙа шәхси анимация", "启用自定义长按动画"),
                    summary = tr(
                        lang,
                        "Воспроизводится при зажатии плашки ColorOS 17 в «О телефоне»",
                        "Triggered on long-pressing ColorOS 17 card inside About Device",
                        "«Телефон тураһында» бүлегендә ColorOS 17 карточкаһын баҫып тотҡанда уйнай",
                        "在「关于本机」中长按 ColorOS 17 卡片时触发播放",
                    ),
                    checked = holdEnabled,
                    enabled = isLsposedConnected,
                    onCheckedChange = { checked ->
                        hapticTick()
                        holdEnabled = checked
                        LspServiceBridge.setBoolean(LspPrefs.KEY_SETTINGS_ABOUT_HOLD_ENABLED, checked)
                    },
                )
                SettingsDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StudioActionPill(
                        label = tr(lang, "Фото / GIF", "Photo / GIF", "Фото / GIF", "图片 / GIF"),
                        icon = Icons.Rounded.GifBox,
                        active = holdType == "image" || holdType == "gif",
                        onClick = {
                            hapticClick()
                            pickHoldLauncher.launch(arrayOf("image/*"))
                        },
                        modifier = Modifier.weight(1f),
                    )
                    StudioActionPill(
                        label = tr(lang, "Видео", "Video", "Видео", "视频"),
                        icon = Icons.Rounded.VideoLibrary,
                        active = holdType == "video",
                        onClick = {
                            hapticClick()
                            pickHoldLauncher.launch(arrayOf("video/*"))
                        },
                        modifier = Modifier.weight(1f),
                    )
                    if (holdVersion.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color(0x1AE53935))
                                .clickable {
                                    hapticClick()
                                    scope.launch {
                                        SettingsMediaStore.clearSlot(context, SettingsMediaStore.Slot.ABOUT_HOLD)
                                        refreshLocalState()
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = Color(0xFFE53935),
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                }
                SettingsDivider()
                SettingsSwitchPreference(
                    title = tr(lang, "Скрыть пасхальный значок поверх видео", "Hide easter-egg overlay logo", "Видео өҫтөндәге пасхаль тамғаны йәшереү", "隐藏视频上方的彩蛋徽标"),
                    checked = holdHideLogo,
                    enabled = isLsposedConnected,
                    onCheckedChange = { checked ->
                        hapticTick()
                        holdHideLogo = checked
                        LspServiceBridge.setBoolean(LspPrefs.KEY_SETTINGS_ABOUT_HOLD_HIDE_LOGO, checked)
                    },
                )
            }
        }

        // Section 3: Quick Storage toggle inside Studio too
        item(key = "editor_storage_controls") {
            SettingsSection(title = tr(lang, "3. Диаграмма памяти и фото на шкале", "3. Storage Pie Chart & Bar Tip", "3. Хәтер диаграммаһы һәм шкалалағы фото", "3. 存储环形图与进度条贴纸"))
            SettingsGroup(bottomPadding = 4.dp) {
                SettingsSwitchPreference(
                    title = tr(lang, "Круговая диаграмма (пончик)", "Circular Donut Pie Chart", "Түңәрәк диаграмма", "环形圆环饼图"),
                    checked = storagePieEnabled,
                    enabled = isLsposedConnected,
                    onCheckedChange = { checked ->
                        hapticTick()
                        storagePieEnabled = checked
                        LspServiceBridge.setBoolean(LspPrefs.KEY_SETTINGS_STORAGE_PIE_ENABLED, checked)
                        if (checked && storageTipEnabled) {
                            storageTipEnabled = false
                            LspServiceBridge.setBoolean(LspPrefs.KEY_SETTINGS_STORAGE_TIP_PHOTO_ENABLED, false)
                        }
                    },
                )
                SettingsDivider()
                SettingsSwitchPreference(
                    title = tr(lang, "Фото / GIF на конце полосы памяти", "Photo / GIF sticker at bar end", "Хәтер һыҙаты осонда фото / GIF", "存储条末端照片 / GIF 贴纸"),
                    checked = storageTipEnabled,
                    enabled = isLsposedConnected,
                    onCheckedChange = { checked ->
                        hapticTick()
                        storageTipEnabled = checked
                        LspServiceBridge.setBoolean(LspPrefs.KEY_SETTINGS_STORAGE_TIP_PHOTO_ENABLED, checked)
                        if (checked && storagePieEnabled) {
                            storagePieEnabled = false
                            LspServiceBridge.setBoolean(LspPrefs.KEY_SETTINGS_STORAGE_PIE_ENABLED, false)
                        }
                    },
                )
                SettingsDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StudioActionPill(
                        label = tr(lang, "Загрузить стикер для полосы", "Pick Bar Sticker", "Һыҙат өсөн стикер тейәү", "选择进度条末端贴纸"),
                        icon = Icons.Rounded.DonutLarge,
                        active = storageTipVersion.isNotBlank(),
                        onClick = {
                            hapticClick()
                            pickTipLauncher.launch(arrayOf("image/*"))
                        },
                        modifier = Modifier.weight(1f),
                    )
                    if (storageTipVersion.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color(0x1AE53935))
                                .clickable {
                                    hapticClick()
                                    scope.launch {
                                        SettingsMediaStore.clearSlot(context, SettingsMediaStore.Slot.STORAGE_TIP)
                                        refreshLocalState()
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = Color(0xFFE53935),
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveSettingsShowcaseCard(
    bannerEnabled: Boolean,
    bannerType: String,
    bannerVersion: String,
    bannerHideLogo: Boolean,
    bannerDimPct: Int,
    holdEnabled: Boolean,
    holdType: String,
    holdVersion: String,
    holdHideLogo: Boolean,
    storagePieEnabled: Boolean,
    storagePieCenterPct: Boolean,
    storageTipEnabled: Boolean,
    storageTipType: String,
    storageTipVersion: String,
    storageTipSizeDp: Int,
    snowEnabled: Boolean,
    snowDensityPct: Int,
    snowSpeedPct: Int,
    garlandsEnabled: Boolean,
    garlandsPalette: Int,
    garlandsButtons: Boolean,
    onOpenEditor: () -> Unit,
) {
    val tokens = ColorOS17Theme.tokens
    val lang = LocalAppLang.current

    SettingsGroup(cornerRadius = 24.dp, bottomPadding = 4.dp) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                InteractiveColorOs17CardMockup(
                    cardHeightDp = 172,
                    bannerEnabled = bannerEnabled,
                    bannerType = bannerType,
                    bannerVersion = bannerVersion,
                    bannerHideLogo = bannerHideLogo,
                    bannerDimPct = bannerDimPct,
                    holdEnabled = holdEnabled,
                    holdType = holdType,
                    holdVersion = holdVersion,
                    holdHideLogo = holdHideLogo,
                    garlandsEnabled = garlandsEnabled,
                    garlandsPalette = garlandsPalette,
                    garlandsButtons = garlandsButtons,
                    externalHoldTrigger = 0,
                    onHoldPlayingChange = {},
                )

                StorageTilePreviewCard(
                    pieEnabled = storagePieEnabled,
                    pieCenterPct = storagePieCenterPct,
                    tipEnabled = storageTipEnabled,
                    tipType = storageTipType,
                    tipVersion = storageTipVersion,
                    tipSizeDp = storageTipSizeDp,
                    garlandsEnabled = garlandsEnabled,
                    garlandsPalette = garlandsPalette,
                )

                Box(modifier = Modifier.fillMaxWidth()) {
                    ColorOsLiquidPill(
                        onClick = onOpenEditor,
                        active = true,
                        accentColor = tokens.primary,
                        modifier = Modifier.fillMaxWidth(),
                        contentPaddingHorizontal = 16.dp,
                        contentPaddingVertical = 12.dp,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = tokens.onPrimary,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = tr(lang, "Открыть студию (Фото / GIF / Видео)", "Open Card & Storage Studio", "Студияны асыу (Фото / GIF / Видео)", "打开卡片与存储样式工作室"),
                            color = tokens.onPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    if (garlandsEnabled && garlandsButtons) {
                        PreviewGarlandOverlay(
                            paletteIdx = garlandsPalette,
                            compact = true,
                            phaseSeed = 1.9f,
                            modifier = Modifier.matchParentSize(),
                        )
                    }
                }
            }

            // Live Snow overlay directly over the showcase frame
            if (snowEnabled) {
                AndroidView(
                    factory = { ctx -> SettingsFestiveOverlayView(ctx) },
                    update = { view ->
                        view.tag = "$snowEnabled-$snowDensityPct-$snowSpeedPct"
                        view.invalidate()
                    },
                    modifier = Modifier.matchParentSize(),
                )
            }
        }
    }
}

@Composable
private fun InteractiveColorOs17CardMockup(
    cardHeightDp: Int,
    bannerEnabled: Boolean,
    bannerType: String,
    bannerVersion: String,
    bannerHideLogo: Boolean,
    bannerDimPct: Int,
    holdEnabled: Boolean,
    holdType: String,
    holdVersion: String,
    holdHideLogo: Boolean,
    garlandsEnabled: Boolean,
    garlandsPalette: Int,
    garlandsButtons: Boolean,
    externalHoldTrigger: Int,
    onHoldPlayingChange: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    val hapticClick = rememberHapticClick()
    val lang = LocalAppLang.current
    val compat = remember(context) { DeviceCompatibility.detect(context) }
    val marketName = remember { RootAndLspHelper.readMarketName() }
    val romMajorBadge = remember(compat) {
        if (compat.colorOsMajor > 0) compat.colorOsMajor.toString() else "17"
    }
    val romBrandTitle = remember(compat) {
        when {
            "oxygen" in compat.oplusRomLabel.lowercase() -> "OxygenOS"
            compat.isOplusFamily -> "ColorOS"
            else -> android.os.Build.MANUFACTURER.replaceFirstChar { it.uppercase() }.ifBlank { "Android" }
        }
    }
    val bannerFile = remember(bannerVersion, bannerEnabled) {
        if (bannerEnabled && bannerVersion.isNotBlank()) {
            SettingsMediaStore.getSlotFile(context, SettingsMediaStore.Slot.ABOUT_BANNER)
        } else null
    }
    val holdFile = remember(holdVersion, holdEnabled) {
        if (holdEnabled && holdVersion.isNotBlank()) {
            SettingsMediaStore.getSlotFile(context, SettingsMediaStore.Slot.ABOUT_HOLD)
        } else null
    }

    var holding by remember { mutableStateOf(false) }
    var isPressed by remember { mutableStateOf(false) }

    LaunchedEffect(externalHoldTrigger) {
        if (externalHoldTrigger > 0) {
            holding = !holding
        }
    }

    LaunchedEffect(holding, holdType) {
        onHoldPlayingChange(holding)
        if (holding) {
            delay(if (holdType == "video" && holdFile != null) 7000L else 3600L)
            holding = false
        }
    }

    val cardScale by animateFloatAsState(
        targetValue = when {
            isPressed && !holding -> 0.965f
            holding -> 1.015f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
        label = "aboutCardHoldScale",
    )
    val holdAlpha by animateFloatAsState(
        targetValue = if (holding) 1f else 0f,
        animationSpec = tween(260),
        label = "aboutCardHoldAlpha",
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = cardHeightDp.dp)
            .graphicsLayer {
                scaleX = cardScale
                scaleY = cardScale
            }
            .clip(ColorOs17CardShape(22.dp, 22.dp, preferenceGroup = false))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF0E2244), Color(0xFF1A529E), Color(0xFF2B7CFF)),
                ),
            )
            .border(
                width = 0.5.dp,
                color = Color.White.copy(alpha = 0.12f),
                shape = ColorOs17CardShape(22.dp, 22.dp, preferenceGroup = false),
            )
            .pointerInput(holdEnabled, holdVersion) {
                detectTapGestures(
                    onPress = {
                        isPressed = true
                        tryAwaitRelease()
                        isPressed = false
                    },
                    onTap = {
                        if (holding) holding = false
                    },
                    onLongPress = {
                        isPressed = false
                        hapticClick()
                        holding = !holding
                    },
                )
            },
    ) {
        // Banner Layer
        if (bannerFile != null) {
            SlotMediaPreviewSurface(
                file = bannerFile,
                mediaType = bannerType,
                version = bannerVersion,
                looping = true,
                modifier = Modifier.fillMaxSize(),
            )
            if (bannerDimPct > 0) {
                val a = (bannerDimPct.coerceIn(0, 70) / 100f)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = a * 0.55f),
                                    Color.Black.copy(alpha = a * 0.12f),
                                    Color.Black.copy(alpha = a),
                                ),
                            ),
                        ),
                )
            }
        }

        // Standard ColorOS 17 text & update pill (fades out cleanly while holding)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .alpha(1f - holdAlpha)
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            if (!bannerHideLogo || bannerFile == null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = romBrandTitle,
                        color = Color.White,
                        fontSize = if (cardHeightDp > 200) 27.sp else 22.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.2.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0x388BE2FF), CircleShape),
                    ) {
                        Text(
                            text = romMajorBadge,
                            color = Color(0xFFA6ECFF),
                            fontSize = if (cardHeightDp > 200) 13.sp else 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(8.dp))
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = marketName,
                    color = Color.White.copy(alpha = 0.92f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.18f), CircleShape),
                ) {
                    Text(
                        text = tr(lang, "Обновление не требуется", "Up to date", "Яңыртыу кәрәкмәй", "已是最新版本"),
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    )
                }
            }
        }

        // Press-and-Hold Easter Egg Layer
        if (holdAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(holdAlpha)
                    .background(Color(0xFF0A0F1A)),
                contentAlignment = Alignment.Center,
            ) {
                if (holdFile != null) {
                    SlotMediaPreviewSurface(
                        file = holdFile,
                        mediaType = holdType,
                        version = holdVersion,
                        looping = true,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    val pulseTransition = rememberInfiniteTransition(label = "holdFallbackPulse")
                    val glowScale by pulseTransition.animateFloat(
                        initialValue = 0.92f,
                        targetValue = 1.08f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(1100),
                            repeatMode = RepeatMode.Reverse,
                        ),
                        label = "holdGlowScale",
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = glowScale
                                scaleY = glowScale
                            }
                            .background(
                                Brush.radialGradient(
                                    listOf(Color(0xFF3E8CFF), Color(0xFF141D35), Color(0xFF060912)),
                                ),
                            ),
                    )
                }
                if (!holdHideLogo) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "$romBrandTitle $romMajorBadge",
                            color = Color.White,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (holdFile == null) {
                                tr(lang, "Выберите видео или фото для зажатия", "Attach hold photo/GIF/video", "Баҫып тотоу өсөн видео йәки фото һайлағыҙ", "上传长按彩蛋视频或图片")
                            } else "Easter Egg",
                            color = Color.White.copy(alpha = 0.72f),
                            fontSize = 11.sp,
                        )
                    }
                }
            }
        }

        if (garlandsEnabled) {
            PreviewGarlandOverlay(
                paletteIdx = garlandsPalette,
                compact = false,
                phaseSeed = 0.4f,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun StorageTilePreviewCard(
    pieEnabled: Boolean,
    pieCenterPct: Boolean,
    tipEnabled: Boolean,
    tipType: String,
    tipVersion: String,
    tipSizeDp: Int,
    garlandsEnabled: Boolean = false,
    garlandsPalette: Int = 0,
) {
    val context = LocalContext.current
    val tokens = ColorOS17Theme.tokens
    val lang = LocalAppLang.current
    val isDark = tokens.surfacePage.luminance() < 0.5f
    val nestedSurface = if (isDark) Color(0xFF141416) else Color(0xFFF5F6F8)
    val tileShape = remember { ColorOs17CardShape(18.dp, 18.dp, preferenceGroup = false) }
    val tipFile = remember(tipVersion, tipEnabled) {
        if (tipEnabled && tipVersion.isNotBlank()) {
            SettingsMediaStore.getSlotFile(context, SettingsMediaStore.Slot.STORAGE_TIP)
        } else null
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(tileShape)
            .background(nestedSurface, tileShape),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = tr(lang, "Накопитель", "Storage", "Һаҡлағыс", "存储空间"),
                    color = tokens.textPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = tr(lang, "338 ГБ / 512 ГБ", "338 GB / 512 GB", "338 ГБ / 512 ГБ", "338 GB / 512 GB"),
                    color = tokens.textSummary,
                    fontSize = 13.sp,
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            if (pieEnabled) {
                AndroidView(
                    factory = { ctx ->
                        SettingsStoragePieChartView(ctx, compactSquareMode = true)
                    },
                    update = { pie ->
                        pie.setData(sampleStorageSegments, showPercent = pieCenterPct, animate = true)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(84.dp),
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (tipEnabled) maxOf(22, tipSizeDp + 6).dp else 14.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    // Authentic segmented linear storage bar matching ColorfulRatioBar
                    AndroidView(
                        factory = { ctx -> PreviewSegmentedBarView(ctx) },
                        update = { it.invalidate() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp),
                    )
                    if (tipEnabled) {
                        val filledFraction = 0.66f
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(tipSizeDp.dp),
                        ) {
                            Row(modifier = Modifier.fillMaxSize()) {
                                Spacer(modifier = Modifier.weight(filledFraction))
                                Box(
                                    modifier = Modifier
                                        .size(tipSizeDp.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF1F242D))
                                        .border(2.dp, Color.White, CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (tipFile != null) {
                                        SlotMediaPreviewSurface(
                                            file = tipFile,
                                            mediaType = tipType,
                                            version = tipVersion,
                                            looping = true,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.Image,
                                            contentDescription = null,
                                            tint = Color.White.copy(alpha = 0.85f),
                                            modifier = Modifier.size((tipSizeDp * 0.52f).dp),
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.weight((1f - filledFraction).coerceAtLeast(0.05f)))
                            }
                        }
                    }
                }
            }
        }

        if (garlandsEnabled) {
            PreviewGarlandOverlay(
                paletteIdx = garlandsPalette,
                compact = false,
                phaseSeed = 1.2f,
                modifier = Modifier.matchParentSize(),
            )
        }
    }
}

@Composable
private fun PreviewGarlandOverlay(
    paletteIdx: Int,
    compact: Boolean,
    phaseSeed: Float,
    modifier: Modifier = Modifier,
) {
    AndroidView(
        factory = { ctx -> PreviewGarlandView(ctx) },
        update = { v ->
            v.paletteIdx = paletteIdx
            v.compact = compact
            v.phaseSeed = phaseSeed
            v.invalidate()
        },
        modifier = modifier,
    )
}

private class PreviewGarlandView(context: android.content.Context) : View(context) {
    var paletteIdx: Int = 0
    var compact: Boolean = false
    var phaseSeed: Float = 0f

    private val tickRunnable = Runnable {
        if (SettingsVibeEngine.config.garlandsEnabled) invalidate()
    }

    init {
        isClickable = false
        isFocusable = false
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        SettingsVibeEngine.registerTickerView(this, tickRunnable)
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        SettingsVibeEngine.unregisterTickerView(this)
    }

    override fun onDraw(canvas: AndroidCanvas) {
        if (width <= 0 || height <= 0) return
        GarlandArtist.drawGarland(
            canvas = canvas,
            context = context,
            left = 0f,
            top = 0f,
            right = width.toFloat(),
            timeSec = SettingsVibeEngine.timeSec,
            paletteIdx = paletteIdx,
            phaseSeed = phaseSeed,
            compact = compact,
        )
    }
}

private class PreviewSegmentedBarView(context: android.content.Context) : View(context) {
    private val paint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG)
    private val clipPath = android.graphics.Path()
    private val rectF = android.graphics.RectF()

    override fun onDraw(canvas: AndroidCanvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val r = h * 0.5f
        val d = resources.displayMetrics.density
        val gap = 1.2f * d

        rectF.set(0f, 0f, w, h)
        clipPath.reset()
        clipPath.addRoundRect(rectF, r, r, android.graphics.Path.Direction.CW)

        canvas.save()
        canvas.clipPath(clipPath)
        paint.color = if (SettingsVibeEngine.isDarkUi(context)) 0x26FFFFFF else 0x16000000
        canvas.drawRect(0f, 0f, w, h, paint)

        var x = 0f
        for (seg in sampleStorageSegments) {
            val segW = (seg.ratio * w).toFloat()
            paint.color = seg.color
            canvas.drawRect(x, 0f, x + segW, h, paint)
            x += segW + gap
        }
        canvas.restore()
    }
}

@Composable
private fun SlotMediaPreviewSurface(
    file: File,
    mediaType: String,
    version: String,
    looping: Boolean,
    modifier: Modifier = Modifier,
) {
    var activePlayer by remember(file.absolutePath, version) { mutableStateOf<MediaPlayer?>(null) }
    var activeSurface by remember(file.absolutePath, version) { mutableStateOf<Surface?>(null) }
    var activeDataSource by remember(file.absolutePath, version) { mutableStateOf<AutoCloseable?>(null) }
    var videoW by remember(file.absolutePath, version) { mutableIntStateOf(0) }
    var videoH by remember(file.absolutePath, version) { mutableIntStateOf(0) }

    fun releaseActiveVideo() {
        runCatching { activePlayer?.stop() }
        runCatching { activePlayer?.reset() }
        runCatching { activePlayer?.release() }
        runCatching { activeDataSource?.close() }
        runCatching { activeSurface?.release() }
        activePlayer = null
        activeSurface = null
        activeDataSource = null
    }

    fun applyPreviewCrop(tv: TextureView) {
        if (videoW > 0 && videoH > 0 && tv.width > 0 && tv.height > 0) {
            tv.setTransform(
                SettingsMediaCache.computeCenterCropMatrix(tv.width, tv.height, videoW, videoH),
            )
        }
    }

    fun startPreviewVideo(tv: TextureView, st: SurfaceTexture) {
        releaseActiveVideo()
        var surf: Surface? = null
        var ds: AutoCloseable? = null
        var mp: MediaPlayer? = null
        runCatching {
            surf = Surface(st)
            mp = MediaPlayer().apply {
                ds = MediaSupport.setMediaDataSource(this, file)
                setSurface(surf)
                setVolume(0f, 0f)
                isLooping = looping
                setOnVideoSizeChangedListener { _, vw, vh ->
                    videoW = vw
                    videoH = vh
                    applyPreviewCrop(tv)
                }
                setOnPreparedListener { p ->
                    videoW = p.videoWidth
                    videoH = p.videoHeight
                    applyPreviewCrop(tv)
                    p.start()
                }
                setOnErrorListener { _, _, _ ->
                    releaseActiveVideo()
                    true
                }
                prepareAsync()
            }
            activeSurface = surf
            activeDataSource = ds
            activePlayer = mp
        }.onFailure {
            runCatching { mp?.release() }
            runCatching { ds?.close() }
            runCatching { surf?.release() }
        }
    }

    DisposableEffect(file.absolutePath, version) {
        onDispose { releaseActiveVideo() }
    }

    if (mediaType == "video") {
        AndroidView(
            factory = { ctx ->
                TextureView(ctx).apply {
                    isClickable = false
                    isFocusable = false
                    tag = "${file.absolutePath}:$version"
                    surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                        override fun onSurfaceTextureAvailable(st: SurfaceTexture, w: Int, h: Int) {
                            startPreviewVideo(this@apply, st)
                        }

                        override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, w: Int, h: Int) {
                            applyPreviewCrop(this@apply)
                        }

                        override fun onSurfaceTextureUpdated(st: SurfaceTexture) = Unit

                        override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                            releaseActiveVideo()
                            return true
                        }
                    }
                }
            },
            update = { tv ->
                val expectedTag = "${file.absolutePath}:$version"
                if (tv.tag != expectedTag && tv.isAvailable) {
                    tv.tag = expectedTag
                    tv.surfaceTexture?.let { startPreviewVideo(tv, it) }
                }
            },
            onRelease = { releaseActiveVideo() },
            modifier = modifier,
        )
    } else {
        var decodedDrawable by remember(file.absolutePath, version, mediaType) {
            mutableStateOf<android.graphics.drawable.Drawable?>(null)
        }
        LaunchedEffect(file.absolutePath, version, mediaType) {
            decodedDrawable = withContext(Dispatchers.IO) {
                SettingsMediaCache.decodeDrawable(file, maxSizePx = 1024)
            }
        }
        AndroidView(
            factory = { ctx ->
                ImageView(ctx).apply {
                    isClickable = false
                    isFocusable = false
                    scaleType = ImageView.ScaleType.CENTER_CROP
                    setImageDrawable(decodedDrawable)
                    tag = "${file.absolutePath}:$version"
                }
            },
            update = { iv ->
                val expectedTag = "${file.absolutePath}:$version"
                val nextDrawable = decodedDrawable
                if (iv.tag != expectedTag || iv.drawable !== nextDrawable) {
                    iv.tag = expectedTag
                    (iv.drawable as? AnimatedImageDrawable)?.stop()
                    iv.setImageDrawable(nextDrawable)
                    if (nextDrawable is AnimatedImageDrawable) nextDrawable.start()
                }
            },
            onRelease = { iv ->
                (iv.drawable as? AnimatedImageDrawable)?.stop()
                iv.setImageDrawable(null)
            },
            modifier = modifier,
        )
    }
}

private fun buildAboutStatusSummary(
    lang: ResolvedLang,
    bannerEnabled: Boolean,
    bannerType: String,
    holdEnabled: Boolean,
    holdType: String,
): String {
    val parts = mutableListOf<String>()
    if (bannerEnabled && bannerType.isNotBlank()) {
        parts += tr(lang, "Баннер: ", "Banner: ", "Баннер: ", "横幅：") + formatTypeLabel(bannerType, lang)
    }
    if (holdEnabled && holdType.isNotBlank()) {
        parts += tr(lang, "Удержание: ", "Hold: ", "Баҫып тотоу: ", "长按：") + formatTypeLabel(holdType, lang)
    }
    return if (parts.isEmpty()) {
        tr(
            lang,
            "Загрузите фото, GIF или видео + тест зажатия",
            "Attach Photo, GIF or Video + hold preview",
            "Фото, GIF йәки видео тейәгеҙ + баҫып тотоу тесты",
            "上传照片、GIF 或视频，支持实时长按预览",
        )
    } else {
        parts.joinToString(" · ")
    }
}

private fun formatTypeLabel(type: String, lang: ResolvedLang): String = when (type) {
    "video" -> tr(lang, "Видео", "Video", "Видео", "视频")
    "gif" -> "GIF"
    else -> tr(lang, "Фото", "Photo", "Фото", "图片")
}
