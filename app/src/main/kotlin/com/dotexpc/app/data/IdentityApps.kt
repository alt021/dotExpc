package com.dotexpc.app.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build

/**
 * 身份码快捷入口的应用列表可见性。
 *
 * Android 11+ 查询本机安装了哪些应用需要「应用列表」权限（[Manifest.permission.QUERY_ALL_PACKAGES]）。
 * - 已授权：只显示本机已安装的官方 App 入口；一个都没装时首页入口整体隐藏、取件码页分组也不显示图标。
 * - 未授权：按用户要求默认显示全部入口；点击时照常尝试拉起官方 App，拉不起来由 IdentityLauncher 提示。
 * - Android 10 及以下没有包可见性限制，直接按已安装过滤。
 */
object IdentityApps {
    // 常量会被内联成字符串，在旧系统上引用它没有副作用；真正使用前都有 API 30+ 守卫。
    @Suppress("InlinedApi")
    const val PERMISSION = Manifest.permission.QUERY_ALL_PACKAGES

    /** 当前是否已获得「应用列表」权限；Android 10 及以下视为已授权。 */
    fun hasPermission(context: Context): Boolean =
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            true
        } else {
            context.checkSelfPermission(PERMISSION) == PackageManager.PERMISSION_GRANTED
        }

    /** Android 11+ 且尚未授权时才需要申请。 */
    fun needsPermissionRequest(context: Context): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && !hasPermission(context)

    /** 该官方 App 是否已安装在本机（受当前包可见性 / 应用列表权限影响；含同 App 的其它包名）。 */
    fun isInstalled(context: Context, app: IdentityApp): Boolean =
        (listOf(app.packageName) + app.alternativePackages).any { isPackageInstalled(context, it) }

    private fun isPackageInstalled(context: Context, packageName: String): Boolean {
        val pm = context.packageManager
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getApplicationInfo(packageName, 0)
            }
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        } catch (_: RuntimeException) {
            false
        }
    }

    /**
     * 当前应在界面上显示的身份码入口：
     * 已获应用列表权限时只保留已安装的官方 App；未授权时按用户要求默认显示全部入口，
     * 点击时再尝试拉起，失败由 IdentityLauncher 提示。
     */
    fun visibleApps(context: Context): List<IdentityApp> =
        if (hasPermission(context)) {
            IdentityApp.entries.filter { isInstalled(context, it) }
        } else {
            IdentityApp.entries
        }
}
