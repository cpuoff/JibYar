package com.jibyar.app.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import com.jibyar.app.data.ReceiptStore
import com.jibyar.app.core.JalaliDate
import com.jibyar.app.core.Persian
import com.jibyar.app.data.CategoryEntity
import com.jibyar.app.data.TransactionEntity
import com.jibyar.app.data.TxType
import com.jibyar.app.data.customTitle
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
    onDelete: () -> Unit,
    onRemoveReceipt: () -> Unit = {}
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val category = categories.firstOrNull { it.id == tx.categoryId }
    val parentCategory = category?.parentId?.let { pid -> categories.firstOrNull { it.id == pid } }
    val context = LocalContext.current
    var confirmDelete by remember { mutableStateOf(false) }
    var showFullReceipt by remember { mutableStateOf(false) }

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
                        text = tx.customTitle ?: tx.note.ifBlank { category?.name ?: tx.blockName ?: "بدون توضیح" },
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

            if (parentCategory != null) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "زیردسته‌ی «${parentCategory.name}»",
                    color = JibColors.TextSecondary,
                    fontSize = 11.sp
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

            // ---------- عکس رسید پیوست‌شده ----------
            val receipt = tx.receiptPath
            if (ReceiptStore.exists(context, receipt)) {
                Spacer(Modifier.height(14.dp))
                Text("عکس رسید", color = JibColors.TextSecondary, fontSize = 11.sp)
                Spacer(Modifier.height(6.dp))
                val receiptBitmap = remember(receipt) {
                    try {
                        BitmapFactory.decodeFile(ReceiptStore.fileFor(context, receipt!!).absolutePath)?.asImageBitmap()
                    } catch (e: Exception) {
                        null
                    }
                }
                if (receiptBitmap != null) {
                    Image(
                        bitmap = receiptBitmap,
                        contentDescription = "عکس رسید",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { showFullReceipt = true }
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    if (receiptBitmap != null) {
                        PillButton(
                            text = "مشاهده‌ی اندازه‌ی کامل",
                            onClick = { showFullReceipt = true },
                            modifier = Modifier.weight(1f),
                            background = JibColors.SurfaceHi,
                            contentColor = JibColors.TextPrimary,
                            borderColor = JibColors.Ring,
                            height = 40.dp,
                            fontSize = 11,
                            bold = false
                        )
                    }
                    PillButton(
                        text = "حذف عکس",
                        onClick = {
                            onRemoveReceipt()
                        },
                        modifier = Modifier.weight(1f),
                        background = JibColors.SurfaceHi,
                        contentColor = JibColors.Expense,
                        borderColor = JibColors.Expense.copy(alpha = 0.4f),
                        height = 40.dp,
                        fontSize = 11,
                        bold = false
                    )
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

    if (showFullReceipt && tx.receiptPath != null) {
        val fullBitmap = remember(tx.receiptPath) {
            try {
                BitmapFactory.decodeFile(ReceiptStore.fileFor(context, tx.receiptPath!!).absolutePath)?.asImageBitmap()
            } catch (e: Exception) {
                null
            }
        }
        if (fullBitmap != null) {
            Dialog(onDismissRequest = { showFullReceipt = false }) {
                Surface(shape = RoundedCornerShape(20.dp), color = JibColors.SurfaceHi) {
                    Column(Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Image(
                            bitmap = fullBitmap,
                            contentDescription = "عکس رسید",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(420.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                        Spacer(Modifier.height(6.dp))
                        TextButton(onClick = { showFullReceipt = false }) {
                            Text("بستن", color = JibColors.AccentSoft, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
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
