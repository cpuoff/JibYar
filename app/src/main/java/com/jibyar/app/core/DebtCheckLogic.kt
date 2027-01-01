package com.jibyar.app.core

import com.jibyar.app.data.CheckEntity
import com.jibyar.app.data.CheckStatus
import com.jibyar.app.data.DebtEntity
import com.jibyar.app.data.DebtStatus

/** خلاصه‌ی طلب و بدهی */
data class DebtSummary(
    val totalCredit: Long,   // مجموع طلب باقی‌مانده از دیگران
    val totalDebt: Long,     // مجموع بدهی باقی‌مانده به دیگران
    val net: Long,           // تراز خالص = طلب − بدهی
    val openCount: Int,
    val settledCount: Int
)

data class CheckSummary(
    val pendingOutgoing: Long,
    val pendingIncoming: Long,
    val pendingCount: Int,
    val overdueCount: Int
)

/** فیلتر صفحه‌ی دنگ و قرض */
enum class DebtFilter(val label: String) {
    ALL("همه"),
    CREDIT("طلب"),
    DEBT("بدهی"),
    SETTLED("تسویه‌شده")
}

/**
 * منطق خالص طلب/بدهی و چک‌ها؛ بدون وابستگی اندرویدی تا در تست JVM آزموده شود.
 */
object DebtAndCheckLogic {

    // ------------------------------------------------------------ طلب و بدهی

    fun remaining(debt: DebtEntity): Long = (debt.amount - debt.paidAmount).coerceAtLeast(0L)

    /** وضعیت را از مبلغ کل و مبلغ پرداخت‌شده تعیین می‌کند. */
    fun statusFor(amount: Long, paidAmount: Long): String = when {
        amount > 0L && paidAmount >= amount -> DebtStatus.SETTLED
        paidAmount > 0L -> DebtStatus.PARTIAL
        else -> DebtStatus.OPEN
    }

    /** پرداخت جزئی/کامل روی یک طلب یا بدهی. */
    fun applyPayment(debt: DebtEntity, payment: Long): DebtEntity {
        val paid = (debt.paidAmount + payment.coerceAtLeast(0L)).coerceIn(0L, debt.amount)
        val status = statusFor(debt.amount, paid)
        return debt.copy(
            paidAmount = paid,
            status = status,
            settled = status == DebtStatus.SETTLED
        )
    }

    /** تسویه‌ی کامل */
    fun settle(debt: DebtEntity): DebtEntity {
        val status = DebtStatus.SETTLED
        return debt.copy(paidAmount = debt.amount, status = status, settled = true)
    }

    /** برگشت به تسویه‌نشده (پرداخت‌ها صفر می‌شوند) */
    fun reopen(debt: DebtEntity): DebtEntity =
        debt.copy(paidAmount = 0L, status = DebtStatus.OPEN, settled = false)

    fun setSettled(debt: DebtEntity, settled: Boolean): DebtEntity =
        if (settled) settle(debt) else reopen(debt)

    /** خلاصه‌ی طلب/بدهی؛ موارد تسویه‌شده در جمع‌ها نمی‌آیند. */
    fun summary(debts: List<DebtEntity>): DebtSummary {
        var credit = 0L
        var debt = 0L
        var openCount = 0
        var settledCount = 0
        for (d in debts) {
            val isSettled = d.status == DebtStatus.SETTLED || d.settled
            if (isSettled) {
                settledCount++
                continue
            }
            openCount++
            if (d.isCredit) credit += remaining(d) else debt += remaining(d)
        }
        return DebtSummary(
            totalCredit = credit,
            totalDebt = debt,
            net = credit - debt,
            openCount = openCount,
            settledCount = settledCount
        )
    }

    fun filter(debts: List<DebtEntity>, filter: DebtFilter): List<DebtEntity> = when (filter) {
        DebtFilter.ALL -> debts.filter { it.status != DebtStatus.SETTLED && !it.settled }
        DebtFilter.CREDIT -> debts.filter { !it.settled && it.status != DebtStatus.SETTLED && it.isCredit }
        DebtFilter.DEBT -> debts.filter { !it.settled && it.status != DebtStatus.SETTLED && !it.isCredit }
        DebtFilter.SETTLED -> debts.filter { it.settled || it.status == DebtStatus.SETTLED }
    }

    // ------------------------------------------------------------ چک‌ها

    fun checkSummary(checks: List<CheckEntity>, today: JalaliDate = JalaliDate.today()): CheckSummary {
        var outgoing = 0L
        var incoming = 0L
        var pendingCount = 0
        var overdue = 0
        for (c in checks) {
            if (c.status != CheckStatus.PENDING) continue
            pendingCount++
            if (c.isOutgoing) outgoing += c.amount else incoming += c.amount
            if (daysUntil(c.dueTimestamp, today) < 0) overdue++
        }
        return CheckSummary(outgoing, incoming, pendingCount, overdue)
    }

    /** روزهای مانده تا سررسید (منفی = گذشته) */
    fun daysUntil(dueTimestamp: Long, today: JalaliDate = JalaliDate.today()): Int =
        today.daysUntil(JalaliDate.fromMillis(dueTimestamp))

    fun checkTotalPending(checks: List<CheckEntity>): Long =
        checks.filter { it.status == CheckStatus.PENDING }.sumOf { it.amount }

    /** آیا این چک باید یادآوری شود؟ (معلق و در بازه‌ی remindDaysBefore) */
    fun shouldRemindCheck(check: CheckEntity, today: JalaliDate = JalaliDate.today()): Boolean {
        if (check.status != CheckStatus.PENDING) return false
        return daysUntil(check.dueTimestamp, today) <= check.remindDaysBefore
    }
}
