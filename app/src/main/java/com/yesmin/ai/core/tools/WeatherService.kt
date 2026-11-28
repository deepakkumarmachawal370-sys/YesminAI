package com.yesmin.ai.core.tools

import android.net.Uri
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * Current weather from Open-Meteo. It is free and needs no API key.
 * Only the city name is sent.
 */
object WeatherService {

    suspend fun forCity(city: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val geo = getJson(
                "https://geocoding-api.open-meteo.com/v1/search?name=${Uri.encode(city)}&count=1&language=en&format=json"
            )
            val place = geo.optJSONArray("results")?.optJSONObject(0)
                ?: throw IllegalStateException("\"$city\" naam ki jagah nahi mili.")
            val lat = place.getDouble("latitude")
            val lon = place.getDouble("longitude")
            val label = listOf(place.optString("name"), place.optString("country"))
                .filter { it.isNotBlank() }
                .joinToString(", ")

            val forecast = getJson(
                "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
                    "&current=temperature_2m,weather_code,wind_speed_10m&timezone=auto"
            )
            val current = forecast.getJSONObject("current")
            val temp = current.getDouble("temperature_2m").roundToInt()
            val wind = current.getDouble("wind_speed_10m").roundToInt()
            val sky = describe(current.getInt("weather_code"))

            "$label mein abhi ${temp}°C, $sky. Hawa ${wind} km/h ki speed se."
        }
    }

    private fun describe(code: Int): String = when (code) {
        0 -> "saaf aasmaan"
        in 1..3 -> "thode baadal"
        45, 48 -> "kohra"
        in 51..67, in 80..82 -> "baarish"
        in 71..77 -> "barf"
        in 95..99 -> "toofan aur bijli"
        else -> "mausam code $code"
    }

    private fun getJson(url: String): JSONObject {
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = 15_000
            conn.readTimeout = 15_000
            conn.requestMethod = "GET"
            if (conn.responseCode !in 200..299) {
                throw IllegalStateException("Mausam service abhi available nahi hai.")
            }
            return JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
        } finally {
            conn.disconnect()
        }
    }
}

/** Detects weather requests like "Delhi ka mausam" or "mausam Mumbai". */
object WeatherCommand {

    private val patterns = listOf(
        Regex("^(.+?)\\s+ka mausam$", RegexOption.IGNORE_CASE),
        Regex("^mausam\\s+(.+)$", RegexOption.IGNORE_CASE),
        Regex("^weather\\s+(.+)$", RegexOption.IGNORE_CASE),
        Regex("^(.+?)\\s+ka weather$", RegexOption.IGNORE_CASE)
    )

    fun parse(text: String): String? {
        val trimmed = text.trim()
        for (pattern in patterns) {
            val match = pattern.find(trimmed) ?: continue
            return match.groupValues[1].trim().takeIf { it.isNotEmpty() }
        }
        return null
    }
}
