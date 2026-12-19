package ua.svitlo.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.widget.RemoteViews
import ua.svitlo.R

class MultiQueueWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val data = SvitloWidgetHelper.loadWidgetData(context)
        val bitmap = SvitloWidgetHelper.buildMultiQueueBitmap(data.sched, data.queue, data.opacity)
        val bgColor = Color.argb((data.opacity * 255).toInt(), 30, 41, 59)

        for (appWidgetId in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_multi_queue).apply {
                setInt(R.id.widget_root, "setBackgroundColor", bgColor)
                setImageViewBitmap(R.id.widget_queues_grid_image, bitmap)

                setOnClickPendingIntent(R.id.widget_root, SvitloWidgetHelper.getPendingIntentOpenApp(context))
                setOnClickPendingIntent(R.id.widget_btn_refresh, SvitloWidgetHelper.getPendingIntentRefresh(context, MultiQueueWidgetProvider::class.java))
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