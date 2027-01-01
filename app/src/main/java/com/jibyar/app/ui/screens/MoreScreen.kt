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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jibyar.app.core.AssetMath
import com.jibyar.app.core.Persian
import com.jibyar.app.ui.MainViewModel
import com.jibyar.app.ui.components.CircleIcon
import com.jibyar.app.ui.components.JibCard
import com.jibyar.app.ui.components.JibHeader
import com.jibyar.app.ui.components.JibText as Text
import com.jibyar.app.ui.icons.PhosphorIcon
import com.jibyar.app.ui.theme.JibColors

private data class MoreItem(val title: String, val icon: String, val route: String)

/**
 * ۱۲ آیتم در ۳ ردیف ۴تایی — شبکه‌ی متقارن با آیکون‌های Phosphor Duotone.
 * نسخه‌ی 1.6.0: کلید تغییر تم به گوشه‌ی بالای هدر منتقل شد و کارت جمع‌وجور «دارایی‌ها»
 * بالای شبکه اضافه شد (هیچ‌کدام از ۱۲ آیتم قبلی حذف نشده‌اند).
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
    vm: MainViewModel,
    onNavigate: (String) -> Unit,
    isLight: Boolean = false,
    onToggleTheme: () -> Unit = {}
) {
    val assets by vm.assets.collectAsStateWithLifecycle()
    val cachedRates by vm.cachedRates.collectAsStateWithLifecycle()
    val rateMap = remember(cachedRates) { cachedRates.associateBy { it.code.uppercase() } }
    val totalAssets = remember(assets, rateMap) { AssetMath.totalValue(assets, rateMap) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        JibHeader(
            title = "بیشتر",
            trailing = { ThemeToggleButton(isLight = isLight, onToggle = onToggleTheme) }
        )

        Spacer(Modifier.height(12.dp))

        // ---------- کارت خلاصه‌ی دارایی‌ها (بالای شبکه‌ی متقارن ۳×۴) ----------
        JibCard(
            modifier = Modifier.fillMaxWidth(),
            onClick = { onNavigate("assets") },
            contentPadding = 14.dp
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircleIcon(icon = "coins", size = 42.dp, iconSize = 20)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "دارایی‌ها",
                        color = JibColors.TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (assets.isEmpty()) "سبد ارز، طلا، سکه و کریپتو با نرخ لحظه‌ای"
                        else "جمع سبد: ${Persian.moneyT(totalAssets)}",
                        color = JibColors.TextSecondary,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text("‹", color = JibColors.TextSecondary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
        }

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

/** دکمه‌ی دایره‌ای خورشید/ماه در گوشه‌ی بالای هدر «بیشتر» — هم‌سبک دکمه‌ی جستجوی خانه */
@Composable
private fun ThemeToggleButton(isLight: Boolean, onToggle: () -> Unit) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(JibColors.Surface)
            .border(1.dp, JibColors.Hairline, CircleShape)
            .clickable(onClick = onToggle)
            .semantics {
                contentDescription = if (isLight) "تغییر به حالت تیره" else "تغییر به حالت روشن"
            },
        contentAlignment = Alignment.Center
    ) {
        // در حالت تیره خورشید (رفتن به روشن) و در حالت روشن ماه (رفتن به تیره) نمایش داده می‌شود
        PhosphorIcon(
            icon = if (isLight) "moon" else "sun",
            size = 20.dp,
            tint = if (isLight) JibColors.AccentSoft else JibColors.Warning
        )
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
