package id.titimangsa.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.titimangsa.app.AppViewModel
import id.titimangsa.core.DayEvent
import id.titimangsa.core.Jdn
import id.titimangsa.core.Religion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private data class EvRow(val jdn: Int, val event: DayEvent, val title: String)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EventsScreen(vm: AppViewModel, onOpenDay: (Int) -> Unit) {
    var year by rememberSaveable { mutableIntStateOf(vm.year) }
    var hidden by remember { mutableStateOf(setOf(Religion.ASTRONOMI)) }
    var showCycles by rememberSaveable { mutableStateOf(false) }
    var holidaysOnly by rememberSaveable { mutableStateOf(false) }
    var rows by remember { mutableStateOf<List<EvRow>?>(null) }

    LaunchedEffect(year, vm.version) {
        rows = null
        rows = withContext(Dispatchers.Default) {
            val out = mutableListOf<EvRow>()
            for (j in Jdn.fromGregorian(year, 1, 1)..Jdn.fromGregorian(year, 12, 31)) {
                val d = vm.day(j)
                for (e in d.events) {
                    if (e.first == false) continue
                    val title = when (e.key) {
                        "jawa-purnama" -> "Purnama Jawa (13–15 ${d.jawa.monthName})"
                        "jawa-tilem" -> "Tilem Jawa (3 hari terakhir ${d.jawa.monthName})"
                        "ayyamul-bidh" -> "Ayyamul Bidh (13–15 ${d.hijri.monthName})"
                        "tasyrik" -> "Hari Tasyrik (11–13 Dzulhijjah)"
                        else -> e.title
                    }
                    out += EvRow(j, e, title)
                }
            }
            out
        }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 8.dp)) {
            OutlinedButton(onClick = { year-- }) { Text("‹") }
            Text("$year", Modifier.weight(1f), fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            OutlinedButton(onClick = { year++ }) { Text("›") }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Religion.entries.forEach { r ->
                FilterChip(selected = r !in hidden, onClick = { hidden = if (r in hidden) hidden - r else hidden + r },
                    label = { Text(r.label, color = religionColor(r)) })
            }
            FilterChip(selected = showCycles, onClick = { showCycles = !showCycles }, label = { Text("Siklus (Kliwon, Purnama Jawa…)") })
            FilterChip(selected = holidaysOnly, onClick = { holidaysOnly = !holidaysOnly }, label = { Text("Hanya libur nasional") })
        }
        val list = rows
        if (list == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else {
            val shown = list.filter { r ->
                (showCycles || !r.event.cycle || r.event.key == "bali-purnama" || r.event.key == "bali-tilem") &&
                    r.event.religions.any { it !in hidden } && (!holidaysOnly || r.event.holiday)
            }
            LazyColumn(Modifier.fillMaxSize()) {
                var lastMonth = 0
                shown.forEach { r ->
                    val g = Jdn.toGregorian(r.jdn)
                    if (g.month != lastMonth) {
                        lastMonth = g.month
                        item(key = "m${g.month}") {
                            Text(Jdn.MONTHS[g.month - 1], fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(top = 16.dp, bottom = 4.dp))
                            HorizontalDivider(thickness = 2.dp, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                    item(key = "${r.jdn}-${r.event.key}") {
                        val d = vm.day(r.jdn)
                        Row(Modifier.fillMaxWidth().clickable { onOpenDay(r.jdn) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("${g.day}", Modifier.width(36.dp), fontSize = 18.sp, fontWeight = FontWeight.ExtraBold,
                                color = if (r.event.holiday || d.weekday == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                            Text("${Jdn.DAYS_SHORT[d.weekday]} ${d.weton.pasaranName}", Modifier.width(84.dp), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Column(Modifier.weight(1f)) {
                                Text(r.title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = religionColor(r.event.religions.first()))
                                Text(r.event.religions.joinToString { it.label } + if (r.event.holiday) " · libur nasional" else "",
                                    fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        HorizontalDivider()
                    }
                }
                if (shown.isEmpty()) item { Text("Tidak ada. Aktifkan kategori di atas.", Modifier.padding(16.dp)) }
            }
        }
    }
}
