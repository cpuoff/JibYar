package com.jibyar.app.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jibyar.app.core.Persian
import com.jibyar.app.sms.CurrencyUnit
import com.jibyar.app.ui.MainViewModel
import com.jibyar.app.ui.components.CircleIcon
import com.jibyar.app.ui.components.EmptyText
import com.jibyar.app.ui.components.JibCard
import com.jibyar.app.ui.components.JibHeader
import com.jibyar.app.ui.components.PillButton
import com.jibyar.app.ui.theme.JibColors
import com.jibyar.app.work.Notifications

fun hasSmsPermissions(context: Context): Boolean {
    val readGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED
    val receiveGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED
    return readGranted && receiveGranted
}

@Composable
fun SmsBlocksScreen(
    vm: MainViewModel,
    onBack: () -> Unit,
    onEditBlock: (Long) -> Unit
) {
    val context = LocalContext.current
    val blocks by vm.blocks.collectAsStateWithLifecycle()

    var permissionTick by remember { mutableStateOf(0) }
    val hasSmsPermission = remember(permissionTick) { hasSmsPermissions(context) }
    val canNotify = remember(permissionTick) { Notifications.canPostNotifications(context) }

    var scanning by remember { mutableStateOf(false) }
    var scanMessage by remember { mutableStateOf<String?>(null) }
    var pendingScan by remember { mutableStateOf(false) }

    val startScan: () -> Unit = {
        if (!scanning) {
            scanning = true
            scanMessage = null
            vm.scanInbox { count ->
                scanning = false
                scanMessage = if (count > 0) {
                    "${Persian.toFa(count.toString())} تراکنش جدید از پیامک‌ها پیدا و ثبت شد ✓"
                } else {
                    "پیامک بانکی جدیدی پیدا نشد."
                }
            }
        }
    }

    val smsPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        permissionTick++
        val grantedNow = hasSmsPermissions(context)
        if (grantedNow && pendingScan) {
            pendingScan = false
            startScan()
        }
    }

    val notifyPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        permissionTick++
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        JibHeader(title = "بلوک‌های پیامک", showBack = true, onBack = onBack)

        Spacer(Modifier.height(8.dp))

        Text(
            text = "هر بانک یک بلوک دارد: شماره‌ی فرستنده + یک نمونه پیامک واریز و برداشت. " +
                "جیب‌یار با الگویی که خودش از نمونه می‌سازد، پیامک‌های بعدی را می‌شناسد و تراکنش را خودکار ثبت می‌کند.",
            color = JibColors.TextSecondary,
            fontSize = 12.sp,
            lineHeight = 20.sp
        )

        if (!hasSmsPermission) {
            Spacer(Modifier.height(12.dp))
            JibCard(
                modifier = Modifier.fillMaxWidth(),
                color = JibColors.Hero,
                borderColor = JibColors.HeroBorder
            ) {
                Column {
                    Text(
                        "اجازه‌ی خواندن پیامک داده نشده است",
                        color = JibColors.TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "برای ثبت خودکار تراکنش‌ها از پیامک بانک‌ها و اسکن صندوق پیامک، این اجازه لازم است. " +
                            "پیامک‌ها فقط روی همین گوشی بررسی می‌شوند و جایی فرستاده نمی‌شوند.",
                        color = JibColors.TextPrimary.copy(alpha = 0.75f),
                        fontSize = 11.sp,
                        lineHeight = 18.sp
                    )
                    Spacer(Modifier.height(10.dp))
                    PillButton(
                        text = "دادن اجازه‌ی پیامک",
                        onClick = {
                            smsPermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.RECEIVE_SMS,
                                    Manifest.permission.READ_SMS
                                )
                            )
                        },
                        background = JibColors.Accent,
                        height = 42.dp,
                        fontSize = 13,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        if (!canNotify) {
            Spacer(Modifier.height(10.dp))
            JibCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "اعلان‌ها خاموش است؛ برای دیدن تراکنش‌های جدید اعلان را روشن کن.",
                        color = JibColors.TextSecondary,
                        fontSize = 11.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    PillButton(
                        text = "روشن کردن اعلان",
                        onClick = { notifyPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                        background = JibColors.SurfaceHi,
                        contentColor = JibColors.TextPrimary,
                        borderColor = JibColors.Ring,
                        height = 36.dp,
                        fontSize = 11,
                        bold = false
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PillButton(
                text = "افزودن بلوک",
                onClick = { onEditBlock(-1L) },
                modifier = Modifier.weight(1f),
                height = 46.dp,
                fontSize = 13
            )
            PillButton(
                text = "اسکن پیامک‌های اخیر",
                onClick = {
                    if (hasSmsPermission) {
                        startScan()
                    } else {
                        pendingScan = true
                        smsPermissionLauncher.launch(
                            arrayOf(Manifest.permission.RECEIVE_SMS, Manifest.permission.READ_SMS)
                        )
                    }
                },
                modifier = Modifier.weight(1f),
                background = JibColors.SurfaceHi,
                contentColor = JibColors.TextPrimary,
                borderColor = JibColors.Ring,
                height = 46.dp,
                fontSize = 13,
                bold = false
            )
        }

        if (scanning) {
            Spacer(Modifier.height(10.dp))
            Text("در حال اسکن ۶۰ روز اخیر صندوق پیامک…", color = JibColors.Saving, fontSize = 12.sp)
        }
        if (scanMessage != null) {
            Spacer(Modifier.height(10.dp))
            JibCard(modifier = Modifier.fillMaxWidth()) {
                Text(scanMessage ?: "", color = JibColors.TextPrimary, fontSize = 12.sp)
            }
        }

        Spacer(Modifier.height(16.dp))

        if (blocks.isEmpty()) {
            EmptyText("هنوز بلوکی نساخته‌ای. با «افزودن بلوک» اولین بانک را اضافه کن.")
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                blocks.forEach { block ->
                    val unit = CurrencyUnit.fromName(block.unit)
                    JibCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = if (block.enabled) JibColors.Ring else JibColors.Divider,
                        onClick = { onEditBlock(block.id) }
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircleIcon(
                                icon = if (block.enabled) "✉️" else "📭",
                                size = 44.dp,
                                iconSize = 20
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = block.name.ifBlank { "بدون نام" },
                                    color = JibColors.TextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = (if (block.senders.isEmpty()) "بدون شماره" else block.senders.joinToString("، ")) +
                                        " • " + unit.label +
                                        (if (block.autoAskCategory) " • اعلان دسته‌بندی" else ""),
                                    color = JibColors.TextSecondary,
                                    fontSize = 11.sp,
                                    maxLines = 1
                                )
                                val patternState = listOfNotNull(
                                    "واریز ✓".takeIf { block.depositRegex.isNotBlank() },
                                    "برداشت ✓".takeIf { block.withdrawalRegex.isNotBlank() }
                                )
                                if (patternState.isNotEmpty()) {
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = patternState.joinToString(" • "),
                                        color = JibColors.Income,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                            Spacer(Modifier.width(6.dp))
                            Switch(
                                checked = block.enabled,
                                onCheckedChange = { vm.setBlockEnabled(block, it) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = JibColors.Accent,
                                    uncheckedThumbColor = JibColors.TextSecondary,
                                    uncheckedTrackColor = JibColors.SurfaceHi,
                                    uncheckedBorderColor = JibColors.Ring
                                )
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(28.dp))
    }
}
