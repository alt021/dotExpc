package com.dotexpc.app.data

import android.content.Context
import org.json.JSONObject

/** 已导入过的短信 MD5 摘要保留 14 天，过期后自动清理。 */
const val SMS_DIGEST_RETENTION_MS = 14L * 24 * 60 * 60 * 1000

/**
 * 已导入过的短信 MD5 摘要库（只存摘要，不存短信正文）。
 *
 * 每条识别出取件码的短信记录一次正文的 MD5 与记录时间；摘要从记录起保留 14 天。
 * 下次同步时，摘要还在库里的短信会被整条跳过——即使用户已经把对应的取件码删掉了，
 * 也不会因为短信还在收件箱里而被反复导入。摘要过期后自动清理。
 */
class SmsDigestStore(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** 当前仍有效的摘要（顺便清掉已过期的）。 */
    fun activeDigests(now: Long = System.currentTimeMillis()): Set<String> {
        val all = load()
        val active = all.filterValues { now - it < SMS_DIGEST_RETENTION_MS }
        if (active.size != all.size) save(active)
        return active.keys
    }

    /** 记录本次识别出取件码的短信摘要（已存在的不刷新时间；顺手清掉过期项）。 */
    fun record(digests: Collection<String>, now: Long = System.currentTimeMillis()) {
        if (digests.isEmpty()) return
        val all = load()
        val active = all.filterValues { now - it < SMS_DIGEST_RETENTION_MS }.toMutableMap()
        var changed = active.size != all.size
        for (digest in digests) {
            if (digest.isNotEmpty() && digest !in active) {
                active[digest] = now
                changed = true
            }
        }
        if (changed) save(active)
    }

    /** 清空整个摘要库（开发者选项里的测试入口用：清完后已导入过的短信会重新参与识别）。 */
    fun clear() {
        prefs.edit().remove(KEY).apply()
    }

    /** 清掉过期摘要。 */
    fun prune(now: Long = System.currentTimeMillis()) {
        val all = load()
        val active = all.filterValues { now - it < SMS_DIGEST_RETENTION_MS }
        if (active.size != all.size) save(active)
    }

    private fun load(): Map<String, Long> = runCatching {
        val obj = JSONObject(prefs.getString(KEY, "{}") ?: "{}")
        buildMap {
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next() ?: continue
                if (key.isNotEmpty()) put(key, obj.optLong(key, 0L))
            }
        }
    }.getOrDefault(emptyMap())

    private fun save(map: Map<String, Long>) {
        val obj = JSONObject()
        for ((digest, time) in map) obj.put(digest, time)
        prefs.edit().putString(KEY, obj.toString()).apply()
    }

    private companion object {
        const val PREFS = "sms_import_history"
        const val KEY = "digests"
    }
}
