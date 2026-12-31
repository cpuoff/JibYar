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
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
            Column {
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
                            tint = lerp(tintForIcon(icon), Color.White, 0.22f)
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

/** شبکه‌ی انتخاب آیکون Phosphor Duotone (۵ ستون، ۴۰ آیکون دسته‌بندی، قابل اسکرول) */
@Composable
fun CategoryIconGrid(
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedKey = PhosphorIcons.keyOf(selected)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(max = 280.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        CATEGORY_ICON_KEYS.chunked(5).forEach { rowItems ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                rowItems.forEach { key ->
                    val active = key == selectedKey
                    val tint = tintForIcon(key)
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
                            tint = if (active) Color.White else lerp(tint, Color.White, 0.22f)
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
