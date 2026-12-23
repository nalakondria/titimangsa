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
import id.titimangsa.core.Reminder
import id.titimangsa.core.Religion

@Composable
fun CalendarScreen(
    vm: AppViewModel,
    onOpenDetail: (Int) -> Unit,
    onAddReminder: () -> Unit,
) {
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
                Text("${Jdn.MONTHS[m - 1]} $y", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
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
                            hasReminder = remDays.containsKey(jj), modifier = Modifier.weight(1f)) {
                            if (jj == vm.selected) onOpenDetail(jj) else vm.select(jj)
                        }
                    }
                }
                j += 7
            }
        }
        Legend()
        Spacer(Modifier.height(12.dp))
        SelectedDayPreview(
            d = vm.day(vm.selected),
            rems = remDays[vm.selected].orEmpty(),
            onOpenDetail = { onOpenDetail(vm.selected) },
            onAddReminder = onAddReminder,
        )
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
        modifier.heightIn(min = 68.dp).background(bg)
            .border(BorderStroke(if (selected) 2.dp else 0.5.dp, if (selected) cs.primary else cs.outline))
            .clickable(onClick = onClick).padding(3.dp)
            .semantics { contentDescription = label },
    ) {
        val alpha = if (inMonth) 1f else 0.45f
        Box(
            Modifier.then(if (today) Modifier.background(cs.primary, RoundedCornerShape(6.dp)) else Modifier).padding(horizontal = if (today) 4.dp else 0.dp),
        ) {
            Text("${d.gregorian.day}", fontSize = 17.sp, fontWeight = FontWeight.ExtraBold,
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
        Text("Titik warna = agama/tradisi · ● kuning Purnama · ● gelap Tilem · ○ pengingat · ketuk ulang tanggal terpilih untuk detail",
            fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SelectedDayPreview(
    d: DayInfo,
    rems: List<Reminder>,
    onOpenDetail: () -> Unit,
    onAddReminder: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Column(
        Modifier
            .fillMaxWidth()
            .background(cs.surfaceVariant, RoundedCornerShape(16.dp))
            .border(BorderStroke(1.dp, cs.outline), RoundedCornerShape(16.dp))
            .clickable(onClick = onOpenDetail)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    "${Jdn.DAYS[d.weekday]} ${d.weton.pasaranName}",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (d.isHoliday) cs.primary else cs.onSurface,
                )
                Text(
                    "${d.gregorian.day} ${Jdn.MONTHS[d.gregorian.month - 1]} ${d.gregorian.year} · Neptu ${d.weton.neptu}",
                    fontSize = 12.sp,
                    color = cs.onSurfaceVariant,
                )
            }
            Text("Detail ›", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = cs.primary)
        }
        Text(
            "${d.jawa.day} ${d.jawa.monthName} ${d.jawa.year} AJ · ${d.hijri.day} ${d.hijri.monthName} ${d.hijri.year} H",
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            "Sasih ${d.sasih.name} (${d.baliLunar.label}) · Wuku ${d.bali.wuku}",
            fontSize = 12.sp,
            color = cs.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (d.events.isNotEmpty() || rems.isNotEmpty()) {
            HorizontalDivider(Modifier.padding(vertical = 2.dp))
            val summary = buildList {
                d.events.take(2).forEach { add(it.title) }
                if (d.events.size > 2) add("+${d.events.size - 2} hari istimewa")
                if (rems.isNotEmpty()) add("${rems.size} pengingat")
            }.joinToString(" · ")
            Text(summary, fontSize = 12.sp, color = cs.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.height(2.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onOpenDetail,
                modifier = Modifier.weight(1f).height(44.dp),
                shape = RoundedCornerShape(10.dp),
            ) {
                Text("Lihat Detail", fontWeight = FontWeight.SemiBold)
            }
            OutlinedButton(
                onClick = onAddReminder,
                modifier = Modifier.height(44.dp),
                shape = RoundedCornerShape(10.dp),
            ) {
                Text("+ Pengingat")
            }
        }
    }
}
