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
 * 只识别形如 `XX-X-XXXX` 的取件码（第一段 1–3 位、第二段 1–2 位、第三段 4 位数字，
 * 段间为 ASCII 连字符或全角横线/破折号）；正文里还必须带有取件/驿站/快递柜等语义关键词，
 * 避免把日期、电话号码、订单号之类的数字串误当成取件码。验证码短信、不含取件语义的
 * 数字串（如 3-2-1 这种比例、型号）一律跳过。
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
        val codes = CODE_REGEX.findAll(text).map { it.value }.toList().distinct()
        if (codes.isEmpty()) return null
        if (NON_PICKUP_KEYWORDS.any { text.contains(it) }) return null
        if (PICKUP_KEYWORDS.none { text.contains(it) }) return null
        return Result(codes = codes, location = extractLocation(text))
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

    /** 从短信正文里提取取件地点；识别不到返回空串。 */
    private fun extractLocation(text: String): String {
        // 去掉开头的【签名】与噪声，并把取件码本身替换为空格，避免「到」被码值后面的字干扰。
        var cleaned = text.replace(Regex("""^\s*【[^】]*】\s*"""), "")
        cleaned = NOISE_REGEX.replace(cleaned, " ")
        cleaned = CODE_REGEX.replace(cleaned, " ")
        cleaned = cleaned.replace(Regex("""\s+"""), " ").trim()
        for (regex in listOf(ADDRESS_REGEX, ARRIVED_REGEX, TO_PICK_REGEX, PLACE_SUFFIX_REGEX)) {
            val match = regex.find(cleaned) ?: continue
            val value = match.groupValues[1].trim(' ', ':', '：', '，', ',', '。', '；', ';')
            if (value.length in 2..30) return value
        }
        return ""
    }
}
