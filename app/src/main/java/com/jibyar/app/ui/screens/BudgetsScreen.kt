package com.jibyar.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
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
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jibyar.app.core.BudgetCalculator
import com.jibyar.app.core.BudgetLevel
import com.jibyar.app.core.JalaliCalendar
import com.jibyar.app.core.JalaliDate
import com.jibyar.app.core.Persian
import com.jibyar.app.data.BudgetEntity
import com.jibyar.app.data.BudgetPeriod
import com.jibyar.app.data.CategoryEntity
import com.jibyar.app.ui.MainViewModel
import com.jibyar.app.ui.components.BadgeChip
import com.jibyar.app.ui.components.ConfirmDialog
import com.jibyar.app.ui.components.EmptyText
import com.jibyar.app.ui.components.JibCard
import com.jibyar.app.ui.components.JibChip
import com.jibyar.app.ui.components.JibHeader
import com.jibyar.app.ui.components.JibText as Text
import com.jibyar.app.ui.components.JibTextField
import com.jibyar.app.ui.components.PillButton
import com.jibyar.app.ui.components.ProgressBar
import com.jibyar.app.ui.theme.JibColors

/**
 * صفحه‌ی مستقل «بودجه‌بندی پیشرفته» (نسخه‌ی 1.4.0 — از «بیشتر»):
 * - هر بودجه می‌تواند یک دسته، چند دسته‌ی منتخب (با انتخابگر چندگانه) یا «همه‌ی هزینه‌ها» باشد.
 * - نوار پیشرفت رنگی: سبز/فیروزه‌ای (امن) → کهربایی (هشدار ≥ warnPercent) → قرمز (عبور از 100٪)
 * - نمایش باقی‌مانده و خرج روزانه‌ی مجاز تا پایان ماه
 * - افزودن/ویرایش/حذف/روشن-خاموش کردن بودجه
 */
@Composable
fun BudgetsScreen(vm: MainViewModel, onBack: () -> Unit) {
    val plans by vm.budgetPlans.collectAsStateWithLifecycle()
    val transactions by vm.transactions.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val categoryMap = remember(categories) { categories.associateBy { it.id } }

    val today = remember { JalaliDate.today() }
    val monthKey = today.monthKey()
    val daysLeft = RememberedDaysLeft(today)

    var editorOpen by remember { mutableStateOf(false) }
    var editorTarget by remember { mutableStateOf<BudgetEntity?>(null) }
    var deleteTarget by remember { mutableStateOf<BudgetEntity?>(null) }

    val monthExpenseTotal = remember(transactions, monthKey) {
        transactions.filter { it.type == com.jibyar.app.data.TxType.EXPENSE && it.dateJalali.startsWith(monthKey) }.sumOf { it.amount }
    }

    val orderedPlans = remember(plans) { plans.sortedBy { it.createdAt } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        JibHeader(title = "بودجه‌بندی", showBack = true, onBack = onBack)

        Spacer(Modifier.height(8.dp))

        JibCard(modifier = Modifier.fillMaxWidth(), color = JibColors.Hero, borderColor = JibColors.HeroBorder) {
            Column(Modifier.fillMaxWidth()) {
                Text(
                    "هزینه‌ی ${JalaliCalendar.monthName(today.month)} ${today.year}",
                    color = JibColors.TextPrimary.copy(alpha = 0.85f),
                    fontSize = 12.sp
                )
                Spacer(Modifier.height(4.dp))
                Text(Persian.moneyT(monthExpenseTotal), color = JibColors.Expense, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(4.dp))
                Text(
                    "$daysLeft روز تا پایان ماه • بودجه‌ها روی هزینه‌های فعال همین ماه حساب می‌شوند",
                    color = JibColors.TextPrimary.copy(alpha = 0.62f),
                    fontSize = 10.sp
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        PillButton(
            text = "بودجه‌ی جدید",
            onClick = {
                editorTarget = null
                editorOpen = true
            },
            modifier = Modifier.fillMaxWidth(),
            height = 46.dp,
            fontSize = 14
        )

        Spacer(Modifier.height(14.dp))

        if (orderedPlans.isEmpty()) {
            EmptyText(
                "هنوز بودجه‌ای نساخته‌ای. یک بودجه برای یک دسته، چند دسته‌ی منتخب یا همه‌ی هزینه‌ها بساز تا خرج ماه را کنترل کنی."
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                orderedPlans.forEach { plan ->
                    val progress = remember(plan, transactions, categories, monthKey) {
                        BudgetCalculator.progress(plan, transactions, categories, monthKey, daysLeft)
                    }
                    BudgetCard(
                        progress = progress,
                        categoryLabel = categoryLabel(plan.categoryIdsCsv, categoryMap),
                        onEdit = {
                            editorTarget = plan
                            editorOpen = true
                        },
                        onToggleEnabled = { vm.setBudgetPlanEnabled(plan, !plan.enabled) },
                        onDelete = { deleteTarget = plan }
                    )
                }
            }
        }

        Spacer(Modifier.height(28.dp))
    }

    if (editorOpen) {
        BudgetEditorDialog(
            existing = editorTarget,
            categories = categories,
            onDismiss = { editorOpen = false },
            onSave = { plan ->
                vm.saveBudgetPlan(plan) { }
                editorOpen = false
            }
        )
    }

    val target = deleteTarget
    if (target != null) {
        ConfirmDialog(
            title = "حذف بودجه",
            text = "بودجه‌ی «${target.name}» حذف شود؟",
            confirmText = "حذف",
            confirmColor = JibColors.Expense,
            onConfirm = {
                vm.deleteBudgetPlan(target)
                deleteTarget = null
            },
            onDismiss = { deleteTarget = null }
        )
    }
}

@Composable
private fun RememberedDaysLeft(today: JalaliDate): Int =
    remember(today.year, today.month, today.day) { BudgetCalculator.daysLeftInMonth(today) }

private fun categoryLabel(csv: String, categoryMap: Map<Long, CategoryEntity>): String {
    val ids = BudgetCalculator.parseCategoryIds(csv)
    if (ids.isEmpty()) return "همه‌ی هزینه‌ها"
    val names = ids.mapNotNull { categoryMap[it]?.name }
    return if (names.isEmpty()) "همه‌ی هزینه‌ها" else names.joinToString("، ")
}

@Composable
private fun BudgetCard(
    progress: com.jibyar.app.core.BudgetProgress,
    categoryLabel: String,
    onEdit: () -> Unit,
    onToggleEnabled: () -> Unit,
    onDelete: () -> Unit
) {
    val budget = progress.budget
    val levelColor = when (progress.level) {
        BudgetLevel.SAFE -> JibColors.Income
        BudgetLevel.WARNING -> JibColors.Warning
        BudgetLevel.EXCEEDED -> JibColors.Expense
    }
    val percent = (progress.fraction * 100f).toInt()
    val alpha = if (budget.enabled) 1f else 0.55f

    JibCard(
        modifier = Modifier.fillMaxWidth(),
        borderColor = if (budget.enabled) levelColor.copy(alpha = 0.35f) else JibColors.Divider,
        onClick = onEdit
    ) {
        Column(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = budget.name.ifBlank { "بودجه" },
                        color = JibColors.TextPrimary.copy(alpha = alpha),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = categoryLabel,
                        color = JibColors.TextSecondary.copy(alpha = alpha),
                        fontSize = 11.sp,
                        maxLines = 1
                    )
                }
                Spacer(Modifier.width(6.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "$percent٪",
                        color = levelColor.copy(alpha = alpha),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    BadgeChip(
                        text = when {
                            !budget.enabled -> "خاموش"
                            progress.level == BudgetLevel.EXCEEDED -> "عبور از سقف"
                            progress.level == BudgetLevel.WARNING -> "هشدار"
                            else -> "امن"
                        },
                        color = if (budget.enabled) levelColor else JibColors.TextSecondary
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            ProgressBar(
                fraction = progress.fraction,
                color = levelColor.copy(alpha = alpha),
                height = 9.dp
            )
            Spacer(Modifier.height(8.dp))

            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "${Persian.moneyT(progress.spent)} از ${Persian.moneyT(progress.limit)}",
                    color = JibColors.TextSecondary.copy(alpha = alpha),
                    fontSize = 11.sp,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = if (progress.remaining >= 0L) "باقی‌مانده ${Persian.moneyT(progress.remaining)}"
                    else "${Persian.moneyT(-progress.remaining)} بیشتر",
                    color = levelColor.copy(alpha = alpha),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            if (progress.remaining > 0L) {
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "خرج روزانه‌ی مجاز تا پایان ماه: ${Persian.moneyT(progress.dailyAllowance)} • هشدار در ${budget.warnPercent}٪",
                    color = JibColors.TextSecondary.copy(alpha = alpha),
                    fontSize = 10.sp
                )
            }

            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                PillButton(
                    text = if (budget.enabled) "خاموش کردن" else "روشن کردن",
                    onClick = onToggleEnabled,
                    modifier = Modifier.weight(1.4f),
                    height = 36.dp,
                    fontSize = 11,
                    background = JibColors.SurfaceHi,
                    contentColor = JibColors.TextPrimary,
                    borderColor = JibColors.Ring,
                    bold = false
                )
                PillButton(
                    text = "ویرایش",
                    onClick = onEdit,
                    modifier = Modifier.weight(1f),
                    height = 36.dp,
                    fontSize = 11,
                    background = JibColors.SurfaceHi,
                    contentColor = JibColors.AccentSoft,
                    borderColor = JibColors.Ring,
                    bold = false
                )
                PillButton(
                    text = "حذف",
                    onClick = onDelete,
                    modifier = Modifier.width(58.dp),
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BudgetEditorDialog(
    existing: BudgetEntity?,
    categories: List<CategoryEntity>,
    onDismiss: () -> Unit,
    onSave: (BudgetEntity) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var limitDigits by remember { mutableStateOf(existing?.limitAmount?.toString() ?: "") }
    var selectedIds by remember {
        mutableStateOf(BudgetCalculator.parseCategoryIds(existing?.categoryIdsCsv ?: ""))
    }
    var warnPercent by remember { mutableStateOf(existing?.warnPercent ?: 80) }
    var enabled by remember { mutableStateOf(existing?.enabled ?: true) }
    var message by remember { mutableStateOf<String?>(null) }

    val categoryMap = remember(categories) { categories.associateBy { it.id } }
    val warnOptions = listOf(50, 60, 70, 75, 80, 85, 90, 95)

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(22.dp), color = JibColors.SurfaceHi, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 660.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                Text(
                    if (existing == null) "بودجه‌ی جدید" else "ویرایش بودجه",
                    color = JibColors.TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(12.dp))

                JibTextField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = "نام بودجه — مثلاً خرج خوراک",
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))

                JibTextField(
                    value = if (limitDigits.isEmpty()) "" else Persian.money(limitDigits.toLongOrNull() ?: 0L),
                    onValueChange = { input -> limitDigits = Persian.toEn(input).filter { it.isDigit() }.take(12) },
                    placeholder = "سقف بودجه‌ی ماهانه (تومان)",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(12.dp))
                Text("دسته‌های منتخب (می‌توانی چند تا انتخاب کنی یا هیچ‌کدام = همه‌ی هزینه‌ها)", color = JibColors.TextSecondary, fontSize = 11.sp, lineHeight = 18.sp)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    JibChip(
                        text = "همه‌ی هزینه‌ها",
                        selected = selectedIds.isEmpty(),
                        onClick = { selectedIds = emptySet() }
                    )
                    categories.forEach { cat ->
                        val parent = cat.parentId?.let { categoryMap[it] }
                        val selected = cat.id in selectedIds
                        JibChip(
                            text = if (parent != null) "↳ ${cat.name}" else cat.name,
                            selected = selected,
                            onClick = {
                                selectedIds = if (selected) selectedIds - cat.id else selectedIds + cat.id
                            }
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text("هشدار در چه درصدی؟", color = JibColors.TextSecondary, fontSize = 11.sp)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    warnOptions.forEach { option ->
                        JibChip(
                            text = "$option٪",
                            selected = warnPercent == option,
                            onClick = { warnPercent = option }
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(JibColors.Surface)
                        .clickable { enabled = !enabled }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("بودجه فعال باشد", color = JibColors.TextPrimary, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (enabled) JibColors.Income else JibColors.SurfaceHi)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (enabled) "روشن" else "خاموش",
                            color = if (enabled) Color(0xFF12251B) else JibColors.TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (message != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(message ?: "", color = JibColors.Expense, fontSize = 12.sp)
                }

                Spacer(Modifier.height(14.dp))
                PillButton(
                    text = "ذخیره",
                    onClick = {
                        val limit = limitDigits.toLongOrNull() ?: 0L
                        if (limit <= 0L) {
                            message = "سقف بودجه را وارد کن."
                        } else {
                            val autoName = if (selectedIds.isEmpty()) "همه‌ی هزینه‌ها"
                            else selectedIds.mapNotNull { categoryMap[it]?.name }.joinToString("، ").ifBlank { "بودجه" }
                            onSave(
                                BudgetEntity(
                                    id = existing?.id ?: 0L,
                                    name = name.trim().ifBlank { autoName },
                                    limitAmount = limit,
                                    categoryIdsCsv = selectedIds.sorted().joinToString(","),
                                    warnPercent = warnPercent,
                                    period = existing?.period ?: BudgetPeriod.MONTHLY,
                                    enabled = enabled,
                                    createdAt = existing?.createdAt ?: System.currentTimeMillis()
                                )
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    height = 48.dp,
                    fontSize = 14
                )
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    TextButton(onClick = onDismiss) {
                        Text("انصراف", color = JibColors.TextSecondary, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}
