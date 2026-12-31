package com.jibyar.app.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

object TxType {
    const val EXPENSE = "expense"   // هزینه
    const val INCOME = "income"     // درآمد
    const val SAVING = "saving"     // نوع قدیمی ذخیره‌شده؛ فقط برای سازگاری داده‌های قبلی
}

object DebtDirection {
    const val OWED_TO_ME = "owedToMe" // طلب من
    const val I_OWE = "iOwe"          // بدهی من
}

@Entity(tableName = "transactions", indices = [Index(value = ["smsHash"])])
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val type: String = TxType.EXPENSE,
    val amount: Long = 0L,
    val note: String = "",
    val categoryId: Long? = null,
    val dateJalali: String = "",              // مثل "1405-10-10"
    val createdAt: Long = System.currentTimeMillis(),
    val needsCategorization: Boolean = false,
    val source: String = "manual",            // manual | sms
    val smsHash: String? = null,
    val rawSms: String? = null,
    val blockName: String? = null,
    val balanceAfter: Long? = null,
    // حذف نرم (نسخه‌ی 1.3.0): اگر مقدار داشته باشد یعنی کاربر تراکنش را «حذف» کرده و
    // در بخش «حذف‌شده» قابل بازگردانی است. در همه‌ی جمع‌ها/گزارش‌ها/نمودارها کنار گذاشته می‌شود.
    val deletedAt: Long? = null
)

/** آیا این تراکنش نرم-حذف شده است؟ */
val TransactionEntity.isDeleted: Boolean get() = deletedAt != null

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String = "",
    val icon: String = "sparkle",
    val sortOrder: Int = 0
)

@Entity(tableName = "sms_blocks")
data class SmsBlockEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String = "",
    val enabled: Boolean = true,
    val senders: List<String> = emptyList(),
    val unit: String = "RIAL",                // CurrencyUnit.name: RIAL | TOMAN
    val autoAskCategory: Boolean = true,
    val depositSample: String = "",
    val depositRegex: String = "",
    val withdrawalSample: String = "",
    val withdrawalRegex: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    // مانده‌ی دستی (به تومان)؛ null یعنی مانده از آخرین پیامک خوانده شود
    val manualBalance: Long? = null,
    val manualBalanceUpdatedAt: Long? = null
)

@Entity(tableName = "installments")
data class InstallmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String = "",
    val amount: Long = 0L,
    val firstDue: String = "",                // ISO شمسی اولین قسط "1405-10-15"
    val totalCount: Int = 1,
    val paidCount: Int = 0,
    val remindDaysBefore: Int = 1,
    val remindHour: Int = 9,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "budgets",
    indices = [Index(value = ["yearMonth", "categoryId"], unique = true)]
)
data class BudgetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val yearMonth: String = "",               // "1405-10"
    val categoryId: Long = 0L,                // 0 یعنی بودجه‌ی کل ماه
    val amount: Long = 0L
)

@Entity(tableName = "goals")
data class SavingsGoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String = "",
    val target: Long = 0L,
    val saved: Long = 0L,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "debts")
data class DebtEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String = "",
    val amount: Long = 0L,
    val direction: String = DebtDirection.OWED_TO_ME,
    val note: String = "",
    val dateJalali: String = "",
    val settled: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "shortcuts")
data class ShortcutEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val type: String = TxType.EXPENSE,
    val amount: Long = 0L,
    val note: String = "",
    val categoryId: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)
