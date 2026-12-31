package com.jibyar.app.ui.components

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text as MaterialText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.isSpecified
import com.jibyar.app.R

/**
 * فونت‌های JibYar (نسخه‌ی 1.3.0):
 *
 * - [SfProRounded]: فونت اصلی لاتین/عدد (SF Pro Rounded Regular).
 *   این فونت هیچ گلیف عربی/فارسی ندارد؛ اگر مستقیم برای متن فارسی استفاده شود
 *   حروف فارسی به فونت سیستم می‌افتند (یا در بدترین حالت مربع خالی).
 * - [Vazirmatn]: فونت فارسی مدرن و خوانا (وزن‌های Regular/Medium/Bold/ExtraBold).
 *
 * [JibText] برای هر متن، بازه‌های فارسی و لاتین/عددی را جدا می‌کند:
 * هر حرف انگلیسی و هر رقم با SF Pro Rounded و هر حرف فارسی با Vazirmatn رندر می‌شود؛
 * بنابراین هیچ مربع خالی (tofu) و هیچ افتادن ناخواسته به فونت سیستم پیش نمی‌آید.
 */
object JibFonts {

    /** فونت رندِ لاتین/عددی — SF Pro Rounded Regular */
    val SfProRounded: FontFamily = FontFamily(
        Font(R.font.sf_pro_rounded_regular, weight = FontWeight.Normal)
    )

    /** فونت فارسی — Vazirmatn با چهار وزن */
    val Vazirmatn: FontFamily = FontFamily(
        Font(R.font.vazirmatn_regular, weight = FontWeight.Normal),
        Font(R.font.vazirmatn_medium, weight = FontWeight.Medium),
        Font(R.font.vazirmatn_bold, weight = FontWeight.Bold),
        Font(R.font.vazirmatn_extrabold, weight = FontWeight.ExtraBold)
    )

    /** فونت پایه‌ی متن‌های برنامه (فارسی) */
    val Default: FontFamily = Vazirmatn
}

/** یک بازه‌ی متنی و این‌که با فونت لاتین (SF Pro Rounded) رندر شود یا فارسی (Vazirmatn) */
data class FontRun(val start: Int, val end: Int, val latinFont: Boolean)

/**
 * تقسیم‌بندی خالص (بدون وابستگی اندرویدی) متن به بازه‌های فارسی/لاتین؛
 * برای تست واحد هم قابل استفاده است.
 */
object JibFontRouting {

    /** آیا این کدپوینت از خط عربی/فارسی است (شامل حروف فارسی، اعراب، ارقام فارسی و نیم‌فاصله)؟ */
    fun isPersianCodePoint(code: Int): Boolean =
        code in 0x0600..0x06FF ||
            code in 0x0750..0x077F ||
            code in 0x08A0..0x08FF ||
            code in 0xFB50..0xFDFF ||
            code in 0xFE70..0xFEFF ||
            code == 0x200C

    /** حرف انگلیسی یا رقم لاتین (برای انتخاب SF Pro Rounded) */
    fun isLatinLetterOrDigit(code: Int): Boolean =
        code in 0x30..0x39 || // 0-9
            code in 0x41..0x5A || // A-Z
            code in 0x61..0x7A || // a-z
            code in 0x00C0..0x024F // حروف لاتین توسعه‌یافته

    /** بازه‌های متن را برمی‌گرداند: بازه‌ای که دست‌کم یک حرف یا رقم لاتین دارد latinFont=true. */
    fun runs(text: String): List<FontRun> {
        if (text.isEmpty()) return emptyList()
        val result = ArrayList<FontRun>()
        val n = text.length
        var i = 0
        while (i < n) {
            val cp = text.codePointAt(i)
            if (isPersianCodePoint(cp)) {
                var j = i + Character.charCount(cp)
                while (j < n) {
                    val next = text.codePointAt(j)
                    if (!isPersianCodePoint(next)) break
                    j += Character.charCount(next)
                }
                result.add(FontRun(i, j, false))
                i = j
            } else {
                var j = i
                var hasLatin = false
                while (j < n) {
                    val next = text.codePointAt(j)
                    if (isPersianCodePoint(next)) break
                    if (isLatinLetterOrDigit(next)) hasLatin = true
                    j += Character.charCount(next)
                }
                result.add(FontRun(i, j, hasLatin))
                i = j
            }
        }
        return result
    }
}

/**
 * متن را به بازه‌های فارسی/غیرفارسی تقسیم می‌کند:
 * بازه‌ای که دست‌کم یک حرف یا رقم لاتین دارد با SF Pro Rounded،
 * و بازه‌های فارسی (و نشانه‌های تنها) با Vazirmatn رندر می‌شوند.
 */
fun jibStyledText(text: String): AnnotatedString {
    if (text.isEmpty()) return AnnotatedString(text)
    val builder = AnnotatedString.Builder(text)
    for (run in JibFontRouting.runs(text)) {
        val family = if (run.latinFont) JibFonts.SfProRounded else JibFonts.Vazirmatn
        builder.addStyle(SpanStyle(fontFamily = family), run.start, run.end)
    }
    return builder.toAnnotatedString()
}

/** VisualTransformation برای فیلدهای متنی: ارقام/لاتین با SF Pro Rounded و فارسی با Vazirmatn. */
object JibFontVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText =
        TransformedText(jibStyledText(text.text), OffsetMapping.Identity)
}

/**
 * جایگزین `Text` متریال: همان امضای کامل `Text` را دارد با این تفاوت که
 * برای هر بازه‌ی متن، فونت مناسب (SF Pro Rounded برای لاتین/عدد، Vazirmatn برای فارسی) را اعمال می‌کند.
 */
@Composable
fun JibText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontStyle: FontStyle? = null,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textDecoration: TextDecoration? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    onTextLayout: ((TextLayoutResult) -> Unit)? = null,
    style: TextStyle = LocalTextStyle.current
) {
    val styled = remember(text) { jibStyledText(text) }
    val mergedStyle = style.copy(
        color = if (color != Color.Unspecified) color else style.color,
        fontSize = if (fontSize.isSpecified) fontSize else style.fontSize,
        fontStyle = fontStyle ?: style.fontStyle,
        fontWeight = fontWeight ?: style.fontWeight,
        fontFamily = fontFamily ?: style.fontFamily ?: JibFonts.Default,
        letterSpacing = if (letterSpacing.isSpecified) letterSpacing else style.letterSpacing,
        textDecoration = textDecoration ?: style.textDecoration,
        textAlign = textAlign ?: style.textAlign,
        lineHeight = if (lineHeight.isSpecified) lineHeight else style.lineHeight
    )
    if (onTextLayout == null) {
        MaterialText(
            text = styled,
            modifier = modifier,
            style = mergedStyle,
            overflow = overflow,
            softWrap = softWrap,
            maxLines = maxLines,
            minLines = minLines
        )
    } else {
        MaterialText(
            text = styled,
            modifier = modifier,
            style = mergedStyle,
            overflow = overflow,
            softWrap = softWrap,
            maxLines = maxLines,
            minLines = minLines,
            onTextLayout = onTextLayout
        )
    }
}
