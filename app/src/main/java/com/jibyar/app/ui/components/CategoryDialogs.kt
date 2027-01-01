package com.jibyar.app.ui.components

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import com.jibyar.app.ui.components.JibText as Text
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jibyar.app.core.CategoryColors
import com.jibyar.app.ui.icons.PhosphorIcon
import com.jibyar.app.ui.icons.PhosphorIcons
import com.jibyar.app.ui.theme.JibColors

/** دیالوگ ساخت دسته‌ی جدید همراه با انتخاب آیکون Phosphor Duotone */
@Composable
fun AddCategoryDialog(
    onDismiss: () -> Unit,
    onAdd: (name: String, icon: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var icon by remember { mutableStateOf("sparkle") }
    var choosingIcon by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = JibColors.SurfaceHi,
        title = { Text("دسته‌ی جدید", color = JibColors.TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            // اسکرول‌پذیر تا گرید آیکون هرگز بریده نشود (فیکس باگ نسخه‌ی 1.6.0)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    JibTextField(
                        value = name,
                        onValueChange = { name = it },
                        placeholder = "اسم دسته‌ی جدید",
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(JibColors.Surface)
                            .border(1.dp, JibColors.Ring, RoundedCornerShape(14.dp))
                            .clickable { choosingIcon = !choosingIcon },
                        contentAlignment = Alignment.Center
                    ) {
                        PhosphorIcon(
                            icon = icon,
                            size = 24.dp,
                            tint = iconTintFor(tintForIcon(icon))
                        )
                    }
                }
                if (choosingIcon) {
                    Spacer(Modifier.height(10.dp))
                    CategoryIconGrid(selected = icon, onSelect = { icon = it; choosingIcon = false })
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (name.isNotBlank()) onAdd(name.trim(), icon)
                }
            ) {
                Text("افزودن", color = JibColors.AccentSoft, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف", color = JibColors.TextSecondary) }
        }
    )
}

/**
 * دیالوگ سریع ساخت دسته‌ی جدید (نام + آیکون + رنگ) — در صفحه‌ی «قوانین خودکار»
 * با ضربه روی چیپ «+» باز می‌شود و پس از ذخیره همان دسته به‌عنوان دسته‌ی پیشنهادی انتخاب می‌شود.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickCategoryDialog(
    onDismiss: () -> Unit,
    onCreate: (name: String, icon: String, colorHex: String) -> Unit,
    suggestedColorIndex: Int = 0
) {
    var name by remember { mutableStateOf("") }
    var icon by remember { mutableStateOf("sparkle") }
    var colorHex by remember { mutableStateOf(CategoryColors.suggestion(suggestedColorIndex)) }
    var choosingIcon by remember { mutableStateOf(true) }
    val chosenColor = CategoryColors.parseHex(colorHex) ?: JibColors.Accent

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = JibColors.SurfaceHi,
        title = { Text("دسته‌ی جدید", color = JibColors.TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    JibTextField(
                        value = name,
                        onValueChange = { name = it },
                        placeholder = "اسم دسته‌ی جدید",
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(chosenColor.copy(alpha = 0.18f))
                            .border(1.dp, chosenColor.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                            .clickable { choosingIcon = !choosingIcon },
                        contentAlignment = Alignment.Center
                    ) {
                        PhosphorIcon(
                            icon = icon,
                            size = 24.dp,
                            tint = iconTintFor(chosenColor)
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text("رنگ دسته", color = JibColors.TextSecondary, fontSize = 11.sp)
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CategoryColors.Palette.forEach { hex ->
                        val c = CategoryColors.parseHex(hex) ?: JibColors.Accent
                        val selected = hex.equals(colorHex, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(c)
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) JibColors.TextPrimary else JibColors.Hairline,
                                    shape = CircleShape
                                )
                                .clickable { colorHex = hex },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Box(
                                    Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("آیکون", color = JibColors.TextSecondary, fontSize = 11.sp, modifier = Modifier.weight(1f))
                    Text(
                        text = if (choosingIcon) "برای بستن بزن" else "برای تغییر بزن",
                        color = JibColors.AccentSoft,
                        fontSize = 11.sp,
                        modifier = Modifier.clickable { choosingIcon = !choosingIcon }
                    )
                }
                if (choosingIcon) {
                    Spacer(Modifier.height(6.dp))
                    CategoryIconGrid(
                        selected = icon,
                        onSelect = { icon = it },
                        tintColor = chosenColor
                    )
                } else {
                    Spacer(Modifier.height(6.dp))
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (name.isNotBlank()) onCreate(name.trim(), icon, colorHex)
                },
                enabled = name.isNotBlank()
            ) {
                Text(
                    "افزودن",
                    color = if (name.isNotBlank()) JibColors.AccentSoft else JibColors.TextSecondary,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف", color = JibColors.TextSecondary) }
        }
    )
}

/**
 * شبکه‌ی انتخاب آیکون Phosphor Duotone (۵ ستون، ۴۰ آیکون دسته‌بندی).
 * نسخه‌ی 1.6.0: بدون اسکرول داخلی و ارتفاع ثابت — همه‌ی ردیف‌ها کامل رندر می‌شوند و
 * اسکرول به کانتینر والد (شیت یا دیالوگ) سپرده می‌شود تا هیچ آیکونی بریده نشود.
 */
@Composable
fun CategoryIconGrid(
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    tintColor: Color? = null
) {
    val selectedKey = PhosphorIcons.keyOf(selected)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        CATEGORY_ICON_KEYS.chunked(5).forEach { rowItems ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                rowItems.forEach { key ->
                    val active = key == selectedKey
                    val tint = tintColor ?: tintForIcon(key)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (active) JibColors.Accent else JibColors.Surface)
                            .border(
                                1.dp,
                                if (active) JibColors.AccentSoft else JibColors.Ring,
                                RoundedCornerShape(12.dp)
                            )
                            .clickable { onSelect(key) },
                        contentAlignment = Alignment.Center
                    ) {
                        PhosphorIcon(
                            icon = key,
                            size = 22.dp,
                            tint = if (active) Color.White else iconTintFor(tint)
                        )
                    }
                }
                repeat(5 - rowItems.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}
