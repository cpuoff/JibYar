package com.jibyar.app.sms

/** واحد پول پیامک بانکی: ریال (خودکار تقسیم بر ۱۰) یا تومان */
enum class CurrencyUnit(val label: String) {
    RIAL("ریال"),
    TOMAN("تومان");

    companion object {
        fun fromName(name: String?): CurrencyUnit = entries.firstOrNull { it.name == name } ?: RIAL
    }
}

/** نقش هر عدد/تاریخ در نمونه پیامک */
enum class TokenRole(val label: String) {
    AMOUNT("مبلغ"),
    BALANCE("مانده حساب"),
    DATE("تاریخ"),
    TIME("ساعت"),
    IGNORE("نادیده");

    companion object {
        fun fromName(name: String?): TokenRole = entries.firstOrNull { it.name == name } ?: IGNORE
    }
}

/** یک قطعه‌ی عددی در متن نمونه */
data class SmsToken(
    val start: Int,
    val end: Int,
    val text: String,
    val role: TokenRole = TokenRole.IGNORE
)

/**
 * نتیجه‌ی خلاصه و ساخت‌یافته‌ی اسکن صندوق ورودی پیامک.
 * به‌جای پیام مبهم «پیامکی پیدا نشد»، به کاربر می‌گوید کجای مسیر (فرستنده یا الگوی regex) گیر کرده است.
 */
data class SmsScanResult(
    val totalRead: Int = 0,
    val matchedSender: Int = 0,
    val matchedRegex: Int = 0,
    val addedNew: Int = 0,
    val skippedDuplicate: Int = 0
) {
    /** پیام فارسی کامل برای نمایش در صفحه */
    fun summaryFa(): String {
        if (totalRead == 0) {
            return "هیچ پیامکی در صندوق ورودی خوانده نشد؛ یا صندوق خالی است یا اجازه‌ی خواندن پیامک داده نشده است."
        }
        val base = buildString {
            append("از ")
            append(totalRead)
            append(" پیامک خوانده‌شده: ")
            append(matchedSender)
            append(" فرستنده تطبیق داشت، ")
            append(matchedRegex)
            append(" با الگو تطبیق داشت، ")
            append(addedNew)
            append(" تراکنش جدید ثبت شد")
            if (skippedDuplicate > 0) {
                append(" و ")
                append(skippedDuplicate)
                append(" تکراری رد شد")
            }
            append(".")
        }
        val hint = when {
            matchedSender == 0 ->
                "\nهیچ فرستنده‌ای با شماره‌ها/نام‌های بلوک‌ها نخواند؛ فرستنده‌ی بلوک را بررسی کن (مثلاً «Bank Mellat»)."
            matchedRegex == 0 ->
                "\nفرستنده تطبیق داشت ولی الگوی regex با هیچ پیامکی نخواند؛ نمونه و الگوی برداشت/واریز را در بلوک بررسی کن."
            addedNew == 0 && skippedDuplicate == 0 ->
                "\nبا وجود تطبیق، تراکنشی ثبت نشد؛ مبلغ استخراج‌شده (یا واحد ریال/تومان) را بررسی کن."
            else -> ""
        }
        return base + hint
    }
}
