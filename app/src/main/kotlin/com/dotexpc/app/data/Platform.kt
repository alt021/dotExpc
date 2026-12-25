package com.dotexpc.app.data

/** 支持的取件平台，以及手动添加时可选、不属于任何平台的「未分类」。顺序即界面与自动归类的优先级顺序。 */
enum class Platform(
    val id: String,
    val title: String,
) {
    TAOBAO(id = "taobao", title = "淘宝"),
    PDD(id = "pdd", title = "拼多多"),
    JD(id = "jd", title = "京东"),
    DOUYIN(id = "douyin", title = "抖音"),
    UNCLASSIFIED(id = "unclassified", title = "未分类"),
    ;

    companion object {
        fun fromId(id: String): Platform? = entries.firstOrNull { it.id == id }
    }
}
