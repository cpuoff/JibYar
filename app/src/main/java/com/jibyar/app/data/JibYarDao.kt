package com.jibyar.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface JibYarDao {

    // ---------- تراکنش‌ها ----------
    /** فقط تراکنش‌های فعال (حذف‌نشده) — برای خانه، گزارش، نمودار، بودجه و هر محاسبه‌ی عادی. */
    @Query("SELECT * FROM transactions WHERE deletedAt IS NULL ORDER BY dateJalali DESC, createdAt DESC")
    fun observeActiveTransactions(): Flow<List<TransactionEntity>>

    /** همه‌ی تراکنش‌ها از جمله حذف‌شده‌ها — فقط برای صفحه‌ی «پیامک‌های شناسایی‌شده» و پشتیبان. */
    @Query("SELECT * FROM transactions ORDER BY dateJalali DESC, createdAt DESC")
    fun observeAllTransactions(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions ORDER BY dateJalali DESC, createdAt DESC")
    suspend fun getAllTransactionsOnce(): List<TransactionEntity>

    /** بررسی تکراری بودن پیامک: عمداً تراکنش‌های حذف‌شده هم دیده می‌شوند تا اسکن دوباره آن‌ها را زنده نکند. */
    @Query("SELECT * FROM transactions WHERE smsHash = :hash LIMIT 1")
    suspend fun findBySmsHash(hash: String): TransactionEntity?

    @Query("UPDATE transactions SET deletedAt = :deletedAt WHERE id = :id")
    suspend fun setTransactionDeletedAt(id: Long, deletedAt: Long?)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(tx: TransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransactions(list: List<TransactionEntity>)

    @Update
    suspend fun updateTransaction(tx: TransactionEntity)

    @Delete
    suspend fun deleteTransaction(tx: TransactionEntity)

    @Query("DELETE FROM transactions")
    suspend fun clearTransactions()

    // ---------- دسته‌ها ----------
    @Query("SELECT * FROM categories ORDER BY sortOrder, id")
    fun observeCategories(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY sortOrder, id")
    suspend fun getAllCategoriesOnce(): List<CategoryEntity>

    @Query("SELECT COUNT(*) FROM categories")
    suspend fun countCategories(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategory(category: CategoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategories(list: List<CategoryEntity>)

    @Update
    suspend fun updateCategory(category: CategoryEntity)

    @Delete
    suspend fun deleteCategory(category: CategoryEntity)

    @Query("UPDATE categories SET sortOrder = :sortOrder WHERE id = :id")
    suspend fun updateCategoryOrder(id: Long, sortOrder: Int)

    @Query("UPDATE transactions SET categoryId = NULL, needsCategorization = 0 WHERE categoryId = :categoryId")
    suspend fun clearCategoryFromTransactions(categoryId: Long)

    @Query("DELETE FROM budgets WHERE categoryId = :categoryId")
    suspend fun deleteBudgetsForCategory(categoryId: Long)

    @Query("DELETE FROM categories")
    suspend fun clearCategories()

    // ---------- بلوک‌های پیامک ----------
    @Query("SELECT * FROM sms_blocks ORDER BY createdAt DESC")
    fun observeBlocks(): Flow<List<SmsBlockEntity>>

    @Query("SELECT * FROM sms_blocks WHERE enabled = 1 ORDER BY createdAt DESC")
    suspend fun getEnabledBlocksOnce(): List<SmsBlockEntity>

    @Query("SELECT * FROM sms_blocks ORDER BY createdAt DESC")
    suspend fun getAllBlocksOnce(): List<SmsBlockEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBlock(block: SmsBlockEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBlocks(list: List<SmsBlockEntity>)

    @Update
    suspend fun updateBlock(block: SmsBlockEntity)

    @Delete
    suspend fun deleteBlock(block: SmsBlockEntity)

    @Query("DELETE FROM sms_blocks")
    suspend fun clearBlocks()

    // ---------- سررسیدها ----------
    @Query("SELECT * FROM installments ORDER BY firstDue, createdAt")
    fun observeInstallments(): Flow<List<InstallmentEntity>>

    @Query("SELECT * FROM installments ORDER BY firstDue, createdAt")
    suspend fun getAllInstallmentsOnce(): List<InstallmentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInstallment(installment: InstallmentEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInstallments(list: List<InstallmentEntity>)

    @Update
    suspend fun updateInstallment(installment: InstallmentEntity)

    @Delete
    suspend fun deleteInstallment(installment: InstallmentEntity)

    @Query("DELETE FROM installments")
    suspend fun clearInstallments()

    // ---------- بودجه ----------
    @Query("SELECT * FROM budgets")
    fun observeBudgets(): Flow<List<BudgetEntity>>

    @Query("SELECT * FROM budgets")
    suspend fun getAllBudgetsOnce(): List<BudgetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBudget(budget: BudgetEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBudgets(list: List<BudgetEntity>)

    @Delete
    suspend fun deleteBudget(budget: BudgetEntity)

    @Query("DELETE FROM budgets")
    suspend fun clearBudgets()

    // ---------- جدول قدیمی goals (فقط برای سازگاری پشتیبان و اسکیمای دیتابیس) ----------
    @Query("SELECT * FROM goals ORDER BY createdAt DESC")
    fun observeGoals(): Flow<List<SavingsGoalEntity>>

    @Query("SELECT * FROM goals ORDER BY createdAt DESC")
    suspend fun getAllGoalsOnce(): List<SavingsGoalEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGoal(goal: SavingsGoalEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGoals(list: List<SavingsGoalEntity>)

    @Update
    suspend fun updateGoal(goal: SavingsGoalEntity)

    @Delete
    suspend fun deleteGoal(goal: SavingsGoalEntity)

    @Query("DELETE FROM goals")
    suspend fun clearGoals()

    // ---------- دنگ و قرض ----------
    @Query("SELECT * FROM debts ORDER BY settled, createdAt DESC")
    fun observeDebts(): Flow<List<DebtEntity>>

    @Query("SELECT * FROM debts ORDER BY settled, createdAt DESC")
    suspend fun getAllDebtsOnce(): List<DebtEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDebt(debt: DebtEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDebts(list: List<DebtEntity>)

    @Update
    suspend fun updateDebt(debt: DebtEntity)

    @Delete
    suspend fun deleteDebt(debt: DebtEntity)

    @Query("DELETE FROM debts")
    suspend fun clearDebts()

    // ---------- میان‌برها ----------
    @Query("SELECT * FROM shortcuts ORDER BY createdAt DESC")
    fun observeShortcuts(): Flow<List<ShortcutEntity>>

    @Query("SELECT * FROM shortcuts ORDER BY createdAt DESC")
    suspend fun getAllShortcutsOnce(): List<ShortcutEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertShortcut(shortcut: ShortcutEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertShortcuts(list: List<ShortcutEntity>)

    @Delete
    suspend fun deleteShortcut(shortcut: ShortcutEntity)

    @Query("DELETE FROM shortcuts")
    suspend fun clearShortcuts()
}
