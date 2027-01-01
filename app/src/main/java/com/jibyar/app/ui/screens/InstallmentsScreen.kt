package com.jibyar.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import com.jibyar.app.R
import com.jibyar.app.core.BankLogos
import com.jibyar.app.ui.components.BankLogoBadge
import com.jibyar.app.ui.components.BankLogoPickerDialog
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jibyar.app.core.JalaliCalendar
import com.jibyar.app.core.JalaliDate
import com.jibyar.app.core.Persian
import com.jibyar.app.data.InstallmentEntity
import com.jibyar.app.data.InstallmentKind
import com.jibyar.app.ui.MainViewModel
import com.jibyar.app.ui.components.ConfirmDialog
import com.jibyar.app.ui.components.EmptyText
import com.jibyar.app.ui.components.JalaliDateRow
import com.jibyar.app.ui.components.JibCard
import com.jibyar.app.ui.components.JibDropDown
import com.jibyar.app.ui.components.JibHeader
import com.jibyar.app.ui.components.JibTextField
import com.jibyar.app.ui.components.PillButton
import com.jibyar.app.ui.theme.JibColors

private val remindDayOptions = listOf(0, 1, 2, 3, 5, 7)

/**
 * صفحه‌ی جداشده‌ی «قسط‌ها» یا «قبض‌ها» (نسخه‌ی 1.5.0).
 * هر دو از همان جدول installments می‌خوانند و فقط بر اساس ستون [InstallmentKind] فیلتر می‌شوند؛
 * بنابراین داده‌های قبلی بدون هیچ افت کاربر حفظ و در صفحه‌ی مربوطه نمایش داده می‌شوند.
 */
@Composable
fun InstallmentsScreen(
    vm: MainViewModel,
    onBack: () -> Unit,
    kind: String = InstallmentKind.INSTALLMENT
) {
    val allInstallments by vm.installments.collectAsStateWithLifecycle()
    val today = remember { JalaliDate.today() }
    val isBill = kind == InstallmentKind.BILL
    val kindLabel = if (isBill) "قبض" else "قسط"

    val installments = remember(allInstallments, kind) {
        allInstallments.filter { InstallmentKind.normalized(it.kind) == kind }
    }

    var editorOpen by remember { mutableStateOf(false) }
    var editorTarget by remember { mutableStateOf<InstallmentEntity?>(null) }
    var payTarget by remember { mutableStateOf<InstallmentEntity?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        JibHeader(title = if (isBill) "قبض‌ها" else "قسط‌ها", showBack = true, onBack = onBack)

        Spacer(Modifier.height(8.dp))

        Text(
            text = if (isBill) {
                "قبض‌های خانه را اینجا نگه دار؛ JibYar چند روز قبل از سررسید با اعلان یادآوری می‌کند " +
                    "(بررسی روزانه ساعت 9 صبح)."
            } else {
                "اقساط و وام‌هایت را اینجا نگه دار؛ JibYar چند روز قبل از هر قسط با اعلان یادآوری می‌کند " +
                    "(بررسی روزانه ساعت 9 صبح)."
            },
            color = JibColors.TextSecondary,
            fontSize = 12.sp,
            lineHeight = 20.sp
        )

        Spacer(Modifier.height(12.dp))

        PillButton(
            text = if (isBill) "افزودن قبض" else "افزودن قسط",
            onClick = {
                editorTarget = null
                editorOpen = true
            },
            modifier = Modifier.fillMaxWidth(),
            height = 48.dp,
            fontSize = 14
        )

        Spacer(Modifier.height(16.dp))

        if (installments.isEmpty()) {
            EmptyText(if (isBill) "هنوز قبضی ثبت نشده." else "هنوز قسطی ثبت نشده.")
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                installments.forEach { inst ->
                    InstallmentCard(
                        installment = inst,
                        today = today,
                        isBill = isBill,
                        onPay = { payTarget = inst },
                        onUndo = { vm.undoInstallmentPayment(inst) },
                        onEdit = {
                            editorTarget = inst
                            editorOpen = true
                        }
                    )
                }
            }
        }

        Spacer(Modifier.height(28.dp))
    }

    // ---------- دیالوگ پرداخت ----------
    val paying = payTarget
    if (paying != null) {
        var recordExpense by remember(paying.id) { mutableStateOf(true) }
        AlertDialog(
            onDismissRequest = { payTarget = null },
            containerColor = JibColors.SurfaceHi,
            title = {
                Text(
                    if (isBill) "پرداخت قبض"
                    else "پرداخت قسط ${Persian.toFa((paying.paidCount + 1).toString())} از ${Persian.toFa(paying.totalCount.toString())}",
                    color = JibColors.TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            },
            text = {
                Column {
                    Text(paying.title, color = JibColors.TextPrimary, fontSize = 14.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(Persian.moneyT(paying.amount), color = JibColors.Warning, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = recordExpense,
                            onCheckedChange = { recordExpense = it },
                            colors = CheckboxDefaults.colors(
                                checkedColor = JibColors.Accent,
                                checkmarkColor = Color.White,
                                uncheckedColor = JibColors.Ring
                            )
                        )
                        Text("هم‌زمان به‌عنوان هزینه ثبت شود", color = JibColors.TextPrimary, fontSize = 13.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.payInstallment(paying, recordExpense)
                    payTarget = null
                }) { Text("پرداخت شد", color = JibColors.Income, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { payTarget = null }) {
                    Text("انصراف", color = JibColors.TextSecondary)
                }
            }
        )
    }

    // ---------- دیالوگ افزودن/ویرایش ----------
    if (editorOpen) {
        InstallmentEditorDialog(
            existing = editorTarget,
            kind = kind,
            kindLabel = kindLabel,
            onDismiss = { editorOpen = false },
            onSave = { entity ->
                vm.saveInstallment(entity) { editorOpen = false }
            },
            onDelete = { entity ->
                vm.deleteInstallment(entity)
                editorOpen = false
            }
        )
    }
}

@Composable
private fun InstallmentCard(
    installment: InstallmentEntity,
    today: JalaliDate,
    isBill: Boolean,
    onPay: () -> Unit,
    onUndo: () -> Unit,
    onEdit: () -> Unit
) {
    val first = JalaliDate.fromIso(installment.firstDue)
    val finished = installment.paidCount >= installment.totalCount
    val due = if (first != null && !finished) JalaliCalendar.addMonths(first, installment.paidCount) else null
    val daysLeft = due?.let { today.daysUntil(it) }
    // لوگوی انتخاب‌شده یا تشخیص خودکار از روی عنوان قسط/قبض
    val logo = remember(installment.logo, installment.title) {
        BankLogos.byKey(installment.logo) ?: BankLogos.findInText(installment.title)
    }

    JibCard(
        modifier = Modifier.fillMaxWidth(),
        borderColor = if (!finished && daysLeft != null && daysLeft < 0) JibColors.Expense else JibColors.Ring,
        onClick = onEdit
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (logo != null) {
                    BankLogoBadge(logo = logo, size = 38.dp)
                    Spacer(Modifier.width(8.dp))
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        installment.title.ifBlank { "بدون عنوان" },
                        color = JibColors.TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = when {
                            isBill && due != null -> "سررسید ${due.formatLong()}"
                            isBill && finished -> "پرداخت شده"
                            due != null ->
                                "قسط ${Persian.toFa((installment.paidCount + 1).toString())} از ${Persian.toFa(installment.totalCount.toString())} • سررسید ${due.formatLong()}"
                            else -> "همه‌ی ${Persian.toFa(installment.totalCount.toString())} قسط پرداخت شده"
                        },
                        color = JibColors.TextSecondary,
                        fontSize = 11.sp
                    )
                }
                Spacer(Modifier.padding(horizontal = 4.dp))
                Text(
                    text = Persian.moneyT(installment.amount),
                    color = JibColors.Warning,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(Modifier.height(8.dp))

            val (statusText, statusColor) = when {
                finished -> "تسویه شد ✓" to JibColors.Income
                daysLeft == null -> "تاریخ نامعتبر" to JibColors.Expense
                daysLeft < 0 -> "${Persian.toFa((-daysLeft).toString())} روز عقب‌افتاده" to JibColors.Expense
                daysLeft == 0 -> "امروز سررسید است" to JibColors.Warning
                else -> "${Persian.toFa(daysLeft.toString())} روز مانده" to JibColors.TextSecondary
            }
            Text(statusText, color = statusColor, fontSize = 12.sp, fontWeight = FontWeight.Medium)

            Spacer(Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                if (!finished) {
                    PillButton(
                        text = if (isBill) "پرداخت قبض" else "پرداخت شد",
                        onClick = onPay,
                        modifier = Modifier.weight(1f),
                        height = 40.dp,
                        fontSize = 12
                    )
                }
                if (installment.paidCount > 0) {
                    PillButton(
                        text = if (isBill) "لغو پرداخت" else "لغو پرداخت قبلی",
                        onClick = onUndo,
                        modifier = Modifier.weight(1f),
                        background = JibColors.SurfaceHi,
                        contentColor = JibColors.TextSecondary,
                        borderColor = JibColors.Ring,
                        height = 40.dp,
                        fontSize = 11,
                        bold = false
                    )
                }
            }
        }
    }
}

@Composable
private fun InstallmentEditorDialog(
    existing: InstallmentEntity?,
    kind: String,
    kindLabel: String,
    onDismiss: () -> Unit,
    onSave: (InstallmentEntity) -> Unit,
    onDelete: (InstallmentEntity) -> Unit
) {
    val isBill = kind == InstallmentKind.BILL
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var amountDigits by remember { mutableStateOf(existing?.amount?.toString() ?: "") }
    var dueDate by remember {
        mutableStateOf(JalaliDate.fromIso(existing?.firstDue ?: "") ?: JalaliDate.today())
    }
    var totalText by remember { mutableStateOf((existing?.totalCount ?: 12).toString()) }
    var remindDays by remember { mutableStateOf(existing?.remindDaysBefore ?: 1) }
    var remindHour by remember { mutableStateOf(existing?.remindHour ?: 9) }
    var note by remember { mutableStateOf(existing?.note ?: "") }
    var message by remember { mutableStateOf<String?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var logoKey by remember { mutableStateOf(existing?.logo) }
    var showLogoPicker by remember { mutableStateOf(false) }
    val resolvedLogo = remember(logoKey, title) {
        BankLogos.byKey(logoKey) ?: BankLogos.findInText(title)
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = JibColors.SurfaceHi,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 620.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                Text(
                    if (existing == null) "$kindLabel جدید" else "ویرایش $kindLabel",
                    color = JibColors.TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(12.dp))

                JibTextField(
                    value = title,
                    onValueChange = { title = it },
                    placeholder = if (isBill) "عنوان، مثلاً قبض برق" else "عنوان، مثلاً قسط وام مسکن",
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))

                // ---------- لوگوی قسط/قبض (اختیاری؛ پیش‌فرض تشخیص خودکار از روی عنوان) ----------
                JibCard(modifier = Modifier.fillMaxWidth(), onClick = { showLogoPicker = true }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (resolvedLogo != null) {
                            BankLogoBadge(logo = resolvedLogo, size = 38.dp)
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(JibColors.SurfaceHi),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_ph_bank),
                                    contentDescription = null,
                                    tint = JibColors.TextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = when {
                                    BankLogos.byKey(logoKey) != null -> "لوگوی انتخابی: ${resolvedLogo?.nameFa ?: logoKey}"
                                    resolvedLogo != null -> "لوگوی خودکار: ${resolvedLogo.nameFa}"
                                    else -> "لوگوی ${if (isBill) "قبض" else "قسط"}"
                                },
                                color = JibColors.TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "اختیاری — اگر انتخاب نکنی از روی عنوان تشخیص داده می‌شود",
                                color = JibColors.TextSecondary,
                                fontSize = 10.sp,
                                lineHeight = 15.sp
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        Text("تغییر", color = JibColors.AccentSoft, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.height(8.dp))

                JibTextField(
                    value = if (amountDigits.isEmpty()) "" else Persian.money(amountDigits.toLongOrNull() ?: 0L),
                    onValueChange = { input -> amountDigits = Persian.toEn(input).filter { it.isDigit() }.take(12) },
                    placeholder = if (isBill) "مبلغ قبض (تومان)" else "مبلغ هر قسط (تومان)",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))

                Text(
                    if (isBill) "تاریخ سررسید قبض" else "تاریخ اولین سررسید",
                    color = JibColors.TextSecondary,
                    fontSize = 11.sp
                )
                Spacer(Modifier.height(4.dp))
                JalaliDateRow(date = dueDate, onChange = { dueDate = it })
                Spacer(Modifier.height(10.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!isBill) {
                        Column(Modifier.weight(1f)) {
                            Text("تعداد قسط", color = JibColors.TextSecondary, fontSize = 11.sp)
                            Spacer(Modifier.height(4.dp))
                            JibTextField(
                                value = totalText,
                                onValueChange = { input -> totalText = Persian.toEn(input).filter { it.isDigit() }.take(3) },
                                placeholder = "12",
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    Column(Modifier.weight(1.3f)) {
                        Text("یادآوری قبل از سررسید", color = JibColors.TextSecondary, fontSize = 11.sp)
                        Spacer(Modifier.height(4.dp))
                        JibDropDown(
                            text = if (remindDays == 0) "روز سررسید" else "${Persian.toFa(remindDays.toString())} روز قبل",
                            options = remindDayOptions.map {
                                if (it == 0) "روز سررسید" else "${Persian.toFa(it.toString())} روز قبل"
                            },
                            selectedIndex = remindDayOptions.indexOf(remindDays).coerceAtLeast(0),
                            onSelect = { idx -> remindDays = remindDayOptions[idx] },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("ساعت یادآوری", color = JibColors.TextSecondary, fontSize = 11.sp)
                    Spacer(Modifier.weight(1f))
                    JibDropDown(
                        text = "${Persian.toFa(remindHour.toString().padStart(2, '0'))}:00",
                        options = (0..23).map { "${Persian.toFa(it.toString().padStart(2, '0'))}:00" },
                        selectedIndex = remindHour,
                        onSelect = { remindHour = it },
                        modifier = Modifier.width(140.dp)
                    )
                }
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
                        val total = if (isBill) 1 else (totalText.toIntOrNull() ?: 1)
                        when {
                            title.isBlank() -> message = "عنوان را وارد کن."
                            amount <= 0L -> message = "مبلغ را وارد کن."
                            total < 1 -> message = "تعداد قسط باید حداقل 1 باشد."
                            else -> {
                                onSave(
                                    InstallmentEntity(
                                        id = existing?.id ?: 0L,
                                        title = title.trim(),
                                        amount = amount,
                                        firstDue = dueDate.iso(),
                                        totalCount = total,
                                        paidCount = (existing?.paidCount ?: 0).coerceAtMost(total),
                                        remindDaysBefore = remindDays,
                                        remindHour = remindHour,
                                        note = note.trim(),
                                        createdAt = existing?.createdAt ?: System.currentTimeMillis(),
                                        kind = if (isBill) InstallmentKind.BILL else InstallmentKind.INSTALLMENT,
                                        logo = logoKey
                                    )
                                )
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    height = 48.dp,
                    fontSize = 14
                )

                Spacer(Modifier.height(4.dp))

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    if (existing != null) {
                        TextButton(onClick = { showDeleteConfirm = true }) {
                            Text("حذف $kindLabel", color = JibColors.TextSecondary, fontSize = 12.sp)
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

    if (showLogoPicker) {
        BankLogoPickerDialog(
            selectedKey = logoKey,
            autoLogo = BankLogos.findInText(title),
            onSelect = { key ->
                logoKey = key
                showLogoPicker = false
            },
            onDismiss = { showLogoPicker = false },
            title = "لوگوی بانک یا سرویس",
            subtitle = "پیش‌فرض خودکار از روی عنوان «$kindLabel» تشخیص داده می‌شود؛ می‌توانی دستی هم انتخاب کنی."
        )
    }

    if (showDeleteConfirm && existing != null) {
        ConfirmDialog(
            title = "حذف $kindLabel",
            text = "«${existing.title}» حذف شود؟",
            confirmText = "حذف",
            confirmColor = JibColors.Expense,
            onConfirm = {
                showDeleteConfirm = false
                onDelete(existing)
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }
}
