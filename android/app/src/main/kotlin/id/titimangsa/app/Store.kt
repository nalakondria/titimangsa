package id.titimangsa.app

import android.content.Context
import id.titimangsa.core.Kurup
import id.titimangsa.core.Reminder
import id.titimangsa.core.Rule
import id.titimangsa.core.RuleType
import id.titimangsa.core.Settings
import org.json.JSONArray
import org.json.JSONObject

/** Reminders and settings, kept on the device in SharedPreferences as JSON. */
class Store(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("titimangsa", Context.MODE_PRIVATE)

    fun reminders(): List<Reminder> = runCatching {
        val arr = JSONArray(prefs.getString(KEY_REMINDERS, "[]"))
        (0 until arr.length()).mapNotNull { runCatching { reminderFromJson(arr.getJSONObject(it)) }.getOrNull() }
    }.getOrDefault(emptyList())

    fun saveReminders(list: List<Reminder>) {
        prefs.edit().putString(KEY_REMINDERS, JSONArray(list.map { reminderToJson(it) }).toString()).apply()
    }

    fun settings(): Settings = runCatching {
        val o = JSONObject(prefs.getString(KEY_SETTINGS, "{}")!!)
        Settings(
            hijriOffset = o.optInt("hijriOffset", 0),
            kurup = if (o.optString("kurup") == "ABOGE") Kurup.ABOGE else Kurup.ASAPON,
            utcOffset = o.optDouble("utcOffset", 7.0),
        )
    }.getOrDefault(Settings())

    fun saveSettings(s: Settings) {
        val o = JSONObject().put("hijriOffset", s.hijriOffset).put("kurup", s.kurup.name).put("utcOffset", s.utcOffset)
        prefs.edit().putString(KEY_SETTINGS, o.toString()).apply()
    }

    fun backupJson(): String = JSONObject()
        .put("app", "titimangsa").put("version", 1)
        .put("reminders", JSONArray(reminders().map { reminderToJson(it) }))
        .toString(2)

    /** Merges reminders from a backup; returns how many were read. */
    fun restoreJson(text: String): Int {
        val o = JSONObject(text)
        val arr = o.getJSONArray("reminders")
        val incoming = (0 until arr.length()).map { reminderFromJson(arr.getJSONObject(it)) }
        val byId = reminders().associateBy { it.id }.toMutableMap()
        incoming.forEach { byId[it.id] = it }
        saveReminders(byId.values.toList())
        return incoming.size
    }

    companion object {
        private const val KEY_REMINDERS = "reminders.v1"
        private const val KEY_SETTINGS = "settings.v1"

        fun reminderToJson(r: Reminder): JSONObject = JSONObject()
            .put("id", r.id).put("title", r.title).put("notes", r.notes)
            .put("start", r.start).put("minutes", r.minutes).put("lead", r.lead)
            .put("until", r.until ?: JSONObject.NULL).put("count", r.count ?: JSONObject.NULL)
            .put("rule", JSONObject()
                .put("type", r.rule.type.name).put("interval", r.rule.interval)
                .put("weekdays", JSONArray(r.rule.weekdays)).put("day", r.rule.day).put("month", r.rule.month)
                .put("pasaran", r.rule.pasaran).put("weekday", r.rule.weekday).put("wuku", r.rule.wuku)
                .put("key", r.rule.key).put("firstDayOnly", r.rule.firstDayOnly))

        fun reminderFromJson(o: JSONObject): Reminder {
            val ro = o.getJSONObject("rule")
            val wd = ro.optJSONArray("weekdays") ?: JSONArray()
            val rule = Rule(
                type = RuleType.valueOf(ro.getString("type")),
                interval = ro.optInt("interval", 1),
                weekdays = (0 until wd.length()).map { wd.getInt(it) },
                day = ro.optInt("day", 1), month = ro.optInt("month", 1),
                pasaran = ro.optInt("pasaran", 0), weekday = ro.optInt("weekday", 0), wuku = ro.optInt("wuku", 0),
                key = ro.optString("key", ""), firstDayOnly = ro.optBoolean("firstDayOnly", false),
            )
            return Reminder(
                id = o.getString("id"), title = o.optString("title", "Pengingat"), notes = o.optString("notes", ""),
                rule = rule, start = o.getInt("start"), minutes = o.optInt("minutes", 420), lead = o.optInt("lead", 0),
                until = if (o.isNull("until")) null else o.optInt("until"),
                count = if (o.isNull("count")) null else o.optInt("count"),
            )
        }
    }
}
