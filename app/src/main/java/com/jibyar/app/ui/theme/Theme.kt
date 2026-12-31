package com.jibyar.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import com.jibyar.app.ui.components.JibFonts

/** پالت رنگی JibYar — تیره‌ی ذغالی + شرابی/تمشکی با سطوح و خطوط ظریف‌تر */
object JibColors {
    val Background = Color(0xFF1B1720)
    val Surface = Color(0xFF2B232E)
    val SurfaceHi = Color(0xFF362D3A)
    val Hero = Color(0xFF3A1522)
    val HeroTop = Color(0xFF5B2032)
    val HeroGlow = Color(0xFF7A3550)
    val HeroBorder = Color(0xFF6E3145)
    val Accent = Color(0xFF9E445A)
    val AccentSoft = Color(0xFFD08CA1)
    val Ring = Color(0xFF5E3440)
    val Hairline = Color(0xFF3D3140)
    val TextPrimary = Color(0xFFF4EEF0)
    val TextSecondary = Color(0xFFA99EA3)
    val Income = Color(0xFF6DC296)
    val Expense = Color(0xFFE07A8E)
    val Warning = Color(0xFFD9B26F)
    val Divider = Color(0xFF3D3140)

    /** پالت رنگی نمودارها (دسته‌ها / دونات) */
    val ChartPalette = listOf(
        Color(0xFFE07A8E),
        Color(0xFFD9B26F),
        Color(0xFF6DC296),
        Color(0xFF8FA6F2),
        Color(0xFFC68FE0),
        Color(0xFFE09A6F),
        Color(0xFF63C3C9),
        Color(0xFFE6D27A),
        Color(0xFFB5B5C9),
        Color(0xFFF28FB3)
    )
}

private val JibColorScheme = darkColorScheme(
    primary = JibColors.Accent,
    onPrimary = Color.White,
    primaryContainer = JibColors.Hero,
    onPrimaryContainer = JibColors.TextPrimary,
    secondary = JibColors.Warning,
    onSecondary = Color(0xFF2A1F0D),
    tertiary = JibColors.Income,
    background = JibColors.Background,
    onBackground = JibColors.TextPrimary,
    surface = JibColors.Surface,
    onSurface = JibColors.TextPrimary,
    surfaceVariant = JibColors.SurfaceHi,
    onSurfaceVariant = JibColors.TextSecondary,
    outline = JibColors.Hairline,
    error = JibColors.Expense,
    onError = Color(0xFF2A0A11)
)

/** همه‌ی اعداد با ارقام هم‌عرض (tabular numerals) تا در جدول‌ها و نمودارها دقیقاً زیر هم بنشینند */
private fun TextStyle.tnum(): TextStyle =
    copy(fontFeatureSettings = "tnum", fontFamily = JibFonts.Default)

private val JibTypography: Typography = Typography().let { t ->
    Typography(
        displayLarge = t.displayLarge.tnum(),
        displayMedium = t.displayMedium.tnum(),
        displaySmall = t.displaySmall.tnum(),
        headlineLarge = t.headlineLarge.tnum(),
        headlineMedium = t.headlineMedium.tnum(),
        headlineSmall = t.headlineSmall.tnum(),
        titleLarge = t.titleLarge.tnum(),
        titleMedium = t.titleMedium.tnum(),
        titleSmall = t.titleSmall.tnum(),
        bodyLarge = t.bodyLarge.tnum(),
        bodyMedium = t.bodyMedium.tnum(),
        bodySmall = t.bodySmall.tnum(),
        labelLarge = t.labelLarge.tnum(),
        labelMedium = t.labelMedium.tnum(),
        labelSmall = t.labelSmall.tnum()
    )
}

@Composable
fun JibYarTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = JibColorScheme,
        typography = JibTypography,
        content = content
    )
}
