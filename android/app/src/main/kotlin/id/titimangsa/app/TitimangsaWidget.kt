package id.titimangsa.app

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import id.titimangsa.core.Calendar
import id.titimangsa.core.Jdn
import id.titimangsa.core.PhaseType
import id.titimangsa.core.Recurrence
import java.time.LocalDate
import java.time.ZoneId

/**
 * Home screen widget showing today's Gregorian, Pasaran, Javanese, Hijri and
 * Balinese dates plus special days / reminders. Tapping the body opens the
 * Daily main page; tapping "Detail" opens the DayDetailScreen directly.
 */
class TitimangsaWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        updateIds(context, manager, ids)
        scheduleMidnightRefresh(context)
    }

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        scheduleMidnightRefresh(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        cancelMidnightRefresh(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_UPDATE_WIDGET) {
            updateAll(context)
            scheduleMidnightRefresh(context)
        }
    }

    companion object {
        const val ACTION_UPDATE_WIDGET = "id.titimangsa.app.ACTION_UPDATE_WIDGET"
        const val EXTRA_OPEN_DETAIL = "open_detail"
        const val EXTRA_JDN = "jdn"
        private const val REQ_MIDNIGHT = 9001

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, TitimangsaWidget::class.java))
            if (ids.isNotEmpty()) {
                updateIds(context, manager, ids)
                scheduleMidnightRefresh(context)
            }
        }

        private fun updateIds(context: Context, manager: AppWidgetManager, ids: IntArray) {
            val store = Store(context)
            val settings = store.settings()
            val today = Scheduler.todayJdn()
            val d = Calendar.describe(today, settings)
            val remindersToday = runCatching {
                store.reminders().count { Recurrence.occurrences(it, today, today, settings).isNotEmpty() }
            }.getOrDefault(0)

            val views = RemoteViews(context.packageName, R.layout.widget_titimangsa)

            // Header bar switches to holiday red on Sundays & national holidays.
            views.setInt(
                R.id.widget_header,
                "setBackgroundResource",
                if (d.isHoliday) R.drawable.widget_header_holiday_bg else R.drawable.widget_header_bg,
            )
            views.setTextViewText(
                R.id.widget_month_year,
                "${Jdn.MONTHS[d.gregorian.month - 1].uppercase()} ${d.gregorian.year}",
            )

            // Left: Gregorian day & weekday
            views.setTextViewText(R.id.widget_day_num, d.gregorian.day.toString())
            views.setTextViewText(R.id.widget_weekday, Jdn.DAYS[d.weekday])
            val dayColor = ContextCompat.getColor(
                context,
                if (d.isHoliday) R.color.widget_holiday else R.color.widget_text,
            )
            views.setTextColor(R.id.widget_day_num, dayColor)
            views.setTextColor(R.id.widget_weekday, dayColor)

            // Right: Pasaran, Jawa, Hijriyah, Bali
            views.setTextViewText(R.id.widget_pasaran, d.weton.pasaranName)
            views.setTextViewText(R.id.widget_neptu, "Neptu ${d.weton.neptu}")
            views.setTextViewText(R.id.widget_jawa, "${d.jawa.day} ${d.jawa.monthName} ${d.jawa.year} AJ")
            views.setTextViewText(R.id.widget_hijri, "${d.hijri.day} ${d.hijri.monthName} ${d.hijri.year} H")
            views.setTextViewText(R.id.widget_bali, "Sasih ${d.sasih.name} · ${d.baliLunar.label}")

            // Optional footer strip for special days / moon phase / reminders
            val footerParts = mutableListOf<String>()
            val notableEvents = d.events.filter { !it.cycle || it.key == "bali-purnama" || it.key == "bali-tilem" }
            if (notableEvents.isNotEmpty()) {
                val first = notableEvents.first().title
                footerParts += if (notableEvents.size > 1) "$first (+${notableEvents.size - 1})" else first
            } else if (d.events.isNotEmpty()) {
                footerParts += d.events.first().title
            } else {
                d.moon.firstOrNull()?.let {
                    footerParts += (if (it.type == PhaseType.FULL) "Purnama " else "Bulan baru ") + it.localTime(settings.utcOffset)
                }
            }
            if (remindersToday > 0) {
                footerParts += "$remindersToday pengingat"
            }

            if (footerParts.isNotEmpty()) {
                views.setViewVisibility(R.id.widget_footer, View.VISIBLE)
                views.setTextViewText(R.id.widget_footer, footerParts.joinToString(" · "))
            } else {
                views.setViewVisibility(R.id.widget_footer, View.GONE)
            }

            // Tap targets: body opens Daily main page; Detail chip opens DayDetailScreen directly.
            val openDailyIntent = Intent(context, MainActivity::class.java).apply {
                action = "id.titimangsa.app.OPEN_DAILY"
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(EXTRA_OPEN_DETAIL, false)
                putExtra(EXTRA_JDN, today)
            }
            val openDetailIntent = Intent(context, MainActivity::class.java).apply {
                action = "id.titimangsa.app.OPEN_DETAIL"
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(EXTRA_OPEN_DETAIL, true)
                putExtra(EXTRA_JDN, today)
            }
            val piDaily = PendingIntent.getActivity(
                context,
                1001,
                openDailyIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val piDetail = PendingIntent.getActivity(
                context,
                1002,
                openDetailIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_root, piDaily)
            views.setOnClickPendingIntent(R.id.widget_detail_btn, piDetail)

            for (id in ids) {
                manager.updateAppWidget(id, views)
            }
        }

        private fun midnightPendingIntent(context: Context, flags: Int): PendingIntent? {
            val intent = Intent(context, TitimangsaWidget::class.java).setAction(ACTION_UPDATE_WIDGET)
            return PendingIntent.getBroadcast(context, REQ_MIDNIGHT, intent, flags or PendingIntent.FLAG_IMMUTABLE)
        }

        fun scheduleMidnightRefresh(context: Context) {
            val am = context.getSystemService(AlarmManager::class.java) ?: return
            val nextMidnight = LocalDate.now().plusDays(1)
                .atStartOfDay(ZoneId.systemDefault())
                .plusSeconds(5)
                .toInstant()
                .toEpochMilli()
            val pi = midnightPendingIntent(context, PendingIntent.FLAG_UPDATE_CURRENT) ?: return
            runCatching { am.setAndAllowWhileIdle(AlarmManager.RTC, nextMidnight, pi) }
        }

        private fun cancelMidnightRefresh(context: Context) {
            val am = context.getSystemService(AlarmManager::class.java) ?: return
            midnightPendingIntent(context, PendingIntent.FLAG_NO_CREATE)?.let {
                am.cancel(it)
                it.cancel()
            }
        }
    }
}
