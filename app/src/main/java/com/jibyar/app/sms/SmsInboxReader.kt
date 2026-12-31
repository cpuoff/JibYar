package com.jibyar.app.sms

import android.content.Context
import android.net.Uri

data class InboxSms(
    val id: Long,
    val address: String,
    val body: String,
    val dateMillis: Long
)

data class SenderInfo(
    val address: String,
    val count: Int,
    val lastBody: String,
    val lastDate: Long
)

/** خواندن پیامک‌های صندوق ورودی گوشی (نیازمند اجازه‌ی READ_SMS) */
object SmsInboxReader {

    private const val DAY_MILLIS = 24L * 60L * 60L * 1000L

    /**
     * خواندن پیامک‌های صندوق ورودی.
     * اگر maxAgeDays تهی (null) باشد، بدون هیچ محدودیت زمانی همه‌ی پیامک‌های صندوق خوانده می‌شوند.
     */
    fun readAll(
        context: Context,
        limit: Int = 5000,
        maxAgeDays: Int? = null
    ): List<InboxSms> {
        val result = ArrayList<InboxSms>()
        val uri = Uri.parse("content://sms/inbox")
        val selection = if (maxAgeDays != null) "date >= ?" else null
        val selectionArgs = if (maxAgeDays != null) {
            arrayOf((System.currentTimeMillis() - maxAgeDays * DAY_MILLIS).toString())
        } else null
        try {
            context.contentResolver.query(
                uri,
                arrayOf("_id", "address", "body", "date"),
                selection,
                selectionArgs,
                "date DESC"
            )?.use { cursor ->
                val idxId = cursor.getColumnIndex("_id")
                val idxAddr = cursor.getColumnIndex("address")
                val idxBody = cursor.getColumnIndex("body")
                val idxDate = cursor.getColumnIndex("date")
                while (cursor.moveToNext() && result.size < limit) {
                    val address = if (idxAddr >= 0) cursor.getString(idxAddr) ?: "" else ""
                    val body = if (idxBody >= 0) cursor.getString(idxBody) ?: "" else ""
                    val date = if (idxDate >= 0) cursor.getLong(idxDate) else 0L
                    val id = if (idxId >= 0) cursor.getLong(idxId) else 0L
                    if (body.isNotBlank()) {
                        result.add(InboxSms(id = id, address = address, body = body, dateMillis = date))
                    }
                }
            }
        } catch (e: Exception) {
            // بدون اجازه یا بدون دسترسی — لیست خالی برمی‌گردد
        }
        return result
    }

    /** خواندن پیامک‌های بازه‌ی اخیر (پیش‌فرض: ۶۰ روز) */
    fun readRecent(
        context: Context,
        limit: Int = 300,
        maxAgeDays: Int = 60
    ): List<InboxSms> = readAll(context, limit = limit, maxAgeDays = maxAgeDays)

    /** خواندن همه‌ی پیامک‌های صندوق ورودی که فرستنده‌شان با یکی از شماره‌ها/نام‌های بلوک تطبیق دارد */
    fun readAllForSenders(
        context: Context,
        senders: List<String>,
        limit: Int = 20000
    ): List<InboxSms> {
        if (senders.isEmpty()) return emptyList()
        return readAll(context, limit = limit, maxAgeDays = null)
            .filter { sms -> senders.any { SmsMatcher.senderMatches(sms.address, it) } }
    }

    /** فهرست فرستنده‌های یکتای پیامک‌های اخیر با تعداد پیام و آخرین متن */
    fun uniqueSenders(context: Context, limitRead: Int = 250): List<SenderInfo> {
        val sms = readRecent(context, limit = limitRead, maxAgeDays = 180)
        val map = LinkedHashMap<String, MutableList<InboxSms>>()
        for (item in sms) {
            val key = item.address.trim()
            if (key.isEmpty()) continue
            map.getOrPut(key) { mutableListOf() }.add(item)
        }
        return map.entries
            .map { (address, list) ->
                SenderInfo(
                    address = address,
                    count = list.size,
                    lastBody = list.firstOrNull()?.body ?: "",
                    lastDate = list.firstOrNull()?.dateMillis ?: 0L
                )
            }
            .sortedByDescending { it.lastDate }
    }
}
