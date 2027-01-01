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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.jibyar.app.R
import com.jibyar.app.core.AmountFormatting
import com.jibyar.app.core.AssetCategory
import com.jibyar.app.core.AssetMath
import com.jibyar.app.core.JalaliDate
import com.jibyar.app.core.MarketCatalog
import com.jibyar.app.core.MarketItem
import com.jibyar.app.core.Persian
import com.jibyar.app.data.AssetEntity
import com.jibyar.app.data.CachedRateEntity
import com.jibyar.app.ui.MainViewModel
import com.jibyar.app.ui.components.BadgeChip
import com.jibyar.app.ui.components.ConfirmDialog
import com.jibyar.app.ui.components.EmptyText
import com.jibyar.app.ui.components.GroupedNumberVisualTransformation
import com.jibyar.app.ui.components.HeroCard
import com.jibyar.app.ui.components.JibCard
import com.jibyar.app.ui.components.JibChip
import com.jibyar.app.ui.components.JibHeader
import com.jibyar.app.ui.components.JibText as Text
import com.jibyar.app.ui.components.JibTextField
import com.jibyar.app.ui.components.PillButton
import com.jibyar.app.ui.components.SectionTitle
import com.jibyar.app.ui.components.SegmentedTabs
import com.jibyar.app.ui.icons.PhosphorIcon
import com.jibyar.app.ui.theme.JibColors

/**
 * صفحه‌ی «دارایی‌ها» (نسخه‌ی 1.6.0): سبد ارز، طلا، سکه و کریپتو با نرخ لحظه‌ای.
 * نرخ‌ها از اینترنت به‌روز می‌شوند و آخرین نرخ‌های کش‌شده در قطعی اینترنت نمایش داده می‌شوند؛
 * کاربر می‌تواند برای هر آیتم نرخ دستی هم بگذارد.
 */
@Composable
fun AssetsScreen(vm: MainViewModel, onBack: () -> Unit) {
    val assets by vm.assets.collectAsStateWithLifecycle()
    val cachedRates by vm.cachedRates.collectAsStateWithLifecycle()
    val rateMap = remember(cachedRates) { cachedRates.associateBy { it.code.uppercase() } }

    var tab by rememberSaveable { mutableStateOf(0) }
    var showAdd by remember { mutableStateOf(false) }
    var editTarget by remember { mutableStateOf<AssetEntity?>(null) }
    var deleteTarget by remember { mutableStateOf<AssetEntity?>(null) }
    var rateTargetCode by remember { mutableStateOf<String?>(null) }
    var refreshing by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var messageIsError by remember { mutableStateOf(false) }

    // ردیف‌های کدهای حذف‌شده از کاتالوگ (مثل XAUUSD قدیمی) بدون کرش و بدون حذف داده نادیده گرفته می‌شوند
    val supportedAssets = remember(assets) { assets.filter { MarketCatalog.find(it.code) != null } }
    val totalValue = remember(supportedAssets, rateMap) { AssetMath.totalValue(supportedAssets, rateMap) }
    val hasAnyCost = remember(supportedAssets) { AssetMath.hasAnyCost(supportedAssets) }
    val totalCost = remember(supportedAssets, rateMap) { AssetMath.totalCost(supportedAssets, rateMap) }
    val totalProfit = remember(supportedAssets, rateMap) { AssetMath.totalProfit(supportedAssets, rateMap) }
    val lastUpdated = remember(rateMap) { AssetMath.lastUpdatedAt(rateMap) }

    val selectedCategory: AssetCategory? = when (tab) {
        1 -> AssetCategory.CURRENCY
        2 -> AssetCategory.GOLD_COIN
        3 -> AssetCategory.CRYPTO
        else -> null
    }
    val shownAssets = supportedAssets.filter { a ->
        selectedCategory == null || MarketCatalog.find(a.code)?.category == selectedCategory
    }
    val catalogItems = MarketCatalog.inCategory(selectedCategory)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        JibHeader(title = "دارایی‌ها", showBack = true, onBack = onBack)

        Spacer(Modifier.height(6.dp))

        Text(
            text = "سبد ارز، طلا، سکه و کریپتو با نرخ لحظه‌ای. نرخ‌ها فقط برای نمایش ارزش دارایی‌هایت استفاده می‌شوند.",
            color = JibColors.TextSecondary,
            fontSize = 12.sp,
            lineHeight = 20.sp
        )

        Spacer(Modifier.height(12.dp))

        // ---------- کارت جمع ارزش سبد ----------
        HeroCard(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth()) {
                Text(
                    text = "جمع ارزش سبد دارایی",
                    color = JibColors.HeroText.copy(alpha = 0.85f),
                    fontSize = 13.sp
                )
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = Persian.money(totalValue),
                        color = JibColors.HeroText,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "تومان",
                        color = JibColors.HeroTextDim,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
                if (hasAnyCost) {
                    Spacer(Modifier.height(8.dp))
                    val profitColor = if (totalProfit >= 0) JibColors.Income else JibColors.Expense
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val sign = if (totalProfit >= 0) "+" else "−"
                        Text(
                            text = "سود/زیان کل: $sign${Persian.moneyT(kotlin.math.abs(totalProfit))}",
                            color = profitColor,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.width(8.dp))
                        val pct = if (totalCost > 0L) totalProfit.toDouble() / totalCost.toDouble() * 100.0 else null
                        Text(
                            text = AssetMath.formatChangePercent(pct),
                            color = profitColor,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (lastUpdated != null)
                            "آخرین به‌روزرسانی: ${JalaliDate.fromMillis(lastUpdated).formatLong()} • ${Persian.timeOfDay(lastUpdated)}"
                        else "هنوز نرخی ثبت نشده؛ «به‌روزرسانی لحظه‌ای» را بزن",
                        color = JibColors.HeroTextDim,
                        fontSize = 10.sp,
                        lineHeight = 16.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    PillButton(
                        text = if (refreshing) "در حال به‌روزرسانی…" else "به‌روزرسانی لحظه‌ای",
                        iconRes = R.drawable.ic_ph_update,
                        onClick = {
                            if (refreshing) return@PillButton
                            refreshing = true
                            message = null
                            vm.refreshRates { ok, _ ->
                                refreshing = false
                                messageIsError = !ok
                                message = if (ok) "نرخ‌ها به‌روز شد." else "اتصال برقرار نشد؛ آخرین نرخ‌های ذخیره‌شده نمایش داده می‌شود."
                            }
                        },
                        enabled = !refreshing,
                        background = JibColors.Accent,
                        height = 36.dp,
                        fontSize = 11,
                        modifier = Modifier.width(152.dp)
                    )
                }
            }
        }

        if (message != null) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = message ?: "",
                color = if (messageIsError) JibColors.Warning else JibColors.Income,
                fontSize = 11.sp,
                lineHeight = 17.sp
            )
        }

        Spacer(Modifier.height(14.dp))

        SegmentedTabs(
            options = listOf("همه", "ارز", "طلا و سکه", "کریپتو"),
            selectedIndex = tab,
            onSelect = { tab = it }
        )

        Spacer(Modifier.height(14.dp))

        // ---------- افزودن دارایی ----------
        PillButton(
            text = "افزودن دارایی",
            onClick = { showAdd = true },
            modifier = Modifier.fillMaxWidth(),
            background = JibColors.Accent,
            height = 46.dp,
            fontSize = 13
        )

        Spacer(Modifier.height(16.dp))

        SectionTitle("دارایی‌های من (${shownAssets.size})")
        Spacer(Modifier.height(8.dp))
        if (shownAssets.isEmpty()) {
            EmptyText("در این بخش دارایی‌ای نداری. با «افزودن دارایی» اولین مورد را ثبت کن.")
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                shownAssets.forEach { asset ->
                    AssetHoldingRow(
                        asset = asset,
                        rate = rateMap[asset.code.uppercase()],
                        rateMap = rateMap,
                        onClick = { editTarget = asset },
                        onSetRate = { rateTargetCode = asset.code }
                    )
                }
            }
        }

        Spacer(Modifier.height(20.dp))

        // ---------- نرخ لحظه‌ای آیتم‌ها ----------
        SectionTitle("نرخ لحظه‌ای")
        Spacer(Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            catalogItems.forEach { item ->
                CatalogRateRow(
                    item = item,
                    rate = rateMap[item.code.uppercase()],
                    onClick = { rateTargetCode = item.code }
                )
            }
        }

        Spacer(Modifier.height(28.dp))
    }

    if (showAdd) {
        AssetEditDialog(
            vm = vm,
            existing = null,
            onDismiss = { showAdd = false }
        )
    }

    val editing = editTarget
    if (editing != null) {
        AssetEditDialog(
            vm = vm,
            existing = editing,
            onDismiss = { editTarget = null },
            onDelete = {
                editTarget = null
                deleteTarget = editing
            }
        )
    }

    val deleting = deleteTarget
    if (deleting != null) {
        val item = MarketCatalog.find(deleting.code)
        ConfirmDialog(
            title = "حذف دارایی",
            text = "«${item?.nameFa ?: deleting.code}» با مقدار ${AssetMath.formatQuantity(deleting.quantity)} ${item?.unitFa ?: ""} از سبد حذف شود؟",
            confirmText = "حذف",
            confirmColor = JibColors.Expense,
            onConfirm = {
                vm.deleteAsset(deleting)
                deleteTarget = null
            },
            onDismiss = { deleteTarget = null }
        )
    }

    val rateCode = rateTargetCode
    if (rateCode != null) {
        val item = MarketCatalog.find(rateCode)
        if (item != null) {
            ManualRateDialog(
                item = item,
                existing = rateMap[item.code.uppercase()],
                onDismiss = { rateTargetCode = null },
                onSave = { priceToman ->
                    vm.setManualRate(item.code, priceToman)
                    rateTargetCode = null
                },
                onClear = {
                    vm.clearManualRate(item.code)
                    rateTargetCode = null
                }
            )
        } else {
            rateTargetCode = null
        }
    }
}

// ---------------------------------------------------------------- ردیف دارایی

@Composable
private fun AssetHoldingRow(
    asset: AssetEntity,
    rate: CachedRateEntity?,
    rateMap: Map<String, CachedRateEntity>,
    onClick: () -> Unit,
    onSetRate: () -> Unit
) {
    val item = MarketCatalog.find(asset.code)
    val price = rate?.takeIf { it.priceToman > 0L }?.priceToman
    val value = AssetMath.valueToman(asset, rateMap)
    val profit = AssetMath.profitToman(asset, rateMap)
    val change = rate?.changePercent
    val changeColor = when {
        change == null -> JibColors.TextSecondary
        change > 0 -> JibColors.Income
        change < 0 -> JibColors.Expense
        else -> JibColors.TextSecondary
    }

    JibCard(modifier = Modifier.fillMaxWidth(), onClick = onClick, contentPadding = 12.dp) {
        Column(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ItemBadge(item = item, code = asset.code, size = 40.dp)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = item?.nameFa ?: asset.code,
                        color = JibColors.TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "${AssetMath.formatQuantity(asset.quantity)} ${item?.unitFa ?: ""}" +
                            if (asset.note.isNotBlank()) " • ${asset.note}" else "",
                        color = JibColors.TextSecondary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.End) {
                    if (value != null) {
                        Text(
                            text = Persian.moneyT(value),
                            color = JibColors.TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        Text("نرخ خرید نامشخص", color = JibColors.Warning, fontSize = 11.sp)
                    }
                    if (price != null) {
                        Spacer(Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "هر ${item?.unitFa ?: "واحد"}: ${Persian.money(price)}",
                                color = JibColors.TextSecondary,
                                fontSize = 10.sp
                            )
                        }
                    }
                }
            }
            if (profit != null || change != null) {
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (change != null) {
                        val c = changeColor
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(c.copy(alpha = 0.14f))
                                .padding(horizontal = 7.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = AssetMath.formatChangePercent(change),
                                color = c,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    if (profit != null) {
                        Spacer(Modifier.width(8.dp))
                        val profitColor = if (profit >= 0) JibColors.Income else JibColors.Expense
                        val sign = if (profit >= 0) "+" else "−"
                        Text(
                            text = "سود/زیان: $sign${Persian.moneyT(kotlin.math.abs(profit))}",
                            color = profitColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    if (rate?.isManual == true) {
                        BadgeChip(text = "نرخ دستی", color = JibColors.Warning)
                    } else if (price == null) {
                        Text(
                            text = "تنظیم نرخ",
                            color = JibColors.AccentSoft,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onSetRate)
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CatalogRateRow(item: MarketItem, rate: CachedRateEntity?, onClick: () -> Unit) {
    val change = rate?.changePercent
    val changeColor = when {
        change == null -> JibColors.TextSecondary
        change > 0 -> JibColors.Income
        change < 0 -> JibColors.Expense
        else -> JibColors.TextSecondary
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(JibColors.Surface)
            .border(1.dp, JibColors.Hairline, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ItemBadge(item = item, code = item.code, size = 32.dp)
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = item.nameFa,
                    color = JibColors.TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                if (rate?.isManual == true) {
                    Spacer(Modifier.width(5.dp))
                    BadgeChip(text = "دستی", color = JibColors.Warning)
                }
            }
            Text(
                text = item.unitFa + " • " + item.category.label,
                color = JibColors.TextSecondary,
                fontSize = 10.sp,
                maxLines = 1
            )
        }
        Spacer(Modifier.width(6.dp))
        Column(horizontalAlignment = Alignment.End) {
            if (rate != null && rate.priceToman > 0L) {
                Text(
                    text = Persian.moneyT(rate.priceToman),
                    color = JibColors.TextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            } else {
                Text("برای تنظیم نرخ بزن", color = JibColors.Warning, fontSize = 10.sp)
            }
            if (change != null) {
                Text(
                    text = AssetMath.formatChangePercent(change),
                    color = changeColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun ItemBadge(item: MarketItem?, code: String, size: androidx.compose.ui.unit.Dp) {
    val color = item?.color ?: MarketCatalog.colorOf(code)
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(color.copy(alpha = 0.20f))
            .border(1.dp, color.copy(alpha = 0.55f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = item?.shortLabel ?: code.take(4).uppercase(),
            color = com.jibyar.app.ui.components.iconTintFor(color),
            fontSize = if (size >= 38.dp) 10.sp else 8.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

// ---------------------------------------------------------------- دیالوگ افزودن/ویرایش دارایی

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AssetEditDialog(
    vm: MainViewModel,
    existing: AssetEntity?,
    onDismiss: () -> Unit,
    onDelete: (() -> Unit)? = null
) {
    var code by remember { mutableStateOf(existing?.code ?: MarketCatalog.items.first().code) }
    var quantityText by remember { mutableStateOf(existing?.let { AssetMath.formatQuantity(it.quantity) } ?: "") }
    var buyPriceText by remember { mutableStateOf(existing?.buyPriceToman?.toString() ?: "") }
    var note by remember { mutableStateOf(existing?.note ?: "") }
    var error by remember { mutableStateOf<String?>(null) }
    val selectedItem = MarketCatalog.find(code)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = JibColors.SurfaceHi,
        title = {
            Text(
                text = if (existing == null) "افزودن دارایی" else "ویرایش دارایی",
                color = JibColors.TextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text("انتخاب آیتم", color = JibColors.TextSecondary, fontSize = 11.sp)
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MarketCatalog.items.forEach { item ->
                        JibChip(
                            text = item.nameFa,
                            selected = code == item.code,
                            onClick = { code = item.code }
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text("مقدار", color = JibColors.TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(4.dp))
                JibTextField(
                    value = quantityText,
                    onValueChange = { quantityText = AmountFormatting.sanitizeNumericInput(it, allowDecimal = true); error = null },
                    placeholder = "مقدار — مثلاً 0.05 ${selectedItem?.unitFa ?: ""}",
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal
                    ),
                    visualTransformation = GroupedNumberVisualTransformation(allowDecimal = true),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "میانگین قیمت خرید هر واحد (تومان)",
                    color = JibColors.TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.height(4.dp))
                JibTextField(
                    value = buyPriceText,
                    onValueChange = { buyPriceText = AmountFormatting.sanitizeNumericInput(it, allowDecimal = false); error = null },
                    placeholder = "قیمت خرید هر واحد به تومان (اختیاری)",
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        keyboardType = androidx.compose.ui.text.input.KeyboardType.Number
                    ),
                    visualTransformation = GroupedNumberVisualTransformation(allowDecimal = false),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Text("یادداشت (اختیاری)", color = JibColors.TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(4.dp))
                JibTextField(
                    value = note,
                    onValueChange = { note = it },
                    placeholder = "یادداشت (اختیاری) — مثلاً صرافی، کیف پول…",
                    modifier = Modifier.fillMaxWidth()
                )

                if (error != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(error ?: "", color = JibColors.Expense, fontSize = 11.sp)
                }

                if (onDelete != null) {
                    Spacer(Modifier.height(10.dp))
                    TextButton(onClick = onDelete) {
                        Text("حذف این دارایی", color = JibColors.Expense, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val quantity = AssetMath.parseQuantity(quantityText)
                    if (quantity == null) {
                        error = "مقدار را درست وارد کن (عدد بزرگ‌تر از صفر)."
                        return@TextButton
                    }
                    val buyPrice = buyPriceText.trim().takeIf { it.isNotEmpty() }?.let { Persian.parseLong(it) }
                    if (buyPriceText.trim().isNotEmpty() && (buyPrice == null || buyPrice <= 0L)) {
                        error = "قیمت خرید باید یک عدد مثبت به تومان باشد."
                        return@TextButton
                    }
                    val entity = AssetEntity(
                        id = existing?.id ?: 0L,
                        code = code,
                        quantity = quantity,
                        buyPriceToman = buyPrice,
                        note = note.trim(),
                        updatedAt = existing?.updatedAt ?: System.currentTimeMillis()
                    )
                    vm.saveAsset(entity) { onDismiss() }
                }
            ) {
                Text("ذخیره", color = JibColors.AccentSoft, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف", color = JibColors.TextSecondary) }
        }
    )
}

// ---------------------------------------------------------------- دیالوگ نرخ دستی

@Composable
private fun ManualRateDialog(
    item: MarketItem,
    existing: CachedRateEntity?,
    onDismiss: () -> Unit,
    onSave: (Long) -> Unit,
    onClear: () -> Unit
) {
    var priceText by remember {
        mutableStateOf(
            existing?.takeIf { it.isManual }?.priceToman?.takeIf { it > 0L }?.toString() ?: ""
        )
    }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = JibColors.SurfaceHi,
        title = {
            Text("نرخ دستی ${item.nameFa}", color = JibColors.TextPrimary, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(Modifier.fillMaxWidth()) {
                Text(
                    text = "قیمت هر ${item.unitFa} را به تومان وارد کن؛ تا وقتی این نرخ را پاک نکنی، «به‌روزرسانی لحظه‌ای» آن را تغییر نمی‌دهد.",
                    color = JibColors.TextSecondary,
                    fontSize = 11.sp,
                    lineHeight = 17.sp
                )
                Spacer(Modifier.height(8.dp))
                JibTextField(
                    value = priceText,
                    onValueChange = { priceText = AmountFormatting.sanitizeNumericInput(it, allowDecimal = false); error = null },
                    placeholder = "مثلاً 301106",
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        keyboardType = androidx.compose.ui.text.input.KeyboardType.Number
                    ),
                    visualTransformation = GroupedNumberVisualTransformation(allowDecimal = false),
                    modifier = Modifier.fillMaxWidth()
                )
                if (existing != null && existing.priceToman > 0L && !existing.isManual) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "نرخ لحظه‌ای فعلی: ${Persian.moneyT(existing.priceToman)}",
                        color = JibColors.TextSecondary,
                        fontSize = 10.sp
                    )
                }
                if (error != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(error ?: "", color = JibColors.Expense, fontSize = 11.sp)
                }
                if (existing?.isManual == true) {
                    Spacer(Modifier.height(6.dp))
                    TextButton(onClick = onClear) {
                        Text("حذف نرخ دستی (بازگشت به نرخ لحظه‌ای)", color = JibColors.Warning, fontSize = 11.sp)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val value = Persian.parseLong(priceText)
                    if (value == null || value <= 0L) {
                        error = "نرخ باید یک عدد مثبت به تومان باشد."
                        return@TextButton
                    }
                    onSave(value)
                }
            ) {
                Text("ذخیره", color = JibColors.AccentSoft, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف", color = JibColors.TextSecondary) }
        }
    )
}
