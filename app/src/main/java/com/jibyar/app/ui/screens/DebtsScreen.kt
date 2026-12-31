package com.jibyar.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import com.jibyar.app.ui.components.JibText as Text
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
import com.jibyar.app.core.JalaliDate
import com.jibyar.app.core.Persian
import com.jibyar.app.data.DebtDirection
import com.jibyar.app.data.DebtEntity
import com.jibyar.app.ui.MainViewModel
import com.jibyar.app.ui.components.ConfirmDialog
import com.jibyar.app.ui.components.EmptyText
import com.jibyar.app.ui.components.JalaliDateRow
import com.jibyar.app.ui.components.JibCard
import com.jibyar.app.ui.components.JibHeader
import com.jibyar.app.ui.components.JibTextField
import com.jibyar.app.ui.components.PillButton
import com.jibyar.app.ui.theme.JibColors

@Composable
fun DebtsScreen(vm: MainViewModel, onBack: () -> Unit) {
    val debts by vm.debts.collectAsStateWithLifecycle()
    var editorOpen by remember { mutableStateOf(false) }
    var editorTarget by remember { mutableStateOf<DebtEntity?>(null) }
    var deleteTarget by remember { mutableStateOf<DebtEntity?>(null) }

    val owedToMe = debts.filter { !it.settled && it.direction == DebtDirection.OWED_TO_ME }.sumOf { it.amount }
    val iOwe = debts.filter { !it.settled && it.direction == DebtDirection.I_OWE }.sumOf { it.amount }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        JibHeader(title = "دنگ و قرض", showBack = true, onBack = onBack)

        Spacer(Modifier.height(10.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            JibCard(modifier = Modifier.weight(1f), color = JibColors.Surface) {
                Column {
                    Text("طلب من", color = JibColors.TextSecondary, fontSize = 11.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(Persian.moneyT(owedToMe), color = JibColors.Income, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }
            JibCard(modifier = Modifier.weight(1f), color = JibColors.Surface) {
                Column {
                    Text("بدهی من", color = JibColors.TextSecondary, fontSize = 11.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(Persian.moneyT(iOwe), color = JibColors.Expense, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        PillButton(
            text = "افزودن مورد جدید",
            onClick = {
                editorTarget = null
                editorOpen = true
            },
            modifier = Modifier.fillMaxWidth(),
            height = 46.dp,
            fontSize = 14
        )

        Spacer(Modifier.height(16.dp))

        if (debts.isEmpty()) {
            EmptyText("هنوز موردی ثبت نشده. دنگ‌ها و قرض‌هایت را اینجا نگه دار.")
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                debts.forEach { debt ->
                    val positive = debt.direction == DebtDirection.OWED_TO_ME
                    val directionColor = if (positive) JibColors.Income else JibColors.Expense
                    JibCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = if (debt.settled) JibColors.Divider else JibColors.Ring,
                        onClick = {
                            editorTarget = debt
                            editorOpen = true
                        }
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = debt.title.ifBlank { "بدون عنوان" },
                                        color = if (debt.settled) JibColors.TextSecondary else JibColors.TextPrimary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = buildString {
                                            append(if (positive) "طلب من" else "بدهی من")
                                            if (debt.settled) append(" • تسویه‌شده ✓")
                                            val d = JalaliDate.fromIso(debt.dateJalali)
                                            if (d != null) append(" • ${d.formatDayMonth()}")
                                            if (debt.note.isNotBlank()) append(" • ${debt.note}")
                                        },
                                        color = if (debt.settled) JibColors.TextSecondary else directionColor,
                                        fontSize = 11.sp,
                                        maxLines = 1
                                    )
                                }
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = Persian.moneyT(debt.amount),
                                    color = if (debt.settled) JibColors.TextSecondary else directionColor,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PillButton(
                                    text = if (debt.settled) "برگشت به تسویه‌نشده" else "تسویه شد",
                                    onClick = { vm.setDebtSettled(debt, !debt.settled) },
                                    modifier = Modifier.weight(1f),
                                    height = 36.dp,
                                    fontSize = 11,
                                    background = if (debt.settled) JibColors.SurfaceHi else JibColors.Accent,
                                    contentColor = if (debt.settled) JibColors.TextSecondary else Color.White,
                                    borderColor = if (debt.settled) JibColors.Ring else null,
                                    bold = !debt.settled
                                )
                                PillButton(
                                    text = "حذف",
                                    onClick = { deleteTarget = debt },
                                    modifier = Modifier.width(64.dp),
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

    if (editorOpen) {
        DebtEditorDialog(
            existing = editorTarget,
            onDismiss = { editorOpen = false },
            onSave = { debt ->
                vm.saveDebt(debt)
                editorOpen = false
            },
            onDelete = { debt ->
                vm.deleteDebt(debt)
                editorOpen = false
            }
        )
    }

    if (deleteTarget != null) {
        val target = deleteTarget!!
        ConfirmDialog(
            title = "حذف مورد",
            text = "«${target.title}» حذف شود؟",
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
private fun DebtEditorDialog(
    existing: DebtEntity?,
    onDismiss: () -> Unit,
    onSave: (DebtEntity) -> Unit,
    onDelete: (DebtEntity) -> Unit
) {
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var amountDigits by remember { mutableStateOf(existing?.amount?.toString() ?: "") }
    var direction by remember { mutableStateOf(existing?.direction ?: DebtDirection.OWED_TO_ME) }
    var note by remember { mutableStateOf(existing?.note ?: "") }
    var date by remember { mutableStateOf(JalaliDate.fromIso(existing?.dateJalali ?: "") ?: JalaliDate.today()) }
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
                    if (existing == null) "مورد جدید" else "ویرایش مورد",
                    color = JibColors.TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(12.dp))

                JibTextField(
                    value = title,
                    onValueChange = { title = it },
                    placeholder = "مثلاً علی — دنگ شام",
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
                    listOf(DebtDirection.OWED_TO_ME to "طلب من (به من بدهکاره)", DebtDirection.I_OWE to "بدهی من (من بدهکارم)").forEach { (value, label) ->
                        val active = direction == value
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) JibColors.Accent else Color.Transparent)
                                .clickable { direction = value },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                color = if (active) Color.White else JibColors.TextSecondary,
                                fontSize = 11.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))

                Text("تاریخ", color = JibColors.TextSecondary, fontSize = 11.sp)
                Spacer(Modifier.height(4.dp))
                JalaliDateRow(date = date, onChange = { date = it })
                Spacer(Modifier.height(10.dp))

                JibTextField(
                    value = note,
                    onValueChange = { note = it },
                    placeholder = "یادداشت (اختیاری)",
                    modifier = Modifier.fillMaxWidth()
                )

                if (message != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(message ?: "", color = JibColors.Expense, fontSize = 12.sp)
                }

                Spacer(Modifier.height(14.dp))

                PillButton(
                    text = "ذخیره",
                    onClick = {
                        val amount = amountDigits.toLongOrNull() ?: 0L
                        if (title.isBlank()) message = "عنوان را وارد کن."
                        else if (amount <= 0L) message = "مبلغ را وارد کن."
                        else onSave(
                            DebtEntity(
                                id = existing?.id ?: 0L,
                                title = title.trim(),
                                amount = amount,
                                direction = direction,
                                note = note.trim(),
                                dateJalali = date.iso(),
                                settled = existing?.settled ?: false,
                                createdAt = existing?.createdAt ?: System.currentTimeMillis()
                            )
                        )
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
