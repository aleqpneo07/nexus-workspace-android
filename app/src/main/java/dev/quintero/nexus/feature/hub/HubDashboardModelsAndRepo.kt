package dev.quintero.nexus.feature.hub

import android.content.Context
import android.content.SharedPreferences
import dev.quintero.nexus.core.util.DateTimeHelper
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit

data class HubWeatherSnapshot(
    val cityName: String = DEFAULT_CITY_NAME,
    val latitude: Double = DEFAULT_CITY_LAT,
    val longitude: Double = DEFAULT_CITY_LON,
    val temperatureC: Double? = null,
    val tempMaxC: Double? = null,
    val tempMinC: Double? = null,
    val rainProbabilityPct: Int? = null,
    val weatherCode: Int? = null,
    val conditionLabel: String = "Sin conexión",
    val fetchedAtMillis: Long = 0L,
    val isError: Boolean = false
) {
    companion object {
        const val DEFAULT_CITY_NAME = "Huelva"
        const val DEFAULT_CITY_LAT = 37.2614
        const val DEFAULT_CITY_LON = -6.9447
    }
}

data class HubHabitItem(
    val id: String,
    val title: String,
    val completedDateIso: String = ""
) {
    fun isCompletedOn(dateIso: String): Boolean = completedDateIso == dateIso
}

data class HubDashboardUiState(
    val weather: HubWeatherSnapshot = HubWeatherSnapshot(),
    val isLoadingWeather: Boolean = false,
    val habits: List<HubHabitItem> = emptyList(),
    val todayIso: String = DateTimeHelper.todayIso(),
    val habitsCompletedCount: Int = 0,
    val habitsTotalCount: Int = 0,
    val habitsProgressFraction: Float = 0f,
    val cityFeedback: String? = null
)

object OpenMeteoHelper {

    fun wmoCodeToSpanish(code: Int): String = when (code) {
        0 -> "Despejado"
        1, 2 -> "Poco nuboso"
        3 -> "Nublado"
        45, 48 -> "Niebla"
        in 51..57 -> "Llovizna"
        in 61..67 -> "Lluvia"
        in 71..77, 85, 86 -> "Nieve"
        in 80..82 -> "Chubascos"
        in 95..99 -> "Tormenta"
        else -> "Variable"
    }

    fun parseForecastJson(
        rawJson: String,
        cityName: String,
        lat: Double,
        lon: Double,
        nowMillis: Long = System.currentTimeMillis()
    ): HubWeatherSnapshot? {
        return runCatching {
            val root = JSONObject(rawJson)
            val current = root.optJSONObject("current") ?: return null
            if (!current.has("temperature_2m") || current.isNull("temperature_2m")) return null

            val tempC = current.getDouble("temperature_2m")
            val weatherCode = if (current.has("weather_code") && !current.isNull("weather_code")) {
                current.getInt("weather_code")
            } else {
                0
            }

            val daily = root.optJSONObject("daily")
            val tempMax = daily?.optJSONArray("temperature_2m_max")
                ?.takeIf { it.length() > 0 && !it.isNull(0) }
                ?.optDouble(0)
            val tempMin = daily?.optJSONArray("temperature_2m_min")
                ?.takeIf { it.length() > 0 && !it.isNull(0) }
                ?.optDouble(0)
            val rainProb = daily?.optJSONArray("precipitation_probability_max")
                ?.takeIf { it.length() > 0 && !it.isNull(0) }
                ?.optInt(0)

            HubWeatherSnapshot(
                cityName = cityName,
                latitude = lat,
                longitude = lon,
                temperatureC = tempC,
                tempMaxC = tempMax,
                tempMinC = tempMin,
                rainProbabilityPct = rainProb,
                weatherCode = weatherCode,
                conditionLabel = wmoCodeToSpanish(weatherCode),
                fetchedAtMillis = nowMillis,
                isError = false
            )
        }.getOrNull()
    }

    fun parseGeocodingFirstMatch(rawJson: String): Triple<String, Double, Double>? {
        return runCatching {
            val root = JSONObject(rawJson)
            val results = root.optJSONArray("results") ?: return null
            if (results.length() == 0) return null
            val first = results.getJSONObject(0)
            val name = first.optString("name").trim()
            if (name.isBlank() || !first.has("latitude") || !first.has("longitude")) return null
            val lat = first.getDouble("latitude")
            val lon = first.getDouble("longitude")
            Triple(name, lat, lon)
        }.getOrNull()
    }
}

class HubDashboardRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .writeTimeout(5, TimeUnit.SECONDS)
        .build()

    fun loadCachedWeather(): HubWeatherSnapshot {
        val city = prefs.getString(KEY_CITY_NAME, null)?.takeIf { it.isNotBlank() }
            ?: HubWeatherSnapshot.DEFAULT_CITY_NAME
        val lat = Double.fromBits(prefs.getLong(KEY_CITY_LAT_BITS, HubWeatherSnapshot.DEFAULT_CITY_LAT.toBits()))
        val lon = Double.fromBits(prefs.getLong(KEY_CITY_LON_BITS, HubWeatherSnapshot.DEFAULT_CITY_LON.toBits()))
        val hasTemp = prefs.getBoolean(KEY_HAS_CACHED_TEMP, false)
        val tempC = if (hasTemp) Double.fromBits(prefs.getLong(KEY_TEMP_C_BITS, 0.0.toBits())) else null
        val maxC = if (prefs.getBoolean(KEY_HAS_TEMP_MAX, false)) Double.fromBits(prefs.getLong(KEY_TEMP_MAX_BITS, 0.0.toBits())) else null
        val minC = if (prefs.getBoolean(KEY_HAS_TEMP_MIN, false)) Double.fromBits(prefs.getLong(KEY_TEMP_MIN_BITS, 0.0.toBits())) else null
        val rainPct = if (prefs.contains(KEY_RAIN_PCT)) prefs.getInt(KEY_RAIN_PCT, 0) else null
        val code = if (prefs.contains(KEY_WEATHER_CODE)) prefs.getInt(KEY_WEATHER_CODE, 0) else null
        val condition = prefs.getString(KEY_CONDITION_LABEL, null)?.takeIf { it.isNotBlank() }
            ?: "Sin datos locales"
        val fetchedAt = prefs.getLong(KEY_FETCHED_AT_MILLIS, 0L)

        return HubWeatherSnapshot(
            cityName = city,
            latitude = lat,
            longitude = lon,
            temperatureC = tempC,
            tempMaxC = maxC,
            tempMinC = minC,
            rainProbabilityPct = rainPct,
            weatherCode = code,
            conditionLabel = condition,
            fetchedAtMillis = fetchedAt,
            isError = false
        )
    }

    fun isWeatherCacheFresh(snapshot: HubWeatherSnapshot, nowMillis: Long = System.currentTimeMillis()): Boolean {
        return snapshot.temperatureC != null &&
            snapshot.fetchedAtMillis > 0L &&
            (nowMillis - snapshot.fetchedAtMillis) < WEATHER_CACHE_TTL_MS
    }

    fun fetchWeatherForSavedCity(): Result<HubWeatherSnapshot> = runCatching {
        val current = loadCachedWeather()
        fetchWeather(current.cityName, current.latitude, current.longitude).getOrThrow()
    }

    fun updateCityAndFetchWeather(cityQuery: String): Result<HubWeatherSnapshot> = runCatching {
        val trimmed = cityQuery.trim()
        require(trimmed.isNotBlank()) { "Introduce el nombre de una ciudad" }

        val encoded = URLEncoder.encode(trimmed, "UTF-8")
        val geoUrl = "https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=1&language=es&format=json"
        val geoReq = Request.Builder().url(geoUrl).get().build()
        val geoBody = httpClient.newCall(geoReq).execute().use { resp ->
            if (!resp.isSuccessful) error("Error de geocodificación HTTP ${resp.code}")
            resp.body?.string().orEmpty()
        }

        val match = OpenMeteoHelper.parseGeocodingFirstMatch(geoBody)
            ?: error("No se encontró ninguna ciudad para \"$trimmed\"")

        saveCityCoords(match.first, match.second, match.third)
        fetchWeather(match.first, match.second, match.third).getOrThrow()
    }

    private fun fetchWeather(cityName: String, lat: Double, lon: Double): Result<HubWeatherSnapshot> = runCatching {
        val latStr = String.format(Locale.US, "%.4f", lat)
        val lonStr = String.format(Locale.US, "%.4f", lon)
        val url = "https://api.open-meteo.com/v1/forecast" +
            "?latitude=$latStr&longitude=$lonStr" +
            "&current=temperature_2m,weather_code" +
            "&daily=temperature_2m_max,temperature_2m_min,precipitation_probability_max" +
            "&timezone=auto&forecast_days=1"

        val req = Request.Builder().url(url).get().build()
        val body = httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("Clima HTTP ${resp.code}")
            resp.body?.string().orEmpty()
        }

        val snapshot = OpenMeteoHelper.parseForecastJson(
            rawJson = body,
            cityName = cityName,
            lat = lat,
            lon = lon,
            nowMillis = System.currentTimeMillis()
        ) ?: error("Respuesta meteorológica inválida")

        saveWeatherCache(snapshot)
        snapshot
    }

    private fun saveCityCoords(cityName: String, lat: Double, lon: Double) {
        prefs.edit()
            .putString(KEY_CITY_NAME, cityName)
            .putLong(KEY_CITY_LAT_BITS, lat.toBits())
            .putLong(KEY_CITY_LON_BITS, lon.toBits())
            .apply()
    }

    private fun saveWeatherCache(snapshot: HubWeatherSnapshot) {
        val editor = prefs.edit()
            .putString(KEY_CITY_NAME, snapshot.cityName)
            .putLong(KEY_CITY_LAT_BITS, snapshot.latitude.toBits())
            .putLong(KEY_CITY_LON_BITS, snapshot.longitude.toBits())
            .putString(KEY_CONDITION_LABEL, snapshot.conditionLabel)
            .putLong(KEY_FETCHED_AT_MILLIS, snapshot.fetchedAtMillis)

        if (snapshot.temperatureC != null) {
            editor.putBoolean(KEY_HAS_CACHED_TEMP, true)
            editor.putLong(KEY_TEMP_C_BITS, snapshot.temperatureC.toBits())
        }
        if (snapshot.tempMaxC != null) {
            editor.putBoolean(KEY_HAS_TEMP_MAX, true)
            editor.putLong(KEY_TEMP_MAX_BITS, snapshot.tempMaxC.toBits())
        } else {
            editor.putBoolean(KEY_HAS_TEMP_MAX, false)
        }
        if (snapshot.tempMinC != null) {
            editor.putBoolean(KEY_HAS_TEMP_MIN, true)
            editor.putLong(KEY_TEMP_MIN_BITS, snapshot.tempMinC.toBits())
        } else {
            editor.putBoolean(KEY_HAS_TEMP_MIN, false)
        }
        if (snapshot.rainProbabilityPct != null) {
            editor.putInt(KEY_RAIN_PCT, snapshot.rainProbabilityPct)
        } else {
            editor.remove(KEY_RAIN_PCT)
        }
        if (snapshot.weatherCode != null) {
            editor.putInt(KEY_WEATHER_CODE, snapshot.weatherCode)
        } else {
            editor.remove(KEY_WEATHER_CODE)
        }
        editor.apply()
    }

    fun loadHabits(): List<HubHabitItem> {
        if (!prefs.getBoolean(KEY_HABITS_SEEDED, false)) {
            val starters = starterHabits()
            saveHabitsInternal(starters)
            prefs.edit().putBoolean(KEY_HABITS_SEEDED, true).apply()
            return starters
        }
        val raw = prefs.getString(KEY_HABITS_JSON, "[]").orEmpty()
        return parseHabitsJson(raw)
    }

    fun toggleHabit(habitId: String, dateIso: String = DateTimeHelper.todayIso()): List<HubHabitItem> {
        val current = loadHabits()
        val updated = current.map { item ->
            if (item.id == habitId) {
                val nextDate = if (item.isCompletedOn(dateIso)) "" else dateIso
                item.copy(completedDateIso = nextDate)
            } else {
                item
            }
        }
        saveHabitsInternal(updated)
        return updated
    }

    fun addHabit(title: String): List<HubHabitItem> {
        val clean = title.trim()
        if (clean.isBlank()) return loadHabits()
        val current = loadHabits()
        val updated = current + HubHabitItem(
            id = "habit-${UUID.randomUUID().toString().take(8)}",
            title = clean,
            completedDateIso = ""
        )
        saveHabitsInternal(updated)
        return updated
    }

    fun deleteHabit(habitId: String): List<HubHabitItem> {
        val current = loadHabits()
        val updated = current.filterNot { it.id == habitId }
        saveHabitsInternal(updated)
        return updated
    }

    private fun saveHabitsInternal(habits: List<HubHabitItem>) {
        val arr = JSONArray()
        habits.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("title", item.title)
                    put("completedDateIso", item.completedDateIso)
                }
            )
        }
        prefs.edit()
            .putString(KEY_HABITS_JSON, arr.toString())
            .putBoolean(KEY_HABITS_SEEDED, true)
            .apply()
    }

    private fun parseHabitsJson(raw: String): List<HubHabitItem> = runCatching {
        val arr = JSONArray(raw)
        val out = mutableListOf<HubHabitItem>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val id = obj.optString("id").trim()
            val title = obj.optString("title").trim()
            val completedDate = obj.optString("completedDateIso").trim()
            if (id.isNotBlank() && title.isNotBlank()) {
                out += HubHabitItem(id = id, title = title, completedDateIso = completedDate)
            }
        }
        out
    }.getOrElse { emptyList() }

    companion object {
        private const val PREFS_NAME = "nexus_hub_dashboard_prefs"
        private const val KEY_CITY_NAME = "weather_city_name"
        private const val KEY_CITY_LAT_BITS = "weather_city_lat_bits"
        private const val KEY_CITY_LON_BITS = "weather_city_lon_bits"
        private const val KEY_HAS_CACHED_TEMP = "weather_has_temp"
        private const val KEY_TEMP_C_BITS = "weather_temp_c_bits"
        private const val KEY_HAS_TEMP_MAX = "weather_has_max"
        private const val KEY_TEMP_MAX_BITS = "weather_temp_max_bits"
        private const val KEY_HAS_TEMP_MIN = "weather_has_min"
        private const val KEY_TEMP_MIN_BITS = "weather_temp_min_bits"
        private const val KEY_RAIN_PCT = "weather_rain_pct"
        private const val KEY_WEATHER_CODE = "weather_code"
        private const val KEY_CONDITION_LABEL = "weather_condition"
        private const val KEY_FETCHED_AT_MILLIS = "weather_fetched_at"

        private const val KEY_HABITS_JSON = "daily_habits_json"
        private const val KEY_HABITS_SEEDED = "daily_habits_seeded_v1"

        private const val WEATHER_CACHE_TTL_MS = 30L * 60L * 1000L

        fun starterHabits(): List<HubHabitItem> = listOf(
            HubHabitItem(id = "habit-water", title = "Agua 2.5L"),
            HubHabitItem(id = "habit-creatine", title = "Creatina"),
            HubHabitItem(id = "habit-study", title = "Repaso 30m")
        )
    }
}
