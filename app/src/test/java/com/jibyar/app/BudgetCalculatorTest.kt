package com.jibyar.app

import com.jibyar.app.core.BudgetCalculator
import com.jibyar.app.core.BudgetLevel
import com.jibyar.app.core.JalaliDate
import com.jibyar.app.data.BudgetEntity
import com.jibyar.app.data.CategoryEntity
import com.jibyar.app.data.TransactionEntity
import com.jibyar.app.data.TxType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BudgetCalculatorTest {

    private val categories = listOf(
        CategoryEntity(id = 1, name = "خوراک", icon = "fork_knife", sortOrder = 0),
        CategoryEntity(id = 2, name = "کافه", icon = "coffee", sortOrder = 1, parentId = 1),
        CategoryEntity(id = 3, name = "خرید", icon = "shopping_bag", sortOrder = 2),
        CategoryEntity(id = 4, name = "راننده", icon = "taxi", sortOrder = 3, parentId = 1)
    )

    private fun tx(
        id: Long,
        amount: Long,
        categoryId: Long?,
        date: String = "1405-10-10",
        type: String = TxType.EXPENSE,
        deletedAt: Long? = null
    ) = TransactionEntity(
        id = id,
        type = type,
        amount = amount,
        categoryId = categoryId,
        dateJalali = date,
        createdAt = 1_000L + id,
        source = "manual",
        deletedAt = deletedAt
    )

    private val monthKey = "1405-10"

    @Test
    fun parseCategoryIds_handlesEmptySingleAndMultiple() {
        assertEquals(emptySet<Long>(), BudgetCalculator.parseCategoryIds(""))
        assertEquals(emptySet<Long>(), BudgetCalculator.parseCategoryIds(" , "))
        assertEquals(setOf(3L), BudgetCalculator.parseCategoryIds("3"))
        assertEquals(setOf(1L, 3L), BudgetCalculator.parseCategoryIds("1, 3"))
        assertEquals(setOf(1L, 3L), BudgetCalculator.parseCategoryIds(" 1,3,1 "))
    }

    @Test
    fun singleCategory_budgetCountsOnlyThatCategory() {
        val budget = BudgetEntity(id = 1, name = "خرید", limitAmount = 1_000_000, categoryIdsCsv = "3")
        val txs = listOf(
            tx(1, 300_000, 3),
            tx(2, 200_000, 1),
            tx(3, 150_000, 3, type = TxType.INCOME)
        )
        assertEquals(300_000L, BudgetCalculator.spent(budget, txs, categories, monthKey))
    }

    @Test
    fun multiCategory_budgetGroupsSelectedCategories() {
        val budget = BudgetEntity(id = 2, name = "خوراک و خرید", limitAmount = 1_000_000, categoryIdsCsv = "3,4")
        val txs = listOf(
            tx(1, 100_000, 3),
            tx(2, 50_000, 4),
            tx(3, 999_000, 1) // انتخاب نشده
        )
        assertEquals(150_000L, BudgetCalculator.spent(budget, txs, categories, monthKey))
    }

    @Test
    fun parentCategory_includesAllDescendants() {
        val budget = BudgetEntity(id = 3, name = "خوراک", limitAmount = 1_000_000, categoryIdsCsv = "1")
        val txs = listOf(
            tx(1, 100_000, 1),
            tx(2, 200_000, 2), // زیردسته‌ی مستقیم
            tx(3, 300_000, 4), // زیردسته‌ی مستقیم
            tx(4, 400_000, 3)  // دسته‌ی دیگر
        )
        assertEquals(600_000L, BudgetCalculator.spent(budget, txs, categories, monthKey))
        assertEquals(setOf(1L, 2L, 4L), BudgetCalculator.targetCategoryIds(budget, categories))
    }

    @Test
    fun emptyCategoryIds_meansAllExpenses() {
        val budget = BudgetEntity(id = 4, name = "همه", limitAmount = 2_000_000, categoryIdsCsv = "")
        assertNull(BudgetCalculator.targetCategoryIds(budget, categories))
        val txs = listOf(
            tx(1, 100_000, 1),
            tx(2, 200_000, 999), // بدون دسته‌ی موجود
            tx(3, 50_000, null),
            tx(4, 999_000, 1, type = TxType.INCOME),
            tx(5, 999_000, 1, date = "1405-09-29"), // ماه قبل
            tx(6, 999_000, 1, deletedAt = 100L)     // نرم-حذف‌شده
        )
        assertEquals(350_000L, BudgetCalculator.spent(budget, txs, categories, monthKey))
    }

    @Test
    fun softDeletedTransactions_areExcluded() {
        val budget = BudgetEntity(id = 5, name = "خرید", limitAmount = 500_000, categoryIdsCsv = "3")
        val txs = listOf(
            tx(1, 100_000, 3),
            tx(2, 400_000, 3, deletedAt = 1234L)
        )
        assertEquals(100_000L, BudgetCalculator.spent(budget, txs, categories, monthKey))
    }

    @Test
    fun thresholds_safeWarningExceeded() {
        assertEquals(BudgetLevel.SAFE, BudgetCalculator.levelFor(0.79f, 80))
        assertEquals(BudgetLevel.WARNING, BudgetCalculator.levelFor(0.80f, 80))
        assertEquals(BudgetLevel.WARNING, BudgetCalculator.levelFor(0.99f, 80))
        assertEquals(BudgetLevel.EXCEEDED, BudgetCalculator.levelFor(1.0f, 80))
        assertEquals(BudgetLevel.EXCEEDED, BudgetCalculator.levelFor(1.4f, 80))
        assertEquals(BudgetLevel.SAFE, BudgetCalculator.levelFor(0.49f, 50))
        assertEquals(BudgetLevel.WARNING, BudgetCalculator.levelFor(0.50f, 50))
    }

    @Test
    fun progress_computesRemainingFractionLevelAndDailyAllowance() {
        val budget = BudgetEntity(id = 6, name = "خرید", limitAmount = 1_000_000, categoryIdsCsv = "3", warnPercent = 80)
        val txs = listOf(tx(1, 850_000, 3))
        val p = BudgetCalculator.progress(budget, txs, categories, monthKey, daysLeftInMonth = 5)
        assertEquals(850_000L, p.spent)
        assertEquals(1_000_000L, p.limit)
        assertEquals(150_000L, p.remaining)
        assertEquals(BudgetLevel.WARNING, p.level)
        assertEquals(30_000L, p.dailyAllowance)
        assertEquals(0.85f, p.fraction, 0.0001f)
    }

    @Test
    fun progress_exceeded_hasNegativeRemainingAndZeroAllowance() {
        val budget = BudgetEntity(id = 7, name = "خرید", limitAmount = 100_000, categoryIdsCsv = "3")
        val txs = listOf(tx(1, 150_000, 3))
        val p = BudgetCalculator.progress(budget, txs, categories, monthKey, daysLeftInMonth = 10)
        assertEquals(BudgetLevel.EXCEEDED, p.level)
        assertEquals(-50_000L, p.remaining)
        assertEquals(0L, p.dailyAllowance)
    }

    @Test
    fun evaluateAll_onlyEnabledSortedByCreatedAt() {
        val budgets = listOf(
            BudgetEntity(id = 1, name = "ب", limitAmount = 100, categoryIdsCsv = "3", createdAt = 20L, enabled = true),
            BudgetEntity(id = 2, name = "الف", limitAmount = 100, categoryIdsCsv = "1", createdAt = 10L, enabled = true),
            BudgetEntity(id = 3, name = "خاموش", limitAmount = 100, categoryIdsCsv = "", createdAt = 5L, enabled = false)
        )
        val result = BudgetCalculator.evaluateAll(budgets, emptyList(), categories, monthKey)
        assertEquals(listOf("الف", "ب"), result.map { it.budget.name })
    }

    @Test
    fun daysLeftInMonth_returnsAtLeastOne() {
        assertEquals(30, BudgetCalculator.daysLeftInMonth(JalaliDate(1405, 10, 1)))
        assertEquals(1, BudgetCalculator.daysLeftInMonth(JalaliDate(1405, 10, 30)))
        assertTrue(BudgetCalculator.daysLeftInMonth(JalaliDate(1405, 12, 29)) >= 1)
    }
}
