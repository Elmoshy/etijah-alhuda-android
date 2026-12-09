package com.elmoshy.etijah

import android.icu.util.IslamicCalendar
import android.icu.util.TimeZone
import android.icu.util.ULocale
import java.util.Date

data class HijriDate(val year: Int, val month: Int, val day: Int) // month 1..12
data class IslamicEvent(val month: Int, val day: Int, val name: String)

/** التاريخ الهجري حسب تقويم الدولة + تعديل يدوي بسيط (±يومين) */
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
        IslamicEvent(9, 1, "بداية شهر رمضان"),
        IslamicEvent(9, 27, "ليلة القدر"),
        IslamicEvent(10, 1, "عيد الفطر المبارك"),
        IslamicEvent(12, 9, "يوم عرفة"),
        IslamicEvent(12, 10, "عيد الأضحى المبارك"),
    )

    private fun cal(country: Country): IslamicCalendar {
        val cal = IslamicCalendar(TimeZone.getTimeZone(country.tz), ULocale("ar"))
        cal.setCalculationType(country.hijri)
        cal.setLenient(true)
        return cal
    }

    fun of(date: Date, country: Country, offsetDays: Int = 0): HijriDate {
        val cal = cal(country)
        cal.setTime(date)
        if (offsetDays != 0) cal.add(IslamicCalendar.DATE, offsetDays)
        return HijriDate(
            cal.get(IslamicCalendar.YEAR),
            (cal.get(IslamicCalendar.MONTH) + 1).coerceIn(1, 12),
            cal.get(IslamicCalendar.DATE)
        )
    }

    fun format(date: Date, country: Country, offsetDays: Int = 0): String {
        val h = of(date, country, offsetDays)
        return "${h.day} ${months[h.month - 1]} ${h.year} هـ"
    }

    /** عدد أيام الشهر الهجري */
    fun daysInMonth(year: Int, month1to12: Int, country: Country): Int {
        val cal = cal(country)
        cal.clear()
        cal.set(year, month1to12 - 1, 1, 12, 0, 0)
        return cal.getActualMaximum(IslamicCalendar.DAY_OF_MONTH)
    }

    /** تاريخ اليوم الميلادي المقابل لأول يوم هجري */
    fun gregorianOf(year: Int, month1to12: Int, day: Int, country: Country): Date {
        val cal = cal(country)
        cal.clear()
        cal.set(year, month1to12 - 1, day, 12, 0, 0)
        return cal.time
    }

    /** أحداث الشهر الهجري */
    fun eventsOf(year: Int, month1to12: Int): List<IslamicEvent> =
        events.filter { it.month == month1to12 }
}
