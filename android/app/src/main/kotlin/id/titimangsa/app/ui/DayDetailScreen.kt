package id.titimangsa.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.titimangsa.app.AppViewModel
import id.titimangsa.app.Scheduler
import id.titimangsa.core.Balinese
import id.titimangsa.core.Jdn
import id.titimangsa.core.PhaseType
import id.titimangsa.core.Reminder

@Composable
fun DayDetailScreen(
    vm: AppViewModel,
    jdn: Int,
    onSelectDay: (Int) -> Unit,
    onBack: () -> Unit,
    onOpenCalendar: () -> Unit,
    onAddReminder: () -> Unit,
) {
    BackHandler(onBack = onBack)

    @Suppress("UNUSED_VARIABLE") val v = vm.version
    val d = vm.day(jdn)
    val today = Scheduler.todayJdn()
    val tz = vm.settings.utcOffset

    var rems by remember { mutableStateOf<List<Reminder>>(emptyList()) }
    LaunchedEffect(jdn, vm.reminders, vm.settings) {
        rems = vm.reminderDays(jdn, jdn)[jdn].orEmpty()
    }

    val cs = MaterialTheme.colorScheme

    Scaffold(
        topBar = {
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(Sogan)
                    .statusBarsPadding()
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Kembali",
                        tint = SoganInk,
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        "Detail Hari",
                        color = SoganInk,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        "${d.gregorian.day} ${Jdn.MONTHS[d.gregorian.month - 1]} ${d.gregorian.year}",
                        color = SoganInk.copy(alpha = 0.8f),
                        fontSize = 12.sp,
                    )
                }
                IconButton(onClick = { onSelectDay(jdn - 1) }) {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Hari sebelumnya",
                        tint = SoganInk,
                    )
                }
                IconButton(onClick = { onSelectDay(jdn + 1) }) {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Hari berikutnya",
                        tint = SoganInk,
                    )
                }
            }
        },
    ) { pad ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(pad)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Header summary banner
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = cs.surfaceVariant,
                border = BorderStroke(1.dp, cs.outline),
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier
                            .size(64.dp)
                            .background(if (d.isHoliday) cs.primary else Sogan, RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "${d.gregorian.day}",
                            fontSize = 30.sp,
                            fontWeight = FontWeight.Black,
                            color = if (d.isHoliday) Color.White else SoganInk,
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            "${Jdn.DAYS[d.weekday]} ${d.weton.pasaranName}",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (d.isHoliday) cs.primary else cs.onSurface,
                        )
                        Text(
                            "${d.gregorian.day} ${Jdn.MONTHS[d.gregorian.month - 1]} ${d.gregorian.year}",
                            fontSize = 14.sp,
                            color = cs.onSurfaceVariant,
                        )
                        if (jdn == today) {
                            Text("Hari ini", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = cs.primary)
                        }
                    }
                }
            }

            // Special days
            if (d.events.isNotEmpty()) {
                DetailCard("Hari Istimewa (${d.events.size})") {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        d.events.forEach { e ->
                            val c = religionColor(e.religions.first())
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .background(cs.background, RoundedCornerShape(8.dp)),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(Modifier.width(4.dp).height(40.dp).background(c, RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp)))
                                Column(Modifier.padding(horizontal = 10.dp, vertical = 5.dp)) {
                                    Text(e.title, fontWeight = FontWeight.SemiBold, color = c, fontSize = 14.sp)
                                    Text(
                                        e.religions.joinToString { it.label } + if (e.holiday) " · libur nasional" else "",
                                        fontSize = 11.sp,
                                        color = cs.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            DetailCard("Jawa") {
                DetailRows(
                    listOf(
                        "Tanggal" to "${d.jawa.day} ${d.jawa.monthName} ${d.jawa.year} AJ",
                        "Tahun" to "${d.jawa.yearName} (${d.jawa.yearLength} hari)",
                        "Weton" to "${d.weton.dina} ${d.weton.pasaranName}",
                        "Neptu" to "${d.weton.neptuDina} + ${d.weton.neptuPasaran} = ${d.weton.neptu}",
                        "Wuku" to d.wukuJawa,
                        "Kurup" to d.jawa.kurupName,
                    ),
                )
            }

            DetailCard("Hijriyah") {
                val rows = buildList {
                    add("Tanggal" to "${d.hijri.day} ${d.hijri.monthName} ${d.hijri.year} H")
                    if (vm.settings.hijriOffset != 0) {
                        add("Koreksi" to "${if (vm.settings.hijriOffset > 0) "+" else ""}${vm.settings.hijriOffset} hari (pengaturan)")
                    }
                }
                DetailRows(rows)
            }

            DetailCard("Bali") {
                DetailRows(
                    listOf(
                        "Wuku" to "${d.bali.wuku} (hari ke-${d.bali.pawukonDay})",
                        "Sasih" to "${d.sasih.name}, Saka ${d.sasih.saka}",
                        "Hari bulan" to d.baliLunar.toString(),
                        "Wewaran" to listOf(
                            Balinese.SAPTAWARA[d.bali.saptawara],
                            Balinese.PANCAWARA[d.bali.pancawara],
                            Balinese.TRIWARA[d.bali.triwara],
                            Balinese.CATURWARA[d.bali.caturwara],
                            Balinese.SADWARA[d.bali.sadwara],
                            Balinese.ASTAWARA[d.bali.astawara],
                            Balinese.SANGAWARA[d.bali.sangawara],
                        ).joinToString(" · "),
                    ),
                )
                if (d.sasihApproximate) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Sasih sebelum tahun 2000 memakai pengalantaka lain; nilai bulan Bali bisa meleset.",
                        fontSize = 12.sp,
                        color = cs.onSurfaceVariant,
                    )
                }
            }

            DetailCard("Imlek (Khonghucu)") {
                DetailRows(
                    listOf(
                        "Tanggal" to d.chinese.toString(),
                        "Tahun" to "${d.chinese.kongzili} Kongzili · Shio ${d.chinese.zodiac} ${d.chinese.element}",
                    ),
                )
            }

            DetailCard("Buddha") {
                DetailRows(listOf("Tahun" to "${d.buddhistEra} BE"))
            }

            DetailCard("Bulan (astronomi)") {
                DetailRows(
                    if (d.moon.isEmpty()) listOf("" to "Tidak ada purnama atau bulan baru hari ini")
                    else d.moon.map { (if (it.type == PhaseType.FULL) "Purnama" else "Bulan baru") to "${it.localTime(tz)} (UTC+${tz.toInt()})" },
                )
            }

            DetailCard("Pengingat") {
                DetailRows(if (rems.isEmpty()) listOf("" to "Tidak ada") else rems.map { it.timeText to it.title })
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onAddReminder,
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text("Buat Pengingat", fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = onOpenCalendar,
                    modifier = Modifier.height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text("Kalender")
                }
            }

            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun DetailCard(title: String, content: @Composable () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = cs.surfaceVariant,
        border = BorderStroke(1.dp, cs.outline),
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = cs.onSurface)
            HorizontalDivider(Modifier.padding(vertical = 6.dp))
            content()
        }
    }
}

@Composable
private fun DetailRows(rows: List<Pair<String, String>>) {
    rows.forEach { (k, v) ->
        Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
            if (k.isNotEmpty()) {
                Text(
                    k,
                    Modifier.width(96.dp),
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(v, Modifier.weight(1f), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}
