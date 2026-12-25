package com.dotexpc.app.data

/**
 * 短信自动归类的纯逻辑（不依赖 Android，方便单测）。
 *
 * 两种分类模式共用同一套关键词规则：
 * - 出库方式关键词：用户在「归类」里为淘宝 / 拼多多 / 京东 / 抖音分别填写若干关键词（空格分隔）。
 *   短信正文里包含某个平台的任意关键词（忽略大小写）时，识别出的取件码归入该平台；
 *   都没命中的归入「未分类」。多个平台同时命中时按 [Platform.entries] 的顺序取靠前的平台。
 * - 存放地点分类：用户在输入框里**每行写一个类别**——该行用空格分隔的所有词都是同一个类别的
 *   称呼（关键词 / 别名），**行内第一个词**作为这个类别的显示名称（`canonical`）。例如：
 *     地点1 地点1-alt1 地点1-alt2
 *     地点2 地点2-alt1
 *   会得到两个类别「地点1」「地点2」；短信全文只要包含某组内任意一个称呼（忽略大小写），
 *   就归入该组（例如包含「地点1-alt2」的取件码归入「地点1」）。都没命中的归入「未分类」；
 *   同时命中多组时按用户输入的**行顺序**取靠前的一组。若不同行首词相同（忽略大小写），
 *   它们的别名会合到第一次出现的那个同名类别里。
 */
object AutoClassify {

    /**
     * 按存放地点分类的一组规则：
     * @param canonical 显示名称（行内第一个词），类别 id 也由它生成（`location:<小写 canonical>`）。
     * @param keywords 这一组所有可匹配的关键词（包含 canonical 本身及该行其它别名，保留输入原始写法）。
     */
    data class LocationGroup(
        val canonical: String,
        val keywords: List<String>,
    )

    /** 出库方式模式下可配置关键词的平台（「未分类」是兜底，不配置关键词）。 */
    val configurable: List<Platform> = listOf(
        Platform.TAOBAO,
        Platform.PDD,
        Platform.JD,
        Platform.DOUYIN,
    )

    /**
     * 把用户输入的关键词文本按空白（空格、全角空格、制表符、换行）拆成关键词：
     * 保留原始大小写（地点类别的标题用），按小写去重、保留第一次出现的写法。
     */
    fun parseRawKeywords(raw: String): List<String> =
        raw.split(Regex("""[\s\u3000]+"""))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }

    /** 拆成用于匹配的小写关键词列表。 */
    fun parseKeywords(raw: String): List<String> =
        parseRawKeywords(raw).map { it.lowercase() }.distinct()

    /**
     * 解析「按存放地点分类」的输入文本：换行分隔不同类别，空格分隔同一类别的不同称呼，
     * 每行第一个称呼作为类别显示名（[LocationGroup.canonical]）。
     * 空行与只有空白的行忽略；同名首词（忽略大小写）合并进第一次出现的组、补充别名且不重复。
     */
    fun parseLocationGroups(raw: String): List<LocationGroup> {
        val groups = LinkedHashMap<String, LocationGroup>() // 键：首词小写（去重判据）
        for (line in raw.split('\n', '\r')) {
            val names = line.split(Regex("""[ \t\u3000]+"""))
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinctBy { it.lowercase() }
            if (names.isEmpty()) continue
            val canonical = names.first()
            val key = canonical.lowercase()
            val existing = groups[key]
            if (existing == null) {
                groups[key] = LocationGroup(canonical = canonical, keywords = names)
            } else {
                val merged = (existing.keywords + names).distinctBy { it.lowercase() }
                groups[key] = existing.copy(keywords = merged)
            }
        }
        return groups.values.toList()
    }

    /**
     * 出库方式模式：按平台关键词把一条文本归类。keywordsByPlatform 的键是平台，值是已解析的
     * 小写关键词列表。没有任何命中时返回 [Platform.UNCLASSIFIED]。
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

    /**
     * 存放地点模式：按 [groups]（输入行顺序）依次检查每一组的全部关键词（首词 + 同行别名），
     * 组内任意一个关键词在 [text] 中出现（忽略大小写）就归入这一组，返回该组的显示名
     * [LocationGroup.canonical]；都不命中返回 null。多组同时命中时取行序靠前的组。
     */
    fun matchLocation(text: String, groups: List<LocationGroup>): String? {
        if (text.isBlank()) return null
        val lower = text.lowercase()
        for (group in groups) {
            if (group.keywords.any { it.isNotBlank() && lower.contains(it.lowercase()) }) {
                return group.canonical
            }
        }
        return null
    }
}
