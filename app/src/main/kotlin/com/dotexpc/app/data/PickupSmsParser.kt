package com.dotexpc.app.data

/**
 * 从短信正文里识别取件码与取件位置（纯函数，不依赖 Android，方便单测）。
 *
 * 规则来自真机上最近短信的实测样本（PLQ110，2026-12 导出的收件箱）：
 * - 菜鸟驿站：`【菜鸟驿站】您有1个包裹已到石家庄学院南校区菜鸟驿站，请凭6-1-7101取件`
 * - 圆通/韵达/中通/多多代收点：`【圆通快递】凭34-5-1286到石家庄学院物流中心取尾号9648包裹`
 * - 欢猫驿站：`【欢猫驿站】您的韵达快递包裹已到石家庄学院南校区快递服务中心，请凭44-6-1114取件`
 * - 兔喜生活：`【兔喜生活】您有包裹已到达石家庄学院店，取件码为42-4-0996，地址:珠峰大街288号快递服务中心`
 * - 中通（带地址）：`【中通快递】包裹已到石家庄学院物流中心，请22:02前凭40-4-0450取，地址：石家庄学院南校区果趣超市后侧`
 * - 菜鸟多码：`【菜鸟驿站】请凭25-4-2414, 25-3-2312到石家庄学院南校区菜鸟驿站取件`
 * - 韵达（带地址）：`【韵达快递】包裹已到石家庄物流中心，请20:00前凭71-3-0097取，地址：珠峰大街288号石家庄学院南校区`
 *
 * 识别两种取件码：
 * 1. `XX-X-XXXX`（第一段 1–3 位、第二段 1–2 位、第三段 4 位数字，段间为 ASCII 连字符或全角横线/破折号）；
 * 2. 纯 6 位数字（如 `010953`、`930923`）：只在与取件有关的语境里才认——
 *    紧跟「取件码 / 取货码 / 取件号 / 取件编号 / 提货码 / 自提码 / 领取码 / 取件密码」等标签之后
 *    （允许「为、是、冒号、空格」，可接同一句里用逗号/顿号/斜杠分隔的多个码），
 *    或紧跟在「凭 / 凭码 / 凭密码」之后（如「请凭010953取件」）。
 *    不在标签语境里的 6 位数字（日期、时间、金额、订单号、手机尾号等）一律不认。
 *
 * 正文里还必须带有取件/驿站/快递柜等语义关键词，避免把日期、电话号码、订单号之类的数字串误当成
 * 取件码。验证码短信、不含取件语义的数字串（如 3-2-1 这种比例、型号）一律跳过。
 */
object PickupSmsParser {

    /** 一条短信里识别出的结果：一个取件码 + 可能识别到的取件位置。 */
    data class Parsed(
        val code: String,
        val location: String,
    )

    /** 解析结果：短信里的全部取件码（可能多个），以及整条短信共享的位置。 */
    data class Result(
        val codes: List<String>,
        val location: String,
    )

    // 取件语义关键词：出现任意一个才认为这条短信是取件通知，而不是验证码/营销短信。
    private val PICKUP_KEYWORDS = listOf(
        "取件码", "取货码", "取件", "取货", "驿站", "快递柜", "丰巢", "自提柜", "代收点",
        "快递服务中心", "物流中心", "快递点", "快递房", "快递超市", "包裹", "快件",
    )

    // 明确的“非取件”语义：验证码短信即使碰巧带 XX-X-XXXX 也不当取件码。
    private val NON_PICKUP_KEYWORDS = listOf("验证码", "校验码", "动态码", "登录码")

    // XX-X-XXXX：第一段 1–3 位，第二段 1–2 位，第三段 4 位。前后不能紧贴字母/数字/连字符，
    // 避免从更长的数字串（如订单号、日期时间）中间截出一段。
    private val CODE_REGEX = Regex("""(?<![0-9A-Za-z\-])(\d{1,3})-(\d{1,2})-(\d{4})(?![0-9A-Za-z\-])""")

    // 纯 6 位数字：前后同样不能紧贴字母/数字/连字符，避免从订单号、手机号、日期等长数字里截出来。
    private val SIX_DIGIT_REGEX = Regex("""(?<![0-9A-Za-z\-])\d{6}(?![0-9A-Za-z\-])""")

    // 6 位取件码前的显式标签。标签后的「为 / 是 / 冒号 / 横线 / 空白」都由下面的正则吃掉。
    private val SIX_DIGIT_LABEL_REGEX = Regex(
        """(?:取件码|取货码|取件号|取件编号|取件密码|提货码|领取码|自提码|提取码|开箱码|开柜码|包裹码)\s*(?:为|是)?\s*[:：\-—–]?\s*"""
    )

    // 标签后、同一句里的多个 6 位码之间只允许出现分隔符（逗号 / 顿号 / 斜杠 / 或、及、和、与 / 空白）。
    private val SIX_DIGIT_SEPARATOR_REGEX = Regex("""^\s*(?:[,，、/]|或|及|和|与)?\s*$""")

    // 「凭 010953 取件」这类没有显式标签的写法：6 位数字前面紧跟「凭 / 凭码 / 凭密码 / 输入」。
    private val SIX_DIGIT_PREFIX_REGEX = Regex("""(?:凭|凭码|凭密码|输入)\s*[:：]?\s*$""")

    // 6 位数字后面紧跟这些量词时不是取件码（金额、日期、数量、楼层等）。
    private val SIX_DIGIT_UNIT_SUFFIX_REGEX = Regex("""^\s*(?:年|月|日|元|角|分|公斤|千克|克|件|个|单|天|小时|分钟|秒|%|％|米|楼|层|号|室|路|弄|栋|单元)""")

    // 位置识别按优先级依次尝试（越明确的来源越靠前）：
    // 1. 显式的「地址：…」
    private val ADDRESS_REGEX = Regex("""地址\s*(?:[:：]|为)?\s*([^，,。；;\n]{2,30})""")
    // 2. 「已到/已到达/送至/送到/存放于/位于 <地点>」
    private val ARRIVED_REGEX = Regex(
        """(?:已经?到达|已到达|已到|到达|送至|送到|存放于|存放在|位于)\s*[:：]?\s*([^，,。；;：:\s]{2,26}?)(?=(?:[，,。；;]|请|凭|取件|取货|地址|$))"""
    )
    // 3. 「到/至 <地点> 取…」
    private val TO_PICK_REGEX = Regex("""(?:到|至)\s*([^，,。；;：:\s]{2,26}?)(?=(?:取件|取货|取|，|,|。|；|;|$))""")
    // 4. 地点名词后缀兜底
    private val PLACE_SUFFIX_REGEX = Regex(
        """([\u4e00-\u9fa5A-Za-z0-9]{2,20}(?:菜鸟驿站|驿站|快递柜|丰巢柜|自提柜|代收点|快递服务中心|物流中心|快递点|服务中心|快递房|快递超市))"""
    )

    // 时间、日期、电话号码、网址：先剔除，避免被位置规则误抓。
    private val NOISE_REGEX = Regex(
        """(?:https?://|www\.)\S+|\d{1,2}:\d{2}|\d{4}[-/.年]\d{1,2}[-/.月]\d{1,2}日?|\+?86?1[3-9]\d{9}"""
    )

    /**
     * 解析一条短信。
     *
     * @param body 短信正文（含或不含【签名】都可以）。
     * @return 不含取件码时返回 null；含多个取件码时 [Result.codes] 会列出全部，去重并保持出现顺序。
     */
    fun parse(body: String): Result? {
        if (body.isBlank()) return null
        val text = normalize(body).replace('\n', ' ')
        val spans = findCodeSpans(text)
        if (spans.isEmpty()) return null
        if (NON_PICKUP_KEYWORDS.any { text.contains(it) }) return null
        if (PICKUP_KEYWORDS.none { text.contains(it) }) return null
        val codes = spans.map { it.value }.distinct()
        return Result(codes = codes, location = extractLocation(text, spans))
    }

    /** 一段识别到的取件码在原文本里的位置（用于从正文里抹掉码值后再找地点）。 */
    private data class CodeSpan(val value: String, val start: Int, val endExclusive: Int)

    /** 收集两类取件码，按在正文里出现的顺序排列，同码只留第一次出现。 */
    private fun findCodeSpans(text: String): List<CodeSpan> {
        val spans = mutableListOf<CodeSpan>()
        CODE_REGEX.findAll(text).forEach { m ->
            spans.add(CodeSpan(m.value, m.range.first, m.range.last + 1))
        }
        spans.addAll(findSixDigitSpans(text))
        return spans.sortedBy { it.start }.distinctBy { it.value.lowercase() }
    }

    /** 查找 6 位数字取件码：只认显式标签之后或「凭 / 凭码 / 凭密码」之后出现的。 */
    private fun findSixDigitSpans(text: String): List<CodeSpan> {
        val result = mutableListOf<CodeSpan>()
        val usedRanges = mutableListOf<IntRange>()

        fun add(range: IntRange, value: String) {
            // 已在别的规则里认过的（例如同一个数字既是标签后又是「凭」后的码）不重复加。
            if (usedRanges.any { it.first <= range.first && range.last <= it.last }) return
            usedRanges.add(range)
            result.add(CodeSpan(value, range.first, range.last + 1))
        }

        // 1) 显式标签后的 6 位码，可带同一句里用分隔符隔开的多码。
        SIX_DIGIT_LABEL_REGEX.findAll(text).forEach { label ->
            val start = label.range.last + 1
            if (start >= text.length) return@forEach
            // 只看标签后到本句结束（或最多 48 个字）的一段，避免跨句抓到别的数字。
            var clauseEnd = minOf(text.length, start + 48)
            for (index in start until clauseEnd) {
                if (text[index] in "。！？!?；;\n") {
                    clauseEnd = index
                    break
                }
            }
            if (start >= clauseEnd) return@forEach
            val window = text.substring(start, clauseEnd)
            var previous: IntRange? = null
            var searchFrom = 0
            while (true) {
                val token = SIX_DIGIT_REGEX.find(window, searchFrom) ?: break
                val gap = if (previous == null) {
                    window.substring(0, token.range.first)
                } else {
                    window.substring(previous.last + 1, token.range.first)
                }
                val gapOk = if (previous == null) {
                    gap.isEmpty()
                } else {
                    SIX_DIGIT_SEPARATOR_REGEX.matches(gap)
                }
                if (!gapOk) break
                val after = window.substring(token.range.last + 1)
                if (SIX_DIGIT_UNIT_SUFFIX_REGEX.containsMatchIn(after)) break
                add((start + token.range.first)..(start + token.range.last), token.value)
                previous = token.range
                searchFrom = token.range.last + 1
            }
        }

        // 2) 「凭 / 凭码 / 凭密码 / 输入」后的 6 位码（如「请凭010953取件」）。
        SIX_DIGIT_REGEX.findAll(text).forEach { token ->
            val range = token.range
            val prefix = text.substring(maxOf(0, range.first - 8), range.first)
            if (!SIX_DIGIT_PREFIX_REGEX.containsMatchIn(prefix)) return@forEach
            val after = text.substring(range.last + 1, minOf(text.length, range.last + 1 + 24))
            if (SIX_DIGIT_UNIT_SUFFIX_REGEX.containsMatchIn(after)) return@forEach
            add(range, token.value)
        }

        return result
    }

    /** 全角数字、全角字母、全角/长破折号统一成半角，方便正则匹配。 */
    private fun normalize(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            val o = ch.code
            sb.append(
                when {
                    o in 0xFF10..0xFF19 -> ('0'.code + (o - 0xFF10)).toChar()
                    o in 0xFF21..0xFF3A -> ('A'.code + (o - 0xFF21)).toChar()
                    o in 0xFF41..0xFF5A -> ('a'.code + (o - 0xFF41)).toChar()
                    ch == '－' || ch == '—' || ch == '–' || ch == '−' -> '-'
                    else -> ch
                },
            )
        }
        return sb.toString()
    }

    /** 从（已 [normalize] 过的）短信正文里提取取件地点；识别不到返回空串。 */
    private fun extractLocation(text: String, codes: List<CodeSpan>): String {
        // 把已识别出的取件码本身替换为空格，避免「到」被码值后面的字干扰；
        // 再去掉开头的【签名】与噪声。
        val chars = text.toCharArray()
        for (span in codes) {
            for (index in span.start until span.endExclusive) {
                if (index in chars.indices) chars[index] = ' '
            }
        }
        var cleaned = String(chars).replace(Regex("""^\s*【[^】]*】\s*"""), "")
        cleaned = NOISE_REGEX.replace(cleaned, " ")
        cleaned = cleaned.replace(Regex("""\s+"""), " ").trim()
        for (regex in listOf(ADDRESS_REGEX, ARRIVED_REGEX, TO_PICK_REGEX, PLACE_SUFFIX_REGEX)) {
            val match = regex.find(cleaned) ?: continue
            val value = match.groupValues[1].trim(' ', ':', '：', '，', ',', '。', '；', ';')
            if (value.length in 2..30) return value
        }
        return ""
    }
}
