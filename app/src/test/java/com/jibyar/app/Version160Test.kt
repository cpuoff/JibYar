package com.jibyar.app

import androidx.compose.ui.graphics.Color
import com.jibyar.app.core.AssetCategory
import com.jibyar.app.core.AssetMath
import com.jibyar.app.core.BankLogoKind
import com.jibyar.app.core.BankLogos
import com.jibyar.app.core.CategoryColors
import com.jibyar.app.core.MarketCatalog
import com.jibyar.app.core.MarketRateParser
import com.jibyar.app.core.RawQuote
import com.jibyar.app.core.ReportsLogic
import com.jibyar.app.data.AssetEntity
import com.jibyar.app.data.CachedRateEntity
import com.jibyar.app.data.CategoryEntity
import com.jibyar.app.data.Migration6_7
import com.jibyar.app.data.TransactionEntity
import com.jibyar.app.data.TxType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigInteger

/**
 * تست‌های نسخه‌ی 1.6.0:
 * - تشخیص لوگوی بانک‌ها/سرویس‌ها از نام بلوک، فرستنده و عنوان (فارسی/انگلیسی/عربی)
 * - پارسر نرخ لحظه‌ای و تبدیل ریال/دلار به تومان + هدر accept-info + ادغام نرخ دستی
 * - محاسبه‌ی ارزش، سود/زیان و جمع سبد دارایی‌ها
 * - مهاجرت امن 6 → 7
 * - داده‌ی یکپارچه‌ی گزارش (بازه، تفکیک دسته، جستجو در همان بازه)
 */
class Version160Test {

    // ------------------------------------------------------------ BankLogos

    @Test
    fun bankLogos_findsPersianAndEnglishNames() {
        assertEquals("mellat", BankLogos.detect("بانک ملت")?.key)
        assertEquals("mellat", BankLogos.detect("Bank Mellat")?.key)
        assertEquals("melli", BankLogos.detect("بانک ملی ایران")?.key)
        assertEquals("saman", BankLogos.detect("Saman Bank")?.key)
        assertEquals("pasargad", BankLogos.detect("بانک پاسارگاد")?.key)
        assertEquals("tejarat", BankLogos.detect("Bank Tejarat")?.key)
        assertEquals("blu", BankLogos.detect("بلوبانک")?.key)
        assertEquals("wepod", BankLogos.detect("Wepod")?.key)
        assertEquals("bankino", BankLogos.detect("بانکینو")?.key)
        assertEquals("digipay", BankLogos.detect("دیجی‌پی")?.key)
        assertEquals("snappay", BankLogos.detect("اسنپ‌پی")?.key)
        assertEquals("torobpay", BankLogos.detect("ترب‌پی")?.key)
        assertEquals("tara", BankLogos.detect("تارا ۳۶۰")?.key)
        assertEquals("zarrinpal", BankLogos.detect("زرین‌پال")?.key)
        assertEquals("zibal", BankLogos.detect("Zibal")?.key)
    }

    @Test
    fun bankLogos_isRobustToArabicLettersAndSpacing() {
        // ك عربی و ي عربی و نیم‌فاصله
        assertEquals("mellat", BankLogos.detect("بانك ملت")?.key)
        assertEquals("melli", BankLogos.detect("بانک ملي")?.key)
        assertEquals("digipay", BankLogos.detect("دیجی پی")?.key)
        assertEquals("digipay", BankLogos.detect("دیجیپی")?.key)
        assertEquals("enbank", BankLogos.detect("EGHTESAD NOVIN")?.key)
    }

    @Test
    fun bankLogos_longestAliasWinsForSubstrings() {
        assertEquals("toseesaderat", BankLogos.detect("بانک توسعه صادرات ایران")?.key)
        assertEquals("saderat", BankLogos.detect("بانک صادرات")?.key)
        assertEquals("toseetaavon", BankLogos.detect("بانک توسعه تعاون")?.key)
        assertEquals("mehriran", BankLogos.detect("بانک قرض‌الحسنه مهر ایران")?.key)
        assertEquals("sanatmadano", BankLogos.detect("بانک صنعت و معدن")?.key)
        assertEquals("khavarmianeh", BankLogos.detect("بانک خاورمیانه")?.key)
        assertEquals("iranzamin", BankLogos.detect("بانک ایران‌زمین")?.key)
    }

    @Test
    fun bankLogos_doesNotMatchPartialWords() {
        assertNull(BankLogos.detect("ملیحه"))
        assertNull(BankLogos.detect("آپدیت برنامه"))
        assertNull(BankLogos.detect("دی ماه 1405"))
        assertNull(BankLogos.detect("خرید شارژ"))
        assertNull(BankLogos.detect(""))
        assertNull(BankLogos.detect(null))
    }

    @Test
    fun bankLogos_manualSelectionOverridesAutoDetection() {
        val manual = BankLogos.resolveForBlock("blu", "بانک ملت", listOf("Bank Mellat"))
        assertEquals("blu", manual?.key)
        val bySender = BankLogos.resolveForBlock(null, "بلوک اصلی", listOf("99999", "Bank Melli"))
        assertEquals("melli", bySender?.key)
        val auto = BankLogos.resolveForBlock(null, "بانک سامان", emptyList())
        assertEquals("saman", auto?.key)
        assertNull(BankLogos.resolveForBlock("unknown_key", "چیز نامعلوم", listOf("12345")))
    }

    @Test
    fun bankLogos_catalogIsCompleteAndUnique() {
        val keys = BankLogos.all.map { it.key }
        assertEquals(keys.size, keys.toSet().size)
        assertTrue(BankLogos.all.all { it.drawableRes != 0 })
        assertTrue(BankLogos.all.all { it.aliases.isNotEmpty() })
        assertTrue(BankLogos.all.all { it.nameFa.isNotBlank() && it.nameEn.isNotBlank() })
        // همه‌ی موارد درخواستی اصلی در کاتالوگ هستند
        val required = listOf(
            "mellat", "melli", "saman", "pasargad", "tejarat", "saderat", "sepah",
            "keshavarzi", "ayandeh", "blu", "wepod", "shahr", "parsian", "enbank",
            "resalat", "refah", "maskan", "karafarin", "sina", "post", "iranzamin",
            "dey", "sarmayeh", "mehriran", "gardeshgari", "khavarmianeh",
            "toseetaavon", "toseesaderat", "sanatmadano", "bankino",
            "digipay", "snappay", "torobpay", "tara", "azkivam", "zibal", "zarrinpal", "ap"
        )
        required.forEach { k -> assertNotNull("missing $k", BankLogos.byKey(k)) }
        assertTrue(BankLogos.all.any { it.kind == BankLogoKind.NEO_BANK })
        assertTrue(BankLogos.all.any { it.kind == BankLogoKind.PAYMENT })
    }

    // ------------------------------------------------------------ MarketRateParser

    @Test
    fun epoch_parsesMillisAndSeconds() {
        assertEquals(1798790918989L, MarketRateParser.parseEpochMs("1798790918989"))
        assertEquals(1798790918000L, MarketRateParser.parseEpochMs("1798790918"))
        assertEquals(1798790918989L, MarketRateParser.parseEpochMs("  epoch=1798790918989\n"))
        assertNull(MarketRateParser.parseEpochMs("not a number"))
        assertNull(MarketRateParser.parseEpochMs(""))
    }

    @Test
    fun acceptInfo_hasFullIntegerWithoutScientificNotation() {
        assertEquals("4564567000.3094776426", MarketRateParser.acceptInfo(1000L, 0L))
        // زمان واقعی میلی‌ثانیه × 4564567 از محدوده‌ی Int می‌گذرد و باید کامل نوشته شود
        val now = 1_798_790_918_989L
        val offset = 1_234_567L
        val expected = BigInteger.valueOf(now).add(BigInteger.valueOf(offset))
            .multiply(BigInteger.valueOf(4_564_567L)).toString() + ".3094776426"
        val actual = MarketRateParser.acceptInfo(now, offset)
        assertEquals(expected, actual)
        assertFalse(actual.contains("E", ignoreCase = true))
        assertTrue(actual.endsWith(".3094776426"))
    }

    private val sampleQuotesJson = """
        {
          "currencyLive": [
            {"abbr":"USDT","name":"تتر","close":30110600,"chperc":-0.3},
            {"abbr":"USD","name":"دلار آمریکا","close":"30,050,000","chperc":0.5},
            {"abbr":"EUR","name":"یورو","close":33000000},
            {"abbr":"TRY","name":"لیر ترکیه","close":700000}
          ],
          "goldAndCoinLive": [
            {"abbr":"Gold18","name":"طلای ۱۸ عیار","close":45000000,"chperc":1.2},
            {"abbr":"IMCOIN","name":"سکه امامی","close":500000000,"chperc":0.0},
            {"abbr":"XAUUSD","name":"انس طلا","close":2500,"chperc":-0.5},
            {"abbr":"BTC","name":"بیت‌کوین","close":90000,"chperc":2.1},
            {"abbr":"ETH","name":"اتریوم","close":3000}
          ]
        }
    """.trimIndent()

    @Test
    fun parseQuotes_readsAbbrCloseAndChange() {
        val quotes = MarketRateParser.parseQuotes(sampleQuotesJson)
        val byCode = quotes.associateBy { it.code }
        assertEquals(30110600.0, byCode["USDT"]?.priceRaw ?: 0.0, 0.001)
        assertEquals(-0.3, byCode["USDT"]?.changePercent ?: 0.0, 0.001)
        assertEquals(30050000.0, byCode["USD"]?.priceRaw ?: 0.0, 0.001)
        assertNull(byCode["EUR"]?.changePercent)
        assertEquals(45000000.0, byCode["Gold18"]?.priceRaw ?: 0.0, 0.001)
        assertEquals(9, quotes.size) // 4 ارز + 5 طلا/سکه/کریپتو
    }

    @Test
    fun parseQuotes_handlesMalformedAndNestedResponses() {
        assertTrue(MarketRateParser.parseQuotes("not json").isEmpty())
        assertTrue(MarketRateParser.parseQuotes("{}").isEmpty())
        val nested = """{"data":{"result":{"currencyLive":[{"abbr":"USD","close":30000000}]}}}"""
        val quotes = MarketRateParser.parseQuotes(nested)
        assertEquals(1, quotes.size)
        assertEquals("USD", quotes.first().code)
    }

    @Test
    fun buildRates_convertsRialAndUsdToToman() {
        val quotes = MarketRateParser.parseQuotes(sampleQuotesJson)
        val rates = MarketRateParser.buildRates(quotes, updatedAt = 1234L).associateBy { it.code }

        // ریال → تومان (تقسیم بر 10)
        assertEquals(3_011_060L, rates["USDT"]?.priceToman)
        assertEquals(3_005_000L, rates["USD"]?.priceToman)
        assertEquals(3_300_000L, rates["EUR"]?.priceToman)
        assertEquals(4_500_000L, rates["Gold18"]?.priceToman)
        assertEquals(50_000_000L, rates["IMCOIN"]?.priceToman)

        // دلار → تومان با نرخ تتر (مقدم بر دلار)؛ «انس طلا» در 1.6.1 از کاتالوگ حذف شده و نباید نرخ بسازد
        val usdtToman = 3_011_060.0
        assertNull(rates["XAUUSD"])
        assertEquals((90000 * usdtToman).toLong(), rates["BTC"]?.priceToman)
        assertEquals((3000 * usdtToman).toLong(), rates["ETH"]?.priceToman)

        assertEquals("گرم", rates["Gold18"]?.unit)
        assertEquals("سکه", rates["IMCOIN"]?.unit)
        assertFalse(rates["Gold18"]?.isManual ?: true)
        assertEquals(1234L, rates["Gold18"]?.updatedAt)
        assertEquals(1.2, rates["Gold18"]?.changePercent ?: 0.0, 0.001)
        assertNull(rates["GBP"]) // در JSON نبود
    }

    @Test
    fun buildRates_fallsBackToUsdWhenUsdtMissing() {
        val quotes = listOf(
            RawQuote("USD", "دلار", 3_000_000.0, null),
            RawQuote("BTC", "بیت‌کوین", 100_000.0, 1.0)
        )
        val rates = MarketRateParser.buildRates(quotes, updatedAt = 5L).associateBy { it.code }
        assertEquals(300_000L, rates["USD"]?.priceToman)
        assertEquals(30_000_000_000L, rates["BTC"]?.priceToman) // 100000 دلار × 300,000 تومان
    }

    @Test
    fun mergeRates_keepsManualRatesUntouched() {
        val existing = listOf(
            CachedRateEntity(
                code = "Gold18", nameFa = "طلای ۱۸ عیار", priceRaw = 5_000_000.0,
                priceToman = 5_000_000L, unit = "گرم", updatedAt = 10L, isManual = true
            ),
            CachedRateEntity(
                code = "USD", nameFa = "دلار آمریکا", priceRaw = 1.0,
                priceToman = 100L, unit = "دلار", updatedAt = 10L, isManual = false
            )
        )
        val fetched = listOf(
            CachedRateEntity("Gold18", "طلای ۱۸ عیار", 45_000_000.0, 4_500_000L, "گرم", 1.0, 20L, false),
            CachedRateEntity("USD", "دلار آمریکا", 30_000_000.0, 3_000_000L, "دلار", 0.5, 20L, false),
            CachedRateEntity("BTC", "بیت‌کوین", 90_000.0, 270_000_000_000L, "بیت‌کوین", 2.0, 20L, false)
        )
        val merged = MarketRateParser.mergeRates(existing, fetched).associateBy { it.code }
        assertEquals(5_000_000L, merged["Gold18"]?.priceToman)
        assertTrue(merged["Gold18"]?.isManual ?: false)
        assertEquals(3_000_000L, merged["USD"]?.priceToman)
        assertEquals(270_000_000_000L, merged["BTC"]?.priceToman)
        assertEquals(3, merged.size)
    }

    @Test
    fun catalog_has15ItemsInFourCategories() {
        // 1.6.1: «انس طلا» (XAUUSD) حذف شد و ۱۵ آیتم باقی ماند
        assertEquals(15, MarketCatalog.items.size)
        assertEquals(15, MarketCatalog.items.map { it.code }.toSet().size)
        assertEquals(7, MarketCatalog.inCategory(AssetCategory.CURRENCY).size)
        assertEquals(6, MarketCatalog.inCategory(AssetCategory.GOLD_COIN).size)
        assertEquals(2, MarketCatalog.inCategory(AssetCategory.CRYPTO).size)
        assertEquals(15, MarketCatalog.inCategory(null).size)
        val codes = MarketCatalog.items.map { it.code }.toSet()
        listOf("USD", "USDT", "EUR", "GBP", "AED", "TRY", "CNY", "Gold18",
            "IMCOIN", "BACOIN", "HACOIN", "QUCOIN", "GRCOIN", "BTC", "ETH")
            .forEach { assertTrue("missing $it", it in codes) }
        assertFalse("XAUUSD" in codes)
        assertNull(MarketCatalog.find("XAUUSD"))
    }

    // ------------------------------------------------------------ AssetMath

    private fun rate(code: String, toman: Long) =
        CachedRateEntity(code = code, priceToman = toman, updatedAt = 100L)

    @Test
    fun assetMath_valueAndProfit() {
        val rates = mapOf("BTC" to rate("BTC", 270_000_000_000L), "Gold18" to rate("Gold18", 4_500_000L))
        val btc = AssetEntity(id = 1, code = "BTC", quantity = 0.05, buyPriceToman = 200_000_000_000L)
        assertEquals(13_500_000_000L, AssetMath.valueToman(btc, rates))
        assertEquals(10_000_000_000L, AssetMath.costToman(btc))
        assertEquals(3_500_000_000L, AssetMath.profitToman(btc, rates))
        assertEquals(35.0, AssetMath.profitPercent(btc, rates) ?: 0.0, 0.001)

        val gold = AssetEntity(id = 2, code = "Gold18", quantity = 4.5, buyPriceToman = null)
        assertEquals(20_250_000L, AssetMath.valueToman(gold, rates))
        assertNull(AssetMath.costToman(gold))
        assertNull(AssetMath.profitToman(gold, rates))
    }

    @Test
    fun assetMath_missingRateAndTotals() {
        val rates = mapOf("USD" to rate("USD", 300_000L))
        val usd = AssetEntity(id = 1, code = "USD", quantity = 100.0, buyPriceToman = 250_000L)
        val eur = AssetEntity(id = 2, code = "EUR", quantity = 50.0, buyPriceToman = 320_000L) // نرخی ندارد
        assertNull(AssetMath.valueToman(eur, rates))
        assertEquals(30_000_000L, AssetMath.valueToman(usd, rates))
        assertEquals(30_000_000L, AssetMath.totalValue(listOf(usd, eur), rates))
        assertEquals(25_000_000L, AssetMath.totalCost(listOf(usd, eur), rates))
        assertEquals(5_000_000L, AssetMath.totalProfit(listOf(usd, eur), rates))
        assertTrue(AssetMath.hasAnyCost(listOf(usd, eur)))
        assertFalse(AssetMath.hasAnyCost(listOf(AssetEntity(id = 3, code = "USD", quantity = 1.0))))
        assertEquals(100L, AssetMath.lastUpdatedAt(rates))
        assertNull(AssetMath.lastUpdatedAt(emptyMap()))
    }

    @Test
    fun assetMath_parsingAndFormatting() {
        assertEquals(0.05, AssetMath.parseQuantity("۰٫۰۵") ?: 0.0, 0.0001)
        assertEquals(4.5, AssetMath.parseQuantity("4.5") ?: 0.0, 0.0001)
        assertEquals(1000.0, AssetMath.parseQuantity("1,000") ?: 0.0, 0.0001)
        assertNull(AssetMath.parseQuantity("0"))
        assertNull(AssetMath.parseQuantity("-1"))
        assertNull(AssetMath.parseQuantity("abc"))
        assertEquals("0.05", AssetMath.formatQuantity(0.05))
        assertEquals("4.5", AssetMath.formatQuantity(4.5))
        assertEquals("1", AssetMath.formatQuantity(1.0))
        assertEquals("+1.2٪", AssetMath.formatChangePercent(1.234))
        assertEquals("-0.3٪", AssetMath.formatChangePercent(-0.34))
        assertEquals("0٪", AssetMath.formatChangePercent(0.0))
        assertEquals("—", AssetMath.formatChangePercent(null))
    }

    // ------------------------------------------------------------ Migration 6 → 7

    @Test
    fun migration6_7_createsNewTablesAndAddsMissingColumns() {
        val sql = Migration6_7.plan(emptySet(), emptySet())
        assertEquals(4, sql.size)
        assertTrue(sql[0].contains("CREATE TABLE IF NOT EXISTS assets"))
        assertTrue(sql[1].contains("CREATE TABLE IF NOT EXISTS cached_rates"))
        assertEquals(Migration6_7.ADD_CATEGORY_COLOR, sql[2])
        assertEquals(Migration6_7.ADD_BLOCK_BANK_LOGO, sql[3])
        sql.forEach { st ->
            val upper = st.uppercase()
            assertFalse("DROP is forbidden: $st", upper.contains("DROP"))
            assertFalse("DELETE is forbidden: $st", upper.contains("DELETE"))
        }
        // ستون‌های مورد انتظار Room در جدول‌ها
        listOf("id", "code", "quantity", "buyPriceToman", "note", "updatedAt")
            .forEach { assertTrue(Migration6_7.CREATE_ASSETS.contains(it)) }
        listOf("code", "nameFa", "priceRaw", "priceToman", "unit", "changePercent", "updatedAt", "isManual")
            .forEach { assertTrue(Migration6_7.CREATE_CACHED_RATES.contains(it)) }
    }

    @Test
    fun migration6_7_doesNotReAddExistingColumns() {
        val sql = Migration6_7.plan(setOf("id", "name", "color"), setOf("id", "name", "bankLogo"))
        assertEquals(2, sql.size)
        assertEquals(Migration6_7.CREATE_ASSETS, sql[0])
        assertEquals(Migration6_7.CREATE_CACHED_RATES, sql[1])
        assertTrue(sql.none { it.contains("ALTER TABLE") })
    }

    @Test
    fun newEntitiesHaveSafeDefaults() {
        val asset = AssetEntity()
        assertEquals("", asset.code)
        assertEquals(0.0, asset.quantity, 0.0)
        assertNull(asset.buyPriceToman)
        val cached = CachedRateEntity()
        assertFalse(cached.isManual)
        assertEquals(0L, cached.priceToman)
        val category = CategoryEntity(name = "x")
        assertNull(category.color)
    }

    // ------------------------------------------------------------ Reports unified logic

    private val categories = listOf(
        CategoryEntity(id = 1, name = "خوراک", icon = "fork_knife"),
        CategoryEntity(id = 2, name = "رفت‌وآمد", icon = "car")
    )

    private val txList = listOf(
        TransactionEntity(id = 1, type = TxType.EXPENSE, amount = 200_000, categoryId = 1, dateJalali = "1405-10-05", note = "ناهار", blockName = "بانک ملت"),
        TransactionEntity(id = 2, type = TxType.EXPENSE, amount = 800_000, categoryId = null, dateJalali = "1405-10-07", note = "تاکسی", blockName = "بانک ملت"),
        TransactionEntity(id = 3, type = TxType.INCOME, amount = 5_000_000, categoryId = null, dateJalali = "1405-10-01", note = "حقوق"),
        TransactionEntity(id = 4, type = TxType.EXPENSE, amount = 300_000, categoryId = 2, dateJalali = "1405-11-02", note = "بنزین", blockName = "بانک سامان"),
        TransactionEntity(id = 5, type = TxType.EXPENSE, amount = 900_000, categoryId = 1, dateJalali = "1404-10-10", note = "پارسال")
    )

    @Test
    fun reportsLogic_rangeFiltersByMonthOrYear() {
        val month = ReportsLogic.rangeTransactions(txList, yearly = false, year = 1405, month = 10)
        assertEquals(listOf(1L, 2L, 3L), month.map { it.id })
        val year = ReportsLogic.rangeTransactions(txList, yearly = true, year = 1405, month = 10)
        assertEquals(listOf(1L, 2L, 3L, 4L), year.map { it.id })
        val lastYear = ReportsLogic.rangeTransactions(txList, yearly = true, year = 1404, month = 10)
        assertEquals(listOf(5L), lastYear.map { it.id })
        assertEquals("آبان 1405", ReportsLogic.rangeLabel(false, 1405, 8))
        assertEquals("سال 1405", ReportsLogic.rangeLabel(true, 1405, 8))
    }

    @Test
    fun reportsLogic_expenseBreakdownSortedAndExcludesIncome() {
        val month = ReportsLogic.rangeTransactions(txList, yearly = false, year = 1405, month = 10)
        val breakdown = ReportsLogic.expenseBreakdown(month, categories)
        assertEquals(1_000_000L, ReportsLogic.totalExpense(month))
        assertEquals(2, breakdown.size)
        assertEquals("بدون دسته", breakdown[0].categoryName)
        assertEquals(800_000L, breakdown[0].total)
        assertEquals("خوراک", breakdown[1].categoryName)
        assertEquals(200_000L, breakdown[1].total)
        assertEquals(0.8f, breakdown[0].fraction, 0.001f)
        assertEquals(0.2f, breakdown[1].fraction, 0.001f)
        assertTrue(ReportsLogic.expenseBreakdown(emptyList(), categories).isEmpty())
    }

    @Test
    fun reportsLogic_searchStaysInsideSelectedRange() {
        val month = ReportsLogic.rangeTransactions(txList, yearly = false, year = 1405, month = 10)
        assertEquals(3, ReportsLogic.searchInRange(month, "  ", categories).size)
        assertEquals(listOf(1L, 2L), ReportsLogic.searchInRange(month, "بانک ملت", categories).map { it.id })
        assertEquals(listOf(2L), ReportsLogic.searchInRange(month, "800,000", categories).map { it.id })
        assertEquals(listOf(1L), ReportsLogic.searchInRange(month, "ناهار", categories).map { it.id })
        assertEquals(listOf(2L), ReportsLogic.searchInRange(month, "تاکسی", categories).map { it.id })
        // «بنزین» در ماه بعد است و نباید در جستجوی همین بازه پیدا شود
        assertTrue(ReportsLogic.searchInRange(month, "بنزین", categories).isEmpty())
        // عبارت «پیامک» فقط تراکنش‌های پیامکی را می‌آورد
        assertTrue(ReportsLogic.searchInRange(month, "پیامک", categories).isEmpty()) // source این ردیف‌ها manual است
        val smsTx = listOf(
            TransactionEntity(id = 9, type = TxType.EXPENSE, amount = 1000, source = "sms", dateJalali = "1405-10-02", note = "خرید")
        )
        assertEquals(1, ReportsLogic.searchInRange(smsTx, "پیامک", categories).size)
    }

    // ------------------------------------------------------------ Category colors

    @Test
    fun categoryColors_parseAndSuggest() {
        assertEquals(Color(0xFFE07A8E), CategoryColors.parseHex("#E07A8E"))
        assertEquals(Color(0xFFE07A8E), CategoryColors.parseHex("e07a8e"))
        assertNull(CategoryColors.parseHex(null))
        assertNull(CategoryColors.parseHex("#xyz"))
        assertNull(CategoryColors.parseHex("#12"))
        assertTrue(CategoryColors.Palette.size >= 8)
        assertEquals(CategoryColors.Palette[0], CategoryColors.suggestion(0))
        assertEquals(CategoryColors.Palette[0], CategoryColors.suggestion(CategoryColors.Palette.size))
        assertEquals(CategoryColors.Palette[1], CategoryColors.suggestion(1))
    }
}
