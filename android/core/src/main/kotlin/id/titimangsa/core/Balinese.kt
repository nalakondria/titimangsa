package id.titimangsa.core

data class Wewaran(
    val pawukonDay: Int, val wukuIndex: Int, val saptawara: Int, val pancawara: Int,
    val triwara: Int, val caturwara: Int, val sadwara: Int, val astawara: Int, val sangawara: Int,
) {
    val wuku get() = Balinese.WUKU[wukuIndex]
}

data class LunarLabel(val pangelong: Boolean, val day: Int) {
    override fun toString() = "${if (pangelong) "Pangelong" else "Penanggal"} $day"
}

data class BaliLunar(
    val label: LunarLabel, val ngunaratri: Boolean, val previous: LunarLabel?,
    val purnama: Boolean, val tilem: Boolean,
) {
    override fun toString() = if (previous != null) "$previous / $label (ngunaratri)" else label.toString()
}

data class Sasih(val name: String, val nampih: Boolean, val saka: Int)

/** Balinese pawukon wewaran, holy days and lunar sasih. */
object Balinese {
    val WUKU = listOf("Sinta", "Landep", "Ukir", "Kulantir", "Tolu", "Gumbreg", "Wariga",
        "Warigadean", "Julungwangi", "Sungsang", "Dungulan", "Kuningan", "Langkir", "Medangsia", "Pujut",
        "Pahang", "Krulut", "Merakih", "Tambir", "Medangkungan", "Matal", "Uye", "Menail", "Prangbakat",
        "Bala", "Ugu", "Wayang", "Klawu", "Dukut", "Watugunung")
    val SAPTAWARA = listOf("Redite", "Soma", "Anggara", "Buda", "Wraspati", "Sukra", "Saniscara")
    val PANCAWARA = listOf("Umanis", "Paing", "Pon", "Wage", "Kliwon")
    val TRIWARA = listOf("Pasah", "Beteng", "Kajeng")
    val CATURWARA = listOf("Sri", "Laba", "Jaya", "Menala")
    val SADWARA = listOf("Tungleh", "Aryang", "Urukung", "Paniron", "Was", "Maulu")
    val ASTAWARA = listOf("Sri", "Indra", "Guru", "Yama", "Ludra", "Brahma", "Kala", "Uma")
    val SANGAWARA = listOf("Dangu", "Jangur", "Gigis", "Nohan", "Ogan", "Erangan", "Urungan", "Tulus", "Dadi")

    fun wewaran(j: Int): Wewaran {
        val d = Javanese.pawukonDay(j)
        val n = d + 1
        // Jaya / Kala repeat on days 71-73 and Dangu on days 1-4 so 4, 8 and 9 fit 210.
        val catur = if (n in 71..73) 2 else if (n < 71) (n - 1) % 4 else (n - 3) % 4
        val asta = if (n in 71..73) 6 else if (n < 71) (n - 1) % 8 else (n - 3) % 8
        val sanga = if (n <= 4) 0 else (n - 4) % 9
        return Wewaran(n, d / 7, Jdn.weekday(j), Javanese.pasaran(j), d % 3, catur, d % 6, asta, sanga)
    }

    // wuku index, saptawara (0=Redite), pancawara (0=Umanis), key, name
    private data class HolyDay(val wuku: Int, val sapta: Int, val panca: Int, val key: String, val name: String)
    private val HOLY = listOf(
        HolyDay(0, 0, 1, "banyu-pinaruh", "Banyu Pinaruh"),
        HolyDay(0, 3, 4, "pagerwesi", "Hari Raya Pagerwesi"),
        HolyDay(1, 6, 4, "tumpek-landep", "Tumpek Landep"),
        HolyDay(6, 6, 4, "tumpek-wariga", "Tumpek Wariga (Tumpek Bubuh)"),
        HolyDay(9, 3, 3, "sugihan-jawa", "Sugihan Jawa"),
        HolyDay(9, 5, 0, "sugihan-bali", "Sugihan Bali"),
        HolyDay(10, 0, 1, "penyekeban", "Penyekeban"),
        HolyDay(10, 1, 2, "penyajaan", "Penyajaan Galungan"),
        HolyDay(10, 2, 3, "penampahan-galungan", "Penampahan Galungan"),
        HolyDay(10, 3, 4, "galungan", "Hari Raya Galungan"),
        HolyDay(10, 4, 0, "umanis-galungan", "Umanis Galungan"),
        HolyDay(11, 5, 4, "penampahan-kuningan", "Penampahan Kuningan"),
        HolyDay(11, 6, 4, "kuningan", "Hari Raya Kuningan"),
        HolyDay(16, 6, 4, "tumpek-krulut", "Tumpek Krulut"),
        HolyDay(21, 6, 4, "tumpek-kandang", "Tumpek Kandang (Tumpek Uye)"),
        HolyDay(26, 6, 4, "tumpek-wayang", "Tumpek Wayang"),
        HolyDay(29, 6, 0, "saraswati", "Hari Raya Saraswati"),
    )

    /** (key, name) pairs of pawukon holy days on [j]. */
    fun holyDays(j: Int): List<Pair<String, String>> {
        val d = Javanese.pawukonDay(j)
        val wk = d / 7
        val sw = Jdn.weekday(j)
        val pw = Javanese.pasaran(j)
        val out = HOLY.filter { it.wuku == wk && it.sapta == sw && it.panca == pw }.map { it.key to it.name }.toMutableList()
        if (d % 3 == 2 && pw == 4) out += "kajeng-kliwon" to "Kajeng Kliwon"
        if (sw == 2 && pw == 4) out += "anggara-kasih" to "Anggara Kasih"
        if (sw == 3 && pw == 3) out += "buda-cemeng" to "Buda Cemeng"
        if (sw == 3 && pw == 4 && wk != 10 && wk != 0) out += "buda-kliwon" to "Buda Kliwon"
        return out
    }

    // --- Sasih: 30 tithi per lunation; every 63 days one day holds two tithi
    // (ngunaratri). Constants fitted to Nyepi 2006-2026 (all match); penanggal 1
    // then falls on Anggara Pahing Sungsang ("Eka Sungsang ke Pahing").
    private const val NG_PHASE = 17
    private const val TITHI_PHASE = 16
    private fun tithiEnd(j: Int) = j + fdiv(j + NG_PHASE, 63) + TITHI_PHASE
    val SASIH_VALID_FROM = Jdn.fromGregorian(2000, 1, 1)

    private fun label(x: Int) = if (x < 15) LunarLabel(false, x + 1) else LunarLabel(true, x - 14)

    fun lunar(j: Int): BaliLunar {
        val e = tithiEnd(j)
        val ng = e - tithiEnd(j - 1) == 2
        val t = mod(e, 30)
        val tithis = if (ng) listOf(mod(e - 1, 30), t) else listOf(t)
        return BaliLunar(label(t), ng, if (ng) label(tithis[0]) else null, 14 in tithis, 29 in tithis)
    }

    fun isTilem(j: Int) = lunar(j).tilem
    fun isPurnama(j: Int) = lunar(j).purnama
    fun nextTilem(j: Int): Int { var x = j; while (!isTilem(x)) x++; return x }

    /** First Tilem on or after 2 March; reproduces every Nyepi 2006-2026. */
    fun tilemKasanga(year: Int) = nextTilem(Jdn.fromGregorian(year, 3, 2))
    fun nyepi(year: Int) = tilemKasanga(year) + 1

    fun sasih(j: Int): Sasih {
        val year = Jdn.year(j)
        val tk = tilemKasanga(year)
        val start = if (j > tk) tk else tilemKasanga(year - 1)
        val end = if (j > tk) tilemKasanga(year + 1) else tk
        val tilems = mutableListOf<Int>()
        var x = start
        while (x < end) { x = nextTilem(x + 1); tilems += x }
        val names = mutableListOf("Kadasa", "Destha", "Sadha")
        // 13 lunations: an intercalary (nampih) month, shown after Sadha.
        if (tilems.size == 13) names += "Sadha (nampih)"
        names += listOf("Kasa", "Karo", "Katiga", "Kapat", "Kalima", "Kanem", "Kapitu", "Kawolu", "Kasanga")
        val i = tilems.indexOfFirst { j <= it }
        return Sasih(names[i], tilems.size == 13 && i == 3, (if (j > tk) year else year - 1) - 78)
    }
}
