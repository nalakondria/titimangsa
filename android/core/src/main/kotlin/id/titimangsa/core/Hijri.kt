package id.titimangsa.core

import kotlin.math.ceil
import kotlin.math.min

data class HijriDate(val year: Int, val month: Int, val day: Int, val monthLength: Int) {
    val monthName: String get() = Hijri.MONTHS[month - 1]
}

/**
 * Tabular Islamic calendar (30-year cycle, leap years 2,5,7,10,13,16,18,21,24,26,29).
 * Indonesia fixes Ramadhan, Syawal and Dzulhijjah by sidang isbat, so the
 * official date may differ by a day: [offset] corrects that.
 */
object Hijri {
    val MONTHS = listOf("Muharram", "Safar", "Rabi'ul Awal", "Rabi'ul Akhir", "Jumadil Awal",
        "Jumadil Akhir", "Rajab", "Sya'ban", "Ramadhan", "Syawal", "Dzulqa'dah", "Dzulhijjah")
    private const val EPOCH = 1948440

    fun toJdn(y: Int, m: Int, d: Int, offset: Int = 0): Int =
        d + ceil(29.5 * (m - 1)).toInt() + (y - 1) * 354 + fdiv(3 + 11 * y, 30) + EPOCH - 1 - offset

    fun fromJdn(j: Int, offset: Int = 0): HijriDate {
        val jj = j + offset
        val year = fdiv(30 * (jj - EPOCH) + 10646, 10631)
        val month = min(12, ceil((jj - (29 + toJdn(year, 1, 1))) / 29.5).toInt() + 1)
        val day = jj - toJdn(year, month, 1) + 1
        val next = if (month == 12) toJdn(year + 1, 1, 1) else toJdn(year, month + 1, 1)
        return HijriDate(year, month, day, next - toJdn(year, month, 1))
    }
}
