package id.titimangsa.app

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import id.titimangsa.core.Calendar
import id.titimangsa.core.DayInfo
import id.titimangsa.core.Jdn
import id.titimangsa.core.Recurrence
import id.titimangsa.core.Reminder
import id.titimangsa.core.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val store = Store(app)

    var settings by mutableStateOf(store.settings()); private set
    var reminders by mutableStateOf(store.reminders()); private set
    /** Bumped when cached day data becomes stale. */
    var version by mutableIntStateOf(0); private set

    /** Active bottom-nav tab index (0 = Daily main page). */
    var activeTab by mutableIntStateOf(0)

    /** When non-null, shows DayDetailScreen for this JDN over the tabbed scaffold. */
    var detailJdn by mutableStateOf<Int?>(null); private set

    /** Set by "Buat pengingat dari hari ini" so the reminders tab opens the editor. */
    var pendingNewReminder by mutableStateOf(false)

    var selected by mutableIntStateOf(Scheduler.todayJdn())
    var year by mutableIntStateOf(Jdn.year(selected))
    var month by mutableIntStateOf(Jdn.toGregorian(selected).month)

    private val cache = ConcurrentHashMap<Int, DayInfo>()
    fun day(j: Int): DayInfo = cache.getOrPut(j) { Calendar.describe(j, settings) }

    fun select(j: Int) {
        selected = j
        val g = Jdn.toGregorian(j)
        year = g.year; month = g.month
    }

    fun openDetail(j: Int) {
        select(j)
        detailJdn = j
    }

    fun closeDetail() {
        detailJdn = null
    }

    fun openFromWidget(jdn: Int, openDetail: Boolean) {
        select(jdn)
        if (openDetail) {
            detailJdn = jdn
        } else {
            detailJdn = null
            activeTab = 0
        }
    }

    fun shiftDay(delta: Int) = select(selected + delta)

    fun shiftMonth(delta: Int) {
        var m = month + delta; var y = year
        while (m < 1) { m += 12; y-- }
        while (m > 12) { m -= 12; y++ }
        val d = minOf(Jdn.toGregorian(selected).day, Jdn.daysInMonth(y, m))
        select(Jdn.fromGregorian(y, m, d))
    }

    fun updateSettings(s: Settings) {
        settings = s
        store.saveSettings(s)
        cache.clear(); version++
        viewModelScope.launch(Dispatchers.Default) {
            Scheduler.rescheduleAll(getApplication())
            TitimangsaWidget.updateAll(getApplication())
        }
    }

    fun saveReminder(r: Reminder) {
        reminders = reminders.filter { it.id != r.id } + r
        store.saveReminders(reminders)
        viewModelScope.launch(Dispatchers.Default) {
            Scheduler.schedule(getApplication(), r, store)
            TitimangsaWidget.updateAll(getApplication())
        }
    }

    fun deleteReminder(r: Reminder) {
        reminders = reminders.filter { it.id != r.id }
        store.saveReminders(reminders)
        Scheduler.cancel(getApplication(), r)
        viewModelScope.launch(Dispatchers.Default) {
            TitimangsaWidget.updateAll(getApplication())
        }
    }

    /** Reminder occurrences per day in a range, computed off the main thread. */
    suspend fun reminderDays(j0: Int, j1: Int): Map<Int, List<Reminder>> = withContext(Dispatchers.Default) {
        val out = HashMap<Int, MutableList<Reminder>>()
        for (r in reminders) for (j in Recurrence.occurrences(r, j0, j1, settings)) out.getOrPut(j) { mutableListOf() } += r
        out
    }

    suspend fun nextOf(r: Reminder, n: Int = 1): List<Int> = withContext(Dispatchers.Default) {
        Recurrence.next(r, Scheduler.todayJdn(), n, settings)
    }

    fun backupJson() = store.backupJson()
    fun restoreJson(text: String): Int {
        val n = store.restoreJson(text)
        reminders = store.reminders()
        viewModelScope.launch(Dispatchers.Default) {
            Scheduler.rescheduleAll(getApplication())
            TitimangsaWidget.updateAll(getApplication())
        }
        return n
    }

    fun rescheduleAll() = viewModelScope.launch(Dispatchers.Default) { Scheduler.rescheduleAll(getApplication()) }
}
