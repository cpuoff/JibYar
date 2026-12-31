package com.jibyar.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import com.jibyar.app.ui.components.JibText as Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jibyar.app.core.Persian
import com.jibyar.app.data.Prefs
import com.jibyar.app.ui.components.JibCard
import com.jibyar.app.ui.components.JibHeader
import com.jibyar.app.ui.components.JibTextField
import com.jibyar.app.ui.components.PillButton
import com.jibyar.app.ui.components.PocketBadge
import com.jibyar.app.ui.icons.PhosphorIcon
import com.jibyar.app.ui.theme.JibColors

@Composable
fun LockScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { Prefs(context) }

    var enabled by remember { mutableStateOf(prefs.isPinEnabled()) }
    var message by remember { mutableStateOf<String?>(null) }
    var showSetDialog by remember { mutableStateOf(false) }
    var showChangeVerify by remember { mutableStateOf(false) }
    var showChangeSet by remember { mutableStateOf(false) }
    var showDisableVerify by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        JibHeader(title = "قفل", showBack = true, onBack = onBack)

        Spacer(Modifier.height(10.dp))

        JibCard(modifier = Modifier.fillMaxWidth()) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PhosphorIcon(
                        icon = if (enabled) "lock" else "lock_open",
                        size = 18.dp,
                        tint = if (enabled) JibColors.Income else JibColors.TextSecondary
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (enabled) "قفل 4 رقمی فعال است" else "قفل غیرفعال است",
                        color = JibColors.TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "با فعال‌کردن قفل، هر بار که برنامه را باز کنی باید رمز 4 رقمی را وارد کنی. " +
                        "رمز فقط به‌صورت هش‌شده روی همین گوشی ذخیره می‌شود و قابل بازیابی نیست؛ " +
                        "اگر فراموشش کردی، پاک‌کردن داده‌های برنامه آن را برمی‌دارد (داده‌ها هم پاک می‌شوند، پس اول پشتیبان بگیر).",
                    color = JibColors.TextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 20.sp
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        if (!enabled) {
            PillButton(
                text = "تعیین رمز 4 رقمی",
                onClick = { showSetDialog = true },
                modifier = Modifier.fillMaxWidth(),
                height = 48.dp,
                fontSize = 14
            )
        } else {
            PillButton(
                text = "تغییر رمز",
                onClick = { showChangeVerify = true },
                modifier = Modifier.fillMaxWidth(),
                height = 48.dp,
                fontSize = 14
            )
            Spacer(Modifier.height(8.dp))
            PillButton(
                text = "غیرفعال کردن قفل",
                onClick = { showDisableVerify = true },
                modifier = Modifier.fillMaxWidth(),
                background = JibColors.SurfaceHi,
                contentColor = JibColors.TextPrimary,
                borderColor = JibColors.Ring,
                height = 46.dp,
                fontSize = 13,
                bold = false
            )
        }

        if (message != null) {
            Spacer(Modifier.height(14.dp))
            Text(message ?: "", color = JibColors.Income, fontSize = 13.sp)
        }

        Spacer(Modifier.height(28.dp))
    }

    if (showSetDialog) {
        PinSetDialog(
            title = "تعیین رمز 4 رقمی",
            onDismiss = { showSetDialog = false },
            onSave = { pin ->
                prefs.setPin(pin)
                enabled = true
                message = "قفل فعال شد ✓"
                showSetDialog = false
            }
        )
    }

    if (showChangeVerify) {
        PinVerifyDialog(
            title = "رمز فعلی را وارد کن",
            prefs = prefs,
            onDismiss = { showChangeVerify = false },
            onVerified = {
                showChangeVerify = false
                showChangeSet = true
            }
        )
    }

    if (showChangeSet) {
        PinSetDialog(
            title = "رمز جدید 4 رقمی",
            onDismiss = { showChangeSet = false },
            onSave = { pin ->
                prefs.setPin(pin)
                message = "رمز تغییر کرد ✓"
                showChangeSet = false
            }
        )
    }

    if (showDisableVerify) {
        PinVerifyDialog(
            title = "برای غیرفعال‌کردن، رمز فعلی را وارد کن",
            prefs = prefs,
            onDismiss = { showDisableVerify = false },
            onVerified = {
                prefs.disablePin()
                enabled = false
                message = "قفل غیرفعال شد."
                showDisableVerify = false
            }
        )
    }
}

@Composable
private fun PinSetDialog(title: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var pin by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = JibColors.SurfaceHi,
        title = { Text(title, color = JibColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp) },
        text = {
            Column {
                JibTextField(
                    value = pin,
                    onValueChange = { input -> pin = Persian.toEn(input).filter { it.isDigit() }.take(4) },
                    placeholder = "رمز 4 رقمی",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    textStyle = androidx.compose.ui.text.TextStyle(color = JibColors.TextPrimary, fontSize = 18.sp, letterSpacing = 8.sp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                JibTextField(
                    value = confirm,
                    onValueChange = { input -> confirm = Persian.toEn(input).filter { it.isDigit() }.take(4) },
                    placeholder = "تکرار رمز",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    textStyle = androidx.compose.ui.text.TextStyle(color = JibColors.TextPrimary, fontSize = 18.sp, letterSpacing = 8.sp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(error ?: "", color = JibColors.Expense, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                when {
                    pin.length != 4 -> error = "رمز باید 4 رقم باشد."
                    pin != confirm -> error = "دو رمز یکسان نیستند."
                    else -> onSave(pin)
                }
            }) { Text("ذخیره", color = JibColors.AccentSoft, fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف", color = JibColors.TextSecondary) }
        }
    )
}

@Composable
private fun PinVerifyDialog(
    title: String,
    prefs: Prefs,
    onDismiss: () -> Unit,
    onVerified: () -> Unit
) {
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = JibColors.SurfaceHi,
        title = { Text(title, color = JibColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp) },
        text = {
            Column {
                JibTextField(
                    value = pin,
                    onValueChange = { input -> pin = Persian.toEn(input).filter { it.isDigit() }.take(4) },
                    placeholder = "رمز فعلی",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    textStyle = androidx.compose.ui.text.TextStyle(color = JibColors.TextPrimary, fontSize = 18.sp, letterSpacing = 8.sp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(error ?: "", color = JibColors.Expense, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (prefs.verifyPin(pin)) onVerified() else {
                    error = "رمز نادرست است."
                    pin = ""
                }
            }) { Text("تأیید", color = JibColors.AccentSoft, fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف", color = JibColors.TextSecondary) }
        }
    )
}

/** صفحه‌ی قفل تمام‌صفحه با صفحه‌کلید عددی — وقتی قفل فعال است و برنامه تازه باز شده نمایش داده می‌شود */
@Composable
fun LockGate(prefs: Prefs, onUnlock: () -> Unit) {
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }

    LaunchedEffect(pin) {
        if (pin.length == 4) {
            if (prefs.verifyPin(pin)) {
                onUnlock()
            } else {
                error = true
                pin = ""
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(JibColors.Background)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        PocketBadge(size = 64.dp)
        Spacer(Modifier.height(12.dp))
        Text("JibYar", color = JibColors.TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text("رمز 4 رقمی را وارد کن", color = JibColors.TextSecondary, fontSize = 13.sp)

        Spacer(Modifier.height(22.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            for (i in 0 until 4) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(if (i < pin.length) JibColors.Accent else JibColors.SurfaceHi)
                        .border(1.dp, JibColors.Ring, CircleShape)
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Text(
            text = if (error) "رمز نادرست است؛ دوباره تلاش کن" else " ",
            color = JibColors.Expense,
            fontSize = 12.sp,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(16.dp))

        val keys = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf("پاک", "0", "⌫")
        )
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            keys.forEach { rowKeys ->
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    rowKeys.forEach { key ->
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .background(JibColors.Surface)
                                .border(1.dp, JibColors.Ring, CircleShape)
                                .clickable {
                                    error = false
                                    when (key) {
                                        "پاک" -> pin = ""
                                        "⌫" -> if (pin.isNotEmpty()) pin = pin.dropLast(1)
                                        else -> if (pin.length < 4) pin += key
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (key.length == 1) Persian.toFa(key) else key,
                                color = if (key == "⌫" || key == "پاک") JibColors.TextSecondary else JibColors.TextPrimary,
                                fontSize = if (key.length == 1) 24.sp else 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
