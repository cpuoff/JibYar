package com.jibyar.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import com.jibyar.app.ui.components.JibFonts

/** حالت ظاهری برنامه — پیش‌فرض: دارک مود (پالت اصلی JibYar) */
enum class ThemeMode { DARK, LIGHT }

/**
 * رنگ‌های خنثی هر حالت. رنگ‌های برند/معنایی (زرشکی، سبز درآمد، صورتی هزینه، کهربایی،
 * رنگ نمودارها و کارت اصلی) در [JibColors] ثابت مانده‌اند و بین دو حالت تغییر نمی‌کنند.
 */
data class JibPalette(
    val background: Color,
    val surface: Color,
    val surfaceHi: Color,
    val ring: Color,
    val hairline: Color,
    val divider: Color,
    val textPrimary: Color,
    val textSecondary: Color
)

val DarkJibPalette = JibPalette(
    background = Color(0xFF1B1720),
    surface = Color(0xFF2B232E),
    surfaceHi = Color(0xFF362D3A),
    ring = Color(0xFF5E3440),
    hairline = Color(0xFF3D3140),
    divider = Color(0xFF3D3140),
    textPrimary = Color(0xFFF4EEF0),
    textSecondary = Color(0xFFA99EA3)
)

/** لایت مود: فقط خنثی‌ها معکوس می‌شوند (پس‌زمینه‌ی روشن، کارت سفید، متن تیره) */
val LightJibPalette = JibPalette(
    background = Color(0xFFF6F3F5),
    surface = Color(0xFFFFFFFF),
    surfaceHi = Color(0xFFEFE8EC),
    ring = Color(0xFFD8C6CD),
    hairline = Color(0xFFE7DCE0),
    divider = Color(0xFFE7DCE0),
    textPrimary = Color(0xFF1D171B),
    textSecondary = Color(0xFF625860)
)

/** وضعیت زنده‌ی تم؛ با تغییر [mode] همه‌ی خواننده‌های [JibColors] دوباره ترکیب می‌شوند. */
object JibThemeState {
    var mode by mutableStateOf(ThemeMode.DARK)
    val palette: JibPalette
        get() = if (mode == ThemeMode.LIGHT) LightJibPalette else DarkJibPalette
}

/**
 * پالت رنگی JibYar — تیره‌ی ذغالی + شرابی/تمشکی با سطوح و خطوط ظریف‌تر.
 * رنگ‌های خنثی از [JibThemeState] خوانده می‌شوند تا با سوئیچ دارک/لایت هماهنگ شوند؛
 * رنگ‌های برند و معنایی در هر دو حالت دست‌نخورده‌اند.
 */
object JibColors {
    private val p: JibPalette get() = JibThemeState.palette

    val isLight: Boolean get() = JibThemeState.mode == ThemeMode.LIGHT

    val Background: Color get() = p.background
    val Surface: Color get() = p.surface
    val SurfaceHi: Color get() = p.surfaceHi
    val Ring: Color get() = p.ring
    val Hairline: Color get() = p.hairline
    val Divider: Color get() = p.divider
    val TextPrimary: Color get() = p.textPrimary
    val TextSecondary: Color get() = p.textSecondary

    // ---------- رنگ‌های برند: در هر دو حالت ثابت ----------
    val Hero = Color(0xFF3A1522)
    val HeroTop = Color(0xFF5B2032)
    val HeroGlow = Color(0xFF7A3550)
    val HeroBorder = Color(0xFF6E3145)
    val Accent = Color(0xFF9E445A)
    val AccentSoft = Color(0xFFD08CA1)

    /** متن‌های روی کارت اصلی/کارت‌های زرشکی: در لایت مود هم روشن می‌مانند */
    val HeroText = Color(0xFFF4EEF0)
    val HeroTextDim = Color(0xFFD9C7CE)

    // ---------- رنگ‌های معنایی: در هر دو حالت ثابت ----------
    val Income = Color(0xFF6DC296)
    val Expense = Color(0xFFE07A8E)
    val Warning = Color(0xFFD9B26F)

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

private val JibDarkColorScheme = darkColorScheme(
    primary = JibColors.Accent,
    onPrimary = Color.White,
    primaryContainer = JibColors.Hero,
    onPrimaryContainer = JibColors.HeroText,
    secondary = JibColors.Warning,
    onSecondary = Color(0xFF2A1F0D),
    tertiary = JibColors.Income,
    background = DarkJibPalette.background,
    onBackground = DarkJibPalette.textPrimary,
    surface = DarkJibPalette.surface,
    onSurface = DarkJibPalette.textPrimary,
    surfaceVariant = DarkJibPalette.surfaceHi,
    onSurfaceVariant = DarkJibPalette.textSecondary,
    outline = DarkJibPalette.hairline,
    error = JibColors.Expense,
    onError = Color(0xFF2A0A11)
)

private val JibLightColorScheme = lightColorScheme(
    primary = JibColors.Accent,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFF3DDE3),
    onPrimaryContainer = LightJibPalette.textPrimary,
    secondary = JibColors.Warning,
    onSecondary = Color(0xFF2A1F0D),
    tertiary = JibColors.Income,
    background = LightJibPalette.background,
    onBackground = LightJibPalette.textPrimary,
    surface = LightJibPalette.surface,
    onSurface = LightJibPalette.textPrimary,
    surfaceVariant = LightJibPalette.surfaceHi,
    onSurfaceVariant = LightJibPalette.textSecondary,
    outline = LightJibPalette.hairline,
    error = JibColors.Expense,
    onError = Color(0xFFFFFFFF)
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
    val mode = JibThemeState.mode
    MaterialTheme(
        colorScheme = if (mode == ThemeMode.LIGHT) JibLightColorScheme else JibDarkColorScheme,
        typography = JibTypography,
        content = content
    )
}
