package com.elmoshy.etijah

import android.content.Context
import org.json.JSONArray
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.zip.GZIPInputStream

data class City(
    val name: String,
    val countryCode: String,
    val countryName: String,
    val lat: Double,
    val lng: Double,
    val tz: String,
    val method: String,
    val methodName: String,
)

data class CountryEntry(
    val code: String,
    val name: String,
    val ar: String,
    val tz: String,
    val method: String,
    val methodName: String,
    val cities: List<CityLite>
)

data class CityLite(val name: String, val lat: Double, val lng: Double)

object LocationRepo {
    @Volatile private var cache: List<CountryEntry>? = null

    fun load(ctx: Context): List<CountryEntry> {
        cache?.let { return it }
        synchronized(this) {
            cache?.let { return it }
            val list = runCatching {
                ctx.assets.open("locations.json.gz").use { input ->
                    GZIPInputStream(input).use { gz ->
                        BufferedReader(InputStreamReader(gz, Charsets.UTF_8)).use { it.readText() }
                    }
                }
            }.getOrElse {
                // fallback to min json
                ctx.assets.open("locations.min.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
            }
            val arr = JSONArray(list)
            val out = ArrayList<CountryEntry>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val code = o.optString("code")
                val name = o.optString("name")
                val ar = o.optString("ar", name)
                val tz = o.optString("tz", "UTC")
                val method = o.optString("method", "MUSLIM_WORLD_LEAGUE")
                val methodName = o.optString("methodName", "رابطة العالم الإسلامي")
                val ca = o.optJSONArray("cities") ?: JSONArray()
                val cities = ArrayList<CityLite>(ca.length())
                for (j in 0 until ca.length()) {
                    val a = ca.getJSONArray(j)
                    cities.add(CityLite(a.optString(0), a.optDouble(1), a.optDouble(2)))
                }
                out.add(CountryEntry(code, name, ar, tz, method, methodName, cities))
            }
            cache = out
            return out
        }
    }

    fun countries(ctx: Context): List<CountryEntry> = load(ctx)

    fun byCode(ctx: Context, code: String): CountryEntry? = load(ctx).firstOrNull { it.code == code }

    fun toCity(c: CountryEntry, cl: CityLite) = City(cl.name, c.code, c.ar.ifBlank { c.name }, cl.lat, cl.lng, c.tz, c.method, c.methodName)

    fun defaultCity(ctx: Context): City {
        val countries = load(ctx)
        val eg = countries.firstOrNull { it.code == "EG" } ?: countries.first()
        val tanta = eg.cities.firstOrNull { it.name.equals("Tanta", true) || it.name.contains("Tanta") }
            ?: eg.cities.first()
        return toCity(eg, tanta)
    }

    fun findCity(ctx: Context, countryCode: String, cityName: String): City? {
        val c = byCode(ctx, countryCode) ?: return null
        val cl = c.cities.firstOrNull { it.name == cityName } ?: c.cities.firstOrNull { it.name.equals(cityName, true) } ?: return null
        return toCity(c, cl)
    }

    fun nearest(ctx: Context, lat: Double, lng: Double): City {
        var best: City? = null
        var bestD = Double.MAX_VALUE
        for (c in load(ctx)) {
            for (cl in c.cities) {
                val d = haversine(lat, lng, cl.lat, cl.lng)
                if (d < bestD) { bestD = d; best = toCity(c, cl) }
            }
        }
        return best ?: defaultCity(ctx)
    }

    private fun haversine(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val R = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
            Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
            Math.sin(dLon / 2) * Math.sin(dLon / 2)
        return 2 * R * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a))
    }
}
