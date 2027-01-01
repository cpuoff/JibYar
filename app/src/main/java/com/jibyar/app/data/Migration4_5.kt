package com.jibyar.app.data

/**
 * SQL خالص مهاجرت 4 → 5 (نسخه‌ی 1.4.0).
 *
 * این کلاس عمداً از اندروید جدا است تا در تست‌های JVM هم بتوان درستی دستورها را
 * بررسی کرد. `AppDatabase.MIGRATION_4_5` ابتدا ستون‌های فعلی جدول‌ها را با
 * `PRAGMA table_info` می‌خواند و بعد همین دستورها را اجرا می‌کند.
 *
 * هیچ جدول یا داده‌ای حذف نمی‌شود: فقط ستون‌های nullable اضافه می‌شوند،
 * جدول‌های جدید با IF NOT EXISTS ساخته می‌شوند و بودجه‌های قدیمی به بودجه‌های
 * جدید کپی می‌شوند.
 */
object Migration4_5 {

    val CREATE_CHECKS = """
        CREATE TABLE IF NOT EXISTS checks (
            id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            checkNumber TEXT NOT NULL,
            counterparty TEXT NOT NULL,
            amount INTEGER NOT NULL,
            isOutgoing INTEGER NOT NULL,
            dueTimestamp INTEGER NOT NULL,
            note TEXT NOT NULL,
            status TEXT NOT NULL,
            remindDaysBefore INTEGER NOT NULL,
            createdAt INTEGER NOT NULL
        )
    """.trimIndent()

    val CREATE_FINANCIAL_NOTES = """
        CREATE TABLE IF NOT EXISTS financial_notes (
            id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            title TEXT NOT NULL,
            amount INTEGER,
            dueTimestamp INTEGER,
            isDone INTEGER NOT NULL,
            createdAt INTEGER NOT NULL
        )
    """.trimIndent()

    val CREATE_BUDGET_PLANS = """
        CREATE TABLE IF NOT EXISTS budget_plans (
            id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            name TEXT NOT NULL,
            limitAmount INTEGER NOT NULL,
            categoryIdsCsv TEXT NOT NULL,
            warnPercent INTEGER NOT NULL,
            period TEXT NOT NULL,
            enabled INTEGER NOT NULL,
            createdAt INTEGER NOT NULL
        )
    """.trimIndent()

    val CREATE_CATEGORY_RULES = """
        CREATE TABLE IF NOT EXISTS category_rules (
            id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            keyword TEXT NOT NULL,
            categoryId INTEGER NOT NULL,
            priority INTEGER NOT NULL,
            enabled INTEGER NOT NULL
        )
    """.trimIndent()

    /** پرکردن ستون‌های جدید جدول debts از روی داده‌های قدیمی */
    val BACKFILL_DEBTS = """
        UPDATE debts SET
            isCredit = CASE WHEN direction = 'owedToMe' THEN 1 ELSE 0 END,
            status = CASE WHEN settled = 1 THEN 'SETTLED' ELSE 'OPEN' END,
            paidAmount = CASE WHEN settled = 1 THEN amount ELSE 0 END
    """.trimIndent()

    /** انتقال بودجه‌های ماهانه‌ی قدیمی (آخرین ماه هر دسته) به بودجه‌های جدید */
    val MIGRATE_LEGACY_BUDGETS = """
        INSERT INTO budget_plans (name, limitAmount, categoryIdsCsv, warnPercent, period, enabled, createdAt)
        SELECT
            CASE WHEN b.categoryId = 0 THEN 'بودجه کل ماه'
                 ELSE COALESCE((SELECT c.name FROM categories c WHERE c.id = b.categoryId LIMIT 1), 'دسته ' || b.categoryId)
            END,
            b.amount,
            CASE WHEN b.categoryId = 0 THEN '' ELSE CAST(b.categoryId AS TEXT) END,
            80,
            'MONTHLY',
            1,
            CAST(strftime('%s','now') AS INTEGER) * 1000
        FROM budgets b
        WHERE b.amount > 0
          AND b.yearMonth = (SELECT MAX(b2.yearMonth) FROM budgets b2 WHERE b2.categoryId = b.categoryId)
          AND NOT EXISTS (
              SELECT 1 FROM budget_plans bp WHERE bp.categoryIdsCsv = CASE WHEN b.categoryId = 0 THEN '' ELSE CAST(b.categoryId AS TEXT) END
          )
    """.trimIndent()

    /**
     * فهرست دستورهای لازم برای مهاجرت.
     * @param txColumns ستون‌های فعلی جدول transactions
     * @param categoryColumns ستون‌های فعلی جدول categories
     * @param debtColumns ستون‌های فعلی جدول debts
     */
    fun plan(
        txColumns: Set<String>,
        categoryColumns: Set<String>,
        debtColumns: Set<String>
    ): List<String> {
        val statements = mutableListOf<String>()

        if ("receiptPath" !in txColumns) {
            statements.add("ALTER TABLE transactions ADD COLUMN receiptPath TEXT DEFAULT NULL")
        }
        if ("parentId" !in categoryColumns) {
            statements.add("ALTER TABLE categories ADD COLUMN parentId INTEGER DEFAULT NULL")
        }
        if ("paidAmount" !in debtColumns) {
            statements.add("ALTER TABLE debts ADD COLUMN paidAmount INTEGER NOT NULL DEFAULT 0")
        }
        if ("isCredit" !in debtColumns) {
            statements.add("ALTER TABLE debts ADD COLUMN isCredit INTEGER NOT NULL DEFAULT 1")
        }
        if ("dueTimestamp" !in debtColumns) {
            statements.add("ALTER TABLE debts ADD COLUMN dueTimestamp INTEGER DEFAULT NULL")
        }
        if ("status" !in debtColumns) {
            statements.add("ALTER TABLE debts ADD COLUMN status TEXT NOT NULL DEFAULT 'OPEN'")
        }

        statements.add(CREATE_CHECKS)
        statements.add(CREATE_FINANCIAL_NOTES)
        statements.add(CREATE_BUDGET_PLANS)
        statements.add(CREATE_CATEGORY_RULES)
        statements.add(BACKFILL_DEBTS)
        statements.add(MIGRATE_LEGACY_BUDGETS)
        return statements
    }
}
