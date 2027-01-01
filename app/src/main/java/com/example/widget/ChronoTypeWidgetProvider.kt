package com.example.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.WidgetPreferencesRepository
import com.example.model.CuratedPresets
import com.example.model.WidgetSizeKind
import com.example.model.WidgetTapAction
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Calendar
import java.util.concurrent.atomic.AtomicBoolean

const val ACTION_REFRESH_CLOCK_WIDGET = "com.example.action.REFRESH_CLOCK_WIDGET"
const val ACTION_MINUTE_TICK_CLOCK_WIDGET = "com.example.action.MINUTE_TICK_CLOCK_WIDGET"
const val ACTION_CYCLE_FAVORITE_WIDGET = "com.example.action.CYCLE_FAVORITE_WIDGET"
const val EXTRA_TARGET_WIDGET_ID = "extra_target_widget_id"

data class PinnedWidgetInfo(
    val appWidgetId: Int,
    val sizeKind: WidgetSizeKind
) {
    val isCompact: Boolean get() = sizeKind == WidgetSizeKind.COMPACT
}

object WidgetUpdater {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val wakeReceiverRegistered = AtomicBoolean(false)

    private val KNOWN_CLOCK_PACKAGES = listOf(
        "com.google.android.deskclock",
        "com.sec.android.app.clockpackage",
        "com.coloros.alarmclock",
        "com.oplus.alarmclock",
        "com.oneplus.deskclock",
        "com.android.deskclock",
        "com.miui.clock",
        "com.vivo.deskclock"
    )

    private val KNOWN_CALENDAR_PACKAGES = listOf(
        "com.google.android.calendar",
        "com.samsung.android.calendar",
        "com.coloros.calendar",
        "com.oneplus.calendar",
        "com.android.calendar"
    )

    private val wakeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_SCREEN_ON,
                Intent.ACTION_USER_PRESENT -> syncAll(context)
            }
        }
    }

    /**
     * Dynamically registers ACTION_SCREEN_ON / ACTION_USER_PRESENT on the application context so
     * pinned widgets catch up immediately when the device wakes or unlocks while the process lives.
     */
    fun registerScreenWakeReceiver(context: Context) {
        if (!wakeReceiverRegistered.compareAndSet(false, true)) return
        val appContext = context.applicationContext
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        runCatching {
            ContextCompat.registerReceiver(
                appContext,
                wakeReceiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
        }.onFailure {
            wakeReceiverRegistered.set(false)
        }
    }

    fun getPinnedWidgets(context: Context): List<PinnedWidgetInfo> {
        val manager = AppWidgetManager.getInstance(context.applicationContext)
        val wide = manager.getAppWidgetIds(ComponentName(context, ChronoTypeWidgetProvider::class.java))
            .map { PinnedWidgetInfo(it, WidgetSizeKind.WIDE) }
        val square = manager.getAppWidgetIds(ComponentName(context, ChronoTypeSquareWidgetProvider::class.java))
            .map { PinnedWidgetInfo(it, WidgetSizeKind.SQUARE) }
        val slim = manager.getAppWidgetIds(ComponentName(context, ChronoTypeSlimWidgetProvider::class.java))
            .map { PinnedWidgetInfo(it, WidgetSizeKind.SLIM) }
        val compact = manager.getAppWidgetIds(ComponentName(context, ChronoTypeCompactWidgetProvider::class.java))
            .map { PinnedWidgetInfo(it, WidgetSizeKind.COMPACT) }
        return wide + square + slim + compact
    }

    fun isSystemDarkMode(context: Context): Boolean {
        val mode = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        return mode == Configuration.UI_MODE_NIGHT_YES
    }

    fun syncAll(context: Context, onComplete: (() -> Unit)? = null) {
        val appContext = context.applicationContext
        registerScreenWakeReceiver(appContext)
        val manager = AppWidgetManager.getInstance(appContext)
        val pinned = getPinnedWidgets(appContext)
        if (pinned.isEmpty()) {
            onComplete?.invoke()
            return
        }

        scope.launch {
            try {
                withTimeoutOrNull(8_000L) {
                    val repo = WidgetPreferencesRepository(appContext)
                    val density = appContext.resources.displayMetrics.density
                    val isDark = isSystemDarkMode(appContext)
                    var weatherCache = repo.getWeatherCache()

                    // Refresh live weather if enabled on any widget and cache is stale (> 30 min)
                    val firstWeatherCfg = pinned.firstNotNullOfOrNull { info ->
                        repo.getCurrentConfig(info.appWidgetId).takeIf { it.showWeather }
                    }
                    if (firstWeatherCfg != null) {
                        val now = System.currentTimeMillis()
                        val stale = weatherCache == null ||
                            weatherCache.cityId != firstWeatherCfg.weatherCityId ||
                            (now - weatherCache.updatedAtMillis) > 30L * 60L * 1000L
                        if (stale) {
                            val fresh = WeatherAndCalendarProvider.fetchLiveWeather(firstWeatherCfg.weatherCity)
                            if (fresh != null) {
                                repo.saveWeatherCache(fresh)
                                weatherCache = fresh
                            }
                        }
                    }

                    pinned.forEach { info ->
                        val rawConfig = repo.getCurrentConfig(info.appWidgetId)
                        val config = rawConfig.resolveForSystemTheme(isDark)
                        val options = manager.getAppWidgetOptions(info.appWidgetId)
                        val wDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH).takeIf { it > 0 } ?: info.sizeKind.defaultW
                        val hDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT).takeIf { it > 0 } ?: info.sizeKind.defaultH
                        val isCompactLike = info.sizeKind == WidgetSizeKind.COMPACT || info.sizeKind == WidgetSizeKind.SLIM
                        val bitmap = ClockBitmapRenderer.render(
                            context = appContext,
                            config = config,
                            widthPx = (wDp * density).toInt(),
                            heightPx = (hDp * density).toInt(),
                            compact = isCompactLike,
                            weatherCache = weatherCache
                        )
                        val views = buildRemoteViews(appContext, bitmap, info.appWidgetId, rawConfig.tapAction)
                        manager.updateAppWidget(info.appWidgetId, views)
                    }
                }
            } finally {
                scheduleNextMinuteTick(appContext)
                onComplete?.invoke()
            }
        }
    }

    fun cycleFavoriteOnWidget(context: Context, widgetId: Int, onComplete: (() -> Unit)? = null) {
        val appContext = context.applicationContext
        scope.launch {
            val repo = WidgetPreferencesRepository(appContext)
            val favIds = repo.getFavoritePresetIds()
            val allPresets = repo.getSavedPresetsSnapshot() + CuratedPresets.builtIn
            val favPresets = allPresets.filter { it.id in favIds }.ifEmpty { CuratedPresets.builtIn.take(5) }
            val current = repo.getCurrentConfig(widgetId)
            val currentIdx = favPresets.indexOfFirst {
                it.config.fontId == current.fontId && it.config.layout == current.layout
            }
            val nextPreset = favPresets[(currentIdx + 1) % favPresets.size]
            val bgOverrides = repo.getPresetBackgroundsSnapshot()
            val nextConfig = nextPreset.resolveConfig(bgOverrides[nextPreset.id])
                .copy(tapAction = WidgetTapAction.CYCLE_FAVORITE)
            repo.saveConfig(nextConfig, widgetId)
            syncAll(appContext, onComplete)
        }
    }

    fun cleanupDeleted(context: Context, deletedIds: IntArray) {
        val appContext = context.applicationContext
        scope.launch {
            val repo = WidgetPreferencesRepository(appContext)
            deletedIds.forEach { repo.removeWidgetConfig(it) }
        }
    }

    fun requestPinWidget(context: Context, sizeKind: WidgetSizeKind = WidgetSizeKind.WIDE): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        val manager = AppWidgetManager.getInstance(context)
        if (!manager.isRequestPinAppWidgetSupported) return false
        val cls = when (sizeKind) {
            WidgetSizeKind.WIDE -> ChronoTypeWidgetProvider::class.java
            WidgetSizeKind.SQUARE -> ChronoTypeSquareWidgetProvider::class.java
            WidgetSizeKind.SLIM -> ChronoTypeSlimWidgetProvider::class.java
            WidgetSizeKind.COMPACT -> ChronoTypeCompactWidgetProvider::class.java
        }
        return manager.requestPinAppWidget(ComponentName(context, cls), null, null)
    }

    fun scheduleNextMinuteTick(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, ChronoTypeWidgetProvider::class.java).apply {
            action = ACTION_MINUTE_TICK_CLOCK_WIDGET
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            10042,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val now = System.currentTimeMillis()
        val cal = Calendar.getInstance().apply {
            timeInMillis = now
            add(Calendar.MINUTE, 1)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 150)
        }
        val triggerAt = maxOf(cal.timeInMillis, now + 1_000L)
        val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            runCatching { alarmManager.canScheduleExactAlarms() }.getOrDefault(false)
        runCatching {
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAt,
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAt,
                    pendingIntent
                )
            }
        }.onFailure {
            runCatching {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAt,
                    pendingIntent
                )
            }
        }
    }

    fun cancelMinuteTick(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, ChronoTypeWidgetProvider::class.java).apply {
            action = ACTION_MINUTE_TICK_CLOCK_WIDGET
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            10042,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        ) ?: return
        alarmManager.cancel(pendingIntent)
    }

    private fun resolveFirstLaunchable(context: Context, candidates: List<Intent>): Intent? {
        val pm = context.packageManager
        return candidates.firstOrNull { candidate ->
            val info = candidate.resolveActivityInfo(pm, 0) ?: return@firstOrNull false
            if (!info.exported || !info.enabled) return@firstOrNull false
            val requiredPerm = info.permission
            requiredPerm.isNullOrEmpty() ||
                ContextCompat.checkSelfPermission(context, requiredPerm) == PackageManager.PERMISSION_GRANTED
        }
    }

    private fun resolveClockIntent(context: Context, widgetId: Int): Intent {
        val pm = context.packageManager
        // Prefer the full Clock app launcher so users get all tabs (Alarm, World Clock, Stopwatch, Timer)
        // instead of Samsung's minimal AlarmCTSHandleActivity view.
        for (pkg in KNOWN_CLOCK_PACKAGES) {
            pm.getLaunchIntentForPackage(pkg)?.let {
                return it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
        }
        val implicitCandidates = buildList {
            add(Intent(AlarmClock.ACTION_SHOW_ALARMS))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                add(Intent(AlarmClock.ACTION_SHOW_TIMERS))
            }
            add(Intent(AlarmClock.ACTION_SET_ALARM))
        }
        resolveFirstLaunchable(context, implicitCandidates)?.let {
            return it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        return Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("widget_id", widgetId)
        }
    }

    private fun resolveCalendarIntent(context: Context, widgetId: Int): Intent {
        val pm = context.packageManager
        val nowMillis = System.currentTimeMillis()
        val implicitCandidates = listOf(
            Intent(Intent.ACTION_VIEW).apply {
                data = CalendarContract.CONTENT_URI.buildUpon()
                    .appendPath("time")
                    .appendPath(nowMillis.toString())
                    .build()
            },
            Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALENDAR)
        )
        resolveFirstLaunchable(context, implicitCandidates)?.let {
            return it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        for (pkg in KNOWN_CALENDAR_PACKAGES) {
            pm.getLaunchIntentForPackage(pkg)?.let {
                return it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
        }
        return Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("widget_id", widgetId)
        }
    }

    private fun buildRemoteViews(
        context: Context,
        bitmap: android.graphics.Bitmap,
        widgetId: Int,
        tapAction: WidgetTapAction
    ): RemoteViews {
        val pendingIntent = when (tapAction) {
            WidgetTapAction.OPEN_STUDIO -> {
                val intent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra("widget_id", widgetId)
                }
                PendingIntent.getActivity(context, 2000 + widgetId, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            }
            WidgetTapAction.OPEN_CLOCK -> {
                val intent = resolveClockIntent(context, widgetId)
                PendingIntent.getActivity(context, 3000 + widgetId, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            }
            WidgetTapAction.OPEN_CALENDAR -> {
                val intent = resolveCalendarIntent(context, widgetId)
                PendingIntent.getActivity(context, 4000 + widgetId, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            }
            WidgetTapAction.CYCLE_FAVORITE -> {
                val intent = Intent(context, ChronoTypeWidgetProvider::class.java).apply {
                    action = ACTION_CYCLE_FAVORITE_WIDGET
                    putExtra(EXTRA_TARGET_WIDGET_ID, widgetId)
                }
                PendingIntent.getBroadcast(context, 6000 + widgetId, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            }
            WidgetTapAction.REFRESH_ONLY -> {
                val intent = Intent(context, ChronoTypeWidgetProvider::class.java).apply {
                    action = ACTION_REFRESH_CLOCK_WIDGET
                }
                PendingIntent.getBroadcast(context, 5000 + widgetId, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            }
        }

        return RemoteViews(context.packageName, R.layout.widget_chronotype).apply {
            setImageViewBitmap(R.id.widget_clock_image, bitmap)
            setOnClickPendingIntent(R.id.widget_root, pendingIntent)
            setOnClickPendingIntent(R.id.widget_clock_image, pendingIntent)
        }
    }
}

abstract class BaseChronoWidgetProvider : AppWidgetProvider() {
    override fun onEnabled(context: Context) {
        WidgetUpdater.registerScreenWakeReceiver(context)
        WidgetUpdater.scheduleNextMinuteTick(context)
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pendingResult = runCatching { goAsync() }.getOrNull()
        WidgetUpdater.syncAll(context) { pendingResult?.finish() }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        WidgetUpdater.cleanupDeleted(context, appWidgetIds)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        val pendingResult = runCatching { goAsync() }.getOrNull()
        WidgetUpdater.syncAll(context) { pendingResult?.finish() }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_CYCLE_FAVORITE_WIDGET -> {
                val pendingResult = runCatching { goAsync() }.getOrNull()
                val wId = intent.getIntExtra(EXTRA_TARGET_WIDGET_ID, -1)
                if (wId > 0) {
                    WidgetUpdater.cycleFavoriteOnWidget(context, wId) { pendingResult?.finish() }
                } else {
                    WidgetUpdater.syncAll(context) { pendingResult?.finish() }
                }
            }
            Intent.ACTION_BOOT_COMPLETED,
            "android.intent.action.QUICKBOOT_POWERON",
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_LOCALE_CHANGED,
            Intent.ACTION_CONFIGURATION_CHANGED,
            ACTION_REFRESH_CLOCK_WIDGET,
            ACTION_MINUTE_TICK_CLOCK_WIDGET -> {
                val pendingResult = runCatching { goAsync() }.getOrNull()
                WidgetUpdater.syncAll(context) { pendingResult?.finish() }
            }
        }
    }

    override fun onDisabled(context: Context) {
        if (WidgetUpdater.getPinnedWidgets(context).isEmpty()) {
            WidgetUpdater.cancelMinuteTick(context)
        }
    }
}

class ChronoTypeWidgetProvider : BaseChronoWidgetProvider()
class ChronoTypeSquareWidgetProvider : BaseChronoWidgetProvider()
class ChronoTypeSlimWidgetProvider : BaseChronoWidgetProvider()
class ChronoTypeCompactWidgetProvider : BaseChronoWidgetProvider()
