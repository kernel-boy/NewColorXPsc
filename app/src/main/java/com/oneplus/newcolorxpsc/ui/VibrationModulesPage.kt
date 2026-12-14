package com.oneplus.newcolorxpsc.ui

import android.content.pm.ApplicationInfo
import android.os.VibrationEffect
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
import androidx.compose.foundation.layout.defaultMinSize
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
import com.oneplus.newcolorxpsc.lsp.LspServiceBridge
import com.oneplus.newcolorxpsc.ui.common.AppIconLoader
import com.oneplus.newcolorxpsc.ui.common.InstalledAppEntry
import com.oneplus.newcolorxpsc.system.VibrationCapabilitiesDetector
import com.oneplus.newcolorxpsc.system.VibrationController
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private enum class VibrationSubTab(val ru: String, val en: String, val ba: String, val zh: String) {
    MOTOR("Мотор", "Motor", "Мотор", "线性马达"),
    GESTURES("Жесты", "Gestures", "Ишаралар", "手势导航"),
    SYSTEM_UI("Шторка и стол", "SystemUI", "Шторка һәм өҫтәл", "系统界面"),
    INPUT("Ввод и списки", "Input & Lists", "Индереү һәм исемлектәр", "输入与列表"),
    ALERTS("Вызовы и чат", "Alerts & Calls", "Шылтыратыуҙар һәм чат", "通知与通话"),
    GAMES_HOOKS("Игры и хуки", "Games & Hooks", "Уйындар һәм хуктар", "游戏与底层");

    fun label(lang: ResolvedLang): String = tr(lang, ru, en, ba, zh)
}

@Composable
fun VibrationModulesPage(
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
    val caps = remember(context) { VibrationCapabilitiesDetector.detect(context) }

    var activeTab by remember { mutableStateOf(VibrationSubTab.MOTOR) }

    // 1..6 Motor & Curve
    var globalIntensity by remember {
        mutableFloatStateOf(LspServiceBridge.getInt(context, LspPrefs.KEY_VIB_GLOBAL_INTENSITY, 100).toFloat())
    }
    var sharpMode by remember {
        mutableStateOf(LspServiceBridge.getBoolean(context, LspPrefs.KEY_VIB_SHARP_MODE, false))
    }
    var adaptiveSilent by remember { mutableStateOf(false) }
    var touchLevel by remember { mutableFloatStateOf(2f) }
    var ringLevel by remember { mutableFloatStateOf(2f) }
    var notifLevel by remember { mutableFloatStateOf(2f) }
    var alarmLevel by remember { mutableFloatStateOf(3f) }
    var lowBatteryLightTick by remember { mutableStateOf(false) }
    var customDurMs by remember { mutableFloatStateOf(16f) }
    var customAmp by remember { mutableFloatStateOf(200f) }

    // 7..12 Gestures & Nav
    var backGestureGradient by remember { mutableStateOf(true) }
    var recentsHoldClick by remember { mutableStateOf(true) }
    var physicalButtonClick by remember { mutableStateOf(false) }
    var screenshotShutter by remember { mutableStateOf(true) }
    var overscrollBump by remember { mutableStateOf(true) }
    var smallWindowHaptics by remember { mutableStateOf(true) }

    // 13..18 SystemUI & Launcher
    var sliderTicks by remember { mutableStateOf(true) }
    var qsTileAsymmetry by remember { mutableStateOf(true) }
    var shadeThresholdSnap by remember { mutableStateOf(true) }
    var launcherDragHaptics by remember { mutableStateOf(true) }
    var powerMenuHaptics by remember { mutableStateOf(true) }
    var fodStyleIdx by remember { mutableIntStateOf(0) }

    // 19..22, 32, 40 Input & Lists
    var forceImeHaptics by remember { mutableStateOf(false) }
    var distinctKeyHaptics by remember { mutableStateOf(false) }
    var textSelectionTicks by remember { mutableStateOf(true) }
    var pickerRatchetTicks by remember { mutableStateOf(true) }
    var globalTapHaptics by remember { mutableStateOf(false) }
    var rotorStepIdx by remember { mutableIntStateOf(1) }

    // 23..28, 34, 35, 39 Alerts & Calls
    var perAppPatternsRaw by remember {
        mutableStateOf(LspServiceBridge.getString(context, "vib_per_app_patterns", ""))
    }
    var showPatternPicker by remember { mutableStateOf(false) }
    var vipContactRhythm by remember { mutableStateOf(false) }
    var callAnswerPulse by remember { mutableStateOf(true) }
    var escalatingAlarm by remember { mutableStateOf(false) }
    var chargeThresholdIdx by remember { mutableIntStateOf(0) }
    var superVoocPulse by remember { mutableStateOf(true) }
    var cooldownIdx by remember {
        val ms = LspServiceBridge.getInt(context, LspPrefs.KEY_VIB_COOLDOWN_MS, 0)
        mutableIntStateOf(
            when (ms) {
                1000 -> 1
                3000 -> 2
                5000 -> 3
                else -> 0
            },
        )
    }
    var hourlyChime by remember { mutableStateOf(false) }
    var networkPulse by remember { mutableStateOf(false) }

    // 29..31, 33, 36..38 Games, Media & Hooks
    var audioToHaptics by remember { mutableStateOf(false) }
    var game4dWhitelist by remember { mutableStateOf(false) }
    var metronomeRunning by remember { mutableStateOf(false) }
    var metronomeBpm by remember { mutableFloatStateOf(90f) }
    var cameraShutterHaptics by remember { mutableStateOf(true) }
    var blacklistRaw by remember {
        mutableStateOf(LspServiceBridge.getString(context, LspPrefs.KEY_VIB_BLACKLIST_PKGS, ""))
    }
    var showBlacklistPicker by remember { mutableStateOf(false) }
    var replaceLegacyLong by remember {
        mutableStateOf(LspServiceBridge.getBoolean(context, LspPrefs.KEY_VIB_REPLACE_LEGACY, false))
    }
    var thermalFpsWarning by remember { mutableStateOf(false) }

    // #31 Live silent metronome loop
    LaunchedEffect(metronomeRunning, metronomeBpm) {
        if (!metronomeRunning) return@LaunchedEffect
        while (metronomeRunning) {
            VibrationController.playCustomPulse(context, 14L, 210)
            val intervalMs = (60_000f / metronomeBpm.coerceIn(30f, 220f)).toLong()
            delay(intervalMs)
        }
    }

    fun savePrefBool(key: String, value: Boolean) {
        LspServiceBridge.setBoolean(key, value)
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
        if (!caps.hasVibrator) {
            item(key = "no_vibrator") {
                SettingsGroup {
                    SettingsCardRow(
                        title = tr(lang, "Вибромотор не обнаружен", "No vibrator hardware", "Вибромотор табылманы", "未检测到振动马达硬件"),
                        summary = tr(
                            lang,
                            "На этом устройстве отсутствует аппаратный вибромотор",
                            "This device has no haptic motor",
                            "Был ҡоролмала аппарат вибромоторы юҡ",
                            "此设备不具备硬件振动马达",
                        ),
                    )
                }
            }
            return@ColorOs17ScrollableScaffold
        }

        item(key = "vib_subtabs") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                VibrationSubTab.entries.forEach { tab ->
                    val selected = tab == activeTab
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (selected) tokens.primary else tokens.surfaceCard)
                            .clickable {
                                hapticTick()
                                activeTab = tab
                            }
                            .padding(horizontal = 15.dp, vertical = 9.dp),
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
            VibrationSubTab.MOTOR -> {
                item(key = "motor_power_curve") {
                    SettingsSection(title = tr(lang, "Мощность и кривая", "Power & Curve", "Ҡеүәт һәм кәкре", "振动强度与波形曲线"))
                    SettingsGroup {
                        if (caps.hasAmplitudeControl) {
                            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = tr(lang, "Глобальный множитель силы", "Global intensity multiplier", "Көстөң глобаль тапҡырлағысы", "全局振感强度倍增"),
                                        color = tokens.textPrimary,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Medium,
                                    )
                                    Text(
                                        text = "${globalIntensity.roundToInt()}%",
                                        color = tokens.primary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                                Slider(
                                    value = globalIntensity,
                                    onValueChange = { globalIntensity = it },
                                    onValueChangeFinished = {
                                        val pct = globalIntensity.roundToInt()
                                        LspServiceBridge.setInt(LspPrefs.KEY_VIB_GLOBAL_INTENSITY, pct)
                                        scope.launch {
                                            VibrationController.setGlobalOplusHapticStrength(pct)
                                        }
                                    },
                                    valueRange = 50f..200f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = tokens.primary,
                                        activeTrackColor = tokens.primary,
                                    ),
                                )
                            }
                            SettingsDivider()
                        }
                        SettingsSwitchPreference(
                            title = tr(lang, "Резкий механический отклик", "Sharp mechanical curve", "Киҫкен механик яуап", "清脆机械紧致振感"),
                            summary = if (!caps.hasAmplitudeControl) {
                                tr(lang, "Недоступно: вибромотор без контроля амплитуды", "Unavailable: motor lacks amplitude control", "Мөмкин түгел: амплитуда контроле юҡ", "不可用：当前马达不支持振幅调节")
                            } else {
                                tr(lang, "Короткий плотный импульс вместо мягкого затухания", "Crisp short pulse instead of soft decay", "Йомшаҡ һүнеү урынына ҡыҫҡа тығыҙ импульс", "将拖沓余震替换为干净利落的短促脉冲")
                            },
                            checked = sharpMode && caps.hasAmplitudeControl,
                            enabled = isLsposedConnected && caps.hasAmplitudeControl,
                            onCheckedChange = {
                                sharpMode = it
                                LspServiceBridge.setBoolean(LspPrefs.KEY_VIB_SHARP_MODE, it)
                            },
                        )
                        SettingsDivider()
                        SettingsSwitchPreference(
                            title = tr(lang, "Адаптивная сила в тихом/ночном режиме", "Adaptive silent/night intensity", "Тауышһыҙ/төнгө режимда адаптив көс", "静音/夜间模式自适应振感"),
                            summary = tr(lang, "Усиление в беззвучном режиме и смягчение ночью", "Boost in silent mode, soften at night", "Тауышһыҙ режимда көсәйтеү һәм төндә йомшартыу", "静音模式增强提醒，夜间时段柔和降档"),
                            checked = adaptiveSilent,
                            onCheckedChange = {
                                adaptiveSilent = it
                                savePrefBool("vib_adaptive_silent", it)
                            },
                        )
                        SettingsDivider()
                        SettingsSwitchPreference(
                            title = tr(lang, "Лёгкие «тики» при низком заряде (< 15%)", "Light ticks on low battery (< 15%)", "Түбән зарядта (< 15%) еңел «тиктар»", "低电量 (< 15%) 自动切换微弱轻振"),
                            summary = tr(lang, "Экономит батарею за счёт коротких микроимпульсов", "Switch to ultra-light pulses when battery is low", "Ҡыҫҡа микроимпульстар менән батареяны һаҡлай", "电量偏低时改用超短微脉冲以节省功耗"),
                            checked = lowBatteryLightTick,
                            onCheckedChange = {
                                lowBatteryLightTick = it
                                savePrefBool("vib_low_bat_light", it)
                            },
                        )
                    }
                }

                item(key = "motor_per_event") {
                    SettingsSection(title = tr(lang, "Уровни по типам событий", "Per-Event Levels", "Ваҡиға төрҙәре буйынса кимәлдәр", "按事件类型调节振动强度"))
                    SettingsGroup {
                        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                            EventLevelSlider(tr(lang, "Касания", "Touch", "Тейеү", "触控"), touchLevel, tokens.primary) {
                                touchLevel = it
                                scope.launch {
                                    VibrationController.applySystemIntensities(
                                        touchLevel.roundToInt(),
                                        ringLevel.roundToInt(),
                                        notifLevel.roundToInt(),
                                        alarmLevel.roundToInt(),
                                    )
                                }
                            }
                            EventLevelSlider(tr(lang, "Звонок", "Ring", "Шылтырау", "来电"), ringLevel, tokens.primary) {
                                ringLevel = it
                                scope.launch {
                                    VibrationController.applySystemIntensities(
                                        touchLevel.roundToInt(),
                                        ringLevel.roundToInt(),
                                        notifLevel.roundToInt(),
                                        alarmLevel.roundToInt(),
                                    )
                                }
                            }
                            EventLevelSlider(tr(lang, "Уведомл.", "Alerts", "Белд.", "通知"), notifLevel, tokens.primary) {
                                notifLevel = it
                                scope.launch {
                                    VibrationController.applySystemIntensities(
                                        touchLevel.roundToInt(),
                                        ringLevel.roundToInt(),
                                        notifLevel.roundToInt(),
                                        alarmLevel.roundToInt(),
                                    )
                                }
                            }
                            EventLevelSlider(tr(lang, "Будильник", "Alarm", "Уятҡыс", "闹钟"), alarmLevel, tokens.primary) {
                                alarmLevel = it
                                scope.launch {
                                    VibrationController.applySystemIntensities(
                                        touchLevel.roundToInt(),
                                        ringLevel.roundToInt(),
                                        notifLevel.roundToInt(),
                                        alarmLevel.roundToInt(),
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "motor_haptic_lab") {
                    SettingsSection(title = tr(lang, "Haptic Lab (Тест мотора)", "Haptic Lab", "Haptic Lab (Мотор тесты)", "触感实验室（马达测试）"))
                    SettingsGroup {
                        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                listOf(
                                    "Tick" to VibrationEffect.EFFECT_TICK,
                                    "Click" to VibrationEffect.EFFECT_CLICK,
                                    "Heavy" to VibrationEffect.EFFECT_HEAVY_CLICK,
                                    "Double" to VibrationEffect.EFFECT_DOUBLE_CLICK,
                                ).forEach { (label, effectId) ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(CircleShape)
                                            .background(tokens.primary.copy(alpha = 0.14f))
                                            .clickable {
                                                VibrationController.playPredefined(context, effectId)
                                            }
                                            .padding(vertical = 10.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = label,
                                            color = tokens.primary,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "${tr(lang, "Длительность", "Duration", "Оҙайлыҡ", "持续时长")}: ${customDurMs.roundToInt()} ms · ${tr(lang, "Амплитуда", "Amplitude", "Амплитуда", "振幅强度")}: ${customAmp.roundToInt()}",
                                color = tokens.textSummary,
                                fontSize = 12.sp,
                            )
                            Slider(
                                value = customDurMs,
                                onValueChange = { customDurMs = it },
                                valueRange = 5f..150f,
                                colors = SliderDefaults.colors(
                                    thumbColor = tokens.primary,
                                    activeTrackColor = tokens.primary,
                                ),
                            )
                            Slider(
                                value = customAmp,
                                onValueChange = { customAmp = it },
                                valueRange = 10f..255f,
                                colors = SliderDefaults.colors(
                                    thumbColor = tokens.primary,
                                    activeTrackColor = tokens.primary,
                                ),
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 40.dp)
                                    .clip(CircleShape)
                                    .background(tokens.primary)
                                    .clickable {
                                        VibrationController.playCustomPulse(
                                            context,
                                            customDurMs.toLong(),
                                            customAmp.roundToInt(),
                                        )
                                    }
                                    .padding(horizontal = 14.dp, vertical = 9.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = tr(lang, "Проверить импульс", "Fire custom pulse", "Импульсты тикшереү", "触发自定义脉冲测试"),
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        }
                    }
                }
            }

            VibrationSubTab.GESTURES -> {
                item(key = "gestures_nav") {
                    SettingsSection(title = tr(lang, "Жесты и физические кнопки", "Gestures & Buttons", "Ишаралар һәм физик төймәләр", "手势与实体按键振感"))
                    SettingsGroup {
                        SettingsSwitchPreference(
                            title = tr(lang, "Градация свайпа «Назад»", "Back gesture pull gradient", "«Кире» һыҙыуы градацияһы", "侧滑返回渐进阻力振感"),
                            summary = tr(lang, "Нарастающий отклик при оттягивании и щелчок при срабатывании", "Progressive pull resistance with snap confirmation", "Тартҡанда көсәйгән яуап һәм эшләгәндә сиртеү", "侧边滑动拉动时逐渐增强并在触发时清脆确认"),
                            checked = backGestureGradient,
                            enabled = isLsposedConnected,
                            onCheckedChange = {
                                backGestureGradient = it
                                savePrefBool("vib_back_gradient", it)
                            },
                        )
                        SettingsDivider()
                        SettingsSwitchPreference(
                            title = tr(lang, "Отклик перехода в «Недавние»", "Recents hold click", "«Һуңғылар»ға күсеү яуабы", "上滑悬停进入最近任务振动"),
                            checked = recentsHoldClick,
                            enabled = isLsposedConnected,
                            onCheckedChange = {
                                recentsHoldClick = it
                                savePrefBool("vib_recents_click", it)
                            },
                        )
                        SettingsDivider()
                        SettingsSwitchPreference(
                            title = tr(lang, "Вибрация на кнопки громкости и питания", "Volume & power button click", "Тауыш һәм һүндереү төймәләренә вибрация", "音量键与电源键点按反馈"),
                            checked = physicalButtonClick,
                            enabled = isLsposedConnected,
                            onCheckedChange = {
                                physicalButtonClick = it
                                savePrefBool("vib_hw_buttons", it)
                            },
                        )
                        SettingsDivider()
                        SettingsSwitchPreference(
                            title = tr(lang, "Отклик затвора при скриншоте", "Screenshot shutter pulse", "Скриншот яһағанда затвор яуабы", "截屏快门确认振动"),
                            checked = screenshotShutter,
                            enabled = isLsposedConnected,
                            onCheckedChange = {
                                screenshotShutter = it
                                savePrefBool("vib_screenshot_shutter", it)
                            },
                        )
                        SettingsDivider()
                        SettingsSwitchPreference(
                            title = tr(lang, "Удар у края списка (Overscroll Bump)", "Overscroll edge bump", "Исемлек ситенә бәрелеү (Overscroll)", "列表滚动触底机械碰撞反馈"),
                            checked = overscrollBump,
                            enabled = isLsposedConnected,
                            onCheckedChange = {
                                overscrollBump = it
                                savePrefBool("vib_overscroll_bump", it)
                            },
                        )
                        SettingsDivider()
                        SettingsSwitchPreference(
                            title = tr(lang, "Отклик мини-окон (Small Windows)", "Small window haptics", "Бәләкәй тәҙрәләр яуабы", "悬浮小窗交互振感"),
                            summary = tr(lang, "Вибрация при сворачивании, раскрытии и перемещении", "Haptics on minimize, expand and drag", "Бөтөрөгәндә, асҡанда һәм күсергәндә вибрация", "在缩小、展开与拖动浮窗时提供触觉反馈"),
                            checked = smallWindowHaptics,
                            enabled = isLsposedConnected,
                            onCheckedChange = {
                                smallWindowHaptics = it
                                savePrefBool("vib_small_window", it)
                            },
                        )
                    }
                }
            }

            VibrationSubTab.SYSTEM_UI -> {
                item(key = "sysui_launcher") {
                    SettingsSection(title = tr(lang, "Шторка, стол и отпечаток", "Shade, Launcher & FOD", "Шторка, эш өҫтәле һәм бармаҡ эҙе", "控制中心、桌面与屏下指纹"))
                    SettingsGroup {
                        SettingsSwitchPreference(
                            title = tr(lang, "Тики слайдеров яркости и звука", "Brightness & volume slider ticks", "Яҡтылыҡ һәм тауыш слайдеры тиктары", "亮度与音量滑动条刻度感振动"),
                            checked = sliderTicks,
                            enabled = isLsposedConnected,
                            onCheckedChange = {
                                sliderTicks = it
                                savePrefBool("vib_slider_ticks", it)
                            },
                        )
                        SettingsDivider()
                        SettingsSwitchPreference(
                            title = tr(lang, "Разный отклик вкл/выкл QS-тайлов", "Asymmetric QS tile haptics", "QS-тайлдарҙы ҡабыҙыу/һүндереү яуабы", "控制中心磁贴开关差异化振感"),
                            checked = qsTileAsymmetry,
                            enabled = isLsposedConnected,
                            onCheckedChange = {
                                qsTileAsymmetry = it
                                savePrefBool("vib_qs_asymmetry", it)
                            },
                        )
                        SettingsDivider()
                        SettingsSwitchPreference(
                            title = tr(lang, "Щелчок при раскрытии шторки", "Shade pull threshold snap", "Шторка асылғанда сиртеү", "下拉通知栏到达阈值吸附反馈"),
                            checked = shadeThresholdSnap,
                            enabled = isLsposedConnected,
                            onCheckedChange = {
                                shadeThresholdSnap = it
                                savePrefBool("vib_shade_snap", it)
                            },
                        )
                        SettingsDivider()
                        SettingsSwitchPreference(
                            title = tr(lang, "Отклик рабочего стола и папок", "Launcher drag & page haptics", "Эш өҫтәле һәм папкалар яуабы", "桌面翻页与拖动图标振动反馈"),
                            checked = launcherDragHaptics,
                            enabled = isLsposedConnected,
                            onCheckedChange = {
                                launcherDragHaptics = it
                                savePrefBool("vib_launcher_drag", it)
                            },
                        )
                        SettingsDivider()
                        SettingsSwitchPreference(
                            title = tr(lang, "Плотный отклик в меню питания", "Power menu hold haptics", "Һүндереү менюһында тығыҙ яуап", "电源菜单长按沉稳振感"),
                            checked = powerMenuHaptics,
                            enabled = isLsposedConnected,
                            onCheckedChange = {
                                powerMenuHaptics = it
                                savePrefBool("vib_power_menu", it)
                            },
                        )
                        SettingsDivider()
                        ColorOsWindowDropdownPreference(
                            title = tr(lang, "Стиль вибрации сканера отпечатка", "Fingerprint FOD haptic style", "Бармаҡ эҙе сканеры вибрация стиле", "屏下指纹解锁振动风格"),
                            items = when (lang) {
                                ResolvedLang.RU -> listOf("Стандартный", "Резкий клик", "Двойной импульс", "Без вибрации")
                                ResolvedLang.BA -> listOf("Стандарт", "Киҫкен клик", "Икеләтә импульс", "Вибрацияһыҙ")
                                ResolvedLang.ZH -> listOf("系统默认", "清脆单次点击", "双次脉冲", "关闭振动")
                                ResolvedLang.EN -> listOf("Default", "Crisp click", "Double pulse", "Off")
                            },
                            selectedIndex = fodStyleIdx,
                            onSelectedIndexChange = {
                                fodStyleIdx = it
                                LspServiceBridge.setInt("vib_fod_style", it)
                            },
                        )
                    }
                }
            }

            VibrationSubTab.INPUT -> {
                item(key = "input_lists") {
                    SettingsSection(title = tr(lang, "Клавиатура, текст и списки", "Keyboard, Text & Lists", "Клавиатура, текст һәм исемлектәр", "输入法、文本与滚动列表"))
                    SettingsGroup {
                        SettingsSwitchPreference(
                            title = tr(lang, "Принудительная вибрация любых клавиатур", "Force haptics for all IMEs", "Бөтә клавиатуралар өсөн мәжбүри вибрация", "为所有第三方输入法强制启用按键振动"),
                            checked = forceImeHaptics,
                            enabled = isLsposedConnected,
                            onCheckedChange = {
                                forceImeHaptics = it
                                savePrefBool("vib_force_ime", it)
                            },
                        )
                        SettingsDivider()
                        SettingsSwitchPreference(
                            title = tr(lang, "Разный клик на Пробел/Enter/Backspace", "Distinct Space/Enter/Backspace", "Бушлыҡ/Enter/Backspace өсөн төрлө клик", "空格/回车/退格键差异化按键振感"),
                            checked = distinctKeyHaptics,
                            enabled = isLsposedConnected,
                            onCheckedChange = {
                                distinctKeyHaptics = it
                                savePrefBool("vib_distinct_keys", it)
                            },
                        )
                        SettingsDivider()
                        SettingsSwitchPreference(
                            title = tr(lang, "Тики выделения текста и лупы", "Text selection & loupe ticks", "Текст һайлау һәм лупа тиктары", "选择文本与放大镜移动刻度振动"),
                            checked = textSelectionTicks,
                            enabled = isLsposedConnected,
                            onCheckedChange = {
                                textSelectionTicks = it
                                savePrefBool("vib_text_selection", it)
                            },
                        )
                        SettingsDivider()
                        SettingsSwitchPreference(
                            title = tr(lang, "Трещотка барабанов времени и даты", "Picker wheel ratchet ticks", "Ваҡыт һәм дата барабаны шытырҙауы", "时间日期滚轮选择器棘轮振感"),
                            checked = pickerRatchetTicks,
                            enabled = isLsposedConnected,
                            onCheckedChange = {
                                pickerRatchetTicks = it
                                savePrefBool("vib_picker_ratchet", it)
                            },
                        )
                        SettingsDivider()
                        SettingsSwitchPreference(
                            title = tr(lang, "Global Tap Haptics (везде)", "Global Tap Haptics", "Global Tap Haptics (һәр ерҙә)", "全局点击触感 (所有应用)"),
                            summary = tr(lang, "Добавляет лёгкий отклик даже в старых приложениях", "Add subtle haptic feedback to legacy apps", "Иҫке ҡушымталарҙа ла еңел яуап өҫтәй", "为未适配触感的老旧应用添加全局轻点击振感"),
                            checked = globalTapHaptics,
                            enabled = isLsposedConnected,
                            onCheckedChange = {
                                globalTapHaptics = it
                                savePrefBool("vib_global_tap", it)
                            },
                        )
                        SettingsDivider()
                        ColorOsWindowDropdownPreference(
                            title = tr(lang, "Шаг «Механического ротора»", "Mechanical rotor step", "«Механик ротор» аҙымы", "机械旋钮刻度感步长"),
                            items = when (lang) {
                                ResolvedLang.RU -> listOf("Мелкий (1%)", "Средний (5%)", "Крупный (10%)")
                                ResolvedLang.BA -> listOf("Ваҡ (1%)", "Уртаса (5%)", "Эре (10%)")
                                ResolvedLang.ZH -> listOf("细腻 (1%)", "适中 (5%)", "明显 (10%)")
                                ResolvedLang.EN -> listOf("Fine (1%)", "Medium (5%)", "Coarse (10%)")
                            },
                            selectedIndex = rotorStepIdx,
                            onSelectedIndexChange = {
                                rotorStepIdx = it
                                LspServiceBridge.setInt("vib_rotor_step", it)
                            },
                        )
                    }
                }
            }

            VibrationSubTab.ALERTS -> {
                item(key = "alerts_calls_charging") {
                    SettingsSection(title = tr(lang, "Уведомления, звонки и зарядка", "Alerts, Calls & Charging", "Белдереүҙәр, шылтыратыуҙар һәм зарядка", "通知提醒、通话与充电状态"))
                    SettingsGroup {
                        SettingsCardRow(
                            title = tr(lang, "Паттерны вибрации по приложениям", "Per-App Vibration Patterns", "Ҡушымталар буйынса вибрация өлгөләре", "分应用自定义通知振动节奏"),
                            summary = if (perAppPatternsRaw.isBlank()) {
                                tr(lang, "Назначьте уникальный ритм для Telegram, банков и др.", "Custom rhythm per app", "Telegram, банктар һ.б. өсөн үҙенсәлекле ритм ҡуйығыҙ", "为微信、Telegram 或银行应用设置独特振动节奏")
                            } else {
                                perAppPatternsRaw
                            },
                            showArrow = true,
                            onClick = {
                                hapticClick()
                                showPatternPicker = !showPatternPicker
                            },
                        )
                        SettingsDivider()
                        SettingsSwitchPreference(
                            title = tr(lang, "Особый ритм для VIP-контактов", "VIP contact vibration rhythm", "VIP-бәйләнештәр өсөн айырым ритм", "重要联系人专属来电振动节奏"),
                            checked = vipContactRhythm,
                            enabled = isLsposedConnected,
                            onCheckedChange = {
                                vipContactRhythm = it
                                savePrefBool("vib_vip_contacts", it)
                            },
                        )
                        SettingsDivider()
                        SettingsSwitchPreference(
                            title = tr(lang, "Импульс при ответе собеседника", "Call answered / ended pulse", "Әңгәмәсе яуап биргәндә импульс", "通话接通与挂断确认振动"),
                            checked = callAnswerPulse,
                            enabled = isLsposedConnected,
                            onCheckedChange = {
                                callAnswerPulse = it
                                savePrefBool("vib_call_answer", it)
                            },
                        )
                        SettingsDivider()
                        SettingsSwitchPreference(
                            title = tr(lang, "Нарастающая вибрация будильника", "Escalating alarm vibration", "Уятҡыстың көсәйеүсе вибрацияһы", "闹钟振感由弱渐强"),
                            checked = escalatingAlarm,
                            enabled = isLsposedConnected,
                            onCheckedChange = {
                                escalatingAlarm = it
                                savePrefBool("vib_escalating_alarm", it)
                            },
                        )
                        SettingsDivider()
                        ColorOsWindowDropdownPreference(
                            title = tr(lang, "Анти-спам вибрации (Cooldown)", "Anti-spam cooldown", "Вибрация анти-спамы (Cooldown)", "防消息轰炸振动冷却间隔"),
                            items = when (lang) {
                                ResolvedLang.RU -> listOf("Выкл", "1 секунда", "3 секунды", "5 секунд")
                                ResolvedLang.BA -> listOf("Һүн.", "1 секунд", "3 секунд", "5 секунд")
                                ResolvedLang.ZH -> listOf("关闭", "1 秒", "3 秒", "5 秒")
                                ResolvedLang.EN -> listOf("Off", "1 second", "3 seconds", "5 seconds")
                            },
                            selectedIndex = cooldownIdx,
                            onSelectedIndexChange = { idx ->
                                cooldownIdx = idx
                                val ms = when (idx) {
                                    1 -> 1000
                                    2 -> 3000
                                    3 -> 5000
                                    else -> 0
                                }
                                LspServiceBridge.setInt(LspPrefs.KEY_VIB_COOLDOWN_MS, ms)
                            },
                        )
                        SettingsDivider()
                        ColorOsWindowDropdownPreference(
                            title = tr(lang, "Сигнал окончания зарядки", "Charge target pulse", "Зарядка тамамланыу сигналы", "充电达到目标电量提示脉冲"),
                            items = when (lang) {
                                ResolvedLang.RU -> listOf("Выкл", "При 80%", "При 100%")
                                ResolvedLang.BA -> listOf("Һүн.", "80% тулғас", "100% тулғас")
                                ResolvedLang.ZH -> listOf("关闭", "充至 80% 时", "充至 100% 时")
                                ResolvedLang.EN -> listOf("Off", "At 80%", "At 100%")
                            },
                            selectedIndex = chargeThresholdIdx,
                            onSelectedIndexChange = {
                                chargeThresholdIdx = it
                                LspServiceBridge.setInt("vib_charge_target", it)
                            },
                        )
                        SettingsDivider()
                        SettingsSwitchPreference(
                            title = tr(lang, "Импульс SuperVOOC / зарядки", "SuperVOOC connect pulse", "SuperVOOC / зарядка импульсы", "SuperVOOC 快充插入确认振感"),
                            checked = superVoocPulse,
                            onCheckedChange = {
                                superVoocPulse = it
                                savePrefBool("vib_supervooc_pulse", it)
                            },
                        )
                        SettingsDivider()
                        SettingsSwitchPreference(
                            title = tr(lang, "Тайный почасовой «тик»", "Silent hourly chime", "Йәшерен сәғәт һайын «тик»", "整点无声轻震报时"),
                            checked = hourlyChime,
                            onCheckedChange = {
                                hourlyChime = it
                                savePrefBool("vib_hourly_chime", it)
                            },
                        )
                        SettingsDivider()
                        SettingsSwitchPreference(
                            title = tr(lang, "Сигнал смены сети / Wi-Fi", "Network / Wi-Fi state pulse", "Селтәр / Wi-Fi алмашыныу сигналы", "移动网络 / Wi-Fi 切换状态脉冲"),
                            checked = networkPulse,
                            onCheckedChange = {
                                networkPulse = it
                                savePrefBool("vib_network_pulse", it)
                            },
                        )
                    }
                }

                if (showPatternPicker) {
                    item(key = "per_app_pattern_picker") {
                        PerAppPatternCard(
                            currentRaw = perAppPatternsRaw,
                            onUpdate = { updated ->
                                perAppPatternsRaw = updated
                                LspServiceBridge.setString("vib_per_app_patterns", updated)
                            },
                        )
                    }
                }
            }

            VibrationSubTab.GAMES_HOOKS -> {
                item(key = "games_media_hooks") {
                    SettingsSection(title = tr(lang, "Игры, медиа и системные хуки", "Games, Media & Hooks", "Уйындар, медиа һәм система хуктары", "游戏、影音与系统底层 Hook"))
                    SettingsGroup {
                        SettingsSwitchPreference(
                            title = tr(lang, "Audio-to-Haptics (4D под звук)", "Audio-to-Haptics (4D sound)", "Audio-to-Haptics (Тауышҡа 4D)", "音频实时转振动 (4D 听感振动)"),
                            summary = tr(lang, "Преобразование низких частот звука в импульсы мотора", "Convert low-frequency audio into haptic pulses", "Тауыштың түбән йышлыҡтарын мотор импульстарына әйләндерә", "将音频低频鼓点实时转换为线性马达触觉脉冲"),
                            checked = audioToHaptics,
                            onCheckedChange = {
                                audioToHaptics = it
                                savePrefBool("vib_audio_4d", it)
                            },
                        )
                        if (caps.isOplusDevice) {
                            SettingsDivider()
                            SettingsSwitchPreference(
                                title = tr(lang, "4D-вибрация в любых играх", "4D haptics in all games", "Теләһә ниндәй уйында 4D-вибрация", "在所有游戏中解锁 4D 振感"),
                                summary = tr(lang, "Снимает белый список Oplus RichTap для игр", "Bypass Oplus RichTap game whitelist", "Уйындар өсөн Oplus RichTap аҡ исемлеген ала", "解除 Oplus RichTap 游戏白名单限制"),
                                checked = game4dWhitelist,
                                enabled = isLsposedConnected,
                                onCheckedChange = {
                                    game4dWhitelist = it
                                    savePrefBool("vib_game_4d_all", it)
                                },
                            )
                        }
                        SettingsDivider()
                        SettingsSwitchPreference(
                            title = tr(lang, "Отклик камеры и переключения линз", "Camera shutter & lens switch", "Камера һәм линза алмаштырыу яуабы", "相机快门与切换镜头机械振动"),
                            checked = cameraShutterHaptics,
                            enabled = isLsposedConnected,
                            onCheckedChange = {
                                cameraShutterHaptics = it
                                savePrefBool("vib_camera_lens", it)
                            },
                        )
                        SettingsDivider()
                        SettingsSwitchPreference(
                            title = tr(lang, "Замена длинного жужжания на клики", "Replace legacy buzzes with clicks", "Оҙайлы бызылдауҙы кликка алмаштырыу", "将老旧长嗡鸣替换为清脆点按"),
                            summary = tr(lang, "Перехватывает vibrate(18–140 мс) и заменяет на чёткий 12 мс клик", "Intercept legacy long vibrations into crisp 12ms linear clicks", "vibrate(18–140 мс)-ты тота һәм 12 мс аныҡ кликка алмаштыра", "拦截应用调用的 18–140 毫秒传统振动并重映射为 12 毫秒线性清脆点击"),
                            checked = replaceLegacyLong,
                            enabled = isLsposedConnected,
                            onCheckedChange = {
                                replaceLegacyLong = it
                                LspServiceBridge.setBoolean(LspPrefs.KEY_VIB_REPLACE_LEGACY, it)
                            },
                        )
                        SettingsDivider()
                        SettingsSwitchPreference(
                            title = tr(lang, "Сигнал перегрева или падения FPS", "Thermal / FPS drop warning pulse", "Ҡыҙыу йәки FPS төшөү сигналы", "机身过热或帧率骤降警示脉冲"),
                            checked = thermalFpsWarning,
                            onCheckedChange = {
                                thermalFpsWarning = it
                                savePrefBool("vib_thermal_fps_warn", it)
                            },
                        )
                        SettingsDivider()
                        SettingsCardRow(
                            title = tr(lang, "Чёрный список вибрации приложений", "App vibration blacklist", "Ҡушымталарҙың вибрация ҡара исемлеге", "应用振动黑名单管理"),
                            summary = if (blacklistRaw.isBlank()) {
                                tr(lang, "Запретить выбранным приложениям вибрировать", "Block vibration per app", "Һайланған ҡушымталарға вибрацияны тыйыу", "禁止所选应用触发马达振动")
                            } else {
                                blacklistRaw
                            },
                            showArrow = true,
                            onClick = {
                                hapticClick()
                                showBlacklistPicker = !showBlacklistPicker
                            },
                        )
                    }
                }

                if (showBlacklistPicker) {
                    item(key = "vib_blacklist_picker") {
                        VibrationBlacklistCard(
                            currentRaw = blacklistRaw,
                            onUpdate = { updated ->
                                blacklistRaw = updated
                                LspServiceBridge.setString(LspPrefs.KEY_VIB_BLACKLIST_PKGS, updated)
                            },
                        )
                    }
                }

                item(key = "silent_metronome") {
                    SettingsSection(title = tr(lang, "Вибро-метроном и дыхание", "Silent Metronome", "Вибро-метроном һәм тын алыу", "静音振动节拍器"))
                    SettingsGroup {
                        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = tr(lang, "Темп метронома", "Metronome BPM", "Метроном темпы", "节拍速度 (BPM)"),
                                    color = tokens.textPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                                Text(
                                    text = "${metronomeBpm.roundToInt()} BPM",
                                    color = tokens.primary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            Slider(
                                value = metronomeBpm,
                                onValueChange = { metronomeBpm = it },
                                valueRange = 40f..200f,
                                colors = SliderDefaults.colors(
                                    thumbColor = tokens.primary,
                                    activeTrackColor = tokens.primary,
                                ),
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 40.dp)
                                    .clip(CircleShape)
                                    .background(if (metronomeRunning) Color(0xFFE53935) else tokens.primary)
                                    .clickable {
                                        hapticClick()
                                        metronomeRunning = !metronomeRunning
                                    }
                                    .padding(horizontal = 14.dp, vertical = 9.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = if (metronomeRunning) {
                                        tr(lang, "Остановить метроном", "Stop metronome", "Метрономды туҡтатыу", "停止节拍器")
                                    } else {
                                        tr(lang, "Запустить метроном", "Start metronome", "Метрономды башлау", "启动节拍器")
                                    },
                                    color = Color.White,
                                    fontSize = 14.sp,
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

@Composable
private fun EventLevelSlider(
    label: String,
    value: Float,
    accent: Color,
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
            modifier = Modifier.widthIn(min = 76.dp, max = 112.dp),
        )
        Slider(
            value = current,
            onValueChange = { current = it },
            onValueChangeFinished = { onFinished(current) },
            valueRange = 0f..3f,
            steps = 2,
            colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent),
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun PerAppPatternCard(
    currentRaw: String,
    onUpdate: (String) -> Unit,
) {
    val context = LocalContext.current
    val tokens = ColorOS17Theme.tokens
    val lang = LocalAppLang.current
    var apps by remember { mutableStateOf<List<InstalledAppEntry>>(emptyList()) }
    LaunchedEffect(context) {
        apps = AppIconLoader.loadUserApps(context, limit = 12, iconSizePx = 96)
    }
    val map = remember(currentRaw) {
        currentRaw.split(";").mapNotNull {
            val p = it.split("=")
            if (p.size == 2) p[0] to (p[1].toIntOrNull() ?: 0) else null
        }.toMap().toMutableMap()
    }
    val patterns = remember(lang) {
        when (lang) {
            ResolvedLang.RU -> listOf("Стандарт", "Двойной", "Тройной (SOS)", "Сердцебиение")
            ResolvedLang.BA -> listOf("Стандарт", "Икеләтә", "Өсләтә (SOS)", "Йөрәк тибеше")
            ResolvedLang.ZH -> listOf("系统默认", "双次轻敲", "三次连击 (SOS)", "心跳双震")
            ResolvedLang.EN -> listOf("Default", "Double", "Triple", "Heartbeat")
        }
    }

    SettingsGroup {
        apps.forEachIndexed { idx, (pkg, label, icon) ->
            if (idx > 0) SettingsDivider()
            ColorOsWindowDropdownPreference(
                title = label,
                items = patterns,
                selectedIndex = (map[pkg] ?: 0).coerceIn(0, patterns.lastIndex),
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
                onSelectedIndexChange = { choice ->
                    when (choice) {
                        1 -> VibrationController.playPattern(context, longArrayOf(0, 18, 70, 18), intArrayOf(0, 220, 0, 220))
                        2 -> VibrationController.playPattern(context, longArrayOf(0, 16, 60, 16, 60, 16), intArrayOf(0, 220, 0, 220, 0, 220))
                        3 -> VibrationController.playPattern(context, longArrayOf(0, 20, 90, 35), intArrayOf(0, 180, 0, 255))
                    }
                    val next = map.toMutableMap()
                    if (choice == 0) next.remove(pkg) else next[pkg] = choice
                    onUpdate(next.entries.joinToString(";") { "${it.key}=${it.value}" })
                },
            )
        }
    }
}

@Composable
private fun VibrationBlacklistCard(
    currentRaw: String,
    onUpdate: (String) -> Unit,
) {
    val context = LocalContext.current
    val tokens = ColorOS17Theme.tokens
    var apps by remember { mutableStateOf<List<InstalledAppEntry>>(emptyList()) }
    LaunchedEffect(context) {
        apps = AppIconLoader.loadUserApps(context, limit = 15, iconSizePx = 96)
    }
    val blocked = remember(currentRaw) {
        currentRaw.split(";").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
    }

    SettingsGroup {
        apps.forEachIndexed { idx, (pkg, label, icon) ->
            if (idx > 0) SettingsDivider()
            SettingsSwitchPreference(
                title = label,
                summary = pkg,
                checked = pkg in blocked,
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
                onCheckedChange = { shouldBlock ->
                    val next = blocked.toMutableSet()
                    if (shouldBlock) next.add(pkg) else next.remove(pkg)
                    onUpdate(next.joinToString(";"))
                },
            )
        }
    }
}
