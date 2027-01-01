package com.jibyar.app.core

import com.jibyar.app.data.CheckEntity
import com.jibyar.app.data.CheckStatus
import com.jibyar.app.data.DebtEntity
import com.jibyar.app.data.DebtStatus
import com.jibyar.app.data.FinancialNoteEntity
import com.jibyar.app.data.InstallmentEntity
import com.jibyar.app.data.InstallmentKind

/**
 * انواع بخش داینامیک «یادآوری» در صفحه‌ی خانه (نسخه‌ی 1.5.0).
 * هر نوع فقط وقتی نمایش داده می‌شود که کاربر حداقل یک مورد فعال از آن داشته باشد.
 */
enum class ReminderType(
    val label: String,
    val icon: String,
    val route: String
) {
    NOTES("یادداشت‌ها", "note", "checks?tab=1"),
    INSTALLMENTS("قسط‌ها", "calendar", "installments"),
    BILLS("قبض‌ها", "receipt", "bills"),
    RECEIVABLE("طلب", "handshake", "debts"),
    PAYABLE("بدهی", "handshake", "debts"),
    CHECKS("چک", "seal_check", "checks?tab=0")
}

/** یک باکس فعال در بخش «یادآوری»: نوع + تعداد موارد فعال */
data class ReminderEntry(val type: ReminderType, val count: Int)

/**
 * منطق خالص بخش «یادآوری» خانه:
 * - یادداشت‌ها: یادداشت‌های مالی انجام‌نشده (isDone == false)
 * - قسط‌ها: قسط‌های فعال (kind = installment و paidCount < totalCount)
 * - قبض‌ها: قبض‌های فعال (kind = bill و paidCount < totalCount)
 * - طلب: طلب‌های تسویه‌نشده (isCredit و status != SETTLED)
 * - بدهی: بدهی‌های تسویه‌نشده (!isCredit و status != SETTLED)
 * - چک: چک‌های در انتظار (status == PENDING)
 *
 * فقط انواعی که count > 0 دارند برگردانده می‌شوند و ترتیب ثابت است.
 */
object ReminderBoard {

    fun build(
        notes: List<FinancialNoteEntity>,
        installments: List<InstallmentEntity>,
        debts: List<DebtEntity>,
        checks: List<CheckEntity>
    ): List<ReminderEntry> {
        val noteCount = notes.count { !it.isDone }

        val activeInstallments = installments.count {
            InstallmentKind.normalized(it.kind) == InstallmentKind.INSTALLMENT && it.paidCount < it.totalCount
        }
        val activeBills = installments.count {
            InstallmentKind.normalized(it.kind) == InstallmentKind.BILL && it.paidCount < it.totalCount
        }

        val receivable = debts.count { debt ->
            debt.isCredit && debt.status != DebtStatus.SETTLED && !debt.settled
        }
        val payable = debts.count { debt ->
            !debt.isCredit && debt.status != DebtStatus.SETTLED && !debt.settled
        }
        val pendingChecks = checks.count { it.status == CheckStatus.PENDING }

        val counts = listOf(
            ReminderType.NOTES to noteCount,
            ReminderType.INSTALLMENTS to activeInstallments,
            ReminderType.BILLS to activeBills,
            ReminderType.RECEIVABLE to receivable,
            ReminderType.PAYABLE to payable,
            ReminderType.CHECKS to pendingChecks
        )
        return counts.filter { it.second > 0 }.map { ReminderEntry(it.first, it.second) }
    }
}
