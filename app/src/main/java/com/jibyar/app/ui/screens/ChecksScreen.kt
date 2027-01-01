package com.jibyar.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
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
import com.jibyar.app.core.JalaliDate
import com.jibyar.app.core.Persian
import com.jibyar.app.data.CheckEntity
import com.jibyar.app.data.CheckStatus
import com.jibyar.app.data.FinancialNoteEntity
import com.jibyar.app.ui.MainViewModel
import com.jibyar.app.ui.components.BadgeChip
import com.jibyar.app.ui.components.ConfirmDialog
import com.jibyar.app.ui.components.EmptyText
import com.jibyar.app.ui.components.JalaliDateRow
import com.jibyar.app.ui.components.JibCard
import com.jibyar.app.ui.components.JibDropDown
import com.jibyar.app.ui.components.JibHeader
import com.jibyar.app.ui.components.JibText as Text
import com.jibyar.app.ui.components.JibTextField
import com.jibyar.app.ui.components.PillButton
import com.jibyar.app.ui.components.SegmentedTabs
import com.jibyar.app.ui.components.SectionTitle
import com.jibyar.app.ui.icons.PhosphorIcon
import com.jibyar.app.ui.theme.JibColors

/**
 * صفحه‌ی «چک‌ها و یادداشت‌های مالی» (نسخه‌ی 1.4.0):
 * - تب چک‌ها: پرداختی/دریافتی، وضعیت در جریان/پاس‌شده/برگشتی، سررسید و یادآوری محلی
 * - تب یادداشت‌های مالی: کارهای مالی مثل اجاره، قبض، خرید مهم با تیک انجام‌شده
 */
@Composable
fun ChecksScreen(vm: MainViewModel, onBack: () -> Unit, initialTab: Int = 0) {
    val checks by vm.checks.collectAsStateWithLifecycle()
    val notes by vm.financialNotes.collectAsStateWithLifecycle()

    var tab by remember { mutableStateOf(initialTab.coerceIn(0, 1)) }
    var checkEditorOpen by remember { mutableStateOf(false) }
    var checkEditorTarget by remember { mutableStateOf<CheckEntity?>(null) }
    var deleteCheckTarget by remember { mutableStateOf<CheckEntity?>(null) }
    var noteEditorOpen by remember { mutableStateOf(false) }
    var noteEditorTarget by remember { mutableStateOf<FinancialNoteEntity?>(null) }
    var deleteNoteTarget by remember { mutableStateOf<FinancialNoteEntity?>(null) }

    val today = remember { JalaliDate.today() }
    val summary = remember(checks, today) { DebtAndCheckLogic.checkSummary(checks, today) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        JibHeader(title = "چک‌ها و یادداشت‌ها", showBack = true, onBack = onBack)

        Spacer(Modifier.height(8.dp))

        // ---------- خلاصه‌ی چک‌ها ----------
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            JibCard(modifier = Modifier.weight(1f), color = JibColors.Surface) {
                Column {
                    Text("چک پرداختی در جریان", color = JibColors.TextSecondary, fontSize = 11.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(Persian.moneyT(summary.pendingOutgoing), color = JibColors.Expense, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
            JibCard(modifier = Modifier.weight(1f), color = JibColors.Surface) {
                Column {
                    Text("چک دریافتی در جریان", color = JibColors.TextSecondary, fontSize = 11.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(Persian.moneyT(summary.pendingIncoming), color = JibColors.Income, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        if (summary.pendingCount > 0) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "${summary.pendingCount} چک در جریان" +
                    if (summary.overdueCount > 0) " • ${summary.overdueCount} مورد سررسید گذشته" else "",
                color = if (summary.overdueCount > 0) JibColors.Warning else JibColors.TextSecondary,
                fontSize = 11.sp
            )
        }

        Spacer(Modifier.height(12.dp))

        SegmentedTabs(
            options = listOf("چک‌ها", "یادداشت‌های مالی"),
            selectedIndex = tab,
            onSelect = { tab = it }
        )

        Spacer(Modifier.height(12.dp))

        if (tab == 0) {
            PillButton(
                text = "ثبت چک جدید",
                onClick = {
                    checkEditorTarget = null
                    checkEditorOpen = true
                },
                modifier = Modifier.fillMaxWidth(),
                height = 46.dp,
                fontSize = 14
            )
            Spacer(Modifier.height(14.dp))
            if (checks.isEmpty()) {
                EmptyText("هنوز چکی ثبت نشده. چک‌های پرداختی و دریافتی‌ات را اینجا با یادآوری سررسید نگه دار.")
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    checks.forEach { check ->
                        CheckCard(
                            check = check,
                            today = today,
                            onEdit = {
                                checkEditorTarget = check
                                checkEditorOpen = true
                            },
                            onSetStatus = { status -> vm.setCheckStatus(check, status) },
                            onDelete = { deleteCheckTarget = check }
                        )
                    }
                }
            }
        } else {
            PillButton(
                text = "افزودن یادداشت مالی",
                onClick = {
                    noteEditorTarget = null
                    noteEditorOpen = true
                },
                modifier = Modifier.fillMaxWidth(),
                height = 46.dp,
                fontSize = 14
            )
            Spacer(Modifier.height(14.dp))
            if (notes.isEmpty()) {
                EmptyText("یادداشت مالی نداری. اجاره، قبض، خرید مهم یا هر کار مالی دیگر را اینجا ثبت کن.")
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    notes.forEach { note ->
                        NoteCard(
                            note = note,
                            onToggle = { vm.toggleFinancialNote(note) },
                            onEdit = {
                                noteEditorTarget = note
                                noteEditorOpen = true
                            },
                            onDelete = { deleteNoteTarget = note }
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(28.dp))
    }

    if (checkEditorOpen) {
        CheckEditorDialog(
            existing = checkEditorTarget,
            onDismiss = { checkEditorOpen = false },
            onSave = { check ->
                vm.saveCheck(check) { }
                checkEditorOpen = false
            }
        )
    }

    val deleteCheck = deleteCheckTarget
    if (deleteCheck != null) {
        ConfirmDialog(
            title = "حذف چک",
            text = "چک «${deleteCheck.counterparty.ifBlank { "بدون نام" }}» حذف شود؟",
            confirmText = "حذف",
            confirmColor = JibColors.Expense,
            onConfirm = {
                vm.deleteCheck(deleteCheck)
                deleteCheckTarget = null
            },
            onDismiss = { deleteCheckTarget = null }
        )
    }

    if (noteEditorOpen) {
        NoteEditorDialog(
            existing = noteEditorTarget,
            onDismiss = { noteEditorOpen = false },
            onSave = { note ->
                vm.saveFinancialNote(note) { }
                noteEditorOpen = false
            }
        )
    }

    val deleteNote = deleteNoteTarget
    if (deleteNote != null) {
        ConfirmDialog(
            title = "حذف یادداشت",
            text = "«${deleteNote.title.ifBlank { "بدون عنوان" }}» حذف شود؟",
            confirmText = "حذف",
            confirmColor = JibColors.Expense,
            onConfirm = {
                vm.deleteFinancialNote(deleteNote)
                deleteNoteTarget = null
            },
            onDismiss = { deleteNoteTarget = null }
        )
    }
}

@Composable
private fun CheckCard(
    check: CheckEntity,
    today: JalaliDate,
    onEdit: () -> Unit,
    onSetStatus: (String) -> Unit,
    onDelete: () -> Unit
) {
    val due = JalaliDate.fromMillis(check.dueTimestamp)
    val daysLeft = today.daysUntil(due)
    val pending = check.status == CheckStatus.PENDING
    val color = if (check.isOutgoing) JibColors.Expense else JibColors.Income
    val statusColor = when (check.status) {
        CheckStatus.CLEARED -> JibColors.Income
        CheckStatus.BOUNCED -> JibColors.Expense
        else -> JibColors.Warning
    }
    val statusText = when (check.status) {
        CheckStatus.CLEARED -> "پاس‌شده"
        CheckStatus.BOUNCED -> "برگشتی"
        else -> "در جریان"
    }

    JibCard(
        modifier = Modifier.fillMaxWidth(),
        borderColor = if (pending) JibColors.Ring else JibColors.Divider,
        onClick = onEdit
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(color.copy(alpha = 0.16f))
                        .padding(8.dp)
                ) {
                    PhosphorIcon(icon = "seal_check", size = 20.dp, tint = color)
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = check.counterparty.ifBlank { "بدون نام" },
                        color = if (pending) JibColors.TextPrimary else JibColors.TextSecondary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = due.formatLong() +
                            if (pending) {
                                when {
                                    daysLeft < 0 -> " • ${-daysLeft} روز گذشته"
                                    daysLeft == 0 -> " • امروز"
                                    else -> " • $daysLeft روز مانده"
                                }
                            } else "",
                        color = if (pending && daysLeft <= check.remindDaysBefore) JibColors.Warning else JibColors.TextSecondary,
                        fontSize = 11.sp
                    )
                }
                Spacer(Modifier.width(6.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = Persian.moneyT(check.amount),
                        color = if (pending) color else JibColors.TextSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (check.isOutgoing) "پرداختی" else "دریافتی",
                        color = JibColors.TextSecondary,
                        fontSize = 10.sp
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                BadgeChip(text = statusText, color = statusColor)
                if (check.checkNumber.isNotBlank()) {
                    BadgeChip(text = "چک ${check.checkNumber}", color = JibColors.TextSecondary)
                }
                BadgeChip(text = "یادآوری ${check.remindDaysBefore} روز قبل", color = JibColors.AccentSoft, icon = "bell")
            }
            if (check.note.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(check.note, color = JibColors.TextSecondary, fontSize = 11.sp, maxLines = 2)
            }

            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                if (pending) {
                    PillButton(
                        text = "پاس شد",
                        onClick = { onSetStatus(CheckStatus.CLEARED) },
                        modifier = Modifier.weight(1f),
                        height = 36.dp,
                        fontSize = 11,
                        background = JibColors.Income,
                        contentColor = Color(0xFF12251B)
                    )
                    PillButton(
                        text = "برگشتی",
                        onClick = { onSetStatus(CheckStatus.BOUNCED) },
                        modifier = Modifier.weight(1f),
                        height = 36.dp,
                        fontSize = 11,
                        background = JibColors.SurfaceHi,
                        contentColor = JibColors.Expense,
                        borderColor = JibColors.Expense.copy(alpha = 0.4f),
                        bold = false
                    )
                } else {
                    PillButton(
                        text = "برگشت به در جریان",
                        onClick = { onSetStatus(CheckStatus.PENDING) },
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
private fun NoteCard(
    note: FinancialNoteEntity,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val due = note.dueTimestamp?.let { JalaliDate.fromMillis(it) }
    val today = remember { JalaliDate.today() }
    val daysLeft = due?.let { today.daysUntil(it) }
    JibCard(
        modifier = Modifier.fillMaxWidth(),
        borderColor = if (note.isDone) JibColors.Divider else JibColors.Hairline,
        onClick = onEdit
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (note.isDone) JibColors.Income.copy(alpha = 0.2f) else JibColors.SurfaceHi)
                    .border(1.dp, if (note.isDone) JibColors.Income else JibColors.Ring, CircleShape)
                    .clickable(onClick = onToggle)
                    .padding(8.dp)
            ) {
                PhosphorIcon(
                    icon = if (note.isDone) "check" else "note",
                    size = 18.dp,
                    tint = if (note.isDone) JibColors.Income else JibColors.TextSecondary
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = note.title.ifBlank { "بدون عنوان" },
                    color = if (note.isDone) JibColors.TextSecondary else JibColors.TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2
                )
                Spacer(Modifier.height(2.dp))
                val meta = buildString {
                    note.amount?.let { append(Persian.moneyT(it)) }
                    if (due != null) {
                        if (isNotEmpty()) append(" • ")
                        append(due.formatDayMonth())
                        if (!note.isDone && daysLeft != null) {
                            when {
                                daysLeft < 0 -> append(" (گذشته)")
                                daysLeft == 0 -> append(" (امروز)")
                                else -> append(" ($daysLeft روز مانده)")
                            }
                        }
                    }
                    if (note.isDone) {
                        if (isNotEmpty()) append(" • ")
                        append("انجام شد")
                    }
                }
                if (meta.isNotBlank()) {
                    Text(
                        text = meta,
                        color = if (!note.isDone && daysLeft != null && daysLeft <= 1) JibColors.Warning else JibColors.TextSecondary,
                        fontSize = 11.sp
                    )
                }
            }
            Spacer(Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(JibColors.Expense.copy(alpha = 0.12f))
                    .clickable(onClick = onDelete)
                    .padding(7.dp)
            ) {
                PhosphorIcon(icon = "trash", size = 15.dp, tint = JibColors.Expense)
            }
        }
    }
}

@Composable
private fun CheckEditorDialog(
    existing: CheckEntity?,
    onDismiss: () -> Unit,
    onSave: (CheckEntity) -> Unit
) {
    var counterparty by remember { mutableStateOf(existing?.counterparty ?: "") }
    var checkNumber by remember { mutableStateOf(existing?.checkNumber ?: "") }
    var amountDigits by remember { mutableStateOf(existing?.amount?.toString() ?: "") }
    var isOutgoing by remember { mutableStateOf(existing?.isOutgoing ?: true) }
    var dueDate by remember {
        mutableStateOf(existing?.dueTimestamp?.let { JalaliDate.fromMillis(it) } ?: JalaliDate.today())
    }
    var remindIndex by remember {
        mutableStateOf(((existing?.remindDaysBefore ?: 2) - 1).coerceIn(0, 6))
    }
    var note by remember { mutableStateOf(existing?.note ?: "") }
    var message by remember { mutableStateOf<String?>(null) }

    val remindOptions = listOf("۱ روز قبل", "۲ روز قبل", "۳ روز قبل", "۴ روز قبل", "۵ روز قبل", "۶ روز قبل", "۷ روز قبل")

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(22.dp), color = JibColors.SurfaceHi, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 640.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                Text(
                    if (existing == null) "چک جدید" else "ویرایش چک",
                    color = JibColors.TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(12.dp))

                JibTextField(
                    value = counterparty,
                    onValueChange = { counterparty = it },
                    placeholder = "نام گیرنده / پرداخت‌کننده",
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                JibTextField(
                    value = checkNumber,
                    onValueChange = { checkNumber = it },
                    placeholder = "شماره چک / صیاد (اختیاری)",
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                JibTextField(
                    value = if (amountDigits.isEmpty()) "" else Persian.money(amountDigits.toLongOrNull() ?: 0L),
                    onValueChange = { input -> amountDigits = Persian.toEn(input).filter { it.isDigit() }.take(13) },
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
                    listOf(true to "چک پرداختی من", false to "چک دریافتی").forEach { (value, label) ->
                        val active = isOutgoing == value
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) JibColors.Accent else Color.Transparent)
                                .clickable { isOutgoing = value },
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

                Text("تاریخ سررسید", color = JibColors.TextSecondary, fontSize = 11.sp)
                Spacer(Modifier.height(4.dp))
                JalaliDateRow(date = dueDate, onChange = { dueDate = it })
                Spacer(Modifier.height(10.dp))

                Text("یادآوری قبل از سررسید", color = JibColors.TextSecondary, fontSize = 11.sp)
                Spacer(Modifier.height(4.dp))
                JibDropDown(
                    text = remindOptions[remindIndex],
                    options = remindOptions,
                    selectedIndex = remindIndex,
                    onSelect = { remindIndex = it },
                    modifier = Modifier.fillMaxWidth()
                )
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
                        if (counterparty.isBlank() && checkNumber.isBlank()) {
                            message = "نام طرف حساب یا شماره چک را وارد کن."
                        } else if (amount <= 0L) {
                            message = "مبلغ را وارد کن."
                        } else {
                            onSave(
                                CheckEntity(
                                    id = existing?.id ?: 0L,
                                    checkNumber = checkNumber.trim(),
                                    counterparty = counterparty.trim(),
                                    amount = amount,
                                    isOutgoing = isOutgoing,
                                    dueTimestamp = dueDate.toMillis(9, 0),
                                    note = note.trim(),
                                    status = existing?.status ?: CheckStatus.PENDING,
                                    remindDaysBefore = remindIndex + 1,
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

@Composable
private fun NoteEditorDialog(
    existing: FinancialNoteEntity?,
    onDismiss: () -> Unit,
    onSave: (FinancialNoteEntity) -> Unit
) {
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var amountDigits by remember { mutableStateOf(existing?.amount?.toString() ?: "") }
    var hasDue by remember { mutableStateOf(existing?.dueTimestamp != null) }
    var dueDate by remember {
        mutableStateOf(existing?.dueTimestamp?.let { JalaliDate.fromMillis(it) } ?: JalaliDate.today())
    }
    var isDone by remember { mutableStateOf(existing?.isDone ?: false) }
    var message by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(22.dp), color = JibColors.SurfaceHi, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 620.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                Text(
                    if (existing == null) "یادداشت مالی جدید" else "ویرایش یادداشت مالی",
                    color = JibColors.TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(12.dp))

                JibTextField(
                    value = title,
                    onValueChange = { title = it },
                    placeholder = "مثلاً اجاره‌ی خانه، قبض برق",
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                JibTextField(
                    value = if (amountDigits.isEmpty()) "" else Persian.money(amountDigits.toLongOrNull() ?: 0L),
                    onValueChange = { input -> amountDigits = Persian.toEn(input).filter { it.isDigit() }.take(13) },
                    placeholder = "مبلغ (اختیاری، تومان)",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))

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

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(JibColors.Surface)
                        .clickable { isDone = !isDone }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("انجام شده", color = JibColors.TextPrimary, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    PhosphorIcon(
                        icon = if (isDone) "check" else "x",
                        size = 18.dp,
                        tint = if (isDone) JibColors.Income else JibColors.TextSecondary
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
                        if (title.isBlank()) message = "عنوان را وارد کن."
                        else onSave(
                            FinancialNoteEntity(
                                id = existing?.id ?: 0L,
                                title = title.trim(),
                                amount = amountDigits.toLongOrNull()?.takeIf { it > 0L },
                                dueTimestamp = if (hasDue) dueDate.toMillis(9, 0) else null,
                                isDone = isDone,
                                createdAt = existing?.createdAt ?: System.currentTimeMillis()
                            )
                        )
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
