package com.oneplus.newcolorxpsc.system

import android.app.Activity
import android.app.ActivityManager
import android.content.Context
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import com.oneplus.newcolorxpsc.lsp.LspPrefs
import com.oneplus.newcolorxpsc.ui.ResolvedLang
import com.oneplus.newcolorxpsc.ui.tr

/**
 * Compatibility evaluation for ColorOS / Oplus / AOSP & third-party Android devices.
 * ColorOS-specific OEM features are gated gracefully when absent, while universal Android
 * capabilities (Display, Vibration, SystemUI AOSP hooks, Settings festive overlays) remain active.
 */
data class ModuleSupportStatus(
    val supported: Boolean,
    val reasonRu: String = "",
    val reasonEn: String = "",
    val reasonBa: String = reasonEn,
    val reasonZh: String = reasonEn,
) {
    fun reason(lang: ResolvedLang): String = tr(lang, reasonRu, reasonEn, reasonBa, reasonZh)
}

data class DeviceCapabilityReport(
    val isOplusFamily: Boolean,
    val isOnePlus: Boolean,
    val colorOsMajor: Int,
    val oplusRomLabel: String,
    val brandLabel: String,
    val isPhoneFormFactor: Boolean,
    val hasFreeformFeature: Boolean,
    val hasAodSupport: Boolean,
    val hasPanoramicAodSupport: Boolean,
    val hasUdfps: Boolean,
    val hasCurvedOrEdgeDisplay: Boolean,
    val hasVibrator: Boolean,
    val hasAmplitudeControl: Boolean,
    val hasOplusHaptics: Boolean,
    val hasBrenoAi: Boolean,
    val isLegacyOrLowEnd: Boolean,
    val installedPackageGroups: Map<String, Boolean>,
)

data class RecommendedScopeApp(
    val packageName: String,
    val titleRu: String,
    val titleEn: String,
    val titleBa: String,
    val titleZh: String,
    val roleRu: String,
    val roleEn: String,
    val roleBa: String,
    val roleZh: String,
    val required: Boolean,
    val installed: Boolean,
) {
    fun title(lang: ResolvedLang): String = tr(lang, titleRu, titleEn, titleBa, titleZh)
    fun role(lang: ResolvedLang): String = tr(lang, roleRu, roleEn, roleBa, roleZh)
}

object DeviceCompatibility {
    const val GROUP_SMALL_WINDOWS = "small_windows"
    const val GROUP_AOD = "aod"
    const val GROUP_SETTINGS = "settings"
    const val GROUP_NOTES = "notes"
    const val GROUP_CALCULATOR = "calculator"
    const val GROUP_BRENO = "breno"
    const val GROUP_GALLERY = "gallery"
    const val GROUP_APP_MARKET = "market"
    const val GROUP_GAME_CENTER = "games"
    const val GROUP_TRANSLATOR = "translator"
    const val GROUP_WEATHER = "weather"

    private val PACKAGE_CANDIDATES: Map<String, List<String>> = mapOf(
        GROUP_AOD to listOf("com.oplus.aod", "com.oplus.keyguard.clock.base"),
        GROUP_SETTINGS to listOf("com.android.settings"),
        GROUP_NOTES to listOf("com.coloros.note", "com.oneplus.note", "com.oplus.note"),
        GROUP_CALCULATOR to listOf("com.coloros.calculator", "com.oneplus.calculator", "com.oplus.calculator"),
        GROUP_BRENO to listOf(
            "com.heytap.speechassist",
            "com.oplus.aiwidgets",
            "com.oplus.ovoicemanager",
            "com.oplus.aiunit",
        ),
        GROUP_GALLERY to listOf("com.coloros.gallery3d", "com.oneplus.gallery", "com.oplus.gallery"),
        GROUP_APP_MARKET to listOf("com.heytap.market", "com.oplus.market"),
        GROUP_GAME_CENTER to listOf("com.nearme.gamecenter", "com.oplus.games", "com.coloros.gamespace"),
        GROUP_TRANSLATOR to listOf("com.coloros.translate", "com.oplus.translate"),
        GROUP_WEATHER to listOf("com.coloros.weather.service", "com.coloros.weather2", "net.oneplus.weather"),
    )

    @Volatile
    private var cachedReport: DeviceCapabilityReport? = null

    fun detect(context: Context, forceRefresh: Boolean = false): DeviceCapabilityReport {
        if (!forceRefresh) {
            cachedReport?.let { return it }
        }
        val appCtx = context.applicationContext
        val pm = appCtx.packageManager

        val oplusRomRaw = readFirstProp(
            "ro.build.version.oplusrom",
            "ro.build.version.oplusrom.display",
            "ro.build.version.oplusrom.confidential",
            "ro.oplus.version.oplusrom",
            "ro.build.version.opporom",
            "ro.build.version.realmecustom",
        )
        val brandOplusProp = RootAndLspHelper.getSystemProperty("persist.sys.brand.oplus", "")
        val marketProp = readFirstProp("ro.vendor.oplus.market.name", "ro.oplus.market.name")
        val brandLower = "${Build.BRAND} ${Build.MANUFACTURER} ${Build.PRODUCT}".lowercase()
        val isOnePlus = "oneplus" in brandLower ||
            pm.hasSystemFeature("oplus.software.support_gp.brand_oneplus")
        val installedGroups = PACKAGE_CANDIDATES.mapValues { (_, pkgs) ->
            hasAnyInstalledPackage(pm, pkgs)
        }
        val isOplusFamily = oplusRomRaw.isNotBlank() ||
            brandOplusProp == "true" ||
            marketProp.isNotBlank() ||
            isOnePlus ||
            "oppo" in brandLower ||
            "realme" in brandLower ||
            pm.hasSystemFeature("com.oplus.software.oplus_rom") ||
            pm.hasSystemFeature("oplus.software.support_gp.brand_oppo") ||
            pm.hasSystemFeature("oplus.software.support_gp.brand_realme") ||
            installedGroups[GROUP_AOD] == true ||
            installedGroups[GROUP_GALLERY] == true

        val majorVersion = Regex("(\\d+)").find(oplusRomRaw)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
        val smallestWidthDp = appCtx.resources.configuration.smallestScreenWidthDp
        val isPhone = smallestWidthDp in 1..599

        val hasFreeform = pm.hasSystemFeature(PackageManager.FEATURE_FREEFORM_WINDOW_MANAGEMENT) || isOplusFamily

        // AOD availability: dedicated package OR AOSP config_dozeAlwaysOnDisplayAvailable OR secure setting present
        val hasDozeConfig = runCatching {
            val id = appCtx.resources.getIdentifier("config_dozeAlwaysOnDisplayAvailable", "bool", "android")
            id != 0 && appCtx.resources.getBoolean(id)
        }.getOrDefault(false)
        val hasDozeSetting = runCatching {
            Settings.Secure.getString(appCtx.contentResolver, "doze_always_on") != null
        }.getOrDefault(false)
        val hasAod = (installedGroups[GROUP_AOD] == true) || hasDozeConfig || hasDozeSetting

        val panoramicProp = RootAndLspHelper.getSystemProperty("ro.oplus.aod.panoramic", "")
            .ifBlank { RootAndLspHelper.getSystemProperty("oost.aod_panoramic_support", "") }
        val hasPanoramic = hasAod && isOplusFamily && (majorVersion == 0 || majorVersion >= 15 || panoramicProp == "1")

        // UDFPS detection (optical / ultrasonic under-display fingerprint vs side-mounted or none)
        val sideFpProp = RootAndLspHelper.getSystemProperty("persist.vendor.side.fp.near.feature.support", "")
        val opticalFpProp = RootAndLspHelper.getSystemProperty("persist.vendor.fingerprint.optical.support", "")
        val sensorTypeProp = RootAndLspHelper.getSystemProperty("persist.vendor.fingerprint.sensor_type", "").lowercase()
        val hasFpHardware = pm.hasSystemFeature(PackageManager.FEATURE_FINGERPRINT)
        val hasUdfps = hasFpHardware && (
            pm.hasSystemFeature("oppo.hardware.fingerprint.optical.support") ||
                pm.hasSystemFeature("com.oplus.software.fp.ultrasonic_support") ||
                opticalFpProp == "1" ||
                "optical" in sensorTypeProp ||
                "ultrasonic" in sensorTypeProp ||
                (isOplusFamily && sideFpProp != "1")
            )

        val hasCurved = pm.hasSystemFeature("oppo.common.support.curved.display") ||
            pm.hasSystemFeature("oplus.software.aod_edge_light_support") ||
            hasAod

        val vibCaps = VibrationCapabilitiesDetector.detect(appCtx)
        val hasOplusHaptics = vibCaps.hasVibrator && (
            isOplusFamily ||
                runCatching {
                    Settings.System.getString(appCtx.contentResolver, "oplus_haptic_feedback_intensity") != null
                }.getOrDefault(false)
            )

        val isLegacyOrLowEnd = detectLegacyOrLowEnd(appCtx, majorVersion)

        val report = DeviceCapabilityReport(
            isOplusFamily = isOplusFamily,
            isOnePlus = isOnePlus,
            colorOsMajor = majorVersion,
            oplusRomLabel = oplusRomRaw.ifBlank { if (isOplusFamily) "ColorOS" else "Android" },
            brandLabel = Build.MANUFACTURER.ifBlank { Build.BRAND },
            isPhoneFormFactor = isPhone,
            hasFreeformFeature = hasFreeform,
            hasAodSupport = hasAod,
            hasPanoramicAodSupport = hasPanoramic,
            hasUdfps = hasUdfps,
            hasCurvedOrEdgeDisplay = hasCurved,
            hasVibrator = vibCaps.hasVibrator,
            hasAmplitudeControl = vibCaps.hasAmplitudeControl,
            hasOplusHaptics = hasOplusHaptics,
            hasBrenoAi = installedGroups[GROUP_BRENO] == true,
            isLegacyOrLowEnd = isLegacyOrLowEnd,
            installedPackageGroups = installedGroups,
        )
        cachedReport = report
        return report
    }

    fun isTablet(context: Context): Boolean =
        context.resources.configuration.smallestScreenWidthDp >= 600

    /**
     * Enforces portrait-only orientation on phones (per user policy) while allowing free
     * rotation including landscape on tablets (`smallestScreenWidthDp >= 600`).
     */
    fun applyResponsiveOrientation(activity: Activity) {
        activity.requestedOrientation = if (isTablet(activity)) {
            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        } else {
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
    }

    /**
     * Fast synchronous legacy/low-end device check without PackageManager IPC loops
     * so first frame can disable aurora/blur cleanly with zero visual flash.
     */
    fun isLegacyOrLowEndFast(context: Context): Boolean {
        cachedReport?.let { return it.isLegacyOrLowEnd }
        val oplusRomRaw = readFirstProp(
            "ro.build.version.oplusrom",
            "ro.build.version.oplusrom.display",
            "ro.build.version.opporom",
            "ro.build.version.realmecustom",
        )
        val majorVersion = Regex("(\\d+)").find(oplusRomRaw)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
        return detectLegacyOrLowEnd(context.applicationContext, majorVersion)
    }

    private fun readFirstProp(vararg keys: String): String {
        for (key in keys) {
            val v = RootAndLspHelper.getSystemProperty(key, "")
            if (v.isNotBlank()) return v
        }
        return ""
    }

    private fun detectLegacyOrLowEnd(context: Context, colorOsMajor: Int): Boolean {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val isLowRam = am?.isLowRamDevice == true
        val totalMemBytes = runCatching {
            val info = ActivityManager.MemoryInfo()
            am?.getMemoryInfo(info)
            info.totalMem
        }.getOrDefault(0L)
        val lowTotalRam = totalMemBytes in 1L..4_500_000_000L
        val fewCores = Runtime.getRuntime().availableProcessors() <= 4
        val oldColorOs = colorOsMajor in 1..12
        val oldAndroid = Build.VERSION.SDK_INT < Build.VERSION_CODES.S
        return isLowRam || lowTotalRam || fewCores || oldColorOs || oldAndroid
    }

    private data class ScopeSpec(
        val candidates: List<String>,
        val titleRu: String,
        val titleEn: String,
        val titleBa: String,
        val titleZh: String,
        val roleRu: String,
        val roleEn: String,
        val roleBa: String,
        val roleZh: String,
        val required: Boolean,
    )

    fun getRecommendedScopeApps(context: Context): List<RecommendedScopeApp> {
        val pm = context.applicationContext.packageManager
        val specs = listOf(
            ScopeSpec(
                candidates = listOf("system"),
                titleRu = "Система Android",
                titleEn = "Android System",
                titleBa = "Android системаһы",
                titleZh = "Android 系统",
                roleRu = "Окна, FLAG_SECURE и вибромотор",
                roleEn = "Freeform windows, FLAG_SECURE & haptics",
                roleBa = "Тәҙрәләр, FLAG_SECURE һәм вибрация",
                roleZh = "自由浮窗、截图解除与马达控制",
                required = true,
            ),
            ScopeSpec(
                candidates = listOf("com.android.systemui"),
                titleRu = "SystemUI (интерфейс и AOD)",
                titleEn = "System UI & AOD",
                titleBa = "SystemUI (интерфейс һәм AOD)",
                titleZh = "系统界面与息屏 (SystemUI)",
                roleRu = "Статус-бар, AOD, экран блокировки, Fluid Cloud",
                roleEn = "Status bar, AOD media, lockscreen & Fluid Cloud",
                roleBa = "Статус-бар, AOD, блок экраны, Fluid Cloud",
                roleZh = "状态栏、息屏显示、锁屏与流体云",
                required = true,
            ),
            ScopeSpec(
                candidates = listOf("com.android.settings"),
                titleRu = "Настройки",
                titleEn = "Settings",
                titleBa = "Көйләүҙәр",
                titleZh = "系统设置",
                roleRu = "Карточка ColorOS 17, память, снег и гирлянды",
                roleEn = "ColorOS 17 About card, storage pie & festive effects",
                roleBa = "ColorOS 17 карточкаһы, хәтер, ҡар һәм гирляндалар",
                roleZh = "关于本机卡片、存储图表与氛围特效",
                required = true,
            ),
            ScopeSpec(
                candidates = PACKAGE_CANDIDATES[GROUP_CALCULATOR].orEmpty(),
                titleRu = "Калькулятор",
                titleEn = "Calculator",
                titleBa = "Калькулятор",
                titleZh = "计算器",
                roleRu = "Пасхалка «1+» и OLED #000000",
                roleEn = "1+ Never Settle Easter Egg & OLED black",
                roleBa = "«1+» пасхалкаһы һәм OLED #000000",
                roleZh = "1+ 彩蛋与纯黑 OLED",
                required = false,
            ),
            ScopeSpec(
                candidates = PACKAGE_CANDIDATES[GROUP_GALLERY].orEmpty(),
                titleRu = "Галерея",
                titleEn = "Gallery",
                titleBa = "Галерея",
                titleZh = "相册",
                roleRu = "ProXDR/HDR без вспышки и Корзина 15 фото",
                roleEn = "ProXDR/HDR control & 15-photo Deleted Vault",
                roleBa = "ProXDR/HDR контроле һәм 15 фото кәрзине",
                roleZh = "ProXDR/HDR 亮度限制与最近删除保险箱",
                required = false,
            ),
            ScopeSpec(
                candidates = PACKAGE_CANDIDATES[GROUP_NOTES].orEmpty(),
                titleRu = "Заметки",
                titleEn = "Notes",
                titleBa = "Яҙмалар",
                titleZh = "便签",
                roleRu = "Чистый OLED-фон и скрытие Breeno",
                roleEn = "OLED black theme & Breeno banner removal",
                roleBa = "Таҙа OLED-фон һәм Breeno баннерҙарын йәшереү",
                roleZh = "纯黑 OLED 主题与 Breeno 横幅隐藏",
                required = false,
            ),
            ScopeSpec(
                candidates = PACKAGE_CANDIDATES[GROUP_APP_MARKET].orEmpty(),
                titleRu = "App Market",
                titleEn = "App Market",
                titleBa = "App Market",
                titleZh = "软件商店",
                roleRu = "Удаление рекламы и сплеш-экрана",
                roleEn = "Disable ads & splash screen",
                roleBa = "Реклама һәм сплеш-экранды һүндереү",
                roleZh = "拦截应用商店广告与开屏页",
                required = false,
            ),
            ScopeSpec(
                candidates = PACKAGE_CANDIDATES[GROUP_GAME_CENTER].orEmpty(),
                titleRu = "Игры / Game Center",
                titleEn = "Games / Game Center",
                titleBa = "Уйындар / Game Center",
                titleZh = "游戏中心",
                roleRu = "Блокировка всей игровой рекламы",
                roleEn = "Disable all Game Center & Games ads",
                roleBa = "Уйындарҙағы бөтә рекламаны һүндереү",
                roleZh = "移除游戏中心与游戏空间全部广告",
                required = false,
            ),
            ScopeSpec(
                candidates = PACKAGE_CANDIDATES[GROUP_WEATHER].orEmpty(),
                titleRu = "Погода",
                titleEn = "Weather",
                titleBa = "Һауа торошо",
                titleZh = "天气",
                roleRu = "Удаление рекламы, новостей и советов",
                roleEn = "Disable weather ads, news & tips",
                roleBa = "Реклама, яңылыҡтар һәм кәңәштәрҙе алыу",
                roleZh = "移除天气广告、新闻流与提示卡片",
                required = false,
            ),
            ScopeSpec(
                candidates = PACKAGE_CANDIDATES[GROUP_TRANSLATOR].orEmpty(),
                titleRu = "Переводчик",
                titleEn = "Translate",
                titleBa = "Тәржемәсе",
                titleZh = "翻译",
                roleRu = "Снятие лимита символов при переводе",
                roleEn = "Remove translation text character limit",
                roleBa = "Тәржемә хәрефтәре сикләүен алыу",
                roleZh = "解除翻译字数长度限制",
                required = false,
            ),
        )

        val result = mutableListOf<RecommendedScopeApp>()
        for (spec in specs) {
            if (spec.candidates.contains("system")) {
                result += RecommendedScopeApp(
                    packageName = "system",
                    titleRu = spec.titleRu,
                    titleEn = spec.titleEn,
                    titleBa = spec.titleBa,
                    titleZh = spec.titleZh,
                    roleRu = spec.roleRu,
                    roleEn = spec.roleEn,
                    roleBa = spec.roleBa,
                    roleZh = spec.roleZh,
                    required = spec.required,
                    installed = true,
                )
                continue
            }

            val installedPkgs = spec.candidates.filter { pkg -> isPackageInstalled(pm, pkg) }
            if (installedPkgs.isEmpty()) {
                if (spec.required) {
                    result += RecommendedScopeApp(
                        packageName = spec.candidates.firstOrNull().orEmpty(),
                        titleRu = spec.titleRu,
                        titleEn = spec.titleEn,
                        titleBa = spec.titleBa,
                        titleZh = spec.titleZh,
                        roleRu = spec.roleRu,
                        roleEn = spec.roleEn,
                        roleBa = spec.roleBa,
                        roleZh = spec.roleZh,
                        required = true,
                        installed = false,
                    )
                }
            } else {
                for (pkg in installedPkgs) {
                    result += RecommendedScopeApp(
                        packageName = pkg,
                        titleRu = spec.titleRu,
                        titleEn = spec.titleEn,
                        titleBa = spec.titleBa,
                        titleZh = spec.titleZh,
                        roleRu = spec.roleRu,
                        roleEn = spec.roleEn,
                        roleBa = spec.roleBa,
                        roleZh = spec.roleZh,
                        required = spec.required,
                        installed = true,
                    )
                }
            }
        }
        return result
    }

    private fun isPackageInstalled(pm: PackageManager, pkg: String): Boolean =
        try {
            pm.getApplicationInfo(pkg, 0)
            true
        } catch (_: Throwable) {
            false
        }

    private fun firstInstalledPackage(pm: PackageManager, candidates: List<String>): String? =
        candidates.firstOrNull { pkg ->
            try {
                pm.getApplicationInfo(pkg, 0)
                true
            } catch (_: Throwable) {
                false
            }
        }

    private fun hasAnyInstalledPackage(pm: PackageManager, candidates: List<String>): Boolean =
        firstInstalledPackage(pm, candidates) != null

    fun checkPageSupport(
        pageKey: String,
        report: DeviceCapabilityReport,
        displayCaps: DisplayCapabilities? = null,
    ): ModuleSupportStatus {
        return when (pageKey) {
            "SMALL_WINDOWS" -> when {
                !report.isOplusFamily -> ModuleSupportStatus(
                    supported = false,
                    reasonRu = "Требуется ColorOS / OxygenOS / Realme UI",
                    reasonEn = "Requires ColorOS / OxygenOS / Realme UI",
                    reasonBa = "ColorOS / OxygenOS / Realme UI кәрәк",
                    reasonZh = "需要 ColorOS / OxygenOS / Realme UI",
                )
                !report.isPhoneFormFactor -> ModuleSupportStatus(
                    supported = false,
                    reasonRu = "На планшетах лимит плавающих окон уже увеличен системой",
                    reasonEn = "Small window bypass is phone-specific",
                    reasonBa = "Планшеттарҙа тәҙрә сикләүе система тарафынан киңәйтелгән",
                    reasonZh = "平板设备系统已放宽浮窗数量限制",
                )
                else -> ModuleSupportStatus(true)
            }
            "DISPLAY" -> ModuleSupportStatus(true)
            "VIBRATION" -> when {
                !report.hasVibrator -> ModuleSupportStatus(
                    supported = false,
                    reasonRu = "На устройстве отсутствует вибромотор",
                    reasonEn = "No vibrator hardware detected",
                    reasonBa = "Ҡоролмала вибромотор юҡ",
                    reasonZh = "未检测到振动马达硬件",
                )
                else -> ModuleSupportStatus(true)
            }
            // Standard AOSP SystemUI & Lockscreen hooks also work on third-party ROMs;
            // Oplus-only toggles are gated individually in checkFeatureSupport().
            "SYSTEM_UI" -> ModuleSupportStatus(true)
            "AOD_LOCKSCREEN" -> ModuleSupportStatus(true)
            "SETTINGS" -> ModuleSupportStatus(true)
            "NOTES" -> pkgStatus(report, GROUP_NOTES, "Заметки", "Notes", "Яҙмалар", "便签")
            "CALCULATOR" -> pkgStatus(report, GROUP_CALCULATOR, "Калькулятор", "Calculator", "Калькулятор", "计算器")
            "BRENO_AI" -> pkgStatus(report, GROUP_BRENO, "Службы BrenoAI", "BrenoAI services", "BrenoAI хеҙмәттәре", "BrenoAI 服务")
            "GALLERY" -> pkgStatus(report, GROUP_GALLERY, "Галерея", "Gallery", "Галерея", "相册")
            "APP_MARKET" -> pkgStatus(report, GROUP_APP_MARKET, "App Market", "App Market", "App Market", "软件商店")
            "GAME_CENTER" -> pkgStatus(report, GROUP_GAME_CENTER, "Game Center", "Game Center", "Game Center", "游戏中心")
            "TRANSLATOR" -> pkgStatus(report, GROUP_TRANSLATOR, "Переводчик", "Translator", "Тәржемәсе", "翻译")
            "WEATHER" -> pkgStatus(report, GROUP_WEATHER, "Погода", "Weather", "Һауа торошо", "天气")
            else -> ModuleSupportStatus(true)
        }
    }

    fun checkFeatureSupport(
        featureKey: String,
        report: DeviceCapabilityReport,
        displayCaps: DisplayCapabilities,
    ): ModuleSupportStatus {
        return when (featureKey) {
            LspPrefs.KEY_UNLIMITED_SMALL_WINDOWS -> checkPageSupport("SMALL_WINDOWS", report, displayCaps)
            LspPrefs.KEY_FORCE_MAX_HZ,
            LspPrefs.KEY_CONSTANT_HZ,
            LspPrefs.KEY_DISABLE_THERMAL_HZ,
            LspPrefs.KEY_UNLOCK_LOW_BAT_HZ,
            LspPrefs.KEY_LOCKSCREEN_MAX_HZ,
            -> if (displayCaps.supportsHighRefreshRate) {
                ModuleSupportStatus(true)
            } else {
                ModuleSupportStatus(
                    supported = false,
                    reasonRu = "Экран устройства поддерживает только ${displayCaps.maxHz} Гц",
                    reasonEn = "Display panel max refresh rate is ${displayCaps.maxHz} Hz",
                    reasonBa = "Экран тик ${displayCaps.maxHz} Гц йышлығын ғына тота",
                    reasonZh = "屏幕最高仅支持 ${displayCaps.maxHz} Hz",
                )
            }
            LspPrefs.KEY_VIB_SHARP_MODE,
            LspPrefs.KEY_VIB_REPLACE_LEGACY,
            LspPrefs.KEY_VIB_GLOBAL_INTENSITY,
            -> when {
                !report.hasVibrator -> ModuleSupportStatus(
                    false,
                    "Нет вибромотора",
                    "No vibrator",
                    "Вибромотор юҡ",
                    "无振动马达",
                )
                !report.hasAmplitudeControl -> ModuleSupportStatus(
                    false,
                    "Вибромотор без линейного контроля амплитуды",
                    "Motor lacks amplitude control",
                    "Мотор амплитуда контроленә эйә түгел",
                    "马达不支持线性振幅控制",
                )
                else -> ModuleSupportStatus(true)
            }
            LspPrefs.KEY_VIB_COOLDOWN_MS, LspPrefs.KEY_VIB_BLACKLIST_PKGS ->
                if (report.hasVibrator) ModuleSupportStatus(true)
                else ModuleSupportStatus(false, "Нет вибромотора", "No vibrator", "Вибромотор юҡ", "无振动马达")

            LspPrefs.KEY_SYSUI_FP_FAST_ANIM, LspPrefs.KEY_SYSUI_FP_CUSTOM_TINT ->
                if (report.hasUdfps && report.isOplusFamily) ModuleSupportStatus(true)
                else ModuleSupportStatus(
                    false,
                    "Требуется подэкранный оптический/ультразвуковой сканер ColorOS",
                    "Requires under-display fingerprint scanner (UDFPS)",
                    "Экран аҫтындағы ColorOS бармаҡ сканеры кәрәк",
                    "需要 ColorOS 屏下指纹传感器",
                )
            LspPrefs.KEY_SYSUI_FLUID_BYPASS_BLACKLIST ->
                if (report.isOplusFamily && (report.colorOsMajor == 0 || report.colorOsMajor >= 14)) {
                    ModuleSupportStatus(true)
                } else {
                    ModuleSupportStatus(
                        false,
                        "Fluid Cloud доступен начиная с ColorOS 14",
                        "Fluid Cloud requires ColorOS 14+",
                        "Fluid Cloud тик ColorOS 14+ версияһында бар",
                        "流体云需要 ColorOS 14 及以上版本",
                    )
                }
            // Universal AOSP SystemUI features (work on Pixel, AOSP, OneUI, HyperOS, ColorOS)
            LspPrefs.KEY_SYSUI_CLOCK_SECONDS,
            LspPrefs.KEY_SYSUI_DOUBLE_TAP_SLEEP,
            LspPrefs.KEY_SYSUI_HIDE_VOLTE,
            LspPrefs.KEY_SYSUI_HIDE_VOWIFI,
            LspPrefs.KEY_SYSUI_HIDE_ALARM,
            LspPrefs.KEY_SYSUI_HIDE_BT,
            LspPrefs.KEY_SYSUI_HIDE_NFC,
            LspPrefs.KEY_SYSUI_HIDE_HEADSET,
            LspPrefs.KEY_SYSUI_HIDE_VPN,
            -> ModuleSupportStatus(true)

            LspPrefs.KEY_SYSUI_NETSPEED_FAST,
            LspPrefs.KEY_SYSUI_NETSPEED_HIDE_ZERO,
            LspPrefs.KEY_SYSUI_DISABLE_AUTO_GROUP,
            LspPrefs.KEY_SYSUI_BLUR_INTENSITY_PCT,
            -> if (report.isOplusFamily) ModuleSupportStatus(true) else oplusOnlyStatus()

            LspPrefs.KEY_AOD_UNLIMITED_ICONS ->
                if (report.hasAodSupport) ModuleSupportStatus(true)
                else aodUnavailableStatus()

            LspPrefs.KEY_AOD_MEDIA_LAYER_ENABLED,
            LspPrefs.KEY_AOD_MEDIA_LAYER_BW,
            LspPrefs.KEY_AOD_MEDIA_ALL_APPS,
            LspPrefs.KEY_AOD_SHOW_CUSTOM_SILENT,
            LspPrefs.KEY_AOD_TRUE_ALWAYS_ON,
            LspPrefs.KEY_AOD_BRIGHTNESS_PCT,
            -> if (report.hasAodSupport && report.isOplusFamily) {
                ModuleSupportStatus(true)
            } else if (!report.isOplusFamily) {
                oplusOnlyStatus()
            } else {
                aodUnavailableStatus()
            }

            LspPrefs.KEY_AOD_EDGE_LIGHTING_ALL ->
                if (report.hasAodSupport && report.hasCurvedOrEdgeDisplay && report.isOplusFamily) {
                    ModuleSupportStatus(true)
                } else {
                    ModuleSupportStatus(
                        false,
                        "Edge Lighting недоступен",
                        "Edge Lighting unavailable",
                        "Edge Lighting мөмкин түгел",
                        "曲面侧边光效不可用",
                    )
                }

            LspPrefs.KEY_KG_BRIGHTNESS_OVERRIDE_PCT -> ModuleSupportStatus(true)

            LspPrefs.KEY_KG_FACE_SKIP_SWIPE,
            LspPrefs.KEY_KG_UNLOCK_STYLE_FEATURES,
            LspPrefs.KEY_KG_HIDE_CARRIER,
            LspPrefs.KEY_KG_HIDE_LOCK_ICON,
            LspPrefs.KEY_KG_HIDE_BOTTOM_SHORTCUTS,
            LspPrefs.KEY_KG_HIDE_CHARGE_TIPS,
            LspPrefs.KEY_KG_HIDE_FP_TIPS,
            -> if (report.isOplusFamily) ModuleSupportStatus(true) else oplusOnlyStatus()

            LspPrefs.KEY_SETTINGS_ABOUT_BANNER_ENABLED,
            LspPrefs.KEY_SETTINGS_ABOUT_HOLD_ENABLED,
            LspPrefs.KEY_SETTINGS_STORAGE_PIE_ENABLED,
            LspPrefs.KEY_SETTINGS_STORAGE_TIP_PHOTO_ENABLED,
            -> if (report.isOplusFamily) {
                ModuleSupportStatus(true)
            } else {
                oplusOnlyStatus()
            }

            LspPrefs.KEY_SETTINGS_SNOW_ENABLED,
            LspPrefs.KEY_SETTINGS_GARLANDS_ENABLED,
            -> ModuleSupportStatus(true)

            "note_oled_black", "note_no_ai_banners" -> pkgStatus(report, GROUP_NOTES, "Заметки", "Notes", "Яҙмалар", "便签")
            "calc_oneplus_easter_egg", "calc_oled_black" -> pkgStatus(report, GROUP_CALCULATOR, "Калькулятор", "Calculator", "Калькулятор", "计算器")
            "gallery_disable_hdr_boost", "gallery_deleted_vault" -> pkgStatus(report, GROUP_GALLERY, "Галерея", "Gallery", "Галерея", "相册")
            "market_no_ads" -> pkgStatus(report, GROUP_APP_MARKET, "App Market", "App Market", "App Market", "软件商店")
            "games_no_ads" -> pkgStatus(report, GROUP_GAME_CENTER, "Game Center", "Game Center", "Game Center", "游戏中心")
            "trans_no_char_limit" -> pkgStatus(report, GROUP_TRANSLATOR, "Переводчик", "Translator", "Тәржемәсе", "翻译")
            "weather_no_ads" -> pkgStatus(report, GROUP_WEATHER, "Погода", "Weather", "Һауа торошо", "天气")
            else -> ModuleSupportStatus(true)
        }
    }

    private fun oplusOnlyStatus(): ModuleSupportStatus = ModuleSupportStatus(
        supported = false,
        reasonRu = "Требуется прошивка ColorOS / OxygenOS / Realme UI",
        reasonEn = "Requires ColorOS / OxygenOS / Realme UI",
        reasonBa = "ColorOS / OxygenOS / Realme UI кәрәк",
        reasonZh = "需要 ColorOS / OxygenOS / Realme UI",
    )

    private fun aodUnavailableStatus(): ModuleSupportStatus = ModuleSupportStatus(
        supported = false,
        reasonRu = "AOD недоступен на этом устройстве",
        reasonEn = "AOD unavailable on this device",
        reasonBa = "Был ҡоролмала AOD юҡ",
        reasonZh = "此设备不支持 AOD",
    )

    private fun pkgStatus(
        report: DeviceCapabilityReport,
        group: String,
        nameRu: String,
        nameEn: String,
        nameBa: String,
        nameZh: String,
    ): ModuleSupportStatus =
        if (report.installedPackageGroups[group] == true) {
            ModuleSupportStatus(true)
        } else {
            ModuleSupportStatus(
                supported = false,
                reasonRu = "Пакет «$nameRu» не найден на этом устройстве",
                reasonEn = "$nameEn app is not installed on this device",
                reasonBa = "«$nameBa» пакеты был ҡоролмала табылманы",
                reasonZh = "未在此设备上找到“$nameZh”应用",
            )
        }
}
