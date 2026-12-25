package com.dotexpc.app.data

import java.security.MessageDigest

/**
 * 把系统短信转换成待导入的取件码（纯逻辑，不依赖 Android，方便单测）。
 *
 * - 只处理最近 7 天的短信；一条短信里的多个取件码都会识别出来，共用同一条短信里识别到的地点。
 * - **先对每条短信正文做 MD5 摘要**，再和已导入过的短信摘要库（[knownDigests]）比对：
 *   摘要已存在就整条跳过，不再解析、不再导入——这样用户删除了取件码后，同一条短信也不会被反复导入。
 * - 没见过的短信才解析；识别出取件码的短信把摘要交给调用方写入摘要库（保留 14 天，见 [SmsDigestStore]）。
 * - 待导入的取件码按码值忽略大小写去重，保留最早一条（旧短信先出现，地点以它为准）。
 * - 每条短信按「归类」里当前分类模式（[ClassifySnapshot]）的关键词匹配类别；
 *   都没命中的取件码由 [PickupStore.importFromSms] 存进「未分类」。
 */
object SmsPickupImport {

    /** 一条待导入的取件码。 */
    data class Entry(
        val code: String,
        val location: String,
        /** 按当前分类模式的关键词匹配得到的类别 id；都没命中为「未分类」。 */
        val category: String = PickupCategory.ID_UNCLASSIFIED,
    )

    /** 一次短信解析的结果。 */
    data class Outcome(
        /** 本次新识别出的取件码（按码值去重）。 */
        val entries: List<Entry>,
        /** 本次识别到取件码的短信 MD5 摘要（应写入摘要库）。 */
        val digests: List<String>,
        /** 因摘要已存在（或同批重复）而整条跳过的短信条数。 */
        val skipped: Int,
    )

    /** 单条短信正文的 MD5：32 位小写十六进制字符串。 */
    fun md5(text: String): String {
        val bytes = MessageDigest.getInstance("MD5").digest(text.toByteArray(Charsets.UTF_8))
        val sb = StringBuilder(bytes.size * 2)
        for (b in bytes) {
            val v = b.toInt() and 0xFF
            sb.append("0123456789abcdef"[v ushr 4])
            sb.append("0123456789abcdef"[v and 0x0F])
        }
        return sb.toString()
    }

    /**
     * 处理最近 [days] 天内的短信（按时间从旧到新）：
     * 1. 先对每条短信正文做 MD5；
     * 2. 摘要已在 [knownDigests] 里 → 整条跳过，不再解析、不再导入；
     * 3. 否则解析取件码；识别出取件码的短信把摘要记进 [Outcome.digests]。
     */
    fun parseNew(
        messages: List<SmsMessage>,
        knownDigests: Set<String>,
        now: Long = System.currentTimeMillis(),
        days: Int = SmsPickup.RECENT_DAYS,
        classify: ClassifySnapshot = ClassifySnapshot(ClassifyMode.OUTBOUND),
    ): Outcome {
        val cutoff = now - days.toLong() * SmsPickup.DAY_MS
        val seenCodes = HashSet<String>()
        val digests = LinkedHashSet<String>()
        val entries = ArrayList<Entry>()
        var skipped = 0
        for (message in messages.sortedBy { it.date }) {
            if (message.date < cutoff || message.date > now) continue
            val digest = md5(message.body)
            if (digest in knownDigests) {
                skipped++
                continue
            }
            val parsed = PickupSmsParser.parse(message.body) ?: continue
            digests.add(digest)
            // 按当前分类模式的关键词给这条短信归类；都没命中则归入「未分类」。
            val category = classify.classifyText(message.body).id
            for (code in parsed.codes) {
                if (seenCodes.add(code.lowercase())) {
                    entries.add(Entry(code = code, location = parsed.location, category = category))
                }
            }
        }
        return Outcome(entries = entries, digests = digests.toList(), skipped = skipped)
    }
}
