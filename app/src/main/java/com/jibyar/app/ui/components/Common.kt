package com.jibyar.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jibyar.app.R
import com.jibyar.app.core.BankLogo
import com.jibyar.app.core.BankLogos
import com.jibyar.app.core.CategoryColors
import com.jibyar.app.core.JalaliCalendar
import com.jibyar.app.core.JalaliDate
import com.jibyar.app.core.Persian
import com.jibyar.app.data.CategoryEntity
import com.jibyar.app.data.TxType
import com.jibyar.app.data.customTitle
import com.jibyar.app.ui.icons.PhosphorIcon
import com.jibyar.app.ui.icons.PhosphorIcons
import com.jibyar.app.ui.theme.JibColors
import kotlin.math.abs

private val CardShape = RoundedCornerShape(20.dp)

/** رنگ آیکون داخل دایره‌ی رنگی؛ در دارک مود روشن‌تر و در لایت مود تیره‌تر می‌شود تا روی هر پس‌زمینه خوانا بماند */
fun iconTintFor(tint: Color): Color =
    if (JibColors.isLight) lerp(tint, Color(0xFF1D171B), 0.38f) else lerp(tint, Color.White, 0.22f)

/** رنگ شاخص برای هر آیکون/دسته (برای نشان‌های رنگی و نمودارها) */
fun tintForIcon(icon: String, salt: Long = 0L): Color {
    val palette = JibColors.ChartPalette
    val key = PhosphorIcons.keyOf(icon)
    val hash = key.hashCode() * 31 + salt.toInt()
    return palette[abs(hash) % palette.size]
}

/** رنگ دسته: اگر کاربر رنگ دلخواه انتخاب کرده باشد همان، وگرنه رنگ مشتق از آیکون */
fun categoryTint(icon: String, colorHex: String?): Color =
    CategoryColors.parseHex(colorHex) ?: tintForIcon(icon)

/** رنگ‌های هماهنگ Switch در هر دو تم */
@Composable
fun jibSwitchColors() = androidx.compose.material3.SwitchDefaults.colors(
    checkedThumbColor = Color.White,
    checkedTrackColor = JibColors.Accent,
    uncheckedThumbColor = JibColors.TextSecondary,
    uncheckedTrackColor = JibColors.SurfaceHi,
    uncheckedBorderColor = JibColors.Ring
)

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
    isError: Boolean = false,
    visualTransformation: VisualTransformation = JibFontVisualTransformation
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
        textStyle = textStyle.copy(fontFeatureSettings = "tnum", fontFamily = JibFonts.Default),
        visualTransformation = visualTransformation,
        shape = RoundedCornerShape(16.dp),
        isError = isError,
        trailingIcon = trailing,
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = JibColors.TextPrimary,
            unfocusedTextColor = JibColors.TextPrimary,
            focusedContainerColor = JibColors.Surface,
            unfocusedContainerColor = JibColors.Surface,
            cursorColor = JibColors.AccentSoft,
            focusedBorderColor = JibColors.Accent,
            unfocusedBorderColor = JibColors.Hairline,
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
    bold: Boolean = true,
    iconRes: Int? = null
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
        val shownColor = if (enabled) contentColor else contentColor.copy(alpha = 0.5f)
        if (iconRes != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painter = painterResource(id = iconRes),
                    contentDescription = null,
                    tint = shownColor,
                    modifier = Modifier.size((fontSize + 3).dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = text,
                    color = shownColor,
                    fontSize = fontSize.sp,
                    fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        } else {
            Text(
                text = text,
                color = shownColor,
                fontSize = fontSize.sp,
                fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun JibCard(
    modifier: Modifier = Modifier,
    color: Color = JibColors.Surface,
    borderColor: Color? = JibColors.Hairline,
    contentPadding: Dp = 14.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    var m = modifier
        .clip(CardShape)
        .background(color)
    if (borderColor != null) m = m.border(1.dp, borderColor, CardShape)
    if (onClick != null) m = m.clickable(onClick = onClick)
    Box(m.padding(contentPadding)) { content() }
}

@Composable
fun HeroCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier = modifier
            .shadow(
                elevation = 16.dp,
                shape = RoundedCornerShape(24.dp),
                ambientColor = JibColors.HeroGlow.copy(alpha = 0.35f),
                spotColor = JibColors.HeroGlow.copy(alpha = 0.35f)
            )
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    colorStops = arrayOf(
                        0.0f to Color(0xFF6B2741),
                        0.45f to JibColors.HeroTop,
                        1.0f to JibColors.Hero
                    )
                )
            )
            .border(1.dp, JibColors.HeroBorder, RoundedCornerShape(24.dp))
    ) {
        // هاله‌ی داخلی روشن برای عمق بیشتر کارت اصلی
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(4.dp)
                .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(20.dp))
        )
        Box(Modifier.padding(18.dp)) { content() }
    }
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
fun HorizontalDivider(color: Color = JibColors.Hairline) {
    Box(Modifier.fillMaxWidth().height(1.dp).background(color))
}

/** برچسب کوچک کپسولی (واحد پول، وضعیت و ...) */
@Composable
fun BadgeChip(
    text: String,
    color: Color = JibColors.AccentSoft,
    background: Color = color.copy(alpha = 0.14f),
    modifier: Modifier = Modifier,
    icon: String? = null
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(background)
            .border(1.dp, color.copy(alpha = 0.4f), RoundedCornerShape(50))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                PhosphorIcon(icon = icon, size = 12.dp, tint = color)
                Spacer(Modifier.width(3.dp))
            }
            Text(text, color = color, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}

/** نوار انتخاب دو/چندگزینه‌ای با قرص متحرک */
@Composable
fun SegmentedTabs(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(JibColors.Surface)
            .border(1.dp, JibColors.Hairline, RoundedCornerShape(18.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEachIndexed { index, label ->
            val active = index == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (active) Brush.horizontalGradient(
                            listOf(JibColors.Accent, Color(0xFFB65A72))
                        ) else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                    )
                    .clickable { onSelect(index) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    color = if (active) Color.White else JibColors.TextSecondary,
                    fontSize = 13.sp,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                )
            }
        }
    }
}

// ---------------------------------------------------------------- هدر صفحه

@Composable
fun PocketBadge(size: Dp = 44.dp) {
    Box(
        modifier = Modifier
            .size(size)
            .shadow(8.dp, RoundedCornerShape(size * 0.3f), ambientColor = JibColors.HeroGlow, spotColor = JibColors.HeroGlow)
            .clip(RoundedCornerShape(size * 0.3f))
            .border(1.dp, JibColors.HeroBorder, RoundedCornerShape(size * 0.3f)),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.jibyar_logo),
            contentDescription = "JibYar",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
fun BackPill(onBack: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(JibColors.Surface)
            .border(1.dp, JibColors.Hairline, RoundedCornerShape(14.dp))
            .clickable(onClick = onBack)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PhosphorIcon(icon = "arrow_right", size = 14.dp, tint = JibColors.TextPrimary)
        Spacer(Modifier.width(4.dp))
        Text("برگشت", color = JibColors.TextPrimary, fontSize = 13.sp)
    }
}

/**
 * هدر صفحه‌ها: در خانه نشان گرادیانی + عنوان «JibYar» + تاریخ امروز؛
 * در صفحه‌های داخلی دکمه‌ی برگشت + عنوان صفحه.
 */
@Composable
fun JibHeader(
    title: String? = null,
    showBack: Boolean = false,
    onBack: () -> Unit = {},
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showBack) {
            BackPill(onBack = onBack)
            Spacer(Modifier.width(10.dp))
        } else {
            PocketBadge(46.dp)
            Spacer(Modifier.width(10.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = title?.takeIf { it.isNotBlank() } ?: "JibYar",
                color = JibColors.TextPrimary,
                fontSize = if (title.isNullOrBlank()) 22.sp else 19.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(1.dp))
            Text(
                text = subtitle ?: JalaliDate.today().formatLong(),
                color = JibColors.TextSecondary,
                fontSize = 12.sp
            )
        }
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        } else if (showBack) {
            Spacer(Modifier.width(8.dp))
            PocketBadge(40.dp)
        }
    }
}

/** چیپ انتخاب/فیلتر قابل استفاده در همه‌ی صفحه‌ها (دارای حالت انتخاب‌شده) */
@Composable
fun JibChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selectedColor: Color = JibColors.Accent,
    icon: String? = null
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) selectedColor else JibColors.Surface)
            .border(
                1.dp,
                if (selected) selectedColor.copy(alpha = 0.9f) else JibColors.Hairline,
                RoundedCornerShape(50)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            PhosphorIcon(icon = icon, size = 13.dp, tint = if (selected) Color.White else JibColors.TextSecondary)
            Spacer(Modifier.width(4.dp))
        }
        Text(
            text = text,
            color = if (selected) Color.White else JibColors.TextSecondary,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1
        )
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
    colorHex: String? = null,
    onClick: (() -> Unit)? = null
) {
    val tint = categoryTint(icon, colorHex)
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                if (selected) {
                    Brush.linearGradient(listOf(Color(0xFFB65A72), JibColors.Accent, Color(0xFF7A2F49)))
                } else {
                    Brush.linearGradient(listOf(tint.copy(alpha = 0.26f), tint.copy(alpha = 0.10f)))
                }
            )
            .border(
                width = if (selected) 2.dp else 1.2.dp,
                color = if (selected) JibColors.AccentSoft else tint.copy(alpha = 0.45f).takeIf { ringColor == JibColors.Ring } ?: ringColor,
                shape = CircleShape
            )
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        val iconTint = if (selected) Color.White else iconTintFor(tint)
        PhosphorIcon(icon = icon, size = iconSize.dp, tint = iconTint)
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
        CircleIcon(icon = category.icon, selected = selected, size = size, colorHex = category.color, onClick = onClick)
        Spacer(Modifier.height(6.dp))
        Text(
            text = if (category.parentId != null) "↳ ${category.name}" else category.name,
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
    height: Dp = 8.dp,
    animated: Boolean = true
) {
    val target = fraction.coerceIn(0f, 1f)
    val animatedValue by animateFloatAsState(
        targetValue = target,
        animationSpec = tween(durationMillis = 650),
        label = "progress"
    )
    val shown = if (animated) animatedValue else target
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(height / 2))
            .background(JibColors.SurfaceHi)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(shown)
                .height(height)
                .clip(RoundedCornerShape(height / 2))
                .background(Brush.horizontalGradient(listOf(color.copy(alpha = 0.78f), color)))
        )
    }
}

// ---------------------------------------------------------------- نوع تراکنش

fun typeLabel(type: String): String = when (type) {
    TxType.INCOME -> "درآمد"
    else -> "هزینه"
}

fun typeColor(type: String): Color = when (type) {
    TxType.INCOME -> JibColors.Income
    else -> JibColors.Expense
}

@Composable
fun SegmentedTypePicker(selected: String, onSelect: (String) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(JibColors.Surface)
            .border(1.dp, JibColors.Hairline, RoundedCornerShape(18.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        val options = listOf(TxType.EXPENSE, TxType.INCOME)
        options.forEach { type ->
            val active = selected == type
            val activeColor = typeColor(type)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (active) Brush.horizontalGradient(listOf(activeColor.copy(alpha = 0.85f), activeColor.copy(alpha = 0.55f)))
                        else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                    )
                    .clickable { onSelect(type) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = typeLabel(type),
                    color = if (active) Color(0xFF1E1318) else JibColors.TextSecondary,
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
                .border(1.dp, JibColors.Hairline, RoundedCornerShape(14.dp))
                .clickable { expanded = true }
                .padding(horizontal = 12.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text, color = JibColors.TextPrimary, fontSize = 15.sp, maxLines = 1)
            PhosphorIcon(icon = "caret_down", size = 16.dp, tint = JibColors.TextSecondary)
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
                .border(1.dp, JibColors.Hairline, RoundedCornerShape(14.dp))
                .clickable { expanded = true }
                .padding(horizontal = 12.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text, color = JibColors.TextPrimary, fontSize = 14.sp, maxLines = 1)
            PhosphorIcon(icon = "caret_down", size = 16.dp, tint = JibColors.TextSecondary)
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
    val days = (1..JalaliCalendar.monthLength(date.year, date.month)).map { it.toString() }
    val months = JalaliCalendar.monthNames.toList()
    val firstYear = 1385
    val lastYear = 1425
    val years = (firstYear..lastYear).map { it.toString() }

    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        DateDropBox(
            text = date.day.toString(),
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
            text = date.year.toString(),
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

/** نشان دایره‌ای لوگوی بانک/سرویس (پس‌زمینه‌ی روشن تا لوگو در هر دو تم خوانا باشد) */
@Composable
fun BankLogoBadge(logo: BankLogo, size: Dp = 32.dp, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Color(0xFFF8F5F7))
            .border(1.dp, JibColors.Hairline, CircleShape)
            .padding(size * 0.16f),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = logo.drawableRes),
            contentDescription = logo.nameFa,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
fun TransactionRow(
    tx: com.jibyar.app.data.TransactionEntity,
    category: CategoryEntity?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // تشخیص لوگو فقط یک‌بار برای هر ردیف (و با کش داخلی BankLogos) محاسبه می‌شود
    val bankLogo = remember(tx.source, tx.title, tx.blockName) {
        if (tx.source == "sms") BankLogos.detect(tx.title, tx.blockName) else null
    }
    val dateText = remember(tx.dateJalali, tx.needsCategorization, category?.name) {
        buildString {
            val d = JalaliDate.fromIso(tx.dateJalali)
            append(d?.formatDayMonth() ?: tx.dateJalali)
            if (tx.needsCategorization) append(" • دسته‌بندی نشده")
            else if (category != null) append(" • ${category.name}")
        }
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(JibColors.Surface)
            .border(
                1.dp,
                if (tx.needsCategorization) JibColors.Accent.copy(alpha = 0.55f) else JibColors.Hairline,
                RoundedCornerShape(18.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (category == null && bankLogo != null) {
            BankLogoBadge(logo = bankLogo, size = 44.dp)
        } else {
            CircleIcon(
                icon = category?.icon ?: "envelope_simple",
                size = 44.dp,
                iconSize = 20,
                colorHex = category?.color,
                ringColor = if (tx.needsCategorization) JibColors.AccentSoft else JibColors.Ring
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = tx.customTitle ?: tx.note.ifBlank { category?.name ?: blockNameFallback(tx) },
                color = JibColors.TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (category != null && bankLogo != null) {
                    BankLogoBadge(logo = bankLogo, size = 16.dp)
                    Spacer(Modifier.width(4.dp))
                }
                Text(
                    text = dateText,
                    color = if (tx.needsCategorization) JibColors.AccentSoft else JibColors.TextSecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            val sign = when (tx.type) {
                TxType.INCOME -> "+"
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

// لیست آیکون‌های دسته‌بندی حالا از PhosphorIcons.categoryKeys می‌آید
val CATEGORY_ICON_KEYS: List<String> = PhosphorIcons.categoryKeys
