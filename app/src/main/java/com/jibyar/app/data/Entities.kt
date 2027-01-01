package com.jibyar.app.data

import androidx.room.ColumnInfo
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

object DebtStatus {
    const val OPEN = "OPEN"           // تسویه‌نشده
    const val PARTIAL = "PARTIAL"     // پرداخت جزئی
    const val SETTLED = "SETTLED"     // تسویه‌شده
}

object CheckStatus {
    const val PENDING = "PENDING"     // در جریان
    const val CLEARED = "CLEARED"     // پاس‌شده
    const val BOUNCED = "BOUNCED"     // برگشتی
}

object BudgetPeriod {
    const val MONTHLY = "MONTHLY"
}

/** نوع سررسید در جدول installments (نسخه‌ی 1.5.0): قسط یا قبض */
object InstallmentKind {
    const val INSTALLMENT = "installment" // قسط
    const val BILL = "bill"               // قبض

    fun normalized(kind: String?): String = if (kind == BILL) BILL else INSTALLMENT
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
    val deletedAt: Long? = null,
    // پیوست عکس رسید محلی (نسخه‌ی 1.4.0): مسیر نسبی داخل filesDir/receipts یا null
    val receiptPath: String? = null,
    // نام/عنوان سفارشی تراکنش (نسخه‌ی 1.5.0): اگر غیرخالی باشد، اولویت نمایش با همین عنوان است
    // و متن اصلی پیامک و نام بانک دست‌نخورده باقی می‌مانند.
    val title: String? = null
)

/** عنوان سفارشی تمیز یا null اگر خالی/فقط فاصله باشد */
val TransactionEntity.customTitle: String?
    get() = title?.trim()?.takeIf { it.isNotEmpty() }

/** آیا این تراکنش نرم-حذف شده است؟ */
val TransactionEntity.isDeleted: Boolean get() = deletedAt != null

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String = "",
    val icon: String = "sparkle",
    val sortOrder: Int = 0,
    // زیردسته‌بندی نامحدود (نسخه‌ی 1.4.0): null یعنی دسته‌ی اصلی
    val parentId: Long? = null,
    // رنگ اختیاری دسته (نسخه‌ی 1.6.0) — کد HEX مثل "#E07A8E"؛ null یعنی رنگ از روی آیکون حساب شود
    val color: String? = null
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
    val manualBalanceUpdatedAt: Long? = null,
    // زمان ثبت مانده‌ی دستی (نسخه‌ی 1.7.0): اگر پیامک دارای مانده‌ی جدیدتر از این زمان برسد،
    // مانده‌ی پیامک جایگزین می‌شود و مانده‌ی دستی خودکار برمی‌گردد به حالت پیامکی.
    val manualBalanceSetAt: Long? = null,
    // انتخاب دستی لوگوی بانک/سرویس (نسخه‌ی 1.6.0)؛ null یعنی تشخیص خودکار از نام و فرستنده
    val bankLogo: String? = null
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
    val createdAt: Long = System.currentTimeMillis(),
    // قسط یا قبض (نسخه‌ی 1.5.0)؛ ردیف‌های قدیمی در مهاجرت 5→6 دسته‌بندی می‌شوند
    @ColumnInfo(defaultValue = "installment")
    val kind: String = InstallmentKind.INSTALLMENT,
    // لوگوی انتخابی قسط/قبض (نسخه‌ی 1.6.1)؛ null یعنی تشخیص خودکار از روی عنوان
    val logo: String? = null
)

/**
 * بودجه‌ی ماهانه‌ی قدیمی (نسخه‌های 1.0 تا 1.3) — جدولش دست‌نخورده می‌ماند تا داده‌های
 * قبلی و پشتیبان‌های قدیمی از بین نروند؛ صفحه‌ی بودجه‌ی 1.4.0 از [BudgetEntity] استفاده می‌کند
 * و در مهاجرت 4→5، بودجه‌های قدیمی به بودجه‌های جدید منتقل می‌شوند.
 */
@Entity(
    tableName = "budgets",
    indices = [Index(value = ["yearMonth", "categoryId"], unique = true)]
)
data class MonthBudgetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val yearMonth: String = "",               // "1405-10"
    val categoryId: Long = 0L,                // 0 یعنی بودجه‌ی کل ماه
    val amount: Long = 0L
)

/**
 * بودجه‌بندی پیشرفته (نسخه‌ی 1.4.0):
 * - [categoryIdsCsv] خالی یعنی «همه‌ی هزینه‌ها»؛ می‌تواند یک دسته، چند دسته‌ی منتخب یا دسته‌ی والد باشد.
 * - هشدار در درصد [warnPercent] (پیش‌فرض 80) و عبور از 100٪ قرمز می‌شود.
 */
@Entity(tableName = "budget_plans")
data class BudgetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String = "",
    val limitAmount: Long = 0L,
    val categoryIdsCsv: String = "",
    val warnPercent: Int = 80,
    val period: String = BudgetPeriod.MONTHLY,
    val enabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "goals")
data class SavingsGoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String = "",
    val target: Long = 0L,
    val saved: Long = 0L,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * طلب و بدهی (نسخه‌ی 1.4.0 — توسعه‌ی همان جدول debts):
 * [title] همان نام طرف حساب، [direction] برای سازگاری قدیمی، و [isCredit] = طلب از دیگران.
 * [paidAmount] پرداخت جزئی را نگه می‌دارد و [status] یکی از DebtStatusهاست.
 */
@Entity(tableName = "debts")
data class DebtEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String = "",
    val amount: Long = 0L,
    val direction: String = DebtDirection.OWED_TO_ME,
    val note: String = "",
    val dateJalali: String = "",
    val settled: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val paidAmount: Long = 0L,
    val isCredit: Boolean = true,
    val dueTimestamp: Long? = null,
    val status: String = DebtStatus.OPEN
) {
    /** نام طرف حساب (نام جایگزین خوانا برای title) */
    val personName: String get() = title
}

/** چک‌های پرداختی/دریافتی (نسخه‌ی 1.4.0) */
@Entity(tableName = "checks")
data class CheckEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val checkNumber: String = "",             // شماره چک / صیاد (اختیاری)
    val counterparty: String = "",            // گیرنده یا پرداخت‌کننده
    val amount: Long = 0L,
    val isOutgoing: Boolean = true,           // true = چک پرداختی من
    val dueTimestamp: Long = System.currentTimeMillis(),
    val note: String = "",
    val status: String = CheckStatus.PENDING, // PENDING | CLEARED | BOUNCED
    val remindDaysBefore: Int = 2,
    val createdAt: Long = System.currentTimeMillis()
)

/** یادداشت‌ها و کارهای مالی (اجاره، قبض، خرید مهم و ...) — نسخه‌ی 1.4.0 */
@Entity(tableName = "financial_notes")
data class FinancialNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String = "",
    val amount: Long? = null,
    val dueTimestamp: Long? = null,
    val isDone: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

/** قانون حدس هوشمند دسته‌بندی (نسخه‌ی 1.4.0) */
@Entity(tableName = "category_rules")
data class CategoryRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val keyword: String = "",
    val categoryId: Long = 0L,
    val priority: Int = 0,
    val enabled: Boolean = true
)

/**
 * دارایی‌های کاربر (نسخه‌ی 1.6.0): ارز، طلا، سکه و کریپتو.
 * [code] یکی از کدهای کاتالوگ نرخ (مثل USD / Gold18 / BTC)، [quantity] مقدار اعشاری،
 * [buyPriceToman] میانگین قیمت خرید هر واحد به تومان (اختیاری) و [note] یادداشت دلخواه.
 */
@Entity(tableName = "assets")
data class AssetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val code: String = "",
    val quantity: Double = 0.0,
    val buyPriceToman: Long? = null,
    val note: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * کش آخرین نرخ‌های بازار (نسخه‌ی 1.6.0) برای نمایش آفلاین.
 * [priceRaw] عدد خام دریافتی، [priceToman] قیمت هر واحد به تومان،
 * [unit] واحد نمایش (مثلاً گرم / سکه / واحد) و [changePercent] درصد تغییر روزانه.
 * ردیف‌های [isManual] = true نرخ دستی کاربر هستند و با به‌روزرسانی لحظه‌ای بازنویسی نمی‌شوند.
 */
@Entity(tableName = "cached_rates")
data class CachedRateEntity(
    @PrimaryKey val code: String = "",
    val nameFa: String = "",
    val priceRaw: Double = 0.0,
    val priceToman: Long = 0L,
    val unit: String = "",
    val changePercent: Double? = null,
    val updatedAt: Long = 0L,
    val isManual: Boolean = false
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
