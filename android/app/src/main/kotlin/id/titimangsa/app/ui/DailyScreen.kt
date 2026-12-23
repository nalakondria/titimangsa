package id.titimangsa.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.titimangsa.app.AppViewModel
import id.titimangsa.app.Scheduler
import id.titimangsa.core.DayInfo
import id.titimangsa.core.Jdn
import id.titimangsa.core.PhaseType
import id.titimangsa.core.Reminder

@Composable
fun DailyScreen(
    vm: AppViewModel,
    onOpenDetail: (Int) -> Unit,
    onOpenCalendar: () -> Unit,
    onAddReminder: () -> Unit,
) {
    @Suppress("UNUSED_VARIABLE") val v = vm.version
    val today = Scheduler.todayJdn()
    val jdn = vm.selected
    val d = vm.day(jdn)
    val isToday = jdn == today

    var todayReminders by remember { mutableStateOf<List<Reminder>>(emptyList()) }
    LaunchedEffect(jdn, vm.reminders, vm.settings) {
        todayReminders = vm.reminderDays(jdn, jdn)[jdn].orEmpty()
    }

    val cs = MaterialTheme.colorScheme

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .pointerInput(jdn) {
                var total = 0f
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (total > 120f) vm.shiftDay(-1)
                        else if (total < -120f) vm.shiftDay(1)
                        total = 0f
                    },
                ) { _, dx -> total += dx }
            }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Day navigation bar
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = { vm.shiftDay(-1) }) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Hari sebelumnya")
            }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    if (isToday) "Hari Ini" else if (jdn == today + 1) "Besok" else if (jdn == today - 1) "Kemarin" else "${Jdn.DAYS[d.weekday]}, ${d.gregorian.day} ${Jdn.MONTHS[d.gregorian.month - 1]}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = if (isToday) cs.primary else cs.onSurface,
                )
                if (!isToday) {
                    Text(
                        "Ketuk \"Kembali ke hari ini\" untuk reset",
                        fontSize = 11.sp,
                        color = cs.onSurfaceVariant,
                    )
                }
            }
            IconButton(onClick = { vm.shiftDay(1) }) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Hari berikutnya")
            }
        }

        if (!isToday) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                OutlinedButton(
                    onClick = { vm.select(today) },
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.height(34.dp),
                ) {
                    Text("Kembali ke hari ini", fontSize = 12.sp)
                }
            }
        }

        // Hero Almanac Card
        DailyHeroCard(
            d = d,
            tz = vm.settings.utcOffset,
            isToday = isToday,
            onClick = { onOpenDetail(jdn) },
        )

        // Multi-calendar 2x2 summary grid
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CalendarTile(
                    label = "Jawa",
                    primary = "${d.jawa.day} ${d.jawa.monthName}",
                    secondary = "${d.jawa.year} AJ · ${d.jawa.yearName}",
                    note = "Wuku ${d.wukuJawa}",
                    accent = Color(0xFF8A5A2B),
                    modifier = Modifier.weight(1f),
                    onClick = { onOpenDetail(jdn) },
                )
                CalendarTile(
                    label = "Hijriyah",
                    primary = "${d.hijri.day} ${d.hijri.monthName}",
                    secondary = "${d.hijri.year} H",
                    note = if (vm.settings.hijriOffset != 0) "Koreksi ${if (vm.settings.hijriOffset > 0) "+" else ""}${vm.settings.hijriOffset} hari" else "Kalender tabular",
                    accent = Color(0xFF0B7A5C),
                    modifier = Modifier.weight(1f),
                    onClick = { onOpenDetail(jdn) },
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CalendarTile(
                    label = "Bali",
                    primary = "Sasih ${d.sasih.name}",
                    secondary = d.baliLunar.label.toString(),
                    note = "Wuku ${d.bali.wuku} · Saka ${d.sasih.saka}",
                    accent = Color(0xFFC2410C),
                    modifier = Modifier.weight(1f),
                    onClick = { onOpenDetail(jdn) },
                )
                CalendarTile(
                    label = "Imlek & Buddha",
                    primary = d.chinese.toString(),
                    secondary = "${d.chinese.kongzili} Kongzili",
                    note = "Shio ${d.chinese.zodiac} · ${d.buddhistEra} BE",
                    accent = Color(0xFFA3195B),
                    modifier = Modifier.weight(1f),
                    onClick = { onOpenDetail(jdn) },
                )
            }
        }

        // Special Days Section
        DailyEventsCard(d = d, onOpenDetail = { onOpenDetail(jdn) })

        // Reminders Preview Card
        DailyRemindersCard(
            reminders = todayReminders,
            onOpenDetail = { onOpenDetail(jdn) },
            onAddReminder = onAddReminder,
        )

        // Primary actions
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { onOpenDetail(jdn) },
                modifier = Modifier.weight(1f).height(48.dp),
                shape = RoundedCornerShape(12.dp),
            ) {
                Text("Lihat Detail Lengkap", fontWeight = FontWeight.SemiBold)
            }
            OutlinedButton(
                onClick = onOpenCalendar,
                modifier = Modifier.height(48.dp),
                shape = RoundedCornerShape(12.dp),
            ) {
                Text("Bulan")
            }
        }

        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun DailyHeroCard(
    d: DayInfo,
    tz: Double,
    isToday: Boolean,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val holiday = d.events.firstOrNull { it.holiday }
    val numColor = if (d.isHoliday) cs.primary else cs.onSurface
    val moonLabel = buildString {
        if (d.baliLunar.purnama) append("Purnama Bali")
        else if (d.baliLunar.tilem) append("Tilem Bali")
        val astro = d.moon.firstOrNull()
        if (astro != null) {
            if (isNotEmpty()) append(" · ")
            append(if (astro.type == PhaseType.FULL) "Purnama " else "Bulan baru ")
            append(astro.localTime(tz))
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .semantics {
                contentDescription = "${Jdn.DAYS[d.weekday]} ${d.weton.pasaranName}, ${d.gregorian.day} ${Jdn.MONTHS[d.gregorian.month - 1]} ${d.gregorian.year}. Ketuk untuk melihat detail."
            },
        shape = RoundedCornerShape(20.dp),
        color = cs.surfaceVariant,
        border = BorderStroke(1.dp, cs.outline),
    ) {
        Column(Modifier.fillMaxWidth()) {
            // Subtle top accent bar matching printed Indonesian almanak
            Box(
                Modifier
                    .fillMaxWidth()
                    .background(if (d.isHoliday) cs.primary else Sogan)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "${Jdn.MONTHS[d.gregorian.month - 1].uppercase()} ${d.gregorian.year}",
                        color = if (d.isHoliday) Color.White else SoganInk,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp,
                    )
                    if (holiday != null) {
                        Text(
                            "LIBUR NASIONAL",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .background(Color.White.copy(alpha = 0.2f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    } else if (isToday) {
                        Text(
                            "HARI INI",
                            color = SoganInk,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .background(SoganInk.copy(alpha = 0.16f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
            }

            Row(
                Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Big tear-off date number
                Text(
                    "${d.gregorian.day}",
                    fontSize = 68.sp,
                    fontWeight = FontWeight.Black,
                    color = numColor,
                    lineHeight = 68.sp,
                )
                Spacer(Modifier.width(18.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        Jdn.DAYS[d.weekday],
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = numColor,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            d.weton.pasaranName,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = SoganInk,
                            modifier = Modifier
                                .background(Sogan, RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp, vertical = 3.dp),
                        )
                        Text(
                            "Neptu ${d.weton.neptu}",
                            fontSize = 13.sp,
                            color = cs.onSurfaceVariant,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                    Text(
                        "${d.weton.dina} ${d.weton.pasaranName} · Wuku ${d.wukuJawa}",
                        fontSize = 12.sp,
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (moonLabel.isNotEmpty()) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 18.dp, bottom = 14.dp)
                        .background(cs.background, RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(if (d.baliLunar.tilem) cs.onSurface else Color(0xFFF2C230)),
                    )
                    Text(moonLabel, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = cs.onSurface)
                }
            }

            // Subtle footer CTA row
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(cs.background.copy(alpha = 0.65f))
                    .padding(horizontal = 18.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Wewaran, kurup, fase bulan & detail lainnya",
                    fontSize = 11.sp,
                    color = cs.onSurfaceVariant,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Detail", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = cs.primary)
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = cs.primary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun CalendarTile(
    label: String,
    primary: String,
    secondary: String,
    note: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = cs.surfaceVariant,
        border = BorderStroke(1.dp, cs.outline),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.size(8.dp).background(accent, CircleShape))
                Text(label.uppercase(), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = cs.onSurfaceVariant, letterSpacing = 0.6.sp)
            }
            Spacer(Modifier.height(2.dp))
            Text(primary, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = cs.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(secondary, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = cs.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(note, fontSize = 11.sp, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun DailyEventsCard(d: DayInfo, onOpenDetail: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenDetail),
        shape = RoundedCornerShape(14.dp),
        color = cs.surfaceVariant,
        border = BorderStroke(1.dp, cs.outline),
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Hari Istimewa", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                if (d.events.isNotEmpty()) {
                    Text("${d.events.size}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = cs.primary)
                }
            }
            Spacer(Modifier.height(6.dp))
            if (d.events.isEmpty()) {
                Text("Tidak ada hari istimewa pada tanggal ini.", fontSize = 13.sp, color = cs.onSurfaceVariant)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    d.events.take(4).forEach { e ->
                        val c = religionColor(e.religions.first())
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .background(cs.background, RoundedCornerShape(8.dp)),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(Modifier.width(4.dp).height(34.dp).background(c, RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp)))
                            Column(Modifier.padding(horizontal = 10.dp, vertical = 4.dp)) {
                                Text(e.title, fontWeight = FontWeight.SemiBold, color = c, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    e.religions.joinToString { it.label } + if (e.holiday) " · libur nasional" else "",
                                    fontSize = 11.sp,
                                    color = cs.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                    if (d.events.size > 4) {
                        Text(
                            "+${d.events.size - 4} hari istimewa lainnya — ketuk untuk detail",
                            fontSize = 11.sp,
                            color = cs.primary,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyRemindersCard(
    reminders: List<Reminder>,
    onOpenDetail: () -> Unit,
    onAddReminder: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = cs.surfaceVariant,
        border = BorderStroke(1.dp, cs.outline),
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.Notifications, contentDescription = null, modifier = Modifier.size(16.dp), tint = cs.onSurfaceVariant)
                    Text("Pengingat", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
                TextButton(
                    onClick = onAddReminder,
                    contentPadding = ButtonDefaults.TextButtonContentPadding,
                    modifier = Modifier.height(32.dp),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(2.dp))
                    Text("Tambah", fontSize = 12.sp)
                }
            }
            if (reminders.isEmpty()) {
                Text("Tidak ada pengingat hari ini.", fontSize = 13.sp, color = cs.onSurfaceVariant)
            } else {
                Spacer(Modifier.height(4.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.clickable(onClick = onOpenDetail)) {
                    reminders.take(3).forEach { r ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .background(cs.background, RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(r.timeText, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = cs.primary, modifier = Modifier.width(52.dp))
                            Text(r.title, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        }
                    }
                    if (reminders.size > 3) {
                        Text("+${reminders.size - 3} lainnya", fontSize = 11.sp, color = cs.primary)
                    }
                }
            }
        }
    }
}
