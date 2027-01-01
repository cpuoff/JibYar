package com.jibyar.app.sms

import com.jibyar.app.core.Persian

/**
 * جستجوی زنده در پیامک‌های صندوق ورودی گوشی (نسخه‌ی 1.7.0).
 *
 * هم در نام/شماره‌ی فرستنده و هم در متن پیامک می‌گردد. متن و عبارت جستجو پیش از مقایسه
 * نرمال می‌شوند: ارقام فارسی/عربی به انگلیسی، «ي/ى/ئ» به «ی»، «ك» به «ک»، «ة/ۀ» به «ه»،
 * نیم‌فاصله و علامت‌های جهت‌دار به فاصله، چند فاصله‌ی پشت‌سرهم یکی و حروف انگلیسی کوچک.
 * خالص و بدون وابستگی اندرویدی تا در تست‌های JVM بررسی شود.
 */
object SmsInboxSearch {

    private val DIACRITICS = Regex("[\\u064B-\\u065F\\u0670]")
    private val WHITESPACE = Regex("\\s+")

    /** نرمال‌سازی متن برای مقایسه‌ی جستجو */
    fun normalize(input: String): String {
        if (input.isEmpty()) return ""
        val sb = StringBuilder(input.length)
        for (ch in input) {
            val mapped = when (ch) {
                'ي', 'ى', 'ئ' -> 'ی'
                'ك' -> 'ک'
                'ة', 'ۀ', 'ہ' -> 'ه'
                'أ', 'إ', 'آ', 'ٱ' -> 'ا'
                '\u200C', '\u200D', '\u200E', '\u200F', '\u202A', '\u202B', '\u202C',
                '\u202D', '\u202E', '\u2066', '\u2067', '\u2068', '\u2069', '\uFEFF' -> ' '
                else -> ch
            }
            sb.append(mapped)
        }
        val en = Persian.toEn(sb.toString()).lowercase()
        val noDiacritics = en.replace(DIACRITICS, "")
        // جداکننده‌های هزارگان حذف می‌شوند تا «2,500,000» با «2500000» هم پیدا شود
        val noSeparators = noDiacritics
            .replace(",", "")
            .replace("٬", "")
            .replace("،", "")
        return noSeparators.replace(WHITESPACE, " ").trim()
    }

    /** آیا عبارت جستجو در نام/شماره‌ی فرستنده پیداست؟ */
    fun matchesAddress(address: String, query: String): Boolean {
        val q = normalize(query)
        if (q.isEmpty()) return true
        return normalize(address).contains(q)
    }

    /** آیا عبارت جستجو در متن پیامک پیداست؟ */
    fun matchesBody(body: String, query: String): Boolean {
        val q = normalize(query)
        if (q.isEmpty()) return true
        return normalize(body).contains(q)
    }

    /** آیا عبارت جستجو در فرستنده یا متن پیامک پیداست؟ */
    fun matches(address: String, body: String, query: String): Boolean {
        val q = normalize(query)
        if (q.isEmpty()) return true
        return normalize(address).contains(q) || normalize(body).contains(q)
    }

    /** فیلتر فرستنده‌ها بر اساس شماره یا آخرین متن پیامک؛ عبارت خالی یعنی همه. */
    fun filterSenders(senders: List<SenderInfo>, query: String): List<SenderInfo> {
        val q = normalize(query)
        if (q.isEmpty()) return senders
        return senders.filter { info ->
            normalize(info.address).contains(q) || normalize(info.lastBody).contains(q)
        }
    }

    /** فیلتر پیامک‌های صندوق بر اساس فرستنده یا متن؛ عبارت خالی یعنی همه. */
    fun filterMessages(messages: List<InboxSms>, query: String): List<InboxSms> {
        val q = normalize(query)
        if (q.isEmpty()) return messages
        return messages.filter { sms ->
            normalize(sms.address).contains(q) || normalize(sms.body).contains(q)
        }
    }
}
