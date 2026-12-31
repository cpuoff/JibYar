package com.jibyar.app.sms

import com.jibyar.app.core.Persian

/**
 * موتور ساخت خودکار الگوی regex از یک نمونه پیامک بانکی.
 *
 * کاربر متن نمونه را می‌چسباند، برنامه همه‌ی تکه‌های عددی/تاریخی/ساعتی را پیدا می‌کند،
 * نقش هرکدام را حدس می‌زند (مبلغ، مانده حساب، تاریخ، ساعت، نادیده) و از روی آن‌ها
 * یک regex مقاوم با گروه‌های نام‌دار می‌سازد.
 */
object SmsRegexGenerator {

    // کاراکترهای رقم فارسی، عربی و انگلیسی
    private const val DIGIT_CLASS = "0-9\\u06F0-\\u06F9\\u0660-\\u0669"
    // جداکننده‌های داخل اعداد: , ٬ ٫ .
    private const val NUM_SEP = ",\\u066C\\u066B."
    // الگوی کلی هر «تکه» عددی: ارقام که با جداکننده‌های عددی/تاریخ/ساعت به هم وصل شده‌اند
    private val CANDIDATE = Regex("[$DIGIT_CLASS]+(?:[$NUM_SEP/:][$DIGIT_CLASS]+)*")

    private val TIME_PATTERN = Regex("^\\d{1,2}:\\d{2}(:\\d{2})?$")
    private val DATE_PATTERN = Regex("^\\d{2,4}[/\\-.]\\d{1,2}[/\\-.]\\d{1,4}$")
    private val COMPACT_DATE_PATTERN = Regex("^\\d{8}$")

    private val BALANCE_KEYWORDS = listOf("مانده")
    private val AMOUNT_KEYWORDS = listOf("مبلغ", "برداشت", "واریز", "پرداخت", "انتقال", "خرید", "وجه", "افزایش", "کسر")
    private val IGNORE_KEYWORDS = listOf("کارت", "شماره", "پیگیری", "مرجع", "سند", "حساب", "تراکنش", "دسته", "شناسه")

    /** همه‌ی تکه‌های عددی متن نمونه را به ترتیب پیدا می‌کند. */
    fun tokenize(sample: String): List<SmsToken> {
        if (sample.isBlank()) return emptyList()
        return CANDIDATE.findAll(sample).map { m ->
            SmsToken(m.range.first, m.range.last + 1, m.value, TokenRole.IGNORE)
        }.toList()
    }

    /** تعداد ارقام یک تکه (فارسی/عربی/انگلیسی یکسان شمرده می‌شود) */
    fun digitCount(text: String): Int = Persian.toEn(text).count { it.isDigit() }

    /** مقدار عددی یک تکه بدون جداکننده‌ها */
    fun numericValue(text: String): Long {
        val digits = Persian.toEn(text).filter { it.isDigit() }
        return digits.toLongOrNull() ?: 0L
    }

    /** حدس نقش هر تکه بر اساس شکل و کلمات کلیدی قبل از آن */
    fun guessRoles(sample: String, tokens: List<SmsToken>): List<SmsToken> {
        val roles = MutableList(tokens.size) { TokenRole.IGNORE }

        // ۱) شکل ظاهری: ساعت و تاریخ
        for (i in tokens.indices) {
            val plain = Persian.toEn(tokens[i].text)
            roles[i] = when {
                TIME_PATTERN.matches(plain) -> TokenRole.TIME
                DATE_PATTERN.matches(plain) -> TokenRole.DATE
                looksLikeCompactDate(plain) -> TokenRole.DATE
                else -> TokenRole.IGNORE
            }
        }

        // ۲) کلمات کلیدی قبل از عدد
        for (i in tokens.indices) {
            if (roles[i] != TokenRole.IGNORE) continue
            if (digitCount(tokens[i].text) < 3) continue
            val ctx = contextBefore(sample, tokens[i].start, 28)
            roles[i] = when {
                BALANCE_KEYWORDS.any { ctx.contains(it) } -> TokenRole.BALANCE
                AMOUNT_KEYWORDS.any { ctx.contains(it) } -> TokenRole.AMOUNT
                IGNORE_KEYWORDS.any { ctx.contains(it) } -> TokenRole.IGNORE
                else -> TokenRole.IGNORE
            }
        }

        // ۳) حدس نهایی برای اعداد بزرگ بی‌نقش
        val remaining = tokens.indices.filter {
            roles[it] == TokenRole.IGNORE && digitCount(tokens[it].text) >= 5 &&
                !DATE_PATTERN.matches(Persian.toEn(tokens[it].text)) &&
                !TIME_PATTERN.matches(Persian.toEn(tokens[it].text))
        }.toMutableList()

        val hasAmount = roles.contains(TokenRole.AMOUNT)
        val hasBalance = roles.contains(TokenRole.BALANCE)
        if (remaining.isNotEmpty()) {
            when {
                !hasAmount && !hasBalance -> {
                    if (remaining.size >= 2) {
                        roles[remaining.last()] = TokenRole.BALANCE
                        roles[remaining[remaining.size - 2]] = TokenRole.AMOUNT
                    } else {
                        roles[remaining.last()] = TokenRole.AMOUNT
                    }
                }
                !hasBalance -> roles[remaining.last()] = TokenRole.BALANCE
                !hasAmount -> {
                    val best = remaining.maxByOrNull { numericValue(tokens[it].text) }
                    if (best != null) roles[best] = TokenRole.AMOUNT
                }
            }
        }

        return tokens.mapIndexed { index, token -> token.copy(role = roles[index]) }
    }

    /** از روی نمونه‌ی نشانه‌گذاری‌شده، regex می‌سازد. */
    fun generateRegex(sample: String, tokens: List<SmsToken>): String {
        if (sample.isBlank()) return ""
        val sorted = tokens.sortedBy { it.start }
        val sb = StringBuilder()
        val usedNames = mutableSetOf<String>()
        var pos = 0
        for (token in sorted) {
            if (token.start < pos || token.end > sample.length || token.start >= token.end) continue
            appendLiteral(sb, sample.substring(pos, token.start))
            sb.append(tokenPattern(token, usedNames))
            pos = token.end
        }
        appendLiteral(sb, sample.substring(pos))
        return sb.toString()
    }

    /** اگر هیچ tokenی نباشد باز هم یک الگوی literal ساخته می‌شود. */
    private fun tokenPattern(token: SmsToken, usedNames: MutableSet<String>): String {
        val plain = Persian.toEn(token.text)
        val groupName: String? = when (token.role) {
            TokenRole.AMOUNT -> "amount"
            TokenRole.BALANCE -> "balance"
            TokenRole.DATE -> "date"
            TokenRole.TIME -> "time"
            TokenRole.IGNORE -> null
        }
        val freshName = groupName != null && usedNames.add(groupName)

        val body: String = when (token.role) {
            TokenRole.AMOUNT, TokenRole.BALANCE -> "[$DIGIT_CLASS][$DIGIT_CLASS$NUM_SEP]*"

            TokenRole.DATE -> when {
                DATE_PATTERN.matches(plain) -> "[$DIGIT_CLASS]{2,4}[/\\-.][$DIGIT_CLASS]{1,2}[/\\-.][$DIGIT_CLASS]{1,4}"
                COMPACT_DATE_PATTERN.matches(plain) -> "[$DIGIT_CLASS]{8}"
                else -> "[$DIGIT_CLASS][$DIGIT_CLASS$NUM_SEP/:\\-]*"
            }

            TokenRole.TIME -> when {
                Regex("^\\d{1,2}:\\d{2}$").matches(plain) -> "[$DIGIT_CLASS]{1,2}:[$DIGIT_CLASS]{2}"
                Regex("^\\d{1,2}:\\d{2}:\\d{2}$").matches(plain) -> "[$DIGIT_CLASS]{1,2}:[$DIGIT_CLASS]{2}:[$DIGIT_CLASS]{2}"
                else -> "[$DIGIT_CLASS][$DIGIT_CLASS:.]*"
            }

            TokenRole.IGNORE -> if (plain.all { it.isDigit() }) {
                "[$DIGIT_CLASS]+"
            } else {
                "[$DIGIT_CLASS][$DIGIT_CLASS$NUM_SEP/:\\-]*"
            }
        }

        return if (freshName) "(?<$groupName>$body)" else "(?:$body)"
    }

    private fun appendLiteral(sb: StringBuilder, literal: String) {
        if (literal.isEmpty()) return
        var i = 0
        while (i < literal.length) {
            val c = literal[i]
            if (c.isWhitespace()) {
                while (i < literal.length && literal[i].isWhitespace()) i++
                sb.append("\\s+")
                continue
            }
            when (c) {
                '\\', '.', '[', ']', '{', '}', '(', ')', '*', '+', '?', '^', '$', '|', '/' -> {
                    sb.append('\\').append(c)
                }
                '-' -> sb.append("\\-")
                else -> sb.append(c)
            }
            i++
        }
    }

    private fun looksLikeCompactDate(plain: String): Boolean =
        COMPACT_DATE_PATTERN.matches(plain) && (plain.startsWith("13") || plain.startsWith("14"))

    private fun contextBefore(sample: String, position: Int, length: Int): String {
        val from = (position - length).coerceAtLeast(0)
        return sample.substring(from, position)
    }

    /** تعداد مبلغ/مانده/تاریخ/ساعت در میان tokenها (برای نمایش خلاصه) */
    fun summary(tokens: List<SmsToken>): String {
        val parts = mutableListOf<String>()
        tokens.firstOrNull { it.role == TokenRole.AMOUNT }?.let { parts.add("مبلغ ✓") }
        tokens.firstOrNull { it.role == TokenRole.BALANCE }?.let { parts.add("مانده ✓") }
        tokens.firstOrNull { it.role == TokenRole.DATE }?.let { parts.add("تاریخ ✓") }
        tokens.firstOrNull { it.role == TokenRole.TIME }?.let { parts.add("ساعت ✓") }
        return if (parts.isEmpty()) "هنوز هیچ عددی مشخص نشده" else parts.joinToString(" • ")
    }
}
