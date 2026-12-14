package com.oneplus.newcolorxpsc.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.oneplus.coloros17.ui.bottombar.ColorOs17ScrollableScaffold
import com.oneplus.coloros17.ui.bottombar.ColorOsTopBarButton
import com.oneplus.coloros17.ui.components.ColorOS17GroupedCard
import com.oneplus.coloros17.ui.components.ColorOS17SpotlightSlider
import com.oneplus.coloros17.ui.components.SettingsCardRow
import com.oneplus.coloros17.ui.components.SettingsDivider
import com.oneplus.coloros17.ui.components.SettingsGroup
import com.oneplus.coloros17.ui.components.SettingsSection
import com.oneplus.coloros17.ui.components.SettingsSwitchPreference
import com.oneplus.coloros17.ui.components.rememberHapticClick
import com.oneplus.coloros17.ui.components.rememberHapticTick
import com.oneplus.coloros17.ui.glass.ColorOsLiquidIconBadge
import com.oneplus.coloros17.ui.theme.ColorOS17Theme
import com.oneplus.newcolorxpsc.system.DeviceCompatibility
import com.oneplus.newcolorxpsc.ui.common.ModulePctSliderRow
import com.oneplus.newcolorxpsc.lsp.LspPrefs
import com.oneplus.newcolorxpsc.lsp.LspServiceBridge
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private val FpTintPresets = listOf(
    0xFF00E5FF.toInt() to "Cyan",
    0xFFFF2D55.toInt() to "OnePlus Red",
    0xFF8A2BE2.toInt() to "Violet",
    0xFF00E676.toInt() to "Emerald",
    0xFFFFB300.toInt() to "Amber",
    0xFFFFFFFF.toInt() to "White",
)

@Composable
fun SystemUiModulesPage(
    title: String,
    strings: AppStrings,
    isLsposedConnected: Boolean,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val tokens = ColorOS17Theme.tokens
    val hapticClick = rememberHapticClick()
    val hapticTick = rememberHapticTick()
    val lang = LocalAppLang.current
    val compat = remember(context) { DeviceCompatibility.detect(context) }
    val fluidSupported = compat.isOplusFamily && (compat.colorOsMajor == 0 || compat.colorOsMajor >= 14)
    val udfpsSupported = compat.hasUdfps && compat.isOplusFamily

    var blurPct by remember {
        mutableIntStateOf(
            LspServiceBridge.getInt(
                context,
                LspPrefs.KEY_SYSUI_BLUR_INTENSITY_PCT,
                LspPrefs.DEFAULT_SYSUI_BLUR_INTENSITY_PCT,
            ),
        )
    }
    var fpCustomTint by remember {
        mutableStateOf(
            LspServiceBridge.getBoolean(context, LspPrefs.KEY_SYSUI_FP_CUSTOM_TINT, false),
        )
    }
    var fpTintColor by remember {
        mutableIntStateOf(
            LspServiceBridge.getInt(
                context,
                LspPrefs.KEY_SYSUI_FP_TINT_COLOR,
                LspPrefs.DEFAULT_SYSUI_FP_TINT_COLOR,
            ),
        )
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
    ) {
        item(key = "sysui_preview") {
            PreviewCardBox(label = tr(lang, "Предпросмотр статус-бара", "Status Bar Preview", "Статус-барҙы алдан ҡарау", "状态栏效果预览")) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF0B0E14), RoundedCornerShape(16.dp))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        PreviewStatusBarClock()
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "12.4 MB/s",
                                color = Color(0xFF8CE99A),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                text = "5G  92%",
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 12.sp,
                            )
                        }
                    }
                }
            }
        }

        item(key = "sysui_statusbar_speed") {
            SettingsSection(title = tr(lang, "Статус-бар и скорость сети", "Status Bar & Net Speed", "Статус-бар һәм селтәр тиҙлеге", "状态栏与实时网速"))
            SettingsGroup {
                ModuleSwitchItem(
                    key = LspPrefs.KEY_SYSUI_CLOCK_SECONDS,
                    titleRu = "Часы с секундами",
                    titleEn = "Show clock seconds",
                    summaryRu = "Отображать секунды в строке состояния и защитить от сброса OTA",
                    summaryEn = "Display seconds on the status bar clock and block OTA reset",
                    titleBa = "Секундлы сәғәт",
                    titleZh = "状态栏时间显示秒数",
                    summaryBa = "Хәл юлында секундтарҙы күрһәтеү һәм OTA ташлауынан һаҡлау",
                    summaryZh = "在状态栏时钟显示秒数并防止系统更新后重置",
                    enabled = isLsposedConnected,
                )
                SettingsDivider()
                ModuleSwitchItem(
                    key = LspPrefs.KEY_SYSUI_NETSPEED_FAST,
                    titleRu = "Быстрое обновление скорости сети (1 сек)",
                    titleEn = "Fast network speed refresh (1s)",
                    summaryRu = "Снижает интервал опроса индикатора с 4 сек до 1 сек",
                    summaryEn = "Speeds up net speed indicator refresh from 4s to 1s",
                    titleBa = "Селтәр тиҙлеген тиҙ яңыртыу (1 сек)",
                    titleZh = "网速刷新频率加速至 1 秒",
                    summaryBa = "Индикаторҙы яңыртыу ваҡытын 4 секундтан 1 секундҡа кәметә",
                    summaryZh = "将状态栏网速刷新间隔由 4 秒缩短为 1 秒",
                    enabled = isLsposedConnected,
                )
                SettingsDivider()
                ModuleSwitchItem(
                    key = LspPrefs.KEY_SYSUI_NETSPEED_HIDE_ZERO,
                    titleRu = "Скрывать скорость сети при простое (<1 КБ/с)",
                    titleEn = "Hide idle network speed (<1 KB/s)",
                    summaryRu = "Автоматически прячет нулевой счётчик в статус-баре",
                    summaryEn = "Automatically hides near-zero speed indicator in status bar",
                    titleBa = "Селтәр тиҙлеген буш торғанда йәшереү (<1 КБ/с)",
                    titleZh = "无流量时自动隐藏网速 (<1 KB/s)",
                    summaryBa = "Статус-барҙа нуль тиҙлек күрһәткесен автоматик йәшерә",
                    summaryZh = "网速接近零时自动隐藏状态栏网速计数",
                    enabled = isLsposedConnected,
                )
                SettingsDivider()
                ModuleSwitchItem(
                    key = LspPrefs.KEY_SYSUI_DOUBLE_TAP_SLEEP,
                    titleRu = "Двойной тап по статус-бару — сон",
                    titleEn = "Double-tap status bar to sleep",
                    summaryRu = "Мгновенно гасит экран по двойному касанию верхней полосы",
                    summaryEn = "Locks & turns off screen on status bar double-tap",
                    titleBa = "Статус-барға ике баҫыу — йоҡо",
                    titleZh = "双击状态栏息屏锁屏",
                    summaryBa = "Өҫкө һыҙатҡа ике тапҡыр баҫҡанда экранды тиҙ һүндерә",
                    summaryZh = "双击顶部状态栏空白处快速锁屏息屏",
                    enabled = isLsposedConnected,
                )
            }
        }

        item(key = "sysui_hide_icons") {
            SettingsSection(title = tr(lang, "Скрытие значков статус-бара", "Hide Status Bar Icons", "Статус-бар тамғаларын йәшереү", "隐藏状态栏图标"))
            SettingsGroup {
                ModuleSwitchItem(
                    key = LspPrefs.KEY_SYSUI_HIDE_VOLTE,
                    titleRu = "Скрыть VoLTE / Vo5G / HD+",
                    titleEn = "Hide VoLTE / Vo5G / HD+",
                    titleBa = "VoLTE / Vo5G / HD+ йәшереү",
                    titleZh = "隐藏 VoLTE / Vo5G / HD+ 图标",
                    enabled = isLsposedConnected,
                )
                SettingsDivider()
                ModuleSwitchItem(
                    key = LspPrefs.KEY_SYSUI_HIDE_VOWIFI,
                    titleRu = "Скрыть VoWiFi",
                    titleEn = "Hide VoWiFi icon",
                    titleBa = "VoWiFi-ҙы йәшереү",
                    titleZh = "隐藏 VoWiFi 图标",
                    enabled = isLsposedConnected,
                )
                SettingsDivider()
                ModuleSwitchItem(
                    key = LspPrefs.KEY_SYSUI_HIDE_ALARM,
                    titleRu = "Скрыть иконку будильника",
                    titleEn = "Hide alarm clock icon",
                    titleBa = "Уятҡыс тамғаһын йәшереү",
                    titleZh = "隐藏闹钟图标",
                    enabled = isLsposedConnected,
                )
                SettingsDivider()
                ModuleSwitchItem(
                    key = LspPrefs.KEY_SYSUI_HIDE_BT,
                    titleRu = "Скрыть иконку Bluetooth",
                    titleEn = "Hide Bluetooth icon",
                    titleBa = "Bluetooth тамғаһын йәшереү",
                    titleZh = "隐藏蓝牙图标",
                    enabled = isLsposedConnected,
                )
                SettingsDivider()
                ModuleSwitchItem(
                    key = LspPrefs.KEY_SYSUI_HIDE_NFC,
                    titleRu = "Скрыть иконку NFC",
                    titleEn = "Hide NFC icon",
                    titleBa = "NFC тамғаһын йәшереү",
                    titleZh = "隐藏 NFC 图标",
                    enabled = isLsposedConnected,
                )
                SettingsDivider()
                ModuleSwitchItem(
                    key = LspPrefs.KEY_SYSUI_HIDE_HEADSET,
                    titleRu = "Скрыть иконку наушников",
                    titleEn = "Hide headset icon",
                    titleBa = "Ҡолаҡсын тамғаһын йәшереү",
                    titleZh = "隐藏耳机图标",
                    enabled = isLsposedConnected,
                )
                SettingsDivider()
                ModuleSwitchItem(
                    key = LspPrefs.KEY_SYSUI_HIDE_VPN,
                    titleRu = "Скрыть иконку VPN",
                    titleEn = "Hide VPN icon",
                    titleBa = "VPN тамғаһын йәшереү",
                    titleZh = "隐藏 VPN 图标",
                    enabled = isLsposedConnected,
                )
            }
        }

        item(key = "sysui_fluid_notifications") {
            SettingsSection(title = tr(lang, "Fluid Cloud, шторка и уведомления", "Fluid Cloud, Shade & Notifications", "Fluid Cloud, шторка һәм белдереүҙәр", "流体云、控制中心与通知"))
            SettingsGroup {
                ModuleSwitchItem(
                    key = LspPrefs.KEY_SYSUI_FLUID_BYPASS_BLACKLIST,
                    titleRu = "Fluid Cloud: снять чёрный список плееров",
                    titleEn = "Fluid Cloud: bypass media blacklist (RUS)",
                    summaryRu = if (fluidSupported) "Игнорирует облачный чёрный список MediaRusConfig для живых капсул" else "Недоступно: требуется ColorOS 14+",
                    summaryEn = if (fluidSupported) "Ignores cloud RUS media control blacklist for all music apps" else "Unavailable: requires ColorOS 14+",
                    titleBa = "Fluid Cloud: плеерҙарҙың ҡара исемлеген алыу",
                    titleZh = "流体云：解除媒体播放器黑名单限制",
                    summaryBa = if (fluidSupported) "Йәнле капсулалар өсөн болоттағы MediaRusConfig ҡара исемлеген һанға һуҡмай" else "Мөмкин түгел: ColorOS 14+ кәрәк",
                    summaryZh = if (fluidSupported) "忽略云端 MediaRusConfig 媒体黑名单，支持所有音乐播放器显示流体云" else "不可用：需要 ColorOS 14+",
                    enabled = isLsposedConnected && fluidSupported,
                )
                SettingsDivider()
                ModuleSwitchItem(
                    key = LspPrefs.KEY_SYSUI_DISABLE_AUTO_GROUP,
                    titleRu = "Отключить автогруппировку уведомлений",
                    titleEn = "Disable ColorOS forced auto-grouping",
                    summaryRu = "Уведомления разных категорий не склеиваются в принудительные стопки",
                    summaryEn = "Stops ColorOS from aggressively collapsing notifications",
                    titleBa = "Белдереүҙәрҙе авто-төркөмләүҙе һүндереү",
                    titleZh = "关闭系统强制通知自动折叠分组",
                    summaryBa = "Төрлө категория белдереүҙәрен мәжбүри бер өйөмгә йыймай",
                    summaryZh = "阻止系统将不同应用的通知强制折叠合并在一起",
                    enabled = isLsposedConnected,
                )
                SettingsDivider()
                ModulePctSliderRow(
                    title = tr(lang, "Интенсивность блюра шторки", "Control Center & Shade blur", "Шторка тоноҡландырыуы көсө", "控制中心与下拉栏模糊强度"),
                    summary = tr(lang, "0% — отключить размытие, 100% — сток", "0% disables blur, 100% is system default", "0% — тоноҡландырыуҙы һүндереү, 100% — сток", "0% 关闭背景模糊，100% 为系统默认"),
                    badge = "$blurPct%",
                    fraction = (blurPct / 180f).coerceIn(0f, 1f),
                    enabled = isLsposedConnected,
                    onFractionChange = { frac ->
                        val snapped = ((frac * 180f / 10f).roundToInt() * 10).coerceIn(0, 180)
                        if (snapped != blurPct) {
                            hapticTick()
                            blurPct = snapped
                            LspServiceBridge.setInt(LspPrefs.KEY_SYSUI_BLUR_INTENSITY_PCT, snapped)
                        }
                    },
                )
            }
        }

        item(key = "sysui_fingerprint") {
            SettingsSection(title = tr(lang, "Подэкранный сканер (UDFPS)", "Optical Fingerprint (UDFPS)", "Экран аҫты сканеры (UDFPS)", "屏下指纹光学识别 (UDFPS)"))
            SettingsGroup {
                ModuleSwitchItem(
                    key = LspPrefs.KEY_SYSUI_FP_FAST_ANIM,
                    titleRu = "Ускоренная анимация отпечатка",
                    titleEn = "Fast fingerprint animation",
                    summaryRu = if (udfpsSupported) "Сокращает длительность кадра анимации нажатия до 15 мс" else "Отключено: на устройстве нет подэкранного сканера ColorOS",
                    summaryEn = if (udfpsSupported) "Reduces UDFPS animation frame duration to 15 ms" else "Disabled: no under-display ColorOS fingerprint sensor",
                    titleBa = "Бармаҡ эҙе анимацияһын тиҙләтеү",
                    titleZh = "加快屏下指纹解锁动画",
                    summaryBa = if (udfpsSupported) "Баҫыу анимацияһы кадр оҙайлығын 15 мс-ҡа тиклем кәметә" else "Һүндерелгән: ҡоролмала экран аҫты ColorOS сканеры юҡ",
                    summaryZh = if (udfpsSupported) "将屏下指纹按压动效单帧间隔缩短至 15 毫秒" else "已禁用：设备缺少 ColorOS 屏下指纹传感器",
                    enabled = isLsposedConnected && udfpsSupported,
                )
                SettingsDivider()
                SettingsSwitchPreference(
                    title = tr(lang, "Собственный цвет иконки отпечатка", "Custom fingerprint icon tint", "Бармаҡ эҙе тамғаһының үҙ төҫө", "自定义屏下指纹图标颜色"),
                    summary = if (!udfpsSupported) {
                        tr(lang, "Отключено: на устройстве нет подэкранного сканера", "Disabled: no under-display fingerprint sensor", "Һүндерелгән: экран аҫты сканеры юҡ", "已禁用：设备无屏下指纹传感器")
                    } else {
                        tr(
                            lang,
                            "Перекрашивает иконку и свечение сканера на AOD и экране блокировки",
                            "Applies a custom color filter to UDFPS icon & fade animation",
                            "AOD һәм блок экранында сканер тамғаһын һәм яҡтылығын буяй",
                            "为息屏与锁屏界面的指纹图标与光效应用自定义颜色滤镜",
                        )
                    },
                    checked = fpCustomTint && udfpsSupported,
                    enabled = isLsposedConnected && udfpsSupported,
                    onCheckedChange = { enabled ->
                        fpCustomTint = enabled
                        LspServiceBridge.setBoolean(LspPrefs.KEY_SYSUI_FP_CUSTOM_TINT, enabled)
                    },
                )
                AnimatedVisibility(visible = fpCustomTint && udfpsSupported) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Fingerprint,
                                contentDescription = null,
                                tint = Color(fpTintColor),
                                modifier = Modifier.size(26.dp),
                            )
                            Text(
                                text = tr(lang, "Оттенок сканера", "Scanner tint", "Сканер төҫө", "指纹图标色调"),
                                color = tokens.textSummary,
                                fontSize = 13.sp,
                            )
                        }
                        @OptIn(ExperimentalLayoutApi::class)
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FpTintPresets.forEach { (argb, _) ->
                                val selected = fpTintColor == argb
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(Color(argb))
                                        .border(
                                            width = if (selected) 2.dp else 1.dp,
                                            color = if (selected) tokens.textPrimary else tokens.textSummary.copy(alpha = 0.25f),
                                            shape = CircleShape,
                                        )
                                        .clickable(enabled = isLsposedConnected) {
                                            hapticClick()
                                            fpTintColor = argb
                                            LspServiceBridge.setInt(LspPrefs.KEY_SYSUI_FP_TINT_COLOR, argb)
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = if (argb == 0xFFFFFFFF.toInt()) Color.Black else Color.White,
                                            modifier = Modifier.size(16.dp),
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
}

@Composable
private fun PreviewStatusBarClock() {
    var nowMs by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }
    val previewClock = remember(nowMs) {
        SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(nowMs))
    }
    Text(
        text = previewClock,
        color = Color.White,
        fontSize = 14.sp,
        fontWeight = FontWeight.SemiBold,
    )
}

@Composable
fun AodLockscreenModulesPage(
    title: String,
    strings: AppStrings,
    isLsposedConnected: Boolean,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val tokens = ColorOS17Theme.tokens
    val hapticClick = rememberHapticClick()
    val hapticTick = rememberHapticTick()
    val lang = LocalAppLang.current
    val compat = remember(context) { DeviceCompatibility.detect(context) }
    val aodSupported = compat.hasAodSupport && compat.isOplusFamily
    val edgeSupported = aodSupported && compat.hasCurvedOrEdgeDisplay

    var showAodEditor by remember { mutableStateOf(false) }

    var aodBrightnessPct by remember {
        mutableIntStateOf(
            LspServiceBridge.getInt(
                context,
                LspPrefs.KEY_AOD_BRIGHTNESS_PCT,
                LspPrefs.DEFAULT_AOD_BRIGHTNESS_PCT,
            ),
        )
    }
    var kgBrightnessPct by remember {
        mutableIntStateOf(
            LspServiceBridge.getInt(
                context,
                LspPrefs.KEY_KG_BRIGHTNESS_OVERRIDE_PCT,
                LspPrefs.DEFAULT_KG_BRIGHTNESS_OVERRIDE_PCT,
            ),
        )
    }

    AnimatedContent(
        targetState = showAodEditor,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "aodEditorTransition",
    ) { editorOpen ->
        if (editorOpen) {
            AodEditorScreen(
                isLsposedConnected = isLsposedConnected,
                onBack = { showAodEditor = false },
            )
            return@AnimatedContent
        }

        val customMediaEnabled = remember(showAodEditor) {
            LspServiceBridge.getBoolean(context, LspPrefs.KEY_AOD_MEDIA_LAYER_ENABLED, false)
        }
        val customMediaType = remember(showAodEditor) {
            LspServiceBridge.getString(context, LspPrefs.KEY_AOD_MEDIA_LAYER_TYPE, "")
        }
        val customMediaBw = remember(showAodEditor) {
            LspServiceBridge.getBoolean(
                context,
                LspPrefs.KEY_AOD_MEDIA_LAYER_BW,
                LspPrefs.DEFAULT_AOD_MEDIA_LAYER_BW,
            )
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
            item(key = "aod_studio_launcher") {
                SettingsSection(title = tr(lang, "Студия кастомизации AOD", "AOD Customization Studio", "AOD көйләү студияһы", "息屏显示自定义工作室"))
                val statusText = when {
                    !aodSupported -> tr(
                        lang,
                        "AOD не поддерживается этим устройством",
                        "Always-On Display is unavailable on this device",
                        "Был ҡоролмала AOD хупланмай",
                        "此设备不支持息屏显示 (AOD)",
                    )
                    !customMediaEnabled || customMediaType.isBlank() -> tr(
                        lang,
                        "Прикрепите фото, GIF или видео в стиле ColorOS AOD",
                        "Attach Photos, GIFs or Videos with monochrome AOD styling",
                        "ColorOS AOD стилендә фото, GIF йәки видео өҫтәгеҙ",
                        "上传适配 ColorOS 息屏极简风格的照片、GIF 或视频",
                    )
                    else -> {
                        val typeTag = when (customMediaType) {
                            "gif" -> "GIF"
                            "video" -> tr(lang, "Видео", "Video", "Видео", "视频")
                            else -> tr(lang, "Фото", "Photo", "Фото", "图片")
                        }
                        val styleTag = if (customMediaBw) {
                            tr(lang, "Ч/Б AOD", "B&W", "Ҡара-аҡ AOD", "黑白极简")
                        } else {
                            tr(lang, "Цвет", "Color", "Төҫлө", "彩色")
                        }
                        tr(lang, "Активно: $typeTag · $styleTag", "Active: $typeTag · $styleTag", "Әүҙем: $typeTag · $styleTag", "已启用：$typeTag · $styleTag")
                    }
                }
                SettingsGroup(bottomPadding = 4.dp) {
                    SettingsCardRow(
                        title = tr(lang, "Редактор AOD (Фото, GIF и Видео)", "AOD Editor (Photo, GIF & Video)", "AOD мөхәррире (Фото, GIF һәм Видео)", "息屏编辑器（照片、GIF 与视频）"),
                        summary = statusText,
                        showArrow = true,
                        enabled = aodSupported,
                        leadingContent = {
                            ColorOsLiquidIconBadge(
                                tintColor = tokens.primary,
                                cornerRadius = 11.dp,
                                softTinted = true,
                                modifier = Modifier.size(38.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PhotoLibrary,
                                    contentDescription = null,
                                    tint = tokens.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        },
                        onClick = { showAodEditor = true },
                    )
                }
            }

            item(key = "aod_section") {
            SettingsSection(title = "Always-On Display (AOD)")
            SettingsGroup {
                ModuleSwitchItem(
                    key = LspPrefs.KEY_AOD_MEDIA_ALL_APPS,
                    titleRu = "Медиаплеер AOD для всех приложений",
                    titleEn = "AOD Media Panel for all apps",
                    summaryRu = if (aodSupported) "Снимает белый список плееров в AodMediaDataListener (YT Music, TG и др.)" else "Недоступно: AOD не поддерживается",
                    summaryEn = if (aodSupported) "Unlocks AOD mini-player beyond ColorOS built-in allowlist" else "Unavailable: AOD not supported",
                    titleBa = "Бөтә ҡушымталар өсөн AOD медиаплееры",
                    titleZh = "为所有媒体应用启用息屏播放器",
                    summaryBa = if (aodSupported) "AodMediaDataListener-ҙа плеерҙарҙың аҡ исемлеген ала (YT Music, TG һ.б.)" else "Мөмкин түгел: AOD хупланмай",
                    summaryZh = if (aodSupported) "解除 AodMediaDataListener 音乐白名单，支持网易云、YT Music、TG 等" else "不可用：设备不支持息屏显示",
                    enabled = isLsposedConnected && aodSupported,
                )
                SettingsDivider()
                ModuleSwitchItem(
                    key = LspPrefs.KEY_AOD_UNLIMITED_ICONS,
                    titleRu = "Снять лимит 5 иконок уведомлений на AOD",
                    titleEn = "Remove 5-icon AOD notification cap",
                    summaryRu = if (aodSupported) "Отображает до 11 значков приложений без троеточия" else "Недоступно: AOD не поддерживается",
                    summaryEn = if (aodSupported) "Shows up to 11 app notification icons on AOD instead of 5" else "Unavailable: AOD not supported",
                    titleBa = "AOD-та 5 белдереү тамғаһы сикләүен алыу",
                    titleZh = "解除息屏显示最多 5 个通知图标限制",
                    summaryBa = if (aodSupported) "Өс нөктәһеҙ 11-гә тиклем ҡушымта тамғаһын күрһәтә" else "Мөмкин түгел: AOD хупланмай",
                    summaryZh = if (aodSupported) "息屏最多同时显示 11 个应用图标而不折叠成省略号" else "不可用：设备不支持息屏显示",
                    enabled = isLsposedConnected && aodSupported,
                )
                SettingsDivider()
                ModuleSwitchItem(
                    key = LspPrefs.KEY_AOD_EDGE_LIGHTING_ALL,
                    titleRu = "Подсветка граней (Edge Lighting) для всех",
                    titleEn = "Edge Lighting for all apps",
                    summaryRu = if (edgeSupported) "Разрешает свечение краёв экрана для любых входящих уведомлений" else "Недоступно: требуется AOD и Edge Lighting",
                    summaryEn = if (edgeSupported) "Allows CurvedDisplay edge lighting regardless of package list" else "Unavailable: requires AOD & Edge Lighting",
                    titleBa = "Бөтә ҡушымталар өсөн сит яҡтыртыу (Edge Lighting)",
                    titleZh = "为所有应用开启曲面屏侧边光效",
                    summaryBa = if (edgeSupported) "Теләһә ниндәй белдереү килгәндә экран ситтәрен яҡтыртырға рөхсәт итә" else "Мөмкин түгел: AOD һәм Edge Lighting кәрәк",
                    summaryZh = if (edgeSupported) "所有应用来通知时均允许触发侧边呼吸光效" else "不可用：需要设备支持 AOD 与侧边光效",
                    enabled = isLsposedConnected && edgeSupported,
                )
                SettingsDivider()
                ModuleSwitchItem(
                    key = LspPrefs.KEY_AOD_SHOW_CUSTOM_SILENT,
                    titleRu = "Показывать кастомные и тихие уведомления",
                    titleEn = "Show custom & silent notifications",
                    summaryRu = if (aodSupported) "Разблокирует отображение на Панорамном AOD и экране блокировки" else "Недоступно: AOD не поддерживается",
                    summaryEn = if (aodSupported) "Unhides custom views & silent notifications on Panoramic AOD" else "Unavailable: AOD not supported",
                    titleBa = "Кастомлы һәм тауышһыҙ белдереүҙәрҙе күрһәтеү",
                    titleZh = "显示自定义样式与静音通知",
                    summaryBa = if (aodSupported) "Панорамалы AOD һәм блок экранында күрһәтеүҙе аса" else "Мөмкин түгел: AOD хупланмай",
                    summaryZh = if (aodSupported) "在全景息屏与锁屏显示自定义视图与静音通知" else "不可用：设备不支持息屏显示",
                    enabled = isLsposedConnected && aodSupported,
                )
                SettingsDivider()
                ModuleSwitchItem(
                    key = LspPrefs.KEY_AOD_TRUE_ALWAYS_ON,
                    titleRu = "Истинный Always-On без автоотключения",
                    titleEn = "True Always-On without timeout",
                    summaryRu = if (aodSupported) "Обходит 4-часовой и ночной 5-мин лимиты (защита OLED от выгорания остаётся)" else "Недоступно: AOD не поддерживается",
                    summaryEn = if (aodSupported) "Bypasses 4h/5m energy-saving shutoff while keeping OLED shift" else "Unavailable: AOD not supported",
                    titleBa = "Авто-һүнеүһеҙ ысын Always-On",
                    titleZh = "真·全天候息屏显示（永不自动熄灭）",
                    summaryBa = if (aodSupported) "4 сәғәтлек һәм төнгө 5 минутлыҡ сикләүҙәрҙе урап үтә (OLED-ды яныуҙан һаҡлау ҡала)" else "Мөмкин түгел: AOD хупланмай",
                    summaryZh = if (aodSupported) "绕过 4 小时及夜间 5 分钟自动熄屏限制，仍保留防烧屏像素偏移" else "不可用：设备不支持息屏显示",
                    enabled = isLsposedConnected && aodSupported,
                )
                SettingsDivider()
                ModulePctSliderRow(
                    title = tr(lang, "Усиление яркости AOD", "AOD Brightness Boost", "AOD яҡтылығын көсәйтеү", "息屏显示亮度增强"),
                    summary = tr(lang, "100% — системная автояркость", "100% keeps system auto-brightness", "100% — система автояҡтылығы", "100% 为系统默认自动亮度"),
                    badge = if (aodBrightnessPct == 100) tr(lang, "Сток", "Stock", "Сток", "默认") else "$aodBrightnessPct%",
                    fraction = ((aodBrightnessPct - 100) / 100f).coerceIn(0f, 1f),
                    enabled = isLsposedConnected && aodSupported,
                    onFractionChange = { frac ->
                        val snapped = (100 + ((frac * 100f / 10f).roundToInt() * 10)).coerceIn(100, 200)
                        if (snapped != aodBrightnessPct) {
                            hapticTick()
                            aodBrightnessPct = snapped
                            LspServiceBridge.setInt(LspPrefs.KEY_AOD_BRIGHTNESS_PCT, snapped)
                        }
                    },
                )
            }
        }

        item(key = "kg_unlock_behavior") {
            SettingsSection(title = tr(lang, "Локскрин: поведение и стили", "Lockscreen: Unlock & Styles", "Блок экраны: тәртип һәм стилдәр", "锁屏：解锁体验与时钟样式"))
            SettingsGroup {
                ModuleSwitchItem(
                    key = LspPrefs.KEY_KG_FACE_SKIP_SWIPE,
                    titleRu = "Face Unlock: сразу на рабочий стол",
                    titleEn = "Face Unlock: skip lockscreen swipe",
                    summaryRu = "Снимает удержание локскрина после распознавания лица",
                    summaryEn = "Automatically dismisses lockscreen after face unlock",
                    titleBa = "Face Unlock: шунда уҡ эш өҫтәленә",
                    titleZh = "人脸解锁后直接进入桌面",
                    summaryBa = "Йөҙҙө танығандан һуң блок экранын тотоп тороуҙы ала",
                    summaryZh = "面部识别成功后自动跳过上滑直接解锁进桌面",
                    enabled = isLsposedConnected,
                )
                SettingsDivider()
                ModuleSwitchItem(
                    key = LspPrefs.KEY_KG_UNLOCK_STYLE_FEATURES,
                    titleRu = "Разблокировать стили часов и виджеты",
                    titleEn = "Unlock ColorOS clock styles & widgets",
                    summaryRu = "Включает флаги Personality Clocks, Big Clock, HDR и Dual Clock",
                    summaryEn = "Forces FeatureOption flags for Personality/Big Clock & HDR",
                    titleBa = "Сәғәт стилдәрен һәм виджеттарҙы асыу",
                    titleZh = "解锁隐藏时钟样式与锁屏小组件",
                    summaryBa = "Personality Clocks, Big Clock, HDR һәм Dual Clock флагтарын тоҡандыра",
                    summaryZh = "强制开启个性时钟、大时钟、HDR 与双时钟特性开关",
                    enabled = isLsposedConnected,
                )
                SettingsDivider()
                ModulePctSliderRow(
                    title = tr(lang, "Яркость экрана блокировки", "Lockscreen Brightness", "Блок экраны яҡтылығы", "锁屏界面亮度覆盖"),
                    summary = tr(lang, "Повышенная яркость на локскрине при распознавании", "Boosts window brightness while keyguard is visible", "Таныу ваҡытында блок экранында юғары яҡтылыҡ", "在锁屏可见时提升屏幕亮度以加快人脸或指纹识别"),
                    badge = if (kgBrightnessPct < 30) tr(lang, "Выкл", "Off", "Һүн.", "关闭") else "$kgBrightnessPct%",
                    fraction = (kgBrightnessPct / 100f).coerceIn(0f, 1f),
                    enabled = isLsposedConnected,
                    onFractionChange = { frac ->
                        val raw = frac * 100f
                        val snapped = if (raw < 25f) 0 else ((raw / 5f).roundToInt() * 5).coerceIn(30, 100)
                        if (snapped != kgBrightnessPct) {
                            hapticTick()
                            kgBrightnessPct = snapped
                            LspServiceBridge.setInt(LspPrefs.KEY_KG_BRIGHTNESS_OVERRIDE_PCT, snapped)
                        }
                    },
                )
            }
        }

        item(key = "kg_hide_clutter") {
            SettingsSection(title = tr(lang, "Скрыть лишнее на локскрине", "Hide Lockscreen Clutter", "Блок экранында артыҡты йәшереү", "隐藏锁屏冗余元素"))
            SettingsGroup {
                ModuleSwitchItem(
                    key = LspPrefs.KEY_KG_HIDE_CARRIER,
                    titleRu = "Скрыть имя оператора",
                    titleEn = "Hide carrier label",
                    titleBa = "Оператор исемен йәшереү",
                    titleZh = "隐藏运营商名称",
                    enabled = isLsposedConnected,
                )
                SettingsDivider()
                ModuleSwitchItem(
                    key = LspPrefs.KEY_KG_HIDE_LOCK_ICON,
                    titleRu = "Скрыть верхний замочек",
                    titleEn = "Hide top lock icon",
                    titleBa = "Өҫкө йоҙаҡ тамғаһын йәшереү",
                    titleZh = "隐藏顶部锁头图标",
                    enabled = isLsposedConnected,
                )
                SettingsDivider()
                ModuleSwitchItem(
                    key = LspPrefs.KEY_KG_HIDE_BOTTOM_SHORTCUTS,
                    titleRu = "Скрыть нижние кнопки (Камера / Фонарик)",
                    titleEn = "Hide bottom shortcuts (Camera / Torch)",
                    titleBa = "Аҫҡы төймәләрҙе йәшереү (Камера / Фонарь)",
                    titleZh = "隐藏底部快捷按钮（相机 / 手电筒）",
                    enabled = isLsposedConnected,
                )
                SettingsDivider()
                ModuleSwitchItem(
                    key = LspPrefs.KEY_KG_HIDE_CHARGE_TIPS,
                    titleRu = "Скрыть подсказки зарядки и блокировки",
                    titleEn = "Hide charging & lock tips",
                    titleBa = "Зарядка һәм блок кәңәштәрен йәшереү",
                    titleZh = "隐藏充电提示与锁定文字",
                    enabled = isLsposedConnected,
                )
                SettingsDivider()
                ModuleSwitchItem(
                    key = LspPrefs.KEY_KG_HIDE_FP_TIPS,
                    titleRu = "Скрыть текстовые подсказки отпечатка",
                    titleEn = "Hide fingerprint text hints",
                    titleBa = "Бармаҡ эҙе яҙма кәңәштәрен йәшереү",
                    titleZh = "隐藏指纹识别文字提示",
                    enabled = isLsposedConnected,
                )
            }
        }
        }
    }
}
