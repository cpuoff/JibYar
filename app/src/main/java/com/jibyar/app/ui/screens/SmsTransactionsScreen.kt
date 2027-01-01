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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jibyar.app.core.JalaliDate
import com.jibyar.app.core.Persian
import com.jibyar.app.core.SmsRecognizedFilter
import com.jibyar.app.core.SmsTxFilter
import com.jibyar.app.core.SmartCategoryMatcher
import com.jibyar.app.data.CategoryEntity
import com.jibyar.app.data.TransactionEntity
import com.jibyar.app.data.TxType
import com.jibyar.app.data.isDeleted
import com.jibyar.app.ui.MainViewModel
import com.jibyar.app.ui.components.BadgeChip
import com.jibyar.app.ui.components.CircleIcon
import com.jibyar.app.ui.components.ConfirmDialog
import com.jibyar.app.ui.components.EmptyText
import com.jibyar.app.ui.components.JibCard
import com.jibyar.app.ui.components.JibHeader
import com.jibyar.app.ui.components.JibText as Text
import com.jibyar.app.ui.components.JibTextField
import com.jibyar.app.ui.components.PillButton
import com.jibyar.app.ui.icons.PhosphorIcon
import com.jibyar.app.ui.theme.JibColors
import kotlinx.coroutines.delay

/**
 * صفحه‌ی «پیامک‌های شناسایی‌شده» (نسخه‌ی 1.3.0):
 * - فیلترها: همه / دسته‌بندی‌نشده / دسته‌بندی‌شده / حذف‌شده / برداشت / واریز
 * - حذف نرم: دکمه‌ی «حذف» تراکنش را به بخش «حذف‌شده» می‌برد (با تأیید و نوار بازگردانی سریع)
 * - در بخش «حذف‌شده»: «بازگردانی» (deletedAt = null) و «حذف دائمی» (با تأیید)
 * - در «دسته‌بندی‌شده» هم دکمه‌ی «تغییر دسته» کار می‌کند
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SmsTransactionsScreen(
    vm: MainViewModel,
    onBack: () -> Unit,
    onGoSearch: () -> Unit = {}
) {
    // برای دیدار تراکنش‌های حذف‌شده از جریان کامل استفاده می‌کنیم؛ همه‌ی فیلترها و شمارش‌ها
    // خودشان حذف‌شده‌ها را طبق قاعده‌ی SmsRecognizedFilter کنار می‌گذارند یا نشان می‌دهند.
    val allTransactions by vm.allTransactions.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val rules by vm.categoryRules.collectAsStateWithLifecycle()
    val categoryMap = remember(categories) { categories.associateBy { it.id } }

    var filter by remember { mutableStateOf(SmsTxFilter.ALL) }
    var selectedBlock by remember { mutableStateOf<String?>(null) }
    var expandedId by remember { mutableStateOf<Long?>(null) }
    var pickerTxId by remember { mutableStateOf<Long?>(null) }
    var deleteTxId by remember { mutableStateOf<Long?>(null) }
    var permanentDeleteTxId by remember { mutableStateOf<Long?>(null) }
    var undoTx by remember { mutableStateOf<TransactionEntity?>(null) }

    val activeSms = remember(allTransactions) { SmsRecognizedFilter.apply(allTransactions, SmsTxFilter.ALL) }
    val totalCount = remember(allTransactions) { SmsRecognizedFilter.totalCount(allTransactions) }
    val blockSource = remember(allTransactions, filter) {
        if (filter == SmsTxFilter.DELETED) {
            SmsRecognizedFilter.apply(allTransactions, SmsTxFilter.DELETED)
        } else {
            activeSms
        }
    }
    val blockNames = remember(blockSource) { SmsRecognizedFilter.blockNames(blockSource) }
    val shown = remember(allTransactions, filter, selectedBlock) {
        SmsRecognizedFilter.apply(allTransactions, filter, selectedBlock)
    }

    // نوار «بازگردانی سریع» بعد از چند ثانیه خودش بسته می‌شود
    LaunchedEffect(undoTx?.id, undoSequenceKey(undoTx)) {
        if (undoTx != null) {
            delay(7000)
            undoTx = null
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "header") {
            Column {
                JibHeader(
                    title = "پیامک‌های شناسایی‌شده",
                    showBack = true,
                    onBack = onBack,
                    trailing = {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(JibColors.Surface)
                                .border(1.dp, JibColors.Hairline, RoundedCornerShape(50))
                                .clickable { onGoSearch() }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            PhosphorIcon(icon = "magnifying_glass", size = 16.dp, tint = JibColors.TextPrimary)
                        }
                    }
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "همه‌ی تراکنش‌هایی که از پیامک‌های بانکی شناسایی شده‌اند — دسته‌بندی‌شده و دسته‌بندی‌نشده — " +
                        "از جدیدترین به قدیمی‌ترین بر اساس زمان واقعی پیامک.",
                    color = JibColors.TextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 20.sp
                )
                Spacer(Modifier.height(10.dp))

                // ---------- فیلترها ----------
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SmsTxFilter.entries.forEach { option ->
                        FilterPill(
                            text = option.label,
                            selected = filter == option,
                            onClick = {
                                filter = option
                                expandedId = null
                            }
                        )
                    }
                }

                // ---------- فیلتر بلوک بانکی ----------
                if (blockNames.size > 1) {
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FilterPill(
                            text = "همه‌ی بلوک‌ها",
                            selected = selectedBlock == null,
                            onClick = { selectedBlock = null }
                        )
                        blockNames.forEach { name ->
                            FilterPill(
                                text = name,
                                selected = selectedBlock == name,
                                onClick = { selectedBlock = if (selectedBlock == name) null else name }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text(
                    text = "${shown.size} از $totalCount تراکنش پیامکی",
                    color = JibColors.TextSecondary,
                    fontSize = 11.sp
                )
            }
        }

        // ---------- نوار بازگردانی سریع بعد از حذف نرم ----------
        val undo = undoTx
        if (undo != null) {
            item(key = "undo-${undo.id}") {
                JibCard(
                    modifier = Modifier.fillMaxWidth(),
                    color = JibColors.Hero,
                    borderColor = JibColors.HeroBorder,
                    contentPadding = 10.dp
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PhosphorIcon(icon = "trash", size = 18.dp, tint = JibColors.Warning)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "تراکنش ${Persian.moneyT(undo.amount)} به «حذف‌شده» منتقل شد.",
                            color = JibColors.TextPrimary,
                            fontSize = 12.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "بازگردانی",
                            color = JibColors.Income,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    vm.restoreTransaction(undo)
                                    undoTx = null
                                }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        if (shown.isEmpty()) {
            item(key = "empty") {
                EmptyText(
                    when {
                        totalCount == 0 ->
                            "هنوز هیچ پیامک بانکی شناسایی‌شده‌ای ثبت نشده است. در «بلوک‌های پیامک» یک بلوک بساز یا اسکن کن."
                        filter == SmsTxFilter.DELETED ->
                            "هیچ تراکنش حذف‌شده‌ای وجود ندارد. هر تراکنشی که حذف کنی، اینجا نگه داشته می‌شود تا در صورت نیاز بازگردانی شود."
                        else -> "با این فیلتر تراکنشی پیدا نشد."
                    }
                )
            }
        } else {
            items(items = shown, key = { it.id }) { tx ->
                val suggestion = remember(tx.id, tx.categoryId, tx.rawSms, tx.note, rules, categories) {
                    if (tx.categoryId == null && !tx.isDeleted) {
                        SmartCategoryMatcher.suggest(
                            SmartCategoryMatcher.matchText(tx.note, tx.rawSms, tx.blockName),
                            rules,
                            categories
                        )
                    } else null
                }
                SmsTxCard(
                    tx = tx,
                    category = tx.categoryId?.let { categoryMap[it] },
                    suggestedCategory = suggestion,
                    onAcceptSuggestion = { suggestion?.let { vm.categorizeTransaction(tx, it.id) } },
                    expanded = expandedId == tx.id,
                    onToggleExpand = { expandedId = if (expandedId == tx.id) null else tx.id },
                    onCategorize = { pickerTxId = tx.id },
                    onSoftDelete = { deleteTxId = tx.id },
                    onRestore = {
                        vm.restoreTransaction(tx)
                        if (undoTx?.id == tx.id) undoTx = null
                    },
                    onPermanentDelete = { permanentDeleteTxId = tx.id }
                )
            }
        }

        item(key = "footer") { Spacer(Modifier.height(18.dp)) }
    }

    // ---------- انتخاب دسته ----------
    val pickerTx = allTransactions.firstOrNull { it.id == pickerTxId }
    if (pickerTx != null) {
        CategoryPickerSheet(
            tx = pickerTx,
            categories = categories,
            rules = rules,
            onDismiss = { pickerTxId = null },
            onCreateRule = { keyword, categoryId -> vm.addRule(keyword, categoryId) },
            onSelect = { category ->
                vm.categorizeTransaction(pickerTx, category.id)
                pickerTxId = null
            }
        )
    }

    // ---------- تأیید حذف نرم ----------
    val deleteTx = allTransactions.firstOrNull { it.id == deleteTxId }
    if (deleteTx != null) {
        ConfirmDialog(
            title = "حذف تراکنش پیامکی",
            text = buildString {
                append("تراکنش ")
                append(if (deleteTx.type == TxType.INCOME) "واریز " else "برداشت ")
                append(Persian.moneyT(deleteTx.amount))
                deleteTx.blockName?.takeIf { it.isNotBlank() }?.let { append(" از «$it»") }
                append(" به بخش «حذف‌شده» منتقل می‌شود و از جمع‌ها، نمودارها و مانده‌ها کنار می‌رود. هر وقت بخواهی می‌توانی بازگردانی‌اش کنی.")
            },
            confirmText = "حذف",
            confirmColor = JibColors.Expense,
            onConfirm = {
                vm.softDeleteTransaction(deleteTx)
                undoTx = deleteTx
                deleteTxId = null
            },
            onDismiss = { deleteTxId = null }
        )
    }

    // ---------- تأیید حذف دائمی ----------
    val permanentTx = allTransactions.firstOrNull { it.id == permanentDeleteTxId }
    if (permanentTx != null) {
        ConfirmDialog(
            title = "حذف دائمی تراکنش",
            text = buildString {
                append("تراکنش ")
                append(if (permanentTx.type == TxType.INCOME) "واریز " else "برداشت ")
                append(Persian.moneyT(permanentTx.amount))
                permanentTx.blockName?.takeIf { it.isNotBlank() }?.let { append(" از «$it»") }
                append(" برای همیشه حذف می‌شود و دیگر قابل بازگردانی نیست. مطمئنی؟")
            },
            confirmText = "حذف دائمی",
            confirmColor = JibColors.Expense,
            onConfirm = {
                vm.deleteTransaction(permanentTx)
                if (undoTx?.id == permanentTx.id) undoTx = null
                permanentDeleteTxId = null
            },
            onDismiss = { permanentDeleteTxId = null }
        )
    }
}

/** کلید کمکی برای ری‌ست تایمر نوار بازگردانی وقتی همان تراکنش دوباره حذف شود */
private fun undoSequenceKey(tx: TransactionEntity?): Long = tx?.deletedAt ?: 0L

@Composable
private fun FilterPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) JibColors.Accent else JibColors.Surface)
            .border(
                1.dp,
                if (selected) JibColors.AccentSoft else JibColors.Hairline,
                RoundedCornerShape(50)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text(
            text = text,
            color = if (selected) Color.White else JibColors.TextSecondary,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SmsTxCard(
    tx: TransactionEntity,
    category: CategoryEntity?,
    suggestedCategory: CategoryEntity?,
    onAcceptSuggestion: () -> Unit,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onCategorize: () -> Unit,
    onSoftDelete: () -> Unit,
    onRestore: () -> Unit,
    onPermanentDelete: () -> Unit
) {
    val deleted = tx.isDeleted
    val isIncome = tx.type == TxType.INCOME
    val typeText = if (isIncome) "واریز" else "برداشت"
    val typeColor = if (isIncome) JibColors.Income else JibColors.Expense
    val sign = if (isIncome) "+" else "−"
    val date = JalaliDate.fromMillis(tx.createdAt)
    val dateText = (date?.formatLong() ?: tx.dateJalali) + " • " + Persian.timeOfDay(tx.createdAt)

    JibCard(
        modifier = Modifier.fillMaxWidth(),
        borderColor = when {
            deleted -> JibColors.Warning.copy(alpha = 0.35f)
            tx.needsCategorization || tx.categoryId == null -> JibColors.Accent.copy(alpha = 0.5f)
            else -> JibColors.Hairline
        }
    ) {
        Column(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircleIcon(
                    icon = category?.icon ?: "envelope_simple",
                    size = 44.dp,
                    iconSize = 20,
                    ringColor = when {
                        deleted -> JibColors.Warning.copy(alpha = 0.5f)
                        category == null -> JibColors.AccentSoft
                        else -> JibColors.Ring
                    }
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = tx.blockName?.takeIf { it.isNotBlank() } ?: "پیامک بانکی",
                        color = if (deleted) JibColors.TextSecondary else JibColors.TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = dateText,
                        color = JibColors.TextSecondary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "$sign ${Persian.money(tx.amount)}",
                        color = if (deleted) typeColor.copy(alpha = 0.7f) else typeColor,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text("تومان", color = JibColors.TextSecondary, fontSize = 10.sp)
                }
            }

            Spacer(Modifier.height(8.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                BadgeChip(text = typeText, color = typeColor)
                if (category != null) {
                    BadgeChip(text = category.name, color = JibColors.AccentSoft, icon = category.icon)
                } else {
                    BadgeChip(text = "بدون دسته", color = JibColors.Warning)
                }
                if (tx.balanceAfter != null) {
                    BadgeChip(text = "مانده: ${Persian.moneyT(tx.balanceAfter)}", color = JibColors.TextSecondary)
                }
                if (deleted) {
                    val deletedOn = tx.deletedAt?.let { JalaliDate.fromMillis(it)?.formatDayMonth() }
                    BadgeChip(
                        text = if (deletedOn != null) "حذف‌شده در $deletedOn" else "حذف‌شده",
                        color = JibColors.Warning
                    )
                }
            }

            if (!deleted && category == null && suggestedCategory != null) {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(JibColors.Accent.copy(alpha = 0.14f))
                        .border(1.dp, JibColors.Accent.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                        .clickable(onClick = onAcceptSuggestion)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PhosphorIcon(icon = "magic_wand", size = 16.dp, tint = JibColors.AccentSoft)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "پیشنهاد: ${suggestedCategory.name} — بزن تا انتخاب شود",
                        color = JibColors.AccentSoft,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            val raw = tx.rawSms?.takeIf { it.isNotBlank() }
            if (raw != null) {
                Spacer(Modifier.height(8.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(JibColors.SurfaceHi)
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = raw,
                        color = JibColors.TextSecondary,
                        fontSize = 11.sp,
                        lineHeight = 18.sp,
                        maxLines = if (expanded) 30 else 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (raw.length > 90 || raw.contains("\n")) {
                        Text(
                            text = if (expanded) "بستن متن ▴" else "متن کامل پیامک ▾",
                            color = JibColors.AccentSoft,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .padding(top = 4.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onToggleExpand)
                                .padding(vertical = 2.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            if (deleted) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PillButton(
                        text = "بازگردانی",
                        onClick = onRestore,
                        modifier = Modifier.weight(1.3f),
                        background = JibColors.Income,
                        contentColor = Color(0xFF12251B),
                        height = 40.dp,
                        fontSize = 12
                    )
                    PillButton(
                        text = "حذف دائمی",
                        onClick = onPermanentDelete,
                        modifier = Modifier.weight(1f),
                        background = JibColors.SurfaceHi,
                        contentColor = JibColors.Expense,
                        borderColor = JibColors.Expense.copy(alpha = 0.4f),
                        height = 40.dp,
                        fontSize = 12,
                        bold = false
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PillButton(
                        text = if (category == null) "دسته‌بندی" else "تغییر دسته",
                        onClick = onCategorize,
                        modifier = Modifier.weight(1.6f),
                        height = 40.dp,
                        fontSize = 12
                    )
                    PillButton(
                        text = "حذف",
                        onClick = onSoftDelete,
                        modifier = Modifier.weight(0.8f),
                        background = JibColors.SurfaceHi,
                        contentColor = JibColors.Expense,
                        borderColor = JibColors.Expense.copy(alpha = 0.4f),
                        height = 40.dp,
                        fontSize = 12,
                        bold = false
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CategoryPickerSheet(
    tx: TransactionEntity,
    categories: List<CategoryEntity>,
    rules: List<com.jibyar.app.data.CategoryRuleEntity>,
    onDismiss: () -> Unit,
    onCreateRule: (keyword: String, categoryId: Long) -> Unit,
    onSelect: (CategoryEntity) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val suggestion = remember(tx.id, tx.categoryId, tx.rawSms, tx.note, rules, categories) {
        SmartCategoryMatcher.suggest(
            SmartCategoryMatcher.matchText(tx.note, tx.rawSms, tx.blockName),
            rules,
            categories
        )
    }
    var makeRule by remember(tx.id) { mutableStateOf(false) }
    var ruleKeyword by remember(tx.id) {
        mutableStateOf(
            SmartCategoryMatcher.keywordFromText(
                tx.blockName?.takeIf { it.isNotBlank() } ?: tx.note.ifBlank { tx.rawSms.orEmpty() }
            )
        )
    }
    val categoryMap = remember(categories) { categories.associateBy { it.id } }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = JibColors.Surface,
        dragHandle = { BottomSheetDefaults.DragHandle(color = JibColors.Ring) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 26.dp)
        ) {
            Text(
                text = "دسته‌بندی تراکنش",
                color = JibColors.TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = (tx.blockName?.takeIf { it.isNotBlank() } ?: "پیامک بانکی") + " • " +
                    (if (tx.type == TxType.INCOME) "واریز " else "برداشت ") + Persian.moneyT(tx.amount),
                color = JibColors.TextSecondary,
                fontSize = 12.sp
            )
            Spacer(Modifier.height(12.dp))
            if (suggestion != null && suggestion.id != tx.categoryId) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(JibColors.Accent.copy(alpha = 0.16f))
                        .border(1.dp, JibColors.Accent.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                        .clickable { onSelect(suggestion) }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PhosphorIcon(icon = "magic_wand", size = 17.dp, tint = JibColors.AccentSoft)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "پیشنهاد هوشمند: ${suggestion.name} — بزن تا انتخاب شود",
                        color = JibColors.AccentSoft,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(10.dp))
            }

            // ---------- ساخت قانون خودکار از همین دسته‌بندی ----------
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(JibColors.SurfaceHi)
                    .clickable { makeRule = !makeRule }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PhosphorIcon(
                    icon = if (makeRule) "check" else "magic_wand",
                    size = 15.dp,
                    tint = if (makeRule) JibColors.Income else JibColors.TextSecondary
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "قانون خودکار بساز تا بعدی‌ها پیشنهاد شوند",
                    color = if (makeRule) JibColors.TextPrimary else JibColors.TextSecondary,
                    fontSize = 11.sp,
                    modifier = Modifier.weight(1f)
                )
            }
            if (makeRule) {
                Spacer(Modifier.height(6.dp))
                JibTextField(
                    value = ruleKeyword,
                    onValueChange = { ruleKeyword = it },
                    placeholder = "کلیدواژه‌ی قانون",
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(Modifier.height(12.dp))
            if (categories.isEmpty()) {
                Text(
                    "هنوز دسته‌ای نساخته‌ای. از خانه یا تب «ثبت» یک دسته بساز.",
                    color = JibColors.Warning,
                    fontSize = 12.sp
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { cat ->
                        val selected = tx.categoryId == cat.id
                        val parent = cat.parentId?.let { categoryMap[it] }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) JibColors.Hero else JibColors.SurfaceHi)
                                .border(
                                    1.dp,
                                    if (selected) JibColors.HeroBorder else JibColors.Hairline,
                                    RoundedCornerShape(14.dp)
                                )
                                .clickable {
                                    if (makeRule && ruleKeyword.isNotBlank()) {
                                        onCreateRule(ruleKeyword, cat.id)
                                    }
                                    onSelect(cat)
                                }
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircleIcon(icon = cat.icon, size = 36.dp, iconSize = 16)
                            Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = if (parent != null) "↳ ${cat.name}" else cat.name,
                                    color = JibColors.TextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                )
                                if (parent != null) {
                                    Text(
                                        text = "زیردسته‌ی ${parent.name}",
                                        color = JibColors.TextSecondary,
                                        fontSize = 9.sp
                                    )
                                }
                            }
                            if (selected) {
                                PhosphorIcon(icon = "check", size = 18.dp, tint = JibColors.Income)
                            }
                        }
                    }
                }
            }
        }
    }
}
