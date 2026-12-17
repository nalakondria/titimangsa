package id.titimangsa.core

enum class Kurup { ASAPON, ABOGE }

data class Weton(val weekday: Int, val pasaran: Int) {
    val dina get() = Javanese.DINA[weekday]
    val pasaranName get() = Javanese.PASARAN[pasaran]
    val neptuDina get() = Javanese.NEPTU_DINA[weekday]
    val neptuPasaran get() = Javanese.NEPTU_PASARAN[pasaran]
    val neptu get() = neptuDina + neptuPasaran
}

data class JawaDate(
    val year: Int, val month: Int, val day: Int, val monthLength: Int,
    val yearLength: Int, val kurupIndex: Int,
) {
    val monthName get() = Javanese.MONTHS[month - 1]
    val yearName get() = Javanese.YEAR_NAMES[mod(year - 1867, 8)]
    val kurupName get() = when (kurupIndex) {
        -1 -> "Aboge (Alip Rebo Wage)"; 0 -> "Asapon (Alip Selasa Pon)"; 1 -> "Anenhing (Alip Senen Pahing)"
        else -> "Kurup $kurupIndex"
    }
}

/** Pasaran, weton, wuku and the Sultan Agung lunar calendar (Anno Javanico). */
object Javanese {
    val PASARAN = listOf("Legi", "Pahing", "Pon", "Wage", "Kliwon")
    val NEPTU_PASARAN = listOf(5, 9, 7, 4, 8)
    val DINA = listOf("Ahad", "Senen", "Selasa", "Rebo", "Kemis", "Jemuwah", "Setu")
    val NEPTU_DINA = listOf(5, 4, 3, 7, 8, 6, 9)
    val WUKU = listOf("Sinta", "Landep", "Wukir", "Kurantil", "Tolu", "Gumbreg", "Warigalit",
        "Warigagung", "Julungwangi", "Sungsang", "Galungan", "Kuningan", "Langkir", "Mandasiya",
        "Julungpujut", "Pahang", "Kuruwelut", "Marakeh", "Tambir", "Medangkungan", "Maktal", "Wuye",
        "Manahil", "Prangbakat", "Bala", "Wugu", "Wayang", "Kulawu", "Dukut", "Watugunung")
    val MONTHS = listOf("Sura", "Sapar", "Mulud", "Bakda Mulud", "Jumadil Awal", "Jumadil Akhir",
        "Rejeb", "Ruwah", "Pasa", "Sawal", "Sela", "Besar")
    val YEAR_NAMES = listOf("Alip", "Ehe", "Jimawal", "Je", "Dal", "Be", "Wawu", "Jimakir")
    private val YEAR_LEN = intArrayOf(354, 355, 354, 354, 355, 354, 354, 355)
    private const val WINDU_DAYS = 2835
    private const val KURUP_DAYS = 15 * WINDU_DAYS - 1

    /** JDN 2431685 (17 Aug 1945, Jumat Legi) is Legi. */
    fun pasaran(j: Int) = mod(j, 5)

    /** Pawukon day 0 = Minggu Pahing, wuku Sinta; 9 Feb 2025 is one. */
    val PAWUKON_EPOCH = Jdn.fromGregorian(2025, 2, 9)
    fun pawukonDay(j: Int) = mod(j - PAWUKON_EPOCH, 210)
    fun wukuIndex(j: Int) = pawukonDay(j) / 7

    fun weton(j: Int) = Weton(Jdn.weekday(j), pasaran(j))

    private const val ASAPON_YEAR = 1867
    private val ASAPON_JDN = Jdn.fromGregorian(1936, 3, 24) // 1 Sura Alip 1867, Selasa Pon

    private fun kurupFor(year: Int, mode: Kurup): Int {
        var k = fdiv(year - ASAPON_YEAR, 120)
        if (mode == Kurup.ABOGE && k >= -1) k = -1
        return k
    }

    fun suraStart(year: Int, mode: Kurup = Kurup.ASAPON): Int {
        val k = kurupFor(year, mode)
        val yy = year - ASAPON_YEAR - 120 * k
        var days = fdiv(yy, 8) * WINDU_DAYS
        for (i in 0 until mod(yy, 8)) days += YEAR_LEN[i]
        return ASAPON_JDN + k * KURUP_DAYS + days
    }

    private fun monthStarts(year: Int, mode: Kurup): Pair<IntArray, IntArray> {
        val start = suraStart(year, mode)
        val yearLen = suraStart(year + 1, mode) - start
        val lens = intArrayOf(30, 29, 30, 29, 30, 29, 30, 29, 30, 29, 30, yearLen - 325)
        val starts = IntArray(12)
        var s = start
        for (i in 0 until 12) { starts[i] = s; s += lens[i] }
        return starts to lens
    }

    fun fromJdn(j: Int, mode: Kurup = Kurup.ASAPON): JawaDate {
        var year = ASAPON_YEAR + Math.floorDiv((j - ASAPON_JDN).toLong() * 10000, 3543671L).toInt()
        while (suraStart(year, mode) > j) year--
        while (suraStart(year + 1, mode) <= j) year++
        val (starts, lens) = monthStarts(year, mode)
        var m = 11
        while (starts[m] > j) m--
        return JawaDate(year, m + 1, j - starts[m] + 1, lens[m],
            suraStart(year + 1, mode) - suraStart(year, mode), kurupFor(year, mode))
    }

    fun toJdn(year: Int, month: Int, day: Int, mode: Kurup = Kurup.ASAPON): Int =
        monthStarts(year, mode).first[month - 1] + day - 1
}
