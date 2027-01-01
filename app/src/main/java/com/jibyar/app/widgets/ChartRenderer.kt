package com.jibyar.app.widgets

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF

/**
 * رسم نمودار میله‌ای سبز/صورتی خرج و واریز ماه جاری با Canvas اندروید برای ویجت نمودار.
 * خروجی یک Bitmap کوچک (420×170 پیکسل) است تا در RemoteViews داخل ImageView قرار بگیرد
 * و از حد تراکنش Binder رد نشود.
 */
object ChartRenderer {

    const val BITMAP_WIDTH = 420
    const val BITMAP_HEIGHT = 170

    fun render(data: ChartWidgetData, palette: WidgetTheme.Palette): Bitmap {
        val w = BITMAP_WIDTH
        val h = BITMAP_HEIGHT
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val padLeft = 6f
        val padRight = 6f
        val padTop = 8f
        val padBottom = 8f
        val chartBottom = h - padBottom
        val chartHeight = h - padTop - padBottom

        val maxValue = maxOf(
            1L,
            data.bars.maxOfOrNull { maxOf(it.income, it.expense) } ?: 1L
        ).toFloat()

        // خط زمینه
        val baseline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.hairline
            strokeWidth = 1.5f
            style = Paint.Style.STROKE
        }
        canvas.drawLine(padLeft, chartBottom, w - padRight, chartBottom, baseline)

        val incomePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.income
            style = Paint.Style.FILL
        }
        val expensePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.expense
            style = Paint.Style.FILL
        }

        val n = data.bars.size.coerceAtLeast(1)
        val slot = (w - padLeft - padRight) / n
        val barWidth = (slot * 0.30f).coerceAtLeast(1.5f)
        val gap = (slot * 0.08f).coerceAtLeast(0.5f)
        val radius = (barWidth * 0.45f).coerceAtMost(6f)

        for (i in data.bars.indices) {
            val bar = data.bars[i]
            val slotStart = padLeft + i * slot
            // در RTL روز اول ماه سمت راست است
            val slotRight = w - padRight - i * slot
            val startX = slotRight - slot
            val incomeHeight = (bar.income.toFloat() / maxValue) * chartHeight
            val expenseHeight = (bar.expense.toFloat() / maxValue) * chartHeight

            if (incomeHeight > 0f) {
                val left = startX + slot * 0.16f
                val rect = RectF(left, chartBottom - incomeHeight, left + barWidth, chartBottom)
                canvas.drawRoundRect(rect, radius, radius, incomePaint)
            }
            if (expenseHeight > 0f) {
                val left = startX + slot * 0.16f + barWidth + gap
                val rect = RectF(left, chartBottom - expenseHeight, left + barWidth, chartBottom)
                canvas.drawRoundRect(rect, radius, radius, expensePaint)
            }
            // استفاده از slotStart برای جلوگیری از هشدار متغیر بی‌استفاده
            if (slotStart < 0f) break
        }
        return bitmap
    }
}
