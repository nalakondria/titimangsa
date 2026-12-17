package id.titimangsa.core

data class ChineseDate(val year: Int, val month: Int, val leap: Boolean, val day: Int, val monthLength: Int) {
    /** Kongzili year: the Gregorian year in which this lunar year began, + 551. */
    val kongzili get() = year + 551
    val zodiac get() = Chinese.SHIO[mod(year - 4, 12)]
    val element get() = Chinese.ELEMENT[mod(year - 4, 10) / 2]
    override fun toString() = "$day ${if (leap) "bulan kabisat " else "bulan "}$month"
}

/**
 * Chinese lunisolar calendar (Imlek / Kongzili), computed astronomically at
 * UTC+8: months start on the new-moon day, month 11 contains the December
 * solstice, and in a 13-month year the first month without a principal solar
 * term is the leap month.
 */
object Chinese {
    private const val TZ = 8.0
    val SHIO = listOf("Tikus", "Kerbau", "Macan", "Kelinci", "Naga", "Ular", "Kuda", "Kambing",
        "Monyet", "Ayam", "Anjing", "Babi")
    val ELEMENT = listOf("Kayu", "Api", "Tanah", "Logam", "Air")

    private data class Month(val start: Int, val number: Int, val leap: Boolean)
    private val cache = HashMap<Int, List<Month>>()

    private fun solsticeDay(year: Int) = Jdn.localJdn(Astro.solarTermUt(year, 270.0), TZ)

    private fun newMoonOnOrBefore(j: Int): Int =
        Astro.phaseDays(j - 31, j, PhaseType.NEW, TZ).last()

    /** Months from the month-11 containing the solstice of year-1 up to (not incl.) that of year. */
    private fun months(year: Int): List<Month> = cache.getOrPut(year) {
        val a = newMoonOnOrBefore(solsticeDay(year - 1))
        val b = newMoonOnOrBefore(solsticeDay(year))
        val starts = Astro.phaseDays(a, b + 1, PhaseType.NEW, TZ).filter { it in a..b }
        val count = starts.size - 1 // months between a and b
        val terms = (0 until 12).flatMap { k ->
            listOf(year - 1, year).map { y -> Jdn.localJdn(Astro.solarTermUt(y, k * 30.0), TZ) }
        }.toSet()
        fun hasTerm(i: Int) = terms.any { it >= starts[i] && it < starts[i + 1] }
        var leapUsed = count != 13
        var num = 11
        val out = mutableListOf<Month>()
        for (i in 0 until count) {
            if (i == 0) { out += Month(starts[i], 11, false); continue }
            if (!leapUsed && !hasTerm(i)) { out += Month(starts[i], num, true); leapUsed = true; continue }
            num = if (num == 12) 1 else num + 1
            out += Month(starts[i], num, false)
        }
        out += Month(starts[count], 11, false) // sentinel: next month 11
        out
    }

    fun fromJdn(j: Int): ChineseDate {
        var y = Jdn.year(j)
        var ms = months(y)
        if (j >= ms.last().start) { y += 1; ms = months(y) }
        else if (j < ms.first().start) { y -= 1; ms = months(y) }
        val i = ms.indexOfLast { it.start <= j }
        val m = ms[i]
        // The lunar year number changes at month 1; months 11 and 12 belong to the previous year.
        val lunarYear = if (m.number >= 11) y - 1 else y
        return ChineseDate(lunarYear, m.number, m.leap, j - m.start + 1, ms[i + 1].start - m.start)
    }

    /** First day of lunar month 1 (Imlek) in Gregorian [year]. */
    fun newYear(year: Int): Int = months(year).first { it.number == 1 && !it.leap }.start

    fun toJdn(lunarYear: Int, month: Int, day: Int): Int {
        val ms = if (month >= 11) months(lunarYear + 1) else months(lunarYear)
        return ms.first { it.number == month && !it.leap }.start + day - 1
    }

    /** Qingming (Ceng Beng): Sun at 15 degrees. */
    fun qingming(year: Int) = Jdn.localJdn(Astro.solarTermUt(year, 15.0), TZ)
    /** Dongzhi (Tang Ce): December solstice. */
    fun dongzhi(year: Int) = solsticeDay(year)
}
