package com.jibyar.app

import com.jibyar.app.core.JalaliDate
import com.jibyar.app.sms.CurrencyUnit
import com.jibyar.app.sms.SmsMatcher
import com.jibyar.app.sms.SmsParser
import com.jibyar.app.sms.SmsProcessor
import com.jibyar.app.sms.SmsRegexGenerator
import com.jibyar.app.sms.SmsScanResult
import com.jibyar.app.sms.TokenRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SmsParserTest {

    private val withdrawalSample =
        "بانک ملت\nبرداشت: 2,500,000 ریال\nمانده: 32,800,000 ریال\n1405/10/10 - 14:30"

    private val depositSample =
        "بانک ملت\nواریز: 12,500,000 ریال\nمانده: 45,300,000 ریال\n1405/10/10 - 09:15"

    @Test
    fun tokenize_findsNumbersDatesAndTimes() {
        val tokens = SmsRegexGenerator.tokenize(withdrawalSample)
        assertEquals(listOf("2,500,000", "32,800,000", "1405/10/10", "14:30"), tokens.map { it.text })
    }

    @Test
    fun guessRoles_withdrawal() {
        val tokens = SmsRegexGenerator.guessRoles(withdrawalSample, SmsRegexGenerator.tokenize(withdrawalSample))
        assertEquals(TokenRole.AMOUNT, tokens[0].role)
        assertEquals(TokenRole.BALANCE, tokens[1].role)
        assertEquals(TokenRole.DATE, tokens[2].role)
        assertEquals(TokenRole.TIME, tokens[3].role)
    }

    @Test
    fun guessRoles_deposit() {
        val tokens = SmsRegexGenerator.guessRoles(depositSample, SmsRegexGenerator.tokenize(depositSample))
        assertEquals(TokenRole.AMOUNT, tokens[0].role)
        assertEquals(TokenRole.BALANCE, tokens[1].role)
    }

    @Test
    fun generatedRegex_parsesVariantWithPersianDigits() {
        val tokens = SmsRegexGenerator.guessRoles(withdrawalSample, SmsRegexGenerator.tokenize(withdrawalSample))
        val pattern = SmsRegexGenerator.generateRegex(withdrawalSample, tokens)

        val incoming = "بانک ملت\nبرداشت: ۹۹۰,۰۰۰ ریال\nمانده: ۵,۱۰۰,۰۰۰ ریال\n1405/10/11 - 09:05"
        val parsed = SmsParser.parse(incoming, pattern)
        assertNotNull(parsed)
        assertEquals("۹۹۰,۰۰۰", parsed!!.amountRaw)
        assertEquals("۵,۱۰۰,۰۰۰", parsed.balanceRaw)
        assertEquals("1405/10/11", parsed.dateRaw)
        assertEquals("09:05", parsed.timeRaw)

        // ریال -> تومان (تقسیم بر ۱۰)
        assertEquals(99000L, SmsParser.toToman(parsed.amountRaw!!, CurrencyUnit.RIAL))
        assertEquals(510000L, SmsParser.toToman(parsed.balanceRaw!!, CurrencyUnit.RIAL))
        // تومان -> بدون تقسیم
        assertEquals(990000L, SmsParser.toToman(parsed.amountRaw!!, CurrencyUnit.TOMAN))
    }

    @Test
    fun generatedRegex_handlesMultipleSpacesAndNewlines() {
        val tokens = SmsRegexGenerator.guessRoles(depositSample, SmsRegexGenerator.tokenize(depositSample))
        val pattern = SmsRegexGenerator.generateRegex(depositSample, tokens)

        val incoming = "بانک ملت   \n  واریز:   500,000 ریال\nمانده: 1,300,000 ریال\n1405/11/02 - 08:00"
        val parsed = SmsParser.parse(incoming, pattern)
        assertNotNull(parsed)
        assertEquals(50000L, SmsParser.toToman(parsed!!.amountRaw!!, CurrencyUnit.RIAL))
        assertEquals(JalaliDate(1405, 11, 2), SmsParser.parseDate(parsed.dateRaw))
    }

    @Test
    fun generatedRegex_doesNotMatchOtherBankMessage() {
        val tokens = SmsRegexGenerator.guessRoles(withdrawalSample, SmsRegexGenerator.tokenize(withdrawalSample))
        val pattern = SmsRegexGenerator.generateRegex(withdrawalSample, tokens)
        assertNull(SmsParser.parse("سفارش شما ارسال شد. مبلغ ۱۰۰,۰۰۰ تومان", pattern))
    }

    @Test
    fun ignoreToken_cardLastFourDigits() {
        val sample = "کارت 1234: برداشت 250,000 ریال مانده 1,250,000 ریال"
        val tokens = SmsRegexGenerator.guessRoles(sample, SmsRegexGenerator.tokenize(sample))
        val roleByText = tokens.associate { it.text to it.role }
        assertEquals(TokenRole.IGNORE, roleByText["1234"])
        assertEquals(TokenRole.AMOUNT, roleByText["250,000"])
        assertEquals(TokenRole.BALANCE, roleByText["1,250,000"])

        val pattern = SmsRegexGenerator.generateRegex(sample, tokens)
        val incoming = "کارت 9876: برداشت 75,000 ریال مانده 900,000 ریال"
        val parsed = SmsParser.parse(incoming, pattern)
        assertNotNull(parsed)
        assertEquals("75,000", parsed!!.amountRaw)
        assertEquals("900,000", parsed.balanceRaw)
    }

    @Test
    fun guessRoles_withoutKeywords_fallsBackToOrder() {
        val sample = "برداشت 250,000\nمانده 1,250,000"
        // remove keyword hints by using numbers only
        val numericOnly = "250,000\n1,250,000 1405/10/10 10:30"
        val tokens = SmsRegexGenerator.guessRoles(numericOnly, SmsRegexGenerator.tokenize(numericOnly))
        assertEquals(TokenRole.AMOUNT, tokens.first { it.text == "250,000" }.role)
        assertEquals(TokenRole.BALANCE, tokens.first { it.text == "1,250,000" }.role)
        assertEquals(TokenRole.DATE, tokens.first { it.text == "1405/10/10" }.role)
        assertEquals(TokenRole.TIME, tokens.first { it.text == "10:30" }.role)
        assertNotNull(sample)
    }

    @Test
    fun toToman_handlesDecimalsAndSeparators() {
        assertEquals(250000L, SmsParser.toToman("2,500,000", CurrencyUnit.RIAL))
        assertEquals(250000L, SmsParser.toToman("250,000.00", CurrencyUnit.TOMAN))
        assertEquals(25000L, SmsParser.toToman("250,000.00", CurrencyUnit.RIAL))
        assertEquals(0L, SmsParser.toToman("", CurrencyUnit.RIAL))
    }

    @Test
    fun parseDate_formats() {
        assertEquals(JalaliDate(1405, 10, 10), SmsParser.parseDate("1405/10/10"))
        assertEquals(JalaliDate(1405, 10, 10), SmsParser.parseDate("۱۴۰۵-۱۰-۱۰"))
        assertEquals(JalaliDate(1405, 10, 10), SmsParser.parseDate("14051010"))
        assertNull(SmsParser.parseDate("1405/13/40"))
        assertNull(SmsParser.parseDate(null))
    }

    @Test
    fun regexValidity() {
        assertTrue(SmsParser.isRegexValid("\\d+"))
        assertFalse(SmsParser.isRegexValid("([a-z"))
        assertFalse(SmsParser.isRegexValid(""))
        assertNull(SmsParser.parse("abc", "([a-z"))
    }

    @Test
    fun senderMatching() {
        assertTrue(SmsMatcher.senderMatches("+989123456789", "09123456789"))
        assertTrue(SmsMatcher.senderMatches("989123456789", "۰۹۱۲۳۴۵۶۷۸۹"))
        assertTrue(SmsMatcher.senderMatches("99999", "99999"))
        assertTrue(SmsMatcher.senderMatches("1000099999", "99999"))
        assertFalse(SmsMatcher.senderMatches("12345", "99999"))
        assertFalse(SmsMatcher.senderMatches("", "99999"))
    }

    @Test
    fun alphanumericSender_bankMellat_bugFix() {
        // دقیقاً همان باگ نسخه‌ی 1.0.0: فرستنده‌ی حروفی «Bank Mellat» هرگز تطبیق نمی‌خورد
        assertTrue(SmsMatcher.senderMatches("Bank Mellat", "Bank Mellat"))
        assertTrue(SmsMatcher.senderMatches("Bank Mellat", "bankmellat"))
        assertTrue(SmsMatcher.senderMatches("bankmellat", "BANK MELLAT"))
        assertTrue(SmsMatcher.senderMatches("BANK-MELLAT", "Bank Mellat"))
        assertTrue(SmsMatcher.senderMatches("Bank_Mellat", "bank mellat"))
        assertTrue(SmsMatcher.senderMatches("BlueBank", "bluebank"))
        assertTrue(SmsMatcher.senderMatches("Melli", "Melli"))
        assertTrue(SmsMatcher.senderMatches("بانک ملت", "بانک‌ملت"))
        assertTrue(SmsMatcher.senderMatches("بانك ملت", "بانک ملت"))

        assertEquals("bankmellat", SmsMatcher.normalizeSender("Bank Mellat"))
        assertEquals("bankmellat", SmsMatcher.normalizeSender("BANK MELLAT"))
        assertEquals("bankmellat", SmsMatcher.normalizeSender("bank-mellat"))

        // غیرتطبیق‌ها
        assertFalse(SmsMatcher.senderMatches("Bank Mellat", "Bank Melli"))
        assertFalse(SmsMatcher.senderMatches("Bank Mellat", "BlueBank"))
        assertFalse(SmsMatcher.senderMatches("Bank Mellat", "99999"))
        assertFalse(SmsMatcher.senderMatches("99999", "Bank Mellat"))
        assertFalse(SmsMatcher.senderMatches("", "Bank Mellat"))
        assertFalse(SmsMatcher.senderMatches("AB", "ABC"))
    }

    @Test
    fun numericSender_withCountryCodeAndPersianDigits() {
        assertTrue(SmsMatcher.senderMatches("+9830001234", "30001234"))
        assertTrue(SmsMatcher.senderMatches("009830001234", "30001234"))
        assertTrue(SmsMatcher.senderMatches("9830001234", "30001234"))
        assertTrue(SmsMatcher.senderMatches("30001234", "30001234"))
        assertTrue(SmsMatcher.senderMatches("۰۹۱۲۳۴۵۶۷۸۹", "+989123456789"))
        assertTrue(SmsMatcher.senderMatches("30001234", "۹۸۳۰۰۰۱۲۳۴"))
        assertFalse(SmsMatcher.senderMatches("30001235", "30001234"))
        assertFalse(SmsMatcher.senderMatches("+9820001234", "30001234"))
    }

    @Test
    fun parser_normalizesNewlinesZwnjAndArabicLetters() {
        val sample = "بانک ملت\nواریز: 1,000,000 ریال\nمانده: 5,000,000 ریال"
        val tokens = SmsRegexGenerator.guessRoles(sample, SmsRegexGenerator.tokenize(sample))
        val pattern = SmsRegexGenerator.generateRegex(sample, tokens)

        // همان پیامک با \r\n، حروف عربی «ك/ي» و نیم‌فاصله
        val incoming = "بانك ملت\r\nواريز: ۲,۰۰۰,۰۰۰ ريال\r\nمانده: ۹,۰۰۰,۰۰۰ ريال"

        val parsed = SmsParser.parse(incoming, pattern)
        assertNotNull(parsed)
        assertEquals(200000L, SmsParser.toToman(parsed!!.amountRaw, CurrencyUnit.RIAL))
        assertEquals(900000L, SmsParser.toToman(parsed.balanceRaw!!, CurrencyUnit.RIAL))

        // نیم‌فاصله در هر دو طرف نادیده گرفته می‌شود
        assertEquals("بانکملت", SmsParser.normalizeText("بانک‌ملت"))
        assertEquals("بانک ملت", SmsParser.normalizeText("بانك ملت"))
    }

    @Test
    fun parseDate_acceptsArabicIndicAndPersianDigits() {
        assertEquals(JalaliDate(1405, 10, 10), SmsParser.parseDate("١٤٠٥/١٠/١٠"))
        assertEquals(JalaliDate(1405, 10, 10), SmsParser.parseDate("۱۴۰۵/۱۰/۱۰"))
    }

    @Test
    fun smsHash_isStablePerMessageAndSeparatesDifferentTimes() {
        val body = "بانک ملت\nبرداشت: 2,500,000 ریال\nمانده: 32,800,000 ریال\n1405/10/10 - 14:30"
        val t1 = 1_800_000_000_000L
        val h1 = SmsProcessor.smsHash("Bank Mellat", body, 250000L, true, t1)
        // همان پیامک، همان زمان → همان هش (اسکن دوباره تکراری نمی‌سازد)
        assertEquals(h1, SmsProcessor.smsHash("Bank Mellat", body, 250000L, true, t1 + 15_000L))
        // همان فرستنده با نوشتار متفاوت → همان هش
        assertEquals(h1, SmsProcessor.smsHash("BANK MELLAT", body, 250000L, true, t1))
        assertEquals(h1, SmsProcessor.smsHash("bankmellat", body.replace("\n", "\r\n"), 250000L, true, t1))
        // مبلغ یا نوع متفاوت → هش متفاوت
        assertTrue(h1 != SmsProcessor.smsHash("Bank Mellat", body, 250001L, true, t1))
        assertTrue(h1 != SmsProcessor.smsHash("Bank Mellat", body, 250000L, false, t1))
        // دو دقیقه‌ی متفاوت → هش متفاوت (دو تراکنش واقعی با مبلغ یکسان قاطی نمی‌شوند)
        assertTrue(h1 != SmsProcessor.smsHash("Bank Mellat", body, 250000L, true, t1 + 120_000L))
        // فرستنده‌ی حروفی دیگر خالی نمی‌شود
        assertTrue(SmsMatcher.normalizeSender("Bank Mellat").isNotEmpty())
    }

    @Test
    fun scanResult_reportsActionableDiagnostics() {
        val noSender = SmsScanResult(totalRead = 15, matchedSender = 0, matchedRegex = 0, addedNew = 0, skippedDuplicate = 0)
        assertTrue(noSender.summaryFa().contains("15"))
        assertTrue(noSender.summaryFa().contains("فرستنده"))

        val regexFail = SmsScanResult(totalRead = 15, matchedSender = 15, matchedRegex = 0, addedNew = 0, skippedDuplicate = 0)
        assertTrue(regexFail.summaryFa().contains("15"))
        assertTrue(regexFail.summaryFa().contains("regex"))

        val ok = SmsScanResult(totalRead = 20, matchedSender = 35, matchedRegex = 4, addedNew = 4, skippedDuplicate = 2)
        assertTrue(ok.summaryFa().contains("4 تراکنش جدید ثبت شد"))
        assertTrue(ok.summaryFa().contains("2 تکراری"))

        val empty = SmsScanResult()
        assertTrue(empty.summaryFa().contains("هیچ پیامکی"))
    }

    @Test
    fun seedSampleBlockParses() {
        val depositSample = "بانک ملت\nواریز: 12,500,000 ریال\nمانده: 45,300,000 ریال\n1405/10/10 - 09:15"
        val depTokens = SmsRegexGenerator.guessRoles(depositSample, SmsRegexGenerator.tokenize(depositSample))
        val depRegex = SmsRegexGenerator.generateRegex(depositSample, depTokens)
        val parsed = SmsParser.parse(
            "بانک ملت\nواریز: 3,000,000 ریال\nمانده: 48,300,000 ریال\n1405/10/12 - 11:00",
            depRegex
        )
        assertNotNull(parsed)
        assertEquals(300000L, SmsParser.toToman(parsed!!.amountRaw!!, CurrencyUnit.RIAL))
    }
}
