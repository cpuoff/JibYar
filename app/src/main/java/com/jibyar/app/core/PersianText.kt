package com.jibyar.app.core

/**
 * ابزارهای تبدیل ارقام فارسی/عربی به انگلیسی و برعکس + قالب‌بندی مبلغ.
 * هیچ وابستگی خارجی ندارد تا در تست‌های واحد هم بدون اندروید کار کند.
 */
object Persian {

    private const val FA_ZERO = '۰' // \u06F0
    private const val FA_NINE = '۹' // \u06F9
    private const val AR_ZERO = '٠' // \u0660
    private const val AR_NINE = '٩' // \u0669

    /** ارقام انگلیسی را به فارسی تبدیل می‌کند (فقط 0-9). */
    fun toFa(input: String): String {
        val sb = StringBuilder(input.length)
        for (c in input) {
            if (c in '0'..'9') sb.append((FA_ZERO.code + (c - '0')).toChar()) else sb.append(c)
        }
        return sb.toString()
    }

    /** ارقام فارسی و عربی را به انگلیسی تبدیل می‌کند. */
    fun toEn(input: String): String {
        val sb = StringBuilder(input.length)
        for (c in input) {
            when {
                c in FA_ZERO..FA_NINE -> sb.append(('0'.code + (c - FA_ZERO)).toChar())
                c in AR_ZERO..AR_NINE -> sb.append(('0'.code + (c - AR_ZERO)).toChar())
                else -> sb.append(c)
            }
        }
        return sb.toString()
    }

    /** جداکننده‌ی هزارگان: "250000" -> "250,000" */
    fun group(value: Long): String {
        val negative = value < 0
        val digits = kotlin.math.abs(value).toString()
        val sb = StringBuilder()
        val len = digits.length
        for (i in 0 until len) {
            if (i > 0 && (len - i) % 3 == 0) sb.append(',')
            sb.append(digits[i])
        }
        return if (negative) "-$sb" else sb.toString()
    }

    /** "250000" -> "۲۵۰,۰۰۰" */
    fun money(value: Long): String = toFa(group(value))

    /** "250000" -> "۲۵۰,۰۰۰ تومان" */
    fun moneyT(value: Long): String = money(value) + " تومان"

    /** هر رشته‌ای شامل ارقام فارسی/انگلیسی/کاما را به Long تبدیل می‌کند. */
    fun parseLong(input: String): Long? {
        val cleaned = toEn(input).filter { it.isDigit() }
        if (cleaned.isEmpty()) return null
        return cleaned.toLongOrNull()
    }

    /** ارقام را با جداکننده‌ی هزارگان و به‌صورت فارسی برمی‌گرداند. */
    fun formatGroupedFa(value: Long): String = toFa(group(value))
}
