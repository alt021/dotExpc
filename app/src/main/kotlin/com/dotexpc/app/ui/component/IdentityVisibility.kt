package com.dotexpc.app.ui.component

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.dotexpc.app.data.AppSettings
import com.dotexpc.app.data.IdentityApp
import com.dotexpc.app.data.IdentityApps

/**
 * 身份码快捷入口的「应用列表」权限状态与当前可见入口。
 *
 * - 首次使用身份码入口时（用户同意使用须知后，或升级到带此功能版本的首次启动）申请
 *   Android 11+ 的「应用列表」权限（[android.Manifest.permission.QUERY_ALL_PACKAGES]）。
 * - 授权后只显示已安装官方 App 的入口；一个都没装时 [rememberIdentityVisibility] 返回空，
 *   首页托盘入口隐藏、取件码页分组也不显示图标。
 * - 用户不授权时默认显示全部入口；点击时照常尝试拉起官方 App，并提示确认是否已安装。
 * - 回到前台时重新读取权限与列表，用户去系统设置里改过授权后界面即时更新。
 */
@Composable
fun rememberIdentityVisibility(settings: AppSettings): List<IdentityApp> {
    val context = LocalContext.current
    var permissionGranted by remember { mutableStateOf(IdentityApps.hasPermission(context)) }
    var apps by remember { mutableStateOf(IdentityApps.visibleApps(context)) }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) {
        permissionGranted = IdentityApps.hasPermission(context)
        apps = IdentityApps.visibleApps(context)
        settings.markIdentityListPermissionAsked()
    }

    // 权限结果在回调里刷新；此外每次回到前台也重新读一遍，覆盖用户去系统设置里改授权的情况。
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permissionGranted = IdentityApps.hasPermission(context)
                apps = IdentityApps.visibleApps(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // 初次使用时尝试申请一次；用户拒绝后不再反复打扰，但他仍可在系统设置里手动开启。
    LaunchedEffect(settings.termsAccepted, permissionGranted) {
        if (settings.termsAccepted && !permissionGranted && IdentityApps.needsPermissionRequest(context) &&
            !settings.identityListPermissionAsked
        ) {
            settings.markIdentityListPermissionAsked()
            launcher.launch(IdentityApps.PERMISSION)
        }
    }
    return apps
}
