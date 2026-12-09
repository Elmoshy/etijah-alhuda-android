package com.elmoshy.etijah

import com.batoulapps.adhan.Coordinates
import com.batoulapps.adhan.Madhab
import com.batoulapps.adhan.PrayerTimes
import com.batoulapps.adhan.data.DateComponents
import java.time.LocalDate
import java.time.ZoneId
import java.util.Date

data class PrayerItem(val index: Int, val name: String, val time: Date)

object PrayerEngine {
    val names = listOf("الفجر", "الشروق", "الظهر", "العصر", "المغرب", "العشاء")
    val prayerNames = listOf("الفجر", "الظهر", "العصر", "المغرب", "العشاء")

    fun localDate(city: City, now: Date): LocalDate =
        now.toInstant().atZone(city.zoneId()).toLocalDate()

    fun zoneOf(city: City): ZoneId = city.zoneId()

    private fun times(city: City, date: LocalDate): PrayerTimes {
        val p = city.calcMethod().parameters
        p.madhab = Madhab.SHAFI
        return PrayerTimes(
            Coordinates(city.lat, city.lng),
            DateComponents(date.year, date.monthValue, date.dayOfMonth),
            p
        )
    }

    private fun shifted(d: Date, minutes: Int): Date =
        if (minutes == 0) d else Date(d.time + minutes * 60_000L)

    fun day(city: City, date: LocalDate, offsets: IntArray = IntArray(5)): List<PrayerItem> {
        val t = times(city, date)
        val raw = listOf(t.fajr, t.dhuhr, t.asr, t.maghrib, t.isha)
        return raw.mapIndexed { i, d -> PrayerItem(i, prayerNames[i], shifted(d, offsets.getOrElse(i) { 0 })) }
    }

    fun sunrise(city: City, date: LocalDate): Date = times(city, date).sunrise

    fun timeline(city: City, now: Date, offsets: IntArray = IntArray(5)): List<PrayerItem> {
        val today = localDate(city, now)
        return (-1..1).flatMap { day(city, today.plusDays(it.toLong()), offsets) }
    }

    fun next(city: City, now: Date, offsets: IntArray, enabled: (Int) -> Boolean): PrayerItem? {
        val today = localDate(city, now)
        return (0..2).asSequence()
            .flatMap { day(city, today.plusDays(it.toLong()), offsets).asSequence() }
            .firstOrNull { it.time.after(now) && enabled(it.index) }
    }

    fun next(city: City, now: Date, enabled: (Int) -> Boolean): PrayerItem? = next(city, now, IntArray(5), enabled)
}
