package com.dotexpc.app.pip

import android.content.ActivityNotFoundException
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.dotexpc.app.MainActivity
import com.dotexpc.app.R

/**
 * Android 16+ 的「快捷返回」Live 更新（Live Updates / 实况通知）。
 *
 * 参照 Google 官方文档《Create live update notifications》与官方 platform-samples：
 * - Manifest 声明非运行时权限 `POST_PROMOTED_NOTIFICATIONS`；
 * - 通知使用 [NotificationCompat.ProgressStyle]（符合 Live 更新样式白名单，不使用 RemoteViews）；
 * - `setRequestPromotedOngoing(true)` + `setOngoing(true)`，提供 contentTitle；
 * - 不设 groupSummary、不设 colorized(true)，渠道重要性为 `IMPORTANCE_DEFAULT`（非 MIN）；
 * - 状态栏胶囊文字用 `setShortCriticalText("快捷返回")`（少于 7 个字可完整显示）；
 * - 发之前用 `NotificationManagerCompat.canPostPromotedNotifications()` 检查系统是否允许提升；
 *   另加 `setDeleteIntent`：用户手动划掉 / 关闭通知后不再自动重发（遵循官方 Dismissal 建议）。
 *
 * 使用场景：用户在本应用点了身份码快捷入口、跳到官方 App 展码时，本应用发一条持续进行中的
 * Live 更新，让用户在状态栏胶囊 / 锁屏 / 通知栏随时一键返回 dotExpc。
 */
object QuickReturnLiveNotification {
    private const val CHANNEL_ID = "quick_return_live"
    private const val CHANNEL_NAME = "快捷返回 Live 通知"
    const val NOTIFICATION_ID = 16036

    private const val ACTION_RETURN = "com.dotexpc.app.action.LIVE_RETURN"
    private const val ACTION_CLOSE = "com.dotexpc.app.action.LIVE_CLOSE"

    /** 外部 Intent 带这个 extra 时，MainActivity 只负责消费并撤掉 Live 通知（用于 PendingIntent 回调标记）。 */
    const val EXTRA_FROM_LIVE_NOTIFICATION = "from_live_notification"

    /** 当前设备是否具备 Live Updates（Android 16 / API 36+）。 */
    val isSdkSupported: Boolean
        get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA

    /** 运行时通知权限（Android 13+）是否已授予。 */
    fun areNotificationsEnabled(context: Context): Boolean =
        NotificationManagerCompat.from(context).areNotificationsEnabled()

    /** 系统是否允许本应用把通知提升为 Live 更新（用户可能在系统设置里关掉了「实时更新」）。 */
    fun canPostPromoted(context: Context): Boolean {
        if (!isSdkSupported) return false
        return runCatching {
            NotificationManagerCompat.from(context).canPostPromotedNotifications()
        }.getOrDefault(false)
    }

    /** Live 通知当前是否可以完整生效（系统版本达标 + 通知已开启 + Live 提升权限已允许）。 */
    fun canPostLiveNotification(context: Context): Boolean =
        isSdkSupported && areNotificationsEnabled(context) && canPostPromoted(context)

    /** 确保通知渠道已创建；渠道重要性用 DEFAULT（官方文档：不能是 IMPORTANCE_MIN）。 */
    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val channel = NotificationChannel(CHANNEL_ID, CHANNEL_NAME, NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = "打开官方 App 身份码时，在状态栏胶囊与通知栏提供快捷返回入口"
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
        }
        manager.createNotificationChannel(channel)
    }

    /**
     * 发布一条快捷返回 Live 更新。成功提交返回 true；失败（无权限或系统拒绝）返回 false。
     * @param appLabel 刚打开的官方 App 名称（例如「淘宝」），用于展示用户当前正在进行的活动。
     */
    fun show(context: Context, appLabel: String): Boolean {
        if (!isSdkSupported) return false
        ensureChannel(context)
        return try {
            val returnPi = PendingIntent.getActivity(
                context,
                1,
                Intent(context, MainActivity::class.java).apply {
                    action = ACTION_RETURN
                    addFlags(
                        Intent.FLAG_ACTIVITY_SINGLE_TOP or
                            Intent.FLAG_ACTIVITY_CLEAR_TOP or
                            Intent.FLAG_ACTIVITY_REORDER_TO_FRONT,
                    )
                    putExtra(EXTRA_FROM_LIVE_NOTIFICATION, true)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val closePi = PendingIntent.getBroadcast(
                context,
                2,
                Intent(context, QuickReturnDismissReceiver::class.java).setAction(ACTION_CLOSE),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            // 不带进度条的 BigTextStyle（Live 更新允许 BigTextStyle）：
            // - 收起态：contentTitle 不变、副文本 contentText = 「点此返回」，右侧 largeIcon 为软件图标（蓝底白快递盒）；
            // - 展开态：主文本 setBigContentTitle 保持原标题不变，副文本 bigText = 「点此返回dotExpc」。
            val title = "身份码 · $appLabel"
            val largeIcon = buildAppIconLargeIcon(context)
            val bigTextStyle = NotificationCompat.BigTextStyle()
                .setBigContentTitle(title)
                .bigText("点此返回dotExpc")

            val builder = NotificationCompat.Builder(context, CHANNEL_ID)
                // 小图标直接使用软件图标里的快递盒（系统会按状态栏要求自动着色）；
                // largeIcon 用蓝底白快递盒，颜色与软件启动器图标一致。
                .setSmallIcon(R.drawable.ic_parcel)
                .setLargeIcon(largeIcon)
                .setContentTitle(title)
                .setContentText("点此返回")
                .setOngoing(true)
                .setAutoCancel(false)
                .setColorized(false)
                .setOnlyAlertOnce(true)
                .setShowWhen(false)
                .setContentIntent(returnPi)
                .setDeleteIntent(closePi)
                .setStyle(bigTextStyle)
                .addAction(0, "返回 dotExpc", returnPi)
                .addAction(0, "关闭", closePi)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
                builder.setRequestPromotedOngoing(true)
                    .setShortCriticalText("快捷返回")
            }

            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, builder.build())
            true
        } catch (_: SecurityException) {
            false
        } catch (_: RuntimeException) {
            false
        }
    }

    /**
     * 与软件启动器图标一致的大图标（右侧 largeIcon）：#3482FF 蓝色圆角方块底 + 白色快递盒（ic_parcel 矢量）。
     * 用 Bitmap 绘制，避免自适应图标在通知右侧被裁成圆形时的内边距差异。
     */
    private fun buildAppIconLargeIcon(context: Context): Bitmap {
        val sizePx = 96
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.color = Color_parseLauncherBlue()
        val r = sizePx * 0.22f
        canvas.drawRoundRect(RectF(0f, 0f, sizePx.toFloat(), sizePx.toFloat()), r, r, paint)
        // 复用 ic_parcel 矢量（pathData 与软件图标前景完全相同的快递盒）。
        val drawable = context.getDrawable(R.drawable.ic_parcel)
        if (drawable != null) {
            val pad = (sizePx * 0.22f).toInt()
            drawable.setBounds(pad, pad, sizePx - pad, sizePx - pad)
            drawable.draw(canvas)
        }
        return bmp
    }

    private fun Color_parseLauncherBlue(): Int = android.graphics.Color.rgb(0x34, 0x82, 0xFF)

    /** 撤掉快捷返回 Live 通知（回到全屏、用户关闭或切回 PiP 模式时调用）。 */
    fun dismiss(context: Context) {
        runCatching {
            NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
        }
    }

    /** 判断 Intent 是否是「从 Live 通知点返回」或「只关闭通知」的回调。 */
    fun isReturnIntent(intent: Intent?): Boolean =
        intent?.action == ACTION_RETURN || intent?.getBooleanExtra(EXTRA_FROM_LIVE_NOTIFICATION, false) == true

    /** 打开系统「Live 更新 / 实时更新」提升权限设置页；部分 OEM 无此页面时捕获异常。 */
    fun openPromotionSettings(context: Context): Boolean {
        if (!isSdkSupported) return false
        return try {
            context.startActivity(
                Intent(Settings.ACTION_APP_NOTIFICATION_PROMOTION_SETTINGS).apply {
                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                },
            )
            true
        } catch (_: ActivityNotFoundException) {
            openAppNotificationSettings(context)
        } catch (_: RuntimeException) {
            false
        }
    }

    /** 打开本应用的系统通知设置页（用户可开启通知权限）。 */
    fun openAppNotificationSettings(context: Context): Boolean = try {
        context.startActivity(
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
        )
        true
    } catch (_: RuntimeException) {
        false
    }
}

/** 「关闭」按钮与 `setDeleteIntent` 共用的广播接收器：只撤通知、不拉起 Activity。 */
class QuickReturnDismissReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        QuickReturnLiveNotification.dismiss(context)
    }
}
