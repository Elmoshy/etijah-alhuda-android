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
 * الإزاحات (offsets) بالدقائق وتتطبق على كل الصلوات الخمس.
 */
object PrayerEngine {
    val names = listOf("الفجر", "الشروق", "الظهر", "العصر", "المغرب", "العشاء")
    val prayerNames = listOf("الفجر", "الظهر", "العصر", "المغرب", "العشاء")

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

    private fun shifted(d: Date, minutes: Int): Date =
        if (minutes == 0) d else Date(d.time + minutes * 60_000L)

    /** الصلوات الخمس مع الإزاحات. indices 0..4 زي ما هي (فجر=0 ... عشاء=4) */
    fun day(city: City, date: LocalDate, offsets: IntArray = IntArray(5)): List<PrayerItem> {
        val t = times(city, date)
        val raw = listOf(t.fajr, t.dhuhr, t.asr, t.maghrib, t.isha)
        return raw.mapIndexed { i, d -> PrayerItem(i, prayerNames[i], shifted(d, offsets.getOrElse(i) { 0 })) }
    }

    /** وقت الشروق (للعرض فقط — من غير أذان) */
    fun sunrise(city: City, date: LocalDate): Date = times(city, date).sunrise

    /** أمس + النهارده + بكرة بتوقيت المدينة */
    fun timeline(city: City, now: Date, offsets: IntArray = IntArray(5)): List<PrayerItem> {
        val today = localDate(city, now)
        return (-1..1).flatMap { day(city, today.plusDays(it.toLong()), offsets) }
    }

    /** أقرب صلاة مفعّلة جاية */
    fun next(city: City, now: Date, enabled: (Int) -> Boolean): PrayerItem? =
        next(city, now, IntArray(5), enabled)

    fun next(city: City, now: Date, offsets: IntArray, enabled: (Int) -> Boolean): PrayerItem? {
        val today = localDate(city, now)
        return (0..2).asSequence()
            .flatMap { day(city, today.plusDays(it.toLong()), offsets).asSequence() }
            .firstOrNull { it.time.after(now) && enabled(it.index) }
    }
}
