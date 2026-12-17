package id.titimangsa.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RecurrenceTest {
    private val from = Jdn.fromIso("2026-01-01")
    private fun rem(rule: Rule, count: Int? = null, until: String? = null) =
        Reminder("x", "Test", rule = rule, start = from, lead = 10, count = count, until = until?.let { Jdn.fromIso(it) })
    private fun iso(l: List<Int>) = l.map { Jdn.iso(it) }

    @Test fun weton35() {
        val o = Recurrence.next(rem(Rule(RuleType.WETON, weekday = 5, pasaran = 4)), from, 4)
        assertEquals(4, o.size)
        o.forEach { assertEquals(5, Jdn.weekday(it)); assertEquals(4, Javanese.pasaran(it)) }
        assertEquals(listOf(35, 35, 35), o.zipWithNext { a, b -> b - a })
    }

    @Test fun monthly31() {
        assertEquals(listOf("2026-01-31", "2026-02-28", "2026-03-31"), iso(Recurrence.next(rem(Rule(RuleType.MONTHLY, day = 31)), from, 3)))
    }

    @Test fun weeklyInterval() {
        assertEquals(listOf("2026-01-01", "2026-01-12", "2026-01-15", "2026-01-26"),
            iso(Recurrence.next(rem(Rule(RuleType.WEEKLY, weekdays = listOf(1, 4), interval = 2)), from, 4)))
    }

    @Test fun countAndUntil() {
        val r = rem(Rule(RuleType.DAILY, interval = 2), count = 3)
        assertEquals(listOf("2026-01-01", "2026-01-03", "2026-01-05"), iso(Recurrence.occurrences(r, from, from + 100)))
        assertEquals(1, Recurrence.occurrences(r, from + 3, from + 100).size)
        assertEquals(4, Recurrence.occurrences(rem(Rule(RuleType.DAILY), until = "2026-01-04"), from, from + 100).size)
    }

    @Test fun firstDayOnly() {
        val all = Recurrence.next(rem(Rule(RuleType.SPECIAL, key = "jawa-purnama")), from, 6)
        val first = Recurrence.next(rem(Rule(RuleType.SPECIAL, key = "jawa-purnama", firstDayOnly = true)), from, 2)
        assertEquals(listOf(1, 1), all.take(3).zipWithNext { a, b -> b - a })
        assertEquals(all[0], first[0]); assertTrue(first[1] - first[0] >= 29)
    }

    @Test fun lunarRules() {
        assertEquals(listOf("2026-02-18", "2027-02-08"), iso(Recurrence.next(rem(Rule(RuleType.HIJRI_YEARLY, month = 9, day = 1)), from, 2)))
        assertEquals(listOf("2026-02-17", "2027-02-06"), iso(Recurrence.next(rem(Rule(RuleType.CHINESE_YEARLY, month = 1, day = 1)), from, 2)))
        assertEquals(listOf("2026-04-05", "2027-03-28"), iso(Recurrence.next(rem(Rule(RuleType.SPECIAL, key = "paskah")), from, 2)))
    }

    @Test fun ics() {
        val text = Ics.export(listOf(
            rem(Rule(RuleType.WUKU, wuku = 10, weekday = 3)).copy(id = "a"),
            rem(Rule(RuleType.SPECIAL, key = "bali-purnama")).copy(id = "b"),
        ), from, years = 1)
        assertTrue("RRULE:FREQ=DAILY;INTERVAL=210" in text)
        assertTrue("DTSTART:20260617T070000" in text)
        assertTrue(Regex("UID:b-").findAll(text).count() >= 12)
        assertTrue("TRIGGER:-PT10M" in text)
    }
}
