package com.jibyar.app

import com.jibyar.app.core.BalanceLogic
import com.jibyar.app.core.SmsRecognizedFilter
import com.jibyar.app.core.SmsTxFilter
import com.jibyar.app.data.JibYarDao
import com.jibyar.app.data.SmsBlockEntity
import com.jibyar.app.data.TransactionEntity
import com.jibyar.app.data.TxType
import com.jibyar.app.data.isDeleted
import com.jibyar.app.sms.CurrencyUnit
import com.jibyar.app.sms.SmsProcessor
import com.jibyar.app.sms.SmsRegexGenerator
import com.jibyar.app.ui.components.FontRun
import com.jibyar.app.ui.components.JibFontRouting
import com.jibyar.app.ui.icons.PhosphorIcons
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.reflect.Proxy

/**
 * تست‌های نسخه‌ی 1.3.0:
 * - حذف نرم (deletedAt)، بازگردانی و حذف دائمی
 * - فیلترهای جدید «دسته‌بندی‌شده» و «حذف‌شده» و کنار گذاشتن حذف‌شده‌ها از بقیه‌ی فیلترها
 * - حذف شدن تراکنش‌های حذف‌شده از جمع‌ها/مانده‌ها و شمارنده‌ی دسته‌بندی‌نشده
 * - جلوگیری از زنده‌شدن دوباره‌ی پیامک حذف‌شده در اسکن مجدد (dedup با smsHash)
 * - نگاشت آیکون‌های Phosphor Duotone و سازگاری ایموجی‌های قدیمی
 * - مسیریابی فونت: لاتین/عدد با SF Pro Rounded، فارسی با Vazirmatn
 */
class SoftDeleteAndFilterTest {

    private fun smsTx(
        id: Long,
        blockName: String = "بانک ملت",
        type: String = TxType.EXPENSE,
        amount: Long = 100_000L,
        balanceAfter: Long? = null,
        createdAt: Long = 1_000L,
        categoryId: Long? = null,
        needsCategorization: Boolean = categoryId == null,
        deletedAt: Long? = null,
        smsHash: String? = "hash-$id"
    ) = TransactionEntity(
        id = id,
        type = type,
        amount = amount,
        dateJalali = "1405-10-10",
        createdAt = createdAt,
        categoryId = categoryId,
        needsCategorization = needsCategorization,
        source = "sms",
        smsHash = smsHash,
        rawSms = "پیامک $id",
        blockName = blockName,
        balanceAfter = balanceAfter,
        deletedAt = deletedAt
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

    // ------------------------------------------------------------ حذف نرم و بازگردانی

    @Test
    fun softDelete_marksTransactionWithDeletedAt_andRestoreClearsIt() {
        val original = smsTx(1)
        assertFalse(original.isDeleted)
        assertNull(original.deletedAt)

        val deleted = original.copy(deletedAt = 12_345L)
        assertTrue(deleted.isDeleted)
        assertEquals(12_345L, deleted.deletedAt)

        val restored = deleted.copy(deletedAt = null)
        assertFalse(restored.isDeleted)
        assertNull(restored.deletedAt)
    }

    // ------------------------------------------------------------ فیلترهای صفحه‌ی پیامک‌های شناسایی‌شده

    private val allTxs = listOf(
        smsTx(1, type = TxType.EXPENSE, amount = 100_000L, createdAt = 1_000L, categoryId = 7L, needsCategorization = false),
        smsTx(2, type = TxType.INCOME, amount = 200_000L, createdAt = 3_000L, categoryId = null, needsCategorization = true),
        smsTx(3, blockName = "بانک ملی", type = TxType.EXPENSE, amount = 300_000L, createdAt = 2_000L, categoryId = 7L, needsCategorization = false),
        smsTx(4, type = TxType.EXPENSE, amount = 400_000L, createdAt = 4_000L, categoryId = null, needsCategorization = true, deletedAt = 50_000L),
        smsTx(5, type = TxType.INCOME, amount = 500_000L, createdAt = 5_000L, categoryId = 7L, needsCategorization = false, deletedAt = 60_000L),
        TransactionEntity(id = 6, type = TxType.EXPENSE, amount = 900_000L, createdAt = 9_000L, source = "manual")
    )

    @Test
    fun filterChips_haveAllSixLabelsInOrder() {
        assertEquals(
            listOf("همه", "دسته‌بندی‌نشده", "دسته‌بندی‌شده", "حذف‌شده", "برداشت", "واریز"),
            SmsTxFilter.entries.map { it.label }
        )
    }

    @Test
    fun allFilter_excludesSoftDeletedTransactions() {
        val result = SmsRecognizedFilter.apply(allTxs, SmsTxFilter.ALL)
        assertEquals(listOf(2L, 3L, 1L), result.map { it.id })
        assertTrue(result.none { it.isDeleted })
    }

    @Test
    fun uncategorizedFilter_returnsOnlyNonNullCategoryNonDeleted() {
        val result = SmsRecognizedFilter.apply(allTxs, SmsTxFilter.UNCATEGORIZED)
        assertEquals(listOf(2L), result.map { it.id })
        assertTrue(result.all { !it.isDeleted && it.categoryId == null })
    }

    @Test
    fun categorizedFilter_returnsOnlyNonDeletedWithCategory() {
        val result = SmsRecognizedFilter.apply(allTxs, SmsTxFilter.CATEGORIZED)
        assertEquals(listOf(3L, 1L), result.map { it.id })
        assertTrue(result.all { !it.isDeleted && it.categoryId != null })
    }

    @Test
    fun deletedFilter_returnsOnlySoftDeletedSortedNewestFirst() {
        val result = SmsRecognizedFilter.apply(allTxs, SmsTxFilter.DELETED)
        assertEquals(listOf(5L, 4L), result.map { it.id })
        assertTrue(result.all { it.isDeleted && it.deletedAt != null })
    }

    @Test
    fun withdrawalAndDepositFilters_excludeSoftDeleted() {
        assertEquals(listOf(3L, 1L), SmsRecognizedFilter.apply(allTxs, SmsTxFilter.WITHDRAWAL).map { it.id })
        assertEquals(listOf(2L), SmsRecognizedFilter.apply(allTxs, SmsTxFilter.DEPOSIT).map { it.id })
    }

    @Test
    fun deletedFilter_respectsBlockFilter() {
        val result = SmsRecognizedFilter.apply(allTxs, SmsTxFilter.DELETED, "بانک ملی")
        assertTrue(result.isEmpty())
        assertEquals(listOf(5L, 4L), SmsRecognizedFilter.apply(allTxs, SmsTxFilter.DELETED, "بانک ملت").map { it.id })
    }

    @Test
    fun totalCount_countsActiveAndDeletedSms() {
        assertEquals(5, SmsRecognizedFilter.totalCount(allTxs))
    }

    @Test
    fun pendingCategorizationCount_excludesSoftDeleted() {
        // tx 2 (فعال، بدون دسته) و tx 4 (حذف‌شده) هر دو needsCategorization دارند؛ فقط 2 باید شمرده شود
        assertEquals(1, SmsRecognizedFilter.pendingCategorizationCount(allTxs))
    }

    // ------------------------------------------------------------ کنار گذاشتن از جمع‌ها و مانده‌ها

    @Test
    fun balanceLogic_ignoresDeletedSmsBalance() {
        val txs = listOf(
            smsTx(1, balanceAfter = 3_000_000L, createdAt = 2_000L),
            smsTx(2, balanceAfter = 9_000_000L, createdAt = 5_000L, deletedAt = 9_000L)
        )
        val state = BalanceLogic.resolve(block(), txs)
        assertEquals(3_000_000L, state.effective)
        assertEquals(3_000_000L, state.auto)
        assertEquals(2_000L, state.latestSmsBalanceAt)
    }

    @Test
    fun balanceLogic_fallsBackToPreviousSmsWhenLatestIsDeleted() {
        val txs = listOf(
            smsTx(1, balanceAfter = 2_000_000L, createdAt = 1_000L),
            smsTx(2, balanceAfter = 4_000_000L, createdAt = 2_000L),
            smsTx(3, balanceAfter = 8_000_000L, createdAt = 3_000L, deletedAt = 4_000L)
        )
        assertEquals(4_000_000L, BalanceLogic.latestSmsBalance(txs, "بانک ملت"))
    }

    @Test
    fun totalBalance_ignoresDeletedSmsBalance() {
        val blocks = listOf(block(id = 1, name = "بانک ملت"), block(id = 2, name = "بانک ملی"))
        val txs = listOf(
            smsTx(1, blockName = "بانک ملت", balanceAfter = 1_000_000L, createdAt = 5_000L, deletedAt = 6_000L),
            smsTx(2, blockName = "بانک ملی", balanceAfter = 2_500_000L, createdAt = 5_000L)
        )
        assertEquals(2_500_000L, BalanceLogic.totalBalance(blocks, txs))
    }

    @Test
    fun deletedSmsWithManualBalance_doesNotFlagNewerSms() {
        val txs = listOf(smsTx(1, balanceAfter = 7_000_000L, createdAt = 20_000L, deletedAt = 25_000L))
        val state = BalanceLogic.resolve(block(manualBalance = 5_000_000L, manualBalanceUpdatedAt = 10_000L), txs)
        assertEquals(5_000_000L, state.effective)
        assertFalse(state.hasNewerSmsThanManual)
        assertNull(state.auto)
    }

    // ------------------------------------------------------------ جلوگیری از زنده‌شدن دوباره‌ی پیامک حذف‌شده (dedup)

    private class FakeSmsDao(initial: List<TransactionEntity> = emptyList()) {
        val rows: MutableList<TransactionEntity> = initial.toMutableList()
        private var nextId: Long = (initial.maxOfOrNull { it.id } ?: 0L) + 1L
        val dao: JibYarDao = Proxy.newProxyInstance(
            JibYarDao::class.java.classLoader,
            arrayOf(JibYarDao::class.java)
        ) { _, method, args ->
            when (method.name) {
                "findBySmsHash" -> {
                    val hash = args[0] as String
                    rows.firstOrNull { it.smsHash == hash }
                }
                "insertTransaction" -> {
                    val tx = args[0] as TransactionEntity
                    val id = if (tx.id != 0L) tx.id else nextId++
                    rows.removeAll { it.id == id }
                    rows.add(tx.copy(id = id))
                    id
                }
                "setTransactionDeletedAt" -> {
                    val id = args[0] as Long
                    val at = args[1] as Long?
                    val index = rows.indexOfFirst { it.id == id }
                    if (index >= 0) rows[index] = rows[index].copy(deletedAt = at)
                    Unit
                }
                "updateTransaction" -> {
                    val tx = args[0] as TransactionEntity
                    val index = rows.indexOfFirst { it.id == tx.id }
                    if (index >= 0) rows[index] = tx
                    Unit
                }
                "deleteTransaction" -> {
                    rows.remove(args[0] as TransactionEntity)
                    Unit
                }
                else -> throw UnsupportedOperationException("Unexpected DAO call: ${method.name}")
            }
        } as JibYarDao
    }

    private fun sampleBlock(): SmsBlockEntity {
        val withdrawalSample = "بانک ملت\nبرداشت: 2,500,000 ریال\nمانده: 32,800,000 ریال\n1405/10/10 - 14:30"
        val depositSample = "بانک ملت\nواریز: 12,500,000 ریال\nمانده: 45,300,000 ریال\n1405/10/10 - 09:15"
        val wTokenized = SmsRegexGenerator.tokenize(withdrawalSample)
        val dTokenized = SmsRegexGenerator.tokenize(depositSample)
        return SmsBlockEntity(
            id = 1L,
            name = "بانک ملت",
            enabled = true,
            senders = listOf("99999"),
            unit = CurrencyUnit.RIAL.name,
            depositSample = depositSample,
            depositRegex = SmsRegexGenerator.generateRegex(
                depositSample,
                SmsRegexGenerator.guessRoles(depositSample, dTokenized)
            ),
            withdrawalSample = withdrawalSample,
            withdrawalRegex = SmsRegexGenerator.generateRegex(
                withdrawalSample,
                SmsRegexGenerator.guessRoles(withdrawalSample, wTokenized)
            )
        )
    }

    @Test
    fun rescan_doesNotResurrectSoftDeletedSms_duplicateBySmsHash() = runBlocking {
        val fake = FakeSmsDao()
        val block = sampleBlock()
        val body = "بانک ملت\nبرداشت: 2,500,000 ریال\nمانده: 32,800,000 ریال\n1405/10/10 - 14:30"
        val timestamp = 1_700_000_000_000L

        // بار اول: پیامک جدید ثبت می‌شود
        val first = SmsProcessor.processWithBlocks(fake.dao, listOf(block), "99999", body, timestamp)
        assertNotNull(first.result)
        assertFalse(first.duplicate)
        assertEquals(1, fake.rows.size)

        val txId = first.result!!.txId
        // کاربر تراکنش را نرم-حذف می‌کند
        fake.dao.setTransactionDeletedAt(txId, 1_700_000_100_000L)
        assertTrue(fake.rows.single().isDeleted)

        // اسکن دوباره‌ی همان پیامک: باید تکراری تشخیص داده شود و تراکنش حذف‌شده زنده نشود
        val second = SmsProcessor.processWithBlocks(fake.dao, listOf(block), "99999", body, timestamp)
        assertNull(second.result)
        assertTrue(second.duplicate)
        assertEquals(1, fake.rows.size)
        assertTrue(fake.rows.single().isDeleted)
        assertEquals(1_700_000_100_000L, fake.rows.single().deletedAt)

        // بازگردانی: همان تراکنش با همان هش دوباره فعال می‌شود
        fake.dao.setTransactionDeletedAt(txId, null)
        assertFalse(fake.rows.single().isDeleted)
        val third = SmsProcessor.processWithBlocks(fake.dao, listOf(block), "99999", body, timestamp)
        assertTrue(third.duplicate)
        assertEquals(1, fake.rows.size)
    }

    // ------------------------------------------------------------ آیکون‌های Phosphor Duotone

    @Test
    fun phosphorIcons_hasCurated40CategoryIcons_allValidAndUnique() {
        val keys = PhosphorIcons.categoryKeys
        assertEquals(40, keys.size)
        assertEquals(keys.size, keys.distinct().size)
        assertTrue(keys.all { PhosphorIcons.isValidKey(it) })
    }

    @Test
    fun phosphorIcons_legacyEmojisMapToMatchingPhosphorKeys() {
        val expected = mapOf(
            "📱" to "device_mobile",
            "🌐" to "globe",
            "☕" to "coffee",
            "🍽️" to "fork_knife",
            "🍽" to "fork_knife",
            "🚕" to "taxi",
            "🛍️" to "shopping_bag",
            "🧾" to "receipt",
            "✨" to "sparkle",
            "💊" to "pill",
            "🎁" to "gift",
            "🏠" to "house",
            "📚" to "book_open",
            "👕" to "t_shirt",
            "🎮" to "game_controller",
            "✈️" to "airplane",
            "🐾" to "paw_print",
            "💼" to "briefcase",
            "❤️" to "heart",
            "🎬" to "film_strip",
            "🛒" to "shopping_cart",
            "✉️" to "envelope",
            "📩" to "envelope_simple"
        )
        expected.forEach { (emoji, key) ->
            assertEquals("emoji $emoji", key, PhosphorIcons.keyOf(emoji))
        }
    }

    @Test
    fun phosphorIcons_seedKeysAreAllValid_andKeysPassThroughIdempotently() {
        val seedKeys = listOf(
            "device_mobile", "wifi_high", "coffee", "fork_knife",
            "taxi", "shopping_bag", "receipt", "sparkle"
        )
        seedKeys.forEach { key ->
            assertTrue(key, PhosphorIcons.isValidKey(key))
            assertEquals(key, PhosphorIcons.keyOf(key))
        }
        // رشته‌ی ناشناس به آیکون پیش‌فرض می‌افتد و کرش نمی‌کند
        assertEquals(PhosphorIcons.FALLBACK_KEY, PhosphorIcons.keyOf("not-an-icon"))
    }

    // ------------------------------------------------------------ مسیریابی فونت (SF Pro Rounded + Vazirmatn)

    @Test
    fun fontRouting_latinAndDigitsUseSfPro_andPersianUsesVazirmatn() {
        val text = "جمع 1,234,567 تومان"
        val runs = JibFontRouting.runs(text)
        assertEquals("جمع| 1,234,567 |تومان", runs.joinToString("|") { text.substring(it.start, it.end) })
        assertEquals(listOf(false, true, false), runs.map { it.latinFont })
        // پوشش کامل متن بدون هیچ گپ یا هم‌پوشانی (یعنی هیچ کاراکتری بدون فونت نمی‌ماند → بدون tofu)
        assertEquals(text, runs.joinToString("") { text.substring(it.start, it.end) })
        assertEquals(0, runs.first().start)
        assertEquals(text.length, runs.last().end)
    }

    @Test
    fun fontRouting_pureLatinBrandAndDatesUseSfPro() {
        assertEquals(listOf(true), JibFontRouting.runs("JibYar").map { it.latinFont })
        assertEquals(listOf(true), JibFontRouting.runs("1405/10/10 - 14:30").map { it.latinFont })
        assertEquals(listOf(false), JibFontRouting.runs("دسته‌بندی‌شده").map { it.latinFont })
        // ارقام فارسی در Vazirmatn می‌مانند
        assertEquals(listOf(false), JibFontRouting.runs("۱۴۰۵").map { it.latinFont })
    }

    @Test
    fun fontRouting_runRangesCoverMixedPersianEnglishSentences() {
        val text = "۳ تراکنش از پیامک با کد JibYar و مبلغ 250,000 تومان"
        val runs: List<FontRun> = JibFontRouting.runs(text)
        assertEquals(text, runs.joinToString("") { text.substring(it.start, it.end) })
        assertTrue(runs.any { it.latinFont })
        assertTrue(runs.any { !it.latinFont })
    }
}
