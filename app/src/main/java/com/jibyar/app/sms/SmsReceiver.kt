package com.jibyar.app.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import android.util.Log
import com.jibyar.app.core.Persian
import com.jibyar.app.core.SmartCategoryMatcher
import com.jibyar.app.data.AppDatabase
import com.jibyar.app.work.BudgetNotifier
import com.jibyar.app.widgets.WidgetUpdater
import com.jibyar.app.work.Notifications
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * شنونده‌ی لحظه‌ای پیامک: با رسیدن پیامک بانکی، بلوک‌های فعال را بررسی می‌کند،
 * تراکنش را در دیتابیس ذخیره می‌کند و اعلان تعاملی با دسترسی مستقیم به دسته‌بندی می‌فرستد.
 *
 * نسخه‌ی 1.4.0: اگر قانون حدس دسته‌بندی منطبق باشد، دسته‌ی پیشنهادی در متن اعلان
 * می‌آید و بعد از ثبت، هشدار بودجه (در صورت عبور از مرز) بررسی می‌شود.
 */
class SmsReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return

        val messages = try {
            Telephony.Sms.Intents.getMessagesFromIntent(intent)
        } catch (e: Exception) {
            null
        } ?: return
        if (messages.isEmpty()) return

        val address = messages.firstOrNull()?.originatingAddress ?: ""
        val body = messages.joinToString("") { it.messageBody ?: "" }
        val timestamp = messages.firstOrNull()?.timestampMillis ?: System.currentTimeMillis()
        if (body.isBlank()) return

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                // کانال اعلان روی اندروید ۸+ باید قبل از notify ساخته شده باشد (اهمیت HIGH)
                Notifications.createChannels(appContext)
                val dao = AppDatabase.getInstance(appContext).dao()
                val result = SmsProcessor.process(dao, address, body, timestamp)
                if (result != null) {
                    if (result.block.autoAskCategory) {
                        val kind = if (result.isWithdrawal) "برداشت" else "واریز"
                        val title = "تراکنش جدید پیدا شد! (${result.block.name})"
                        val balancePart = result.balanceToman?.let { " • مانده: ${Persian.moneyT(it)}" } ?: ""
                        val suggestion = try {
                            val rules = dao.getAllCategoryRulesOnce()
                            val categories = dao.getAllCategoriesOnce()
                            SmartCategoryMatcher.suggest(
                                text = SmartCategoryMatcher.matchText("", body, result.block.name),
                                rules = rules,
                                categories = categories
                            )
                        } catch (e: Exception) {
                            null
                        }
                        val suggestionPart = suggestion?.let { " • پیشنهاد: ${it.name}" } ?: ""
                        val text = "$kind ${Persian.moneyT(result.amountToman)}$balancePart$suggestionPart — بیا بگو برای چی بوده"
                        Notifications.notifyNewSms(appContext, result.txId, title, text)
                    }
                    // بررسی هشدار بودجه بعد از ثبت تراکنش جدید
                    BudgetNotifier.check(appContext)
                }
                // ویجت‌های صفحه‌ی خانه پس از هر پیامک تازه به‌روز شوند
                WidgetUpdater.refreshAll(appContext)
            } catch (e: Exception) {
                Log.w("JibYar", "SMS processing failed", e)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
