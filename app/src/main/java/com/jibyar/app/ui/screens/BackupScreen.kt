package com.jibyar.app.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.jibyar.app.ui.components.JibText as Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.jibyar.app.core.CsvExporter
import com.jibyar.app.core.JalaliDate
import com.jibyar.app.core.Persian
import com.jibyar.app.data.BackupData
import com.jibyar.app.ui.MainViewModel
import com.jibyar.app.ui.components.ConfirmDialog
import com.jibyar.app.ui.components.JibCard
import com.jibyar.app.ui.components.JibChip
import com.jibyar.app.ui.components.JibHeader
import com.jibyar.app.ui.components.PillButton
import com.jibyar.app.ui.components.SectionTitle
import com.jibyar.app.ui.theme.JibColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BackupScreen(vm: MainViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val transactions by vm.transactions.collectAsStateWithLifecycle()
    val allTransactions by vm.allTransactions.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val blocks by vm.blocks.collectAsStateWithLifecycle()
    val installments by vm.installments.collectAsStateWithLifecycle()
    val debts by vm.debts.collectAsStateWithLifecycle()
    val budgetPlans by vm.budgetPlans.collectAsStateWithLifecycle()
    val checks by vm.checks.collectAsStateWithLifecycle()
    val financialNotes by vm.financialNotes.collectAsStateWithLifecycle()

    var status by remember { mutableStateOf<String?>(null) }
    var pendingImport by remember { mutableStateOf<BackupData?>(null) }
    var busy by remember { mutableStateOf(false) }
    var csvPeriod by remember { mutableStateOf(0) }

    val gson: Gson = remember { GsonBuilder().setPrettyPrinting().create() }

    val csvOptions = listOf("ماه جاری", "سال جاری", "همه‌ی فعال‌ها", "شامل حذف‌شده‌ها")

    fun buildCsv(): Pair<String, String> {
        val today = JalaliDate.today()
        val all = allTransactions
        val monthPrefix = today.monthKey()
        val yearPrefix = today.year.toString().padStart(4, '0') + "-"
        val result: Triple<List<com.jibyar.app.data.TransactionEntity>, Boolean, String> = when (csvPeriod) {
            0 -> Triple(all.filter { it.deletedAt == null && it.dateJalali.startsWith(monthPrefix) }, false, "mah-$monthPrefix")
            1 -> Triple(all.filter { it.deletedAt == null && it.dateJalali.startsWith(yearPrefix) }, false, "sal-${today.year}")
            2 -> Triple(all.filter { it.deletedAt == null }, false, "hame")
            else -> Triple(all, true, "ba-hazfshode")
        }
        val csvText = CsvExporter.export(result.first, categories, result.second)
        return csvText to "jibyar-${result.third}.csv"
    }

    val createCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                busy = true
                try {
                    val (csvText, _) = buildCsv()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(csvText.toByteArray(Charsets.UTF_8))
                        }
                    }
                    status = "فایل اکسل (CSV) ذخیره شد ✓"
                } catch (e: Exception) {
                    status = "ذخیره‌ی فایل CSV ناموفق بود: ${e.message}"
                } finally {
                    busy = false
                }
            }
        }
    }

    fun shareCsv() {
        scope.launch {
            busy = true
            try {
                val (csvText, fileName) = buildCsv()
                val file = withContext(Dispatchers.IO) {
                    val dir = File(context.cacheDir, "shared").apply { mkdirs() }
                    val target = File(dir, fileName)
                    target.writeBytes(csvText.toByteArray(Charsets.UTF_8))
                    target
                }
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/csv"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, fileName)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(sendIntent, "اشتراک‌گذاری خروجی اکسل"))
                status = "فایل CSV آماده‌ی اشتراک‌گذاری شد."
            } catch (e: Exception) {
                status = "ساخت فایل CSV ناموفق بود: ${e.message}"
            } finally {
                busy = false
            }
        }
    }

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
            text = "همه‌ی داده‌های JibYar (تراکنش‌ها، دسته‌ها، بلوک‌های پیامک، سررسیدها، بودجه‌ها، دنگ‌ها و میان‌برها) " +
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
                BackupStatRow("دنگ و قرض", debts.size)
                BackupStatRow("بودجه‌ها", budgetPlans.size)
                BackupStatRow("چک‌ها", checks.size)
                BackupStatRow("یادداشت‌های مالی", financialNotes.size)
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

        // ---------- خروجی اکسل / CSV (نسخه‌ی 1.4.0) ----------
        SectionTitle("خروجی اکسل (CSV)")
        Spacer(Modifier.height(8.dp))
        Text(
            text = "فایل CSV با UTF-8 BOM ساخته می‌شود تا Excel و Google Sheets متن فارسی را درست باز کنند. " +
                "ستون‌ها: تاریخ شمسی، ساعت، نوع، مبلغ، مانده حساب، دسته، زیردسته، بلوک/سرشماره، یادداشت، وضعیت.",
            color = JibColors.TextSecondary,
            fontSize = 11.sp,
            lineHeight = 18.sp
        )
        Spacer(Modifier.height(8.dp))
        FlowRow(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp)) {
            csvOptions.forEachIndexed { index, label ->
                JibChip(
                    text = label,
                    selected = csvPeriod == index,
                    onClick = { csvPeriod = index }
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        PillButton(
            text = if (busy) "لطفاً صبر کن…" else "ذخیره‌ی فایل اکسل (CSV)",
            onClick = {
                if (!busy) {
                    val (_, fileName) = buildCsv()
                    createCsvLauncher.launch(fileName)
                }
            },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth(),
            background = JibColors.Income,
            contentColor = Color(0xFF12251B),
            height = 46.dp,
            fontSize = 13
        )
        Spacer(Modifier.height(8.dp))
        PillButton(
            text = "اشتراک‌گذاری خروجی اکسل",
            onClick = { if (!busy) shareCsv() },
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
            color = JibColors.Warning,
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
