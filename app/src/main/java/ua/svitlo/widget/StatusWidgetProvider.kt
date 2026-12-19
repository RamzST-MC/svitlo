package ua.svitlo.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.widget.RemoteViews
import ua.svitlo.R

class StatusWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        SvitloWidgetHelper.scheduleAutoUpdate(context)
        val data = SvitloWidgetHelper.loadWidgetData(context)
        val bgColor = Color.argb((data.opacity * 255).toInt(), 30, 41, 59)

        for (appWidgetId in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_status).apply {
                setInt(R.id.widget_root, "setBackgroundColor", bgColor)
                setTextViewText(R.id.widget_queue_title, "\u0427\u0435\u0440\u0433\u0430 ${data.queue}")
                setTextViewText(R.id.widget_status_text, data.currentStatusText)
                setTextColor(R.id.widget_status_text, data.currentStatusColor)

                val (label, valText, timeText) = SvitloWidgetHelper.calculateCountdown(data.hoursToday, data.hoursTomorrow)
                val subText = if (valText.isNotBlank()) "$label $valText ($timeText)" else "\u0414\u0430\u043d\u0456 \u0437\u0431\u0435\u0440\u0435\u0436\u0435\u043d\u043e"
                setTextViewText(R.id.widget_sub_text, subText)

                setOnClickPendingIntent(R.id.widget_root, SvitloWidgetHelper.getPendingIntentOpenApp(context))
                setOnClickPendingIntent(R.id.widget_btn_refresh, SvitloWidgetHelper.getPendingIntentRefresh(context, StatusWidgetProvider::class.java))
            }
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        SvitloWidgetHelper.scheduleAutoUpdate(context)
        if (intent.action == SvitloWidgetHelper.ACTION_REFRESH_WIDGETS || intent.action == Intent.ACTION_BOOT_COMPLETED) {
            SvitloWidgetHelper.updateAllWidgets(context)
        }
    }
}