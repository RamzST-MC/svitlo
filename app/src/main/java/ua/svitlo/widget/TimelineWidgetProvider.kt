package ua.svitlo.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.widget.RemoteViews
import ua.svitlo.R
import java.time.LocalDateTime

class TimelineWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val data = SvitloWidgetHelper.loadWidgetData(context)
        val currentHour = LocalDateTime.now().hour
        val bitmap = SvitloWidgetHelper.buildTimelineBitmap(data.hoursToday, currentHour, data.opacity)
        val bgColor = Color.argb((data.opacity * 255).toInt(), 30, 41, 59)

        for (appWidgetId in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_timeline).apply {
                setInt(R.id.widget_root, "setBackgroundColor", bgColor)
                setTextViewText(R.id.widget_queue_title, "\u0413\u0440\u0430\u0444\u0456\u043a \u2014 \u0427\u0435\u0440\u0433\u0430 ${data.queue}")
                setTextViewText(R.id.widget_status_summary, "\u0417\u0430\u0440\u0430\u0437: ${data.currentStatusText}")
                setImageViewBitmap(R.id.widget_timeline_image, bitmap)

                setOnClickPendingIntent(R.id.widget_root, SvitloWidgetHelper.getPendingIntentOpenApp(context))
                setOnClickPendingIntent(R.id.widget_btn_refresh, SvitloWidgetHelper.getPendingIntentRefresh(context, TimelineWidgetProvider::class.java))
            }
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == SvitloWidgetHelper.ACTION_REFRESH_WIDGETS) {
            SvitloWidgetHelper.updateAllWidgets(context)
        }
    }
}