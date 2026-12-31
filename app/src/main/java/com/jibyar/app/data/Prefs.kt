package com.jibyar.app.data

import android.content.Context
import java.security.MessageDigest

/** ذخیره‌ی تنظیمات سبک (قفل ۴ رقمی و کلیدهای آخرین یادآوری) در SharedPreferences */
class Prefs(context: Context) {

    private val sp = context.applicationContext
        .getSharedPreferences("jibyar_prefs", Context.MODE_PRIVATE)

    fun isPinEnabled(): Boolean = sp.getBoolean(KEY_PIN_ENABLED, false)

    fun setPin(pin: String) {
        sp.edit()
            .putString(KEY_PIN_HASH, sha256(pin))
            .putBoolean(KEY_PIN_ENABLED, true)
            .apply()
    }

    fun disablePin() {
        sp.edit()
            .remove(KEY_PIN_HASH)
            .putBoolean(KEY_PIN_ENABLED, false)
            .apply()
    }

    fun verifyPin(pin: String): Boolean {
        val hash = sp.getString(KEY_PIN_HASH, null) ?: return false
        return hash == sha256(pin)
    }

    fun wasReminded(key: String): Boolean = remindedKeys().contains(key)

    fun markReminded(key: String) {
        val set = remindedKeys().toMutableSet()
        set.add(key)
        val trimmed = if (set.size > 300) set.toList().takeLast(150).toSet() else set
        sp.edit().putStringSet(KEY_REMINDED, trimmed).apply()
    }

    private fun remindedKeys(): Set<String> = sp.getStringSet(KEY_REMINDED, emptySet())?.toSet() ?: emptySet()

    companion object {
        private const val KEY_PIN_ENABLED = "pin_enabled"
        private const val KEY_PIN_HASH = "pin_hash"
        private const val KEY_REMINDED = "reminded_keys"

        fun sha256(text: String): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8))
            val sb = StringBuilder(digest.size * 2)
            for (b in digest) sb.append("%02x".format(b))
            return sb.toString()
        }
    }
}
