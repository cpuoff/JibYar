package com.jibyar.app

import androidx.compose.ui.graphics.vector.PathParser
import com.jibyar.app.core.AmountFormatting
import com.jibyar.app.core.AssetCategory
import com.jibyar.app.core.BankLogoKind
import com.jibyar.app.core.BankLogos
import com.jibyar.app.core.MarketCatalog
import com.jibyar.app.core.MarketRateParser
import com.jibyar.app.core.RawQuote
import com.jibyar.app.core.ReportsLogic
import com.jibyar.app.data.CachedRateEntity
import com.jibyar.app.data.CategoryEntity
import com.jibyar.app.data.InstallmentEntity
import com.jibyar.app.data.InstallmentKind
import com.jibyar.app.data.Migration7_8
import com.jibyar.app.data.TransactionEntity
import com.jibyar.app.data.TxType
import com.jibyar.app.ui.components.GroupedOffsetMapping
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.math.abs

/**
 * تست‌های نسخه‌ی 1.6.1:
 * - کش/سرعت BankLogos (رفع کندی گزارش‌ها)
 * - اعتبار همه‌ی VectorDrawableها و اطمینان از اینکه هیچ pathData از حد ۳۲٬۷۶۷ کاراکتری aapt2 رد نمی‌شود
 *   (علت واقعی کرش دیالوگ «تغییر لوگو» در 1.6.0: STRING_TOO_LARGE در ic_bank_melli/sepah/tejarat)
 * - سرعت ReportsLogic روی ۱۰۰۰ تراکنش (< 50ms)
 * - مهاجرت امن 7→8 و ستون logo قسط‌ها
 * - قالب‌بندی سه‌رقمی با کاما و OffsetMapping آن
 * - حذف XAUUSD از کاتالوگ و نادیده گرفتن امن کدهای قدیمی
 */
class Version161Test {

    private fun resDir(name: String): File {
        // تست‌های JVM گِرِیدل با workingDir = پوشه‌ی app اجرا می‌شوند
        val candidates = listOf(
            File("src/main/res/$name"),
            File("app/src/main/res/$name")
        )
        return candidates.firstOrNull { it.isDirectory }
            ?: error("resource dir not found: $name (cwd=${File(".").absolutePath})")
    }

    // ------------------------------------------------------------ BankLogos cache & perf

    @Test
    fun bankLogos_cachesDetectionResults() {
        BankLogos.clearCache()
        assertEquals(0, BankLogos.cacheSize())
        assertEquals("mellat", BankLogos.detect("بانک ملت")?.key)
        assertEquals(1, BankLogos.cacheSize())
        // همان متن دوباره از کش می‌آید و چیزی به کش اضافه نمی‌کند
        assertEquals("mellat", BankLogos.detect("بانک ملت")?.key)
        assertEquals(1, BankLogos.cacheSize())
        // نتیجه‌ی منفی (عدم تطبیق) هم کش می‌شود
        assertNull(BankLogos.findInText("خرید شارژ"))
        assertNull(BankLogos.findInText("خرید شارژ"))
        assertEquals(2, BankLogos.cacheSize())
        BankLogos.clearCache()
        assertEquals(0, BankLogos.cacheSize())
        assertTrue(BankLogos.normalizedAliasCount > 150)
    }

    @Test
    fun bankLogos_repeatedDetectionMatchesAfterCaching() {
        BankLogos.clearCache()
        val samples = listOf(
            "بانک ملت", "بانک ملی ایران", "Bank Mellat", "دیجی‌پی", "اسنپ‌پی", "Wepod", "بلوک اصلی"
        )
        repeat(3) {
            assertEquals("mellat", BankLogos.detect(samples[0])?.key)
            assertEquals("melli", BankLogos.detect(samples[1])?.key)
            assertEquals("mellat", BankLogos.detect(samples[2])?.key)
            assertEquals("digipay", BankLogos.detect(samples[3])?.key)
            assertEquals("snappay", BankLogos.detect(samples[4])?.key)
            assertEquals("wepod", BankLogos.detect(samples[5])?.key)
            assertNull(BankLogos.detect(samples[6]))
        }
        assertTrue(BankLogos.cacheSize() <= samples.size)
    }

    @Test
    fun bankLogos_manyRepeatedDetectionsAreFast() {
        BankLogos.clearCache()
        // گرم‌کردن JVM/کش
        BankLogos.detect("بانک ملت")
        val start = System.nanoTime()
        repeat(2000) { i ->
            when (i % 4) {
                0 -> BankLogos.detect("بانک ملت")
                1 -> BankLogos.detect("بانک سامان")
                2 -> BankLogos.detect("دیجی‌پی")
                else -> BankLogos.detect("بلوک نامعلوم")
            }
        }
        val elapsedMs = (System.nanoTime() - start) / 1_000_000.0
        assertTrue("2000 detections took ${elapsedMs}ms", elapsedMs < 100.0)
    }

    // ------------------------------------------------------------ Vector drawable validity

    @Test
    fun allBankLogoFilesExistAndAreValid() {
        val drawable = resDir("drawable")
        val nodpi = resDir("drawable-nodpi")
        val parser = PathParser()
        var totalPaths = 0
        var maxPathLen = 0

        BankLogos.all.forEach { logo ->
            val vectorFile = File(drawable, "ic_bank_${logo.key}.xml")
            val pngFile = File(nodpi, "ic_bank_${logo.key}.png")
            assertTrue("missing drawable for ${logo.key}", vectorFile.isFile || pngFile.isFile)
            if (pngFile.isFile) {
                val header = pngFile.inputStream().use { input -> ByteArray(8).also { input.read(it) } }
                assertEquals("PNG magic for ${logo.key}", -119, header[0].toInt()) // 0x89
                assertTrue("Wepod PNG must be clean/raster", pngFile.length() > 1000)
            }
            if (!vectorFile.isFile) return@forEach

            val raw = vectorFile.readText()
            assertFalse("compiled-corrupt placeholder in ${vectorFile.name}", raw.contains("STRING_TOO_LARGE"))
            // aapt2 هر رشته‌ی بلندتر از 32767 کاراکتر را با STRING_TOO_LARGE جایگزین می‌کند
            val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(vectorFile)
            val root = doc.documentElement
            assertEquals("vector", root.tagName.lowercase())
            fun attr(name: String): String? {
                for (i in 0 until root.attributes.length) {
                    val item = root.attributes.item(i)
                    if (item.nodeName.endsWith(":$name") || item.nodeName == name) return item.nodeValue
                }
                return null
            }
            val vw = attr("viewportWidth")?.toFloatOrNull() ?: 0f
            val vh = attr("viewportHeight")?.toFloatOrNull() ?: 0f
            assertTrue("${vectorFile.name} viewportWidth>0", vw > 0f)
            assertTrue("${vectorFile.name} viewportHeight>0", vh > 0f)
            assertTrue("${vectorFile.name} width>0", (attr("width")?.replace("dp", "")?.toFloatOrNull() ?: 0f) > 0f)
            assertTrue("${vectorFile.name} height>0", (attr("height")?.replace("dp", "")?.toFloatOrNull() ?: 0f) > 0f)

            val paths = root.getElementsByTagName("path")
            assertTrue("${vectorFile.name} has path", paths.length > 0)
            for (i in 0 until paths.length) {
                val el = paths.item(i) as org.w3c.dom.Element
                var pathData: String? = null
                var fillColor: String? = null
                var strokeColor: String? = null
                for (j in 0 until el.attributes.length) {
                    val item = el.attributes.item(j)
                    when {
                        item.nodeName.endsWith(":pathData") || item.nodeName == "pathData" -> pathData = item.nodeValue
                        item.nodeName.endsWith(":fillColor") || item.nodeName == "fillColor" -> fillColor = item.nodeValue
                        item.nodeName.endsWith(":strokeColor") || item.nodeName == "strokeColor" -> strokeColor = item.nodeValue
                    }
                }
                assertNotNull("${vectorFile.name} path #$i has pathData", pathData)
                val pd = pathData!!
                assertTrue("${vectorFile.name} path #$i too long (${pd.length})", pd.length in 1..30000)
                maxPathLen = maxOf(maxPathLen, pd.length)
                assertFalse("${vectorFile.name} contains placeholder", pd.contains("STRING_TOO_LARGE"))
                // باید با پارسر وکتور Compose قابل خواندن باشد؛ وگرنه هنگام نمایش کرش می‌کند
                val nodes = parser.parsePathString(pd).toNodes()
                assertTrue("${vectorFile.name} path #$i parsed nodes", nodes.isNotEmpty())
                listOf(fillColor, strokeColor).filterNotNull().forEach { color ->
                    assertTrue(
                        "${vectorFile.name} invalid color $color",
                        Regex("^#[0-9A-Fa-f]{6,8}$").matches(color.trim())
                    )
                }
                totalPaths++
            }
        }
        // 1.7.0: زیبال، زرین‌پال و آپ حذف شدند (۳۵ لوگو؛ ۳ تا PNG واقعی و بقیه وکتور)
        assertEquals(35, BankLogos.all.size)
        assertTrue("expected many vector paths", totalPaths >= 32)
        assertTrue("max pathData length was $maxPathLen", maxPathLen < 30000)
        // لوگوی واقعی ویپاد باید PNG باشد (جایگزین وکتور موقت 1.6.0)
        assertTrue(File(nodpi, "ic_bank_wepod.png").isFile)
        assertFalse(File(drawable, "ic_bank_wepod.xml").isFile)
        // لوگوی واقعی ازکی‌وام و ترب‌پی هم PNG هستند (جایگزین وکتورهای موقت قبلی)
        assertTrue(File(nodpi, "ic_bank_azkivam.png").isFile)
        assertTrue(File(nodpi, "ic_bank_torobpay.png").isFile)
        assertFalse(File(drawable, "ic_bank_azkivam.xml").isFile)
        assertFalse(File(drawable, "ic_bank_torobpay.xml").isFile)
    }

    @Test
    fun noDrawableOrResourceXmlExceedsAaptStringLimit() {
        // همه‌ی XMLهای drawable (آیکون‌های Phosphor و لوگوها) باید امن باشند
        val builder = DocumentBuilderFactory.newInstance().newDocumentBuilder()
        val dirs = listOf(resDir("drawable"), resDir("drawable-nodpi"))
        var filesChecked = 0
        dirs.forEach { dir ->
            dir.listFiles { f -> f.isFile && f.name.endsWith(".xml") }?.forEach { file ->
                val doc = builder.parse(file)
                fun walk(node: org.w3c.dom.Node) {
                    val attrs = node.attributes
                    if (attrs != null) {
                        for (i in 0 until attrs.length) {
                            val v = attrs.item(i).nodeValue ?: ""
                            assertTrue(
                                "${file.name}: attribute too long (${v.length}) — would become STRING_TOO_LARGE",
                                v.length < 30000
                            )
                            assertFalse("${file.name}: placeholder", v.contains("STRING_TOO_LARGE"))
                        }
                    }
                    val children = node.childNodes
                    for (i in 0 until children.length) walk(children.item(i))
                }
                walk(doc)
                filesChecked++
            }
        }
        assertTrue("expected > 100 xml files, got $filesChecked", filesChecked > 100)
    }

    // ------------------------------------------------------------ ReportsLogic perf (1000 tx)

    private fun buildDataset(count: Int): List<TransactionEntity> {
        val categories = listOf(1L, 2L, 3L, 4L, null)
        return List(count) { i ->
            val month = (i % 12) + 1
            val day = (i % 28) + 1
            val year = if (i % 5 == 0) 1404 else 1405
            TransactionEntity(
                id = (i + 1).toLong(),
                type = if (i % 7 == 0) TxType.INCOME else TxType.EXPENSE,
                amount = 10_000L + (i * 731L) % 900_000L,
                note = if (i % 3 == 0) "خرید ناهار ${i}" else "تراکنش شماره ${i}",
                categoryId = categories[i % categories.size],
                dateJalali = "$year-" + month.toString().padStart(2, '0') + "-" + day.toString().padStart(2, '0'),
                createdAt = 1_700_000_000_000L + i * 60_000L,
                source = if (i % 2 == 0) "sms" else "manual",
                blockName = if (i % 2 == 0) "بانک ملت" else null
            )
        }
    }

    @Test
    fun reportsLogic_handles1000TransactionsUnder50Ms() {
        val transactions = buildDataset(1000)
        val categories = listOf(
            CategoryEntity(id = 1, name = "خوراک", icon = "fork_knife"),
            CategoryEntity(id = 2, name = "رفت‌وآمد", icon = "car"),
            CategoryEntity(id = 3, name = "قبض", icon = "receipt"),
            CategoryEntity(id = 4, name = "تفریح", icon = "game_controller")
        )

        fun runOnce(): Long {
            val t0 = System.nanoTime()
            val yearTx = ReportsLogic.rangeTransactions(transactions, yearly = true, year = 1405, month = 10)
            val monthTx = ReportsLogic.rangeTransactions(transactions, yearly = false, year = 1405, month = 10)
            val breakdown = ReportsLogic.expenseBreakdown(yearTx, categories)
            ReportsLogic.totalExpense(yearTx)
            val found = ReportsLogic.searchInRange(yearTx, "ناهار", categories)
            val foundByAmount = ReportsLogic.searchInRange(monthTx, "ناهار", categories)
            val elapsed = System.nanoTime() - t0
            // درستی نتایج
            assertEquals(800, yearTx.size)
            assertTrue(monthTx.isNotEmpty())
            assertTrue(breakdown.isNotEmpty())
            assertTrue(yearTx.any { it.type == TxType.EXPENSE })
            assertTrue(found.isNotEmpty())
            assertTrue(foundByAmount.isNotEmpty())
            return elapsed
        }

        runOnce() // warm-up
        val samples = (1..5).map { runOnce() / 1_000_000.0 }
        val avg = samples.average()
        val max = samples.max()
        assertTrue("yearly report on 1000 tx too slow: avg=${avg}ms max=${max}ms", avg < 50.0 && max < 100.0)
    }

    // ------------------------------------------------------------ Migration 7 → 8 + installment logo

    @Test
    fun migration7_8_addsLogoColumnSafely() {
        val sql = Migration7_8.plan(emptySet())
        assertEquals(1, sql.size)
        assertEquals(Migration7_8.ADD_INSTALLMENT_LOGO, sql[0])
        assertTrue(sql[0].contains("ALTER TABLE installments"))
        assertTrue(sql[0].contains("logo"))
        val upper = sql[0].uppercase()
        assertFalse(upper.contains("DROP"))
        assertFalse(upper.contains("DELETE"))
        assertTrue(Migration7_8.plan(setOf("id", "title", "logo")).isEmpty())
    }

    @Test
    fun installmentEntityHasSafeLogoDefault() {
        val inst = InstallmentEntity(title = "قسط وام", amount = 1_000_000)
        assertNull(inst.logo)
        assertEquals(InstallmentKind.INSTALLMENT, inst.kind)
        val withLogo = inst.copy(logo = "digipay")
        assertEquals("digipay", withLogo.logo)
    }

    @Test
    fun installmentLogoAutoDetectsFromTitle() {
        assertEquals("digipay", BankLogos.findInText("قسط دیجی‌پی")?.key)
        assertEquals("snappay", BankLogos.findInText("اقساط اسنپ‌پی")?.key)
        assertEquals("mellat", BankLogos.findInText("وام مسکن بانک ملت")?.key)
        assertNull(BankLogos.findInText("قسط ماهانه"))
        // انتخاب دستی بر تشخیص خودکار مقدم است
        assertEquals("tara", BankLogos.byKey("tara")?.key)
        assertEquals("tara", (BankLogos.byKey("tara") ?: BankLogos.findInText("دیجی‌پی"))?.key)
    }

    // ------------------------------------------------------------ Grouped numbers

    @Test
    fun amountFormatting_groupsThousandsAndKeepsDecimals() {
        assertEquals("1,000", AmountFormatting.group("1000"))
        assertEquals("286,000", AmountFormatting.group("286000"))
        assertEquals("1,250.05", AmountFormatting.group("1250.05"))
        assertEquals("1,234,567.89", AmountFormatting.group("1234567.89"))
        assertEquals("12,345,678,901", AmountFormatting.group("12345678901"))
        assertEquals("999", AmountFormatting.group("999"))
        assertEquals("0.5", AmountFormatting.group("0.5"))
        assertEquals("1,000.0005", AmountFormatting.group("1000.0005"))
        assertEquals("", AmountFormatting.group(""))
    }

    @Test
    fun amountFormatting_sanitizesNumericInput() {
        assertEquals("1250.05", AmountFormatting.sanitizeNumericInput("۱٬۲۵۰٫۰۵", allowDecimal = true))
        assertEquals("286000", AmountFormatting.sanitizeNumericInput("286,000", allowDecimal = false))
        assertEquals("12", AmountFormatting.sanitizeNumericInput("abc12x", allowDecimal = true))
        assertEquals("0.5", AmountFormatting.sanitizeNumericInput(".5", allowDecimal = true))
        // در حالت بدون اعشار، نقطه و ارقام اعشار حذف می‌شوند
        assertEquals("125005", AmountFormatting.sanitizeNumericInput("1,250.05", allowDecimal = false))
        // فقط یک نقطه مجاز است
        assertEquals("12.34", AmountFormatting.sanitizeNumericInput("12.3.4", allowDecimal = true))
    }

    @Test
    fun groupedOffsetMapping_mapsCursorCorrectly() {
        val mapping = GroupedOffsetMapping("1250.05", "1,250.05")
        assertEquals(0, mapping.originalToTransformed(0))
        assertEquals(2, mapping.originalToTransformed(1)) // بعد از کامای اول
        assertEquals(5, mapping.originalToTransformed(4)) // بعد از 1,250
        assertEquals(8, mapping.originalToTransformed(7))
        assertEquals(0, mapping.transformedToOriginal(0))
        assertEquals(1, mapping.transformedToOriginal(1))
        assertEquals(1, mapping.transformedToOriginal(2)) // روی/بعد از کاما
        assertEquals(2, mapping.transformedToOriginal(3))
        assertEquals(4, mapping.transformedToOriginal(5))
        assertEquals(7, mapping.transformedToOriginal(8))

        val plain = GroupedOffsetMapping("286000", "286,000")
        assertEquals(4, plain.originalToTransformed(3)) // بعد از «286» = بعد از کاما
        assertEquals(5, plain.originalToTransformed(4)) // 286,0
        assertEquals(6, plain.transformedToOriginal(7))
        assertEquals(3, plain.transformedToOriginal(3)) // قبل از کاما
        assertEquals(3, plain.transformedToOriginal(4)) // بعد از کاما
    }

    // ------------------------------------------------------------ Assets catalog cleanup (XAUUSD)

    @Test
    fun catalog_removedGoldOunceAndIgnoresLegacyData() {
        assertEquals(15, MarketCatalog.items.size)
        assertNull(MarketCatalog.find("XAUUSD"))
        assertFalse(MarketCatalog.isSupported("XAUUSD"))
        assertTrue(MarketCatalog.isSupported("Gold18"))
        assertTrue(MarketCatalog.items.none { it.nameFa.contains("انس") })
        assertEquals(6, MarketCatalog.inCategory(AssetCategory.GOLD_COIN).size)

        // نرخ لحظه‌ای XAUUSD نادیده گرفته می‌شود ولی کریپتو/ارز ساخته می‌شوند
        val quotes = listOf(
            RawQuote("USDT", "تتر", 30_000_000.0, null),
            RawQuote("XAUUSD", "انس طلا", 2500.0, null),
            RawQuote("BTC", "بیت‌کوین", 90_000.0, null)
        )
        val rates = MarketRateParser.buildRates(quotes, updatedAt = 1L).associateBy { it.code }
        assertNull(rates["XAUUSD"])
        assertEquals((90_000.0 * 3_000_000.0).toLong(), rates["BTC"]?.priceToman)

        // ردیف نرخ دستی قدیمی XAUUSD هم در merge کنار گذاشته می‌شود و نرخ دستی معتبر می‌ماند
        val existing = listOf(
            CachedRateEntity("XAUUSD", "انس طلا", 1.0, 50_000_000L, "انس", null, 5L, isManual = true),
            CachedRateEntity("Gold18", "طلای ۱۸ عیار", 1.0, 4_500_000L, "گرم", null, 5L, isManual = true)
        )
        val merged = MarketRateParser.mergeRates(existing, rates.values.toList()).associateBy { it.code }
        assertNull(merged["XAUUSD"])
        assertEquals(4_500_000L, merged["Gold18"]?.priceToman)
        assertTrue(merged["Gold18"]?.isManual == true)
    }

    @Test
    fun assetMath_handlesRemovedCodeWithoutCrash() {
        val stale = com.jibyar.app.data.AssetEntity(id = 1, code = "XAUUSD", quantity = 2.0, buyPriceToman = 1L)
        val rates = emptyMap<String, CachedRateEntity>()
        assertEquals(0L, com.jibyar.app.core.AssetMath.totalValue(listOf(stale), rates))
        assertNull(com.jibyar.app.core.AssetMath.valueToman(stale, rates))
        assertTrue(abs(com.jibyar.app.core.AssetMath.costToman(stale) ?: 0L) >= 0L)
    }
}
