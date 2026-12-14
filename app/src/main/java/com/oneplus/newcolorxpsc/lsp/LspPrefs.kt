package com.oneplus.newcolorxpsc.lsp

/**
 * Shared preference keys synchronized between the NewColorXPsc app UI and LSPosed hooks
 * via libxposed's remote preferences service.
 */
object LspPrefs {
    const val LOCAL_PREFS_NAME = "newcolorxpsc_prefs"
    const val REMOTE_PREF_GROUP = "newcolorxpsc_modules"

    const val KEY_UNLIMITED_SMALL_WINDOWS = "small_window_unlimited_count"
    const val DEFAULT_UNLIMITED_SMALL_WINDOWS = true

    const val KEY_DISABLE_FLAG_SECURE = "display_disable_flag_secure"
    const val DEFAULT_DISABLE_FLAG_SECURE = false

    /** Emergency switch: skip installing all hooks on the next process start. */
    const val KEY_SAFE_MODE = "module_safe_mode"
    const val DEFAULT_SAFE_MODE = false

    const val KEY_FORCE_MAX_HZ = "display_force_max_hz"
    const val KEY_DISABLE_THERMAL_HZ = "display_disable_thermal_hz"
    const val KEY_UNLOCK_LOW_BAT_HZ = "display_unlock_low_bat_hz"
    const val KEY_CONSTANT_HZ = "display_constant_hz"
    const val KEY_LOCKSCREEN_MAX_HZ = "display_lockscreen_max_hz"
    const val KEY_REFRESH_OVERLAY = "display_refresh_overlay"
    const val KEY_TOUCH_BOOST = "display_touch_boost"
    const val KEY_PER_APP_HZ_RULES = "display_per_app_hz_rules"

    // Vibration module keys
    const val KEY_VIB_GLOBAL_INTENSITY = "vib_global_intensity"
    const val KEY_VIB_SHARP_MODE = "vib_sharp_mode"
    const val KEY_VIB_REPLACE_LEGACY = "vib_replace_legacy_long"
    const val KEY_VIB_COOLDOWN_MS = "vib_cooldown_ms"
    const val KEY_VIB_BLACKLIST_PKGS = "vib_blacklist_pkgs"

    // SystemUI & Fluid Cloud module keys (com.android.systemui)
    const val KEY_SYSUI_CLOCK_SECONDS = "sysui_clock_seconds"
    const val KEY_SYSUI_NETSPEED_FAST = "sysui_netspeed_fast"
    const val KEY_SYSUI_NETSPEED_HIDE_ZERO = "sysui_netspeed_hide_zero"
    const val KEY_SYSUI_DOUBLE_TAP_SLEEP = "sysui_double_tap_sleep"
    const val KEY_SYSUI_HIDE_VOLTE = "sysui_hide_volte_hd"
    const val KEY_SYSUI_HIDE_VOWIFI = "sysui_hide_vowifi"
    const val KEY_SYSUI_HIDE_ALARM = "sysui_hide_alarm"
    const val KEY_SYSUI_HIDE_BT = "sysui_hide_bluetooth"
    const val KEY_SYSUI_HIDE_NFC = "sysui_hide_nfc"
    const val KEY_SYSUI_HIDE_HEADSET = "sysui_hide_headset"
    const val KEY_SYSUI_HIDE_VPN = "sysui_hide_vpn"
    const val KEY_SYSUI_FLUID_BYPASS_BLACKLIST = "sysui_fluid_bypass_blacklist"
    const val KEY_SYSUI_FP_FAST_ANIM = "sysui_fp_fast_anim"
    const val KEY_SYSUI_FP_CUSTOM_TINT = "sysui_fp_custom_tint"
    const val KEY_SYSUI_FP_TINT_COLOR = "sysui_fp_tint_color"
    const val DEFAULT_SYSUI_FP_TINT_COLOR = 0xFF00E5FF.toInt()
    const val KEY_SYSUI_BLUR_INTENSITY_PCT = "sysui_blur_intensity_pct"
    const val DEFAULT_SYSUI_BLUR_INTENSITY_PCT = 100
    const val KEY_SYSUI_DISABLE_AUTO_GROUP = "sysui_disable_auto_group"

    // AOD & Lockscreen module keys (com.android.systemui)
    const val KEY_AOD_MEDIA_ALL_APPS = "aod_media_all_apps"
    const val KEY_AOD_UNLIMITED_ICONS = "aod_unlimited_notif_icons"
    const val KEY_AOD_EDGE_LIGHTING_ALL = "aod_edge_lighting_all_apps"
    const val KEY_AOD_SHOW_CUSTOM_SILENT = "aod_show_custom_silent_notifs"
    const val KEY_AOD_TRUE_ALWAYS_ON = "aod_true_always_on"
    const val KEY_AOD_BRIGHTNESS_PCT = "aod_brightness_boost_pct"
    const val DEFAULT_AOD_BRIGHTNESS_PCT = 100
    const val KEY_KG_HIDE_CARRIER = "kg_hide_carrier"
    const val KEY_KG_HIDE_LOCK_ICON = "kg_hide_lock_icon"
    const val KEY_KG_HIDE_BOTTOM_SHORTCUTS = "kg_hide_bottom_shortcuts"
    const val KEY_KG_HIDE_CHARGE_TIPS = "kg_hide_charge_tips"
    const val KEY_KG_HIDE_FP_TIPS = "kg_hide_fp_tips"
    const val KEY_KG_FACE_SKIP_SWIPE = "kg_face_skip_swipe"
    const val KEY_KG_BRIGHTNESS_OVERRIDE_PCT = "kg_brightness_override_pct"
    const val DEFAULT_KG_BRIGHTNESS_OVERRIDE_PCT = 0 // 0 = system default
    const val KEY_KG_UNLOCK_STYLE_FEATURES = "kg_unlock_style_features"

    // Custom AOD Visual Media Studio keys
    const val KEY_AOD_MEDIA_LAYER_ENABLED = "aod_custom_media_enabled"
    const val KEY_AOD_MEDIA_LAYER_TYPE = "aod_custom_media_type" // "image" | "gif" | "video"
    const val KEY_AOD_MEDIA_LAYER_MIME = "aod_custom_media_mime"
    const val KEY_AOD_MEDIA_LAYER_VERSION = "aod_custom_media_version"
    const val KEY_AOD_MEDIA_LAYER_BW = "aod_custom_media_bw"
    const val DEFAULT_AOD_MEDIA_LAYER_BW = true
    const val KEY_AOD_MEDIA_LAYER_CONTRAST_PCT = "aod_custom_media_contrast_pct"
    const val DEFAULT_AOD_MEDIA_LAYER_CONTRAST_PCT = 120
    const val KEY_AOD_MEDIA_LAYER_POS_X_PCT = "aod_custom_media_pos_x_pct" // -45..45
    const val DEFAULT_AOD_MEDIA_LAYER_POS_X_PCT = 0
    const val KEY_AOD_MEDIA_LAYER_POS_Y_PCT = "aod_custom_media_pos_y_pct" // -45..45
    const val DEFAULT_AOD_MEDIA_LAYER_POS_Y_PCT = 6
    const val KEY_AOD_MEDIA_LAYER_SCALE_PCT = "aod_custom_media_scale_pct" // 20..100
    const val DEFAULT_AOD_MEDIA_LAYER_SCALE_PCT = 62
    const val KEY_AOD_MEDIA_LAYER_OPACITY_PCT = "aod_custom_media_opacity_pct" // 15..100
    const val DEFAULT_AOD_MEDIA_LAYER_OPACITY_PCT = 90
    const val KEY_AOD_MEDIA_LAYER_CORNER_DP = "aod_custom_media_corner_dp" // 0..180
    const val DEFAULT_AOD_MEDIA_LAYER_CORNER_DP = 28
    const val KEY_AOD_MEDIA_LAYER_VIGNETTE = "aod_custom_media_vignette"
    const val DEFAULT_AOD_MEDIA_LAYER_VIGNETTE = true
    const val KEY_AOD_MEDIA_LAYER_BEHIND_CLOCK = "aod_custom_media_behind_clock"
    const val DEFAULT_AOD_MEDIA_LAYER_BEHIND_CLOCK = true

    // Settings (com.android.settings) customization module keys
    const val KEY_SETTINGS_ABOUT_BANNER_ENABLED = "settings_about_banner_enabled"
    const val KEY_SETTINGS_ABOUT_BANNER_TYPE = "settings_about_banner_type" // "image" | "gif" | "video"
    const val KEY_SETTINGS_ABOUT_BANNER_MIME = "settings_about_banner_mime"
    const val KEY_SETTINGS_ABOUT_BANNER_VERSION = "settings_about_banner_version"
    const val KEY_SETTINGS_ABOUT_BANNER_HIDE_LOGO = "settings_about_banner_hide_logo"
    const val KEY_SETTINGS_ABOUT_BANNER_DIM_PCT = "settings_about_banner_dim_pct"
    const val DEFAULT_SETTINGS_ABOUT_BANNER_DIM_PCT = 14

    const val KEY_SETTINGS_ABOUT_HOLD_ENABLED = "settings_about_hold_enabled"
    const val KEY_SETTINGS_ABOUT_HOLD_TYPE = "settings_about_hold_type" // "image" | "gif" | "video"
    const val KEY_SETTINGS_ABOUT_HOLD_MIME = "settings_about_hold_mime"
    const val KEY_SETTINGS_ABOUT_HOLD_VERSION = "settings_about_hold_version"
    const val KEY_SETTINGS_ABOUT_HOLD_HIDE_LOGO = "settings_about_hold_hide_logo"

    const val KEY_SETTINGS_STORAGE_PIE_ENABLED = "settings_storage_pie_enabled"
    const val KEY_SETTINGS_STORAGE_PIE_CENTER_PCT = "settings_storage_pie_center_pct"
    const val DEFAULT_SETTINGS_STORAGE_PIE_CENTER_PCT = true
    const val KEY_SETTINGS_STORAGE_TIP_PHOTO_ENABLED = "settings_storage_tip_photo_enabled"
    const val KEY_SETTINGS_STORAGE_TIP_TYPE = "settings_storage_tip_type" // "image" | "gif"
    const val KEY_SETTINGS_STORAGE_TIP_MIME = "settings_storage_tip_mime"
    const val KEY_SETTINGS_STORAGE_TIP_VERSION = "settings_storage_tip_version"
    const val KEY_SETTINGS_STORAGE_TIP_SIZE_DP = "settings_storage_tip_size_dp"
    const val DEFAULT_SETTINGS_STORAGE_TIP_SIZE_DP = 30

    const val KEY_SETTINGS_SNOW_ENABLED = "settings_snow_enabled"
    const val KEY_SETTINGS_SNOW_DENSITY_PCT = "settings_snow_density_pct"
    const val DEFAULT_SETTINGS_SNOW_DENSITY_PCT = 85
    const val KEY_SETTINGS_SNOW_SPEED_PCT = "settings_snow_speed_pct"
    const val DEFAULT_SETTINGS_SNOW_SPEED_PCT = 90

    const val KEY_SETTINGS_GARLANDS_ENABLED = "settings_garlands_enabled"
    const val KEY_SETTINGS_GARLANDS_PALETTE = "settings_garlands_palette"
    const val DEFAULT_SETTINGS_GARLANDS_PALETTE = 0 // 0=classic holiday, 1=warm amber, 2=icy neon
    const val KEY_SETTINGS_GARLANDS_BUTTONS = "settings_garlands_buttons"
    const val DEFAULT_SETTINGS_GARLANDS_BUTTONS = true
}
