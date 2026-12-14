package com.oneplus.newcolorxpsc.ui

import android.content.pm.ApplicationInfo
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.oneplus.coloros17.ui.bottombar.ColorOs17ScrollableScaffold
import com.oneplus.coloros17.ui.bottombar.ColorOsTopBarButton
import com.oneplus.coloros17.ui.bottombar.ColorOsWindowDropdownPreference
import com.oneplus.coloros17.ui.components.SettingsCardRow
import com.oneplus.coloros17.ui.components.SettingsDivider
import com.oneplus.coloros17.ui.components.SettingsGroup
import com.oneplus.coloros17.ui.components.SettingsSection
import com.oneplus.coloros17.ui.components.SettingsSwitchPreference
import com.oneplus.coloros17.ui.components.rememberHapticClick
import com.oneplus.coloros17.ui.components.rememberHapticTick
import com.oneplus.coloros17.ui.theme.ColorOS17Theme
import com.oneplus.newcolorxpsc.lsp.LspPrefs
import com.oneplus.newcolorxpsc.ui.common.AppIconLoader
import com.oneplus.newcolorxpsc.ui.common.InstalledAppEntry
import com.oneplus.newcolorxpsc.lsp.LspServiceBridge
import com.oneplus.newcolorxpsc.system.DisplayCapabilitiesDetector
import com.oneplus.newcolorxpsc.system.DisplayController
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

private enum class DisplaySubTab(val ru: String, val en: String, val ba: String, val zh: String) {
    REFRESH("Герцовка", "Refresh", "Герцовка", "刷新率"),
    OLED_COLOR("OLED и Цвет", "OLED & Color", "OLED һәм Төҫ", "OLED 与色彩"),
    SCREEN("Экран", "Screen", "Экран", "屏幕尺寸"),
    SYSTEM("Система", "System", "Система", "系统安全");

    fun label(lang: ResolvedLang): String = tr(lang, ru, en, ba, zh)
}

@Composable
fun DisplayModulesPage(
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

    val caps = remember(context) { DisplayCapabilitiesDetector.detect(context) }
    var activeTab by remember { mutableStateOf(DisplaySubTab.REFRESH) }
    var showOledTest by remember { mutableStateOf(false) }

    // Refresh Rate states (1, 2, 3, 5, 6, 7, 8)
    var forceMaxHz by remember {
        mutableStateOf(LspServiceBridge.getBoolean(context, LspPrefs.KEY_FORCE_MAX_HZ, false))
    }
    var disableThermalHz by remember {
        mutableStateOf(LspServiceBridge.getBoolean(context, LspPrefs.KEY_DISABLE_THERMAL_HZ, false))
    }
    var unlockLowBatHz by remember {
        mutableStateOf(LspServiceBridge.getBoolean(context, LspPrefs.KEY_UNLOCK_LOW_BAT_HZ, false))
    }
    var refreshOverlay by remember {
        mutableStateOf(LspServiceBridge.getBoolean(context, LspPrefs.KEY_REFRESH_OVERLAY, false))
    }
    var touchBoost by remember {
        mutableStateOf(LspServiceBridge.getBoolean(context, LspPrefs.KEY_TOUCH_BOOST, false))
    }
    var constantHz by remember {
        mutableStateOf(LspServiceBridge.getBoolean(context, LspPrefs.KEY_CONSTANT_HZ, false))
    }
    var lockscreenMaxHz by remember {
        mutableStateOf(LspServiceBridge.getBoolean(context, LspPrefs.KEY_LOCKSCREEN_MAX_HZ, false))
    }

    // OLED & Color states (9, 10, 11, 12, 13, 14, 15, 16, 17)
    var manualHbm by remember { mutableStateOf(false) }
    var extraDim by remember { mutableStateOf(false) }
    var extraDimLevel by remember { mutableFloatStateOf(40f) }
    var dcDimming by remember { mutableStateOf(true) }
    var thermalBrightnessBypass by remember { mutableStateOf(false) }
    var gainR by remember { mutableFloatStateOf(1.0f) }
    var gainG by remember { mutableFloatStateOf(1.0f) }
    var gainB by remember { mutableFloatStateOf(1.0f) }
    var saturation by remember { mutableFloatStateOf(1.0f) }
    var colorModeIdx by remember { mutableIntStateOf(0) }
    var monochromeMode by remember { mutableStateOf(false) }
    var osieHdrBoost by remember { mutableStateOf(false) }
    var eyeComfort by remember { mutableStateOf(false) }

    // Screen states (19, 20, 24, 26)
    var selectedResIdx by remember { mutableIntStateOf(0) }
    var dpiValue by remember { mutableFloatStateOf(caps.currentDpi.toFloat()) }
    var virtualDisplayIdx by remember { mutableIntStateOf(0) }
    var animScale by remember { mutableFloatStateOf(1.0f) }

    // System & Tools states (25, 28, 30)
    var disableFlagSecure by remember {
        mutableStateOf(
            LspServiceBridge.getBoolean(
                context,
                LspPrefs.KEY_DISABLE_FLAG_SECURE,
                LspPrefs.DEFAULT_DISABLE_FLAG_SECURE,
            ),
        )
    }
    var suppressWake by remember { mutableStateOf(false) }
    var perAppRulesRaw by remember {
        mutableStateOf(LspServiceBridge.getString(context, LspPrefs.KEY_PER_APP_HZ_RULES, ""))
    }
    var showPerAppPicker by remember { mutableStateOf(false) }

    fun notifyResult(ok: Boolean) {
        if (!ok) {
            Toast.makeText(
                context,
                tr(lang, "Требуются Root-права", "Root access required", "Root хоҡуҡтары кәрәк", "需要 Root 权限"),
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    ColorOs17ScrollableScaffold(
        title = title,
        horizontalPadding = 0.dp,
        verticalSpacing = 12.dp,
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
    ) {
        item(key = "display_subtabs") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DisplaySubTab.entries.forEach { tab ->
                    val selected = tab == activeTab
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(
                                if (selected) tokens.primary else tokens.surfaceCard,
                            )
                            .clickable {
                                hapticTick()
                                activeTab = tab
                            }
                            .padding(horizontal = 16.dp, vertical = 9.dp),
                    ) {
                        Text(
                            text = tab.label(lang),
                            color = if (selected) Color.White else tokens.textPrimary,
                            fontSize = 13.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        )
                    }
                }
            }
        }

        when (activeTab) {
            DisplaySubTab.REFRESH -> {
                if (caps.supportsHighRefreshRate) {
                    item(key = "refresh_core") {
                        SettingsSection(
                            title = tr(lang, "Частота до ${caps.maxHz} Гц", "Up to ${caps.maxHz} Hz", "${caps.maxHz} Гц-ҡа тиклем", "高达 ${caps.maxHz} Hz 刷新率"),
                        )
                        SettingsGroup {
                            SettingsSwitchPreference(
                                title = tr(lang, "Принудительные ${caps.maxHz} Гц везде", "Force ${caps.maxHz} Hz everywhere", "Һәр ерҙә мәжбүри ${caps.maxHz} Гц", "全局强制锁定 ${caps.maxHz} Hz"),
                                summary = tr(lang, "Фиксирует ${caps.maxHz} Гц по умолчанию во всех приложениях", "Enforce ${caps.maxHz} Hz across all apps", "Бөтә ҡушымталарҙа ${caps.maxHz} Гц йышлығын нығыта", "在所有应用中固定使用 ${caps.maxHz} Hz 刷新率"),
                                checked = forceMaxHz,
                                onCheckedChange = { enabled ->
                                    forceMaxHz = enabled
                                    LspServiceBridge.setBoolean(LspPrefs.KEY_FORCE_MAX_HZ, enabled)
                                    scope.launch {
                                        notifyResult(
                                            DisplayController.setForceRefreshRate(
                                                hz = if (enabled) caps.maxHz else null,
                                                lockConstant = constantHz,
                                            ),
                                        )
                                    }
                                },
                            )
                            SettingsDivider()
                            SettingsSwitchPreference(
                                title = tr(lang, "Фиксированная частота (Anti-VRR)", "Constant refresh rate (Anti-VRR)", "Тотороҡло йышлыҡ (Anti-VRR)", "恒定刷新率模式 (Anti-VRR)"),
                                summary = tr(lang, "Запрещает сброс герцовки на статике и видео", "Prevent dynamic downscaling on static content", "Статик картинкала һәм видеола йышлыҡты төшөрөүҙе тыя", "禁止静态画面或播放视频时自动降低刷新率"),
                                checked = constantHz,
                                onCheckedChange = { enabled ->
                                    constantHz = enabled
                                    LspServiceBridge.setBoolean(LspPrefs.KEY_CONSTANT_HZ, enabled)
                                    if (forceMaxHz) {
                                        scope.launch {
                                            notifyResult(
                                                DisplayController.setForceRefreshRate(
                                                    hz = caps.maxHz,
                                                    lockConstant = enabled,
                                                ),
                                            )
                                        }
                                    }
                                },
                            )
                            SettingsDivider()
                            SettingsSwitchPreference(
                                title = tr(lang, "Отключить термо-троттлинг Гц", "Disable thermal Hz throttling", "Ҡыҙғанда Гц троттлингын һүндереү", "禁用高温刷新率降频保护"),
                                summary = tr(lang, "Не сбрасывает ${caps.maxHz} Гц при нагреве устройства", "Keep ${caps.maxHz} Hz under thermal load", "Ҡоролма ҡыҙғанда ла ${caps.maxHz} Гц-ты һаҡлай", "设备发热时保持 ${caps.maxHz} Hz 不回落"),
                                checked = disableThermalHz,
                                enabled = isLsposedConnected,
                                onCheckedChange = { enabled ->
                                    disableThermalHz = enabled
                                    LspServiceBridge.setBoolean(LspPrefs.KEY_DISABLE_THERMAL_HZ, enabled)
                                    scope.launch {
                                        DisplayController.setThermalDisplayBypass(enabled)
                                    }
                                },
                            )
                            SettingsDivider()
                            SettingsSwitchPreference(
                                title = tr(lang, "${caps.maxHz} Гц при низком заряде", "Unlock ${caps.maxHz} Hz on low battery", "Түбән зарядта ${caps.maxHz} Гц", "低电量时保持 ${caps.maxHz} Hz 高刷"),
                                summary = tr(lang, "Не снижает частоту экрана ниже при 15–20% заряда", "Prevent 60 Hz fallback on low battery", "15–20% зарядта экран йышлығын кәметмәй", "电量低于 15–20% 时不强制锁定 60 Hz"),
                                checked = unlockLowBatHz,
                                enabled = isLsposedConnected,
                                onCheckedChange = { enabled ->
                                    unlockLowBatHz = enabled
                                    LspServiceBridge.setBoolean(LspPrefs.KEY_UNLOCK_LOW_BAT_HZ, enabled)
                                },
                            )
                            SettingsDivider()
                            SettingsSwitchPreference(
                                title = tr(lang, "${caps.maxHz} Гц на экране блокировки и в шторке", "${caps.maxHz} Hz on lockscreen & shade", "Блок экранында һәм шторкала ${caps.maxHz} Гц", "锁屏与控制中心保持 ${caps.maxHz} Hz"),
                                summary = tr(lang, "Снимает лимит 60/120 Гц для Lockscreen и QS", "Remove 60/120 Hz lock on keyguard and shade", "Lockscreen һәм QS өсөн 60/120 Гц сикләүен ала", "解除锁屏与下拉控制中心的 60/120 Hz 帧率上限"),
                                checked = lockscreenMaxHz,
                                enabled = isLsposedConnected,
                                onCheckedChange = { enabled ->
                                    lockscreenMaxHz = enabled
                                    LspServiceBridge.setBoolean(LspPrefs.KEY_LOCKSCREEN_MAX_HZ, enabled)
                                },
                            )
                        }
                    }
                }

                item(key = "refresh_hud_touch") {
                    SettingsSection(
                        title = tr(lang, "Индикатор и тачскрин", "Overlay & Touch", "Индикатор һәм тачскрин", "帧率浮窗与触控采样"),
                    )
                    SettingsGroup {
                        SettingsSwitchPreference(
                            title = tr(lang, "Оверлей герцовки (Developer Hz)", "Refresh rate overlay (Developer Hz)", "Герцовка күрһәткесе (Developer Hz)", "屏幕刷新率浮窗 (Developer Hz)"),
                            summary = tr(lang, "Показывает текущую частоту обновления поверх экрана", "Show live SurfaceFlinger refresh rate counter", "Экран өҫтөндә ағымдағы яңыртыу йышлығын күрһәтә", "在屏幕左上角实时显示当前刷新率"),
                            checked = refreshOverlay,
                            onCheckedChange = { enabled ->
                                refreshOverlay = enabled
                                LspServiceBridge.setBoolean(LspPrefs.KEY_REFRESH_OVERLAY, enabled)
                                scope.launch {
                                    notifyResult(DisplayController.setRefreshRateOverlay(enabled))
                                }
                            },
                        )
                        if (caps.supportsTouchBoost) {
                            SettingsDivider()
                            SettingsSwitchPreference(
                                title = tr(lang, "Повышенный опрос тачскрина", "Touch sampling rate boost", "Тачскрин тиҙлеген арттырыу", "全局高触控采样率增强"),
                                summary = tr(lang, "Максимальная частота отклика сенсора во всей системе", "Force maximum touch polling rate system-wide", "Бөтә системала сенсорҙың максималь яуап тиҙлеге", "在所有系统界面开启最高触控回报率"),
                                checked = touchBoost,
                                onCheckedChange = { enabled ->
                                    touchBoost = enabled
                                    LspServiceBridge.setBoolean(LspPrefs.KEY_TOUCH_BOOST, enabled)
                                    scope.launch {
                                        notifyResult(DisplayController.setTouchBoost(enabled))
                                    }
                                },
                            )
                        }
                    }
                }
            }

            DisplaySubTab.OLED_COLOR -> {
                item(key = "oled_brightness") {
                    SettingsSection(
                        title = tr(lang, "Яркость и ШИМ", "Brightness & PWM", "Яҡтылыҡ һәм ШИМ", "峰值亮度与护眼调光"),
                    )
                    SettingsGroup {
                        if (caps.supportsHbm) {
                            SettingsSwitchPreference(
                                title = tr(lang, "Ручной HBM Boost", "Manual HBM Boost", "Ҡулдан HBM Boost", "手动开启户外高亮度 (HBM)"),
                                summary = tr(lang, "Включает повышенную пиковую яркость OLED вручную", "Force outdoor High Brightness Mode manually", "OLED пик яҡтылығын ҡулдан тоҡандыра", "手动强制激活 OLED 屏幕激发峰值亮度"),
                                checked = manualHbm,
                                onCheckedChange = { enabled ->
                                    manualHbm = enabled
                                    scope.launch {
                                        notifyResult(DisplayController.setManualHbm(enabled))
                                    }
                                },
                            )
                            SettingsDivider()
                        }
                        if (caps.supportsExtraDim) {
                            SettingsSwitchPreference(
                                title = tr(lang, "Extra Dim Pro (ниже минимума)", "Extra Dim Pro", "Extra Dim Pro (минимумдан түбәнерәк)", "超暗极暗调光 (Extra Dim Pro)"),
                                summary = tr(lang, "Уровень затемнения: ${extraDimLevel.roundToInt()}%", "Dim intensity: ${extraDimLevel.roundToInt()}%", "Ҡараңғылатыу кимәле: ${extraDimLevel.roundToInt()}%", "降低亮度强度：${extraDimLevel.roundToInt()}%"),
                                checked = extraDim,
                                onCheckedChange = { enabled ->
                                    extraDim = enabled
                                    scope.launch {
                                        notifyResult(
                                            DisplayController.setExtraDim(
                                                enabled,
                                                extraDimLevel.roundToInt(),
                                            ),
                                        )
                                    }
                                },
                            )
                            if (extraDim) {
                                Slider(
                                    value = extraDimLevel,
                                    onValueChange = { extraDimLevel = it },
                                    onValueChangeFinished = {
                                        scope.launch {
                                            DisplayController.setExtraDim(true, extraDimLevel.roundToInt())
                                        }
                                    },
                                    valueRange = 5f..95f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = tokens.primary,
                                        activeTrackColor = tokens.primary,
                                    ),
                                    modifier = Modifier.padding(horizontal = 20.dp),
                                )
                            }
                            SettingsDivider()
                        }
                        if (caps.supportsDcDimming) {
                            SettingsSwitchPreference(
                                title = tr(lang, "DC Dimming / Анти-ШИМ", "DC Dimming / Anti-Flicker", "DC Dimming / Анти-ШИМ", "全局类 DC 调光 / 防频闪"),
                                summary = tr(lang, "Снижение мерцания OLED на низкой яркости", "Reduce OLED PWM flicker at low brightness", "Түбән яҡтылыҡта OLED емелдәүен кәметә", "降低低亮度下的 OLED 屏幕 PWM 频闪"),
                                checked = dcDimming,
                                onCheckedChange = { enabled ->
                                    dcDimming = enabled
                                    scope.launch {
                                        notifyResult(DisplayController.setDcDimming(enabled))
                                    }
                                },
                            )
                            SettingsDivider()
                        }
                        if (caps.isOplusDevice) {
                            SettingsSwitchPreference(
                                title = tr(lang, "Запрет авто-затемнения при нагреве", "Disable thermal dimming", "Ҡыҙғанда авто-ҡараңғыланыуҙы тыйыу", "关闭机身发热自动降亮度"),
                                summary = tr(lang, "Отключает термоконтроль яркости и OSIE", "Bypass thermal brightness & OSIE throttling", "Яҡтылыҡ һәм OSIE термоконтролен һүндерә", "绕过温控对屏幕亮度与 OSIE 画质的限制"),
                                checked = thermalBrightnessBypass,
                                onCheckedChange = { enabled ->
                                    thermalBrightnessBypass = enabled
                                    scope.launch {
                                        notifyResult(DisplayController.setThermalDisplayBypass(enabled))
                                    }
                                },
                            )
                        }
                    }
                }

                item(key = "oled_color_modes") {
                    SettingsSection(
                        title = tr(lang, "Цветовые профили и HDR", "Color Profiles & HDR", "Төҫ профилдәре һәм HDR", "色彩模式与 HDR 增强"),
                    )
                    SettingsGroup {
                        if (caps.isOplusDevice) {
                            val profileLabels = when (lang) {
                                ResolvedLang.RU -> listOf("Яркий (Vivid)", "Естественный", "Pro P3", "Кино")
                                ResolvedLang.BA -> listOf("Сағыу (Vivid)", "Тәбиғи", "Pro P3", "Кино")
                                ResolvedLang.ZH -> listOf("鲜艳 (Vivid)", "自然柔和", "专业 P3", "影院模式")
                                ResolvedLang.EN -> listOf("Vivid", "Natural", "Pro P3", "Cinema")
                            }
                            val profileIds = remember { listOf(303, 300, 301, 302) }
                            ColorOsWindowDropdownPreference(
                                title = tr(lang, "Профили DisplayEngine", "DisplayEngine Profiles", "DisplayEngine профилдәре", "DisplayEngine 色彩配置"),
                                items = profileLabels,
                                selectedIndex = colorModeIdx,
                                onSelectedIndexChange = { idx ->
                                    colorModeIdx = idx
                                    scope.launch {
                                        notifyResult(DisplayController.setColorMode(profileIds[idx]))
                                    }
                                },
                            )
                            SettingsDivider()
                        }
                        SettingsSwitchPreference(
                            title = tr(lang, "Режим E-Ink / Бумага (Ч/Б)", "E-Ink / Paper Monochrome", "E-Ink / Ҡағыҙ режимы (Ҡара-аҡ)", "电子书 / 黑白阅读护眼模式"),
                            summary = tr(lang, "Мгновенный чёрно-белый экран для комфортного чтения", "Instant grayscale mode for reading", "Уҡыу өсөн тиҙ ҡара-аҡ экран", "一键切换黑白灰度显示以缓解视觉疲劳"),
                            checked = monochromeMode,
                            onCheckedChange = { enabled ->
                                monochromeMode = enabled
                                scope.launch {
                                    notifyResult(DisplayController.setMonochromeMode(enabled))
                                }
                            },
                        )
                        if (caps.supportsOsieHdr) {
                            SettingsDivider()
                            SettingsSwitchPreference(
                                title = tr(lang, "Усиление HDR / OSIE Tone Mapping", "Force OSIE / HDR Boost", "HDR / OSIE Tone Mapping көсәйтеү", "强制开启 OSIE 超感画质 / HDR 增强"),
                                summary = tr(lang, "Повышает контраст и динамический диапазон в видео", "Enhance video dynamic range and tone mapping", "Видеона контрастлыҡты һәм динамик диапазонды арттыра", "增强视频对比度与高动态范围色调映射"),
                                checked = osieHdrBoost,
                                onCheckedChange = { enabled ->
                                    osieHdrBoost = enabled
                                    scope.launch {
                                        notifyResult(DisplayController.setOsieHdrBoost(enabled))
                                    }
                                },
                            )
                        }
                        SettingsDivider()
                        SettingsSwitchPreference(
                            title = tr(lang, "Защита глаз (фильтр синего)", "Eye Comfort filter", "Күҙҙәрҙе һаҡлау (зәңгәр фильтры)", "舒适护眼模式（滤蓝光）"),
                            summary = tr(lang, "Быстрый переключатель тёплого фильтра для галереи и игр", "Quick toggle for eye-comfort color filter", "Галерея һәм уйындар өсөн йылы фильтр", "相册与游戏内快速开启暖色护眼色温"),
                            checked = eyeComfort,
                            onCheckedChange = { enabled ->
                                eyeComfort = enabled
                                scope.launch {
                                    notifyResult(DisplayController.setEyeComfort(enabled))
                                }
                            },
                        )
                    }
                }

                item(key = "oled_rgb_matrix") {
                    SettingsSection(
                        title = tr(lang, "Матрица RGB и насыщенность", "RGB Matrix & Saturation", "RGB матрицаһы һәм сағыулыҡ", "RGB 色彩校准与饱和度"),
                    )
                    SettingsGroup {
                        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
                            RgbSliderRow("R", gainR, tokens.primary) {
                                gainR = it
                                scope.launch {
                                    DisplayController.setColorMatrix(gainR, gainG, gainB, saturation)
                                }
                            }
                            RgbSliderRow("G", gainG, tokens.primary) {
                                gainG = it
                                scope.launch {
                                    DisplayController.setColorMatrix(gainR, gainG, gainB, saturation)
                                }
                            }
                            RgbSliderRow("B", gainB, tokens.primary) {
                                gainB = it
                                scope.launch {
                                    DisplayController.setColorMatrix(gainR, gainG, gainB, saturation)
                                }
                            }
                            RgbSliderRow(
                                tr(lang, "Насыщ.", "Sat", "Туйын.", "饱和度"),
                                saturation,
                                tokens.primary,
                                min = 0.2f,
                                max = 1.6f,
                            ) {
                                saturation = it
                                scope.launch {
                                    DisplayController.setColorMatrix(gainR, gainG, gainB, saturation)
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = tr(lang, "Сбросить матрицу", "Reset matrix", "Матрицаны ташлау", "重置色彩矩阵"),
                                color = tokens.primary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.clickable {
                                    hapticClick()
                                    gainR = 1f
                                    gainG = 1f
                                    gainB = 1f
                                    saturation = 1f
                                    scope.launch {
                                        notifyResult(DisplayController.setColorMatrix(1f, 1f, 1f, 1f))
                                    }
                                },
                            )
                        }
                    }
                }
            }

            DisplaySubTab.SCREEN -> {
                item(key = "screen_res_dpi") {
                    SettingsSection(
                        title = tr(lang, "Разрешение и масштаб", "Resolution & Scaling", "Асыҡлыҡ һәм масштаб", "分辨率与显示缩放"),
                    )
                    SettingsGroup {
                        if (caps.supportsMultiResolution) {
                            val resLabels = remember(caps, lang) {
                                listOf(tr(lang, "По умолчанию", "Default", "Төп көйләү", "系统默认")) +
                                    caps.resolutions.map { it.label }
                            }
                            ColorOsWindowDropdownPreference(
                                title = tr(lang, "Разрешение экрана", "Screen resolution", "Экран асыҡлығы", "屏幕分辨率"),
                                items = resLabels,
                                selectedIndex = selectedResIdx,
                                onSelectedIndexChange = { idx ->
                                    selectedResIdx = idx
                                    val opt = if (idx == 0) null else caps.resolutions.getOrNull(idx - 1)
                                    scope.launch {
                                        notifyResult(DisplayController.setResolution(opt))
                                    }
                                },
                            )
                            SettingsDivider()
                        }
                        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = tr(lang, "Кастомный DPI", "Custom DPI", "Шәхси DPI", "自定义最小宽度 (DPI)"),
                                    color = tokens.textPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                                Text(
                                    text = "${dpiValue.roundToInt()} dpi",
                                    color = tokens.primary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            Slider(
                                value = dpiValue,
                                onValueChange = { dpiValue = it },
                                onValueChangeFinished = {
                                    scope.launch {
                                        notifyResult(DisplayController.setDensity(dpiValue.roundToInt()))
                                    }
                                },
                                valueRange = 280f..620f,
                                colors = SliderDefaults.colors(
                                    thumbColor = tokens.primary,
                                    activeTrackColor = tokens.primary,
                                ),
                            )
                            Text(
                                text = tr(lang, "Сбросить DPI", "Reset DPI", "DPI-ҙы ташлау", "恢复默认 DPI"),
                                color = tokens.primary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.clickable {
                                    hapticClick()
                                    scope.launch {
                                        notifyResult(DisplayController.setDensity(null))
                                    }
                                },
                            )
                        }
                        SettingsDivider()
                        val virtualLabels = remember(lang) {
                            when (lang) {
                                ResolvedLang.RU -> listOf("Выкл", "720p (мини-экран)", "1080p (рабочий стол)")
                                ResolvedLang.BA -> listOf("Һүн.", "720p (мини-экран)", "1080p (эш өҫтәле)")
                                ResolvedLang.ZH -> listOf("关闭", "720p（浮窗副屏）", "1080p（桌面副屏）")
                                ResolvedLang.EN -> listOf("Off", "720p (overlay)", "1080p (desktop)")
                            }
                        }
                        val virtualSpecs = remember { listOf("", "1280x720/213", "1920x1080/320") }
                        ColorOsWindowDropdownPreference(
                            title = tr(lang, "Виртуальный второй экран", "Virtual secondary display", "Виртуаль икенсе экран", "虚拟副屏输出"),
                            items = virtualLabels,
                            selectedIndex = virtualDisplayIdx,
                            onSelectedIndexChange = { idx ->
                                virtualDisplayIdx = idx
                                scope.launch {
                                    notifyResult(DisplayController.setVirtualOverlayDisplay(virtualSpecs[idx]))
                                }
                            },
                        )
                        SettingsDivider()
                        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = tr(lang, "Скорость анимаций", "Animation scale", "Анимация тиҙлеге", "系统动画缩放倍速"),
                                    color = tokens.textPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                                Text(
                                    text = String.format(Locale.US, "%.2fx", animScale),
                                    color = tokens.primary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            Slider(
                                value = animScale,
                                onValueChange = {
                                    animScale = ((it * 20f).roundToInt() / 20f)
                                },
                                onValueChangeFinished = {
                                    scope.launch {
                                        notifyResult(DisplayController.setAnimationScale(animScale))
                                    }
                                },
                                valueRange = 0f..2f,
                                colors = SliderDefaults.colors(
                                    thumbColor = tokens.primary,
                                    activeTrackColor = tokens.primary,
                                ),
                            )
                        }
                    }
                }
            }

            DisplaySubTab.SYSTEM -> {
                item(key = "system_security_tools") {
                    SettingsSection(
                        title = tr(lang, "Безопасность и поведение", "Security & Behavior", "Хәүефһеҙлек һәм тәртип", "系统安全与屏幕行为"),
                    )
                    SettingsGroup {
                        SettingsSwitchPreference(
                            title = tr(lang, "Снять запрет скриншотов (FLAG_SECURE)", "Bypass FLAG_SECURE everywhere", "Скриншот тыйыуын алыу (FLAG_SECURE)", "全局解除禁止截图限制 (FLAG_SECURE)"),
                            summary = tr(
                                lang,
                                "Разрешает скриншоты и запись экрана в банках, Telegram и защищённых окнах",
                                "Allow screenshots and recording in protected apps",
                                "Банктарҙа, Telegram-да һәм һаҡланған тәҙрәләрҙә скриншот/яҙма рөхсәт итә",
                                "允许在银行应用、Telegram 私密聊天等受保护页面截屏和录屏",
                            ),
                            checked = disableFlagSecure,
                            enabled = isLsposedConnected,
                            onCheckedChange = { enabled ->
                                disableFlagSecure = enabled
                                LspServiceBridge.setBoolean(LspPrefs.KEY_DISABLE_FLAG_SECURE, enabled)
                            },
                        )
                        SettingsDivider()
                        SettingsSwitchPreference(
                            title = tr(lang, "Фильтр ложных пробуждений", "Suppress notification screen wake", "Ялған уяныуҙар фильтры", "屏蔽通知亮屏误唤醒"),
                            summary = tr(
                                lang,
                                "Запрещает пробуждение экрана уведомлениями и поднятием",
                                "Prevent screen wake from notifications and lift",
                                "Белдереүҙәрҙән һәм телефонды күтәреүҙән экранды уятыуҙы тыя",
                                "禁止来通知或抬手时自动点亮屏幕",
                            ),
                            checked = suppressWake,
                            onCheckedChange = { enabled ->
                                suppressWake = enabled
                                scope.launch {
                                    notifyResult(DisplayController.setSuppressWakeOnNotifications(enabled))
                                }
                            },
                        )
                    }
                }

                item(key = "system_diagnostics_per_app") {
                    SettingsSection(
                        title = tr(lang, "Тесты и профили", "Tests & Per-App Profiles", "Тестар һәм профилдәр", "屏幕检测与分应用配置"),
                    )
                    SettingsGroup {
                        SettingsCardRow(
                            title = tr(lang, "Тест OLED и битых пикселей", "OLED Uniformity & Dead Pixel Test", "OLED һәм ватыҡ пикселдәр тесты", "OLED 均匀度与坏点检测"),
                            summary = tr(
                                lang,
                                "5% / 10% серый, чистые цвета и живой счётчик Гц",
                                "5% / 10% grey uniformity and pure color check",
                                "5% / 10% һоро, таҙа төҫтәр һәм тере Гц иҫәпләгес",
                                "5% / 10% 深灰纯度、RGB 纯色坏点排查与实时刷新率测试",
                            ),
                            showArrow = true,
                            onClick = {
                                hapticClick()
                                showOledTest = true
                            },
                        )
                        if (caps.supportsHighRefreshRate) {
                            SettingsDivider()
                            SettingsCardRow(
                                title = tr(lang, "Профили дисплея по приложениям", "Per-App Display Profiles", "Ҡушымталар буйынса дисплей профилдәре", "分应用独立刷新率配置"),
                                summary = if (perAppRulesRaw.isBlank()) {
                                    tr(lang, "Не настроено", "No custom profiles", "Көйләнмәгән", "尚未配置自定义规则")
                                } else {
                                    perAppRulesRaw
                                },
                                showArrow = true,
                                onClick = {
                                    hapticClick()
                                    showPerAppPicker = !showPerAppPicker
                                },
                            )
                        }
                    }
                }

                if (showPerAppPicker && caps.supportsHighRefreshRate) {
                    item(key = "per_app_picker_list") {
                        PerAppProfileCard(
                            supportedHzList = caps.supportedHzList,
                            currentRules = perAppRulesRaw,
                            onUpdateRules = { updated ->
                                perAppRulesRaw = updated
                                LspServiceBridge.setString(LspPrefs.KEY_PER_APP_HZ_RULES, updated)
                            },
                        )
                    }
                }
            }
        }
    }

    if (showOledTest) {
        OledUniformityTestDialog(
            currentHz = caps.currentHz,
            onDismiss = { showOledTest = false },
        )
    }
}

@Composable
private fun RgbSliderRow(
    label: String,
    value: Float,
    accent: Color,
    min: Float = 0.4f,
    max: Float = 1.2f,
    onFinished: (Float) -> Unit,
) {
    val tokens = ColorOS17Theme.tokens
    var current by remember(value) { mutableFloatStateOf(value) }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = label,
            color = tokens.textPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.widthIn(min = 52.dp, max = 96.dp),
        )
        Slider(
            value = current,
            onValueChange = { current = it },
            onValueChangeFinished = { onFinished(current) },
            valueRange = min..max,
            colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent),
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun PerAppProfileCard(
    supportedHzList: List<Int>,
    currentRules: String,
    onUpdateRules: (String) -> Unit,
) {
    val context = LocalContext.current
    val tokens = ColorOS17Theme.tokens
    val lang = LocalAppLang.current
    var apps by remember { mutableStateOf<List<InstalledAppEntry>>(emptyList()) }
    LaunchedEffect(context) {
        apps = AppIconLoader.loadUserApps(context, limit = 15, iconSizePx = 96)
    }
    val ruleMap = remember(currentRules) {
        currentRules.split(";")
            .mapNotNull { entry ->
                val parts = entry.split("=")
                if (parts.size == 2) parts[0] to (parts[1].toIntOrNull() ?: 0) else null
            }
            .toMap()
            .toMutableMap()
    }
    val hzChoices = remember(supportedHzList, lang) {
        listOf(tr(lang, "Авто", "Auto", "Авто", "自动")) + supportedHzList.map { "$it Hz" }
    }

    SettingsGroup {
        apps.forEachIndexed { index, (pkg, label, icon) ->
            if (index > 0) SettingsDivider()
            val selectedHz = ruleMap[pkg] ?: 0
            val selectedIdx = if (selectedHz == 0) 0 else (supportedHzList.indexOf(selectedHz) + 1).coerceAtLeast(0)
            ColorOsWindowDropdownPreference(
                title = label,
                items = hzChoices,
                selectedIndex = selectedIdx,
                startAction = {
                    if (icon != null) {
                        Image(
                            bitmap = icon,
                            contentDescription = label,
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(7.dp)),
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Apps,
                            contentDescription = null,
                            tint = tokens.primary,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                },
                onSelectedIndexChange = { idx ->
                    val nextMap = ruleMap.toMutableMap()
                    if (idx == 0) {
                        nextMap.remove(pkg)
                    } else {
                        nextMap[pkg] = supportedHzList[idx - 1]
                    }
                    onUpdateRules(nextMap.entries.joinToString(";") { "${it.key}=${it.value}" })
                },
            )
        }
    }
}

@Composable
private fun OledUniformityTestDialog(
    currentHz: Int,
    onDismiss: () -> Unit,
) {
    val lang = LocalAppLang.current
    val slides = remember(lang) {
        listOf(
            tr(lang, "5% Серый (OLED)", "5% Grey (OLED)", "5% Һоро (OLED)", "5% 深灰 (OLED)") to Color(0xFF0D0D0D),
            tr(lang, "10% Серый", "10% Grey", "10% Һоро", "10% 浅灰") to Color(0xFF1A1A1A),
            tr(lang, "50% Серый", "50% Grey", "50% Һоро", "50% 中灰") to Color(0xFF808080),
            tr(lang, "Белый", "White", "Аҡ", "纯白") to Color.White,
            tr(lang, "Красный", "Red", "Ҡыҙыл", "纯红") to Color.Red,
            tr(lang, "Зелёный", "Green", "Йәшел", "纯绿") to Color.Green,
            tr(lang, "Синий", "Blue", "Зәңгәр", "纯蓝") to Color.Blue,
            tr(lang, "Чёрный (0 нит)", "Black (0 nit)", "Ҡара (0 нит)", "纯黑 (0 尼特)") to Color.Black,
        )
    }
    var index by remember { mutableIntStateOf(0) }
    val (label, color) = slides[index]

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(color)
                .clickable {
                    if (index + 1 < slides.size) {
                        index++
                    } else {
                        onDismiss()
                    }
                },
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 36.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f))
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Text(
                    text = "$label · ${currentHz} Hz",
                    color = Color.White,
                    fontSize = 12.sp,
                )
            }
        }
    }
}
