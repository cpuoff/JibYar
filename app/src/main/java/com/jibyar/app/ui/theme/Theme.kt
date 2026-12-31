package com.jibyar.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** پالت رنگی جیب‌یار — منطبق با طرح تیره‌ی شرابی/تمشکی */
object JibColors {
    val Background = Color(0xFF1A161C)
    val Surface = Color(0xFF272229)
    val SurfaceHi = Color(0xFF302A33)
    val Hero = Color(0xFF4E1E2C)
    val HeroTop = Color(0xFF5A2332)
    val HeroBorder = Color(0xFF6A2C3E)
    val Accent = Color(0xFF9E445A)
    val AccentSoft = Color(0xFFC2738A)
    val Ring = Color(0xFF5E3440)
    val TextPrimary = Color(0xFFF4EEF0)
    val TextSecondary = Color(0xFFA99EA3)
    val Income = Color(0xFF6DC296)
    val Expense = Color(0xFFE07A8E)
    val Saving = Color(0xFFD9B26F)
    val Divider = Color(0xFF3A333D)
}

private val JibColorScheme = darkColorScheme(
    primary = JibColors.Accent,
    onPrimary = Color.White,
    primaryContainer = JibColors.Hero,
    onPrimaryContainer = JibColors.TextPrimary,
    secondary = JibColors.Saving,
    onSecondary = Color(0xFF2A1F0D),
    tertiary = JibColors.Income,
    background = JibColors.Background,
    onBackground = JibColors.TextPrimary,
    surface = JibColors.Surface,
    onSurface = JibColors.TextPrimary,
    surfaceVariant = JibColors.SurfaceHi,
    onSurfaceVariant = JibColors.TextSecondary,
    outline = JibColors.Ring,
    error = JibColors.Expense,
    onError = Color(0xFF2A0A11)
)

@Composable
fun JibYarTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = JibColorScheme,
        content = content
    )
}
