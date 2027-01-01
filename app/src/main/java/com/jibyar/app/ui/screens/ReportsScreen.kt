package com.jibyar.app.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jibyar.app.data.TransactionEntity
import com.jibyar.app.ui.MainViewModel
import com.jibyar.app.ui.components.JibHeader

/**
 * صفحه‌ی «گزارش» نسخه‌ی 1.6.0 — یکپارچه با «نمودارها و آمار»:
 * سوییچر «گزارش ماه | نمودارها و آمار» حذف شد و صفحه مستقیم روی نمودارها باز می‌شود؛
 * هزینه‌ی بازه به تفکیک دسته و ریز ثبت‌ها + جستجو در همان بازه پایین همان صفحه آمده‌اند.
 */
@Composable
fun ReportsScreen(
    vm: MainViewModel,
    onOpenTx: (TransactionEntity) -> Unit
) {
    val filter = rememberAnalyticsFilterState()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        JibHeader()
        Spacer(Modifier.height(8.dp))
        AnalyticsContent(
            vm = vm,
            filter = filter,
            showDetails = true,
            onOpenTx = onOpenTx
        )
        Spacer(Modifier.height(24.dp))
    }
}
