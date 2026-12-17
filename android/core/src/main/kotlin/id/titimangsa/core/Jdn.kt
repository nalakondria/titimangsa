package id.titimangsa.core

import kotlin.math.floor

/** Floor modulo that is never negative for positive n. */
fun mod(a: Int, n: Int): Int = ((a % n) + n) % n
fun mod(a: Double, n: Double): Double = ((a % n) + n) % n
internal fun fdiv(a: Int, b: Int): Int = Math.floorDiv(a, b)

data class GDate(val year: Int, val month: Int, val day: Int) : Comparable<GDate> {
    override fun compareTo(other: GDate) = jdn.compareTo(other.jdn)
    val jdn: Int get() = Jdn.fromGregorian(year, month, day)
    fun iso(): String = "%04d-%02d-%02d".format(year, month, day)
}

/**
 * Julian Day Number helpers. Every calendar here converts through an integer
 * JDN (days since noon 1 Jan 4713 BC, Julian).
 */
object Jdn {
    fun fromGregorian(y: Int, m: Int, d: Int): Int {
        val a = fdiv(14 - m, 12)
        val yy = y + 4800 - a
        val mm = m + 12 * a - 3
        return d + fdiv(153 * mm + 2, 5) + 365 * yy + fdiv(yy, 4) - fdiv(yy, 100) + fdiv(yy, 400) - 32045
    }

    fun toGregorian(j: Int): GDate {
        val a = j + 32044
        val b = fdiv(4 * a + 3, 146097)
        val c = a - fdiv(146097 * b, 4)
        val d = fdiv(4 * c + 3, 1461)
        val e = c - fdiv(1461 * d, 4)
        val m = fdiv(5 * e + 2, 153)
        return GDate(100 * b + d - 4800 + m / 10, m + 3 - 12 * (m / 10), e - fdiv(153 * m + 2, 5) + 1)
    }

    /** 0 = Sunday ... 6 = Saturday */
    fun weekday(j: Int): Int = mod(j + 1, 7)

    fun daysInMonth(y: Int, m: Int): Int =
        fromGregorian(if (m == 12) y + 1 else y, if (m == 12) 1 else m + 1, 1) - fromGregorian(y, m, 1)

    fun fromIso(s: String): Int {
        val (y, m, d) = s.split("-").map { it.toInt() }
        return fromGregorian(y, m, d)
    }

    fun iso(j: Int): String = toGregorian(j).iso()

    /** Gregorian year containing [j]. */
    fun year(j: Int): Int = toGregorian(j).year

    /** Calendar JDN of a Julian Date (UT) at a UTC offset in hours. */
    fun localJdn(jdUt: Double, utcOffset: Double): Int = floor(jdUt + 0.5 + utcOffset / 24.0).toInt()

    val MONTHS = listOf("Januari", "Februari", "Maret", "April", "Mei", "Juni", "Juli",
        "Agustus", "September", "Oktober", "November", "Desember")
    val DAYS = listOf("Minggu", "Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu")
    val DAYS_SHORT = listOf("Min", "Sen", "Sel", "Rab", "Kam", "Jum", "Sab")
}
