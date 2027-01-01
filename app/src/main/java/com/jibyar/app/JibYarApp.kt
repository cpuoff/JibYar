package com.jibyar.app

import android.app.Application
import android.util.Log
import com.jibyar.app.data.Seed
import com.jibyar.app.work.Notifications
import com.jibyar.app.widgets.WidgetUpdater
import com.jibyar.app.work.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class JibYarApp : Application() {

    override fun onCreate() {
        super.onCreate()
        Notifications.createChannels(this)
        ReminderScheduler.ensureScheduled(this)
        WidgetUpdater.refreshAll(this)
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                Seed.ensureSeeded(this@JibYarApp)
            } catch (e: Exception) {
                Log.w("JibYar", "seeding failed", e)
            }
        }
    }
}
