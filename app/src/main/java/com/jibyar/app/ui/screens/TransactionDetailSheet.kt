package com.jibyar.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import com.jibyar.app.ui.components.JibText as Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jibyar.app.core.JalaliDate
import com.jibyar.app.core.Persian
import com.jibyar.app.data.CategoryEntity
import com.jibyar.app.data.TransactionEntity
import com.jibyar.app.data.TxType
import com.jibyar.app.ui.components.CategoryCircle
import com.jibyar.app.ui.components.CircleIcon
import com.jibyar.app.ui.components.ConfirmDialog
import com.jibyar.app.ui.components.JibCard
import com.jibyar.app.ui.components.PillButton
import com.jibyar.app.ui.components.typeColor
import com.jibyar.app.ui.components.typeLabel
import com.jibyar.app.ui.theme.JibColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionDetailSheet(
    tx: TransactionEntity,
    categories: List<CategoryEntity>,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onSetCategory: (Long) -> Unit,
    onDelete: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val category = categories.firstOrNull { it.id == tx.categoryId }
    var confirmDelete by remember { mutableStateOf(false) }

    val sign = when (tx.type) {
        TxType.INCOME -> "+"
        else -> "−"
    }
    val date = JalaliDate.fromIso(tx.dateJalali)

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
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircleIcon(icon = category?.icon ?: "envelope_simple", size = 50.dp, iconSize = 22)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = tx.note.ifBlank { category?.name ?: tx.blockName ?: "بدون توضیح" },
                        color = JibColors.TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "${typeLabel(tx.type)} • " + (date?.formatLong() ?: tx.dateJalali),
                        color = JibColors.TextSecondary,
                        fontSize = 12.sp
                    )
                }
                Text(
                    text = "$sign ${Persian.moneyT(tx.amount)}",
                    color = typeColor(tx.type),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            if (tx.needsCategorization) {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "این تراکنش از پیامک بانکی ثبت شده و هنوز دسته‌بندی نشده؛ یکی از دسته‌ها را انتخاب کن:",
                    color = JibColors.Warning,
                    fontSize = 12.sp,
                    lineHeight = 19.sp
                )
            }

            Spacer(Modifier.height(14.dp))
            Text("دسته‌بندی", color = JibColors.TextSecondary, fontSize = 11.sp)
            Spacer(Modifier.height(8.dp))
            if (categories.isEmpty()) {
                Text("دسته‌ای وجود ندارد.", color = JibColors.TextSecondary, fontSize = 12.sp)
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    items(items = categories, key = { it.id }) { cat ->
                        CategoryCircle(
                            category = cat,
                            selected = tx.categoryId == cat.id,
                            size = 54.dp,
                            onClick = { onSetCategory(cat.id) }
                        )
                    }
                }
            }

            if (!tx.rawSms.isNullOrBlank()) {
                Spacer(Modifier.height(14.dp))
                Text("پیامک اصلی", color = JibColors.TextSecondary, fontSize = 11.sp)
                Spacer(Modifier.height(6.dp))
                JibCard(modifier = Modifier.fillMaxWidth(), color = JibColors.SurfaceHi) {
                    Column {
                        Text(
                            text = tx.rawSms ?: "",
                            color = JibColors.TextSecondary,
                            fontSize = 11.sp,
                            lineHeight = 18.sp
                        )
                        if (tx.balanceAfter != null) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "مانده حساب در پیامک: ${Persian.moneyT(tx.balanceAfter)}",
                                color = JibColors.TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                        if (!tx.blockName.isNullOrBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "از بلوک: ${tx.blockName}",
                                color = JibColors.TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            PillButton(
                text = "ویرایش تراکنش",
                onClick = onEdit,
                modifier = Modifier.fillMaxWidth(),
                background = JibColors.SurfaceHi,
                contentColor = JibColors.TextPrimary,
                borderColor = JibColors.Ring,
                height = 46.dp,
                fontSize = 13,
                bold = false
            )

            Spacer(Modifier.height(4.dp))

            // حذف: کم‌رنگ، پایین پنجره‌ی جزئیات و همراه با تأیید
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                TextButton(onClick = { confirmDelete = true }) {
                    Text("حذف تراکنش", color = JibColors.TextSecondary, fontSize = 12.sp)
                }
            }
        }
    }

    if (confirmDelete) {
        val fromSms = tx.source == "sms"
        ConfirmDialog(
            title = "حذف تراکنش",
            text = if (fromSms)
                "این تراکنش پیامکی به بخش «حذف‌شده» منتقل می‌شود و از جمع‌ها و نمودارها کنار می‌رود. هر وقت بخواهی می‌توانی از «پیامک‌های شناسایی‌شده ← حذف‌شده» بازگردانی‌اش کنی."
            else
                "این تراکنش برای همیشه حذف می‌شود. مطمئنی؟",
            confirmText = "حذف",
            confirmColor = JibColors.Expense,
            onConfirm = {
                confirmDelete = false
                onDelete()
            },
            onDismiss = { confirmDelete = false }
        )
    }
}
