package com.jibyar.app.core

/**
 * ابزارهای تبدیل و قالب‌بندی ارقام.
 *
 * از نسخه‌ی 1.1.0 همه‌ی اعداد نمایشی با ارقام انگلیسی (0123456789) نشان داده می‌شوند؛
 * اما ورودی کاربر همچنان ارقام فارسی (۰-۹)، عربی (٠-٩) و انگلیسی (0-9) را می‌پذیرد.
 * هیچ وابستگی خارجی ندارد تا در تست‌های واحد هم بدون اندروید کار کند.
 */
object Persian {

    private const val FA_ZERO = '۰' // \u06F0
    private const val FA_NINE = '۹' // \u06F9
    private const val AR_ZERO = '٠' // \u0660
    private const val AR_NINE = '٩' // \u0669

    /**
     * نمایش اعداد در کل برنامه با ارقام انگلیسی انجام می‌شود.
     * این تابع برای سازگاری با کدهای قبلی باقی مانده و رشته را بدون تغییر برمی‌گرداند.
     */
    fun toFa(input: String): String = input

    /** ارقام فارسی و عربی را به انگلیسی تبدیل می‌کند. */
    fun toEn(input: String): String {
        val sb = StringBuilder(input.length)
        for (c in input) {
            when {
                c in '0'..'9' -> sb.append(c)
                c in FA_ZERO..FA_NINE -> sb.append(('0'.code + (c - FA_ZERO)).toChar())
                c in AR_ZERO..AR_NINE -> sb.append(('0'.code + (c - AR_ZERO)).toChar())
                c == '٫' || c == '\u066B' -> sb.append('.')
                c == '٬' || c == '\u066C' -> sb.append(',')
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

    /** "250000" -> "250,000" */
    fun money(value: Long): String = group(value)

    /** "250000" -> "250,000 تومان" */
    fun moneyT(value: Long): String = money(value) + " تومان"

    /** هر رشته‌ای شامل ارقام فارسی/عربی/انگلیسی/کاما را به Long تبدیل می‌کند. */
    fun parseLong(input: String): Long? {
        val cleaned = toEn(input).filter { it.isDigit() }
        if (cleaned.isEmpty()) return null
        return cleaned.toLongOrNull()
    }

    /** ساعت محلی به شکل "14:30" با ارقام انگلیسی */
    fun timeOfDay(millis: Long): String {
        val cal = java.util.Calendar.getInstance()
        cal.timeInMillis = millis
        val h = cal.get(java.util.Calendar.HOUR_OF_DAY)
        val m = cal.get(java.util.Calendar.MINUTE)
        val hh = if (h < 10) "0$h" else "$h"
        val mm = if (m < 10) "0$m" else "$m"
        return "$hh:$mm"
    }

    /** ارقام را با جداکننده‌ی هزارگان برمی‌گرداند. */
    fun formatGroupedFa(value: Long): String = group(value)

    /** درصد با یک رقم اعشار، مثلاً 34.5٪ */
    fun percent(fraction: Float): String {
        val value = (fraction * 1000f).toInt() / 10f
        return "$value٪"
    }
}
