package com.ultratv.tv.nativeapp.data.weather

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/** Cidade da previsão. Só o ponto aproximado (duas casas decimais, cerca de 1 km) sai do aparelho, e só para o serviço do tempo. */
data class Place(val name: String, val region: String?, val lat: Double, val lon: Double) {
    val label: String get() = listOfNotNull(name, region?.takeIf { it.isNotBlank() && it != name }).joinToString(", ")

    fun encode(): String = JSONObject().put("n", name).put("r", region ?: "").put("a", lat).put("o", lon).toString()

    companion object {
        fun decode(raw: String): Place? = if (raw.isBlank()) null else runCatching {
            val o = JSONObject(raw)
            of(o.getString("n"), o.optString("r"), o.getDouble("a"), o.getDouble("o"))
        }.getOrNull()

        internal fun of(name: String?, region: String?, lat: Double, lon: Double): Place? =
            if (name.isNullOrBlank() || lat.isNaN() || lon.isNaN() || lat !in -90.0..90.0 || lon !in -180.0..180.0) null
            else Place(name.trim(), region?.trim()?.takeIf { it.isNotEmpty() }, lat, lon)
    }
}

enum class Sky {
    CLEAR, FEW_CLOUDS, CLOUDY, FOG, DRIZZLE, RAIN, SNOW, STORM;

    companion object {
        /** Código da Organização Meteorológica Mundial, como o Open-Meteo responde. */
        fun of(code: Int): Sky = when (code) {
            0 -> CLEAR
            1, 2 -> FEW_CLOUDS
            3 -> CLOUDY
            45, 48 -> FOG
            in 51..57 -> DRIZZLE
            in 61..67, in 80..82 -> RAIN
            in 71..77, 85, 86 -> SNOW
            in 95..99 -> STORM
            else -> CLOUDY
        }
    }
}

data class HourWeather(val atMs: Long, val temp: Int, val sky: Sky, val day: Boolean)
data class Weather(val temp: Int, val sky: Sky, val day: Boolean, val max: Int?, val min: Int?, val rain: Int?, val hours: List<HourWeather>)

/** Leitura das respostas. Null ou vazio se o corpo não serve. */
object WeatherParser {
    fun forecast(json: String): Weather? = runCatching {
        val o = JSONObject(json)
        val now = o.getJSONObject("current")
        val h = o.optJSONObject("hourly")
        val hours = if (h == null) emptyList() else {
            val t = h.getJSONArray("time"); val temp = h.getJSONArray("temperature_2m"); val code = h.getJSONArray("weather_code"); val day = h.getJSONArray("is_day")
            (0 until t.length()).filter { !temp.isNull(it) && !code.isNull(it) }.map { HourWeather(t.getLong(it) * 1_000, round(temp.getDouble(it)), Sky.of(code.getInt(it)), day.optInt(it, 1) == 1) }
        }
        val d = o.optJSONObject("daily")
        fun first(k: String): Int? = d?.optJSONArray(k)?.takeIf { it.length() > 0 && !it.isNull(0) }?.let { round(it.getDouble(0)) }
        Weather(
            round(now.getDouble("temperature_2m")), Sky.of(now.getInt("weather_code")), now.optInt("is_day", 1) == 1,
            first("temperature_2m_max"), first("temperature_2m_min"), first("precipitation_probability_max"), hours,
        )
    }.getOrNull()

    /** Cinco horas, de três em três, a partir da próxima. */
    fun nextHours(w: Weather, nowMs: Long, count: Int = 5): List<HourWeather> {
        val ahead = w.hours.filter { it.atMs > nowMs }
        return ahead.filterIndexed { i, _ -> i % 3 == 0 }.take(count)
    }

    fun cities(json: String): List<Place> = runCatching {
        val a = JSONObject(json).optJSONArray("results") ?: return emptyList()
        (0 until a.length()).mapNotNull { i ->
            val c = a.getJSONObject(i)
            val region = listOf(c.optString("admin1"), c.optString("country")).filter { it.isNotBlank() }.joinToString(", ")
            Place.of(c.optString("name"), region, c.optDouble("latitude"), c.optDouble("longitude"))
        }.distinctBy { it.label }
    }.getOrDefault(emptyList())

    /** GeoJS: a cidade do provedor de internet. As coordenadas vêm como texto. */
    fun byConnection(json: String): Place? = runCatching {
        val o = JSONObject(json)
        Place.of(o.optString("city"), o.optString("region"), o.getString("latitude").toDouble(), o.getString("longitude").toDouble())
    }.getOrNull()

    private fun round(v: Double): Int = Math.round(v).toInt()
}

/**
 * Tempo do descanso de tela. Previsão e busca de cidade: Open-Meteo (sem conta nem chave). Cidade pela conexão: GeoJS, chamado só depois
 * que a pessoa permite. O Fire TV não tem serviço de localização, então a permissão do Android não devolveria nada nele.
 */
@Singleton
class WeatherRepository internal constructor(okHttp: OkHttpClient, private val forecast: String, private val geocoding: String, private val connection: String) {
    @Inject constructor(okHttp: OkHttpClient) : this(okHttp, "https://api.open-meteo.com/v1/forecast", "https://geocoding-api.open-meteo.com/v1/search", "https://get.geojs.io/v1/ip/geo.json")

    private val http = okHttp.newBuilder().callTimeout(15, TimeUnit.SECONDS).build()
    private class Saved(val key: String, val at: Long, val weather: Weather)
    @Volatile private var saved: Saved? = null

    /** A de meia hora atrás ainda vale; sem internet, a de até três horas; depois disso, nada. */
    suspend fun weather(p: Place, nowMs: Long = System.currentTimeMillis()): Weather? {
        val key = "${coord(p.lat)},${coord(p.lon)}"
        val old = saved?.takeIf { it.key == key }
        if (old != null && nowMs - old.at in 0 until FRESH_MS) return old.weather
        val url = forecast.toHttpUrl().newBuilder()
            .addQueryParameter("latitude", coord(p.lat)).addQueryParameter("longitude", coord(p.lon))
            .addQueryParameter("current", "temperature_2m,weather_code,is_day").addQueryParameter("hourly", "temperature_2m,weather_code,is_day")
            .addQueryParameter("daily", "temperature_2m_max,temperature_2m_min,precipitation_probability_max")
            .addQueryParameter("timezone", "auto").addQueryParameter("timeformat", "unixtime").addQueryParameter("forecast_days", "2").addQueryParameter("forecast_hours", "18").build()
        val got = get(url.toString())?.let(WeatherParser::forecast) ?: return old?.takeIf { nowMs - it.at in 0 until STALE_MS }?.weather
        saved = Saved(key, nowMs, got)
        return got
    }

    /** Null: a busca falhou; vazio: nenhuma cidade com esse nome. */
    suspend fun search(name: String, lang: String): List<Place>? =
        get(geocoding.toHttpUrl().newBuilder().addQueryParameter("name", name.trim()).addQueryParameter("count", "6").addQueryParameter("language", lang).addQueryParameter("format", "json").build().toString())
            ?.let(WeatherParser::cities)

    suspend fun byConnection(): Place? = get(connection)?.let(WeatherParser::byConnection)

    private suspend fun get(url: String): String? = withContext(Dispatchers.IO) {
        try {
            http.newCall(Request.Builder().url(url).build()).execute().use { r -> if (r.isSuccessful) r.body?.string() else null }
        } catch (e: java.io.IOException) { null }
    }

    private fun coord(v: Double) = String.format(Locale.ROOT, "%.2f", v)

    private companion object { const val FRESH_MS = 30 * 60_000L; const val STALE_MS = 3 * 3_600_000L }
}
