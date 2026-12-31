package com.jibyar.app.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import android.util.Log
import com.jibyar.app.core.Persian
import com.jibyar.app.data.AppDatabase
import com.jibyar.app.work.Notifications
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * شنونده‌ی لحظه‌ای پیامک: با رسیدن پیامک بانکی، بلوک‌های فعال را بررسی می‌کند،
 * تراکنش را در دیتابیس ذخیره می‌کند و اعلان تعاملی با دسترسی مستقیم به دسته‌بندی می‌فرستد.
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
                if (result != null && result.block.autoAskCategory) {
                    val kind = if (result.isWithdrawal) "برداشت" else "واریز"
                    val title = "تراکنش جدید پیدا شد! (${result.block.name})"
                    val balancePart = result.balanceToman?.let { " • مانده: ${Persian.moneyT(it)}" } ?: ""
                    val text = "$kind ${Persian.moneyT(result.amountToman)}$balancePart — بیا بگو برای چی بوده"
                    Notifications.notifyNewSms(appContext, result.txId, title, text)
                }
            } catch (e: Exception) {
                Log.w("JibYar", "SMS processing failed", e)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
