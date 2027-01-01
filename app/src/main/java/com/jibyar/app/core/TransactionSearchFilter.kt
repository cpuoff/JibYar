package com.jibyar.app.core

import com.jibyar.app.data.CategoryEntity
import com.jibyar.app.data.TransactionEntity
import com.jibyar.app.data.TxType
import com.jibyar.app.data.isDeleted

enum class SearchType(val label: String) {
    ALL("همه"),
    EXPENSE("برداشت"),
    INCOME("واریز")
}

enum class SearchDateRange(val label: String) {
    ALL("همه"),
    TODAY("امروز"),
    LAST_7_DAYS("۷ روز اخیر"),
    THIS_MONTH("ماه شمسی جاری"),
    THIS_YEAR("سال شمسی جاری"),
    CUSTOM("بازه دلخواه")
}

enum class SearchStatus(val label: String) {
    ALL("همه"),
    CATEGORIZED("دسته‌بندی‌شده"),
    UNCATEGORIZED("دسته‌بندی‌نشده")
}

/** فیلتر چندگانه‌ی جستجوی سراسری تراکنش‌ها */
data class TransactionFilter(
    val query: String = "",
    val type: SearchType = SearchType.ALL,
    val categoryId: Long? = null,
    val dateRange: SearchDateRange = SearchDateRange.ALL,
    val customFrom: String? = null,
    val customTo: String? = null,
    val minAmount: Long? = null,
    val maxAmount: Long? = null,
    val status: SearchStatus = SearchStatus.ALL,
    val includeDeleted: Boolean = false
)

data class SearchSummary(
    val count: Int,
    val totalExpense: Long,
    val totalIncome: Long,
    val net: Long
)

/**
 * جستجوی زنده و آفلاین در یادداشت، متن پیامک، نام بلوک/فرستنده، نام دسته و مبلغ،
 * همراه با فیلتر نوع، دسته (با زیردسته‌ها)، بازه‌ی تاریخ شمسی، حداقل/حداکثر مبلغ و وضعیت.
 */
object TransactionSearchFilter {

    fun apply(
        transactions: List<TransactionEntity>,
        filter: TransactionFilter,
        categories: List<CategoryEntity>,
        today: JalaliDate = JalaliDate.today()
    ): List<TransactionEntity> {
        val categoryMap = categories.associateBy { it.id }
        val allowedCategories: Set<Long>? = filter.categoryId?.let { rootId ->
            descendantsIncluding(rootId, categories)
        }
        val queryNorm = SmartCategoryMatcher.normalize(filter.query)
        val queryDigits = Persian.toEn(filter.query).filter { it.isDigit() }

        return transactions.filter { tx ->
            if (!filter.includeDeleted && tx.isDeleted) return@filter false

            // نوع
            when (filter.type) {
                SearchType.ALL -> Unit
                SearchType.EXPENSE -> if (tx.type != TxType.EXPENSE) return@filter false
                SearchType.INCOME -> if (tx.type != TxType.INCOME) return@filter false
            }

            // دسته (شامل زیردسته‌های انتخاب‌شده)
            if (allowedCategories != null) {
                val catId = tx.categoryId ?: return@filter false
                if (catId !in allowedCategories) return@filter false
            }

            // وضعیت
            when (filter.status) {
                SearchStatus.ALL -> Unit
                SearchStatus.CATEGORIZED -> if (tx.categoryId == null) return@filter false
                SearchStatus.UNCATEGORIZED -> if (tx.categoryId != null) return@filter false
            }

            // بازه‌ی تاریخ
            if (!matchesDate(tx, filter, today)) return@filter false

            // حداقل/حداکثر مبلغ
            if (filter.minAmount != null && tx.amount < filter.minAmount) return@filter false
            if (filter.maxAmount != null && tx.amount > filter.maxAmount) return@filter false

            // کلیدواژه
            if (queryNorm.isNotEmpty()) {
                if (!matchesKeyword(tx, categoryMap[tx.categoryId], queryNorm, queryDigits)) return@filter false
            }
            true
        }
    }

    private fun descendantsIncluding(rootId: Long, categories: List<CategoryEntity>): Set<Long> {
        val result = mutableSetOf(rootId)
        val childrenByParent = categories.groupBy { it.parentId }
        fun addChildren(id: Long) {
            childrenByParent[id]?.forEach { child ->
                if (result.add(child.id)) addChildren(child.id)
            }
        }
        addChildren(rootId)
        return result
    }

    private fun matchesDate(tx: TransactionEntity, filter: TransactionFilter, today: JalaliDate): Boolean {
        if (filter.dateRange == SearchDateRange.ALL) return true
        val date = JalaliDate.fromIso(tx.dateJalali)
        return when (filter.dateRange) {
            SearchDateRange.ALL -> true
            SearchDateRange.TODAY -> date == today
            SearchDateRange.LAST_7_DAYS -> date != null && date.jdn() in (today.jdn() - 6)..today.jdn()
            SearchDateRange.THIS_MONTH -> tx.dateJalali.startsWith(today.monthKey())
            SearchDateRange.THIS_YEAR -> tx.dateJalali.startsWith(today.year.toString().padStart(4, '0') + "-")
            SearchDateRange.CUSTOM -> {
                val from = filter.customFrom?.let { JalaliDate.fromIso(it) }
                val to = filter.customTo?.let { JalaliDate.fromIso(it) }
                when {
                    date == null -> false
                    from != null && to != null -> date >= from && date <= to
                    from != null -> date >= from
                    to != null -> date <= to
                    else -> true
                }
            }
        }
    }

    private fun matchesKeyword(
        tx: TransactionEntity,
        category: CategoryEntity?,
        queryNorm: String,
        queryDigits: String
    ): Boolean {
        val haystacks = listOfNotNull(
            tx.title,
            tx.note,
            tx.rawSms,
            tx.blockName,
            category?.name
        )
        if (haystacks.any { SmartCategoryMatcher.normalize(it).contains(queryNorm) }) return true

        // مبلغ به صورت متن (با جداکننده‌ی هزارگان یا رقم خام)
        if (queryDigits.isNotEmpty()) {
            val rawAmount = tx.amount.toString()
            val grouped = Persian.money(tx.amount)
            if (rawAmount.contains(queryDigits)) return true
            if (grouped.contains(queryDigits)) return true
            if (grouped.replace(",", "").contains(queryDigits)) return true
            if (Persian.toEn(queryNorm).replace(",", "").trim().toLongOrNull() == tx.amount) return true
        }
        // نوع تراکنش به فارسی
        val typeWord = if (tx.type == TxType.INCOME) "واریز" else "برداشت"
        if (SmartCategoryMatcher.normalize(typeWord).contains(queryNorm) ||
            SmartCategoryMatcher.normalize("پیامک").contains(queryNorm) && tx.source == "sms"
        ) return true
        return false
    }

    fun summary(list: List<TransactionEntity>): SearchSummary {
        val expense = list.filter { it.type == TxType.EXPENSE }.sumOf { it.amount }
        val income = list.filter { it.type == TxType.INCOME }.sumOf { it.amount }
        return SearchSummary(
            count = list.size,
            totalExpense = expense,
            totalIncome = income,
            net = income - expense
        )
    }
}
