package com.jibyar.app.ui.screens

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jibyar.app.core.JalaliCalendar
import com.jibyar.app.core.JalaliDate
import com.jibyar.app.core.Persian
import com.jibyar.app.data.CategoryEntity
import com.jibyar.app.data.SavingsGoalEntity
import com.jibyar.app.data.TransactionEntity
import com.jibyar.app.data.TxType
import com.jibyar.app.ui.MainViewModel
import com.jibyar.app.ui.components.CircleIcon
import com.jibyar.app.ui.components.EmptyText
import com.jibyar.app.ui.components.JibCard
import com.jibyar.app.ui.components.JibHeader
import com.jibyar.app.ui.components.JibTextField
import com.jibyar.app.ui.components.PillButton
import com.jibyar.app.ui.components.ProgressBar
import com.jibyar.app.ui.components.SectionTitle
import com.jibyar.app.ui.theme.JibColors

@Composable
fun BudgetGoalsScreen(vm: MainViewModel, onBack: () -> Unit) {
    val transactions by vm.transactions.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val budgets by vm.budgets.collectAsStateWithLifecycle()
    val goals by vm.goals.collectAsStateWithLifecycle()

    val today = remember { JalaliDate.today() }
    var viewYear by remember { mutableStateOf(today.year) }
    var viewMonth by remember { mutableStateOf(today.month) }
    val viewDate = JalaliDate(viewYear, viewMonth, 1)
    val monthKey = viewDate.monthKey()

    val monthExpenses = remember(transactions, monthKey) {
        transactions.filter { it.dateJalali.startsWith(monthKey) && it.type == TxType.EXPENSE }
    }
    val totalExpense = monthExpenses.sumOf { it.amount }
    val totalBudget = budgets.firstOrNull { it.yearMonth == monthKey && it.categoryId == 0L }?.amount ?: 0L

    var totalInput by remember(monthKey, totalBudget) {
        mutableStateOf(if (totalBudget > 0L) Persian.group(totalBudget) else "")
    }
    var limitDialogCategory by remember { mutableStateOf<CategoryEntity?>(null) }
    var goalDialog by remember { mutableStateOf<SavingsGoalEntity?>(null) }
    var newGoalDialog by remember { mutableStateOf(false) }
    var deleteGoalTarget by remember { mutableStateOf<SavingsGoalEntity?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        JibHeader(title = "بودجه و هدف", showBack = true, onBack = onBack)

        Spacer(Modifier.height(10.dp))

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
                    } else viewMonth -= 1
                },
                background = JibColors.Surface,
                contentColor = JibColors.TextPrimary,
                borderColor = JibColors.Ring,
                height = 40.dp,
                fontSize = 12,
                bold = false,
                modifier = Modifier.width(80.dp)
            )
            Text(
                text = viewDate.formatMonthYear(),
                color = JibColors.TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            PillButton(
                text = "ماه بعد",
                onClick = {
                    if (viewMonth == 12) {
                        viewMonth = 1
                        viewYear += 1
                    } else viewMonth += 1
                },
                background = JibColors.Surface,
                contentColor = JibColors.TextPrimary,
                borderColor = JibColors.Ring,
                height = 40.dp,
                fontSize = 12,
                bold = false,
                modifier = Modifier.width(80.dp)
            )
        }

        Spacer(Modifier.height(14.dp))

        // ---------- بودجه‌ی کل ماه ----------
        JibCard(modifier = Modifier.fillMaxWidth(), color = JibColors.Hero, borderColor = JibColors.HeroBorder) {
            Column {
                Text(
                    "بودجه‌ی کل ${JalaliCalendar.monthName(viewMonth)}",
                    color = JibColors.TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "هزینه‌ی این ماه: ${Persian.moneyT(totalExpense)}",
                    color = JibColors.TextPrimary.copy(alpha = 0.8f),
                    fontSize = 12.sp
                )
                if (totalBudget > 0L) {
                    Spacer(Modifier.height(8.dp))
                    val remaining = totalBudget - totalExpense
                    ProgressBar(
                        fraction = totalExpense.toFloat() / totalBudget.toFloat(),
                        color = if (remaining >= 0) JibColors.Income else JibColors.Expense,
                        height = 8.dp
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (remaining >= 0) "از ${Persian.moneyT(totalBudget)} • باقی‌مانده ${Persian.moneyT(remaining)}"
                        else "از ${Persian.moneyT(totalBudget)} • ${Persian.moneyT(-remaining)} بیشتر خرج شده",
                        color = if (remaining >= 0) JibColors.TextPrimary.copy(alpha = 0.8f) else JibColors.Expense,
                        fontSize = 11.sp
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    JibTextField(
                        value = totalInput,
                        onValueChange = { input ->
                            totalInput = if (input.isBlank()) "" else Persian.group(Persian.parseLong(input) ?: 0L)
                        },
                        placeholder = "سقف کل ماه (تومان)",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    PillButton(
                        text = "ذخیره",
                        onClick = { vm.setBudget(monthKey, 0L, Persian.parseLong(totalInput) ?: 0L) },
                        height = 52.dp,
                        fontSize = 13,
                        modifier = Modifier.width(76.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(20.dp))

        // ---------- سقف دسته‌ها ----------
        SectionTitle("سقف دسته‌ها")
        Spacer(Modifier.height(10.dp))
        if (categories.isEmpty()) {
            EmptyText("هنوز دسته‌ای نداری.")
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                categories.forEach { category ->
                    val limit = budgets.firstOrNull { it.yearMonth == monthKey && it.categoryId == category.id }?.amount ?: 0L
                    val spent = monthExpenses.filter { it.categoryId == category.id }.sumOf { it.amount }
                    JibCard(modifier = Modifier.fillMaxWidth(), onClick = { limitDialogCategory = category }) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircleIcon(icon = category.icon, size = 36.dp, iconSize = 16)
                                Spacer(Modifier.width(8.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(category.name, color = JibColors.TextPrimary, fontSize = 13.sp)
                                    Text(
                                        text = "خرج این ماه: ${Persian.moneyT(spent)}" +
                                            if (limit > 0L) " • سقف: ${Persian.moneyT(limit)}" else " • بدون سقف",
                                        color = JibColors.TextSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                                Text(
                                    text = if (limit > 0L) "تغییر" else "تعیین سقف",
                                    color = JibColors.AccentSoft,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (limit > 0L) {
                                Spacer(Modifier.height(8.dp))
                                ProgressBar(
                                    fraction = spent.toFloat() / limit.toFloat(),
                                    color = if (spent <= limit) JibColors.Accent else JibColors.Expense,
                                    height = 6.dp
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(22.dp))

        // ---------- هدف‌های پس‌انداز ----------
        SectionTitle(
            text = "هدف‌های پس‌انداز",
            trailing = {
                PillButton(
                    text = "+ هدف جدید",
                    onClick = { newGoalDialog = true },
                    height = 34.dp,
                    fontSize = 11,
                    background = JibColors.SurfaceHi,
                    contentColor = JibColors.TextPrimary,
                    borderColor = JibColors.Ring,
                    bold = false
                )
            }
        )
        Spacer(Modifier.height(10.dp))
        if (goals.isEmpty()) {
            EmptyText("هنوز هدفی تعیین نکرده‌ای.")
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                goals.forEach { goal ->
                    JibCard(modifier = Modifier.fillMaxWidth()) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("🎯", fontSize = 20.sp)
                                Spacer(Modifier.width(8.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(goal.title.ifBlank { "هدف" }, color = JibColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "${Persian.moneyT(goal.saved)} از ${Persian.moneyT(goal.target)}",
                                        color = JibColors.TextSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                                Text(
                                    text = if (goal.target > 0L) "${Persian.toFa(((goal.saved * 100) / goal.target).coerceIn(0, 100).toString())}٪" else "",
                                    color = JibColors.Saving,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            ProgressBar(
                                fraction = if (goal.target > 0L) goal.saved.toFloat() / goal.target.toFloat() else 0f,
                                color = JibColors.Saving,
                                height = 6.dp
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PillButton(
                                    text = "افزودن مبلغ",
                                    onClick = { goalDialog = goal },
                                    modifier = Modifier.weight(1f),
                                    height = 36.dp,
                                    fontSize = 11,
                                    background = JibColors.SurfaceHi,
                                    contentColor = JibColors.TextPrimary,
                                    borderColor = JibColors.Ring,
                                    bold = false
                                )
                                PillButton(
                                    text = "حذف",
                                    onClick = { deleteGoalTarget = goal },
                                    modifier = Modifier.width(70.dp),
                                    height = 36.dp,
                                    fontSize = 11,
                                    background = JibColors.Surface,
                                    contentColor = JibColors.TextSecondary,
                                    borderColor = JibColors.Divider,
                                    bold = false
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(28.dp))
    }

    // ---------- دیالوگ سقف دسته ----------
    val limitCategory = limitDialogCategory
    if (limitCategory != null) {
        val current = budgets.firstOrNull { it.yearMonth == monthKey && it.categoryId == limitCategory.id }?.amount ?: 0L
        AmountDialog(
            title = "سقف ${limitCategory.name} برای ${viewDate.formatMonthYear()}",
            hint = "برای حذف سقف، خالی بگذار.",
            initial = current,
            onDismiss = { limitDialogCategory = null },
            onConfirm = { amount ->
                vm.setBudget(monthKey, limitCategory.id, amount)
                limitDialogCategory = null
            }
        )
    }

    // ---------- دیالوگ افزودن به هدف ----------
    val goalTarget = goalDialog
    if (goalTarget != null) {
        AmountDialog(
            title = "افزودن به «${goalTarget.title}»",
            hint = "برای برداشت از هدف، عدد منفی وارد کن — فعلاً مبلغ مثبت اضافه می‌شود.",
            initial = 0L,
            onDismiss = { goalDialog = null },
            onConfirm = { amount ->
                vm.addToGoal(goalTarget, amount)
                goalDialog = null
            }
        )
    }

    // ---------- دیالوگ هدف جدید ----------
    if (newGoalDialog) {
        NewGoalDialog(
            onDismiss = { newGoalDialog = false },
            onSave = { title, target ->
                vm.saveGoal(SavingsGoalEntity(title = title, target = target, saved = 0L))
                newGoalDialog = false
            }
        )
    }

    // ---------- حذف هدف ----------
    if (deleteGoalTarget != null) {
        val target = deleteGoalTarget!!
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { deleteGoalTarget = null },
            containerColor = JibColors.SurfaceHi,
            title = { Text("حذف هدف", color = JibColors.TextPrimary, fontWeight = FontWeight.Bold) },
            text = { Text("هدف «${target.title}» حذف شود؟", color = JibColors.TextSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    vm.deleteGoal(target)
                    deleteGoalTarget = null
                }) { Text("حذف", color = JibColors.Expense, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { deleteGoalTarget = null }) { Text("انصراف", color = JibColors.TextSecondary) }
            }
        )
    }
}

@Composable
private fun AmountDialog(
    title: String,
    hint: String,
    initial: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    var text by remember { mutableStateOf(if (initial > 0L) Persian.group(initial) else "") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = JibColors.SurfaceHi,
        title = { Text(title, color = JibColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp) },
        text = {
            Column {
                Text(hint, color = JibColors.TextSecondary, fontSize = 11.sp)
                Spacer(Modifier.height(8.dp))
                JibTextField(
                    value = text,
                    onValueChange = { input ->
                        text = if (input.isBlank()) "" else Persian.group(Persian.parseLong(input) ?: 0L)
                    },
                    placeholder = "مبلغ (تومان)",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(Persian.parseLong(text) ?: 0L) }) {
                Text("ذخیره", color = JibColors.AccentSoft, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف", color = JibColors.TextSecondary) }
        }
    )
}

@Composable
private fun NewGoalDialog(onDismiss: () -> Unit, onSave: (String, Long) -> Unit) {
    var title by remember { mutableStateOf("") }
    var targetText by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = JibColors.SurfaceHi,
        title = { Text("هدف جدید", color = JibColors.TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column {
                JibTextField(
                    value = title,
                    onValueChange = { title = it },
                    placeholder = "مثلاً سفر شمال",
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                JibTextField(
                    value = targetText,
                    onValueChange = { input ->
                        targetText = if (input.isBlank()) "" else Persian.group(Persian.parseLong(input) ?: 0L)
                    },
                    placeholder = "مبلغ هدف (تومان)",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(error ?: "", color = JibColors.Expense, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val target = Persian.parseLong(targetText) ?: 0L
                if (title.isBlank() || target <= 0L) {
                    error = "عنوان و مبلغ هدف را وارد کن."
                } else {
                    onSave(title.trim(), target)
                }
            }) { Text("افزودن", color = JibColors.AccentSoft, fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف", color = JibColors.TextSecondary) }
        }
    )
}
