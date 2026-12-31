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
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import com.jibyar.app.ui.components.JibText as Text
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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jibyar.app.data.CategoryEntity
import com.jibyar.app.ui.MainViewModel
import com.jibyar.app.ui.icons.PhosphorIcon
import com.jibyar.app.ui.theme.JibColors

/**
 * پنجره‌ی جمع‌وجور «مدیریت دسته‌ها»:
 * - مرتب‌سازی با دکمه‌های «بالا» / «پایین» (ذخیره‌ی فوری sortOrder در Room)
 * - حذف هر دسته با تأیید (تراکنش‌های آن بدون دسته می‌شوند)
 * - افزودن سریع دسته‌ی جدید با انتخاب آیکون Phosphor Duotone
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryManagerSheet(
    vm: MainViewModel,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val categories by vm.categories.collectAsStateWithLifecycle()
    var deleteTarget by remember { mutableStateOf<CategoryEntity?>(null) }
    var newName by remember { mutableStateOf("") }
    var newIcon by remember { mutableStateOf("sparkle") }
    var showEmoji by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = JibColors.Surface,
        dragHandle = { BottomSheetDefaults.DragHandle(color = JibColors.Ring) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "مدیریت دسته‌ها",
                    color = JibColors.TextPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "بستن",
                    color = JibColors.AccentSoft,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onDismiss)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = "ترتیب دلخواهت را با «بالا» و «پایین» مرتب کن؛ همین ترتیب در خانه و «ثبت» نمایش داده می‌شود.",
                color = JibColors.TextSecondary,
                fontSize = 11.sp,
                lineHeight = 18.sp
            )

            Spacer(Modifier.height(12.dp))

            if (categories.isEmpty()) {
                EmptyText("هنوز دسته‌ای نداری؛ از پایین یکی بساز.")
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 340.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEachIndexed { index, category ->
                        CategoryManageRow(
                            category = category,
                            canMoveUp = index > 0,
                            canMoveDown = index < categories.size - 1,
                            onMoveUp = { vm.moveCategory(category, -1) },
                            onMoveDown = { vm.moveCategory(category, +1) },
                            onDelete = { deleteTarget = category }
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            HorizontalDivider()
            Spacer(Modifier.height(12.dp))

            Text("افزودن دسته‌ی جدید", color = JibColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                JibTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    placeholder = "اسم دسته‌ی جدید",
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(JibColors.SurfaceHi)
                        .border(1.dp, JibColors.Hairline, RoundedCornerShape(16.dp))
                        .clickable { showEmoji = !showEmoji },
                    contentAlignment = Alignment.Center
                ) {
                    PhosphorIcon(
                        icon = newIcon,
                        size = 24.dp,
                        tint = lerp(tintForIcon(newIcon), Color.White, 0.22f)
                    )
                }
                PillButton(
                    text = "افزودن",
                    onClick = {
                        if (newName.isNotBlank()) {
                            vm.addCategory(newName, newIcon)
                            newName = ""
                            showEmoji = false
                        }
                    },
                    background = JibColors.Accent,
                    height = 52.dp,
                    fontSize = 13,
                    modifier = Modifier.width(78.dp)
                )
            }
            if (showEmoji) {
                Spacer(Modifier.height(8.dp))
                CategoryIconGrid(selected = newIcon, onSelect = {
                    newIcon = it
                    showEmoji = false
                })
            }
        }
    }

    val target = deleteTarget
    if (target != null) {
        ConfirmDialog(
            title = "حذف دسته",
            text = "دسته‌ی «${target.name}» حذف شود؟ تراکنش‌های ثبت‌شده با این دسته باقی می‌مانند و فقط «بدون دسته» می‌شوند.",
            confirmText = "حذف",
            confirmColor = JibColors.Expense,
            onConfirm = {
                vm.deleteCategory(target)
                deleteTarget = null
            },
            onDismiss = { deleteTarget = null }
        )
    }
}

@Composable
private fun CategoryManageRow(
    category: CategoryEntity,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(JibColors.SurfaceHi)
            .border(1.dp, JibColors.Hairline, RoundedCornerShape(16.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CircleIcon(icon = category.icon, size = 38.dp, iconSize = 17)
        Spacer(Modifier.width(8.dp))
        Text(
            text = category.name,
            color = JibColors.TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        MoveButton("↑ بالا", enabled = canMoveUp, description = "انتقال ${category.name} به بالا", onClick = onMoveUp)
        Spacer(Modifier.width(4.dp))
        MoveButton("↓ پایین", enabled = canMoveDown, description = "انتقال ${category.name} به پایین", onClick = onMoveDown)
        Spacer(Modifier.width(4.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(JibColors.Expense.copy(alpha = if (canMoveUp || canMoveDown) 0.14f else 0.07f))
                .border(1.dp, JibColors.Expense.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                .clickable(onClick = onDelete)
                .semantics { contentDescription = "حذف دسته‌ی ${category.name}" }
                .padding(horizontal = 7.dp, vertical = 6.dp)
        ) {
            PhosphorIcon(icon = "trash", size = 14.dp, tint = JibColors.Expense)
        }
    }
}

@Composable
private fun MoveButton(
    text: String,
    enabled: Boolean,
    description: String,
    onClick: () -> Unit
) {
    val bg = if (enabled) JibColors.Accent.copy(alpha = 0.18f) else Color.Transparent
    val border = if (enabled) JibColors.Accent.copy(alpha = 0.5f) else JibColors.Hairline
    val content = if (enabled) JibColors.AccentSoft else JibColors.TextSecondary.copy(alpha = 0.4f)
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .semantics { contentDescription = description }
            .padding(horizontal = 6.dp, vertical = 6.dp)
    ) {
        Text(text, color = content, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}
