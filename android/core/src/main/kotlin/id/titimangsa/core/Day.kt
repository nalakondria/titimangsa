package id.titimangsa.core

enum class Religion(val label: String) {
    NASIONAL("Nasional"),
    ISLAM("Islam"),
    KRISTEN("Kristen Protestan"),
    KATOLIK("Katolik"),
    HINDU("Hindu"),
    BUDDHA("Buddha"),
    KHONGHUCU("Khonghucu"),
    KEJAWEN("Jawa / Kejawen"),
    ASTRONOMI("Astronomi"),
}

/**
 * One special day. [holiday] marks a national public holiday (tanggal merah).
 * [first] is false on the 2nd/3rd day of a multi-day range, null otherwise.
 * [cycle] marks frequent recurring days (Kajeng Kliwon, Jumat Kliwon...) so
 * lists can hide them.
 */
data class DayEvent(
    val key: String,
    val title: String,
    val religions: Set<Religion>,
    val holiday: Boolean = false,
    val first: Boolean? = null,
    val cycle: Boolean = false,
)

data class Settings(
    val hijriOffset: Int = 0,
    val kurup: Kurup = Kurup.ASAPON,
    val utcOffset: Double = 7.0,
)

data class DayInfo(
    val jdn: Int,
    val gregorian: GDate,
    val weekday: Int,
    val hijri: HijriDate,
    val jawa: JawaDate,
    val weton: Weton,
    val wukuIndex: Int,
    val bali: Wewaran,
    val baliLunar: BaliLunar,
    val sasih: Sasih,
    val chinese: ChineseDate,
    val buddhistEra: Int,
    val moon: List<MoonPhase>,
    val events: List<DayEvent>,
) {
    val isHoliday get() = weekday == 0 || events.any { it.holiday }
    val wukuJawa get() = Javanese.WUKU[wukuIndex]
    val sasihApproximate get() = jdn < Balinese.SASIH_VALID_FROM
}

/** Per-year anchors that are expensive to compute, cached. */
private class YearAnchors(year: Int) {
    val easter = Christian.easter(year)
    val advent1 = Christian.adventOne(year)
    val epiphany = Christian.epiphanySunday(year)
    val nyepi = Balinese.nyepi(year)
    val imlek = Chinese.newYear(year)
    val qingming = Chinese.qingming(year)
    val dongzhi = Chinese.dongzhi(year)
    val waisak = Buddhist.waisakPhase(year)
    val magha = Buddhist.maghaPuja(year)
    val asadha = Buddhist.asadha(year)
    val pavarana = Buddhist.pavarana(year)
}

object Calendar {
    private val anchors = HashMap<Int, YearAnchors>()
    private fun anchors(y: Int) = synchronized(anchors) { anchors.getOrPut(y) { YearAnchors(y) } }

    private val I = setOf(Religion.ISLAM)
    private val K = setOf(Religion.KRISTEN, Religion.KATOLIK)
    private val KP = setOf(Religion.KRISTEN)
    private val KK = setOf(Religion.KATOLIK)
    private val H = setOf(Religion.HINDU)
    private val B = setOf(Religion.BUDDHA)
    private val C = setOf(Religion.KHONGHUCU)
    private val J = setOf(Religion.KEJAWEN)
    private val N = setOf(Religion.NASIONAL)

    private val GREG_FIXED = mapOf(
        "1-1" to DayEvent("greg-1-1", "Tahun Baru Masehi", N, holiday = true),
        "5-1" to DayEvent("greg-5-1", "Hari Buruh Internasional", N, holiday = true),
        "6-1" to DayEvent("greg-6-1", "Hari Lahir Pancasila", N, holiday = true),
        "8-17" to DayEvent("greg-8-17", "Hari Kemerdekaan RI", N, holiday = true),
        "12-24" to DayEvent("malam-natal", "Malam Natal", K),
        "12-25" to DayEvent("natal", "Hari Raya Natal", K, holiday = true),
        "12-26" to DayEvent("natal-2", "Hari Natal kedua", K),
        "10-31" to DayEvent("reformasi", "Hari Reformasi Gereja", KP),
        "3-19" to DayEvent("st-yusuf", "Hari Raya St. Yusuf", KK),
        "3-25" to DayEvent("kabar-sukacita", "Hari Raya Kabar Sukacita", KK),
        "6-29" to DayEvent("petrus-paulus", "Hari Raya St. Petrus dan Paulus", KK),
        "8-15" to DayEvent("maria-diangkat", "Hari Raya Maria Diangkat ke Surga", KK),
        "11-1" to DayEvent("orang-kudus", "Hari Raya Semua Orang Kudus", KK),
        "11-2" to DayEvent("arwah", "Peringatan Arwah Semua Orang Beriman", KK),
        "12-8" to DayEvent("maria-dikandung", "Hari Raya Maria Dikandung Tanpa Noda", KK),
    )
    private val CATHOLIC_JAN1 = DayEvent("maria-bunda-allah", "Hari Raya Santa Maria Bunda Allah", KK)

    /** Offsets from Easter Sunday. */
    private val EASTER = listOf(
        -46 to DayEvent("rabu-abu", "Rabu Abu (awal Prapaskah)", K),
        -7 to DayEvent("minggu-palma", "Minggu Palma", K),
        -3 to DayEvent("kamis-putih", "Kamis Putih", K),
        -2 to DayEvent("jumat-agung", "Jumat Agung (Wafat Isa Almasih)", K, holiday = true),
        -1 to DayEvent("sabtu-suci", "Sabtu Suci / Malam Paskah", K),
        0 to DayEvent("paskah", "Hari Raya Paskah", K, holiday = true),
        39 to DayEvent("kenaikan", "Kenaikan Isa Almasih", K, holiday = true),
        49 to DayEvent("pentakosta", "Hari Raya Pentakosta", K),
        56 to DayEvent("trinitas", "Hari Raya Tritunggal Mahakudus", K),
        63 to DayEvent("tubuh-darah", "Hari Raya Tubuh dan Darah Kristus", KK),
        68 to DayEvent("hati-kudus", "Hari Raya Hati Yesus Yang Mahakudus", KK),
    )

    private val HIJRI_DAYS = mapOf(
        "1-1" to DayEvent("tahun-baru-islam", "Tahun Baru Islam", I, holiday = true),
        "1-10" to DayEvent("asyura", "Hari Asyura", I),
        "3-12" to DayEvent("maulid", "Maulid Nabi Muhammad SAW", I, holiday = true),
        "7-27" to DayEvent("isra-miraj", "Isra Mi'raj Nabi Muhammad SAW", I, holiday = true),
        "8-15" to DayEvent("nisfu-syaban", "Nisfu Sya'ban", I),
        "9-1" to DayEvent("awal-ramadhan", "Awal Puasa Ramadhan", I),
        "9-17" to DayEvent("nuzulul-quran", "Nuzulul Qur'an", I),
        "9-21" to DayEvent("lailatul-qadar", "Awal sepuluh malam terakhir (Lailatul Qadar)", I),
        "10-1" to DayEvent("idul-fitri", "Hari Raya Idul Fitri", I, holiday = true),
        "10-2" to DayEvent("idul-fitri-2", "Idul Fitri hari kedua", I, holiday = true),
        "10-8" to DayEvent("lebaran-ketupat", "Lebaran Ketupat", I + J),
        "12-8" to DayEvent("tarwiyah", "Hari Tarwiyah", I),
        "12-9" to DayEvent("arafah", "Hari Arafah", I),
        "12-10" to DayEvent("idul-adha", "Hari Raya Idul Adha", I, holiday = true),
        "12-11" to DayEvent("tasyrik", "Hari Tasyrik", I, first = true),
        "12-12" to DayEvent("tasyrik", "Hari Tasyrik", I, first = false),
        "12-13" to DayEvent("tasyrik", "Hari Tasyrik", I, first = false),
    )

    private val JAWA_DAYS = mapOf(
        "1-1" to DayEvent("satu-sura", "Satu Sura (Tahun Baru Jawa)", J),
        "3-12" to DayEvent("grebeg-mulud", "Grebeg Mulud", J),
        "10-1" to DayEvent("grebeg-sawal", "Grebeg Sawal", J),
        "12-10" to DayEvent("grebeg-besar", "Grebeg Besar", J),
    )

    private val CHINESE_DAYS = mapOf(
        "1-1" to DayEvent("imlek", "Tahun Baru Imlek", C, holiday = true),
        "1-9" to DayEvent("king-thi-kong", "Sembahyang King Thi Kong (Tuhan Yang Maha Esa)", C),
        "1-15" to DayEvent("cap-go-meh", "Cap Go Meh", C),
        "2-18" to DayEvent("wafat-kongzi", "Peringatan Wafat Nabi Kongzi", C),
        "5-5" to DayEvent("peh-cun", "Peh Cun (Duan Wu)", C),
        "7-15" to DayEvent("cioko", "Sembahyang Cioko (Zhong Yuan)", C),
        "8-15" to DayEvent("tiong-ciu", "Tiong Ciu Pia (Festival Kue Bulan)", C),
        "8-27" to DayEvent("lahir-kongzi", "Hari Lahir Nabi Kongzi", C),
        "12-24" to DayEvent("ji-si-siang-ang", "Sembahyang Ji Si Siang Ang (Toapekong naik)", C),
    )

    fun describe(j: Int, s: Settings = Settings()): DayInfo {
        val g = Jdn.toGregorian(j)
        val wd = Jdn.weekday(j)
        val h = Hijri.fromJdn(j, s.hijriOffset)
        val jw = Javanese.fromJdn(j, s.kurup)
        val wt = Javanese.weton(j)
        val bali = Balinese.wewaran(j)
        val lunar = Balinese.lunar(j)
        val sasih = Balinese.sasih(j)
        val cn = Chinese.fromJdn(j)
        val a = anchors(g.year)
        val ev = mutableListOf<DayEvent>()

        // Nasional + Christian fixed dates
        GREG_FIXED["${g.month}-${g.day}"]?.let { ev += it }
        if (g.month == 1 && g.day == 1) ev += CATHOLIC_JAN1

        // Christian moveable feasts
        for ((off, e) in EASTER) if (j == a.easter + off) ev += e
        for (i in 0 until 4) if (j == a.advent1 + 7 * i) ev += DayEvent("advent", "Minggu Adven ${"I".repeat(i + 1).replace("IIII", "IV")}", K, first = i == 0)
        if (j == a.advent1 - 7) ev += DayEvent("kristus-raja", "Hari Raya Kristus Raja Semesta Alam", KK)
        if (j == a.epiphany) ev += DayEvent("epifani", "Hari Raya Penampakan Tuhan (Epifani)", KK)

        // Islam
        HIJRI_DAYS["${h.month}-${h.day}"]?.let { ev += it }
        if (h.month == 9 && h.day == h.monthLength) ev += DayEvent("takbiran", "Malam Takbiran", I)
        if (h.day in 13..15) ev += DayEvent("ayyamul-bidh", "Ayyamul Bidh (${h.day} ${h.monthName})", I, first = h.day == 13, cycle = true)

        // Jawa / Kejawen
        JAWA_DAYS["${jw.month}-${jw.day}"]?.let { ev += it }
        if (jw.day in 13..15) ev += DayEvent("jawa-purnama", "Purnama Jawa (${jw.day} ${jw.monthName})", J, first = jw.day == 13, cycle = true)
        val fromEnd = jw.monthLength - jw.day
        if (fromEnd <= 2) ev += DayEvent("jawa-tilem", "Tilem Jawa (${jw.day} ${jw.monthName})", J, first = fromEnd == 2, cycle = true)
        if (jw.month == 2 && wd == 3 && jw.day + 7 > jw.monthLength) ev += DayEvent("rebo-wekasan", "Rebo Wekasan", J + I)
        if (wd == 2 && wt.pasaran == 4) ev += DayEvent("selasa-kliwon", "Selasa Kliwon", J, cycle = true)
        if (wd == 5 && wt.pasaran == 4) ev += DayEvent("jumat-kliwon", "Jumat Kliwon", J, cycle = true)
        if (wd == 5 && wt.pasaran == 0) ev += DayEvent("jumat-legi", "Jumat Legi", J, cycle = true)

        // Hindu (Bali)
        if (lunar.purnama) ev += DayEvent("bali-purnama", "Purnama ${sasih.name}", H)
        if (lunar.tilem) ev += DayEvent("bali-tilem", "Tilem ${sasih.name}", H)
        if (sasih.name == "Kapitu" && lunar.label.pangelong && lunar.label.day == 14) ev += DayEvent("siwaratri", "Hari Suci Siwaratri", H)
        if (j == a.nyepi - 1) ev += DayEvent("pengerupukan", "Pengerupukan (Tawur Kesanga)", H)
        if (j == a.nyepi) ev += DayEvent("nyepi", "Hari Raya Nyepi (Tahun Baru Saka ${g.year - 78})", H, holiday = true)
        if (j == a.nyepi + 1) ev += DayEvent("ngembak-geni", "Ngembak Geni", H)
        for ((key, name) in Balinese.holyDays(j)) {
            val cyc = key in setOf("kajeng-kliwon", "anggara-kasih", "buda-cemeng", "buda-kliwon")
            ev += DayEvent(key, name, H, cycle = cyc)
        }

        // Buddha
        if (j == a.waisak.localJdn(7.0)) ev += DayEvent("waisak", "Hari Raya Waisak ${g.year + 544} BE (purnama ${a.waisak.localTime(7.0)} WIB)", B, holiday = true)
        if (j == a.magha) ev += DayEvent("magha-puja", "Magha Puja", B)
        if (j == a.asadha) ev += DayEvent("asadha", "Asadha", B)
        if (j == a.asadha + 1) ev += DayEvent("vassa", "Awal masa Vassa", B)
        if (j == a.pavarana) ev += DayEvent("pavarana", "Pavarana (akhir Vassa)", B)
        if (j == a.pavarana + 1) ev += DayEvent("kathina", "Awal bulan Kathina", B)

        // Khonghucu
        if (!cn.leap) CHINESE_DAYS["${cn.month}-${cn.day}"]?.let { e ->
            ev += if (e.key == "imlek") e.copy(title = "Tahun Baru Imlek ${cn.kongzili} Kongzili (Shio ${cn.zodiac} ${cn.element})") else e
        }
        if (!cn.leap && cn.month == 12 && cn.day == cn.monthLength) ev += DayEvent("chu-xi", "Malam Tahun Baru Imlek (Tutup Tahun)", C)
        if (j == a.qingming) ev += DayEvent("ceng-beng", "Ceng Beng (Qingming)", C)
        if (j == a.dongzhi) ev += DayEvent("tang-ce", "Tang Ce / Dongzhi (Sembahyang Onde)", C)
        if (cn.day == 1 || cn.day == 15) ev += DayEvent(if (cn.day == 1) "ce-it" else "cap-go", if (cn.day == 1) "Ce It (1 bulan Imlek)" else "Cap Go (15 bulan Imlek)", C, cycle = true)

        // Astronomy
        val moon = Astro.phasesBetween(j, j, s.utcOffset)
        for (m in moon) {
            val full = m.type == PhaseType.FULL
            ev += DayEvent(if (full) "moon-full" else "moon-new", "${if (full) "Bulan purnama" else "Bulan baru"} ${m.localTime(s.utcOffset)}", setOf(Religion.ASTRONOMI), cycle = true)
        }

        return DayInfo(j, g, wd, h, jw, wt, bali.wukuIndex, bali, lunar, sasih, cn, Buddhist.era(j), moon, ev)
    }

    /** Special-day keys a reminder can follow, with labels; true = multi-day range. */
    val SPECIAL_KEYS: List<Triple<String, String, Boolean>> = listOf(
        Triple("jawa-purnama", "Purnama Jawa (tanggal 13-15)", true),
        Triple("jawa-tilem", "Tilem Jawa (3 hari terakhir)", true),
        Triple("ayyamul-bidh", "Ayyamul Bidh (13-15 Hijriyah)", true),
        Triple("bali-purnama", "Purnama Bali", false),
        Triple("bali-tilem", "Tilem Bali", false),
        Triple("kajeng-kliwon", "Kajeng Kliwon", false),
        Triple("anggara-kasih", "Anggara Kasih", false),
        Triple("buda-cemeng", "Buda Cemeng", false),
        Triple("buda-kliwon", "Buda Kliwon", false),
        Triple("galungan", "Galungan", false),
        Triple("kuningan", "Kuningan", false),
        Triple("saraswati", "Saraswati", false),
        Triple("pagerwesi", "Pagerwesi", false),
        Triple("tumpek-landep", "Tumpek Landep", false),
        Triple("tumpek-wayang", "Tumpek Wayang", false),
        Triple("nyepi", "Nyepi", false),
        Triple("siwaratri", "Siwaratri", false),
        Triple("selasa-kliwon", "Selasa Kliwon", false),
        Triple("jumat-kliwon", "Jumat Kliwon", false),
        Triple("jumat-legi", "Jumat Legi", false),
        Triple("satu-sura", "Satu Sura", false),
        Triple("tahun-baru-islam", "Tahun Baru Islam", false),
        Triple("awal-ramadhan", "Awal Ramadhan", false),
        Triple("idul-fitri", "Idul Fitri", false),
        Triple("idul-adha", "Idul Adha", false),
        Triple("maulid", "Maulid Nabi", false),
        Triple("isra-miraj", "Isra Mi'raj", false),
        Triple("rabu-abu", "Rabu Abu", false),
        Triple("jumat-agung", "Jumat Agung", false),
        Triple("paskah", "Paskah", false),
        Triple("kenaikan", "Kenaikan Isa Almasih", false),
        Triple("pentakosta", "Pentakosta", false),
        Triple("advent", "Minggu Adven", false),
        Triple("natal", "Natal", false),
        Triple("waisak", "Waisak", false),
        Triple("magha-puja", "Magha Puja", false),
        Triple("asadha", "Asadha", false),
        Triple("imlek", "Imlek", false),
        Triple("cap-go-meh", "Cap Go Meh", false),
        Triple("ce-it", "Ce It (1 Imlek tiap bulan)", false),
        Triple("cap-go", "Cap Go (15 Imlek tiap bulan)", false),
        Triple("ceng-beng", "Ceng Beng", false),
        Triple("moon-full", "Bulan purnama (astronomi)", false),
        Triple("moon-new", "Bulan baru (astronomi)", false),
    )
}
