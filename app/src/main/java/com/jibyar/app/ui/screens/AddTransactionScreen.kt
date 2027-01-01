package com.jibyar.app.ui.screens

import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jibyar.app.core.JalaliDate
import com.jibyar.app.core.Persian
import com.jibyar.app.core.SmartCategoryMatcher
import com.jibyar.app.data.ReceiptStore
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
import com.jibyar.app.ui.components.iconTintFor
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
    val rules by vm.categoryRules.collectAsStateWithLifecycle()
    val context = LocalContext.current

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
    var receiptPath by remember { mutableStateOf<String?>(null) }

    val original = remember(txId, transactions) { transactions.firstOrNull { it.id == txId } }

    val receiptLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            val saved = ReceiptStore.saveFromUri(context, uri)
            if (saved != null) {
                val prev = receiptPath
                if (prev != null && (original == null || prev != original.receiptPath)) {
                    ReceiptStore.delete(context, prev)
                }
                receiptPath = saved
            }
        }
    }

    LaunchedEffect(txId, original, categoryArg) {
        if (editing) {
            if (original != null && loadedKey != txId) {
                loadedKey = txId
                type = original.type
                amountDigits = original.amount.toString()
                note = original.note
                date = JalaliDate.fromIso(original.dateJalali) ?: JalaliDate.today()
                categoryId = original.categoryId
                receiptPath = original.receiptPath
            }
        } else if (loadedKey != 0L) {
            loadedKey = 0L
            if (categoryArg > 0L) categoryId = categoryArg
        }
    }

    // پیشنهاد هوشمند دسته‌بندی بر اساس قوانین آفلاین
    val smartSuggestion = remember(note, rules, categories) {
        if (note.isBlank()) null else SmartCategoryMatcher.suggest(note, rules, categories)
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
            deletedAt = original?.deletedAt,
            receiptPath = receiptPath,
            title = original?.title
        )
        vm.saveTransaction(tx) {
            // اگر عکس رسید عوض/حذف شده، فایل قبلی پاک شود
            val oldReceipt = original?.receiptPath
            if (editing && oldReceipt != null && oldReceipt != receiptPath) {
                ReceiptStore.delete(context, oldReceipt)
            }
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
                receiptPath = null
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

        Spacer(Modifier.height(14.dp))

        // ---------- پیوست عکس رسید (محلی و خصوصی) ----------
        SectionTitle(text = "عکس رسید (اختیاری)")
        Spacer(Modifier.height(8.dp))
        val hasReceipt = receiptPath != null && ReceiptStore.exists(context, receiptPath)
        if (hasReceipt) {
            val bitmap = remember(receiptPath) {
                try {
                    BitmapFactory.decodeFile(ReceiptStore.fileFor(context, receiptPath!!).absolutePath)?.asImageBitmap()
                } catch (e: Exception) {
                    null
                }
            }
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = "عکس رسید",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.dp, JibColors.Hairline, RoundedCornerShape(16.dp))
                )
                Spacer(Modifier.height(8.dp))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                PillButton(
                    text = "تغییر عکس",
                    onClick = { receiptLauncher.launch("image/*") },
                    modifier = Modifier.weight(1f),
                    background = JibColors.SurfaceHi,
                    contentColor = JibColors.TextPrimary,
                    borderColor = JibColors.Ring,
                    height = 42.dp,
                    fontSize = 12,
                    bold = false
                )
                PillButton(
                    text = "حذف عکس",
                    onClick = {
                        val prev = receiptPath
                        if (prev != null && (original == null || prev != original.receiptPath)) {
                            ReceiptStore.delete(context, prev)
                        }
                        receiptPath = null
                    },
                    modifier = Modifier.weight(1f),
                    background = JibColors.SurfaceHi,
                    contentColor = JibColors.Expense,
                    borderColor = JibColors.Expense.copy(alpha = 0.4f),
                    height = 42.dp,
                    fontSize = 12,
                    bold = false
                )
            }
        } else {
            PillButton(
                text = "پیوست عکس رسید از گالری",
                onClick = { receiptLauncher.launch("image/*") },
                modifier = Modifier.fillMaxWidth(),
                background = JibColors.SurfaceHi,
                contentColor = JibColors.TextPrimary,
                borderColor = JibColors.Ring,
                height = 44.dp,
                fontSize = 13,
                bold = false
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "عکس فقط داخل حافظه‌ی خصوصی همین گوشی فشرده و نگه داشته می‌شود و جایی فرستاده نمی‌شود.",
                color = JibColors.TextSecondary,
                fontSize = 10.sp,
                lineHeight = 16.sp
            )
        }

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

        // ---------- پیشنهاد هوشمند دسته ----------
        if (smartSuggestion != null && categoryId != smartSuggestion.id) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(JibColors.Accent.copy(alpha = 0.14f))
                    .border(1.dp, JibColors.Accent.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                    .clickable { categoryId = smartSuggestion.id }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PhosphorIcon(icon = "magic_wand", size = 17.dp, tint = JibColors.AccentSoft)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "پیشنهاد هوشمند: ${smartSuggestion.name} — بزن تا انتخاب شود",
                    color = JibColors.AccentSoft,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(12.dp))
        }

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
                    tint = iconTintFor(tintForIcon(newCatIcon))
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
