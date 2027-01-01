package com.jibyar.app.data

import android.content.Context
import com.jibyar.app.core.SmartCategoryMatcher
import com.jibyar.app.sms.CurrencyUnit
import com.jibyar.app.sms.SmsRegexGenerator

/** داده‌های اولیه‌ی برنامه: دسته‌های پیش‌فرض مطابق طرح + یک بلوک نمونه‌ی غیرفعال + قوانین پیش‌فرض دسته‌بندی */
object Seed {

    suspend fun ensureSeeded(context: Context) {
        val dao = AppDatabase.getInstance(context).dao()

        if (dao.countCategories() == 0) {
            val defaults = listOf(
                "شارژ" to "device_mobile",
                "اینترنت" to "wifi_high",
                "کافه" to "coffee",
                "خوراک" to "fork_knife",
                "رفت‌وآمد" to "taxi",
                "خرید" to "shopping_bag",
                "قبض" to "receipt",
                "سایر" to "sparkle"
            )
            dao.insertCategories(
                defaults.mapIndexed { index, (name, icon) ->
                    CategoryEntity(name = name, icon = icon, sortOrder = index)
                }
            )

            if (dao.getAllBlocksOnce().isEmpty()) {
                val depositSample = "بانک ملت\nواریز: 12,500,000 ریال\nمانده: 45,300,000 ریال\n1405/10/10 - 09:15"
                val withdrawalSample = "بانک ملت\nبرداشت: 2,500,000 ریال\nمانده: 32,800,000 ریال\n1405/10/10 - 14:30"
                val depositTokens = SmsRegexGenerator.guessRoles(depositSample, SmsRegexGenerator.tokenize(depositSample))
                val withdrawalTokens = SmsRegexGenerator.guessRoles(withdrawalSample, SmsRegexGenerator.tokenize(withdrawalSample))
                dao.insertBlock(
                    SmsBlockEntity(
                        name = "نمونه — بانک ملت (غیرفعال)",
                        enabled = false,
                        senders = listOf("99999"),
                        unit = CurrencyUnit.RIAL.name,
                        autoAskCategory = true,
                        depositSample = depositSample,
                        depositRegex = SmsRegexGenerator.generateRegex(depositSample, depositTokens),
                        withdrawalSample = withdrawalSample,
                        withdrawalRegex = SmsRegexGenerator.generateRegex(withdrawalSample, withdrawalTokens)
                    )
                )
            }
        }

        // قوانین پیش‌فرض حدس دسته‌بندی (فقط یک‌بار و فقط برای دسته‌هایی که واقعاً وجود دارند)
        if (dao.countCategoryRules() == 0) {
            val rules = SmartCategoryMatcher.buildSeedRules(dao.getAllCategoriesOnce())
            if (rules.isNotEmpty()) dao.insertCategoryRules(rules)
        }
    }
}
