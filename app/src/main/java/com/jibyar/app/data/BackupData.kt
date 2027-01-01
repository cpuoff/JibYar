package com.jibyar.app.data

/** ساختار فایل پشتیبان JSON — همه‌ی داده‌های برنامه */
data class BackupData(
    val app: String = "JibYar",
    val version: Int = 1,
    val exportedAt: Long = System.currentTimeMillis(),
    val transactions: List<TransactionEntity> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val blocks: List<SmsBlockEntity> = emptyList(),
    val installments: List<InstallmentEntity> = emptyList(),
    val budgets: List<MonthBudgetEntity> = emptyList(),
    val goals: List<SavingsGoalEntity> = emptyList(),
    val debts: List<DebtEntity> = emptyList(),
    val shortcuts: List<ShortcutEntity> = emptyList(),
    // ---------- نسخه‌ی 1.4.0 ----------
    val checks: List<CheckEntity> = emptyList(),
    val financialNotes: List<FinancialNoteEntity> = emptyList(),
    val budgetPlans: List<BudgetEntity> = emptyList(),
    val categoryRules: List<CategoryRuleEntity> = emptyList(),
    // ---------- نسخه‌ی 1.6.0 ----------
    val assets: List<AssetEntity> = emptyList(),
    val cachedRates: List<CachedRateEntity> = emptyList()
)
