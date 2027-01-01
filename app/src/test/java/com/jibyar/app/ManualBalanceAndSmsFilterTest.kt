package com.jibyar.app

import com.jibyar.app.core.BalanceLogic
import com.jibyar.app.core.Persian
import com.jibyar.app.core.SmsRecognizedFilter
import com.jibyar.app.core.SmsTxFilter
import com.jibyar.app.data.SmsBlockEntity
import com.jibyar.app.data.TransactionEntity
import com.jibyar.app.data.TxType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class ManualBalanceAndSmsFilterTest {

    private fun smsTx(
        id: Long,
        blockName: String = "بانک ملت",
        type: String = TxType.EXPENSE,
        amount: Long = 100_000L,
        balanceAfter: Long? = null,
        createdAt: Long = 1_000L,
        categoryId: Long? = null,
        needsCategorization: Boolean = categoryId == null
    ) = TransactionEntity(
        id = id,
        type = type,
        amount = amount,
        dateJalali = "1405-10-10",
        createdAt = createdAt,
        categoryId = categoryId,
        needsCategorization = needsCategorization,
        source = "sms",
        smsHash = "hash-$id",
        rawSms = "پیامک $id",
        blockName = blockName,
        balanceAfter = balanceAfter
    )

    private fun block(
        id: Long = 1L,
        name: String = "بانک ملت",
        manualBalance: Long? = null,
        manualBalanceUpdatedAt: Long? = null
    ) = SmsBlockEntity(
        id = id,
        name = name,
        manualBalance = manualBalance,
        manualBalanceUpdatedAt = manualBalanceUpdatedAt
    )

    // ------------------------------------------------------------ مانده‌ی دستی

    @Test
    fun manualBalance_overridesAutoSmsBalance() {
        val txs = listOf(smsTx(1, balanceAfter = 3_000_000L, createdAt = 2_000L))
        val b = block(manualBalance = 5_000_000L, manualBalanceUpdatedAt = 10_000L)
        val state = BalanceLogic.resolve(b, txs)

        assertEquals(5_000_000L, state.effective)
        assertEquals(true, state.isManual)
        assertEquals(3_000_000L, state.auto)
        assertFalse(state.hasNewerSmsThanManual)
    }

    @Test
    fun withoutManualBalance_usesLatestSmsBalanceOfSameBlock() {
        val txs = listOf(
            smsTx(1, balanceAfter = 3_000_000L, createdAt = 2_000L),
            smsTx(2, balanceAfter = 4_500_000L, createdAt = 5_000L),
            smsTx(3, balanceAfter = 9_000_000L, createdAt = 7_000L, blockName = "بانک دیگر"),
            smsTx(4, balanceAfter = null, createdAt = 8_000L)
        )
        val state = BalanceLogic.resolve(block(), txs)

        assertEquals(4_500_000L, state.effective)
        assertFalse(state.isManual)
    }

    @Test
    fun manualBalance_ignoresManualNonSmsTransactionsAndNullBalances() {
        val manualTx = TransactionEntity(
            id = 50,
            type = TxType.EXPENSE,
            amount = 100L,
            createdAt = 99_000L,
            source = "manual",
            blockName = "بانک ملت",
            balanceAfter = 123_456L
        )
        val txs = listOf(
            smsTx(1, balanceAfter = null, createdAt = 5_000L),
            manualTx
        )
        val state = BalanceLogic.resolve(block(manualBalance = 2_000_000L, manualBalanceUpdatedAt = 10_000L), txs)

        assertEquals(2_000_000L, state.effective)
        assertNull(state.auto)
        assertFalse(state.hasNewerSmsThanManual)
    }

    @Test
    fun manualBalance_autoReturnsToNewerSmsBalance() {
        // از نسخه‌ی 1.7.0: پیامک دارای مانده‌ی جدیدتر از زمان ثبت مانده‌ی دستی جایگزین آن می‌شود
        val txs = listOf(smsTx(1, balanceAfter = 7_200_000L, createdAt = 20_000L))
        val b = block(manualBalance = 5_000_000L, manualBalanceUpdatedAt = 10_000L)
        val state = BalanceLogic.resolve(b, txs)

        assertEquals(7_200_000L, state.effective)
        assertFalse(state.isManual)
        assertTrue(state.hasNewerSmsThanManual)
        assertEquals(7_200_000L, state.auto)
    }

    @Test
    fun clearingManualBalance_returnsToAutomaticSmsBalance() {
        val txs = listOf(smsTx(1, balanceAfter = 3_000_000L, createdAt = 2_000L))
        val manual = block(manualBalance = 5_000_000L, manualBalanceUpdatedAt = 10_000L)
        val cleared = manual.copy(manualBalance = null, manualBalanceUpdatedAt = null)

        val state = BalanceLogic.resolve(cleared, txs)

        assertEquals(3_000_000L, state.effective)
        assertFalse(state.isManual)
        assertFalse(state.hasNewerSmsThanManual)
    }

    @Test
    fun manualBalance_acceptsZeroAsAValidOverride() {
        val txs = listOf(smsTx(1, balanceAfter = 3_000_000L, createdAt = 2_000L))
        val state = BalanceLogic.resolve(block(manualBalance = 0L, manualBalanceUpdatedAt = 10_000L), txs)
        assertEquals(0L, state.effective)
        assertTrue(state.isManual)
    }

    @Test
    fun totalBalance_sumsEffectiveBalancesAndSkipsBlocksWithoutBalance() {
        val blocks = listOf(
            block(id = 1, name = "بانک ملت", manualBalance = 5_000_000L, manualBalanceUpdatedAt = 10_000L),
            block(id = 2, name = "بانک ملی"),
            block(id = 3, name = "بانک صادرات")
        )
        val txs = listOf(
            smsTx(1, blockName = "بانک ملت", balanceAfter = 1_000_000L, createdAt = 5_000L),
            smsTx(2, blockName = "بانک ملی", balanceAfter = 2_500_000L, createdAt = 5_000L)
        )

        assertEquals(7_500_000L, BalanceLogic.totalBalance(blocks, txs))
        assertEquals(1, BalanceLogic.manualBalanceCount(blocks))
    }

    @Test
    fun totalBalance_isNullWhenNoBlockHasAnyBalance() {
        val blocks = listOf(block(id = 1, name = "بانک ملت"), block(id = 2, name = "بانک ملی"))
        assertNull(BalanceLogic.totalBalance(blocks, emptyList()))
        assertNull(BalanceLogic.totalBalance(emptyList(), emptyList()))
    }

    // ------------------------------------------------------------ فیلتر پیامک‌های شناسایی‌شده

    private val allTxs = listOf(
        smsTx(1, type = TxType.EXPENSE, amount = 100_000L, createdAt = 1_000L, categoryId = 7L, needsCategorization = false),
        smsTx(2, type = TxType.INCOME, amount = 200_000L, createdAt = 3_000L, categoryId = null, needsCategorization = true),
        smsTx(3, blockName = "بانک ملی", type = TxType.EXPENSE, amount = 300_000L, createdAt = 2_000L, categoryId = 7L, needsCategorization = false),
        TransactionEntity(id = 4, type = TxType.EXPENSE, amount = 900_000L, createdAt = 9_000L, source = "manual")
    )

    @Test
    fun recognizedSms_includesCategorizedAndUncategorized_sortedNewestFirst_excludesManual() {
        val result = SmsRecognizedFilter.apply(allTxs)
        assertEquals(listOf(2L, 3L, 1L), result.map { it.id })
        assertTrue(result.all { it.source == "sms" })
    }

    @Test
    fun recognizedSms_filterUncategorized() {
        val result = SmsRecognizedFilter.apply(allTxs, SmsTxFilter.UNCATEGORIZED)
        assertEquals(listOf(2L), result.map { it.id })
    }

    @Test
    fun recognizedSms_filterWithdrawalAndDeposit() {
        assertEquals(listOf(3L, 1L), SmsRecognizedFilter.apply(allTxs, SmsTxFilter.WITHDRAWAL).map { it.id })
        assertEquals(listOf(2L), SmsRecognizedFilter.apply(allTxs, SmsTxFilter.DEPOSIT).map { it.id })
    }

    @Test
    fun recognizedSms_filterByBankBlock() {
        assertEquals(listOf(3L), SmsRecognizedFilter.apply(allTxs, SmsTxFilter.ALL, "بانک ملی").map { it.id })
        assertEquals(listOf(2L, 1L), SmsRecognizedFilter.apply(allTxs, SmsTxFilter.ALL, "بانک ملت").map { it.id })
    }

    @Test
    fun recognizedSms_blockNames_areDistinctAndSorted() {
        assertEquals(listOf("بانک ملت", "بانک ملی"), SmsRecognizedFilter.blockNames(allTxs))
        assertEquals(2, SmsRecognizedFilter.blockNames(allTxs).size)
    }

    @Test
    fun recognizedSms_emptyInputGivesEmptyList() {
        assertTrue(SmsRecognizedFilter.apply(emptyList()).isEmpty())
    }

    // ------------------------------------------------------------ قالب‌بندی زمان

    @Test
    fun manualBalanceInput_parsesPersianArabicAndEnglishDigits() {
        assertEquals(3_280_000L, Persian.parseLong("3,280,000"))
        assertEquals(3_280_000L, Persian.parseLong("۳٬۲۸۰٬۰۰۰"))
        assertEquals(3_280_000L, Persian.parseLong("٣٢٨٠٠٠٠"))
        assertEquals(3_280_000L, Persian.parseLong("۳,۲۸۰,۰۰۰"))
        assertNull(Persian.parseLong(""))
    }

    @Test
    fun timeOfDay_formatsHoursAndMinutesWithEnglishDigits() {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 9)
        cal.set(Calendar.MINUTE, 5)
        cal.set(Calendar.SECOND, 0)
        assertEquals("09:05", Persian.timeOfDay(cal.timeInMillis))

        cal.set(Calendar.HOUR_OF_DAY, 14)
        cal.set(Calendar.MINUTE, 30)
        assertEquals("14:30", Persian.timeOfDay(cal.timeInMillis))
    }
}
