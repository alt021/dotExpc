package com.dotexpc.app.data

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

    var liquidTabBar by mutableStateOf(prefs.getBoolean(KEY_GLASS, false))
        private set

    var homeBackground by mutableStateOf(
        HomeBackground.entries.firstOrNull { it.name == prefs.getString(KEY_HOME_BG, null) }
            ?: HomeBackground.Gradient,
    )
        private set

    var hitokotoEnabled by mutableStateOf(prefs.getBoolean(KEY_HITOKOTO, false))
        private set

    var endfieldTheme by mutableStateOf(prefs.getBoolean(KEY_ENDFIELD, false))
        private set

    /**
     * 主页是否显示待取快递热力图。默认开启：老版本没有这个键，读取时缺省为 true，
     * 所以更新覆盖安装和新装应用的设备首次都是开启状态；只有用户手动关闭才写入 false。
     */
    var homeHeatmapEnabled by mutableStateOf(prefs.getBoolean(KEY_HEATMAP, true))
        private set

    var termsAccepted by mutableStateOf(prefs.getBoolean(KEY_TERMS, false))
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

    fun toggleEndfieldTheme() {
        endfieldTheme = !endfieldTheme
        prefs.edit().putBoolean(KEY_ENDFIELD, endfieldTheme).apply()
    }

    fun toggleHomeHeatmap() {
        homeHeatmapEnabled = !homeHeatmapEnabled
        prefs.edit().putBoolean(KEY_HEATMAP, homeHeatmapEnabled).apply()
    }

    fun acceptTerms() {
        termsAccepted = true
        prefs.edit().putBoolean(KEY_TERMS, true).apply()
    }

    fun resetTerms() {
        termsAccepted = false
        prefs.edit().putBoolean(KEY_TERMS, false).apply()
    }

    private companion object {
        const val PREFS = "settings"
        const val KEY_THEME = "theme_mode"
        const val KEY_ICONS = "tab_icon_style"
        const val KEY_GLASS = "liquid_tab_bar"
        const val KEY_HOME_BG = "home_background"
        const val KEY_HITOKOTO = "hitokoto_enabled"
        const val KEY_ENDFIELD = "endfield_theme"
        const val KEY_HEATMAP = "home_heatmap_enabled"
        const val KEY_TERMS = "terms_accepted"
        const val KEY_IDENTITY_LIST_ASKED = "identity_list_permission_asked"
        const val KEY_SMS_ASKED = "sms_permission_asked"
    }
}
