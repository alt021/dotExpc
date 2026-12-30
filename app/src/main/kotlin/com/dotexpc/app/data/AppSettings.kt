package com.dotexpc.app.data

import android.os.Build
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** 深浅色偏好：跟随系统、始终浅色、始终深色。 */
enum class ThemeMode(val label: String) {
    System("跟随系统"),
    Light("浅色"),
    Dark("深色"),
}

/** 底栏图标风格：实心图形或线条描边。 */
enum class TabIconStyle(val label: String) {
    Filled("填充"),
    Outline("框线"),
}

/** 主页背景：纯色空白、点阵图案、等高线，或顶部静态渐变。 */
enum class HomeBackground(val label: String) {
    Blank("空白"),
    Dots("点阵"),
    Contour("等高线"),
    Gradient("渐变"),
}

/** 外观设置，只保存在本机；改动即时生效并写入 SharedPreferences。 */
class AppSettings(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    var themeMode by mutableStateOf(
        ThemeMode.entries.firstOrNull { it.name == prefs.getString(KEY_THEME, null) } ?: ThemeMode.System,
    )
        private set

    var tabIconStyle by mutableStateOf(
        TabIconStyle.entries.firstOrNull { it.name == prefs.getString(KEY_ICONS, null) }
            ?: TabIconStyle.Filled,
    )
        private set

    var liquidTabBar by mutableStateOf(
        prefs.getBoolean(KEY_GLASS, true) && isLiquidGlassSupportedSdk,
    )
        private set

    var homeBackground by mutableStateOf(
        HomeBackground.entries.firstOrNull { it.name == prefs.getString(KEY_HOME_BG, null) }
            ?: HomeBackground.Gradient,
    )
        private set

    var hitokotoEnabled by mutableStateOf(prefs.getBoolean(KEY_HITOKOTO, false))
        private set

    /**
     * 主页是否显示待取快递热力图。默认开启：老版本没有这个键，读取时缺省为 true，
     * 所以更新覆盖安装和新装应用的设备首次都是开启状态；只有用户手动关闭才写入 false。
     */
    var homeHeatmapEnabled by mutableStateOf(prefs.getBoolean(KEY_HEATMAP, true))
        private set

    var termsAccepted by mutableStateOf(prefs.getBoolean(KEY_TERMS, false))
        private set

    /**
     * 隐藏主页：启用后主页不再显示，取件码页成为主页，底栏换成
     * 「取件码 / 身份码按钮 / 选项」的居中布局。默认关闭，保持原有三标签底栏。
     */
    var hideHomeEnabled by mutableStateOf(prefs.getBoolean(KEY_HIDE_HOME, false))
        private set

    /** 打开身份码后的快捷返回方式：PiP 小窗或 Android 16+ Live 通知（默认 PiP）。 */
    var quickReturnMode by mutableStateOf(
        // Android 16 以下不支持 Live 更新（实况通知）：始终使用画中画。
        if (com.dotexpc.app.pip.QuickReturnLiveNotification.isSdkSupported &&
            prefs.getString(KEY_QUICK_RETURN_MODE, QuickReturnMode.PIP.name) == QuickReturnMode.LIVE_NOTIFICATION.name
        ) {
            QuickReturnMode.LIVE_NOTIFICATION
        } else {
            QuickReturnMode.PIP
        },
    )
        private set

    /** 是否已经为「身份码应用列表」权限弹过一次系统申请；拒绝后不再重复申请，仅首次使用功能时问一次。 */
    var identityListPermissionAsked by mutableStateOf(prefs.getBoolean(KEY_IDENTITY_LIST_ASKED, false))
        private set

    fun markIdentityListPermissionAsked() {
        if (identityListPermissionAsked) return
        identityListPermissionAsked = true
        prefs.edit().putBoolean(KEY_IDENTITY_LIST_ASKED, true).apply()
    }

    /** 是否已经为「读取短信」权限弹过一次系统申请；拒绝后不再自动弹窗，可到设置里手动开启。 */
    var smsPermissionAsked by mutableStateOf(prefs.getBoolean(KEY_SMS_ASKED, false))
        private set

    fun markSmsPermissionAsked() {
        if (smsPermissionAsked) return
        smsPermissionAsked = true
        prefs.edit().putBoolean(KEY_SMS_ASKED, true).apply()
    }

    fun selectThemeMode(mode: ThemeMode) {
        themeMode = mode
        prefs.edit().putString(KEY_THEME, mode.name).apply()
    }

    fun selectTabIconStyle(style: TabIconStyle) {
        tabIconStyle = style
        prefs.edit().putString(KEY_ICONS, style.name).apply()
    }

    fun toggleLiquidTabBar() {
        if (!isLiquidGlassSupportedSdk) {
            // Android 13 以下强制关闭液态玻璃底栏（开关不可开启，同时把持久化偏好也清为 false）。
            liquidTabBar = false
            prefs.edit().putBoolean(KEY_GLASS, false).apply()
            return
        }
        liquidTabBar = !liquidTabBar
        prefs.edit().putBoolean(KEY_GLASS, liquidTabBar).apply()
    }

    fun selectHomeBackground(style: HomeBackground) {
        homeBackground = style
        prefs.edit().putString(KEY_HOME_BG, style.name).apply()
    }

    fun toggleHitokoto() {
        hitokotoEnabled = !hitokotoEnabled
        prefs.edit().putBoolean(KEY_HITOKOTO, hitokotoEnabled).apply()
    }

    fun toggleHomeHeatmap() {
        homeHeatmapEnabled = !homeHeatmapEnabled
        prefs.edit().putBoolean(KEY_HEATMAP, homeHeatmapEnabled).apply()
    }

    fun toggleHideHome() {
        hideHomeEnabled = !hideHomeEnabled
        prefs.edit().putBoolean(KEY_HIDE_HOME, hideHomeEnabled).apply()
    }

    fun selectQuickReturnMode(mode: QuickReturnMode) {
        // Android 16 以下只允许画中画：忽略 Live 通知选择，并写回 PIP。
        val effective = if (com.dotexpc.app.pip.QuickReturnLiveNotification.isSdkSupported) mode else QuickReturnMode.PIP
        quickReturnMode = effective
        prefs.edit().putString(KEY_QUICK_RETURN_MODE, effective.name).apply()
    }

    fun acceptTerms() {
        termsAccepted = true
        prefs.edit().putBoolean(KEY_TERMS, true).apply()
    }

    fun resetTerms() {
        termsAccepted = false
        prefs.edit().putBoolean(KEY_TERMS, false).apply()
    }

    companion object {
        /** 液态玻璃底栏要求的最低 Android 版本：Android 13（TIRAMISU，API 33）。 */
        const val LIQUID_GLASS_MIN_SDK: Int = Build.VERSION_CODES.TIRAMISU
        val isLiquidGlassSupportedSdk: Boolean =
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

        private const val PREFS = "settings"
        private const val KEY_THEME = "theme_mode"
        private const val KEY_ICONS = "tab_icon_style"
        private const val KEY_GLASS = "liquid_tab_bar"
        private const val KEY_HOME_BG = "home_background"
        private const val KEY_HITOKOTO = "hitokoto_enabled"
        private const val KEY_HEATMAP = "home_heatmap_enabled"
        private const val KEY_HIDE_HOME = "hide_home_enabled"
        private const val KEY_QUICK_RETURN_MODE = "quick_return_mode"
        private const val KEY_TERMS = "terms_accepted"
        private const val KEY_IDENTITY_LIST_ASKED = "identity_list_permission_asked"
        private const val KEY_SMS_ASKED = "sms_permission_asked"
    }
}
