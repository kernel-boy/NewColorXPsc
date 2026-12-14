package com.oneplus.newcolorxpsc.ui

import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shop
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.oneplus.coloros17.ui.bottombar.ColorOs17CardShape
import com.oneplus.coloros17.ui.bottombar.ColorOs17ScrollableScaffold
import com.oneplus.coloros17.ui.bottombar.ColorOs17SearchBar
import com.oneplus.coloros17.ui.bottombar.ColorOsTopBarButton
import com.oneplus.coloros17.ui.bottombar.FeatureAuroraBackground
import com.oneplus.coloros17.ui.components.ColorOS17GroupedCard
import com.oneplus.coloros17.ui.components.SettingsDivider
import com.oneplus.coloros17.ui.components.SettingsGroup
import com.oneplus.coloros17.ui.components.SettingsSection
import com.oneplus.coloros17.ui.components.SettingsSwitchPreference
import com.oneplus.coloros17.ui.components.rememberHapticClick
import com.oneplus.coloros17.ui.theme.ColorOS17Theme
import com.oneplus.newcolorxpsc.lsp.LspPrefs
import com.oneplus.newcolorxpsc.lsp.LspServiceBridge
import com.oneplus.newcolorxpsc.system.DeviceCompatibility
import com.oneplus.newcolorxpsc.system.DisplayCapabilitiesDetector
import com.oneplus.newcolorxpsc.system.ModuleSupportStatus
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

private val ColorOsFastOutSlowIn = CubicBezierEasing(0.4f, 0.0f, 0.2f, 1.0f)
private val ModuleTileIconShape = ColorOs17CardShape(22.dp, 22.dp, preferenceGroup = false)

internal enum class ModuleAppPage {
    SMALL_WINDOWS,
    DISPLAY,
    VIBRATION,
    SYSTEM_UI,
    AOD_LOCKSCREEN,
    SETTINGS,
    NOTES,
    CALCULATOR,
    BRENO_AI,
    GALLERY,
    APP_MARKET,
    GAME_CENTER,
    TRANSLATOR,
    WEATHER,
}

internal data class ModuleAppEntry(
    val page: ModuleAppPage,
    val fallbackLabel: String,
    val iconGlyph: ImageVector,
    val packageCandidates: List<String> = emptyList(),
    val badge: String? = null,
    val useSystemLabel: Boolean = true,
)

internal data class ResolvedModuleApp(
    val entry: ModuleAppEntry,
    val label: String,
    val icon: ImageBitmap?,
)

private data class ModuleFeatureSpec(
    val key: String,
    val titleRu: String,
    val titleEn: String,
    val titleBa: String,
    val titleZh: String,
    val categoryRu: String,
    val categoryEn: String,
    val categoryBa: String,
    val categoryZh: String,
    val defaultValue: Boolean = false,
)

private val searchableModuleFeatures = listOf(
    ModuleFeatureSpec(LspPrefs.KEY_UNLIMITED_SMALL_WINDOWS, "Безлимитные мелкие окна", "Unlimited small windows", "Сикләүһеҙ бәләкәй тәҙрәләр", "无限小窗数量", "Мелкие окна", "Small Windows", "Бәләкәй тәҙрәләр", "小窗", LspPrefs.DEFAULT_UNLIMITED_SMALL_WINDOWS),
    ModuleFeatureSpec(LspPrefs.KEY_DISABLE_FLAG_SECURE, "Снять запрет скриншотов (FLAG_SECURE)", "Disable FLAG_SECURE screenshots", "Скриншот тыйыуын алыу (FLAG_SECURE)", "解除截图禁止 (FLAG_SECURE)", "Дисплей", "Display", "Экран", "显示"),
    ModuleFeatureSpec("display_force_max_hz", "Принудительная максимальная герцовка", "Force max refresh rate", "Мәжбүри максималь герцовка", "强制锁定最高刷新率", "Дисплей", "Display", "Экран", "显示"),
    ModuleFeatureSpec("display_constant_hz", "Постоянная герцовка без сброса", "Constant refresh rate", "Төшөрөүһеҙ даими герцовка", "保持恒定刷新率不降频", "Дисплей", "Display", "Экран", "显示"),
    ModuleFeatureSpec("display_disable_thermal_hz", "Отключить троттлинг герцовки при нагреве", "Disable thermal Hz throttling", "Ҡыҙғанда герцовка кәмеүен һүндереү", "关闭高温刷新率降频保护", "Дисплей", "Display", "Экран", "显示"),
    ModuleFeatureSpec(LspPrefs.KEY_VIB_SHARP_MODE, "Чёткий линейный отклик", "Sharp haptic response", "Аныҡ һыҙыҡлы вибрация", "清脆线性马达振感", "Вибрация", "Vibration", "Вибрация", "振动"),
    ModuleFeatureSpec(LspPrefs.KEY_VIB_REPLACE_LEGACY, "Замена старой длинной вибрации", "Replace legacy long vibration", "Иҫке оҙайлы вибрацияны алмаштырыу", "替换旧版长振动效果", "Вибрация", "Vibration", "Вибрация", "振动"),
    ModuleFeatureSpec("note_oled_black", "Чистый OLED-чёрный фон (#000000)", "Pure OLED #000000 background", "Таҙа OLED-ҡара фон (#000000)", "纯黑 OLED 背景 (#000000)", "Заметки", "Notes", "Яҙмалар", "便签"),
    ModuleFeatureSpec("note_no_ai_banners", "Убрать баннеры Breeno и облако", "Hide Breeno & cloud banners", "Breeno һәм болот баннерҙарын йәшереү", "隐藏 Breeno 与云同步横幅", "Заметки", "Notes", "Яҙмалар", "便签"),
    ModuleFeatureSpec("calc_oneplus_easter_egg", "Вернуть старую пасхалку «1+»", "Restore classic 1+ Never Settle Easter Egg", "Иҫке «1+» пасхалкаһын ҡайтарыу", "恢复经典一加 «1+» 彩蛋", "Калькулятор", "Calculator", "Калькулятор", "计算器", true),
    ModuleFeatureSpec("calc_oled_black", "Чистый ночной режим OLED #000000", "Pure OLED #000000 theme", "Таҙа төнгө OLED #000000 темаһы", "纯黑 OLED 夜间模式 (#000000)", "Калькулятор", "Calculator", "Калькулятор", "计算器"),
    ModuleFeatureSpec("gallery_disable_hdr_boost", "Отключить авто-яркость ProXDR/HDR", "Disable ProXDR/HDR night flash", "ProXDR/HDR авто-яҡтылығын һүндереү", "关闭 ProXDR/HDR 自动高亮度提亮", "Галерея", "Gallery", "Галерея", "相册"),
    ModuleFeatureSpec("gallery_deleted_vault", "Хранилище удалённых из корзины (15 фото)", "15-photo Deleted Vault", "Кәрзиндән юйылған фотолар һаҡлағысы (15 фото)", "回收站彻底删除保险箱（最近 15 张）", "Галерея", "Gallery", "Галерея", "相册", true),
    ModuleFeatureSpec("market_no_ads", "Отключить рекламу и сплеш в App Market", "Disable ads & splash in App Market", "App Market-та реклама һәм сплешты һүндереү", "屏蔽应用商店广告与开屏页", "App Market", "App Market", "App Market", "应用商店"),
    ModuleFeatureSpec("games_no_ads", "Отключение всей рекламы в Game Center", "Disable all Game Center ads", "Game Center-ҙа бөтә рекламаны һүндереү", "移除游戏中心全部广告", "Game Center", "Game Center", "Game Center", "游戏中心"),
    ModuleFeatureSpec("trans_no_char_limit", "Снять лимит символов при переводе", "Remove character limit", "Тәржемә иткәндә хәрефтәр сикләүен алыу", "解除翻译文本字数限制", "Переводчик", "Translator", "Тәржемәсе", "翻译"),
    ModuleFeatureSpec("weather_no_ads", "Отключить рекламу, новости и советы", "Disable ads, news & tips", "Рекламаны, яңылыҡтарҙы һәм кәңәштәрҙе һүндереү", "移除天气广告、新闻流与提示卡片", "Погода", "Weather", "Һауа торошо", "天气"),
    // SystemUI & Fluid Cloud
    ModuleFeatureSpec(LspPrefs.KEY_SYSUI_CLOCK_SECONDS, "Часы с секундами в статус-баре", "Status bar clock seconds", "Статус-барҙа секундлы сәғәт", "状态栏时间显示秒数", "SystemUI и Fluid Cloud", "SystemUI & Fluid Cloud", "SystemUI һәм Fluid Cloud", "系统界面与流体云"),
    ModuleFeatureSpec(LspPrefs.KEY_SYSUI_NETSPEED_FAST, "Быстрое обновление скорости сети (1 сек)", "Fast network speed refresh (1s)", "Селтәр тиҙлеген тиҙ яңыртыу (1 сек)", "实时网速刷新间隔缩短至 1 秒", "SystemUI и Fluid Cloud", "SystemUI & Fluid Cloud", "SystemUI һәм Fluid Cloud", "系统界面与流体云"),
    ModuleFeatureSpec(LspPrefs.KEY_SYSUI_NETSPEED_HIDE_ZERO, "Скрывать скорость сети при простое (<1 КБ/с)", "Hide idle network speed (<1 KB/s)", "Селтәр тиҙлеген буш торғанда йәшереү (<1 КБ/с)", "无流量时自动隐藏网速 (<1 KB/s)", "SystemUI и Fluid Cloud", "SystemUI & Fluid Cloud", "SystemUI һәм Fluid Cloud", "系统界面与流体云"),
    ModuleFeatureSpec(LspPrefs.KEY_SYSUI_DOUBLE_TAP_SLEEP, "Двойной тап по статус-бару — сон", "Double-tap status bar to sleep", "Статус-барға ике баҫыу — йоҡо", "双击状态栏息屏锁屏", "SystemUI и Fluid Cloud", "SystemUI & Fluid Cloud", "SystemUI һәм Fluid Cloud", "系统界面与流体云"),
    ModuleFeatureSpec(LspPrefs.KEY_SYSUI_HIDE_VOLTE, "Скрыть VoLTE / Vo5G / HD+", "Hide VoLTE / Vo5G / HD+", "VoLTE / Vo5G / HD+ йәшереү", "隐藏状态栏 VoLTE / Vo5G / HD+ 图标", "SystemUI и Fluid Cloud", "SystemUI & Fluid Cloud", "SystemUI һәм Fluid Cloud", "系统界面与流体云"),
    ModuleFeatureSpec(LspPrefs.KEY_SYSUI_HIDE_VOWIFI, "Скрыть VoWiFi в статус-баре", "Hide VoWiFi icon", "Статус-барҙа VoWiFi-ҙы йәшереү", "隐藏状态栏 VoWiFi 图标", "SystemUI и Fluid Cloud", "SystemUI & Fluid Cloud", "SystemUI һәм Fluid Cloud", "系统界面与流体云"),
    ModuleFeatureSpec(LspPrefs.KEY_SYSUI_HIDE_ALARM, "Скрыть иконку будильника в статус-баре", "Hide alarm clock icon", "Статус-барҙа уятҡыс тамғаһын йәшереү", "隐藏状态栏闹钟图标", "SystemUI и Fluid Cloud", "SystemUI & Fluid Cloud", "SystemUI һәм Fluid Cloud", "系统界面与流体云"),
    ModuleFeatureSpec(LspPrefs.KEY_SYSUI_HIDE_BT, "Скрыть иконку Bluetooth в статус-баре", "Hide Bluetooth icon", "Статус-барҙа Bluetooth тамғаһын йәшереү", "隐藏状态栏蓝牙图标", "SystemUI и Fluid Cloud", "SystemUI & Fluid Cloud", "SystemUI һәм Fluid Cloud", "系统界面与流体云"),
    ModuleFeatureSpec(LspPrefs.KEY_SYSUI_HIDE_NFC, "Скрыть иконку NFC в статус-баре", "Hide NFC icon", "Статус-барҙа NFC тамғаһын йәшереү", "隐藏状态栏 NFC 图标", "SystemUI и Fluid Cloud", "SystemUI & Fluid Cloud", "SystemUI һәм Fluid Cloud", "系统界面与流体云"),
    ModuleFeatureSpec(LspPrefs.KEY_SYSUI_HIDE_HEADSET, "Скрыть иконку наушников", "Hide headset icon", "Ҡолаҡсын тамғаһын йәшереү", "隐藏状态栏耳机图标", "SystemUI и Fluid Cloud", "SystemUI & Fluid Cloud", "SystemUI һәм Fluid Cloud", "系统界面与流体云"),
    ModuleFeatureSpec(LspPrefs.KEY_SYSUI_HIDE_VPN, "Скрыть иконку VPN в статус-баре", "Hide VPN icon", "Статус-барҙа VPN тамғаһын йәшереү", "隐藏状态栏 VPN 图标", "SystemUI и Fluid Cloud", "SystemUI & Fluid Cloud", "SystemUI һәм Fluid Cloud", "系统界面与流体云"),
    ModuleFeatureSpec(LspPrefs.KEY_SYSUI_FLUID_BYPASS_BLACKLIST, "Fluid Cloud: снять чёрный список плееров", "Fluid Cloud: bypass media blacklist", "Fluid Cloud: плеерҙарҙың ҡара исемлеген алыу", "流体云：解除媒体播放器黑名单限制", "SystemUI и Fluid Cloud", "SystemUI & Fluid Cloud", "SystemUI һәм Fluid Cloud", "系统界面与流体云"),
    ModuleFeatureSpec(LspPrefs.KEY_SYSUI_DISABLE_AUTO_GROUP, "Отключить автогруппировку уведомлений", "Disable forced auto-grouping", "Белдереүҙәрҙе авто-төркөмләүҙе һүндереү", "禁用通知强制自动折叠分组", "SystemUI и Fluid Cloud", "SystemUI & Fluid Cloud", "SystemUI һәм Fluid Cloud", "系统界面与流体云"),
    ModuleFeatureSpec(LspPrefs.KEY_SYSUI_FP_FAST_ANIM, "Ускоренная анимация отпечатка (UDFPS)", "Fast fingerprint animation", "Бармаҡ эҙе анимацияһын тиҙләтеү (UDFPS)", "加快屏下指纹解锁动画 (UDFPS)", "SystemUI и Fluid Cloud", "SystemUI & Fluid Cloud", "SystemUI һәм Fluid Cloud", "系统界面与流体云"),
    ModuleFeatureSpec(LspPrefs.KEY_SYSUI_FP_CUSTOM_TINT, "Собственный цвет иконки отпечатка", "Custom fingerprint icon tint", "Бармаҡ эҙе тамғаһының үҙ төҫө", "自定义屏下指纹图标颜色", "SystemUI и Fluid Cloud", "SystemUI & Fluid Cloud", "SystemUI һәм Fluid Cloud", "系统界面与流体云"),
    // AOD & Lockscreen
    ModuleFeatureSpec(LspPrefs.KEY_AOD_MEDIA_LAYER_ENABLED, "Фото, GIF и видео в редакторе AOD", "Custom Photo, GIF & Video on AOD", "AOD мөхәррирендә фото, GIF һәм видео", "息屏显示自定义照片、GIF 与视频", "AOD и Локскрин", "AOD & Lockscreen", "AOD һәм Блок экраны", "息屏与锁屏"),
    ModuleFeatureSpec(LspPrefs.KEY_AOD_MEDIA_LAYER_BW, "Чёрно-белый стиль AOD для медиа (B&W)", "Monochrome B&W AOD media filter", "AOD медиаһы өсөн ҡаралы-аҡлы стиль (B&W)", "息屏媒体黑白极简滤镜 (B&W)", "AOD и Локскрин", "AOD & Lockscreen", "AOD һәм Блок экраны", "息屏与锁屏", LspPrefs.DEFAULT_AOD_MEDIA_LAYER_BW),
    ModuleFeatureSpec(LspPrefs.KEY_AOD_MEDIA_ALL_APPS, "Медиаплеер AOD для всех приложений", "AOD Media Panel for all apps", "Бөтә ҡушымталар өсөн AOD медиаплееры", "为所有媒体应用启用息屏播放器控件", "AOD и Локскрин", "AOD & Lockscreen", "AOD һәм Блок экраны", "息屏与锁屏"),
    ModuleFeatureSpec(LspPrefs.KEY_AOD_UNLIMITED_ICONS, "Снять лимит 5 иконок уведомлений на AOD", "Remove 5-icon AOD notification cap", "AOD-та 5 белдереү тамғаһы сикләүен алыу", "解除息屏通知图标 5 个数量限制", "AOD и Локскрин", "AOD & Lockscreen", "AOD һәм Блок экраны", "息屏与锁屏"),
    ModuleFeatureSpec(LspPrefs.KEY_AOD_EDGE_LIGHTING_ALL, "Подсветка граней (Edge Lighting) для всех", "Edge Lighting for all apps", "Бөтә ҡушымталар өсөн сит яҡтыртыу (Edge Lighting)", "为所有应用启用曲面屏侧边光效", "AOD и Локскрин", "AOD & Lockscreen", "AOD һәм Блок экраны", "息屏与锁屏"),
    ModuleFeatureSpec(LspPrefs.KEY_AOD_SHOW_CUSTOM_SILENT, "Показывать кастомные и тихие уведомления", "Show custom & silent AOD notifications", "Кастомлы һәм тауышһыҙ белдереүҙәрҙе күрһәтеү", "在息屏上显示自定义与静音通知", "AOD и Локскрин", "AOD & Lockscreen", "AOD һәм Блок экраны", "息屏与锁屏"),
    ModuleFeatureSpec(LspPrefs.KEY_AOD_TRUE_ALWAYS_ON, "Истинный Always-On без автоотключения", "True Always-On without timeout", "Авто-һүнеүһеҙ ысын Always-On", "真·全天候息屏显示（永不自动熄灭）", "AOD и Локскрин", "AOD & Lockscreen", "AOD һәм Блок экраны", "息屏与锁屏"),
    ModuleFeatureSpec(LspPrefs.KEY_KG_FACE_SKIP_SWIPE, "Face Unlock: сразу на рабочий стол", "Face Unlock: skip lockscreen swipe", "Face Unlock: шунда уҡ эш өҫтәленә", "人脸解锁后跳过锁屏直接进入桌面", "AOD и Локскрин", "AOD & Lockscreen", "AOD һәм Блок экраны", "息屏与锁屏"),
    ModuleFeatureSpec(LspPrefs.KEY_KG_UNLOCK_STYLE_FEATURES, "Разблокировать стили часов и виджеты локскрина", "Unlock clock styles & widgets", "Сәғәт стилдәрен һәм блок экраны виджеттарын асыу", "解锁更多锁屏时钟样式与桌面组件", "AOD и Локскрин", "AOD & Lockscreen", "AOD һәм Блок экраны", "息屏与锁屏"),
    ModuleFeatureSpec(LspPrefs.KEY_KG_HIDE_CARRIER, "Скрыть имя оператора на локскрине", "Hide lockscreen carrier label", "Блок экранында оператор исемен йәшереү", "隐藏锁屏界面的运营商名称", "AOD и Локскрин", "AOD & Lockscreen", "AOD һәм Блок экраны", "息屏与锁屏"),
    ModuleFeatureSpec(LspPrefs.KEY_KG_HIDE_LOCK_ICON, "Скрыть верхний замочек на локскрине", "Hide lockscreen top lock icon", "Блок экранында өҫкө йоҙаҡ тамғаһын йәшереү", "隐藏锁屏顶部的锁头图标", "AOD и Локскрин", "AOD & Lockscreen", "AOD һәм Блок экраны", "息屏与锁屏"),
    ModuleFeatureSpec(LspPrefs.KEY_KG_HIDE_BOTTOM_SHORTCUTS, "Скрыть нижние кнопки Камера/Фонарик", "Hide lockscreen bottom shortcuts", "Аҫҡы Камера/Фонарь төймәләрен йәшереү", "隐藏锁屏底部手电筒与相机快捷按钮", "AOD и Локскрин", "AOD & Lockscreen", "AOD һәм Блок экраны", "息屏与锁屏"),
    ModuleFeatureSpec(LspPrefs.KEY_KG_HIDE_CHARGE_TIPS, "Скрыть подсказки зарядки на локскрине", "Hide lockscreen charging tips", "Блок экранында зарядка кәңәштәрен йәшереү", "隐藏锁屏充电状态提示文字", "AOD и Локскрин", "AOD & Lockscreen", "AOD һәм Блок экраны", "息屏与锁屏"),
    ModuleFeatureSpec(LspPrefs.KEY_KG_HIDE_FP_TIPS, "Скрыть текстовые подсказки отпечатка", "Hide fingerprint text hints", "Бармаҡ эҙе яҙма кәңәштәрен йәшереү", "隐藏锁屏指纹解锁文字提示", "AOD и Локскрин", "AOD & Lockscreen", "AOD һәм Блок экраны", "息屏与锁屏"),
    // Settings (com.android.settings)
    ModuleFeatureSpec(LspPrefs.KEY_SETTINGS_ABOUT_BANNER_ENABLED, "Кастомная плашка ColorOS 17 (О телефоне)", "Custom ColorOS 17 About card banner", "ColorOS 17 шәхси карточкаһы (Телефон тураһында)", "关于本机 ColorOS 17 卡片自定义横幅", "Настройки", "Settings", "Көйләүҙәр", "系统设置"),
    ModuleFeatureSpec(LspPrefs.KEY_SETTINGS_ABOUT_HOLD_ENABLED, "Анимация зажатия карточки ColorOS 17 (Видео/Фото)", "About Device press-and-hold custom media", "ColorOS 17 карточкаһын баҫып тотоу анимацияһы", "关于本机卡片长按彩蛋动画（视频/图片）", "Настройки", "Settings", "Көйләүҙәр", "系统设置"),
    ModuleFeatureSpec(LspPrefs.KEY_SETTINGS_STORAGE_PIE_ENABLED, "Круговая диаграмма памяти вместо полосы", "Circular Donut storage usage chart", "Һыҙат урынына хәтерҙең түңәрәк диаграммаһы", "存储空间环形圆环饼图", "Настройки", "Settings", "Көйләүҙәр", "系统设置"),
    ModuleFeatureSpec(LspPrefs.KEY_SETTINGS_STORAGE_TIP_PHOTO_ENABLED, "Фото/GIF-стикер в конце полосы памяти", "Photo/GIF sticker at linear storage bar tip", "Хәтер һыҙаты осонда фото/GIF-стикер", "存储进度条末端自定义图片/GIF 贴纸", "Настройки", "Settings", "Көйләүҙәр", "系统设置"),
    ModuleFeatureSpec(LspPrefs.KEY_SETTINGS_SNOW_ENABLED, "Снег в Настройках для вайба", "Winter snowfall overlay in Settings", "Көйләүҙәрҙә ҡышҡы ҡар эффекты", "系统设置界面飘雪氛围特效", "Настройки", "Settings", "Көйләүҙәр", "系统设置"),
    ModuleFeatureSpec(LspPrefs.KEY_SETTINGS_GARLANDS_ENABLED, "Переливающиеся гирлянды на плашках и кнопках", "Twinkling garlands on Settings cards & buttons", "Плашкаларҙа һәм төймәләрҙә йымылдаусы гирляндалар", "设置卡片与按钮霓虹彩灯串装饰", "Настройки", "Settings", "Көйләүҙәр", "系统设置"),
)

object ModuleIconCache {
    private val cache = ConcurrentHashMap<String, Pair<String, ImageBitmap?>>()
    private val preloadScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var preloaded = false

    @Volatile
    private var inFlight: CompletableDeferred<Unit>? = null

    private val packageGroups = listOf(
        listOf("com.coloros.smartsidebar", "com.coloros.floatassistant", "com.oplus.screenrecorder"),
        listOf("com.oplus.wallpapers", "com.oplus.aod", "com.oplus.eyeprotect", "com.android.settings"),
        listOf("com.coloros.soundrecorder", "com.oplus.melody", "com.oplus.audio.effectcenter", "com.android.settings"),
        listOf("com.oplus.notificationmanager", "com.android.systemui", "com.android.settings"),
        listOf("com.oplus.aod", "com.oplus.keyguard.clock.base", "com.oplus.wallpapers"),
        listOf("com.android.settings"),
        listOf("com.coloros.note", "com.oneplus.note", "com.oplus.note"),
        listOf("com.coloros.calculator", "com.oneplus.calculator", "com.oplus.calculator"),
        listOf("com.heytap.speechassist", "com.oplus.aiwidgets", "com.oplus.ovoicemanager", "com.oplus.aiunit"),
        listOf("com.coloros.gallery3d", "com.oneplus.gallery"),
        listOf("com.heytap.market", "com.oplus.market"),
        listOf("com.nearme.gamecenter", "com.oplus.games", "com.coloros.gamespace"),
        listOf("com.coloros.translate", "com.oplus.translate"),
        listOf("com.coloros.weather.service", "com.coloros.weather2", "net.oneplus.weather"),
    )

    private val trimRegistered = java.util.concurrent.atomic.AtomicBoolean(false)

    fun startPreload(context: Context) {
        if (trimRegistered.compareAndSet(false, true)) {
            context.applicationContext.registerComponentCallbacks(object : android.content.ComponentCallbacks2 {
                override fun onTrimMemory(level: Int) {
                    if (level >= android.content.ComponentCallbacks2.TRIM_MEMORY_BACKGROUND) {
                        clearIcons()
                    }
                }
                override fun onConfigurationChanged(newConfig: android.content.res.Configuration) = Unit
                @Suppress("OVERRIDE_DEPRECATION")
                override fun onLowMemory() = clearIcons()
            })
        }
        if (preloaded || inFlight != null) return
        val deferred = CompletableDeferred<Unit>()
        inFlight = deferred
        val appCtx = context.applicationContext
        preloadScope.launch {
            try {
                loadAllIcons(appCtx)
            } finally {
                preloaded = true
                deferred.complete(Unit)
                inFlight = null
            }
        }
    }

    suspend fun preload(context: Context) {
        if (preloaded) return
        val running = inFlight
        if (running != null) {
            running.await()
            return
        }
        startPreload(context)
        inFlight?.await()
    }

    private fun loadAllIcons(context: Context) {
        val pm = context.packageManager
        packageGroups.forEach { candidates ->
            val key = candidates.joinToString(",")
            if (!cache.containsKey(key)) {
                var fallbackInfo: android.content.pm.ApplicationInfo? = null
                var chosenInfo: android.content.pm.ApplicationInfo? = null
                for (pkg in candidates) {
                    val info = runCatching { pm.getApplicationInfo(pkg, 0) }.getOrNull() ?: continue
                    if (fallbackInfo == null) fallbackInfo = info
                    if (info.icon != 0) {
                        chosenInfo = info
                        break
                    }
                }
                val finalInfo = chosenInfo ?: fallbackInfo
                if (finalInfo != null) {
                    val label = runCatching { pm.getApplicationLabel(finalInfo).toString() }
                        .getOrNull()
                        ?.takeIf { it.isNotBlank() }
                        ?: ""
                    val icon = runCatching {
                        pm.getApplicationIcon(finalInfo).toBitmap(width = 128, height = 128).asImageBitmap()
                    }.getOrNull()
                    cache[key] = label to icon
                }
            }
        }
    }

    fun clearIcons() {
        cache.replaceAll { _, pair -> pair.first to null }
        preloaded = false
    }

    internal fun resolveCached(entry: ModuleAppEntry): ResolvedModuleApp {
        if (entry.packageCandidates.isEmpty()) {
            return ResolvedModuleApp(entry = entry, label = entry.fallbackLabel, icon = null)
        }
        val key = entry.packageCandidates.joinToString(",")
        val hit = cache[key]
        return if (hit != null) {
            ResolvedModuleApp(
                entry = entry,
                label = if (entry.useSystemLabel && hit.first.isNotBlank()) hit.first else entry.fallbackLabel,
                icon = hit.second,
            )
        } else {
            ResolvedModuleApp(entry = entry, label = entry.fallbackLabel, icon = null)
        }
    }
}

@Composable
private fun rememberResolvedModuleApps(entries: List<ModuleAppEntry>): List<ResolvedModuleApp> {
    val context = LocalContext.current
    var resolved by remember(entries) {
        mutableStateOf(entries.map { ModuleIconCache.resolveCached(it) })
    }
    LaunchedEffect(context, entries) {
        if (resolved.any { it.icon == null }) {
            withContext(Dispatchers.IO) {
                ModuleIconCache.preload(context)
            }
            resolved = entries.map { ModuleIconCache.resolveCached(it) }
        }
    }
    return resolved
}

private sealed interface ModuleZoomRoute {
    data class App(val page: ModuleAppPage) : ModuleZoomRoute
    data object EnabledFeatures : ModuleZoomRoute
}

private data class ActiveZoomOverlay(
    val route: ModuleZoomRoute,
    val originInRoot: Rect?,
    val isClosing: Boolean = false,
)

@Composable
fun ModulesTabContent(
    strings: AppStrings,
    isLsposedConnected: Boolean,
    isTabActive: Boolean = true,
    onOpenLsposed: () -> Unit,
    onRestartSystemUi: () -> Unit = {},
    onOverlayOpenChange: (Boolean) -> Unit = {},
    onBottomBarHiddenChange: (Boolean) -> Unit = {},
) {
    val lang = LocalAppLang.current
    val context = LocalContext.current
    val compatReport = remember(context) { DeviceCompatibility.detect(context) }
    val displayCaps = remember(context) { DisplayCapabilitiesDetector.detect(context) }

    // Disable persisted module flags that are physically impossible on this device/ROM off the main thread
    LaunchedEffect(compatReport, displayCaps) {
        withContext(Dispatchers.IO) {
            searchableModuleFeatures.forEach { spec ->
                val status = DeviceCompatibility.checkFeatureSupport(spec.key, compatReport, displayCaps)
                if (!status.supported && LspServiceBridge.getBoolean(context, spec.key, false)) {
                    LspServiceBridge.setBoolean(spec.key, false)
                }
            }
        }
    }

    val entries = remember(strings, lang) {
        listOf(
            ModuleAppEntry(
                page = ModuleAppPage.SMALL_WINDOWS,
                fallbackLabel = strings.modulesSectionSmallWindows,
                iconGlyph = Icons.Rounded.PictureInPictureAlt,
                packageCandidates = listOf("com.coloros.smartsidebar", "com.coloros.floatassistant", "com.oplus.screenrecorder"),
                useSystemLabel = false,
            ),
            ModuleAppEntry(
                page = ModuleAppPage.DISPLAY,
                fallbackLabel = strings.modulesSectionDisplay,
                iconGlyph = Icons.Rounded.Brightness6,
                packageCandidates = listOf("com.oplus.wallpapers", "com.oplus.aod", "com.oplus.eyeprotect", "com.android.settings"),
                useSystemLabel = false,
            ),
            ModuleAppEntry(
                page = ModuleAppPage.VIBRATION,
                fallbackLabel = strings.modulesSectionVibration,
                iconGlyph = Icons.Rounded.Vibration,
                packageCandidates = listOf("com.coloros.soundrecorder", "com.oplus.melody", "com.oplus.audio.effectcenter", "com.android.settings"),
                badge = strings.badgeUnstable,
                useSystemLabel = false,
            ),
            ModuleAppEntry(
                page = ModuleAppPage.SYSTEM_UI,
                fallbackLabel = tr(lang, "SystemUI и Cloud", "SystemUI", "SystemUI һәм Cloud", "系统界面与流体云"),
                iconGlyph = Icons.Rounded.Widgets,
                packageCandidates = listOf("com.oplus.notificationmanager", "com.android.systemui", "com.android.settings"),
                useSystemLabel = false,
            ),
            ModuleAppEntry(
                page = ModuleAppPage.AOD_LOCKSCREEN,
                fallbackLabel = tr(lang, "AOD и Экран", "AOD & Lock", "AOD һәм Экран", "息屏与锁屏"),
                iconGlyph = Icons.Rounded.Bedtime,
                packageCandidates = listOf("com.oplus.aod", "com.oplus.keyguard.clock.base", "com.oplus.wallpapers"),
                useSystemLabel = false,
            ),
            ModuleAppEntry(
                page = ModuleAppPage.SETTINGS,
                fallbackLabel = tr(lang, "Настройки", "Settings", "Көйләүҙәр", "系统设置"),
                iconGlyph = Icons.Rounded.Settings,
                packageCandidates = listOf("com.android.settings"),
            ),
            ModuleAppEntry(
                page = ModuleAppPage.NOTES,
                fallbackLabel = tr(lang, "Заметки", "Notes", "Яҙмалар", "便签"),
                iconGlyph = Icons.Rounded.Description,
                packageCandidates = listOf("com.coloros.note", "com.oneplus.note", "com.oplus.note"),
            ),
            ModuleAppEntry(
                page = ModuleAppPage.CALCULATOR,
                fallbackLabel = tr(lang, "Калькулятор", "Calculator", "Калькулятор", "计算器"),
                iconGlyph = Icons.Rounded.Calculate,
                packageCandidates = listOf("com.coloros.calculator", "com.oneplus.calculator", "com.oplus.calculator"),
            ),
            ModuleAppEntry(
                page = ModuleAppPage.BRENO_AI,
                fallbackLabel = "BrenoAI",
                iconGlyph = Icons.Rounded.GraphicEq,
                packageCandidates = listOf("com.heytap.speechassist", "com.oplus.aiwidgets", "com.oplus.ovoicemanager", "com.oplus.aiunit"),
                useSystemLabel = false,
            ),
            ModuleAppEntry(
                page = ModuleAppPage.GALLERY,
                fallbackLabel = tr(lang, "Галерея", "Gallery", "Галерея", "相册"),
                iconGlyph = Icons.Rounded.PhotoLibrary,
                packageCandidates = listOf("com.coloros.gallery3d", "com.oneplus.gallery"),
            ),
            ModuleAppEntry(
                page = ModuleAppPage.APP_MARKET,
                fallbackLabel = tr(lang, "App Market", "App Market", "App Market", "应用商店"),
                iconGlyph = Icons.Rounded.Shop,
                packageCandidates = listOf("com.heytap.market", "com.oplus.market"),
            ),
            ModuleAppEntry(
                page = ModuleAppPage.GAME_CENTER,
                fallbackLabel = tr(lang, "Game Center", "Game Center", "Game Center", "游戏中心"),
                iconGlyph = Icons.Rounded.SportsEsports,
                packageCandidates = listOf("com.nearme.gamecenter", "com.oplus.games", "com.coloros.gamespace"),
            ),
            ModuleAppEntry(
                page = ModuleAppPage.TRANSLATOR,
                fallbackLabel = tr(lang, "Переводчик", "Translate", "Тәржемәсе", "翻译"),
                iconGlyph = Icons.Rounded.Translate,
                packageCandidates = listOf("com.coloros.translate", "com.oplus.translate"),
            ),
            ModuleAppEntry(
                page = ModuleAppPage.WEATHER,
                fallbackLabel = tr(lang, "Погода", "Weather", "Һауа торошо", "天气"),
                iconGlyph = Icons.Rounded.WbSunny,
                packageCandidates = listOf("com.coloros.weather.service", "com.coloros.weather2", "net.oneplus.weather"),
            ),
        )
    }

    val resolvedApps = rememberResolvedModuleApps(entries)
    val tokens = ColorOS17Theme.tokens
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val iconCoordsMap = remember { HashMap<ModuleAppPage, LayoutCoordinates>() }
    var rootCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var overlayState by remember { mutableStateOf<ActiveZoomOverlay?>(null) }

    // Zero-recomposition shared-element zoom Animatables (read strictly inside draw / graphicsLayer phases)
    val boundsProgress = remember { Animatable(0f) }
    val cornerProgress = remember { Animatable(0f) }
    val backdropProgress = remember { Animatable(0f) }

    fun resolveLocalRect(target: LayoutCoordinates?): Rect? {
        val root = rootCoords ?: return null
        if (target == null || !root.isAttached || !target.isAttached) return null
        return root.localBoundingBoxOf(target, clipBounds = false)
    }

    fun launchZoomOpen(route: ModuleZoomRoute, originCoords: LayoutCoordinates?) {
        if (overlayState != null) return
        val originRect = resolveLocalRect(originCoords)
        overlayState = ActiveZoomOverlay(route = route, originInRoot = originRect, isClosing = false)
        onOverlayOpenChange(true)
        onBottomBarHiddenChange(true)
        scope.launch {
            boundsProgress.snapTo(0f)
            cornerProgress.snapTo(0f)
            backdropProgress.snapTo(0f)
            coroutineScope {
                launch {
                    boundsProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(
                            dampingRatio = 1.04f,
                            stiffness = 440f,
                            visibilityThreshold = 0.002f,
                        ),
                    )
                }
                launch {
                    cornerProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(
                            dampingRatio = 1.0f,
                            stiffness = 440f,
                            visibilityThreshold = 0.002f,
                        ),
                    )
                }
                launch {
                    backdropProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(
                            dampingRatio = 1.0f,
                            stiffness = 440f,
                            visibilityThreshold = 0.002f,
                        ),
                    )
                }
            }
        }
    }

    fun launchZoomClose() {
        val current = overlayState ?: return
        if (current.isClosing) return
        overlayState = current.copy(isClosing = true)
        onBottomBarHiddenChange(false)
        scope.launch {
            coroutineScope {
                launch {
                    boundsProgress.animateTo(
                        targetValue = 0f,
                        animationSpec = spring(
                            dampingRatio = 0.95f,
                            stiffness = 480f,
                            visibilityThreshold = 0.008f,
                        ),
                    )
                }
                launch {
                    cornerProgress.animateTo(
                        targetValue = 0f,
                        animationSpec = spring(
                            dampingRatio = 1.0f,
                            stiffness = 500f,
                            visibilityThreshold = 0.008f,
                        ),
                    )
                }
                launch {
                    backdropProgress.animateTo(
                        targetValue = 0f,
                        animationSpec = spring(
                            dampingRatio = 1.0f,
                            stiffness = 460f,
                            visibilityThreshold = 0.008f,
                        ),
                    )
                }
            }
            overlayState = null
            onOverlayOpenChange(false)
        }
    }

    BackHandler(enabled = overlayState != null && overlayState?.isClosing == false) {
        launchZoomClose()
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                rootCoords = coords
            },
    ) {
        val fullWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val fullHeightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val activeOverlay = overlayState
        val hiddenGridPage = (activeOverlay?.route as? ModuleZoomRoute.App)?.page

        // Grid Layer: pure GPU 0.90f shrink + subtle dark scrim (zero tree blur & zero recomposition)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val bgT = backdropProgress.value.coerceIn(0f, 1f)
                    val bgScale = lerpFloat(1.0f, 0.90f, bgT)
                    scaleX = bgScale
                    scaleY = bgScale
                    transformOrigin = TransformOrigin.Center
                },
        ) {
            ModulesLauncherGridPage(
                strings = strings,
                apps = resolvedApps,
                compatReport = compatReport,
                displayCaps = displayCaps,
                hiddenPage = hiddenGridPage,
                auroraActive = isTabActive && activeOverlay == null,
                isLsposedConnected = isLsposedConnected,
                onOpenLsposed = onOpenLsposed,
                onIconPositioned = { page, coords ->
                    if (overlayState == null) {
                        iconCoordsMap[page] = coords
                    }
                },
                onOpenEnabledFeatures = { coords ->
                    if (activeOverlay == null) launchZoomOpen(ModuleZoomRoute.EnabledFeatures, coords)
                },
                onRestartSystemUi = onRestartSystemUi,
                onOpenApp = { appPage, coords ->
                    if (activeOverlay == null) {
                        launchZoomOpen(ModuleZoomRoute.App(appPage), coords ?: iconCoordsMap[appPage])
                    }
                },
            )
            if (activeOverlay != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawBehind {
                            val bgT = backdropProgress.value.coerceIn(0f, 1f)
                            if (bgT > 0.001f) {
                                drawRect(Color.Black.copy(alpha = bgT * 0.24f))
                            }
                        },
                )
            }
        }

        // Zero-recomposition / zero-relayout Shared-Element Zoom Overlay Layer
        if (activeOverlay != null) {
            val origin = activeOverlay.originInRoot
            val localLeft = origin?.left ?: (fullWidthPx * 0.42f)
            val localTop = origin?.top ?: (fullHeightPx * 0.42f)
            val iconW = origin?.width?.coerceIn(1f, fullWidthPx) ?: with(density) { 78.dp.toPx() }
            val iconH = origin?.height?.coerceIn(1f, fullHeightPx) ?: with(density) { 78.dp.toPx() }
            val startCornerPx = with(density) {
                (if (activeOverlay.route is ModuleZoomRoute.EnabledFeatures) 20.dp else 22.dp).toPx()
            }
            val endCornerPx = with(density) { 30.dp.toPx() }
            val isClosing = activeOverlay.isClosing

            val resolvedApp = when (val r = activeOverlay.route) {
                is ModuleZoomRoute.App -> resolvedApps.firstOrNull { it.entry.page == r.page }
                ModuleZoomRoute.EnabledFeatures -> null
            }

            val clipPath = remember { Path() }
            val pageSurfaceColor = tokens.surfacePage

            // Absorb stray taps underneath while overlay is active
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithContent {
                        val pClamped = boundsProgress.value.coerceIn(0f, 1f)
                        val cP = cornerProgress.value.coerceIn(0f, 1f)
                        val curCenterX = lerpFloat(localLeft + iconW / 2f, fullWidthPx / 2f, pClamped)
                        val curTop = lerpFloat(localTop, 0f, pClamped)
                        val curW = lerpFloat(iconW, fullWidthPx, pClamped).coerceAtLeast(1f)
                        val curAspect = lerpFloat(
                            iconH / iconW.coerceAtLeast(1f),
                            fullHeightPx / fullWidthPx.coerceAtLeast(1f),
                            pClamped,
                        ).coerceAtLeast(0.01f)
                        val curH = (curW * curAspect).coerceAtLeast(1f)
                        val curLeft = curCenterX - curW / 2f
                        val proportionalStartCorner = if (resolvedApp != null) {
                            curW * (22f / 78f)
                        } else {
                            startCornerPx
                        }
                        val curCornerPx = lerpFloat(proportionalStartCorner, endCornerPx, cP)
                        val surfaceRevealAlpha = (pClamped / 0.22f).coerceIn(0f, 1f)

                        clipPath.rewind()
                        clipPath.addRoundRect(
                            RoundRect(
                                left = curLeft,
                                top = curTop,
                                right = curLeft + curW,
                                bottom = curTop + curH,
                                radiusX = curCornerPx,
                                radiusY = curCornerPx,
                            ),
                        )
                        clipPath(clipPath) {
                            // Only fill solid page backing during icon-less pill zoom; app icon zoom crossfades via subpage background
                            if (resolvedApp == null && surfaceRevealAlpha > 0.001f) {
                                drawRect(
                                    color = pageSurfaceColor,
                                    topLeft = Offset(curLeft, curTop),
                                    size = Size(curW, curH),
                                    alpha = surfaceRevealAlpha,
                                )
                            }
                            this@drawWithContent.drawContent()
                        }
                    },
            ) {
                // Fullscreen subpage measured ONCE (scales & fades purely on GPU)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val pClamped = boundsProgress.value.coerceIn(0f, 1f)
                            val pageAlpha = if (isClosing) {
                                ((pClamped - 0.30f) / 0.30f).coerceIn(0f, 1f)
                            } else {
                                ((pClamped - 0.20f) / 0.30f).coerceIn(0f, 1f)
                            }
                            val curCenterX = lerpFloat(localLeft + iconW / 2f, fullWidthPx / 2f, pClamped)
                            val curTop = lerpFloat(localTop, 0f, pClamped)
                            val curW = lerpFloat(iconW, fullWidthPx, pClamped).coerceAtLeast(1f)
                            val curLeft = curCenterX - curW / 2f
                            val scaleRatio = curW / fullWidthPx

                            alpha = pageAlpha
                            translationX = curLeft
                            translationY = curTop
                            scaleX = scaleRatio
                            scaleY = scaleRatio
                            transformOrigin = TransformOrigin(0f, 0f)
                        }
                        .background(tokens.surfacePage),
                ) {
                    when (val r = activeOverlay.route) {
                        ModuleZoomRoute.EnabledFeatures -> EnabledFeaturesPage(
                            isLsposedConnected = isLsposedConnected,
                            onBack = ::launchZoomClose,
                        )
                        is ModuleZoomRoute.App -> {
                            val title = resolvedApp?.label ?: ""
                            when (r.page) {
                                ModuleAppPage.SMALL_WINDOWS -> SmallWindowsModulesPage(
                                    title = title,
                                    strings = strings,
                                    isLsposedConnected = isLsposedConnected,
                                    onBack = ::launchZoomClose,
                                )
                                ModuleAppPage.DISPLAY -> DisplayModulesPage(
                                    title = title,
                                    strings = strings,
                                    isLsposedConnected = isLsposedConnected,
                                    onBack = ::launchZoomClose,
                                )
                                ModuleAppPage.VIBRATION -> VibrationModulesPage(
                                    title = title,
                                    strings = strings,
                                    isLsposedConnected = isLsposedConnected,
                                    onBack = ::launchZoomClose,
                                )
                                ModuleAppPage.SYSTEM_UI -> SystemUiModulesPage(
                                    title = title,
                                    strings = strings,
                                    isLsposedConnected = isLsposedConnected,
                                    onBack = ::launchZoomClose,
                                )
                                ModuleAppPage.AOD_LOCKSCREEN -> AodLockscreenModulesPage(
                                    title = title,
                                    strings = strings,
                                    isLsposedConnected = isLsposedConnected,
                                    onBack = ::launchZoomClose,
                                )
                                ModuleAppPage.SETTINGS -> SettingsModulesPage(
                                    title = title,
                                    strings = strings,
                                    isLsposedConnected = isLsposedConnected,
                                    onBack = ::launchZoomClose,
                                )
                                ModuleAppPage.NOTES -> NotesModulesPage(title, strings, isLsposedConnected, ::launchZoomClose)
                                ModuleAppPage.CALCULATOR -> CalculatorModulesPage(title, strings, isLsposedConnected, ::launchZoomClose)
                                ModuleAppPage.BRENO_AI -> BrenoAiModulesPage(title, strings, ::launchZoomClose)
                                ModuleAppPage.GALLERY -> GalleryModulesPage(title, strings, isLsposedConnected, ::launchZoomClose)
                                ModuleAppPage.APP_MARKET -> AppMarketModulesPage(title, strings, isLsposedConnected, ::launchZoomClose)
                                ModuleAppPage.GAME_CENTER -> GameCenterModulesPage(title, strings, isLsposedConnected, ::launchZoomClose)
                                ModuleAppPage.TRANSLATOR -> TranslatorModulesPage(title, strings, isLsposedConnected, ::launchZoomClose)
                                ModuleAppPage.WEATHER -> WeatherModulesPage(title, strings, isLsposedConnected, ::launchZoomClose)
                            }
                        }
                    }
                }

                // Expanding / Collapsing Icon Layer (fixed layout size, scaled & faded strictly on GPU)
                if (resolvedApp != null) {
                    Box(
                        modifier = Modifier
                            .size(
                                width = with(density) { iconW.toDp() },
                                height = with(density) { iconH.toDp() },
                            )
                            .graphicsLayer {
                                val pClamped = boundsProgress.value.coerceIn(0f, 1f)
                                val pageAlpha = if (isClosing) {
                                    ((pClamped - 0.30f) / 0.30f).coerceIn(0f, 1f)
                                } else {
                                    ((pClamped - 0.20f) / 0.30f).coerceIn(0f, 1f)
                                }
                                val iconAlpha = (1f - pageAlpha).coerceIn(0f, 1f)
                                val curCenterX = lerpFloat(localLeft + iconW / 2f, fullWidthPx / 2f, pClamped)
                                val curTop = lerpFloat(localTop, 0f, pClamped)
                                val curW = lerpFloat(iconW, fullWidthPx, pClamped).coerceAtLeast(1f)
                                val curAspect = lerpFloat(
                                    iconH / iconW.coerceAtLeast(1f),
                                    fullHeightPx / fullWidthPx.coerceAtLeast(1f),
                                    pClamped,
                                ).coerceAtLeast(0.01f)
                                val curH = (curW * curAspect).coerceAtLeast(1f)
                                val uniformScale = maxOf(curW / iconW, curH / iconH)

                                alpha = iconAlpha
                                translationX = curCenterX - (iconW * uniformScale) / 2f
                                translationY = curTop + (curH - iconH * uniformScale) / 2f
                                scaleX = uniformScale
                                scaleY = uniformScale
                                transformOrigin = TransformOrigin(0f, 0f)
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (resolvedApp.icon != null) {
                            Image(
                                bitmap = resolvedApp.icon,
                                contentDescription = resolvedApp.label,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(tokens.primary),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = resolvedApp.entry.iconGlyph,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(38.dp),
                                )
                            }
                        }
                    }
                }

                if (isClosing) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {},
                            ),
                    )
                }
            }
        }
    }
}

private fun lerpFloat(start: Float, stop: Float, fraction: Float): Float =
    start + (stop - start) * fraction

@Composable
private fun EnabledFeaturesPage(
    isLsposedConnected: Boolean,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val tokens = ColorOS17Theme.tokens
    val hapticClick = rememberHapticClick()
    val lang = LocalAppLang.current
    val compatReport = remember(context) { DeviceCompatibility.detect(context) }
    val displayCaps = remember(context) { DisplayCapabilitiesDetector.detect(context) }
    val enabledFeatures = remember(context, compatReport, displayCaps) {
        searchableModuleFeatures.filter { spec ->
            DeviceCompatibility.checkFeatureSupport(spec.key, compatReport, displayCaps).supported &&
                LspServiceBridge.getBoolean(context, spec.key, spec.defaultValue)
        }
    }

    ColorOs17ScrollableScaffold(
        title = tr(lang, "Включённые функции", "Enabled Features", "Тоҡандырылған функциялар", "已启用功能"),
        horizontalPadding = 0.dp,
        verticalSpacing = 12.dp,
        bottomContentPadding = 32.dp,
        navigationIcon = {
            ColorOsTopBarButton(
                onClick = { hapticClick(); onBack() },
                modifier = Modifier.padding(start = 8.dp),
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, tint = tokens.textPrimary, modifier = Modifier.size(20.dp))
            }
        },
    ) {
        if (enabledFeatures.isEmpty()) {
            item(key = "no_enabled_features") {
                ColorOS17GroupedCard(
                    cornerRadius = 24.dp,
                    modifier = Modifier.padding(horizontal = 16.dp),
                ) {
                    Text(
                        text = tr(lang, "Пока нет включённых функций", "No features enabled yet", "Әлегә тоҡандырылған функциялар юҡ", "暂未启用任何功能"),
                        color = tokens.textSummary,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(20.dp),
                    )
                }
            }
        } else {
            item(key = "enabled_features_group") {
                SettingsSection(
                    title = tr(lang, "Активно: ${enabledFeatures.size}", "Active: ${enabledFeatures.size}", "Әүҙем: ${enabledFeatures.size}", "已激活：${enabledFeatures.size}"),
                )
                SettingsGroup {
                    enabledFeatures.forEachIndexed { idx, spec ->
                        if (idx > 0) SettingsDivider()
                        ModuleSwitchItem(
                            key = spec.key,
                            titleRu = spec.titleRu,
                            titleEn = spec.titleEn,
                            summaryRu = spec.categoryRu,
                            summaryEn = spec.categoryEn,
                            enabled = isLsposedConnected,
                            defaultValue = spec.defaultValue,
                            titleBa = spec.titleBa,
                            titleZh = spec.titleZh,
                            summaryBa = spec.categoryBa,
                            summaryZh = spec.categoryZh,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ModulesLauncherGridPage(
    strings: AppStrings,
    apps: List<ResolvedModuleApp>,
    compatReport: com.oneplus.newcolorxpsc.system.DeviceCapabilityReport,
    displayCaps: com.oneplus.newcolorxpsc.system.DisplayCapabilities,
    hiddenPage: ModuleAppPage?,
    auroraActive: Boolean,
    isLsposedConnected: Boolean,
    onOpenLsposed: () -> Unit,
    onIconPositioned: (ModuleAppPage, LayoutCoordinates) -> Unit,
    onOpenEnabledFeatures: (LayoutCoordinates?) -> Unit,
    onRestartSystemUi: () -> Unit,
    onOpenApp: (ModuleAppPage, LayoutCoordinates?) -> Unit,
) {
    val context = LocalContext.current
    val tokens = ColorOS17Theme.tokens
    val hapticClick = rememberHapticClick()
    val density = LocalDensity.current
    val isTablet = LocalConfiguration.current.smallestScreenWidthDp >= 600
    val isDark = tokens.surfacePage.luminance() < 0.5f
    val lang = LocalAppLang.current
    var searchQuery by remember { mutableStateOf("") }
    var enabledBtnCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

    val pageSupportMap = remember(compatReport, displayCaps, apps) {
        apps.associate { app ->
            app.entry.page to DeviceCompatibility.checkPageSupport(
                app.entry.page.name,
                compatReport,
                displayCaps,
            )
        }
    }
    val featureSupportMap = remember(compatReport, displayCaps) {
        searchableModuleFeatures.associate { spec ->
            spec.key to DeviceCompatibility.checkFeatureSupport(spec.key, compatReport, displayCaps)
        }
    }

    val searchBarHeightPx = with(density) { 48.dp.toPx() }
    var searchCollapsePx by remember { mutableFloatStateOf(0f) }
    val searchSnapScope = rememberCoroutineScope()
    var searchSnapJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    val searchScrollConnection = remember(searchBarHeightPx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (searchQuery.isNotBlank()) {
                    searchSnapJob?.cancel()
                    searchCollapsePx = 0f
                    return Offset.Zero
                }
                val dy = available.y
                if (dy < 0f && searchCollapsePx < searchBarHeightPx) {
                    searchSnapJob?.cancel()
                    val prev = searchCollapsePx
                    searchCollapsePx = (prev - dy).coerceIn(0f, searchBarHeightPx)
                    return Offset(0f, -(searchCollapsePx - prev))
                }
                if (dy > 0f && searchCollapsePx > 0f) {
                    searchSnapJob?.cancel()
                    val prev = searchCollapsePx
                    searchCollapsePx = (prev - dy).coerceIn(0f, searchBarHeightPx)
                    return Offset(0f, -(searchCollapsePx - prev))
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (searchQuery.isNotBlank()) return Velocity.Zero
                val current = searchCollapsePx
                if (current > 0f && current < searchBarHeightPx) {
                    val target = when {
                        available.y < -350f -> searchBarHeightPx
                        available.y > 350f -> 0f
                        current >= searchBarHeightPx * 0.35f -> searchBarHeightPx
                        else -> 0f
                    }
                    searchSnapJob?.cancel()
                    searchSnapJob = searchSnapScope.launch {
                        Animatable(current).animateTo(
                            targetValue = target,
                            animationSpec = spring(dampingRatio = 0.9f, stiffness = 460f),
                        ) {
                            searchCollapsePx = value
                        }
                    }
                }
                return Velocity.Zero
            }
        }
    }

    val matchingFeatures = remember(searchQuery, lang) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) {
            emptyList()
        } else {
            searchableModuleFeatures.filter {
                it.titleRu.lowercase().contains(q) ||
                    it.titleEn.lowercase().contains(q) ||
                    it.titleBa.lowercase().contains(q) ||
                    it.titleZh.lowercase().contains(q) ||
                    it.categoryRu.lowercase().contains(q) ||
                    it.categoryEn.lowercase().contains(q) ||
                    it.categoryBa.lowercase().contains(q) ||
                    it.categoryZh.lowercase().contains(q)
            }
        }
    }

    val legacyWhitePalette = compatReport.isLegacyOrLowEnd && !isDark
    val surfaceBg = when {
        legacyWhitePalette -> Color.White
        compatReport.isLegacyOrLowEnd -> tokens.surfacePage
        else -> Color.Transparent
    }
    val rootContainerBg = if (compatReport.isLegacyOrLowEnd) surfaceBg else tokens.surfacePage

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(rootContainerBg)
            .nestedScroll(searchScrollConnection),
    ) {
        if (!compatReport.isLegacyOrLowEnd) {
            FeatureAuroraBackground(
                darkTheme = isDark,
                baseColor = tokens.surfacePage,
                active = auroraActive,
                modifier = Modifier.fillMaxSize(),
            )
        }
        ColorOs17ScrollableScaffold(
            title = strings.navModules,
            horizontalPadding = 0.dp,
            verticalSpacing = 12.dp,
            maxContentWidth = if (isTablet) 840.dp else 760.dp,
            containerColor = surfaceBg,
            actions = {
                ColorOsTopBarButton(
                    onClick = {
                        hapticClick()
                        onOpenEnabledFeatures(enabledBtnCoords)
                    },
                    modifier = Modifier.onGloballyPositioned { enabledBtnCoords = it },
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Checklist,
                        contentDescription = tr(lang, "Включённые функции", "Enabled features", "Тоҡандырылған функциялар", "已启用功能"),
                        tint = tokens.textPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                ColorOsTopBarButton(
                    onClick = {
                        hapticClick()
                        onRestartSystemUi()
                    },
                    modifier = Modifier.padding(end = 8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = strings.settingRestartSystemUi,
                        tint = tokens.textPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            },
        ) {
            item(key = "modules_search_bar") {
                val collapseFraction = if (searchQuery.isNotBlank()) {
                    0f
                } else {
                    (searchCollapsePx / searchBarHeightPx).coerceIn(0f, 1f)
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clipToBounds()
                        .layout { measurable, constraints ->
                            val placeable = measurable.measure(constraints)
                            val visibleHeight = (placeable.height * (1f - collapseFraction)).toInt().coerceAtLeast(0)
                            layout(placeable.width, visibleHeight) {
                                placeable.placeRelative(0, -(placeable.height - visibleHeight))
                            }
                        }
                        .graphicsLayer {
                            alpha = (1f - collapseFraction * 1.25f).coerceIn(0f, 1f)
                        },
                ) {
                    ColorOs17SearchBar(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        placeholder = tr(lang, "Поиск функций", "Search features", "Функцияларҙы эҙләү", "搜索功能"),
                        cancelText = tr(lang, "Отмена", "Cancel", "Баш тартыу", "取消"),
                        modifier = Modifier.padding(
                            horizontal = if (isTablet) 32.dp else 16.dp,
                            vertical = 4.dp,
                        ),
                    )
                }
            }

            if (searchQuery.isNotBlank()) {
                item(key = "modules_search_results") {
                    AnimatedContent(
                        targetState = matchingFeatures,
                        transitionSpec = {
                            fadeIn(tween(180, easing = ColorOsFastOutSlowIn)) togetherWith
                                fadeOut(tween(140, easing = ColorOsFastOutSlowIn))
                        },
                        label = "searchResultsFade",
                    ) { results ->
                        if (results.isEmpty()) {
                            ColorOS17GroupedCard(
                                cornerRadius = 24.dp,
                                modifier = Modifier.padding(horizontal = 16.dp),
                            ) {
                                Text(
                                    text = tr(lang, "Ничего не найдено", "No matching features", "Бер ниндәй функция табылманы", "未找到匹配功能"),
                                    color = tokens.textSummary,
                                    fontSize = 14.sp,
                                    modifier = Modifier.padding(20.dp),
                                )
                            }
                        } else {
                            Column {
                                SettingsSection(
                                    title = tr(lang, "Найдено функций: ${results.size}", "Results: ${results.size}", "Табылған функциялар: ${results.size}", "找到功能：${results.size}"),
                                )
                                SettingsGroup {
                                    results.forEachIndexed { idx, spec ->
                                        if (idx > 0) SettingsDivider()
                                        val featureCompat = featureSupportMap[spec.key]
                                            ?: DeviceCompatibility.checkFeatureSupport(spec.key, compatReport, displayCaps)
                                        val catRu = if (featureCompat.supported) spec.categoryRu else "${spec.categoryRu} · ${featureCompat.reasonRu}"
                                        val catEn = if (featureCompat.supported) spec.categoryEn else "${spec.categoryEn} · ${featureCompat.reasonEn}"
                                        val catBa = if (featureCompat.supported) spec.categoryBa else "${spec.categoryBa} · ${featureCompat.reasonBa}"
                                        val catZh = if (featureCompat.supported) spec.categoryZh else "${spec.categoryZh} · ${featureCompat.reasonZh}"
                                        ModuleSwitchItem(
                                            key = spec.key,
                                            titleRu = spec.titleRu,
                                            titleEn = spec.titleEn,
                                            summaryRu = catRu,
                                            summaryEn = catEn,
                                            enabled = isLsposedConnected && featureCompat.supported,
                                            defaultValue = spec.defaultValue && featureCompat.supported,
                                            titleBa = spec.titleBa,
                                            titleZh = spec.titleZh,
                                            summaryBa = catBa,
                                            summaryZh = catZh,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                return@ColorOs17ScrollableScaffold
            }

            if (!isLsposedConnected) {
                item(key = "modules_locked_banner") {
                    ColorOS17GroupedCard(
                        cornerRadius = 24.dp,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 18.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(Color(0xFFE53935).copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = null,
                                        tint = Color(0xFFE53935),
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = strings.modulesLockedTitle,
                                        color = tokens.textPrimary,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = strings.modulesLockedSummary,
                                        color = tokens.textSummary,
                                        fontSize = 12.sp,
                                        lineHeight = 16.sp,
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 42.dp)
                                    .clip(CircleShape)
                                    .background(tokens.primary)
                                    .clickable {
                                        hapticClick()
                                        onOpenLsposed()
                                    }
                                    .padding(horizontal = 14.dp, vertical = 9.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = strings.modulesOpenLsposed,
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 2,
                                    textAlign = TextAlign.Center,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            item(key = "modules_launcher_grid") {
                val gridPadding = if (isTablet) 32.dp else 16.dp
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = gridPadding, vertical = 4.dp)
                        .alpha(if (isLsposedConnected) 1f else 0.45f),
                ) {
                    val targetCellDp = if (isTablet) 112.dp else 90.dp
                    val minCols = when {
                        maxWidth < 300.dp -> 2
                        isTablet -> 4
                        else -> 3
                    }
                    val maxCols = if (isTablet) 7 else 4
                    val columnCount = (maxWidth / targetCellDp).toInt().coerceIn(minCols, maxCols)
                    val rows = remember(apps, columnCount) { apps.chunked(columnCount) }
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        rows.forEach { rowApps ->
                            Row(modifier = Modifier.fillMaxWidth()) {
                                rowApps.forEach { app ->
                                    val supportStatus = pageSupportMap[app.entry.page]
                                        ?: ModuleSupportStatus(true)
                                    ModuleLauncherItem(
                                        app = app,
                                        enabled = isLsposedConnected && supportStatus.supported,
                                        supportStatus = supportStatus,
                                        lang = lang,
                                        isHiddenForZoom = hiddenPage == app.entry.page,
                                        onIconPositioned = { coords ->
                                            onIconPositioned(app.entry.page, coords)
                                        },
                                        onClick = { coords ->
                                            hapticClick()
                                            if (!supportStatus.supported) {
                                                val msg = supportStatus.reason(lang)
                                                if (msg.isNotBlank()) {
                                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                                }
                                            } else {
                                                onOpenApp(app.entry.page, coords)
                                            }
                                        },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                repeat(columnCount - rowApps.size) {
                                    Spacer(modifier = Modifier.weight(1f))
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
private fun ModuleLauncherItem(
    app: ResolvedModuleApp,
    enabled: Boolean,
    supportStatus: ModuleSupportStatus,
    lang: ResolvedLang,
    isHiddenForZoom: Boolean,
    onIconPositioned: (LayoutCoordinates) -> Unit,
    onClick: (LayoutCoordinates?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = ColorOS17Theme.tokens
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    var iconCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

    // 0.85f press curve aligned with ColorOS 17 tile motion
    val pressScale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.85f else 1f,
        animationSpec = tween(durationMillis = 200, easing = ColorOsFastOutSlowIn),
        label = "moduleTilePressScale",
    )

    val tileAlpha = when {
        isHiddenForZoom -> 0f
        !supportStatus.supported -> 0.40f
        else -> 1f
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .defaultMinSize(minHeight = 132.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = isHiddenForZoom.not(),
                onClick = { onClick(iconCoords) },
            )
            .padding(horizontal = 4.dp, vertical = 4.dp),
    ) {
        Box(
            modifier = Modifier.size(86.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(78.dp)
                    .onGloballyPositioned { coords ->
                        iconCoords = coords
                        onIconPositioned(coords)
                    },
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = pressScale
                            scaleY = pressScale
                            alpha = tileAlpha
                        }
                        .clip(ModuleTileIconShape),
                    contentAlignment = Alignment.Center,
                ) {
                if (app.icon != null) {
                    Image(
                        bitmap = app.icon,
                        contentDescription = app.label,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(tokens.primary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = app.entry.iconGlyph,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(38.dp),
                        )
                    }
                }
                }
            }
            val effectiveBadge = when {
                !supportStatus.supported -> tr(lang, "Откл.", "N/A", "Ябыҡ", "不可用")
                !app.entry.badge.isNullOrBlank() -> app.entry.badge
                else -> null
            }
            if (!effectiveBadge.isNullOrBlank()) {
                val badgeBg = if (!supportStatus.supported) {
                    Color(0xFF5A6270)
                } else {
                    Color(0xFFFF9800)
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .graphicsLayer { alpha = if (isHiddenForZoom) 0f else 1f }
                        .clip(CircleShape)
                        .background(badgeBg)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = effectiveBadge,
                        color = Color.White,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            }
        }
        Text(
            text = app.label,
            color = tokens.textPrimary.copy(alpha = if (supportStatus.supported) 1f else 0.55f),
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
        )
    }
}

@Composable
private fun SmallWindowsModulesPage(
    title: String,
    strings: AppStrings,
    isLsposedConnected: Boolean,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val tokens = ColorOS17Theme.tokens
    val hapticClick = rememberHapticClick()
    var unlimitedWindows by remember {
        mutableStateOf(
            LspServiceBridge.getBoolean(
                context,
                LspPrefs.KEY_UNLIMITED_SMALL_WINDOWS,
                LspPrefs.DEFAULT_UNLIMITED_SMALL_WINDOWS,
            ),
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
        item(key = "small_windows_section") {
            SettingsSection(title = strings.modulesSectionSmallWindows)
            SettingsGroup {
                SettingsSwitchPreference(
                    title = strings.moduleUnlimitedWindowsTitle,
                    summary = strings.moduleUnlimitedWindowsSummary,
                    checked = unlimitedWindows,
                    enabled = isLsposedConnected,
                    onCheckedChange = { enabled ->
                        unlimitedWindows = enabled
                        LspServiceBridge.setBoolean(LspPrefs.KEY_UNLIMITED_SMALL_WINDOWS, enabled)
                    },
                )
            }
        }
    }
}
