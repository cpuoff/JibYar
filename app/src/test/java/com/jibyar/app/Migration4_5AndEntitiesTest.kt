package com.jibyar.app

import com.jibyar.app.data.BudgetEntity
import com.jibyar.app.data.BudgetPeriod
import com.jibyar.app.data.CategoryEntity
import com.jibyar.app.data.CategoryRuleEntity
import com.jibyar.app.data.CheckEntity
import com.jibyar.app.data.CheckStatus
import com.jibyar.app.data.DebtDirection
import com.jibyar.app.data.DebtEntity
import com.jibyar.app.data.DebtStatus
import com.jibyar.app.data.FinancialNoteEntity
import com.jibyar.app.data.Migration4_5
import com.jibyar.app.data.TransactionEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * تست‌های نسخه‌ی 1.4.0 برای مهاجرت 4 → 5 و مقادیر پیش‌فرض موجودیت‌ها.
 * (SQL مهاجرت به‌صورت تابع خالص تست می‌شود تا بدون شبیه‌ساز اندروید هم قابل بررسی باشد.)
 */
class Migration4_5AndEntitiesTest {

    @Test
    fun plan_onV4Schema_addsAllNewColumnsAndTables() {
        val sql = Migration4_5.plan(
            txColumns = setOf("id", "type", "amount", "note", "categoryId", "dateJalali", "createdAt", "needsCategorization", "source", "smsHash", "rawSms", "blockName", "balanceAfter", "deletedAt"),
            categoryColumns = setOf("id", "name", "icon", "sortOrder"),
            debtColumns = setOf("id", "title", "amount", "direction", "note", "dateJalali", "settled", "createdAt")
        )
        val joined = sql.joinToString("\n")

        assertTrue(sql.any { it.contains("ALTER TABLE transactions ADD COLUMN receiptPath") })
        assertTrue(sql.any { it.contains("ALTER TABLE categories ADD COLUMN parentId") })
        assertTrue(sql.any { it.contains("ALTER TABLE debts ADD COLUMN paidAmount") })
        assertTrue(sql.any { it.contains("ALTER TABLE debts ADD COLUMN isCredit") })
        assertTrue(sql.any { it.contains("ALTER TABLE debts ADD COLUMN dueTimestamp") })
        assertTrue(sql.any { it.contains("ALTER TABLE debts ADD COLUMN status") })

        assertTrue(sql.contains(Migration4_5.CREATE_CHECKS))
        assertTrue(sql.contains(Migration4_5.CREATE_FINANCIAL_NOTES))
        assertTrue(sql.contains(Migration4_5.CREATE_BUDGET_PLANS))
        assertTrue(sql.contains(Migration4_5.CREATE_CATEGORY_RULES))
        assertTrue(sql.contains(Migration4_5.BACKFILL_DEBTS))
        assertTrue(sql.contains(Migration4_5.MIGRATE_LEGACY_BUDGETS))

        assertTrue(Migration4_5.CREATE_CHECKS.contains("CREATE TABLE IF NOT EXISTS checks"))
        assertTrue(Migration4_5.CREATE_FINANCIAL_NOTES.contains("CREATE TABLE IF NOT EXISTS financial_notes"))
        assertTrue(Migration4_5.CREATE_BUDGET_PLANS.contains("CREATE TABLE IF NOT EXISTS budget_plans"))
        assertTrue(Migration4_5.CREATE_CATEGORY_RULES.contains("CREATE TABLE IF NOT EXISTS category_rules"))
        assertTrue(joined.contains("categoryIdsCsv"))
        assertTrue(joined.contains("remindDaysBefore"))
        assertTrue(joined.contains("dueTimestamp"))
    }

    @Test
    fun plan_isSafe_noDropOrDeleteStatements() {
        val sql = Migration4_5.plan(emptySet(), emptySet(), emptySet()).joinToString("\n").uppercase()
        assertFalse(sql.contains("DROP TABLE"))
        assertFalse(sql.contains("DELETE FROM"))
        assertFalse(sql.contains("TRUNCATE"))
    }

    @Test
    fun plan_whenColumnsAlreadyExist_doesNotAlterAgain() {
        val sql = Migration4_5.plan(
            txColumns = setOf("id", "receiptPath"),
            categoryColumns = setOf("id", "parentId"),
            debtColumns = setOf("id", "paidAmount", "isCredit", "dueTimestamp", "status")
        )
        assertTrue(sql.none { it.startsWith("ALTER TABLE") })
        // جدول‌های جدید همچنان با IF NOT EXISTS ساخته می‌شوند
        assertTrue(sql.any { it.contains("CREATE TABLE IF NOT EXISTS budget_plans") })
    }

    @Test
    fun backfillDebts_setsIsCreditAndStatusFromLegacyColumns() {
        val sql = Migration4_5.BACKFILL_DEBTS
        assertTrue(sql.contains("direction = 'owedToMe'"))
        assertTrue(sql.contains("settled = 1"))
        assertTrue(sql.contains("'SETTLED'"))
        assertTrue(sql.contains("'OPEN'"))
    }

    @Test
    fun entityDefaults_v140() {
        val tx = TransactionEntity()
        assertNull(tx.receiptPath)
        assertNull(tx.deletedAt)

        val category = CategoryEntity()
        assertNull(category.parentId)

        val debt = DebtEntity()
        assertEquals(DebtStatus.OPEN, debt.status)
        assertEquals(0L, debt.paidAmount)
        assertTrue(debt.isCredit)
        assertNull(debt.dueTimestamp)
        assertEquals(DebtDirection.OWED_TO_ME, debt.direction)
        assertFalse(debt.settled)

        val check = CheckEntity()
        assertEquals(CheckStatus.PENDING, check.status)
        assertEquals(2, check.remindDaysBefore)
        assertTrue(check.isOutgoing)

        val note = FinancialNoteEntity()
        assertFalse(note.isDone)
        assertNull(note.amount)
        assertNull(note.dueTimestamp)

        val budget = BudgetEntity()
        assertEquals(80, budget.warnPercent)
        assertEquals(BudgetPeriod.MONTHLY, budget.period)
        assertTrue(budget.enabled)
        assertEquals("", budget.categoryIdsCsv)

        val rule = CategoryRuleEntity()
        assertTrue(rule.enabled)
        assertEquals("", rule.keyword)
    }
}
