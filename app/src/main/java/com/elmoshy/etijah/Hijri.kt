package com.elmoshy.etijah

import java.time.chrono.HijrahChronology
import java.time.temporal.ChronoField
import java.util.Date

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

    /** أم القرى أوفلاين على كل الأجهزة المدعومة، مع مراعاة المنطقة الزمنية للمدينة. */
    fun of(date: Date, city: City, offsetDays: Int = 0): HijriDate {
        val localDate = date.toInstant().atZone(city.zoneId()).toLocalDate().plusDays(offsetDays.toLong())
        val hijri = HijrahChronology.INSTANCE.date(localDate)
        return HijriDate(
            hijri.get(ChronoField.YEAR),
            hijri.get(ChronoField.MONTH_OF_YEAR),
            hijri.get(ChronoField.DAY_OF_MONTH)
        )
    }

    fun format(date: Date, city: City, offsetDays: Int = 0): String {
        val h = of(date, city, offsetDays)
        return "${h.day} ${months.getOrElse(h.month - 1) { "" }} ${h.year} هـ"
    }

    fun eventsOf(month: Int, day: Int): List<IslamicEvent> = events.filter { it.month == month && it.day == day }
}
