package com.oneplus.newcolorxpsc.ui

import android.content.pm.ApplicationInfo
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.oneplus.coloros17.ui.bottombar.ColorOs17ScrollableScaffold
import com.oneplus.coloros17.ui.bottombar.ColorOsTopBarButton
import com.oneplus.coloros17.ui.components.SettingsCardRow
import com.oneplus.coloros17.ui.components.SettingsDivider
import com.oneplus.coloros17.ui.components.SettingsGroup
import com.oneplus.coloros17.ui.components.SettingsSection
import com.oneplus.coloros17.ui.components.rememberHapticClick
import com.oneplus.coloros17.ui.theme.ColorOS17Theme
import com.oneplus.newcolorxpsc.system.SystemAppManager
import com.oneplus.newcolorxpsc.system.VaultPhoto
import com.oneplus.newcolorxpsc.ui.common.AppIconLoader
import com.oneplus.newcolorxpsc.ui.common.InstalledAppEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun GalleryModulesPage(
    title: String,
    strings: AppStrings,
    isLsposedConnected: Boolean,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val tokens = ColorOS17Theme.tokens
    val hapticClick = rememberHapticClick()
    val scope = rememberCoroutineScope()
    val lang = LocalAppLang.current
    var vaultPhotos by remember { mutableStateOf<List<VaultPhoto>>(emptyList()) }

    LaunchedEffect(Unit) {
        vaultPhotos = SystemAppManager.loadVaultPhotos(context)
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
        item(key = "gallery_tweaks") {
            SettingsSection(
                title = tr(lang, "Доступные функции Галереи", "Gallery Tweaks", "Галерея мөмкинлектәре", "相册增强功能"),
            )
            SettingsGroup {
                ModuleSwitchItem(
                    "gallery_disable_hdr_boost",
                    "Отключить авто-яркость ProXDR/HDR",
                    "Disable ProXDR/HDR night flash",
                    titleBa = "ProXDR/HDR авто-яҡтылығын һүндереү",
                    titleZh = "关闭 ProXDR/HDR 自动高亮度提亮",
                    enabled = isLsposedConnected,
                )
                SettingsDivider()
                ModuleSwitchItem(
                    "gallery_deleted_vault",
                    "Хранилище удалённых из корзины (15 фото)",
                    "15-photo Deleted Vault",
                    "Сохраняет последние 15 удалённых фото внутри NewColorXPsc",
                    "Keeps last 15 permanently deleted photos inside NewColorXPsc",
                    titleBa = "Кәрзиндән юйылған фотолар һаҡлағысы (15 фото)",
                    titleZh = "回收站彻底删除保险箱（最近 15 张）",
                    summaryBa = "NewColorXPsc эсендә һуңғы 15 юйылған фотоны һаҡлай",
                    summaryZh = "在 NewColorXPsc 内保留最近永久删除的 15 张照片",
                    enabled = isLsposedConnected,
                    defaultValue = true,
                )
            }
        }

        item(key = "gallery_vault_viewer") {
            PreviewCardBox(
                tr(
                    lang,
                    "Приватное хранилище удалённых фото (${vaultPhotos.size} / 15)",
                    "Private Deleted Vault (${vaultPhotos.size} / 15)",
                    "Юйылған фотоларҙың шәхси һаҡлағысы (${vaultPhotos.size} / 15)",
                    "私密已删除照片保险箱 (${vaultPhotos.size} / 15)",
                ),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (vaultPhotos.isEmpty()) {
                        Text(
                            text = tr(
                                lang,
                                "Пока пусто. Доступ к этому хранилищу есть только из NewColorXPsc.",
                                "Empty. Accessible only inside NewColorXPsc.",
                                "Әлегә буш. Был һаҡлағысҡа бары NewColorXPsc аша ғына инеп була.",
                                "暂无记录。此保险箱仅限 NewColorXPsc 应用内部访问。",
                            ),
                            color = tokens.textSummary,
                            fontSize = 12.sp,
                        )
                    } else {
                        vaultPhotos.chunked(3).forEach { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                row.forEach { item ->
                                    val bmp by produceState<ImageBitmap?>(initialValue = null, item.file.absolutePath) {
                                        value = withContext(Dispatchers.IO) {
                                            SystemAppManager.decodeVaultThumbnail(item.file)?.asImageBitmap()
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(84.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(tokens.surfaceCardElevated)
                                            .clickable {
                                                hapticClick()
                                                scope.launch {
                                                    val ok = SystemAppManager.restoreFromVault(context, item)
                                                    vaultPhotos = SystemAppManager.loadVaultPhotos(context)
                                                    Toast.makeText(
                                                        context,
                                                        if (ok) {
                                                            tr(lang, "Восстановлено в Pictures", "Restored", "Pictures-ҡа тергеҙелде", "已恢复到 Pictures 相册")
                                                        } else {
                                                            tr(lang, "Нужен Root", "Root required", "Root кәрәк", "需要 Root 权限")
                                                        },
                                                        Toast.LENGTH_SHORT,
                                                    ).show()
                                                }
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        bmp?.let { safeBmp ->
                                            Image(
                                                bitmap = safeBmp,
                                                contentDescription = null,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.matchParentSize(),
                                            )
                                        }
                                    }
                                }
                                repeat(3 - row.size) { Spacer(modifier = Modifier.weight(1f)) }
                            }
                        }
                    }

                    if (vaultPhotos.isNotEmpty()) {
                        SettingsGroup {
                            SettingsCardRow(
                                title = tr(lang, "Очистить сейф", "Clear vault", "Сейфты таҙартыу", "清空保险箱"),
                                summary = tr(
                                    lang,
                                    "Удалить все сохранённые снимки из сейфа",
                                    "Delete all photos from vault",
                                    "Сейфтан бөтә һаҡланған фотоларҙы юйыу",
                                    "删除保险箱中保留的所有照片",
                                ),
                                showArrow = true,
                                onClick = {
                                    hapticClick()
                                    scope.launch {
                                        SystemAppManager.clearVault(context)
                                        vaultPhotos = emptyList()
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AppMarketModulesPage(
    title: String,
    strings: AppStrings,
    isLsposedConnected: Boolean,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val tokens = ColorOS17Theme.tokens
    val hapticClick = rememberHapticClick()
    val scope = rememberCoroutineScope()
    val lang = LocalAppLang.current
    var showApkExtractor by remember { mutableStateOf(false) }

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
        item(key = "market_tweaks") {
            SettingsSection(title = "App Market")
            SettingsGroup {
                ModuleSwitchItem(
                    "market_no_ads",
                    "Отключить рекламу и сплеш",
                    "Disable ads & splash screen",
                    titleBa = "Рекламаны һәм сплеш-экранды һүндереү",
                    titleZh = "屏蔽应用商店广告与开屏页",
                    enabled = isLsposedConnected,
                )
                SettingsDivider()
                SettingsCardRow(
                    title = tr(lang, "Экспортировать установленное в APK", "Export installed app to APK", "Ҡуйылған ҡушымтаны APK-ға сығарыу", "将已安装应用导出为 APK"),
                    summary = tr(lang, "Сохраняет .apk в Download/NewColorXPsc_APKs", "Saves .apk to Download/NewColorXPsc_APKs", ".apk файлы Download/NewColorXPsc_APKs папкаһына һаҡлана", "将 .apk 保存至 Download/NewColorXPsc_APKs"),
                    showArrow = true,
                    onClick = {
                        hapticClick()
                        showApkExtractor = !showApkExtractor
                    },
                )
            }
        }

        if (showApkExtractor) {
            item(key = "market_apk_list") {
                var apps by remember { mutableStateOf<List<InstalledAppEntry>>(emptyList()) }
                LaunchedEffect(context, showApkExtractor) {
                    if (showApkExtractor && apps.isEmpty()) {
                        apps = AppIconLoader.loadUserApps(context, limit = 30, iconSizePx = 96)
                    }
                }
                SettingsGroup {
                    if (apps.isEmpty()) {
                        Text(
                            text = tr(lang, "Загрузка списка приложений...", "Loading installed apps...", "Ҡушымталар исемлеге тейәлә...", "正在加载应用列表..."),
                            color = tokens.textSummary,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(20.dp),
                        )
                    } else {
                        apps.forEachIndexed { idx, (pkg, label, icon) ->
                            if (idx > 0) SettingsDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        hapticClick()
                                        scope.launch {
                                            val path = SystemAppManager.extractAppToApk(context, pkg)
                                            Toast.makeText(
                                                context,
                                                if (path != null) {
                                                    tr(lang, "Сохранено: $path", "Saved: $path", "Һаҡланды: $path", "已保存：$path")
                                                } else {
                                                    tr(lang, "Нужны Root-права", "Root required", "Root хоҡуҡтары кәрәк", "需要 Root 权限")
                                                },
                                                Toast.LENGTH_SHORT,
                                            ).show()
                                        }
                                    }
                                    .padding(horizontal = 20.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                if (icon != null) {
                                    Image(
                                        bitmap = icon,
                                        contentDescription = label,
                                        modifier = Modifier.size(28.dp).clip(RoundedCornerShape(7.dp)),
                                    )
                                } else {
                                    Icon(Icons.Rounded.Apps, null, tint = tokens.primary, modifier = Modifier.size(24.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(text = label, color = tokens.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                                    Text(text = pkg, color = tokens.textSummary, fontSize = 12.sp)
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
fun GameCenterModulesPage(
    title: String,
    strings: AppStrings,
    isLsposedConnected: Boolean,
    onBack: () -> Unit,
) {
    val tokens = ColorOS17Theme.tokens
    val hapticClick = rememberHapticClick()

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
        item(key = "games_ads_only") {
            SettingsGroup {
                ModuleSwitchItem(
                    "games_no_ads",
                    "Отключение всей рекламы в Game Center",
                    "Disable all Game Center ads",
                    "Убирает сплеш-рекламу, промо-карточки и баннеры",
                    "Removes splash ads, promo cards and banners",
                    titleBa = "Game Center-ҙа бөтә рекламаны һүндереү",
                    titleZh = "移除游戏中心全部广告",
                    summaryBa = "Сплеш-реклама, промо-карточкалар һәм баннерҙарҙы юйҙыра",
                    summaryZh = "移除开屏广告、推广卡片与横幅广告",
                    enabled = isLsposedConnected,
                )
            }
        }
    }
}

@Composable
fun ClockModulesPage(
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
        item(key = "clock_preview") {
            PreviewCardBox(
                tr(
                    lang,
                    "Пример: Секундомер с миллисекундами в шторке",
                    "Preview: Millisecond stopwatch",
                    "Миҫал: Шторкала миллисекундлы секундомер",
                    "预览：通知栏毫秒级秒表",
                ),
            ) {
                Text(
                    text = "00:42.874 · ${tr(lang, "Будильник нарастает плавно", "Smooth escalating alarm", "Уятҡыс яйлап көсәйә", "闹钟铃声渐强")}",
                    color = tokens.textPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
        item(key = "clock_tweaks") {
            SettingsGroup {
                ModuleSwitchItem(
                    "clock_escalating",
                    "Нарастающая вибрация и громкость будильника",
                    "Escalating alarm volume & vibration",
                    titleBa = "Уятҡыс тауышын һәм вибрацияһын яйлап көсәйтеү",
                    titleZh = "闹钟音量与振动渐强",
                    enabled = isLsposedConnected,
                )
                SettingsDivider()
                ModuleSwitchItem(
                    "clock_unlimited_alarms_ms",
                    "Без лимита будильников + секундомер в мс",
                    "Unlimited alarms + ms stopwatch",
                    titleBa = "Уятҡыстар сикләүе юҡ + мс секундомеры",
                    titleZh = "解除闹钟数量限制 + 毫秒秒表",
                    enabled = isLsposedConnected,
                )
            }
        }
    }
}

@Composable
fun TranslatorModulesPage(
    title: String,
    strings: AppStrings,
    isLsposedConnected: Boolean,
    onBack: () -> Unit,
) {
    val tokens = ColorOS17Theme.tokens
    val hapticClick = rememberHapticClick()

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
        item(key = "trans_tweaks") {
            SettingsGroup {
                ModuleSwitchItem(
                    "trans_no_char_limit",
                    "Снять лимит символов при переводе",
                    "Remove character limit",
                    titleBa = "Тәржемә иткәндә хәрефтәр сикләүен алыу",
                    titleZh = "解除翻译文本字数限制",
                    enabled = isLsposedConnected,
                )
            }
        }
    }
}

@Composable
fun WeatherModulesPage(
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
        item(key = "weather_preview") {
            PreviewCardBox(
                tr(lang, "Пример: Показатели без рекламы", "Preview: Clean Metrics", "Миҫал: Рекламаһыҙ күрһәткестәр", "预览：无广告气象数据"),
            ) {
                Text(
                    text = "21°C · AQI 18 · UV 4 · 758 mmHg · ${tr(lang, "Живые эффекты дождя", "Live rain FX", "Йәнле ямғыр эффекты", "实时雨景特效")}",
                    color = tokens.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
        item(key = "weather_tweaks") {
            SettingsGroup {
                ModuleSwitchItem(
                    "weather_no_ads",
                    "Отключить рекламу, новости и советы",
                    "Disable ads, news & tips",
                    titleBa = "Рекламаны, яңылыҡтарҙы һәм кәңәштәрҙе һүндереү",
                    titleZh = "移除天气广告、新闻流与提示卡片",
                    enabled = isLsposedConnected,
                )
            }
        }
    }
}
