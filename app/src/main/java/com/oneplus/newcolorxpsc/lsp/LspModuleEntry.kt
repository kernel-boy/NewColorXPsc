package com.oneplus.newcolorxpsc.lsp

import android.content.SharedPreferences
import android.util.Log
import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface

/**
 * Modern libxposed API 102 entry point for NewColorXPsc.
 * Referenced by META-INF/xposed/java_init.list.
 */
class LspModuleEntry : XposedModule() {
    companion object {
        private const val TAG = "NewColorXPsc-LSP"
    }

    @Volatile
    private var isSystemServer: Boolean = false

    @Volatile
    private var activePackageName: String = ""

    private var processName: String = ""

    @Volatile
    private var remotePrefs: SharedPreferences? = null

    @Volatile
    private var unlimitedSmallWindowsEnabled: Boolean = LspPrefs.DEFAULT_UNLIMITED_SMALL_WINDOWS

    @Volatile
    private var disableFlagSecureEnabled: Boolean = LspPrefs.DEFAULT_DISABLE_FLAG_SECURE

    @Volatile
    private var safeModeEnabled: Boolean = LspPrefs.DEFAULT_SAFE_MODE

    @Volatile
    private var vibrationConfig = VibrationHookConfig(
        globalIntensityPct = 100,
        sharpMode = false,
        replaceLegacyLong = false,
        cooldownMs = 0,
        blacklistPackages = emptySet(),
    )

    private val prefListener = SharedPreferences.OnSharedPreferenceChangeListener { prefs, _ ->
        refreshProcessConfigs(prefs)
    }

    private fun refreshProcessConfigs(prefs: SharedPreferences) {
        safeModeEnabled = readBool(prefs, LspPrefs.KEY_SAFE_MODE, LspPrefs.DEFAULT_SAFE_MODE)
        if (safeModeEnabled) return
        if (isSystemServer || processName == "system" || processName == "android") {
            refreshSystemServerConfigs(prefs)
        }
        when (processName) {
            "com.android.systemui" -> {
                SystemUiHooks.refreshConfig(prefs)
                AodLockscreenHooks.refreshConfig(prefs)
                AodCustomMediaOverlay.refreshConfig(prefs)
            }
            "com.android.settings" -> {
                SettingsHooks.refreshConfig(prefs)
            }
        }
        val pkg = activePackageName
        if (pkg.isNotEmpty() && SystemAppHooks.isSupportedPackage(pkg)) {
            SystemAppHooks.refreshConfig(pkg, prefs)
        }
    }

    private fun refreshSystemServerConfigs(prefs: SharedPreferences) {
        unlimitedSmallWindowsEnabled = readBool(
            prefs,
            LspPrefs.KEY_UNLIMITED_SMALL_WINDOWS,
            LspPrefs.DEFAULT_UNLIMITED_SMALL_WINDOWS,
        )
        disableFlagSecureEnabled = readBool(
            prefs,
            LspPrefs.KEY_DISABLE_FLAG_SECURE,
            LspPrefs.DEFAULT_DISABLE_FLAG_SECURE,
        )
        val blacklistRaw = runCatching {
            prefs.getString(LspPrefs.KEY_VIB_BLACKLIST_PKGS, "").orEmpty()
        }.getOrDefault("")
        val blacklist = if (blacklistRaw.isBlank()) {
            emptySet()
        } else {
            blacklistRaw.split(";").mapNotNullTo(HashSet()) { part ->
                part.trim().takeIf { it.isNotEmpty() }
            }
        }
        vibrationConfig = VibrationHookConfig(
            globalIntensityPct = runCatching {
                prefs.getInt(LspPrefs.KEY_VIB_GLOBAL_INTENSITY, 100)
            }.getOrDefault(100),
            sharpMode = readBool(prefs, LspPrefs.KEY_VIB_SHARP_MODE, false),
            replaceLegacyLong = readBool(prefs, LspPrefs.KEY_VIB_REPLACE_LEGACY, false),
            cooldownMs = runCatching {
                prefs.getInt(LspPrefs.KEY_VIB_COOLDOWN_MS, 0)
            }.getOrDefault(0),
            blacklistPackages = blacklist,
        )
    }

    private fun readBool(prefs: SharedPreferences, key: String, default: Boolean): Boolean =
        runCatching { prefs.getBoolean(key, default) }.getOrDefault(default)

    private fun isNonUiSubprocess(proc: String): Boolean =
        proc.endsWith(":background") ||
            proc.contains(":isolated") ||
            proc.contains(":sandboxed") ||
            proc.endsWith(":remote")

    override fun onModuleLoaded(param: XposedModuleInterface.ModuleLoadedParam) {
        processName = param.processName
        if (isNonUiSubprocess(processName)) {
            Log.i(TAG, "Skipping non-UI subprocess $processName")
            return
        }
        runCatching {
            val prefs = getRemotePreferences(LspPrefs.REMOTE_PREF_GROUP)
            remotePrefs = prefs
            refreshProcessConfigs(prefs)
            prefs.registerOnSharedPreferenceChangeListener(prefListener)
        }.onFailure { err ->
            Log.w(TAG, "Remote preferences unavailable in $processName, using default", err)
        }
        if (safeModeEnabled) {
            val msg = "Safe mode enabled; no hooks will be installed in $processName"
            log(Log.WARN, TAG, msg)
            Log.w(TAG, msg)
            return
        }
        val msg = "Loaded API $apiVersion in $processName ($frameworkName $frameworkVersion)"
        log(Log.INFO, TAG, msg)
        Log.i(TAG, msg)
    }

    override fun onSystemServerStarting(param: XposedModuleInterface.SystemServerStartingParam) {
        isSystemServer = true
        if (safeModeEnabled) {
            Log.w(TAG, "Safe mode enabled; skipping system_server hooks")
            return
        }
        remotePrefs?.let { refreshSystemServerConfigs(it) }
        installSafely("small-window", "system_server") {
            SmallWindowUnlimitedHooker.install(this, param.classLoader) { unlimitedSmallWindowsEnabled }
        }
        installSafely("FLAG_SECURE", "system_server") {
            FlagSecureHooker.install(this, param.classLoader) { disableFlagSecureEnabled }
        }
        installSafely("vibration", "system_server") {
            VibrationHooker.install(this, param.classLoader) { vibrationConfig }
        }
    }

    override fun onPackageReady(param: XposedModuleInterface.PackageReadyParam) {
        if (isNonUiSubprocess(processName) || safeModeEnabled) return
        val pkg = param.packageName
        activePackageName = pkg
        when (pkg) {
            "com.android.systemui" -> {
                remotePrefs?.let {
                    SystemUiHooks.refreshConfig(it)
                    AodLockscreenHooks.refreshConfig(it)
                    AodCustomMediaOverlay.refreshConfig(it)
                }
                installSafely("SystemUI", pkg) { SystemUiHooks.install(this, param.classLoader) }
                installSafely("AOD/lockscreen", pkg) { AodLockscreenHooks.install(this, param.classLoader) }
            }
            "com.android.settings" -> {
                remotePrefs?.let { SettingsHooks.refreshConfig(it) }
                installSafely("Settings", pkg) { SettingsHooks.install(this, param.classLoader) }
            }
            else -> {
                if (SystemAppHooks.isSupportedPackage(pkg)) {
                    installSafely("system app", pkg) {
                        SystemAppHooks.onPackageReady(
                            module = this,
                            packageName = pkg,
                            classLoader = param.classLoader,
                            prefsProvider = { remotePrefs },
                        )
                    }
                }
            }
        }
    }

    private inline fun installSafely(component: String, process: String, block: () -> Unit) {
        runCatching(block).onFailure { error ->
            val message = "Failed to install $component hooks in $process; other components remain available"
            log(Log.ERROR, TAG, "$message: ${error.message}")
            Log.e(TAG, message, error)
        }
    }
}
