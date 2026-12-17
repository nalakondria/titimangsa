package id.titimangsa.core

import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin

enum class PhaseType { NEW, FULL }
data class MoonPhase(val jdUt: Double, val type: PhaseType) {
    fun localJdn(utcOffset: Double) = Jdn.localJdn(jdUt, utcOffset)
    fun localTime(utcOffset: Double): String {
        val frac = mod(jdUt + 0.5 + utcOffset / 24.0, 1.0)
        val mins = (frac * 1440).roundToInt() % 1440
        return "%02d:%02d".format(mins / 60, mins % 60)
    }
}

/** New/full moons (Meeus ch. 49) and solar longitude (Meeus ch. 25). Minutes-level accuracy. */
object Astro {
    private const val RAD = PI / 180
    private const val SYNODIC = 29.530588861

    /** TT - UT in days; ~69 s around 2000-2030, rough polynomial outside. */
    fun deltaT(jd: Double): Double {
        val y = 2000 + (jd - 2451545.0) / 365.25
        val sec = when {
            y in 1986.0..2050.0 -> 69.0
            else -> { val u = (y - 1820) / 100; -20 + 32 * u * u }
        }
        return sec / 86400
    }

    /** k integer -> new moon, k + 0.5 -> full moon. Returns JDE (TT). */
    fun phaseJde(k: Double): Double {
        val t = k / 1236.85
        var jde = 2451550.09766 + SYNODIC * k + 0.00015437 * t * t - 0.00000015 * t * t * t
        val e = 1 - 0.002516 * t - 0.0000074 * t * t
        val m = (2.5534 + 29.1053567 * k - 0.0000014 * t * t) * RAD
        val mp = (201.5643 + 385.81693528 * k + 0.0107582 * t * t + 0.00001238 * t * t * t) * RAD
        val f = (160.7108 + 390.67050284 * k - 0.0016118 * t * t - 0.00000227 * t * t * t) * RAD
        val o = (124.7746 - 1.56375588 * k + 0.0020672 * t * t) * RAD
        val full = mod(k, 1.0) != 0.0
        val c = if (full) doubleArrayOf(-0.40614, 0.17302, 0.01614, 0.01043, 0.00734, -0.00515, 0.00209)
        else doubleArrayOf(-0.4072, 0.17241, 0.01608, 0.01039, 0.00739, -0.00514, 0.00208)
        jde += c[0] * sin(mp) + c[1] * e * sin(m) + c[2] * sin(2 * mp) + c[3] * sin(2 * f) +
            c[4] * e * sin(mp - m) + c[5] * e * sin(mp + m) + c[6] * e * e * sin(2 * m) -
            0.00111 * sin(mp - 2 * f) - 0.00057 * sin(mp + 2 * f) + 0.00056 * e * sin(2 * mp + m) -
            0.00042 * sin(3 * mp) + 0.00042 * e * sin(m + 2 * f) + 0.00038 * e * sin(m - 2 * f) -
            0.00024 * e * sin(2 * mp - m) - 0.00017 * sin(o) - 0.00007 * sin(mp + 2 * m) +
            0.00004 * sin(2 * mp - 2 * f) + 0.00004 * sin(3 * m) + 0.00003 * sin(mp + m - 2 * f) +
            0.00003 * sin(2 * mp + 2 * f) - 0.00003 * sin(mp + m + 2 * f) + 0.00003 * sin(mp - m + 2 * f) -
            0.00002 * sin(mp - m - 2 * f) - 0.00002 * sin(3 * mp + m) + 0.00002 * sin(4 * mp)
        return jde
    }

    fun phaseUt(k: Double): Double { val jde = phaseJde(k); return jde - deltaT(jde) }

    /** All phases whose local date lies in [j0, j1]. */
    fun phasesBetween(j0: Int, j1: Int, utcOffset: Double): List<MoonPhase> {
        val k0 = floor((j0 - 2451550.1) / SYNODIC).toInt() - 1
        val k1 = ceil((j1 - 2451550.1) / SYNODIC).toInt() + 1
        val out = mutableListOf<MoonPhase>()
        for (k in k0..k1) for (f in doubleArrayOf(0.0, 0.5)) {
            val p = MoonPhase(phaseUt(k + f), if (f == 0.0) PhaseType.NEW else PhaseType.FULL)
            if (p.localJdn(utcOffset) in j0..j1) out += p
        }
        return out.sortedBy { it.jdUt }
    }

    /** Local-date JDNs of new moons (or full moons) between j0 and j1. */
    fun phaseDays(j0: Int, j1: Int, type: PhaseType, utcOffset: Double): List<Int> =
        phasesBetween(j0, j1, utcOffset).filter { it.type == type }.map { it.localJdn(utcOffset) }

    /** Apparent geocentric longitude of the Sun, degrees, for a JDE. */
    fun sunLongitude(jde: Double): Double {
        val t = (jde - 2451545.0) / 36525
        val l0 = 280.46646 + 36000.76983 * t + 0.0003032 * t * t
        val m = (357.52911 + 35999.05029 * t - 0.0001537 * t * t) * RAD
        val c = (1.914602 - 0.004817 * t - 0.000014 * t * t) * sin(m) +
            (0.019993 - 0.000101 * t) * sin(2 * m) + 0.000289 * sin(3 * m)
        val omega = (125.04 - 1934.136 * t) * RAD
        return mod(l0 + c - 0.00569 - 0.00478 * sin(omega), 360.0)
    }

    /** UT instant when the Sun reaches [longitude] degrees, near the given year. */
    fun solarTermUt(year: Int, longitude: Double): Double {
        // Mean longitude is 0 at the March equinox (~20 March).
        var jd = Jdn.fromGregorian(year, 3, 20) + 365.2422 * mod(longitude, 360.0) / 360.0
        repeat(8) {
            var diff = longitude - sunLongitude(jd)
            diff = mod(diff + 180, 360.0) - 180
            jd += diff * 365.2422 / 360
        }
        return jd - deltaT(jd)
    }
}
