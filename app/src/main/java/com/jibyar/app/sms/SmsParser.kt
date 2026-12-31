package com.jibyar.app.sms

import com.jibyar.app.core.JalaliCalendar
import com.jibyar.app.core.JalaliDate
import com.jibyar.app.core.Persian
import java.math.BigDecimal
import java.math.RoundingMode

/** نتیجه‌ی تطبیق الگو با یک پیامک */
data class ParsedSms(
    val amountRaw: String,
    val balanceRaw: String?,
    val dateRaw: String?,
    val timeRaw: String?
)

/** اجرای الگو روی متن پیامک و استخراج مبلغ/مانده/تاریخ/ساعت */
object SmsParser {

    fun isRegexValid(pattern: String): Boolean {
        if (pattern.isBlank()) return false
        return try {
            Regex(pattern)
            true
        } catch (e: Exception) {
            false
        }
    }

    fun parse(text: String, pattern: String): ParsedSms? {
        if (pattern.isBlank() || text.isBlank()) return null
        val regex = try {
            Regex(pattern, setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
        } catch (e: Exception) {
            return null
        }
        val match = regex.find(text) ?: return null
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

    /** تاریخ شمسی داخل پیامک را به JalaliDate تبدیل می‌کند ("1405/10/10"، "۱۴۰۵-۱۰-۱۰"، "14051010") */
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

/** تطبیق شماره‌ی فرستنده‌ی پیامک با شماره‌های ثبت‌شده در بلوک */
object SmsMatcher {

    /** حذف فاصله/خط تیره/ +۹۸ و صفر ابتدایی برای مقایسه‌ی یکسان */
    fun normalizeNumber(input: String): String {
        var d = Persian.toEn(input).filter { it.isDigit() }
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

    fun senderMatches(smsSender: String, blockSender: String): Boolean {
        val a = normalizeNumber(smsSender)
        val b = normalizeNumber(blockSender)
        if (a.isEmpty() || b.isEmpty()) return false
        if (a == b) return true
        if (a.length >= 4 && b.length >= 4 && (a.endsWith(b) || b.endsWith(a))) return true
        return false
    }
}
