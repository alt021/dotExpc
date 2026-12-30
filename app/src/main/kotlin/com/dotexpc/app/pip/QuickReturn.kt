package com.dotexpc.app.pip

import android.content.Context
import android.app.Activity
import android.content.ContextWrapper
import com.dotexpc.app.data.QuickReturnMode

/**
 * 「快捷返回」统一入口：按用户在设置里选择的模式分流——
 * - [QuickReturnMode.PIP]：沿用 [QuickReturnPip] 的画中画小窗；
 * - [QuickReturnMode.LIVE_NOTIFICATION]：在 Android 16+ 发一条快捷返回 Live 更新通知，
 *   不进入画中画；若系统版本不足或权限缺失导致 Live 通知发不出来，静默退回直接打开官方 App
 *   （或沿用 PiP 若系统支持——这里选择不强制替用户改用另一种载体，直接跳转并保证快捷入口可用）。
 */
object QuickReturn {
    private const val PREFS = "settings"
    private const val KEY_QUICK_RETURN_MODE = "quick_return_mode"

    /** 直接读 SharedPreferences：设置页与身份码点击处可能持有不同的 AppSettings 实例，读文件保证实时一致。 */
    fun currentMode(context: Context): QuickReturnMode {
        // Android 16 以下不支持 Live 更新（实况通知）：无论历史偏好里存过什么，一律使用画中画。
        if (!QuickReturnLiveNotification.isSdkSupported) return QuickReturnMode.PIP
        val name = context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_QUICK_RETURN_MODE, QuickReturnMode.PIP.name)
        return if (name == QuickReturnMode.LIVE_NOTIFICATION.name) {
            QuickReturnMode.LIVE_NOTIFICATION
        } else {
            QuickReturnMode.PIP
        }
    }

    fun openWithQuickReturn(context: Context, appLabel: String, launch: () -> Unit) {
        when (currentMode(context)) {
            QuickReturnMode.PIP -> QuickReturnPip.openWithQuickReturn(context, launch)
            QuickReturnMode.LIVE_NOTIFICATION -> {
                // Live 模式不再使用画中画：确保 PiP 自动进入没有被残留预约。
                val activity = context.findActivityOrNull()
                if (activity != null) QuickReturnPip.disarmAutoEnter(activity)

                if (!QuickReturnLiveNotification.canPostLiveNotification(context)) {
                    // 权限或系统版本不满足：直接打开官方 App，不显示半残的通知。
                    launch()
                    return
                }
                // 先在前台发好 Live 更新，再拉起官方 App——避免 Android 15/16 后台启动限制。
                val posted = QuickReturnLiveNotification.show(context, appLabel)
                launch()
                if (!posted) QuickReturnLiveNotification.dismiss(context)
            }
        }
    }

    /** 启动失败时的回滚：PiP 模式撤自动进入并退回全屏；Live 模式撤掉刚发的通知。 */
    fun onLaunchFailed(context: Context) {
        when (currentMode(context)) {
            QuickReturnMode.PIP -> QuickReturnPip.onLaunchFailed(context)
            QuickReturnMode.LIVE_NOTIFICATION -> QuickReturnLiveNotification.dismiss(context)
        }
    }
}

private fun android.content.Context.findActivityOrNull(): Activity? {
    var cur: android.content.Context? = this
    while (cur is ContextWrapper) {
        if (cur is Activity) return cur
        cur = cur.baseContext
    }
    return null
}
