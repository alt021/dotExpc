package com.dotexpc.app.pip

import android.app.Activity
import android.app.AppOpsManager
import android.app.PictureInPictureParams
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.util.Rational

/**
 * 「快捷返回」画中画（PiP）。
 *
 * 用户通过本应用打开身份码（跳到官方 App 的取件码页）时，本应用先缩成一个 PiP 小窗
 * 浮在官方 App 上方，小窗里是蓝底的应用图标与「点击返回」。返回只使用系统 PiP 默认
 * 提供的全屏按钮（Android 12+ 单击小窗后出现），不再向系统注册额外的动作按钮。
 *

 * 没有应用内开关：功能默认开启，唯一生效条件是 Android 系统本身允许本应用使用 PiP：
 * - 设备/系统支持 PiP 特性（[PackageManager.FEATURE_PICTURE_IN_PICTURE]）；
 * - 系统设置里的本应用「画中画」权限为允许（AppOps OPSTR_PICTURE_IN_PICTURE）。
 * 用户在系统设置里关掉画中画权限后，这里会直接判定为不可用，入口同时自动停用，
 * 行为退化为「直接打开官方 App」，不做任何提示。
 */
object QuickReturnPip {
    /** 进入 PiP 之后才执行的一次性动作（打开官方 App），只在主线程读写。 */
    private var pendingAfterEnter: (() -> Unit)? = null

    /** 每次预约递增，旧的兜底回调据此失效。 */
    private var pendingToken = 0

    /**
     * 进入 PiP 的兜底：部分系统上 onPictureInPictureModeChanged 可能不会在预期时间内到达，
     * 预约后最多等 [ENTER_FALLBACK_MS] 毫秒，仍未触发就直接执行跳转，不让用户在入口上点空。
     */
    private const val ENTER_FALLBACK_MS = 600L
    private val mainHandler by lazy { Handler(Looper.getMainLooper()) }

    /** 当前是否允许使用 PiP：系统支持 + 用户在系统设置里没有关掉本应用的画中画权限。 */
    fun isAvailable(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        val packageManager = context.packageManager
        if (!packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)) return false
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
        val mode = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                @Suppress("DEPRECATION")
                appOps.unsafeCheckOpNoThrow(
                    AppOpsManager.OPSTR_PICTURE_IN_PICTURE,
                    Process.myUid(),
                    context.packageName,
                )
            } else {
                @Suppress("DEPRECATION")
                appOps.checkOpNoThrow(
                    AppOpsManager.OPSTR_PICTURE_IN_PICTURE,
                    Process.myUid(),
                    context.packageName,
                )
            }
        } catch (_: SecurityException) {
            AppOpsManager.MODE_ERRORED
        } catch (_: RuntimeException) {
            AppOpsManager.MODE_ERRORED
        }
        // 默认状态（MODE_DEFAULT）等同允许：只有系统里被显式改成「不允许」才算停用。
        return mode == AppOpsManager.MODE_ALLOWED || mode == AppOpsManager.MODE_DEFAULT
    }

    /**
     * 快捷入口的统一入口：先把「快捷返回」准备好，再执行 [launch]（打开官方 App 或浏览器）。
     *
     * Android 12+（API 31）使用官方的自动进入 PiP（setAutoEnterEnabled）：
     * 先把参数设成「离开应用时自动进入 PiP」，然后在前台直接 startActivity 打开官方 App；
     * 系统在任务切换时自动把本应用缩成小窗。这样不依赖从后台启动 Activity，
     * 不会被 Android 15/16+ 的背景启动限制（BAL）拦掉（Android 16 上显式先缩窗再 startActivity 会被 BAL_BLOCK）。
     * 打开失败时调用 [onLaunchFailed] 撤销自动进入并回到全屏。
     *
     * Android 8.0–11 没有自动进入：显式 enterPictureInPictureMode，进入后（或兜底超时后）再执行 [launch]。
     */
    fun openWithQuickReturn(context: Context, launch: () -> Unit) {
        val activity = context.findActivity()
        if (activity == null || activity.isFinishing || activity.isDestroyed) {
            launch()
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            // 允许就预约自动进入；无论预约是否成功都照常打开官方 App（失败时由 onLaunchFailed 撤销）。
            if (isAvailable(activity)) armAutoEnter(activity)
            launch()
            return
        }
        if (enterFrom(activity)) {
            runAfterEntered(launch)
        } else {
            launch()
        }
    }

    /**
     * 预约自动进入 PiP：设置 autoEnterEnabled=true 的 PiP 参数。系统随即在用户离开本应用
     * （包括我们马上打开官方 App 导致的任务切换）时自动把本应用缩成小窗。
     */
    private fun armAutoEnter(activity: Activity): Boolean = try {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return false
        if (activity.isInPictureInPictureMode) return false
        activity.setPictureInPictureParams(buildParams(autoEnter = true))
        true
    } catch (_: IllegalStateException) {
        false
    } catch (_: RuntimeException) {
        false
    }

    /** 回到全屏后撤销自动进入：再按 Home 键离开应用时不会自动缩成小窗。 */
    fun disarmAutoEnter(activity: Activity) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        if (activity.isFinishing || activity.isDestroyed) return
        if (activity.isInPictureInPictureMode) return
        try {
            activity.setPictureInPictureParams(buildParams(autoEnter = false))
        } catch (_: IllegalStateException) {
        } catch (_: RuntimeException) {
        }
    }

    /**
     * 官方 App / 浏览器全部没能打开：撤销刚才预约的自动进入；如果已经因旧路径进入 PiP，
     * 则把应用带回全屏，不把用户困在没有任何内容可打开的小窗里。
     */
    fun onLaunchFailed(context: Context) {
        val activity = context.findActivity()
        if (activity != null) disarmAutoEnter(activity)
        if (isInPip(context)) returnToApp(context)
    }

    /**
     * Android 8.0–11 的显式进入：允许就立刻把当前 Activity 缩成 PiP 并返回 true；
     * 不允许、设备不支持、或系统拒绝进入时返回 false，调用方照常打开官方 App。
     */
    private fun enterFrom(activity: Activity): Boolean {
        if (activity.isFinishing || activity.isDestroyed) return false
        if (!isAvailable(activity)) return false
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) return false
        if (activity.isInPictureInPictureMode) return false
        return try {
            activity.enterPictureInPictureMode(buildParams(autoEnter = false))
        } catch (_: IllegalStateException) {
            false
        } catch (_: RuntimeException) {
            false
        }
    }

    /** 预约「真正进入 PiP 之后」才执行的动作；Activity 在 onPictureInPictureModeChanged(true) 里触发它。 */
    fun runAfterEntered(action: () -> Unit) {
        pendingAfterEnter = action
        val token = ++pendingToken
        mainHandler.postDelayed({
            if (pendingToken == token) dispatchPending()
        }, ENTER_FALLBACK_MS)
    }

    /** Activity 确认已进入 PiP 时调用，执行预约的动作（打开官方 App）。 */
    fun dispatchPending() {
        val action = pendingAfterEnter
        pendingAfterEnter = null
        pendingToken++
        action?.invoke()
    }


    /** 当前是否处于 PiP 小窗（Activity 不存在时视为否）。 */
    fun isInPip(context: Context): Boolean =
        context.findActivity()?.isInPictureInPictureMode == true

    /** 把本应用带回前台（全屏），复用主任务，不会新开 Activity 实例。 */
    fun returnToApp(context: Context): Boolean = try {
        context.startActivity(returnToAppIntent(context).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (_: RuntimeException) {
        false
    }

    /**
     * PiP 进入参数：只设置纵横比，不注册任何 actions。
     * 返回完全交给系统 PiP 控制层默认提供的「全屏」按钮（Android 12+ 单击小窗可见）。
     */
    private fun buildParams(autoEnter: Boolean): PictureInPictureParams {
        val builder = PictureInPictureParams.Builder()
            // 纵向 9:16：AOSP PipBoundsAlgorithm.getSizeForAspectRatio 在 supported range 里
            // 面积最小时的最窄纵横比（比例到 0.5625 为止短边取最小值，再变窄面积反而变大）。
            .setAspectRatio(Rational(9, 16))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            // 官方建议非视频内容关闭无缝缩放：内容是蓝底 + 矢量图标 + 文字，直接缩放即可。
            builder.setSeamlessResizeEnabled(false)
            // 只有从快捷入口跳走的这一次才自动进入 PiP；回到全屏后由 disarmAutoEnter 关掉。
            builder.setAutoEnterEnabled(autoEnter)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            builder.setTitle("点击返回")
        }
        return builder.build()
    }

    private fun returnToAppIntent(context: Context): Intent =
        Intent(context, com.dotexpc.app.MainActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_REORDER_TO_FRONT,
            )
        }
}


/** 从 Compose 的 LocalContext 一路向上找到宿主 Activity（可能被 ContextWrapper 包了一层）。 */
private fun Context.findActivity(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}
