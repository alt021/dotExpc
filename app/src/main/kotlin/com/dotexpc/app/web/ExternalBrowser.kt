package com.dotexpc.app.web

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.browser.customtabs.CustomTabsClient
import androidx.browser.customtabs.CustomTabsIntent

/**
 * 打开外部链接：默认浏览器支持应用内浏览（Custom Tabs）时用它打开，
 * 否则直接跳到浏览器打开对应链接。
 *
 * @return 是否成功交给了浏览器（失败时已经提示用户）。
 */
fun openExternalLink(context: Context, url: String): Boolean {
    val uri = Uri.parse(url)
    val browser = runCatching { CustomTabsClient.getPackageName(context, null) }.getOrNull()
    try {
        if (browser != null) {
            val customTabs = CustomTabsIntent.Builder()
                .setShowTitle(true)
                .build()
            customTabs.intent.setPackage(browser)
            // 外部页面必须开在浏览器自己的任务里：本应用正在 PiP 时若把 Custom Tab 压进同一个
            // 任务，系统小窗显示的就是浏览器页面，点全屏返回的也是浏览器而不是本应用。
            customTabs.intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            customTabs.launchUrl(context, uri)
        } else {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
        return true
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, "未找到可打开链接的浏览器", Toast.LENGTH_SHORT).show()
        return false
    }
}
