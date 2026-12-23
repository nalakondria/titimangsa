package id.titimangsa.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.titimangsa.app.AppViewModel

enum class Tab(val label: String, val icon: ImageVector) {
    HARIAN("Hari ini", Icons.Filled.Home),
    KALENDER("Kalender", Icons.Filled.DateRange),
    ISTIMEWA("Istimewa", Icons.Filled.Star),
    PENGINGAT("Pengingat", Icons.Filled.Notifications),
    PENGATURAN("Setelan", Icons.Filled.Settings),
}

@Composable
fun TitimangsaApp(vm: AppViewModel) {
    TitimangsaTheme {
        val detail = vm.detailJdn
        if (detail != null) {
            DayDetailScreen(
                vm = vm,
                jdn = detail,
                onSelectDay = { vm.openDetail(it) },
                onBack = { vm.closeDetail() },
                onOpenCalendar = {
                    vm.select(detail)
                    vm.closeDetail()
                    vm.activeTab = Tab.KALENDER.ordinal
                },
                onAddReminder = {
                    vm.select(detail)
                    vm.closeDetail()
                    vm.activeTab = Tab.PENGINGAT.ordinal
                    vm.pendingNewReminder = true
                },
            )
            return@TitimangsaTheme
        }

        val tab = vm.activeTab
        Scaffold(
            topBar = {
                Box(Modifier.fillMaxWidth().background(Sogan).statusBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Column {
                        Text("Titimangsa", color = SoganInk, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                        Text("Masehi · Hijriyah · Jawa · Bali · Imlek", color = SoganInk.copy(alpha = 0.8f), fontSize = 12.sp)
                    }
                }
            },
            bottomBar = {
                NavigationBar {
                    Tab.entries.forEach { t ->
                        NavigationBarItem(
                            selected = tab == t.ordinal,
                            onClick = { vm.activeTab = t.ordinal },
                            icon = { Icon(t.icon, contentDescription = null) },
                            label = { Text(t.label, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false) },
                        )
                    }
                }
            },
        ) { pad ->
            Box(Modifier.fillMaxSize().padding(pad)) {
                when (Tab.entries[tab]) {
                    Tab.HARIAN -> DailyScreen(
                        vm = vm,
                        onOpenDetail = { vm.openDetail(it) },
                        onOpenCalendar = { vm.activeTab = Tab.KALENDER.ordinal },
                        onAddReminder = {
                            vm.activeTab = Tab.PENGINGAT.ordinal
                            vm.pendingNewReminder = true
                        },
                    )
                    Tab.KALENDER -> CalendarScreen(
                        vm = vm,
                        onOpenDetail = { vm.openDetail(it) },
                        onAddReminder = {
                            vm.activeTab = Tab.PENGINGAT.ordinal
                            vm.pendingNewReminder = true
                        },
                    )
                    Tab.ISTIMEWA -> EventsScreen(
                        vm = vm,
                        onOpenDay = { vm.openDetail(it) },
                    )
                    Tab.PENGINGAT -> RemindersScreen(vm)
                    Tab.PENGATURAN -> SettingsScreen(vm)
                }
            }
        }
    }
}
