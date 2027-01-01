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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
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
import com.jibyar.app.ui.components.JibText as Text
import com.jibyar.app.ui.icons.PhosphorIcon
import com.jibyar.app.ui.theme.JibColors

/**
 * پنجره‌ی «مدیریت دسته‌ها» نسخه‌ی 1.4.0:
 * - زیردسته‌بندی نامحدود: هنگام ساخت دسته می‌توانی والد انتخاب کنی؛ زیردسته‌ها با ↳ و تو رفتگی نمایش داده می‌شوند
 * - مرتب‌سازی با بالا/پایین، حذف با تأیید (زیردسته‌های والد آزاد می‌شوند و تراکنش‌ها حفظ می‌شوند)
 * - دسته‌های مسطح قبلی صددرصد دست‌نخورده می‌مانند
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CategoryManagerSheet(
    vm: MainViewModel,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val categories by vm.categories.collectAsStateWithLifecycle()
    val categoryMap = remember(categories) { categories.associateBy { it.id } }
    var deleteTarget by remember { mutableStateOf<CategoryEntity?>(null) }
    var newName by remember { mutableStateOf("") }
    var newIcon by remember { mutableStateOf("sparkle") }
    var newParentId by remember { mutableStateOf<Long?>(null) }
    var showEmoji by remember { mutableStateOf(false) }

    val orderedRows = remember(categories) { flattenTree(categories) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = JibColors.Surface,
        dragHandle = { BottomSheetDefaults.DragHandle(color = JibColors.Ring) }
    ) {
        // نکته‌ی 1.6.0 (فیکس باگ ویدیوی «باز شدن ناقص لیست آیکون‌ها»): کل محتوای شیت اسکرول‌پذیر است
        // تا بخش انتخاب آیکون که پایین صفحه می‌آید هرگز بریده نشود و گرید آیکون هم بدون اسکرول داخلی کامل دیده شود.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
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
                text = "ترتیب دلخواهت را با «بالا» و «پایین» مرتب کن؛ زیردسته‌ها با ↳ مشخص می‌شوند و می‌توانی زیر هر دسته‌ی دیگری زیردسته بسازی.",
                color = JibColors.TextSecondary,
                fontSize = 11.sp,
                lineHeight = 18.sp
            )

            Spacer(Modifier.height(12.dp))

            if (categories.isEmpty()) {
                EmptyText("هنوز دسته‌ای نداری؛ از پایین یکی بساز.")
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    orderedRows.forEachIndexed { index, row ->
                        val category = row.first
                        val depth = row.second
                        val parentName = category.parentId?.let { categoryMap[it]?.name }
                        CategoryManageRow(
                            category = category,
                            depth = depth,
                            parentName = parentName,
                            canMoveUp = index > 0,
                            canMoveDown = index < orderedRows.size - 1,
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
                        tint = iconTintFor(tintForIcon(newIcon))
                    )
                }
                PillButton(
                    text = "افزودن",
                    onClick = {
                        if (newName.isNotBlank()) {
                            vm.addCategory(newName, newIcon, newParentId)
                            newName = ""
                            newParentId = null
                            showEmoji = false
                        }
                    },
                    background = JibColors.Accent,
                    height = 52.dp,
                    fontSize = 13,
                    modifier = Modifier.width(78.dp)
                )
            }

            // ---------- انتخاب والد (زیردسته) ----------
            Spacer(Modifier.height(10.dp))
            Text("والد (اختیاری) — اگر انتخاب کنی، دسته‌ی جدید زیردسته‌ی آن می‌شود", color = JibColors.TextSecondary, fontSize = 10.sp)
            Spacer(Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                JibChip(
                    text = "دسته‌ی اصلی (بدون والد)",
                    selected = newParentId == null,
                    onClick = { newParentId = null }
                )
                categories.forEach { cat ->
                    val parent = cat.parentId?.let { categoryMap[it] }
                    JibChip(
                        text = if (parent != null) "↳ ${cat.name}" else cat.name,
                        selected = newParentId == cat.id,
                        onClick = { newParentId = if (newParentId == cat.id) null else cat.id }
                    )
                }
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
        val hasChildren = categories.any { it.parentId == target.id }
        ConfirmDialog(
            title = "حذف دسته",
            text = if (hasChildren)
                "دسته‌ی «${target.name}» حذف شود؟ زیردسته‌های آن به دسته‌ی اصلی تبدیل می‌شوند و تراکنش‌های ثبت‌شده‌ی این دسته باقی می‌مانند و فقط «بدون دسته» می‌شوند."
            else
                "دسته‌ی «${target.name}» حذف شود؟ تراکنش‌های ثبت‌شده با این دسته باقی می‌مانند و فقط «بدون دسته» می‌شوند.",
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

/** فهرست نمایشی سلسله‌مراتبی: (دسته، عمق) — والدها قبل از فرزندان */
private fun flattenTree(categories: List<CategoryEntity>): List<Pair<CategoryEntity, Int>> {
    val ids = categories.map { it.id }.toSet()
    val childrenByParent = categories
        .filter { it.parentId != null && it.parentId in ids }
        .groupBy { it.parentId }
    val result = mutableListOf<Pair<CategoryEntity, Int>>()
    val visited = mutableSetOf<Long>()

    fun visit(category: CategoryEntity, depth: Int) {
        if (!visited.add(category.id)) return
        result.add(category to depth)
        childrenByParent[category.id]?.forEach { child -> visit(child, depth + 1) }
    }

    categories.filter { it.parentId == null || it.parentId !in ids }.forEach { visit(it, 0) }
    categories.forEach { if (it.id !in visited) visit(it, 0) }
    return result
}

@Composable
private fun CategoryManageRow(
    category: CategoryEntity,
    depth: Int,
    parentName: String?,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = (depth * 14).dp)
            .clip(RoundedCornerShape(16.dp))
            .background(JibColors.SurfaceHi)
            .border(
                1.dp,
                if (depth > 0) JibColors.Ring else JibColors.Hairline,
                RoundedCornerShape(16.dp)
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CircleIcon(icon = category.icon, size = 38.dp, iconSize = 17, colorHex = category.color)
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = if (depth > 0) "↳ ${category.name}" else category.name,
                color = JibColors.TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (parentName != null) {
                Text(
                    text = "زیردسته‌ی $parentName",
                    color = JibColors.TextSecondary,
                    fontSize = 9.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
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
