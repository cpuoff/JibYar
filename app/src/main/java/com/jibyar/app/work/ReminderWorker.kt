package com.jibyar.app.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.jibyar.app.core.JalaliCalendar
import com.jibyar.app.core.JalaliDate
import com.jibyar.app.core.Persian
import com.jibyar.app.data.AppDatabase
import com.jibyar.app.data.Prefs

/** بررسی سررسیدها و ارسال یادآوری برای قسط‌های نزدیک/عقب‌افتاده (حداکثر یک بار در روز برای هر قسط) */
object ReminderChecker {

    suspend fun run(context: Context) {
        if (!Notifications.canPostNotifications(context)) return
        val dao = AppDatabase.getInstance(context).dao()
        val prefs = Prefs(context)
        val today = JalaliDate.today()
        val installments = dao.getAllInstallmentsOnce()
        for (inst in installments) {
            if (inst.paidCount >= inst.totalCount) continue
            val first = JalaliDate.fromIso(inst.firstDue) ?: continue
            val due = JalaliCalendar.addMonths(first, inst.paidCount.coerceAtLeast(0))
            val daysLeft = today.daysUntil(due)
            if (daysLeft > inst.remindDaysBefore) continue

            val key = "inst-${inst.id}-${inst.paidCount}-${today.iso()}"
            if (prefs.wasReminded(key)) continue

            val title = when {
                daysLeft < 0 -> "قسط عقب‌افتاده: ${inst.title}"
                daysLeft == 0 -> "امروز سررسید است: ${inst.title}"
                else -> "${Persian.toFa(daysLeft.toString())} روز تا سررسید: ${inst.title}"
            }
            val text = "${Persian.moneyT(inst.amount)} • قسط ${
                Persian.toFa((inst.paidCount + 1).toString())
            } از ${Persian.toFa(inst.totalCount.toString())} • ${due.formatLong()}"

            Notifications.notifyReminder(
                context = context,
                key = (inst.id % 100000).toInt(),
                title = title,
                text = text
            )
            prefs.markReminded(key)
        }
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
