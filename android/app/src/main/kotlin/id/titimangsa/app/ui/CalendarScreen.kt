package id.titimangsa.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.titimangsa.app.AppViewModel
import id.titimangsa.app.Scheduler
import id.titimangsa.core.DayInfo
import id.titimangsa.core.Jdn
import id.titimangsa.core.PhaseType
import id.titimangsa.core.Reminder
import id.titimangsa.core.Religion

@Composable
fun CalendarScreen(vm: AppViewModel, onAddReminder: () -> Unit) {
    val y = vm.year; val m = vm.month
    @Suppress("UNUSED_VARIABLE") val v = vm.version
    val first = Jdn.fromGregorian(y, m, 1)
    val last = first + Jdn.daysInMonth(y, m) - 1
    val start = first - Jdn.weekday(first)
    val end = last + (6 - Jdn.weekday(last))
    var remDays by remember { mutableStateOf<Map<Int, List<Reminder>>>(emptyMap()) }
    LaunchedEffect(start, end, vm.reminders, vm.settings) { remDays = vm.reminderDays(start, end) }
    val today = Scheduler.todayJdn()

    Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = { vm.shiftMonth(-1) }, modifier = Modifier.semantics { contentDescription = "Bulan sebelumnya" }) { Text("‹", fontSize = 22.sp) }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("${Jdn.MONTHS[m - 1]} $y", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
                Text(monthSummary(vm, first, last), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            }
            OutlinedButton(onClick = { vm.shiftMonth(1) }, modifier = Modifier.semantics { contentDescription = "Bulan berikutnya" }) { Text("›", fontSize = 22.sp) }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            TextButton(onClick = { vm.select(today) }) { Text("Hari ini") }
        }
        Row(Modifier.fillMaxWidth()) {
            Jdn.DAYS_SHORT.forEachIndexed { i, d ->
                Text(d, Modifier.weight(1f).padding(4.dp), fontSize = 12.sp, fontWeight = FontWeight.Bold,
                    color = if (i == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Column(
            Modifier.border(BorderStroke(1.dp, MaterialTheme.colorScheme.outline))
                .pointerInput(y, m) {
                    var total = 0f
                    detectHorizontalDragGestures(
                        onDragEnd = { if (total > 120) vm.shiftMonth(-1) else if (total < -120) vm.shiftMonth(1); total = 0f },
                    ) { _, dx -> total += dx }
                },
        ) {
            var j = start
            while (j <= end) {
                Row(Modifier.fillMaxWidth()) {
                    for (k in 0 until 7) {
                        val jj = j + k
                        DayCell(vm.day(jj), inMonth = jj in first..last, today = jj == today, selected = jj == vm.selected,
                            hasReminder = remDays.containsKey(jj), modifier = Modifier.weight(1f)) { vm.select(jj) }
                    }
                }
                j += 7
            }
        }
        Legend()
        Spacer(Modifier.height(12.dp))
        DayDetail(vm.day(vm.selected), remDays[vm.selected].orEmpty(), vm.settings.utcOffset, onAddReminder)
        Spacer(Modifier.height(24.dp))
    }
}

private fun monthSummary(vm: AppViewModel, a: Int, b: Int): String {
    val x = vm.day(a); val z = vm.day(b)
    fun span(p: String, q: String) = if (p == q) p else "$p–$q"
    return "${span(x.jawa.monthName, z.jawa.monthName)} ${z.jawa.year} · ${span(x.hijri.monthName, z.hijri.monthName)} ${z.hijri.year} H · " +
        "Sasih ${span(x.sasih.name, z.sasih.name)}"
}

@Composable
private fun DayCell(d: DayInfo, inMonth: Boolean, today: Boolean, selected: Boolean, hasReminder: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val red = d.isHoliday
    val bg = when { selected -> cs.primary.copy(alpha = 0.12f); !inMonth -> cs.surfaceVariant; else -> Color.Transparent }
    val religions = d.events.filter { !it.cycle || it.key == "bali-purnama" || it.key == "bali-tilem" }
        .flatMap { it.religions }.filter { it != Religion.ASTRONOMI }.distinct().take(4)
    val label = "${Jdn.DAYS[d.weekday]} ${d.weton.pasaranName}, ${d.gregorian.day} ${Jdn.MONTHS[d.gregorian.month - 1]}" +
        d.events.filter { !it.cycle }.joinToString("") { ", " + it.title }
    Column(
        modifier.heightIn(min = 70.dp).background(bg)
            .border(BorderStroke(if (selected) 2.dp else 0.5.dp, if (selected) cs.primary else cs.outline))
            .clickable(onClick = onClick).padding(3.dp)
            .semantics { contentDescription = label },
    ) {
        val alpha = if (inMonth) 1f else 0.45f
        Box(
            Modifier.then(if (today) Modifier.background(cs.primary, RoundedCornerShape(6.dp)) else Modifier).padding(horizontal = if (today) 4.dp else 0.dp),
        ) {
            Text("${d.gregorian.day}", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold,
                color = (if (today) Color.White else if (red) cs.primary else cs.onSurface).copy(alpha = alpha))
        }
        Text(d.weton.pasaranName, fontSize = 10.sp, color = cs.onSurfaceVariant.copy(alpha = alpha), maxLines = 1)
        Text("${d.jawa.day} · ${d.hijri.day}", fontSize = 9.sp, color = cs.onSurfaceVariant.copy(alpha = alpha), maxLines = 1, overflow = TextOverflow.Clip)
        Spacer(Modifier.weight(1f, fill = false))
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
            if (d.baliLunar.purnama) Box(Modifier.size(9.dp).background(Color(0xFFF2C230), CircleShape))
            if (d.baliLunar.tilem) Box(Modifier.size(9.dp).background(cs.onSurface, CircleShape))
            religions.forEach { Box(Modifier.size(6.dp).background(religionColor(it), CircleShape)) }
            if (hasReminder) Box(Modifier.size(6.dp).border(1.5.dp, cs.primary, CircleShape))
        }
    }
}

@Composable
private fun Legend() {
    Column(Modifier.padding(top = 8.dp)) {
        Text("Titik warna = agama/tradisi hari istimewa · ● kuning Purnama Bali · ● gelap Tilem Bali · ○ pengingat",
            fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun DayDetail(d: DayInfo, rems: List<Reminder>, tz: Double, onAddReminder: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().background(cs.surfaceVariant, RoundedCornerShape(16.dp)).padding(16.dp)) {
        Text("${Jdn.DAYS[d.weekday]} ${d.weton.pasaranName}", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
        Text("${d.gregorian.day} ${Jdn.MONTHS[d.gregorian.month - 1]} ${d.gregorian.year}", color = cs.onSurfaceVariant)
        if (d.events.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            d.events.forEach { e ->
                val c = religionColor(e.religions.first())
                Row(Modifier.fillMaxWidth().padding(vertical = 3.dp).background(cs.background, RoundedCornerShape(8.dp)), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.width(4.dp).height(36.dp).background(c, RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp)))
                    Column(Modifier.padding(horizontal = 10.dp, vertical = 4.dp)) {
                        Text(e.title, fontWeight = FontWeight.SemiBold, color = c, fontSize = 14.sp)
                        Text(e.religions.joinToString { it.label } + if (e.holiday) " · libur nasional" else "", fontSize = 11.sp, color = cs.onSurfaceVariant)
                    }
                }
            }
        }
        Section("Jawa", listOf(
            "Tanggal" to "${d.jawa.day} ${d.jawa.monthName} ${d.jawa.year} AJ",
            "Tahun" to "${d.jawa.yearName} (${d.jawa.yearLength} hari)",
            "Weton" to "${d.weton.dina} ${d.weton.pasaranName}",
            "Neptu" to "${d.weton.neptuDina} + ${d.weton.neptuPasaran} = ${d.weton.neptu}",
            "Wuku" to d.wukuJawa,
            "Kurup" to d.jawa.kurupName,
        ))
        Section("Hijriyah", listOf("Tanggal" to "${d.hijri.day} ${d.hijri.monthName} ${d.hijri.year} H"))
        Section("Bali", listOf(
            "Wuku" to "${d.bali.wuku} (hari ke-${d.bali.pawukonDay})",
            "Sasih" to "${d.sasih.name}, Saka ${d.sasih.saka}",
            "Hari bulan" to d.baliLunar.toString(),
            "Wewaran" to listOf(
                id.titimangsa.core.Balinese.SAPTAWARA[d.bali.saptawara], id.titimangsa.core.Balinese.PANCAWARA[d.bali.pancawara],
                id.titimangsa.core.Balinese.TRIWARA[d.bali.triwara], id.titimangsa.core.Balinese.CATURWARA[d.bali.caturwara],
                id.titimangsa.core.Balinese.SADWARA[d.bali.sadwara], id.titimangsa.core.Balinese.ASTAWARA[d.bali.astawara],
                id.titimangsa.core.Balinese.SANGAWARA[d.bali.sangawara]).joinToString(" · "),
        ))
        if (d.sasihApproximate) Text("Sasih sebelum tahun 2000 memakai pengalantaka lain; nilai bulan Bali bisa meleset.", fontSize = 12.sp, color = cs.onSurfaceVariant)
        Section("Imlek (Khonghucu)", listOf(
            "Tanggal" to d.chinese.toString(),
            "Tahun" to "${d.chinese.kongzili} Kongzili · Shio ${d.chinese.zodiac} ${d.chinese.element}",
        ))
        Section("Buddha", listOf("Tahun" to "${d.buddhistEra} BE"))
        Section("Bulan (astronomi)", if (d.moon.isEmpty()) listOf("" to "Tidak ada purnama atau bulan baru hari ini")
        else d.moon.map { (if (it.type == PhaseType.FULL) "Purnama" else "Bulan baru") to "${it.localTime(tz)} (UTC+${tz.toInt()})" })
        Section("Pengingat", if (rems.isEmpty()) listOf("" to "Tidak ada") else rems.map { it.timeText to it.title })
        Spacer(Modifier.height(12.dp))
        Button(onClick = onAddReminder, modifier = Modifier.fillMaxWidth().height(48.dp)) { Text("Buat pengingat dari hari ini") }
    }
}

@Composable
private fun Section(title: String, rows: List<Pair<String, String>>) {
    Spacer(Modifier.height(12.dp))
    Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp)
    HorizontalDivider(Modifier.padding(vertical = 4.dp))
    rows.forEach { (k, v) ->
        Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
            if (k.isNotEmpty()) Text(k, Modifier.width(100.dp), fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(v, Modifier.weight(1f), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}
