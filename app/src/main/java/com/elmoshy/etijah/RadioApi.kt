package com.elmoshy.etijah

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class Station(val name: String, val url: String, val info: String)

/**
 * مصادر الراديو:
 * - Radio Browser (radio-browser.info): أفضل مصدر عام — مجاني، من غير مفتاح، بيانات CC0،
 *   ومرتب بالإعجابات (clickcount). المرايا الشغالة: all / de1 / de2.
 * - MP3Quran: إذاعات القرآن الكريم.
 * كل دولة ليها قائمة احتياطية مضمونة لو الـ API وقع.
 */
object RadioApi {
    private const val UA = "EtijahAlhuda/1.0"
    private val hosts = listOf("all", "de1", "de2")

    private fun get(url: String): String {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 8000
        c.readTimeout = 8000
        c.setRequestProperty("User-Agent", UA)
        return c.inputStream.bufferedReader().use { it.readText() }
    }

    private fun browse(path: String): String {
        var last: Exception? = null
        for (h in hosts) {
            try {
                return get("https://$h.api.radio-browser.info$path")
            } catch (e: Exception) {
                last = e
            }
        }
        throw last ?: IllegalStateException("radio-browser unreachable")
    }

    private fun key(name: String) = name.lowercase().replace(" ", "")

    private val radiojar = Regex("^https?://[a-z0-9]+\\.radiojar\\.com/(.+)$", RegexOption.IGNORE_CASE)

    /**
     * بعض المصادر بترجّع روابط فيها توكن مؤقت (rj-tok / zt=) بينتهي بعد دقايق.
     * بنشيله ونرجّع الشكل الدائم: radiojar بيشتغل من stream.radiojar.com
     */
    private fun cleanUrl(raw: String): String {
        val u = raw.replace("&amp;", "&").trim()
        val tokenized = u.contains("rj-tok") || u.contains("zt=") || u.contains("radio-garden") ||
            u.contains("partnertok") || u.contains("DIST=TuneIn") || u.contains("autoplay=")
        if (!tokenized) return u
        val base = u.substringBefore('?')
        radiojar.matchEntire(base)?.let { return "https://stream.radiojar.com/" + it.groupValues[1] }
        return base
    }

    /** استبعاد المسجلات العشوائية والملفات اللي مش بث مباشر */
    private fun junk(name: String, url: String): Boolean =
        url.isBlank() || name.isBlank() ||
            url.contains("base44.app") || url.contains("/files/mp/public") ||
            name.startsWith("_") || name.contains("MX2", ignoreCase = true)

    /**
     * توب 5 للإذاعات في الدولة، بدمج المصدرين:
     * الترتيب من Radio Browser (الأكثر استماعًا)، والقائمة المحلية بتكمّل الناقص.
     */
    fun top(country: Country, limit: Int = 5): List<Station> {
        val out = LinkedHashMap<String, Station>()
        try {
            val path = "/json/stations/bycountrycodeexact/${country.code}" +
                "?hidebroken=true&order=clickcount&reverse=true&limit=25"
            val arr = JSONArray(browse(path))
            for (i in 0 until arr.length()) {
                if (out.size >= limit) break
                val o = arr.getJSONObject(i)
                val name = o.optString("name").trim()
                val url = cleanUrl(o.optString("url_resolved").ifBlank { o.optString("url") })
                if (junk(name, url)) continue
                if (o.optInt("lastcheckok", 1) == 0) continue
                if (out.containsKey(key(name))) continue
                val br = o.optInt("bitrate")
                val info = listOf(o.optString("codec"), if (br > 0) "${br}k" else "")
                    .filter { it.isNotBlank() }.joinToString(" · ")
                out[key(name)] = Station(name, url, info)
            }
        } catch (e: Exception) {
            // نتجاهل ونكمل بالقائمة الاحتياطية
        }
        if (out.size < limit) {
            for (s in curated(country)) {
                if (out.size >= limit) break
                if (out.containsKey(key(s.name))) continue
                out[key(s.name)] = s
            }
        }
        return out.values.toList()
    }

    /** إذاعات مضمونة لكل دولة (اتأكدنا منها من Radio Browser) */
    private fun curated(country: Country): List<Station> = when (country.id) {
        "sa" -> listOf(
            Station("إذاعة القرآن الكريم (مكة المكرمة)", "https://stream.radiojar.com/4wqre23fytzuv", "قرآن"),
            Station("Al Arabiya FM", "https://fm.alarabiya.net/fm/myStream/playlist.m3u8", "أخبار · HLS"),
            Station("MBC FM", "https://radio-mbcfm.mbc.net/radio-mbcfm_1.m3u8", "منوعات · HLS"),
            Station("AlifAlif FM", "https://alifalifjobs.com/radio/8000/AlifAlifLive.mp3", "منوعات · 128k"),
            Station("Saudi Quran", "https://stream.radiojar.com/0tpy1h0kxtzuv", "قرآن")
        )
        else -> listOf(
            Station("إذاعة القرآن الكريم من القاهرة", "https://stream.radiojar.com/8s5u5tpdtwzuv", "قرآن"),
            Station("Radio 9090 90.9", "http://9090streaming.mobtada.com/9090FMEGYPT", "منوعات · 64k"),
            Station("Nogoum FM", "https://stream.zeno.fm/qb1zvsykm98uv", "عربي · 128k"),
            Station("Radio Hits 88.2 Cairo", "https://radiohits882.radioca.st/", "منوعات · 128k"),
            Station("Mix FM 87.8", "https://stream.zeno.fm/na3vpvn10qruv", "منوعات · 128k")
        )
    }

    /** إذاعات القرآن الكريم من MP3Quran */
    fun quran(): List<Station> {
        return try {
            val arr = JSONObject(get("https://www.mp3quran.net/api/v3/radios?language=ar")).getJSONArray("radios")
            val out = ArrayList<Station>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val url = o.optString("url").trim()
                val name = o.optString("name").trim()
                if (url.isNotBlank() && name.isNotBlank()) out.add(Station(name, url, "إذاعة قرآن"))
            }
            out
        } catch (e: Exception) {
            emptyList()
        }
    }
}
