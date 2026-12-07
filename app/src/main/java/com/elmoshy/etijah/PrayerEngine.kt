package com.elmoshy.etijah

import com.batoulapps.adhan.CalculationMethod
import com.batoulapps.adhan.Coordinates
import com.batoulapps.adhan.Madhab
import com.batoulapps.adhan.PrayerTimes
import com.batoulapps.adhan.data.DateComponents
import java.util.Calendar
import java.util.Date

data class PrayerItem(val index: Int, val name: String, val time: Date)

/** حساب المواقيت جوه التطبيق (من غير نت) */
object PrayerEngine {
    val names = listOf("الفجر", "الظهر", "العصر", "المغرب", "العشاء")

    private fun times(city: City, date: Date): PrayerTimes {
        val p = if (city.country == "السعودية") CalculationMethod.UMM_AL_QURA.parameters
        else CalculationMethod.EGYPTIAN.parameters
        p.madhab = Madhab.SHAFI
        return PrayerTimes(Coordinates(city.lat, city.lng), DateComponents.from(date), p)
    }

    fun day(city: City, date: Date): List<PrayerItem> {
        val t = times(city, date)
        return listOf(t.fajr, t.dhuhr, t.asr, t.maghrib, t.isha).mapIndexed { i, d -> PrayerItem(i, names[i], d) }
    }

    private fun shift(date: Date, days: Int): Date {
        val c = Calendar.getInstance(); c.time = date; c.add(Calendar.DAY_OF_YEAR, days); return c.time
    }

    /** امبارح + النهارده + بكره */
    fun timeline(city: City, now: Date): List<PrayerItem> =
        (-1..1).flatMap { day(city, shift(now, it)) }

    /** الصلاة الجاية اللي أذانها مفعّل */
    fun next(city: City, now: Date, enabled: (Int) -> Boolean): PrayerItem? =
        (0..2).asSequence().flatMap { day(city, shift(now, it)).asSequence() }
            .firstOrNull { it.time.time > now.time && enabled(it.index) }
}
