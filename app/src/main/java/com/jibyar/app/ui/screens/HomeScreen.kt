package com.jibyar.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import com.jibyar.app.ui.components.JibText as Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jibyar.app.core.BalanceLogic
import com.jibyar.app.core.JalaliDate
import com.jibyar.app.core.Persian
import com.jibyar.app.core.ReminderBoard
import com.jibyar.app.core.ReminderEntry
import com.jibyar.app.data.TransactionEntity
import com.jibyar.app.data.TxType
import com.jibyar.app.ui.MainViewModel
import com.jibyar.app.ui.components.CircleIcon
import com.jibyar.app.ui.components.EmptyText
import com.jibyar.app.ui.components.HeroCard
import com.jibyar.app.ui.components.JibCard
import com.jibyar.app.ui.components.JibFonts
import com.jibyar.app.ui.components.JibHeader
import com.jibyar.app.ui.components.SectionTitle
import com.jibyar.app.ui.components.TransactionRow
import com.jibyar.app.ui.components.jibStyledText
import com.jibyar.app.ui.icons.PhosphorIcon
import com.jibyar.app.ui.theme.JibColors

@Composable
fun HomeScreen(
    vm: MainViewModel,
    onOpenTx: (TransactionEntity) -> Unit,
    onGoSmsAll: () -> Unit = {},
    onGoSearch: () -> Unit = {},
    onGoCharts: () -> Unit = {},
    onGoReminder: (String) -> Unit = {}
) {
    val transactions by vm.transactions.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val blocks by vm.blocks.collectAsStateWithLifecycle()
    val installments by vm.installments.collectAsStateWithLifecycle()
    val debts by vm.debts.collectAsStateWithLifecycle()
    val checks by vm.checks.collectAsStateWithLifecycle()
    val financialNotes by vm.financialNotes.collectAsStateWithLifecycle()

    val today = remember { JalaliDate.today() }
    val ym = today.monthKey()
    val monthStats = remember(transactions, ym) {
        var income = 0L
        var expense = 0L
        for (tx in transactions) {
            if (tx.dateJalali.startsWith(ym)) {
                when (tx.type) {
                    TxType.INCOME -> income += tx.amount
                    TxType.EXPENSE -> expense += tx.amount
                }
            }
        }
        income to expense
    }
    val income = monthStats.first
    val expense = monthStats.second
    val pending = remember(transactions) { transactions.filter { it.needsCategorization } }
    val totalAccountBalance = remember(blocks, transactions) { BalanceLogic.totalBalance(blocks, transactions) }
    val categoryMap = remember(categories) { categories.associateBy { it.id } }

    // بخش داینامیک «یادآوری»: فقط انواعی که کاربر مورد فعال دارد
    val reminders = remember(financialNotes, installments, debts, checks) {
        ReminderBoard.build(financialNotes, installments, debts, checks)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        JibHeader(
            trailing = {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(JibColors.Surface)
                        .border(1.dp, JibColors.Hairline, CircleShape)
                        .clickable { onGoSearch() },
                    contentAlignment = Alignment.Center
                ) {
                    PhosphorIcon(icon = "magnifying_glass", size = 19.dp, tint = JibColors.TextPrimary)
                }
            }
        )

        Spacer(Modifier.height(6.dp))

        // ---------- کارت اصلی: جمع مانده‌ی حساب‌ها (دستی یا از پیامک) ----------
        // ضربه روی کارت اصلی → گزارش نمودارها؛ متن‌های داخل کارت در لایت مود هم روشن می‌مانند.
        HeroCard(Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onGoCharts() }
                    .padding(vertical = 2.dp)
            ) {
                Text(
                    text = "جمع مانده‌ی حساب‌ها",
                    color = JibColors.HeroText.copy(alpha = 0.85f),
                    fontSize = 14.sp
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom
                ) {
                    AutoSizeNumber(
                        text = Persian.money(totalAccountBalance ?: 0L),
                        color = JibColors.HeroText,
                        maxFontSize = 34f,
                        minFontSize = 16f,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.weight(1f, fill = false),
                        textAlign = TextAlign.Start
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "تومان",
                        color = JibColors.HeroTextDim,
                        fontSize = 15.sp,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MiniStat("درآمد", income, JibColors.Income, Modifier.weight(1f))
                    MiniStat("هزینه", expense, JibColors.Expense, Modifier.weight(1f))
                }
            }
        }

        // ---------- بنر پیامک‌های دسته‌بندی‌نشده ----------
        AnimatedVisibility(
            visible = pending.isNotEmpty(),
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Column {
                Spacer(Modifier.height(12.dp))
                JibCard(
                    modifier = Modifier.fillMaxWidth(),
                    color = JibColors.Hero,
                    borderColor = JibColors.HeroBorder,
                    onClick = { onGoSmsAll() }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.10f))
                                .border(1.dp, JibColors.HeroBorder, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            PhosphorIcon(icon = "envelope_simple", size = 22.dp, tint = Color(0xFFF5DCE4))
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "${pending.size} تراکنش از پیامک منتظر دسته‌بندی است",
                                color = JibColors.HeroText,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "برای دیدن همه‌ی پیامک‌های شناسایی‌شده ضربه بزن",
                                color = JibColors.HeroTextDim,
                                fontSize = 11.sp
                            )
                        }
                        Text("‹", color = JibColors.HeroText, fontSize = 22.sp)
                    }
                }
            }
        }

        Spacer(Modifier.height(18.dp))

        // ---------- یادآوری (داینامیک: فقط انواع دارای مورد فعال) ----------
        SectionTitle(text = "یادآوری")
        Spacer(Modifier.height(10.dp))
        if (reminders.isEmpty()) {
            EmptyText("چیزی نداری فعلاً")
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                reminders.chunked(2).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowItems.forEach { entry ->
                            ReminderCard(
                                entry = entry,
                                onClick = { onGoReminder(entry.type.route) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        Spacer(Modifier.height(20.dp))

        // ---------- آخرین ثبت‌ها ----------
        SectionTitle(
            text = "آخرین ثبت‌ها",
            trailing = {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(JibColors.Surface)
                        .border(1.dp, JibColors.Hairline, RoundedCornerShape(50))
                        .clickable { onGoSmsAll() }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("بیشتر", color = JibColors.AccentSoft, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(2.dp))
                    Text("‹", color = JibColors.AccentSoft, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }
        )
        Spacer(Modifier.height(10.dp))
        if (transactions.isEmpty()) {
            EmptyText("هنوز چیزی ثبت نشده.")
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                transactions.take(8).forEach { tx ->
                    TransactionRow(
                        tx = tx,
                        category = tx.categoryId?.let { categoryMap[it] },
                        onClick = { onOpenTx(tx) }
                    )
                }
            }
        }
        Spacer(Modifier.height(20.dp))
    }
}

/** یک باکس کوچک از بخش «یادآوری»: آیکون + نوع + تعداد موارد فعال */
@Composable
private fun ReminderCard(entry: ReminderEntry, onClick: () -> Unit, modifier: Modifier = Modifier) {
    JibCard(modifier = modifier, onClick = onClick, contentPadding = 12.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircleIcon(icon = entry.type.icon, size = 36.dp, iconSize = 17)
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = entry.type.label,
                    color = JibColors.TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${entry.count} مورد",
                    color = JibColors.TextSecondary,
                    fontSize = 10.sp,
                    maxLines = 1
                )
            }
            Text("‹", color = JibColors.TextSecondary, fontSize = 18.sp)
        }
    }
}

@Composable
private fun MiniStat(label: String, amount: Long, dotColor: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.07f))
            .padding(vertical = 10.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Spacer(Modifier.width(4.dp))
            Text(label, color = JibColors.HeroText.copy(alpha = 0.85f), fontSize = 11.sp, maxLines = 1)
        }
        Spacer(Modifier.height(4.dp))
        AutoSizeNumber(
            text = Persian.money(amount),
            color = dotColor,
            maxFontSize = 12f,
            minFontSize = 7f,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/**
 * عدد را طوری نشان می‌دهد که هرگز از عرض در دسترس بیرون نزند؛
 * اگر با اندازه‌ی اولیه جا نشود، اندازه‌ی قلم را کم می‌کند (maxLines = 1).
 */
@Composable
private fun AutoSizeNumber(
    text: String,
    color: Color,
    maxFontSize: Float,
    minFontSize: Float,
    fontWeight: FontWeight,
    modifier: Modifier = Modifier,
    textAlign: TextAlign = TextAlign.Center
) {
    BoxWithConstraints(modifier = modifier, contentAlignment = Alignment.Center) {
        val density = LocalDensity.current
        val measurer = rememberTextMeasurer()
        val maxWidthPx = constraints.maxWidth
        val fontSize = remember(text, maxWidthPx, maxFontSize, minFontSize, fontWeight, density) {
            if (!constraints.hasBoundedWidth) {
                maxFontSize
            } else {
                val styled = jibStyledText(text)
                var size = maxFontSize
                while (size > minFontSize) {
                    val measured = measurer.measure(
                        text = styled,
                        style = TextStyle(
                            fontWeight = fontWeight,
                            fontSize = size.sp,
                            fontFamily = JibFonts.Default,
                            fontFeatureSettings = "tnum"
                        ),
                        maxLines = 1,
                        softWrap = false,
                        density = density
                    )
                    if (measured.size.width <= maxWidthPx) break
                    size -= 0.5f
                }
                size
            }
        }
        Text(
            text = text,
            color = color,
            fontSize = fontSize.sp,
            fontWeight = fontWeight,
            maxLines = 1,
            softWrap = false,
            textAlign = textAlign
        )
    }
}
