package com.jibyar.app.core

/**
 * قالب‌بندی عددی فیلدهای ورودی (نسخه‌ی 1.6.1):
 * جدا کردن سه‌رقمی بخش صحیح با کاما و نگه‌داشتن بخش اعشار (مثلاً 1,250.05).
 * خالص و بدون وابستگی اندرویدی تا در تست‌های واحد بررسی شود.
 */
object AmountFormatting {

    /** فقط بخش صحیح را سه‌رقمی با کاما جدا می‌کند؛ نقطه‌ی اعشار و ارقام اعشار دست‌نخورده می‌مانند. */
    fun group(input: String): String {
        if (input.isEmpty()) return input
        val negative = input.startsWith("-")
        val body = if (negative) input.substring(1) else input
        val dot = body.indexOf('.')
        val intPart = if (dot >= 0) body.substring(0, dot) else body
        val fracPart = if (dot >= 0) body.substring(dot) else ""
        val sb = StringBuilder(intPart.length + intPart.length / 3 + fracPart.length + 1)
        if (negative) sb.append('-')
        for (i in intPart.indices) {
            if (i > 0 && (intPart.length - i) % 3 == 0) sb.append(',')
            sb.append(intPart[i])
        }
        sb.append(fracPart)
        return sb.toString()
    }

    /**
     * ورودی خام کاربر را به متن عددی تمیز (بدون کاما) تبدیل می‌کند:
     * - ارقام فارسی/عربی به انگلیسی، ممیز عربی «٫» به نقطه
     * - فقط رقم و (در صورت [allowDecimal]) یک نقطه؛ بقیه‌ی کاراکترها حذف می‌شوند
     */
    fun sanitizeNumericInput(raw: String, allowDecimal: Boolean): String {
        val en = Persian.toEn(raw)
        val sb = StringBuilder(en.length)
        var dotSeen = false
        for (c in en) {
            when {
                c.isDigit() -> sb.append(c)
                allowDecimal && (c == '.' || c == '٫') && !dotSeen -> {
                    dotSeen = true
                    sb.append('.')
                }
                else -> Unit
            }
        }
        // اگر نقطه اول ورودی آمد، یک صفر ابتدایی می‌گذاریم تا «.5» به «0.5» تبدیل شود
        if (sb.startsWith(".")) sb.insert(0, '0')
        return sb.toString()
    }
}
