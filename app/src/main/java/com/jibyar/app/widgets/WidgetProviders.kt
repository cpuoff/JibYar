package com.jibyar.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.util.Log
import com.jibyar.app.core.MarketRateClient
import com.jibyar.app.core.MarketRateParser
import com.jibyar.app.data.AppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * هشت AppWidgetProvider نیتیو اندروید (نسخه‌ی 1.7.0).
 * هر کدام فقط ویجت‌های نصب‌شده‌ی خودش را روی پس‌زمینه با goAsync به‌روز می‌کند.
 */

private fun updateProviderWidgets(context: Context, provider: AppWidgetProvider, kind: WidgetUpdater.Kind) {
    val pending = try {
        provider.goAsync()
    } catch (e: Exception) {
        null
    }
    WidgetUpdater.launchUpdate(context.applicationContext, pending, listOf(kind))
}

// ---------------------------------------------------------------- ۱. مانده‌ی حساب و ماه

class BalanceWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        updateProviderWidgets(context, this, WidgetUpdater.Kind.BALANCE)
    }
}

// ---------------------------------------------------------------- ۲. یادآوری‌ها

class RemindersWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        updateProviderWidgets(context, this, WidgetUpdater.Kind.REMINDERS)
    }
}

// ---------------------------------------------------------------- ۳. نمودار خرج و واریز

class ChartWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        updateProviderWidgets(context, this, WidgetUpdater.Kind.CHART)
    }
}

// ---------------------------------------------------------------- ۴. دارایی‌ها

class AssetsWidgetProvider : AppWidgetProvider() {

    companion object {
        const val ACTION_REFRESH_RATES = "com.jibyar.app.widgets.ACTION_REFRESH_RATES"
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        updateProviderWidgets(context, this, WidgetUpdater.Kind.ASSETS)
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_REFRESH_RATES) {
            val pending = try {
                goAsync()
            } catch (e: Exception) {
                null
            }
            WidgetUpdater.launchUpdate(
                context = context.applicationContext,
                pendingResult = pending,
                kinds = listOf(WidgetUpdater.Kind.ASSETS),
                beforeUpdate = { refreshRates(context.applicationContext) }
            )
            return
        }
        super.onReceive(context, intent)
    }

    /** دریافت نرخ‌های تازه و ذخیره در کش؛ در خطای شبکه، کش قبلی دست‌نخورده می‌ماند. */
    private suspend fun refreshRates(app: Context) {
        withContext(Dispatchers.IO) {
            try {
                val dao = AppDatabase.getInstance(app).dao()
                val fetched = MarketRateClient().fetchBlocking()
                val existing = dao.getCachedRatesOnce()
                val merged = MarketRateParser.mergeRates(existing, fetched, keepManual = false)
                dao.insertCachedRates(merged)
            } catch (e: Exception) {
                Log.w("JibYarWidgets", "assets widget rate refresh failed", e)
            }
        }
    }
}

// ---------------------------------------------------------------- ۵. طلب و بدهی

class DebtsWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        updateProviderWidgets(context, this, WidgetUpdater.Kind.DEBTS)
    }
}

// ---------------------------------------------------------------- ۶. آخرین تراکنش‌ها

class RecentTxWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        updateProviderWidgets(context, this, WidgetUpdater.Kind.RECENT)
    }
}

// ---------------------------------------------------------------- ۷. رکوردها

class RecordsWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        updateProviderWidgets(context, this, WidgetUpdater.Kind.RECORDS)
    }
}

// ---------------------------------------------------------------- ۸. تراز دخل و خرج

class CashflowWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        updateProviderWidgets(context, this, WidgetUpdater.Kind.CASHFLOW)
    }
}
