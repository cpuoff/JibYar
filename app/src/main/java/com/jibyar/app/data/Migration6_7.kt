package com.jibyar.app.data

/**
 * SQL خالص مهاجرت 6 → 7 (نسخه‌ی 1.6.0).
 *
 * مثل [Migration4_5] و [Migration5_6] عمداً از اندروید جدا است تا در تست‌های JVM بررسی شود.
 * - جدول‌های جدید assets و cached_rates با CREATE TABLE IF NOT EXISTS
 * - categories: افزودن ستون nullable «color» برای رنگ اختیاری دسته
 * - sms_blocks: افزودن ستون nullable «bankLogo» برای انتخاب دستی لوگوی بانک
 *
 * هیچ جدول یا داده‌ای حذف نمی‌شود (بدون DROP/DELETE)؛ همه‌ی تراکنش‌ها و داده‌های قبلی
 * دست‌نخورده می‌مانند و همه‌ی دستورها با PRAGMA table_info محافظت می‌شوند.
 */
object Migration6_7 {

    const val CREATE_ASSETS =
        "CREATE TABLE IF NOT EXISTS assets (" +
            "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
            "code TEXT NOT NULL, " +
            "quantity REAL NOT NULL, " +
            "buyPriceToman INTEGER, " +
            "note TEXT NOT NULL, " +
            "updatedAt INTEGER NOT NULL)"

    const val CREATE_CACHED_RATES =
        "CREATE TABLE IF NOT EXISTS cached_rates (" +
            "code TEXT NOT NULL, " +
            "nameFa TEXT NOT NULL, " +
            "priceRaw REAL NOT NULL, " +
            "priceToman INTEGER NOT NULL, " +
            "unit TEXT NOT NULL, " +
            "changePercent REAL, " +
            "updatedAt INTEGER NOT NULL, " +
            "isManual INTEGER NOT NULL, " +
            "PRIMARY KEY(code))"

    const val ADD_CATEGORY_COLOR = "ALTER TABLE categories ADD COLUMN color TEXT DEFAULT NULL"
    const val ADD_BLOCK_BANK_LOGO = "ALTER TABLE sms_blocks ADD COLUMN bankLogo TEXT DEFAULT NULL"

    /** SQL لازم برای ارتقای اسکیما؛ فقط ستون‌هایی را که واقعاً وجود ندارند اضافه می‌کند. */
    fun plan(categoryColumns: Set<String>, smsBlockColumns: Set<String>): List<String> {
        val sql = mutableListOf<String>()
        sql.add(CREATE_ASSETS)
        sql.add(CREATE_CACHED_RATES)
        if ("color" !in categoryColumns) sql.add(ADD_CATEGORY_COLOR)
        if ("bankLogo" !in smsBlockColumns) sql.add(ADD_BLOCK_BANK_LOGO)
        return sql
    }
}
