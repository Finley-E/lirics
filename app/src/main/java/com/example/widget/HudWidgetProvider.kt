package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class HudWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val database = AppDatabase.getDatabase(context)
        val dao = database.userMetricDao()

        // Safely launch async Room context
        CoroutineScope(Dispatchers.IO).launch {
            val latest = dao.getLatestLog()

            for (widgetId in appWidgetIds) {
                val views = RemoteViews(context.packageName, R.layout.hud_widget_layout)

                // Standard state calculations
                val state = if (latest != null) {
                    val elapsedMs = System.currentTimeMillis() - latest.timestamp
                    val elapsedHours = elapsedMs / (1000f * 60f * 60f)
                    when {
                        elapsedHours >= 48f || latest.drift || latest.energyLevel < 0.15f -> "CRITICAL"
                        elapsedHours >= 24f || latest.energyLevel < 0.40f || latest.stressLevel >= 0.75f -> "STRUGGLING"
                        latest.energyLevel >= 0.75f && latest.focusLevel >= 0.7f && latest.stressLevel < 0.4f -> "THRIVING"
                        else -> "STABLE"
                    }
                } else {
                    "STABLE"
                }

                val energy = latest?.energyLevel ?: 0.65f
                val questMsg = latest?.activeQuest ?: "Complete DevOps preparation study"

                // Apply dynamic values
                views.setTextViewText(R.id.widget_status, "STATUS: $state")
                views.setTextViewText(R.id.widget_energy, "BATTERY: ${(energy * 100).toInt()}%")
                views.setTextViewText(R.id.widget_quest, "QUEST: $questMsg")

                // Map state colors to Android hex colors (AARRGGBB format)
                val stateColor = when (state) {
                    "THRIVING" -> 0xFF00FFFF.toInt()
                    "STABLE" -> 0xFFFFBF00.toInt()
                    "STRUGGLING" -> 0xFF4D79FF.toInt()
                    "CRITICAL" -> 0xFF808080.toInt()
                    else -> 0xFFFFBF00.toInt()
                }
                views.setTextColor(R.id.widget_status, stateColor)

                // Configure launcher pending click intent on root widget container
                val launchIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                val pendingIntent = PendingIntent.getActivity(
                    context,
                    widgetId,
                    launchIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(R.id.hud_widget_root, pendingIntent)

                appWidgetManager.updateAppWidget(widgetId, views)
            }
        }
    }
}
