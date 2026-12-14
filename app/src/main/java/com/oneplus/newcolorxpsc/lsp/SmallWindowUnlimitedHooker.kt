package com.oneplus.newcolorxpsc.lsp

import android.content.Context
import android.util.Log
import com.oneplus.newcolorxpsc.lsp.core.ReflectCache
import io.github.libxposed.api.XposedInterface
import io.github.libxposed.api.XposedModule
import java.lang.reflect.Method
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.max

/**
 * Removes the ColorOS 17 small/floating window count limit in system_server
 * by hooking FlexibleWindowManagerService and FlexibleWindowUtils.
 */
internal object SmallWindowUnlimitedHooker {
    private const val TAG = "NewColorXPsc-SmallWindow"
    private val installed = AtomicBoolean(false)

    fun install(
        module: XposedModule,
        loader: ClassLoader,
        isEnabled: () -> Boolean,
    ) {
        if (!installed.compareAndSet(false, true)) return

        runCatching {
            val intType = Int::class.javaPrimitiveType!!
            val serviceClass = ReflectCache.findClassOrNull("com.android.server.wm.FlexibleWindowManagerService", loader)
            val utilsClass = ReflectCache.findClassOrNull("com.android.server.wm.FlexibleWindowUtils", loader)
            val controllerClass = ReflectCache.findClassOrNull("com.android.server.wm.FlexibleTaskController", loader)
            val atmsClass = ReflectCache.findClassOrNull("com.android.server.wm.ActivityTaskManagerService", loader)
            if (serviceClass == null || utilsClass == null || controllerClass == null || atmsClass == null) {
                Log.i(TAG, "FlexibleWindow classes absent on this ROM — SmallWindowUnlimitedHooker skipped cleanly")
                return
            }

            val atmsField = ReflectCache.findField(serviceClass, "mAtms")
            val controllerField = ReflectCache.findField(serviceClass, "mFlexibleTaskController")
            val contextField = ReflectCache.findField(atmsClass, "mContext")
            val getInstanceMethod = ReflectCache.findMethod(serviceClass, "getInstance", Any::class.java)
            val getFlexibleTaskNumMethod = ReflectCache.findMethod(controllerClass, "getFlexibleTaskNum")
            if (atmsField == null || controllerField == null || contextField == null || getInstanceMethod == null || getFlexibleTaskNumMethod == null) {
                Log.i(TAG, "FlexibleWindow members incompatible on this ROM — SmallWindowUnlimitedHooker skipped cleanly")
                return
            }

            val methods: List<Method> = listOfNotNull(
                ReflectCache.findMethod(serviceClass, "getMaxWinNum", intType),
                ReflectCache.findMethod(utilsClass, "getMaxWinNum"),
                ReflectCache.findMethod(utilsClass, "getMaxFlexibleTaskNum"),
                ReflectCache.findMethod(serviceClass, "getTasksNumber"),
            )
            if (methods.isEmpty()) {
                Log.i(TAG, "No compatible small-window hooks found — skipped cleanly")
                return
            }

            methods.forEach { method ->
                method.isAccessible = true
                module.hook(method).intercept(
                    XposedInterface.Hooker { chain ->
                        val result = chain.proceed()
                        if (!isEnabled()) return@Hooker result
                        if (method.name == "getMaxWinNum" && chain.args.isNotEmpty() && chain.args[0] != 1) {
                            return@Hooker result
                        }
                        val host = chain.thisObject ?: getInstanceMethod.invoke(null, null as Any?) ?: return@Hooker result
                        val atms = atmsField.get(host) ?: return@Hooker result
                        val context = contextField.get(atms) as? Context
                        if (!isPhone(context)) return@Hooker result
                        val controller = controllerField.get(host) ?: return@Hooker result
                        val count = getFlexibleTaskNumMethod.invoke(controller) as? Int ?: return@Hooker result
                        val original = result as? Int ?: return@Hooker result
                        val spare = if (method.name == "getTasksNumber") 4 else 2
                        growingWindowCapacity(original, count, spare)
                    },
                )
            }
            Log.i(TAG, "Installed unlimited small-window hooks (${methods.size} methods)")
        }.onFailure { err ->
            Log.w(TAG, "Failed to install unlimited small-window hooks", err)
        }
    }

    private fun isPhone(context: Context?): Boolean =
        context != null && context.resources.configuration.smallestScreenWidthDp in 1..599

    private fun growingWindowCapacity(original: Int, currentCount: Int, spare: Int): Int {
        if (original <= 0 || currentCount < 0 || spare <= 0 ||
            currentCount.toLong() + spare >= Int.MAX_VALUE
        ) {
            return original
        }
        return max(original, currentCount + spare)
    }
}
