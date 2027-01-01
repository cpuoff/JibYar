package com.jibyar.app

import com.jibyar.app.core.AssetMath
import com.jibyar.app.core.BalanceLogic
import com.jibyar.app.core.BankLogos
import com.jibyar.app.core.JalaliCalendar
import com.jibyar.app.core.JalaliDate
import com.jibyar.app.data.AssetEntity
import com.jibyar.app.data.CachedRateEntity
import com.jibyar.app.data.CategoryEntity
import com.jibyar.app.data.CheckEntity
import com.jibyar.app.data.CheckStatus
import com.jibyar.app.data.DebtEntity
import com.jibyar.app.data.DebtStatus
import com.jibyar.app.data.FinancialNoteEntity
import com.jibyar.app.data.InstallmentEntity
import com.jibyar.app.data.InstallmentKind
import com.jibyar.app.data.Migration8_9
import com.jibyar.app.data.SmsBlockEntity
import com.jibyar.app.data.TransactionEntity
import com.jibyar.app.data.TxType
import com.jibyar.app.sms.InboxSms
import com.jibyar.app.sms.SenderInfo
import com.jibyar.app.sms.SmsInboxSearch
import com.jibyar.app.sms.SmsProcessor
import com.jibyar.app.widgets.WidgetDataCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * تست‌های نسخه‌ی 1.7.0:
 * - حذف کامل لوگوهای زیبال / زرین‌پال / آپ + اعتبار PNG لوگوی واقعی ازکی‌وام و ترب‌پی
 * - جستجوی زنده در پیامک‌های گوشی (فرستنده و متن، با نرمال‌سازی فارسی/عربی/اعداد)
 * - برگشت خودکار مانده‌ی دستی به پیامک جدیدتر با manualBalanceSetAt
 * - مهاجرت امن 8 → 9
 * - فیلتر پویا در دیالوگ انتخاب لوگو (عدم تکرار لوگوی تشخیص خودکار)
 * - ارزش کل دارایی بدون قیمت خرید (مثل ۲۰ گرم طلای ۱۸ عیار) و کلیدهای بزرگ/کوچک نرخ
 * - منطق داده‌ی هر ۸ ویجت (مانده، یادآوری، نمودار، دارایی، طلب/بدهی، آخرین تراکنش‌ها، رکوردها، تراز دخل‌وخرج)
 * - اعتبار منابع ویجت‌ها (Manifest، appwidget-provider، layout فقط با ویوهای استاندارد)
 */
class Version170Test {

    private fun resDir(name: String): File {
        val candidates = listOf(
            File("src/main/res/$name"),
            File("app/src/main/res/$name")
        )
        return candidates.firstOrNull { it.isDirectory }
            ?: error("resource dir not found: $name (cwd=${File(".").absolutePath})")
    }

    private fun srcFile(rel: String): File {
        val candidates = listOf(File(rel), File("app/$rel"))
        return candidates.firstOrNull { it.isFile }
            ?: error("file not found: $rel (cwd=${File(".").absolutePath})")
    }

    // ------------------------------------------------------------ 1. حذف و جایگزینی لوگوها

    @Test
    fun removedLogos_areGoneFromCatalogAndResources() {
        listOf("zibal", "zarrinpal", "ap").forEach { key ->
            assertNull("catalog must not contain $key", BankLogos.byKey(key))
            assertFalse("drawable must not exist for $key", File(resDir("drawable"), "ic_bank_$key.xml").isFile)
            assertFalse("png must not exist for $key", File(resDir("drawable-nodpi"), "ic_bank_$key.png").isFile)
        }
        assertNull(BankLogos.detect("زیبال"))
        assertNull(BankLogos.detect("Zibal"))
        assertNull(BankLogos.detect("زرین‌پال"))
        assertNull(BankLogos.detect("zarinpal"))
        assertNull(BankLogos.detect("zarrinpal"))
        assertNull(BankLogos.detect("آپ"))
        assertNull(BankLogos.detect("ap pay"))
        // رجیستری ناشناخته برای بلوک‌های قدیمی: کرش نمی‌کند و به تشخیص خودکار برمی‌گردد
        assertEquals("mellat", BankLogos.resolveForBlock("zibal", "بانک ملت", emptyList())?.key)
        assertEquals(35, BankLogos.all.size)
        assertEquals(35, BankLogos.all.map { it.key }.toSet().size)
    }

    @Test
    fun newRealLogos_azkivamAndTorobpay_areCleanPngs() {
        val nodpi = resDir("drawable-nodpi")
        val drawable = resDir("drawable")
        listOf("azkivam", "torobpay").forEach { key ->
            val png = File(nodpi, "ic_bank_$key.png")
            assertTrue("$key png must exist", png.isFile)
            assertFalse("$key vector placeholder must be removed", File(drawable, "ic_bank_$key.xml").isFile)
            val header = png.inputStream().use { input -> ByteArray(8).also { input.read(it) } }
            assertEquals("PNG magic for $key", -119, header[0].toInt())
            assertEquals("PNG signature for $key", "PNG", String(header, 1, 3))
            assertTrue("$key png too small: ${png.length()}", png.length() > 5000)
            assertNotNull(BankLogos.byKey(key))
        }
        assertEquals("azkivam", BankLogos.detect("ازکی وام")?.key)
        assertEquals("azkivam", BankLogos.detect("Azkivam")?.key)
        assertEquals("torobpay", BankLogos.detect("ترب پی")?.key)
        assertEquals("torobpay", BankLogos.detect("TorobPay")?.key)
    }

    // ------------------------------------------------------------ 2. جستجوی پیامک‌های گوشی

    private val inboxSms = listOf(
        InboxSms(1, "Bank Mellat", "واریز ۲٬۵۰۰٬۰۰۰ ریال به حساب شما؛ مانده: 10,000,000", 3_000L),
        InboxSms(2, "99999", "برداشت از حساب کارت 504172 خرید فروشگاه رفاه", 2_000L),
        InboxSms(3, "Bank Melli", "حقوق ماهانه واریز شد", 1_000L)
    )

    private val inboxSenders = listOf(
        SenderInfo("Bank Mellat", 5, "واریز ۲٬۵۰۰٬۰۰۰ ریال", 3_000L),
        SenderInfo("99999", 2, "برداشت از حساب کارت خرید فروشگاه رفاه", 2_000L),
        SenderInfo("Bank Melli", 1, "حقوق ماهانه واریز شد", 1_000L)
    )

    @Test
    fun smsInboxSearch_matchesSenderAddressAndBody() {
        assertEquals(3, SmsInboxSearch.filterSenders(inboxSenders, "").size)
        assertEquals(3, SmsInboxSearch.filterMessages(inboxSms, "  ").size)
        // جستجو در نام/شماره‌ی فرستنده (با حروف کوچک/بزرگ انگلیسی)
        assertEquals(listOf("Bank Mellat"), SmsInboxSearch.filterSenders(inboxSenders, "mellat").map { it.address })
        // جستجو در متن آخرین پیامک فرستنده
        assertEquals(listOf("99999"), SmsInboxSearch.filterSenders(inboxSenders, "رفاه").map { it.address })
        // شماره با ارقام فارسی و عربی
        assertEquals(listOf("99999"), SmsInboxSearch.filterSenders(inboxSenders, "۹۹۹۹۹").map { it.address })
        assertEquals(listOf("99999"), SmsInboxSearch.filterSenders(inboxSenders, "٩٩٩٩٩").map { it.address })
        // جستجو در متن پیامک‌ها، با نرمال‌سازی ی/ک عربی و ارقام
        assertEquals(listOf(2L), SmsInboxSearch.filterMessages(inboxSms, "خريد").map { it.id })
        assertEquals(listOf(1L), SmsInboxSearch.filterMessages(inboxSms, "2500000").map { it.id })
        assertEquals(listOf(1L), SmsInboxSearch.filterMessages(inboxSms, "۲٬۵۰۰٬۰۰۰").map { it.id })
        assertEquals(listOf(3L), SmsInboxSearch.filterMessages(inboxSms, "حقوق").map { it.id })
        assertEquals(listOf(1L, 3L), SmsInboxSearch.filterMessages(inboxSms, "bank").map { it.id })
        // نتیجه‌ی خالی
        assertTrue(SmsInboxSearch.filterMessages(inboxSms, "چیز ناموجود").isEmpty())
        assertFalse(SmsInboxSearch.matches("Bank Mellat", "واریز شد", "ملت"))
        assertTrue(SmsInboxSearch.matches("Bank Mellat", "واریز شد", "واریز"))
    }

    // ------------------------------------------------------------ 3. برگشت خودکار مانده‌ی دستی + مهاجرت 8→9

    private fun smsTx(id: Long, balance: Long?, at: Long, block: String = "بانک ملت") = TransactionEntity(
        id = id,
        type = TxType.EXPENSE,
        amount = 10_000L,
        dateJalali = "1405-10-10",
        createdAt = at,
        source = "sms",
        smsHash = "h-$id",
        blockName = block,
        balanceAfter = balance
    )

    @Test
    fun manualBalanceSetAt_newerSmsReturnsToSmsBalance() {
        val block = SmsBlockEntity(
            id = 1, name = "بانک ملت",
            manualBalance = 5_000_000L,
            manualBalanceUpdatedAt = 10_000L,
            manualBalanceSetAt = 10_000L
        )
        val newer = listOf(smsTx(1, 7_200_000L, at = 20_000L))
        val state = BalanceLogic.resolve(block, newer)
        assertEquals(7_200_000L, state.effective)
        assertFalse(state.isManual)
        assertTrue(state.hasNewerSmsThanManual)
        assertNull(state.manual)
        assertEquals(7_200_000L, state.auto)

        // پیامک قدیمی‌تر یا هم‌زمان با زمان تنظیم دستی، مانده‌ی دستی را برنمی‌گرداند
        val older = BalanceLogic.resolve(block, listOf(smsTx(1, 7_200_000L, at = 9_000L)))
        assertEquals(5_000_000L, older.effective)
        assertTrue(older.isManual)
        assertFalse(older.hasNewerSmsThanManual)

        val same = BalanceLogic.resolve(block, listOf(smsTx(1, 7_200_000L, at = 10_000L)))
        assertEquals(5_000_000L, same.effective)
        assertTrue(same.isManual)
    }

    @Test
    fun manualBalanceSetAt_shouldAutoReturnHelper() {
        assertTrue(BalanceLogic.shouldAutoReturnToSms(5_000_000L, 100L, 7_000_000L, 200L))
        assertFalse(BalanceLogic.shouldAutoReturnToSms(5_000_000L, 100L, 7_000_000L, 100L))
        assertFalse(BalanceLogic.shouldAutoReturnToSms(5_000_000L, 100L, 7_000_000L, 50L))
        assertFalse("null sms balance never replaces manual", BalanceLogic.shouldAutoReturnToSms(5_000_000L, 100L, null, 200L))
        assertFalse("no manual balance", BalanceLogic.shouldAutoReturnToSms(null, 100L, 7_000_000L, 200L))
        assertFalse("unknown manual set time", BalanceLogic.shouldAutoReturnToSms(5_000_000L, null, 7_000_000L, 200L))
        assertTrue("zero manual balance is still a real override", BalanceLogic.shouldAutoReturnToSms(0L, 100L, 7_000_000L, 200L))
        assertFalse(BalanceLogic.shouldAutoReturnToSms(5_000_000L, 100L, 7_000_000L, null))
    }

    @Test
    fun smsProcessor_clearsManualBalanceWhenNewerSmsArrives() {
        val block = SmsBlockEntity(
            id = 1, name = "بانک ملت",
            manualBalance = 5_000_000L,
            manualBalanceUpdatedAt = 10_000L,
            manualBalanceSetAt = 10_000L
        )
        val cleared = SmsProcessor.updatedBlockAfterSms(block, smsBalance = 7_200_000L, smsTimestampMillis = 20_000L)
        assertNull(cleared.manualBalance)
        assertNull(cleared.manualBalanceUpdatedAt)
        assertNull(cleared.manualBalanceSetAt)
        assertEquals(block.id, cleared.id)

        // پیامک قدیمی‌تر یا بدون مانده، دست نمی‌زند (همان شیء برمی‌گردد)
        assertSame(block, SmsProcessor.updatedBlockAfterSms(block, smsBalance = 7_200_000L, smsTimestampMillis = 9_000L))
        assertSame(block, SmsProcessor.updatedBlockAfterSms(block, smsBalance = null, smsTimestampMillis = 20_000L))
        val noManual = block.copy(manualBalance = null, manualBalanceSetAt = null)
        assertSame(noManual, SmsProcessor.updatedBlockAfterSms(noManual, smsBalance = 7_200_000L, smsTimestampMillis = 20_000L))
    }

    @Test
    fun migration8_9_addsColumnAndBackfillsSafely() {
        val now = 1_798_000_000_000L
        val sql = Migration8_9.plan(emptySet(), now)
        assertEquals(2, sql.size)
        assertEquals(Migration8_9.ADD_MANUAL_BALANCE_SET_AT, sql[0])
        assertTrue(sql[0].contains("ALTER TABLE sms_blocks"))
        assertTrue(sql[0].contains("manualBalanceSetAt"))
        assertTrue(sql[0].contains("INTEGER"))
        assertTrue(sql[1].contains("UPDATE sms_blocks"))
        assertTrue(sql[1].contains("COALESCE(manualBalanceUpdatedAt, $now)"))
        assertTrue(sql[1].contains("WHERE manualBalance IS NOT NULL"))
        assertTrue(sql[1].contains("manualBalanceSetAt IS NULL"))
        sql.forEach { st ->
            val upper = st.uppercase()
            assertFalse("DROP is forbidden: $st", upper.contains("DROP"))
            assertFalse("DELETE is forbidden: $st", upper.contains("DELETE"))
        }
        // اگر ستون از قبل هست، فقط backfill اجرا می‌شود
        val existing = Migration8_9.plan(setOf("id", "name", "manualBalance", "manualBalanceSetAt"), now)
        assertEquals(1, existing.size)
        assertEquals(Migration8_9.backfillManualBalanceSetAt(now), existing[0])
        assertTrue(existing[0].contains(now.toString()))

        // پیش‌فرض امن ستون جدید روی خود Entity
        assertNull(SmsBlockEntity(name = "x").manualBalanceSetAt)
    }

    // ------------------------------------------------------------ 4. فیلتر پویا در دیالوگ لوگو

    @Test
    fun bankLogoPicker_hidesAutoLogoDynamicallyWithoutRemovingIt() {
        val mellat = BankLogos.byKey("mellat")!!
        val listWhenAutoMellat = BankLogos.pickerList(mellat)
        assertEquals(BankLogos.all.size - 1, listWhenAutoMellat.size)
        assertTrue(listWhenAutoMellat.none { it.key == "mellat" })
        assertTrue(listWhenAutoMellat.any { it.key == "melli" })
        // با عوض شدن تشخیص خودکار، همان لوگو برمی‌گردد و لوگوی جدید فیلتر می‌شود
        val saman = BankLogos.byKey("saman")!!
        val listWhenAutoSaman = BankLogos.pickerList(saman)
        assertTrue(listWhenAutoSaman.any { it.key == "mellat" })
        assertTrue(listWhenAutoSaman.none { it.key == "saman" })
        // بدون تشخیص خودکار، همه‌ی لوگوها هستند
        assertEquals(BankLogos.all.size, BankLogos.pickerList(null).size)
        // هیچ لوگویی دائماً حذف نشده
        listOf("mellat", "saman", "azkivam", "torobpay").forEach { k ->
            assertNotNull(BankLogos.byKey(k))
        }
    }

    // ------------------------------------------------------------ 5. ارزش کل دارایی بدون قیمت خرید

    @Test
    fun assetMath_valuesGoldWithoutBuyPrice_inUppercaseKeyedRateMap() {
        // دقیقاً شبیه screenshot: طلای ۱۸ عیار ۲۰ گرم بدون قیمت خرید + ۱۰۰۰ دلار با قیمت خرید
        val gold = AssetEntity(id = 1, code = "Gold18", quantity = 20.0, buyPriceToman = null)
        val usd = AssetEntity(id = 2, code = "USD", quantity = 1000.0, buyPriceToman = 286_000L)
        // rateMap صفحه‌ی دارایی‌ها کلیدها را uppercase می‌کند
        val rateMap = mapOf(
            "GOLD18" to CachedRateEntity(code = "Gold18", priceToman = 25_330_800L, updatedAt = 100L),
            "USD" to CachedRateEntity(code = "USD", priceToman = 297_900L, updatedAt = 100L)
        )

        assertEquals(25_330_800L, AssetMath.unitPrice(gold, rateMap))
        assertEquals(506_616_000L, AssetMath.valueToman(gold, rateMap))
        assertEquals(297_900_000L, AssetMath.valueToman(usd, rateMap))
        // جمع سبد باید هر دو را داشته باشد: 20 گرم طلا + 1000 دلار
        assertEquals(804_516_000L, AssetMath.totalValue(listOf(gold, usd), rateMap))

        // سود/زیان طلا نامشخص است (قیمت خرید ندارد)، ولی سود/زیان کل فقط از دارایی‌های دارای قیمت خرید است
        assertNull(AssetMath.costToman(gold))
        assertNull(AssetMath.profitToman(gold, rateMap))
        assertEquals(11_900_000L, AssetMath.totalProfit(listOf(gold, usd), rateMap))
        assertEquals(286_000_000L, AssetMath.totalCost(listOf(gold, usd), rateMap))
        // مقدار بدون قیمت خرید همیشه کل ارزش روز است، مستقل از buyPrice
        assertEquals(297_900_000L, AssetMath.valueToman(usd.copy(buyPriceToman = null), rateMap))
        // کلیدهای با حروف کوچک و کد کاتالوگ (Gold18) هم کار می‌کنند
        assertEquals(506_616_000L, AssetMath.valueToman(gold, mapOf("gold18" to rateMap["GOLD18"]!!)))
        assertEquals(506_616_000L, AssetMath.valueToman(gold, mapOf("Gold18" to rateMap["GOLD18"]!!)))
        // درصد سود کل فقط روی دارایی‌های دارای قیمت خرید: 11.9M / 286M
        val pct = AssetMath.totalProfit(listOf(gold, usd), rateMap).toDouble() /
            AssetMath.totalCost(listOf(gold, usd), rateMap).toDouble() * 100.0
        assertEquals(4.1608, pct, 0.001)
    }

    // ------------------------------------------------------------ 6. منطق داده‌ی ۸ ویجت

    private val today = JalaliDate(1405, 10, 11)

    private val categories = listOf(
        CategoryEntity(id = 1, name = "خوراک", icon = "fork_knife"),
        CategoryEntity(id = 2, name = "رفت‌وآمد", icon = "car")
    )

    private val baseTxs = listOf(
        TransactionEntity(id = 1, type = TxType.EXPENSE, amount = 300_000, categoryId = 1, dateJalali = "1405-10-05", createdAt = 5, note = "ناهار", source = "manual"),
        TransactionEntity(id = 2, type = TxType.EXPENSE, amount = 200_000, categoryId = 2, dateJalali = "1405-10-05", createdAt = 6, note = "تاکسی", source = "manual"),
        TransactionEntity(id = 3, type = TxType.INCOME, amount = 1_000_000, categoryId = null, dateJalali = "1405-10-01", createdAt = 1, note = "حقوق", source = "manual"),
        TransactionEntity(id = 4, type = TxType.EXPENSE, amount = 900_000, categoryId = 1, dateJalali = "1405-10-10", createdAt = 10, note = "خرید", title = "خرید بزرگ", source = "manual"),
        TransactionEntity(id = 5, type = TxType.EXPENSE, amount = 2_000_000, categoryId = 2, dateJalali = "1405-09-20", createdAt = 20, note = "قبض", source = "manual"),
        TransactionEntity(id = 6, type = TxType.INCOME, amount = 5_000_000, categoryId = null, dateJalali = "1405-09-02", createdAt = 2, note = "پاداش", source = "manual"),
        TransactionEntity(id = 7, type = TxType.EXPENSE, amount = 9_000_000, categoryId = 1, dateJalali = "1405-10-11", createdAt = 99, deletedAt = 100, note = "حذف‌شده", source = "manual")
    )

    @Test
    fun widgetBalance_totalAndMonthIncomeExpense() {
        val blocks = emptyList<SmsBlockEntity>()
        val data = WidgetDataCalculator.balance(blocks, baseTxs, today)
        assertNull(data.totalBalance)
        assertEquals(1_000_000L, data.monthIncome)
        assertEquals(1_400_000L, data.monthExpense)
        assertEquals("دی 1405", data.monthLabel)

        // با بلوک دارای مانده‌ی دستی و پیامک قدیمی‌تر
        val block = SmsBlockEntity(id = 1, name = "بانک ملت", manualBalance = 5_000_000L, manualBalanceSetAt = 100_000L)
        val txs = baseTxs + smsTx(8, balance = 3_000_000L, at = 50_000L)
        val withBalance = WidgetDataCalculator.balance(listOf(block), txs, today)
        assertEquals(5_000_000L, withBalance.totalBalance)
        // مانده‌ی دستی با پیامک جدیدتر خودکار برمی‌گردد
        val newerTxs = baseTxs + smsTx(9, balance = 3_000_000L, at = 200_000L)
        assertEquals(3_000_000L, WidgetDataCalculator.balance(listOf(block), newerTxs, today).totalBalance)
    }

    @Test
    fun widgetReminders_listsActiveItemsByNearestDueAndEmptyState() {
        val empty = WidgetDataCalculator.reminders(emptyList(), emptyList(), emptyList(), emptyList(), today)
        assertTrue(empty.isEmpty)
        assertEquals(0, empty.totalCount)

        val notes = listOf(
            FinancialNoteEntity(id = 1, title = "اجاره", amount = 2_000_000L, dueTimestamp = today.plusDays(2).toMillis(12)),
            FinancialNoteEntity(id = 2, title = "انجام‌شده", dueTimestamp = today.toMillis(9), isDone = true)
        )
        val installments = listOf(
            InstallmentEntity(id = 1, title = "وام مسکن", amount = 1_000_000L, firstDue = "1405-10-11", totalCount = 4, paidCount = 0, kind = InstallmentKind.INSTALLMENT),
            InstallmentEntity(id = 2, title = "برق", amount = 150_000L, firstDue = "1405-10-13", totalCount = 1, paidCount = 0, kind = InstallmentKind.BILL),
            InstallmentEntity(id = 3, title = "تمام‌شده", amount = 1L, firstDue = "1405-10-01", totalCount = 1, paidCount = 1)
        )
        val checks = listOf(
            CheckEntity(id = 1, counterparty = "علی", amount = 500_000L, dueTimestamp = today.plusDays(1).toMillis(12), status = CheckStatus.PENDING),
            CheckEntity(id = 2, counterparty = "پاس‌شده", amount = 9_000L, dueTimestamp = today.toMillis(12), status = CheckStatus.CLEARED)
        )
        val debts = listOf(
            DebtEntity(id = 1, title = "رضا", amount = 700_000L, paidAmount = 200_000L, isCredit = true, status = DebtStatus.PARTIAL),
            DebtEntity(id = 2, title = "تسویه", amount = 100_000L, isCredit = false, settled = true, status = DebtStatus.SETTLED)
        )

        val data = WidgetDataCalculator.reminders(notes, installments, debts, checks, today)
        assertEquals(5, data.totalCount) // یادداشت + قسط + قبض + چک + طلب
        assertEquals(4, data.lines.size)
        val joined = data.lines.joinToString("\n")
        assertTrue(joined.contains("قسط • وام مسکن"))
        assertTrue(joined.contains("امروز"))
        assertTrue(joined.contains("چک پرداختی • علی"))
        assertTrue(joined.contains("فردا"))
        assertTrue(joined.contains("یادداشت • اجاره"))
        assertTrue(joined.contains("2 روز دیگر"))
        assertTrue(joined.contains("قبض • برق"))
        // یادداشت/قسط/قبض/چک امروز و نزدیک اول می‌آیند
        assertTrue(data.lines[0].contains("وام مسکن"))
        assertTrue(data.lines[1].contains("چک پرداختی"))
        // موارد بی‌سررسید و تسویه‌شده
        assertFalse(joined.contains("تمام‌شده"))
        assertFalse(joined.contains("پاس‌شده"))
        assertFalse(joined.contains("تسویه"))
    }

    @Test
    fun widgetChart_barsAndTotalsForCurrentMonth() {
        val data = WidgetDataCalculator.chart(baseTxs, today)
        assertEquals("دی 1405", data.monthLabel)
        assertEquals(1_000_000L, data.income)
        assertEquals(1_400_000L, data.expense)
        val daysInDey = JalaliCalendar.monthLength(1405, 10)
        assertEquals(daysInDey, data.bars.size)
        // روز ۵: خرج 500,000 (ناهار + تاکسی)؛ روز ۱۰: خرج 900,000؛ روز ۱: واریز 1,000,000
        assertEquals(500_000L, data.bars[4].expense)
        assertEquals(0L, data.bars[4].income)
        assertEquals(900_000L, data.bars[9].expense)
        assertEquals(1_000_000L, data.bars[0].income)
        // تراکنش حذف‌شده (9 میلیون روز ۱۱) در نمودار نمی‌آید
        assertEquals(0L, data.bars[10].expense)
    }

    @Test
    fun widgetAssets_totalValueUsdAndGoldRates() {
        val assets = listOf(
            AssetEntity(id = 1, code = "Gold18", quantity = 20.0),
            AssetEntity(id = 2, code = "USD", quantity = 1000.0, buyPriceToman = 286_000L)
        )
        val rates = listOf(
            CachedRateEntity(code = "Gold18", nameFa = "طلای ۱۸ عیار", priceToman = 25_330_800L, updatedAt = 200L),
            CachedRateEntity(code = "USD", nameFa = "دلار آمریکا", priceToman = 297_900L, updatedAt = 150L)
        )
        val data = WidgetDataCalculator.assets(assets, rates)
        assertEquals(804_516_000L, data.totalValue)
        assertEquals(297_900L, data.usdRate)
        assertEquals(25_330_800L, data.gold18Rate)
        assertEquals(200L, data.updatedAt)
        val empty = WidgetDataCalculator.assets(emptyList(), emptyList())
        assertEquals(0L, empty.totalValue)
        assertNull(empty.usdRate)
        assertNull(empty.gold18Rate)
        assertNull(empty.updatedAt)
    }

    @Test
    fun widgetDebts_sumsReceivablePayableAndNet() {
        val debts = listOf(
            DebtEntity(id = 1, title = "رضا", amount = 1_000_000L, paidAmount = 200_000L, isCredit = true, status = DebtStatus.PARTIAL),
            DebtEntity(id = 2, title = "سارا", amount = 400_000L, paidAmount = 100_000L, isCredit = false, status = DebtStatus.PARTIAL),
            DebtEntity(id = 3, title = "تسویه", amount = 900_000L, isCredit = true, settled = true, status = DebtStatus.SETTLED)
        )
        val data = WidgetDataCalculator.debts(debts)
        assertEquals(800_000L, data.receivable)
        assertEquals(300_000L, data.payable)
        assertEquals(500_000L, data.net)
        val empty = WidgetDataCalculator.debts(emptyList())
        assertEquals(0L, empty.receivable)
        assertEquals(0L, empty.payable)
        assertEquals(0L, empty.net)
    }

    @Test
    fun widgetRecentTransactions_listsLatestWithTitleCategoryAndDirection() {
        val data = WidgetDataCalculator.recentTransactions(baseTxs, categories)
        assertEquals(4, data.items.size)
        val first = data.items[0]
        assertEquals("خرید بزرگ", first.title) // عنوان سفارشی اولویت دارد
        assertEquals("خوراک", first.category)
        assertEquals(900_000L, first.amount)
        assertFalse(first.isIncome)
        assertEquals("1405-10-10", first.dateJalali)
        // روز ۵ دو تراکنش است؛ جدیدتر (createdAt=6 تاکسی) اول می‌آید
        assertEquals("تاکسی", data.items[1].title)
        assertEquals("رفت‌وآمد", data.items[1].category)
        assertEquals("ناهار", data.items[2].title)
        val income = data.items[3]
        assertEquals("حقوق", income.title)
        assertTrue(income.isIncome)
        assertEquals("بدون دسته", income.category) // categoryId خالی
        // تراکنش حذف‌شده و قدیمی‌تر از ۴ مورد نمی‌آید
        assertTrue(data.items.none { it.title == "حذف‌شده" })
        assertTrue(WidgetDataCalculator.recentTransactions(emptyList(), categories).items.isEmpty())
    }

    @Test
    fun widgetRecords_topExpenseDayMonthIncomeAndCategory() {
        val data = WidgetDataCalculator.records(baseTxs, categories, today)
        assertEquals("دی 1405", data.monthLabel)
        // بیشترین خرج روز (رکورد کلی): 20 آذر 1405 با 2,000,000 (بزرگ‌ترین روز دی 900,000 در 10 دی است)
        assertEquals("20 آذر 1405", data.topExpenseDayLabel)
        assertEquals(2_000_000L, data.topExpenseDayAmount)
        // بیشترین خرج ماه: آذر 1405 با 2,000,000 (دی 1405 1,400,000)
        assertEquals("آذر 1405", data.topExpenseMonthLabel)
        assertEquals(2_000_000L, data.topExpenseMonthAmount)
        // بیشترین واریز: 5,000,000 در آذر
        assertEquals("2 آذر 1405", data.topIncomeLabel)
        assertEquals(5_000_000L, data.topIncomeAmount)
        // پرخرج‌ترین دسته ماه جاری: خوراک با 1,200,000
        assertEquals("خوراک", data.topCategoryName)
        assertEquals(1_200_000L, data.topCategoryAmount)

        val empty = WidgetDataCalculator.records(emptyList(), categories, today)
        assertNull(empty.topExpenseDayLabel)
        assertEquals(0L, empty.topExpenseDayAmount)
        assertNull(empty.topExpenseMonthLabel)
        assertNull(empty.topIncomeLabel)
        assertNull(empty.topCategoryName)
        assertEquals(0L, empty.topCategoryAmount)
    }

    @Test
    fun widgetCashflow_incomeExpenseNetAndSavingsRate() {
        val data = WidgetDataCalculator.cashflow(baseTxs, today)
        assertEquals("دی 1405", data.monthLabel)
        assertEquals(1_000_000L, data.income)
        assertEquals(1_400_000L, data.expense)
        assertEquals(-400_000L, data.net)
        assertEquals(-40.0, data.savingsRatePercent ?: 0.0, 0.001)
        assertEquals("-40٪", WidgetDataCalculator.formatSavingsRate(data.savingsRatePercent))

        // ماه بدون درآمد: نرخ پس‌انداز نامشخص
        val noIncome = listOf(TransactionEntity(id = 1, type = TxType.EXPENSE, amount = 50_000L, dateJalali = "1405-10-02"))
        val noIncomeData = WidgetDataCalculator.cashflow(noIncome, today)
        assertEquals(-50_000L, noIncomeData.net)
        assertNull(noIncomeData.savingsRatePercent)
        assertEquals("—", WidgetDataCalculator.formatSavingsRate(null))
        assertEquals("0٪", WidgetDataCalculator.formatSavingsRate(0.0))

        // ماه با پس‌انداز مثبت
        val positive = listOf(
            TransactionEntity(id = 1, type = TxType.INCOME, amount = 2_000_000L, dateJalali = "1405-10-01"),
            TransactionEntity(id = 2, type = TxType.EXPENSE, amount = 500_000L, dateJalali = "1405-10-02")
        )
        val positiveData = WidgetDataCalculator.cashflow(positive, today)
        assertEquals(1_500_000L, positiveData.net)
        assertEquals(75.0, positiveData.savingsRatePercent ?: 0.0, 0.001)
        assertEquals("75٪", WidgetDataCalculator.formatSavingsRate(positiveData.savingsRatePercent))
    }

    @Test
    fun widgetDateFormatting_usesEnglishDigits() {
        assertEquals("10 دی 1405", WidgetDataCalculator.dateLabel("1405-10-10"))
        assertEquals("1405-10-xx", WidgetDataCalculator.dateLabel("1405-10-xx"))
        assertEquals("دی 1405", WidgetDataCalculator.monthLabel(today))
    }

    // ------------------------------------------------------------ 7. منابع و اعتبار ویجت‌ها

    private val widgetKeys = listOf("balance", "reminders", "chart", "assets", "debts", "recent", "records", "cashflow")
    private val providerClasses = listOf(
        "BalanceWidgetProvider", "RemindersWidgetProvider", "ChartWidgetProvider", "AssetsWidgetProvider",
        "DebtsWidgetProvider", "RecentTxWidgetProvider", "RecordsWidgetProvider", "CashflowWidgetProvider"
    )
    private val allowedLayoutTags = setOf(
        "LinearLayout", "RelativeLayout", "FrameLayout", "TextView", "ImageView", "ProgressBar", "View", "Space"
    )

    @Test
    fun widgets_manifestRegistersAllEightProvidersWithAppWidgetUpdate() {
        val manifest = srcFile("src/main/AndroidManifest.xml").readText()
        providerClasses.forEach { cls ->
            assertTrue("manifest missing receiver for $cls", manifest.contains(".widgets.$cls"))
            assertTrue("manifest missing widget label for $cls", manifest.contains("widget_${widgetKeys[providerClasses.indexOf(cls)]}_label"))
        }
        assertEquals(8, Regex("android\\.appwidget\\.action\\.APPWIDGET_UPDATE").findAll(manifest).count())
        assertEquals(8, Regex("android:name=\"android\\.appwidget\\.provider\"").findAll(manifest).count())
        assertTrue(manifest.contains("android:exported=\"true\""))
    }

    @Test
    fun widgets_providerXmlsAreValidAndResizableWithPreview() {
        val xmlDir = resDir("xml")
        val builder = DocumentBuilderFactory.newInstance().newDocumentBuilder()
        widgetKeys.forEach { key ->
            val file = File(xmlDir, "widget_${key}_info.xml")
            assertTrue("missing ${file.name}", file.isFile)
            val doc = builder.parse(file)
            val root = doc.documentElement
            assertEquals("appwidget-provider", root.tagName)
            fun attr(name: String): String? {
                for (i in 0 until root.attributes.length) {
                    val item = root.attributes.item(i)
                    if (item.nodeName.endsWith(":$name") || item.nodeName == name) return item.nodeValue
                }
                return null
            }
            assertEquals("1800000", attr("updatePeriodMillis"))
            val resize = attr("resizeMode") ?: ""
            assertTrue("$key resizeMode must be horizontal|vertical", resize.contains("horizontal") && resize.contains("vertical"))
            assertEquals("@layout/widget_$key", attr("initialLayout"))
            assertEquals("@layout/widget_$key", attr("previewLayout"))
            assertEquals("@string/widget_${key}_desc", attr("description"))
            assertTrue("$key minWidth", (attr("minWidth") ?: "").endsWith("dp"))
            assertTrue("$key minHeight", (attr("minHeight") ?: "").endsWith("dp"))
        }
        val strings = srcFile("src/main/res/values/strings.xml").readText()
        widgetKeys.forEach { key ->
            assertTrue(strings.contains("widget_${key}_label"))
            assertTrue(strings.contains("widget_${key}_desc"))
        }
    }

    @Test
    fun widgets_layoutsUseOnlyStandardAndroidViews() {
        val layoutDir = resDir("layout")
        val builder = DocumentBuilderFactory.newInstance().newDocumentBuilder()
        widgetKeys.forEach { key ->
            val file = File(layoutDir, "widget_$key.xml")
            assertTrue("missing ${file.name}", file.isFile)
            val raw = file.readText()
            assertFalse("$key must not use compose", raw.contains("androidx.") || raw.contains("ComposeView"))
            val doc = builder.parse(file)
            fun walk(node: org.w3c.dom.Node) {
                if (node is org.w3c.dom.Element) {
                    val tag = node.tagName
                    assertTrue("$key has non-standard tag $tag", tag in allowedLayoutTags)
                }
                val children = node.childNodes
                for (i in 0 until children.length) walk(children.item(i))
            }
            walk(doc.documentElement)
            assertTrue("$key root must have widget_root id", raw.contains("@+id/widget_root"))
        }
        // دارایی‌های پس‌زمینه و دکمه هم موجودند
        listOf("widget_bg_dark.xml", "widget_bg_light.xml", "widget_btn_bg.xml").forEach { name ->
            assertTrue("missing $name", File(resDir("drawable"), name).isFile)
        }
    }

    @Test
    fun version_is170_withVersionCode10() {
        val gradle = srcFile("build.gradle.kts").readText()
        assertTrue(gradle.contains("versionCode = 10"))
        assertTrue(gradle.contains("versionName = \"1.7.0\""))
    }

    @Test
    fun readmeDoesNotMentionRateSourceName() {
        val readmeFile = listOf(File("../README.md"), File("README.md"))
            .firstOrNull { it.isFile } ?: error("README.md not found")
        val readme = readmeFile.readText().lowercase()
        assertFalse(readme.contains("emofid"))
        assertFalse(readme.contains("مفید"))
    }
}
