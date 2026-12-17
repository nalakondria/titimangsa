package id.titimangsa.app.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.titimangsa.app.AppViewModel
import id.titimangsa.core.Balinese
import id.titimangsa.core.Calendar
import id.titimangsa.core.Hijri
import id.titimangsa.core.Javanese
import id.titimangsa.core.Jdn
import id.titimangsa.core.Recurrence
import id.titimangsa.core.Reminder
import id.titimangsa.core.Rule
import id.titimangsa.core.RuleType
import java.util.UUID

@Composable
fun RemindersScreen(vm: AppViewModel) {
    var editing by remember { mutableStateOf<Reminder?>(null) }
    var creating by remember { mutableStateOf(false) }
    LaunchedEffect(vm.pendingNewReminder) {
        if (vm.pendingNewReminder) { creating = true; editing = null; vm.pendingNewReminder = false }
    }
    if (creating || editing != null) {
        ReminderEditor(vm, editing, startJdn = vm.selected, onDone = { creating = false; editing = null })
        return
    }
    Box(Modifier.fillMaxSize()) {
        val list = vm.reminders.sortedBy { it.title.lowercase() }
        if (list.isEmpty()) {
            Column(Modifier.padding(24.dp)) {
                Text("Belum ada pengingat", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text("Contoh: weton Anda setiap 35 hari, setiap Purnama, setiap Kajeng Kliwon, puasa Ayyamul Bidh, atau Imlek setiap tahun.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            items(list, key = { it.id }) { r ->
                var next by remember(r, vm.settings) { mutableStateOf<String?>(null) }
                LaunchedEffect(r, vm.settings) {
                    next = vm.nextOf(r).firstOrNull()?.let { j ->
                        val d = vm.day(j)
                        "${Jdn.DAYS[d.weekday]} ${d.weton.pasaranName}, ${d.gregorian.day} ${Jdn.MONTHS[d.gregorian.month - 1]} ${d.gregorian.year}"
                    } ?: "Tidak ada jadwal berikutnya"
                }
                Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(r.title, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        Text("${Recurrence.describe(r.rule)} · ${r.timeText}" + if (r.lead > 0) " · ${r.lead} menit sebelumnya" else "",
                            fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Berikutnya: ${next ?: "…"}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                    OutlinedButton(onClick = { editing = r }) { Text("Ubah") }
                }
                HorizontalDivider()
            }
            item { Spacer(Modifier.height(96.dp)) }
        }
        ExtendedFloatingActionButton(
            onClick = { creating = true },
            icon = { Icon(Icons.Filled.Add, contentDescription = null) },
            text = { Text("Pengingat baru") },
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
        )
    }
}

@Composable
private fun <T> Picker(label: String, options: List<T>, selected: T, text: (T) -> String, onSelect: (T) -> Unit, modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    Column(modifier) {
        Text(label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        Box {
            OutlinedButton(onClick = { open = true }, modifier = Modifier.fillMaxWidth()) {
                Text(text(selected), Modifier.weight(1f), maxLines = 1)
                Text("▾")
            }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                options.forEach { o -> DropdownMenuItem(text = { Text(text(o)) }, onClick = { onSelect(o); open = false }) }
            }
        }
    }
}

@Composable
private fun NumberField(label: String, value: Int, range: IntRange, onChange: (Int) -> Unit, modifier: Modifier = Modifier) {
    var text by remember(value) { mutableStateOf(value.toString()) }
    OutlinedTextField(
        value = text,
        onValueChange = { t -> text = t.filter { it.isDigit() }.take(3); text.toIntOrNull()?.let { onChange(it.coerceIn(range)) } },
        label = { Text(label) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ReminderEditor(vm: AppViewModel, existing: Reminder?, startJdn: Int, onDone: () -> Unit) {
    val ctx = LocalContext.current
    val seed = existing?.start ?: startJdn
    val d = vm.day(seed)
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var start by remember { mutableIntStateOf(seed) }
    var minutes by remember { mutableIntStateOf(existing?.minutes ?: 7 * 60) }
    var lead by remember { mutableIntStateOf(existing?.lead ?: 0) }
    var endMode by remember { mutableIntStateOf(if (existing?.until != null) 1 else if (existing?.count != null) 2 else 0) }
    var until by remember { mutableIntStateOf(existing?.until ?: (seed + 365)) }
    var count by remember { mutableIntStateOf(existing?.count ?: 10) }
    // Rule defaults come from the day the reminder starts on.
    var rule by remember {
        mutableStateOf(existing?.rule ?: Rule(RuleType.WETON, weekdays = listOf(d.weekday), day = d.gregorian.day, month = d.gregorian.month,
            pasaran = d.weton.pasaran, weekday = d.weekday, wuku = d.wukuIndex, key = "bali-purnama"))
    }
    var confirmDelete by remember { mutableStateOf(false) }
    BackHandler(onBack = onDone)

    fun build() = Reminder(
        id = existing?.id ?: UUID.randomUUID().toString(), title = title.trim().ifEmpty { "Pengingat" }, notes = notes.trim(),
        rule = rule, start = start, minutes = minutes, lead = lead,
        until = if (endMode == 1) until else null, count = if (endMode == 2) count else null,
    )

    var preview by remember { mutableStateOf<List<Int>>(emptyList()) }
    val candidate = build()
    LaunchedEffect(candidate.rule, candidate.start, candidate.until, candidate.count, vm.settings) {
        preview = vm.nextOf(candidate.copy(start = candidate.start), 6).let { l -> if (l.isEmpty()) emptyList() else l }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(if (existing == null) "Pengingat baru" else "Ubah pengingat", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
        OutlinedTextField(title, { title = it.take(120) }, label = { Text("Judul") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(notes, { notes = it.take(500) }, label = { Text("Catatan") }, modifier = Modifier.fillMaxWidth())
        Picker("Berulang", RuleType.entries, rule.type, { it.label }, { rule = rule.copy(type = it) }, Modifier.fillMaxWidth())

        when (rule.type) {
            RuleType.DAILY -> NumberField("Setiap berapa hari", rule.interval, 1..999, { rule = rule.copy(interval = it) })
            RuleType.WEEKLY -> {
                NumberField("Setiap berapa minggu", rule.interval, 1..52, { rule = rule.copy(interval = it) })
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Jdn.DAYS.forEachIndexed { i, n ->
                        FilterChip(selected = i in rule.weekdays, onClick = {
                            rule = rule.copy(weekdays = if (i in rule.weekdays) rule.weekdays - i else rule.weekdays + i)
                        }, label = { Text(n) })
                    }
                }
            }
            RuleType.MONTHLY -> NumberField("Tanggal", rule.day, 1..31, { rule = rule.copy(day = it) })
            RuleType.YEARLY -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumberField("Tanggal", rule.day, 1..31, { rule = rule.copy(day = it) }, Modifier.weight(1f))
                Picker("Bulan", (1..12).toList(), rule.month, { Jdn.MONTHS[it - 1] }, { rule = rule.copy(month = it) }, Modifier.weight(1f))
            }
            RuleType.PASARAN -> Picker("Pasaran", (0..4).toList(), rule.pasaran, { Javanese.PASARAN[it] }, { rule = rule.copy(pasaran = it) })
            RuleType.WETON -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Picker("Hari", (0..6).toList(), rule.weekday, { Jdn.DAYS[it] }, { rule = rule.copy(weekday = it) }, Modifier.weight(1f))
                Picker("Pasaran", (0..4).toList(), rule.pasaran, { Javanese.PASARAN[it] }, { rule = rule.copy(pasaran = it) }, Modifier.weight(1f))
            }
            RuleType.WUKU -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Picker("Wuku", (0..29).toList(), rule.wuku, { Balinese.WUKU[it] + if (Balinese.WUKU[it] != Javanese.WUKU[it]) " / ${Javanese.WUKU[it]}" else "" },
                    { rule = rule.copy(wuku = it) }, Modifier.weight(1f))
                Picker("Hari", (0..6).toList(), rule.weekday, { Jdn.DAYS[it] }, { rule = rule.copy(weekday = it) }, Modifier.weight(1f))
            }
            RuleType.JAWA_MONTHLY, RuleType.HIJRI_MONTHLY, RuleType.CHINESE_MONTHLY ->
                NumberField("Tanggal", rule.day, 1..30, { rule = rule.copy(day = it) })
            RuleType.JAWA_YEARLY, RuleType.HIJRI_YEARLY, RuleType.CHINESE_YEARLY -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumberField("Tanggal", rule.day, 1..30, { rule = rule.copy(day = it) }, Modifier.weight(1f))
                val names = when (rule.type) {
                    RuleType.JAWA_YEARLY -> Javanese.MONTHS
                    RuleType.HIJRI_YEARLY -> Hijri.MONTHS
                    else -> (1..12).map { "Bulan $it" }
                }
                Picker("Bulan", (1..12).toList(), rule.month, { names[it - 1] }, { rule = rule.copy(month = it) }, Modifier.weight(1f))
            }
            RuleType.SPECIAL -> {
                Picker("Hari istimewa", Calendar.SPECIAL_KEYS, Calendar.SPECIAL_KEYS.firstOrNull { it.first == rule.key } ?: Calendar.SPECIAL_KEYS[0],
                    { it.second }, { rule = rule.copy(key = it.first) }, Modifier.fillMaxWidth())
                if (Calendar.SPECIAL_KEYS.firstOrNull { it.first == rule.key }?.third == true) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(rule.firstDayOnly, { rule = rule.copy(firstDayOnly = it) })
                        Text("Hanya hari pertama dari rentang 3 hari")
                    }
                }
            }
            RuleType.ONCE -> {}
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f)) {
                Text("Mulai", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                OutlinedButton(onClick = {
                    val g = Jdn.toGregorian(start)
                    DatePickerDialog(ctx, { _, y, m, dd -> start = Jdn.fromGregorian(y, m + 1, dd) }, g.year, g.month - 1, g.day).show()
                }, modifier = Modifier.fillMaxWidth()) { Text(Jdn.iso(start)) }
            }
            Column(Modifier.weight(1f)) {
                Text("Jam", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                OutlinedButton(onClick = {
                    TimePickerDialog(ctx, { _, h, mi -> minutes = h * 60 + mi }, minutes / 60, minutes % 60, true).show()
                }, modifier = Modifier.fillMaxWidth()) { Text("%02d:%02d".format(minutes / 60, minutes % 60)) }
            }
        }
        Picker("Ingatkan", listOf(0, 10, 30, 60, 180, 720, 1440), lead,
            { when (it) { 0 -> "Tepat waktu"; 60 -> "1 jam sebelumnya"; 180 -> "3 jam sebelumnya"; 720 -> "12 jam sebelumnya"; 1440 -> "1 hari sebelumnya"; else -> "$it menit sebelumnya" } },
            { lead = it }, Modifier.fillMaxWidth())
        Picker("Berakhir", listOf(0, 1, 2), endMode, { listOf("Tidak pernah", "Pada tanggal", "Setelah N kali")[it] }, { endMode = it }, Modifier.fillMaxWidth())
        if (endMode == 1) OutlinedButton(onClick = {
            val g = Jdn.toGregorian(until)
            DatePickerDialog(ctx, { _, y, m, dd -> until = Jdn.fromGregorian(y, m + 1, dd) }, g.year, g.month - 1, g.day).show()
        }) { Text("Sampai ${Jdn.iso(until)}") }
        if (endMode == 2) NumberField("Berapa kali", count, 1..999, { count = it })

        Text("Jadwal berikutnya", fontWeight = FontWeight.Bold)
        if (preview.isEmpty()) Text("Tidak ada tanggal dalam 3 tahun ke depan.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        preview.forEach { j ->
            val x = vm.day(j)
            Text("• ${Jdn.DAYS[x.weekday]} ${x.weton.pasaranName}, ${x.gregorian.day} ${Jdn.MONTHS[x.gregorian.month - 1]} ${x.gregorian.year} · %02d:%02d".format(minutes / 60, minutes % 60), fontSize = 14.sp)
        }

        val valid = rule.type != RuleType.WEEKLY || rule.weekdays.isNotEmpty()
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { vm.saveReminder(build()); onDone() }, enabled = valid) { Text("Simpan") }
            OutlinedButton(onClick = onDone) { Text("Batal") }
            if (existing != null) TextButton(onClick = {
                if (confirmDelete) { vm.deleteReminder(existing); onDone() } else confirmDelete = true
            }) { Text(if (confirmDelete) "Tekan lagi untuk hapus" else "Hapus", color = MaterialTheme.colorScheme.primary) }
        }
        if (!valid) Text("Pilih minimal satu hari.", color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(32.dp))
    }
}
