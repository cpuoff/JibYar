package com.jibyar.app.data

/**
 * SQL خالص مهاجرت 5 → 6 (نسخه‌ی 1.5.0).
 *
 * مثل [Migration4_5] عمداً از اندروید جدا است تا در تست‌های JVM بررسی شود.
 * - transactions: افزودن ستون nullable «title» (عنوان سفارشی تراکنش)
 * - installments: افزودن ستون «kind» با پیش‌فرض 'installment' (قسط) برای جداسازی قسط‌ها از قبض‌ها
 *
 * هیچ جدول یا داده‌ای حذف نمی‌شود (بدون DROP/DELETE). ردیف‌های قدیمی سررسید بر اساس
 * عنوان‌شان با [classifyLegacy] به «قسط» یا «قبض» دسته‌بندی می‌شوند.
 */
object Migration5_6 {

    const val ADD_TX_TITLE = "ALTER TABLE transactions ADD COLUMN title TEXT DEFAULT NULL"
    const val ADD_INSTALLMENT_KIND =
        "ALTER TABLE installments ADD COLUMN kind TEXT NOT NULL DEFAULT 'installment'"

    /** کلمه‌هایی که نشان می‌دهند سررسید یک «قسط» است */
    private val INSTALLMENT_WORDS = listOf("قسط", "اقساط", "وام", "چک", "تسهیلات")

    /** کلمه‌هایی که نشان می‌دهند سررسید یک «قبض» است */
    private val BILL_WORDS = listOf(
        "قبض", "برق", "گاز", "تلفن", "اینترنت", "شارژ", "عوارض", "شهرداری",
        "مالیات", "اجاره", "بیمه", "آب"
    )

    /** SQL لازم برای ارتقای اسکیما؛ فقط ستون‌هایی را که واقعاً وجود ندارند اضافه می‌کند. */
    fun plan(transactionsColumns: Set<String>, installmentColumns: Set<String>): List<String> {
        val sql = mutableListOf<String>()
        if ("title" !in transactionsColumns) sql.add(ADD_TX_TITLE)
        if ("kind" !in installmentColumns) sql.add(ADD_INSTALLMENT_KIND)
        return sql
    }

    /**
     * دسته‌بندی خودکار سررسیدهای قدیمی (که ستون kind نداشتند):
     * - اگر عنوان کلمه‌ی قسط/وام داشته باشد → قسط
     * - وگرنه اگر کلمه‌ی قبض/آب و برق و ... داشته باشد → قبض
     * - وگرنه سررسید تک‌پرداختی (totalCount <= 1) → قبض، و چندقسطی → قسط
     */
    fun classifyLegacy(title: String, totalCount: Int): String {
        val t = title.trim()
        if (INSTALLMENT_WORDS.any { t.contains(it) }) return InstallmentKind.INSTALLMENT
        if (BILL_WORDS.any { t.contains(it) }) return InstallmentKind.BILL
        return if (totalCount <= 1) InstallmentKind.BILL else InstallmentKind.INSTALLMENT
    }

    fun kindUpdateSql(id: Long, kind: String): String =
        "UPDATE installments SET kind = '$kind' WHERE id = $id"
}
