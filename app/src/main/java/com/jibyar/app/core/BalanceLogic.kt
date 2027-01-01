package com.jibyar.app.core

import com.jibyar.app.data.SmsBlockEntity
import com.jibyar.app.data.TransactionEntity
import com.jibyar.app.data.TxType
import com.jibyar.app.data.isDeleted

/**
 * وضعیت مانده‌ی یک بلوک بانکی.
 *
 * قاعده‌ی مانده‌ی دستی (نسخه‌ی 1.7.0):
 * - اگر کاربر برای بلوک «مانده‌ی دستی» ثبت کرده باشد، همان مقدار مصوب است و در همه‌جا
 *   (کارت بلوک، جمع مانده‌ها در خانه و صفحه‌ی بلوک‌ها) نمایش داده می‌شود؛ مشروط بر اینکه
 *   پیامکی با مانده‌ی معتبر و تاریخ واقعی جدیدتر از زمان ثبت مانده‌ی دستی
 *   ([SmsBlockEntity.manualBalanceSetAt]) نیامده باشد.
 * - اگر پیامک جدیدتری با مانده‌ی معتبر بیاید، مانده‌ی جدید پیامک جایگزین می‌شود و مانده‌ی
 *   دستی خودکار برمی‌گردد روی حالت پیامکی ([hasNewerSmsThanManual] درست می‌شود).
 * - وقتی مانده‌ی دستی خالی (null) باشد، مانده از آخرین پیامک دارای مانده‌ی همان بلوک
 *   (بر اساس نام بلوک) خوانده می‌شود.
 */
data class BlockBalance(
    val effective: Long?,
    val manual: Long?,
    val auto: Long?,
    val manualUpdatedAt: Long?,
    val latestSmsBalanceAt: Long?,
    val hasNewerSmsThanManual: Boolean
) {
    val isManual: Boolean get() = manual != null
}

object BalanceLogic {

    const val SOURCE_SMS = "sms"

    fun latestSmsBalance(transactions: List<TransactionEntity>, blockName: String): Long? =
        latestSmsTransaction(transactions, blockName)?.balanceAfter

    fun latestSmsBalanceAt(transactions: List<TransactionEntity>, blockName: String): Long? =
        latestSmsTransaction(transactions, blockName)?.createdAt

    private fun latestSmsTransaction(transactions: List<TransactionEntity>, blockName: String): TransactionEntity? {
        if (blockName.isBlank()) return null
        return transactions.asSequence()
            .filter {
                // تراکنش‌های نرم-حذف‌شده در محاسبه‌ی مانده هیچ نقشی ندارند
                !it.isDeleted &&
                    it.source == SOURCE_SMS &&
                    it.blockName == blockName &&
                    it.balanceAfter != null
            }
            .maxByOrNull { it.createdAt }
    }

    /**
     * آیا پیامک دارای مانده‌ی معتبری جدیدتر از زمان ثبت مانده‌ی دستی آمده است؟
     * در این صورت مانده‌ی دستی باید خودکار کنار برود و مانده‌ی پیامک ملاک شود.
     */
    fun shouldAutoReturnToSms(
        manualBalance: Long?,
        manualSetAt: Long?,
        latestSmsBalance: Long?,
        latestSmsAt: Long?
    ): Boolean = manualBalance != null &&
        manualSetAt != null &&
        latestSmsBalance != null &&
        latestSmsAt != null &&
        latestSmsAt > manualSetAt

    /** زمان ثبت مانده‌ی دستی؛ برای ردیف‌های قدیمی که فقط manualBalanceUpdatedAt دارند از آن استفاده می‌شود. */
    fun manualSetAt(block: SmsBlockEntity): Long? = block.manualBalanceSetAt ?: block.manualBalanceUpdatedAt

    fun resolve(block: SmsBlockEntity, transactions: List<TransactionEntity>): BlockBalance {
        val latest = latestSmsTransaction(transactions, block.name)
        val auto = latest?.balanceAfter
        val autoAt = latest?.createdAt
        val manualAt = manualSetAt(block)
        val autoReturned = shouldAutoReturnToSms(block.manualBalance, manualAt, auto, autoAt)
        val activeManual = if (autoReturned) null else block.manualBalance
        return BlockBalance(
            effective = activeManual ?: auto,
            manual = activeManual,
            auto = auto,
            manualUpdatedAt = if (activeManual != null) manualAt else null,
            latestSmsBalanceAt = autoAt,
            hasNewerSmsThanManual = autoReturned
        )
    }

    /** جمع مانده‌ی مؤثر همه‌ی بلوک‌هایی که مانده دارند؛ اگر هیچ‌کدام مانده ندارند null. */
    fun totalBalance(blocks: List<SmsBlockEntity>, transactions: List<TransactionEntity>): Long? {
        val values = blocks.mapNotNull { resolve(it, transactions).effective }
        return if (values.isEmpty()) null else values.sum()
    }

    fun manualBalanceCount(blocks: List<SmsBlockEntity>): Int =
        blocks.count { it.manualBalance != null }
}

/** فیلترهای صفحه‌ی «همه‌ی پیامک‌های شناسایی‌شده» */
enum class SmsTxFilter(val label: String) {
    ALL("همه"),
    UNCATEGORIZED("دسته‌بندی‌نشده"),
    CATEGORIZED("دسته‌بندی‌شده"),
    DELETED("حذف‌شده"),
    WITHDRAWAL("برداشت"),
    DEPOSIT("واریز")
}

object SmsRecognizedFilter {

    /**
     * فهرست تراکنش‌های ساخته‌شده از پیامک، مرتب‌شده از جدیدترین به قدیمی‌ترین بر اساس زمان واقعی پیامک.
     *
     * قاعده‌ی حذف نرم:
     * - همه‌ی فیلترهای عادی تراکنش‌های حذف‌شده (`deletedAt != null`) را نشان نمی‌دهند.
     * - فقط فیلتر [SmsTxFilter.DELETED] همان‌ها را برمی‌گرداند تا کاربر بتواند بازگردانی کند.
     */
    fun apply(
        transactions: List<TransactionEntity>,
        filter: SmsTxFilter = SmsTxFilter.ALL,
        blockName: String? = null
    ): List<TransactionEntity> {
        return transactions.asSequence()
            .filter { it.source == BalanceLogic.SOURCE_SMS }
            .filter { blockName == null || it.blockName == blockName }
            .filter { tx ->
                when (filter) {
                    SmsTxFilter.DELETED -> tx.isDeleted
                    SmsTxFilter.ALL -> !tx.isDeleted
                    SmsTxFilter.UNCATEGORIZED -> !tx.isDeleted && tx.categoryId == null
                    SmsTxFilter.CATEGORIZED -> !tx.isDeleted && tx.categoryId != null
                    SmsTxFilter.WITHDRAWAL -> !tx.isDeleted && tx.type == TxType.EXPENSE
                    SmsTxFilter.DEPOSIT -> !tx.isDeleted && tx.type == TxType.INCOME
                }
            }
            .sortedByDescending { it.createdAt }
            .toList()
    }

    /** تعداد کل پیامک‌های شناسایی‌شده (هم حذف‌نشده و هم حذف‌شده) برای شمارنده‌ی صفحه. */
    fun totalCount(transactions: List<TransactionEntity>): Int =
        transactions.count { it.source == BalanceLogic.SOURCE_SMS }

    /** تعداد تراکنش‌های پیامکی فعال که هنوز دسته‌بندی نشده‌اند (برای بنر خانه). */
    fun pendingCategorizationCount(transactions: List<TransactionEntity>): Int =
        transactions.count { it.source == BalanceLogic.SOURCE_SMS && !it.isDeleted && it.needsCategorization }

    /** نام بلوک‌هایی که در فهرست داده‌شده پیامک شناسایی‌شده دارند (به‌ترتیب الفبا). */
    fun blockNames(transactions: List<TransactionEntity>): List<String> =
        transactions.asSequence()
            .filter { it.source == BalanceLogic.SOURCE_SMS }
            .mapNotNull { it.blockName?.takeIf { name -> name.isNotBlank() } }
            .distinct()
            .sorted()
            .toList()
}
