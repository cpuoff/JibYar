package com.jibyar.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters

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
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun dao(): JibYarDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "jibyar.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
