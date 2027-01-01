package com.jibyar.app.core

/**
 * تقویم شمسی (جلالی) خالص و بدون وابستگی خارجی.
 * الگوریتم تبدیل بر پایه‌ی الگوریتم استاندارد ۳۳ساله (jdf) است.
 */
data class JalaliDate(val year: Int, val month: Int, val day: Int) : Comparable<JalaliDate> {

    /** "1405-10-10" (ارقام انگلیسی، برای ذخیره در دیتابیس و مرتب‌سازی) */
    fun iso(): String {
        val y = year.toString().padStart(4, '0')
        val m = month.toString().padStart(2, '0')
        val d = day.toString().padStart(2, '0')
        return "$y-$m-$d"
    }

    /** "1405-10" */
    fun monthKey(): String = year.toString().padStart(4, '0') + "-" + month.toString().padStart(2, '0')

    fun jdn(): Int = JalaliCalendar.toJdn(this)

    fun plusDays(n: Int): JalaliDate = JalaliCalendar.fromJdn(jdn() + n)

    fun plusMonths(n: Int): JalaliDate = JalaliCalendar.addMonths(this, n)

    fun daysUntil(other: JalaliDate): Int = other.jdn() - jdn()

    /** "۱۰ دی ۱۴۰۵" */
    fun formatLong(): String = "${Persian.toFa(day.toString())} ${JalaliCalendar.monthName(month)} ${Persian.toFa(year.toString())}"

    /** "دی ۱۴۰۵" */
    fun formatMonthYear(): String = "${JalaliCalendar.monthName(month)} ${Persian.toFa(year.toString())}"

    /** "شنبه ۱۰ دی ۱۴۰۵" */
    fun formatWithWeekday(): String = "${JalaliCalendar.weekdayName(this)} ${formatLong()}"

    /** میلی‌ثانیه‌ی epoch برای این تاریخ در ساعت/دقیقه‌ی محلی (پیش‌فرض ۹ صبح) */
    fun toMillis(hour: Int = 9, minute: Int = 0): Long {
        val g = JalaliCalendar.toGregorian(this)
        val cal = java.util.Calendar.getInstance()
        cal.clear()
        cal.set(g[0], g[1] - 1, g[2], hour, minute, 0)
        return cal.timeInMillis
    }

    /** "۱۰ دی" */
    fun formatDayMonth(): String = "${Persian.toFa(day.toString())} ${JalaliCalendar.monthName(month)}"

    override fun compareTo(other: JalaliDate): Int {
        if (year != other.year) return year.compareTo(other.year)
        if (month != other.month) return month.compareTo(other.month)
        return day.compareTo(other.day)
    }

    companion object {
        fun fromIso(iso: String): JalaliDate? {
            val parts = Persian.toEn(iso.trim()).split("-", "/").map { it.trim() }
            if (parts.size != 3) return null
            val y = parts[0].toIntOrNull() ?: return null
            val m = parts[1].toIntOrNull() ?: return null
            val d = parts[2].toIntOrNull() ?: return null
            if (m !in 1..12) return null
            if (d !in 1..JalaliCalendar.monthLength(y, m)) return null
            return JalaliDate(y, m, d)
        }

        fun fromJdn(jdn: Int): JalaliDate = JalaliCalendar.fromJdn(jdn)

        fun fromGregorian(gy: Int, gm: Int, gd: Int): JalaliDate = JalaliCalendar.fromGregorian(gy, gm, gd)

        /** تاریخ امروز بر اساس ساعت گوشی */
        fun today(): JalaliDate {
            val cal = java.util.Calendar.getInstance()
            return fromGregorian(
                cal.get(java.util.Calendar.YEAR),
                cal.get(java.util.Calendar.MONTH) + 1,
                cal.get(java.util.Calendar.DAY_OF_MONTH)
            )
        }

        /** تبدیل میلی‌ثانیه‌ی epoch به تاریخ شمسی */
        fun fromMillis(millis: Long): JalaliDate {
            val cal = java.util.Calendar.getInstance()
            cal.timeInMillis = millis
            return fromGregorian(
                cal.get(java.util.Calendar.YEAR),
                cal.get(java.util.Calendar.MONTH) + 1,
                cal.get(java.util.Calendar.DAY_OF_MONTH)
            )
        }
    }
}

object JalaliCalendar {

    val monthNames = arrayOf(
        "فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور",
        "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند"
    )

    /** ایندکس ۰ = شنبه ... ۶ = جمعه */
    val weekdayNames = arrayOf("شنبه", "یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنجشنبه", "جمعه")

    private val breaks = intArrayOf(
        -61, 9, 38, 199, 426, 686, 756, 818, 1111, 1181, 1210,
        1635, 2060, 2097, 2192, 2262, 2324, 2394, 2456, 3178
    )

    private fun div(a: Int, b: Int): Int = a / b
    private fun mod(a: Int, b: Int): Int = a % b

    private fun modPositive(a: Int, b: Int): Int {
        val r = a % b
        return if (r < 0) r + b else r
    }

    fun monthName(month: Int): String = monthNames[(month - 1).coerceIn(0, 11)]

    /** نام روز هفته برای یک تاریخ شمسی */
    fun weekdayName(date: JalaliDate): String = weekdayNames[weekdayIndex(date)]

    /** ۰ = شنبه ... ۶ = جمعه */
    fun weekdayIndex(date: JalaliDate): Int {
        // JDN % 7: 5=شنبه, 6=یکشنبه, 0=دوشنبه, 1=سه‌شنبه, 2=چهارشنبه, 3=پنجشنبه, 4=جمعه
        return modPositive(date.jdn() + 2, 7)
    }

    private data class JalCal(val leap: Int, val gy: Int, val march: Int)

    private fun jalCal(jy: Int): JalCal {
        require(jy > breaks[0] && jy < breaks[breaks.size - 1]) { "سال شمسی نامعتبر: $jy" }
        val gy = jy + 621
        var leapJ = -14
        var jp = breaks[0]
        var jump = 0
        for (i in 1 until breaks.size) {
            val jm = breaks[i]
            jump = jm - jp
            if (jy < jm) break
            leapJ += div(jump, 33) * 8 + div(mod(jump, 33), 4)
            jp = jm
        }
        var n = jy - jp
        leapJ += div(n, 33) * 8 + div(mod(n, 33) + 3, 4)
        if (mod(jump, 33) == 4 && jump - n == 4) leapJ += 1
        val leapG = div(gy, 4) - div((div(gy, 100) + 1) * 3, 4) - 150
        val march = 20 + leapJ - leapG
        if (jump - n < 6) n = n - jump + div(jump + 4, 33) * 33
        var leap = mod(mod(n + 1, 33) - 1, 4)
        if (leap == -1) leap = 4
        return JalCal(leap, gy, march)
    }

    fun isLeapYear(jy: Int): Boolean = jalCal(jy).leap == 0

    fun monthLength(jy: Int, jm: Int): Int {
        return when (jm) {
            in 1..6 -> 31
            in 7..11 -> 30
            12 -> if (isLeapYear(jy)) 30 else 29
            else -> 30
        }
    }

    // ---------- Gregorian <-> JDN ----------

    fun gregorianToJdn(gy: Int, gm: Int, gd: Int): Int {
        var d = div((gy + div(gm - 8, 6) + 100100) * 1461, 4) +
            div(153 * mod(gm + 9, 12) + 2, 5) +
            gd - 34840408
        d = d - div(div(gy + 100100 + div(gm - 8, 6), 100) * 3, 4) + 752
        return d
    }

    /** خروجی: [سال، ماه، روز] میلادی */
    fun jdnToGregorian(jdn: Int): IntArray {
        var j = 4 * jdn + 139361631
        j = j + div(div(4 * jdn + 183187720, 146097) * 3, 4) * 4 - 3908
        val i = div(mod(j, 1461), 4) * 5 + 308
        val gd = div(mod(i, 153), 5) + 1
        val gm = mod(div(i, 153), 12) + 1
        val gy = div(j, 1461) - 100100 + div(8 - gm, 6)
        return intArrayOf(gy, gm, gd)
    }

    // ---------- Jalali <-> JDN ----------

    fun toJdn(jy: Int, jm: Int, jd: Int): Int {
        val r = jalCal(jy)
        return gregorianToJdn(r.gy, 3, r.march) + (jm - 1) * 31 - div(jm, 7) * (jm - 7) + jd - 1
    }

    fun toJdn(date: JalaliDate): Int = toJdn(date.year, date.month, date.day)

    fun fromJdn(jdn: Int): JalaliDate {
        val gy = jdnToGregorian(jdn)[0]
        var jy = gy - 621
        val r = jalCal(jy)
        val jdn1f = gregorianToJdn(gy, 3, r.march)
        var k = jdn - jdn1f
        if (k >= 0) {
            if (k <= 185) {
                val jm = 1 + div(k, 31)
                val jd = mod(k, 31) + 1
                return JalaliDate(jy, jm, jd)
            } else {
                k -= 186
            }
        } else {
            jy -= 1
            k += 179
            if (r.leap == 1) k += 1
        }
        val jm = 7 + div(k, 30)
        val jd = mod(k, 30) + 1
        return JalaliDate(jy, jm, jd)
    }

    fun fromGregorian(gy: Int, gm: Int, gd: Int): JalaliDate = fromJdn(gregorianToJdn(gy, gm, gd))

    fun toGregorian(date: JalaliDate): IntArray = jdnToGregorian(date.jdn())

    /** افزودن n ماه شمسی با اصلاح روز (مثلاً ۳۱ فروردین + ۱ ماه -> ۳۱ اردیبهشت، ۳۱ تیر + ۱ ماه -> ۳۰ مرداد) */
    fun addMonths(date: JalaliDate, n: Int): JalaliDate {
        val total = date.year * 12 + (date.month - 1) + n
        val ny = Math.floorDiv(total, 12)
        val nm = Math.floorMod(total, 12) + 1
        val nd = date.day.coerceAtMost(monthLength(ny, nm))
        return JalaliDate(ny, nm, nd)
    }

    /** فاصله‌ی روزها از a تا b (مثبت یعنی b بعد از a است) */
    fun daysBetween(a: JalaliDate, b: JalaliDate): Int = b.jdn() - a.jdn()

    /** شماره‌ی ماه ۱ تا ۱۲ از روی شماره‌ی سال */
    fun monthRange(year: Int): List<JalaliDate> = (1..12).map { JalaliDate(year, it, 1) }
}
