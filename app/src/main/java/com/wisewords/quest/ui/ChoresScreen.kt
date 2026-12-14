package com.wisewords.quest.ui

import android.app.TimePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisewords.quest.data.Activity
import com.wisewords.quest.data.Points
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

val CHORES = listOf(
    "🍽️ Cuci piring", "🗑️ Buang sampah", "🧹 Sapu rumah/kamar",
    "👕 Menjemur pakaian", "🎸 Main musik", "✨ Lainnya",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChoresScreen(state: AppState) {
    val repo = state.repo
    val ctx = LocalContext.current
    val list = remember(state.version) { repo.activities() }
    var type by remember { mutableStateOf(CHORES[0]) }
    var other by remember { mutableStateOf("") }
    val nowStr = LocalTime.now().withSecond(0).withNano(0).toString().take(5)
    var start by remember { mutableStateOf(nowStr) }
    var end by remember { mutableStateOf(nowStr) }
    var note by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf("") }

    fun pick(cur: String, set: (String) -> Unit) {
        val t = runCatching { LocalTime.parse(cur) }.getOrDefault(LocalTime.now())
        TimePickerDialog(ctx, { _, h, m -> set("%02d:%02d".format(h, m)) }, t.hour, t.minute, true).show()
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        GradientBox(WW.MintBrush) {
            Column {
                Text("Laporan Kegiatan Harian 🏡", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                Text(
                    "Catat kegiatan selain belajar bahasa Inggris. Setelah diverifikasi orang tua: +${Points.ACTIVITY} poin per kegiatan (maks ${Points.ACTIVITY_MAX_PER_DAY}/hari).",
                    color = Color.White.copy(alpha = 0.92f), fontSize = 13.sp
                )
            }
        }
        VSpace(12)
        SectionCard {
            Text("Kegiatan apa?", fontWeight = FontWeight.Bold)
            VSpace(6)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CHORES.forEach { c ->
                    val sel = c == type
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (sel) WW.Mint else Color.White)
                            .border(1.5.dp, if (sel) WW.Mint else Color(0xFFD1D5DB), RoundedCornerShape(50))
                            .clickable { type = c }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) { Text(c, color = if (sel) Color.White else WW.Ink, fontSize = 14.sp) }
                }
            }
            if (type == CHORES.last()) {
                OutlinedTextField(
                    value = other, onValueChange = { other = it.take(40) }, singleLine = true,
                    label = { Text("Nama kegiatan") }, modifier = Modifier.fillMaxWidth()
                )
            }
            VSpace(12)
            Text("Waktu melakukan kegiatan", fontWeight = FontWeight.Bold)
            VSpace(6)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TimeBox("Mulai", start, Modifier.weight(1f)) { pick(start) { start = it } }
                TimeBox("Selesai", end, Modifier.weight(1f)) { pick(end) { end = it } }
            }
            VSpace(8)
            OutlinedTextField(
                value = note, onValueChange = { note = it.take(120) },
                label = { Text("Catatan (opsional)") }, modifier = Modifier.fillMaxWidth()
            )
            if (msg.isNotEmpty()) Text(msg, color = WW.Coral, fontSize = 13.sp)
            VSpace(10)
            Button(
                onClick = {
                    val name = if (type == CHORES.last()) other.trim() else type
                    val s = runCatching { LocalTime.parse(start) }.getOrNull()
                    val e = runCatching { LocalTime.parse(end) }.getOrNull()
                    msg = when {
                        name.isBlank() -> "Tulis nama kegiatannya dulu."
                        s == null || e == null -> "Pilih jam mulai dan selesai."
                        !e.isAfter(s) -> "Jam selesai harus setelah jam mulai."
                        else -> ""
                    }
                    if (msg.isEmpty()) {
                        val label = if (type == CHORES.last()) "✨ $name" else name
                        repo.addActivity(state.today, label, start, end, note.trim())
                        note = ""; other = ""
                        state.changed()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = WW.Mint)
            ) { Text("Laporkan Kegiatan ✓", fontWeight = FontWeight.Bold, modifier = Modifier.padding(4.dp)) }
        }

        VSpace(12)
        SectionTitle("Riwayat kegiatan")
        if (list.isEmpty()) {
            Mascot("Belum ada laporan. Bantu orang tua hari ini, lalu catat di sini ya!")
        }
        list.groupBy { it.day }.forEach { (day, items) ->
            Text(
                LocalDate.ofEpochDay(day).format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale("id", "ID"))),
                fontWeight = FontWeight.Bold, color = WW.Indigo, modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
            )
            items.forEach { a ->
                ActivityRow(a, onDelete = if (a.status == 0) ({ repo.deleteActivity(a.id); state.changed() }) else null)
            }
        }
        VSpace(24)
    }
}

@Composable
private fun TimeBox(label: String, value: String, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(WW.Soft)
            .clickable { onClick() }
            .padding(12.dp)
    ) {
        Text(label, fontSize = 12.sp, color = WW.Muted)
        Text("🕒 $value", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = WW.Indigo)
    }
}

fun minutesBetween(a: Activity): Long = runCatching {
    java.time.Duration.between(LocalTime.parse(a.start), LocalTime.parse(a.end)).toMinutes()
}.getOrDefault(0L)

@Composable
fun ActivityRow(a: Activity, onDelete: (() -> Unit)?, trailing: (@Composable () -> Unit)? = null) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(a.type, fontWeight = FontWeight.Bold)
            Text("${a.start}–${a.end} (${minutesBetween(a)} menit)", fontSize = 12.sp, color = WW.Muted)
            if (a.note.isNotBlank()) Text("“${a.note}”", fontSize = 12.sp, color = WW.Muted)
        }
        if (trailing != null) trailing() else {
            when (a.status) {
                0 -> Column(horizontalAlignment = Alignment.End) {
                    Pill("Menunggu ortu", WW.Amber)
                    if (onDelete != null) Text(
                        "Hapus", color = WW.Coral, fontSize = 12.sp,
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .clickable { onDelete() }
                    )
                }
                1 -> Pill(if (a.points > 0) "+${a.points} poin" else "Disetujui", WW.Mint)
                else -> Pill("Ditolak", WW.Coral)
            }
        }
    }
}
