package com.jibyar.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import com.jibyar.app.core.DebtAndCheckLogic
import com.jibyar.app.core.DebtFilter
import com.jibyar.app.core.JalaliDate
import com.jibyar.app.core.Persian
import com.jibyar.app.data.DebtEntity
import com.jibyar.app.data.DebtStatus
import com.jibyar.app.ui.MainViewModel
import com.jibyar.app.ui.components.BadgeChip
import com.jibyar.app.ui.components.ConfirmDialog
import com.jibyar.app.ui.components.EmptyText
import com.jibyar.app.ui.components.HeroCard
import com.jibyar.app.ui.components.JalaliDateRow
import com.jibyar.app.ui.components.JibCard
import com.jibyar.app.ui.components.JibChip
import com.jibyar.app.ui.components.JibHeader
import com.jibyar.app.ui.components.JibTextField
import com.jibyar.app.ui.components.JibText as Text
import com.jibyar.app.ui.components.PillButton
import com.jibyar.app.ui.components.SectionTitle
import com.jibyar.app.ui.components.typeLabel
import com.jibyar.app.ui.theme.JibColors

/**
 * صفحه‌ی «مدیریت طلب و بدهی» نسخه‌ی 1.4.0:
 * - کارت خلاصه: مجموع طلب (سبز)، مجموع بدهی (صورتی/قرمز) و تراز خالص
 * - تب‌های فیلتر: همه / طلب / بدهی / تسویه‌شده
 * - افزودن و ویرایش، پرداخت جزئی، تسویه‌ی سریع و حذف با تأیید
 * - سررسید اختیاری با یادآوری محلی
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DebtsScreen(vm: MainViewModel, onBack: () -> Unit) {
    val debts by vm.debts.collectAsStateWithLifecycle()
    var filter by remember { mutableStateOf(DebtFilter.ALL) }
    var editorOpen by remember { mutableStateOf(false) }
    var editorTarget by remember { mutableStateOf<DebtEntity?>(null) }
    var deleteTarget by remember { mutableStateOf<DebtEntity?>(null) }
    var paymentTarget by remember { mutableStateOf<DebtEntity?>(null) }

    val summary = remember(debts) { DebtAndCheckLogic.summary(debts) }
    val shown = remember(debts, filter) { DebtAndCheckLogic.filter(debts, filter) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        JibHeader(title = "طلب و بدهی", showBack = true, onBack = onBack)

        Spacer(Modifier.height(8.dp))

        // ---------- کارت خلاصه ----------
        HeroCard(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth()) {
                Text("تراز خالص", color = JibColors.TextPrimary.copy(alpha = 0.8f), fontSize = 12.sp)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = (if (summary.net >= 0) "+" else "−") + Persian.moneyT(kotlin.math.abs(summary.net)),
                    color = if (summary.net >= 0) JibColors.Income else JibColors.Expense,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SummaryBox(
                        label = "مجموع طلب",
                        value = Persian.moneyT(summary.totalCredit),
                        color = JibColors.Income,
                        modifier = Modifier.weight(1f)
                    )
                    SummaryBox(
                        label = "مجموع بدهی",
                        value = Persian.moneyT(summary.totalDebt),
                        color = JibColors.Expense,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "${summary.openCount} مورد باز • ${summary.settledCount} تسویه‌شده",
                    color = JibColors.TextPrimary.copy(alpha = 0.65f),
                    fontSize = 11.sp
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // ---------- تب‌های فیلتر ----------
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            DebtFilter.entries.forEach { option ->
                JibChip(text = option.label, selected = filter == option, onClick = { filter = option })
            }
        }

        Spacer(Modifier.height(12.dp))

        PillButton(
            text = "افزودن طلب یا بدهی جدید",
            onClick = {
                editorTarget = null
                editorOpen = true
            },
            modifier = Modifier.fillMaxWidth(),
            height = 46.dp,
            fontSize = 14
        )

        Spacer(Modifier.height(16.dp))

        if (shown.isEmpty()) {
            EmptyText(
                when (filter) {
                    DebtFilter.SETTLED -> "هنوز موردی تسویه نشده."
                    else -> "هنوز موردی ثبت نشده. طلب‌ها و بدهی‌هایت را اینجا نگه دار."
                }
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                shown.forEach { debt ->
                    DebtCard(
                        debt = debt,
                        onEdit = {
                            editorTarget = debt
                            editorOpen = true
                        },
                        onPay = { paymentTarget = debt },
                        onToggleSettled = { vm.setDebtSettled(debt, !(debt.settled || debt.status == DebtStatus.SETTLED)) },
                        onDelete = { deleteTarget = debt }
                    )
                }
            }
        }

        Spacer(Modifier.height(28.dp))
    }

    if (editorOpen) {
        DebtEditorDialog(
            existing = editorTarget,
            onDismiss = { editorOpen = false },
            onSave = { debt ->
                vm.saveDebt(debt) { }
                editorOpen = false
            },
            onDelete = { debt ->
                vm.deleteDebt(debt)
                editorOpen = false
            }
        )
    }

    val payDebt = paymentTarget
    if (payDebt != null) {
        DebtPaymentDialog(
            debt = payDebt,
            onDismiss = { paymentTarget = null },
            onPay = { amount ->
                vm.addDebtPayment(payDebt, amount)
                paymentTarget = null
            }
        )
    }

    val target = deleteTarget
    if (target != null) {
        ConfirmDialog(
            title = "حذف مورد",
            text = "«${target.title.ifBlank { "بدون نام" }}» حذف شود؟",
            confirmText = "حذف",
            confirmColor = JibColors.Expense,
            onConfirm = {
                vm.deleteDebt(target)
                deleteTarget = null
            },
            onDismiss = { deleteTarget = null }
        )
    }
}

@Composable
private fun SummaryBox(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.07f))
            .padding(horizontal = 10.dp, vertical = 9.dp)
    ) {
        Text(label, color = JibColors.TextPrimary.copy(alpha = 0.75f), fontSize = 11.sp)
        Spacer(Modifier.height(3.dp))
        Text(value, color = color, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun DebtCard(
    debt: DebtEntity,
    onEdit: () -> Unit,
    onPay: () -> Unit,
    onToggleSettled: () -> Unit,
    onDelete: () -> Unit
) {
    val settled = debt.settled || debt.status == DebtStatus.SETTLED
    val color = if (debt.isCredit) JibColors.Income else JibColors.Expense
    val remaining = DebtAndCheckLogic.remaining(debt)
    JibCard(
        modifier = Modifier.fillMaxWidth(),
        borderColor = if (settled) JibColors.Divider else JibColors.Ring,
        onClick = onEdit
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = debt.title.ifBlank { "بدون نام" },
                        color = if (settled) JibColors.TextSecondary else JibColors.TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        BadgeChip(
                            text = if (debt.isCredit) "طلب از دیگران" else "بدهی به دیگران",
                            color = if (settled) JibColors.TextSecondary else color
                        )
                        BadgeChip(
                            text = when (debt.status) {
                                DebtStatus.SETTLED -> "تسویه‌شده"
                                DebtStatus.PARTIAL -> "پرداخت جزئی"
                                else -> "باز"
                            },
                            color = when (debt.status) {
                                DebtStatus.SETTLED -> JibColors.Income
                                DebtStatus.PARTIAL -> JibColors.Warning
                                else -> JibColors.TextSecondary
                            }
                        )
                    }
                }
                Spacer(Modifier.width(6.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = Persian.moneyT(if (settled) debt.amount else remaining),
                        color = if (settled) JibColors.TextSecondary else color,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (debt.paidAmount > 0L && !settled) {
                        Text(
                            text = "پرداخت‌شده: ${Persian.money(debt.paidAmount)}",
                            color = JibColors.TextSecondary,
                            fontSize = 10.sp
                        )
                    }
                }
            }

            Spacer(Modifier.height(6.dp))
            val dueText = debt.dueTimestamp?.let { "• سررسید: ${JalaliDate.fromMillis(it).formatDayMonth()}" } ?: ""
            val meta = buildString {
                if (debt.note.isNotBlank()) append(debt.note)
                if (dueText.isNotEmpty()) {
                    if (isNotEmpty()) append(" ")
                    append(dueText)
                }
            }
            if (meta.isNotBlank()) {
                Text(meta, color = JibColors.TextSecondary, fontSize = 11.sp, maxLines = 2)
                Spacer(Modifier.height(6.dp))
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                if (!settled) {
                    PillButton(
                        text = "پرداخت",
                        onClick = onPay,
                        modifier = Modifier.weight(1f),
                        height = 36.dp,
                        fontSize = 11,
                        background = JibColors.SurfaceHi,
                        contentColor = color,
                        borderColor = color.copy(alpha = 0.45f),
                        bold = false
                    )
                    PillButton(
                        text = "تسویه‌ی کامل",
                        onClick = onToggleSettled,
                        modifier = Modifier.weight(1.2f),
                        height = 36.dp,
                        fontSize = 11,
                        background = JibColors.Accent,
                        contentColor = Color.White,
                        bold = true
                    )
                } else {
                    PillButton(
                        text = "برگشت به تسویه‌نشده",
                        onClick = onToggleSettled,
                        modifier = Modifier.weight(1.6f),
                        height = 36.dp,
                        fontSize = 11,
                        background = JibColors.SurfaceHi,
                        contentColor = JibColors.TextSecondary,
                        borderColor = JibColors.Ring,
                        bold = false
                    )
                }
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

@Composable
private fun DebtPaymentDialog(
    debt: DebtEntity,
    onDismiss: () -> Unit,
    onPay: (Long) -> Unit
) {
    val remaining = DebtAndCheckLogic.remaining(debt)
    var digits by remember(debt.id) { mutableStateOf("") }
    val parsed = digits.toLongOrNull() ?: 0L
    val payment = parsed.coerceIn(0L, remaining)

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(22.dp), color = JibColors.SurfaceHi, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text("پرداخت «${debt.title.ifBlank { "بدون نام" }}»", color = JibColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "باقی‌مانده: ${Persian.moneyT(remaining)} از ${Persian.moneyT(debt.amount)}",
                    color = JibColors.TextSecondary,
                    fontSize = 12.sp
                )
                Spacer(Modifier.height(10.dp))
                JibTextField(
                    value = if (digits.isEmpty()) "" else Persian.money(digits.toLongOrNull() ?: 0L),
                    onValueChange = { input ->
                        digits = Persian.toEn(input).filter { it.isDigit() }.take(12)
                    },
                    placeholder = "مبلغ پرداخت (تومان)",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PillButton(
                        text = "نصف",
                        onClick = { digits = (remaining / 2).toString() },
                        modifier = Modifier.weight(1f),
                        height = 38.dp,
                        fontSize = 12,
                        background = JibColors.Surface,
                        contentColor = JibColors.TextPrimary,
                        borderColor = JibColors.Ring,
                        bold = false
                    )
                    PillButton(
                        text = "کل مبلغ",
                        onClick = { digits = remaining.toString() },
                        modifier = Modifier.weight(1f),
                        height = 38.dp,
                        fontSize = 12,
                        background = JibColors.Surface,
                        contentColor = JibColors.TextPrimary,
                        borderColor = JibColors.Ring,
                        bold = false
                    )
                }
                Spacer(Modifier.height(12.dp))
                PillButton(
                    text = if (payment > 0L) "ثبت پرداخت ${Persian.moneyT(payment)}" else "مبلغ را وارد کن",
                    onClick = { if (payment > 0L) onPay(payment) },
                    enabled = payment > 0L,
                    modifier = Modifier.fillMaxWidth(),
                    height = 46.dp,
                    fontSize = 13
                )
                Spacer(Modifier.height(4.dp))
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    TextButton(onClick = onDismiss) {
                        Text("انصراف", color = JibColors.TextSecondary, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun DebtEditorDialog(
    existing: DebtEntity?,
    onDismiss: () -> Unit,
    onSave: (DebtEntity) -> Unit,
    onDelete: (DebtEntity) -> Unit
) {
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var amountDigits by remember { mutableStateOf(existing?.amount?.toString() ?: "") }
    var isCredit by remember { mutableStateOf(existing?.isCredit ?: true) }
    var note by remember { mutableStateOf(existing?.note ?: "") }
    var hasDue by remember { mutableStateOf(existing?.dueTimestamp != null) }
    var dueDate by remember {
        mutableStateOf(existing?.dueTimestamp?.let { JalaliDate.fromMillis(it) } ?: JalaliDate.today())
    }
    var message by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = JibColors.SurfaceHi,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 640.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                Text(
                    if (existing == null) "طلب / بدهی جدید" else "ویرایش مورد",
                    color = JibColors.TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(12.dp))

                JibTextField(
                    value = title,
                    onValueChange = { title = it },
                    placeholder = "نام طرف حساب — مثلاً علی",
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))

                JibTextField(
                    value = if (amountDigits.isEmpty()) "" else Persian.money(amountDigits.toLongOrNull() ?: 0L),
                    onValueChange = { input -> amountDigits = Persian.toEn(input).filter { it.isDigit() }.take(12) },
                    placeholder = "مبلغ (تومان)",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(JibColors.Surface)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(true to "طلب از دیگران", false to "بدهی به دیگران").forEach { (value, label) ->
                        val active = isCredit == value
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) JibColors.Accent else Color.Transparent)
                                .clickable {
                                    isCredit = value
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                color = if (active) Color.White else JibColors.TextSecondary,
                                fontSize = 12.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))

                // ---------- سررسید اختیاری ----------
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(JibColors.Surface)
                        .clickable { hasDue = !hasDue }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "سررسید دارد (یادآوری محلی)",
                        color = JibColors.TextPrimary,
                        fontSize = 13.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (hasDue) JibColors.Income else JibColors.SurfaceHi)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (hasDue) "روشن" else "خاموش",
                            color = if (hasDue) Color(0xFF12251B) else JibColors.TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                if (hasDue) {
                    Spacer(Modifier.height(8.dp))
                    JalaliDateRow(date = dueDate, onChange = { dueDate = it })
                }
                Spacer(Modifier.height(10.dp))

                JibTextField(
                    value = note,
                    onValueChange = { note = it },
                    placeholder = "یادداشت (اختیاری)",
                    modifier = Modifier.fillMaxWidth()
                )

                if (existing != null && existing.paidAmount > 0L) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "تا حالا ${Persian.moneyT(existing.paidAmount)} از ${Persian.moneyT(existing.amount)} پرداخت شده.",
                        color = JibColors.TextSecondary,
                        fontSize = 11.sp
                    )
                }

                if (message != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(message ?: "", color = JibColors.Expense, fontSize = 12.sp)
                }

                Spacer(Modifier.height(14.dp))

                PillButton(
                    text = "ذخیره",
                    onClick = {
                        val amount = amountDigits.toLongOrNull() ?: 0L
                        if (title.isBlank()) message = "نام طرف حساب را وارد کن."
                        else if (amount <= 0L) message = "مبلغ را وارد کن."
                        else {
                            val paid = existing?.paidAmount ?: 0L
                            val normalizedPaid = paid.coerceAtMost(amount)
                            val status = DebtAndCheckLogic.statusFor(amount, normalizedPaid)
                            onSave(
                                DebtEntity(
                                    id = existing?.id ?: 0L,
                                    title = title.trim(),
                                    amount = amount,
                                    direction = if (isCredit) "owedToMe" else "iOwe",
                                    note = note.trim(),
                                    dateJalali = existing?.dateJalali ?: JalaliDate.today().iso(),
                                    settled = status == DebtStatus.SETTLED,
                                    createdAt = existing?.createdAt ?: System.currentTimeMillis(),
                                    paidAmount = normalizedPaid,
                                    isCredit = isCredit,
                                    dueTimestamp = if (hasDue) dueDate.toMillis(9, 0) else null,
                                    status = status
                                )
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    height = 48.dp,
                    fontSize = 14
                )

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    if (existing != null) {
                        TextButton(onClick = { confirmDelete = true }) {
                            Text("حذف مورد", color = JibColors.TextSecondary, fontSize = 12.sp)
                        }
                    } else {
                        Spacer(Modifier.height(1.dp))
                    }
                    TextButton(onClick = onDismiss) {
                        Text("انصراف", color = JibColors.TextSecondary, fontSize = 12.sp)
                    }
                }
            }
        }
    }

    if (confirmDelete && existing != null) {
        ConfirmDialog(
            title = "حذف مورد",
            text = "«${existing.title}» حذف شود؟",
            confirmText = "حذف",
            confirmColor = JibColors.Expense,
            onConfirm = {
                confirmDelete = false
                onDelete(existing)
            },
            onDismiss = { confirmDelete = false }
        )
    }
}
