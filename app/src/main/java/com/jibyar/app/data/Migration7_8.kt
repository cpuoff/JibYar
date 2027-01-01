package com.jibyar.app.data

/**
 * SQL خالص مهاجرت 7 → 8 (نسخه‌ی 1.6.1).
 *
 * مثل [Migration4_5]، [Migration5_6] و [Migration6_7] عمداً از اندروید جدا است تا در تست‌های JVM بررسی شود.
 * - installments: افزودن ستون nullable «logo» برای لوگوی انتخاب‌شده‌ی هر قسط/قبض
 *
 * هیچ جدول یا داده‌ای حذف نمی‌شود (بدون DROP/DELETE)؛ همه‌ی قسط‌ها، قبض‌ها، تراکنش‌ها و
 * داده‌های قبلی دست‌نخورده می‌مانند و دستور با PRAGMA table_info محافظت می‌شود.
 */
object Migration7_8 {

    const val ADD_INSTALLMENT_LOGO = "ALTER TABLE installments ADD COLUMN logo TEXT DEFAULT NULL"

    /** SQL لازم برای ارتقای اسکیما؛ فقط اگر ستون logo وجود نداشته باشد آن را اضافه می‌کند. */
    fun plan(installmentColumns: Set<String>): List<String> {
        val sql = mutableListOf<String>()
        if ("logo" !in installmentColumns) sql.add(ADD_INSTALLMENT_LOGO)
        return sql
    }
}
