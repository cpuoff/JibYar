package com.jibyar.app

import com.jibyar.app.core.DebtAndCheckLogic
import com.jibyar.app.core.DebtFilter
import com.jibyar.app.core.JalaliDate
import com.jibyar.app.data.CheckEntity
import com.jibyar.app.data.CheckStatus
import com.jibyar.app.data.DebtDirection
import com.jibyar.app.data.DebtEntity
import com.jibyar.app.data.DebtStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DebtAndCheckLogicTest {

    private fun debt(
        id: Long,
        amount: Long = 1_000_000L,
        isCredit: Boolean = true,
        paidAmount: Long = 0L,
        status: String = DebtStatus.OPEN,
        settled: Boolean = false
    ) = DebtEntity(
        id = id,
        title = "طرف حساب $id",
        amount = amount,
        direction = if (isCredit) DebtDirection.OWED_TO_ME else DebtDirection.I_OWE,
        isCredit = isCredit,
        paidAmount = paidAmount,
        status = status,
        settled = settled
    )

    @Test
    fun statusFor_openPartialSettled() {
        assertEquals(DebtStatus.OPEN, DebtAndCheckLogic.statusFor(1000, 0))
        assertEquals(DebtStatus.PARTIAL, DebtAndCheckLogic.statusFor(1000, 1))
        assertEquals(DebtStatus.PARTIAL, DebtAndCheckLogic.statusFor(1000, 999))
        assertEquals(DebtStatus.SETTLED, DebtAndCheckLogic.statusFor(1000, 1000))
        assertEquals(DebtStatus.SETTLED, DebtAndCheckLogic.statusFor(1000, 1500))
    }

    @Test
    fun applyPayment_transitionsOpenToPartialToSettled() {
        val original = debt(1, amount = 1_000_000)
        assertEquals(DebtStatus.OPEN, original.status)

        val partial = DebtAndCheckLogic.applyPayment(original, 400_000)
        assertEquals(400_000L, partial.paidAmount)
        assertEquals(DebtStatus.PARTIAL, partial.status)
        assertFalse(partial.settled)
        assertEquals(600_000L, DebtAndCheckLogic.remaining(partial))

        val full = DebtAndCheckLogic.applyPayment(partial, 600_000)
        assertEquals(1_000_000L, full.paidAmount)
        assertEquals(DebtStatus.SETTLED, full.status)
        assertTrue(full.settled)
        assertEquals(0L, DebtAndCheckLogic.remaining(full))
    }

    @Test
    fun applyPayment_clampsToAmountAndIgnoresNegative() {
        val d = debt(1, amount = 500_000, paidAmount = 200_000, status = DebtStatus.PARTIAL)
        val over = DebtAndCheckLogic.applyPayment(d, 10_000_000)
        assertEquals(500_000L, over.paidAmount)
        assertEquals(DebtStatus.SETTLED, over.status)

        val same = DebtAndCheckLogic.applyPayment(d, -50)
        assertEquals(200_000L, same.paidAmount)
        assertEquals(DebtStatus.PARTIAL, same.status)
    }

    @Test
    fun settleAndReopen_workForQuickButtons() {
        val d = debt(1, amount = 300_000, paidAmount = 100_000, status = DebtStatus.PARTIAL)
        val settled = DebtAndCheckLogic.setSettled(d, true)
        assertEquals(300_000L, settled.paidAmount)
        assertEquals(DebtStatus.SETTLED, settled.status)
        assertTrue(settled.settled)

        val reopened = DebtAndCheckLogic.setSettled(settled, false)
        assertEquals(0L, reopened.paidAmount)
        assertEquals(DebtStatus.OPEN, reopened.status)
        assertFalse(reopened.settled)
    }

    @Test
    fun summary_totalsCreditDebtAndNet_excludingSettled() {
        val list = listOf(
            debt(1, amount = 500_000, isCredit = true, paidAmount = 200_000, status = DebtStatus.PARTIAL),
            debt(2, amount = 300_000, isCredit = true),
            debt(3, amount = 400_000, isCredit = false, paidAmount = 100_000, status = DebtStatus.PARTIAL),
            debt(4, amount = 900_000, isCredit = false, paidAmount = 900_000, status = DebtStatus.SETTLED, settled = true),
            debt(5, amount = 700_000, isCredit = true, paidAmount = 700_000, status = DebtStatus.SETTLED, settled = true)
        )
        val summary = DebtAndCheckLogic.summary(list)
        assertEquals(300_000L + 300_000L, summary.totalCredit)
        assertEquals(300_000L, summary.totalDebt)
        assertEquals(300_000L, summary.net)
        assertEquals(3, summary.openCount)
        assertEquals(2, summary.settledCount)
    }

    @Test
    fun summary_negativeNetWhenDebtExceedsCredit() {
        val list = listOf(
            debt(1, amount = 100_000, isCredit = true),
            debt(2, amount = 450_000, isCredit = false)
        )
        val summary = DebtAndCheckLogic.summary(list)
        assertEquals(-350_000L, summary.net)
    }

    @Test
    fun filter_splitsAllCreditDebtAndSettled() {
        val list = listOf(
            debt(1, isCredit = true, status = DebtStatus.OPEN),
            debt(2, isCredit = false, status = DebtStatus.PARTIAL, paidAmount = 100_000),
            debt(3, isCredit = true, status = DebtStatus.SETTLED, settled = true, paidAmount = 1_000_000)
        )
        assertEquals(listOf(1L, 2L), DebtAndCheckLogic.filter(list, DebtFilter.ALL).map { it.id })
        assertEquals(listOf(1L), DebtAndCheckLogic.filter(list, DebtFilter.CREDIT).map { it.id })
        assertEquals(listOf(2L), DebtAndCheckLogic.filter(list, DebtFilter.DEBT).map { it.id })
        assertEquals(listOf(3L), DebtAndCheckLogic.filter(list, DebtFilter.SETTLED).map { it.id })
    }

    // ------------------------------------------------------------ چک‌ها

    private fun check(
        id: Long,
        amount: Long = 500_000L,
        isOutgoing: Boolean = true,
        due: JalaliDate = JalaliDate(1405, 10, 15),
        status: String = CheckStatus.PENDING,
        remindDaysBefore: Int = 2
    ) = CheckEntity(
        id = id,
        counterparty = "طرف $id",
        amount = amount,
        isOutgoing = isOutgoing,
        dueTimestamp = due.toMillis(9, 0),
        status = status,
        remindDaysBefore = remindDaysBefore
    )

    @Test
    fun checkSummary_totalsPendingIncomingOutgoingAndOverdue() {
        val today = JalaliDate(1405, 10, 10)
        val list = listOf(
            check(1, amount = 500_000, isOutgoing = true, due = JalaliDate(1405, 10, 20)),
            check(2, amount = 300_000, isOutgoing = false, due = JalaliDate(1405, 10, 12)),
            check(3, amount = 200_000, isOutgoing = true, due = JalaliDate(1405, 10, 5)),  // سررسید گذشته
            check(4, amount = 999_000, isOutgoing = true, status = CheckStatus.CLEARED),
            check(5, amount = 777_000, isOutgoing = false, status = CheckStatus.BOUNCED)
        )
        val summary = DebtAndCheckLogic.checkSummary(list, today)
        assertEquals(700_000L, summary.pendingOutgoing)
        assertEquals(300_000L, summary.pendingIncoming)
        assertEquals(3, summary.pendingCount)
        assertEquals(1, summary.overdueCount)
    }

    @Test
    fun daysUntil_andShouldRemindCheck() {
        val today = JalaliDate(1405, 10, 10)
        val due15 = check(1, due = JalaliDate(1405, 10, 15), remindDaysBefore = 2)
        assertEquals(5, DebtAndCheckLogic.daysUntil(due15.dueTimestamp, today))
        assertFalse(DebtAndCheckLogic.shouldRemindCheck(due15, today))

        val due12 = check(2, due = JalaliDate(1405, 10, 12), remindDaysBefore = 2)
        assertEquals(2, DebtAndCheckLogic.daysUntil(due12.dueTimestamp, today))
        assertTrue(DebtAndCheckLogic.shouldRemindCheck(due12, today))

        val due8 = check(3, due = JalaliDate(1405, 10, 8), remindDaysBefore = 2)
        assertEquals(-2, DebtAndCheckLogic.daysUntil(due8.dueTimestamp, today))
        assertTrue(DebtAndCheckLogic.shouldRemindCheck(due8, today))

        val cleared = check(4, due = JalaliDate(1405, 10, 10), status = CheckStatus.CLEARED)
        assertFalse(DebtAndCheckLogic.shouldRemindCheck(cleared, today))
    }
}
