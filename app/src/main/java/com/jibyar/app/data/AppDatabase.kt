package com.jibyar.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

class Converters {
    @TypeConverter
    fun stringListToString(value: List<String>?): String = value?.joinToString("\n") ?: ""

    @TypeConverter
    fun stringToStringList(value: String?): List<String> {
        if (value.isNullOrBlank()) return emptyList()
        return value.split("\n").map { it.trim() }.filter { it.isNotEmpty() }
    }
}

@Database(
    entities = [
        TransactionEntity::class,
        CategoryEntity::class,
        SmsBlockEntity::class,
        InstallmentEntity::class,
        MonthBudgetEntity::class,
        BudgetEntity::class,
        SavingsGoalEntity::class,
        DebtEntity::class,
        CheckEntity::class,
        FinancialNoteEntity::class,
        CategoryRuleEntity::class,
        ShortcutEntity::class,
        AssetEntity::class,
        CachedRateEntity::class
    ],
    version = 9,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun dao(): JibYarDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        /**
         * مهاجرت نسخه‌ی 1 به 2: حفظ کامل داده‌های کاربر!
         * ستون sortOrder در جدول دسته‌ها تضمین می‌شود (اگر در نسخه‌ی قبلی نبود اضافه می‌شود)
         * و اگر همه‌ی دسته‌ها sortOrder صفر داشتند، ترتیب اولیه بر اساس id مرتب می‌شود.
         */
        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                var hasSortOrder = false
                db.query("PRAGMA table_info(categories)").use { cursor ->
                    val nameIndex = cursor.getColumnIndex("name")
                    while (cursor.moveToNext()) {
                        if (nameIndex >= 0 && cursor.getString(nameIndex) == "sortOrder") {
                            hasSortOrder = true
                        }
                    }
                }
                if (!hasSortOrder) {
                    db.execSQL("ALTER TABLE categories ADD COLUMN sortOrder INTEGER NOT NULL DEFAULT 0")
                }
                var nonZero = 0
                db.query("SELECT COUNT(*) FROM categories WHERE sortOrder != 0").use { cursor ->
                    if (cursor.moveToFirst()) nonZero = cursor.getInt(0)
                }
                if (nonZero == 0) {
                    db.execSQL("UPDATE categories SET sortOrder = id")
                }
            }
        }

        /**
         * مهاجرت نسخه‌ی 2 به 3: افزودن دو ستون nullable برای مانده‌ی دستی هر بلوک پیامک.
         * همه‌ی بلوک‌ها، تراکنش‌ها، دسته‌ها و سررسیدها دست‌نخورده می‌مانند.
         */
        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val columns = mutableSetOf<String>()
                db.query("PRAGMA table_info(sms_blocks)").use { cursor ->
                    val nameIndex = cursor.getColumnIndex("name")
                    while (cursor.moveToNext()) {
                        if (nameIndex >= 0) columns.add(cursor.getString(nameIndex))
                    }
                }
                if ("manualBalance" !in columns) {
                    db.execSQL("ALTER TABLE sms_blocks ADD COLUMN manualBalance INTEGER")
                }
                if ("manualBalanceUpdatedAt" !in columns) {
                    db.execSQL("ALTER TABLE sms_blocks ADD COLUMN manualBalanceUpdatedAt INTEGER")
                }
            }
        }

        /**
         * مهاجرت نسخه‌ی 3 به 4: افزودن ستون nullable «deletedAt» برای حذف نرم تراکنش‌ها.
         * هیچ جدول/داده‌ای پاک نمی‌شود (بدون destructive migration).
         */
        val MIGRATION_3_4: Migration = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val columns = mutableSetOf<String>()
                db.query("PRAGMA table_info(transactions)").use { cursor ->
                    val nameIndex = cursor.getColumnIndex("name")
                    while (cursor.moveToNext()) {
                        if (nameIndex >= 0) columns.add(cursor.getString(nameIndex))
                    }
                }
                if ("deletedAt" !in columns) {
                    db.execSQL("ALTER TABLE transactions ADD COLUMN deletedAt INTEGER DEFAULT NULL")
                }
            }
        }

        /**
         * مهاجرت نسخه‌ی 4 به 5 (نسخه‌ی 1.4.0): حفظ کامل داده‌های کاربر!
         * - transactions: افزودن receiptPath (عکس رسید)
         * - categories: افزودن parentId (زیردسته‌بندی)
         * - debts: افزودن paidAmount / isCredit / dueTimestamp / status + پرکردن از روی داده‌ی قدیمی
         * - جدول‌های جدید: checks، financial_notes، budget_plans، category_rules
         * - انتقال بودجه‌های ماهانه‌ی قدیمی به budget_plans
         * همه‌چیز با PRAGMA table_info و CREATE TABLE IF NOT EXISTS محافظت می‌شود.
         */
        val MIGRATION_4_5: Migration = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val statements = Migration4_5.plan(
                    txColumns = tableColumns(db, "transactions"),
                    categoryColumns = tableColumns(db, "categories"),
                    debtColumns = tableColumns(db, "debts")
                )
                statements.forEach { db.execSQL(it) }
            }
        }

        /**
         * مهاجرت نسخه‌ی 5 به 6 (نسخه‌ی 1.5.0): حفظ کامل داده‌های کاربر!
         * - transactions: افزودن title (عنوان سفارشی تراکنش)
         * - installments: افزودن kind (قسط/bill) و دسته‌بندی خودکار ردیف‌های قدیمی
         */
        val MIGRATION_5_6: Migration = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val statements = Migration5_6.plan(
                    transactionsColumns = tableColumns(db, "transactions"),
                    installmentColumns = tableColumns(db, "installments")
                )
                statements.forEach { db.execSQL(it) }

                // ردیف‌های قدیمی سررسید: قسط یا قبض؟ (بر اساس عنوان و تعداد)
                val legacy = mutableListOf<Pair<Long, String>>()
                try {
                    db.query("SELECT id, title, totalCount FROM installments").use { cursor ->
                        val idIdx = cursor.getColumnIndex("id")
                        val titleIdx = cursor.getColumnIndex("title")
                        val countIdx = cursor.getColumnIndex("totalCount")
                        while (cursor.moveToNext()) {
                            if (idIdx < 0) continue
                            val id = cursor.getLong(idIdx)
                            val title = if (titleIdx >= 0) cursor.getString(titleIdx) ?: "" else ""
                            val count = if (countIdx >= 0) cursor.getInt(countIdx) else 1
                            val kind = Migration5_6.classifyLegacy(title, count)
                            if (kind != InstallmentKind.INSTALLMENT) legacy.add(id to kind)
                        }
                    }
                } catch (e: Exception) {
                    // جدول سررسیدها وجود ندارد؛ چیزی برای دسته‌بندی نیست
                }
                legacy.forEach { (id, kind) ->
                    db.execSQL(Migration5_6.kindUpdateSql(id, kind))
                }
            }
        }

        /**
         * مهاجرت نسخه‌ی 6 به 7 (نسخه‌ی 1.6.0): حفظ کامل داده‌های کاربر!
         * - جدول‌های جدید assets و cached_rates (دارایی‌ها و کش نرخ‌ها)
         * - categories: افزودن color (رنگ اختیاری دسته)
         * - sms_blocks: افزودن bankLogo (لوگوی دستی بانک)
         * همه‌چیز با PRAGMA table_info و CREATE TABLE IF NOT EXISTS و بدون DROP/DELETE.
         */
        val MIGRATION_6_7: Migration = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val statements = Migration6_7.plan(
                    categoryColumns = tableColumns(db, "categories"),
                    smsBlockColumns = tableColumns(db, "sms_blocks")
                )
                statements.forEach { db.execSQL(it) }
            }
        }

        /**
         * مهاجرت نسخه‌ی 7 به 8 (نسخه‌ی 1.6.1): حفظ کامل داده‌های کاربر!
         * - installments: افزودن ستون nullable «logo» برای لوگوی انتخابی قسط/قبض
         * با PRAGMA table_info و ALTER TABLE و بدون DROP/DELETE.
         */
        val MIGRATION_7_8: Migration = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                Migration7_8.plan(tableColumns(db, "installments")).forEach { db.execSQL(it) }
            }
        }

        /**
         * مهاجرت نسخه‌ی 8 به 9 (نسخه‌ی 1.7.0): حفظ کامل داده‌های کاربر!
         * - sms_blocks: افزودن ستون nullable «manualBalanceSetAt» برای برگشت خودکار مانده‌ی دستی
         *   به پیامک جدیدتر + پرکردن زمان ثبت مانده‌های دستی قدیمی.
         * با PRAGMA table_info و بدون هیچ DROP/DELETE.
         */
        val MIGRATION_8_9: Migration = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                Migration8_9.plan(tableColumns(db, "sms_blocks"), System.currentTimeMillis())
                    .forEach { db.execSQL(it) }
            }
        }

        private fun tableColumns(db: SupportSQLiteDatabase, table: String): Set<String> {
            val columns = mutableSetOf<String>()
            try {
                db.query("PRAGMA table_info($table)").use { cursor ->
                    val nameIndex = cursor.getColumnIndex("name")
                    while (cursor.moveToNext()) {
                        if (nameIndex >= 0) cursor.getString(nameIndex)?.let { columns.add(it) }
                    }
                }
            } catch (e: Exception) {
                // جدول وجود ندارد؛ لیست خالی برمی‌گردد
            }
            return columns
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "jibyar.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
