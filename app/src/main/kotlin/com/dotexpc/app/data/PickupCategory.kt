package com.dotexpc.app.data

/**
 * 取件码的一个分类。
 *
 * - 出库方式分类：[id] 就是 [Platform.id]（taobao / pdd / jd / douyin / unclassified）。
 * - 地点分类：[id] 为 `location:<小写关键词>`，[title] 保留用户输入的原始关键词。
 *
 * 「未分类」两种模式共用，id 恒为 [ID_UNCLASSIFIED]。
 */
data class PickupCategory(
    val id: String,
    val title: String,
) {
    val isUnclassified: Boolean get() = id == ID_UNCLASSIFIED

    companion object {
        const val ID_UNCLASSIFIED = "unclassified"
        const val LOCATION_PREFIX = "location:"

        val Unclassified = PickupCategory(ID_UNCLASSIFIED, "未分类")

        fun of(platform: Platform): PickupCategory = PickupCategory(platform.id, platform.title)

        fun location(keyword: String): PickupCategory =
            PickupCategory(LOCATION_PREFIX + keyword.lowercase(), keyword)

        fun isLocationId(id: String): Boolean = id.startsWith(LOCATION_PREFIX)

        /** 只拿到 id（例如旧数据）时推出一个展示名。 */
        fun titleForId(id: String): String = when {
            id == ID_UNCLASSIFIED -> Unclassified.title
            isLocationId(id) -> id.removePrefix(LOCATION_PREFIX)
            else -> Platform.fromId(id)?.title ?: id
        }
    }
}
