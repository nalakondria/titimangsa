package id.titimangsa.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.assertFalse

private fun j(s: String) = Jdn.fromIso(s)
private fun keys(s: String, st: Settings = Settings()) = Calendar.describe(j(s), st).events.map { it.key }

class JdnTest {
    @Test fun roundTrip() {
        assertEquals(2451545, Jdn.fromGregorian(2000, 1, 1))
        var x = 2400000
        while (x < 2500000) { val d = Jdn.toGregorian(x); assertEquals(x, Jdn.fromGregorian(d.year, d.month, d.day)); x += 997 }
    }
}

class JavaneseTest {
    @Test fun wetonReferences() {
        val w = Javanese.weton(j("1945-08-17"))
        assertEquals("Jemuwah", w.dina); assertEquals("Legi", w.pasaranName); assertEquals(11, w.neptu)
        assertEquals(15, Javanese.weton(j("2026-12-17")).neptu)
    }

    @Test fun kurupEpochs() {
        val e = Javanese.suraStart(1867)
        assertEquals("1936-03-24", Jdn.iso(e))
        assertEquals("Selasa", Javanese.weton(e).dina); assertEquals("Pon", Javanese.weton(e).pasaranName)
        val a = Javanese.suraStart(1747)
        assertEquals("Rebo", Javanese.weton(a).dina); assertEquals("Wage", Javanese.weton(a).pasaranName)
        assertEquals(1, Javanese.suraStart(1960, Kurup.ABOGE) - Javanese.suraStart(1960))
        assertEquals(2835, Javanese.suraStart(1875) - Javanese.suraStart(1867))
    }

    @Test fun lunarDates() {
        val d = Javanese.fromJdn(j("2026-06-17"))
        assertEquals(listOf(1960, 1, 1), listOf(d.year, d.month, d.day)); assertEquals("Be", d.yearName)
        assertEquals("Je", Javanese.fromJdn(j("2025-06-01")).yearName)
        assertEquals("Dal", Javanese.fromJdn(j("2025-07-01")).yearName)
        var x = j("1990-01-01")
        while (x < j("2030-01-01")) { val v = Javanese.fromJdn(x); assertEquals(x, Javanese.toJdn(v.year, v.month, v.day)); x += 37 }
    }

    @Test fun purnamaTilemJawa() {
        val s = Javanese.suraStart(1960)
        val k = { o: Int -> Calendar.describe(s + o).events.map { it.key } }
        assertTrue("jawa-purnama" in k(12)); assertTrue("jawa-purnama" in k(14)); assertFalse("jawa-purnama" in k(15))
        assertTrue("jawa-tilem" in k(27)); assertTrue("jawa-tilem" in k(29)); assertFalse("jawa-tilem" in k(26))
    }
}

class HijriTest {
    @Test fun tabular() {
        val h = Hijri.fromJdn(j("2026-06-17"))
        assertEquals(listOf(1448, 1, 1), listOf(h.year, h.month, h.day))
        assertEquals("2026-02-18", Jdn.iso(Hijri.toJdn(1447, 9, 1)))
        assertEquals(1, Hijri.fromJdn(j("2026-02-19"), -1).day)
        var x = j("1990-01-01")
        while (x < j("2030-01-01")) { val v = Hijri.fromJdn(x); assertEquals(x, Hijri.toJdn(v.year, v.month, v.day)); x += 13 }
    }
}

class BalineseTest {
    @Test fun galunganKuningan() {
        for (s in listOf("2023-01-04", "2023-08-02", "2024-02-28", "2024-09-25", "2025-04-23", "2025-11-19")) {
            assertTrue(Balinese.holyDays(j(s)).any { it.first == "galungan" }, s)
            assertTrue(Balinese.holyDays(j(s) + 10).any { it.first == "kuningan" }, s)
            assertEquals("Dungulan", Balinese.wewaran(j(s)).wuku)
        }
    }

    @Test fun wewaranCycles() {
        val j0 = j("2025-02-09")
        val d1 = Balinese.wewaran(j0)
        assertEquals(0, d1.sangawara); assertEquals(0, d1.caturwara); assertEquals(0, d1.astawara)
        assertEquals(6, Balinese.wewaran(j0 + 70).astawara); assertEquals(6, Balinese.wewaran(j0 + 72).astawara)
        assertEquals(7, Balinese.wewaran(j0 + 73).astawara)
        assertEquals(d1, Balinese.wewaran(j0 + 210))
    }

    @Test fun nyepi2006to2026() {
        val known = listOf("2006-03-30", "2007-03-19", "2008-03-07", "2009-03-26", "2010-03-16", "2011-03-05",
            "2012-03-23", "2013-03-12", "2014-03-31", "2015-03-21", "2016-03-09", "2017-03-28", "2018-03-17",
            "2019-03-07", "2020-03-25", "2021-03-14", "2022-03-03", "2023-03-22", "2024-03-11", "2025-03-29", "2026-03-19")
        for (s in known) assertEquals(s, Jdn.iso(Balinese.nyepi(s.take(4).toInt())))
    }

    @Test fun sasihAroundNyepi() {
        val ny = Balinese.nyepi(2026)
        assertTrue(Balinese.lunar(ny - 1).tilem)
        assertEquals(LunarLabel(false, 1), Balinese.lunar(ny).label)
        assertEquals("Kadasa", Balinese.sasih(ny).name); assertEquals("Kasanga", Balinese.sasih(ny - 1).name)
        assertEquals(1948, Balinese.sasih(ny).saka)
    }

    @Test fun siwaratri() {
        for (s in listOf("2023-01-20", "2025-01-27")) assertTrue("siwaratri" in keys(s), s)
    }
}

class ChineseTest {
    @Test fun imlek() {
        val known = mapOf(2020 to "2020-01-25", 2021 to "2021-02-12", 2022 to "2022-02-01", 2023 to "2023-01-22",
            2024 to "2024-02-10", 2025 to "2025-01-29", 2026 to "2026-02-17", 2027 to "2027-02-06")
        for ((y, s) in known) assertEquals(s, Jdn.iso(Chinese.newYear(y)), "Imlek $y")
        assertEquals(2577, Chinese.fromJdn(j("2026-02-17")).kongzili)
        assertEquals("Kuda", Chinese.fromJdn(j("2026-02-17")).zodiac)
        assertTrue("imlek" in keys("2026-02-17"))
    }

    @Test fun leapMonths() {
        // 2020 leap 4th month from 23 May; 2023 leap 2nd from 22 Mar; 2025 leap 6th from 25 Jul
        for ((s, m) in listOf("2020-05-23" to 4, "2023-03-22" to 2, "2025-07-25" to 6)) {
            val d = Chinese.fromJdn(j(s))
            assertTrue(d.leap, s); assertEquals(m, d.month, s); assertEquals(1, d.day, s)
            assertFalse(Chinese.fromJdn(j(s) - 1).leap, s)
        }
    }

    @Test fun festivals() {
        for (s in listOf("2023-09-29", "2024-09-17", "2025-10-06")) assertTrue("tiong-ciu" in keys(s), s)
        for (s in listOf("2024-06-10", "2025-05-31")) assertTrue("peh-cun" in keys(s), s)
        assertTrue("cap-go-meh" in keys("2026-03-03"))
        assertEquals("2025-04-04", Jdn.iso(Chinese.qingming(2025)))
        assertEquals("2026-04-05", Jdn.iso(Chinese.qingming(2026)))
        assertEquals("2025-12-21", Jdn.iso(Chinese.dongzhi(2025)))
    }
}

class ChristianTest {
    @Test fun easter() {
        val known = mapOf(2024 to "2024-03-31", 2025 to "2025-04-20", 2026 to "2026-04-05", 2027 to "2027-03-28", 2038 to "2038-04-25")
        for ((y, s) in known) assertEquals(s, Jdn.iso(Christian.easter(y)))
        assertTrue("jumat-agung" in keys("2026-04-03"))
        assertTrue("kenaikan" in keys("2026-05-14"))
        assertTrue("rabu-abu" in keys("2026-02-18"))
        assertTrue("pentakosta" in keys("2026-05-24"))
        assertEquals("2026-11-29", Jdn.iso(Christian.adventOne(2026)))
        assertTrue("kristus-raja" in keys("2026-11-22"))
    }
}

class BuddhistTest {
    @Test fun waisakIndonesia() {
        val known = mapOf(2012 to "2012-05-06", 2013 to "2013-05-25", 2014 to "2014-05-15", 2015 to "2015-06-02",
            2016 to "2016-05-22", 2017 to "2017-05-11", 2018 to "2018-05-29", 2019 to "2019-05-19",
            2020 to "2020-05-07", 2021 to "2021-05-26", 2022 to "2022-05-16", 2023 to "2023-06-04",
            2024 to "2024-05-23", 2025 to "2025-05-12", 2026 to "2026-05-31")
        for ((y, s) in known) assertEquals(s, Jdn.iso(Buddhist.waisak(y)), "Waisak $y")
        assertEquals(2570, Buddhist.era(j("2026-05-31")))
        assertEquals(2569, Buddhist.era(j("2026-05-30")))
    }
}

class AstroTest {
    @Test fun moonPhases() {
        val p = Astro.phasesBetween(j("2026-03-01"), j("2026-03-31"), 7.0)
        assertEquals("2026-03-03", Jdn.iso(p.first { it.type == PhaseType.FULL }.localJdn(7.0)))
        assertEquals("2026-03-19", Jdn.iso(p.first { it.type == PhaseType.NEW }.localJdn(7.0)))
    }
}

class HolidayTest {
    @Test fun nationalHolidays2026() {
        // Religious public holidays computed here for 2026 (Hijri ones with the default offset).
        val expect = listOf("2026-01-01" to "greg-1-1", "2026-02-17" to "imlek", "2026-03-19" to "nyepi",
            "2026-04-03" to "jumat-agung", "2026-04-05" to "paskah", "2026-05-01" to "greg-5-1",
            "2026-05-14" to "kenaikan", "2026-05-31" to "waisak", "2026-06-01" to "greg-6-1",
            "2026-06-17" to "tahun-baru-islam", "2026-08-17" to "greg-8-17", "2026-12-25" to "natal")
        for ((d, k) in expect) {
            val info = Calendar.describe(j(d))
            assertTrue(info.events.any { it.key == k && it.holiday }, "$k on $d: ${info.events.map { it.key }}")
        }
    }

    @Test fun everyReligionHasDays() {
        val seen = mutableSetOf<Religion>()
        var x = j("2026-01-01")
        while (x <= j("2026-12-31")) { Calendar.describe(x).events.forEach { seen += it.religions }; x++ }
        assertEquals(Religion.entries.toSet(), seen)
    }
}
