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

    @Query("SELECT * FROM transactions WHERE deletedAt IS NULL ORDER BY dateJalali DESC, createdAt DESC")
    suspend fun getActiveTransactionsOnce(): List<TransactionEntity>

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

    /** هنگام حذف یک دسته‌ی والد، زیردسته‌ها به دسته‌ی اصلی تبدیل می‌شوند (داده‌ای گم نمی‌شود). */
    @Query("UPDATE categories SET parentId = NULL WHERE parentId = :parentId")
    suspend fun unlinkSubcategories(parentId: Long)

    @Query("UPDATE categories SET parentId = :parentId WHERE id = :id")
    suspend fun setCategoryParent(id: Long, parentId: Long?)

    @Query("UPDATE transactions SET categoryId = NULL, needsCategorization = 0 WHERE categoryId = :categoryId")
    suspend fun clearCategoryFromTransactions(categoryId: Long)

    @Query("DELETE FROM budgets WHERE categoryId = :categoryId")
    suspend fun deleteBudgetsForCategory(categoryId: Long)

    @Query("DELETE FROM category_rules WHERE categoryId = :categoryId")
    suspend fun deleteRulesForCategory(categoryId: Long)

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

    // ---------- بودجه‌ی قدیمی (فقط سازگاری پشتیبان و اسکیمای دیتابیس) ----------
    @Query("SELECT * FROM budgets")
    suspend fun getAllMonthBudgetsOnce(): List<MonthBudgetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMonthBudgets(list: List<MonthBudgetEntity>)

    @Delete
    suspend fun deleteMonthBudget(budget: MonthBudgetEntity)

    @Query("DELETE FROM budgets")
    suspend fun clearMonthBudgets()

    // ---------- بودجه‌های پیشرفته (نسخه‌ی 1.4.0) ----------
    @Query("SELECT * FROM budget_plans ORDER BY createdAt")
    fun observeBudgetPlans(): Flow<List<BudgetEntity>>

    @Query("SELECT * FROM budget_plans ORDER BY createdAt")
    suspend fun getAllBudgetPlansOnce(): List<BudgetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBudgetPlan(budget: BudgetEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBudgetPlans(list: List<BudgetEntity>)

    @Update
    suspend fun updateBudgetPlan(budget: BudgetEntity)

    @Delete
    suspend fun deleteBudgetPlan(budget: BudgetEntity)

    @Query("DELETE FROM budget_plans")
    suspend fun clearBudgetPlans()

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

    // ---------- طلب و بدهی ----------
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

    // ---------- چک‌ها ----------
    @Query("SELECT * FROM checks ORDER BY dueTimestamp")
    fun observeChecks(): Flow<List<CheckEntity>>

    @Query("SELECT * FROM checks ORDER BY dueTimestamp")
    suspend fun getAllChecksOnce(): List<CheckEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCheck(check: CheckEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChecks(list: List<CheckEntity>)

    @Update
    suspend fun updateCheck(check: CheckEntity)

    @Delete
    suspend fun deleteCheck(check: CheckEntity)

    @Query("DELETE FROM checks")
    suspend fun clearChecks()

    // ---------- یادداشت‌ها و کارهای مالی ----------
    @Query("SELECT * FROM financial_notes ORDER BY isDone, dueTimestamp, createdAt DESC")
    fun observeFinancialNotes(): Flow<List<FinancialNoteEntity>>

    @Query("SELECT * FROM financial_notes ORDER BY isDone, dueTimestamp, createdAt DESC")
    suspend fun getAllFinancialNotesOnce(): List<FinancialNoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFinancialNote(note: FinancialNoteEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFinancialNotes(list: List<FinancialNoteEntity>)

    @Update
    suspend fun updateFinancialNote(note: FinancialNoteEntity)

    @Delete
    suspend fun deleteFinancialNote(note: FinancialNoteEntity)

    @Query("DELETE FROM financial_notes")
    suspend fun clearFinancialNotes()

    // ---------- قوانین حدس هوشمند دسته‌بندی ----------
    @Query("SELECT * FROM category_rules ORDER BY priority DESC, id")
    fun observeCategoryRules(): Flow<List<CategoryRuleEntity>>

    @Query("SELECT * FROM category_rules ORDER BY priority DESC, id")
    suspend fun getAllCategoryRulesOnce(): List<CategoryRuleEntity>

    @Query("SELECT COUNT(*) FROM category_rules")
    suspend fun countCategoryRules(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategoryRule(rule: CategoryRuleEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategoryRules(list: List<CategoryRuleEntity>)

    @Update
    suspend fun updateCategoryRule(rule: CategoryRuleEntity)

    @Delete
    suspend fun deleteCategoryRule(rule: CategoryRuleEntity)

    @Query("DELETE FROM category_rules")
    suspend fun clearCategoryRules()

    // ---------- دارایی‌ها و نرخ‌های بازار (نسخه‌ی 1.6.0) ----------
    @Query("SELECT * FROM assets ORDER BY updatedAt DESC, id DESC")
    fun observeAssets(): Flow<List<AssetEntity>>

    @Query("SELECT * FROM assets ORDER BY updatedAt DESC, id DESC")
    suspend fun getAllAssetsOnce(): List<AssetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAsset(asset: AssetEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAssets(list: List<AssetEntity>)

    @Update
    suspend fun updateAsset(asset: AssetEntity)

    @Delete
    suspend fun deleteAsset(asset: AssetEntity)

    @Query("DELETE FROM assets")
    suspend fun clearAssets()

    @Query("SELECT * FROM cached_rates ORDER BY code")
    fun observeCachedRates(): Flow<List<CachedRateEntity>>

    @Query("SELECT * FROM cached_rates ORDER BY code")
    suspend fun getCachedRatesOnce(): List<CachedRateEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCachedRate(rate: CachedRateEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCachedRates(list: List<CachedRateEntity>)

    @Query("DELETE FROM cached_rates WHERE code = :code")
    suspend fun deleteCachedRate(code: String)

    @Query("DELETE FROM cached_rates")
    suspend fun clearCachedRates()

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
