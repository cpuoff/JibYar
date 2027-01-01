package com.jibyar.app.core

/** سمتی که باکس شناور (tooltip) نسبت به ستون نمودار در آن قرار گرفته است */
enum class TooltipSide { ABOVE, RIGHT, LEFT, BELOW }

/** مکان نهایی باکس شناور در مختصات پیکسلی داخل کادر نمودار */
data class TooltipPosition(val x: Float, val y: Float, val side: TooltipSide)

/** محتوای متنی باکس شناور نمودار (همه با ارقام انگلیسی) */
data class ChartTooltipInfo(
    val dateLabel: String,
    val expenseLine: String,
    val incomeLine: String,
    val countLine: String
)

/**
 * محاسبه‌ی خالص جای باکس شناور نمودار (نسخه‌ی 1.5.0):
 * 1. اول بالای ستون، وسط‌چین با ستون و محدود به لبه‌های کادر.
 * 2. اگر بالا جا نشد (ستون بلند/نزدیک سقف)، کنار ستون — اول سمت راست، اگر جا نبود سمت چپ.
 * 3. اگر هیچ‌کدام جا نشد، پایین‌تر/داخل کادر با برش‌نخوردن از لبه‌ها.
 * خروجی همیشه داخل مستطیل [0..containerWidth] × [0..containerHeight] با حاشیه‌ی margin است.
 */
object ChartTooltip {

    fun place(
        containerWidth: Float,
        containerHeight: Float,
        anchorCenterX: Float,
        anchorTopY: Float,
        tooltipWidth: Float,
        tooltipHeight: Float,
        margin: Float = 0f,
        gap: Float = 0f
    ): TooltipPosition {
        val w = containerWidth.coerceAtLeast(0f)
        val h = containerHeight.coerceAtLeast(0f)
        val m = margin.coerceAtLeast(0f).coerceAtMost(w / 2f).coerceAtMost(h / 2f)
        val tipW = tooltipWidth.coerceAtMost((w - 2f * m).coerceAtLeast(0f))
        val tipH = tooltipHeight.coerceAtMost((h - 2f * m).coerceAtLeast(0f))

        val maxX = (w - m - tipW).coerceAtLeast(m)
        val maxY = (h - m - tipH).coerceAtLeast(m)

        // 1) بالای ستون
        val aboveY = anchorTopY - gap - tipH
        if (aboveY >= m) {
            val x = (anchorCenterX - tipW / 2f).coerceIn(m, maxX)
            return TooltipPosition(x, aboveY.coerceAtMost(maxY), TooltipSide.ABOVE)
        }

        // 2) کنار ستون (راست، سپس چپ)
        val sideY = (anchorTopY).coerceIn(m, maxY)
        val rightX = anchorCenterX + gap
        if (rightX + tipW <= w - m) {
            return TooltipPosition(rightX, sideY, TooltipSide.RIGHT)
        }
        val leftX = anchorCenterX - gap - tipW
        if (leftX >= m) {
            return TooltipPosition(leftX, sideY, TooltipSide.LEFT)
        }

        // 3) هیچ‌جا جا نشد: داخل کادر، ترجیحاً زیر نقطه‌ی بالای ستون
        val fallbackX = (anchorCenterX - tipW / 2f).coerceIn(m, maxX)
        val fallbackY = (anchorTopY + gap).coerceIn(m, maxY)
        return TooltipPosition(fallbackX, fallbackY, TooltipSide.BELOW)
    }
}

/** ساخت متن‌های باکس شناور برای نمای روزانه و سالانه (ارقام انگلیسی، مبلغ با جداکننده و «تومان») */
object ChartTooltipModel {

    fun forDay(
        day: Int,
        monthName: String,
        year: Int,
        expense: Long,
        income: Long,
        count: Int
    ): ChartTooltipInfo = ChartTooltipInfo(
        dateLabel = "$day $monthName $year",
        expenseLine = "خرج: ${Persian.moneyT(expense)}",
        incomeLine = "واریز: ${Persian.moneyT(income)}",
        countLine = "تعداد: $count تراکنش"
    )

    fun forMonth(
        monthName: String,
        expense: Long,
        income: Long,
        count: Int
    ): ChartTooltipInfo = ChartTooltipInfo(
        dateLabel = monthName,
        expenseLine = "خرج: ${Persian.moneyT(expense)}",
        incomeLine = "واریز: ${Persian.moneyT(income)}",
        countLine = "تعداد: $count تراکنش"
    )
}
