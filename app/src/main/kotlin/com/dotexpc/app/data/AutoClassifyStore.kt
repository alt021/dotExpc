package com.dotexpc.app.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * 自动归类关键词的本地存储：每个类别一段文本（用户在输入框里写的原样内容），
 * 保存时解析成关键词列表供 [AutoClassify.classify] 使用。
 */
class AutoClassifyStore(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    var taobaoKeywords by mutableStateOf(prefs.getString(KEY_TAOBAO, "").orEmpty())
        private set

    var pddKeywords by mutableStateOf(prefs.getString(KEY_PDD, "").orEmpty())
        private set

    /** 某个类别当前输入框里的文本。 */
    fun textOf(platform: Platform): String = when (platform) {
        Platform.TAOBAO -> taobaoKeywords
        Platform.PDD -> pddKeywords
        Platform.UNCLASSIFIED -> ""
    }

    /** 更新某个类别的关键词文本并落盘（输入框每输入一个字符都会调用）。 */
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
            Platform.UNCLASSIFIED -> Unit
        }
    }

    /** 当前生效的关键词表（已解析成小写关键词列表）。 */
    fun keywordsByPlatform(): Map<Platform, List<String>> = mapOf(
        Platform.TAOBAO to AutoClassify.parseKeywords(taobaoKeywords),
        Platform.PDD to AutoClassify.parseKeywords(pddKeywords),
    )

    private companion object {
        const val PREFS = "sms_auto_classify"
        const val KEY_TAOBAO = "taobao_keywords"
        const val KEY_PDD = "pdd_keywords"
    }
}
