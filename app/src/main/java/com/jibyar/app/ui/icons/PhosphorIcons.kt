package com.jibyar.app.ui.icons

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jibyar.app.R

/**
 * آیکون‌های Phosphor Duotone (نسخه‌ی 1.3.0).
 *
 * همه‌ی SVGهای دو-رنگ Phosphor (پوشه‌ی assets/duotone مخزن phosphor-icons/core، مجوز MIT) به VectorDrawable
 * با `fillAlpha="0.2"` برای لایه‌ی دوم و مسیر اصلی solid تبدیل شده‌اند؛ بنابراین با tint
 * کردن (مثل Icon متریال) ظاهر دو-رنگ حفظ می‌شود.
 *
 * کلیدها در ستون `CategoryEntity.icon` ذخیره می‌شوند. برای سازگاری با نسخه‌های قبلی
 * (v1.2.1 و قبل‌تر که ایموجی ذخیره می‌کردند) نقشه‌ی [legacyEmoji] ایموجی‌های قدیمی را
 * به همان آیکون Phosphor متناظر نگاشت می‌کند، بدون این‌که داده‌ی دیتابیس دست بخورد.
 */
object PhosphorIcons {

    /** ۴۰ آیکون دسته‌بندی برای انتخابگر دسته (گرید ۵ ستونی) */
    val categoryKeys: List<String> = listOf(
        "fork_knife", "coffee", "shopping_cart", "shopping_bag", "t_shirt",
        "car", "taxi", "gas_pump", "bus", "airplane",
        "house", "lightning", "drop", "fire", "wifi_high",
        "device_mobile", "globe", "first_aid", "pill", "barbell",
        "graduation_cap", "book_open", "briefcase", "laptop", "wallet",
        "credit_card", "bank", "coins", "gift", "music_notes",
        "film_strip", "game_controller", "paw_print", "wrench", "receipt",
        "arrows_left_right", "tag", "star", "heart", "sparkle"
    )

    /** اگر آیکونی ذخیره شده بود که نمی‌شناسیم */
    const val FALLBACK_KEY: String = "tag"

    private val drawables: Map<String, Int> = mapOf(
        "fork_knife" to R.drawable.ic_ph_fork_knife,
        "coffee" to R.drawable.ic_ph_coffee,
        "shopping_cart" to R.drawable.ic_ph_shopping_cart,
        "shopping_bag" to R.drawable.ic_ph_shopping_bag,
        "t_shirt" to R.drawable.ic_ph_t_shirt,
        "car" to R.drawable.ic_ph_car,
        "taxi" to R.drawable.ic_ph_taxi,
        "gas_pump" to R.drawable.ic_ph_gas_pump,
        "bus" to R.drawable.ic_ph_bus,
        "airplane" to R.drawable.ic_ph_airplane,
        "house" to R.drawable.ic_ph_house,
        "lightning" to R.drawable.ic_ph_lightning,
        "lightbulb" to R.drawable.ic_ph_lightbulb,
        "drop" to R.drawable.ic_ph_drop,
        "fire" to R.drawable.ic_ph_fire,
        "wifi_high" to R.drawable.ic_ph_wifi_high,
        "device_mobile" to R.drawable.ic_ph_device_mobile,
        "globe" to R.drawable.ic_ph_globe,
        "first_aid" to R.drawable.ic_ph_first_aid,
        "pill" to R.drawable.ic_ph_pill,
        "barbell" to R.drawable.ic_ph_barbell,
        "graduation_cap" to R.drawable.ic_ph_graduation_cap,
        "book_open" to R.drawable.ic_ph_book_open,
        "briefcase" to R.drawable.ic_ph_briefcase,
        "laptop" to R.drawable.ic_ph_laptop,
        "wallet" to R.drawable.ic_ph_wallet,
        "credit_card" to R.drawable.ic_ph_credit_card,
        "bank" to R.drawable.ic_ph_bank,
        "coins" to R.drawable.ic_ph_coins,
        "gift" to R.drawable.ic_ph_gift,
        "music_notes" to R.drawable.ic_ph_music_notes,
        "film_strip" to R.drawable.ic_ph_film_strip,
        "game_controller" to R.drawable.ic_ph_game_controller,
        "paw_print" to R.drawable.ic_ph_paw_print,
        "wrench" to R.drawable.ic_ph_wrench,
        "receipt" to R.drawable.ic_ph_receipt,
        "arrows_left_right" to R.drawable.ic_ph_arrows_left_right,
        "tag" to R.drawable.ic_ph_tag,
        "star" to R.drawable.ic_ph_star,
        "heart" to R.drawable.ic_ph_heart,
        "sparkle" to R.drawable.ic_ph_sparkle,
        "envelope" to R.drawable.ic_ph_envelope,
        "envelope_simple" to R.drawable.ic_ph_envelope_simple,
        "envelope_open" to R.drawable.ic_ph_envelope_open,
        "calendar" to R.drawable.ic_ph_calendar,
        "target" to R.drawable.ic_ph_target,
        "handshake" to R.drawable.ic_ph_handshake,
        "chart_bar" to R.drawable.ic_ph_chart_bar,
        "floppy_disk" to R.drawable.ic_ph_floppy_disk,
        "lock" to R.drawable.ic_ph_lock,
        "lock_open" to R.drawable.ic_ph_lock_open,
        "question" to R.drawable.ic_ph_question,
        "trash" to R.drawable.ic_ph_trash,
        "plus" to R.drawable.ic_ph_plus,
        "check" to R.drawable.ic_ph_check,
        "caret_down" to R.drawable.ic_ph_caret_down,
        "arrow_right" to R.drawable.ic_ph_arrow_right,
        // آیکون‌های جدید نسخه‌ی 1.4.0
        "magnifying_glass" to R.drawable.ic_ph_magnifying_glass,
        "note" to R.drawable.ic_ph_note,
        "seal_check" to R.drawable.ic_ph_seal_check,
        "image" to R.drawable.ic_ph_image,
        "magic_wand" to R.drawable.ic_ph_magic_wand,
        "bell" to R.drawable.ic_ph_bell,
        "x" to R.drawable.ic_ph_x,
        // آیکون‌های جدید نسخه‌ی 1.6.0
        "sun" to R.drawable.ic_ph_sun,
        "moon" to R.drawable.ic_ph_moon
    )

    /** ایموجی‌های نسخه‌های قبلی → کلید آیکون Phosphor متناظر */
    private val legacyEmoji: Map<String, String> = mapOf(
        "✨" to "sparkle", "🌟" to "star", "⭐" to "star",
        "🍽️" to "fork_knife", "🍽" to "fork_knife", "🍔" to "fork_knife", "🥗" to "fork_knife",
        "☕" to "coffee", "🍵" to "coffee",
        "🛒" to "shopping_cart", "🛍️" to "shopping_bag", "🛍" to "shopping_bag",
        "👕" to "t_shirt", "🚗" to "car", "🚕" to "taxi", "⛽" to "gas_pump", "🚌" to "bus",
        "✈️" to "airplane", "✈" to "airplane", "🏠" to "house", "⚡" to "lightning",
        "💡" to "lightbulb", "💧" to "drop", "🔥" to "fire",
        "📶" to "wifi_high", "📱" to "device_mobile", "🌐" to "globe",
        "🩺" to "first_aid", "🩹" to "first_aid", "💊" to "pill",
        "🏋️" to "barbell", "🏋" to "barbell", "🎓" to "graduation_cap",
        "📚" to "book_open", "📖" to "book_open", "💼" to "briefcase", "💻" to "laptop",
        "👛" to "wallet", "💳" to "credit_card", "🏦" to "bank",
        "🪙" to "coins", "💰" to "coins", "🎁" to "gift",
        "🎵" to "music_notes", "🎶" to "music_notes", "🎬" to "film_strip",
        "🎮" to "game_controller", "🐾" to "paw_print", "🔧" to "wrench",
        "🧾" to "receipt", "🔄" to "arrows_left_right", "↔️" to "arrows_left_right",
        "🏷️" to "tag", "🏷" to "tag", "❤️" to "heart", "❤" to "heart",
        "✉️" to "envelope", "✉" to "envelope", "📧" to "envelope",
        "📩" to "envelope_simple", "📭" to "envelope_open",
        "📅" to "calendar", "📆" to "calendar", "🎯" to "target",
        "🤝" to "handshake", "📊" to "chart_bar", "📈" to "chart_bar", "💾" to "floppy_disk",
        "🔒" to "lock", "🔓" to "lock_open", "❓" to "question", "❔" to "question",
        "🗑" to "trash", "🗑️" to "trash", "➕" to "plus",
        "✓" to "check", "✔️" to "check"
    )

    private fun normalizeEmoji(raw: String): String =
        raw.trim().replace("\uFE0F", "").replace("\u200D", "")

    /** کلید آیکون را برمی‌گرداند: اگر کلید معتبر باشد خودش، اگر ایموجی قدیمی باشد معادلش، وگرنه FALLBACK. */
    fun keyOf(icon: String): String {
        val trimmed = icon.trim()
        if (drawables.containsKey(trimmed)) return trimmed
        val normalized = normalizeEmoji(icon)
        legacyEmoji[normalized]?.let { return it }
        legacyEmoji.entries.firstOrNull { normalizeEmoji(it.key) == normalized }?.let { return it.value }
        return FALLBACK_KEY
    }

    /** شناسه‌ی drawable برای هر کلید یا ایموجی قدیمی */
    fun resFor(icon: String): Int = drawables[keyOf(icon)] ?: R.drawable.ic_ph_tag

    /** آیا این رشته یک کلید معتبر Phosphor است؟ */
    fun isValidKey(key: String): Boolean = drawables.containsKey(key)
}

/** آیکون Phosphor دو-رنگ و tint-پذیر */
@Composable
fun PhosphorIcon(
    icon: String,
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
    tint: Color = Color.Unspecified
) {
    Icon(
        painter = painterResource(id = PhosphorIcons.resFor(icon)),
        contentDescription = null,
        tint = tint,
        modifier = modifier.size(size)
    )
}
