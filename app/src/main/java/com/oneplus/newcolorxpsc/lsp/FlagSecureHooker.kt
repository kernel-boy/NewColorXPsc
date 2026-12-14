package com.oneplus.newcolorxpsc.lsp

import android.util.Log
import android.view.WindowManager
import io.github.libxposed.api.XposedInterface
import io.github.libxposed.api.XposedModule
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Bypasses FLAG_SECURE in system_server (WindowState.isSecureLocked) so screenshots
 * and screen recording work in protected apps when enabled.
 */
internal object FlagSecureHooker {
    private const val TAG = "NewColorXPsc-FlagSecure"
    private val installed = AtomicBoolean(false)

    fun install(
        module: XposedModule,
        loader: ClassLoader,
        isEnabled: () -> Boolean,
    ) {
        if (!installed.compareAndSet(false, true)) return

        runCatching {
            val windowState = Class.forName("com.android.server.wm.WindowState", false, loader)
            val isSecureLocked = windowState.getDeclaredMethod("isSecureLocked").apply {
                isAccessible = true
            }
            val attrsField = windowState.getDeclaredField("mAttrs").apply {
                isAccessible = true
            }

            module.hook(isSecureLocked).intercept(
                XposedInterface.Hooker { chain ->
                    val original = chain.proceed()
                    if (original != true || !isEnabled()) return@Hooker original
                    val target = chain.thisObject ?: return@Hooker original
                    val flags = runCatching {
                        (attrsField.get(target) as? WindowManager.LayoutParams)?.flags ?: 0
                    }.getOrDefault(0)
                    if ((flags and WindowManager.LayoutParams.FLAG_SECURE) != 0) {
                        false
                    } else {
                        original
                    }
                },
            )
            Log.i(TAG, "Installed WindowState.isSecureLocked bypass hook")
        }.onFailure { err ->
            Log.w(TAG, "Failed to install WindowState.isSecureLocked hook", err)
        }
    }
}
