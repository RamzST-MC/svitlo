package ua.svitlo.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.widget.RemoteViews
import ua.svitlo.R

class CountdownWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val data = SvitloWidgetHelper.loadWidgetData(context)
        val (label, valText, timeText) = SvitloWidgetHelper.calculateCountdown(data.hoursToday, data.hoursTomorrow)
        val bgColor = Color.argb((data.opacity * 255).toInt(), 30, 41, 59)

        for (appWidgetId in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_countdown).apply {
                setInt(R.id.widget_root, "setBackgroundColor", bgColor)
                setTextViewText(R.id.widget_queue_title, "\u0427\u0435\u0440\u0433\u0430 ${data.queue}")
                setTextViewText(R.id.widget_countdown_label, label)
                setTextViewText(R.id.widget_countdown_value, valText)
                setTextColor(R.id.widget_countdown_value, data.currentStatusColor)
                setTextViewText(R.id.widget_countdown_sub, timeText)

                setOnClickPendingIntent(R.id.widget_root, SvitloWidgetHelper.getPendingIntentOpenApp(context))
                setOnClickPendingIntent(R.id.widget_btn_refresh, SvitloWidgetHelper.getPendingIntentRefresh(context, CountdownWidgetProvider::class.java))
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