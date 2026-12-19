package ua.svitlo.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.widget.RemoteViews
import org.json.JSONObject
import ua.svitlo.MainActivity
import ua.svitlo.R
import java.time.LocalDateTime

object SvitloWidgetHelper {

    const val ACTION_REFRESH_WIDGETS = "ua.svitlo.ACTION_REFRESH_WIDGETS"

    fun scheduleAutoUpdate(context: Context) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = Intent(context, StatusWidgetProvider::class.java).apply {
            action = ACTION_REFRESH_WIDGETS
        }
        val pending = PendingIntent.getBroadcast(
            context, 998877, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            System.currentTimeMillis() + 60 * 1000,
            pending
        )
    }

    fun updateAllWidgets(context: Context) {
        scheduleAutoUpdate(context)
        val appWidgetManager = AppWidgetManager.getInstance(context)

        val statusComponent = ComponentName(context, StatusWidgetProvider::class.java)
        val statusIds = appWidgetManager.getAppWidgetIds(statusComponent)
        if (statusIds.isNotEmpty()) {
            StatusWidgetProvider().onUpdate(context, appWidgetManager, statusIds)
        }

        val timelineComponent = ComponentName(context, TimelineWidgetProvider::class.java)
        val timelineIds = appWidgetManager.getAppWidgetIds(timelineComponent)
        if (timelineIds.isNotEmpty()) {
            TimelineWidgetProvider().onUpdate(context, appWidgetManager, timelineIds)
        }

        val countdownComponent = ComponentName(context, CountdownWidgetProvider::class.java)
        val countdownIds = appWidgetManager.getAppWidgetIds(countdownComponent)
        if (countdownIds.isNotEmpty()) {
            CountdownWidgetProvider().onUpdate(context, appWidgetManager, countdownIds)
        }

        val multiQueueComponent = ComponentName(context, MultiQueueWidgetProvider::class.java)
        val multiQueueIds = appWidgetManager.getAppWidgetIds(multiQueueComponent)
        if (multiQueueIds.isNotEmpty()) {
            MultiQueueWidgetProvider().onUpdate(context, appWidgetManager, multiQueueIds)
        }

        val scheduleListComponent = ComponentName(context, ScheduleListWidgetProvider::class.java)
        val scheduleListIds = appWidgetManager.getAppWidgetIds(scheduleListComponent)
        if (scheduleListIds.isNotEmpty()) {
            ScheduleListWidgetProvider().onUpdate(context, appWidgetManager, scheduleListIds)
        }
    }

    fun getPendingIntentOpenApp(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun getPendingIntentRefresh(context: Context, widgetClass: Class<*>): PendingIntent {
        val intent = Intent(context, widgetClass).apply {
            action = ACTION_REFRESH_WIDGETS
        }
        return PendingIntent.getBroadcast(
            context,
            widgetClass.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    data class WidgetData(
        val queue: String,
        val currentStatusVal: Int,
        val currentStatusText: String,
        val currentStatusColor: Int,
        val hoursToday: List<Int>,
        val hoursTomorrow: List<Int>,
        val sched: Map<String, Map<String, List<Int>>>,
        val opacity: Float
    )

    fun loadWidgetData(context: Context): WidgetData {
        val sp = context.getSharedPreferences("svitlo", Context.MODE_PRIVATE)
        val queue = sp.getString("queue", "1.1") ?: "1.1"
        val cacheStr = sp.getString("cache", null)
        val opacity = sp.getFloat("widget_opacity", 0.95f)

        var sched: Map<String, Map<String, List<Int>>> = emptyMap()
        if (!cacheStr.isNullOrEmpty()) {
            runCatching {
                val q = JSONObject(cacheStr).getJSONObject("queues")
                sched = q.keys().asSequence().associateWith { k ->
                    val d = q.getJSONObject(k)
                    d.keys().asSequence().associateWith { day ->
                        val a = d.getJSONArray(day)
                        List(24) { a.optInt(it) }
                    }
                }
            }
        }

        val now = LocalDateTime.now()
        val todayStr = now.toLocalDate().toString()
        val tomorrowStr = now.toLocalDate().plusDays(1).toString()

        val queueData = sched[queue] ?: emptyMap()
        val hoursToday = queueData[todayStr] ?: List(24) { 0 }
        val hoursTomorrow = queueData[tomorrowStr] ?: List(24) { 0 }

        val currentHour = now.hour
        val currentStatusVal = hoursToday.getOrElse(currentHour) { 0 }

        val (statusText, statusColor) = when (currentStatusVal) {
            0 -> "\u0421\u0432\u0456\u0442\u043b\u043e \u0454" to Color.parseColor("#22C55E")
            1 -> "\u0421\u0432\u0456\u0442\u043b\u0430 \u043d\u0435\u043c\u0430\u0454" to Color.parseColor("#EF4444")
            else -> "\u041c\u043e\u0436\u043b\u0438\u0432\u0435 \u0432\u0456\u0434\u043a\u043b\u044e\u0447\u0435\u043d\u043d\u044f" to Color.parseColor("#F59E0B")
        }

        return WidgetData(
            queue = queue,
            currentStatusVal = currentStatusVal,
            currentStatusText = statusText,
            currentStatusColor = statusColor,
            hoursToday = hoursToday,
            hoursTomorrow = hoursTomorrow,
            sched = sched,
            opacity = opacity
        )
    }

    fun buildTimelineBitmap(hoursToday: List<Int>, currentHour: Int, opacity: Float, width: Int = 600, height: Int = 120): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        paint.color = Color.argb((opacity * 255).toInt(), 30, 41, 59)
        paint.style = Paint.Style.FILL
        canvas.drawRoundRect(RectF(0f, 0f, width.toFloat(), height.toFloat()), 24f, 24f, paint)

        val padding = 8f
        val topArea = 24f
        val barHeight = height - topArea - padding * 2
        val blockWidth = (width - padding * 2) / 24f

        val green = Color.parseColor("#22C55E")
        val red = Color.parseColor("#EF4444")
        val yellow = Color.parseColor("#F59E0B")

        for (h in 0 until 24) {
            val status = hoursToday.getOrElse(h) { 0 }
            paint.color = when (status) {
                0 -> green
                1 -> red
                else -> yellow
            }
            paint.style = Paint.Style.FILL

            val left = padding + h * blockWidth + 1f
            val right = left + blockWidth - 2f
            val top = topArea
            val bottom = topArea + barHeight

            val rect = RectF(left, top, right, bottom)
            canvas.drawRoundRect(rect, 4f, 4f, paint)

            if (h == currentHour) {
                paint.color = Color.WHITE
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 3f
                canvas.drawRoundRect(RectF(left - 1f, top - 1f, right + 1f, bottom + 1f), 5f, 5f, paint)

                paint.style = Paint.Style.FILL
                canvas.drawCircle(left + blockWidth / 2f, topArea / 2f + 4f, 6f, paint)
            }
        }

        paint.color = Color.parseColor("#94A3B8")
        paint.textSize = 20f
        paint.textAlign = Paint.Align.CENTER

        val hoursMark = listOf(0, 6, 12, 18, 23)
        for (h in hoursMark) {
            val x = padding + h * blockWidth + blockWidth / 2f
            canvas.drawText(String.format("%02d", h), x, height - 2f, paint)
        }

        return bitmap
    }

    fun buildMultiQueueBitmap(sched: Map<String, Map<String, List<Int>>>, activeQueue: String, opacity: Float, width: Int = 600, height: Int = 300): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        paint.color = Color.argb((opacity * 255).toInt(), 30, 41, 59)
        paint.style = Paint.Style.FILL
        canvas.drawRoundRect(RectF(0f, 0f, width.toFloat(), height.toFloat()), 24f, 24f, paint)

        val allQueues = listOf("1.1", "1.2", "2.1", "2.2", "3.1", "3.2", "4.1", "4.2", "5.1", "5.2", "6.1", "6.2")
        val cols = 4
        val rows = 3

        val padding = 8f
        val cellW = (width - padding * (cols + 1)) / cols
        val cellH = (height - padding * (rows + 1)) / rows

        val now = LocalDateTime.now()
        val todayStr = now.toLocalDate().toString()
        val currentHour = now.hour

        val green = Color.parseColor("#22C55E")
        val red = Color.parseColor("#EF4444")
        val yellow = Color.parseColor("#F59E0B")

        for (i in allQueues.indices) {
            val q = allQueues[i]
            val r = i / cols
            val c = i % cols

            val left = padding + c * (cellW + padding)
            val top = padding + r * (cellH + padding)
            val right = left + cellW
            val bottom = top + cellH

            val hoursToday = sched[q]?.get(todayStr) ?: List(24) { 0 }
            val status = hoursToday.getOrElse(currentHour) { 0 }

            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = Color.parseColor("#0F172A")
            }
            canvas.drawRoundRect(RectF(left, top, right, bottom), 8f, 8f, bgPaint)

            val dotColor = when (status) {
                0 -> green
                1 -> red
                else -> yellow
            }
            paint.style = Paint.Style.FILL
            paint.color = dotColor
            canvas.drawCircle(left + 16f, top + cellH / 2f, 7f, paint)

            paint.color = Color.WHITE
            paint.textSize = 20f
            paint.textAlign = Paint.Align.LEFT
            paint.typeface = android.graphics.Typeface.DEFAULT_BOLD
            canvas.drawText(q, left + 30f, top + cellH / 2f + 7f, paint)

            if (q == activeQueue) {
                val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 3f
                    color = Color.parseColor("#38BDF8")
                }
                canvas.drawRoundRect(RectF(left - 1f, top - 1f, right + 1f, bottom + 1f), 9f, 9f, strokePaint)
            }
        }

        return bitmap
    }

    fun calculateCountdown(hoursToday: List<Int>, hoursTomorrow: List<Int>): Triple<String, String, String> {
        val now = LocalDateTime.now()
        val currentHour = now.hour
        val currentStatus = hoursToday.getOrElse(currentHour) { 0 }

        val combinedHours = hoursToday + hoursTomorrow
        var targetIndex = -1
        for (i in currentHour until combinedHours.size) {
            if (combinedHours[i] != currentStatus) {
                targetIndex = i
                break
            }
        }

        val labelText = when (currentStatus) {
            0 -> "\u0414\u043e \u0432\u0438\u043c\u043a\u043d\u0435\u043d\u043d\u044f:"
            1 -> "\u0414\u043e \u0443\u0432\u0456\u043c\u043a\u043d\u0435\u043d\u043d\u044f:"
            else -> "\u0417\u043c\u0456\u043d\u0430 \u0441\u0442\u0430\u0442\u0443\u0441\u0443:"
        }

        val valText = if (targetIndex == -1) {
            "\u043d\u0435\u043c\u0430\u0454 \u0434\u0430\u043d\u0438\u0445"
        } else {
            val hoursRemaining = targetIndex - currentHour - 1
            val minutesRemaining = 60 - now.minute
            val totalMinutesRemaining = hoursRemaining * 60 + minutesRemaining
            val remH = totalMinutesRemaining / 60
            val remM = totalMinutesRemaining % 60
            if (remH > 0) "${remH}\u0433 ${remM}\u0445\u0432" else "${remM}\u0445\u0432"
        }

        val targetTimeStr = if (targetIndex == -1) {
            ""
        } else {
            val targetHourOfDay = targetIndex % 24
            val isTomorrow = targetIndex >= 24
            if (isTomorrow) "\u0437\u0430\u0432\u0442\u0440\u0430 \u043e %02d:00".format(targetHourOfDay) else "\u043e %02d:00".format(targetHourOfDay)
        }

        return Triple(labelText, valText, targetTimeStr)
    }

    fun formatDetailedSchedule(hoursToday: List<Int>, hoursTomorrow: List<Int>): String {
        val sb = StringBuilder()
        sb.append("\u0421\u044c\u043e\u0433\u043e\u0434\u043d\u0456:\n")
        sb.append(formatDayIntervals(hoursToday))
        sb.append("\n\n\u0417\u0430\u0432\u0442\u0440\u0430:\n")
        sb.append(formatDayIntervals(hoursTomorrow))
        return sb.toString()
    }

    private fun formatDayIntervals(hours: List<Int>): String {
        if (hours.size < 24) return "\u0414\u0430\u043d\u0456 \u0432\u0456\u0434\u0441\u0443\u0442\u043d\u0450"
        val intervals = mutableListOf<String>()

        var startHour = 0
        var currentVal = hours[0]

        for (h in 1..24) {
            val v = if (h < 24) hours[h] else -1
            if (v != currentVal) {
                val icon = when (currentVal) {
                    0 -> "\u0421\u0432\u0456\u0442\u043b\u043e \u0454"
                    1 -> "\u0421\u0432\u0456\u0442\u043b\u0430 \u043d\u0435\u043c\u0430\u0454"
                    else -> "\u041c\u043e\u0436\u043b\u0438\u0432\u0435"
                }
                intervals.add("%02d:00 - %02d:00 \u2014 %s".format(startHour, h, icon))
                startHour = h
                currentVal = v
            }
        }
        return intervals.joinToString("\n")
    }
}