package com.dotexpc.app.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Telephony

/** 一条从系统短信收件箱读出的短信（时间戳为毫秒）。 */
data class SmsMessage(
    val id: Long,
    val date: Long,
    val body: String,
)

/**
 * 读取系统短信收件箱里最近的短信，供取件码自动识别使用。
 *
 * 只读取最近 [RECENT_DAYS] 天内的收件箱短信的 `_id / date / body`，不读取联系人、通话记录，
 * 也不联网、不上传；正文只在本机内存中参与识别，除识别出的取件码与地点外不落盘。
 * 没有 READ_SMS 权限时返回空列表（不抛异常）。
 */
object SmsPickup {
    const val PERMISSION = Manifest.permission.READ_SMS
    const val RECENT_DAYS = 7
    const val DAY_MS = 24L * 60 * 60 * 1000

    fun hasPermission(context: Context): Boolean =
        context.checkSelfPermission(PERMISSION) == PackageManager.PERMISSION_GRANTED

    /** 读取最近 [days] 天的收件箱短信，按时间从旧到新排序。 */
    fun readRecent(
        context: Context,
        now: Long = System.currentTimeMillis(),
        days: Int = RECENT_DAYS,
    ): List<SmsMessage> {
        if (!hasPermission(context)) return emptyList()
        val cutoff = now - days.toLong() * DAY_MS
        val messages = ArrayList<SmsMessage>()
        try {
            context.contentResolver.query(
                Telephony.Sms.Inbox.CONTENT_URI,
                arrayOf(Telephony.Sms._ID, Telephony.Sms.DATE, Telephony.Sms.BODY),
                "${Telephony.Sms.DATE} >= ?",
                arrayOf(cutoff.toString()),
                "${Telephony.Sms.DATE} ASC",
            )?.use { cursor ->
                val idColumn = cursor.getColumnIndex(Telephony.Sms._ID)
                val dateColumn = cursor.getColumnIndex(Telephony.Sms.DATE)
                val bodyColumn = cursor.getColumnIndex(Telephony.Sms.BODY)
                if (idColumn < 0 || dateColumn < 0 || bodyColumn < 0) return emptyList()
                while (cursor.moveToNext()) {
                    val body = cursor.getString(bodyColumn) ?: continue
                    val date = cursor.getLong(dateColumn)
                    if (date < cutoff) continue
                    messages.add(
                        SmsMessage(
                            id = cursor.getLong(idColumn),
                            date = date,
                            body = body,
                        ),
                    )
                }
            }
        } catch (_: SecurityException) {
            return emptyList()
        } catch (_: RuntimeException) {
            return emptyList()
        }
        return messages
    }
}
