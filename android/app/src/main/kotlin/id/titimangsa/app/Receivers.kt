package id.titimangsa.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlin.concurrent.thread

/** Fires a reminder's notification, then schedules its next occurrence. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getStringExtra(Scheduler.EXTRA_ID) ?: return
        val jdn = intent.getIntExtra(Scheduler.EXTRA_JDN, 0)
        val result = goAsync()
        thread {
            try {
                val store = Store(context)
                val r = store.reminders().firstOrNull { it.id == id } ?: return@thread
                Scheduler.notify(context, r, jdn)
                Scheduler.schedule(context, r, store)
            } finally {
                result.finish()
            }
        }
    }
}

/** Reboot, app update or clock change: alarms are gone or stale, so set them again. */
class RescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val result = goAsync()
        thread {
            try {
                Scheduler.rescheduleAll(context)
                TitimangsaWidget.updateAll(context)
            } finally {
                result.finish()
            }
        }
    }
}
