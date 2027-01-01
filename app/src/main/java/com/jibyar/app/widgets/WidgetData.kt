package com.jibyar.app.widgets

import com.jibyar.app.core.AssetMath
import com.jibyar.app.core.BalanceLogic
import com.jibyar.app.core.DebtAndCheckLogic
import com.jibyar.app.core.JalaliCalendar
import com.jibyar.app.core.JalaliDate
import com.jibyar.app.core.Persian
import com.jibyar.app.data.AssetEntity
import com.jibyar.app.data.CachedRateEntity
import com.jibyar.app.data.CategoryEntity
import com.jibyar.app.data.CheckEntity
import com.jibyar.app.data.CheckStatus
import com.jibyar.app.data.DebtEntity
import com.jibyar.app.data.DebtStatus
import com.jibyar.app.data.FinancialNoteEntity
import com.jibyar.app.data.InstallmentEntity
import com.jibyar.app.data.InstallmentKind
import com.jibyar.app.data.SmsBlockEntity
import com.jibyar.app.data.TransactionEntity
import com.jibyar.app.data.TxType
import com.jibyar.app.data.customTitle
import com.jibyar.app.data.isDeleted

// ---------------------------------------------------------------- مدل داده‌ی ویجت‌ها (نسخه‌ی 1.7.0)

data class BalanceWidgetData(
    val totalBalance: Long?,
    val monthIncome: Long,
    val monthExpense: Long,
    val monthLabel: String
)

data class RemindersWidgetData(
    val lines: List<String>,
    val totalCount: Int
) {
    val isEmpty: Boolean get() = lines.isEmpty()
}

data class DayBar(val day: Int, val income: Long, val expense: Long)

data class ChartWidgetData(
    val monthLabel: String,
    val income: Long,
    val expense: Long,
    val bars: List<DayBar>
)

data class AssetsWidgetData(
    val totalValue: Long,
    val usdRate: Long?,
    val gold18Rate: Long?,
    val updatedAt: Long?
)

data class DebtsWidgetData(
    val receivable: Long,
    val payable: Long,
    val net: Long
)

data class RecentTxItem(
    val title: String,
    val category: String,
    val amount: Long,
    val isIncome: Boolean,
    val dateJalali: String
)

data class RecentTxWidgetData(val items: List<RecentTxItem>)

data class RecordsWidgetData(
    val monthLabel: String,
    val topExpenseDayLabel: String?,
    val topExpenseDayAmount: Long,
    val topExpenseMonthLabel: String?,
    val topExpenseMonthAmount: Long,
    val topIncomeLabel: String?,
    val topIncomeAmount: Long,
    val topCategoryName: String?,
    val topCategoryAmount: Long
)

data class CashflowWidgetData(
    val monthLabel: String,
    val income: Long,
    val expense: Long,
    val net: Long,
    val savingsRatePercent: Double?
)

/**
 * محاسبه‌ی خالص داده‌ی هر ۸ ویجت از روی داده‌ی دیتابیس.
 * کاملاً بدون وابستگی اندرویدی تا در تست‌های JVM آزموده شود.
 */
object WidgetDataCalculator {

    private fun monthPrefix(today: JalaliDate): String =
        today.year.toString().padStart(4, '0') + "-" + today.month.toString().padStart(2, '0')

    fun monthLabel(today: JalaliDate): String =
        "${JalaliCalendar.monthName(today.month)} ${today.year}"

    private fun active(transactions: List<TransactionEntity>): List<TransactionEntity> =
        transactions.filter { !it.isDeleted }

    /** برچسب کوتاه تاریخ شمسی: «10 دی 1405» با ارقام انگلیسی */
    fun dateLabel(iso: String): String {
        val date = JalaliDate.fromIso(iso) ?: return iso
        return "${date.day} ${JalaliCalendar.monthName(date.month)} ${date.year}"
    }

    private fun monthLabelFromKey(key: String): String {
        val parts = key.split("-")
        val y = parts.getOrNull(0)?.toIntOrNull() ?: return key
        val m = parts.getOrNull(1)?.toIntOrNull() ?: return key
        return "${JalaliCalendar.monthName(m)} $y"
    }

    private fun duePhrase(daysLeft: Int): String = when {
        daysLeft < 0 -> "${-daysLeft} روز گذشته"
        daysLeft == 0 -> "امروز"
        daysLeft == 1 -> "فردا"
        else -> "$daysLeft روز دیگر"
    }

    // ------------------------------------------------------------ ۱. مانده‌ی حساب و ماه

    fun balance(
        blocks: List<SmsBlockEntity>,
        transactions: List<TransactionEntity>,
        today: JalaliDate
    ): BalanceWidgetData {
        val txs = active(transactions)
        val prefix = monthPrefix(today)
        val monthTxs = txs.filter { it.dateJalali.startsWith(prefix) }
        return BalanceWidgetData(
            totalBalance = BalanceLogic.totalBalance(blocks, txs),
            monthIncome = monthTxs.filter { it.type == TxType.INCOME }.sumOf { it.amount },
            monthExpense = monthTxs.filter { it.type == TxType.EXPENSE }.sumOf { it.amount },
            monthLabel = monthLabel(today)
        )
    }

    // ------------------------------------------------------------ ۲. یادآوری‌ها

    private data class ReminderCandidate(val sortKey: Long, val line: String)

    fun reminders(
        notes: List<FinancialNoteEntity>,
        installments: List<InstallmentEntity>,
        debts: List<DebtEntity>,
        checks: List<CheckEntity>,
        today: JalaliDate
    ): RemindersWidgetData {
        val candidates = mutableListOf<ReminderCandidate>()
        var total = 0

        // یادداشت‌های مالی انجام‌نشده
        notes.filter { !it.isDone }.forEach { note ->
            total++
            val title = note.title.ifBlank { "یادداشت" }
            val dueTs = note.dueTimestamp
            if (dueTs != null) {
                val due = JalaliDate.fromMillis(dueTs)
                val days = today.daysUntil(due)
                val amountPart = note.amount?.let { " • ${Persian.group(it)} تومان" } ?: ""
                candidates.add(
                    ReminderCandidate(
                        sortKey = due.jdn().toLong(),
                        line = "یادداشت • $title$amountPart • ${duePhrase(days)}"
                    )
                )
            } else {
                candidates.add(ReminderCandidate(Long.MAX_VALUE, "یادداشت • $title"))
            }
        }

        // قسط‌ها و قبض‌های فعال
        installments.filter { it.paidCount < it.totalCount }.forEach { inst ->
            val first = JalaliDate.fromIso(inst.firstDue) ?: return@forEach
            val due = JalaliCalendar.addMonths(first, inst.paidCount.coerceAtLeast(0))
            val days = today.daysUntil(due)
            total++
            val isBill = InstallmentKind.normalized(inst.kind) == InstallmentKind.BILL
            val kind = if (isBill) "قبض" else "قسط"
            val title = inst.title.ifBlank { kind }
            candidates.add(
                ReminderCandidate(
                    sortKey = due.jdn().toLong(),
                    line = "$kind • $title • ${Persian.group(inst.amount)} تومان • ${duePhrase(days)}"
                )
            )
        }

        // چک‌های در انتظار
        checks.filter { it.status == CheckStatus.PENDING }.forEach { check ->
            val due = JalaliDate.fromMillis(check.dueTimestamp)
            val days = today.daysUntil(due)
            total++
            val kind = if (check.isOutgoing) "چک پرداختی" else "چک دریافتی"
            val who = check.counterparty.ifBlank { "چک" }
            candidates.add(
                ReminderCandidate(
                    sortKey = due.jdn().toLong(),
                    line = "$kind • $who • ${Persian.group(check.amount)} تومان • ${duePhrase(days)}"
                )
            )
        }

        // طلب و بدهی‌های تسویه‌نشده
        debts.filter { it.status != DebtStatus.SETTLED && !it.settled }.forEach { debt ->
            total++
            val kind = if (debt.isCredit) "طلب" else "بدهی"
            val who = debt.title.ifBlank { "بدون نام" }
            val remaining = DebtAndCheckLogic.remaining(debt)
            val dueTs = debt.dueTimestamp
            if (dueTs != null) {
                val due = JalaliDate.fromMillis(dueTs)
                val days = today.daysUntil(due)
                candidates.add(
                    ReminderCandidate(
                        sortKey = due.jdn().toLong(),
                        line = "$kind • $who • ${Persian.group(remaining)} تومان • ${duePhrase(days)}"
                    )
                )
            } else {
                candidates.add(
                    ReminderCandidate(
                        Long.MAX_VALUE - 1,
                        "$kind • $who • ${Persian.group(remaining)} تومان"
                    )
                )
            }
        }

        val lines = candidates.sortedBy { it.sortKey }.take(4).map { it.line }
        return RemindersWidgetData(lines = lines, totalCount = total)
    }

    // ------------------------------------------------------------ ۳. نمودار خرج و واریز ماه

    fun chart(
        transactions: List<TransactionEntity>,
        today: JalaliDate
    ): ChartWidgetData {
        val txs = active(transactions)
        val prefix = monthPrefix(today)
        val monthTxs = txs.filter { it.dateJalali.startsWith(prefix) }
        val daysInMonth = JalaliCalendar.monthLength(today.year, today.month)
        val incomeByDay = LongArray(daysInMonth + 1)
        val expenseByDay = LongArray(daysInMonth + 1)
        for (tx in monthTxs) {
            val day = tx.dateJalali.substringAfter("-", "").substringAfter("-", "").toIntOrNull() ?: continue
            if (day !in 1..daysInMonth) continue
            if (tx.type == TxType.INCOME) incomeByDay[day] += tx.amount
            if (tx.type == TxType.EXPENSE) expenseByDay[day] += tx.amount
        }
        val bars = (1..daysInMonth).map { DayBar(it, incomeByDay[it], expenseByDay[it]) }
        return ChartWidgetData(
            monthLabel = monthLabel(today),
            income = monthTxs.filter { it.type == TxType.INCOME }.sumOf { it.amount },
            expense = monthTxs.filter { it.type == TxType.EXPENSE }.sumOf { it.amount },
            bars = bars
        )
    }

    // ------------------------------------------------------------ ۴. دارایی‌ها

    fun assets(
        assets: List<AssetEntity>,
        rates: List<CachedRateEntity>
    ): AssetsWidgetData {
        val rateMap = rates.associateBy { it.code.uppercase() }
        fun rateOf(code: String): Long? =
            rateMap[code.uppercase()]?.takeIf { it.priceToman > 0L }?.priceToman
        val supported = assets.filter { it.code.isNotBlank() && it.quantity > 0.0 }
        return AssetsWidgetData(
            totalValue = AssetMath.totalValue(supported, rateMap),
            usdRate = rateOf("USD"),
            gold18Rate = rateOf("Gold18"),
            updatedAt = AssetMath.lastUpdatedAt(rateMap)
        )
    }

    // ------------------------------------------------------------ ۵. طلب و بدهی

    fun debts(debts: List<DebtEntity>): DebtsWidgetData {
        val summary = DebtAndCheckLogic.summary(debts)
        return DebtsWidgetData(
            receivable = summary.totalCredit,
            payable = summary.totalDebt,
            net = summary.net
        )
    }

    // ------------------------------------------------------------ ۶. آخرین تراکنش‌ها

    fun recentTransactions(
        transactions: List<TransactionEntity>,
        categories: List<CategoryEntity>,
        limit: Int = 4
    ): RecentTxWidgetData {
        val catNames = categories.associate { it.id to it.name }
        val items = active(transactions)
            .sortedWith(compareByDescending<TransactionEntity> { it.dateJalali }.thenByDescending { it.createdAt })
            .take(limit)
            .map { tx ->
                val custom = tx.customTitle
                val title = custom
                    ?: tx.note.trim().takeIf { it.isNotEmpty() }
                    ?: tx.blockName?.takeIf { it.isNotBlank() }
                    ?: "تراکنش"
                val category = tx.categoryId?.let { catNames[it] } ?: "بدون دسته"
                RecentTxItem(
                    title = title,
                    category = category,
                    amount = tx.amount,
                    isIncome = tx.type == TxType.INCOME,
                    dateJalali = tx.dateJalali
                )
            }
        return RecentTxWidgetData(items)
    }

    // ------------------------------------------------------------ ۷. رکوردها

    fun records(
        transactions: List<TransactionEntity>,
        categories: List<CategoryEntity>,
        today: JalaliDate
    ): RecordsWidgetData {
        val txs = active(transactions)
        val expenses = txs.filter { it.type == TxType.EXPENSE && it.dateJalali.isNotBlank() }
        val incomes = txs.filter { it.type == TxType.INCOME }

        val topDay = expenses.groupBy { it.dateJalali }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
            .maxByOrNull { it.value }
        val topMonth = expenses.groupBy { it.dateJalali.take(7) }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
            .maxByOrNull { it.value }
        val topIncome = incomes.maxByOrNull { it.amount }

        val prefix = monthPrefix(today)
        val catNames = categories.associate { it.id to it.name }
        val topCategory = expenses
            .filter { it.dateJalali.startsWith(prefix) }
            .groupBy { it.categoryId }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
            .maxByOrNull { it.value }

        return RecordsWidgetData(
            monthLabel = monthLabel(today),
            topExpenseDayLabel = topDay?.key?.let { dateLabel(it) },
            topExpenseDayAmount = topDay?.value ?: 0L,
            topExpenseMonthLabel = topMonth?.key?.let { monthLabelFromKey(it) },
            topExpenseMonthAmount = topMonth?.value ?: 0L,
            topIncomeLabel = topIncome?.dateJalali?.takeIf { it.isNotBlank() }?.let { dateLabel(it) },
            topIncomeAmount = topIncome?.amount ?: 0L,
            topCategoryName = topCategory?.key?.let { catNames[it] } ?: if (topCategory != null) "بدون دسته" else null,
            topCategoryAmount = topCategory?.value ?: 0L
        )
    }

    // ------------------------------------------------------------ ۸. تراز دخل و خرج

    fun cashflow(
        transactions: List<TransactionEntity>,
        today: JalaliDate
    ): CashflowWidgetData {
        val prefix = monthPrefix(today)
        val monthTxs = active(transactions).filter { it.dateJalali.startsWith(prefix) }
        val income = monthTxs.filter { it.type == TxType.INCOME }.sumOf { it.amount }
        val expense = monthTxs.filter { it.type == TxType.EXPENSE }.sumOf { it.amount }
        val net = income - expense
        val rate = if (income > 0L) net.toDouble() / income.toDouble() * 100.0 else null
        return CashflowWidgetData(
            monthLabel = monthLabel(today),
            income = income,
            expense = expense,
            net = net,
            savingsRatePercent = rate
        )
    }

    /** نمایش نرخ پس‌انداز با یک رقم اعشار: «23.5٪» یا «—» */
    fun formatSavingsRate(percent: Double?): String {
        if (percent == null || !percent.isFinite()) return "—"
        val rounded = kotlin.math.round(percent * 10.0) / 10.0
        val text = if (rounded == rounded.toLong().toDouble()) rounded.toLong().toString() else rounded.toString()
        return "$text٪"
    }
}
