package com.jibyar.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jibyar.app.core.JalaliDate
import com.jibyar.app.core.Persian
import com.jibyar.app.core.SearchDateRange
import com.jibyar.app.core.SearchStatus
import com.jibyar.app.core.SearchType
import com.jibyar.app.core.TransactionFilter
import com.jibyar.app.core.TransactionSearchFilter
import com.jibyar.app.data.TransactionEntity
import com.jibyar.app.ui.MainViewModel
import com.jibyar.app.ui.components.EmptyText
import com.jibyar.app.ui.components.JalaliDateRow
import com.jibyar.app.ui.components.JibCard
import com.jibyar.app.ui.components.JibChip
import com.jibyar.app.ui.components.JibHeader
import com.jibyar.app.ui.components.JibText as Text
import com.jibyar.app.ui.components.JibTextField
import com.jibyar.app.ui.components.PillButton
import com.jibyar.app.ui.components.SectionTitle
import com.jibyar.app.ui.components.TransactionRow
import com.jibyar.app.ui.icons.PhosphorIcon
import com.jibyar.app.ui.theme.JibColors

/**
 * صفحه‌ی «جستجوی سراسری و فیلتر پیشرفته» (نسخه‌ی 1.4.0):
 * جستجوی زنده و آفلاین در یادداشت، متن پیامک، بلوک/فرستنده، نام دسته و مبلغ
 * همراه با فیلتر نوع، دسته، بازه‌ی تاریخ شمسی، حداقل/حداکثر مبلغ و وضعیت.
 * خلاصه‌ی نتیجه: تعداد + جمع برداشت + جمع واریز + خالص.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    vm: MainViewModel,
    onBack: () -> Unit,
    onOpenTx: (TransactionEntity) -> Unit
) {
    val transactions by vm.transactions.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val categoryMap = remember(categories) { categories.associateBy { it.id } }

    var query by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(SearchType.ALL) }
    var categoryId by remember { mutableStateOf<Long?>(null) }
    var dateRange by remember { mutableStateOf(SearchDateRange.ALL) }
    var customFrom by remember { mutableStateOf(JalaliDate.today().plusDays(-30)) }
    var customTo by remember { mutableStateOf(JalaliDate.today()) }
    var minDigits by remember { mutableStateOf("") }
    var maxDigits by remember { mutableStateOf("") }
    var status by remember { mutableStateOf(SearchStatus.ALL) }
    var expanded by remember { mutableStateOf(false) }

    val filter = remember(query, type, categoryId, dateRange, customFrom, customTo, minDigits, maxDigits, status) {
        TransactionFilter(
            query = query,
            type = type,
            categoryId = categoryId,
            dateRange = dateRange,
            customFrom = if (dateRange == SearchDateRange.CUSTOM) customFrom.iso() else null,
            customTo = if (dateRange == SearchDateRange.CUSTOM) customTo.iso() else null,
            minAmount = minDigits.toLongOrNull()?.takeIf { it > 0L },
            maxAmount = maxDigits.toLongOrNull()?.takeIf { it > 0L },
            status = status
        )
    }

    val results = remember(transactions, filter, categories) {
        TransactionSearchFilter.apply(transactions, filter, categories)
    }
    val summary = remember(results) { TransactionSearchFilter.summary(results) }

    val activeFilterCount = listOf(
        type != SearchType.ALL,
        categoryId != null,
        dateRange != SearchDateRange.ALL,
        !minDigits.isNullOrBlank() || !maxDigits.isNullOrBlank(),
        status != SearchStatus.ALL
    ).count { it }

    fun resetFilters() {
        type = SearchType.ALL
        categoryId = null
        dateRange = SearchDateRange.ALL
        minDigits = ""
        maxDigits = ""
        status = SearchStatus.ALL
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item(key = "header") {
            Column {
                JibHeader(title = "جستجو", showBack = true, onBack = onBack)
                Spacer(Modifier.height(4.dp))

                // ---------- کادر جستجو ----------
                JibTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = "جستجو در یادداشت، پیامک، بانک، دسته یا مبلغ…",
                    modifier = Modifier.fillMaxWidth(),
                    trailing = {
                        if (query.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .clickable { query = "" }
                                    .padding(6.dp)
                            ) {
                                PhosphorIcon(icon = "x", size = 16.dp, tint = JibColors.TextSecondary)
                            }
                        } else {
                            Box(Modifier.padding(6.dp)) {
                                PhosphorIcon(icon = "magnifying_glass", size = 16.dp, tint = JibColors.TextSecondary)
                            }
                        }
                    }
                )

                Spacer(Modifier.height(8.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SearchType.entries.forEach { option ->
                        JibChip(
                            text = option.label,
                            selected = type == option,
                            onClick = { type = if (type == option) SearchType.ALL else option }
                        )
                    }
                    JibChip(
                        text = if (activeFilterCount > 0) "فیلتر پیشرفته ($activeFilterCount)" else "فیلتر پیشرفته",
                        selected = expanded,
                        onClick = { expanded = !expanded },
                        icon = "caret_down"
                    )
                }

                // ---------- پنل فیلترهای پیشرفته ----------
                if (expanded) {
                    Spacer(Modifier.height(8.dp))
                    JibCard(modifier = Modifier.fillMaxWidth(), color = JibColors.Surface) {
                        Column(Modifier.fillMaxWidth()) {
                            // دسته
                            Text("دسته", color = JibColors.TextSecondary, fontSize = 11.sp)
                            Spacer(Modifier.height(6.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                JibChip(
                                    text = "همه‌ی دسته‌ها",
                                    selected = categoryId == null,
                                    onClick = { categoryId = null }
                                )
                                categories.forEach { cat ->
                                    val parent = cat.parentId?.let { categoryMap[it] }
                                    JibChip(
                                        text = if (parent != null) "↳ ${cat.name}" else cat.name,
                                        selected = categoryId == cat.id,
                                        onClick = { categoryId = if (categoryId == cat.id) null else cat.id }
                                    )
                                }
                            }

                            Spacer(Modifier.height(12.dp))

                            // بازه‌ی تاریخ
                            Text("بازه‌ی تاریخ", color = JibColors.TextSecondary, fontSize = 11.sp)
                            Spacer(Modifier.height(6.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                SearchDateRange.entries.forEach { option ->
                                    JibChip(
                                        text = option.label,
                                        selected = dateRange == option,
                                        onClick = { dateRange = option }
                                    )
                                }
                            }
                            if (dateRange == SearchDateRange.CUSTOM) {
                                Spacer(Modifier.height(8.dp))
                                Text("از تاریخ", color = JibColors.TextSecondary, fontSize = 10.sp)
                                Spacer(Modifier.height(3.dp))
                                JalaliDateRow(date = customFrom, onChange = { customFrom = it })
                                Spacer(Modifier.height(6.dp))
                                Text("تا تاریخ", color = JibColors.TextSecondary, fontSize = 10.sp)
                                Spacer(Modifier.height(3.dp))
                                JalaliDateRow(date = customTo, onChange = { customTo = it })
                            }

                            Spacer(Modifier.height(12.dp))

                            // مبلغ
                            Text("مبلغ (تومان)", color = JibColors.TextSecondary, fontSize = 11.sp)
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                JibTextField(
                                    value = if (minDigits.isEmpty()) "" else Persian.money(minDigits.toLongOrNull() ?: 0L),
                                    onValueChange = { input -> minDigits = Persian.toEn(input).filter { it.isDigit() }.take(12) },
                                    placeholder = "حداقل",
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f)
                                )
                                JibTextField(
                                    value = if (maxDigits.isEmpty()) "" else Persian.money(maxDigits.toLongOrNull() ?: 0L),
                                    onValueChange = { input -> maxDigits = Persian.toEn(input).filter { it.isDigit() }.take(12) },
                                    placeholder = "حداکثر",
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Spacer(Modifier.height(12.dp))

                            // وضعیت
                            Text("وضعیت", color = JibColors.TextSecondary, fontSize = 11.sp)
                            Spacer(Modifier.height(6.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                SearchStatus.entries.forEach { option ->
                                    JibChip(
                                        text = option.label,
                                        selected = status == option,
                                        onClick = { status = option }
                                    )
                                }
                            }

                            if (activeFilterCount > 0) {
                                Spacer(Modifier.height(6.dp))
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                    TextButton(onClick = { resetFilters() }) {
                                        Text("پاک‌کردن فیلترها", color = JibColors.AccentSoft, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                // ---------- کارت خلاصه‌ی نتیجه ----------
                JibCard(modifier = Modifier.fillMaxWidth(), color = JibColors.Hero, borderColor = JibColors.HeroBorder) {
                    Column(Modifier.fillMaxWidth()) {
                        Text(
                            text = "${summary.count} تراکنش پیدا شد",
                            color = JibColors.TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ResultStat("جمع برداشت", Persian.moneyT(summary.totalExpense), JibColors.Expense, Modifier.weight(1f))
                            ResultStat("جمع واریز", Persian.moneyT(summary.totalIncome), JibColors.Income, Modifier.weight(1f))
                            ResultStat(
                                "خالص",
                                (if (summary.net >= 0) "+" else "−") + Persian.moneyT(kotlin.math.abs(summary.net)),
                                if (summary.net >= 0) JibColors.Income else JibColors.Expense,
                                Modifier.weight(1f)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))
            }
        }

        if (results.isEmpty()) {
            item(key = "empty") {
                EmptyText("تراکنشی با این جستجو و فیلترها پیدا نشد.")
            }
        } else {
            items(items = results, key = { it.id }) { tx ->
                TransactionRow(
                    tx = tx,
                    category = tx.categoryId?.let { categoryMap[it] },
                    onClick = { onOpenTx(tx) }
                )
            }
        }

        item(key = "footer") { Spacer(Modifier.height(20.dp)) }
    }
}

@Composable
private fun ResultStat(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.07f))
            .padding(horizontal = 8.dp, vertical = 8.dp)
    ) {
        Text(label, color = JibColors.TextPrimary.copy(alpha = 0.72f), fontSize = 10.sp, maxLines = 1)
        Spacer(Modifier.height(3.dp))
        Text(value, color = color, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}
