package com.jibyar.app

import com.jibyar.app.core.SmartCategoryMatcher
import com.jibyar.app.data.CategoryEntity
import com.jibyar.app.data.CategoryRuleEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartCategoryMatcherTest {

    private val categories = listOf(
        CategoryEntity(id = 1, name = "رفت‌وآمد", icon = "taxi", sortOrder = 0),
        CategoryEntity(id = 2, name = "خرید", icon = "shopping_bag", sortOrder = 1),
        CategoryEntity(id = 3, name = "خوراک", icon = "fork_knife", sortOrder = 2)
    )

    @Test
    fun normalize_convertsArabicYeKafAndDigits() {
        // ي عربي و ك عربي به ی و ک فارسی
        assertEquals("دیوار کوچک", SmartCategoryMatcher.normalize("ديوار كوچك"))
        assertEquals("دیوار کوچک", SmartCategoryMatcher.normalize("دیوار کوچک"))
        assertEquals(SmartCategoryMatcher.normalize("دیجی‌کالا"), SmartCategoryMatcher.normalize("ديجى كالا"))
        // ارقام فارسی/عربی به انگلیسی
        assertEquals("مبلغ 125000 تومان", SmartCategoryMatcher.normalize("مبلغ ۱۲۵۰۰۰ تومان"))
        assertEquals("مبلغ 125000 تومان", SmartCategoryMatcher.normalize("مبلغ ١٢٥٠٠٠ تومان"))
        // نیم‌فاصله به فاصله و فاصله‌های اضافه یکی می‌شوند
        assertEquals("رفت وامد", SmartCategoryMatcher.normalize("رفت‌وآمد"))
        assertEquals("a b", SmartCategoryMatcher.normalize("  a   b  "))
    }

    @Test
    fun matches_isCaseInsensitiveAndArabicNormalized() {
        assertTrue(SmartCategoryMatcher.matches("خرید از دیجی‌کالا", "دیجی"))
        assertTrue(SmartCategoryMatcher.matches("خرید از دیجی کالا", "ديجى"))
        assertTrue(SmartCategoryMatcher.matches("SNAPP trip", "snap"))
        assertTrue(SmartCategoryMatcher.matches("اسنپ 125000", "اسنپ"))
        assertFalse(SmartCategoryMatcher.matches("قهوه", "اسنپ"))
        assertFalse(SmartCategoryMatcher.matches("هر متنی", "  "))
    }

    @Test
    fun priorityOrdering_higherPriorityWins_andDisabledIsIgnored() {
        val rules = listOf(
            CategoryRuleEntity(id = 1, keyword = "دیجی", categoryId = 2, priority = 10, enabled = true),
            CategoryRuleEntity(id = 2, keyword = "دیجی", categoryId = 3, priority = 50, enabled = true),
            CategoryRuleEntity(id = 3, keyword = "دیجی", categoryId = 1, priority = 999, enabled = false)
        )
        val ordered = SmartCategoryMatcher.orderedRules(rules)
        assertEquals(listOf(2L, 1L), ordered.map { it.id })

        val match = SmartCategoryMatcher.findMatch("پرداخت اینترنتی دیجی کالا", rules, categories)
        assertNotNull(match)
        assertEquals(3L, match!!.categoryId)
        assertEquals("خوراک", SmartCategoryMatcher.suggest("پرداخت اینترنتی دیجی کالا", rules, categories)?.name)
    }

    @Test
    fun ruleWithMissingCategory_isSkipped() {
        val rules = listOf(
            CategoryRuleEntity(id = 1, keyword = "اسنپ", categoryId = 999, priority = 100, enabled = true),
            CategoryRuleEntity(id = 2, keyword = "اسنپ", categoryId = 1, priority = 1, enabled = true)
        )
        val match = SmartCategoryMatcher.findMatch("کرایه اسنپ", rules, categories)
        assertEquals(2L, match?.id)
        assertNull(SmartCategoryMatcher.suggest("کرایه اسنپ", listOf(rules[0]), categories))
    }

    @Test
    fun blankTextOrNoRule_returnsNull() {
        val rules = listOf(CategoryRuleEntity(id = 1, keyword = "اسنپ", categoryId = 1, priority = 10, enabled = true))
        assertNull(SmartCategoryMatcher.suggest("", rules, categories))
        assertNull(SmartCategoryMatcher.suggest("خرید نان", rules, categories))
    }

    @Test
    fun matchText_combinesNoteRawSmsAndBlockName() {
        val text = SmartCategoryMatcher.matchText("یادداشت", "متن پیامک", "بانک ملت")
        assertTrue(text.contains("یادداشت"))
        assertTrue(text.contains("متن پیامک"))
        assertTrue(text.contains("بانک ملت"))
    }

    @Test
    fun buildSeedRules_mapsOnlyExistingCategories() {
        val defaultCats = listOf(
            CategoryEntity(id = 1, name = "شارژ", icon = "device_mobile"),
            CategoryEntity(id = 2, name = "اینترنت", icon = "wifi_high"),
            CategoryEntity(id = 3, name = "کافه", icon = "coffee"),
            CategoryEntity(id = 4, name = "خوراک", icon = "fork_knife"),
            CategoryEntity(id = 5, name = "رفت‌وآمد", icon = "taxi"),
            CategoryEntity(id = 6, name = "خرید", icon = "shopping_bag"),
            CategoryEntity(id = 7, name = "قبض", icon = "receipt"),
            CategoryEntity(id = 8, name = "سایر", icon = "sparkle")
        )
        val seeded = SmartCategoryMatcher.buildSeedRules(defaultCats)
        assertTrue(seeded.isNotEmpty())
        val snap = seeded.first { it.keyword == "اسنپ" }
        assertEquals(5L, snap.categoryId)
        val digikala = seeded.first { it.keyword == "دیجی" }
        assertEquals(6L, digikala.categoryId)
        // کافه به دسته‌ی کافه وصل می‌شود
        assertEquals(3L, seeded.first { it.keyword == "کافه" }.categoryId)
        // اولویت‌ها یکتا هستند
        assertEquals(seeded.size, seeded.map { it.priority }.distinct().size)
        // برای دسته‌هایی که وجود ندارند (مثل بیمه/دارو) قانونی ساخته نمی‌شود مگر با «سایر»
        assertTrue(seeded.all { rule -> defaultCats.any { it.id == rule.categoryId } })

        // بدون هیچ دسته‌ای، لیست خالی است
        assertTrue(SmartCategoryMatcher.buildSeedRules(emptyList()).isEmpty())
    }

    @Test
    fun keywordFromText_picksFirstMeaningfulWord() {
        assertEquals("بانک", SmartCategoryMatcher.keywordFromText("بانک ملت"))
        assertEquals("", SmartCategoryMatcher.keywordFromText("   "))
        assertEquals("دیجی", SmartCategoryMatcher.keywordFromText("از دیجی خرید کردم"))
    }
}
