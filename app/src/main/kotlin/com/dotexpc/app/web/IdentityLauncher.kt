package com.dotexpc.app.web

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.dotexpc.app.data.IdentityApp
import com.dotexpc.app.data.IdentityApps
import com.dotexpc.app.pip.QuickReturnPip

/**
 * 官方 App 的身份码入口。
 *
 * 身份码只在官方 App 里打开：本应用不内置 WebView 或身份码页面，也不再用浏览器兜底。
 * 下面的深链都是各 App 对外暴露的标准入口（公开 scheme），属于正常的互操作调用。
 * - 已授权「应用列表」：入口只对已安装的官方 App 显示；点击时若仍拉不起来，提示用户确认已安装。
 * - 未授权：默认显示全部入口；点击时照常尝试拉起该官方 App，并提示「已尝试打开 请确认已安装该应用」。
 *
 * 深链 Intent 统一带 [DEEPLINK_INTENT_FLAGS]：目标 App 已驻留后台时，只加 NEW_TASK 会把旧任务
 * 直接切到前台，深链被忽略，于是只能停在 App 原来的页面；再加 CLEAR_TOP 才会清掉路由页上方的
 * 旧页面、把新深链重新交给路由页处理，从而直达身份码页面（与 pickupcode 的
 * TaobaoDeepLinkLauncher.buildDeepLinkIntent 同一套做法）。
 *
 * 只要系统允许本应用使用画中画，跳走时本应用会缩成一个「点击返回」的 PiP 小窗（快捷返回）；
 * Android 12+ 使用系统自动进入 PiP（任务切换时由系统缩窗），Android 8.0–11 先显式进入再跳转。
 */
fun openIdentityCode(context: Context, app: IdentityApp) {
    // 已授权但该 App 实际未安装（入口本应隐藏，这里兜底）：不进入 PiP，也不打开浏览器。
    if (IdentityApps.hasPermission(context) && !IdentityApps.isInstalled(context, app)) {
        Toast.makeText(context, IDENTITY_NOT_OPENED_TOAST, Toast.LENGTH_SHORT).show()
        return
    }

    val launch: () -> Unit = {
        val opened = when (app) {
            IdentityApp.TAOBAO -> openTaobao(context)
            IdentityApp.PDD -> openPdd(context)
            IdentityApp.CAINIAO -> openCainiao(context)
            IdentityApp.JD -> openJd(context)
            IdentityApp.DOUYIN -> openDouyin(context)
        }
        if (!opened) {
            // 什么都没能打开：撤销预约的自动进入 PiP（已进入的话回到全屏），并提示。
            QuickReturnPip.onLaunchFailed(context)
            Toast.makeText(context, IDENTITY_NOT_OPENED_TOAST, Toast.LENGTH_SHORT).show()
        } else if (!IdentityApps.hasPermission(context)) {
            // 未授权时无法确认是否真的安装，因此每次使用都提示确认。
            Toast.makeText(context, IDENTITY_NOT_OPENED_TOAST, Toast.LENGTH_SHORT).show()
        }
    }
    // Android 12+ 由系统在任务切换时自动缩成 PiP，本应用直接在前台打开官方 App；
    // Android 8.0–11 仍走「先进入 PiP、进入后再跳转」。细节见 QuickReturnPip.openWithQuickReturn。
    QuickReturnPip.openWithQuickReturn(context) { launch() }
}

/** 未授权应用列表、或尝试拉起官方 App 失败时的统一提示。 */
const val IDENTITY_NOT_OPENED_TOAST = "已尝试打开 请确认已安装该应用"

/**
 * 深链 Intent 的启动标志：
 * - NEW_TASK：从本应用（及 PiP 小窗）拉起独立的第三方任务。
 * - CLEAR_TOP：目标 App 已在后台时，把其任务栈中路由页上方的旧页面清掉，并把新深链重新交给
 *   路由页，让它按 h5Url 重新打开身份码页面；否则只会把旧任务原样切到前台。
 */
private const val DEEPLINK_INTENT_FLAGS =
    Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP

/** 淘宝身份码：官方 H5 的入口地址，由淘宝 App 内的容器打开。 */
private const val TAOBAO_IDENTITY_WEB =
    "https://pages-fast.m.taobao.com/wow/z/uniapp/1011717/last-mile-fe/end-collect-platform/identity-code"

/** 菜鸟身份码（淘宝 App 内嵌的菜鸟页面）。 */
private const val CAINIAO_IDENTITY_WEB =
    "https://market.m.taobao.com/app/cn-yz/multi-activity/authCode.html"

private const val TAOBAO_PACKAGE = "com.taobao.taobao"
private const val JD_PACKAGE = "com.jingdong.app.mall"
private const val PDD_PACKAGE = "com.xunmeng.pinduoduo"
private const val CAINIAO_PACKAGE = "com.cainiao.wireless"
private const val DOUYIN_PACKAGE = "com.ss.android.ugc.aweme"
private const val DOUYIN_LITE_PACKAGE = "com.ss.android.ugc.aweme.lite"

/**
 * 与 pickupcode 对齐的深链：
 * - 淘宝：`taobao://m.taobao.com/tbopen/index.html?h5Url=<官方身份码 H5>`（h5Url 不额外编码，原样透传）。
 * - 菜鸟身份码：`tbopen://m.taobao.com/tbopen/index.html?h5Url=<官方菜鸟身份码 H5>`，由淘宝 App 的容器承载。
 * - 拼多多：`pinduoduo://com.xunmeng.pinduoduo/mdkd/package`（取件码/身份码页）。
 */
private const val TAOBAO_IDENTITY_DEEPLINK =
    "taobao://m.taobao.com/tbopen/index.html?h5Url=$TAOBAO_IDENTITY_WEB"
private const val TAOBAO_TBOPEN_IDENTITY_DEEPLINK =
    "tbopen://m.taobao.com/tbopen/index.html?h5Url=$TAOBAO_IDENTITY_WEB"
private const val CAINIAO_IDENTITY_DEEPLINK =
    "tbopen://m.taobao.com/tbopen/index.html?h5Url=$CAINIAO_IDENTITY_WEB"
private const val CAINIAO_TAOBAO_IDENTITY_DEEPLINK =
    "taobao://m.taobao.com/tbopen/index.html?h5Url=$CAINIAO_IDENTITY_WEB"
private const val PDD_IDENTITY_DEEPLINK =
    "pinduoduo://com.xunmeng.pinduoduo/mdkd/package"

// 京东驿站的官方身份码 H5（与 pickupcode 等开源项目使用同一个入口）。
private const val JD_IDENTITY_DEEPLINK =
    "openapp.jdmobile://virtual?params=%7B%22category%22%3A%22jump%22%2C%22des%22%3A%22m%22%2C%22url%22%3A%22https%3A%2F%2Fconvenient-h5.jd.com%2FidentityCode%3Fchannel%3Dxueshengjirukou%22%7D"
// 京东订单列表（身份码深链失效时的次选，再不行就打开京东首页）。
private const val JD_ORDER_DEEPLINK =
    "openapp.jdmobile://virtual?params=%7B%22category%22%3A%22jump%22%2C%22des%22%3A%22orderlist%22%7D"
// 抖音商城订单列表（展示待收货、物流与取件码）；正版与极速版各自使用自己的 scheme。
private const val DOUYIN_ORDER_DEEPLINK = "snssdk1128://ecom_order_list"
private const val DOUYIN_LITE_ORDER_DEEPLINK = "snssdk2329://ecom_order_list"
private const val DOUYIN_WALLET_DEEPLINK = "snssdk1128://wallet"
private const val DOUYIN_LITE_WALLET_DEEPLINK = "snssdk2329://wallet"

/** 深链目标：uri 与可选的限定包名（null 表示交给系统解析，但必须由对应的官方 App 接管）。 */
private data class DeepLink(val uri: String, val targetPackage: String?)

private fun openTaobao(context: Context): Boolean {
    val links = listOf(
        // pickupcode 的主入口：原样 h5Url。
        DeepLink(TAOBAO_IDENTITY_DEEPLINK, TAOBAO_PACKAGE),
        // 旧版用过的 tbopen 入口：带 x-ssr 参数、URL 编码后的 h5Url。
        DeepLink(
            "tbopen://m.taobao.com/tbopen/index.html?h5Url=" +
                Uri.encode("$TAOBAO_IDENTITY_WEB?x-ssr=true"),
            TAOBAO_PACKAGE,
        ),
        DeepLink(TAOBAO_TBOPEN_IDENTITY_DEEPLINK, TAOBAO_PACKAGE),
    )
    if (tryDeepLinks(context, links, emptySet())) return true
    // 深链在部分版本上可能不认：只把淘宝 App 打开到首页，不在本应用或浏览器里代替它。
    return launchApp(context, TAOBAO_PACKAGE)
}

private fun openPdd(context: Context): Boolean {
    val links = listOf(
        // 旧版入口：带 tab=ID_CODE 直达身份码页（原样保留，确保拼多多深链仍落在身份码页）。
        DeepLink("$PDD_IDENTITY_DEEPLINK?tab=ID_CODE&entry_source=11", PDD_PACKAGE),
        DeepLink("$PDD_IDENTITY_DEEPLINK?tab=ID_CODE", PDD_PACKAGE),
        // pickupcode 的入口：取件码/身份码页面（身份码是其中一栏）。
        DeepLink(PDD_IDENTITY_DEEPLINK, PDD_PACKAGE),
        // 个别 ROM 上 setPackage 会被拒绝：不带包名再试一次，但仅当解析结果确实是官方拼多多。
        DeepLink(PDD_IDENTITY_DEEPLINK, null),
    )
    if (tryDeepLinks(context, links, setOf(PDD_PACKAGE))) return true
    return launchApp(context, PDD_PACKAGE)
}

/**
 * 菜鸟身份码的官方入口由淘宝 App 里的菜鸟页面承载（参考 pickupcode 的路由）。
 * 淘宝深链都失败时，才退回菜鸟 App 首页，再退回淘宝 App 首页。
 */
private fun openCainiao(context: Context): Boolean {
    val links = listOf(
        DeepLink(CAINIAO_IDENTITY_DEEPLINK, TAOBAO_PACKAGE),
        DeepLink(CAINIAO_TAOBAO_IDENTITY_DEEPLINK, TAOBAO_PACKAGE),
    )
    if (tryDeepLinks(context, links, emptySet())) return true
    return launchApp(context, CAINIAO_PACKAGE) || launchApp(context, TAOBAO_PACKAGE)
}

/**
 * 京东身份码：先试京东官方身份码页，再退订单列表与京东首页。
 * 不带包名的兜底只允许由京东 App 解析，避免被浏览器或其它 App 接管。
 */
private fun openJd(context: Context): Boolean {
    val links = listOf(
        DeepLink(JD_IDENTITY_DEEPLINK, JD_PACKAGE),
        DeepLink(JD_IDENTITY_DEEPLINK, null),
        DeepLink(JD_ORDER_DEEPLINK, JD_PACKAGE),
    )
    if (tryDeepLinks(context, links, setOf(JD_PACKAGE))) return true
    return launchApp(context, JD_PACKAGE)
}

/**
 * 抖音（含极速版）：抖音没有独立公开的身份码页面，取件码在商城订单的物流详情里展示，
 * 所以直达抖音商城订单列表；单条深链拉不起来时依次试极速版、钱包里的我的快递、App 首页。
 * 不带包名的兜底只允许由抖音或抖音极速版解析。
 */
private fun openDouyin(context: Context): Boolean {
    val links = listOf(
        DeepLink(DOUYIN_ORDER_DEEPLINK, DOUYIN_PACKAGE),
        DeepLink(DOUYIN_LITE_ORDER_DEEPLINK, DOUYIN_LITE_PACKAGE),
        DeepLink(DOUYIN_ORDER_DEEPLINK, DOUYIN_LITE_PACKAGE),
        DeepLink(DOUYIN_WALLET_DEEPLINK, DOUYIN_PACKAGE),
        DeepLink(DOUYIN_LITE_WALLET_DEEPLINK, DOUYIN_LITE_PACKAGE),
        DeepLink(DOUYIN_ORDER_DEEPLINK, null),
    )
    if (tryDeepLinks(context, links, setOf(DOUYIN_PACKAGE, DOUYIN_LITE_PACKAGE))) return true
    return launchApp(context, DOUYIN_PACKAGE) || launchApp(context, DOUYIN_LITE_PACKAGE)
}

/**
 * 构造深链 Intent：`ACTION_VIEW` + 可选的限定包名 + [DEEPLINK_INTENT_FLAGS]。
 * 与 pickupcode 的 `buildDeepLinkIntent` 保持同一套标志。
 */
private fun buildDeepLinkIntent(uriString: String, targetPackage: String?): Intent =
    Intent(Intent.ACTION_VIEW, Uri.parse(uriString)).apply {
        if (!targetPackage.isNullOrBlank()) setPackage(targetPackage)
        addFlags(DEEPLINK_INTENT_FLAGS)
    }

/**
 * 逐个尝试深链；抛异常（未安装 / 无 Activity 处理 / 被系统拒绝）就试下一个。
 * 不带包名的兜底只允许解析到 [allowedUnscopedPackages] 里的官方 App，避免被浏览器或其它 App 接管。
 */
private fun tryDeepLinks(
    context: Context,
    links: List<DeepLink>,
    allowedUnscopedPackages: Set<String>,
): Boolean {
    for (link in links) {
        val intent = buildDeepLinkIntent(link.uri, link.targetPackage)
        if (link.targetPackage == null &&
            allowedUnscopedPackages.none { resolvesToPackage(context, intent, it) }
        ) {
            continue
        }
        try {
            context.startActivity(intent)
            return true
        } catch (_: ActivityNotFoundException) {
        } catch (_: SecurityException) {
        }
    }
    return false
}

/** 解析成功且落在指定的官方 App 内才返回 true。 */
private fun resolvesToPackage(context: Context, intent: Intent, expectedPackage: String): Boolean {
    return try {
        val resolved = context.packageManager.resolveActivity(intent, 0) ?: return false
        resolved.activityInfo?.packageName == expectedPackage
    } catch (_: RuntimeException) {
        false
    }
}

/** 深链在部分版本上可能不认：只把目标 App 打开到首页，不在本应用里代替它。 */
private fun launchApp(context: Context, packageName: String): Boolean {
    val launch = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
    launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    return try {
        context.startActivity(launch)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }
}
