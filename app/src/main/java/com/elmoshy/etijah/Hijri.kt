package com.elmoshy.etijah

import android.icu.util.IslamicCalendar
import android.icu.util.TimeZone
import android.icu.util.ULocale
import java.util.Date

/** التاريخ الهجري حسب تقويم الدولة + تعديل يدوي بسيط (±يومين) */
object Hijri {
    private val months = listOf(
        "محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة",
        "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
    )

    fun format(date: Date, country: Country, offsetDays: Int = 0): String {
        val cal = IslamicCalendar(TimeZone.getTimeZone(country.tz), ULocale.forLanguageTag("ar"))
        cal.calculationType = country.hijri
        cal.time = date
        if (offsetDays != 0) cal.add(IslamicCalendar.DATE, offsetDays)
        val day = cal.get(IslamicCalendar.DATE)
        val month = cal.get(IslamicCalendar.MONTH).coerceIn(0, 11)
        val year = cal.get(IslamicCalendar.YEAR)
        return "$day ${months[month]} $year هـ"
    }
}
