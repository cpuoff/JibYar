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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jibyar.app.core.BalanceLogic
import com.jibyar.app.core.JalaliCalendar
import com.jibyar.app.core.JalaliDate
import com.jibyar.app.core.Persian
import com.jibyar.app.data.TransactionEntity
import com.jibyar.app.data.TxType
import com.jibyar.app.ui.MainViewModel
import com.jibyar.app.ui.components.AddCategoryDialog
import com.jibyar.app.ui.components.CategoryCircle
import com.jibyar.app.ui.components.CategoryManagerSheet
import com.jibyar.app.ui.components.EmptyText
import com.jibyar.app.ui.components.HeroCard
import com.jibyar.app.ui.components.JibCard
import com.jibyar.app.ui.components.JibHeader
import com.jibyar.app.ui.components.JibTextField
import com.jibyar.app.ui.components.PillButton
import com.jibyar.app.ui.components.ProgressBar
import com.jibyar.app.ui.components.SectionTitle
import com.jibyar.app.ui.components.TransactionRow
import com.jibyar.app.ui.theme.JibColors

@Composable
fun HomeScreen(
    vm: MainViewModel,
    onOpenTx: (TransactionEntity) -> Unit,
    onGoAdd: (categoryId: Long?) -> Unit,
    onGoBudget: () -> Unit,
    onGoSmsBlocks: () -> Unit,
    onGoSmsAll: () -> Unit = onGoSmsBlocks
) {
    val transactions by vm.transactions.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val budgets by vm.budgets.collectAsStateWithLifecycle()
    val blocks by vm.blocks.collectAsStateWithLifecycle()

    val today = remember { JalaliDate.today() }
    val ym = today.monthKey()
    val monthTx = transactions.filter { it.dateJalali.startsWith(ym) }
    val income = monthTx.filter { it.type == TxType.INCOME }.sumOf { it.amount }
    val expense = monthTx.filter { it.type == TxType.EXPENSE }.sumOf { it.amount }
    val balance = income - expense
    val pending = transactions.filter { it.needsCategorization }
    val totalAccountBalance = remember(blocks, transactions) { BalanceLogic.totalBalance(blocks, transactions) }
    val manualCount = remember(blocks) { BalanceLogic.manualBalanceCount(blocks) }
    val budget = budgets.firstOrNull { it.yearMonth == ym && it.categoryId == 0L }?.amount ?: 0L
    val categoryMap = remember(categories) { categories.associateBy { it.id } }

    var showBudgetDialog by remember { mutableStateOf(false) }
    var showAddCategory by remember { mutableStateOf(false) }
    var showManageCategories by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        JibHeader()

        Spacer(Modifier.height(6.dp))

        // ---------- کارت اصلی مانده‌ی ماه ----------
        HeroCard(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth()) {
                Text(
                    text = "مانده‌ی ${JalaliCalendar.monthName(today.month)}",
                    color = JibColors.TextPrimary.copy(alpha = 0.85f),
                    fontSize = 14.sp
                )
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = Persian.money(balance),
                        color = JibColors.TextPrimary,
                        fontSize = 34.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "تومان",
                        color = JibColors.TextSecondary,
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

        Spacer(Modifier.height(12.dp))

        PillButton(
            text = "تعیین بودجه‌ی کل ماه",
            onClick = { showBudgetDialog = true },
            modifier = Modifier.fillMaxWidth(),
            background = JibColors.SurfaceHi,
            contentColor = JibColors.TextPrimary,
            borderColor = JibColors.Divider,
            height = 48.dp,
            fontSize = 14,
            bold = false
        )

        if (budget > 0L) {
            Spacer(Modifier.height(10.dp))
            val remaining = budget - expense
            val fraction = if (budget > 0) expense.toFloat() / budget.toFloat() else 0f
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(androidx.compose.foundation.shape.RoundedCornerShape(16.dp))
                    .background(JibColors.Surface)
                    .padding(12.dp)
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "بودجه: ${Persian.moneyT(budget)}",
                        color = JibColors.TextSecondary,
                        fontSize = 12.sp
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = if (remaining >= 0) "باقی‌مانده: ${Persian.moneyT(remaining)}"
                        else "بیشتر از بودجه: ${Persian.moneyT(-remaining)}",
                        color = if (remaining >= 0) JibColors.Income else JibColors.Expense,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                Spacer(Modifier.height(8.dp))
                ProgressBar(
                    fraction = fraction,
                    color = if (remaining >= 0) JibColors.Accent else JibColors.Expense
                )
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
                        Text("📩", fontSize = 24.sp)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "${pending.size} تراکنش از پیامک منتظر دسته‌بندی است",
                                color = JibColors.TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "برای دیدن همه‌ی پیامک‌های شناسایی‌شده ضربه بزن",
                                color = JibColors.TextPrimary.copy(alpha = 0.7f),
                                fontSize = 11.sp
                            )
                        }
                        Text("‹", color = JibColors.TextPrimary, fontSize = 22.sp)
                    }
                }
            }
        }

        // ---------- جمع مانده‌ی حساب‌ها (دستی یا از پیامک) ----------
        if (totalAccountBalance != null) {
            Spacer(Modifier.height(12.dp))
            JibCard(
                modifier = Modifier.fillMaxWidth(),
                onClick = { onGoSmsBlocks() }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("🏦", fontSize = 22.sp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "جمع مانده‌ی حساب‌ها",
                            color = JibColors.TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (manualCount > 0) "$manualCount بلوک با مانده‌ی دستی • تنظیم در بلوک‌های پیامک"
                            else "از آخرین پیامک هر بلوک • تنظیم در بلوک‌های پیامک",
                            color = JibColors.TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = Persian.moneyT(totalAccountBalance),
                        color = JibColors.TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(Modifier.height(18.dp))

        // ---------- دسته‌ها ----------
        SectionTitle(
            text = "دسته‌ها",
            trailing = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "مدیریت",
                        color = JibColors.AccentSoft,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(JibColors.Surface)
                            .border(1.dp, JibColors.Hairline, CircleShape)
                            .clickable { showManageCategories = true }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(JibColors.SurfaceHi)
                            .border(1.dp, JibColors.Hairline, CircleShape)
                            .clickable { showAddCategory = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("+", color = JibColors.TextPrimary, fontSize = 20.sp)
                    }
                }
            }
        )
        Spacer(Modifier.height(12.dp))
        if (categories.isEmpty()) {
            EmptyText("هیچ دسته‌ای ساخته نشده. با + یکی بساز.")
        } else {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(horizontal = 2.dp, vertical = 2.dp)
            ) {
                items(items = categories, key = { it.id }) { category ->
                    CategoryCircle(category = category, onClick = { onGoAdd(category.id) })
                }
            }
        }

        Spacer(Modifier.height(20.dp))

        // ---------- آخرین ثبت‌ها ----------
        SectionTitle(text = "آخرین ثبت‌ها")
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

    // ---------- دیالوگ بودجه ----------
    if (showBudgetDialog) {
        var amountText by remember { mutableStateOf(if (budget > 0) Persian.group(budget) else "") }
        AlertDialog(
            onDismissRequest = { showBudgetDialog = false },
            containerColor = JibColors.SurfaceHi,
            title = {
                Text(
                    "بودجه‌ی ${today.formatMonthYear()}",
                    color = JibColors.TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column {
                    Text(
                        "سقف کل هزینه‌ی این ماه را وارد کن (تومان). برای حذف بودجه، خالی بگذار.",
                        color = JibColors.TextSecondary,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Right
                    )
                    Spacer(Modifier.height(10.dp))
                    JibTextField(
                        value = amountText,
                        onValueChange = { input ->
                            amountText = Persian.group(Persian.parseLong(input) ?: 0L).takeIf { input.isNotBlank() } ?: ""
                        },
                        placeholder = "مثلاً 15,000,000",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.setBudget(ym, 0L, Persian.parseLong(amountText) ?: 0L)
                    showBudgetDialog = false
                }) { Text("ذخیره", color = JibColors.AccentSoft, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showBudgetDialog = false }) {
                    Text("انصراف", color = JibColors.TextSecondary)
                }
            }
        )
    }

    // ---------- دیالوگ دسته‌ی جدید ----------
    if (showAddCategory) {
        AddCategoryDialog(
            onDismiss = { showAddCategory = false },
            onAdd = { name, icon ->
                vm.addCategory(name, icon)
                showAddCategory = false
            }
        )
    }

    // ---------- پنجره‌ی مدیریت دسته‌ها (حذف و مرتب‌سازی) ----------
    if (showManageCategories) {
        CategoryManagerSheet(vm = vm, onDismiss = { showManageCategories = false })
    }
}

@Composable
private fun MiniStat(label: String, amount: Long, dotColor: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(14.dp))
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
            Text(label, color = JibColors.TextPrimary.copy(alpha = 0.85f), fontSize = 11.sp)
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = Persian.money(amount),
            color = dotColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}
