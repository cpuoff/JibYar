package com.jibyar.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.draw.paint
import androidx.compose.material3.Icon
import com.jibyar.app.R
import com.jibyar.app.core.JalaliCalendar
import com.jibyar.app.core.JalaliDate
import com.jibyar.app.core.Persian
import com.jibyar.app.data.CategoryEntity
import com.jibyar.app.data.TxType
import com.jibyar.app.ui.theme.JibColors

// ---------------------------------------------------------------- فیلد متنی

@Composable
fun JibTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    label: String? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    textStyle: TextStyle = TextStyle(color = JibColors.TextPrimary, fontSize = 15.sp),
    trailing: (@Composable () -> Unit)? = null,
    isError: Boolean = false
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        placeholder = placeholder?.let { ph -> { Text(ph, color = JibColors.TextSecondary, fontSize = 14.sp) } },
        label = label?.let { lb -> { Text(lb, color = JibColors.TextSecondary, fontSize = 13.sp) } },
        singleLine = singleLine,
        minLines = minLines,
        maxLines = maxLines,
        keyboardOptions = keyboardOptions,
        textStyle = textStyle,
        shape = RoundedCornerShape(14.dp),
        isError = isError,
        trailingIcon = trailing,
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = JibColors.TextPrimary,
            unfocusedTextColor = JibColors.TextPrimary,
            focusedContainerColor = JibColors.Surface,
            unfocusedContainerColor = JibColors.Surface,
            cursorColor = JibColors.Accent,
            focusedBorderColor = JibColors.Accent,
            unfocusedBorderColor = JibColors.Ring,
            focusedPlaceholderColor = JibColors.TextSecondary,
            unfocusedPlaceholderColor = JibColors.TextSecondary,
            focusedLabelColor = JibColors.TextSecondary,
            unfocusedLabelColor = JibColors.TextSecondary,
            errorBorderColor = JibColors.Expense,
            errorCursorColor = JibColors.Expense
        )
    )
}

// ---------------------------------------------------------------- دکمه‌ها و کارت‌ها

@Composable
fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    background: Color = JibColors.Accent,
    contentColor: Color = Color.White,
    borderColor: Color? = null,
    enabled: Boolean = true,
    height: Dp = 50.dp,
    fontSize: Int = 15,
    bold: Boolean = true
) {
    Box(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(16.dp))
            .background(if (enabled) background else background.copy(alpha = 0.4f))
            .then(if (borderColor != null) Modifier.border(1.dp, borderColor, RoundedCornerShape(16.dp)) else Modifier)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (enabled) contentColor else contentColor.copy(alpha = 0.5f),
            fontSize = fontSize.sp,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Composable
fun JibCard(
    modifier: Modifier = Modifier,
    color: Color = JibColors.Surface,
    borderColor: Color? = null,
    contentPadding: Dp = 14.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    var m = modifier
        .clip(RoundedCornerShape(18.dp))
        .background(color)
    if (borderColor != null) m = m.border(1.dp, borderColor, RoundedCornerShape(18.dp))
    if (onClick != null) m = m.clickable(onClick = onClick)
    Box(m.padding(contentPadding)) { content() }
}

@Composable
fun HeroCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.verticalGradient(listOf(JibColors.HeroTop, JibColors.Hero)))
            .border(1.dp, JibColors.HeroBorder, RoundedCornerShape(22.dp))
            .padding(18.dp)
    ) { content() }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, trailing: (@Composable () -> Unit)? = null) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text, color = JibColors.TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        if (trailing != null) trailing()
    }
}

@Composable
fun EmptyText(text: String, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().padding(vertical = 18.dp), contentAlignment = Alignment.Center) {
        Text(text, color = JibColors.TextSecondary, fontSize = 13.sp, textAlign = TextAlign.Center)
    }
}

@Composable
fun HorizontalDivider(color: Color = JibColors.Divider) {
    Box(Modifier.fillMaxWidth().height(1.dp).background(color))
}

// ---------------------------------------------------------------- هدر صفحه

@Composable
fun PocketBadge(size: Dp = 42.dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.3f))
            .background(JibColors.Hero)
            .border(1.dp, JibColors.HeroBorder, RoundedCornerShape(size * 0.3f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(id = R.drawable.ic_pocket),
            contentDescription = null,
            tint = Color.Unspecified,
            modifier = Modifier.size(size * 0.56f)
        )
    }
}

@Composable
fun BackPill(onBack: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(JibColors.Surface)
            .border(1.dp, JibColors.Ring, RoundedCornerShape(14.dp))
            .clickable(onClick = onBack)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Text("برگشت ←", color = JibColors.TextPrimary, fontSize = 13.sp)
    }
}

@Composable
fun JibHeader(title: String? = null, showBack: Boolean = false, onBack: () -> Unit = {}) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showBack) {
            BackPill(onBack = onBack)
            Spacer(Modifier.width(10.dp))
        }
        Text(
            text = JalaliDate.today().formatLong(),
            color = JibColors.TextSecondary,
            fontSize = 13.sp
        )
        Spacer(Modifier.weight(1f))
        if (!title.isNullOrBlank()) {
            Text(title, color = JibColors.TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(10.dp))
        }
        PocketBadge()
    }
}

// ---------------------------------------------------------------- دایره‌های آیکون

@Composable
fun CircleIcon(
    icon: String,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    size: Dp = 62.dp,
    iconSize: Int = 26,
    ringColor: Color = JibColors.Ring,
    onClick: (() -> Unit)? = null
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(if (selected) JibColors.Accent else JibColors.Surface)
            .border(
                width = if (selected) 2.dp else 1.5.dp,
                color = if (selected) JibColors.AccentSoft else ringColor,
                shape = CircleShape
            )
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Text(icon, fontSize = iconSize.sp)
    }
}

@Composable
fun CategoryCircle(
    category: CategoryEntity,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    size: Dp = 62.dp,
    onClick: (() -> Unit)? = null
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        CircleIcon(icon = category.icon, selected = selected, size = size, onClick = onClick)
        Spacer(Modifier.height(6.dp))
        Text(
            text = category.name,
            color = if (selected) JibColors.TextPrimary else JibColors.TextSecondary,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

// ---------------------------------------------------------------- نوار پیشرفت

@Composable
fun ProgressBar(
    fraction: Float,
    color: Color,
    modifier: Modifier = Modifier,
    height: Dp = 8.dp
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(height / 2))
            .background(JibColors.SurfaceHi)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .height(height)
                .clip(RoundedCornerShape(height / 2))
                .background(color)
        )
    }
}

// ---------------------------------------------------------------- نوع تراکنش

fun typeLabel(type: String): String = when (type) {
    TxType.INCOME -> "درآمد"
    TxType.SAVING -> "پس‌انداز"
    else -> "هزینه"
}

fun typeColor(type: String): Color = when (type) {
    TxType.INCOME -> JibColors.Income
    TxType.SAVING -> JibColors.Saving
    else -> JibColors.Expense
}

@Composable
fun SegmentedTypePicker(selected: String, onSelect: (String) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(JibColors.Surface)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        val options = listOf(TxType.EXPENSE, TxType.INCOME, TxType.SAVING)
        options.forEach { type ->
            val active = selected == type
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (active) JibColors.Accent else Color.Transparent)
                    .clickable { onSelect(type) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = typeLabel(type),
                    color = if (active) Color.White else JibColors.TextSecondary,
                    fontSize = 14.sp,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                )
            }
        }
    }
}

// ---------------------------------------------------------------- انتخاب تاریخ شمسی

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateDropBox(
    text: String,
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(JibColors.SurfaceHi)
                .border(1.dp, JibColors.Ring, RoundedCornerShape(14.dp))
                .clickable { expanded = true }
                .padding(horizontal = 12.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text, color = JibColors.TextPrimary, fontSize = 15.sp, maxLines = 1)
            Text("⌄", color = JibColors.TextSecondary, fontSize = 13.sp)
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.heightIn(max = 280.dp),
            containerColor = JibColors.SurfaceHi
        ) {
            options.forEachIndexed { index, option ->
                DropdownMenuItem(
                    text = {
                        Text(
                            option,
                            color = if (index == selectedIndex) JibColors.AccentSoft else JibColors.TextPrimary,
                            fontWeight = if (index == selectedIndex) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    onClick = {
                        expanded = false
                        onSelect(index)
                    }
                )
            }
        }
    }
}

/** کادر کشویی عمومی (برای انتخاب روز یادآوری، ساعت و ...) */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JibDropDown(
    text: String,
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(JibColors.SurfaceHi)
                .border(1.dp, JibColors.Ring, RoundedCornerShape(14.dp))
                .clickable { expanded = true }
                .padding(horizontal = 12.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text, color = JibColors.TextPrimary, fontSize = 14.sp, maxLines = 1)
            Text("⌄", color = JibColors.TextSecondary, fontSize = 13.sp)
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.heightIn(max = 280.dp),
            containerColor = JibColors.SurfaceHi
        ) {
            options.forEachIndexed { index, option ->
                DropdownMenuItem(
                    text = {
                        Text(
                            option,
                            color = if (index == selectedIndex) JibColors.AccentSoft else JibColors.TextPrimary,
                            fontWeight = if (index == selectedIndex) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    onClick = {
                        expanded = false
                        onSelect(index)
                    }
                )
            }
        }
    }
}

@Composable
fun JalaliDateRow(date: JalaliDate, onChange: (JalaliDate) -> Unit, modifier: Modifier = Modifier) {
    val days = (1..JalaliCalendar.monthLength(date.year, date.month)).map { Persian.toFa(it.toString()) }
    val months = JalaliCalendar.monthNames.toList()
    val firstYear = 1385
    val lastYear = 1425
    val years = (firstYear..lastYear).map { Persian.toFa(it.toString()) }

    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        DateDropBox(
            text = Persian.toFa(date.day.toString()),
            options = days,
            selectedIndex = date.day - 1,
            onSelect = { idx -> onChange(date.copy(day = idx + 1)) },
            modifier = Modifier.weight(1f)
        )
        DateDropBox(
            text = JalaliCalendar.monthName(date.month),
            options = months,
            selectedIndex = date.month - 1,
            onSelect = { idx ->
                val newMonth = idx + 1
                val newDay = date.day.coerceAtMost(JalaliCalendar.monthLength(date.year, newMonth))
                onChange(JalaliDate(date.year, newMonth, newDay))
            },
            modifier = Modifier.weight(1.35f)
        )
        DateDropBox(
            text = Persian.toFa(date.year.toString()),
            options = years,
            selectedIndex = (date.year - firstYear).coerceIn(0, years.size - 1),
            onSelect = { idx ->
                val newYear = firstYear + idx
                val newDay = date.day.coerceAtMost(JalaliCalendar.monthLength(newYear, date.month))
                onChange(JalaliDate(newYear, date.month, newDay))
            },
            modifier = Modifier.weight(1f)
        )
    }
}

// ---------------------------------------------------------------- ردیف تراکنش

@Composable
fun TransactionRow(
    tx: com.jibyar.app.data.TransactionEntity,
    category: CategoryEntity?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(JibColors.Surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CircleIcon(
            icon = category?.icon ?: "📩",
            size = 44.dp,
            iconSize = 20,
            ringColor = if (tx.needsCategorization) JibColors.AccentSoft else JibColors.Ring
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = tx.note.ifBlank { category?.name ?: blockNameFallback(tx) },
                color = JibColors.TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = buildString {
                    val d = JalaliDate.fromIso(tx.dateJalali)
                    append(d?.formatDayMonth() ?: tx.dateJalali)
                    if (tx.needsCategorization) append(" • دسته‌بندی نشده")
                    else if (category != null) append(" • ${category.name}")
                },
                color = if (tx.needsCategorization) JibColors.AccentSoft else JibColors.TextSecondary,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            val sign = when (tx.type) {
                TxType.INCOME -> "+"
                TxType.SAVING -> "→"
                else -> "−"
            }
            Text(
                text = "$sign ${Persian.money(tx.amount)}",
                color = typeColor(tx.type),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Text("تومان", color = JibColors.TextSecondary, fontSize = 10.sp)
        }
    }
}

private fun blockNameFallback(tx: com.jibyar.app.data.TransactionEntity): String {
    return tx.blockName?.takeIf { it.isNotBlank() } ?: "بدون توضیح"
}

// ---------------------------------------------------------------- دیالوگ‌ها

@Composable
fun ConfirmDialog(
    title: String,
    text: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    confirmColor: Color = JibColors.Accent
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = JibColors.SurfaceHi,
        titleContentColor = JibColors.TextPrimary,
        textContentColor = JibColors.TextSecondary,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = { Text(text) },
        confirmButton = {
            TextButton(onClick = { onConfirm() }) {
                Text(confirmText, color = confirmColor, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف", color = JibColors.TextSecondary)
            }
        }
    )
}

/** هدر بالای صفحه‌های اصلی با فاصله‌ی نوار وضعیت */
@Composable
fun ScreenColumn(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(modifier = modifier) { content() }
}

@Composable
fun StatusBarSpacer() {
    Spacer(Modifier.statusBarsPadding())
}

@Composable
fun NavBarSpacer() {
    Spacer(Modifier.navigationBarsPadding())
}

// Emoji picker list used in category dialog
val CATEGORY_EMOJIS = listOf(
    "✨", "🍽️", "☕", "🛒", "🚕", "📱", "🌐", "🧾", "💊", "🎁",
    "🏠", "📚", "👕", "🎮", "💡", "✈️", "🐾", "💼", "❤️", "🎬"
)
