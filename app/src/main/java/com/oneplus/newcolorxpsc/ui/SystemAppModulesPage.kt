package com.oneplus.newcolorxpsc.ui

import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.oneplus.coloros17.ui.bottombar.ColorOs17ScrollableScaffold
import com.oneplus.coloros17.ui.bottombar.ColorOsTopBarButton
import com.oneplus.coloros17.ui.components.SettingsCardRow
import com.oneplus.coloros17.ui.components.SettingsDivider
import com.oneplus.coloros17.ui.components.SettingsGroup
import com.oneplus.coloros17.ui.components.SettingsSection
import com.oneplus.coloros17.ui.components.SettingsSwitchPreference
import com.oneplus.coloros17.ui.components.rememberHapticClick
import com.oneplus.coloros17.ui.theme.ColorOS17Theme
import com.oneplus.newcolorxpsc.lsp.LspServiceBridge
import com.oneplus.newcolorxpsc.system.BrenoAiStatus
import com.oneplus.newcolorxpsc.system.DeviceCompatibility
import com.oneplus.newcolorxpsc.system.SystemAppManager
import kotlinx.coroutines.launch

@Composable
internal fun ModuleSwitchItem(
    key: String,
    titleRu: String,
    titleEn: String,
    summaryRu: String? = null,
    summaryEn: String? = null,
    isRu: Boolean = false,
    enabled: Boolean = true,
    defaultValue: Boolean = false,
    titleBa: String = titleEn,
    titleZh: String = titleEn,
    summaryBa: String? = summaryEn,
    summaryZh: String? = summaryEn,
) {
    val context = LocalContext.current
    val lang = LocalAppLang.current
    var checked by remember(key) {
        mutableStateOf(LspServiceBridge.getBoolean(context, key, defaultValue))
    }
    val resolvedTitle = when (lang) {
        ResolvedLang.RU -> titleRu
        ResolvedLang.EN -> titleEn
        ResolvedLang.BA -> titleBa
        ResolvedLang.ZH -> titleZh
    }
    val resolvedSummary = when (lang) {
        ResolvedLang.RU -> summaryRu
        ResolvedLang.EN -> summaryEn
        ResolvedLang.BA -> summaryBa
        ResolvedLang.ZH -> summaryZh
    }
    SettingsSwitchPreference(
        title = resolvedTitle,
        summary = resolvedSummary,
        checked = checked,
        enabled = enabled,
        onCheckedChange = {
            checked = it
            LspServiceBridge.setBoolean(key, it)
        },
    )
}

@Composable
internal fun PreviewCardBox(
    label: String,
    content: @Composable () -> Unit,
) {
    SettingsSection(title = label)
    SettingsGroup(cornerRadius = 24.dp, bottomPadding = 4.dp) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            content()
        }
    }
}

@Composable
fun NotesModulesPage(
    title: String,
    strings: AppStrings,
    isLsposedConnected: Boolean,
    onBack: () -> Unit,
) {
    val tokens = ColorOS17Theme.tokens
    val hapticClick = rememberHapticClick()
    val lang = LocalAppLang.current
    var previewOled by remember(tokens.isDark) { mutableStateOf(tokens.isDark) }

    ColorOs17ScrollableScaffold(
        title = title,
        horizontalPadding = 0.dp,
        verticalSpacing = 12.dp,
        navigationIcon = {
            ColorOsTopBarButton(
                onClick = { hapticClick(); onBack() },
                modifier = Modifier.padding(start = 8.dp),
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, tint = tokens.textPrimary, modifier = Modifier.size(20.dp))
            }
        },
    ) {
        item(key = "notes_preview") {
            PreviewCardBox(
                tr(
                    lang,
                    "Пример: OLED #000000 + Markdown + Счётчик",
                    "Preview: OLED + Markdown + Counter",
                    "Миҫал: OLED #000000 + Markdown + Һанағыс",
                    "预览：OLED 纯黑 + Markdown + 字数统计",
                ),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (previewOled) Color.Black else if (tokens.isDark) tokens.surfaceCardElevated else Color(0xFFF4F6F9))
                        .clickable {
                            hapticClick()
                            previewOled = !previewOled
                        }
                        .padding(14.dp),
                ) {
                    Text(
                        text = "# NewColorXPsc Note",
                        color = if (previewOled) Color.White else tokens.textPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = tr(
                            lang,
                            "• Без водяного знака  • MD / PDF  • Нажми для смены фона",
                            "• No watermark  • MD / PDF  • Tap to toggle OLED",
                            "• Һыу билдәһеҙ  • MD / PDF  • Фонды үҙгәртеү өсөн баҫығыҙ",
                            "• 无水印  • MD / PDF  • 点击切换纯黑背景",
                        ),
                        color = if (previewOled) Color(0xFFB0B8C4) else tokens.textSummary,
                        fontSize = 12.sp,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = tr(
                            lang,
                            "12 слов · 74 символа · ~1 мин",
                            "12 words · 74 chars · ~1 min",
                            "12 һүҙ · 74 хәреф · ~1 мин",
                            "12 词 · 74 字符 · ~1 分钟",
                        ),
                        color = tokens.primary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }

        item(key = "notes_extra") {
            SettingsSection(
                title = tr(lang, "Доступные функции Заметок", "Available Notes Tweaks", "Яҙмалар мөмкинлектәре", "便签增强功能"),
            )
            SettingsGroup {
                ModuleSwitchItem(
                    key = "note_oled_black",
                    titleRu = "Чистый OLED-чёрный фон (#000000)",
                    titleEn = "Pure OLED #000000 background",
                    titleBa = "Таҙа OLED-ҡара фон (#000000)",
                    titleZh = "纯黑 OLED 背景 (#000000)",
                    enabled = isLsposedConnected,
                )
                SettingsDivider()
                ModuleSwitchItem(
                    key = "note_no_ai_banners",
                    titleRu = "Убрать баннеры Breeno и облако",
                    titleEn = "Hide Breeno & cloud banners",
                    titleBa = "Breeno һәм болот баннерҙарын йәшереү",
                    titleZh = "隐藏 Breeno 与云同步横幅",
                    enabled = isLsposedConnected,
                )
            }
        }
    }
}

@Composable
fun RecorderModulesPage(
    title: String,
    strings: AppStrings,
    isLsposedConnected: Boolean,
    onBack: () -> Unit,
) {
    val tokens = ColorOS17Theme.tokens
    val hapticClick = rememberHapticClick()
    val lang = LocalAppLang.current

    ColorOs17ScrollableScaffold(
        title = title,
        horizontalPadding = 0.dp,
        verticalSpacing = 12.dp,
        navigationIcon = {
            ColorOsTopBarButton(
                onClick = { hapticClick(); onBack() },
                modifier = Modifier.padding(start = 8.dp),
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, tint = tokens.textPrimary, modifier = Modifier.size(20.dp))
            }
        },
    ) {
        item(key = "rec_preview") {
            PreviewCardBox(
                tr(
                    lang,
                    "Пример: Стерео PCM / WAV 48 kHz · 320 kbps",
                    "Preview: Stereo 48 kHz · 320 kbps",
                    "Миҫал: Стерео PCM / WAV 48 kHz · 320 kbps",
                    "预览：立体声 PCM / WAV 48 kHz · 320 kbps",
                ),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(tokens.surfaceCardElevated)
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                        listOf(10, 22, 16, 28, 12, 24, 18, 30, 14, 20, 10).forEach { h ->
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .height(h.dp)
                                    .clip(CircleShape)
                                    .background(tokens.primary),
                            )
                        }
                    }
                    Text(
                        text = "STEREO · 48kHz · -3.2dB",
                        color = tokens.textPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        item(key = "rec_all") {
            SettingsSection(
                title = tr(lang, "Качество и режимы записи", "Quality & Recording", "Яҙҙырыу сифаты һәм режимдары", "录音音质与模式"),
            )
            SettingsGroup {
                ModuleSwitchItem(
                    "rec_lossless_320",
                    "Качество PCM / WAV и AAC 320 kbps",
                    "Lossless WAV / AAC 320 kbps",
                    titleBa = "PCM / WAV һәм AAC 320 kbps сифаты",
                    titleZh = "无损 PCM / WAV 与 AAC 320 kbps 音质",
                    enabled = isLsposedConnected,
                )
                SettingsDivider()
                ModuleSwitchItem(
                    "rec_dual_mic_stereo",
                    "Принудительное стерео с 2 микрофонов",
                    "Force dual-mic stereo",
                    titleBa = "2 микрофондан мәжбүри стерео",
                    titleZh = "强制双麦克风立体声录音",
                    enabled = isLsposedConnected,
                )
                SettingsDivider()
                ModuleSwitchItem(
                    "rec_no_agc_ns",
                    "Отключить шумодав для чистой музыки",
                    "Disable aggressive noise suppression",
                    titleBa = "Таҙа музыка өсөн тауыш баҫыуҙы һүндереү",
                    titleZh = "关闭降噪以获得纯净音乐录音",
                    enabled = isLsposedConnected,
                )
                SettingsDivider()
                ModuleSwitchItem(
                    "rec_voip_call",
                    "Запись во время звонков и VoIP",
                    "Record during calls & VoIP",
                    titleBa = "Шылтыратыуҙар һәм VoIP ваҡытында яҙҙырыу",
                    titleZh = "允许通话及 VoIP 期间录音",
                    enabled = isLsposedConnected,
                )
                SettingsDivider()
                ModuleSwitchItem(
                    "rec_stealth",
                    "Скрытая запись (без точки и плашки)",
                    "Stealth recording (hide indicator)",
                    titleBa = "Йәшерен яҙҙырыу (нөктәһеҙ һәм плашкаһыҙ)",
                    titleZh = "隐藏录音（隐藏状态指示灯与横幅）",
                    enabled = isLsposedConnected,
                )
                SettingsDivider()
                ModuleSwitchItem(
                    "rec_no_duration_limit",
                    "Снять лимит длительности (10+ ч)",
                    "Unlimited recording duration",
                    titleBa = "Оҙайлыҡ сикләүен алыу (10+ сәғ)",
                    titleZh = "解除录音时长限制 (10+ 小时)",
                    enabled = isLsposedConnected,
                )
                SettingsDivider()
                ModuleSwitchItem(
                    "rec_no_call_pause",
                    "Не ставить на паузу при звонке/камере",
                    "Do not pause on calls/camera",
                    titleBa = "Шылтыратыу/камера ваҡытында туҡтатмау",
                    titleZh = "来电或开启相机时不暂停录音",
                    enabled = isLsposedConnected,
                )
                SettingsDivider()
                ModuleSwitchItem(
                    "rec_auto_bt",
                    "Автостарт по Bluetooth или таймеру",
                    "Auto-start on BT / schedule",
                    titleBa = "Bluetooth йәки таймер буйынса автобашлау",
                    titleZh = "蓝牙连接或定时自动开始录音",
                    enabled = isLsposedConnected,
                )
                SettingsDivider()
                ModuleSwitchItem(
                    "rec_no_cloud",
                    "Блокировать отправку аудио в Breeno",
                    "Block Breeno cloud upload",
                    titleBa = "Аудионы Breeno болотоно ебәреүҙе тыйыу",
                    titleZh = "阻止将录音上传至 Breeno 云端",
                    enabled = isLsposedConnected,
                )
                SettingsDivider()
                ModuleSwitchItem(
                    "rec_keep_alive",
                    "Запретить выгрузку из фона",
                    "Keep alive in background",
                    titleBa = "Фондан сығарыуҙы тыйыу",
                    titleZh = "防止后台进程被系统清理",
                    enabled = isLsposedConnected,
                )
            }
        }
    }
}

@Composable
fun CalculatorModulesPage(
    title: String,
    strings: AppStrings,
    isLsposedConnected: Boolean,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val tokens = ColorOS17Theme.tokens
    val hapticClick = rememberHapticClick()
    val lang = LocalAppLang.current
    val compat = remember(context) { DeviceCompatibility.detect(context) }
    val calcSupported = DeviceCompatibility.checkPageSupport("CALCULATOR", compat).supported
    var exprDisplay by remember { mutableStateOf("1+") }
    var solvedEasterEgg by remember { mutableStateOf(false) }

    ColorOs17ScrollableScaffold(
        title = title,
        horizontalPadding = 0.dp,
        verticalSpacing = 12.dp,
        navigationIcon = {
            ColorOsTopBarButton(
                onClick = { hapticClick(); onBack() },
                modifier = Modifier.padding(start = 8.dp),
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, tint = tokens.textPrimary, modifier = Modifier.size(20.dp))
            }
        },
    ) {
        item(key = "calc_easter_egg_preview") {
            SettingsSection(
                title = tr(lang, "Калькулятор OnePlus: пасхалка 1+", "OnePlus Calculator: 1+ Easter Egg", "OnePlus калькуляторы: 1+ пасхалкаһы", "一加计算器：1+ 彩蛋"),
            )
            val isDark = tokens.surfacePage.luminance() < 0.5f
            val onePlusRed = Color(0xFFEB0028)
            val panelBg = if (isDark) Color(0xFF0A0A0C) else tokens.surfaceCard
            val keyFuncBg = if (isDark) Color(0xFF26272B) else Color(0xFFECEEF2)
            val keyDigitBg = if (isDark) Color(0xFF1A1B1E) else Color(0xFFF5F6F8)
            val keyOpBg = if (isDark) Color(0x28EB0028) else Color(0x16EB0028)

            SettingsGroup(cornerRadius = 24.dp, bottomPadding = 4.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(panelBg)
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                ) {
                    // Authentic top expression status & history line
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(onePlusRed.copy(alpha = 0.14f)),
                        ) {
                            Text(
                                text = "1+ EASTER EGG",
                                color = onePlusRed,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.6.sp,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                            )
                        }
                        Text(
                            text = if (solvedEasterEgg) "1+ =" else tr(lang, "Нажмите =", "Tap =", "= баҫығыҙ", "点击 ="),
                            color = tokens.textSummary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Normal,
                            textAlign = TextAlign.End,
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    // Right-aligned OnePlus Calculator main formula row
                    AnimatedContent(
                        targetState = solvedEasterEgg to exprDisplay,
                        transitionSpec = {
                            (fadeIn() + slideInVertically { it / 3 }) togetherWith
                                (fadeOut() + slideOutVertically { -it / 3 })
                        },
                        label = "calcDisplayState",
                    ) { (isEgg, txt) ->
                        if (isEgg) {
                            Text(
                                text = "Never Settle",
                                color = onePlusRed,
                                style = TextStyle(
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = (-0.2).sp,
                                ),
                                textAlign = TextAlign.End,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        } else {
                            val displayAnnotated = buildAnnotatedString {
                                val src = txt.ifEmpty { "0" }
                                src.forEach { ch ->
                                    if (ch == '+') {
                                        withStyle(SpanStyle(color = onePlusRed, fontWeight = FontWeight.Normal)) {
                                            append(ch)
                                        }
                                    } else {
                                        withStyle(SpanStyle(color = tokens.textPrimary)) {
                                            append(ch)
                                        }
                                    }
                                }
                            }
                            Text(
                                text = displayAnnotated,
                                style = TextStyle(
                                    fontSize = 38.sp,
                                    fontWeight = FontWeight.Light,
                                    letterSpacing = 1.sp,
                                    fontFeatureSettings = "tnum",
                                ),
                                textAlign = TextAlign.End,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    // Balanced 4-key ColorOS / OnePlus Calculator row (zero foggy borders)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CalcKeyButton(
                            label = "AC",
                            containerColor = keyFuncBg,
                            contentColor = tokens.textSecondary,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                hapticClick()
                                solvedEasterEgg = false
                                exprDisplay = "1+"
                            },
                        )
                        CalcKeyButton(
                            label = "1",
                            containerColor = keyDigitBg,
                            contentColor = tokens.textPrimary,
                            fontWeight = FontWeight.Normal,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                hapticClick()
                                solvedEasterEgg = false
                                exprDisplay = if (exprDisplay == "1+") "1" else "1+"
                            },
                        )
                        CalcKeyButton(
                            label = "+",
                            containerColor = keyOpBg,
                            contentColor = onePlusRed,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                hapticClick()
                                solvedEasterEgg = false
                                exprDisplay = "1+"
                            },
                        )
                        CalcKeyButton(
                            label = "=",
                            containerColor = onePlusRed,
                            contentColor = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                hapticClick()
                                if (exprDisplay == "1+") {
                                    solvedEasterEgg = !solvedEasterEgg
                                } else {
                                    exprDisplay = "1+"
                                    solvedEasterEgg = true
                                }
                            },
                        )
                    }
                }
            }
        }

        item(key = "calc_tweaks") {
            SettingsSection(title = tr(lang, "Функции калькулятора", "Calculator Features", "Калькулятор мөмкинлектәре", "计算器功能"))
            SettingsGroup {
                ModuleSwitchItem(
                    key = "calc_oneplus_easter_egg",
                    titleRu = "Вернуть старую пасхалку «1+»",
                    titleEn = "Restore classic 1+ Never Settle Easter Egg",
                    titleBa = "Элекке «1+» пасхалкаһын ҡайтарыу",
                    titleZh = "恢复经典 1+ Never Settle 彩蛋",
                    summaryRu = if (calcSupported) "При вводе 1+ и нажатии = показывает «Never Settle»" else "Пакет калькулятора не найден",
                    summaryEn = if (calcSupported) "Shows Never Settle after typing 1+ and tapping =" else "Calculator app not installed",
                    summaryBa = if (calcSupported) "1+ яҙып = баҫҡас «Never Settle» сыға" else "Калькулятор пакеты табылманы",
                    summaryZh = if (calcSupported) "输入 1+ 并点击 = 后显示 Never Settle" else "未安装计算器应用",
                    enabled = isLsposedConnected && calcSupported,
                    defaultValue = true,
                )
                SettingsDivider()
                ModuleSwitchItem(
                    key = "calc_oled_black",
                    titleRu = "Чистый ночной режим OLED #000000",
                    titleEn = "Pure OLED #000000 theme",
                    titleBa = "Таҙа төнгө OLED #000000 режимы",
                    titleZh = "纯黑 OLED #000000 夜间模式",
                    enabled = isLsposedConnected && calcSupported,
                )
            }
        }
    }
}

@Composable
private fun CalcKeyButton(
    label: String,
    containerColor: Color,
    contentColor: Color,
    fontWeight: FontWeight,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 520f),
        label = "calcKeyScale",
    )
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 44.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(containerColor, CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = contentColor,
            fontSize = 17.sp,
            fontWeight = fontWeight,
        )
    }
}

@Composable
fun BrenoAiModulesPage(
    title: String,
    strings: AppStrings,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val tokens = ColorOS17Theme.tokens
    val hapticClick = rememberHapticClick()
    val scope = rememberCoroutineScope()
    val lang = LocalAppLang.current
    val compat = remember(context) { DeviceCompatibility.detect(context) }
    var status by remember { mutableStateOf(BrenoAiStatus(0, 0, emptyList())) }

    LaunchedEffect(Unit) {
        status = SystemAppManager.getBrenoAiStatus(context)
    }

    ColorOs17ScrollableScaffold(
        title = title,
        horizontalPadding = 0.dp,
        verticalSpacing = 12.dp,
        navigationIcon = {
            ColorOsTopBarButton(
                onClick = { hapticClick(); onBack() },
                modifier = Modifier.padding(start = 8.dp),
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, tint = tokens.textPrimary, modifier = Modifier.size(20.dp))
            }
        },
    ) {
        item(key = "breno_status_preview") {
            PreviewCardBox(tr(lang, "Состояние BrenoAI в системе", "BrenoAI System Status", "Системала BrenoAI хәле", "BrenoAI 系统状态")) {
                Column {
                    Text(
                        text = when {
                            !compat.hasBrenoAi && status.installedCount == 0 ->
                                tr(lang, "Отсутствует на этом устройстве", "Not installed on this ROM", "Был ҡоролмала юҡ", "此系统未安装")
                            status.isActive ->
                                tr(
                                    lang,
                                    "Активна (${status.enabledCount} из ${status.installedCount} служб)",
                                    "Active (${status.enabledCount}/${status.installedCount})",
                                    "Әүҙем (${status.enabledCount}/${status.installedCount} хеҙмәт)",
                                    "已启用 (${status.enabledCount}/${status.installedCount} 服务)",
                                )
                            else ->
                                tr(lang, "Удалена / Отключена", "Removed / Disabled", "Юйылған / Һүндерелгән", "已移除 / 已禁用")
                        },
                        color = if (status.isActive) Color(0xFF4CAF50) else Color(0xFFE53935),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (status.packages.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = status.packages.joinToString(", "),
                            color = tokens.textSummary,
                            fontSize = 11.sp,
                        )
                    }
                }
            }
        }

        item(key = "breno_two_buttons") {
            SettingsSection(title = tr(lang, "Управление BrenoAI", "BrenoAI Management", "BrenoAI менән идара итеү", "BrenoAI 管理"))
            SettingsGroup {
                SettingsCardRow(
                    title = tr(lang, "Полностью удалить BrenoAI из системы", "Completely remove BrenoAI", "BrenoAI-ҙы системанан тулыһынса юйыу", "彻底移除 BrenoAI"),
                    summary = if (status.installedCount == 0) {
                        tr(lang, "Недоступно: пакеты Breno не найдены", "Unavailable: no Breno packages found", "Мөмкин түгел: Breno пакеттары юҡ", "不可用：未找到 Breno 组件")
                    } else {
                        tr(lang, "Отключает и удаляет службы Breeno / AIUnit", "Disables and uninstalls Breeno / AIUnit services", "Breeno / AIUnit хеҙмәттәрен һүндерә һәм юя", "停用并卸载 Breeno / AIUnit 服务")
                    },
                    showArrow = true,
                    enabled = status.installedCount > 0,
                    onClick = {
                        hapticClick()
                        scope.launch {
                            val ok = SystemAppManager.removeBrenoAiCompletely()
                            status = SystemAppManager.getBrenoAiStatus(context)
                            Toast.makeText(
                                context,
                                if (ok) {
                                    tr(lang, "BrenoAI полностью удалена", "BrenoAI removed", "BrenoAI тулыһынса юйылды", "已移除 BrenoAI")
                                } else {
                                    tr(lang, "Нужны Root-права", "Root required", "Root хоҡуҡтары кәрәк", "需要 Root 权限")
                                },
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    },
                )
                SettingsDivider()
                SettingsCardRow(
                    title = tr(lang, "Восстановить BrenoAI заново", "Restore BrenoAI", "BrenoAI-ҙы тергеҙеү", "恢复 BrenoAI"),
                    summary = tr(lang, "Восстанавливает системные пакеты и включает их", "Reinstalls existing packages and enables them", "Система пакеттарын кире ҡуя һәм тоҡандыра", "重新安装系统组件并启用"),
                    showArrow = true,
                    enabled = status.installedCount > 0,
                    onClick = {
                        hapticClick()
                        scope.launch {
                            val ok = SystemAppManager.restoreBrenoAi()
                            status = SystemAppManager.getBrenoAiStatus(context)
                            Toast.makeText(
                                context,
                                if (ok) {
                                    tr(lang, "BrenoAI восстановлена", "BrenoAI restored", "BrenoAI тергеҙелде", "已恢复 BrenoAI")
                                } else {
                                    tr(lang, "Нужны Root-права", "Root required", "Root хоҡуҡтары кәрәк", "需要 Root 权限")
                                },
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    },
                )
            }
        }
    }
}
