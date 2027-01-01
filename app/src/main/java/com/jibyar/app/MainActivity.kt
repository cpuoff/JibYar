package com.jibyar.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.mutableStateOf
import com.jibyar.app.data.Prefs
import com.jibyar.app.ui.AppRoot
import com.jibyar.app.ui.theme.JibThemeState
import com.jibyar.app.ui.theme.JibYarTheme
import com.jibyar.app.ui.theme.ThemeMode
import com.jibyar.app.work.Notifications

class MainActivity : ComponentActivity() {

    private val openTxId = mutableStateOf(-1L)
    private val themeMode = mutableStateOf(ThemeMode.DARK)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleIntent(intent)
        val prefs = Prefs(this)
        val saved = prefs.themeMode()
        themeMode.value = saved
        JibThemeState.mode = saved
        setContent {
            JibYarTheme {
                AppRoot(
                    initialTxId = openTxId.value,
                    onInitialTxHandled = { openTxId.value = -1L },
                    themeMode = themeMode.value,
                    onToggleTheme = {
                        val next = if (themeMode.value == ThemeMode.DARK) ThemeMode.LIGHT else ThemeMode.DARK
                        themeMode.value = next
                        JibThemeState.mode = next
                        prefs.setThemeMode(next)
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        val id = intent?.getLongExtra(Notifications.EXTRA_TX_ID, -1L) ?: -1L
        if (id > 0L) {
            openTxId.value = id
            intent?.removeExtra(Notifications.EXTRA_TX_ID)
        }
    }
}
