package com.jibyar.app.data

/**
 * SQL خالص مهاجرت 8 → 9 (نسخه‌ی 1.7.0).
 *
 * مثل [Migration4_5]، [Migration5_6]، [Migration6_7] و [Migration7_8] عمداً از اندروید جدا است
 * تا در تست‌های JVM بررسی شود.
 * - sms_blocks: افزودن ستون nullable «manualBalanceSetAt» (زمان ثبت مانده‌ی دستی)
 * - برای رکوردهای قدیمی که مانده‌ی دستی دارند و ستون تازه‌شان خالی است، زمان ثبت از
 *   manualBalanceUpdatedAt (یا زمان فعلی اگر آن هم نبود) پر می‌شود تا قاعده‌ی «پیامک جدیدتر
 *   از مانده‌ی دستی، مانده را برمی‌گرداند به پیامک» برای داده‌های قبلی هم کار کند.
 *
 * هیچ جدول یا داده‌ای حذف نمی‌شود (بدون DROP/DELETE)؛ همه‌ی بلوک‌ها، تراکنش‌ها، دسته‌ها و
 * داده‌های قبلی دست‌نخورده می‌مانند و دستور با PRAGMA table_info محافظت می‌شود.
 */
object Migration8_9 {

    const val ADD_MANUAL_BALANCE_SET_AT =
        "ALTER TABLE sms_blocks ADD COLUMN manualBalanceSetAt INTEGER DEFAULT NULL"

    /** پرکردن زمان ثبت برای مانده‌های دستی قدیمی (فقط ردیف‌هایی که مقدار دارند و زمانشان خالی است). */
    fun backfillManualBalanceSetAt(nowMillis: Long): String =
        "UPDATE sms_blocks SET manualBalanceSetAt = COALESCE(manualBalanceUpdatedAt, $nowMillis) " +
            "WHERE manualBalance IS NOT NULL AND manualBalanceSetAt IS NULL"

    /**
     * SQL لازم برای ارتقای اسکیما:
     * - اگر ستون manualBalanceSetAt وجود نداشته باشد آن را اضافه می‌کند.
     * - سپس زمان ثبت مانده‌های دستی قدیمی را پر می‌کند (بدون تغییر در مقدار مانده).
     */
    fun plan(smsBlockColumns: Set<String>, nowMillis: Long): List<String> {
        val sql = mutableListOf<String>()
        if ("manualBalanceSetAt" !in smsBlockColumns) sql.add(ADD_MANUAL_BALANCE_SET_AT)
        sql.add(backfillManualBalanceSetAt(nowMillis))
        return sql
    }
}
