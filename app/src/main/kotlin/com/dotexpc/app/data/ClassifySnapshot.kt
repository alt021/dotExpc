package com.dotexpc.app.data

/**
 * 一次分类用的只读快照：只包含「当前分类模式」那一套配置——出库方式模式只带平台关键词，
 * 存放地点模式只带地点关键词，两套配置不会互相影响。
 *
 * @param mode 当前分类模式。
 * @param platformKeywords 出库方式关键词（平台 → 小写关键词列表）。
 * @param locationGroups 存放地点分组（按用户输入行序，每组首词为显示名、其余词为别名）。
 */
data class ClassifySnapshot(
    val mode: ClassifyMode,
    val platformKeywords: Map<Platform, List<String>> = emptyMap(),
    val locationGroups: List<AutoClassify.LocationGroup> = emptyList(),
) {
    /** 当前模式下可配置的类别：出库方式 = 四个平台；存放地点 = 每行首词一个类别（按行顺序）。 */
    val categories: List<PickupCategory> = when (mode) {
        ClassifyMode.OUTBOUND -> AutoClassify.configurable.map { PickupCategory.of(it) }
        ClassifyMode.LOCATION -> locationGroups.map { PickupCategory.location(it.canonical) }
    }

    /** 手动添加下拉框 / 分组的完整类别列表：可配置类别在前，「未分类」固定排最后。 */
    val allCategories: List<PickupCategory> = categories + PickupCategory.Unclassified

    /** 手动添加时默认选中的类别：出库方式为淘宝；存放地点为第一行首词（没有配置则未分类）。 */
    val defaultCategoryId: String get() = allCategories.first().id

    /**
     * 按当前模式的规则给一段文本归类：
     * - 出库方式：按平台关键词命中（淘宝 → 拼多多 → 京东 → 抖音），否则未分类；
     * - 存放地点：每行一组，组内任一称呼命中即归入该行首词对应的类别（行序靠前者优先），否则未分类。
     */
    fun classifyText(text: String): PickupCategory = when (mode) {
        ClassifyMode.OUTBOUND -> PickupCategory.of(AutoClassify.classify(text, platformKeywords))
        ClassifyMode.LOCATION -> AutoClassify.matchLocation(text, locationGroups)
            ?.let { PickupCategory.location(it) } ?: PickupCategory.Unclassified
    }
}
