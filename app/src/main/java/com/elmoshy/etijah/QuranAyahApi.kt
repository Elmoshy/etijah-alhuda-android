package com.elmoshy.etijah

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * MP3Quran v4 client.
 * All methods are blocking and must be called from Dispatchers.IO.
 * Reciter/recitation codes are resolved from the API; legacy v3 IDs are never
 * treated as v4 identifiers.
 */
internal object QuranAyahApi {
    private const val API = "https://api.mp3quran.net/v4"

    data class Reciter(val code: String, val name: String, val country: String)
    data class Recitation(val code: String, val surahs: Set<Int>)

    fun reciters(country: String): List<Reciter> {
        val root = json("$API/reciters?country=" + encode(country) + "&has=ayah_timings&all=true")
        val data = root.optJSONArray("data") ?: JSONArray()
        return (0 until data.length()).mapNotNull { index ->
            val item = data.optJSONObject(index) ?: return@mapNotNull null
            val code = item.optString("code")
            val name = item.optString("name")
            if (code.isBlank() || name.isBlank()) null else Reciter(code, name, country)
        }
    }

    private fun request(url: String): Pair<Int, HttpURLConnection> {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 12000
            readTimeout = 20000
            instanceFollowRedirects = false
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "EtijahAlhuda/1.0")
        }
        return connection.responseCode to connection
    }

    private fun json(url: String): JSONObject {
        val (status, connection) = request(url)
        try {
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (status !in 200..299) {
                throw IllegalStateException("MP3Quran HTTP $status: $body")
            }
            return JSONObject(body)
        } finally {
            connection.disconnect()
        }
    }

    /** Find a recitation that has timings and actually contains this surah. */
    fun findTimedRecitation(reciterCode: String, surah: Int): Recitation? {
        val recitations = json("$API/recitations?reciter=" + encode(reciterCode) +
            "&surah=$surah&has=ayah_timings&all=true").optJSONArray("data") ?: JSONArray()
        for (i in 0 until recitations.length()) {
            val item = recitations.getJSONObject(i)
            val code = item.optString("code")
            val coverage = item.optJSONObject("coverage")
            val surahs = coverage?.optJSONArray("surahs") ?: JSONArray()
            val available = (0 until surahs.length()).mapNotNull { surahs.optInt(it).takeIf { n -> n in 1..114 } }.toSet()
            // The request is already filtered by surah; tolerate APIs that omit coverage metadata.
            if (code.isNotBlank() && (coverage == null || surahs.length() == 0 || coverage.optBoolean("complete") || surah in available)) {
                return Recitation(code, available)
            }
        }
        return null
    }
    fun surahAudioUrl(recitationCode: String, surah: Int): String {
        val root = json("$API/recitations/" + encodePath(recitationCode) + "/surahs/$surah")
        val data = root.optJSONObject("data") ?: throw IllegalStateException("بيانات التلاوة غير متاحة")
        val files = data.optJSONObject("files") ?: throw IllegalStateException("ملف الصوت غير متاح")
        val original = files.optJSONObject("original")?.optString("url").orEmpty()
        if (!original.startsWith("https://")) throw IllegalStateException("رابط الصوت غير صالح")
        return original
    }

    fun allAyahTimings(recitationCode: String, surah: Int): List<Triple<Int, Long, Long>> {
        val root = json("$API/recitations/" + encodePath(recitationCode) + "/surahs/$surah/ayah-timings")
        val data = root.optJSONObject("data") ?: return emptyList()
        val entries = data.optJSONArray("ayahs") ?: data.optJSONArray("timings") ?: return emptyList()
        return (0 until entries.length()).mapNotNull { index ->
            val row = entries.optJSONArray(index) ?: return@mapNotNull null
            if (row.length() < 3) return@mapNotNull null
            val ayah = row.optInt(0)
            val start = row.optLong(1, -1L)
            val end = row.optLong(2, -1L)
            if (ayah in 1..286 && start >= 0L && end > start) Triple(ayah, start, end) else null
        }
    }
    /** Return [ayah, start_ms, end_ms] for the requested ayah. */
    fun ayahTiming(recitationCode: String, surah: Int, ayah: Int): Pair<Long, Long>? {
        val root = json("$API/recitations/" + encodePath(recitationCode) +
            "/surahs/$surah/ayah-timings")
        val data = root.optJSONObject("data") ?: return null
        val entries = data.optJSONArray("ayahs") ?: data.optJSONArray("timings") ?: return null
        for (i in 0 until entries.length()) {
            val row = entries.optJSONArray(i) ?: continue
            if (row.length() < 3 || row.optInt(0) != ayah) continue
            val start = row.optLong(1, -1L)
            val end = row.optLong(2, -1L)
            if (start >= 0L && end > start) return start to end
        }
        return null
    }

    /**
     * Ask the API to cut exactly one ayah. The API may return 202 while the
     * clip is being prepared; honor Retry-After and retry a bounded number.
     */
    fun ayahClipUrl(recitationCode: String, surah: Int, ayahRange: String): String {
        val url = "$API/recitations/" + encodePath(recitationCode) +
            "/surahs/$surah/clip?ayah=" + encode(ayahRange)
        repeat(4) { attempt ->
            val (status, connection) = request(url)
            try {
                when (status) {
                    302, 303 -> {
                        val location = connection.getHeaderField("Location")
                        if (!location.isNullOrBlank()) return URL(URL(url), location).toString()
                        throw IllegalStateException("MP3Quran clip redirect has no Location")
                    }
                    in 200..299 -> {
                        val body = connection.inputStream.bufferedReader().use { it.readText() }
                        val data = runCatching { JSONObject(body).optJSONObject("data") }.getOrNull()
                        val clip = data?.optString("url").orEmpty()
                        if (clip.startsWith("https://")) return clip
                        throw IllegalStateException("MP3Quran clip response has no URL")
                    }
                    202, 503 -> {
                        val retryAfter = connection.getHeaderField("Retry-After")?.toLongOrNull() ?: 2L
                        if (attempt == 3) throw IllegalStateException("MP3Quran clip is still processing")
                        Thread.sleep((retryAfter.coerceIn(1L, 15L)) * 1000L)
                    }
                    404 -> throw IllegalStateException("No audio for this recitation and surah")
                    else -> {
                        val body = connection.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                        throw IllegalStateException("MP3Quran clip HTTP $status: $body")
                    }
                }
            } finally {
                connection.disconnect()
            }
        }
        throw IllegalStateException("Unable to prepare ayah clip")
    }

    private fun encode(value: String): String =
        java.net.URLEncoder.encode(value, Charsets.UTF_8.name())

    private fun encodePath(value: String): String =
        value.split("/").joinToString("/") { encode(it) }
}
