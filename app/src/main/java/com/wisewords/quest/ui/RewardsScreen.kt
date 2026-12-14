package com.wisewords.quest.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisewords.quest.data.Points
import com.wisewords.quest.logic.Curriculum
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

fun monthLabel(m: String): String {
    val names = listOf("Januari", "Februari", "Maret", "April", "Mei", "Juni", "Juli", "Agustus", "September", "Oktober", "November", "Desember")
    val (y, mo) = m.split("-")
    return "${names[mo.toInt() - 1]} $y"
}

@Composable
fun RewardsScreen(state: AppState) {
    val repo = state.repo
    val data = remember(state.version) {
        val month = repo.monthOf(System.currentTimeMillis())
        RewardData(
            month, repo.earnedInMonth(month), repo.totalPointsAllTime(), repo.ledger(60),
            repo.monthsWithPoints(), repo.redemptions(), repo.completedDays().size, repo.streak(state.today),
        )
    }
    val lvl = Curriculum.level(data.total)
    val badges = listOf(
        Triple("🌱", "Langkah Pertama", data.completedMissions >= 1),
        Triple("🔥", "Streak 7 Hari", data.streak >= 7),
        Triple("💎", "Streak 30 Hari", data.streak >= 30),
        Triple("🎯", "30 Misi", data.completedMissions >= 30),
        Triple("🏅", "100 Misi", data.completedMissions >= 100),
        Triple("👑", "240 Misi", data.completedMissions >= 240),
        Triple("💰", "Poin Penuh Sebulan", data.monthPoints >= Points.MONTHLY_CAP),
        Triple("🚀", "Level 5", lvl.level >= 5),
    )

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        GradientBox(WW.GoldBrush) {
            Column {
                Text("Poin ${monthLabel(data.month)}", color = Color.White, fontWeight = FontWeight.Bold)
                Text(
                    "${data.monthPoints} / ${Points.MONTHLY_CAP}", color = Color.White,
                    fontSize = 34.sp, fontWeight = FontWeight.ExtraBold
                )
                Text("≈ ${rupiah(data.monthPoints * Points.RUPIAH_PER_POINT)} dari maks ${rupiah(Points.MONTHLY_CAP * Points.RUPIAH_PER_POINT)}", color = Color.White)
                VSpace(8)
                ProgressBar(data.monthPoints / Points.MONTHLY_CAP.toFloat(), Color.White, 12.dp, Color.White.copy(alpha = 0.3f))
                VSpace(6)
                Text("Ditukar di akhir bulan lewat Mode Orang Tua 🔒", color = Color.White.copy(alpha = 0.9f), fontSize = 12.sp)
            }
        }
        VSpace(12)
        SectionCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("🏆", fontSize = 34.sp)
                Column(
                    Modifier
                        .weight(1f)
                        .padding(start = 12.dp)
                ) {
                    Text("Level ${lvl.level} • ${lvl.title}", fontWeight = FontWeight.ExtraBold)
                    Text("Total poin sepanjang masa: ${data.total}", fontSize = 12.sp, color = WW.Muted)
                    VSpace(4)
                    ProgressBar(lvl.progressToNext, WW.Violet)
                }
            }
        }
        VSpace(10)
        SectionTitle("Lencana")
        badges.chunked(4).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { (e, name, got) ->
                    Column(
                        Modifier
                            .weight(1f)
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (got) Color.White else Color(0xFFF3F4F6))
                            .padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(if (got) e else "🔒", fontSize = 26.sp)
                        Text(name, fontSize = 10.sp, color = if (got) WW.Ink else WW.Muted, maxLines = 2)
                    }
                }
            }
        }

        VSpace(10)
        SectionTitle("Rumus konversi")
        SectionCard {
            Text("1 poin = ${rupiah(Points.RUPIAH_PER_POINT)}", fontWeight = FontWeight.Bold)
            Text("Maks ${Points.MONTHLY_CAP} poin/bulan = ${rupiah(Points.MONTHLY_CAP * Points.RUPIAH_PER_POINT)}", fontWeight = FontWeight.Bold)
            VSpace(6)
            Text(
                "Belajar penuh 1 hari = 15 (soal) + 10 (kata) + 5 (bonus) = 30 poin. " +
                    "30 hari × 30 = 900 poin + bonus streak, lulus teori (+${Points.THEORY_PASS}/aturan) & kegiatan rumah → bisa mencapai 1.000 poin.",
                fontSize = 13.sp, color = WW.Muted
            )
        }

        VSpace(10)
        SectionTitle("Rekap bulanan")
        SectionCard {
            if (data.months.isEmpty()) Text("Belum ada poin.", color = WW.Muted)
            data.months.forEach { m ->
                val pts = repo.earnedInMonth(m)
                val r = data.redemptions[m]
                Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(monthLabel(m), fontWeight = FontWeight.Bold)
                        Text("$pts poin • ${rupiah(pts * Points.RUPIAH_PER_POINT)}", fontSize = 12.sp, color = WW.Muted)
                    }
                    if (r != null) Pill("Ditukar ${rupiah(r.rupiah)}", WW.Mint) else Pill("Belum ditukar", WW.Muted)
                }
            }
        }

        VSpace(10)
        SectionTitle("Riwayat poin")
        SectionCard {
            if (data.ledger.isEmpty()) Text("Kerjakan misi pertamamu untuk mendapat poin!", color = WW.Muted)
            val f = DateTimeFormatter.ofPattern("d MMM, HH:mm", Locale("id", "ID"))
            data.ledger.forEach { e ->
                Row(Modifier.padding(vertical = 3.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text(e.reason, fontSize = 14.sp)
                        Text(
                            Instant.ofEpochMilli(e.ts).atZone(ZoneId.systemDefault()).format(f),
                            fontSize = 11.sp, color = WW.Muted
                        )
                    }
                    Text("+${e.amount}", fontWeight = FontWeight.ExtraBold, color = if (e.amount > 0) WW.Mint else WW.Muted)
                }
            }
        }
        VSpace(24)
    }
}

private data class RewardData(
    val month: String,
    val monthPoints: Int,
    val total: Int,
    val ledger: List<com.wisewords.quest.data.LedgerEntry>,
    val months: List<String>,
    val redemptions: Map<String, com.wisewords.quest.data.Redemption>,
    val completedMissions: Int,
    val streak: Int,
)

@Composable
fun CompleteScreen(state: AppState, bonus: Int, streak: Int, onNext: () -> Unit) {
    val s = remember { state.repo.session(state.today) }
    Box(
        Modifier
            .fillMaxSize()
            .background(WW.HeaderBrush)
    ) {
        Confetti(Modifier.fillMaxSize())
        Column(
            Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("🏆", fontSize = 80.sp)
            Text("Misi Hari Ini Tuntas!", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
            VSpace(8)
            if (s != null) Text(
                "Waktu belajar: ${formatDuration(s.duration)}",
                color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold
            )
            Text("🔥 Streak $streak hari", color = Color.White, fontSize = 18.sp)
            Text("+$bonus poin bonus", color = Color(0xFFFDE047), fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
            VSpace(20)
            Button(
                onClick = onNext, shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color.White)
            ) { Text("Lihat Progres 📊", color = WW.Indigo, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(6.dp)) }
        }
    }
}
