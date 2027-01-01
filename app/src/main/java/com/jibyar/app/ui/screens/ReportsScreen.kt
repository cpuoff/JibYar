package com.jibyar.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.jibyar.app.ui.components.JibText as Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jibyar.app.core.JalaliCalendar
import com.jibyar.app.core.JalaliDate
import com.jibyar.app.core.Persian
import com.jibyar.app.data.TransactionEntity
import com.jibyar.app.data.TxType
import com.jibyar.app.ui.MainViewModel
import com.jibyar.app.ui.components.CircleIcon
import com.jibyar.app.ui.components.EmptyText
import com.jibyar.app.ui.components.JibHeader
import com.jibyar.app.ui.components.JibTextField
import com.jibyar.app.ui.components.PillButton
import com.jibyar.app.ui.components.ProgressBar
import com.jibyar.app.ui.components.SectionTitle
import com.jibyar.app.ui.components.SegmentedTabs
import com.jibyar.app.ui.components.TransactionRow
import com.jibyar.app.ui.theme.JibColors

@Composable
fun ReportsScreen(
    vm: MainViewModel,
    onOpenTx: (TransactionEntity) -> Unit
) {
    val transactions by vm.transactions.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()

    val today = remember { JalaliDate.today() }
    var viewYear by rememberSaveable { mutableStateOf(today.year) }
    var viewMonth by rememberSaveable { mutableStateOf(today.month) }
    var tab by rememberSaveable { mutableStateOf(0) }
    var query by remember { mutableStateOf("") }

    val viewDate = JalaliDate(viewYear, viewMonth, 1)
    val monthKey = viewDate.monthKey()
    val monthTx = remember(transactions, monthKey) { transactions.filter { it.dateJalali.startsWith(monthKey) } }
    val monthExpense = monthTx.filter { it.type == TxType.EXPENSE }.sumOf { it.amount }
    val categoryMap = remember(categories) { categories.associateBy { it.id } }

    val byCategory = remember(monthTx) {
        monthTx.filter { it.type == TxType.EXPENSE }
            .groupBy { it.categoryId ?: 0L }
            .mapValues { entry -> entry.value.sumOf { it.amount } }
            .toList()
            .sortedByDescending { it.second }
    }

    val yearExpenses = remember(transactions, viewYear) {
        (1..12).map { m ->
            val prefix = viewYear.toString().padStart(4, '0') + "-" + m.toString().padStart(2, '0')
            transactions.filter { it.dateJalali.startsWith(prefix) && it.type == TxType.EXPENSE }
                .sumOf { it.amount }
        }
    }

    val filtered = remember(transactions, query, monthKey, categoryMap) {
        val q = query.trim()
        if (q.isEmpty()) {
            monthTx
        } else {
            val qEn = Persian.toEn(q).lowercase()
            transactions.filter { tx ->
                val catName = tx.categoryId?.let { categoryMap[it]?.name } ?: ""
                tx.title?.contains(q, ignoreCase = true) == true ||
                    tx.note.contains(q, ignoreCase = true) ||
                    catName.contains(q, ignoreCase = true) ||
                    Persian.toEn(tx.note).lowercase().contains(qEn) ||
                    tx.amount.toString().contains(qEn) ||
                    Persian.money(tx.amount).contains(qEn) ||
                    (tx.blockName ?: "").contains(q, ignoreCase = true) ||
                    tx.dateJalali.contains(Persian.toEn(q)) ||
                    (tx.source == "sms" && "پیامک".contains(q))
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        JibHeader()

        Spacer(Modifier.height(8.dp))

        SegmentedTabs(
            options = listOf("گزارش ماه", "نمودارها و آمار"),
            selectedIndex = tab,
            onSelect = { tab = it }
        )

        Spacer(Modifier.height(14.dp))

        if (tab == 1) {
            AnalyticsContent(vm = vm)
            Spacer(Modifier.height(24.dp))
            return@Column
        }

        // ---------- انتخاب ماه ----------
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PillButton(
                text = "ماه قبل",
                onClick = {
                    if (viewMonth == 1) {
                        viewMonth = 12
                        viewYear -= 1
                    } else {
                        viewMonth -= 1
                    }
                },
                background = JibColors.Surface,
                contentColor = JibColors.TextPrimary,
                borderColor = JibColors.Hairline,
                height = 42.dp,
                fontSize = 12,
                bold = false,
                modifier = Modifier.width(84.dp)
            )
            Text(
                text = "${JalaliCalendar.monthName(viewMonth)} ${viewYear}",
                color = JibColors.TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
            PillButton(
                text = "ماه بعد",
                onClick = {
                    if (viewMonth == 12) {
                        viewMonth = 1
                        viewYear += 1
                    } else {
                        viewMonth += 1
                    }
                },
                background = JibColors.Surface,
                contentColor = JibColors.TextPrimary,
                borderColor = JibColors.Hairline,
                height = 42.dp,
                fontSize = 12,
                bold = false,
                modifier = Modifier.width(84.dp)
            )
        }

        Spacer(Modifier.height(16.dp))

        Text(
            text = "هزینه‌ی ماه: ${Persian.moneyT(monthExpense)}",
            color = JibColors.TextPrimary,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(10.dp))

        if (byCategory.isEmpty()) {
            EmptyText("این ماه هنوز هزینه‌ای ثبت نشده.")
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                byCategory.forEach { (catId, total) ->
                    val category = categoryMap[catId]
                    val fraction = if (monthExpense > 0) total.toFloat() / monthExpense.toFloat() else 0f
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircleIcon(
                            icon = category?.icon ?: "question",
                            size = 38.dp,
                            iconSize = 17
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = category?.name ?: "بدون دسته",
                                    color = JibColors.TextPrimary,
                                    fontSize = 13.sp
                                )
                                Spacer(Modifier.weight(1f))
                                Text(
                                    text = Persian.moneyT(total),
                                    color = JibColors.TextSecondary,
                                    fontSize = 12.sp
                                )
                            }
                            Spacer(Modifier.height(5.dp))
                            ProgressBar(fraction = fraction, color = JibColors.Accent, height = 6.dp)
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(22.dp))

        // ---------- نمودار ۱۲ ماه ----------
        SectionTitle(text = "خرج ماه‌های $viewYear")
        Spacer(Modifier.height(10.dp))
        MonthlyBarChart(values = yearExpenses, highlightIndex = viewMonth - 1)
        if (yearExpenses.all { it == 0L }) {
            EmptyText("هنوز خرجی در این سال ثبت نشده.")
        }

        Spacer(Modifier.height(22.dp))

        // ---------- ریز ثبت‌ها ----------
        SectionTitle(text = "ریز ثبت‌ها")
        Spacer(Modifier.height(10.dp))
        JibTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = "جستجو در همه‌ی ماه‌ها",
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        if (filtered.isEmpty()) {
            EmptyText("هنوز چیزی ثبت نشده.")
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                filtered.forEach { tx ->
                    TransactionRow(
                        tx = tx,
                        category = tx.categoryId?.let { categoryMap[it] },
                        onClick = { onOpenTx(tx) }
                    )
                }
            }
        }

        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun MonthlyBarChart(values: List<Long>, highlightIndex: Int, modifier: Modifier = Modifier) {
    val maxValue = (values.maxOrNull() ?: 0L).coerceAtLeast(1L)
    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(modifier = Modifier.fillMaxWidth().height(130.dp)) {
            val slot = size.width / 12f
            val barWidth = slot * 0.5f
            val minHeight = 5.dp.toPx()
            for (i in 0 until 12) {
                val value = values.getOrElse(i) { 0L }
                // چیدمان راست‌به‌چپ: ماه ۱ (فروردین) در سمت راست
                val slotIndex = 11 - i
                val fraction = value.toFloat() / maxValue.toFloat()
                val barHeight = if (value == 0L) minHeight else (size.height * fraction).coerceAtLeast(minHeight * 1.6f)
                val left = slotIndex * slot + (slot - barWidth) / 2f
                val top = size.height - barHeight
                val color = when {
                    value == 0L -> JibColors.SurfaceHi
                    i == highlightIndex -> JibColors.Accent
                    else -> JibColors.Ring
                }
                drawRoundRect(
                    color = color,
                    topLeft = Offset(left, top),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth()) {
            for (i in 0 until 12) {
                Text(
                    text = (i + 1).toString(),
                    color = if (i == highlightIndex) JibColors.AccentSoft else JibColors.TextSecondary,
                    fontSize = 10.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
