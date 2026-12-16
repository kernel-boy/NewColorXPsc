package com.oneplus.newcolorxpsc.lsp

import android.content.Context
import android.util.Log
import io.github.libxposed.service.XposedService
import io.github.libxposed.service.XposedServiceHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicBoolean

/**
 * App-side bridge to LSPosed's XposedService.
 * Tracks module activation state and syncs module toggles to remote preferences.
 */
object LspServiceBridge {
    private const val TAG = "NewColorXPsc-LSP"

    private val initialized = AtomicBoolean(false)
    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    @Volatile
    private var service: XposedService? = null

    @Volatile
    private var appContext: Context? = null

    fun init(context: Context) {
        appContext = context.applicationContext
        if (!initialized.compareAndSet(false, true)) return
        runCatching {
            XposedServiceHelper.registerListener(object : XposedServiceHelper.OnServiceListener {
                override fun onServiceBind(boundService: XposedService) {
                    service = boundService
                    _isConnected.value = true
                    Log.i(TAG, "Bound to XposedService (${boundService.frameworkName} ${boundService.frameworkVersion})")
                    syncAllFromLocal()
                }

                override fun onServiceDied(diedService: XposedService) {
                    if (service === diedService) {
                        service = null
                    }
                    _isConnected.value = false
                    Log.w(TAG, "XposedService disconnected")
                }
            })
        }.onFailure { error ->
            Log.w(TAG, "Failed to register XposedService listener", error)
        }
    }

    fun isActive(): Boolean = _isConnected.value

    /** Returns null when the framework cannot report scope; an empty set is a valid scope. */
    fun selectedScope(): Set<String>? = runCatching { service?.getScope()?.toSet() }.getOrNull()

    fun setBoolean(key: String, value: Boolean) {
        appContext?.getSharedPreferences(LspPrefs.LOCAL_PREFS_NAME, Context.MODE_PRIVATE)
            ?.edit()
            ?.putBoolean(key, value)
            ?.apply()
        val currentService = service ?: return
        runCatching {
            currentService.getRemotePreferences(LspPrefs.REMOTE_PREF_GROUP)
                .edit()
                .putBoolean(key, value)
                .apply()
        }.onFailure { error ->
            Log.w(TAG, "Failed to sync remote pref $key=$value", error)
        }
    }

    fun getBoolean(context: Context, key: String, defaultValue: Boolean): Boolean {
        return context.getSharedPreferences(LspPrefs.LOCAL_PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(key, defaultValue)
    }

    fun setString(key: String, value: String) {
        appContext?.getSharedPreferences(LspPrefs.LOCAL_PREFS_NAME, Context.MODE_PRIVATE)
            ?.edit()
            ?.putString(key, value)
            ?.apply()
        val currentService = service ?: return
        runCatching {
            currentService.getRemotePreferences(LspPrefs.REMOTE_PREF_GROUP)
                .edit()
                .putString(key, value)
                .apply()
        }.onFailure { error ->
            Log.w(TAG, "Failed to sync remote pref $key", error)
        }
    }

    fun getString(context: Context, key: String, defaultValue: String = ""): String {
        return context.getSharedPreferences(LspPrefs.LOCAL_PREFS_NAME, Context.MODE_PRIVATE)
            .getString(key, defaultValue) ?: defaultValue
    }

    fun setInt(key: String, value: Int) {
        appContext?.getSharedPreferences(LspPrefs.LOCAL_PREFS_NAME, Context.MODE_PRIVATE)
            ?.edit()
            ?.putInt(key, value)
            ?.apply()
        val currentService = service ?: return
        runCatching {
            currentService.getRemotePreferences(LspPrefs.REMOTE_PREF_GROUP)
                .edit()
                .putInt(key, value)
                .apply()
        }.onFailure { error ->
            Log.w(TAG, "Failed to sync remote pref $key=$value", error)
        }
    }

    fun getInt(context: Context, key: String, defaultValue: Int): Int {
        return context.getSharedPreferences(LspPrefs.LOCAL_PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(key, defaultValue)
    }

    private fun syncAllFromLocal() {
        val ctx = appContext ?: return
        val currentService = service ?: return
        runCatching {
            val local = ctx.getSharedPreferences(LspPrefs.LOCAL_PREFS_NAME, Context.MODE_PRIVATE)
            val remote = currentService.getRemotePreferences(LspPrefs.REMOTE_PREF_GROUP)
            val editor = remote.edit()
            local.all.forEach { (key, value) ->
                when (value) {
                    is Boolean -> editor.putBoolean(key, value)
                    is Int -> editor.putInt(key, value)
                    is String -> editor.putString(key, value)
                    is Float -> editor.putFloat(key, value)
                    is Long -> editor.putLong(key, value)
                }
            }
            editor.putBoolean(
                LspPrefs.KEY_UNLIMITED_SMALL_WINDOWS,
                local.getBoolean(
                    LspPrefs.KEY_UNLIMITED_SMALL_WINDOWS,
                    LspPrefs.DEFAULT_UNLIMITED_SMALL_WINDOWS,
                ),
            ).apply()
        }.onFailure { error ->
            Log.w(TAG, "Failed to sync local preferences to XposedService", error)
        }
    }
}
