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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import com.jibyar.app.ui.components.JibText as Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jibyar.app.core.JalaliDate
import com.jibyar.app.core.Persian
import com.jibyar.app.data.ShortcutEntity
import com.jibyar.app.data.TransactionEntity
import com.jibyar.app.data.TxType
import com.jibyar.app.ui.MainViewModel
import com.jibyar.app.ui.components.CategoryCircle
import com.jibyar.app.ui.components.CategoryIconGrid
import com.jibyar.app.ui.components.CategoryManagerSheet
import com.jibyar.app.ui.components.JalaliDateRow
import com.jibyar.app.ui.components.JibHeader
import com.jibyar.app.ui.components.JibTextField
import com.jibyar.app.ui.components.PillButton
import com.jibyar.app.ui.components.SectionTitle
import com.jibyar.app.ui.components.SegmentedTypePicker
import com.jibyar.app.ui.components.tintForIcon
import com.jibyar.app.ui.components.typeLabel
import com.jibyar.app.ui.icons.PhosphorIcon
import com.jibyar.app.ui.theme.JibColors

@Composable
fun AddTransactionScreen(
    vm: MainViewModel,
    txId: Long,
    categoryArg: Long,
    onEditDone: () -> Unit,
    onSaved: () -> Unit
) {
    val transactions by vm.transactions.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val shortcuts by vm.shortcuts.collectAsStateWithLifecycle()

    val editing = txId > 0L

    var loadedKey by remember { mutableStateOf(Long.MIN_VALUE) }
    var type by remember { mutableStateOf(TxType.EXPENSE) }
    var amountDigits by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(JalaliDate.today()) }
    var categoryId by remember { mutableStateOf<Long?>(null) }
    var newCatName by remember { mutableStateOf("") }
    var newCatIcon by remember { mutableStateOf("sparkle") }
    var showEmoji by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    var showManageCategories by remember { mutableStateOf(false) }

    val original = remember(txId, transactions) { transactions.firstOrNull { it.id == txId } }

    LaunchedEffect(txId, original, categoryArg) {
        if (editing) {
            if (original != null && loadedKey != txId) {
                loadedKey = txId
                type = original.type
                amountDigits = original.amount.toString()
                note = original.note
                date = JalaliDate.fromIso(original.dateJalali) ?: JalaliDate.today()
                categoryId = original.categoryId
            }
        } else if (loadedKey != 0L) {
            loadedKey = 0L
            if (categoryArg > 0L) categoryId = categoryArg
        }
    }

    fun save(alsoShortcut: Boolean) {
        if (saving) return
        val amount = amountDigits.toLongOrNull() ?: 0L
        if (amount <= 0L) {
            error = "اول مبلغ را وارد کن"
            return
        }
        error = null
        saving = true
        val tx = TransactionEntity(
            id = if (editing) txId else 0L,
            type = type,
            amount = amount,
            note = note.trim(),
            categoryId = categoryId,
            dateJalali = date.iso(),
            createdAt = original?.createdAt ?: System.currentTimeMillis(),
            needsCategorization = false,
            source = original?.source ?: "manual",
            smsHash = original?.smsHash,
            rawSms = original?.rawSms,
            blockName = original?.blockName,
            balanceAfter = original?.balanceAfter,
            deletedAt = original?.deletedAt
        )
        vm.saveTransaction(tx) {
            if (alsoShortcut) {
                vm.saveShortcut(
                    ShortcutEntity(
                        type = type,
                        amount = amount,
                        note = note.trim(),
                        categoryId = categoryId
                    )
                )
            }
            saving = false
            if (editing) {
                onEditDone()
            } else {
                type = TxType.EXPENSE
                amountDigits = ""
                note = ""
                date = JalaliDate.today()
                categoryId = null
                onSaved()
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(horizontal = 16.dp)
    ) {
        if (editing) {
            JibHeader(title = "ویرایش تراکنش", showBack = true, onBack = onEditDone)
        } else {
            JibHeader()
        }

        Spacer(Modifier.height(8.dp))

        SegmentedTypePicker(selected = type, onSelect = { type = it })

        Spacer(Modifier.height(12.dp))

        // میان‌برهای ذخیره‌شده
        if (!editing && shortcuts.isNotEmpty()) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 4.dp)
            ) {
                items(items = shortcuts, key = { it.id }) { shortcut ->
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(JibColors.Surface)
                            .border(1.dp, JibColors.Ring, RoundedCornerShape(14.dp))
                            .clickable {
                                type = shortcut.type
                                amountDigits = shortcut.amount.toString()
                                note = shortcut.note
                                if (shortcut.categoryId != null) categoryId = shortcut.categoryId
                            }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PhosphorIcon(icon = "lightning", size = 14.dp, tint = JibColors.Warning)
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = shortcut.note.ifBlank { Persian.moneyT(shortcut.amount) },
                            color = JibColors.TextPrimary,
                            fontSize = 12.sp,
                            maxLines = 1
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "×",
                            color = JibColors.TextSecondary,
                            fontSize = 15.sp,
                            modifier = Modifier.clickable { vm.deleteShortcut(shortcut) }
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
        }

        JibTextField(
            value = if (amountDigits.isEmpty()) "" else Persian.money(amountDigits.toLongOrNull() ?: 0L),
            onValueChange = { input ->
                amountDigits = Persian.toEn(input).filter { it.isDigit() }.take(12)
            },
            placeholder = "مبلغ (تومان)",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            textStyle = TextStyle(
                color = JibColors.TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(10.dp))

        JibTextField(
            value = note,
            onValueChange = { note = it },
            placeholder = "توضیح، مثلاً لاته و چیزکیک",
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(10.dp))

        JalaliDateRow(date = date, onChange = { date = it })

        Spacer(Modifier.height(18.dp))

        SectionTitle(
            text = "کدوم دسته؟",
            trailing = {
                Text(
                    text = "مدیریت دسته‌ها",
                    color = JibColors.AccentSoft,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(JibColors.Surface)
                        .border(1.dp, JibColors.Hairline, RoundedCornerShape(50))
                        .clickable { showManageCategories = true }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        )
        Spacer(Modifier.height(12.dp))

        if (categories.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                categories.chunked(4).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        rowItems.forEach { category ->
                            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.TopCenter) {
                                CategoryCircle(
                                    category = category,
                                    selected = categoryId == category.id,
                                    onClick = {
                                        categoryId = if (categoryId == category.id) null else category.id
                                    }
                                )
                            }
                        }
                        repeat(4 - rowItems.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // افزودن سریع دسته‌ی جدید
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            JibTextField(
                value = newCatName,
                onValueChange = { newCatName = it },
                placeholder = "اسم دسته‌ی جدید",
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(JibColors.Surface)
                    .border(1.dp, JibColors.Ring, RoundedCornerShape(14.dp))
                    .clickable { showEmoji = !showEmoji },
                contentAlignment = Alignment.Center
            ) {
                PhosphorIcon(
                    icon = newCatIcon,
                    size = 24.dp,
                    tint = lerp(tintForIcon(newCatIcon), Color.White, 0.22f)
                )
            }
            PillButton(
                text = "افزودن",
                onClick = {
                    if (newCatName.isNotBlank()) {
                        vm.addCategory(newCatName, newCatIcon) { id ->
                            categoryId = id
                            newCatName = ""
                        }
                    }
                },
                background = JibColors.SurfaceHi,
                contentColor = JibColors.TextPrimary,
                borderColor = JibColors.Ring,
                height = 52.dp,
                fontSize = 13,
                modifier = Modifier.width(78.dp)
            )
        }

        if (showEmoji) {
            Spacer(Modifier.height(8.dp))
            CategoryIconGrid(selected = newCatIcon, onSelect = {
                newCatIcon = it
                showEmoji = false
            })
        }

        Spacer(Modifier.height(16.dp))

        if (error != null) {
            Text(
                text = error ?: "",
                color = JibColors.Expense,
                fontSize = 13.sp,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }

        PillButton(
            text = if (editing) "ذخیره‌ی تغییرات" else "ثبت",
            onClick = { save(false) },
            modifier = Modifier.fillMaxWidth(),
            height = 54.dp,
            fontSize = 16
        )

        Spacer(Modifier.height(10.dp))

        PillButton(
            text = "ثبت و ساخت میان‌بر",
            onClick = { save(true) },
            modifier = Modifier.fillMaxWidth(),
            background = JibColors.SurfaceHi,
            contentColor = JibColors.TextPrimary,
            borderColor = JibColors.Ring,
            height = 52.dp,
            fontSize = 15,
            bold = false
        )

        Spacer(Modifier.height(24.dp))
    }

    if (showManageCategories) {
        CategoryManagerSheet(vm = vm, onDismiss = { showManageCategories = false })
    }
}
