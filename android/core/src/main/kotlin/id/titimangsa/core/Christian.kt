package id.titimangsa.core

/** Western (Gregorian) church calendar used by Protestant and Catholic churches in Indonesia. */
object Christian {
    /** Easter Sunday (Anonymous Gregorian / Meeus-Jones-Butcher algorithm). */
    fun easter(year: Int): Int {
        val a = year % 19
        val b = year / 100
        val c = year % 100
        val d = b / 4
        val e = b % 4
        val f = (b + 8) / 25
        val g = (b - f + 1) / 3
        val h = (19 * a + b - d - g + 15) % 30
        val i = c / 4
        val k = c % 4
        val l = (32 + 2 * e + 2 * i - h - k) % 7
        val m = (a + 11 * h + 22 * l) / 451
        val month = (h + l - 7 * m + 114) / 31
        val day = (h + l - 7 * m + 114) % 31 + 1
        return Jdn.fromGregorian(year, month, day)
    }

    /** First Sunday of Advent: the Sunday from 27 Nov to 3 Dec. */
    fun adventOne(year: Int): Int {
        val nov27 = Jdn.fromGregorian(year, 11, 27)
        return nov27 + mod(7 - Jdn.weekday(nov27), 7)
    }

    /** Epiphany as kept in Indonesia's Catholic dioceses: the Sunday from 2 to 8 January. */
    fun epiphanySunday(year: Int): Int {
        val jan2 = Jdn.fromGregorian(year, 1, 2)
        return jan2 + mod(7 - Jdn.weekday(jan2), 7)
    }
}
