package com.example.model

import java.util.Calendar
import java.util.TimeZone

enum class DateFormatStyle(val id: String, val label: String) {
    WEEKDAY_MONTH_DAY("weekday_month_day", "MON · DEC 28"),
    DAY_MONTH("day_month", "28 DEC"),
    NUMERIC_US("numeric_us", "12/28/2026"),
    ISO("iso", "2026-12-28"),
    WEEK_NUM("week_num", "WEEK 52"),
    DAY_OF_YEAR("day_of_year", "DAY 362")
}

enum class MetaDivider(val id: String, val label: String, val glyph: String) {
    DOT("dot", "·", "  ·  "),
    SLASH("slash", "/", "  /  "),
    PIPE("pipe", "|", "  |  "),
    DASH("dash", "—", "  —  ")
}

enum class BackdropTexture(val id: String, val label: String) {
    NONE("none", "Clean"),
    GRAIN("grain", "Grain"),
    DOT_GRID("dot_grid", "Dot Grid"),
    SCANLINES("scanlines", "Scanlines")
}

enum class PresetMood(val id: String, val label: String) {
    ALL("all", "ALL"),
    MINIMAL("minimal", "MINIMAL"),
    RETRO("retro", "RETRO"),
    EDITORIAL("editorial", "EDITORIAL"),
    DESK("desk", "DESK")
}

enum class WidgetSizeKind(val code: String, val label: String, val defaultW: Int, val defaultH: Int) {
    WIDE("4×2", "Full Resizable", 320, 140),
    SQUARE("2×2", "Square Dial", 160, 160),
    SLIM("4×1", "Slim Ribbon", 320, 68),
    COMPACT("2×1", "Compact Pill", 180, 68)
}

data class WeatherCache(
    val cityId: String,
    val cityCode: String,
    val tempC: Int,
    val tempF: Int,
    val condition: String,
    val updatedAtMillis: Long
) {
    fun format(useFahrenheit: Boolean): String =
        if (useFahrenheit) "$cityCode $tempF°F $condition" else "$cityCode $tempC°C $condition"
}

data class WorldCity(
    val id: String,
    val code: String,
    val name: String,
    val timezoneId: String,
    val lat: Double,
    val lon: Double
)

object WorldCityCatalog {
    val cities: List<WorldCity> = listOf(
        WorldCity("london", "LON", "London", "Europe/London", 51.5072, -0.1276),
        WorldCity("nyc", "NYC", "New York", "America/New_York", 40.7128, -74.0060),
        WorldCity("tokyo", "TYO", "Tokyo", "Asia/Tokyo", 35.6762, 139.6503),
        WorldCity("paris", "PAR", "Paris", "Europe/Paris", 48.8566, 2.3522),
        WorldCity("dubai", "DXB", "Dubai", "Asia/Dubai", 25.2048, 55.2708),
        WorldCity("singapore", "SIN", "Singapore", "Asia/Singapore", 1.3521, 103.8198),
        WorldCity("sydney", "SYD", "Sydney", "Australia/Sydney", -33.8688, 151.2093),
        WorldCity("lax", "LAX", "Los Angeles", "America/Los_Angeles", 34.0522, -118.2437),
        WorldCity("bengaluru", "BLR", "Bengaluru", "Asia/Kolkata", 12.9716, 77.5946),
        WorldCity("berlin", "BER", "Berlin", "Europe/Berlin", 52.5200, 13.4050),
        WorldCity("seoul", "SEL", "Seoul", "Asia/Seoul", 37.5665, 126.9780),
        WorldCity("toronto", "YYZ", "Toronto", "America/Toronto", 43.6532, -79.3832),
        WorldCity("hong_kong", "HKG", "Hong Kong", "Asia/Hong_Kong", 22.3193, 114.1694),
        WorldCity("zurich", "ZRH", "Zurich", "Europe/Zurich", 47.3769, 8.5417),
        WorldCity("auckland", "AKL", "Auckland", "Pacific/Auckland", -36.8485, 174.7633),
        WorldCity("sao_paulo", "GRU", "São Paulo", "America/Sao_Paulo", -23.5505, -46.6333)
    )

    fun getByTimezone(timezoneId: String): WorldCity =
        cities.firstOrNull { it.timezoneId == timezoneId } ?: cities.first()

    fun getById(id: String): WorldCity =
        cities.firstOrNull { it.id == id } ?: cities.first()

    fun offsetAndPeriodTag(timezoneId: String, nowMillis: Long): String {
        val localTz = TimeZone.getDefault()
        val remoteTz = TimeZone.getTimeZone(timezoneId)
        val diffHours = (remoteTz.getOffset(nowMillis) - localTz.getOffset(nowMillis)) / 3_600_000.0
        val sign = if (diffHours >= 0) "+" else ""
        val diffStr = if (diffHours % 1.0 == 0.0) {
            "${sign}${diffHours.toInt()}H"
        } else {
            String.format("%s%.1fH", sign, diffHours)
        }

        val remoteCal = Calendar.getInstance(remoteTz).apply { timeInMillis = nowMillis }
        val localCal = Calendar.getInstance(localTz).apply { timeInMillis = nowMillis }
        val hour = remoteCal.get(Calendar.HOUR_OF_DAY)
        val isDay = hour in 6..18
        val marker = if (isDay) "DAY" else "NGT"

        val localDay = localCal.get(Calendar.DAY_OF_YEAR)
        val remoteDay = remoteCal.get(Calendar.DAY_OF_YEAR)
        val dayDelta = when {
            remoteDay > localDay || (remoteCal.get(Calendar.YEAR) > localCal.get(Calendar.YEAR)) -> " +1D"
            remoteDay < localDay || (remoteCal.get(Calendar.YEAR) < localCal.get(Calendar.YEAR)) -> " -1D"
            else -> ""
        }
        return "$diffStr · $marker$dayDelta"
    }

    fun isDaytime(timezoneId: String, nowMillis: Long): Boolean {
        val cal = Calendar.getInstance(TimeZone.getTimeZone(timezoneId)).apply { timeInMillis = nowMillis }
        return cal.get(Calendar.HOUR_OF_DAY) in 6..18
    }
}
