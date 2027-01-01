package com.jibyar.app.core

import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.google.gson.JsonPrimitive
import com.jibyar.app.data.CachedRateEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.math.BigInteger
import java.net.CookieHandler
import java.net.CookieManager
import java.net.CookiePolicy
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.roundToLong

/** یک نرخ خام دریافتی از بازار (پیش از تبدیل به تومان) */
data class RawQuote(
    val code: String,
    val name: String?,
    val priceRaw: Double,
    val changePercent: Double?
)

/**
 * پارسر و تبدیل نرخ‌های عمومی بازار (نسخه‌ی 1.6.0).
 *
 * همه‌ی توابع خالص هستند تا در تست‌های JVM بررسی شوند؛ بخش شبکه در [MarketRateClient] است.
 */
object MarketRateParser {

    /** استخراج زمان سرور (میلی‌ثانیه) از پاسخ متنی epoch — ۱۳ رقمی میلی‌ثانیه یا ۱۰ رقمی ثانیه */
    fun parseEpochMs(text: String): Long? {
        val digits = Regex("\\d{10,}").find(text)?.value ?: return null
        val value = digits.toLongOrNull() ?: return null
        return when {
            digits.length >= 12 -> value            // میلی‌ثانیه
            digits.length == 10 -> value * 1000L    // ثانیه
            else -> value
        }
    }

    /**
     * مقدار هدر accept-info: عدد (زمان همگام‌شده × 4564567) با فرمت کامل (بدون نمایش علمی)
     * به‌همراه پسوند ثابت. محاسبه با BigInteger تا در اعداد بزرگ هرگز سرریز نشود.
     */
    fun acceptInfo(nowMs: Long, offsetMs: Long): String {
        val synced = BigInteger.valueOf(nowMs).add(BigInteger.valueOf(offsetMs))
        val value = synced.max(BigInteger.ZERO).multiply(BigInteger.valueOf(4564567L))
        return value.toString() + ".3094776426"
    }

    private fun parseNumber(raw: String?): Double? {
        if (raw == null) return null
        val cleaned = Persian.toEn(raw)
            .replace(",", "")
            .replace("٬", "")
            .replace("،", "")
            .trim()
        return cleaned.toDoubleOrNull()
    }

    private fun numberFrom(element: JsonElement?): Double? {
        if (element == null || element.isJsonNull) return null
        return when {
            element.isJsonPrimitive -> {
                val p = element.asJsonPrimitive
                when {
                    p.isNumber -> p.asDouble
                    p.isString -> parseNumber(p.asString)
                    else -> null
                }
            }
            element.isJsonObject -> {
                val obj = element.asJsonObject
                // بعضی پاسخ‌ها مقدار را داخل یک آبجکت تودرتو می‌دهند
                listOf("close", "price", "last", "lastPrice", "value").firstNotNullOfOrNull { key ->
                    numberFrom(obj.get(key))
                }
            }
            else -> null
        }
    }

    private fun stringFrom(obj: JsonObject, keys: List<String>): String? {
        for (key in keys) {
            val el = obj.get(key) ?: continue
            if (el.isJsonPrimitive && el.asJsonPrimitive.isString) {
                val s = el.asString.trim()
                if (s.isNotEmpty()) return s
            }
        }
        return null
    }

    private fun collectArrays(root: JsonElement, key: String, out: MutableList<JsonArray>) {
        when {
            root.isJsonObject -> {
                for ((k, v) in root.asJsonObject.entrySet()) {
                    if (k == key && v.isJsonArray) out.add(v.asJsonArray)
                    else if (v.isJsonObject || v.isJsonArray) collectArrays(v, key, out)
                }
            }
            root.isJsonArray -> root.asJsonArray.forEach { collectArrays(it, key, out) }
        }
    }

    /**
     * خواندن لیست‌های currencyLive و goldAndCoinLive از JSON.
     * فیلد کد با abbr (و در نبودش code/symbol/sym) و قیمت با close (و fallbackهای رایج) خوانده می‌شود.
     */
    fun parseQuotes(json: String): List<RawQuote> {
        val root: JsonElement = try {
            JsonParser.parseString(json)
        } catch (e: Exception) {
            return emptyList()
        }
        if (!root.isJsonObject) return emptyList()
        val arrays = mutableListOf<JsonArray>()
        collectArrays(root, "currencyLive", arrays)
        collectArrays(root, "goldAndCoinLive", arrays)
        if (arrays.isEmpty()) {
            // اگر ساختار عوض شد و فقط یک آرایه‌ی آیتم‌دار برگرداند
            collectArrays(root, "quotes", arrays)
        }
        val result = LinkedHashMap<String, RawQuote>()
        for (arr in arrays) {
            for (el in arr) {
                if (!el.isJsonObject) continue
                val obj = el.asJsonObject
                val code = stringFrom(obj, listOf("abbr", "code", "symbol", "sym", "latinName", "enName", "englishName"))
                    ?: continue
                val price = listOf("close", "price", "last", "lastPrice", "value", "priceValue", "currentPrice")
                    .firstNotNullOfOrNull { key -> numberFrom(obj.get(key)) }
                    ?: continue
                val change = listOf("chperc", "changePercent", "changePct", "change_percent", "percent", "change")
                    .firstNotNullOfOrNull { key -> numberFrom(obj.get(key)) }
                val name = stringFrom(obj, listOf("name", "nameFa", "namePersian", "title", "titleFa", "displayName"))
                result[code.uppercase()] = RawQuote(
                    code = code,
                    name = name,
                    priceRaw = price,
                    changePercent = change
                )
            }
        }
        return result.values.toList()
    }

    /**
     * تبدیل نرخ‌های خام به ردیف‌های کش‌شده‌ی تومانی برای کاتالوگ ۱۵ آیتمی:
     * - ارزها، طلا (Gold18) و سکه‌ها: ریال → تقسیم بر ۱۰
     * - کریپتو (BTC/ETH): دلار → ضرب در نرخ دلار/تتر به تومان
     */
    fun buildRates(quotes: List<RawQuote>, updatedAt: Long): List<CachedRateEntity> {
        val byCode = quotes.associateBy { it.code.uppercase() }
        val usdtToman = byCode["USDT"]?.priceRaw?.let { it / 10.0 }?.takeIf { it > 0.0 }
        val usdToman = byCode["USD"]?.priceRaw?.let { it / 10.0 }?.takeIf { it > 0.0 }
        val dollarRate = usdtToman ?: usdToman
        val rates = mutableListOf<CachedRateEntity>()
        for (item in MarketCatalog.items) {
            val quote = byCode[item.code.uppercase()] ?: continue
            if (quote.priceRaw <= 0.0) continue
            val toman = when (item.rawUnit) {
                RawUnit.RIAL -> (quote.priceRaw / 10.0).roundToLong()
                RawUnit.USD -> {
                    val d = dollarRate ?: continue
                    (quote.priceRaw * d).roundToLong()
                }
            }
            if (toman <= 0L) continue
            rates.add(
                CachedRateEntity(
                    code = item.code,
                    nameFa = item.nameFa,
                    priceRaw = quote.priceRaw,
                    priceToman = toman,
                    unit = item.unitFa,
                    changePercent = quote.changePercent,
                    updatedAt = updatedAt,
                    isManual = false
                )
            )
        }
        return rates
    }

    /**
     * ادغام نرخ‌های تازه با کش قبلی: ردیف‌های «نرخ دستی» کاربر دست‌نخورده می‌مانند
     * و بقیه با نرخ لحظه‌ای تازه جایگزین می‌شوند.
     *
     * از نسخه‌ی 1.7.0 روی صفحه‌ی دارایی‌ها نرخ دستی وجود ندارد؛ با [keepManual] = false
     * (که به‌روزرسانی لحظه‌ای از آن استفاده می‌کند) ردیف‌های دستی قدیمی هم با نرخ تازه
     * جایگزین می‌شوند، ولی در قطعی اینترنت همان کش قبلی بدون تغییر می‌ماند.
     */
    fun mergeRates(
        existing: List<CachedRateEntity>,
        fetched: List<CachedRateEntity>,
        keepManual: Boolean = true
    ): List<CachedRateEntity> {
        val supported = MarketCatalog.items.map { it.code.uppercase() }.toSet()
        val manualCodes = if (keepManual) {
            existing.filter { it.isManual }.map { it.code.uppercase() }.toSet()
        } else emptySet()
        // کدهای حذف‌شده از کاتالوگ (مثل XAUUSD قدیمی) نگه داشته نمی‌شوند؛ بدون حذف داده‌ی کاربر، فقط از نرخ‌ها کنار می‌روند
        val kept = existing.filter { keepManual && it.isManual && it.code.uppercase() in supported }
        val fresh = fetched.filter { it.code.uppercase() !in manualCodes && it.code.uppercase() in supported }
        return (kept + fresh).sortedBy { it.code }
    }
}

/**
 * کلاینت نرخ لحظه‌ای (نسخه‌ی 1.6.0) — بدون کتابخانه‌ی سنگین، فقط HttpURLConnection + کوکی‌منیجر.
 *
 * ترتیب کار:
 * 1) GET صفحه‌ی اصلی برای گرفتن کوکی سشن
 * 2) GET /gateway/epoch و محاسبه‌ی اختلاف ساعت سرور با گوشی (سینک مجدد هر ۱۰ دقیقه یا روی 401)
 * 3) GET /gateway/currencyGoldQuotes با هدر accept-info (زمان همگام‌شده × 4564567)
 *
 * هیچ اطلاعات شخصی، پیامک یا تراکنشی در این درخواست‌ها فرستاده نمی‌شود؛ فقط نرخ‌های عمومی بازار.
 */
class MarketRateClient(
    private val baseUrl: String = DEFAULT_BASE_URL,
    private val clock: () -> Long = { System.currentTimeMillis() }
) {
    private val cookieManager: CookieManager = CookieManager(null, CookiePolicy.ACCEPT_ALL).also {
        CookieHandler.setDefault(it)
    }

    @Volatile
    private var offsetMs: Long = 0L

    @Volatile
    private var lastSyncAt: Long = 0L

    private fun syncIntervalMs(): Long = 10 * 60 * 1000L

    private fun needsSync(now: Long): Boolean =
        lastSyncAt == 0L || now - lastSyncAt > syncIntervalMs()

    private fun request(path: String, headers: Map<String, String> = emptyMap()): Pair<Int, String> {
        val conn = (URL(baseUrl + path).openConnection() as HttpURLConnection).apply {
            connectTimeout = 12_000
            readTimeout = 15_000
            requestMethod = "GET"
            instanceFollowRedirects = true
            headers.forEach { (k, v) -> setRequestProperty(k, v) }
        }
        return try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
            code to body
        } finally {
            conn.disconnect()
        }
    }

    private fun ensureSessionCookie() {
        // بازدید صفحه‌ی اصلی، کوکی سشن را در CookieManager می‌گذارد
        request("/")
    }

    private fun maybeEnsureSession() {
        val hasCookie = try {
            cookieManager.cookieStore.cookies.isNotEmpty()
        } catch (e: Exception) {
            false
        }
        if (!hasCookie) {
            try {
                ensureSessionCookie()
            } catch (e: Exception) {
                // بدون کوکی هم تلاش می‌کنیم؛ پاسخ 401 مسیر تازه‌سازی را طی می‌کند
            }
        }
    }

    private fun syncEpoch() {
        val (code, body) = request("/gateway/epoch", mapOf("Accept" to "application/json, text/plain, */*"))
        if (code !in 200..299) throw IllegalStateException("epoch http $code")
        val serverMs = MarketRateParser.parseEpochMs(body) ?: throw IllegalStateException("epoch parse")
        offsetMs = serverMs - clock()
        lastSyncAt = clock()
    }

    private fun fetchQuotesJson(): String {
        val headers = mapOf(
            "accept-info" to MarketRateParser.acceptInfo(clock(), offsetMs),
            "User-Agent" to USER_AGENT,
            "Accept" to "application/json, text/plain, */*",
            "Accept-Language" to "fa-IR,fa;q=0.9,en;q=0.8",
            "Referer" to "$baseUrl/market"
        )
        val (code, body) = request("/gateway/currencyGoldQuotes", headers)
        if (code == 401) throw UnauthorizedException()
        if (code !in 200..299) throw IllegalStateException("quotes http $code")
        return body
    }

    private class UnauthorizedException : Exception()

    /** دریافت و تبدیل نرخ‌ها (blocking؛ از dispatcher IO صدا زده می‌شود). */
    fun fetchBlocking(): List<CachedRateEntity> {
        val now = clock()
        maybeEnsureSession()
        if (needsSync(now)) {
            try {
                syncEpoch()
            } catch (e: Exception) {
                // اگر epoch در دسترس نبود، با زمان گوشی ادامه می‌دهیم
            }
        }
        val json = try {
            fetchQuotesJson()
        } catch (e: UnauthorizedException) {
            // سشن منقضی شده: یک بار دیگر کوکی و ساعت را تازه کن و دوباره تلاش کن
            ensureSessionCookie()
            syncEpoch()
            fetchQuotesJson()
        }
        val quotes = MarketRateParser.parseQuotes(json)
        if (quotes.isEmpty()) throw IllegalStateException("empty rates")
        return MarketRateParser.buildRates(quotes, clock())
    }

    suspend fun fetch(): List<CachedRateEntity> = withContext(Dispatchers.IO) {
        fetchBlocking()
    }

    companion object {
        const val DEFAULT_BASE_URL = "https://bv.emofid.com"
        private const val USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
    }
}
