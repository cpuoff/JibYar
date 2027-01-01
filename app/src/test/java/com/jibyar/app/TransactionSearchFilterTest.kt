package com.jibyar.app

import com.jibyar.app.core.JalaliDate
import com.jibyar.app.core.SearchDateRange
import com.jibyar.app.core.SearchStatus
import com.jibyar.app.core.SearchType
import com.jibyar.app.core.TransactionFilter
import com.jibyar.app.core.TransactionSearchFilter
import com.jibyar.app.data.CategoryEntity
import com.jibyar.app.data.TransactionEntity
import com.jibyar.app.data.TxType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TransactionSearchFilterTest {

    private val categories = listOf(
        CategoryEntity(id = 1, name = "خوراک", icon = "fork_knife", sortOrder = 0),
        CategoryEntity(id = 2, name = "کافه", icon = "coffee", sortOrder = 1, parentId = 1),
        CategoryEntity(id = 3, name = "خرید", icon = "shopping_bag", sortOrder = 2)
    )

    // امروز فرضی: 1405-10-10
    private val today = JalaliDate(1405, 10, 10)

    private fun tx(
        id: Long,
        amount: Long = 100_000L,
        type: String = TxType.EXPENSE,
        categoryId: Long? = null,
        note: String = "",
        rawSms: String? = null,
        blockName: String? = null,
        dateJalali: String = "1405-10-10",
        deletedAt: Long? = null
    ) = TransactionEntity(
        id = id,
        type = type,
        amount = amount,
        note = note,
        categoryId = categoryId,
        dateJalali = dateJalali,
        createdAt = 1_000L + id,
        needsCategorization = categoryId == null,
        source = if (rawSms != null) "sms" else "manual",
        rawSms = rawSms,
        blockName = blockName,
        deletedAt = deletedAt
    )

    private val all = listOf(
        tx(1, amount = 120_000, categoryId = 2, note = "لاته کافه", rawSms = "برداشت 120000 ریال", blockName = "بانک ملت", dateJalali = "1405-10-10"),
        tx(2, amount = 900_000, type = TxType.INCOME, categoryId = null, note = "حقوق", blockName = "بانک ملی", dateJalali = "1405-10-05"),
        tx(3, amount = 45_000, categoryId = 3, note = "خرید از دیجی‌کالا", dateJalali = "1405-10-01"),
        tx(4, amount = 300_000, categoryId = 1, note = "شام رستوران", dateJalali = "1405-09-20"),
        tx(5, amount = 80_000, categoryId = 3, note = "سال قبل", dateJalali = "1404-10-10"),
        tx(6, amount = 60_000, categoryId = 3, note = "حذف‌شده", dateJalali = "1405-10-08", deletedAt = 999L)
    )

    private fun ids(filter: TransactionFilter) =
        TransactionSearchFilter.apply(all, filter, categories, today).map { it.id }

    @Test
    fun defaultFilter_returnsAllActivePreservingOrderExcludingDeleted() {
        assertEquals(listOf(1L, 2L, 3L, 4L, 5L), ids(TransactionFilter()))
    }

    @Test
    fun keyword_matchesNoteRawSmsBlockNameCategoryAndAmount() {
        assertEquals(listOf(1L), ids(TransactionFilter(query = "لاته")))
        // کلمه‌ی نوع تراکنش همه‌ی برداشت‌ها را برمی‌گرداند
        assertEquals(listOf(1L, 3L, 4L, 5L), ids(TransactionFilter(query = "برداشت")))
        assertEquals(listOf(2L), ids(TransactionFilter(query = "بانک ملی")))
        // نام دسته‌ی «کافه» برای tx1
        assertEquals(listOf(1L), ids(TransactionFilter(query = "کافه")))
        assertEquals(listOf(3L), ids(TransactionFilter(query = "دیجی")))
        // نام دسته‌ی «خرید» برای tx3 و tx5
        assertEquals(listOf(3L, 5L), ids(TransactionFilter(query = "خرید")))
        // تطبیق با ي/ك عربی و بدون نیم‌فاصله
        assertEquals(listOf(3L), ids(TransactionFilter(query = "ديجى كالا")))
        // مبلغ: 120,000 با کاما یا رقم خام
        assertEquals(listOf(1L), ids(TransactionFilter(query = "120,000")))
        assertEquals(listOf(1L), ids(TransactionFilter(query = "120000")))
    }

    @Test
    fun typeFilter_expenseAndIncome() {
        assertEquals(listOf(1L, 3L, 4L, 5L), ids(TransactionFilter(type = SearchType.EXPENSE)))
        assertEquals(listOf(2L), ids(TransactionFilter(type = SearchType.INCOME)))
    }

    @Test
    fun categoryFilter_includesSubcategories() {
        // انتخاب دسته‌ی والد «خوراک» شامل زیردسته‌ی «کافه» هم می‌شود: tx1 (کافه) و tx4 (خوراک)
        assertEquals(listOf(1L, 4L), ids(TransactionFilter(categoryId = 1)))
        assertEquals(listOf(1L), ids(TransactionFilter(categoryId = 2)))
        assertEquals(listOf(3L, 5L), ids(TransactionFilter(categoryId = 3)))
    }

    @Test
    fun dateRanges_todayLast7MonthYearCustom() {
        assertEquals(listOf(1L), ids(TransactionFilter(dateRange = SearchDateRange.TODAY)))
        // 7 روز اخیر: 1405-10-04 تا 1405-10-10 → tx1 (10), tx2 (05)
        assertEquals(listOf(1L, 2L), ids(TransactionFilter(dateRange = SearchDateRange.LAST_7_DAYS)))
        // ماه جاری: 10-01 (tx3), 10-05 (tx2), 10-10 (tx1)
        assertEquals(listOf(1L, 2L, 3L), ids(TransactionFilter(dateRange = SearchDateRange.THIS_MONTH)))
        // سال جاری 1405: همه به‌جز tx5 (سال 1404)
        assertEquals(listOf(1L, 2L, 3L, 4L), ids(TransactionFilter(dateRange = SearchDateRange.THIS_YEAR)))
        assertEquals(
            listOf(3L, 4L),
            ids(TransactionFilter(dateRange = SearchDateRange.CUSTOM, customFrom = "1405-09-01", customTo = "1405-10-01"))
        )
        assertEquals(
            listOf(1L, 2L, 3L, 4L),
            ids(TransactionFilter(dateRange = SearchDateRange.CUSTOM, customFrom = "1405-09-01", customTo = null))
        )
        assertEquals(
            listOf(3L, 4L, 5L),
            ids(TransactionFilter(dateRange = SearchDateRange.CUSTOM, customFrom = null, customTo = "1405-10-01"))
        )
    }

    @Test
    fun amountRange_minMaxAppliedInclusively() {
        assertEquals(listOf(1L, 4L), ids(TransactionFilter(minAmount = 120_000L, maxAmount = 300_000L)))
        assertEquals(listOf(3L, 5L), ids(TransactionFilter(maxAmount = 80_000L)))
        assertEquals(listOf(2L), ids(TransactionFilter(minAmount = 500_000L)))
    }

    @Test
    fun statusFilter_categorizedAndUncategorized() {
        assertEquals(listOf(1L, 3L, 4L, 5L), ids(TransactionFilter(status = SearchStatus.CATEGORIZED)))
        assertEquals(listOf(2L), ids(TransactionFilter(status = SearchStatus.UNCATEGORIZED)))
    }

    @Test
    fun combinedFilters_areAndedTogether() {
        val filter = TransactionFilter(
            query = "خرید",
            type = SearchType.EXPENSE,
            categoryId = 3,
            dateRange = SearchDateRange.THIS_MONTH,
            minAmount = 40_000L,
            maxAmount = 50_000L,
            status = SearchStatus.CATEGORIZED
        )
        assertEquals(listOf(3L), ids(filter))
    }

    @Test
    fun includeDeleted_showsSoftDeletedWhenRequested() {
        val filtered = TransactionSearchFilter.apply(
            all,
            TransactionFilter(includeDeleted = true, query = "حذف‌شده"),
            categories,
            today
        )
        assertEquals(listOf(6L), filtered.map { it.id })
    }

    @Test
    fun summary_computesCountExpenseIncomeAndNet() {
        val result = TransactionSearchFilter.apply(all, TransactionFilter(), categories, today)
        val summary = TransactionSearchFilter.summary(result)
        assertEquals(5, summary.count)
        assertEquals(120_000L + 45_000L + 300_000L + 80_000L, summary.totalExpense)
        assertEquals(900_000L, summary.totalIncome)
        assertEquals(900_000L - 545_000L, summary.net)
        assertTrue(TransactionSearchFilter.summary(emptyList()).count == 0)
    }
}
