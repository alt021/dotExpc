package com.dotexpc.app.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * 归类配置的本地存储，全部在 `sms_auto_classify` 这一个 SharedPreferences 里，但两套配置的
 * 键完全独立、互不影响：
 * - 分类模式：`classify_mode`（`outbound` / `location`，缺省 `outbound`，兼容升级前只有平台关键词的情况）。
 * - 出库方式关键词：`taobao_keywords` / `pdd_keywords` / `jd_keywords` / `douyin_keywords`（每平台一段文本）。
 * - 存放地点关键词：`location_keywords`（整段文本，**换行分隔不同类别**，同一行内**空格分隔该类别
 *   的不同称呼**，每行第一个词为类别显示名）。旧版用空格写成一行多个地点的文本会被解析为一个
 *   多别名类别（首词为显示名），用户按行编辑后即得到多个类别。
 *
 * 保存时写入的是用户在输入框里写的原样文本；读取快照时再解析。
 */
class AutoClassifyStore private constructor(
    private val prefs: android.content.SharedPreferences,
) {
    /** 应用内使用：按 Context 打开 `sms_auto_classify` 偏好文件。 */
    constructor(context: Context) : this(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE))

    var mode by mutableStateOf(
        classifyModeFromId(prefs.getString(KEY_MODE, null)) ?: ClassifyMode.OUTBOUND,
    )
        private set

    var taobaoKeywords by mutableStateOf(prefs.getString(KEY_TAOBAO, "").orEmpty())
        private set

    var pddKeywords by mutableStateOf(prefs.getString(KEY_PDD, "").orEmpty())
        private set

    var jdKeywords by mutableStateOf(prefs.getString(KEY_JD, "").orEmpty())
        private set

    var douyinKeywords by mutableStateOf(prefs.getString(KEY_DOUYIN, "").orEmpty())
        private set

    var locationKeywords by mutableStateOf(prefs.getString(KEY_LOCATION, "").orEmpty())
        private set

    /** 某个平台类别当前输入框里的文本（只在出库方式模式使用）。 */
    fun textOf(platform: Platform): String = when (platform) {
        Platform.TAOBAO -> taobaoKeywords
        Platform.PDD -> pddKeywords
        Platform.JD -> jdKeywords
        Platform.DOUYIN -> douyinKeywords
        Platform.UNCLASSIFIED -> ""
    }

    /** 更新某个平台类别的关键词文本并落盘（输入框每输入一个字符都会调用）。 */
    fun update(platform: Platform, raw: String) {
        when (platform) {
            Platform.TAOBAO -> {
                taobaoKeywords = raw
                prefs.edit().putString(KEY_TAOBAO, raw).apply()
            }
            Platform.PDD -> {
                pddKeywords = raw
                prefs.edit().putString(KEY_PDD, raw).apply()
            }
            Platform.JD -> {
                jdKeywords = raw
                prefs.edit().putString(KEY_JD, raw).apply()
            }
            Platform.DOUYIN -> {
                douyinKeywords = raw
                prefs.edit().putString(KEY_DOUYIN, raw).apply()
            }
            Platform.UNCLASSIFIED -> Unit
        }
    }

    /** 更新存放地点关键词文本并落盘（只写地点这套配置，不动平台关键词）。 */
    fun updateLocationKeywords(raw: String) {
        locationKeywords = raw
        prefs.edit().putString(KEY_LOCATION, raw).apply()
    }

    /** 切换分类模式并落盘（不动任何关键词配置）。 */
    fun selectMode(newMode: ClassifyMode) {
        if (mode == newMode) return
        mode = newMode
        prefs.edit().putString(KEY_MODE, mode.id).apply()
    }

    fun toggleMode() {
        selectMode(if (mode == ClassifyMode.OUTBOUND) ClassifyMode.LOCATION else ClassifyMode.OUTBOUND)
    }

    /** 出库方式模式下各平台的关键词（小写）。 */
    fun keywordsByPlatform(): Map<Platform, List<String>> = mapOf(
        Platform.TAOBAO to AutoClassify.parseKeywords(taobaoKeywords),
        Platform.PDD to AutoClassify.parseKeywords(pddKeywords),
        Platform.JD to AutoClassify.parseKeywords(jdKeywords),
        Platform.DOUYIN to AutoClassify.parseKeywords(douyinKeywords),
    )

    /** 存放地点分组列表（每行首词为 canonical 显示名，其余词为同类别别名）。 */
    fun locationGroups(): List<AutoClassify.LocationGroup> =
        AutoClassify.parseLocationGroups(locationKeywords)

    /**
     * 某个模式下的只读分类快照。传入 [mode] 可以显式指定模式（例如当前 [this.mode] 之外的）；
     * 默认用当前保存的模式。
     */
    fun snapshot(mode: ClassifyMode = this.mode): ClassifySnapshot = ClassifySnapshot(
        mode = mode,
        platformKeywords = keywordsByPlatform(),
        locationGroups = locationGroups(),
    )

    /** 该 id 在当前配置下是否还是一个有效类别（平台类别或某个地点关键词，或未分类）。 */
    fun isKnownCategoryId(id: String, mode: ClassifyMode = this.mode): Boolean {
        if (id == PickupCategory.ID_UNCLASSIFIED) return true
        return when (mode) {
            ClassifyMode.OUTBOUND -> Platform.fromId(id)?.let { it in AutoClassify.configurable } == true
            ClassifyMode.LOCATION -> PickupCategory.isLocationId(id) &&
                snapshot(ClassifyMode.LOCATION).categories.any { it.id == id }
        }
    }

    /** 地点类别 id → 展示名：优先用当前配置里的原始关键词写法，配置里没有时退回 id 里的关键词。 */
    fun titleOf(categoryId: String): String {
        if (categoryId == PickupCategory.ID_UNCLASSIFIED) return PickupCategory.Unclassified.title
        if (PickupCategory.isLocationId(categoryId)) {
            return locationGroups().firstOrNull { PickupCategory.location(it.canonical).id == categoryId }
                ?.canonical
                ?: PickupCategory.titleForId(categoryId)
        }
        return PickupCategory.titleForId(categoryId)
    }

    private companion object {
        const val PREFS = "sms_auto_classify"
        const val KEY_MODE = "classify_mode"
        const val KEY_TAOBAO = "taobao_keywords"
        const val KEY_PDD = "pdd_keywords"
        const val KEY_JD = "jd_keywords"
        const val KEY_DOUYIN = "douyin_keywords"
        const val KEY_LOCATION = "location_keywords"
    }
}

/** 持久化用的模式 id。 */
val ClassifyMode.id: String
    get() = when (this) {
        ClassifyMode.OUTBOUND -> "outbound"
        ClassifyMode.LOCATION -> "location"
    }

fun classifyModeFromId(id: String?): ClassifyMode? = when (id) {
    "outbound" -> ClassifyMode.OUTBOUND
    "location" -> ClassifyMode.LOCATION
    else -> null
}
