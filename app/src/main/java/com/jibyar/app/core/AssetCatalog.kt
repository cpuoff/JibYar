package com.jibyar.app.core

import androidx.compose.ui.graphics.Color

/** دسته‌ی دارایی‌ها در صفحه‌ی «دارایی‌ها» (نسخه‌ی 1.6.0) */
enum class AssetCategory(val label: String) {
    CURRENCY("ارز"),
    GOLD_COIN("طلا و سکه"),
    CRYPTO("کریپتو")
}

/** واحد خام نرخی که برای هر آیتم دریافت می‌شود */
enum class RawUnit { RIAL, USD }

/**
 * یک آیتم قابل معامله در سبد دارایی‌ها.
 * [code] کلید یکتای آیتم (همان کدی که در نرخ‌ها ذخیره می‌شود)، [unitFa] واحد مقدار کاربر
 * (گرم، سکه، دلار و ...) و [rawUnit] واحد نرخ خام دریافتی از بازار است.
 */
data class MarketItem(
    val code: String,
    val nameFa: String,
    val shortLabel: String,
    val category: AssetCategory,
    val rawUnit: RawUnit,
    val unitFa: String,
    val color: Color
)

/** کاتالوگ ۱۵ آیتم دارایی: ۷ ارز، طلای ۱۸ عیار و ۵ سکه، ۲ کریپتو (نسخه‌ی 1.6.1: «انس طلا» حذف شد) */
object MarketCatalog {

    val items: List<MarketItem> = listOf(
        // ---------- ارزها ----------
        MarketItem("USD", "دلار آمریکا", "USD", AssetCategory.CURRENCY, RawUnit.RIAL, "دلار", Color(0xFF6DC296)),
        MarketItem("USDT", "تتر", "USDT", AssetCategory.CURRENCY, RawUnit.RIAL, "تتر", Color(0xFF26A17B)),
        MarketItem("EUR", "یورو", "EUR", AssetCategory.CURRENCY, RawUnit.RIAL, "یورو", Color(0xFF8FA6F2)),
        MarketItem("GBP", "پوند انگلیس", "GBP", AssetCategory.CURRENCY, RawUnit.RIAL, "پوند", Color(0xFFC68FE0)),
        MarketItem("AED", "درهم امارات", "AED", AssetCategory.CURRENCY, RawUnit.RIAL, "درهم", Color(0xFFD9B26F)),
        MarketItem("TRY", "لیر ترکیه", "TRY", AssetCategory.CURRENCY, RawUnit.RIAL, "لیر", Color(0xFFE07A8E)),
        MarketItem("CNY", "یوان چین", "CNY", AssetCategory.CURRENCY, RawUnit.RIAL, "یوان", Color(0xFFE09A6F)),
        // ---------- طلا ----------
        MarketItem("Gold18", "طلای ۱۸ عیار", "18K", AssetCategory.GOLD_COIN, RawUnit.RIAL, "گرم", Color(0xFFD9B26F)),
        // ---------- سکه‌ها ----------
        MarketItem("IMCOIN", "سکه امامی", "امامی", AssetCategory.GOLD_COIN, RawUnit.RIAL, "سکه", Color(0xFFD9B26F)),
        MarketItem("BACOIN", "سکه بهار آزادی", "بهار", AssetCategory.GOLD_COIN, RawUnit.RIAL, "سکه", Color(0xFFE6D27A)),
        MarketItem("HACOIN", "نیم سکه", "نیم", AssetCategory.GOLD_COIN, RawUnit.RIAL, "سکه", Color(0xFFD9B26F)),
        MarketItem("QUCOIN", "ربع سکه", "ربع", AssetCategory.GOLD_COIN, RawUnit.RIAL, "سکه", Color(0xFFE6D27A)),
        MarketItem("GRCOIN", "سکه گرمی", "گرمی", AssetCategory.GOLD_COIN, RawUnit.RIAL, "سکه", Color(0xFFD9B26F)),
        // ---------- کریپتو ----------
        MarketItem("BTC", "بیت‌کوین", "BTC", AssetCategory.CRYPTO, RawUnit.USD, "بیت‌کوین", Color(0xFFE09A6F)),
        MarketItem("ETH", "اتریوم", "ETH", AssetCategory.CRYPTO, RawUnit.USD, "اتریوم", Color(0xFF8FA6F2))
    )

    private val byCode: Map<String, MarketItem> = items.associateBy { it.code.uppercase() }

    fun find(code: String?): MarketItem? = code?.let { byCode[it.uppercase()] }

    /** آیا این کد در کاتالوگ فعلی پشتیبانی می‌شود؟ (کدهای حذف‌شده مثل XAUUSD امن نادیده گرفته می‌شوند) */
    fun isSupported(code: String?): Boolean = find(code) != null

    fun nameOf(code: String): String = find(code)?.nameFa ?: code

    fun unitOf(code: String): String = find(code)?.unitFa ?: ""

    fun shortLabelOf(code: String): String = find(code)?.shortLabel ?: code.take(4)

    fun colorOf(code: String): Color = find(code)?.color ?: Color(0xFFB5B5C9)

    fun inCategory(category: AssetCategory?): List<MarketItem> =
        if (category == null) items else items.filter { it.category == category }
}
