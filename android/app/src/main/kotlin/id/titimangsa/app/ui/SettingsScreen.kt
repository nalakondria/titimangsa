package id.titimangsa.app.ui

import android.Manifest
import android.app.AlarmManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings as AndroidSettings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import id.titimangsa.app.AppViewModel
import id.titimangsa.app.Scheduler
import id.titimangsa.core.Ics
import id.titimangsa.core.Kurup
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(vm: AppViewModel) {
    val ctx = LocalContext.current
    var refresh by remember { mutableIntStateOf(0) }
    val s = vm.settings

    val notifPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { refresh++ }
    val exportIcs = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/calendar")) { uri: Uri? ->
        uri ?: return@rememberLauncherForActivityResult
        val stamp = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'").withZone(ZoneOffset.UTC).format(Instant.now())
        val text = Ics.export(vm.reminders, Scheduler.todayJdn(), s, 3, stamp)
        runCatching { ctx.contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray()) } }
            .onSuccess { Toast.makeText(ctx, "File .ics disimpan", Toast.LENGTH_SHORT).show() }
    }
    val backup = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri: Uri? ->
        uri ?: return@rememberLauncherForActivityResult
        runCatching { ctx.contentResolver.openOutputStream(uri)?.use { it.write(vm.backupJson().toByteArray()) } }
            .onSuccess { Toast.makeText(ctx, "Cadangan disimpan", Toast.LENGTH_SHORT).show() }
    }
    val restore = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        uri ?: return@rememberLauncherForActivityResult
        runCatching { ctx.contentResolver.openInputStream(uri)?.use { vm.restoreJson(it.readBytes().decodeToString()) } }
            .onSuccess { Toast.makeText(ctx, "$it pengingat dipulihkan", Toast.LENGTH_SHORT).show() }
            .onFailure { Toast.makeText(ctx, "Bukan file cadangan Titimangsa", Toast.LENGTH_SHORT).show() }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Pengaturan", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)

        Heading("Koreksi tanggal Hijriyah")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(-2, -1, 0, 1, 2).forEach { o ->
                FilterChip(selected = s.hijriOffset == o, onClick = { vm.updateSettings(s.copy(hijriOffset = o)) },
                    label = { Text(if (o == 0) "0 (tabular)" else if (o > 0) "+$o" else "$o") })
            }
        }
        Note("Tanggal Hijriyah dihitung secara tabular. Awal Ramadhan, Syawal dan Dzulhijjah resmi ditetapkan sidang isbat dan bisa berbeda satu hari. Pilih −1 bila bulan resmi dimulai sehari setelah tabular.")

        Heading("Kurup Jawa")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(selected = s.kurup == Kurup.ASAPON, onClick = { vm.updateSettings(s.copy(kurup = Kurup.ASAPON)) }, label = { Text("Asapon (Kraton)") })
            FilterChip(selected = s.kurup == Kurup.ABOGE, onClick = { vm.updateSettings(s.copy(kurup = Kurup.ABOGE)) }, label = { Text("Aboge") })
        }
        Note("Sejak 1936 Kraton memakai kurup Asapon. Komunitas Islam Aboge masih memakai Aboge, sehingga tanggalnya jatuh satu hari lebih lambat.")

        Heading("Zona waktu fase bulan")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(7.0 to "WIB", 8.0 to "WITA", 9.0 to "WIT").forEach { (o, n) ->
                FilterChip(selected = s.utcOffset == o, onClick = { vm.updateSettings(s.copy(utcOffset = o)) }, label = { Text(n) })
            }
        }

        HorizontalDivider()
        Heading("Notifikasi")
        @Suppress("UNUSED_VARIABLE") val r = refresh
        val granted = Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        Note(if (granted) "Notifikasi diizinkan." else "Notifikasi belum diizinkan; pengingat tidak akan muncul.")
        if (!granted) Button(onClick = { notifPerm.launch(Manifest.permission.POST_NOTIFICATIONS) }) { Text("Izinkan notifikasi") }
        if (Build.VERSION.SDK_INT >= 31) {
            val am = ctx.getSystemService(AlarmManager::class.java)
            if (!am.canScheduleExactAlarms()) {
                Note("Alarm tepat waktu tidak diizinkan; pengingat bisa terlambat beberapa menit.")
                OutlinedButton(onClick = {
                    ctx.startActivity(Intent(AndroidSettings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${ctx.packageName}")))
                }) { Text("Izinkan alarm tepat waktu") }
            }
        }
        Note("Pengingat berjalan sepenuhnya offline di perangkat ini dan dijadwalkan ulang setelah ponsel dinyalakan ulang. Jika baterai dioptimalkan secara agresif (beberapa merek ponsel), kecualikan Titimangsa dari penghemat baterai.")

        HorizontalDivider()
        Heading("Cadangan & ekspor")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { exportIcs.launch("titimangsa-pengingat.ics") }) { Text("Ekspor .ics") }
            OutlinedButton(onClick = { backup.launch("titimangsa-cadangan.json") }) { Text("Simpan cadangan") }
            OutlinedButton(onClick = { restore.launch(arrayOf("application/json", "text/plain", "*/*")) }) { Text("Pulihkan cadangan") }
        }

        HorizontalDivider()
        Heading("Cara perhitungan & batasannya")
        listOf(
            "Pasaran, weton, neptu, wuku: siklus tetap 5, 35 dan 210 hari (acuan: 17 Agustus 1945 Jumat Legi; Galungan 23 April 2025).",
            "Kalender Jawa Sultan Agung: windu 2.835 hari, kurup Asapon sejak 1 Sura Alip 1867 = 24 Maret 1936.",
            "Purnama Jawa = tanggal 13–15, Tilem Jawa = 3 hari terakhir bulan Jawa (rentang, bukan fase bulan sebenarnya).",
            "Sasih Bali (Purnama, Tilem): pengalantaka Eka Sungsang ke Pahing, cocok dengan semua Nyepi 2006–2026. Hari ngunaratri bisa meleset satu hari; posisi bulan nampih diperkirakan.",
            "Imlek/Khonghucu: kalender lunisolar Tionghoa dihitung astronomis (UTC+8); cocok dengan Imlek 2020–2027 dan bulan kabisat 2020, 2023, 2025.",
            "Kristen/Katolik: Paskah dengan rumus Gregorian; hari raya lain dihitung dari Paskah dan Adven. Tubuh dan Darah Kristus dan Epifani mengikuti hari Minggu seperti di Indonesia.",
            "Waisak: purnama (WIB) 6 Mei–4 Juni, cocok dengan penetapan 2012–2026 (2023 sebagai pengecualian). Tahun mendatang perlu dicek dengan pengumuman Walubi/Permabudhi. Magha Puja, Asadha dan Kathina diperkirakan dari Waisak.",
            "Tidak termasuk: cuti bersama, hari raya Hindu India (Deepavali, Holi), dan penghayat kepercayaan.",
        ).forEach { Note("• $it") }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable private fun Heading(t: String) = Text(t, fontWeight = FontWeight.Bold, fontSize = 16.sp)
@Composable private fun Note(t: String) = Text(t, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
