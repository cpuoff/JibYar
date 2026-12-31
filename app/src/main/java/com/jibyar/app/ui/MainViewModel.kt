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
import com.jibyar.app.sms.SmsProcessor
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

    val transactions: StateFlow<List<TransactionEntity>> =
        dao.observeTransactions().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val categories: StateFlow<List<CategoryEntity>> =
        dao.observeCategories().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val blocks: StateFlow<List<SmsBlockEntity>> =
        dao.observeBlocks().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val installments: StateFlow<List<InstallmentEntity>> =
        dao.observeInstallments().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val budgets: StateFlow<List<BudgetEntity>> =
        dao.observeBudgets().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val goals: StateFlow<List<SavingsGoalEntity>> =
        dao.observeGoals().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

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
            val id = dao.insertCategory(
                CategoryEntity(name = clean, icon = icon.ifBlank { "✨" }, sortOrder = categories.value.size)
            )
            withContext(Dispatchers.Main) { onDone(id) }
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

    /** اسکن ۶۰ روز اخیر صندوق ورودی پیامک و ثبت تراکنش‌های پیدا شده (با جلوگیری از تکرار) */
    fun scanInbox(onResult: (Int) -> Unit) {
        viewModelScope.launch {
            val count = withContext(Dispatchers.IO) {
                var imported = 0
                try {
                    val smsList = SmsInboxReader.readRecent(app, limit = 300, maxAgeDays = 60)
                    for (sms in smsList) {
                        val result = SmsProcessor.process(dao, sms.address, sms.body, sms.dateMillis)
                        if (result != null) imported++
                    }
                } catch (e: Exception) {
                    // بدون اجازه‌ی پیامک یا خطای موقت
                }
                imported
            }
            withContext(Dispatchers.Main) { onResult(count) }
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

    // ------------------------------------------------------------ هدف‌ها

    fun saveGoal(goal: SavingsGoalEntity) {
        viewModelScope.launch {
            if (goal.id == 0L) dao.insertGoal(goal) else dao.updateGoal(goal)
        }
    }

    fun addToGoal(goal: SavingsGoalEntity, delta: Long) {
        viewModelScope.launch {
            val newSaved = (goal.saved + delta).coerceAtLeast(0L)
            dao.updateGoal(goal.copy(saved = newSaved))
        }
    }

    fun deleteGoal(goal: SavingsGoalEntity) {
        viewModelScope.launch { dao.deleteGoal(goal) }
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
