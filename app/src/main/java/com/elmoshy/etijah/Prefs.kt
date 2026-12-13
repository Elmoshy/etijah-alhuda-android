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

    /** نظام الساعة: 24 (الافتراضي) او 12 */
    var clock24: Boolean
        get() = sp.getBoolean("clock24", true)
        set(v) = sp.edit().putBoolean("clock24", v).apply()

    /** تذكير قبل الصلاة بالدقايق (0 = متوقف) */
    var remindMin: Int
        get() = sp.getInt("remindMin", 0)
        set(v) = sp.edit().putInt("remindMin", v).apply()

    /** تعديل التاريخ الهجري ±يومين لو تقويم الدولة اختلف */
    var hijriOffset: Int
        get() = sp.getInt("hijriOffset", 0).coerceIn(-2, 2)
        set(v) = sp.edit().putInt("hijriOffset", v.coerceIn(-2, 2)).apply()

    fun enabled(i: Int) = sp.getBoolean("en$i", true)
    fun setEnabled(i: Int, v: Boolean) = sp.edit().putBoolean("en$i", v).apply()
}

/** حالة التطبيق اللي الواجهة بتراقبها وبتتحفظ في Prefs */
class AppState(private val prefs: Prefs) {
    var cityIndex by mutableIntStateOf(prefs.cityIndex)
        private set
    var voice by mutableStateOf(prefs.voice)
        private set
    var hijriOffset by mutableIntStateOf(prefs.hijriOffset)
        private set
    var clock24 by mutableStateOf(prefs.clock24)
        private set
    var remindMin by mutableIntStateOf(prefs.remindMin)
        private set
    val enabled = mutableStateListOf(*Array(5) { prefs.enabled(it) })

    fun setRemind(m: Int) { remindMin = m; prefs.remindMin = m }
    fun toggleClock() { clock24 = !clock24; prefs.clock24 = clock24 }
    fun selectCity(i: Int) { cityIndex = i; prefs.cityIndex = i }
    fun selectVoice(id: String) { voice = id; prefs.voice = id }
    fun toggle(i: Int) { enabled[i] = !enabled[i]; prefs.setEnabled(i, enabled[i]) }
    fun adjustHijri(delta: Int) {
        hijriOffset = (hijriOffset + delta).coerceIn(-2, 2)
        prefs.hijriOffset = hijriOffset
    }
}
