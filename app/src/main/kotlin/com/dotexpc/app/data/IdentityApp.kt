package com.dotexpc.app.data

/** 身份码快捷入口里的官方 App（身份码只在它们的官方 App 中打开）。顺序即首页托盘的展示顺序。 */
enum class IdentityApp(
    val label: String,
    val packageName: String,
    /** 同一官方 App 的其它安装包名（如抖音极速版）；它们也算该入口已安装，并可被回退拉起。 */
    val alternativePackages: List<String> = emptyList(),
) {
    TAOBAO("淘宝", "com.taobao.taobao"),
    PDD("拼多多", "com.xunmeng.pinduoduo"),
    CAINIAO("菜鸟", "com.cainiao.wireless"),
    JD("京东", "com.jingdong.app.mall"),
    DOUYIN("抖音", "com.ss.android.ugc.aweme", listOf("com.ss.android.ugc.aweme.lite")),
}
