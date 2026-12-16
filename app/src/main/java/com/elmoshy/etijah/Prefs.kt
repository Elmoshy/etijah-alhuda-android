package com.elmoshy.etijah

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class Prefs(ctx: Context) {
    private val sp = ctx.applicationContext.getSharedPreferences("etijah", Context.MODE_PRIVATE)

    var countryCode: String
        get() = sp.getString("country_code", "EG") ?: "EG"
        set(v) = sp.edit().putString("country_code", v).apply()

    var cityName: String
        get() = sp.getString("city_name", "Tanta") ?: "Tanta"
        set(v) = sp.edit().putString("city_name", v).apply()

    var voice: String
        get() = sp.getString("voice", "eg1") ?: "eg1"
        set(v) = sp.edit().putString("voice", v).apply()

    // clock24 و use24h نفس الإعداد بمفتاحين (فرع main والفرع الجديد) — بنكتب في الاتنين ونقرأ من أي واحد موجود
    /** نظام الساعة: 24 (الافتراضي) او 12 */
    var clock24: Boolean
        get() = sp.getBoolean("clock24", sp.getBoolean("use24h", true))
        set(v) = sp.edit().putBoolean("clock24", v).putBoolean("use24h", v).apply()

    /** تذكير قبل الصلاة بالدقايق (0 = متوقف) — remindMin و reminderMinutes مترادفان متزامنان */
    var remindMin: Int
        get() = sp.getInt("remindMin", sp.getInt("reminder", 0))
        set(v) = sp.edit().putInt("remindMin", v).putInt("reminder", v).apply()

    /** تعديل التاريخ الهجري ±يومين لو تقويم الدولة اختلف */
    var hijriOffset: Int
        get() = sp.getInt("hijriOffset", 0).coerceIn(-2, 2)
        set(v) = sp.edit().putInt("hijriOffset", v.coerceIn(-2, 2)).apply()

    fun enabled(i: Int) = sp.getBoolean("en$i", true)
    fun setEnabled(i: Int, v: Boolean) = sp.edit().putBoolean("en$i", v).apply()

    fun offset(i: Int) = sp.getInt("off$i", 0).coerceIn(-60, 60)
    fun setOffset(i: Int, v: Int) = sp.edit().putInt("off$i", v.coerceIn(-60, 60)).apply()
    fun offsets(): IntArray = IntArray(5) { offset(it) }

    var reminderMinutes: Int
        get() = sp.getInt("reminder", sp.getInt("remindMin", 0))
        set(v) = sp.edit().putInt("reminder", v).putInt("remindMin", v).apply()

    var use24h: Boolean
        get() = sp.getBoolean("use24h", sp.getBoolean("clock24", true))
        set(v) = sp.edit().putBoolean("use24h", v).putBoolean("clock24", v).apply()

    var tasbihCount: Int
        get() = sp.getInt("tasbihCount", 0)
        set(v) = sp.edit().putInt("tasbihCount", v).apply()
    var tasbihPreset: Int
        get() = sp.getInt("tasbihPreset", 0)
        set(v) = sp.edit().putInt("tasbihPreset", v).apply()

    var quranFontSize: Int
        get() = sp.getInt("quranFsize", 26).coerceIn(16, 48)
        set(v) = sp.edit().putInt("quranFsize", v.coerceIn(16, 48)).apply()
    var quranReciter: String
        get() = sp.getString("reciter", "afs") ?: "afs"
        set(v) = sp.edit().putString("reciter", v).apply()
    var quranBookmark: String
        get() = sp.getString("quranBookmark", "") ?: ""
        set(v) = sp.edit().putString("quranBookmark", v).apply()
    var lastSurah: Int
        get() = sp.getInt("lastSurah", 1).coerceIn(1, 114)
        set(v) = sp.edit().putInt("lastSurah", v.coerceIn(1, 114)).apply()
    var lastAyah: Int
        get() = sp.getInt("lastAyah", 1).coerceAtLeast(1)
        set(v) = sp.edit().putInt("lastAyah", v.coerceAtLeast(1)).apply()

    var locationAsked: Boolean
        get() = sp.getBoolean("locationAsked", false)
        set(v) = sp.edit().putBoolean("locationAsked", v).apply()
}

class AppState(private val prefs: Prefs, ctx: Context) {
    var city by mutableStateOf(prefs.findCity(ctx))
        private set
    var voice by mutableStateOf(prefs.voice)
        private set
    var hijriOffset by mutableIntStateOf(prefs.hijriOffset)
        private set
    var clock24 by mutableStateOf(prefs.clock24)
        private set
    var remindMin by mutableIntStateOf(prefs.remindMin)
        private set
    var reminderMinutes by mutableIntStateOf(prefs.reminderMinutes)
        private set
    var use24h by mutableStateOf(prefs.use24h)
        private set
    var quranFontSize by mutableIntStateOf(prefs.quranFontSize)
        private set
    var quranBookmark by mutableStateOf(prefs.quranBookmark)
        private set
    var lastSurah by mutableIntStateOf(prefs.lastSurah)
        private set
    var lastAyah by mutableIntStateOf(prefs.lastAyah)
        private set
    val enabled = mutableStateListOf(*Array(5) { prefs.enabled(it) })
    val offsets = mutableStateListOf(*Array(5) { prefs.offset(it) })

    fun setRemind(m: Int) { remindMin = m; reminderMinutes = m; prefs.remindMin = m }
    fun toggleClock() { updateUse24h(!use24h) }
    fun updateCity(c: City) {
        city = c
        prefs.countryCode = c.countryCode
        prefs.cityName = c.name
    }
    fun selectVoice(id: String) { voice = id; prefs.voice = id }
    fun toggle(i: Int) { enabled[i] = !enabled[i]; prefs.setEnabled(i, enabled[i]) }
    fun adjustHijri(delta: Int) { hijriOffset = (hijriOffset + delta).coerceIn(-2, 2); prefs.hijriOffset = hijriOffset }
    fun adjustOffset(i: Int, delta: Int) { offsets[i] = (offsets[i] + delta).coerceIn(-60, 60); prefs.setOffset(i, offsets[i]) }
    fun setReminder(minutes: Int) { reminderMinutes = minutes; remindMin = minutes; prefs.reminderMinutes = minutes }
    fun updateUse24h(v: Boolean) { use24h = v; clock24 = v; prefs.use24h = v }
    fun applyQuranFontSize(v: Int) { quranFontSize = v.coerceIn(16, 48); prefs.quranFontSize = quranFontSize }
    fun applyQuranBookmark(v: String) { quranBookmark = v; prefs.quranBookmark = v }
    fun saveLastRead(surah: Int, ayah: Int) { lastSurah = surah; lastAyah = ayah; prefs.lastSurah = surah; prefs.lastAyah = ayah }
}

private fun Prefs.findCity(ctx: Context): City {
    return LocationRepo.findCity(ctx, countryCode, cityName) ?: LocationRepo.defaultCity(ctx)
}

fun Prefs.resolveCity(ctx: Context): City {
    return LocationRepo.findCity(ctx, countryCode, cityName) ?: LocationRepo.defaultCity(ctx)
}
