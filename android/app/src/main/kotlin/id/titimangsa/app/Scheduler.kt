package id.titimangsa.app

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import id.titimangsa.core.Jdn
import id.titimangsa.core.Recurrence
import id.titimangsa.core.Reminder
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Schedules one alarm per reminder: its next occurrence. When it fires the
 * receiver posts the notification and schedules the following one, so the
 * chain survives without the app running. Reboots and clock changes trigger a
 * full reschedule.
 */
object Scheduler {
    const val CHANNEL = "reminders"
    const val EXTRA_ID = "id"
    const val EXTRA_JDN = "jdn"

    fun todayJdn(): Int { val d = LocalDate.now(); return Jdn.fromGregorian(d.year, d.monthValue, d.dayOfMonth) }

    /** Epoch millis of the alert for occurrence [j] (time minus lead). */
    fun alertMillis(r: Reminder, j: Int): Long {
        val g = Jdn.toGregorian(j)
        return LocalDateTime.of(g.year, g.month, g.day, r.minutes / 60, r.minutes % 60)
            .minusMinutes(r.lead.toLong()).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }

    /** Next (occurrence JDN, alert millis) strictly after [now]. */
    fun nextAlert(r: Reminder, store: Store, now: Long = System.currentTimeMillis()): Pair<Int, Long>? {
        val s = store.settings()
        // lead can push an alert to the day before, so start looking from yesterday
        return Recurrence.next(r, todayJdn() - 1, 4, s)
            .map { it to alertMillis(r, it) }
            .firstOrNull { it.second > now }
    }

    private fun pending(context: Context, r: Reminder, jdn: Int, flags: Int): PendingIntent? {
        val intent = Intent(context, ReminderReceiver::class.java)
            .setAction("id.titimangsa.REMINDER.${r.id}")
            .putExtra(EXTRA_ID, r.id).putExtra(EXTRA_JDN, jdn)
        return PendingIntent.getBroadcast(context, r.id.hashCode(), intent, flags or PendingIntent.FLAG_IMMUTABLE)
    }

    fun schedule(context: Context, r: Reminder, store: Store = Store(context)) {
        cancel(context, r)
        val (jdn, at) = nextAlert(r, store) ?: return
        val am = context.getSystemService(AlarmManager::class.java)
        val pi = pending(context, r, jdn, PendingIntent.FLAG_UPDATE_CURRENT) ?: return
        val exact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()
        if (exact) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
    }

    fun cancel(context: Context, r: Reminder) {
        val am = context.getSystemService(AlarmManager::class.java)
        pending(context, r, 0, PendingIntent.FLAG_NO_CREATE)?.let { am.cancel(it); it.cancel() }
    }

    fun rescheduleAll(context: Context) {
        val store = Store(context)
        store.reminders().forEach { schedule(context, it, store) }
    }

    fun ensureChannel(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(CHANNEL) == null) {
            nm.createNotificationChannel(NotificationChannel(CHANNEL, context.getString(R.string.channel_name), NotificationManager.IMPORTANCE_HIGH))
        }
    }

    fun notify(context: Context, r: Reminder, jdn: Int) {
        ensureChannel(context)
        val g = Jdn.toGregorian(jdn)
        val open = PendingIntent.getActivity(context, 0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE)
        val text = "${r.timeText} · ${Jdn.DAYS[Jdn.weekday(jdn)]}, ${g.day} ${Jdn.MONTHS[g.month - 1]} · ${Recurrence.describe(r.rule)}"
        val n = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(r.title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(listOf(text, r.notes).filter { it.isNotBlank() }.joinToString("\n")))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        runCatching { NotificationManagerCompat.from(context).notify((r.id + jdn).hashCode(), n) }
    }
}
