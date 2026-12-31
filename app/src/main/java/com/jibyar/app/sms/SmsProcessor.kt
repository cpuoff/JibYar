package com.jibyar.app.sms

import com.jibyar.app.core.JalaliDate
import com.jibyar.app.data.JibYarDao
import com.jibyar.app.data.SmsBlockEntity
import com.jibyar.app.data.TransactionEntity
import com.jibyar.app.data.TxType
import java.security.MessageDigest

/** نتیجه‌ی پردازش یک پیامک بانکی شناخته‌شده */
data class SmsProcessResult(
    val txId: Long,
    val block: SmsBlockEntity,
    val isWithdrawal: Boolean,
    val amountToman: Long,
    val balanceToman: Long?
)

/**
 * منطق مشترک بررسی پیامک ورودی (هم برای شنونده‌ی لحظه‌ای و هم برای اسکن صندوق ورودی):
 * تطبیق فرستنده -> اجرای الگوی برداشت/واریز -> تبدیل به تومان -> ذخیره در دیتابیس با جلوگیری از تکرار.
 */
object SmsProcessor {

    fun smsHash(address: String, body: String, amount: Long, isWithdrawal: Boolean): String {
        val text = "${SmsMatcher.normalizeNumber(address)}|${body.trim()}|$amount|$isWithdrawal"
        val digest = MessageDigest.getInstance("SHA-1").digest(text.toByteArray(Charsets.UTF_8))
        val sb = StringBuilder(digest.size * 2)
        for (b in digest) sb.append("%02x".format(b))
        return sb.toString()
    }

    suspend fun process(
        dao: JibYarDao,
        address: String,
        body: String,
        timestampMillis: Long
    ): SmsProcessResult? {
        if (body.isBlank()) return null
        val blocks = dao.getEnabledBlocksOnce()
        for (block in blocks) {
            if (block.senders.isEmpty()) continue
            if (block.senders.none { SmsMatcher.senderMatches(address, it) }) continue

            val withdrawal = if (block.withdrawalRegex.isNotBlank()) {
                SmsParser.parse(body, block.withdrawalRegex)
            } else null
            val deposit = if (block.depositRegex.isNotBlank()) {
                SmsParser.parse(body, block.depositRegex)
            } else null

            val parsed: ParsedSms
            val isWithdrawal: Boolean
            if (withdrawal != null && deposit != null) {
                val preferWithdraw = body.contains("برداشت") || body.contains("کسر") ||
                    body.contains("پرداخت") || body.contains("خرید")
                if (preferWithdraw) {
                    parsed = withdrawal
                    isWithdrawal = true
                } else {
                    parsed = deposit
                    isWithdrawal = false
                }
            } else if (withdrawal != null) {
                parsed = withdrawal
                isWithdrawal = true
            } else if (deposit != null) {
                parsed = deposit
                isWithdrawal = false
            } else {
                continue
            }

            val unit = CurrencyUnit.fromName(block.unit)
            val amount = SmsParser.toToman(parsed.amountRaw, unit)
            if (amount <= 0L) continue
            val balance = parsed.balanceRaw?.let { SmsParser.toToman(it, unit) }?.takeIf { it > 0L }

            val date = SmsParser.parseDate(parsed.dateRaw) ?: JalaliDate.fromMillis(timestampMillis)
            val hash = smsHash(address, body, amount, isWithdrawal)
            if (dao.findBySmsHash(hash) != null) {
                return null
            }

            val tx = TransactionEntity(
                type = if (isWithdrawal) TxType.EXPENSE else TxType.INCOME,
                amount = amount,
                note = block.name,
                categoryId = null,
                dateJalali = date.iso(),
                createdAt = System.currentTimeMillis(),
                needsCategorization = true,
                source = "sms",
                smsHash = hash,
                rawSms = body.take(600),
                blockName = block.name,
                balanceAfter = balance
            )
            val id = dao.insertTransaction(tx)
            return SmsProcessResult(
                txId = id,
                block = block,
                isWithdrawal = isWithdrawal,
                amountToman = amount,
                balanceToman = balance
            )
        }
        return null
    }
}
