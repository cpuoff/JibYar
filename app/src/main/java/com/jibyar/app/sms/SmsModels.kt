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
