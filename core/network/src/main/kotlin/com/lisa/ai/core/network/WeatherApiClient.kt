package com.lisa.ai.core.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder

data class WeatherReport(
    val city: String,
    val country: String,
    val temperatureC: Double,
    val apparentTempC: Double,
    val humidityPercent: Int,
    val windKmh: Double,
    val condition: String
)

/**
 * Free, no-API-key real weather client powered by Open-Meteo geocoding + forecast APIs.
 */
class WeatherApiClient(
    private val httpClient: OkHttpClient = GeminiApiClient.defaultClient()
) {
    suspend fun getWeather(cityName: String): Result<WeatherReport> = withContext(Dispatchers.IO) {
        val cleanCity = cityName.trim()
        if (cleanCity.isEmpty()) return@withContext Result.failure(IllegalArgumentException("Enter a city name"))
        runCatching {
            val encoded = URLEncoder.encode(cleanCity, "UTF-8")
            val geoReq = Request.Builder()
                .url("https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=1&language=en&format=json")
                .get()
                .build()
            val (lat, lon, resolvedCity, country) = httpClient.newCall(geoReq).execute().use { res ->
                val body = res.body?.string().orEmpty()
                if (!res.isSuccessful) throw IOException("Geocoding failed (${res.code})")
                val results = JSONObject(body).optJSONArray("results")
                    ?: throw IOException("City '$cleanCity' not found.")
                if (results.length() == 0) throw IOException("City '$cleanCity' not found.")
                val first = results.getJSONObject(0)
                GeoPoint(
                    lat = first.getDouble("latitude"),
                    lon = first.getDouble("longitude"),
                    city = first.optString("name", cleanCity),
                    country = first.optString("country", "")
                )
            }

            val wxReq = Request.Builder()
                .url("https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m,relative_humidity_2m,apparent_temperature,weather_code,wind_speed_10m")
                .get()
                .build()
            httpClient.newCall(wxReq).execute().use { res ->
                val body = res.body?.string().orEmpty()
                if (!res.isSuccessful) throw IOException("Weather lookup failed (${res.code})")
                val current = JSONObject(body).getJSONObject("current")
                WeatherReport(
                    city = resolvedCity,
                    country = country,
                    temperatureC = current.getDouble("temperature_2m"),
                    apparentTempC = current.optDouble("apparent_temperature", current.getDouble("temperature_2m")),
                    humidityPercent = current.optInt("relative_humidity_2m", 0),
                    windKmh = current.optDouble("wind_speed_10m", 0.0),
                    condition = weatherCodeToText(current.optInt("weather_code", -1))
                )
            }
        }
    }

    private data class GeoPoint(val lat: Double, val lon: Double, val city: String, val country: String)

    private fun weatherCodeToText(code: Int): String = when (code) {
        0 -> "Clear sky"
        1, 2 -> "Partly cloudy"
        3 -> "Overcast"
        45, 48 -> "Foggy"
        51, 53, 55 -> "Drizzle"
        61, 63, 65 -> "Rain"
        71, 73, 75 -> "Snow"
        80, 81, 82 -> "Rain showers"
        95, 96, 99 -> "Thunderstorm"
        else -> "Variable weather"
    }
}
