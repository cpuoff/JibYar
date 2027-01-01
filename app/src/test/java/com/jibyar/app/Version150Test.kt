package com.jibyar.app

import androidx.compose.ui.graphics.Color
import com.jibyar.app.core.ChartTooltip
import com.jibyar.app.core.ChartTooltipModel
import com.jibyar.app.core.ReminderBoard
import com.jibyar.app.core.ReminderType
import com.jibyar.app.core.TooltipSide
import com.jibyar.app.core.TransactionFilter
import com.jibyar.app.core.TransactionSearchFilter
import com.jibyar.app.data.CategoryEntity
import com.jibyar.app.data.CheckEntity
import com.jibyar.app.data.CheckStatus
import com.jibyar.app.data.DebtEntity
import com.jibyar.app.data.DebtStatus
import com.jibyar.app.data.FinancialNoteEntity
import com.jibyar.app.data.InstallmentEntity
import com.jibyar.app.data.InstallmentKind
import com.jibyar.app.data.Migration5_6
import com.jibyar.app.data.TransactionEntity
import com.jibyar.app.data.customTitle
import com.jibyar.app.ui.theme.DarkJibPalette
import com.jibyar.app.ui.theme.JibColors
import com.jibyar.app.ui.theme.JibThemeState
import com.jibyar.app.ui.theme.LightJibPalette
import com.jibyar.app.ui.theme.ThemeMode
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.pow

/**
 * تست‌های نسخه‌ی 1.5.0:
 * - بخش داینامیک «یادآوری» خانه (فقط انواع دارای مورد فعال)
 * - تفکیک قسط‌ها/قبض‌ها و مهاجرت 5 → 6 (title و kind)
 * - عنوان سفارشی تراکنش (اولویت نمایش، جستجو، CSV)
 * - محاسبه‌ی جای باکس شناور نمودار (بالا / کنار / محدود به لبه‌ها) و متن‌های آن
 * - کنتراست و پالت دارک مود و لایت مود
 */
class Version150Test {

    @After
    fun restoreTheme() {
        JibThemeState.mode = ThemeMode.DARK
    }

    // ------------------------------------------------------------ یادآوری

    private fun note(id: Long, done: Boolean = false) =
        FinancialNoteEntity(id = id, title = "نوت $id", isDone = done)

    private fun installment(id: Long, kind: String = InstallmentKind.INSTALLMENT, paid: Int = 0, total: Int = 4) =
        InstallmentEntity(id = id, title = "مورد $id", amount = 100_000, firstDue = "1405-10-10", totalCount = total, paidCount = paid, kind = kind)

    private fun debt(id: Long, credit: Boolean, status: String = DebtStatus.OPEN, settled: Boolean = false) =
        DebtEntity(id = id, title = "طرف $id", amount = 100_000, isCredit = credit, status = status, settled = settled)

    private fun check(id: Long, status: String = CheckStatus.PENDING) =
        CheckEntity(id = id, counterparty = "چک $id", amount = 50_000, status = status)

    @Test
    fun reminderBoard_whenNothingActive_returnsEmpty() {
        val entries = ReminderBoard.build(
            notes = listOf(note(1, done = true)),
            installments = listOf(installment(1, paid = 4, total = 4), installment(2, kind = InstallmentKind.BILL, paid = 1, total = 1)),
            debts = listOf(
                debt(1, true, DebtStatus.SETTLED, settled = true),
                debt(2, false, DebtStatus.SETTLED, settled = true)
            ),
            checks = listOf(check(1, CheckStatus.CLEARED), check(2, CheckStatus.BOUNCED))
        )
        assertTrue(entries.isEmpty())
    }

    @Test
    fun reminderBoard_onlyIncludesTypesWithActiveItems() {
        // فقط 2 طلب و 3 یادداشت فعال — بقیه نباید بیایند
        val entries = ReminderBoard.build(
            notes = listOf(note(1), note(2), note(3), note(4, done = true)),
            installments = emptyList(),
            debts = listOf(debt(1, true), debt(2, true, DebtStatus.PARTIAL), debt(3, false)),
            checks = emptyList()
        )
        assertEquals(listOf(ReminderType.NOTES, ReminderType.RECEIVABLE, ReminderType.PAYABLE), entries.map { it.type })
        assertEquals(3, entries.first { it.type == ReminderType.NOTES }.count)
        assertEquals(2, entries.first { it.type == ReminderType.RECEIVABLE }.count)
        assertEquals(1, entries.first { it.type == ReminderType.PAYABLE }.count)
    }

    @Test
    fun reminderBoard_sixGroups_areCountedSeparately() {
        val entries = ReminderBoard.build(
            notes = listOf(note(1)),
            installments = listOf(
                installment(1, InstallmentKind.INSTALLMENT, paid = 1, total = 12),
                installment(2, InstallmentKind.INSTALLMENT, paid = 12, total = 12),
                installment(3, InstallmentKind.BILL, paid = 0, total = 1),
                installment(4, InstallmentKind.BILL, paid = 1, total = 1)
            ),
            debts = listOf(debt(1, true), debt(2, false, DebtStatus.OPEN), debt(3, false, DebtStatus.SETTLED, settled = true)),
            checks = listOf(check(1, CheckStatus.PENDING), check(2, CheckStatus.PENDING), check(3, CheckStatus.CLEARED))
        )
        assertEquals(
            listOf(
                ReminderType.NOTES to 1,
                ReminderType.INSTALLMENTS to 1,
                ReminderType.BILLS to 1,
                ReminderType.RECEIVABLE to 1,
                ReminderType.PAYABLE to 1,
                ReminderType.CHECKS to 2
            ),
            entries.map { it.type to it.count }
        )
        // با ضربه روی هر مورد، مسیر صفحه‌ی همان بخش
        assertEquals("checks?tab=1", ReminderType.NOTES.route)
        assertEquals("installments", ReminderType.INSTALLMENTS.route)
        assertEquals("bills", ReminderType.BILLS.route)
        assertEquals("debts", ReminderType.RECEIVABLE.route)
        assertEquals("debts", ReminderType.PAYABLE.route)
        assertEquals("checks?tab=0", ReminderType.CHECKS.route)
    }

    @Test
    fun reminderBoard_legacyInstallmentWithUnknownKind_isTreatedAsInstallment() {
        val unknownKind = InstallmentEntity(id = 9, title = "قدیمی", amount = 1000, firstDue = "1405-10-10", totalCount = 3, paidCount = 1, kind = "???")
        val entries = ReminderBoard.build(emptyList(), listOf(unknownKind), emptyList(), emptyList())
        assertEquals(listOf(ReminderEntryForTest(ReminderType.INSTALLMENTS, 1)), entries.map { ReminderEntryForTest(it.type, it.count) })
    }

    private data class ReminderEntryForTest(val type: ReminderType, val count: Int)

    // ------------------------------------------------------------ مهاجرت 5 → 6 و قسط/قبض

    @Test
    fun migration5_6_plan_addsTitleAndKindWhenMissing() {
        val sql = Migration5_6.plan(
            transactionsColumns = setOf("id", "type", "amount", "note", "receiptPath"),
            installmentColumns = setOf("id", "title", "amount", "totalCount", "paidCount")
        )
        assertTrue(sql.contains(Migration5_6.ADD_TX_TITLE))
        assertTrue(sql.contains(Migration5_6.ADD_INSTALLMENT_KIND))
        assertTrue(Migration5_6.ADD_TX_TITLE.contains("ALTER TABLE transactions ADD COLUMN title"))
        assertTrue(Migration5_6.ADD_INSTALLMENT_KIND.contains("ALTER TABLE installments ADD COLUMN kind"))
        assertTrue(Migration5_6.ADD_INSTALLMENT_KIND.contains("DEFAULT 'installment'"))
    }

    @Test
    fun migration5_6_plan_whenColumnsExist_doesNothing() {
        val sql = Migration5_6.plan(
            transactionsColumns = setOf("id", "title"),
            installmentColumns = setOf("id", "kind")
        )
        assertTrue(sql.isEmpty())
    }

    @Test
    fun migration5_6_plan_isSafe_noDropOrDelete() {
        val joined = Migration5_6.plan(emptySet(), emptySet()).joinToString("\n").uppercase()
        assertFalse(joined.contains("DROP"))
        assertFalse(joined.contains("DELETE"))
        assertFalse(joined.contains("TRUNCATE"))
        val update = Migration5_6.kindUpdateSql(7, InstallmentKind.BILL).uppercase()
        assertTrue(update.startsWith("UPDATE INSTALLMENTS SET KIND = 'BILL' WHERE ID = 7"))
    }

    @Test
    fun classifyLegacy_instalmentKeywordsWin() {
        assertEquals(InstallmentKind.INSTALLMENT, Migration5_6.classifyLegacy("قسط وام مسکن", 12))
        assertEquals(InstallmentKind.INSTALLMENT, Migration5_6.classifyLegacy("قسط آبان", 1))
        assertEquals(InstallmentKind.INSTALLMENT, Migration5_6.classifyLegacy("وام خودرو", 24))
        assertEquals(InstallmentKind.INSTALLMENT, Migration5_6.classifyLegacy("چک بانک", 1))
    }

    @Test
    fun classifyLegacy_billKeywordsBecomeBill() {
        assertEquals(InstallmentKind.BILL, Migration5_6.classifyLegacy("قبض برق", 1))
        assertEquals(InstallmentKind.BILL, Migration5_6.classifyLegacy("اینترنت خانه", 1))
        assertEquals(InstallmentKind.BILL, Migration5_6.classifyLegacy("شارژ ایرانسل", 1))
        assertEquals(InstallmentKind.BILL, Migration5_6.classifyLegacy("اجاره خانه", 6))
    }

    @Test
    fun classifyLegacy_withoutKeywords_usesTotalCount() {
        assertEquals(InstallmentKind.BILL, Migration5_6.classifyLegacy("پرداخت مهر", 1))
        assertEquals(InstallmentKind.INSTALLMENT, Migration5_6.classifyLegacy("پرداخت مهر", 4))
        assertEquals(InstallmentKind.INSTALLMENT, Migration5_6.classifyLegacy("", 6))
    }

    @Test
    fun installmentKind_normalizedDefaultsToInstalment() {
        assertEquals(InstallmentKind.INSTALLMENT, InstallmentKind.normalized(null))
        assertEquals(InstallmentKind.INSTALLMENT, InstallmentKind.normalized(""))
        assertEquals(InstallmentKind.INSTALLMENT, InstallmentKind.normalized("installment"))
        assertEquals(InstallmentKind.BILL, InstallmentKind.normalized("bill"))
        assertEquals(InstallmentKind.INSTALLMENT, InstallmentEntity().kind)
    }

    // ------------------------------------------------------------ عنوان سفارشی

    @Test
    fun transactionTitle_defaultsNull_customTitleTrimmed() {
        assertNull(TransactionEntity().title)
        assertNull(TransactionEntity(title = "   ").customTitle)
        assertNull(TransactionEntity(title = null).customTitle)
        assertEquals("کافه نسیبه", TransactionEntity(title = "  کافه نسیبه  ").customTitle)
    }

    @Test
    fun searchFilter_findsTransactionByCustomTitle() {
        val tx = TransactionEntity(
            id = 1,
            type = "expense",
            amount = 88_000,
            note = "بانک ملت",
            blockName = "بانک ملت",
            dateJalali = "1405-10-10",
            categoryId = 1,
            needsCategorization = false,
            title = "کافه نسیبه"
        )
        val cats = listOf(CategoryEntity(id = 1, name = "کافه", icon = "coffee"))
        val found = TransactionSearchFilter.apply(listOf(tx), TransactionFilter(query = "نسیبه"), cats)
        assertEquals(1, found.size)
        assertEquals(0, TransactionSearchFilter.apply(listOf(tx), TransactionFilter(query = "چیزی دیگر"), cats).size)
    }

    // ------------------------------------------------------------ باکس شناور نمودار

    @Test
    fun tooltip_above_whenThereIsRoom() {
        val p = ChartTooltip.place(
            containerWidth = 400f, containerHeight = 300f,
            anchorCenterX = 200f, anchorTopY = 200f,
            tooltipWidth = 120f, tooltipHeight = 60f,
            margin = 4f, gap = 8f
        )
        assertEquals(TooltipSide.ABOVE, p.side)
        assertEquals(140f, p.x, 0.01f)          // وسط ستون
        assertEquals(132f, p.y, 0.01f)          // 200 - 8 - 60
    }

    @Test
    fun tooltip_above_clampsHorizontallyAtEdges() {
        val left = ChartTooltip.place(400f, 300f, anchorCenterX = 5f, anchorTopY = 200f, tooltipWidth = 120f, tooltipHeight = 60f, margin = 4f, gap = 8f)
        assertEquals(TooltipSide.ABOVE, left.side)
        assertEquals(4f, left.x, 0.01f)

        val right = ChartTooltip.place(400f, 300f, anchorCenterX = 395f, anchorTopY = 200f, tooltipWidth = 120f, tooltipHeight = 60f, margin = 4f, gap = 8f)
        assertEquals(TooltipSide.ABOVE, right.side)
        assertEquals(400f - 4f - 120f, right.x, 0.01f)
    }

    @Test
    fun tooltip_whenTallBarNearTop_goesToTheSideWithRoom() {
        // ستون نزدیک سقف: بالای ستون 10 پیکسل بیشتر فضا نیست
        val right = ChartTooltip.place(400f, 300f, anchorCenterX = 60f, anchorTopY = 10f, tooltipWidth = 120f, tooltipHeight = 60f, margin = 4f, gap = 8f)
        assertEquals(TooltipSide.RIGHT, right.side)
        assertEquals(68f, right.x, 0.01f)
        assertTrue(right.y >= 4f && right.y + 60f <= 296f)

        // ستون در سمت راست کادر → فقط سمت چپ جا هست
        val left = ChartTooltip.place(400f, 300f, anchorCenterX = 360f, anchorTopY = 10f, tooltipWidth = 120f, tooltipHeight = 60f, margin = 4f, gap = 8f)
        assertEquals(TooltipSide.LEFT, left.side)
        assertEquals(360f - 8f - 120f, left.x, 0.01f)
    }

    @Test
    fun tooltip_neverExitsContainer_evenWhenTight() {
        val p = ChartTooltip.place(160f, 100f, anchorCenterX = 80f, anchorTopY = 10f, tooltipWidth = 150f, tooltipHeight = 90f, margin = 4f, gap = 8f)
        assertTrue(p.x >= 4f)
        assertTrue(p.y >= 4f)
        assertTrue(p.x + 150f <= 160f - 4f + 0.01f)
        assertTrue(p.y + 90f <= 100f - 4f + 0.01f)
    }

    @Test
    fun tooltipModel_daily_hasEnglishDigitsAndRequiredLines() {
        val info = ChartTooltipModel.forDay(11, "مهر", 1405, 259_041_800L, 261_190_915L, 5)
        assertEquals("11 مهر 1405", info.dateLabel)
        assertEquals("خرج: 259,041,800 تومان", info.expenseLine)
        assertEquals("واریز: 261,190,915 تومان", info.incomeLine)
        assertEquals("تعداد: 5 تراکنش", info.countLine)
        // هیچ رقم فارسی در متن tooltip نباشد
        val all = listOf(info.dateLabel, info.expenseLine, info.incomeLine, info.countLine).joinToString(" ")
        assertFalse(all.any { it in '۰'..'۹' || it in '٠'..'٩' })
    }

    @Test
    fun tooltipModel_yearly_usesMonthName() {
        val info = ChartTooltipModel.forMonth("آذر", 3_245_500L, 0L, 2)
        assertEquals("آذر", info.dateLabel)
        assertEquals("خرج: 3,245,500 تومان", info.expenseLine)
        assertEquals("واریز: 0 تومان", info.incomeLine)
        assertEquals("تعداد: 2 تراکنش", info.countLine)
    }

    // ------------------------------------------------------------ تم دارک/لایت

    private fun luminance(c: Color): Double {
        fun channel(v: Float): Double {
            val d = v.toDouble()
            return if (d <= 0.03928) d / 12.92 else ((d + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(c.red) + 0.7152 * channel(c.green) + 0.0722 * channel(c.blue)
    }

    private fun contrast(a: Color, b: Color): Double {
        val la = luminance(a)
        val lb = luminance(b)
        return (max(la, lb) + 0.05) / (kotlin.math.min(la, lb) + 0.05)
    }

    private val brand = mapOf(
        "Accent" to JibColors.Accent,
        "AccentSoft" to JibColors.AccentSoft,
        "Income" to JibColors.Income,
        "Expense" to JibColors.Expense,
        "Warning" to JibColors.Warning,
        "Hero" to JibColors.Hero,
        "HeroTop" to JibColors.HeroTop,
        "HeroGlow" to JibColors.HeroGlow,
        "HeroBorder" to JibColors.HeroBorder
    )

    @Test
    fun darkPalette_isTheOriginalV140Palette() {
        assertEquals(Color(0xFF1B1720), DarkJibPalette.background)
        assertEquals(Color(0xFF2B232E), DarkJibPalette.surface)
        assertEquals(Color(0xFF362D3A), DarkJibPalette.surfaceHi)
        assertEquals(Color(0xFFF4EEF0), DarkJibPalette.textPrimary)
        assertEquals(Color(0xFFA99EA3), DarkJibPalette.textSecondary)
    }

    @Test
    fun lightPalette_invertsOnlyNeutrals() {
        val light = LightJibPalette
        // پس‌زمینه‌ی روشن و کارت سفید
        assertTrue(luminance(light.background) > 0.85)
        assertTrue(luminance(light.surface) > 0.95)
        // متن تیره روی پس‌زمینه‌ی روشن با کنتراست AA/AAA
        assertTrue(luminance(light.textPrimary) < 0.05)
        assertTrue(contrast(light.textPrimary, light.background) >= 7.0)
        assertTrue(contrast(light.textPrimary, light.surface) >= 7.0)
        assertTrue(contrast(light.textSecondary, light.surface) >= 4.5)
        assertTrue(contrast(light.textSecondary, light.background) >= 4.5)
        // دارک هم خوانا بماند
        assertTrue(contrast(DarkJibPalette.textPrimary, DarkJibPalette.background) >= 7.0)
        assertTrue(contrast(DarkJibPalette.textSecondary, DarkJibPalette.surface) >= 4.5)
        // در لایت مود متن‌ها تیره‌تر از دارک‌اند و پس‌زمینه روشن‌تر
        assertTrue(luminance(light.background) > luminance(DarkJibPalette.background))
        assertTrue(luminance(light.textPrimary) < luminance(DarkJibPalette.textPrimary))
    }

    @Test
    fun themeSwitch_changesNeutralsButNeverBrandColors() {
        JibThemeState.mode = ThemeMode.DARK
        val darkBg = JibColors.Background
        val darkText = JibColors.TextPrimary

        JibThemeState.mode = ThemeMode.LIGHT
        assertNotNull(JibColors.Background)
        assertEquals(LightJibPalette.background, JibColors.Background)
        assertEquals(LightJibPalette.textPrimary, JibColors.TextPrimary)
        assertEquals(LightJibPalette.surface, JibColors.Surface)
        assertTrue(JibColors.isLight)
        assertTrue(darkBg != JibColors.Background && darkText != JibColors.TextPrimary)

        // رنگ‌های برند/معنایی در هر دو حالت دقیقاً همان مقادیر قبلی‌اند
        assertEquals(Color(0xFF9E445A), JibColors.Accent)
        assertEquals(Color(0xFFD08CA1), JibColors.AccentSoft)
        assertEquals(Color(0xFF6DC296), JibColors.Income)
        assertEquals(Color(0xFFE07A8E), JibColors.Expense)
        assertEquals(Color(0xFFD9B26F), JibColors.Warning)
        assertEquals(Color(0xFF3A1522), JibColors.Hero)
        assertEquals(Color(0xFF5B2032), JibColors.HeroTop)
        assertEquals(10, JibColors.ChartPalette.size)
        assertEquals(brand, mapOf(
            "Accent" to JibColors.Accent, "AccentSoft" to JibColors.AccentSoft, "Income" to JibColors.Income,
            "Expense" to JibColors.Expense, "Warning" to JibColors.Warning, "Hero" to JibColors.Hero,
            "HeroTop" to JibColors.HeroTop, "HeroGlow" to JibColors.HeroGlow, "HeroBorder" to JibColors.HeroBorder
        ))

        // متن کارت اصلی در لایت مود هم روشن می‌ماند
        assertTrue(luminance(JibColors.HeroText) > 0.8)
        assertTrue(contrast(JibColors.HeroText, JibColors.Hero) >= 7.0)

        JibThemeState.mode = ThemeMode.DARK
        assertEquals(darkBg, JibColors.Background)
        assertEquals(darkText, JibColors.TextPrimary)
    }
}
