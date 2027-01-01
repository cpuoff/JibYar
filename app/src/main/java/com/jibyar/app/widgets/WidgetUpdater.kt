package com.jibyar.app.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log
import android.view.View
import android.widget.RemoteViews
import com.jibyar.app.MainActivity
import com.jibyar.app.R
import com.jibyar.app.core.JalaliDate
import com.jibyar.app.core.Persian
import com.jibyar.app.data.AppDatabase
import com.jibyar.app.data.Prefs
import com.jibyar.app.ui.theme.ThemeMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * به‌روزرسانی مرکزی هر ۸ ویجت صفحه‌ی خانه (نسخه‌ی 1.7.0).
 *
 * [refreshAll] سبک و غیرمسدودکننده است: روی Dispatchers.IO اجرا می‌شود، داده را یک‌بار
 * می‌خواند و فقط ویجت‌هایی را آپدیت می‌کند که کاربر واقعاً روی صفحه‌ی خانه نصب کرده است
 * (اگر هیچ ویجتی نصب نباشد هیچ کاری نمی‌کند). همه‌ی RemoteViewsها فقط از ویوهای استاندارد
 * اندروید (LinearLayout، FrameLayout، TextView، ImageView) استفاده می‌کنند.
 */
object WidgetUpdater {

    private const val TAG = "JibYarWidgets"

    /** شناسه‌ی مسیر باز شدن برنامه از ویجت‌ها (همان کلید خوانده‌شده در MainActivity) */
    const val EXTRA_OPEN_ROUTE = "open_route"

    enum class Kind(val provider: Class<out AppWidgetProvider>) {
        BALANCE(BalanceWidgetProvider::class.java),
        REMINDERS(RemindersWidgetProvider::class.java),
        CHART(ChartWidgetProvider::class.java),
        ASSETS(AssetsWidgetProvider::class.java),
        DEBTS(DebtsWidgetProvider::class.java),
        RECENT(RecentTxWidgetProvider::class.java),
        RECORDS(RecordsWidgetProvider::class.java),
        CASHFLOW(CashflowWidgetProvider::class.java)
    }

    /** به‌روزرسانی همه‌ی ویجت‌های نصب‌شده روی پس‌زمینه (بدون بلاک‌کردن فراخوان). */
    fun refreshAll(context: Context) {
        try {
            val app = context.applicationContext
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                try {
                    updateKinds(app, Kind.entries)
                } catch (e: Exception) {
                    Log.w(TAG, "widget refresh failed", e)
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "widget refresh schedule failed", e)
        }
    }

    /** اجرای آپدیت از داخل یک BroadcastReceiver با goAsync (مثلاً onUpdate ویجت‌ها). */
    fun launchUpdate(
        context: Context,
        pendingResult: BroadcastReceiver.PendingResult?,
        kinds: List<Kind>,
        beforeUpdate: (suspend () -> Unit)? = null
    ) {
        val app = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                beforeUpdate?.invoke()
                updateKinds(app, kinds)
            } catch (e: Exception) {
                Log.w(TAG, "widget broadcast update failed", e)
            } finally {
                try {
                    pendingResult?.finish()
                } catch (e: Exception) {
                    // نادیده گرفتن
                }
            }
        }
    }

    /** به‌روزرسانی گروه مشخصی از ویجت‌ها (از dispatcher پشت‌زمینه صدا زده می‌شود). */
    suspend fun updateKinds(context: Context, kinds: List<Kind>) {
        val app = context.applicationContext
        val manager = AppWidgetManager.getInstance(app) ?: return
        val targets = ArrayList<Pair<Kind, IntArray>>()
        for (kind in kinds) {
            try {
                val comp = ComponentName(app, kind.provider)
                val ids = manager.getAppWidgetIds(comp)
                if (ids != null && ids.isNotEmpty()) targets.add(kind to ids)
            } catch (e: Exception) {
                Log.w(TAG, "failed to query ids for ${kind.name}", e)
            }
        }
        // اگر هیچ ویجتی نصب نیست، هیچ داده‌ای خوانده نمی‌شود
        if (targets.isEmpty()) return

        val dao = AppDatabase.getInstance(app).dao()
        val prefs = Prefs(app)
        val palette = WidgetTheme.palette(prefs.themeMode() == ThemeMode.LIGHT)
        val today = JalaliDate.today()

        val transactions = dao.getActiveTransactionsOnce()
        val blocks = dao.getAllBlocksOnce()
        val categories = dao.getAllCategoriesOnce()
        val installments = dao.getAllInstallmentsOnce()
        val debts = dao.getAllDebtsOnce()
        val checks = dao.getAllChecksOnce()
        val notes = dao.getAllFinancialNotesOnce()
        val assets = dao.getAllAssetsOnce()
        val rates = dao.getCachedRatesOnce()

        for ((kind, ids) in targets) {
            try {
                val views = build(app, kind, palette, today, transactions, blocks, categories,
                    installments, debts, checks, notes, assets, rates)
                manager.updateAppWidget(ids, views)
            } catch (e: Exception) {
                Log.w(TAG, "failed to update ${kind.name}", e)
            }
        }
    }

    private fun build(
        context: Context,
        kind: Kind,
        palette: WidgetTheme.Palette,
        today: JalaliDate,
        transactions: List<com.jibyar.app.data.TransactionEntity>,
        blocks: List<com.jibyar.app.data.SmsBlockEntity>,
        categories: List<com.jibyar.app.data.CategoryEntity>,
        installments: List<com.jibyar.app.data.InstallmentEntity>,
        debts: List<com.jibyar.app.data.DebtEntity>,
        checks: List<com.jibyar.app.data.CheckEntity>,
        notes: List<com.jibyar.app.data.FinancialNoteEntity>,
        assets: List<com.jibyar.app.data.AssetEntity>,
        rates: List<com.jibyar.app.data.CachedRateEntity>
    ): RemoteViews = when (kind) {
        Kind.BALANCE -> buildBalance(context, palette, WidgetDataCalculator.balance(blocks, transactions, today))
        Kind.REMINDERS -> buildReminders(
            context, palette,
            WidgetDataCalculator.reminders(notes, installments, debts, checks, today)
        )
        Kind.CHART -> buildChart(context, palette, WidgetDataCalculator.chart(transactions, today))
        Kind.ASSETS -> buildAssets(context, palette, WidgetDataCalculator.assets(assets, rates))
        Kind.DEBTS -> buildDebts(context, palette, WidgetDataCalculator.debts(debts))
        Kind.RECENT -> buildRecent(
            context, palette,
            WidgetDataCalculator.recentTransactions(transactions, categories)
        )
        Kind.RECORDS -> buildRecords(
            context, palette,
            WidgetDataCalculator.records(transactions, categories, today)
        )
        Kind.CASHFLOW -> buildCashflow(context, palette, WidgetDataCalculator.cashflow(transactions, today))
    }

    // ------------------------------------------------------------ helpers

    private fun RemoteViews.applyBackground(palette: WidgetTheme.Palette) {
        setInt(
            R.id.widget_root,
            "setBackgroundResource",
            if (palette.light) R.drawable.widget_bg_light else R.drawable.widget_bg_dark
        )
    }

    private fun RemoteViews.text(id: Int, value: String, color: Int) {
        setTextViewText(id, value)
        setTextColor(id, color)
    }

    private fun openAppIntent(context: Context, route: String?, requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            action = "com.jibyar.app.widget.OPEN_$requestCode"
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            if (!route.isNullOrBlank()) putExtra(EXTRA_OPEN_ROUTE, route)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    // ------------------------------------------------------------ 1. balance

    private fun buildBalance(
        context: Context,
        palette: WidgetTheme.Palette,
        data: BalanceWidgetData
    ): RemoteViews {
        val v = RemoteViews(context.packageName, R.layout.widget_balance)
        v.applyBackground(palette)
        v.text(R.id.tv_title, "مانده‌ی حساب‌ها", palette.textSecondary)
        v.text(R.id.tv_total, data.totalBalance?.let { Persian.money(it) } ?: "—", palette.textPrimary)
        v.text(R.id.tv_total_unit, "تومان", palette.textSecondary)
        v.text(R.id.tv_income_label, "درآمد ماه", palette.textSecondary)
        v.text(R.id.tv_income, Persian.moneyT(data.monthIncome), palette.income)
        v.text(R.id.tv_expense_label, "خرج ماه", palette.textSecondary)
        v.text(R.id.tv_expense, Persian.moneyT(data.monthExpense), palette.expense)
        v.text(R.id.tv_month, data.monthLabel, palette.textSecondary)
        v.text(R.id.btn_add, "+ ثبت", palette.onAccent)
        v.setOnClickPendingIntent(R.id.widget_root, openAppIntent(context, null, 101))
        v.setOnClickPendingIntent(R.id.btn_add, openAppIntent(context, "add", 102))
        return v
    }

    // ------------------------------------------------------------ 2. reminders

    private fun buildReminders(
        context: Context,
        palette: WidgetTheme.Palette,
        data: RemindersWidgetData
    ): RemoteViews {
        val v = RemoteViews(context.packageName, R.layout.widget_reminders)
        v.applyBackground(palette)
        v.text(R.id.tv_title, "یادآوری‌ها", palette.textPrimary)
        v.text(R.id.tv_count, "${data.totalCount} مورد", palette.textSecondary)
        if (data.isEmpty) {
            v.text(R.id.tv_items, "چیزی نداری فعلاً", palette.textSecondary)
        } else {
            v.text(R.id.tv_items, data.lines.joinToString("\n"), palette.textPrimary)
        }
        v.setOnClickPendingIntent(R.id.widget_root, openAppIntent(context, null, 103))
        return v
    }

    // ------------------------------------------------------------ 3. chart

    private fun buildChart(
        context: Context,
        palette: WidgetTheme.Palette,
        data: ChartWidgetData
    ): RemoteViews {
        val v = RemoteViews(context.packageName, R.layout.widget_chart)
        v.applyBackground(palette)
        v.text(R.id.tv_title, "خرج و واریز ماه", palette.textPrimary)
        v.text(R.id.tv_month, data.monthLabel, palette.textSecondary)
        try {
            val bitmap = ChartRenderer.render(data, palette)
            v.setImageViewBitmap(R.id.img_chart, bitmap)
        } catch (e: Exception) {
            Log.w(TAG, "chart bitmap failed", e)
        }
        v.text(R.id.tv_income, "واریز: ${Persian.moneyT(data.income)}", palette.income)
        v.text(R.id.tv_expense, "خرج: ${Persian.moneyT(data.expense)}", palette.expense)
        v.setOnClickPendingIntent(R.id.widget_root, openAppIntent(context, null, 104))
        return v
    }

    // ------------------------------------------------------------ 4. assets

    private fun buildAssets(
        context: Context,
        palette: WidgetTheme.Palette,
        data: AssetsWidgetData
    ): RemoteViews {
        val v = RemoteViews(context.packageName, R.layout.widget_assets)
        v.applyBackground(palette)
        v.text(R.id.tv_title, "ارزش سبد دارایی", palette.textPrimary)
        v.text(R.id.btn_refresh, "به‌روزرسانی", palette.onAccent)
        v.text(R.id.tv_total, Persian.moneyT(data.totalValue), palette.textPrimary)
        v.text(R.id.tv_usd, "دلار: " + (data.usdRate?.let { Persian.moneyT(it) } ?: "—"), palette.textSecondary)
        v.text(R.id.tv_gold, "طلای 18 عیار: " + (data.gold18Rate?.let { Persian.moneyT(it) } ?: "—"), palette.textSecondary)
        v.text(
            R.id.tv_updated,
            if (data.updatedAt != null)
                "آخرین نرخ: ${WidgetDataCalculator.dateLabel(JalaliDate.fromMillis(data.updatedAt).iso())}"
            else "برای دریافت نرخ، به‌روزرسانی را بزن",
            palette.textSecondary
        )
        v.setOnClickPendingIntent(R.id.widget_root, openAppIntent(context, "assets", 105))
        val refreshIntent = Intent(context, AssetsWidgetProvider::class.java).apply {
            action = AssetsWidgetProvider.ACTION_REFRESH_RATES
        }
        val refreshPending = PendingIntent.getBroadcast(
            context,
            106,
            refreshIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        v.setOnClickPendingIntent(R.id.btn_refresh, refreshPending)
        return v
    }

    // ------------------------------------------------------------ 5. debts

    private fun buildDebts(
        context: Context,
        palette: WidgetTheme.Palette,
        data: DebtsWidgetData
    ): RemoteViews {
        val v = RemoteViews(context.packageName, R.layout.widget_debts)
        v.applyBackground(palette)
        v.text(R.id.tv_title, "طلب و بدهی", palette.textPrimary)
        v.text(R.id.tv_credit_label, "جمع طلب", palette.textSecondary)
        v.text(R.id.tv_credit, Persian.moneyT(data.receivable), palette.income)
        v.text(R.id.tv_debt_label, "جمع بدهی", palette.textSecondary)
        v.text(R.id.tv_debt, Persian.moneyT(data.payable), palette.expense)
        v.text(R.id.tv_net_label, "تراز خالص", palette.textSecondary)
        val signed = (if (data.net >= 0) "+" else "−") + Persian.moneyT(kotlin.math.abs(data.net))
        v.text(
            R.id.tv_net,
            signed,
            when {
                data.net > 0 -> palette.income
                data.net < 0 -> palette.expense
                else -> palette.textPrimary
            }
        )
        v.setOnClickPendingIntent(R.id.widget_root, openAppIntent(context, "debts", 107))
        return v
    }

    // ------------------------------------------------------------ 6. recent transactions

    private fun buildRecent(
        context: Context,
        palette: WidgetTheme.Palette,
        data: RecentTxWidgetData
    ): RemoteViews {
        val v = RemoteViews(context.packageName, R.layout.widget_recent)
        v.applyBackground(palette)
        v.text(R.id.tv_title, "آخرین تراکنش‌ها", palette.textPrimary)
        val rowIds = intArrayOf(R.id.row1, R.id.row2, R.id.row3, R.id.row4)
        val titleIds = intArrayOf(R.id.tv_r1_title, R.id.tv_r2_title, R.id.tv_r3_title, R.id.tv_r4_title)
        val metaIds = intArrayOf(R.id.tv_r1_meta, R.id.tv_r2_meta, R.id.tv_r3_meta, R.id.tv_r4_meta)
        val amountIds = intArrayOf(R.id.tv_r1_amount, R.id.tv_r2_amount, R.id.tv_r3_amount, R.id.tv_r4_amount)
        for (i in 0 until 4) {
            val item = data.items.getOrNull(i)
            if (item == null) {
                v.setViewVisibility(rowIds[i], View.GONE)
            } else {
                v.setViewVisibility(rowIds[i], View.VISIBLE)
                v.text(titleIds[i], item.title, palette.textPrimary)
                val date = WidgetDataCalculator.dateLabel(item.dateJalali)
                v.text(metaIds[i], "${item.category} • $date", palette.textSecondary)
                v.text(
                    amountIds[i],
                    (if (item.isIncome) "+" else "−") + Persian.moneyT(item.amount),
                    if (item.isIncome) palette.income else palette.expense
                )
            }
        }
        v.setViewVisibility(R.id.tv_empty, if (data.items.isEmpty()) View.VISIBLE else View.GONE)
        v.text(R.id.tv_empty, "هنوز تراکنشی ثبت نشده", palette.textSecondary)
        v.setOnClickPendingIntent(R.id.widget_root, openAppIntent(context, null, 108))
        return v
    }

    // ------------------------------------------------------------ 7. records

    private fun buildRecords(
        context: Context,
        palette: WidgetTheme.Palette,
        data: RecordsWidgetData
    ): RemoteViews {
        val v = RemoteViews(context.packageName, R.layout.widget_records)
        v.applyBackground(palette)
        v.text(R.id.tv_title, "رکوردهای ماه", palette.textPrimary)
        v.text(R.id.tv_month, data.monthLabel, palette.textSecondary)

        fun money(amount: Long): String = if (amount > 0L) Persian.moneyT(amount) else "—"

        v.text(
            R.id.tv_rc1_label,
            if (data.topExpenseDayLabel != null) "بیشترین خرج روز • ${data.topExpenseDayLabel}" else "بیشترین خرج روز",
            palette.textSecondary
        )
        v.text(R.id.tv_rc1_value, money(data.topExpenseDayAmount), palette.expense)

        v.text(
            R.id.tv_rc2_label,
            if (data.topExpenseMonthLabel != null) "بیشترین خرج ماه • ${data.topExpenseMonthLabel}" else "بیشترین خرج ماه",
            palette.textSecondary
        )
        v.text(R.id.tv_rc2_value, money(data.topExpenseMonthAmount), palette.expense)

        v.text(
            R.id.tv_rc3_label,
            if (data.topIncomeLabel != null) "بیشترین واریز • ${data.topIncomeLabel}" else "بیشترین واریز",
            palette.textSecondary
        )
        v.text(R.id.tv_rc3_value, money(data.topIncomeAmount), palette.income)

        v.text(
            R.id.tv_rc4_label,
            "پرخرج‌ترین دسته ماه • ${data.topCategoryName ?: "—"}",
            palette.textSecondary
        )
        v.text(R.id.tv_rc4_value, money(data.topCategoryAmount), palette.textPrimary)

        v.setOnClickPendingIntent(R.id.widget_root, openAppIntent(context, "reports", 109))
        return v
    }

    // ------------------------------------------------------------ 8. cashflow

    private fun buildCashflow(
        context: Context,
        palette: WidgetTheme.Palette,
        data: CashflowWidgetData
    ): RemoteViews {
        val v = RemoteViews(context.packageName, R.layout.widget_cashflow)
        v.applyBackground(palette)
        v.text(R.id.tv_title, "تراز دخل و خرج", palette.textPrimary)
        v.text(R.id.tv_month, data.monthLabel, palette.textSecondary)
        v.text(R.id.tv_income_label, "درآمد ماه", palette.textSecondary)
        v.text(R.id.tv_income, Persian.moneyT(data.income), palette.income)
        v.text(R.id.tv_expense_label, "خرج ماه", palette.textSecondary)
        v.text(R.id.tv_expense, Persian.moneyT(data.expense), palette.expense)
        v.text(R.id.tv_net_label, "تراز خالص ماه", palette.textSecondary)
        val signed = (if (data.net >= 0) "+" else "−") + Persian.moneyT(kotlin.math.abs(data.net))
        v.text(
            R.id.tv_net,
            signed,
            when {
                data.net > 0 -> palette.income
                data.net < 0 -> palette.expense
                else -> palette.textPrimary
            }
        )
        v.text(R.id.tv_savings_label, "نرخ پس‌انداز", palette.textSecondary)
        v.text(R.id.tv_savings, WidgetDataCalculator.formatSavingsRate(data.savingsRatePercent), palette.warning)
        v.setOnClickPendingIntent(R.id.widget_root, openAppIntent(context, "reports", 110))
        return v
    }
}
