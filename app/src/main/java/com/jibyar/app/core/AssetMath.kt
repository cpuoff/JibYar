package com.jibyar.app.core

import com.jibyar.app.data.AssetEntity
import com.jibyar.app.data.CachedRateEntity
import kotlin.math.roundToLong

/** محاسبه‌های سبد دارایی (نسخه‌ی 1.6.0) — خالص و قابل تست */
object AssetMath {

    /** آیا نرخ این آیتم معتبر و قابل استفاده است؟ */
    fun hasUsableRate(rate: CachedRateEntity?): Boolean = rate != null && rate.priceToman > 0L

    /**
     * قیمت هر واحد به تومان یا null اگر نرخی موجود نباشد.
     *
     * کلید نرخ‌ها ممکن است با حروف بزرگ یا کوچک ذخیره شده باشد (مثلاً «Gold18» در برابر
     * «GOLD18»)؛ نسخه‌ی 1.7.0 این تفاوت را نادیده می‌گیرد تا دارایی‌هایی مثل طلای ۱۸ عیار
     * همیشه ارزش‌شان حساب شود.
     */
    fun unitPrice(asset: AssetEntity, rates: Map<String, CachedRateEntity>): Long? {
        val rate = rates[asset.code]
            ?: rates[asset.code.uppercase()]
            ?: rates[asset.code.lowercase()]
            ?: rates.entries.firstOrNull { it.key.equals(asset.code, ignoreCase = true) }?.value
        return rate?.takeIf { it.priceToman > 0L }?.priceToman
    }

    /** ارزش فعلی دارایی به تومان یا null اگر نرخی موجود نباشد. */
    fun valueToman(asset: AssetEntity, rates: Map<String, CachedRateEntity>): Long? {
        val price = unitPrice(asset, rates) ?: return null
        if (asset.quantity <= 0.0) return 0L
        return (asset.quantity * price.toDouble()).roundToLong()
    }

    /** بهای تمام‌شده‌ی دارایی (مقدار × قیمت خرید) یا null اگر قیمت خرید ثبت نشده باشد. */
    fun costToman(asset: AssetEntity): Long? {
        val buy = asset.buyPriceToman ?: return null
        if (buy <= 0L || asset.quantity <= 0.0) return null
        return (asset.quantity * buy.toDouble()).roundToLong()
    }

    /** سود/زیان دارایی به تومان یا null اگر نرخ فعلی یا قیمت خرید موجود نباشد. */
    fun profitToman(asset: AssetEntity, rates: Map<String, CachedRateEntity>): Long? {
        val value = valueToman(asset, rates) ?: return null
        val cost = costToman(asset) ?: return null
        return value - cost
    }

    /** درصد سود/زیان نسبت به بهای تمام‌شده یا null. */
    fun profitPercent(asset: AssetEntity, rates: Map<String, CachedRateEntity>): Double? {
        val cost = costToman(asset) ?: return null
        val profit = profitToman(asset, rates) ?: return null
        if (cost <= 0L) return null
        return profit.toDouble() / cost.toDouble() * 100.0
    }

    /** جمع ارزش کل سبد دارایی‌هایی که نرخ دارند. */
    fun totalValue(assets: List<AssetEntity>, rates: Map<String, CachedRateEntity>): Long =
        assets.sumOf { valueToman(it, rates) ?: 0L }

    /** جمع بهای تمام‌شده‌ی دارایی‌هایی که هم نرخ دارند و هم قیمت خرید. */
    fun totalCost(assets: List<AssetEntity>, rates: Map<String, CachedRateEntity>): Long =
        assets.sumOf { asset ->
            if (valueToman(asset, rates) == null) 0L else (costToman(asset) ?: 0L)
        }

    /** جمع سود/زیان کل (فقط دارایی‌هایی که قیمت خرید دارند). */
    fun totalProfit(assets: List<AssetEntity>, rates: Map<String, CachedRateEntity>): Long =
        assets.sumOf { profitToman(it, rates) ?: 0L }

    /** آیا حداقل یک دارایی قیمت خرید ثبت‌شده دارد (برای نمایش سود/زیان کل)؟ */
    fun hasAnyCost(assets: List<AssetEntity>): Boolean =
        assets.any { it.buyPriceToman != null && it.buyPriceToman > 0L && it.quantity > 0.0 }

    /** آخرین زمان به‌روزرسانی نرخ‌های استفاده‌شده (بزرگ‌ترین updatedAt) یا null. */
    fun lastUpdatedAt(rates: Map<String, CachedRateEntity>): Long? =
        rates.values.filter { it.updatedAt > 0L }.maxOfOrNull { it.updatedAt }

    /** تبدیل ورودی متنی مقدار دارایی (ارقام فارسی/عربی، ممیز «٫» یا نقطه) به عدد مثبت */
    fun parseQuantity(text: String): Double? {
        val cleaned = Persian.toEn(text.trim())
            .replace("٬", "")
            .replace(",", "")
            .replace(" ", "")
        val value = cleaned.toDoubleOrNull() ?: return null
        return value.takeIf { it.isFinite() && it > 0.0 }
    }

    /** نمایش مقدار دارایی: حداکثر ۸ رقم اعشار، بدون صفرهای اضافه (مثلاً 0.05 یا 4.5) */
    fun formatQuantity(quantity: Double): String {
        if (!quantity.isFinite()) return "0"
        val rounded = kotlin.math.round(quantity * 100_000_000.0) / 100_000_000.0
        val raw = String.format(java.util.Locale.US, "%.8f", rounded).trimEnd('0').trimEnd('.')
        return if (raw.isEmpty() || raw == "-0") "0" else raw
    }

    /** نمایش درصد تغییر با علامت و یک رقم اعشار، مثلاً +1.2٪ یا -0.3٪ */
    fun formatChangePercent(percent: Double?): String {
        if (percent == null || !percent.isFinite()) return "—"
        val rounded = kotlin.math.round(percent * 10.0) / 10.0
        val sign = if (rounded > 0) "+" else ""
        val text = if (rounded == rounded.toLong().toDouble()) rounded.toLong().toString() else rounded.toString()
        return "$sign$text٪"
    }
}
