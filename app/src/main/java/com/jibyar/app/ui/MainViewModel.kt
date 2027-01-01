package com.jibyar.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.jibyar.app.core.BudgetCalculator
import com.jibyar.app.core.DebtAndCheckLogic
import com.jibyar.app.core.MarketCatalog
import com.jibyar.app.core.MarketRateClient
import com.jibyar.app.core.MarketRateParser
import com.jibyar.app.core.JalaliCalendar
import com.jibyar.app.core.JalaliDate
import com.jibyar.app.data.AppDatabase
import com.jibyar.app.data.AssetEntity
import com.jibyar.app.data.BackupData
import com.jibyar.app.data.BudgetEntity
import com.jibyar.app.data.CachedRateEntity
import com.jibyar.app.data.CategoryEntity
import com.jibyar.app.data.CategoryRuleEntity
import com.jibyar.app.data.CheckEntity
import com.jibyar.app.data.CheckStatus
import com.jibyar.app.data.DebtDirection
import com.jibyar.app.data.DebtEntity
import com.jibyar.app.data.DebtStatus
import com.jibyar.app.data.FinancialNoteEntity
import com.jibyar.app.data.InstallmentEntity
import com.jibyar.app.data.InstallmentKind
import com.jibyar.app.data.SavingsGoalEntity
import com.jibyar.app.data.ShortcutEntity
import com.jibyar.app.data.SmsBlockEntity
import com.jibyar.app.data.TransactionEntity
import com.jibyar.app.data.TxType
import com.jibyar.app.data.ReceiptStore
import com.jibyar.app.sms.SmsInboxReader
import com.jibyar.app.sms.SmsMatcher
import com.jibyar.app.sms.SmsProcessor
import com.jibyar.app.sms.SmsScanResult
import com.jibyar.app.work.BudgetNotifier
import com.jibyar.app.work.ReminderScheduler
import com.jibyar.app.widgets.WidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application
    private val db = AppDatabase.getInstance(application)
    private val dao = db.dao()

    /** تراکنش‌های فعال (حذف‌نشده)؛ مبنای خانه، گزارش، نمودار، بودجه و جمع‌ها. */
    val transactions: StateFlow<List<TransactionEntity>> =
        dao.observeActiveTransactions().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** همه‌ی تراکنش‌ها (شامل حذف‌شده‌های نرم)؛ صفحه‌ی «پیامک‌های شناسایی‌شده»، جستجو و پشتیبان. */
    val allTransactions: StateFlow<List<TransactionEntity>> =
        dao.observeAllTransactions().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val categories: StateFlow<List<CategoryEntity>> =
        dao.observeCategories().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val blocks: StateFlow<List<SmsBlockEntity>> =
        dao.observeBlocks().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val installments: StateFlow<List<InstallmentEntity>> =
        dao.observeInstallments().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val budgetPlans: StateFlow<List<BudgetEntity>> =
        dao.observeBudgetPlans().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val debts: StateFlow<List<DebtEntity>> =
        dao.observeDebts().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val checks: StateFlow<List<CheckEntity>> =
        dao.observeChecks().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val financialNotes: StateFlow<List<FinancialNoteEntity>> =
        dao.observeFinancialNotes().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val categoryRules: StateFlow<List<CategoryRuleEntity>> =
        dao.observeCategoryRules().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val shortcuts: StateFlow<List<ShortcutEntity>> =
        dao.observeShortcuts().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** دارایی‌های کاربر (نسخه‌ی 1.6.0) */
    val assets: StateFlow<List<AssetEntity>> =
        dao.observeAssets().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** آخرین نرخ‌های کش‌شده‌ی بازار (لحظه‌ای یا دستی) */
    val cachedRates: StateFlow<List<CachedRateEntity>> =
        dao.observeCachedRates().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val rateClient = MarketRateClient()

    // ------------------------------------------------------------ تراکنش‌ها

    fun saveTransaction(tx: TransactionEntity, onDone: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val id = if (tx.id == 0L) {
                dao.insertTransaction(tx)
            } else {
                dao.updateTransaction(tx)
                tx.id
            }
            BudgetNotifier.check(app)
            WidgetUpdater.refreshAll(app)
            withContext(Dispatchers.Main) { onDone(id) }
        }
    }

    fun updateTransaction(tx: TransactionEntity) {
        viewModelScope.launch {
            dao.updateTransaction(tx)
            BudgetNotifier.check(app)
            WidgetUpdater.refreshAll(app)
        }
    }

    fun deleteTransaction(tx: TransactionEntity) {
        viewModelScope.launch {
            // پاک‌کردن عکس رسید یتیم‌شده (در صورت وجود)
            tx.receiptPath?.let { ReceiptStore.delete(app, it) }
            dao.deleteTransaction(tx)
            WidgetUpdater.refreshAll(app)
        }
    }

    /** حذف نرم: تراکنش به بخش «حذف‌شده» می‌رود و می‌تواند بازگردانی شود. */
    fun softDeleteTransaction(tx: TransactionEntity, at: Long = System.currentTimeMillis()) {
        viewModelScope.launch {
            dao.setTransactionDeletedAt(tx.id, at)
            WidgetUpdater.refreshAll(app)
        }
    }

    /** بازگردانی تراکنش حذف‌شده (deletedAt = null). */
    fun restoreTransaction(tx: TransactionEntity) {
        viewModelScope.launch {
            dao.setTransactionDeletedAt(tx.id, null)
            WidgetUpdater.refreshAll(app)
        }
    }

    fun categorizeTransaction(tx: TransactionEntity, categoryId: Long) {
        viewModelScope.launch {
            dao.updateTransaction(tx.copy(categoryId = categoryId, needsCategorization = false))
            BudgetNotifier.check(app)
            WidgetUpdater.refreshAll(app)
        }
    }

    // ------------------------------------------------------------ دسته‌ها و زیردسته‌ها

    fun addCategory(
        name: String,
        icon: String,
        parentId: Long? = null,
        color: String? = null,
        onDone: (Long) -> Unit = {}
    ) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            val all = dao.getAllCategoriesOnce()
            val nextOrder = (all.maxOfOrNull { it.sortOrder } ?: -1) + 1
            val validParent = parentId?.takeIf { pid -> all.any { it.id == pid } }
            val id = dao.insertCategory(
                CategoryEntity(
                    name = clean,
                    icon = icon.ifBlank { "sparkle" },
                    sortOrder = nextOrder,
                    parentId = validParent,
                    color = color?.trim()?.takeIf { it.isNotEmpty() }
                )
            )
            withContext(Dispatchers.Main) { onDone(id) }
        }
    }

    /** تغییر والد یک دسته (زیردسته‌بندی)؛ از چرخه‌ی والدشدن خودش/فرزندانش جلوگیری می‌شود */
    fun setCategoryParent(category: CategoryEntity, parentId: Long?) {
        viewModelScope.launch {
            val all = dao.getAllCategoriesOnce()
            val descendants = mutableSetOf(category.id)
            var changed = true
            while (changed) {
                changed = false
                all.forEach { c ->
                    if (c.parentId != null && c.parentId in descendants && descendants.add(c.id)) changed = true
                }
            }
            val newParent = parentId?.takeIf { it !in descendants && all.any { c -> c.id == it } }
            dao.setCategoryParent(category.id, newParent)
        }
    }

    /** حذف دسته: تراکنش‌های آن بدون دسته می‌شوند، زیردسته‌ها اصلی می‌شوند و بودجه/قوانین مرتبط اصلاح می‌شوند */
    fun deleteCategory(category: CategoryEntity) {
        viewModelScope.launch {
            db.withTransaction {
                dao.unlinkSubcategories(category.id)
                dao.clearCategoryFromTransactions(category.id)
                dao.deleteBudgetsForCategory(category.id)
                dao.deleteRulesForCategory(category.id)
                val plans = dao.getAllBudgetPlansOnce()
                for (plan in plans) {
                    val ids = BudgetCalculator.parseCategoryIds(plan.categoryIdsCsv)
                    if (category.id in ids) {
                        val remaining = ids - category.id
                        if (remaining.isEmpty()) {
                            // اگر تنها دسته‌ی بودجه حذف شد، بودجه غیرفعال می‌شود تا ناگهان «همه‌ی هزینه‌ها» نشود
                            dao.updateBudgetPlan(plan.copy(categoryIdsCsv = "", enabled = false))
                        } else {
                            dao.updateBudgetPlan(plan.copy(categoryIdsCsv = remaining.joinToString(",")))
                        }
                    }
                }
                dao.deleteCategory(category)
            }
            normalizeCategoryOrder()
        }
    }

    /** جابه‌جایی دسته در فهرست (delta = -1 بالا، +1 پایین) و ذخیره‌ی فوری sortOrder در دیتابیس */
    fun moveCategory(category: CategoryEntity, delta: Int) {
        viewModelScope.launch {
            val list = dao.getAllCategoriesOnce().toMutableList()
            val idx = list.indexOfFirst { it.id == category.id }
            if (idx < 0) return@launch
            val target = idx + delta
            if (target !in list.indices) return@launch
            val item = list.removeAt(idx)
            list.add(target, item)
            db.withTransaction {
                list.forEachIndexed { i, c ->
                    if (c.sortOrder != i) dao.updateCategoryOrder(c.id, i)
                }
            }
        }
    }

    private suspend fun normalizeCategoryOrder() {
        val list = dao.getAllCategoriesOnce()
        db.withTransaction {
            list.forEachIndexed { i, c ->
                if (c.sortOrder != i) dao.updateCategoryOrder(c.id, i)
            }
        }
    }

    // ------------------------------------------------------------ بلوک‌های پیامک

    fun saveBlock(block: SmsBlockEntity, onDone: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val id = if (block.id == 0L) dao.insertBlock(block) else {
                dao.updateBlock(block)
                block.id
            }
            WidgetUpdater.refreshAll(app)
            withContext(Dispatchers.Main) { onDone(id) }
        }
    }

    fun setBlockEnabled(block: SmsBlockEntity, enabled: Boolean) {
        viewModelScope.launch { dao.updateBlock(block.copy(enabled = enabled)) }
    }

    fun deleteBlock(block: SmsBlockEntity) {
        viewModelScope.launch {
            dao.deleteBlock(block)
            WidgetUpdater.refreshAll(app)
        }
    }

    /**
     * ثبت مانده‌ی دستی برای یک بلوک (به تومان).
     * از نسخه‌ی 1.7.0 زمان ثبت هم در [SmsBlockEntity.manualBalanceSetAt] ذخیره می‌شود؛
     * اگر پیامک دارای مانده‌ی معتبر جدیدتری برسد، مانده خودکار به حالت پیامکی برمی‌گردد.
     * با فرستادن null مانده به مانده‌ی خودکار پیامک برمی‌گردد.
     */
    fun setManualBalance(block: SmsBlockEntity, balance: Long?) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val updated = block.copy(
                manualBalance = balance,
                manualBalanceUpdatedAt = if (balance != null) now else null,
                manualBalanceSetAt = if (balance != null) now else null
            )
            dao.updateBlock(updated)
            WidgetUpdater.refreshAll(app)
        }
    }

    /** پاک‌کردن مانده‌ی دستی و برگشت به مانده‌ی خودکار خوانده‌شده از پیامک‌ها */
    fun clearManualBalance(block: SmsBlockEntity) {
        setManualBalance(block, null)
    }

    /**
     * اسکن پیامک‌های ۹۰ روز اخیر صندوق ورودی برای همه‌ی بلوک‌های فعال
     * و برگرداندن آمار کامل (پیامک خوانده‌شده، تطبیق فرستنده، تطبیق الگو، جدید، تکراری).
     */
    fun scanRecentInbox(onResult: (SmsScanResult) -> Unit) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                var totalRead = 0
                var matchedSender = 0
                var matchedRegex = 0
                var added = 0
                var duplicate = 0
                try {
                    val blocks = dao.getEnabledBlocksOnce()
                    val smsList = SmsInboxReader.readRecent(app, limit = 3000, maxAgeDays = 90)
                    totalRead = smsList.size
                    for (sms in smsList) {
                        val outcome = SmsProcessor.processWithBlocks(dao, blocks, sms.address, sms.body, sms.dateMillis)
                        if (outcome.senderMatched) matchedSender++
                        if (outcome.regexMatched) matchedRegex++
                        if (outcome.result != null) added++
                        if (outcome.duplicate) duplicate++
                    }
                    if (added > 0) BudgetNotifier.check(app)
                } catch (e: Exception) {
                    // بدون اجازه‌ی پیامک یا خطای موقت
                }
                SmsScanResult(totalRead, matchedSender, matchedRegex, added, duplicate)
            }
            withContext(Dispatchers.Main) { onResult(result) }
        }
    }

    /**
     * «خواندن همه‌ی پیامک‌های قبلی» یک بلوک خاص: بدون محدودیت ۶۰ روزه،
     * همه‌ی پیامک‌های صندوق ورودی از فرستنده(های) آن بلوک را با تاریخ و ساعت واقعی خود پیامک ثبت می‌کند.
     */
    fun importBlockHistory(
        block: SmsBlockEntity,
        onProgress: (Float) -> Unit = {},
        onResult: (SmsScanResult) -> Unit
    ) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                var totalRead = 0
                var matchedSender = 0
                var matchedRegex = 0
                var added = 0
                var duplicate = 0
                try {
                    val all = SmsInboxReader.readAll(app, limit = 20000, maxAgeDays = null)
                    totalRead = all.size
                    val matching = all.filter { sms ->
                        block.senders.any { sender -> SmsMatcher.senderMatches(sms.address, sender) }
                    }
                    matchedSender = matching.size
                    val blocks = listOf(block)
                    matching.forEachIndexed { index, sms ->
                        val outcome = SmsProcessor.processWithBlocks(dao, blocks, sms.address, sms.body, sms.dateMillis)
                        if (outcome.regexMatched) matchedRegex++
                        if (outcome.result != null) added++
                        if (outcome.duplicate) duplicate++
                        if (index % 20 == 0 || index == matching.lastIndex) {
                            val fraction = if (matching.isEmpty()) 1f else (index + 1).toFloat() / matching.size
                            withContext(Dispatchers.Main) { onProgress(fraction) }
                        }
                    }
                    if (matching.isEmpty()) {
                        withContext(Dispatchers.Main) { onProgress(1f) }
                    }
                    if (added > 0) BudgetNotifier.check(app)
                } catch (e: Exception) {
                    // بدون اجازه یا خطای موقت
                }
                SmsScanResult(totalRead, matchedSender, matchedRegex, added, duplicate)
            }
            withContext(Dispatchers.Main) { onResult(result) }
        }
    }

    // ------------------------------------------------------------ سررسیدها

    fun saveInstallment(installment: InstallmentEntity, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            if (installment.id == 0L) dao.insertInstallment(installment) else dao.updateInstallment(installment)
            ReminderScheduler.ensureScheduled(app)
            WidgetUpdater.refreshAll(app)
            withContext(Dispatchers.Main) { onDone() }
        }
    }

    fun deleteInstallment(installment: InstallmentEntity) {
        viewModelScope.launch {
            dao.deleteInstallment(installment)
            WidgetUpdater.refreshAll(app)
        }
    }

    /** پرداخت قسط بعدی؛ در صورت انتخاب، هم‌زمان به‌عنوان هزینه ثبت می‌شود */
    fun payInstallment(installment: InstallmentEntity, recordExpense: Boolean, onDone: () -> Unit = {}) {
        if (installment.paidCount >= installment.totalCount) return
        viewModelScope.launch {
            val dueIndex = installment.paidCount
            dao.updateInstallment(installment.copy(paidCount = dueIndex + 1))
            if (recordExpense) {
                val first = JalaliDate.fromIso(installment.firstDue) ?: JalaliDate.today()
                val due = JalaliCalendar.addMonths(first, dueIndex)
                val otherCategory = categories.value.firstOrNull { it.name == "سایر" }?.id
                dao.insertTransaction(
                    TransactionEntity(
                        type = TxType.EXPENSE,
                        amount = installment.amount,
                        note = installment.title,
                        categoryId = otherCategory,
                        dateJalali = due.iso(),
                        createdAt = System.currentTimeMillis(),
                        needsCategorization = false,
                        source = "installment"
                    )
                )
                BudgetNotifier.check(app)
            }
            WidgetUpdater.refreshAll(app)
            withContext(Dispatchers.Main) { onDone() }
        }
    }

    fun undoInstallmentPayment(installment: InstallmentEntity) {
        if (installment.paidCount <= 0) return
        viewModelScope.launch {
            dao.updateInstallment(installment.copy(paidCount = installment.paidCount - 1))
            WidgetUpdater.refreshAll(app)
        }
    }

    // ------------------------------------------------------------ بودجه‌های پیشرفته

    fun saveBudgetPlan(plan: BudgetEntity, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            val normalized = plan.copy(
                name = plan.name.trim().ifBlank { "بودجه" },
                warnPercent = plan.warnPercent.coerceIn(1, 100)
            )
            if (normalized.id == 0L) dao.insertBudgetPlan(normalized) else dao.updateBudgetPlan(normalized)
            BudgetNotifier.check(app)
            withContext(Dispatchers.Main) { onDone() }
        }
    }

    fun deleteBudgetPlan(plan: BudgetEntity) {
        viewModelScope.launch { dao.deleteBudgetPlan(plan) }
    }

    fun setBudgetPlanEnabled(plan: BudgetEntity, enabled: Boolean) {
        viewModelScope.launch { dao.updateBudgetPlan(plan.copy(enabled = enabled)) }
    }

    // ------------------------------------------------------------ طلب و بدهی

    fun saveDebt(debt: DebtEntity, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            val status = DebtAndCheckLogic.statusFor(debt.amount, debt.paidAmount)
            val normalized = debt.copy(
                direction = if (debt.isCredit) DebtDirection.OWED_TO_ME else DebtDirection.I_OWE,
                status = status,
                settled = status == DebtStatus.SETTLED
            )
            if (normalized.id == 0L) dao.insertDebt(normalized) else dao.updateDebt(normalized)
            ReminderScheduler.ensureScheduled(app)
            WidgetUpdater.refreshAll(app)
            withContext(Dispatchers.Main) { onDone() }
        }
    }

    /** پرداخت جزئی/کامل روی طلب یا بدهی */
    fun addDebtPayment(debt: DebtEntity, payment: Long) {
        if (payment <= 0L) return
        viewModelScope.launch {
            dao.updateDebt(DebtAndCheckLogic.applyPayment(debt, payment))
            WidgetUpdater.refreshAll(app)
        }
    }

    fun setDebtSettled(debt: DebtEntity, settled: Boolean) {
        viewModelScope.launch {
            dao.updateDebt(DebtAndCheckLogic.setSettled(debt, settled))
            WidgetUpdater.refreshAll(app)
        }
    }

    fun deleteDebt(debt: DebtEntity) {
        viewModelScope.launch {
            dao.deleteDebt(debt)
            WidgetUpdater.refreshAll(app)
        }
    }

    // ------------------------------------------------------------ چک‌ها

    fun saveCheck(check: CheckEntity, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            if (check.id == 0L) dao.insertCheck(check) else dao.updateCheck(check)
            ReminderScheduler.ensureScheduled(app)
            WidgetUpdater.refreshAll(app)
            withContext(Dispatchers.Main) { onDone() }
        }
    }

    fun setCheckStatus(check: CheckEntity, status: String) {
        viewModelScope.launch {
            dao.updateCheck(check.copy(status = status))
            WidgetUpdater.refreshAll(app)
        }
    }

    fun deleteCheck(check: CheckEntity) {
        viewModelScope.launch {
            dao.deleteCheck(check)
            WidgetUpdater.refreshAll(app)
        }
    }

    // ------------------------------------------------------------ یادداشت‌های مالی

    fun saveFinancialNote(note: FinancialNoteEntity, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            if (note.id == 0L) dao.insertFinancialNote(note) else dao.updateFinancialNote(note)
            ReminderScheduler.ensureScheduled(app)
            WidgetUpdater.refreshAll(app)
            withContext(Dispatchers.Main) { onDone() }
        }
    }

    fun toggleFinancialNote(note: FinancialNoteEntity) {
        viewModelScope.launch {
            dao.updateFinancialNote(note.copy(isDone = !note.isDone))
            WidgetUpdater.refreshAll(app)
        }
    }

    fun deleteFinancialNote(note: FinancialNoteEntity) {
        viewModelScope.launch {
            dao.deleteFinancialNote(note)
            WidgetUpdater.refreshAll(app)
        }
    }

    // ------------------------------------------------------------ قوانین حدس دسته‌بندی

    fun saveRule(rule: CategoryRuleEntity, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            val clean = rule.copy(keyword = rule.keyword.trim())
            if (clean.keyword.isEmpty() || clean.categoryId <= 0L) return@launch
            if (clean.id == 0L) dao.insertCategoryRule(clean) else dao.updateCategoryRule(clean)
            withContext(Dispatchers.Main) { onDone() }
        }
    }

    fun addRule(keyword: String, categoryId: Long) {
        val clean = keyword.trim()
        if (clean.isEmpty() || categoryId <= 0L) return
        viewModelScope.launch {
            val existing = dao.getAllCategoryRulesOnce()
            val duplicate = existing.any {
                it.keyword.trim() == clean && it.categoryId == categoryId
            }
            if (!duplicate) {
                val nextPriority = (existing.maxOfOrNull { it.priority } ?: 0) + 1
                dao.insertCategoryRule(
                    CategoryRuleEntity(keyword = clean, categoryId = categoryId, priority = nextPriority, enabled = true)
                )
            }
        }
    }

    fun setRuleEnabled(rule: CategoryRuleEntity, enabled: Boolean) {
        viewModelScope.launch { dao.updateCategoryRule(rule.copy(enabled = enabled)) }
    }

    fun deleteRule(rule: CategoryRuleEntity) {
        viewModelScope.launch { dao.deleteCategoryRule(rule) }
    }

    // ------------------------------------------------------------ دارایی‌ها و نرخ‌های بازار

    fun saveAsset(asset: AssetEntity, onDone: () -> Unit = {}) {
        val clean = asset.copy(
            code = asset.code.trim(),
            note = asset.note.trim(),
            buyPriceToman = asset.buyPriceToman?.takeIf { it > 0L },
            updatedAt = System.currentTimeMillis()
        )
        if (clean.code.isEmpty() || clean.quantity <= 0.0) return
        viewModelScope.launch {
            if (clean.id == 0L) dao.insertAsset(clean) else dao.updateAsset(clean)
            WidgetUpdater.refreshAll(app)
            withContext(Dispatchers.Main) { onDone() }
        }
    }

    fun deleteAsset(asset: AssetEntity) {
        viewModelScope.launch {
            dao.deleteAsset(asset)
            WidgetUpdater.refreshAll(app)
        }
    }

    /**
     * به‌روزرسانی لحظه‌ای نرخ‌ها؛ نرخ‌های دستی کاربر دست‌نخورده می‌مانند.
     * در صورت خطای شبکه، آخرین نرخ‌های کش‌شده در دیتابیس باقی می‌مانند و پیام خطا برگردانده می‌شود.
     */
    fun refreshRates(onResult: (success: Boolean, message: String?) -> Unit = { _, _ -> }) {
        viewModelScope.launch {
            val result: Pair<Boolean, String?> = withContext(Dispatchers.IO) {
                try {
                    val fetched = rateClient.fetchBlocking()
                    val existing = dao.getCachedRatesOnce()
                    // نرخ دستی از UI حذف شده؛ نرخ‌های تازه جای همه‌ی ردیف‌های قبلی (حتی دستی قدیمی) را می‌گیرند
                    val merged = MarketRateParser.mergeRates(existing, fetched, keepManual = false)
                    dao.insertCachedRates(merged)
                    WidgetUpdater.refreshAll(app)
                    Pair(true, null)
                } catch (e: Exception) {
                    Pair(false, e.message ?: "no connection")
                }
            }
            withContext(Dispatchers.Main) { onResult(result.first, result.second) }
        }
    }

    /** تنظیم دستی نرخ هر واحد (تومان) برای یک آیتم؛ تا وقتی پاک نشود با به‌روزرسانی بازنویسی نمی‌شود. */
    fun setManualRate(code: String, priceToman: Long) {
        if (priceToman <= 0L) return
        val item = MarketCatalog.find(code) ?: return
        viewModelScope.launch {
            dao.upsertCachedRate(
                CachedRateEntity(
                    code = item.code,
                    nameFa = item.nameFa,
                    priceRaw = priceToman.toDouble(),
                    priceToman = priceToman,
                    unit = item.unitFa,
                    changePercent = null,
                    updatedAt = System.currentTimeMillis(),
                    isManual = true
                )
            )
        }
    }

    fun clearManualRate(code: String) {
        viewModelScope.launch { dao.deleteCachedRate(code) }
    }

    // ------------------------------------------------------------ میان‌برها

    fun saveShortcut(shortcut: ShortcutEntity) {
        viewModelScope.launch { dao.insertShortcut(shortcut) }
    }

    fun deleteShortcut(shortcut: ShortcutEntity) {
        viewModelScope.launch { dao.deleteShortcut(shortcut) }
    }

    // ------------------------------------------------------------ پشتیبان‌گیری

    suspend fun buildBackup(): BackupData = withContext(Dispatchers.IO) {
        BackupData(
            transactions = dao.getAllTransactionsOnce(),
            categories = dao.getAllCategoriesOnce(),
            blocks = dao.getAllBlocksOnce(),
            installments = dao.getAllInstallmentsOnce(),
            budgets = dao.getAllMonthBudgetsOnce(),
            goals = dao.getAllGoalsOnce(),
            debts = dao.getAllDebtsOnce().map { normalizeDebt(it) },
            shortcuts = dao.getAllShortcutsOnce(),
            checks = dao.getAllChecksOnce(),
            financialNotes = dao.getAllFinancialNotesOnce(),
            budgetPlans = dao.getAllBudgetPlansOnce(),
            categoryRules = dao.getAllCategoryRulesOnce(),
            assets = dao.getAllAssetsOnce(),
            cachedRates = dao.getCachedRatesOnce()
        )
    }

    private fun normalizeDebt(debt: DebtEntity): DebtEntity {
        // سازگاری با پشتیبان‌های قدیمی که ستون‌های جدید را ندارند
        val credit = if (debt.direction == DebtDirection.OWED_TO_ME) true else debt.isCredit
        val paid = when {
            debt.settled && debt.paidAmount <= 0L -> debt.amount
            else -> debt.paidAmount.coerceIn(0L, debt.amount)
        }
        val status = DebtAndCheckLogic.statusFor(debt.amount, paid)
        return debt.copy(isCredit = credit, paidAmount = paid, status = status, settled = status == DebtStatus.SETTLED)
    }

    suspend fun restoreBackup(data: BackupData) = withContext(Dispatchers.IO) {
        db.withTransaction {
            dao.clearTransactions()
            dao.clearCategories()
            dao.clearBlocks()
            dao.clearInstallments()
            dao.clearMonthBudgets()
            dao.clearGoals()
            dao.clearDebts()
            dao.clearShortcuts()
            dao.clearChecks()
            dao.clearFinancialNotes()
            dao.clearBudgetPlans()
            dao.clearCategoryRules()
            dao.clearAssets()

            if (data.categories.isNotEmpty()) dao.insertCategories(data.categories)
            if (data.transactions.isNotEmpty()) dao.insertTransactions(data.transactions)
            if (data.blocks.isNotEmpty()) dao.insertBlocks(data.blocks)
            if (data.installments.isNotEmpty()) {
                // پشتیبان‌های قدیمی ستون kind را ندارند؛ همه‌ی آن‌ها قسط در نظر گرفته می‌شوند
                dao.insertInstallments(data.installments.map { it.copy(kind = InstallmentKind.normalized(it.kind)) })
            }
            if (data.budgets.isNotEmpty()) dao.insertMonthBudgets(data.budgets)
            if (data.goals.isNotEmpty()) dao.insertGoals(data.goals)
            if (data.debts.isNotEmpty()) dao.insertDebts(data.debts.map { normalizeDebt(it) })
            if (data.shortcuts.isNotEmpty()) dao.insertShortcuts(data.shortcuts)
            if (data.checks.isNotEmpty()) dao.insertChecks(data.checks)
            if (data.financialNotes.isNotEmpty()) dao.insertFinancialNotes(data.financialNotes)
            if (data.budgetPlans.isNotEmpty()) dao.insertBudgetPlans(data.budgetPlans)
            if (data.categoryRules.isNotEmpty()) dao.insertCategoryRules(data.categoryRules)
            if (data.assets.isNotEmpty()) dao.insertAssets(data.assets)
            if (data.cachedRates.isNotEmpty()) {
                dao.clearCachedRates()
                dao.insertCachedRates(data.cachedRates)
            }
        }
        // اگر پشتیبان قدیمی قانونی نداشت، قوانین پیش‌فرض ساخته شوند
        if (dao.countCategoryRules() == 0) {
            val rules = com.jibyar.app.core.SmartCategoryMatcher.buildSeedRules(dao.getAllCategoriesOnce())
            if (rules.isNotEmpty()) dao.insertCategoryRules(rules)
        }
        ReminderScheduler.ensureScheduled(app)
        WidgetUpdater.refreshAll(app)
        Unit
    }
}
