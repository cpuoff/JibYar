package com.jibyar.app.sms

import com.jibyar.app.core.BalanceLogic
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
    val balanceToman: Long?,
    val dateJalali: String
)

/**
 * نتیجه‌ی تشخیص یک پیامک (حتی وقتی تراکنشی ثبت نشده) برای آمار اسکن:
 * - senderMatched: دست‌کم یک بلوک با فرستنده‌ی این پیامک تطبیق داشت
 * - regexMatched: بعد از تطبیق فرستنده، الگوی regex هم خواند و مبلغ معتبر بود
 * - duplicate: همان پیامک قبلاً ثبت شده بود
 */
data class SmsProcessOutcome(
    val result: SmsProcessResult?,
    val senderMatched: Boolean,
    val regexMatched: Boolean,
    val duplicate: Boolean
)

/**
 * منطق مشترک بررسی پیامک ورودی (هم برای شنونده‌ی لحظه‌ای و هم برای اسکن صندوق ورودی):
 * تطبیق فرستنده -> اجرای الگوی برداشت/واریز -> تبدیل به تومان -> ذخیره در دیتابیس با جلوگیری از تکرار.
 */
object SmsProcessor {

    /**
     * هش یکتای هر پیامک بانکی.
     *
     * از normalizeSender استفاده می‌کند تا فرستنده‌ی حروفی مثل «Bank Mellat» هم درست هش شود
     * (قبلاً normalizeNumber برای فرستنده‌ی حروفی رشته‌ی خالی می‌داد و هش همه‌ی پیامک‌های
     * یک بانک یکی می‌شد).
     *
     * «دقیقه‌ی ارسال» (timestampMillis / 60000) هم داخل هش است تا دو تراکنش واقعی با مبلغ
     * یکسان در دو زمان متفاوت با هم تداخل نکنند، ولی اسکن دوباره‌ی همان پیامک صندوق
     * (با همان timestamp) هرگز تکراری نسازد.
     */
    fun smsHash(
        address: String,
        body: String,
        amount: Long,
        isWithdrawal: Boolean,
        timestampMillis: Long
    ): String {
        val normalizedBody = SmsParser.normalizeText(body)
            .replace(Regex("\\s+"), " ")
            .trim()
        val minuteBucket = Math.floorDiv(timestampMillis, 60_000L)
        val text = "${SmsMatcher.normalizeSender(address)}|$normalizedBody|$amount|$isWithdrawal|$minuteBucket"
        val digest = MessageDigest.getInstance("SHA-1").digest(text.toByteArray(Charsets.UTF_8))
        val sb = StringBuilder(digest.size * 2)
        for (b in digest) sb.append("%02x".format(b))
        return sb.toString()
    }

    /** پردازش با بلوک‌های فعال؛ برای شنونده‌ی لحظه‌ای. */
    suspend fun process(
        dao: JibYarDao,
        address: String,
        body: String,
        timestampMillis: Long
    ): SmsProcessResult? = processDetailed(dao, address, body, timestampMillis).result

    /**
     * پردازش کامل با گزارش وضعیت.
     * اگر onlyBlockId داده شود (برای «خواندن همه‌ی پیامک‌های قبلی» یک بلوک خاص)، فقط همان بلوک
     * بررسی می‌شود؛ حتی اگر غیرفعال باشد.
     */
    suspend fun processDetailed(
        dao: JibYarDao,
        address: String,
        body: String,
        timestampMillis: Long,
        onlyBlockId: Long? = null
    ): SmsProcessOutcome {
        val blocks = if (onlyBlockId == null) {
            dao.getEnabledBlocksOnce()
        } else {
            dao.getAllBlocksOnce().filter { it.id == onlyBlockId }
        }
        return processWithBlocks(dao, blocks, address, body, timestampMillis)
    }

    /** پردازش با فهرست بلوک‌های از پیش خوانده‌شده (برای اسکن سریع هزاران پیامک). */
    suspend fun processWithBlocks(
        dao: JibYarDao,
        blocks: List<SmsBlockEntity>,
        address: String,
        body: String,
        timestampMillis: Long
    ): SmsProcessOutcome {
        if (body.isBlank()) return SmsProcessOutcome(null, false, false, false)
        var senderMatched = false
        var regexMatched = false

        for (block in blocks) {
            if (block.senders.isEmpty()) continue
            if (block.senders.none { SmsMatcher.senderMatches(address, it) }) continue
            senderMatched = true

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
            regexMatched = true
            val balance = parsed.balanceRaw?.let { SmsParser.toToman(it, unit) }?.takeIf { it > 0L }

            // تاریخ شمسی: اول از خود پیامک، وگرنه از زمان واقعی پیامک
            val date = SmsParser.parseDate(parsed.dateRaw) ?: JalaliDate.fromMillis(timestampMillis)
            val hash = smsHash(address, body, amount, isWithdrawal, timestampMillis)
            if (dao.findBySmsHash(hash) != null) {
                return SmsProcessOutcome(null, true, true, true)
            }

            val tx = TransactionEntity(
                type = if (isWithdrawal) TxType.EXPENSE else TxType.INCOME,
                amount = amount,
                note = block.name,
                categoryId = null,
                dateJalali = date.iso(),
                // زمان واقعی پیامک (نه زمان اسکن) تا تراکنش‌های تاریخی دقیقاً روی زمان خودشان بنشینند
                createdAt = timestampMillis,
                needsCategorization = true,
                source = "sms",
                smsHash = hash,
                rawSms = body.take(600),
                blockName = block.name,
                balanceAfter = balance
            )
            val id = dao.insertTransaction(tx)
            // برگشت خودکار مانده‌ی دستی: اگر همین پیامک مانده‌ی معتبری جدیدتر از زمان ثبت
            // مانده‌ی دستی دارد، مانده‌ی دستی کنار می‌رود تا مانده‌ی پیامک ملاک باشد.
            val clearedBlock = updatedBlockAfterSms(block, balance, timestampMillis)
            if (clearedBlock !== block) {
                try {
                    dao.updateBlock(clearedBlock)
                } catch (e: Exception) {
                    // به‌روزرسانی بلوک نباید ثبت تراکنش را خراب کند؛ BalanceLogic.resolve هم همین قاعده را دارد
                }
            }
            return SmsProcessOutcome(
                result = SmsProcessResult(
                    txId = id,
                    block = block,
                    isWithdrawal = isWithdrawal,
                    amountToman = amount,
                    balanceToman = balance,
                    dateJalali = date.iso()
                ),
                senderMatched = true,
                regexMatched = true,
                duplicate = false
            )
        }
        return SmsProcessOutcome(null, senderMatched, regexMatched, false)
    }

    /**
     * بلوک بعد از رسیدن یک پیامک: اگر پیامک مانده‌ی معتبر جدیدتری از زمان ثبت مانده‌ی دستی
     * دارد، مانده‌ی دستی خودکار پاک می‌شود تا مانده به حالت پیامکی برگردد؛ وگرنه همان بلوک
     * بدون تغییر برمی‌گردد (همان شیء، تا فراخوان بتواند تشخیص دهد تغییری لازم نیست).
     */
    fun updatedBlockAfterSms(
        block: SmsBlockEntity,
        smsBalance: Long?,
        smsTimestampMillis: Long
    ): SmsBlockEntity {
        val manualAt = BalanceLogic.manualSetAt(block)
        if (!BalanceLogic.shouldAutoReturnToSms(block.manualBalance, manualAt, smsBalance, smsTimestampMillis)) {
            return block
        }
        return block.copy(
            manualBalance = null,
            manualBalanceUpdatedAt = null,
            manualBalanceSetAt = null
        )
    }
}
