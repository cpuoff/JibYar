package com.jibyar.app.core

import com.jibyar.app.data.CategoryEntity
import com.jibyar.app.data.TransactionEntity
import com.jibyar.app.data.TxType
import com.jibyar.app.data.isDeleted

/**
 * خروجی اکسل‌خوان (CSV مطابق RFC-4180) با UTF-8 BOM.
 *
 * BOM در ابتدای فایل باعث می‌شود Microsoft Excel و Google Sheets متن فارسی را
 * درست (UTF-8) باز کنند. ستون‌ها: تاریخ شمسی، ساعت، نوع، عنوان، مبلغ، مانده حساب، دسته،
 * زیردسته، بلوک/سرشماره، یادداشت، وضعیت.
 *
 * نسخه‌ی 1.5.0: ستون «عنوان» اضافه شد؛ اگر تراکنش عنوان سفارشی (title) داشته باشد
 * آن را نشان می‌دهد و در غیر این صورت خالی است. یادداشت و نام بانک دست‌نخورده می‌مانند.
 */
object CsvExporter {

    const val BOM = "\uFEFF"
    const val EOL = "\r\n"

    val HEADER: List<String> = listOf(
        "تاریخ شمسی",
        "ساعت",
        "نوع",
        "عنوان",
        "مبلغ",
        "مانده حساب",
        "دسته",
        "زیردسته",
        "بلوک/سرشماره",
        "یادداشت",
        "وضعیت"
    )

    /** یک فیلد CSV را طبق RFC-4180 امن می‌کند (کاما، گیومه و خط جدید). */
    fun escape(field: String): String {
        val needsQuote = field.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
        return if (needsQuote) "\"" + field.replace("\"", "\"\"") + "\"" else field
    }

    fun headerLine(): String = HEADER.joinToString(",") { escape(it) }

    /** نوع تراکنش به فارسی */
    fun typeLabel(type: String): String = when (type) {
        TxType.INCOME -> "واریز"
        else -> "برداشت"
    }

    /** وضعیت تراکنش به فارسی */
    fun statusLabel(tx: TransactionEntity): String = when {
        tx.isDeleted -> "حذف‌شده"
        tx.categoryId == null || tx.needsCategorization -> "دسته‌بندی‌نشده"
        else -> "فعال"
    }

    /** یک ردیف داده برای تراکنش */
    fun row(tx: TransactionEntity, categoriesById: Map<Long, CategoryEntity>): List<String> {
        val category = tx.categoryId?.let { categoriesById[it] }
        val parent = category?.parentId?.let { categoriesById[it] }
        val mainCategory = when {
            parent != null -> parent.name
            category != null -> category.name
            else -> "بدون دسته"
        }
        val subCategory = if (parent != null) category?.name ?: "" else ""
        return listOf(
            tx.dateJalali,
            Persian.timeOfDay(tx.createdAt),
            typeLabel(tx.type),
            tx.title?.trim().orEmpty(),
            tx.amount.toString(),
            tx.balanceAfter?.toString() ?: "",
            mainCategory,
            subCategory,
            tx.blockName ?: "",
            tx.note,
            statusLabel(tx)
        )
    }

    /**
     * ساخت متن کامل CSV. اگر includeDeleted=false باشد تراکنش‌های نرم-حذف‌شده
     * کنار گذاشته می‌شوند. خروجی با BOM شروع و با CRLF تمام می‌شود.
     */
    fun export(
        transactions: List<TransactionEntity>,
        categories: List<CategoryEntity>,
        includeDeleted: Boolean = false
    ): String {
        val catMap = categories.associateBy { it.id }
        val sb = StringBuilder()
        sb.append(BOM)
        sb.append(headerLine()).append(EOL)
        transactions
            .filter { includeDeleted || !it.isDeleted }
            .forEach { tx ->
                sb.append(row(tx, catMap).joinToString(",") { escape(it) }).append(EOL)
            }
        return sb.toString()
    }

    /** نام پیشنهادی فایل خروجی */
    fun fileName(periodLabel: String, today: JalaliDate = JalaliDate.today()): String =
        "jibyar-$periodLabel-${today.iso()}.csv"
}
