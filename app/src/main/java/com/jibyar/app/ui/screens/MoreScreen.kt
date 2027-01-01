package com.jibyar.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jibyar.app.ui.components.CircleIcon
import com.jibyar.app.ui.components.JibHeader
import com.jibyar.app.ui.components.JibText as Text
import com.jibyar.app.ui.theme.JibColors

private data class MoreItem(val title: String, val icon: String, val route: String)

/** ۱۲ آیتم در ۳ ردیف ۴تایی — شبکه‌ی متقارن با آیکون‌های Phosphor Duotone */
private val moreItems = listOf(
    MoreItem("بلوک‌های پیامک", "envelope", "sms_blocks"),
    MoreItem("پیامک‌های شناسایی‌شده", "envelope_open", "sms_all"),
    MoreItem("سررسیدها", "calendar", "installments"),
    MoreItem("بودجه‌بندی", "target", "budgets"),
    MoreItem("طلب و بدهی", "handshake", "debts"),
    MoreItem("چک و یادداشت", "seal_check", "checks"),
    MoreItem("جستجو", "magnifying_glass", "search"),
    MoreItem("قوانین خودکار", "magic_wand", "rules"),
    MoreItem("نمودارها و آمار", "chart_bar", "charts"),
    MoreItem("پشتیبان و خروجی اکسل", "floppy_disk", "backup"),
    MoreItem("قفل", "lock", "lock"),
    MoreItem("راهنما", "question", "guide")
)

@Composable
fun MoreScreen(onNavigate: (String) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        JibHeader(title = "بیشتر")

        Spacer(Modifier.height(14.dp))

        Text(
            text = "بیشتر",
            color = JibColors.TextPrimary,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(18.dp))

        Column(verticalArrangement = Arrangement.spacedBy(22.dp)) {
            moreItems.chunked(4).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    rowItems.forEach { item ->
                        MoreCell(
                            title = item.title,
                            icon = item.icon,
                            onClick = { onNavigate(item.route) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    repeat(4 - rowItems.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        Spacer(Modifier.height(40.dp))
    }
}

@Composable
private fun MoreCell(title: String, icon: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        CircleIcon(icon = icon, size = 68.dp, iconSize = 27, onClick = onClick)
        Spacer(Modifier.height(8.dp))
        Text(text = title, color = JibColors.TextSecondary, fontSize = 11.sp, maxLines = 2, textAlign = TextAlign.Center)
    }
}
