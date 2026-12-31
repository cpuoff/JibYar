package com.jibyar.app.work

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.concurrent.TimeUnit

/** زمان‌بندی یادآوری سررسیدها: WorkManager دوره‌ای + آلارم روزانه‌ی ۹ صبح (دقیق در صورت اجازه) */
object ReminderScheduler {

    private const val WORK_NAME = "jibyar_reminder_worker"
    private const val ALARM_REQUEST_CODE = 4242

    fun ensureScheduled(context: Context) {
        try {
            schedulePeriodic(context)
        } catch (e: Exception) {
            // نادیده گرفتن خطای WorkManager
        }
        scheduleNextAlarm(context)
    }

    fun schedulePeriodic(context: Context) {
        val request = PeriodicWorkRequestBuilder<ReminderWorker>(6, TimeUnit.HOURS)
            .setInitialDelay(2, TimeUnit.MINUTES)
            .build()
        WorkManager.getInstance(context.applicationContext)
            .enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, request)
    }

    /** فردا/امروز ساعت ۹ صبح به وقت محلی */
    fun nextReminderTimeMillis(): Long {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 9)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        if (cal.timeInMillis <= System.currentTimeMillis()) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return cal.timeInMillis
    }

    fun scheduleNextAlarm(context: Context) {
        val appContext = context.applicationContext
        try {
            val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(appContext, ReminderAlarmReceiver::class.java)
            val pending = PendingIntent.getBroadcast(
                appContext,
                ALARM_REQUEST_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val triggerAt = nextReminderTimeMillis()
            val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
            }
        } catch (e: SecurityException) {
            try {
                val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager
                val intent = Intent(appContext, ReminderAlarmReceiver::class.java)
                val pending = PendingIntent.getBroadcast(
                    appContext,
                    ALARM_REQUEST_CODE,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                alarmManager.set(AlarmManager.RTC_WAKEUP, nextReminderTimeMillis(), pending)
            } catch (ignored: Exception) {
            }
        } catch (e: Exception) {
            // زمان‌بندی آلارم ممکن نشد؛ WorkManager دوره‌ای همچنان کار می‌کند
        }
    }
}

/** با فرا رسیدن ساعت یادآوری: بررسی سررسیدها + زمان‌بندی آلارم فردا */
class ReminderAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val appContext = context.applicationContext
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                ReminderChecker.run(appContext)
            } catch (e: Exception) {
                // نادیده گرفتن
            } finally {
                ReminderScheduler.scheduleNextAlarm(appContext)
                pending.finish()
            }
        }
    }
}

/** بعد از روشن‌شدن گوشی یا به‌روزرسانی برنامه، زمان‌بندی‌ها دوباره برقرار می‌شوند */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            ReminderScheduler.ensureScheduled(context.applicationContext)
        }
    }
}
