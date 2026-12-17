package id.titimangsa.core

/**
 * Buddhist days as observed in Indonesia. Waisak is the full moon (WIB) of
 * Vaisakha; Indonesian Buddhist councils announce it each year. The rule used
 * here (the full moon from 6 May to 4 June) reproduces the announced dates of
 * 2012-2026 except 2023, which is listed as an exception.
 */
object Buddhist {
    private const val TZ = 7.0
    private val OVERRIDES = mapOf(2023 to Jdn.fromGregorian(2023, 6, 4))

    fun waisakPhase(year: Int): MoonPhase {
        val j0 = Jdn.fromGregorian(year, 5, 6)
        val j1 = Jdn.fromGregorian(year, 6, 4)
        val phases = Astro.phasesBetween(j0 - 40, j1 + 40, TZ).filter { it.type == PhaseType.FULL }
        OVERRIDES[year]?.let { o -> return phases.first { it.localJdn(TZ) == o } }
        return phases.first { it.localJdn(TZ) in j0..j1 }
    }

    fun waisak(year: Int) = waisakPhase(year).localJdn(TZ)

    private fun fullMoonOffset(year: Int, lunations: Int): Int {
        val w = waisakPhase(year).jdUt
        val target = w + lunations * 29.530588861
        val phases = Astro.phasesBetween(Jdn.localJdn(target, TZ) - 5, Jdn.localJdn(target, TZ) + 5, TZ)
            .filter { it.type == PhaseType.FULL }
        return phases.minBy { kotlin.math.abs(it.jdUt - target) }.localJdn(TZ)
    }

    /** Magha Puja: full moon three lunations before Waisak (approximate in leap years). */
    fun maghaPuja(year: Int) = fullMoonOffset(year, -3)
    /** Asadha: full moon two lunations after Waisak; Vassa starts the next day. */
    fun asadha(year: Int) = fullMoonOffset(year, 2)
    /** Pavarana: end of Vassa, three lunations after Asadha; Kathina month begins. */
    fun pavarana(year: Int) = fullMoonOffset(year, 5)

    /** Buddhist Era year counted from Waisak: 2026 -> 2570 after Waisak. */
    fun era(j: Int): Int { val y = Jdn.year(j); return if (j >= waisak(y)) y + 544 else y + 543 }
}
