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
import com.example.ui.localizedCardinalFull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlin.math.roundToInt

class SonnenPlatzWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (widgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, widgetId)
        }
    }

    companion object {
        fun requestRefresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, SonnenPlatzWidgetProvider::class.java)
            )
            if (ids.isEmpty()) return
            for (id in ids) {
                updateWidget(context, manager, id)
            }
        }

        private fun updateWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val prefs = runCatching {
                runBlocking { PreferencesRepository(context.applicationContext).preferences.first() }
            }.getOrNull()

            val city = DefaultCities.firstOrNull { it.id == prefs?.cityId } ?: DefaultCities.first()
            val lat = prefs?.customLatitude ?: city.latitude
            val lon = prefs?.customLongitude ?: city.longitude
            val az = prefs?.windowAzimuthDeg ?: 180.0
            val hor = prefs?.horizonObstructionDeg ?: 14.0
            val overhang = prefs?.overhangElevationDeg ?: 90.0
            val skyline = prefs?.skylineProfile.orEmpty()

            val todayDoy = SolarEngine.currentDayOfYear()
            val day = SolarEngine.analyzeWindowDay(
                latitudeDeg = lat,
                longitudeDeg = lon,
                dayOfYear = todayDoy,
                utcOffsetHours = SolarEngine.utcOffsetForDay(
                    baseUtcOffsetHours = city.baseUtcOffset,
                    observesDst = city.observesDst,
                    latitudeDeg = lat,
                    dayOfYear = todayDoy,
                    zoneId = city.zoneId
                ),
                windowAzimuthDeg = az,
                horizonObstructionDeg = hor,
                horizonProfile = skyline,
                overhangElevationDeg = overhang
            )

            val glareMinutes = day.slots.filter { it.causesGlare }.map { it.minuteOfDay }
            val glareText = if (glareMinutes.isNotEmpty()) {
                "${SolarEngine.formatMinute(glareMinutes.first())}–${SolarEngine.formatMinute(glareMinutes.last() + 15)}"
            } else {
                context.getString(R.string.camera_glare_free)
            }

            val views = RemoteViews(context.packageName, R.layout.widget_sonnenplatz).apply {
                setTextViewText(
                    R.id.widget_title,
                    context.getString(R.string.widget_title_format, city.name)
                )
                setTextViewText(
                    R.id.widget_direction,
                    context.getString(
                        R.string.widget_direction_format,
                        az.roundToInt(),
                        context.localizedCardinalFull(az),
                        hor.roundToInt()
                    )
                )
                setTextViewText(
                    R.id.widget_sun_hours,
                    context.getString(
                        R.string.widget_sun_today,
                        SolarEngine.formatHours(day.directSunHours)
                    )
                )
                setTextViewText(
                    R.id.widget_glare,
                    context.getString(R.string.widget_glare_today, glareText)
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
