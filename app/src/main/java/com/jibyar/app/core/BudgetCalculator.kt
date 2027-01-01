package com.jibyar.app.core

import com.jibyar.app.data.BudgetEntity
import com.jibyar.app.data.CategoryEntity
import com.jibyar.app.data.TransactionEntity
import com.jibyar.app.data.TxType
import com.jibyar.app.data.isDeleted

/** سطح وضعیت یک بودجه */
enum class BudgetLevel { SAFE, WARNING, EXCEEDED }

/** نتیجه‌ی محاسبه‌ی پیشرفت یک بودجه در ماه جاری */
data class BudgetProgress(
    val budget: BudgetEntity,
    val spent: Long,
    val limit: Long,
    val remaining: Long,
    val fraction: Float,
    val level: BudgetLevel,
    val dailyAllowance: Long
)

/**
 * محاسبه‌ی بودجه‌های نسخه‌ی 1.4.0:
 * - بودجه می‌تواند فقط یک دسته، چند دسته‌ی منتخب، یا «همه‌ی هزینه‌ها» (categoryIdsCsv خالی) باشد.
 * - اگر دسته‌ی والد انتخاب شود، هزینه‌های زیردسته‌هایش هم داخل همان بودجه حساب می‌شوند.
 * - تراکنش‌های نرم-حذف‌شده هرگز در محاسبه نمی‌آیند.
 */
object BudgetCalculator {

    /** دسته‌های انتخاب‌شده را از رشته‌ی CSV می‌خواند (خالی = همه‌ی هزینه‌ها). */
    fun parseCategoryIds(csv: String): Set<Long> =
        csv.split(",")
            .mapNotNull { it.trim().toLongOrNull() }
            .filter { it > 0L }
            .toSet()

    /** شناسه‌های هدف به‌همراه همه‌ی زیردسته‌ها؛ null یعنی «همه‌ی هزینه‌ها». */
    fun targetCategoryIds(budget: BudgetEntity, categories: List<CategoryEntity>): Set<Long>? {
        val selected = parseCategoryIds(budget.categoryIdsCsv)
        if (selected.isEmpty()) return null
        val result = selected.toMutableSet()
        val childrenByParent = categories.groupBy { it.parentId }
        fun addDescendants(parentId: Long) {
            childrenByParent[parentId]?.forEach { child ->
                if (result.add(child.id)) addDescendants(child.id)
            }
        }
        selected.forEach { addDescendants(it) }
        return result
    }

    /** هزینه‌ی فعال ماه مشخص که در این بودجه حساب می‌شود. */
    fun spent(
        budget: BudgetEntity,
        transactions: List<TransactionEntity>,
        categories: List<CategoryEntity>,
        monthKey: String
    ): Long {
        val targets = targetCategoryIds(budget, categories)
        return transactions
            .filter { !it.isDeleted && it.type == TxType.EXPENSE && it.dateJalali.startsWith(monthKey) }
            .filter { tx -> targets == null || (tx.categoryId != null && tx.categoryId in targets) }
            .sumOf { it.amount }
    }

    fun levelFor(fraction: Float, warnPercent: Int): BudgetLevel {
        val warn = warnPercent.coerceIn(1, 100)
        return when {
            fraction >= 1f -> BudgetLevel.EXCEEDED
            fraction * 100f >= warn -> BudgetLevel.WARNING
            else -> BudgetLevel.SAFE
        }
    }

    fun progress(
        budget: BudgetEntity,
        transactions: List<TransactionEntity>,
        categories: List<CategoryEntity>,
        monthKey: String,
        daysLeftInMonth: Int = 1
    ): BudgetProgress {
        val spentValue = spent(budget, transactions, categories, monthKey)
        val limit = budget.limitAmount.coerceAtLeast(0L)
        val fraction = if (limit <= 0L) 0f else spentValue.toFloat() / limit.toFloat()
        val remaining = limit - spentValue
        val allowance = if (remaining > 0L && daysLeftInMonth > 0) remaining / daysLeftInMonth else 0L
        return BudgetProgress(
            budget = budget,
            spent = spentValue,
            limit = limit,
            remaining = remaining,
            fraction = fraction,
            level = if (limit <= 0L) BudgetLevel.SAFE else levelFor(fraction, budget.warnPercent),
            dailyAllowance = allowance
        )
    }

    /** محاسبه‌ی همه‌ی بودجه‌های فعال، مرتب بر اساس زمان ساخت. */
    fun evaluateAll(
        budgets: List<BudgetEntity>,
        transactions: List<TransactionEntity>,
        categories: List<CategoryEntity>,
        monthKey: String,
        daysLeftInMonth: Int = 1
    ): List<BudgetProgress> = budgets
        .filter { it.enabled }
        .sortedBy { it.createdAt }
        .map { progress(it, transactions, categories, monthKey, daysLeftInMonth) }

    /** روزهای باقی‌مانده‌ی ماه شمسی (حداقل ۱) برای محاسبه‌ی خرج روزانه‌ی مجاز. */
    fun daysLeftInMonth(today: JalaliDate): Int {
        val len = JalaliCalendar.monthLength(today.year, today.month)
        return (len - today.day + 1).coerceAtLeast(1)
    }
}
