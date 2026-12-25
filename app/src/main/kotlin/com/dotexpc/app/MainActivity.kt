package com.dotexpc.app

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.webkit.CookieManager
import android.webkit.WebStorage
import android.webkit.WebViewDatabase
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.dotexpc.app.data.AppSettings
import com.dotexpc.app.data.ThemeMode
import com.dotexpc.app.pip.QuickReturnPip
import com.dotexpc.app.pip.QuickReturnLiveNotification
import com.dotexpc.app.ui.DotExpcApp
import com.dotexpc.app.ui.PipReturnCard
import com.dotexpc.app.ui.theme.DotExpcTheme
import com.dotexpc.app.ui.theme.toColorSchemeMode
import java.io.File

class MainActivity : ComponentActivity() {

    private lateinit var settings: AppSettings

    /** 当前是否处于画中画小窗；小窗里只显示「点击返回」卡片。 */
    private var inPip by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        settings = AppSettings(this)
        // 进程已被回收后从 Live 通知重新点回来：同样立即撤掉通知。
        if (QuickReturnLiveNotification.isReturnIntent(intent)) {
            QuickReturnLiveNotification.dismiss(this)
        }

        // 旧版本用 WebView 持有官方站点的登录态。新版本不再存储任何登录信息：
        // 启动时把升级前残留的 Cookie、WebView 存储、登录快照与旧登录凭据一并清掉。
        // 只在升级后的首次启动做一次（同版本名只跑一次），之后启动不再触碰这些数据。
        eraseLegacyLoginOnce()

        // 内容延伸到状态栏/导航栏下方；各页自行处理 inset
        enableEdgeToEdge()

        setContent {
            val systemDark = isSystemInDarkTheme()
            // 应用内的深浅色选择优先于系统设置。
            val darkTheme = when (settings.themeMode) {
                ThemeMode.System -> systemDark
                ThemeMode.Light -> false
                ThemeMode.Dark -> true
            }

            // 系统栏图标跟随「实际生效的深浅色」，而不是只看系统设置。
            val view = LocalView.current
            SideEffect {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }

            DotExpcTheme(
                colorSchemeMode = settings.themeMode.toColorSchemeMode(),
                endfield = settings.endfieldTheme,
            ) {
                // 应用界面始终保留在组合里，进入小窗只是盖上一张蓝底返回卡片，
                // 回来时当前页、滚动位置等状态都还在，不会被重置。
                Box(modifier = Modifier.fillMaxSize()) {
                    DotExpcApp(settings = settings)
                    if (inPip) {
                        // 小窗：蓝底 + 应用图标的快递盒 + 「点击返回」；返回用系统自带的全屏按钮。
                        PipReturnCard()
                    }
                }
            }
        }
    }

    /**
     * 回到前台（全屏）时确保「自动进入 PiP」已经撤掉：上一次快捷入口已经完成，
     * 再按 Home 键离开应用不应再次缩成小窗；下次点快捷入口时会重新预约。
     * 小窗状态下的 onResume 不受影响（仍在 PiP 中，跳过）。
     */
    override fun onResume() {
        super.onResume()
        if (!isInPictureInPictureMode) QuickReturnPip.disarmAutoEnter(this)
    }

    /** 从 Live 通知卡片 / 状态栏胶囊 / 「返回 dotExpc」按钮点回本应用时，把 Live 通知撤掉。 */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (QuickReturnLiveNotification.isReturnIntent(intent)) {
            QuickReturnLiveNotification.dismiss(this)
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: android.content.res.Configuration,
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        inPip = isInPictureInPictureMode
        if (isInPictureInPictureMode) {
            // Android 8.0–11：真正进入小窗后再打开官方 App，小窗保持浮在它上方。
            QuickReturnPip.dispatchPending()
        } else {
            // 回到全屏（点了系统「全屏」按钮、关闭小窗后又回来）：撤销自动进入。
            // 下次从快捷入口跳走时会重新预约，所以按 Home 键离开应用不会误入 PiP。
            QuickReturnPip.disarmAutoEnter(this)
        }
    }

    override fun onStop() {
        super.onStop()
        // 图标只在离开应用时换：桌面此时才看得到图标，也避免前台禁用当前任务的启动入口。
        applyLauncherIcon(settings.endfieldTheme)
    }

    /**
     * 一次性清除旧版本的登录数据。
     *
     * 旧版本以 WebView 的 Cookie 库为主要登录态，另有一份 AES-GCM 快照（files/session）
     * 和 Keystore 密钥（别名 dotexpc_session_v1）。这里全部删掉：
     * - CookieManager.removeAllCookies / flush，以及 WebStorage、WebView 数据库；
     * - filesDir/session 下的备份与临时文件；
     * - Keystore 里的旧密钥；
     * - 旧设置里的拼多多登录提示键与「缓存维护」记录。
     *
     * 新版本不再创建 WebView，这些数据此后不会再留存。标记用单独的 SharedPreferences 保存，
     * 与外观设置分开，避免「清除应用数据」之外任何操作误触重跑。
     */
    private fun eraseLegacyLoginOnce() {
        val flags = getSharedPreferences(LEGACY_PREFS, Context.MODE_PRIVATE)
        if (flags.getBoolean(KEY_ERASED, false)) return

        runCatching {
            CookieManager.getInstance().removeAllCookies(null)
            CookieManager.getInstance().flush()
        }
        runCatching { WebStorage.getInstance().deleteAllData() }
        runCatching { WebViewDatabase.getInstance(this).clearHttpAuthUsernamePassword() }
        runCatching { WebViewDatabase.getInstance(this).clearFormData() }
        runCatching { File(filesDir, "session").deleteRecursively() }
        runCatching {
            val store = java.security.KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
            if (store.containsAlias(LEGACY_KEY_ALIAS)) store.deleteEntry(LEGACY_KEY_ALIAS)
        }
        // 旧设置里只影响登录方式的键，整表清掉也无妨：外观设置会保留。
        runCatching {
            getSharedPreferences("settings", Context.MODE_PRIVATE)
                .edit()
                .remove("pdd_access_mode")
                .remove("pdd_login_notice_accepted")
                .apply()
            getSharedPreferences("cache_maintenance", Context.MODE_PRIVATE)
                .edit()
                .clear()
                .apply()
        }

        flags.edit().putBoolean(KEY_ERASED, true).apply()
    }

    /**
     * 启动器图标跟随终末地主题：两个 activity-alias 只差图标，启用其中一个即可。
     * 只在状态不一致时写入，避免每次启动都让桌面重新加载图标。
     */
    private fun applyLauncherIcon(endfield: Boolean) {
        val active = ComponentName(this, "$packageName.Launcher${if (endfield) "Endfield" else "Miuix"}")
        val inactive = ComponentName(this, "$packageName.Launcher${if (endfield) "Miuix" else "Endfield"}")
        setComponentState(active, PackageManager.COMPONENT_ENABLED_STATE_ENABLED)
        setComponentState(inactive, PackageManager.COMPONENT_ENABLED_STATE_DISABLED)
    }

    private fun setComponentState(component: ComponentName, state: Int) {
        val manager = packageManager
        if (manager.getComponentEnabledSetting(component) == state) return
        manager.setComponentEnabledSetting(component, state, PackageManager.DONT_KILL_APP)
    }

    private companion object {
        const val LEGACY_PREFS = "legacy_login_cleanup"
        const val KEY_ERASED = "erased_v1"
        const val LEGACY_KEY_ALIAS = "dotexpc_session_v1"
    }
}
