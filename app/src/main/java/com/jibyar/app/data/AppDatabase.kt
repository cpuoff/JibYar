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
        ShortcutEntity::class
    ],
    version = 5,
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
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
