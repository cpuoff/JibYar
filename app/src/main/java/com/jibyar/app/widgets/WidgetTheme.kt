package com.jibyar.app.widgets

/**
 * پالت رنگی ویجت‌های صفحه‌ی خانه (نسخه‌ی 1.7.0) هماهنگ با تم ذخیره‌شده‌ی برنامه
 * (`Prefs.themeMode()`). رنگ‌های معنایی (سبز درآمد، صورتی خرج، کهربایی هشدار، زرشکی برند)
 * در هر دو تم ثابت‌اند و فقط رنگ‌های خنثی (پس‌زمینه، سطح، متن‌ها) بین دارک و لایت عوض می‌شوند.
 */
object WidgetTheme {

    data class Palette(
        val light: Boolean,
        val background: Int,
        val surface: Int,
        val surfaceHi: Int,
        val hairline: Int,
        val textPrimary: Int,
        val textSecondary: Int,
        val accent: Int,
        val accentSoft: Int,
        val income: Int,
        val expense: Int,
        val warning: Int,
        val onAccent: Int
    )

    private const val INCOME = 0xFF6DC296.toInt()
    private const val EXPENSE = 0xFFE07A8E.toInt()
    private const val WARNING = 0xFFD9B26F.toInt()
    private const val ACCENT = 0xFF9E445A.toInt()
    private const val ACCENT_SOFT = 0xFFD08CA1.toInt()

    val Dark = Palette(
        light = false,
        background = 0xFF1B1720.toInt(),
        surface = 0xFF2B232E.toInt(),
        surfaceHi = 0xFF362D3A.toInt(),
        hairline = 0xFF3D3140.toInt(),
        textPrimary = 0xFFF4EEF0.toInt(),
        textSecondary = 0xFFA99EA3.toInt(),
        accent = ACCENT,
        accentSoft = ACCENT_SOFT,
        income = INCOME,
        expense = EXPENSE,
        warning = WARNING,
        onAccent = 0xFFFFFFFF.toInt()
    )

    val Light = Palette(
        light = true,
        background = 0xFFF6F3F5.toInt(),
        surface = 0xFFFFFFFF.toInt(),
        surfaceHi = 0xFFEFE8EC.toInt(),
        hairline = 0xFFE7DCE0.toInt(),
        textPrimary = 0xFF1D171B.toInt(),
        textSecondary = 0xFF625860.toInt(),
        accent = ACCENT,
        accentSoft = 0xFF9E445A.toInt(),
        income = INCOME,
        expense = EXPENSE,
        warning = WARNING,
        onAccent = 0xFFFFFFFF.toInt()
    )

    fun palette(light: Boolean): Palette = if (light) Light else Dark
}
