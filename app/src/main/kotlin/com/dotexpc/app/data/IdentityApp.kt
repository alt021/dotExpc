package com.dotexpc.app.data

/** 身份码快捷入口里的官方 App（身份码只在它们的官方 App 中打开）。顺序即首页托盘的展示顺序。 */
enum class IdentityApp(
    val label: String,
    val packageName: String,
) {
    TAOBAO("淘宝", "com.taobao.taobao"),
    PDD("拼多多", "com.xunmeng.pinduoduo"),
    CAINIAO("菜鸟", "com.cainiao.wireless"),
}
