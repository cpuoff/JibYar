package com.jibyar.app.core

import com.jibyar.app.R

enum class BankLogoKind(val label: String) {
    BANK("بانک"),
    NEO_BANK("نئوبانک"),
    PAYMENT("سرویس پرداخت و اعتبار")
}

/**
 * یک لوگوی بانک / نئوبانک / سرویس اعتباری و پرداختی (نسخه‌ی 1.6.0).
 * [aliases] نام‌های فارسی و انگلیسی و املاهای رایج برای تشخیص خودکار از متن.
 */
data class BankLogo(
    val key: String,
    val nameFa: String,
    val nameEn: String,
    val kind: BankLogoKind,
    val drawableRes: Int,
    val aliases: List<String>
)

/**
 * تشخیص خودکار لوگو از روی نام بلوک پیامک، شماره‌ی فرستنده یا عنوان تراکنش.
 *
 * تطبیق به ی/ك عربی، نیم‌فاصله، بزرگی/کوچکی حروف انگلیسی و علائم حساس نیست؛
 * هر نام باید به‌صورت یک کلمه/عبارت مستقل در متن آمده باشد تا مثلاً «ملی» داخل «ملیحه»
 * یا «آپ» داخل «آپدیت» لوگو را اشتباه تشخیص ندهد.
 */
object BankLogos {

    val all: List<BankLogo> = listOf(
        // ---------- بانک‌ها ----------
        BankLogo(
            "mellat", "بانک ملت", "Bank Mellat", BankLogoKind.BANK, R.drawable.ic_bank_mellat,
            listOf("بانک ملت", "ملت", "بانک ملت ایران", "mellat", "bank mellat", "mellat bank")
        ),
        BankLogo(
            "melli", "بانک ملی", "Bank Melli", BankLogoKind.BANK, R.drawable.ic_bank_melli,
            listOf("بانک ملی", "بانک ملی ایران", "ملی", "melli", "bank melli", "bank melli iran", "bmi")
        ),
        BankLogo(
            "saman", "بانک سامان", "Saman Bank", BankLogoKind.BANK, R.drawable.ic_bank_saman,
            listOf("بانک سامان", "سامان", "saman", "saman bank", "bank saman")
        ),
        BankLogo(
            "pasargad", "بانک پاسارگاد", "Bank Pasargad", BankLogoKind.BANK, R.drawable.ic_bank_pasargad,
            listOf("بانک پاسارگاد", "پاسارگاد", "pasargad", "bank pasargad", "pasargad bank", "bpi")
        ),
        BankLogo(
            "tejarat", "بانک تجارت", "Bank Tejarat", BankLogoKind.BANK, R.drawable.ic_bank_tejarat,
            listOf("بانک تجارت", "تجارت", "tejarat", "bank tejarat", "tejarat bank")
        ),
        BankLogo(
            "saderat", "بانک صادرات", "Bank Saderat", BankLogoKind.BANK, R.drawable.ic_bank_saderat,
            listOf("بانک صادرات", "بانک صادرات ایران", "صادرات", "saderat", "bank saderat", "saderat bank", "bsi")
        ),
        BankLogo(
            "sepah", "بانک سپه", "Bank Sepah", BankLogoKind.BANK, R.drawable.ic_bank_sepah,
            listOf("بانک سپه", "سپه", "sepah", "bank sepah", "sepah bank")
        ),
        BankLogo(
            "keshavarzi", "بانک کشاورزی", "Bank Keshavarzi", BankLogoKind.BANK, R.drawable.ic_bank_keshavarzi,
            listOf("بانک کشاورزی", "کشاورزی", "keshavarzi", "bank keshavarzi", "keshavarzi bank")
        ),
        BankLogo(
            "ayandeh", "بانک آینده", "Ayandeh Bank", BankLogoKind.BANK, R.drawable.ic_bank_ayandeh,
            listOf("بانک آینده", "آینده", "ayandeh", "ayandeh bank", "bank ayandeh")
        ),
        BankLogo(
            "shahr", "بانک شهر", "Shahr Bank", BankLogoKind.BANK, R.drawable.ic_bank_shahr,
            listOf("بانک شهر", "شهر", "shahr", "shahr bank", "bank shahr")
        ),
        BankLogo(
            "parsian", "بانک پارسیان", "Parsian Bank", BankLogoKind.BANK, R.drawable.ic_bank_parsian,
            listOf("بانک پارسیان", "پارسیان", "parsian", "parsian bank", "bank parsian")
        ),
        BankLogo(
            "enbank", "بانک اقتصاد نوین", "Eghtesad Novin Bank", BankLogoKind.BANK, R.drawable.ic_bank_enbank,
            listOf("بانک اقتصاد نوین", "اقتصاد نوین", "اقتصادنوین", "enbank", "en bank", "eghtesad novin", "eghtesadnovin")
        ),
        BankLogo(
            "resalat", "بانک قرض‌الحسنه رسالت", "Resalat Bank", BankLogoKind.BANK, R.drawable.ic_bank_resalat,
            listOf("بانک رسالت", "قرض الحسنه رسالت", "قرض‌الحسنه رسالت", "رسالت", "resalat", "resalat bank", "bank resalat")
        ),
        BankLogo(
            "refah", "بانک رفاه", "Refah Bank", BankLogoKind.BANK, R.drawable.ic_bank_refah,
            listOf("بانک رفاه", "بانک رفاه کارگران", "رفاه", "refah", "refah bank", "bank refah")
        ),
        BankLogo(
            "maskan", "بانک مسکن", "Bank Maskan", BankLogoKind.BANK, R.drawable.ic_bank_maskan,
            listOf("بانک مسکن", "مسکن", "maskan", "maskan bank", "bank maskan")
        ),
        BankLogo(
            "karafarin", "بانک کارآفرین", "Karafarin Bank", BankLogoKind.BANK, R.drawable.ic_bank_karafarin,
            listOf("بانک کارآفرین", "کارآفرین", "کارافرین", "karafarin", "karafarin bank", "bank karafarin")
        ),
        BankLogo(
            "sina", "بانک سینا", "Sina Bank", BankLogoKind.BANK, R.drawable.ic_bank_sina,
            listOf("بانک سینا", "سینا", "sina", "sina bank", "bank sina")
        ),
        BankLogo(
            "post", "پست بانک", "Post Bank", BankLogoKind.BANK, R.drawable.ic_bank_post,
            listOf("پست بانک", "بانک پست", "پست‌بانک", "postbank", "post bank", "bank post")
        ),
        BankLogo(
            "iranzamin", "بانک ایران‌زمین", "Iran Zamin Bank", BankLogoKind.BANK, R.drawable.ic_bank_iranzamin,
            listOf("بانک ایران زمین", "ایران زمین", "ایران‌زمین", "ایرانزمین", "iranzamin", "iran zamin", "bank iran zamin")
        ),
        BankLogo(
            "dey", "بانک دی", "Dey Bank", BankLogoKind.BANK, R.drawable.ic_bank_dey,
            listOf("بانک دی", "dey bank", "deybank", "bank dey", "dey")
        ),
        BankLogo(
            "sarmayeh", "بانک سرمایه", "Sarmayeh Bank", BankLogoKind.BANK, R.drawable.ic_bank_sarmayeh,
            listOf("بانک سرمایه", "سرمایه", "sarmayeh", "sarmayeh bank", "bank sarmayeh")
        ),
        BankLogo(
            "mehriran", "بانک قرض‌الحسنه مهر ایران", "Mehr Iran Bank", BankLogoKind.BANK, R.drawable.ic_bank_mehriran,
            listOf("مهر ایران", "قرض الحسنه مهر", "قرض‌الحسنه مهر", "مهرایران", "mehr iran", "mehriran", "bank mehr iran")
        ),
        BankLogo(
            "gardeshgari", "بانک گردشگری", "Tourism Bank", BankLogoKind.BANK, R.drawable.ic_bank_gardeshgari,
            listOf("بانک گردشگری", "گردشگری", "gardeshgari", "gardeshgari bank", "tourism bank", "bank gardeshgari")
        ),
        BankLogo(
            "khavarmianeh", "بانک خاورمیانه", "Middle East Bank", BankLogoKind.BANK, R.drawable.ic_bank_khavarmianeh,
            listOf("بانک خاورمیانه", "خاورمیانه", "خاور میانه", "khavar mianeh", "khavarmianeh", "middle east bank")
        ),
        BankLogo(
            "toseetaavon", "بانک توسعه تعاون", "Tosee Taavon Bank", BankLogoKind.BANK, R.drawable.ic_bank_toseetaavon,
            listOf("بانک توسعه تعاون", "توسعه تعاون", "توسعه‌ی تعاون", "tosee taavon", "toseetaavon", "tosee taavon bank")
        ),
        BankLogo(
            "toseesaderat", "بانک توسعه صادرات", "Export Development Bank", BankLogoKind.BANK, R.drawable.ic_bank_toseesaderat,
            listOf("بانک توسعه صادرات", "توسعه صادرات", "توسعه‌ی صادرات", "tosee saderat", "toseesaderat", "edbi")
        ),
        BankLogo(
            "sanatmadano", "بانک صنعت و معدن", "Bank Sanat o Madan", BankLogoKind.BANK, R.drawable.ic_bank_sanatmadano,
            listOf("بانک صنعت و معدن", "صنعت و معدن", "صنعتومعدن", "sanat o madan", "sanat madan", "sanatmadano", "bank sanat")
        ),
        // ---------- نئوبانک‌ها ----------
        BankLogo(
            "blu", "بلوبانک", "Blu Bank", BankLogoKind.NEO_BANK, R.drawable.ic_bank_blu,
            listOf("بلو", "بلوبانک", "بلو بانک", "blu", "blubank", "blu bank")
        ),
        BankLogo(
            "wepod", "ویپاد", "WePod", BankLogoKind.NEO_BANK, R.drawable.ic_bank_wepod,
            listOf("ویپاد", "وپاد", "wepod", "we pod", "wepod bank")
        ),
        BankLogo(
            "bankino", "بانکینو", "Bankino", BankLogoKind.NEO_BANK, R.drawable.ic_bank_bankino,
            listOf("بانکینو", "بانکینو ", "bankino", "bano", "bankino bank")
        ),
        // ---------- سرویس‌های اعتباری و پرداختی ----------
        BankLogo(
            "digipay", "دیجی‌پی", "DigiPay", BankLogoKind.PAYMENT, R.drawable.ic_bank_digipay,
            listOf("دیجی پی", "دیجی‌پی", "دیجیپی", "digipay", "digi pay")
        ),
        BankLogo(
            "snappay", "اسنپ‌پی", "SnappPay", BankLogoKind.PAYMENT, R.drawable.ic_bank_snappay,
            listOf("اسنپ پی", "اسنپ‌پی", "اسنپپی", "snappay", "snapp pay", "snapp-pay")
        ),
        BankLogo(
            "torobpay", "ترب‌پی", "TorobPay", BankLogoKind.PAYMENT, R.drawable.ic_bank_torobpay,
            listOf("ترب پی", "ترب‌پی", "تربپی", "torobpay", "torob pay", "torob-pay")
        ),
        BankLogo(
            "tara", "تارا", "Tara", BankLogoKind.PAYMENT, R.drawable.ic_bank_tara,
            listOf("تارا", "تارا ۳۶۰", "tara", "tara360", "tara 360")
        ),
        BankLogo(
            "azkivam", "ازکی‌وام", "Azkivam", BankLogoKind.PAYMENT, R.drawable.ic_bank_azkivam,
            listOf("ازکی وام", "ازکی‌وام", "ازکیوام", "azkivam", "azki vam")
        )
    )

    private val byKey: Map<String, BankLogo> = all.associateBy { it.key }

    fun byKey(key: String?): BankLogo? = key?.lowercase()?.let { byKey[it] }

    private val DIACRITICS = Regex("[\\u064B-\\u065F\\u0670]")
    private val WHITESPACE = Regex("\\s+")

    // الگوهای نرمال‌شده فقط یک‌بار هنگام بارگذاری کلاس ساخته می‌شوند؛ قبلاً هر بار
    // detect() روی هر ردیف گزارش، ۳۸ لوگو × همه‌ی نام‌ها را نرمال می‌کرد (علت اصلی کندی).
    private val normalizedAliases: List<Pair<String, BankLogo>> = all
        .flatMap { logo -> logo.aliases.map { alias -> normalize(alias) to logo } }
        .filter { it.first.isNotEmpty() }
        .sortedByDescending { it.first.length }

    /** تعداد الگوهای نرمال‌شده‌ی پیش‌ساخته (برای تست) */
    val normalizedAliasCount: Int get() = normalizedAliases.size

    // کش نتیحه‌ی تشخیص برای متن‌های تکراری (مثلاً نام بلوک در صدها ردیف)؛
    // LinkedHashMap با دسترسی آخر، مانند LRU ساده عمل می‌کند.
    private const val CACHE_LIMIT = 256
    private val cache = object : LinkedHashMap<String, BankLogo?>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, BankLogo?>?): Boolean =
            size > CACHE_LIMIT
    }

    /** پاک‌کردن کش تشخیص (برای تست) */
    fun clearCache() = synchronized(cache) { cache.clear() }

    /** اندازه‌ی فعلی کش تشخیص (برای تست) */
    fun cacheSize(): Int = synchronized(cache) { cache.size }

    /** متن را برای تطبیق نرمال می‌کند: ی/ك عربی، نیم‌فاصله، ارقام و علائم. */
    fun normalize(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            val mapped = when (ch) {
                'ي', 'ى', 'ئ' -> 'ی'
                'ك' -> 'ک'
                'ة', 'ۀ' -> 'ه'
                '\u200C', '\u200D', '\u200E', '\u200F', '\uFEFF' -> ' '
                'أ', 'إ', 'آ' -> 'ا'
                else -> ch
            }
            sb.append(mapped)
        }
        val en = Persian.toEn(sb.toString()).lowercase()
        // حذف اعراب
        val noDiacritics = en.replace(DIACRITICS, "")
        // علائم غیر کلمه → فاصله (حفظ حروف فارسی/عربی/انگلیسی/ارقام)
        val cleaned = StringBuilder(noDiacritics.length)
        for (c in noDiacritics) {
            cleaned.append(if (c.isLetterOrDigit()) c else ' ')
        }
        return cleaned.toString().replace(WHITESPACE, " ").trim()
    }

    private fun isWordBoundary(text: String, index: Int, endExclusive: Int): Boolean {
        val beforeOk = index == 0 || !text[index - 1].isLetterOrDigit()
        val afterOk = endExclusive >= text.length || !text[endExclusive].isLetterOrDigit()
        return beforeOk && afterOk
    }

    private fun findAlias(textNorm: String, aliasNorm: String): Int {
        if (aliasNorm.isEmpty()) return -1
        var from = 0
        while (true) {
            val idx = textNorm.indexOf(aliasNorm, from)
            if (idx < 0) return -1
            if (isWordBoundary(textNorm, idx, idx + aliasNorm.length)) return idx
            from = idx + 1
        }
    }

    /** بهترین تطبیق در یک متن: بلندترین نام منطبق (تا «توسعه صادرات» بر «صادرات» مقدم شود). */
    fun findInText(text: String?): BankLogo? {
        if (text.isNullOrBlank()) return null
        val norm = normalize(text)
        if (norm.isEmpty()) return null
        synchronized(cache) {
            if (cache.containsKey(norm)) return cache[norm]
        }
        var best: BankLogo? = null
        var bestLen = 0
        for ((aliasNorm, logo) in normalizedAliases) {
            // چون نزولی مرتب‌اند، به‌محض رسیدن به الگوی کوتاه‌تر از بهترینِ یافته‌شده می‌ایستیم
            if (aliasNorm.length <= bestLen) break
            if (findAlias(norm, aliasNorm) >= 0) {
                best = logo
                bestLen = aliasNorm.length
            }
        }
        synchronized(cache) { cache[norm] = best }
        return best
    }

    /** تشخیص از چند متن به ترتیب اولویت؛ اولین متنی که لوگو در آن پیدا شود برنده است. */
    fun detect(vararg texts: String?): BankLogo? {
        for (t in texts) {
            findInText(t)?.let { return it }
        }
        return null
    }

    /** لوگوی نهایی یک بلوک پیامک: انتخاب دستی مقدم است، سپس تشخیض خودکار از نام و فرستنده‌ها. */
    fun resolveForBlock(manualKey: String?, blockName: String?, senders: List<String>): BankLogo? {
        byKey(manualKey)?.let { return it }
        findInText(blockName)?.let { return it }
        for (sender in senders) {
            findInText(sender)?.let { return it }
        }
        return null
    }

    /**
     * فهرست لوگوهای دیالوگ انتخاب دستی (نسخه‌ی 1.7.0).
     *
     * اگر ردیف «تشخیص خودکار» همین حالا لوگوی [autoLogo] را نشان می‌دهد، همان لوگو از فهرست
     * پایین حذف می‌شود تا دوبار پشت سر هم دیده نشود. این فیلتر پویاست: با عوض شدن تشخیص
     * خودکار یا انتخاب دستی، دوباره از روی همان [autoLogo] حساب می‌شود و هیچ لوگویی دائماً
     * از کاتالوگ حذف نمی‌شود.
     */
    fun pickerList(autoLogo: BankLogo?): List<BankLogo> {
        val autoKey = autoLogo?.key ?: return all
        return all.filter { it.key != autoKey }
    }
}
