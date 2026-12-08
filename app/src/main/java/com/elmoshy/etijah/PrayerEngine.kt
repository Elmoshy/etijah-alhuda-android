package com.elmoshy.etijah

import com.batoulapps.adhan.Coordinates
import com.batoulapps.adhan.Madhab
import com.batoulapps.adhan.PrayerTimes
import com.batoulapps.adhan.data.DateComponents
import java.time.LocalDate
import java.time.ZoneId
import java.util.Date

data class PrayerItem(val index: Int, val name: String, val time: Date)

/**
 * حساب المواقيت أوفلاين.
 * المكتبة بترجّع لحظات مطلقة (instants)، فبنعرضها بتوقيت مدينة البلد المختار
 * مش بتوقيت الجهاز، وطريقة الحساب بتيجي من الدولة.
 */
object PrayerEngine {
    val names = listOf("الفجر", "الظهر", "العصر", "المغرب", "العشاء")

    fun localDate(city: City, now: Date): LocalDate =
        now.toInstant().atZone(city.country.zone).toLocalDate()

    fun zoneOf(city: City): ZoneId = city.country.zone

    private fun times(city: City, date: LocalDate): PrayerTimes {
        val p = city.country.parameters
        p.madhab = Madhab.SHAFI
        return PrayerTimes(
            Coordinates(city.lat, city.lng),
            DateComponents(date.year, date.monthValue, date.dayOfMonth),
            p
        )
    }

    fun day(city: City, date: LocalDate): List<PrayerItem> {
        val t = times(city, date)
        return listOf(t.fajr, t.dhuhr, t.asr, t.maghrib, t.isha)
            .mapIndexed { i, d -> PrayerItem(i, names[i], d) }
    }

    /** أمس + النهارده + بكرة بتوقيت المدينة */
    fun timeline(city: City, now: Date): List<PrayerItem> {
        val today = localDate(city, now)
        return (-1..1).flatMap { day(city, today.plusDays(it.toLong())) }
    }

    /** أقرب صلاة مفعّلة جاية */
    fun next(city: City, now: Date, enabled: (Int) -> Boolean): PrayerItem? {
        val today = localDate(city, now)
        return (0..2).asSequence()
            .flatMap { day(city, today.plusDays(it.toLong())).asSequence() }
            .firstOrNull { it.time.after(now) && enabled(it.index) }
    }
}
