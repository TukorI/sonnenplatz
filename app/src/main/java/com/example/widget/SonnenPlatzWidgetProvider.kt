package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.PreferencesRepository
import com.example.domain.DefaultCities
import com.example.domain.SolarEngine
import com.example.ui.LocaleHelper
import com.example.ui.localizedCardinalFull
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class SonnenPlatzWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        if (appWidgetIds.isEmpty()) return
        val appContext = context.applicationContext
        val pendingResult = goAsync()
        widgetScope.launch {
            try {
                for (widgetId in appWidgetIds) {
                    updateWidget(appContext, appWidgetManager, widgetId)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private val widgetScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        fun requestRefresh(context: Context) {
            val appContext = context.applicationContext
            widgetScope.launch {
                val manager = AppWidgetManager.getInstance(appContext)
                val ids = manager.getAppWidgetIds(
                    ComponentName(appContext, SonnenPlatzWidgetProvider::class.java)
                )
                if (ids.isEmpty()) return@launch
                for (id in ids) {
                    updateWidget(appContext, manager, id)
                }
            }
        }

        private suspend fun updateWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val localizedContext = LocaleHelper.wrapContextForWidget(context)
            val prefs = runCatching {
                PreferencesRepository(context.applicationContext).preferences.first()
            }.getOrNull()

            val city = DefaultCities.firstOrNull { it.id == prefs?.cityId } ?: DefaultCities.first()
            val lat = prefs?.customLatitude ?: city.latitude
            val lon = prefs?.customLongitude ?: city.longitude
            val az = prefs?.windowAzimuthDeg ?: 180.0
            val displayAz = ((az.roundToInt() % 360) + 360) % 360
            val hor = prefs?.horizonObstructionDeg ?: 14.0
            val overhang = prefs?.overhangElevationDeg ?: 90.0
            val skyline = prefs?.skylineProfile.orEmpty()

            val isLonCustom = kotlin.math.abs(lon - city.longitude) > 7.5
            val effectiveZoneId = if (isLonCustom) null else city.zoneId
            val effectiveBaseUtcOffset = if (isLonCustom) {
                (lon / 15.0).roundToInt().toDouble().coerceIn(-12.0, 14.0)
            } else {
                city.baseUtcOffset
            }
            val effectiveObservesDst = if (isLonCustom) kotlin.math.abs(lat) >= 20.0 else city.observesDst

            val todayDoy = SolarEngine.currentDayOfYear(effectiveZoneId)
            val day = SolarEngine.analyzeWindowDay(
                latitudeDeg = lat,
                longitudeDeg = lon,
                dayOfYear = todayDoy,
                utcOffsetHours = SolarEngine.utcOffsetForDay(
                    baseUtcOffsetHours = effectiveBaseUtcOffset,
                    observesDst = effectiveObservesDst,
                    latitudeDeg = lat,
                    dayOfYear = todayDoy,
                    zoneId = effectiveZoneId
                ),
                windowAzimuthDeg = az,
                horizonObstructionDeg = hor,
                horizonProfile = skyline,
                overhangElevationDeg = overhang
            )

            val glareText = if (day.glareIntervals.isNotEmpty()) {
                SolarEngine.formatIntervals(day.glareIntervals)
            } else {
                localizedContext.getString(R.string.camera_glare_free)
            }

            val views = RemoteViews(context.packageName, R.layout.widget_sonnenplatz).apply {
                setTextViewText(
                    R.id.widget_title,
                    localizedContext.getString(R.string.widget_title_format, city.name)
                )
                setTextViewText(
                    R.id.widget_direction,
                    localizedContext.getString(
                        R.string.widget_direction_format,
                        displayAz,
                        localizedContext.localizedCardinalFull(az),
                        hor.roundToInt()
                    )
                )
                setTextViewText(
                    R.id.widget_sun_hours,
                    localizedContext.getString(
                        R.string.widget_sun_today,
                        SolarEngine.formatHours(day.directSunHours)
                    )
                )
                setTextViewText(
                    R.id.widget_glare,
                    localizedContext.getString(R.string.widget_glare_today, glareText)
                )

                val intent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                val pendingIntent = PendingIntent.getActivity(
                    context,
                    0,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                setOnClickPendingIntent(R.id.widget_root, pendingIntent)
            }

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
