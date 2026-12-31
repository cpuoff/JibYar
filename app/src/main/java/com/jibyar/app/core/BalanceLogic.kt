package com.jibyar.app.core

import com.jibyar.app.data.SmsBlockEntity
import com.jibyar.app.data.TransactionEntity
import com.jibyar.app.data.TxType

/**
 * وضعیت مانده‌ی یک بلوک بانکی.
 *
 * قاعده‌ی مانده‌ی دستی (نسخه‌ی 1.2.0):
 * - اگر کاربر برای بلوک «مانده‌ی دستی» ثبت کرده باشد، همان مقدار مصوب است و در همه‌جا
 *   (کارت بلوک، جمع مانده‌ها در خانه و صفحه‌ی بلوک‌ها) نمایش داده می‌شود.
 * - تا وقتی مانده‌ی دستی پاک نشود، پیامک‌های جدیدتر آن را بازنویسی نمی‌کنند؛ اما اگر
 *   پیامک جدیدتری با مانده آمده باشد، [hasNewerSmsThanManual] درست می‌شود تا در دیالوگ
 *   به کاربر نشان دهیم می‌تواند «برگشت به مانده خودکار پیامک» را بزند.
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
                it.source == SOURCE_SMS &&
                    it.blockName == blockName &&
                    it.balanceAfter != null
            }
            .maxByOrNull { it.createdAt }
    }

    fun resolve(block: SmsBlockEntity, transactions: List<TransactionEntity>): BlockBalance {
        val latest = latestSmsTransaction(transactions, block.name)
        val auto = latest?.balanceAfter
        val autoAt = latest?.createdAt
        val manualAt = block.manualBalanceUpdatedAt
        return BlockBalance(
            effective = block.manualBalance ?: auto,
            manual = block.manualBalance,
            auto = auto,
            manualUpdatedAt = manualAt,
            latestSmsBalanceAt = autoAt,
            hasNewerSmsThanManual = block.manualBalance != null &&
                autoAt != null && manualAt != null && autoAt > manualAt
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
    WITHDRAWAL("برداشت"),
    DEPOSIT("واریز")
}

object SmsRecognizedFilter {

    /**
     * فهرست همه‌ی تراکنش‌هایی که از پیامک ساخته شده‌اند (دسته‌بندی‌شده و نشده)،
     * مرتب‌شده از جدیدترین به قدیمی‌ترین بر اساس زمان واقعی پیامک (createdAt).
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
                    SmsTxFilter.ALL -> true
                    SmsTxFilter.UNCATEGORIZED -> tx.needsCategorization || tx.categoryId == null
                    SmsTxFilter.WITHDRAWAL -> tx.type == TxType.EXPENSE
                    SmsTxFilter.DEPOSIT -> tx.type == TxType.INCOME
                }
            }
            .sortedByDescending { it.createdAt }
            .toList()
    }

    /** نام بلوک‌هایی که دست‌کم یک پیامک شناسایی‌شده دارند (به‌ترتیب الفبا). */
    fun blockNames(transactions: List<TransactionEntity>): List<String> =
        transactions.asSequence()
            .filter { it.source == BalanceLogic.SOURCE_SMS }
            .mapNotNull { it.blockName?.takeIf { name -> name.isNotBlank() } }
            .distinct()
            .sorted()
            .toList()
}
