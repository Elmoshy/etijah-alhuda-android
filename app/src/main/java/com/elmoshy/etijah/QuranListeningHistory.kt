package com.elmoshy.etijah

import android.content.Context

/** Stores only ayahs whose audio playback reached its natural end. */
internal object QuranListeningHistory {
    private const val PREFS = "quran_listening_history"
    private const val KEY = "completed_ayahs"

    fun recordCompleted(context: Context, surah: Int, ayah: Int) {
        if (surah !in 1..114 || ayah < 1) return
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val updated = prefs.getStringSet(KEY, emptySet()).orEmpty().toMutableSet()
        updated.add("$surah:$ayah")
        prefs.edit().putStringSet(KEY, updated).apply()
    }

    fun all(context: Context): Set<String> {
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return prefs.getStringSet(KEY, emptySet()).orEmpty().toSet()
    }
}
