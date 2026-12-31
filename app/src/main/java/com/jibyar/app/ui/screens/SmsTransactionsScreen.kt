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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jibyar.app.core.JalaliDate
import com.jibyar.app.core.Persian
import com.jibyar.app.core.SmsRecognizedFilter
import com.jibyar.app.core.SmsTxFilter
import com.jibyar.app.data.CategoryEntity
import com.jibyar.app.data.TransactionEntity
import com.jibyar.app.data.TxType
import com.jibyar.app.ui.MainViewModel
import com.jibyar.app.ui.components.BadgeChip
import com.jibyar.app.ui.components.CircleIcon
import com.jibyar.app.ui.components.ConfirmDialog
import com.jibyar.app.ui.components.EmptyText
import com.jibyar.app.ui.components.JibCard
import com.jibyar.app.ui.components.JibHeader
import com.jibyar.app.ui.components.PillButton
import com.jibyar.app.ui.theme.JibColors

/**
 * صفحه‌ی «پیامک‌های شناسایی‌شده»:
 * همه‌ی تراکنش‌هایی که از پیامک بانکی ساخته شده‌اند (دسته‌بندی‌شده و نشده)
 * از جدیدترین به قدیمی‌ترین بر اساس زمان واقعی پیامک.
 * هر ردیف: نام بلوک، مبلغ، نوع (برداشت/واریز)، مانده (اگر باشد)، تاریخ و ساعت شمسی،
 * برچسب دسته یا «بدون دسته»، پیش‌نمایش متن پیامک (قابل گسترش)، دکمه‌ی «دسته‌بندی» و «حذف» با تأیید.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SmsTransactionsScreen(
    vm: MainViewModel,
    onBack: () -> Unit
) {
    val transactions by vm.transactions.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val categoryMap = remember(categories) { categories.associateBy { it.id } }

    var filter by remember { mutableStateOf(SmsTxFilter.ALL) }
    var selectedBlock by remember { mutableStateOf<String?>(null) }
    var expandedId by remember { mutableStateOf<Long?>(null) }
    var pickerTxId by remember { mutableStateOf<Long?>(null) }
    var deleteTxId by remember { mutableStateOf<Long?>(null) }

    val allSms = remember(transactions) { SmsRecognizedFilter.apply(transactions, SmsTxFilter.ALL, null) }
    val blockNames = remember(transactions) { SmsRecognizedFilter.blockNames(transactions) }
    val shown = remember(transactions, filter, selectedBlock) {
        SmsRecognizedFilter.apply(transactions, filter, selectedBlock)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "header") {
            Column {
                JibHeader(title = "پیامک‌های شناسایی‌شده", showBack = true, onBack = onBack)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "همه‌ی تراکنش‌هایی که از پیامک‌های بانکی شناسایی شده‌اند — دسته‌بندی‌شده و دسته‌بندی‌نشده — " +
                        "از جدیدترین به قدیمی‌ترین بر اساس زمان واقعی پیامک.",
                    color = JibColors.TextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 20.sp
                )
                Spacer(Modifier.height(10.dp))

                // ---------- فیلتر نوع تراکنش ----------
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SmsTxFilter.entries.forEach { option ->
                        FilterPill(
                            text = option.label,
                            selected = filter == option,
                            onClick = { filter = option }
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
                    text = "${shown.size} از ${allSms.size} تراکنش پیامکی",
                    color = JibColors.TextSecondary,
                    fontSize = 11.sp
                )
            }
        }

        if (shown.isEmpty()) {
            item(key = "empty") {
                EmptyText(
                    if (allSms.isEmpty()) "هنوز هیچ پیامک بانکی شناسایی‌شده‌ای ثبت نشده است. در «بلوک‌های پیامک» یک بلوک بساز یا اسکن کن."
                    else "با این فیلتر تراکنشی پیدا نشد."
                )
            }
        } else {
            items(items = shown, key = { it.id }) { tx ->
                SmsTxCard(
                    tx = tx,
                    category = tx.categoryId?.let { categoryMap[it] },
                    expanded = expandedId == tx.id,
                    onToggleExpand = { expandedId = if (expandedId == tx.id) null else tx.id },
                    onCategorize = { pickerTxId = tx.id },
                    onDelete = { deleteTxId = tx.id }
                )
            }
        }

        item(key = "footer") { Spacer(Modifier.height(18.dp)) }
    }

    // ---------- انتخاب دسته ----------
    val pickerTx = transactions.firstOrNull { it.id == pickerTxId }
    if (pickerTx != null) {
        CategoryPickerSheet(
            tx = pickerTx,
            categories = categories,
            onDismiss = { pickerTxId = null },
            onSelect = { category ->
                vm.categorizeTransaction(pickerTx, category.id)
                pickerTxId = null
            }
        )
    }

    // ---------- تأیید حذف ----------
    val deleteTx = transactions.firstOrNull { it.id == deleteTxId }
    if (deleteTx != null) {
        ConfirmDialog(
            title = "حذف تراکنش پیامکی",
            text = buildString {
                append("تراکنش ")
                append(if (deleteTx.type == TxType.INCOME) "واریز " else "برداشت ")
                append(Persian.moneyT(deleteTx.amount))
                deleteTx.blockName?.takeIf { it.isNotBlank() }?.let { append(" از «$it»") }
                append(" برای همیشه حذف می‌شود. مطمئنی؟")
            },
            confirmText = "حذف",
            confirmColor = JibColors.Expense,
            onConfirm = {
                vm.deleteTransaction(deleteTx)
                deleteTxId = null
            },
            onDismiss = { deleteTxId = null }
        )
    }
}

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
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onCategorize: () -> Unit,
    onDelete: () -> Unit
) {
    val isIncome = tx.type == TxType.INCOME
    val typeText = if (isIncome) "واریز" else "برداشت"
    val typeColor = if (isIncome) JibColors.Income else JibColors.Expense
    val sign = if (isIncome) "+" else "−"
    val date = JalaliDate.fromMillis(tx.createdAt)
    val dateText = (date?.formatLong() ?: tx.dateJalali) + " • " + Persian.timeOfDay(tx.createdAt)

    JibCard(
        modifier = Modifier.fillMaxWidth(),
        borderColor = if (tx.needsCategorization || tx.categoryId == null) JibColors.Accent.copy(alpha = 0.5f) else JibColors.Hairline
    ) {
        Column(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircleIcon(
                    icon = category?.icon ?: "📩",
                    size = 44.dp,
                    iconSize = 20,
                    ringColor = if (category == null) JibColors.AccentSoft else JibColors.Ring
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = tx.blockName?.takeIf { it.isNotBlank() } ?: "پیامک بانکی",
                        color = JibColors.TextPrimary,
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
                        color = typeColor,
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
                    BadgeChip(text = "${category.icon} ${category.name}", color = JibColors.AccentSoft)
                } else {
                    BadgeChip(text = "بدون دسته", color = JibColors.Warning)
                }
                if (tx.balanceAfter != null) {
                    BadgeChip(text = "مانده: ${Persian.moneyT(tx.balanceAfter)}", color = JibColors.TextSecondary)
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
                    onClick = onDelete,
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CategoryPickerSheet(
    tx: TransactionEntity,
    categories: List<CategoryEntity>,
    onDismiss: () -> Unit,
    onSelect: (CategoryEntity) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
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
                                .clickable { onSelect(cat) }
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircleIcon(icon = cat.icon, size = 36.dp, iconSize = 16)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = cat.name,
                                color = JibColors.TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.weight(1f)
                            )
                            if (selected) {
                                Text("✓", color = JibColors.Income, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
