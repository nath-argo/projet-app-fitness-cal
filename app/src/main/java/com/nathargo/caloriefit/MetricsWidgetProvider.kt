package com.nathargo.caloriefit

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.widget.RemoteViews
import java.time.LocalTime
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Widget écran d'accueil : pas, distance, calories du jour. */
class MetricsWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                update(context, appWidgetManager, appWidgetIds)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        suspend fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, MetricsWidgetProvider::class.java))
            if (ids.isNotEmpty()) update(context, manager, ids)
        }

        suspend fun update(context: Context, manager: AppWidgetManager, ids: IntArray) {
            if (!Hc.isAvailable(context)) {
                setError(context, manager, ids, "Health Connect indisponible")
                return
            }
            val metrics = try {
                Hc.readToday(context)
            } catch (e: Exception) {
                setError(context, manager, ids, "Permissions manquantes")
                return
            }
            val profile = ProfileStore(context).load()
            val bmrToday = Bmr.kcalPerDay(profile)?.first?.let { it * fractionOfDay() } ?: 0.0
            val totalKcal = metrics.activeKcal + bmrToday

            val views = RemoteViews(context.packageName, R.layout.widget_metrics).apply {
                setTextViewText(R.id.widget_steps, formatInt(metrics.steps))
                setTextViewText(
                    R.id.widget_distance,
                    String.format(Locale.FRANCE, "%.2f km", metrics.distanceMeters / 1000.0),
                )
                setTextViewText(
                    R.id.widget_kcal,
                    String.format(Locale.FRANCE, "%.0f kcal", totalKcal),
                )
            }
            ids.forEach { manager.updateAppWidget(it, views) }
        }

        private fun setError(context: Context, manager: AppWidgetManager, ids: IntArray, message: String) {
            val views = RemoteViews(context.packageName, R.layout.widget_metrics).apply {
                setTextViewText(R.id.widget_steps, "—")
                setTextViewText(R.id.widget_distance, "—")
                setTextViewText(R.id.widget_kcal, "—")
                setTextViewText(R.id.widget_title, message)
            }
            ids.forEach { manager.updateAppWidget(it, views) }
        }

        private fun fractionOfDay(): Double {
            val now = LocalTime.now()
            return (now.hour * 60 + now.minute) / 1440.0
        }

        private fun formatInt(value: Long): String =
            String.format(Locale.FRANCE, "%,d", value).replace('\u00a0', ' ')
    }
}
