package com.jibyar.app.core

import com.jibyar.app.data.CategoryEntity
import com.jibyar.app.data.TransactionEntity
import com.jibyar.app.data.TxType

/** یک ردیف «هزینه به تفکیک دسته» در بخش پایین صفحه‌ی گزارش */
data class CategoryBreakdownItem(
    val categoryId: Long?,
    val categoryName: String,
    val icon: String,
    val total: Long,
    val fraction: Float
)

/**
 * منطق یکپارچه‌ی صفحه‌ی گزارش (نسخه‌ی 1.6.0): پس از حذف سوییچر «گزارش ماه | نمودارها و آمار»،
 * نمودارها و همین بخش‌های ریز داده در یک صفحه و بر اساس یک بازه‌ی مشترک (ماهانه/سالانه) نمایش داده می‌شوند.
 */
object ReportsLogic {

    /** تراکنش‌های بازه‌ی انتخاب‌شده: کل سال [year] یا ماه [month] از [year]. */
    fun rangeTransactions(
        transactions: List<TransactionEntity>,
        yearly: Boolean,
        year: Int,
        month: Int
    ): List<TransactionEntity> {
        val y = year.toString().padStart(4, '0')
        val prefix = if (yearly) "$y-" else "$y-" + month.toString().padStart(2, '0')
        return transactions.filter { it.dateJalali.startsWith(prefix) }
    }

    /** عنوان بازه برای نمایش در بخش‌های ریز: «آبان 1405» یا «سال 1405» */
    fun rangeLabel(yearly: Boolean, year: Int, month: Int): String =
        if (yearly) "سال $year" else "${JalaliCalendar.monthName(month)} $year"

    /** جمع هزینه‌های بازه */
    fun totalExpense(rangeTx: List<TransactionEntity>): Long =
        rangeTx.filter { it.type == TxType.EXPENSE }.sumOf { it.amount }

    /** هزینه‌ی بازه به تفکیک دسته (نزولی)، با نام و آیکون دسته و سهم درصدی */
    fun expenseBreakdown(
        rangeTx: List<TransactionEntity>,
        categories: List<CategoryEntity>
    ): List<CategoryBreakdownItem> {
        val catMap = categories.associateBy { it.id }
        val expenses = rangeTx.filter { it.type == TxType.EXPENSE }
        val total = expenses.sumOf { it.amount }
        if (total <= 0L) return emptyList()
        return expenses
            .groupBy { it.categoryId ?: 0L }
            .map { (catId, list) ->
                val cat = catMap[catId]
                val amount = list.sumOf { it.amount }
                CategoryBreakdownItem(
                    categoryId = catId.takeIf { it != 0L },
                    categoryName = cat?.name ?: "بدون دسته",
                    icon = cat?.icon ?: "question",
                    total = amount,
                    fraction = amount.toFloat() / total.toFloat()
                )
            }
            .sortedByDescending { it.total }
    }

    /** جستجو در همان بازه (ریز ثبت‌ها) — خالی بودن عبارت یعنی همه‌ی تراکنش‌های بازه. */
    fun searchInRange(
        rangeTx: List<TransactionEntity>,
        query: String,
        categories: List<CategoryEntity>
    ): List<TransactionEntity> {
        val q = query.trim()
        if (q.isEmpty()) return rangeTx
        val catMap = categories.associateBy { it.id }
        val qEn = Persian.toEn(q).lowercase()
        return rangeTx.filter { tx ->
            val catName = tx.categoryId?.let { catMap[it]?.name } ?: ""
            tx.title?.contains(q, ignoreCase = true) == true ||
                tx.note.contains(q, ignoreCase = true) ||
                catName.contains(q, ignoreCase = true) ||
                Persian.toEn(tx.note).lowercase().contains(qEn) ||
                tx.amount.toString().contains(qEn) ||
                Persian.money(tx.amount).contains(qEn) ||
                (tx.blockName ?: "").contains(q, ignoreCase = true) ||
                tx.dateJalali.contains(Persian.toEn(q)) ||
                (tx.source == "sms" && "پیامک".contains(q))
        }
    }
}
