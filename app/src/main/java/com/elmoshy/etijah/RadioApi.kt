package com.elmoshy.etijah

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class Station(val name: String, val url: String, val info: String)

/** مصادر الراديو: Radio Browser لإذاعات مصر و MP3Quran لإذاعات القرآن */
object RadioApi {
    private fun get(url: String): String {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 8000
        c.readTimeout = 8000
        c.setRequestProperty("User-Agent", "EtijahAlhuda/1.0")
        return c.inputStream.bufferedReader().use { it.readText() }
    }

    fun egypt(): List<Station> {
        for (host in listOf("de1", "de2", "fi1")) {
            try {
                val arr = JSONArray(get("https://$host.api.radio-browser.info/json/stations/bycountrycodeexact/EG?hidebroken=true&order=clickcount&reverse=true&limit=60"))
                val out = ArrayList<Station>()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val url = o.optString("url_resolved")
                    val name = o.optString("name").trim()
                    if (url.isBlank() || name.isBlank()) continue
                    val br = o.optInt("bitrate")
                    val info = listOf(o.optString("codec"), if (br > 0) "${br}k" else "").filter { it.isNotBlank() }.joinToString(" · ")
                    out.add(Station(name, url, info))
                }
                if (out.isNotEmpty()) return out.distinctBy { it.name }
            } catch (e: Exception) { }
        }
        return emptyList()
    }

    fun quran(): List<Station> {
        return try {
            val arr = JSONObject(get("https://www.mp3quran.net/api/v3/radios?language=ar")).getJSONArray("radios")
            val out = ArrayList<Station>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val url = o.optString("url")
                val name = o.optString("name").trim()
                if (url.isNotBlank() && name.isNotBlank()) out.add(Station(name, url, "إذاعة قرآن"))
            }
            out
        } catch (e: Exception) { emptyList() }
    }
}
