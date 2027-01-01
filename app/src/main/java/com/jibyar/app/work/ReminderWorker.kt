package com.jibyar.app.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.jibyar.app.core.DebtAndCheckLogic
import com.jibyar.app.core.JalaliCalendar
import com.jibyar.app.core.JalaliDate
import com.jibyar.app.core.Persian
import com.jibyar.app.data.AppDatabase
import com.jibyar.app.data.CheckStatus
import com.jibyar.app.data.DebtStatus
import com.jibyar.app.data.InstallmentKind
import com.jibyar.app.data.Prefs

/**
 * بررسی سررسیدها و ارسال یادآوری برای:
 * - قسط‌های نزدیک/عقب‌افتاده (حداکثر یک بار در روز برای هر قسط)
 * - چک‌های در جریان نزدیک سررسید (نسخه‌ی 1.4.0)
 * - طلب/بدهی‌های دارای سررسید (نسخه‌ی 1.4.0)
 * - یادداشت‌های مالی دارای سررسید (نسخه‌ی 1.4.0)
 * - و بررسی هشدار بودجه‌ها
 */
object ReminderChecker {

    suspend fun run(context: Context) {
        if (!Notifications.canPostNotifications(context)) return
        val dao = AppDatabase.getInstance(context).dao()
        val prefs = Prefs(context)
        val today = JalaliDate.today()

        // ---------- اقساط ----------
        val installments = dao.getAllInstallmentsOnce()
        for (inst in installments) {
            if (inst.paidCount >= inst.totalCount) continue
            val first = JalaliDate.fromIso(inst.firstDue) ?: continue
            val due = JalaliCalendar.addMonths(first, inst.paidCount.coerceAtLeast(0))
            val daysLeft = today.daysUntil(due)
            if (daysLeft > inst.remindDaysBefore) continue

            val key = "inst-${inst.id}-${inst.paidCount}-${today.iso()}"
            if (prefs.wasReminded(key)) continue

            val isBill = InstallmentKind.normalized(inst.kind) == InstallmentKind.BILL
            val kindWord = if (isBill) "قبض" else "قسط"
            val title = when {
                daysLeft < 0 -> "$kindWord عقب‌افتاده: ${inst.title}"
                daysLeft == 0 -> "امروز سررسید $kindWord است: ${inst.title}"
                else -> "${Persian.toFa(daysLeft.toString())} روز تا سررسید $kindWord: ${inst.title}"
            }
            val text = if (isBill) {
                "${Persian.moneyT(inst.amount)} • ${due.formatLong()}"
            } else {
                "${Persian.moneyT(inst.amount)} • قسط ${
                    Persian.toFa((inst.paidCount + 1).toString())
                } از ${Persian.toFa(inst.totalCount.toString())} • ${due.formatLong()}"
            }

            Notifications.notifyReminder(
                context = context,
                key = (inst.id % 100000).toInt(),
                title = title,
                text = text
            )
            prefs.markReminded(key)
        }

        // ---------- چک‌ها ----------
        val checks = dao.getAllChecksOnce()
        for (check in checks) {
            if (!DebtAndCheckLogic.shouldRemindCheck(check, today)) continue
            val due = JalaliDate.fromMillis(check.dueTimestamp)
            val daysLeft = today.daysUntil(due)
            val key = "check-${check.id}-${today.iso()}"
            if (prefs.wasReminded(key)) continue
            val kind = if (check.isOutgoing) "چک پرداختی" else "چک دریافتی"
            val title = when {
                daysLeft < 0 -> "$kind سررسید گذشته: ${check.counterparty}"
                daysLeft == 0 -> "امروز سررسید $kind است: ${check.counterparty}"
                else -> "${Persian.toFa(daysLeft.toString())} روز تا سررسید $kind: ${check.counterparty}"
            }
            val numberPart = check.checkNumber.takeIf { it.isNotBlank() }?.let { " • چک $it" } ?: ""
            val text = "${Persian.moneyT(check.amount)}$numberPart • ${due.formatLong()}"
            Notifications.notifyReminder(
                context = context,
                key = 100000 + (check.id % 50000).toInt(),
                title = title,
                text = text
            )
            prefs.markReminded(key)
        }

        // ---------- طلب و بدهی‌های دارای سررسید ----------
        val debts = dao.getAllDebtsOnce()
        for (debt in debts) {
            if (debt.status == DebtStatus.SETTLED || debt.settled) continue
            val dueTs = debt.dueTimestamp ?: continue
            val due = JalaliDate.fromMillis(dueTs)
            val daysLeft = today.daysUntil(due)
            if (daysLeft > 1) continue
            val key = "debt-${debt.id}-${today.iso()}"
            if (prefs.wasReminded(key)) continue
            val remaining = DebtAndCheckLogic.remaining(debt)
            val kind = if (debt.isCredit) "طلب" else "بدهی"
            val person = debt.title.ifBlank { "بدون نام" }
            val title = when {
                daysLeft < 0 -> "سررسید ${kind} «$person» گذشته"
                daysLeft == 0 -> "امروز سررسید ${kind} «$person» است"
                else -> "فردا سررسید ${kind} «$person» است"
            }
            val text = "${Persian.moneyT(remaining)} • ${due.formatLong()}"
            Notifications.notifyReminder(
                context = context,
                key = 150000 + (debt.id % 50000).toInt(),
                title = title,
                text = text
            )
            prefs.markReminded(key)
        }

        // ---------- یادداشت‌های مالی ----------
        val notes = dao.getAllFinancialNotesOnce()
        for (note in notes) {
            if (note.isDone) continue
            val dueTs = note.dueTimestamp ?: continue
            val due = JalaliDate.fromMillis(dueTs)
            val daysLeft = today.daysUntil(due)
            if (daysLeft > 1) continue
            val key = "fnote-${note.id}-${today.iso()}"
            if (prefs.wasReminded(key)) continue
            val title = when {
                daysLeft < 0 -> "سررسید گذشته: ${note.title}"
                daysLeft == 0 -> "امروز: ${note.title}"
                else -> "فردا: ${note.title}"
            }
            val text = buildString {
                note.amount?.let { append("${Persian.moneyT(it)} • ") }
                append(due.formatLong())
            }
            Notifications.notifyReminder(
                context = context,
                key = 200000 + (note.id % 50000).toInt(),
                title = title,
                text = text
            )
            prefs.markReminded(key)
        }

        // ---------- هشدار بودجه ----------
        BudgetNotifier.check(context)
    }
}

class ReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return try {
            ReminderChecker.run(applicationContext)
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }
}
