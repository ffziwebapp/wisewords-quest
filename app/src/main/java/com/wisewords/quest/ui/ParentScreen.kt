package com.wisewords.quest.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisewords.quest.data.Points
import com.wisewords.quest.logic.Curriculum

@Composable
fun ParentScreen(state: AppState, onBack: () -> Unit) {
    val repo = state.repo
    var unlocked by remember { mutableStateOf(false) }
    var pin by remember { mutableStateOf("") }
    var err by remember { mutableStateOf("") }

    Column(Modifier.fillMaxSize().background(WW.Bg)) {
        Box(
            Modifier
                .fillMaxWidth()
                .background(WW.HeaderBrush)
                .padding(16.dp)
        ) {
            Column {
                Text("← Kembali", color = Color.White, modifier = Modifier.clickable { onBack() })
                VSpace(6)
                Text("🔒 Mode Orang Tua", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                Text("Pantau progres, verifikasi kegiatan, setujui penukaran poin", color = Color.White.copy(alpha = 0.9f), fontSize = 13.sp)
            }
        }
        if (!unlocked) {
            Column(Modifier.padding(20.dp)) {
                SectionCard {
                    Text("Masukkan PIN orang tua", fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = pin, onValueChange = { v -> pin = v.filter { it.isDigit() }.take(4) },
                        singleLine = true, label = { Text("PIN 4 angka") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (err.isNotEmpty()) Text(err, color = WW.Coral)
                    VSpace(10)
                    Button(
                        onClick = { if (repo.checkPin(pin)) { unlocked = true; err = "" } else err = "PIN salah." },
                        modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)
                    ) { Text("Buka") }
                }
            }
            return@Column
        }
        ParentContent(state)
    }
}

@Composable
private fun ParentContent(state: AppState) {
    val repo = state.repo
    val today = state.today
    val d = remember(state.version) {
        val sessions = repo.allSessions()
        val acts = repo.activities()
        ParentData(
            day = Curriculum.dayNumber(repo, today),
            overall = Curriculum.overallProgress(repo.answers(), repo.vocabProgress()),
            todayDone = sessions.any { it.day == today && it.finished > 0 },
            weekSec = sessions.filter { it.day > today - 7 }.sumOf { it.duration },
            weekDone = sessions.count { it.day > today - 7 && it.finished > 0 },
            streak = repo.streak(today),
            pending = acts.filter { it.status == 0 },
            recentActs = acts.filter { it.status != 0 }.take(15),
            months = repo.monthsWithPoints(),
            redemptions = repo.redemptions(),
            currentMonth = repo.monthOf(System.currentTimeMillis()),
        )
    }
    var confirmMonth by remember { mutableStateOf<String?>(null) }
    var newPin by remember { mutableStateOf("") }
    var pinMsg by remember { mutableStateOf("") }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        SectionTitle("Ringkasan ${repo.studentName}")
        RowSpaced {
            StatTile("📅", "${d.day.coerceAtMost(Curriculum.TOTAL_DAYS)}/${Curriculum.TOTAL_DAYS}", "hari program", Modifier.weight(1f))
            StatTile("📈", "${(d.overall * 100).toInt()}%", "pemahaman", Modifier.weight(1f))
            StatTile(if (d.todayDone) "✅" else "⏳", if (d.todayDone) "Selesai" else "Belum", "misi hari ini", Modifier.weight(1f))
        }
        VSpace(8)
        RowSpaced {
            StatTile("🔥", "${d.streak}", "streak", Modifier.weight(1f))
            StatTile("🗓", "${d.weekDone}/7", "misi minggu ini", Modifier.weight(1f))
            StatTile("⏱", formatDuration(d.weekSec), "belajar 7 hari", Modifier.weight(1f))
        }
        VSpace(8)
        RowSpaced {
            StatTile("🎓", "${repo.theoryPassed().size}/23", "teori lulus", Modifier.weight(1f))
            StatTile("📖", "${repo.theoryRead().size}/23", "teori dibaca", Modifier.weight(1f))
            StatTile("🧹", "${d.pending.size}", "kegiatan menunggu", Modifier.weight(1f))
        }

        VSpace(12)
        SectionTitle("Verifikasi kegiatan (${d.pending.size})")
        if (d.pending.isEmpty()) Text("Tidak ada kegiatan yang menunggu.", color = WW.Muted, fontSize = 13.sp)
        d.pending.forEach { a ->
            ActivityRow(a, onDelete = null) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(WW.Mint)
                            .clickable { repo.verifyActivity(a, true); state.changed() }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) { Text("✓ Setujui", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(WW.Coral)
                            .clickable { repo.verifyActivity(a, false); state.changed() }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) { Text("✕", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                }
            }
        }
        if (d.recentActs.isNotEmpty()) {
            VSpace(6)
            Text("Sudah diproses", fontSize = 12.sp, color = WW.Muted)
            d.recentActs.forEach { ActivityRow(it, onDelete = null) }
        }

        VSpace(12)
        SectionTitle("Penukaran poin bulanan")
        SectionCard {
            Text(
                "1 poin = ${rupiah(Points.RUPIAH_PER_POINT)}, maksimal ${rupiah(Points.MONTHLY_CAP * Points.RUPIAH_PER_POINT)} per bulan. " +
                    "Tandai setelah uang diberikan kepada anak.",
                fontSize = 12.sp, color = WW.Muted
            )
            VSpace(6)
            if (d.months.isEmpty()) Text("Belum ada poin.", color = WW.Muted)
            d.months.forEach { m ->
                val pts = repo.earnedInMonth(m).coerceAtMost(Points.MONTHLY_CAP)
                val r = d.redemptions[m]
                Row(Modifier.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(monthLabel(m) + if (m == d.currentMonth) " (berjalan)" else "", fontWeight = FontWeight.Bold)
                        Text("$pts poin → ${rupiah(pts * Points.RUPIAH_PER_POINT)}", fontSize = 13.sp)
                    }
                    if (r != null) Pill("Sudah ditukar", WW.Mint)
                    else Button(
                        onClick = { confirmMonth = m },
                        enabled = pts > 0,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = WW.Amber)
                    ) { Text("Tukarkan", fontSize = 13.sp) }
                }
            }
        }

        VSpace(12)
        SectionTitle("Ganti PIN")
        SectionCard {
            OutlinedTextField(
                value = newPin, onValueChange = { v -> newPin = v.filter { it.isDigit() }.take(4) },
                singleLine = true, label = { Text("PIN baru (4 angka)") },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                modifier = Modifier.fillMaxWidth()
            )
            if (pinMsg.isNotEmpty()) Text(pinMsg, fontSize = 13.sp, color = WW.Mint)
            VSpace(6)
            Button(
                onClick = {
                    if (newPin.length == 4) { repo.setPin(newPin); newPin = ""; pinMsg = "PIN berhasil diganti." }
                    else pinMsg = "PIN harus 4 angka."
                },
                shape = RoundedCornerShape(12.dp)
            ) { Text("Simpan PIN") }
        }
        VSpace(24)
    }

    val cm = confirmMonth
    if (cm != null) {
        val pts = repo.earnedInMonth(cm).coerceAtMost(Points.MONTHLY_CAP)
        AlertDialog(
            onDismissRequest = { confirmMonth = null },
            title = { Text("Tukarkan poin ${monthLabel(cm)}?") },
            text = {
                Text(
                    "$pts poin = ${rupiah(pts * Points.RUPIAH_PER_POINT)}." +
                        (if (cm == d.currentMonth) "\n\nBulan ini masih berjalan. Poin yang didapat setelah ditukar tidak bisa ditukar lagi untuk bulan ini." else "") +
                        "\n\nTandai sebagai sudah diberikan?"
                )
            },
            confirmButton = {
                TextButton(onClick = { repo.redeem(cm); confirmMonth = null; state.changed() }) { Text("Ya, sudah diberikan") }
            },
            dismissButton = { TextButton(onClick = { confirmMonth = null }) { Text("Batal") } }
        )
    }
}

private data class ParentData(
    val day: Int,
    val overall: Float,
    val todayDone: Boolean,
    val weekSec: Long,
    val weekDone: Int,
    val streak: Int,
    val pending: List<com.wisewords.quest.data.Activity>,
    val recentActs: List<com.wisewords.quest.data.Activity>,
    val months: List<String>,
    val redemptions: Map<String, com.wisewords.quest.data.Redemption>,
    val currentMonth: String,
)
