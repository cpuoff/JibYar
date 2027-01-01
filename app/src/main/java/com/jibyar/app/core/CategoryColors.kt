package com.jibyar.app.core

import androidx.compose.ui.graphics.Color

/** رنگ‌های پیشنهادی دسته‌ی جدید (نسخه‌ی 1.6.0) و تبدیل امن کد HEX به Color */
object CategoryColors {

    val Palette: List<String> = listOf(
        "#E07A8E", // صورتی
        "#D9B26F", // کهربایی
        "#6DC296", // سبز
        "#8FA6F2", // آبی
        "#C68FE0", // بنفش
        "#E09A6F", // نارنجی
        "#63C3C9", // فیروزه‌ای
        "#E6D27A", // زرد
        "#F28FB3", // صورتی روشن
        "#9E445A"  // زرشکی
    )

    /** کد HEX (مثل "#E07A8E" یا "E07A8E") را به Color تبدیل می‌کند؛ نامعتبر → null */
    fun parseHex(hex: String?): Color? {
        val cleaned = hex?.trim()?.removePrefix("#") ?: return null
        if (cleaned.length != 6 && cleaned.length != 8) return null
        val value = cleaned.toLongOrNull(16) ?: return null
        return if (cleaned.length == 6) {
            Color(0xFF000000L or value)
        } else {
            Color(value)
        }
    }

    /** انتخاب رنگ پیشنهادی بعدی برای دسته‌ی جدید (بر اساس تعداد دسته‌های موجود) */
    fun suggestion(index: Int): String = Palette[((index % Palette.size) + Palette.size) % Palette.size]
}
