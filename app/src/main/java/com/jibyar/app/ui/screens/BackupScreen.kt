package com.jibyar.app.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.jibyar.app.core.JalaliDate
import com.jibyar.app.core.Persian
import com.jibyar.app.data.BackupData
import com.jibyar.app.ui.MainViewModel
import com.jibyar.app.ui.components.ConfirmDialog
import com.jibyar.app.ui.components.JibCard
import com.jibyar.app.ui.components.JibHeader
import com.jibyar.app.ui.components.PillButton
import com.jibyar.app.ui.components.SectionTitle
import com.jibyar.app.ui.theme.JibColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun BackupScreen(vm: MainViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val transactions by vm.transactions.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val blocks by vm.blocks.collectAsStateWithLifecycle()
    val installments by vm.installments.collectAsStateWithLifecycle()
    val goals by vm.goals.collectAsStateWithLifecycle()
    val debts by vm.debts.collectAsStateWithLifecycle()

    var status by remember { mutableStateOf<String?>(null) }
    var pendingImport by remember { mutableStateOf<BackupData?>(null) }
    var busy by remember { mutableStateOf(false) }

    val gson: Gson = remember { GsonBuilder().setPrettyPrinting().create() }

    val createDocumentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                busy = true
                try {
                    val json = gson.toJson(vm.buildBackup())
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        }
                    }
                    status = "فایل پشتیبان ذخیره شد ✓"
                } catch (e: Exception) {
                    status = "ذخیره‌ی فایل ناموفق بود: ${e.message}"
                } finally {
                    busy = false
                }
            }
        }
    }

    val openDocumentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                busy = true
                try {
                    val json = withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
                    }
                    val data = try {
                        gson.fromJson(json, BackupData::class.java)
                    } catch (e: Exception) {
                        null
                    }
                    if (data == null) {
                        status = "فایل پشتیبان خوانده نشد."
                    } else {
                        pendingImport = data
                    }
                } catch (e: Exception) {
                    status = "خواندن فایل ناموفق بود: ${e.message}"
                } finally {
                    busy = false
                }
            }
        }
    }

    fun shareBackup() {
        scope.launch {
            busy = true
            try {
                val json = gson.toJson(vm.buildBackup())
                val file = withContext(Dispatchers.IO) {
                    val dir = File(context.cacheDir, "shared").apply { mkdirs() }
                    val target = File(dir, "jibyar-backup-${JalaliDate.today().iso()}.json")
                    target.writeText(json, Charsets.UTF_8)
                    target
                }
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/json"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(sendIntent, "اشتراک‌گذاری فایل پشتیبان"))
                status = "فایل پشتیبان آماده‌ی اشتراک‌گذاری شد."
            } catch (e: Exception) {
                status = "ساخت فایل اشتراک ناموفق بود: ${e.message}"
            } finally {
                busy = false
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        JibHeader(title = "پشتیبان", showBack = true, onBack = onBack)

        Spacer(Modifier.height(8.dp))

        Text(
            text = "همه‌ی داده‌های جیب‌یار (تراکنش‌ها، دسته‌ها، بلوک‌های پیامک، سررسیدها، بودجه‌ها، هدف‌ها، دنگ‌ها و میان‌برها) " +
                "در یک فایل JSON ذخیره می‌شود. فایل فقط روی گوشی خودت ساخته می‌شود و جایی فرستاده نمی‌شود.",
            color = JibColors.TextSecondary,
            fontSize = 12.sp,
            lineHeight = 20.sp
        )

        Spacer(Modifier.height(14.dp))

        // ---------- خلاصه‌ی داده‌ها ----------
        SectionTitle("داده‌های فعلی")
        Spacer(Modifier.height(8.dp))
        JibCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp)) {
                BackupStatRow("تراکنش‌ها", transactions.size)
                BackupStatRow("دسته‌ها", categories.size)
                BackupStatRow("بلوک‌های پیامک", blocks.size)
                BackupStatRow("سررسیدها", installments.size)
                BackupStatRow("هدف‌های پس‌انداز", goals.size)
                BackupStatRow("دنگ و قرض", debts.size)
            }
        }

        Spacer(Modifier.height(16.dp))

        SectionTitle("خروجی گرفتن")
        Spacer(Modifier.height(8.dp))
        PillButton(
            text = if (busy) "لطفاً صبر کن…" else "ذخیره‌ی فایل پشتیبان (JSON)",
            onClick = {
                if (!busy) {
                    createDocumentLauncher.launch("jibyar-backup-${JalaliDate.today().iso()}.json")
                }
            },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth(),
            height = 48.dp,
            fontSize = 14
        )
        Spacer(Modifier.height(8.dp))
        PillButton(
            text = "اشتراک‌گذاری فایل پشتیبان",
            onClick = { if (!busy) shareBackup() },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth(),
            background = JibColors.SurfaceHi,
            contentColor = JibColors.TextPrimary,
            borderColor = JibColors.Ring,
            height = 46.dp,
            fontSize = 13,
            bold = false
        )

        Spacer(Modifier.height(18.dp))

        SectionTitle("بازیابی")
        Spacer(Modifier.height(8.dp))
        PillButton(
            text = "انتخاب فایل پشتیبان برای بازیابی",
            onClick = { if (!busy) openDocumentLauncher.launch(arrayOf("*/*")) },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth(),
            background = JibColors.SurfaceHi,
            contentColor = JibColors.TextPrimary,
            borderColor = JibColors.Ring,
            height = 46.dp,
            fontSize = 13,
            bold = false
        )
        Spacer(Modifier.height(6.dp))
        Text(
            "هشدار: بازیابی، داده‌های فعلی برنامه را با محتوای فایل جایگزین می‌کند.",
            color = JibColors.Saving,
            fontSize = 11.sp
        )

        if (status != null) {
            Spacer(Modifier.height(14.dp))
            JibCard(modifier = Modifier.fillMaxWidth(), borderColor = JibColors.Ring) {
                Text(status ?: "", color = JibColors.TextPrimary, fontSize = 12.sp)
            }
        }

        Spacer(Modifier.height(28.dp))
    }

    val importData = pendingImport
    if (importData != null) {
        ConfirmDialog(
            title = "بازیابی پشتیبان",
            text = "همه‌ی داده‌های فعلی پاک و جایگزین می‌شوند:\n" +
                "${Persian.toFa(importData.transactions.size.toString())} تراکنش، " +
                "${Persian.toFa(importData.categories.size.toString())} دسته، " +
                "${Persian.toFa(importData.blocks.size.toString())} بلوک پیامک، " +
                "${Persian.toFa(importData.installments.size.toString())} سررسید، " +
                "${Persian.toFa(importData.goals.size.toString())} هدف، " +
                "${Persian.toFa(importData.debts.size.toString())} دنگ/قرض، " +
                "${Persian.toFa(importData.shortcuts.size.toString())} میان‌بر.",
            confirmText = "بازیابی",
            onConfirm = {
                pendingImport = null
                scope.launch {
                    busy = true
                    try {
                        vm.restoreBackup(importData)
                        status = "بازیابی انجام شد ✓"
                    } catch (e: Exception) {
                        status = "بازیابی ناموفق بود: ${e.message}"
                    } finally {
                        busy = false
                    }
                }
            },
            onDismiss = { pendingImport = null }
        )
    }
}

@Composable
private fun BackupStatRow(label: String, count: Int) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = JibColors.TextSecondary, fontSize = 12.sp)
        Spacer(Modifier.weight(1f))
        Text(
            Persian.toFa(count.toString()),
            color = JibColors.TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
