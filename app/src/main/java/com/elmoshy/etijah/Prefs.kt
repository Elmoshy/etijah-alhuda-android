package com.elmoshy.etijah

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class Prefs(ctx: Context) {
    private val sp = ctx.applicationContext.getSharedPreferences("etijah", Context.MODE_PRIVATE)

    var cityIndex: Int
        get() = sp.getInt("city", Cities.DEFAULT).coerceIn(0, Cities.all.lastIndex)
        set(v) = sp.edit().putInt("city", v).apply()

    var voice: String
        get() = sp.getString("voice", "eg1") ?: "eg1"
        set(v) = sp.edit().putString("voice", v).apply()

    /** تعديل التاريخ الهجري ±يومين لو تقويم الدولة اختلف */
    var hijriOffset: Int
        get() = sp.getInt("hijriOffset", 0).coerceIn(-2, 2)
        set(v) = sp.edit().putInt("hijriOffset", v.coerceIn(-2, 2)).apply()

    fun enabled(i: Int) = sp.getBoolean("en$i", true)
    fun setEnabled(i: Int, v: Boolean) = sp.edit().putBoolean("en$i", v).apply()

    /** إزاحة دقائق لكل صلاة (الفجر..العشاء) — indices 0..4 */
    fun offset(i: Int) = sp.getInt("off$i", 0).coerceIn(-60, 60)
    fun setOffset(i: Int, v: Int) = sp.edit().putInt("off$i", v.coerceIn(-60, 60)).apply()
    fun offsets(): IntArray = IntArray(5) { offset(it) }

    /** تذكير قبل الصلاة بدقائق — 0 يعني مقفول */
    var reminderMinutes: Int
        get() = sp.getInt("reminder", 0)
        set(v) = sp.edit().putInt("reminder", v).apply()

    // السبحة
    var tasbihCount: Int
        get() = sp.getInt("tasbihCount", 0)
        set(v) = sp.edit().putInt("tasbihCount", v).apply()
    var tasbihPreset: Int
        get() = sp.getInt("tasbihPreset", 0)
        set(v) = sp.edit().putInt("tasbihPreset", v).apply()

    // القرآن
    var quranFontSize: Int
        get() = sp.getInt("quranFsize", 24).coerceIn(16, 48)
        set(v) = sp.edit().putInt("quranFsize", v.coerceIn(16, 48)).apply()
    var quranReciter: String
        get() = sp.getString("reciter", "afs") ?: "afs"
        set(v) = sp.edit().putString("reciter", v).apply()
    /** علامة مرجعية واحدة: "surah:ayah" أو "" */
    var quranBookmark: String
        get() = sp.getString("quranBookmark", "") ?: ""
        set(v) = sp.edit().putString("quranBookmark", v).apply()

    // المفضلة في الراديو: name\turl\n...
    fun favorites(): List<Station> {
        val raw = sp.getString("radioFav", "") ?: ""
        if (raw.isBlank()) return emptyList()
        return raw.split("\n").mapNotNull { line ->
            val p = line.split("\t")
            if (p.size >= 3) Station(p[0], p[1], p[2]) else null
        }
    }
    fun setFavorites(list: List<Station>) {
        val raw = list.joinToString("\n") { "${it.name.replace("\t", " ").replace("\n", " ")}\t${it.url}\t${it.info}" }
        sp.edit().putString("radioFav", raw).apply()
    }
}

/** حالة التطبيق اللي الواجهة بتراقبها وبتتحفظ في Prefs */
class AppState(private val prefs: Prefs) {
    var cityIndex by mutableIntStateOf(prefs.cityIndex)
        private set
    var voice by mutableStateOf(prefs.voice)
        private set
    var hijriOffset by mutableIntStateOf(prefs.hijriOffset)
        private set
    var reminderMinutes by mutableIntStateOf(prefs.reminderMinutes)
        private set
    var quranFontSize by mutableIntStateOf(prefs.quranFontSize)
        private set
    var quranBookmark by mutableStateOf(prefs.quranBookmark)
        private set
    val enabled = mutableStateListOf(*Array(5) { prefs.enabled(it) })
    val offsets = mutableStateListOf(*Array(5) { prefs.offset(it) })
    val favorites = mutableStateListOf<Station>().apply { addAll(prefs.favorites()) }

    fun selectCity(i: Int) { cityIndex = i; prefs.cityIndex = i }
    fun selectVoice(id: String) { voice = id; prefs.voice = id }
    fun toggle(i: Int) { enabled[i] = !enabled[i]; prefs.setEnabled(i, enabled[i]) }
    fun adjustHijri(delta: Int) {
        hijriOffset = (hijriOffset + delta).coerceIn(-2, 2)
        prefs.hijriOffset = hijriOffset
    }
    fun adjustOffset(i: Int, delta: Int) {
        offsets[i] = (offsets[i] + delta).coerceIn(-60, 60)
        prefs.setOffset(i, offsets[i])
    }
    fun setReminder(minutes: Int) { reminderMinutes = minutes; prefs.reminderMinutes = minutes }
    fun applyQuranFontSize(v: Int) { quranFontSize = v.coerceIn(16, 48); prefs.quranFontSize = quranFontSize }
    fun applyQuranBookmark(v: String) { quranBookmark = v; prefs.quranBookmark = v }
    fun toggleFavorite(s: Station) {
        val idx = favorites.indexOfFirst { it.url == s.url }
        if (idx >= 0) favorites.removeAt(idx) else favorites.add(0, s)
        prefs.setFavorites(favorites.toList())
    }
    fun isFavorite(s: Station) = favorites.any { it.url == s.url }
}
