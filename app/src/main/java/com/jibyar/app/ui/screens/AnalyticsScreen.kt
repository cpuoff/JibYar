package com.jibyar.app.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import com.jibyar.app.ui.components.JibText as Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jibyar.app.core.CategoryBreakdownItem
import com.jibyar.app.core.ChartTooltip
import com.jibyar.app.core.ChartTooltipInfo
import com.jibyar.app.core.ChartTooltipModel
import com.jibyar.app.core.JalaliCalendar
import com.jibyar.app.core.JalaliDate
import com.jibyar.app.core.Persian
import com.jibyar.app.core.ReportsLogic
import com.jibyar.app.data.CategoryEntity
import com.jibyar.app.data.TransactionEntity
import com.jibyar.app.data.TxType
import com.jibyar.app.ui.MainViewModel
import com.jibyar.app.ui.components.CircleIcon
import com.jibyar.app.ui.components.EmptyText
import com.jibyar.app.ui.components.JibCard
import com.jibyar.app.ui.components.JibHeader
import com.jibyar.app.ui.components.PillButton
import com.jibyar.app.ui.components.ProgressBar
import com.jibyar.app.ui.components.SegmentedTabs
import com.jibyar.app.ui.components.SectionTitle
import com.jibyar.app.ui.icons.PhosphorIcon
import com.jibyar.app.ui.theme.JibColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.roundToInt

/** وضعیت انتخاب بازه‌ی گزارش (ماهانه/سالانه، سال و ماه) — بین صفحه‌ها و چرخش ذخیره می‌شود */
class AnalyticsFilterState(yearly: Boolean, year: Int, month: Int) {
    var yearly by mutableStateOf(yearly)
    var year by mutableStateOf(year)
    var month by mutableStateOf(month)
}

@Composable
fun rememberAnalyticsFilterState(): AnalyticsFilterState {
    val today = remember { JalaliDate.today() }
    return rememberSaveable(
        saver = androidx.compose.runtime.saveable.listSaver(
            save = { listOf(it.yearly, it.year, it.month) },
            restore = {
                AnalyticsFilterState(
                    yearly = it[0] as Boolean,
                    year = it[1] as Int,
                    month = it[2] as Int
                )
            }
        )
    ) { AnalyticsFilterState(false, today.year, today.month) }
}

/** صفحه‌ی «گزارش» نسخه‌ی 1.6.1 — یکپارچه با «نمودارها و آمار» و مبتنی بر LazyColumn */
@Composable
fun ReportsScreen(vm: MainViewModel) {
    val filter = rememberAnalyticsFilterState()
    AnalyticsUnifiedScreen(
        vm = vm,
        filter = filter,
        title = null,
        showBack = false,
        onBack = {},
        showDetails = true
    )
}

/** صفحه‌ی مستقل «نمودارها و آمار» (از «بیشتر») — همان محتوای یکپارچه‌ی صفحه‌ی گزارش */
@Composable
fun AnalyticsScreen(vm: MainViewModel, onBack: () -> Unit) {
    val filter = rememberAnalyticsFilterState()
    AnalyticsUnifiedScreen(
        vm = vm,
        filter = filter,
        title = "نمودارها و آمار",
        showBack = true,
        onBack = onBack,
        showDetails = true
    )
}

/**
 * همه‌ی داده‌های محاسبه‌شده‌ی یک بازه (نمودارها، دونات، MoM، رکوردها، تفکیک دسته و ریز ثبت‌ها).
 * این محاسبات در [computeAnalytics] روی Dispatchers.Default انجام می‌شوند تا تغییر تب
 * ماهانه/سالانه هیچ‌وقت Main Thread را فریز نکند.
 */
private data class AnalyticsComputed(
    val yearly: Boolean,
    val year: Int,
    val month: Int,
    val totalExpense: Long = 0L,
    val totalIncome: Long = 0L,
    val totalCount: Int = 0,
    val dailyExpense: List<Long> = emptyList(),
    val dailyIncome: List<Long> = emptyList(),
    val dailyCount: List<Int> = emptyList(),
    val monthlyExpense: List<Long> = emptyList(),
    val monthlyIncome: List<Long> = emptyList(),
    val monthlyCount: List<Int> = emptyList(),
    val prevExpense: Long = 0L,
    val prevIncome: Long = 0L,
    val slices: List<CategorySlice> = emptyList(),
    val statCards: List<StatCardData> = emptyList(),
    val rangeTx: List<TransactionEntity> = emptyList(),
    val breakdown: List<CategoryBreakdownItem> = emptyList(),
    val expenseTotal: Long = 0L,
    val label: String = ""
)

private fun buildSlices(rangeTx: List<TransactionEntity>, categories: List<CategoryEntity>): List<CategorySlice> {
    val catMap = categories.associateBy { it.id }
    val grouped = rangeTx.filter { it.type == TxType.EXPENSE }.groupBy { it.categoryId ?: 0L }
    val total = grouped.values.sumOf { list -> list.sumOf { it.amount } }.coerceAtLeast(1L)
    return grouped.entries
        .map { (catId, list) ->
            val cat = catMap[catId]
            val amount = list.sumOf { it.amount }
            Triple(cat?.name ?: "بدون دسته", cat?.icon ?: "envelope_simple", amount) to (amount.toFloat() / total)
        }
        .sortedByDescending { it.first.third }
        .mapIndexed { index, (info, fraction) ->
            CategorySlice(
                label = info.first,
                icon = info.second,
                total = info.third,
                fraction = fraction,
                color = JibColors.ChartPalette[index % JibColors.ChartPalette.size]
            )
        }
}

private fun computeAnalytics(
    transactions: List<TransactionEntity>,
    categories: List<CategoryEntity>,
    yearly: Boolean,
    year: Int,
    month: Int
): AnalyticsComputed {
    val rangeTx = ReportsLogic.rangeTransactions(transactions, yearly, year, month)
    val breakdown = ReportsLogic.expenseBreakdown(rangeTx, categories)
    val expenseTotal = ReportsLogic.totalExpense(rangeTx)
    val label = ReportsLogic.rangeLabel(yearly, year, month)
    val slices = buildSlices(rangeTx, categories)

    if (yearly) {
        val monthlyExpense = LongArray(12)
        val monthlyIncome = LongArray(12)
        val monthlyCount = IntArray(12)
        for (tx in rangeTx) {
            val m = JalaliDate.fromIso(tx.dateJalali)?.month ?: continue
            if (m !in 1..12) continue
            monthlyCount[m - 1] += 1
            when (tx.type) {
                TxType.EXPENSE -> monthlyExpense[m - 1] += tx.amount
                TxType.INCOME -> monthlyIncome[m - 1] += tx.amount
            }
        }
        val totalExpense = monthlyExpense.sum()
        val totalIncome = monthlyIncome.sum()
        val cards = listOf(
            yearlyCountCard(monthlyCount),
            yearlyExtremeCard("بیشترین خرج", monthlyExpense, JibColors.Expense),
            yearlyExtremeCard("بیشترین واریزی", monthlyIncome, JibColors.Income),
            StatCardData(
                title = "میانگین خرج ماهانه",
                value = if (totalExpense == 0L) "—" else Persian.moneyT(totalExpense / 12),
                subtitle = "در 12 ماه سال",
                accent = JibColors.Warning
            )
        )
        return AnalyticsComputed(
            yearly = true,
            year = year,
            month = month,
            totalExpense = totalExpense,
            totalIncome = totalIncome,
            totalCount = monthlyCount.sum(),
            monthlyExpense = monthlyExpense.toList(),
            monthlyIncome = monthlyIncome.toList(),
            monthlyCount = monthlyCount.toList(),
            slices = slices,
            statCards = cards,
            rangeTx = rangeTx,
            breakdown = breakdown,
            expenseTotal = expenseTotal,
            label = label
        )
    }

    val days = JalaliCalendar.monthLength(year, month)
    val dailyExpense = LongArray(days)
    val dailyIncome = LongArray(days)
    val dailyCount = IntArray(days)
    for (tx in rangeTx) {
        val d = JalaliDate.fromIso(tx.dateJalali)?.day ?: continue
        if (d !in 1..days) continue
        dailyCount[d - 1] += 1
        when (tx.type) {
            TxType.EXPENSE -> dailyExpense[d - 1] += tx.amount
            TxType.INCOME -> dailyIncome[d - 1] += tx.amount
        }
    }
    val totalExpense = dailyExpense.sum()
    val totalIncome = dailyIncome.sum()

    // مقایسه با ماه قبل (Month-over-Month)
    val prevKey = JalaliDate(year, month, 1).plusMonths(-1).monthKey()
    var prevExpense = 0L
    var prevIncome = 0L
    for (tx in transactions) {
        if (!tx.dateJalali.startsWith(prevKey)) continue
        when (tx.type) {
            TxType.EXPENSE -> prevExpense += tx.amount
            TxType.INCOME -> prevIncome += tx.amount
        }
    }

    val cards = listOf(
        monthlyCountCard(dailyCount, days),
        monthlyExtremeCard("بیشترین خرج", dailyExpense, days, month, JibColors.Expense),
        monthlyExtremeCard("بیشترین واریزی", dailyIncome, days, month, JibColors.Income),
        StatCardData(
            title = "میانگین خرج روزانه",
            value = if (totalExpense == 0L) "—" else Persian.moneyT(totalExpense / days.coerceAtLeast(1)),
            subtitle = "در $days روز ماه",
            accent = JibColors.Warning
        )
    )
    return AnalyticsComputed(
        yearly = false,
        year = year,
        month = month,
        totalExpense = totalExpense,
        totalIncome = totalIncome,
        totalCount = dailyCount.sum(),
        dailyExpense = dailyExpense.toList(),
        dailyIncome = dailyIncome.toList(),
        dailyCount = dailyCount.toList(),
        prevExpense = prevExpense,
        prevIncome = prevIncome,
        slices = slices,
        statCards = cards,
        rangeTx = rangeTx,
        breakdown = breakdown,
        expenseTotal = expenseTotal,
        label = label
    )
}

@Composable
private fun AnalyticsUnifiedScreen(
    vm: MainViewModel,
    filter: AnalyticsFilterState,
    title: String?,
    showBack: Boolean,
    onBack: () -> Unit,
    showDetails: Boolean
) {
    val transactions by vm.transactions.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()

    val yearly = filter.yearly
    val year = filter.year
    val month = filter.month
    val isLight = JibColors.isLight

    // محاسبه‌ی سنگین بازه روی Dispatchers.Default؛ تا رسیدن نتیجه‌ی تازه، داده‌ی قبلی نمایش داده می‌شود
    val computed by produceState(
        initialValue = AnalyticsComputed(yearly = yearly, year = year, month = month),
        transactions, categories, yearly, year, month, isLight
    ) {
        value = withContext(Dispatchers.Default) {
            computeAnalytics(transactions, categories, yearly, year, month)
        }
    }

    val categoryMap = remember(categories) { categories.associateBy { it.id } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp)
    ) {
        item(key = "header") {
            Column {
                JibHeader(title = title, showBack = showBack, onBack = onBack)
                Spacer(Modifier.height(if (title == null) 8.dp else 10.dp))
            }
        }

        item(key = "filters") {
            Column(Modifier.fillMaxWidth()) {
                SegmentedTabs(
                    options = listOf("ماهانه", "سالانه"),
                    selectedIndex = if (yearly) 1 else 0,
                    onSelect = { filter.yearly = it == 1 }
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PillButton(
                        text = if (yearly) "سال قبل" else "ماه قبل",
                        onClick = {
                            if (yearly) {
                                filter.year -= 1
                            } else if (month == 1) {
                                filter.month = 12
                                filter.year -= 1
                            } else {
                                filter.month -= 1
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
                        text = if (yearly) "سال $year" else "${JalaliCalendar.monthName(month)} $year",
                        color = JibColors.TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                    PillButton(
                        text = if (yearly) "سال بعد" else "ماه بعد",
                        onClick = {
                            if (yearly) {
                                filter.year += 1
                            } else if (month == 12) {
                                filter.month = 1
                                filter.year += 1
                            } else {
                                filter.month += 1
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
            }
        }

        item(key = "charts") {
            if (computed.yearly) {
                YearlyCharts(c = computed)
            } else {
                MonthlyCharts(c = computed)
            }
        }

        if (showDetails) {
            item(key = "breakdown-header") {
                Column(Modifier.fillMaxWidth()) {
                    Spacer(Modifier.height(22.dp))
                    SectionTitle(text = "هزینه‌ی ${computed.label} به تفکیک دسته")
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "جمع هزینه: ${Persian.moneyT(computed.expenseTotal)}",
                        color = JibColors.TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(10.dp))
                    if (computed.breakdown.isEmpty()) {
                        EmptyText("برای این بازه هنوز هزینه‌ای ثبت نشده.")
                    }
                }
            }
            if (computed.breakdown.isNotEmpty()) {
                items(
                    items = computed.breakdown,
                    key = { "cat-${it.categoryId ?: 0L}" }
                ) { item ->
                    val cat = item.categoryId?.let { categoryMap[it] }
                    BreakdownRow(
                        item = item,
                        colorHex = cat?.color,
                        modifier = Modifier.padding(bottom = 10.dp)
                    )
                }
            }
        }

        item(key = "footer") {
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun BreakdownRow(item: CategoryBreakdownItem, colorHex: String?, modifier: Modifier = Modifier) {
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        CircleIcon(
            icon = item.icon,
            size = 38.dp,
            iconSize = 17,
            colorHex = colorHex
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = item.categoryName,
                    color = JibColors.TextPrimary,
                    fontSize = 13.sp
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = Persian.moneyT(item.total),
                    color = JibColors.TextSecondary,
                    fontSize = 12.sp
                )
            }
            Spacer(Modifier.height(5.dp))
            ProgressBar(fraction = item.fraction, color = JibColors.Accent, height = 6.dp)
        }
    }
}

// ---------------------------------------------------------------- ماهانه

@Composable
private fun MonthlyCharts(c: AnalyticsComputed) {
    val year = c.year
    val month = c.month
    val days = c.dailyExpense.size
    val prevDate = remember(year, month) { JalaliDate(year, month, 1).plusMonths(-1) }
    var selectedDay by remember(year, month) { mutableStateOf<Int?>(null) }

    Column(Modifier.fillMaxWidth()) {
        // ---------- نمودار روزانه خرج و واریز ----------
        JibCard(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "خرج و واریز روزانه",
                        color = JibColors.TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    LegendDot(color = JibColors.Income, label = "واریز")
                    Spacer(Modifier.width(10.dp))
                    LegendDot(color = JibColors.Expense, label = "خرج")
                }
                Spacer(Modifier.height(8.dp))
                if (c.totalExpense == 0L && c.totalIncome == 0L) {
                    EmptyText("این ماه هنوز تراکنشی ثبت نشده.")
                } else {
                    DailyBarChart(
                        expense = c.dailyExpense,
                        income = c.dailyIncome,
                        count = c.dailyCount,
                        month = month,
                        year = year,
                        selectedIndex = selectedDay,
                        onSelect = { selectedDay = it }
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // ---------- نمودار دونات دسته‌ها ----------
        SectionTitle("سهم دسته‌ها از خرج ماه")
        Spacer(Modifier.height(8.dp))
        JibCard(modifier = Modifier.fillMaxWidth()) {
            if (c.slices.isEmpty() || c.totalExpense == 0L) {
                EmptyText("برای نمایش نمودار دسته‌ها، اول این ماه هزینه‌ای ثبت کن.")
            } else {
                CategoryDonutChart(slices = c.slices, total = c.totalExpense)
            }
        }

        Spacer(Modifier.height(16.dp))

        // ---------- مقایسه با ماه قبل (MoM) ----------
        SectionTitle("مقایسه با ماه قبل")
        Spacer(Modifier.height(8.dp))
        JibCard(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${JalaliCalendar.monthName(month)} $year در برابر ${prevDate.formatMonthYear()}",
                    color = JibColors.TextSecondary,
                    fontSize = 11.sp
                )
                MomRow(
                    label = "برداشت",
                    current = c.totalExpense,
                    previous = c.prevExpense,
                    goodWhenHigher = false
                )
                MomRow(
                    label = "واریز",
                    current = c.totalIncome,
                    previous = c.prevIncome,
                    goodWhenHigher = true
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        // ---------- تراز دخل‌وخرج و نرخ پس‌انداز ----------
        val netBalance = c.totalIncome - c.totalExpense
        val savingsRate = if (c.totalIncome > 0L) (netBalance.toDouble() / c.totalIncome.toDouble() * 100.0) else null
        SectionTitle("تراز دخل‌وخرج")
        Spacer(Modifier.height(8.dp))
        JibCard(modifier = Modifier.fillMaxWidth(), color = JibColors.Surface) {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BalanceRow("درآمد کل ماه", Persian.moneyT(c.totalIncome), JibColors.Income)
                BalanceRow("هزینه کل ماه", Persian.moneyT(c.totalExpense), JibColors.Expense)
                Box(Modifier.fillMaxWidth().height(1.dp).background(JibColors.Hairline))
                BalanceRow(
                    label = if (netBalance >= 0) "تراز (سود)" else "تراز (کسری)",
                    value = (if (netBalance >= 0) "+" else "−") + Persian.moneyT(kotlin.math.abs(netBalance)),
                    color = if (netBalance >= 0) JibColors.Income else JibColors.Expense,
                    bold = true
                )
                BalanceRow(
                    label = "نرخ پس‌انداز",
                    value = if (savingsRate == null) "—" else {
                        val rounded = kotlin.math.round(savingsRate * 10) / 10
                        "$rounded٪"
                    },
                    color = if (savingsRate != null && savingsRate >= 0) JibColors.AccentSoft else JibColors.Warning,
                    bold = true
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        // ---------- کارت‌های رکورد ----------
        SectionTitle("رکوردها")
        Spacer(Modifier.height(8.dp))
        StatsGrid(c.statCards)

        Spacer(Modifier.height(10.dp))
        Text(
            text = "جمع ماه: خرج ${Persian.moneyT(c.totalExpense)} • واریز ${Persian.moneyT(c.totalIncome)} • ${c.totalCount} تراکنش",
            color = JibColors.TextSecondary,
            fontSize = 11.sp,
            lineHeight = 18.sp
        )
        Spacer(Modifier.height(2.dp))
    }
}

// ---------------------------------------------------------------- سالانه

@Composable
private fun YearlyCharts(c: AnalyticsComputed) {
    val year = c.year
    var selectedMonth by remember(year) { mutableStateOf<Int?>(null) }

    Column(Modifier.fillMaxWidth()) {
        // ---------- نمودار ستونی گروهی ۱۲ ماه ----------
        JibCard(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "درآمد و خرج 12 ماه سال $year",
                        color = JibColors.TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    LegendDot(color = JibColors.Income, label = "درآمد")
                    Spacer(Modifier.width(10.dp))
                    LegendDot(color = JibColors.Expense, label = "خرج")
                }
                Spacer(Modifier.height(8.dp))
                if (c.totalExpense == 0L && c.totalIncome == 0L) {
                    EmptyText("در این سال هنوز تراکنشی ثبت نشده.")
                } else {
                    YearlyGroupedBarChart(
                        income = c.monthlyIncome,
                        expense = c.monthlyExpense,
                        count = c.monthlyCount,
                        selectedIndex = selectedMonth,
                        onSelect = { selectedMonth = it }
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        SectionTitle("سهم دسته‌ها از خرج سال")
        Spacer(Modifier.height(8.dp))
        JibCard(modifier = Modifier.fillMaxWidth()) {
            if (c.slices.isEmpty() || c.totalExpense == 0L) {
                EmptyText("برای نمایش نمودار دسته‌ها، اول در این سال هزینه‌ای ثبت کن.")
            } else {
                CategoryDonutChart(slices = c.slices, total = c.totalExpense)
            }
        }

        Spacer(Modifier.height(16.dp))

        SectionTitle("رکوردها")
        Spacer(Modifier.height(8.dp))
        StatsGrid(c.statCards)

        Spacer(Modifier.height(10.dp))
        Text(
            text = "جمع سال: خرج ${Persian.moneyT(c.totalExpense)} • درآمد ${Persian.moneyT(c.totalIncome)} • ${c.totalCount} تراکنش",
            color = JibColors.TextSecondary,
            fontSize = 11.sp,
            lineHeight = 18.sp
        )
        Spacer(Modifier.height(2.dp))
    }
}

private data class CategorySlice(
    val label: String,
    val icon: String,
    val total: Long,
    val fraction: Float,
    val color: Color
)

private data class StatCardData(
    val title: String,
    val value: String,
    val subtitle: String,
    val accent: Color
)


@Composable
private fun MomRow(
    label: String,
    current: Long,
    previous: Long,
    goodWhenHigher: Boolean
) {
    val diff = current - previous
    val changeColor = when {
        diff == 0L -> JibColors.TextSecondary
        (diff > 0L) == goodWhenHigher -> JibColors.Income
        else -> JibColors.Expense
    }
    val changeText = when {
        previous == 0L && current == 0L -> "0٪"
        previous == 0L -> "جدید"
        else -> {
            val pct = diff.toDouble() / previous.toDouble() * 100.0
            val rounded = kotlin.math.round(pct * 10.0) / 10.0
            val sign = if (rounded > 0) "+" else ""
            "$sign$rounded٪"
        }
    }
    Column(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = JibColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Text(changeText, color = changeColor, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = "این ماه: ${Persian.moneyT(current)} • ماه قبل: ${Persian.moneyT(previous)}",
            color = JibColors.TextSecondary,
            fontSize = 11.sp
        )
    }
}

@Composable
private fun BalanceRow(label: String, value: String, color: Color, bold: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = JibColors.TextSecondary, fontSize = 12.sp, modifier = Modifier.weight(1f))
        Text(
            text = value,
            color = color,
            fontSize = if (bold) 14.sp else 13.sp,
            fontWeight = if (bold) FontWeight.ExtraBold else FontWeight.Bold
        )
    }
}

private fun monthlyCountCard(counts: IntArray, days: Int): StatCardData {
    val maxCount = counts.maxOrNull() ?: 0
    if (maxCount <= 0) {
        return StatCardData("بیشترین تراکنش", "—", "هنوز تراکنشی نیست", JibColors.AccentSoft)
    }
    val day = counts.indexOfFirst { it == maxCount } + 1
    return StatCardData(
        title = "بیشترین تراکنش",
        value = "روز $day",
        subtitle = "$maxCount تراکنش در یک روز",
        accent = JibColors.AccentSoft
    )
}

private fun monthlyExtremeCard(
    title: String,
    values: LongArray,
    days: Int,
    month: Int,
    accent: Color
): StatCardData {
    val maxValue = values.maxOrNull() ?: 0L
    if (maxValue <= 0L) {
        return StatCardData(title, "—", "ثبتی وجود ندارد", accent)
    }
    val day = values.indexOfFirst { it == maxValue } + 1
    return StatCardData(
        title = title,
        value = Persian.moneyT(maxValue),
        subtitle = "روز $day ${JalaliCalendar.monthName(month)}",
        accent = accent
    )
}


private fun yearlyCountCard(counts: IntArray): StatCardData {
    val maxCount = counts.maxOrNull() ?: 0
    if (maxCount <= 0) {
        return StatCardData("بیشترین تراکنش", "—", "هنوز تراکنشی نیست", JibColors.AccentSoft)
    }
    val month = counts.indexOfFirst { it == maxCount }
    return StatCardData(
        title = "بیشترین تراکنش",
        value = "ماه ${JalaliCalendar.monthName(month + 1)}",
        subtitle = "$maxCount تراکنش در یک ماه",
        accent = JibColors.AccentSoft
    )
}

private fun yearlyExtremeCard(title: String, values: LongArray, accent: Color): StatCardData {
    val maxValue = values.maxOrNull() ?: 0L
    if (maxValue <= 0L) {
        return StatCardData(title, "—", "ثبتی وجود ندارد", accent)
    }
    val month = values.indexOfFirst { it == maxValue }
    return StatCardData(
        title = title,
        value = Persian.moneyT(maxValue),
        subtitle = "ماه ${JalaliCalendar.monthName(month + 1)}",
        accent = accent
    )
}


// ---------------------------------------------------------------- کامپوننت‌های نمودار

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(4.dp))
        Text(label, color = JibColors.TextSecondary, fontSize = 10.sp)
    }
}

@Composable
private fun StatsGrid(cards: List<StatCardData>, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        cards.chunked(2).forEach { rowItems ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                rowItems.forEach { card ->
                    StatCard(card = card, modifier = Modifier.weight(1f))
                }
                repeat(2 - rowItems.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun StatCard(card: StatCardData, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(JibColors.Surface)
            .border(1.dp, JibColors.Hairline, RoundedCornerShape(18.dp))
            .padding(horizontal = 12.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(7.dp).clip(CircleShape).background(card.accent))
            Spacer(Modifier.width(6.dp))
            Text(card.title, color = JibColors.TextSecondary, fontSize = 11.sp, maxLines = 1)
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = card.value,
            color = card.accent,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = card.subtitle,
            color = JibColors.TextSecondary,
            fontSize = 10.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ChartTooltipBox(info: ChartTooltipInfo) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(JibColors.SurfaceHi)
            .border(1.dp, JibColors.Accent.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Text(
            text = info.dateLabel,
            color = JibColors.TextPrimary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = info.expenseLine,
            color = JibColors.Expense,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false
        )
        Text(
            text = info.incomeLine,
            color = JibColors.Income,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = info.countLine,
            color = JibColors.TextSecondary,
            fontSize = 10.sp,
            maxLines = 1,
            softWrap = false
        )
    }
}

@OptIn(ExperimentalTextApi::class)
@Composable
private fun DailyBarChart(
    expense: List<Long>,
    income: List<Long>,
    count: List<Int>,
    month: Int,
    year: Int,
    selectedIndex: Int?,
    onSelect: (Int?) -> Unit,
    modifier: Modifier = Modifier
) {
    val days = expense.size
    if (days <= 0) return
    val maxValue = maxOf(expense.maxOrNull() ?: 0L, income.maxOrNull() ?: 0L, 1L)
    val progress = remember(expense, income) { Animatable(0f) }
    LaunchedEffect(expense, income) {
        progress.snapTo(0f)
        progress.animateTo(1f, animationSpec = tween(700))
    }
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val labelBandPx = with(density) { 18.dp.toPx() }
    var chartSize by remember { mutableStateOf(IntSize.Zero) }
    var tipSize by remember { mutableStateOf(IntSize.Zero) }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(170.dp)
                .clipToBounds()
                .onSizeChanged { chartSize = it }
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(days, expense, income, selectedIndex) {
                        detectTapGestures { pos ->
                            if (size.width <= 0 || size.height <= 0) return@detectTapGestures
                            val labelBand = 18.dp.toPx()
                            val bottom = size.height - labelBand
                            // ضربه در حاشیه‌ی برچسب‌ها یا فضای خالی نمودار → بستن tooltip
                            if (pos.y > bottom) {
                                onSelect(null)
                                return@detectTapGestures
                            }
                            val slotW = size.width / days.toFloat()
                            val slotIndex = (pos.x / slotW).toInt().coerceIn(0, days - 1)
                            val dayIndex = days - 1 - slotIndex
                            val maxBar = maxOf(expense[dayIndex], income[dayIndex])
                            val barHeight = bottom * (maxBar.toFloat() / maxValue)
                            val hit = maxBar > 0L && pos.y >= bottom - barHeight - 6.dp.toPx()
                            onSelect(if (hit) (if (dayIndex == selectedIndex) null else dayIndex) else null)
                        }
                    }
            ) {
                val labelBand = 18.dp.toPx()
                val bottom = size.height - labelBand
                val slot = size.width / days
                val gap = if (days > 22) 1.dp.toPx() else 2.dp.toPx()
                val barWidth = ((slot - gap * 3f) / 2f).coerceAtLeast(1.5f)

                drawLine(
                    color = JibColors.Hairline,
                    start = Offset(0f, bottom),
                    end = Offset(size.width, bottom),
                    strokeWidth = 1.dp.toPx()
                )

                for (i in 0 until days) {
                    val slotIndex = days - 1 - i
                    val slotLeft = slotIndex * slot

                    if (selectedIndex == i) {
                        drawRoundRect(
                            color = JibColors.Accent.copy(alpha = 0.12f),
                            topLeft = Offset(slotLeft + 0.5.dp.toPx(), 0f),
                            size = Size(slot - 1.dp.toPx(), bottom),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                        )
                    }

                    val exp = expense[i]
                    val inc = income[i]
                    // چیدمان راست‌به‌چپ: ستون واریز سمت راست و ستون خرج سمت چپ
                    val incLeft = slotLeft + gap
                    val expLeft = slotLeft + gap * 2f + barWidth

                    val expHeight = if (exp == 0L) 1.5.dp.toPx()
                    else (bottom * (exp.toFloat() / maxValue) * progress.value).coerceAtLeast(2.dp.toPx())
                    val incHeight = if (inc == 0L) 1.5.dp.toPx()
                    else (bottom * (inc.toFloat() / maxValue) * progress.value).coerceAtLeast(2.dp.toPx())

                    val expColor = when {
                        exp == 0L -> JibColors.SurfaceHi
                        selectedIndex == i -> Color(0xFFFFA6B8)
                        else -> JibColors.Expense
                    }
                    val incColor = when {
                        inc == 0L -> JibColors.SurfaceHi
                        selectedIndex == i -> Color(0xFF95E3B8)
                        else -> JibColors.Income
                    }

                    drawRoundRect(
                        color = incColor,
                        topLeft = Offset(incLeft, bottom - incHeight),
                        size = Size(barWidth, incHeight),
                        cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                    )
                    drawRoundRect(
                        color = expColor,
                        topLeft = Offset(expLeft, bottom - expHeight),
                        size = Size(barWidth, expHeight),
                        cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                    )
                }

                // برچسب روزها
                val step = when {
                    days > 28 -> 5
                    days > 20 -> 4
                    else -> 3
                }
                for (i in 0 until days) {
                    val day = i + 1
                    if (day == 1 || day == days || day % step == 0) {
                        val slotIndex = days - 1 - i
                        val layout = textMeasurer.measure(
                            text = day.toString(),
                            style = TextStyle(
                                color = if (selectedIndex == i) JibColors.AccentSoft else JibColors.TextSecondary,
                                fontSize = 9.sp,
                                fontWeight = if (selectedIndex == i) FontWeight.Bold else FontWeight.Normal
                            )
                        )
                        val cx = slotIndex * slot + slot / 2f
                        drawText(
                            textLayoutResult = layout,
                            topLeft = Offset(cx - layout.size.width / 2f, bottom + 3.dp.toPx())
                        )
                    }
                }
            }

            // ---------- باکس شناور بالای ستون انتخاب‌شده (یا کنار آن) ----------
            val day = selectedIndex
            if (day != null && day in 0 until days && chartSize.width > 0) {
                val info = ChartTooltipModel.forDay(
                    day = day + 1,
                    monthName = JalaliCalendar.monthName(month),
                    year = year,
                    expense = expense[day],
                    income = income[day],
                    count = count.getOrElse(day) { 0 }
                )
                val slotW = chartSize.width / days.toFloat()
                val bottomPx = chartSize.height - labelBandPx
                val slotIndex = days - 1 - day
                val anchorCenterX = slotIndex * slotW + slotW / 2f
                val maxBar = maxOf(expense[day], income[day])
                val anchorTopY = bottomPx - bottomPx * (maxBar.toFloat() / maxValue)
                val placement = ChartTooltip.place(
                    containerWidth = chartSize.width.toFloat(),
                    containerHeight = chartSize.height.toFloat(),
                    anchorCenterX = anchorCenterX,
                    anchorTopY = anchorTopY,
                    tooltipWidth = tipSize.width.toFloat(),
                    tooltipHeight = tipSize.height.toFloat(),
                    margin = 4.dp.value * density.density,
                    gap = 8.dp.value * density.density
                )
                Box(
                    modifier = Modifier
                        .offset { IntOffset(placement.x.roundToInt(), placement.y.roundToInt()) }
                        .alpha(if (tipSize.width > 0) 1f else 0f)
                        .onSizeChanged { tipSize = it }
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        ChartTooltipBox(info)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalTextApi::class)
@Composable
private fun YearlyGroupedBarChart(
    income: List<Long>,
    expense: List<Long>,
    count: List<Int>,
    selectedIndex: Int?,
    onSelect: (Int?) -> Unit,
    modifier: Modifier = Modifier
) {
    val months = 12
    val maxValue = maxOf(income.maxOrNull() ?: 0L, expense.maxOrNull() ?: 0L, 1L)
    val progress = remember(income, expense) { Animatable(0f) }
    LaunchedEffect(income, expense) {
        progress.snapTo(0f)
        progress.animateTo(1f, animationSpec = tween(700))
    }
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val labelBandPx = with(density) { 18.dp.toPx() }
    var chartSize by remember { mutableStateOf(IntSize.Zero) }
    var tipSize by remember { mutableStateOf(IntSize.Zero) }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(190.dp)
                .clipToBounds()
                .onSizeChanged { chartSize = it }
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(months, income, expense, selectedIndex) {
                        detectTapGestures { pos ->
                            if (size.width <= 0 || size.height <= 0) return@detectTapGestures
                            val labelBand = 18.dp.toPx()
                            val bottom = size.height - labelBand
                            if (pos.y > bottom) {
                                onSelect(null)
                                return@detectTapGestures
                            }
                            val slotW = size.width / months.toFloat()
                            val slotIndex = (pos.x / slotW).toInt().coerceIn(0, months - 1)
                            val monthIndex = months - 1 - slotIndex
                            val maxBar = maxOf(
                                income.getOrElse(monthIndex) { 0L },
                                expense.getOrElse(monthIndex) { 0L }
                            )
                            val barHeight = bottom * (maxBar.toFloat() / maxValue)
                            val hit = maxBar > 0L && pos.y >= bottom - barHeight - 6.dp.toPx()
                            onSelect(if (hit) (if (monthIndex == selectedIndex) null else monthIndex) else null)
                        }
                    }
            ) {
                val labelBand = 18.dp.toPx()
                val bottom = size.height - labelBand
                val slot = size.width / months
                val gap = 1.5.dp.toPx()
                val barWidth = ((slot - gap * 3f) / 2f).coerceAtLeast(1.5f)

                drawLine(
                    color = JibColors.Hairline,
                    start = Offset(0f, bottom),
                    end = Offset(size.width, bottom),
                    strokeWidth = 1.dp.toPx()
                )

                for (i in 0 until months) {
                    val slotIndex = months - 1 - i
                    val slotLeft = slotIndex * slot

                    if (selectedIndex == i) {
                        drawRoundRect(
                            color = JibColors.Accent.copy(alpha = 0.12f),
                            topLeft = Offset(slotLeft + 0.5.dp.toPx(), 0f),
                            size = Size(slot - 1.dp.toPx(), bottom),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        )
                    }

                    val inc = income.getOrElse(i) { 0L }
                    val exp = expense.getOrElse(i) { 0L }

                    val incLeft = slotLeft + gap
                    val expLeft = slotLeft + gap * 2f + barWidth

                    val incHeight = if (inc == 0L) 1.5.dp.toPx()
                    else (bottom * (inc.toFloat() / maxValue) * progress.value).coerceAtLeast(2.dp.toPx())
                    val expHeight = if (exp == 0L) 1.5.dp.toPx()
                    else (bottom * (exp.toFloat() / maxValue) * progress.value).coerceAtLeast(2.dp.toPx())

                    val incColor = when {
                        inc == 0L -> JibColors.SurfaceHi
                        selectedIndex == i -> Color(0xFF95E3B8)
                        else -> JibColors.Income
                    }
                    val expColor = when {
                        exp == 0L -> JibColors.SurfaceHi
                        selectedIndex == i -> Color(0xFFFFA6B8)
                        else -> JibColors.Expense
                    }

                    drawRoundRect(
                        color = incColor,
                        topLeft = Offset(incLeft, bottom - incHeight),
                        size = Size(barWidth, incHeight),
                        cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                    )
                    drawRoundRect(
                        color = expColor,
                        topLeft = Offset(expLeft, bottom - expHeight),
                        size = Size(barWidth, expHeight),
                        cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                    )

                    val layout = textMeasurer.measure(
                        text = (i + 1).toString(),
                        style = TextStyle(
                            color = if (selectedIndex == i) JibColors.AccentSoft else JibColors.TextSecondary,
                            fontSize = 10.sp,
                            fontWeight = if (selectedIndex == i) FontWeight.Bold else FontWeight.Normal
                        )
                    )
                    val cx = slotLeft + slot / 2f
                    drawText(
                        textLayoutResult = layout,
                        topLeft = Offset(cx - layout.size.width / 2f, bottom + 3.dp.toPx())
                    )
                }
            }

            // ---------- باکس شناور بالای ماه انتخاب‌شده (یا کنار آن) ----------
            val monthIdx = selectedIndex
            if (monthIdx != null && monthIdx in 0 until months && chartSize.width > 0) {
                val exp = expense.getOrElse(monthIdx) { 0L }
                val inc = income.getOrElse(monthIdx) { 0L }
                val info = ChartTooltipModel.forMonth(
                    monthName = JalaliCalendar.monthName(monthIdx + 1),
                    expense = exp,
                    income = inc,
                    count = count.getOrElse(monthIdx) { 0 }
                )
                val slotW = chartSize.width / months.toFloat()
                val bottomPx = chartSize.height - labelBandPx
                val slotIndex = months - 1 - monthIdx
                val anchorCenterX = slotIndex * slotW + slotW / 2f
                val maxBar = maxOf(exp, inc)
                val anchorTopY = bottomPx - bottomPx * (maxBar.toFloat() / maxValue)
                val placement = ChartTooltip.place(
                    containerWidth = chartSize.width.toFloat(),
                    containerHeight = chartSize.height.toFloat(),
                    anchorCenterX = anchorCenterX,
                    anchorTopY = anchorTopY,
                    tooltipWidth = tipSize.width.toFloat(),
                    tooltipHeight = tipSize.height.toFloat(),
                    margin = 4.dp.value * density.density,
                    gap = 8.dp.value * density.density
                )
                Box(
                    modifier = Modifier
                        .offset { IntOffset(placement.x.roundToInt(), placement.y.roundToInt()) }
                        .alpha(if (tipSize.width > 0) 1f else 0f)
                        .onSizeChanged { tipSize = it }
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        ChartTooltipBox(info)
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryDonutChart(
    slices: List<CategorySlice>,
    total: Long,
    modifier: Modifier = Modifier
) {
    var selected by remember(slices) { mutableStateOf<Int?>(null) }
    val progress = remember(slices) { Animatable(0f) }
    LaunchedEffect(slices) {
        progress.snapTo(0f)
        progress.animateTo(1f, animationSpec = tween(750))
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(150.dp), contentAlignment = Alignment.Center) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(slices) {
                        detectTapGestures { pos ->
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val dx = pos.x - cx
                            val dy = pos.y - cy
                            val radius = hypot(dx.toDouble(), dy.toDouble()).toFloat()
                            val outer = size.width / 2f
                            if (radius in (outer * 0.48f)..outer) {
                                var angle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
                                var rel = angle + 90f
                                if (rel < 0f) rel += 360f
                                if (rel >= 360f) rel -= 360f
                                var acc = 0f
                                var found: Int? = null
                                slices.forEachIndexed { i, slice ->
                                    val sweep = slice.fraction * 360f
                                    if (found == null && rel >= acc && rel < acc + sweep) found = i
                                    acc += sweep
                                }
                                if (found != null) {
                                    selected = if (selected == found) null else found
                                }
                            } else {
                                selected = null
                            }
                        }
                    }
            ) {
                val stroke = 24.dp.toPx()
                if (slices.isEmpty() || total <= 0L) {
                    drawArc(
                        color = JibColors.SurfaceHi,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(stroke / 2f, stroke / 2f),
                        size = Size(size.width - stroke, size.height - stroke),
                        style = Stroke(stroke)
                    )
                } else {
                    var start = -90f
                    slices.forEachIndexed { i, slice ->
                        val fullSweep = slice.fraction * 360f
                        val animatedSweep = fullSweep * progress.value
                        val isSelected = selected == i
                        val sw = if (isSelected) stroke + 6.dp.toPx() else stroke
                        val inset = sw / 2f
                        drawArc(
                            color = when {
                                selected == null || isSelected -> slice.color
                                else -> slice.color.copy(alpha = 0.30f)
                            },
                            startAngle = start,
                            sweepAngle = (animatedSweep - 1.5f).coerceAtLeast(0f),
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = Size(size.width - sw, size.height - sw),
                            style = Stroke(width = sw, cap = StrokeCap.Butt)
                        )
                        start += animatedSweep
                    }
                }
            }
            val selSlice = selected?.let { slices.getOrNull(it) }
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 28.dp)) {
                Text(
                    text = if (selSlice != null) Persian.percent(selSlice.fraction) else Persian.money(total),
                    color = JibColors.TextPrimary,
                    fontSize = if (selSlice != null) 18.sp else 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Text(
                    text = selSlice?.label ?: "جمع",
                    color = JibColors.TextSecondary,
                    fontSize = 9.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(Modifier.width(12.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            slices.forEachIndexed { i, slice ->
                val active = selected == i
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (active) slice.color.copy(alpha = 0.16f) else Color.Transparent)
                        .clickable { selected = if (active) null else i }
                        .padding(horizontal = 6.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(9.dp).clip(CircleShape).background(slice.color))
                    Spacer(Modifier.width(5.dp))
                    PhosphorIcon(icon = slice.icon, size = 14.dp, tint = slice.color)
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = slice.label,
                        color = JibColors.TextPrimary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = Persian.percent(slice.fraction),
                        color = slice.color,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
