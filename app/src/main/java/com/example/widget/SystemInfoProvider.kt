package com.example.widget

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import com.example.model.ClockWidgetConfig
import com.example.model.WeatherCache
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object SystemInfoProvider {

    fun getBatteryInfo(context: Context): Pair<Int, Boolean>? {
        return runCatching {
            val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                ?: return null
            val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
            val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
            val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL
            if (level >= 0 && scale > 0) ((level * 100) / scale) to charging else null
        }.getOrNull()
    }

    fun getBatteryPercent(context: Context): Int? = getBatteryInfo(context)?.first

    fun getNextAlarmText(context: Context): String? {
        return runCatching {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return null
            val info = alarmManager.nextAlarmClock ?: return null
            val fmt = SimpleDateFormat("EEE HH:mm", Locale.getDefault())
            fmt.format(Date(info.triggerTime))
        }.getOrNull()
    }

    fun getAutoGreeting(calendar: Calendar): String {
        return when (calendar.get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "Good Morning"
            in 12..16 -> "Good Afternoon"
            in 17..21 -> "Good Evening"
            else -> "Late Night"
        }
    }

    fun buildInfoLine(
        context: Context,
        config: ClockWidgetConfig,
        calendar: Calendar,
        weatherCache: WeatherCache? = null
    ): String {
        val segments = mutableListOf<String>()
        val manual = config.customGreeting.trim()
        if (manual.isNotEmpty()) {
            segments.add(manual)
        } else if (config.autoGreeting) {
            segments.add(getAutoGreeting(calendar))
        }
        if (config.showWeather && weatherCache != null) {
            segments.add(weatherCache.format(config.weatherFahrenheit))
        }
        if (config.showBattery) {
            val info = getBatteryInfo(context)
            if (info != null) {
                segments.add(if (info.second) "CHG ${info.first}%" else "BAT ${info.first}%")
            }
        }
        if (config.showNextAlarm) {
            val alarm = getNextAlarmText(context)
            if (alarm != null) segments.add("ALM $alarm")
        }
        if (config.showNextEvent) {
            val evt = WeatherAndCalendarProvider.getNextCalendarEvent(context)
            if (evt != null) segments.add("EVT $evt")
        }
        return segments.joinToString(config.metaDivider.glyph).let {
            if (config.uppercaseDate) it.uppercase(Locale.getDefault()) else it
        }
    }

    fun formatWordTime(calendar: Calendar): Pair<String, String> {
        val ones = arrayOf(
            "TWELVE", "ONE", "TWO", "THREE", "FOUR", "FIVE", "SIX",
            "SEVEN", "EIGHT", "NINE", "TEN", "ELEVEN", "TWELVE",
            "THIRTEEN", "FOURTEEN", "FIFTEEN", "SIXTEEN", "SEVENTEEN",
            "EIGHTEEN", "NINETEEN"
        )
        val tens = arrayOf("", "", "TWENTY", "THIRTY", "FORTY", "FIFTY")

        val hour = calendar.get(Calendar.HOUR).let { if (it == 0) 12 else it }
        val minute = calendar.get(Calendar.MINUTE)
        val hourWord = ones[hour]
        val minuteWord = when {
            minute == 0 -> "O'CLOCK"
            minute < 10 -> "OH ${ones[minute]}"
            minute < 20 -> ones[minute]
            else -> {
                val t = tens[minute / 10]
                val o = minute % 10
                if (o == 0) t else "$t ${ones[o]}"
            }
        }
        return hourWord to minuteWord
    }

    fun toRomanNumeral(value: Int): String {
        if (value <= 0) return "O"
        val map = listOf(
            50 to "L", 40 to "XL", 10 to "X", 9 to "IX",
            5 to "V", 4 to "IV", 1 to "I"
        )
        var n = value
        val sb = StringBuilder()
        for ((num, sym) in map) {
            while (n >= num) {
                sb.append(sym)
                n -= num
            }
        }
        return sb.toString()
    }

    fun dayProgressPercent(calendar: Calendar): Float {
        val minutes = calendar.get(Calendar.HOUR_OF_DAY) * 60f +
            calendar.get(Calendar.MINUTE) +
            calendar.get(Calendar.SECOND) / 60f
        return (minutes / 1440f).coerceIn(0f, 1f)
    }

    fun minuteProgressFraction(calendar: Calendar): Float {
        return (calendar.get(Calendar.SECOND) / 60f).coerceIn(0f, 1f)
    }
}
