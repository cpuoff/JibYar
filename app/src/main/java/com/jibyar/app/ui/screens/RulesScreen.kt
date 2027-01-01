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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jibyar.app.core.SmartCategoryMatcher
import com.jibyar.app.data.CategoryRuleEntity
import com.jibyar.app.ui.MainViewModel
import com.jibyar.app.ui.components.CircleIcon
import com.jibyar.app.ui.components.ConfirmDialog
import com.jibyar.app.ui.components.EmptyText
import com.jibyar.app.ui.components.JibCard
import com.jibyar.app.ui.components.JibChip
import com.jibyar.app.ui.components.JibHeader
import com.jibyar.app.ui.components.JibText as Text
import com.jibyar.app.ui.components.JibTextField
import com.jibyar.app.ui.components.PillButton
import com.jibyar.app.ui.components.QuickCategoryDialog
import com.jibyar.app.ui.components.SectionTitle
import com.jibyar.app.ui.components.jibSwitchColors
import com.jibyar.app.ui.icons.PhosphorIcon
import com.jibyar.app.ui.theme.JibColors

/**
 * صفحه‌ی «قوانین خودکار دسته‌بندی» (نسخه‌ی 1.6.0):
 * - متن اضافی «تطبیق به ی/ك عربی ...» حذف شد (منطق نرمال‌سازی سر جایش است)
 * - چیپ «+» کنار دسته‌های پیشنهادی: ساخت همان‌جا دسته‌ی جدید (نام + آیکون + رنگ) و انتخاب خودکار آن
 * - قوانین فعلی با Switch روشن/خاموش و دکمه‌ی حذف مرتب؛ کارت خاموش کم‌رنگ‌تر می‌شود
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RulesScreen(vm: MainViewModel, onBack: () -> Unit) {
    val rules by vm.categoryRules.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val categoryMap = remember(categories) { categories.associateBy { it.id } }

    var keyword by remember { mutableStateOf("") }
    var selectedCategoryId by remember { mutableStateOf<Long?>(null) }
    var deleteTarget by remember { mutableStateOf<CategoryRuleEntity?>(null) }
    var showNewCategory by remember { mutableStateOf(false) }
    val ordered = remember(rules) { SmartCategoryMatcher.orderedRules(rules) + rules.filter { !it.enabled || it.keyword.isBlank() } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        JibHeader(title = "قوانین خودکار", showBack = true, onBack = onBack)

        Spacer(Modifier.height(8.dp))
        Text(
            text = "هر وقت در یادداشت، متن پیامک بانکی یا نام بلوک کلمه‌ای از این قوانین باشد، JibYar همان دسته را " +
                "به‌عنوان «پیشنهاد» نشان می‌دهد تا با یک ضربه بپذیری. اولویت بالاتر زودتر بررسی می‌شود.",
            color = JibColors.TextSecondary,
            fontSize = 12.sp,
            lineHeight = 20.sp
        )

        Spacer(Modifier.height(14.dp))

        SectionTitle("افزودن قانون جدید")
        Spacer(Modifier.height(8.dp))
        JibCard(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth()) {
                JibTextField(
                    value = keyword,
                    onValueChange = { keyword = it },
                    placeholder = "کلیدواژه — مثلاً اسنپ، دیجی، داروخانه",
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Text("دسته‌ی پیشنهادی", color = JibColors.TextSecondary, fontSize = 11.sp)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    // چیپ «+» کنار چیپ‌های دسته‌ی پیشنهادی: ساخت دسته‌ی جدید در همان‌جا (نام + آیکون + رنگ)
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(JibColors.Accent.copy(alpha = 0.16f))
                            .border(1.dp, JibColors.Accent.copy(alpha = 0.55f), RoundedCornerShape(50))
                            .clickable { showNewCategory = true }
                            .semantics { contentDescription = "ساخت دسته‌ی جدید" }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PhosphorIcon(icon = "plus", size = 13.dp, tint = JibColors.AccentSoft)
                        Spacer(Modifier.width(4.dp))
                        Text("دسته‌ی جدید", color = JibColors.AccentSoft, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    categories.forEach { cat ->
                        val parent = cat.parentId?.let { categoryMap[it] }
                        JibChip(
                            text = if (parent != null) "↳ ${cat.name}" else cat.name,
                            selected = selectedCategoryId == cat.id,
                            icon = null,
                            onClick = { selectedCategoryId = if (selectedCategoryId == cat.id) null else cat.id }
                        )
                    }
                }
                if (categories.isEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Text("هنوز دسته‌ای نداری؛ با «دسته‌ی جدید» یکی بساز.", color = JibColors.Warning, fontSize = 11.sp)
                }
                Spacer(Modifier.height(10.dp))
                PillButton(
                    text = "افزودن قانون",
                    onClick = {
                        val catId = selectedCategoryId
                        if (keyword.isNotBlank() && catId != null) {
                            vm.addRule(keyword, catId)
                            keyword = ""
                        }
                    },
                    enabled = keyword.isNotBlank() && selectedCategoryId != null,
                    modifier = Modifier.fillMaxWidth(),
                    height = 44.dp,
                    fontSize = 13
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        SectionTitle("قوانین فعلی (${rules.size})")
        Spacer(Modifier.height(8.dp))
        if (ordered.isEmpty()) {
            EmptyText("هنوز قانونی نداری. از بالا یکی بساز.")
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ordered.forEach { rule ->
                    val category = categoryMap[rule.categoryId]
                    val dim = if (rule.enabled) 1f else 0.55f
                    JibCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = if (rule.enabled) JibColors.Hairline else JibColors.Divider
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.alpha(dim)) {
                                CircleIcon(
                                    icon = category?.icon ?: "tag",
                                    size = 36.dp,
                                    iconSize = 16,
                                    colorHex = category?.color
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Column(
                                Modifier
                                    .weight(1f)
                                    .alpha(dim)
                            ) {
                                Text(
                                    text = "«${rule.keyword}»",
                                    color = if (rule.enabled) JibColors.TextPrimary else JibColors.TextSecondary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "→ " + (category?.name ?: "دسته‌ی حذف‌شده") + " • اولویت ${rule.priority}",
                                    color = JibColors.TextSecondary,
                                    fontSize = 11.sp,
                                    maxLines = 1
                                )
                            }
                            Spacer(Modifier.width(6.dp))
                            Switch(
                                checked = rule.enabled,
                                onCheckedChange = { vm.setRuleEnabled(rule, it) },
                                colors = jibSwitchColors(),
                                modifier = Modifier.semantics {
                                    contentDescription = if (rule.enabled) "خاموش کردن قانون ${rule.keyword}" else "روشن کردن قانون ${rule.keyword}"
                                }
                            )
                            Spacer(Modifier.width(4.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(JibColors.Expense.copy(alpha = 0.12f))
                                    .border(1.dp, JibColors.Expense.copy(alpha = 0.3f), RoundedCornerShape(10.dp))
                                    .clickable { deleteTarget = rule }
                                    .semantics { contentDescription = "حذف قانون ${rule.keyword}" }
                                    .padding(7.dp)
                            ) {
                                PhosphorIcon(icon = "trash", size = 15.dp, tint = JibColors.Expense)
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(28.dp))
    }

    if (showNewCategory) {
        QuickCategoryDialog(
            onDismiss = { showNewCategory = false },
            suggestedColorIndex = categories.size,
            onCreate = { name, icon, colorHex ->
                showNewCategory = false
                vm.addCategory(name = name, icon = icon, parentId = null, color = colorHex) { newId ->
                    selectedCategoryId = newId
                }
            }
        )
    }

    val target = deleteTarget
    if (target != null) {
        ConfirmDialog(
            title = "حذف قانون",
            text = "قانون «${target.keyword}» حذف شود؟",
            confirmText = "حذف",
            confirmColor = JibColors.Expense,
            onConfirm = {
                vm.deleteRule(target)
                deleteTarget = null
            },
            onDismiss = { deleteTarget = null }
        )
    }
}
