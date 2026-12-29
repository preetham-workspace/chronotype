package com.example.widget

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import com.example.model.WeatherCache
import com.example.model.WorldCity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object WeatherAndCalendarProvider {

    fun hasCalendarPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CALENDAR
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun getNextCalendarEvent(context: Context): String? {
        if (!hasCalendarPermission(context)) return null
        return runCatching {
            val now = System.currentTimeMillis()
            val end = now + 48L * 60L * 60L * 1000L
            val uri = CalendarContract.Instances.CONTENT_URI.buildUpon().apply {
                appendPath(now.toString())
                appendPath(end.toString())
            }.build()
            val projection = arrayOf(
                CalendarContract.Instances.TITLE,
                CalendarContract.Instances.BEGIN,
                CalendarContract.Instances.ALL_DAY
            )
            context.contentResolver.query(
                uri,
                projection,
                null,
                null,
                "${CalendarContract.Instances.BEGIN} ASC"
            )?.use { cursor ->
                while (cursor.moveToNext()) {
                    val title = cursor.getString(0)?.trim().orEmpty()
                    val begin = cursor.getLong(1)
                    val allDay = cursor.getInt(2) == 1
                    if (title.isNotEmpty()) {
                        val shortTitle = if (title.length > 18) title.take(17) + "…" else title
                        return@runCatching if (allDay) {
                            "ALL DAY $shortTitle"
                        } else {
                            val timeStr = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(begin))
                            "$timeStr $shortTitle"
                        }
                    }
                }
                null
            }
        }.getOrNull()
    }

    suspend fun fetchLiveWeather(city: WorldCity): WeatherCache? = withContext(Dispatchers.IO) {
        runCatching {
            val urlStr = "https://api.open-meteo.com/v1/forecast" +
                "?latitude=${city.lat}&longitude=${city.lon}" +
                "&current=temperature_2m,weather_code&timezone=auto"
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = 6_000
                readTimeout = 6_000
                requestMethod = "GET"
            }
            try {
                if (conn.responseCode !in 200..299) return@runCatching null
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val root = JSONObject(body)
                val current = root.optJSONObject("current") ?: return@runCatching null
                val tempCDouble = current.optDouble("temperature_2m", Double.NaN)
                if (tempCDouble.isNaN()) return@runCatching null
                val tempC = Math.round(tempCDouble).toInt()
                val tempF = Math.round(tempCDouble * 9.0 / 5.0 + 32.0).toInt()
                val code = current.optInt("weather_code", -1)
                WeatherCache(
                    cityId = city.id,
                    cityCode = city.code,
                    tempC = tempC,
                    tempF = tempF,
                    condition = wmoCodeToShortLabel(code),
                    updatedAtMillis = System.currentTimeMillis()
                )
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }

    private fun wmoCodeToShortLabel(code: Int): String = when (code) {
        0 -> "CLR"
        1, 2 -> "PTL"
        3 -> "OVC"
        45, 48 -> "FOG"
        51, 53, 55, 56, 57 -> "DRZ"
        61, 63, 65, 66, 67, 80, 81, 82 -> "RN"
        71, 73, 75, 77, 85, 86 -> "SNW"
        95, 96, 99 -> "STM"
        else -> "WTH"
    }
}
