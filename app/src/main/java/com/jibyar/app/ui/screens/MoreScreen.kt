package com.jibyar.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jibyar.app.ui.components.CircleIcon
import com.jibyar.app.ui.components.JibCard
import com.jibyar.app.ui.components.JibHeader
import com.jibyar.app.ui.components.JibText as Text
import com.jibyar.app.ui.icons.PhosphorIcon
import com.jibyar.app.ui.theme.JibColors

private data class MoreItem(val title: String, val icon: String, val route: String)

/**
 * ۱۲ آیتم در ۳ ردیف ۴تایی — شبکه‌ی متقارن با آیکون‌های Phosphor Duotone.
 * نسخه‌ی 1.5.0: «راهنما» و «سررسیدها» حذف شدند و «قسط‌ها» و «قبض‌ها» جدا شدند.
 */
private val moreItems = listOf(
    MoreItem("بلوک‌های پیامک", "envelope", "sms_blocks"),
    MoreItem("پیامک‌های شناسایی‌شده", "envelope_open", "sms_all"),
    MoreItem("قسط‌ها", "calendar", "installments"),
    MoreItem("قبض‌ها", "receipt", "bills"),
    MoreItem("بودجه‌بندی", "target", "budgets"),
    MoreItem("طلب و بدهی", "handshake", "debts"),
    MoreItem("چک و یادداشت", "seal_check", "checks?tab=0"),
    MoreItem("جستجو", "magnifying_glass", "search"),
    MoreItem("قوانین خودکار", "magic_wand", "rules"),
    MoreItem("نمودارها و آمار", "chart_bar", "charts"),
    MoreItem("پشتیبان و خروجی اکسل", "floppy_disk", "backup"),
    MoreItem("قفل", "lock", "lock")
)

@Composable
fun MoreScreen(
    onNavigate: (String) -> Unit,
    isLight: Boolean = false,
    onToggleTheme: () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        JibHeader(title = "بیشتر")

        Spacer(Modifier.height(12.dp))

        // ---------- کلید دارک مود / لایت مود ----------
        ThemeToggleCard(isLight = isLight, onToggle = onToggleTheme)

        Spacer(Modifier.height(22.dp))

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
private fun ThemeToggleCard(isLight: Boolean, onToggle: () -> Unit) {
    JibCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onToggle,
        contentPadding = 14.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(JibColors.SurfaceHi)
                    .border(1.dp, JibColors.Hairline, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                PhosphorIcon(
                    icon = if (isLight) "lightbulb" else "star",
                    size = 20.dp,
                    tint = if (isLight) JibColors.Warning else JibColors.AccentSoft
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = if (isLight) "حالت روشن" else "دارک مود",
                    color = JibColors.TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (isLight) "پس‌زمینه‌ی سفید و متن تیره • برای برگشت به دارک مود ضربه بزن"
                    else "پالت تیره‌ی JibYar • برای رفتن به حالت روشن ضربه بزن",
                    color = JibColors.TextSecondary,
                    fontSize = 10.sp,
                    lineHeight = 15.sp
                )
            }
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .width(50.dp)
                    .height(28.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (isLight) JibColors.Accent else JibColors.SurfaceHi)
                    .border(1.dp, if (isLight) JibColors.Accent else JibColors.Hairline, RoundedCornerShape(50))
                    .padding(3.dp),
                contentAlignment = if (isLight) Alignment.CenterEnd else Alignment.CenterStart
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(if (isLight) Color.White else JibColors.AccentSoft)
                )
            }
        }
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
