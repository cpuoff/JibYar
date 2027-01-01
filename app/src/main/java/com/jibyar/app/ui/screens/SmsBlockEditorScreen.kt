package com.jibyar.app.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import com.jibyar.app.ui.components.JibText as Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jibyar.app.core.BalanceLogic
import com.jibyar.app.core.BankLogo
import com.jibyar.app.core.BankLogos
import com.jibyar.app.core.JalaliDate
import com.jibyar.app.core.Persian
import com.jibyar.app.data.SmsBlockEntity
import com.jibyar.app.sms.CurrencyUnit
import com.jibyar.app.sms.SmsInboxReader
import com.jibyar.app.sms.SmsInboxSearch
import com.jibyar.app.sms.SmsParser
import com.jibyar.app.sms.SmsRegexGenerator
import com.jibyar.app.sms.SmsToken
import com.jibyar.app.sms.TokenRole
import com.jibyar.app.ui.MainViewModel
import com.jibyar.app.ui.components.BadgeChip
import com.jibyar.app.ui.components.BankLogoBadge
import com.jibyar.app.ui.components.BankLogoPickerDialog
import com.jibyar.app.ui.components.ConfirmDialog
import com.jibyar.app.ui.components.JibCard
import com.jibyar.app.ui.components.JibHeader
import com.jibyar.app.ui.components.JibTextField
import com.jibyar.app.ui.components.ManualBalanceDialog
import com.jibyar.app.ui.components.PillButton
import com.jibyar.app.ui.components.ProgressBar
import com.jibyar.app.ui.components.SectionTitle
import com.jibyar.app.ui.components.jibSwitchColors
import com.jibyar.app.ui.theme.JibColors

/** وضعیت ویرایش نمونه + الگو برای هر جهت (واریز / برداشت) */
private class PatternState {
    var sample by mutableStateOf("")
    var regex by mutableStateOf("")
    var tokens by mutableStateOf<List<SmsToken>>(emptyList())
    var manualRegex by mutableStateOf(false)

    fun updateSample(newSample: String) {
        sample = newSample
        val tokenized = SmsRegexGenerator.tokenize(newSample)
        tokens = SmsRegexGenerator.guessRoles(newSample, tokenized)
        manualRegex = false
        regex = SmsRegexGenerator.generateRegex(newSample, tokens)
    }

    fun setRole(index: Int, role: TokenRole) {
        tokens = tokens.mapIndexed { i, token -> if (i == index) token.copy(role = role) else token }
        if (!manualRegex) regex = SmsRegexGenerator.generateRegex(sample, tokens)
    }

    fun regenerate() {
        manualRegex = false
        regex = SmsRegexGenerator.generateRegex(sample, tokens)
    }

    fun updateRegex(newRegex: String) {
        regex = newRegex
        manualRegex = true
    }

    fun load(sampleText: String, regexText: String) {
        sample = sampleText
        regex = regexText
        val tokenized = SmsRegexGenerator.tokenize(sampleText)
        tokens = if (tokenized.isEmpty()) emptyList() else SmsRegexGenerator.guessRoles(sampleText, tokenized)
        manualRegex = regexText.isNotBlank()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SmsBlockEditorScreen(
    vm: MainViewModel,
    blockId: Long,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val blocks by vm.blocks.collectAsStateWithLifecycle()
    val transactions by vm.transactions.collectAsStateWithLifecycle()
    val existing = remember(blockId, blocks) { blocks.firstOrNull { it.id == blockId } }

    var loadedKey by remember { mutableStateOf(Long.MIN_VALUE) }
    var name by remember { mutableStateOf("") }
    var enabled by remember { mutableStateOf(true) }
    var autoAsk by remember { mutableStateOf(true) }
    var unit by remember { mutableStateOf(CurrencyUnit.RIAL.name) }
    var senders by remember { mutableStateOf<List<String>>(emptyList()) }
    var senderInput by remember { mutableStateOf("") }
    var createdAt by remember { mutableStateOf(System.currentTimeMillis()) }
    var manualBalance by remember { mutableStateOf<Long?>(null) }
    var manualBalanceUpdatedAt by remember { mutableStateOf<Long?>(null) }
    var manualBalanceSetAt by remember { mutableStateOf<Long?>(null) }
    var showBalanceDialog by remember { mutableStateOf(false) }
    var bankLogoKey by remember { mutableStateOf<String?>(null) }
    var showLogoPicker by remember { mutableStateOf(false) }

    val depositState = remember { PatternState() }
    val withdrawalState = remember { PatternState() }

    var activeTab by remember { mutableStateOf(0) }
    var showSenderPicker by remember { mutableStateOf(false) }
    var senderQuery by remember { mutableStateOf("") }
    var showSamplePicker by remember { mutableStateOf(false) }
    var sampleQuery by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }

    // وضعیت «خواندن همه‌ی پیامک‌های قبلی» این بلوک
    var importing by remember { mutableStateOf(false) }
    var importProgress by remember { mutableStateOf(0f) }
    var importMessage by remember { mutableStateOf<String?>(null) }
    var importWarning by remember { mutableStateOf(false) }

    val startImport: (SmsBlockEntity) -> Unit = { block ->
        if (!importing) {
            importing = true
            importProgress = 0f
            importMessage = null
            importWarning = false
            vm.importBlockHistory(
                block = block,
                onProgress = { importProgress = it }
            ) { result ->
                importing = false
                importProgress = 0f
                importMessage = result.summaryFa()
                importWarning = result.addedNew == 0
            }
        }
    }

    val importPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        val granted = hasSmsPermissions(context)
        val block = existing
        if (granted && block != null) {
            startImport(block)
        } else if (!granted) {
            importMessage = "اجازه‌ی خواندن پیامک داده نشد؛ بدون آن امکان خواندن صندوق پیامک نیست."
            importWarning = true
        }
    }

    LaunchedEffect(blockId, existing) {
        if (blockId > 0L && existing != null && loadedKey != blockId) {
            loadedKey = blockId
            name = existing.name
            enabled = existing.enabled
            autoAsk = existing.autoAskCategory
            unit = existing.unit
            senders = existing.senders
            createdAt = existing.createdAt
            bankLogoKey = existing.bankLogo
            manualBalance = existing.manualBalance
            manualBalanceUpdatedAt = existing.manualBalanceUpdatedAt
            manualBalanceSetAt = existing.manualBalanceSetAt
            depositState.load(existing.depositSample, existing.depositRegex)
            withdrawalState.load(existing.withdrawalSample, existing.withdrawalRegex)
        } else if (blockId <= 0L && loadedKey != 0L) {
            loadedKey = 0L
        }
    }

    val state = if (activeTab == 0) depositState else withdrawalState

    val balanceLookupName = existing?.name ?: name
    val balanceTempBlock = SmsBlockEntity(
        id = if (blockId > 0L) blockId else 0L,
        name = balanceLookupName,
        manualBalance = manualBalance,
        manualBalanceUpdatedAt = manualBalanceUpdatedAt,
        manualBalanceSetAt = manualBalanceSetAt
    )
    val balanceState = BalanceLogic.resolve(balanceTempBlock, transactions)
    val resolvedBlockLogo = remember(bankLogoKey, name, senders) {
        BankLogos.resolveForBlock(bankLogoKey, name, senders)
    }

    fun addSender(raw: String) {
        val clean = raw.trim()
        if (clean.isEmpty()) return
        if (senders.none { it == clean }) senders = senders + clean
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(horizontal = 16.dp)
    ) {
        JibHeader(
            title = if (blockId > 0L) "ویرایش بلوک" else "بلوک جدید",
            showBack = true,
            onBack = onBack
        )

        Spacer(Modifier.height(8.dp))

        // ---------- نام بلوک ----------
        JibTextField(
            value = name,
            onValueChange = { name = it },
            placeholder = "نام بلوک، مثلاً بانک ملت",
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(10.dp))

        // ---------- لوگوی بانک / سرویس (اختیاری؛ پیش‌فرض تشخیص خودکار) ----------
        JibCard(modifier = Modifier.fillMaxWidth(), onClick = { showLogoPicker = true }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (resolvedBlockLogo != null) {
                    BankLogoBadge(logo = resolvedBlockLogo, size = 40.dp)
                } else {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(androidx.compose.foundation.shape.CircleShape)
                            .background(JibColors.SurfaceHi),
                        contentAlignment = Alignment.Center
                    ) {
                        androidx.compose.material3.Icon(
                            painter = androidx.compose.ui.res.painterResource(id = com.jibyar.app.R.drawable.ic_ph_bank),
                            contentDescription = null,
                            tint = JibColors.TextSecondary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = when {
                            bankLogoKey != null -> "لوگوی انتخابی: ${resolvedBlockLogo?.nameFa ?: bankLogoKey}"
                            resolvedBlockLogo != null -> "لوگوی بانک: ${resolvedBlockLogo.nameFa}"
                            else -> "لوگوی بانک یا سرویس"
                        },
                        color = JibColors.TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "اختیاری — پیش‌فرض از روی نام بلوک و فرستنده تشخیص داده می‌شود",
                        color = JibColors.TextSecondary,
                        fontSize = 10.sp,
                        lineHeight = 15.sp
                    )
                }
                Spacer(Modifier.width(6.dp))
                Text("تغییر", color = JibColors.AccentSoft, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        JibCard(modifier = Modifier.fillMaxWidth()) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("بلوک فعال باشد", color = JibColors.TextPrimary, fontSize = 13.sp)
                        Text("پیامک‌های شماره‌های این بلوک خودکار ثبت می‌شوند", color = JibColors.TextSecondary, fontSize = 10.sp)
                    }
                    Switch(
                        checked = enabled,
                        onCheckedChange = { enabled = it },
                        colors = jibSwitchColors()
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("اعلان برای انتخاب دسته", color = JibColors.TextPrimary, fontSize = 13.sp)
                        Text("بعد از ثبت خودکار، با اعلان یادآوری می‌شود دسته را انتخاب کنی", color = JibColors.TextSecondary, fontSize = 10.sp)
                    }
                    Switch(
                        checked = autoAsk,
                        onCheckedChange = { autoAsk = it },
                        colors = jibSwitchColors()
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // ---------- مانده‌ی حساب: دستی یا خودکار از پیامک ----------
        JibCard(modifier = Modifier.fillMaxWidth()) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("مانده‌ی حساب", color = JibColors.TextSecondary, fontSize = 11.sp)
                        Spacer(Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = balanceState.effective?.let { Persian.moneyT(it) } ?: "نامشخص",
                                color = if (balanceState.isManual) JibColors.AccentSoft else JibColors.TextPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            if (balanceState.isManual) {
                                Spacer(Modifier.width(6.dp))
                                BadgeChip(text = "دستی", color = JibColors.Warning)
                            } else if (balanceState.auto != null) {
                                Spacer(Modifier.width(6.dp))
                                BadgeChip(text = "از پیامک", color = JibColors.Income)
                            }
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = if (balanceState.isManual) {
                                "تا وقتی این مقدار ثبت است، مانده‌ی نمایشی همین است؛ اگر پیامکی با مانده‌ی جدیدتر برسد، خودکار جایگزین می‌شود." +
                                    if (balanceState.hasNewerSmsThanManual)
                                        " پیامک جدیدتر: ${Persian.moneyT(balanceState.auto ?: 0L)}" else ""
                            } else "از آخرین پیامک دارای مانده‌ی همین بلوک خوانده می‌شود؛ می‌توانی دستی تغییرش دهی.",
                            color = JibColors.TextSecondary,
                            fontSize = 10.sp,
                            lineHeight = 16.sp
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PillButton(
                        text = "تنظیم دستی مانده",
                        onClick = { showBalanceDialog = true },
                        modifier = Modifier.weight(1f),
                        background = JibColors.SurfaceHi,
                        contentColor = JibColors.TextPrimary,
                        borderColor = JibColors.Ring,
                        height = 40.dp,
                        fontSize = 12,
                        bold = false
                    )
                    if (balanceState.isManual) {
                        PillButton(
                            text = "برگشت به مانده خودکار پیامک",
                            onClick = {
                                manualBalance = null
                                manualBalanceUpdatedAt = null
                                manualBalanceSetAt = null
                                if (blockId > 0L && existing != null) vm.clearManualBalance(existing)
                            },
                            modifier = Modifier.weight(1.3f),
                            background = JibColors.SurfaceHi,
                            contentColor = JibColors.Warning,
                            borderColor = JibColors.Ring,
                            height = 40.dp,
                            fontSize = 11,
                            bold = false
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // ---------- واحد پول ----------
        SectionTitle("واحد پول پیامک")
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(JibColors.Surface)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            CurrencyUnit.entries.forEach { option ->
                val active = unit == option.name
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (active) JibColors.Accent else Color.Transparent)
                        .clickable { unit = option.name },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = option.label,
                        color = if (active) Color.White else JibColors.TextSecondary,
                        fontSize = 13.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = if (unit == CurrencyUnit.RIAL.name) "مبالغ ریالی خودکار بر 10 تقسیم می‌شوند تا تومان شوند."
            else "مبالغ همان‌طور که هستند تومان ثبت می‌شوند.",
            color = JibColors.TextSecondary,
            fontSize = 11.sp
        )

        Spacer(Modifier.height(16.dp))

        // ---------- شماره‌ی فرستنده‌ها ----------
        SectionTitle("شماره‌ی فرستنده‌ها")
        Spacer(Modifier.height(8.dp))
        if (senders.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                senders.forEach { sender ->
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(JibColors.SurfaceHi)
                            .border(1.dp, JibColors.Ring, RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(Persian.toFa(sender), color = JibColors.TextPrimary, fontSize = 13.sp)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "×",
                            color = JibColors.TextSecondary,
                            fontSize = 15.sp,
                            modifier = Modifier.clickable { senders = senders - sender }
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            JibTextField(
                value = senderInput,
                onValueChange = { senderInput = it },
                placeholder = "فرستنده: 99999 یا Bank Mellat",
                modifier = Modifier.weight(1f)
            )
            PillButton(
                text = "افزودن",
                onClick = {
                    addSender(senderInput)
                    senderInput = ""
                },
                background = JibColors.SurfaceHi,
                contentColor = JibColors.TextPrimary,
                borderColor = JibColors.Ring,
                height = 52.dp,
                fontSize = 13,
                modifier = Modifier.width(78.dp)
            )
        }
        Spacer(Modifier.height(8.dp))
        PillButton(
            text = "انتخاب از پیامک‌های گوشی",
            onClick = {
                senderQuery = ""
                showSenderPicker = true
            },
            modifier = Modifier.fillMaxWidth(),
            background = JibColors.SurfaceHi,
            contentColor = JibColors.TextPrimary,
            borderColor = JibColors.Ring,
            height = 44.dp,
            fontSize = 13,
            bold = false
        )

        Spacer(Modifier.height(18.dp))

        // ---------- نمونه واریز / برداشت ----------
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(JibColors.Surface)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf("نمونه واریز", "نمونه برداشت").forEachIndexed { index, label ->
                val active = activeTab == index
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (active) JibColors.Accent else Color.Transparent)
                        .clickable { activeTab = index },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = if (active) Color.White else JibColors.TextSecondary,
                        fontSize = 13.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        JibTextField(
            value = state.sample,
            onValueChange = { state.updateSample(it) },
            placeholder = "متن نمونه‌ی پیامک را اینجا بچسبان…",
            singleLine = false,
            minLines = 3,
            maxLines = 6,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(8.dp))
        PillButton(
            text = "انتخاب نمونه از پیامک‌های گوشی",
            onClick = {
                sampleQuery = ""
                showSamplePicker = true
            },
            modifier = Modifier.fillMaxWidth(),
            background = JibColors.SurfaceHi,
            contentColor = JibColors.TextPrimary,
            borderColor = JibColors.Ring,
            height = 44.dp,
            fontSize = 13,
            bold = false
        )

        if (state.tokens.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = "روی هر عدد بزن تا نقشش را عوض کنی • ${SmsRegexGenerator.summary(state.tokens)}",
                color = JibColors.TextSecondary,
                fontSize = 11.sp
            )
            Spacer(Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                state.tokens.forEachIndexed { index, token ->
                    TokenChip(token = token, onRoleSelected = { role -> state.setRole(index, role) })
                }
            }
            if (state.tokens.none { it.role == TokenRole.AMOUNT }) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "برای اینکه تراکنش ثبت شود، یک عدد را «مبلغ» کن.",
                    color = JibColors.Warning,
                    fontSize = 11.sp
                )
            }
        }

        Spacer(Modifier.height(20.dp))

        if (message != null) {
            Text(message ?: "", color = JibColors.Expense, fontSize = 12.sp)
            Spacer(Modifier.height(6.dp))
        }

        PillButton(
            text = if (blockId > 0L) "ذخیره‌ی تغییرات" else "ذخیره‌ی بلوک",
            onClick = {
                if (saving) return@PillButton
                when {
                    name.isBlank() -> message = "نام بلوک را وارد کن."
                    senders.isEmpty() -> message = "حداقل یک شماره‌ی فرستنده اضافه کن."
                    depositState.sample.isBlank() && withdrawalState.sample.isBlank() ->
                        message = "یک نمونه پیامک واریز یا برداشت بچسبان."
                    else -> {
                        message = null
                        saving = true
                        if (depositState.regex.isBlank() && depositState.sample.isNotBlank()) depositState.regenerate()
                        if (withdrawalState.regex.isBlank() && withdrawalState.sample.isNotBlank()) withdrawalState.regenerate()
                        val entity = SmsBlockEntity(
                            id = if (blockId > 0L) blockId else 0L,
                            name = name.trim(),
                            enabled = enabled,
                            senders = senders,
                            unit = unit,
                            autoAskCategory = autoAsk,
                            depositSample = depositState.sample,
                            depositRegex = depositState.regex,
                            withdrawalSample = withdrawalState.sample,
                            withdrawalRegex = withdrawalState.regex,
                            createdAt = createdAt,
                            manualBalance = manualBalance,
                            manualBalanceUpdatedAt = manualBalanceUpdatedAt,
                            manualBalanceSetAt = manualBalanceSetAt,
                            bankLogo = bankLogoKey
                        )
                        vm.saveBlock(entity) {
                            saving = false
                            onBack()
                        }
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            height = 52.dp,
            fontSize = 15
        )

        if (blockId > 0L && existing != null) {
            Spacer(Modifier.height(16.dp))
            SectionTitle("پیامک‌های قبلی این بلوک")
            Spacer(Modifier.height(4.dp))
            Text(
                text = "همه‌ی پیامک‌های صندوق ورودی که از فرستنده‌های این بلوک هستند — بدون محدودیت زمانی — " +
                    "با تاریخ و ساعت واقعی خود پیامک خوانده و ثبت می‌شوند.",
                color = JibColors.TextSecondary,
                fontSize = 11.sp,
                lineHeight = 18.sp
            )
            Spacer(Modifier.height(8.dp))
            PillButton(
                text = if (importing) "در حال خواندن پیامک‌ها…" else "خواندن همه‌ی پیامک‌های قبلی",
                onClick = {
                    if (hasSmsPermissions(context)) {
                        startImport(existing)
                    } else {
                        importPermissionLauncher.launch(
                            arrayOf(Manifest.permission.RECEIVE_SMS, Manifest.permission.READ_SMS)
                        )
                    }
                },
                enabled = !importing,
                modifier = Modifier.fillMaxWidth(),
                background = JibColors.SurfaceHi,
                contentColor = JibColors.TextPrimary,
                borderColor = JibColors.Accent.copy(alpha = 0.55f),
                height = 46.dp,
                fontSize = 13
            )
            if (importing) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "در حال خواندن پیامک‌های «${existing.name}»… ${(importProgress * 100).toInt()}٪",
                    color = JibColors.Warning,
                    fontSize = 11.sp
                )
                Spacer(Modifier.height(6.dp))
                ProgressBar(fraction = importProgress, color = JibColors.Accent, height = 6.dp)
            }
            if (importMessage != null) {
                Spacer(Modifier.height(8.dp))
                JibCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = if (importWarning) JibColors.Warning.copy(alpha = 0.5f) else JibColors.Income.copy(alpha = 0.5f)
                ) {
                    Text(
                        text = importMessage ?: "",
                        color = JibColors.TextPrimary,
                        fontSize = 12.sp,
                        lineHeight = 20.sp
                    )
                }
            }
        }

        if (blockId > 0L && existing != null) {
            Spacer(Modifier.height(8.dp))
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                TextButton(onClick = { showDeleteConfirm = true }) {
                    Text("حذف این بلوک", color = JibColors.TextSecondary, fontSize = 12.sp)
                }
            }
        }

        Spacer(Modifier.height(28.dp))
    }

    // ---------- انتخاب فرستنده از پیامک‌ها (با جستجوی زنده در شماره و متن) ----------
    if (showSenderPicker) {
        val inboxSenders = remember { SmsInboxReader.uniqueSenders(context) }
        val filteredSenders = remember(inboxSenders, senderQuery) {
            SmsInboxSearch.filterSenders(inboxSenders, senderQuery)
        }
        Dialog(onDismissRequest = { showSenderPicker = false }) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = JibColors.SurfaceHi,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        "فرستنده‌های پیامک‌های اخیر",
                        color = JibColors.TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "روی شماره بزن تا به بلوک اضافه یا حذف شود.",
                        color = JibColors.TextSecondary,
                        fontSize = 11.sp
                    )
                    Spacer(Modifier.height(10.dp))
                    JibTextField(
                        value = senderQuery,
                        onValueChange = { senderQuery = it },
                        placeholder = "جستجو در شماره فرستنده یا متن پیامک…",
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    if (inboxSenders.isEmpty()) {
                        Text(
                            "پیامکی پیدا نشد یا اجازه‌ی خواندن پیامک داده نشده است.",
                            color = JibColors.Warning,
                            fontSize = 12.sp
                        )
                    } else if (filteredSenders.isEmpty()) {
                        Text(
                            "فرستنده‌ای با «${senderQuery.trim()}» پیدا نشد.",
                            color = JibColors.Warning,
                            fontSize = 12.sp
                        )
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 340.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            filteredSenders.forEach { info ->
                                val selected = senders.any { it == info.address }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (selected) JibColors.Hero else JibColors.Surface)
                                        .border(
                                            1.dp,
                                            if (selected) JibColors.HeroBorder else JibColors.Ring,
                                            RoundedCornerShape(12.dp)
                                        )
                                        .clickable {
                                            if (selected) senders = senders - info.address else addSender(info.address)
                                        }
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            Persian.toFa(info.address),
                                            color = if (selected) JibColors.HeroText else JibColors.TextPrimary,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            info.lastBody.replace("\n", " ").take(60),
                                            color = if (selected) JibColors.HeroTextDim else JibColors.TextSecondary,
                                            fontSize = 10.sp,
                                            maxLines = 1
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        if (selected) "✓" else "+",
                                        color = if (selected) JibColors.Income else JibColors.AccentSoft,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    PillButton(
                        text = "بستن",
                        onClick = { showSenderPicker = false },
                        modifier = Modifier.fillMaxWidth(),
                        background = JibColors.Surface,
                        contentColor = JibColors.TextPrimary,
                        borderColor = JibColors.Ring,
                        height = 44.dp,
                        fontSize = 13,
                        bold = false
                    )
                }
            }
        }
    }

    // ---------- انتخاب نمونه پیامک از صندوق ورودی گوشی (با جستجوی زنده) ----------
    if (showSamplePicker) {
        val inboxMessages = remember { SmsInboxReader.readRecent(context, limit = 300, maxAgeDays = 365) }
        val filteredMessages = remember(inboxMessages, sampleQuery) {
            SmsInboxSearch.filterMessages(inboxMessages, sampleQuery)
        }
        Dialog(onDismissRequest = { showSamplePicker = false }) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = JibColors.SurfaceHi,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        "انتخاب نمونه از پیامک‌های گوشی",
                        color = JibColors.TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "روی هر پیامک بزن تا متنش در نمونه‌ی ${if (activeTab == 0) "واریز" else "برداشت"} قرار بگیرد.",
                        color = JibColors.TextSecondary,
                        fontSize = 11.sp
                    )
                    Spacer(Modifier.height(10.dp))
                    JibTextField(
                        value = sampleQuery,
                        onValueChange = { sampleQuery = it },
                        placeholder = "جستجو در فرستنده یا متن پیامک…",
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    if (inboxMessages.isEmpty()) {
                        Text(
                            "پیامکی پیدا نشد یا اجازه‌ی خواندن پیامک داده نشده است.",
                            color = JibColors.Warning,
                            fontSize = 12.sp
                        )
                    } else if (filteredMessages.isEmpty()) {
                        Text(
                            "پیامکی با «${sampleQuery.trim()}» پیدا نشد.",
                            color = JibColors.Warning,
                            fontSize = 12.sp
                        )
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 340.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            filteredMessages.forEach { info ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(JibColors.Surface)
                                        .border(1.dp, JibColors.Ring, RoundedCornerShape(12.dp))
                                        .clickable {
                                            state.updateSample(info.body)
                                            if (senders.isEmpty() && info.address.isNotBlank()) addSender(info.address)
                                            showSamplePicker = false
                                        }
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                Persian.toFa(info.address),
                                                color = JibColors.TextPrimary,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                JalaliDate.fromMillis(info.dateMillis).formatLong(),
                                                color = JibColors.TextSecondary,
                                                fontSize = 10.sp
                                            )
                                        }
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            info.body.replace("\n", " "),
                                            color = JibColors.TextSecondary,
                                            fontSize = 10.sp,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    PillButton(
                        text = "بستن",
                        onClick = { showSamplePicker = false },
                        modifier = Modifier.fillMaxWidth(),
                        background = JibColors.Surface,
                        contentColor = JibColors.TextPrimary,
                        borderColor = JibColors.Ring,
                        height = 44.dp,
                        fontSize = 13,
                        bold = false
                    )
                }
            }
        }
    }

    if (showLogoPicker) {
        BankLogoPickerDialog(
            selectedKey = bankLogoKey,
            autoLogo = resolvedBlockLogo,
            onSelect = { key ->
                bankLogoKey = key
                showLogoPicker = false
            },
            onDismiss = { showLogoPicker = false }
        )
    }

    if (showDeleteConfirm && existing != null) {
        ConfirmDialog(
            title = "حذف بلوک",
            text = "بلوک «${existing.name}» حذف شود؟ تراکنش‌های قبلی باقی می‌مانند.",
            confirmText = "حذف",
            confirmColor = JibColors.Expense,
            onConfirm = {
                showDeleteConfirm = false
                vm.deleteBlock(existing)
                onBack()
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }

    if (showBalanceDialog) {
        ManualBalanceDialog(
            blockTitle = balanceLookupName,
            blockUnitLabel = CurrencyUnit.fromName(unit).label,
            balance = balanceState,
            onDismiss = { showBalanceDialog = false },
            onSaveManual = { value ->
                val now = System.currentTimeMillis()
                manualBalance = value
                manualBalanceUpdatedAt = now
                manualBalanceSetAt = now
                if (blockId > 0L && existing != null) vm.setManualBalance(existing, value)
                showBalanceDialog = false
            },
            onClearManual = {
                manualBalance = null
                manualBalanceUpdatedAt = null
                manualBalanceSetAt = null
                if (blockId > 0L && existing != null) vm.clearManualBalance(existing)
                showBalanceDialog = false
            }
        )
    }
}

@Composable
private fun TokenChip(token: SmsToken, onRoleSelected: (TokenRole) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val accent = when (token.role) {
        TokenRole.AMOUNT -> JibColors.Income
        TokenRole.BALANCE -> JibColors.Warning
        TokenRole.DATE -> JibColors.AccentSoft
        TokenRole.TIME -> JibColors.AccentSoft
        TokenRole.IGNORE -> JibColors.Ring
    }
    val background = when (token.role) {
        TokenRole.AMOUNT -> JibColors.Income.copy(alpha = 0.20f)
        TokenRole.BALANCE -> JibColors.Warning.copy(alpha = 0.20f)
        TokenRole.DATE -> JibColors.Accent.copy(alpha = 0.35f)
        TokenRole.TIME -> JibColors.Accent.copy(alpha = 0.20f)
        TokenRole.IGNORE -> JibColors.SurfaceHi
    }
    Box {
        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(background)
                .border(1.dp, accent, RoundedCornerShape(12.dp))
                .clickable { expanded = true }
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = Persian.toFa(token.text),
                color = if (token.role == TokenRole.IGNORE) JibColors.TextSecondary else JibColors.TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = token.role.label,
                color = if (token.role == TokenRole.IGNORE) JibColors.TextSecondary else accent,
                fontSize = 10.sp
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = JibColors.SurfaceHi
        ) {
            TokenRole.entries.forEach { role ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = role.label,
                            color = if (role == token.role) JibColors.AccentSoft else JibColors.TextPrimary,
                            fontWeight = if (role == token.role) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    onClick = {
                        expanded = false
                        onRoleSelected(role)
                    }
                )
            }
        }
    }
}

@Composable
private fun ResultLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = JibColors.TextSecondary, fontSize = 12.sp)
        Spacer(Modifier.width(8.dp))
        Text(
            value,
            color = JibColors.TextPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
    }
}
