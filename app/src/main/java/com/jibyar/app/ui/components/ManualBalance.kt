package com.jibyar.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import com.jibyar.app.ui.components.JibText as Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jibyar.app.core.BlockBalance
import com.jibyar.app.core.Persian
import com.jibyar.app.ui.theme.JibColors

/**
 * دیالوگ مشترک «تنظیم مانده‌ی دستی» برای کارت بلوک در صفحه‌ی بلوک‌های پیامک
 * و صفحه‌ی ویرایش بلوک. ورودی هر سه نوع رقم فارسی/عربی/انگلیسی را می‌پذیرد
 * و همیشه با ارقام انگلیسی و کاما نمایش داده می‌شود.
 */
@Composable
fun ManualBalanceDialog(
    blockTitle: String,
    blockUnitLabel: String,
    balance: BlockBalance,
    onDismiss: () -> Unit,
    onSaveManual: (Long) -> Unit,
    onClearManual: () -> Unit
) {
    var input by remember {
        mutableStateOf(
            balance.manual?.let { Persian.group(it) }
                ?: balance.effective?.let { Persian.group(it) }
                ?: ""
        )
    }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = JibColors.SurfaceHi,
        title = {
            Text(
                "تنظیم مانده‌ی دستی",
                color = JibColors.TextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column {
                Text(
                    "بلوک: ${blockTitle.ifBlank { "بدون نام" }}",
                    color = JibColors.AccentSoft,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "مانده‌ی فعلی: " +
                        (balance.effective?.let { Persian.moneyT(it) } ?: "نامشخص") +
                        (if (balance.isManual) "  (دستی)" else "  (از پیامک)"),
                    color = JibColors.TextPrimary,
                    fontSize = 13.sp
                )
                if (balance.auto != null) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "آخرین مانده‌ی پیامکی: ${Persian.moneyT(balance.auto)}",
                        color = JibColors.TextSecondary,
                        fontSize = 11.sp
                    )
                }
                if (balance.hasNewerSmsThanManual) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "پیامک جدیدتری مانده را ${Persian.moneyT(balance.auto ?: 0L)} اعلام کرده؛ " +
                            "تا وقتی مانده‌ی دستی ثبت است همین مقدار نمایش داده می‌شود. " +
                            "با «برگشت به مانده خودکار پیامک» به آن برمی‌گردی.",
                        color = JibColors.Warning,
                        fontSize = 11.sp,
                        lineHeight = 18.sp
                    )
                }
                Spacer(Modifier.height(10.dp))
                JibTextField(
                    value = input,
                    onValueChange = { raw ->
                        input = if (raw.isBlank()) "" else Persian.group(Persian.parseLong(raw) ?: 0L)
                        error = null
                    },
                    placeholder = "مثلاً 3,280,000",
                    label = "مانده‌ی حساب (تومان)",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    isError = error != null
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "مبلغ را به تومان وارد کن؛ ارقام فارسی، عربی و انگلیسی یکسان پذیرفته می‌شوند. " +
                        "(واحد پیامک این بلوک: $blockUnitLabel)",
                    color = JibColors.TextSecondary,
                    fontSize = 10.sp,
                    lineHeight = 16.sp,
                    textAlign = TextAlign.Right
                )
                if (error != null) {
                    Spacer(Modifier.height(4.dp))
                    Text(error ?: "", color = JibColors.Expense, fontSize = 11.sp)
                }
                if (balance.isManual) {
                    Spacer(Modifier.height(6.dp))
                    TextButton(onClick = onClearManual) {
                        Text("برگشت به مانده خودکار پیامک", color = JibColors.Warning, fontSize = 12.sp)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val parsed = Persian.parseLong(input)
                if (parsed == null) {
                    error = "یک مبلغ معتبر وارد کن."
                } else {
                    onSaveManual(parsed)
                }
            }) {
                Text("ذخیره", color = JibColors.AccentSoft, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف", color = JibColors.TextSecondary)
            }
        }
    )
}
