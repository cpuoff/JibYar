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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jibyar.app.core.SmartCategoryMatcher
import com.jibyar.app.data.CategoryRuleEntity
import com.jibyar.app.ui.MainViewModel
import com.jibyar.app.ui.components.BadgeChip
import com.jibyar.app.ui.components.CircleIcon
import com.jibyar.app.ui.components.ConfirmDialog
import com.jibyar.app.ui.components.EmptyText
import com.jibyar.app.ui.components.JibCard
import com.jibyar.app.ui.components.JibChip
import com.jibyar.app.ui.components.JibHeader
import com.jibyar.app.ui.components.JibText as Text
import com.jibyar.app.ui.components.JibTextField
import com.jibyar.app.ui.components.PillButton
import com.jibyar.app.ui.components.SectionTitle
import com.jibyar.app.ui.theme.JibColors

/**
 * صفحه‌ی «قوانین خودکار دسته‌بندی» (نسخه‌ی 1.4.0):
 * هر قانون یک کلیدواژه دارد و وقتی در یادداشت/متن پیامک/نام بلوک پیدا شود،
 * آن دسته را به‌عنوان «پیشنهاد» نشان می‌دهد (با یک ضربه پذیرفته می‌شود).
 * قوانین پیش‌فرض بر اساس دسته‌های موجود ساخته می‌شوند و اینجا قابل افزودن/حذف/خاموش‌کردن‌اند.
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
                "به‌عنوان «پیشنهاد» نشان می‌دهد تا با یک ضربه بپذیری. اولویت بالاتر زودتر بررسی می‌شود و " +
                "تطبیق به ی/ك عربی و ارقام فارسی حساس نیست.",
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
                if (categories.isEmpty()) {
                    Text("هنوز دسته‌ای نداری.", color = JibColors.Warning, fontSize = 12.sp)
                } else {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        categories.forEach { cat ->
                            val parent = cat.parentId?.let { categoryMap[it] }
                            JibChip(
                                text = if (parent != null) "↳ ${cat.name}" else cat.name,
                                selected = selectedCategoryId == cat.id,
                                onClick = { selectedCategoryId = if (selectedCategoryId == cat.id) null else cat.id }
                            )
                        }
                    }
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
                    JibCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = if (rule.enabled) JibColors.Hairline else JibColors.Divider
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircleIcon(icon = category?.icon ?: "tag", size = 36.dp, iconSize = 16)
                            Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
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
                            Column(horizontalAlignment = Alignment.End) {
                                BadgeChip(
                                    text = if (rule.enabled) "روشن" else "خاموش",
                                    color = if (rule.enabled) JibColors.Income else JibColors.TextSecondary
                                )
                                Spacer(Modifier.height(4.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(JibColors.SurfaceHi)
                                            .border(1.dp, JibColors.Ring, RoundedCornerShape(8.dp))
                                            .clickable { vm.setRuleEnabled(rule, !rule.enabled) }
                                            .padding(horizontal = 6.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            if (rule.enabled) "خاموش" else "روشن",
                                            color = JibColors.TextSecondary,
                                            fontSize = 9.sp
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(JibColors.Expense.copy(alpha = 0.12f))
                                            .clickable { deleteTarget = rule }
                                            .padding(horizontal = 6.dp, vertical = 4.dp)
                                    ) {
                                        Text("حذف", color = JibColors.Expense, fontSize = 9.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(28.dp))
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
