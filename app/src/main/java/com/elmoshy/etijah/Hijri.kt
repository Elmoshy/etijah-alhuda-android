package com.elmoshy.etijah

import android.icu.util.IslamicCalendar
import android.icu.util.ULocale
import java.util.Date
import java.util.TimeZone

data class HijriDate(val year: Int, val month: Int, val day: Int)
data class IslamicEvent(val month: Int, val day: Int, val name: String)

object Hijri {
    val months = listOf(
        "محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة",
        "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
    )
    val gregMonths = listOf(
        "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
        "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    )

    val events = listOf(
        IslamicEvent(1, 1, "رأس السنة الهجرية"),
        IslamicEvent(1, 10, "يوم عاشوراء"),
        IslamicEvent(3, 12, "المولد النبوي الشريف"),
        IslamicEvent(7, 27, "الإسراء والمعراج"),
        IslamicEvent(9, 1, "أول رمضان"),
        IslamicEvent(9, 27, "ليلة القدر"),
        IslamicEvent(10, 1, "عيد الفطر المبارك"),
        IslamicEvent(12, 9, "يوم عرفة"),
        IslamicEvent(12, 10, "عيد الأضحى المبارك"),
    )

    private fun cal(city: City): IslamicCalendar {
        val tz = runCatching { TimeZone.getTimeZone(city.tz) }.getOrElse { TimeZone.getDefault() }
        val type = if (city.countryCode == "SA") IslamicCalendar.CalculationType.ISLAMIC_UMALQURA
        else IslamicCalendar.CalculationType.ISLAMIC_CIVIL
        val c = IslamicCalendar(tz, ULocale("ar@calendar=islamic-umalqura"))
        c.calculationType = type
        return c
    }

    fun of(date: Date, city: City, offsetDays: Int = 0): HijriDate {
        val c = cal(city)
        c.time = date
        if (offsetDays != 0) c.add(IslamicCalendar.DATE, offsetDays)
        return HijriDate(c.get(IslamicCalendar.YEAR), c.get(IslamicCalendar.MONTH) + 1, c.get(IslamicCalendar.DAY_OF_MONTH))
    }

    fun format(date: Date, city: City, offsetDays: Int = 0): String {
        val h = of(date, city, offsetDays)
        return "${h.day} ${months.getOrElse(h.month - 1) { "" }} ${h.year} هـ"
    }

    fun eventsOf(month: Int, day: Int): List<IslamicEvent> = events.filter { it.month == month && it.day == day }
}
