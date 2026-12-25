package com.dotexpc.app.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject

/** 标记为已取的件保留 3 天，到期自动删除。 */
const val PICKED_RETENTION_MS = 3L * 24 * 60 * 60 * 1000

/**
 * 一条取件码；码、驿站、备注都按完整字符串保存，不做拆分。
 *
 * [category] 是分类 id：出库方式模式下是 [Platform.id]（taobao / pdd / jd / douyin），
 * 存放地点模式下是 `location:<小写关键词>`，未分类是 `unclassified`。
 */
data class PickupCode(
    val code: String,
    val category: String = Platform.TAOBAO.id,
    val note: String = "",
    val picked: Boolean = false,
    val pickedAt: Long = 0L,
    /** 从短信自动识别时记下的取件地点（如「石家庄学院南校区菜鸟驿站」）；手动添加的为空。 */
    val location: String = "",
    /** 是否由短信自动识别导入（只用于展示/兼容，不参与去重）。 */
    val fromSms: Boolean = false,
) {
    /** 到期自动删除的时间点；未取件的件为 0。 */
    val autoDeleteAt: Long
        get() = if (picked && pickedAt > 0L) pickedAt + PICKED_RETENTION_MS else 0L

    /**
     * 重新归类时用来匹配关键词的文本：短信识别出的存放地点 + 备注。
     * （短信正文不落盘，所以整理/切换模式时只能依据已保存的取件码信息。）
     */
    val classifyText: String
        get() = listOf(location, note).filter { it.isNotBlank() }.joinToString(" ")
}

/** 手动添加的取件码，只保存在本机。 */
class PickupStore(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    var codes by mutableStateOf(load())
        private set

    init {
        // 旧数据里的已取件没有时间戳，从升级那一刻起算；顺手清掉已经过期的。
        val now = System.currentTimeMillis()
        val normalized = codes.map {
            var item = if (it.picked && it.pickedAt <= 0L) it.copy(pickedAt = now) else it
            // 旧版本短信识别只填了 location、没填 note：升级后把地点补进空备注（20 字以内）。
            if (item.fromSms && item.note.isEmpty() && item.location.isNotEmpty()) {
                item = item.copy(note = item.location.take(MAX_NOTE_LENGTH))
            }
            item
        }
        val kept = normalized.filterNot { it.picked && now - it.pickedAt >= PICKED_RETENTION_MS }
        if (kept != codes) {
            codes = kept
            save()
        }
    }

    /** 主页统计用：还没取的件数。 */
    val pendingCount: Int get() = codes.count { !it.picked }

    /**
     * 把短信里识别出的取件码导入为对应类别（默认「未分类」；按「归类」里当前分类模式的关键词
     * 命中得到的条目会带上 [SmsPickupImport.Entry.category]）：不覆盖已存在的码（按码值忽略大小写去重），
     * 不改变用户已有的备注/已取状态；识别到的取件地点默认填入备注（最多 [MAX_NOTE_LENGTH] 字），
     * 同时完整存进 [PickupCode.location]。
     *
     * @return 本次新增的条数。
     */
    fun importFromSms(entries: List<SmsPickupImport.Entry>): Int {
        if (entries.isEmpty()) return 0
        val seen = codes.mapTo(HashSet()) { it.code.lowercase() }
        val merged = codes.toMutableList()
        var added = 0
        for (entry in entries) {
            if (merged.size >= MAX_COUNT) break
            val code = entry.code.trim()
            if (code.isEmpty() || code.length > MAX_CODE_LENGTH) continue
            if (!seen.add(code.lowercase())) continue
            val location = entry.location.trim()
            merged.add(
                PickupCode(
                    code = code,
                    category = entry.category,
                    // 识别到的地点默认填入备注；备注上限 20 字，完整地点仍保留在 location 字段。
                    note = location.take(MAX_NOTE_LENGTH),
                    location = location.take(MAX_LOCATION_LENGTH),
                    fromSms = true,
                ),
            )
            added++
        }
        if (added > 0) {
            codes = merged
            save()
        }
        return added
    }

    /**
     * 已保存的取件码里还没有取件地点时，用后来识别到的地点补上
     * （同一条短信先到、后来又有带地址的短信时，能补全先前缺的地点）：
     * 完整地点写入 [PickupCode.location]，备注为空时也默认填入地点（截到 [MAX_NOTE_LENGTH] 字）。
     * 已有备注（用户编辑过的）不会被覆盖；已取状态不变。
     *
     * @return 是否有改动。
     */
    fun backfillLocations(entries: List<SmsPickupImport.Entry>): Boolean {
        if (entries.isEmpty()) return false
        val byCode = entries.associateBy { it.code.lowercase() }
        var changed = false
        val updated = codes.map { item ->
            val found = byCode[item.code.lowercase()]
            if (item.location.isEmpty() && found != null && found.location.isNotEmpty()) {
                changed = true
                val location = found.location.take(MAX_LOCATION_LENGTH)
                item.copy(
                    location = location,
                    note = if (item.note.isEmpty()) location.take(MAX_NOTE_LENGTH) else item.note,
                )
            } else if (item.note.isEmpty() && item.location.isNotEmpty()) {
                // 旧数据里已有地点但没有备注：补上默认备注。
                changed = true
                item.copy(note = item.location.take(MAX_NOTE_LENGTH))
            } else {
                item
            }
        }
        if (changed) {
            codes = updated
            save()
        }
        return changed
    }

    /** 成功返回 null，失败返回给用户看的原因。 */
    fun add(rawCode: String, category: String, rawNote: String): String? {
        val code = rawCode.trim()
        val note = rawNote.trim()
        return validate(code, note, self = null) ?: run {
            codes = codes + PickupCode(code = code, category = category, note = note)
            save()
            null
        }
    }

    /** 编辑后保留原来的已取/未取状态。 */
    fun update(target: PickupCode, rawCode: String, category: String, rawNote: String): String? {
        val code = rawCode.trim()
        val note = rawNote.trim()
        return validate(code, note, self = target) ?: run {
            codes = codes.map {
                if (it == target) it.copy(code = code, category = category, note = note) else it
            }
            save()
            null
        }
    }

    /**
     * 按 [snapshot]（当前分类模式 + 该模式下的关键词）重新给全部取件码分类。
     * 只改分类，不动备注、地点、已取状态；未被关键词命中的一律归入「未分类」。
     * 返回分类发生变化的条数。
     */
    fun reclassify(snapshot: ClassifySnapshot): Int {
        var changed = 0
        val updated = codes.map { item ->
            val newCategory = snapshot.classifyText(item.classifyText).id
            if (newCategory != item.category) changed++
            item.copy(category = newCategory)
        }
        if (changed > 0) {
            codes = updated
            save()
        }
        return changed
    }

    fun togglePicked(target: PickupCode, now: Long = System.currentTimeMillis()) {
        codes = codes.map {
            if (it != target) {
                it
            } else if (it.picked) {
                it.copy(picked = false, pickedAt = 0L)
            } else {
                it.copy(picked = true, pickedAt = now)
            }
        }
        save()
    }

    fun remove(target: PickupCode) {
        codes = codes.filterNot { it == target }
        save()
    }

    /** 清掉标记已取超过 [PICKED_RETENTION_MS] 的件。 */
    fun pruneExpired(now: Long = System.currentTimeMillis()) {
        val kept = codes.filterNot {
            it.picked && it.pickedAt > 0L && now - it.pickedAt >= PICKED_RETENTION_MS
        }
        if (kept.size != codes.size) {
            codes = kept
            save()
        }
    }

    private fun validate(code: String, note: String, self: PickupCode?): String? = when {
        code.isEmpty() -> "请输入取件码"
        code.length > MAX_CODE_LENGTH -> "取件码过长"
        note.length > MAX_NOTE_LENGTH -> "备注最多 $MAX_NOTE_LENGTH 个字"
        codes.any { it != self && it.code.equals(code, ignoreCase = true) } -> "这个取件码已经添加过了"
        self == null && codes.size >= MAX_COUNT -> "最多保存 $MAX_COUNT 个取件码"
        else -> null
    }

    private fun load(): List<PickupCode> = runCatching {
        val array = JSONArray(prefs.getString(KEY, "[]"))
        buildList {
            for (index in 0 until array.length()) {
                if (size >= MAX_COUNT) break
                when (val item = array.opt(index)) {
                    is JSONObject -> {
                        val code = item.optString("code").trim()
                        if (code.isEmpty()) continue
                        // 旧数据只有 platform 字段（出库方式分类）；优先读新的 category 字段。
                        val raw = item.optString("category").takeIf { it.isNotBlank() }
                            ?: item.optString("platform").takeIf { it.isNotBlank() }
                        val category = when {
                            raw == null -> Platform.TAOBAO.id
                            raw == PickupCategory.ID_UNCLASSIFIED -> PickupCategory.ID_UNCLASSIFIED
                            PickupCategory.isLocationId(raw) -> raw
                            Platform.fromId(raw) != null -> raw
                            else -> PickupCategory.ID_UNCLASSIFIED
                        }
                        add(
                            PickupCode(
                                code = code,
                                category = category,
                                note = item.optString("note").trim().take(MAX_NOTE_LENGTH),
                                picked = item.optBoolean("picked", false),
                                pickedAt = item.optLong("picked_at", 0L),
                                location = item.optString("location").trim().take(MAX_LOCATION_LENGTH),
                                fromSms = item.optBoolean("from_sms", false),
                            ),
                        )
                    }

                    // 旧版本只存码值字符串，加载时按淘宝、未取迁移过来。
                    is String -> {
                        val code = item.trim()
                        if (code.isNotEmpty()) add(PickupCode(code = code, category = Platform.TAOBAO.id))
                    }

                    else -> Unit
                }
            }
        }
    }.getOrDefault(emptyList())

    private fun save() {
        val array = JSONArray()
        codes.forEach { item ->
            array.put(
                JSONObject().apply {
                    put("code", item.code)
                    put("category", item.category)
                    // 旧的 platform 字段继续写，方便回退到只认识出库方式分类的版本读取。
                    put("platform", legacyPlatformId(item.category))
                    put("note", item.note)
                    put("picked", item.picked)
                    put("picked_at", item.pickedAt)
                    put("location", item.location)
                    put("from_sms", item.fromSms)
                },
            )
        }
        prefs.edit().putString(KEY, array.toString()).apply()
    }

    /** 回退兼容用：把分类 id 折成旧版认识的 platform id（地点类别 / 未知都写成未分类）。 */
    private fun legacyPlatformId(category: String): String =
        Platform.fromId(category)?.id ?: PickupCategory.ID_UNCLASSIFIED

    private companion object {
        const val PREFS = "pickup_codes"
        const val KEY = "codes"
        const val MAX_COUNT = 50
        const val MAX_CODE_LENGTH = 24
        /** 备注最多 20 字；短信识别出的取件地点会默认填入备注。 */
        const val MAX_NOTE_LENGTH = 20
        const val MAX_LOCATION_LENGTH = 30
    }
}
