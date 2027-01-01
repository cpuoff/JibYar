package com.jibyar.app.work

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.jibyar.app.MainActivity
import com.jibyar.app.R

/** کانال‌ها و اعلان‌های برنامه (اعلان تراکنش پیامکی + یادآوری سررسید) */
object Notifications {

    const val CHANNEL_SMS = "jibyar_sms"
    const val CHANNEL_REMINDER = "jibyar_reminder"
    const val CHANNEL_BUDGET = "jibyar_budget"
    const val EXTRA_TX_ID = "open_tx_id"

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val sms = NotificationChannel(
                CHANNEL_SMS,
                "JibYar — تراکنش‌های پیامکی",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "JibYar: اعلان تراکنش‌های خودکار شناسایی‌شده از پیامک بانک‌ها"
                enableVibration(true)
                enableLights(true)
            }
            val reminder = NotificationChannel(
                CHANNEL_REMINDER,
                "JibYar — یادآوری سررسیدها",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "JibYar: یادآوری قسط‌ها و قبض‌های نزدیک به سررسید"
            }
            val budget = NotificationChannel(
                CHANNEL_BUDGET,
                "JibYar — هشدار بودجه",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "JibYar: هشدار وقتی هزینه‌ها به سقف هشدار یا تمام بودجه برسند"
            }
            nm.createNotificationChannel(sms)
            nm.createNotificationChannel(reminder)
            nm.createNotificationChannel(budget)
        }
    }

    fun canPostNotifications(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= 33) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return false
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun notifyNewSms(context: Context, txId: Long, title: String, text: String) {
        if (!canPostNotifications(context)) return
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_TX_ID, txId)
        }
        val pending = PendingIntent.getActivity(
            context,
            1000 + txId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_SMS)
            .setSmallIcon(R.drawable.ic_pocket)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_EVENT)
            .setAutoCancel(true)
            .setContentIntent(pending)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(2000 + txId.toInt(), notification)
        } catch (e: SecurityException) {
            // اجازه‌ی اعلان داده نشده است
        }
    }

    fun notifyBudget(context: Context, key: Int, title: String, text: String) {
        if (!canPostNotifications(context)) return
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pending = PendingIntent.getActivity(
            context,
            4000 + key,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_BUDGET)
            .setSmallIcon(R.drawable.ic_pocket)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pending)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(4000 + key, notification)
        } catch (e: SecurityException) {
            // اجازه‌ی اعلان داده نشده است
        }
    }

    fun notifyReminder(context: Context, key: Int, title: String, text: String) {
        if (!canPostNotifications(context)) return
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pending = PendingIntent.getActivity(
            context,
            3000 + key,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_REMINDER)
            .setSmallIcon(R.drawable.ic_pocket)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pending)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(3000 + key, notification)
        } catch (e: SecurityException) {
            // اجازه‌ی اعلان داده نشده است
        }
    }
}
