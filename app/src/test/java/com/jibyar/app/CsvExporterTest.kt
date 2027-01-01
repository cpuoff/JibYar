package com.jibyar.app

import com.jibyar.app.core.CsvExporter
import com.jibyar.app.core.JalaliDate
import com.jibyar.app.data.CategoryEntity
import com.jibyar.app.data.TransactionEntity
import com.jibyar.app.data.TxType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CsvExporterTest {

    private fun tx(
        id: Long,
        amount: Long = 100_000L,
        note: String = "",
        type: String = TxType.EXPENSE,
        categoryId: Long? = null,
        dateJalali: String = "1405-10-10",
        balanceAfter: Long? = null,
        blockName: String? = null,
        deletedAt: Long? = null,
        title: String? = null,
        needsCategorization: Boolean = categoryId == null
    ) = TransactionEntity(
        id = id,
        type = type,
        amount = amount,
        note = note,
        title = title,
        categoryId = categoryId,
        dateJalali = dateJalali,
        createdAt = 1_700_000_000_000L,
        needsCategorization = needsCategorization,
        source = "sms",
        rawSms = "پیامک",
        blockName = blockName,
        balanceAfter = balanceAfter,
        deletedAt = deletedAt
    )

    private val categories = listOf(
        CategoryEntity(id = 1, name = "خوراک", icon = "fork_knife", sortOrder = 0),
        CategoryEntity(id = 2, name = "کافه", icon = "coffee", sortOrder = 1, parentId = 1),
        CategoryEntity(id = 3, name = "خرید", icon = "shopping_bag", sortOrder = 2)
    )

    @Test
    fun header_hasAllElevenPersianColumns() {
        val line = CsvExporter.headerLine()
        assertEquals(
            "تاریخ شمسی,ساعت,نوع,عنوان,مبلغ,مانده حساب,دسته,زیردسته,بلوک/سرشماره,یادداشت,وضعیت",
            line
        )
        assertEquals(11, CsvExporter.HEADER.size)
    }

    @Test
    fun escape_handlesCommasQuotesAndNewlinesPerRfc4180() {
        assertEquals("ساده", CsvExporter.escape("ساده"))
        assertEquals("\"a,b\"", CsvExporter.escape("a,b"))
        assertEquals("\"say \"\"hi\"\"\"", CsvExporter.escape("say \"hi\""))
        assertEquals("\"line1\nline2\"", CsvExporter.escape("line1\nline2"))
        assertEquals("\"line1\r\nline2\"", CsvExporter.escape("line1\r\nline2"))
        assertEquals("", CsvExporter.escape(""))
    }

    @Test
    fun export_startsWithUtf8Bom_usesCrlf_andEndsWithNewline() {
        val csv = CsvExporter.export(listOf(tx(1, categoryId = 3)), categories)
        assertTrue(csv.startsWith("\uFEFF"))
        assertEquals('\uFEFF', csv[0])
        assertTrue(csv.contains("\r\n"))
        assertTrue(csv.endsWith("\r\n"))
        // خط اول بعد از BOM باید سرستون‌ها باشد
        val firstLine = csv.removePrefix("\uFEFF").substringBefore("\r\n")
        assertEquals(CsvExporter.headerLine(), firstLine)
        // نباید خط جدید تنها با \n بدون \r باشد
        val withoutCrlf = csv.replace("\r\n", "")
        assertFalse(withoutCrlf.contains("\n"))
    }

    @Test
    fun export_writesPersianFieldsAndSubcategoryParentChild() {
        val t = tx(
            id = 1,
            amount = 250_000L,
            note = "لاته و چیزکیک، با دوستان",
            type = TxType.EXPENSE,
            categoryId = 2,
            balanceAfter = 3_280_000L,
            blockName = "بانک ملت",
            needsCategorization = false
        )
        val csv = CsvExporter.export(listOf(t), categories)
        val row = csv.removePrefix("\uFEFF").split("\r\n")[1]
        val fields = splitCsvRow(row)
        assertEquals(11, fields.size)
        assertEquals("1405-10-10", fields[0])
        assertEquals("برداشت", fields[2])
        assertEquals("", fields[3])
        assertEquals("250000", fields[4])
        assertEquals("3280000", fields[5])
        // زیردسته: ستون دسته نام والد، ستون زیردسته نام فرزند
        assertEquals("خوراک", fields[6])
        assertEquals("کافه", fields[7])
        assertEquals("بانک ملت", fields[8])
        assertEquals("لاته و چیزکیک، با دوستان", fields[9]) // حاوی ویرگول فارسی (،) نیازی به گیومه ندارد
        assertEquals("فعال", fields[10])
    }

    @Test
    fun export_customTitle_goesToTitleColumn_andKeepsNoteAndBankName() {
        val t = tx(
            id = 7,
            amount = 88_000L,
            note = "بانک ملت",
            title = "  کافه نسیبه  ",
            categoryId = 2,
            blockName = "بانک ملت",
            needsCategorization = false
        )
        val fields = splitCsvRow(CsvExporter.export(listOf(t), categories).removePrefix("\uFEFF").split("\r\n")[1])
        assertEquals("کافه نسیبه", fields[3])
        assertEquals("بانک ملت", fields[8])
        assertEquals("بانک ملت", fields[9])
    }

    @Test
    fun export_topLevelCategory_hasEmptySubcategory() {
        val csv = CsvExporter.export(listOf(tx(1, categoryId = 3, needsCategorization = false)), categories)
        val fields = splitCsvRow(csv.removePrefix("\uFEFF").split("\r\n")[1])
        assertEquals("خرید", fields[6])
        assertEquals("", fields[7])
    }

    @Test
    fun export_uncategorizedAndIncomeAndDeletedStatuses() {
        val list = listOf(
            tx(1, categoryId = null, type = TxType.EXPENSE),
            tx(2, categoryId = 3, type = TxType.INCOME, needsCategorization = false),
            tx(3, categoryId = 3, deletedAt = 555L, needsCategorization = false)
        )
        val activeCsv = CsvExporter.export(list, categories)
        val lines = activeCsv.removePrefix("\uFEFF").trimEnd().split("\r\n")
        // سرستون + 2 ردیف فعال (حذف‌شده کنار گذاشته می‌شود)
        assertEquals(3, lines.size)
        assertEquals("دسته‌بندی‌نشده", splitCsvRow(lines[1])[10])
        assertEquals("واریز", splitCsvRow(lines[2])[2])
        assertEquals("فعال", splitCsvRow(lines[2])[10])

        val withDeleted = CsvExporter.export(list, categories, includeDeleted = true)
        val allLines = withDeleted.removePrefix("\uFEFF").trimEnd().split("\r\n")
        assertEquals(4, allLines.size)
        assertEquals("حذف‌شده", splitCsvRow(allLines[3])[10])
    }

    @Test
    fun export_noteWithCommaAndQuote_isQuotedAndRoundTrips() {
        val note = "خرید \"ویژه\"، 2 عدد, تست"
        val csv = CsvExporter.export(listOf(tx(1, note = note, categoryId = 3, needsCategorization = false)), categories)
        val row = csv.removePrefix("\uFEFF").split("\r\n")[1]
        val fields = splitCsvRow(row)
        assertEquals(11, fields.size)
        assertEquals(note, fields[9])
    }

    @Test
    fun fileName_containsPeriodAndTodayIso() {
        val name = CsvExporter.fileName("mah-1405-10", JalaliDate(1405, 10, 10))
        assertEquals("jibyar-mah-1405-10-1405-10-10.csv", name)
    }

    /** تجزیه‌ی ساده‌ی یک ردیف CSV مطابق RFC-4180 برای بررسی رفت‌وبرگشت */
    private fun splitCsvRow(row: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < row.length) {
            val c = row[i]
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < row.length && row[i + 1] == '"') {
                        current.append('"')
                        i++
                    } else {
                        inQuotes = false
                    }
                } else current.append(c)
            } else {
                when (c) {
                    '"' -> inQuotes = true
                    ',' -> {
                        result.add(current.toString())
                        current.clear()
                    }
                    else -> current.append(c)
                }
            }
            i++
        }
        result.add(current.toString())
        return result
    }
}
