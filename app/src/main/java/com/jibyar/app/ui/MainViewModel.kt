package com.jibyar.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.jibyar.app.core.JalaliCalendar
import com.jibyar.app.core.JalaliDate
import com.jibyar.app.data.AppDatabase
import com.jibyar.app.data.BackupData
import com.jibyar.app.data.BudgetEntity
import com.jibyar.app.data.CategoryEntity
import com.jibyar.app.data.DebtEntity
import com.jibyar.app.data.InstallmentEntity
import com.jibyar.app.data.SavingsGoalEntity
import com.jibyar.app.data.ShortcutEntity
import com.jibyar.app.data.SmsBlockEntity
import com.jibyar.app.data.TransactionEntity
import com.jibyar.app.data.TxType
import com.jibyar.app.sms.SmsInboxReader
import com.jibyar.app.sms.SmsMatcher
import com.jibyar.app.sms.SmsProcessor
import com.jibyar.app.sms.SmsScanResult
import com.jibyar.app.work.ReminderScheduler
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

    /** همه‌ی تراکنش‌ها (شامل حذف‌شده‌های نرم)؛ فقط صفحه‌ی «پیامک‌های شناسایی‌شده» از آن استفاده می‌کند. */
    val allTransactions: StateFlow<List<TransactionEntity>> =
        dao.observeAllTransactions().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val categories: StateFlow<List<CategoryEntity>> =
        dao.observeCategories().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val blocks: StateFlow<List<SmsBlockEntity>> =
        dao.observeBlocks().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val installments: StateFlow<List<InstallmentEntity>> =
        dao.observeInstallments().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val budgets: StateFlow<List<BudgetEntity>> =
        dao.observeBudgets().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val debts: StateFlow<List<DebtEntity>> =
        dao.observeDebts().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val shortcuts: StateFlow<List<ShortcutEntity>> =
        dao.observeShortcuts().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // ------------------------------------------------------------ تراکنش‌ها

    fun saveTransaction(tx: TransactionEntity, onDone: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val id = if (tx.id == 0L) {
                dao.insertTransaction(tx)
            } else {
                dao.updateTransaction(tx)
                tx.id
            }
            withContext(Dispatchers.Main) { onDone(id) }
        }
    }

    fun updateTransaction(tx: TransactionEntity) {
        viewModelScope.launch { dao.updateTransaction(tx) }
    }

    fun deleteTransaction(tx: TransactionEntity) {
        viewModelScope.launch { dao.deleteTransaction(tx) }
    }

    /** حذف نرم: تراکنش به بخش «حذف‌شده» می‌رود و می‌تواند بازگردانی شود. */
    fun softDeleteTransaction(tx: TransactionEntity, at: Long = System.currentTimeMillis()) {
        viewModelScope.launch { dao.setTransactionDeletedAt(tx.id, at) }
    }

    /** بازگردانی تراکنش حذف‌شده (deletedAt = null). */
    fun restoreTransaction(tx: TransactionEntity) {
        viewModelScope.launch { dao.setTransactionDeletedAt(tx.id, null) }
    }

    fun categorizeTransaction(tx: TransactionEntity, categoryId: Long) {
        viewModelScope.launch {
            dao.updateTransaction(tx.copy(categoryId = categoryId, needsCategorization = false))
        }
    }

    // ------------------------------------------------------------ دسته‌ها

    fun addCategory(name: String, icon: String, onDone: (Long) -> Unit = {}) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            val nextOrder = (dao.getAllCategoriesOnce().maxOfOrNull { it.sortOrder } ?: -1) + 1
            val id = dao.insertCategory(
                CategoryEntity(name = clean, icon = icon.ifBlank { "sparkle" }, sortOrder = nextOrder)
            )
            withContext(Dispatchers.Main) { onDone(id) }
        }
    }

    /** حذف دسته: تراکنش‌های آن بدون دسته می‌شوند و بودجه‌ی آن دسته هم حذف می‌شود */
    fun deleteCategory(category: CategoryEntity) {
        viewModelScope.launch {
            db.withTransaction {
                dao.clearCategoryFromTransactions(category.id)
                dao.deleteBudgetsForCategory(category.id)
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
            withContext(Dispatchers.Main) { onDone(id) }
        }
    }

    fun setBlockEnabled(block: SmsBlockEntity, enabled: Boolean) {
        viewModelScope.launch { dao.updateBlock(block.copy(enabled = enabled)) }
    }

    fun deleteBlock(block: SmsBlockEntity) {
        viewModelScope.launch { dao.deleteBlock(block) }
    }

    /**
     * ثبت مانده‌ی دستی برای یک بلوک (به تومان).
     * تا وقتی این مقدار پاک نشود، مانده‌ی نمایشی بلوک همان است و پیامک‌های جدیدتر
     * آن را بازنویسی نمی‌کنند. با فرستادن null مانده به مانده‌ی خودکار پیامک برمی‌گردد.
     */
    fun setManualBalance(block: SmsBlockEntity, balance: Long?) {
        viewModelScope.launch {
            val updated = block.copy(
                manualBalance = balance,
                manualBalanceUpdatedAt = if (balance != null) System.currentTimeMillis() else null
            )
            dao.updateBlock(updated)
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
            withContext(Dispatchers.Main) { onDone() }
        }
    }

    fun deleteInstallment(installment: InstallmentEntity) {
        viewModelScope.launch { dao.deleteInstallment(installment) }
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
            }
            withContext(Dispatchers.Main) { onDone() }
        }
    }

    fun undoInstallmentPayment(installment: InstallmentEntity) {
        if (installment.paidCount <= 0) return
        viewModelScope.launch {
            dao.updateInstallment(installment.copy(paidCount = installment.paidCount - 1))
        }
    }

    // ------------------------------------------------------------ بودجه

    fun setBudget(yearMonth: String, categoryId: Long, amount: Long) {
        viewModelScope.launch {
            val existing = budgets.value.firstOrNull { it.yearMonth == yearMonth && it.categoryId == categoryId }
            if (amount <= 0L) {
                if (existing != null) dao.deleteBudget(existing)
            } else {
                dao.upsertBudget(
                    BudgetEntity(
                        id = existing?.id ?: 0L,
                        yearMonth = yearMonth,
                        categoryId = categoryId,
                        amount = amount
                    )
                )
            }
        }
    }

    // ------------------------------------------------------------ دنگ و قرض

    fun saveDebt(debt: DebtEntity) {
        viewModelScope.launch {
            if (debt.id == 0L) dao.insertDebt(debt) else dao.updateDebt(debt)
        }
    }

    fun setDebtSettled(debt: DebtEntity, settled: Boolean) {
        viewModelScope.launch { dao.updateDebt(debt.copy(settled = settled)) }
    }

    fun deleteDebt(debt: DebtEntity) {
        viewModelScope.launch { dao.deleteDebt(debt) }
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
            budgets = dao.getAllBudgetsOnce(),
            goals = dao.getAllGoalsOnce(),
            debts = dao.getAllDebtsOnce(),
            shortcuts = dao.getAllShortcutsOnce()
        )
    }

    suspend fun restoreBackup(data: BackupData) = withContext(Dispatchers.IO) {
        db.withTransaction {
            dao.clearTransactions()
            dao.clearCategories()
            dao.clearBlocks()
            dao.clearInstallments()
            dao.clearBudgets()
            dao.clearGoals()
            dao.clearDebts()
            dao.clearShortcuts()

            if (data.categories.isNotEmpty()) dao.insertCategories(data.categories)
            if (data.transactions.isNotEmpty()) dao.insertTransactions(data.transactions)
            if (data.blocks.isNotEmpty()) dao.insertBlocks(data.blocks)
            if (data.installments.isNotEmpty()) dao.insertInstallments(data.installments)
            if (data.budgets.isNotEmpty()) dao.insertBudgets(data.budgets)
            if (data.goals.isNotEmpty()) dao.insertGoals(data.goals)
            if (data.debts.isNotEmpty()) dao.insertDebts(data.debts)
            if (data.shortcuts.isNotEmpty()) dao.insertShortcuts(data.shortcuts)
        }
        ReminderScheduler.ensureScheduled(app)
        Unit
    }
}
