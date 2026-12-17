package id.titimangsa.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.background
import id.titimangsa.app.AppViewModel

private enum class Tab(val label: String, val icon: ImageVector) {
    KALENDER("Kalender", Icons.Filled.DateRange),
    ISTIMEWA("Hari istimewa", Icons.Filled.Star),
    PENGINGAT("Pengingat", Icons.Filled.Notifications),
    PENGATURAN("Pengaturan", Icons.Filled.Settings),
}

@Composable
fun TitimangsaApp(vm: AppViewModel) {
    TitimangsaTheme {
        var tab by rememberSaveable { mutableStateOfTab() }
        Scaffold(
            topBar = {
                Box(Modifier.fillMaxWidth().background(Sogan).statusBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Column {
                        Text("Titimangsa", color = SoganInk, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                        Text("Masehi · Hijriyah · Jawa · Bali · Imlek", color = SoganInk.copy(alpha = 0.8f), fontSize = 13.sp)
                    }
                }
            },
            bottomBar = {
                NavigationBar {
                    Tab.entries.forEach { t ->
                        NavigationBarItem(
                            selected = tab == t.ordinal,
                            onClick = { tab = t.ordinal },
                            icon = { Icon(t.icon, contentDescription = null) },
                            label = { Text(t.label, style = MaterialTheme.typography.labelSmall) },
                        )
                    }
                }
            },
        ) { pad ->
            Box(Modifier.fillMaxSize().padding(pad)) {
                when (Tab.entries[tab]) {
                    Tab.KALENDER -> CalendarScreen(vm, onAddReminder = { tab = Tab.PENGINGAT.ordinal; vm.pendingNewReminder = true })
                    Tab.ISTIMEWA -> EventsScreen(vm, onOpenDay = { vm.select(it); tab = Tab.KALENDER.ordinal })
                    Tab.PENGINGAT -> RemindersScreen(vm)
                    Tab.PENGATURAN -> SettingsScreen(vm)
                }
            }
        }
    }
}

private fun mutableStateOfTab() = androidx.compose.runtime.mutableIntStateOf(0)
