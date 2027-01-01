package com.jibyar.app.work

import android.content.Context
import com.jibyar.app.core.BudgetCalculator
import com.jibyar.app.core.BudgetLevel
import com.jibyar.app.core.JalaliDate
import com.jibyar.app.core.Persian
import com.jibyar.app.data.AppDatabase
import com.jibyar.app.data.Prefs

/**
 * هشدار بودجه (نسخه‌ی 1.4.0): وقتی تراکنش جدید (پیامکی یا دستی) یا دسته‌بندی‌کردن
 * یک تراکنش، هزینه‌ی ماه را از مرز هشدار یا 100٪ عبور می‌دهد، یک اعلان محلی
 * ارسال می‌شود. برای جلوگیری از اسپم، هر بودجه در هر ماه حداکثر یک بار اعلان
 * می‌دهد (کلید ماه در Prefs ذخیره می‌شود).
 */
object BudgetNotifier {

    suspend fun check(context: Context) {
        try {
            if (!Notifications.canPostNotifications(context)) return
            val dao = AppDatabase.getInstance(context).dao()
            val prefs = Prefs(context)
            val budgets = dao.getAllBudgetPlansOnce()
            if (budgets.isEmpty()) return
            val transactions = dao.getActiveTransactionsOnce()
            val categories = dao.getAllCategoriesOnce()
            val today = JalaliDate.today()
            val monthKey = today.monthKey()
            val progressList = BudgetCalculator.evaluateAll(
                budgets = budgets,
                transactions = transactions,
                categories = categories,
                monthKey = monthKey,
                daysLeftInMonth = BudgetCalculator.daysLeftInMonth(today)
            )
            for (p in progressList) {
                if (p.level == BudgetLevel.SAFE) continue
                val key = "budget-${p.budget.id}-$monthKey"
                if (prefs.wasReminded(key)) continue

                val title = if (p.level == BudgetLevel.EXCEEDED) {
                    "از سقف بودجه «${p.budget.name}» گذشتی"
                } else {
                    "بودجه «${p.budget.name}» دارد پر می‌شود"
                }
                val text = "${Persian.moneyT(p.spent)} از ${Persian.moneyT(p.limit)} • " +
                    if (p.remaining >= 0L) "باقی‌مانده ${Persian.moneyT(p.remaining)}"
                    else "${Persian.moneyT(-p.remaining)} بیشتر خرج شده"
                Notifications.notifyBudget(
                    context = context,
                    key = (p.budget.id % 100000).toInt(),
                    title = title,
                    text = text
                )
                prefs.markReminded(key)
            }
        } catch (e: Exception) {
            // خطای اعلان نباید جریان اصلی را متوقف کند
        }
    }
}
