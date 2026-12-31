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
        BudgetEntity::class,
        SavingsGoalEntity::class,
        DebtEntity::class,
        ShortcutEntity::class
    ],
    version = 2,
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

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "jibyar.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
