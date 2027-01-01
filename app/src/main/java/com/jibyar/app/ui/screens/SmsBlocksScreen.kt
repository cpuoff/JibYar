package com.jibyar.app.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jibyar.app.core.BalanceLogic
import com.jibyar.app.core.BankLogos
import com.jibyar.app.core.BlockBalance
import com.jibyar.app.core.Persian
import com.jibyar.app.data.SmsBlockEntity
import com.jibyar.app.sms.CurrencyUnit
import com.jibyar.app.ui.MainViewModel
import com.jibyar.app.ui.components.BadgeChip
import com.jibyar.app.ui.components.BankLogoBadge
import com.jibyar.app.ui.components.CircleIcon
import com.jibyar.app.ui.components.EmptyText
import com.jibyar.app.ui.components.JibCard
import com.jibyar.app.ui.components.JibHeader
import com.jibyar.app.ui.components.ManualBalanceDialog
import com.jibyar.app.ui.components.PillButton
import com.jibyar.app.ui.components.ProgressBar
import com.jibyar.app.ui.icons.PhosphorIcon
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
    onEditBlock: (Long) -> Unit,
    onOpenAllSms: () -> Unit = {}
) {
    val context = LocalContext.current
    val blocks by vm.blocks.collectAsStateWithLifecycle()
    val transactions by vm.transactions.collectAsStateWithLifecycle()
    val smsTransactions = remember(transactions) { transactions.filter { it.source == "sms" } }
    val totalBalance = remember(blocks, transactions) { BalanceLogic.totalBalance(blocks, transactions) }
    val manualCount = remember(blocks) { BalanceLogic.manualBalanceCount(blocks) }
    var balanceDialogBlockId by remember { mutableStateOf<Long?>(null) }

    var permissionTick by remember { mutableStateOf(0) }
    val hasSmsPermission = remember(permissionTick) { hasSmsPermissions(context) }
    val canNotify = remember(permissionTick) { Notifications.canPostNotifications(context) }

    var scanning by remember { mutableStateOf(false) }
    var scanningBlockId by remember { mutableStateOf<Long?>(null) }
    var importProgress by remember { mutableStateOf(0f) }
    var resultMessage by remember { mutableStateOf<String?>(null) }
    var resultIsWarning by remember { mutableStateOf(false) }
    var pendingScan by remember { mutableStateOf(false) }
    var pendingBlock by remember { mutableStateOf<SmsBlockEntity?>(null) }

    val startScan: () -> Unit = {
        if (!scanning && scanningBlockId == null) {
            scanning = true
            resultMessage = null
            resultIsWarning = false
            vm.scanRecentInbox { result ->
                scanning = false
                resultMessage = result.summaryFa()
                resultIsWarning = result.addedNew == 0
            }
        }
    }

    val startBlockImport: (SmsBlockEntity) -> Unit = { block ->
        if (!scanning && scanningBlockId == null) {
            scanningBlockId = block.id
            importProgress = 0f
            resultMessage = null
            resultIsWarning = false
            vm.importBlockHistory(
                block = block,
                onProgress = { importProgress = it }
            ) { result ->
                scanningBlockId = null
                importProgress = 0f
                resultMessage = "«${block.name}»: ${result.summaryFa()}"
                resultIsWarning = result.addedNew == 0
            }
        }
    }

    val smsPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        permissionTick++
        val grantedNow = hasSmsPermissions(context)
        if (grantedNow) {
            if (pendingScan) {
                pendingScan = false
                startScan()
            }
            val block = pendingBlock
            pendingBlock = null
            if (block != null) startBlockImport(block)
        } else {
            pendingScan = false
            pendingBlock = null
            resultMessage = "اجازه‌ی خواندن پیامک داده نشد؛ بدون آن امکان خواندن صندوق پیامک نیست."
            resultIsWarning = true
        }
    }

    val notifyPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        permissionTick++
    }

    val requestSmsThen: (SmsBlockEntity?) -> Unit = { block ->
        if (hasSmsPermission) {
            if (block == null) startScan() else startBlockImport(block)
        } else {
            if (block == null) pendingScan = true else pendingBlock = block
            smsPermissionLauncher.launch(
                arrayOf(Manifest.permission.RECEIVE_SMS, Manifest.permission.READ_SMS)
            )
        }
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
            text = "هر بانک یک بلوک دارد: نام یا شماره‌ی فرستنده (عددی مثل 99999 یا حروفی مثل Bank Mellat) + یک نمونه پیامک واریز و برداشت. " +
                "JibYar با الگویی که خودش از نمونه می‌سازد، پیامک‌های بعدی را می‌شناسد و تراکنش را خودکار ثبت می‌کند.",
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
                        color = JibColors.HeroText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "برای ثبت خودکار تراکنش‌ها از پیامک بانک‌ها و اسکن صندوق پیامک، این اجازه لازم است. " +
                            "پیامک‌ها فقط روی همین گوشی بررسی می‌شوند و جایی فرستاده نمی‌شوند.",
                        color = JibColors.HeroText.copy(alpha = 0.75f),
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
                        borderColor = JibColors.Hairline,
                        height = 36.dp,
                        fontSize = 11,
                        bold = false
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        PillButton(
            text = "همه‌ی پیامک‌های شناسایی‌شده (${smsTransactions.size})",
            onClick = onOpenAllSms,
            modifier = Modifier.fillMaxWidth(),
            background = JibColors.SurfaceHi,
            contentColor = JibColors.TextPrimary,
            borderColor = JibColors.Hairline,
            height = 44.dp,
            fontSize = 13,
            bold = false
        )

        Spacer(Modifier.height(8.dp))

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
                onClick = { requestSmsThen(null) },
                enabled = !scanning && scanningBlockId == null,
                modifier = Modifier.weight(1f),
                background = JibColors.SurfaceHi,
                contentColor = JibColors.TextPrimary,
                borderColor = JibColors.Hairline,
                height = 46.dp,
                fontSize = 13,
                bold = false
            )
        }

        if (totalBalance != null) {
            Spacer(Modifier.height(12.dp))
            JibCard(
                modifier = Modifier.fillMaxWidth(),
                color = JibColors.Hero,
                borderColor = JibColors.HeroBorder
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.10f))
                            .border(1.dp, JibColors.HeroBorder, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        PhosphorIcon(icon = "bank", size = 21.dp, tint = Color(0xFFF5DCE4))
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            "جمع مانده‌ی حساب‌ها",
                            color = JibColors.HeroText,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (manualCount > 0) "$manualCount بلوک با مانده‌ی دستی (مصوب همان مقدار است)"
                            else "از آخرین پیامک دارای مانده‌ی هر بلوک",
                            color = JibColors.HeroText.copy(alpha = 0.7f),
                            fontSize = 11.sp
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = Persian.moneyT(totalBalance),
                        color = JibColors.HeroText,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        if (scanning) {
            Spacer(Modifier.height(10.dp))
            Text("در حال اسکن 90 روز اخیر صندوق پیامک…", color = JibColors.Warning, fontSize = 12.sp)
        }

        if (resultMessage != null) {
            Spacer(Modifier.height(10.dp))
            JibCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = if (resultIsWarning) JibColors.Warning.copy(alpha = 0.5f) else JibColors.Income.copy(alpha = 0.5f)
            ) {
                Text(
                    text = resultMessage ?: "",
                    color = JibColors.TextPrimary,
                    fontSize = 12.sp,
                    lineHeight = 20.sp
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        if (blocks.isEmpty()) {
            EmptyText("هنوز بلوکی نساخته‌ای. با «افزودن بلوک» اولین بانک را اضافه کن.")
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                blocks.forEach { block ->
                    SmsBlockCard(
                        block = block,
                        balance = BalanceLogic.resolve(block, transactions),
                        isImporting = scanningBlockId == block.id,
                        importProgress = importProgress,
                        busy = scanning || (scanningBlockId != null && scanningBlockId != block.id),
                        onToggle = { vm.setBlockEnabled(block, it) },
                        onEdit = { onEditBlock(block.id) },
                        onImport = { requestSmsThen(block) },
                        onManualBalance = { balanceDialogBlockId = block.id }
                    )
                }
            }
        }

        Spacer(Modifier.height(28.dp))
    }

    val balanceBlock = blocks.firstOrNull { it.id == balanceDialogBlockId }
    if (balanceBlock != null) {
        ManualBalanceDialog(
            blockTitle = balanceBlock.name,
            blockUnitLabel = CurrencyUnit.fromName(balanceBlock.unit).label,
            balance = BalanceLogic.resolve(balanceBlock, transactions),
            onDismiss = { balanceDialogBlockId = null },
            onSaveManual = { value ->
                vm.setManualBalance(balanceBlock, value)
                balanceDialogBlockId = null
            },
            onClearManual = {
                vm.clearManualBalance(balanceBlock)
                balanceDialogBlockId = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SmsBlockCard(
    block: SmsBlockEntity,
    balance: BlockBalance,
    isImporting: Boolean,
    importProgress: Float,
    busy: Boolean,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onImport: () -> Unit,
    onManualBalance: () -> Unit
) {
    val unit = CurrencyUnit.fromName(block.unit)
    val blockLogo = remember(block.bankLogo, block.name, block.senders) {
        BankLogos.resolveForBlock(block.bankLogo, block.name, block.senders)
    }
    JibCard(
        modifier = Modifier.fillMaxWidth(),
        color = JibColors.Surface,
        borderColor = if (block.enabled) JibColors.Accent.copy(alpha = 0.45f) else JibColors.Hairline,
        onClick = onEdit
    ) {
        Column(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (blockLogo != null) {
                    BankLogoBadge(logo = blockLogo, size = 44.dp)
                } else {
                    CircleIcon(
                        icon = if (block.enabled) "envelope" else "envelope_open",
                        size = 44.dp,
                        iconSize = 20
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = block.name.ifBlank { "بدون نام" },
                            color = JibColors.TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(Modifier.width(6.dp))
                        BadgeChip(
                            text = unit.label,
                            color = if (unit == CurrencyUnit.RIAL) JibColors.Warning else JibColors.Income
                        )
                    }
                    Spacer(Modifier.height(5.dp))
                    if (block.senders.isEmpty()) {
                        Text("بدون فرستنده", color = JibColors.Expense, fontSize = 11.sp)
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            block.senders.forEach { sender ->
                                BadgeChip(text = sender, color = JibColors.AccentSoft)
                            }
                        }
                    }
                    Spacer(Modifier.height(5.dp))
                    val patterns = listOfNotNull(
                        "واریز ✓".takeIf { block.depositRegex.isNotBlank() },
                        "برداشت ✓".takeIf { block.withdrawalRegex.isNotBlank() }
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (patterns.isNotEmpty()) {
                            BadgeChip(text = patterns.joinToString(" • "), color = JibColors.Income)
                        } else {
                            BadgeChip(text = "الگو ثبت نشده", color = JibColors.Warning)
                        }
                        if (block.autoAskCategory) {
                            Spacer(Modifier.width(5.dp))
                            BadgeChip(text = "اعلان دسته‌بندی", color = JibColors.TextSecondary)
                        }
                    }
                }
                Spacer(Modifier.width(6.dp))
                Switch(
                    checked = block.enabled,
                    onCheckedChange = onToggle,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = JibColors.Accent,
                        uncheckedThumbColor = JibColors.TextSecondary,
                        uncheckedTrackColor = JibColors.SurfaceHi,
                        uncheckedBorderColor = JibColors.Hairline
                    )
                )
            }

            Spacer(Modifier.height(10.dp))

            // ---------- مانده‌ی حساب: دستی یا از آخرین پیامک ----------
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "مانده: " + (balance.effective?.let { Persian.moneyT(it) } ?: "نامشخص"),
                            color = if (balance.isManual) JibColors.AccentSoft else JibColors.TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (balance.isManual) {
                            Spacer(Modifier.width(6.dp))
                            BadgeChip(text = "دستی", color = JibColors.Warning)
                        } else if (balance.auto != null) {
                            Spacer(Modifier.width(6.dp))
                            BadgeChip(text = "از پیامک", color = JibColors.Income)
                        }
                    }
                    if (balance.isManual && balance.hasNewerSmsThanManual) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "پیامک جدیدتر: ${Persian.moneyT(balance.auto ?: 0L)}",
                            color = JibColors.Warning,
                            fontSize = 10.sp
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                PillButton(
                    text = if (balance.isManual) "تغییر مانده" else "تنظیم دستی مانده",
                    onClick = onManualBalance,
                    modifier = Modifier.width(118.dp),
                    background = JibColors.SurfaceHi,
                    contentColor = JibColors.TextPrimary,
                    borderColor = JibColors.Hairline,
                    height = 36.dp,
                    fontSize = 11,
                    bold = false
                )
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PillButton(
                    text = "ویرایش",
                    onClick = onEdit,
                    modifier = Modifier.weight(0.9f),
                    background = JibColors.SurfaceHi,
                    contentColor = JibColors.TextPrimary,
                    borderColor = JibColors.Hairline,
                    height = 42.dp,
                    fontSize = 12,
                    bold = false
                )
                PillButton(
                    text = "خواندن همه‌ی پیامک‌های قبلی",
                    onClick = onImport,
                    enabled = !busy && !isImporting,
                    modifier = Modifier.weight(2.1f),
                    background = JibColors.Accent,
                    height = 42.dp,
                    fontSize = 12
                )
            }

            if (isImporting) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "در حال خواندن همه‌ی پیامک‌های «${block.name}»… ${(importProgress * 100).toInt()}٪",
                    color = JibColors.Warning,
                    fontSize = 11.sp
                )
                Spacer(Modifier.height(6.dp))
                ProgressBar(fraction = importProgress, color = JibColors.Accent, height = 6.dp)
            }
        }
    }
}
