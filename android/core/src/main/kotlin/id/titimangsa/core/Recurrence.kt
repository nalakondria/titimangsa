package id.titimangsa.core

import kotlin.math.max
import kotlin.math.min

enum class RuleType(val label: String) {
    ONCE("Sekali"),
    DAILY("Setiap N hari"),
    WEEKLY("Mingguan (pilih hari)"),
    MONTHLY("Bulanan (tanggal Masehi)"),
    YEARLY("Tahunan (tanggal Masehi)"),
    PASARAN("Setiap pasaran (5 hari)"),
    WETON("Setiap weton (35 hari)"),
    WUKU("Setiap hari wuku (210 hari)"),
    JAWA_MONTHLY("Bulanan (tanggal Jawa)"),
    JAWA_YEARLY("Tahunan (tanggal Jawa)"),
    HIJRI_MONTHLY("Bulanan (tanggal Hijriyah)"),
    HIJRI_YEARLY("Tahunan (tanggal Hijriyah)"),
    CHINESE_MONTHLY("Bulanan (tanggal Imlek)"),
    CHINESE_YEARLY("Tahunan (tanggal Imlek)"),
    SPECIAL("Setiap hari istimewa"),
}

/** A recurrence rule; only the fields its [type] needs are read. */
data class Rule(
    val type: RuleType,
    val interval: Int = 1,
    val weekdays: List<Int> = emptyList(),
    val day: Int = 1,
    val month: Int = 1,
    val pasaran: Int = 0,
    val weekday: Int = 0,
    val wuku: Int = 0,
    val key: String = "",
    val firstDayOnly: Boolean = false,
)

data class Reminder(
    val id: String,
    val title: String,
    val notes: String = "",
    val rule: Rule,
    val start: Int,          // JDN
    val minutes: Int = 7 * 60, // time of day
    val lead: Int = 0,       // minutes before
    val until: Int? = null,  // JDN
    val count: Int? = null,
) {
    val timeText get() = "%02d:%02d".format(minutes / 60, minutes % 60)
}

object Recurrence {
    fun matches(r: Rule, j: Int, start: Int, s: Settings): Boolean = when (r.type) {
        RuleType.ONCE -> j == start
        RuleType.DAILY -> mod(j - start, max(1, r.interval)) == 0
        RuleType.WEEKLY -> {
            val weeks = fdiv(j - Jdn.weekday(j) - (start - Jdn.weekday(start)), 7)
            Jdn.weekday(j) in r.weekdays && mod(weeks, max(1, r.interval)) == 0
        }
        RuleType.MONTHLY -> {
            val g = Jdn.toGregorian(j)
            g.day == min(r.day, Jdn.daysInMonth(g.year, g.month)) // 31st -> last day of short months
        }
        RuleType.YEARLY -> {
            val g = Jdn.toGregorian(j)
            if (r.month == 2 && r.day == 29) g.month == 2 && g.day == Jdn.daysInMonth(g.year, 2)
            else g.month == r.month && g.day == r.day
        }
        RuleType.PASARAN -> Javanese.pasaran(j) == r.pasaran
        RuleType.WETON -> Javanese.pasaran(j) == r.pasaran && Jdn.weekday(j) == r.weekday
        RuleType.WUKU -> Javanese.wukuIndex(j) == r.wuku && Jdn.weekday(j) == r.weekday
        RuleType.JAWA_MONTHLY, RuleType.JAWA_YEARLY -> {
            val d = Javanese.fromJdn(j, s.kurup)
            d.day == min(r.day, d.monthLength) && (r.type == RuleType.JAWA_MONTHLY || d.month == r.month)
        }
        RuleType.HIJRI_MONTHLY, RuleType.HIJRI_YEARLY -> {
            val d = Hijri.fromJdn(j, s.hijriOffset)
            d.day == min(r.day, d.monthLength) && (r.type == RuleType.HIJRI_MONTHLY || d.month == r.month)
        }
        RuleType.CHINESE_MONTHLY, RuleType.CHINESE_YEARLY -> {
            val d = Chinese.fromJdn(j)
            !d.leap && d.day == min(r.day, d.monthLength) && (r.type == RuleType.CHINESE_MONTHLY || d.month == r.month)
        }
        RuleType.SPECIAL -> {
            val e = Calendar.describe(j, s).events.firstOrNull { it.key == r.key }
            e != null && (!r.firstDayOnly || e.first != false)
        }
    }

    /** Occurrence JDNs within [from, to]; count is measured from the start date. */
    fun occurrences(rem: Reminder, from: Int, to: Int, s: Settings = Settings()): List<Int> {
        val count = rem.count?.takeIf { it > 0 } ?: Int.MAX_VALUE
        val begin = if (count == Int.MAX_VALUE) max(rem.start, from) else rem.start
        val end = min(to, rem.until ?: Int.MAX_VALUE)
        val out = mutableListOf<Int>()
        var n = 0
        var j = begin
        while (j <= end) {
            if (matches(rem.rule, j, rem.start, s)) {
                n++
                if (n > count) break
                if (j >= from) out += j
                if (rem.rule.type == RuleType.ONCE) break
            }
            j++
        }
        return out
    }

    fun next(rem: Reminder, from: Int, n: Int = 5, s: Settings = Settings(), horizon: Int = 3 * 366): List<Int> {
        val out = mutableListOf<Int>()
        var a = from
        // search in yearly windows so a near occurrence returns fast
        while (out.size < n && a <= from + horizon) {
            val b = min(a + 365, from + horizon)
            out += occurrences(rem, a, b, s)
            a = b + 1
        }
        return out.take(n)
    }

    fun describe(r: Rule): String = when (r.type) {
        RuleType.ONCE -> "Sekali"
        RuleType.DAILY -> if (r.interval > 1) "Setiap ${r.interval} hari" else "Setiap hari"
        RuleType.WEEKLY -> "${if (r.interval > 1) "Setiap ${r.interval} minggu" else "Setiap minggu"}: ${r.weekdays.sorted().joinToString { Jdn.DAYS[it] }}"
        RuleType.MONTHLY -> "Setiap tanggal ${r.day}"
        RuleType.YEARLY -> "Setiap ${r.day} ${Jdn.MONTHS[r.month - 1]}"
        RuleType.PASARAN -> "Setiap ${Javanese.PASARAN[r.pasaran]}"
        RuleType.WETON -> "Setiap weton ${Jdn.DAYS[r.weekday]} ${Javanese.PASARAN[r.pasaran]}"
        RuleType.WUKU -> "Setiap ${Jdn.DAYS[r.weekday]} wuku ${Balinese.WUKU[r.wuku]}"
        RuleType.JAWA_MONTHLY -> "Setiap tanggal ${r.day} (Jawa)"
        RuleType.JAWA_YEARLY -> "Setiap ${r.day} ${Javanese.MONTHS[r.month - 1]}"
        RuleType.HIJRI_MONTHLY -> "Setiap tanggal ${r.day} (Hijriyah)"
        RuleType.HIJRI_YEARLY -> "Setiap ${r.day} ${Hijri.MONTHS[r.month - 1]}"
        RuleType.CHINESE_MONTHLY -> "Setiap tanggal ${r.day} (Imlek)"
        RuleType.CHINESE_YEARLY -> "Setiap ${r.day} bulan ${r.month} (Imlek)"
        RuleType.SPECIAL -> "Setiap ${Calendar.SPECIAL_KEYS.firstOrNull { it.first == r.key }?.second ?: r.key}" +
            if (r.firstDayOnly) " (hari pertama)" else ""
    }
}

/**
 * iCalendar export. Fixed cycles become an RRULE; lunar and special-day rules
 * are expanded because RRULE cannot express Hijri/Javanese/Balinese/Chinese dates.
 */
object Ics {
    private fun esc(s: String) = s.replace(Regex("[\\\\;,]")) { "\\" + it.value }.replace(Regex("\r?\n"), "\\\\n")
    private val BYDAY = listOf("SU", "MO", "TU", "WE", "TH", "FR", "SA")
    private fun stamp(j: Int, minutes: Int) = Jdn.iso(j).replace("-", "") + "T%02d%02d00".format(minutes / 60, minutes % 60)

    private fun rrule(rem: Reminder): String? {
        val r = rem.rule
        val tail = (rem.count?.let { ";COUNT=$it" } ?: "") + (rem.until?.let { ";UNTIL=${Jdn.iso(it).replace("-", "")}T235959" } ?: "")
        return when (r.type) {
            RuleType.DAILY -> "FREQ=DAILY;INTERVAL=${max(1, r.interval)}$tail"
            RuleType.WEEKLY -> "FREQ=WEEKLY;INTERVAL=${max(1, r.interval)};BYDAY=${r.weekdays.sorted().joinToString(",") { BYDAY[it] }}$tail"
            RuleType.MONTHLY -> if (r.day <= 28) "FREQ=MONTHLY;BYMONTHDAY=${r.day}$tail" else null
            RuleType.YEARLY -> if (r.month == 2 && r.day == 29) null else "FREQ=YEARLY;BYMONTH=${r.month};BYMONTHDAY=${r.day}$tail"
            RuleType.PASARAN -> "FREQ=DAILY;INTERVAL=5$tail"
            RuleType.WETON -> "FREQ=DAILY;INTERVAL=35$tail"
            RuleType.WUKU -> "FREQ=DAILY;INTERVAL=210$tail"
            else -> null
        }
    }

    private fun event(rem: Reminder, j: Int, uid: String, rr: String?, nowStamp: String) = buildList {
        add("BEGIN:VEVENT"); add("UID:$uid@titimangsa"); add("DTSTAMP:$nowStamp")
        add("DTSTART:${stamp(j, rem.minutes)}"); add("DURATION:PT30M")
        add("SUMMARY:${esc(rem.title)}")
        add("DESCRIPTION:${esc(listOf(rem.notes, Recurrence.describe(rem.rule)).filter { it.isNotBlank() }.joinToString("\n"))}")
        if (rr != null) add("RRULE:$rr")
        add("BEGIN:VALARM"); add("ACTION:DISPLAY"); add("DESCRIPTION:${esc(rem.title)}")
        add("TRIGGER:-PT${max(0, rem.lead)}M"); add("END:VALARM"); add("END:VEVENT")
    }

    fun export(reminders: List<Reminder>, from: Int, s: Settings = Settings(), years: Int = 3, nowStamp: String = "20000101T000000Z"): String {
        val lines = mutableListOf("BEGIN:VCALENDAR", "VERSION:2.0", "PRODID:-//Titimangsa//Reminders//ID", "CALSCALE:GREGORIAN")
        for (rem in reminders) {
            val first = Recurrence.occurrences(rem, rem.start, rem.start + 400, s).firstOrNull()
            val rr = if (rem.rule.type != RuleType.ONCE) rrule(rem) else null
            if (first != null && (rr != null || rem.rule.type == RuleType.ONCE)) {
                lines += event(rem, first, rem.id, rr, nowStamp); continue
            }
            Recurrence.occurrences(rem, max(rem.start, from), from + (years * 365.25).toInt(), s)
                .forEachIndexed { i, j -> lines += event(rem, j, "${rem.id}-$i", null, nowStamp) }
        }
        lines += "END:VCALENDAR"
        return lines.flatMap { l -> l.chunked(74).mapIndexed { i, p -> if (i == 0) p else " $p" } }.joinToString("\r\n") + "\r\n"
    }
}
