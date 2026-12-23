package com.dotexpc.app.data

/**
 * 短信自动归类的纯逻辑（不依赖 Android，方便单测）。
 *
 * 用户在「配置自动归类」里为每个类别填写若干关键词（空格分隔）。短信正文里包含某个类别的
 * 任意关键词（忽略大小写）时，该短信识别出的取件码就归入这个类别；都没命中的归入「未分类」。
 * 多个类别同时命中时按 [Platform.entries] 的顺序取靠前的类别（淘宝优先于拼多多）。
 */
object AutoClassify {

    /** 可配置关键词的类别（「未分类」是兜底，不配置关键词）。 */
    val configurable: List<Platform> = listOf(Platform.TAOBAO, Platform.PDD)

    /** 把用户输入的关键词文本按空白（空格、全角空格、制表符、换行）拆成关键词，去重并转小写。 */
    fun parseKeywords(raw: String): List<String> =
        raw.split(Regex("""[\s\u3000]+"""))
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }
            .distinct()

    /**
     * 按关键词把一条短信归类。keywordsByPlatform 的键是类别，值是已解析的关键词列表。
     * 没有任何命中时返回 [Platform.UNCLASSIFIED]。
     */
    fun classify(body: String, keywordsByPlatform: Map<Platform, List<String>>): Platform {
        if (body.isBlank()) return Platform.UNCLASSIFIED
        val lower = body.lowercase()
        for (platform in configurable) {
            val keywords = keywordsByPlatform[platform].orEmpty()
            if (keywords.any { it.isNotEmpty() && lower.contains(it.lowercase()) }) return platform
        }
        return Platform.UNCLASSIFIED
    }
}
