package com.jibyar.app.core

import com.jibyar.app.data.CategoryEntity
import com.jibyar.app.data.CategoryRuleEntity

/**
 * قوانین حدس هوشمند دسته‌بندی — کاملاً آفلاین.
 *
 * - تطبیق کلیدواژه در متن پیامک/یادداشت/نام بلوک، بدون حساسیت به ی/ك عربی،
 *   نیم‌فاصله و ارقام فارسی/عربی/انگلیسی.
 * - اولویت بزرگ‌تر جلوتر بررسی می‌شود؛ در تساوی، id کوچک‌تر.
 * - فقط قوانینی که دسته‌ی هدفشان هنوز وجود دارد پیشنهاد می‌شوند.
 */
object SmartCategoryMatcher {

    /** یکسان‌سازی متن: ارقام انگلیسی، حروف کوچک، ی/ک فارسی، حذف نیم‌فاصله و فاصله‌های اضافه */
    fun normalize(text: String): String {
        val en = Persian.toEn(text).lowercase()
        val sb = StringBuilder(en.length)
        for (c in en) {
            when (c) {
                'ي', 'ى' -> sb.append('ی')
                'ك' -> sb.append('ک')
                'ة', 'ۀ' -> sb.append('ه')
                'أ', 'إ', 'آ', 'ٱ' -> sb.append('ا')
                'ؤ' -> sb.append('و')
                'ئ' -> sb.append('ی')
                '\u200C', '\u200D', '\u200E', '\u200F' -> sb.append(' ')
                else -> if (c.isWhitespace()) sb.append(' ') else sb.append(c)
            }
        }
        return sb.toString().replace(Regex("\\s+"), " ").trim()
    }

    /** آیا کلیدواژه در متن پیدا می‌شود؟ */
    fun matches(text: String, keyword: String): Boolean {
        val k = normalize(keyword)
        if (k.isEmpty()) return false
        return normalize(text).contains(k)
    }

    /** قوانین فعال به ترتیب اولویت (بزرگ‌تر اول، سپس id کوچک‌تر) */
    fun orderedRules(rules: List<CategoryRuleEntity>): List<CategoryRuleEntity> =
        rules.filter { it.enabled && it.keyword.isNotBlank() }
            .sortedWith(compareByDescending<CategoryRuleEntity> { it.priority }.thenBy { it.id })

    /** اولین قانون منطبق با دسته‌ی معتبر */
    fun findMatch(
        text: String,
        rules: List<CategoryRuleEntity>,
        categories: List<CategoryEntity>
    ): CategoryRuleEntity? {
        if (text.isBlank()) return null
        val validIds = categories.map { it.id }.toSet()
        return orderedRules(rules).firstOrNull { it.categoryId in validIds && matches(text, it.keyword) }
    }

    /** دسته‌ی پیشنهادی برای یک متن (یا null) */
    fun suggest(
        text: String,
        rules: List<CategoryRuleEntity>,
        categories: List<CategoryEntity>
    ): CategoryEntity? {
        val rule = findMatch(text, rules, categories) ?: return null
        return categories.firstOrNull { it.id == rule.categoryId }
    }

    /** متن ترکیبی یک تراکنش پیامکی برای تطبیق: یادداشت + متن پیامک + نام بلوک */
    fun matchText(note: String, rawSms: String?, blockName: String?): String =
        listOf(note, rawSms.orEmpty(), blockName.orEmpty()).filter { it.isNotBlank() }.joinToString(" ")

    /**
     * کلیدواژه‌ی پیشنهادی برای ساخت قانون از روی یک متن (مثلاً نام بلوک یا اولین کلمه‌ی معنادار پیامک).
     */
    fun keywordFromText(text: String): String {
        val normalized = normalize(text)
        if (normalized.isBlank()) return ""
        val words = normalized.split(" ").filter { it.length >= 3 }
        return words.firstOrNull() ?: normalized.take(16)
    }

    /** مشخصات قوانین پیش‌فرض؛ هر کلیدواژه به اولین دسته‌ی موجود از فهرست نام‌ها وصل می‌شود. */
    data class StarterRule(val keyword: String, val categoryNames: List<String>)

    val starterRules: List<StarterRule> = listOf(
        StarterRule("اسنپ", listOf("رفت‌وآمد", "حمل‌ونقل")),
        StarterRule("تپسی", listOf("رفت‌وآمد", "حمل‌ونقل")),
        StarterRule("تاکسی", listOf("رفت‌وآمد", "حمل‌ونقل")),
        StarterRule("دیجی", listOf("خرید")),
        StarterRule("بیمه", listOf("بیمه", "قبض", "سایر")),
        StarterRule("اجاره", listOf("خانه", "قبض", "سایر")),
        StarterRule("داروخانه", listOf("سلامت", "درمان", "دارو", "سایر")),
        StarterRule("دارو", listOf("سلامت", "درمان", "دارو", "سایر")),
        StarterRule("سوپر", listOf("خرید", "خوراک")),
        StarterRule("کافه", listOf("کافه")),
        StarterRule("رستوران", listOf("خوراک", "کافه")),
        StarterRule("شارژ", listOf("شارژ"))
    )

    /** ساخت قوانین پیش‌فرض بر اساس دسته‌های موجود (فقط اگر دسته‌ی متناظر وجود داشته باشد). */
    fun buildSeedRules(categories: List<CategoryEntity>): List<CategoryRuleEntity> {
        val byName = categories.associateBy { normalize(it.name) }
        val result = mutableListOf<CategoryRuleEntity>()
        var priority = 120
        for (spec in starterRules) {
            val category = spec.categoryNames.firstNotNullOfOrNull { name -> byName[normalize(name)] } ?: continue
            if (result.any { it.keyword == spec.keyword && it.categoryId == category.id }) continue
            result.add(
                CategoryRuleEntity(
                    keyword = spec.keyword,
                    categoryId = category.id,
                    priority = priority--,
                    enabled = true
                )
            )
        }
        return result
    }
}
