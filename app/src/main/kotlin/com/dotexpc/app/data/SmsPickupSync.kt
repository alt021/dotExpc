package com.dotexpc.app.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** 一次短信识别同步的结果。 */
data class SmsSyncResult(
    /** 最近 7 天短信里识别出的取件码条数（去重后）。 */
    val found: Int,
    /** 其中本次新导入的条数。 */
    val added: Int,
    /** 因短信 MD5 摘要已在库里（之前导入过）而整条跳过的短信条数。 */
    val skipped: Int = 0,
)

/**
 * 读取最近 7 天的短信、识别取件码与取件地点，并把新码导入对应类别。
 *
 * 读短信与解析在 IO 线程进行；写 [PickupStore] 回到调用方线程（Compose 状态要在主线程更新）。
 *
 * 防重复导入：每条短信正文先做 MD5，摘要库（[SmsDigestStore]，保留 14 天）里已有的整条跳过，
 * 即使对应的取件码已被用户删除也不会再次导入；本次新识别出取件码的短信把摘要记入摘要库。
 * 摘要比对与写入都在 IO 线程完成（SharedPreferences 是线程安全的）。
 *
 * 自动归类：按「配置自动归类」里保存的关键词（[AutoClassifyStore]）给每条短信匹配类别；
 * 都没命中的仍归入「未分类」。
 */
suspend fun syncSmsPickups(
    context: Context,
    pickups: PickupStore,
    now: Long = System.currentTimeMillis(),
): SmsSyncResult {
    if (!SmsPickup.hasPermission(context)) return SmsSyncResult(found = 0, added = 0)
    val appContext = context.applicationContext
    val digestStore = SmsDigestStore(appContext)
    val keywords = AutoClassifyStore(appContext).keywordsByPlatform()
    val outcome = withContext(Dispatchers.IO) {
        digestStore.prune(now)
        val known = digestStore.activeDigests(now)
        SmsPickupImport.parseNew(
            messages = SmsPickup.readRecent(appContext, now),
            knownDigests = known,
            now = now,
            keywordsByPlatform = keywords,
        ).also { result ->
            // 识别出取件码的短信摘要入库（14 天）；没识别出码的短信不留摘要。
            digestStore.record(result.digests, now)
        }
    }
    val added = pickups.importFromSms(outcome.entries)
    // 之前只识别到码、没识别到地点的「未分类」码，如果后来的短信带了地点就补上。
    pickups.backfillLocations(outcome.entries)
    return SmsSyncResult(found = outcome.entries.size, added = added, skipped = outcome.skipped)
}
