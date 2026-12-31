package com.jibyar.app.sms

import com.jibyar.app.core.JalaliCalendar
import com.jibyar.app.core.JalaliDate
import com.jibyar.app.core.Persian
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale

/** نتیجه‌ی تطبیق الگو با یک پیامک */
data class ParsedSms(
    val amountRaw: String,
    val balanceRaw: String?,
    val dateRaw: String?,
    val timeRaw: String?
)

/** اجرای الگو روی متن پیامک و استخراج مبلغ/مانده/تاریخ/ساعت */
object SmsParser {

    /**
     * یکسان‌سازی متن پیامک و الگو:
     * - تبدیل \r\n و \r به \n
     * - حذف نیم‌فاصله (ZWNJ) و علامت‌های جهت‌دار چپ‌به‌راست/راست‌به‌چپ
     * - یکسان‌سازی «ی/ي» و «ک/ك» عربی به فارسی
     */
    fun normalizeText(input: String): String {
        if (input.isEmpty()) return input
        val sb = StringBuilder(input.length)
        var i = 0
        while (i < input.length) {
            val c = input[i]
            when {
                c == '\r' -> {
                    if (i + 1 < input.length && input[i + 1] == '\n') i++
                    sb.append('\n')
                }
                c == '\n' -> sb.append('\n')
                c == '\u200C' -> {
                    // نیم‌فاصله حذف می‌شود
                }
                c == '\u200E' || c == '\u200F' || c == '\u202A' || c == '\u202B' ||
                    c == '\u202C' || c == '\u202D' || c == '\u202E' || c == '\u2066' ||
                    c == '\u2067' || c == '\u2068' || c == '\u2069' || c == '\uFEFF' -> {
                    // علامت‌های جهت‌دهی و BOM حذف می‌شوند
                }
                c == 'ي' || c == '\u0649' -> sb.append('ی')
                c == 'ك' -> sb.append('ک')
                else -> sb.append(c)
            }
            i++
        }
        return sb.toString()
    }

    fun isRegexValid(pattern: String): Boolean {
        if (pattern.isBlank()) return false
        return try {
            Regex(normalizeText(pattern))
            true
        } catch (e: Exception) {
            false
        }
    }

    fun parse(text: String, pattern: String): ParsedSms? {
        if (pattern.isBlank() || text.isBlank()) return null
        val regex = try {
            Regex(
                normalizeText(pattern),
                setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
            )
        } catch (e: Exception) {
            return null
        }
        val match = regex.find(normalizeText(text)) ?: return null
        val groups = match.groups

        fun group(name: String): String? {
            return try {
                groups[name]?.value?.trim()?.takeIf { it.isNotEmpty() }
            } catch (e: Exception) {
                null
            }
        }

        val amount = group("amount") ?: return null
        return ParsedSms(
            amountRaw = amount,
            balanceRaw = group("balance"),
            dateRaw = group("date"),
            timeRaw = group("time")
        )
    }

    /** تبدیل عدد استخراج‌شده به تومان؛ برای ریال خودکار بر ۱۰ تقسیم می‌شود. */
    fun toToman(rawNumber: String, unit: CurrencyUnit): Long {
        val clean = Persian.toEn(rawNumber).filter { it.isDigit() || it == '.' }
        if (clean.isEmpty()) return 0L
        val normalized = if (clean.count { it == '.' } > 1) clean.replace(".", "") else clean
        val value = try {
            BigDecimal(normalized)
        } catch (e: Exception) {
            return 0L
        }
        val toman = if (unit == CurrencyUnit.RIAL) value.movePointLeft(1) else value
        return try {
            toman.setScale(0, RoundingMode.DOWN).toLong()
        } catch (e: Exception) {
            0L
        }
    }

    /** تاریخ شمسی داخل پیامک را به JalaliDate تبدیل می‌کند (\"1405/10/10\"، \"۱۴۰۵-۱۰-۱۰\"، \"14051010\") */
    fun parseDate(raw: String?): JalaliDate? {
        if (raw.isNullOrBlank()) return null
        val plain = Persian.toEn(raw).trim()
        val m = Regex("^(\\d{2,4})[/\\-.](\\d{1,2})[/\\-.](\\d{1,4})$").find(plain)
        if (m != null) {
            val a = m.groupValues[1].toInt()
            val b = m.groupValues[2].toInt()
            val c = m.groupValues[3].toInt()
            val y: Int
            val mo: Int
            val d: Int
            when {
                a >= 1300 -> {
                    y = a; mo = b; d = c
                }
                c >= 1300 -> {
                    y = c; mo = b; d = a
                }
                c in 1..31 -> {
                    y = 1400 + a; mo = b; d = c
                }
                else -> return null
            }
            return validated(y, mo, d)
        }
        if (plain.matches(Regex("^\\d{8}$"))) {
            val y = plain.substring(0, 4).toInt()
            val mo = plain.substring(4, 6).toInt()
            val d = plain.substring(6, 8).toInt()
            return validated(y, mo, d)
        }
        return null
    }

    private fun validated(y: Int, mo: Int, d: Int): JalaliDate? {
        if (y !in 1250..1500) return null
        if (mo !in 1..12) return null
        if (d !in 1..JalaliCalendar.monthLength(y, mo)) return null
        return JalaliDate(y, mo, d)
    }

    /** "14:30" -> 870 (دقیقه از نیمه‌شب) */
    fun parseTimeMinutes(raw: String?): Int? {
        if (raw.isNullOrBlank()) return null
        val m = Regex("^(\\d{1,2}):(\\d{2})").find(Persian.toEn(raw).trim()) ?: return null
        val h = m.groupValues[1].toInt()
        val min = m.groupValues[2].toInt()
        if (h !in 0..23 || min !in 0..59) return null
        return h * 60 + min
    }
}

/**
 * تطبیق فرستنده‌ی پیامک با فرستنده‌های ثبت‌شده در بلوک.
 *
 * دو نوع فرستنده پشتیبانی می‌شود:
 * - عددی: «+9830001234»، «0098...»، «30001234»، «09123456789» (یکسان‌سازی +98/0098/98/0)
 * - حروفی/حروف‌عددی: «Bank Mellat»، «bankmellat»، «BANK MELLAT»، «BlueBank»، «Melli»
 *   (حروف کوچک + حذف فاصله/خط تیره/علامت‌ها → «bankmellat»)
 */
object SmsMatcher {

    private val FA_DIGITS = '۰'..'۹'
    private val AR_DIGITS = '٠'..'٩'

    fun hasLetters(input: String): Boolean = input.any { it.isLetter() }

    private fun isDigitChar(c: Char): Boolean =
        c in '0'..'9' || c in FA_DIGITS || c in AR_DIGITS

    private fun isAsciiDigit(c: Char): Boolean = c in '0'..'9'

    /** حذف فاصله/خط تیره/ +۹۸ و صفر ابتدایی برای مقایسه‌ی شماره‌های عددی */
    fun normalizeNumber(input: String): String {
        var d = Persian.toEn(input).filter { isAsciiDigit(it) }
        if (d.startsWith("0098")) {
            d = d.removePrefix("0098")
        } else if (d.startsWith("98") && d.length > 10) {
            d = d.removePrefix("98")
        }
        if (d.startsWith("0") && d.length >= 10) {
            d = d.removePrefix("0")
        }
        return d
    }

    /**
     * یکسان‌سازی فرستنده‌ی حروفی: حروف کوچک + یکسان‌سازی ی/ک + حذف فاصله، خط تیره، زیرخط و علامت‌ها.
     * «Bank Mellat» → «bankmellat»
     */
    fun normalizeAlphanumeric(input: String): String {
        val normalized = SmsParser.normalizeText(input).lowercase(Locale.ROOT)
        val sb = StringBuilder(normalized.length)
        for (c in normalized) {
            if (c.isLetterOrDigit() || c in FA_DIGITS || c in AR_DIGITS) {
                sb.append(c)
            }
        }
        return Persian.toEn(sb.toString())
    }

    /** یکسان‌سازی هوشمند فرستنده: اگر حرف داشته باشد حروفی، وگرنه عددی. */
    fun normalizeSender(input: String): String =
        if (hasLetters(input)) normalizeAlphanumeric(input) else normalizeNumber(input)

    fun senderMatches(smsSender: String, blockSender: String): Boolean {
        if (smsSender.isBlank() || blockSender.isBlank()) return false
        val aHasLetters = hasLetters(smsSender)
        val bHasLetters = hasLetters(blockSender)

        if (aHasLetters || bHasLetters) {
            // حروفی با عددی هرگز یکی نیست
            if (aHasLetters != bHasLetters) return false
            val a = normalizeAlphanumeric(smsSender)
            val b = normalizeAlphanumeric(blockSender)
            if (a.isEmpty() || b.isEmpty()) return false
            if (a == b) return true
            if (a.length >= 4 && b.length >= 4 && (a.contains(b) || b.contains(a) || a.endsWith(b) || b.endsWith(a))) return true
            return false
        }

        val a = normalizeNumber(smsSender)
        val b = normalizeNumber(blockSender)
        if (a.isEmpty() || b.isEmpty()) return false
        if (a == b) return true
        if (a.length >= 4 && b.length >= 4 && (a.endsWith(b) || b.endsWith(a))) return true
        return false
    }

    /** آیا رشته فقط شامل رقم است؟ (فارسی/عربی/انگلیسی) */
    fun isNumericOnly(input: String): Boolean {
        val trimmed = input.trim()
        return trimmed.isNotEmpty() && trimmed.all { isDigitChar(it) || it == '+' || it == '-' || it == ' ' }
    }
}
