package com.wisewords.quest.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisewords.quest.data.Content
import com.wisewords.quest.data.Points
import com.wisewords.quest.logic.Curriculum
import kotlinx.coroutines.delay

/** Menampilkan stopwatch misi: berjalan sejak tombol Mulai ditekan sampai misi tuntas. */
@Composable
fun TimerChip(started: Long, finished: Long, dark: Boolean = false) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(started, finished) {
        while (started > 0 && finished == 0L) {
            now = System.currentTimeMillis(); delay(1000)
        }
    }
    val sec = when {
        started == 0L -> 0L
        finished > 0 -> (finished - started) / 1000
        else -> (now - started) / 1000
    }
    val bg = if (dark) Color.White.copy(alpha = 0.2f) else WW.Soft
    val fg = if (dark) Color.White else WW.Indigo
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            (if (finished > 0) "✅ " else "⏱ ") + formatDuration(sec),
            color = fg, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp
        )
    }
}

@Composable
fun HomeScreen(
    state: AppState,
    onLearn: () -> Unit,
    onQuiz: () -> Unit,
    onParent: () -> Unit,
    onTheory: (Int) -> Unit,
    onTheoryAll: () -> Unit,
) {
    val repo = state.repo
    val v = state.version
    val today = state.today
    val data = remember(v, today) {
        Curriculum.ensureMission(repo, today)
        val s = repo.session(today)!!
        val day = Curriculum.dayNumber(repo, today)
        val answers = repo.answers()
        val prog = repo.vocabProgress()
        HomeData(
            s.started, s.finished, s.vocabDone, s.quizDone, day,
            Curriculum.overallProgress(answers, prog),
            repo.streak(today),
            repo.earnedInMonth(repo.monthOf(System.currentTimeMillis())),
            Curriculum.level(repo.totalPointsAllTime()),
            s.vocabKeys.map { Content.vocab[it].word },
            s.quizKeys.count { it.startsWith("g:") },
        )
    }
    val name = repo.studentName

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        GradientBox(WW.HeaderBrush) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Halo, $name! 👋", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                        Text(
                            "Hari ke-${data.day.coerceAtMost(Curriculum.TOTAL_DAYS)} dari ${Curriculum.TOTAL_DAYS}",
                            color = Color.White.copy(alpha = 0.9f)
                        )
                        Text(Curriculum.phaseName(data.day), color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp)
                        VSpace(8)
                        Pill("Lv.${data.level.level} • ${data.level.title}", Color.White.copy(alpha = 0.22f))
                    }
                    Ring(data.overall, 92.dp, WW.Amber, "${(data.overall * 100).toInt()}%", "paham buku")
                }
                VSpace(10)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pill("🔥 ${data.streak} hari", Color.White.copy(alpha = 0.22f))
                    Pill("⭐ ${data.monthPoints}/${Points.MONTHLY_CAP} poin", Color.White.copy(alpha = 0.22f))
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.22f))
                            .clickable { onParent() }
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) { Text("🔒 Ortu", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                }
            }
        }

        VSpace(14)
        SectionCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("🎯 Misi Hari Ini", fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
                    Text("Hafal 5 kata + kerjakan 5 soal", color = WW.Muted, fontSize = 13.sp)
                }
                TimerChip(data.started, data.finished)
            }
            VSpace(12)
            MissionStep(
                n = 1, title = "Hafalkan 5 kosakata baru",
                sub = data.words.joinToString(" • "),
                done = data.vocabDone, enabled = !data.vocabDone,
                onClick = {
                    repo.startTimer(today); state.changed(); onLearn()
                }
            )
            VSpace(8)
            MissionStep(
                n = 2, title = "Kerjakan 5 soal latihan",
                sub = if (data.vocabDone) "${data.grammarCount} grammar + ${5 - data.grammarCount} kosakata • ulangi yang salah sampai benar"
                else "Terbuka setelah langkah 1 selesai",
                done = data.quizDone, enabled = data.vocabDone && !data.quizDone,
                onClick = { repo.startTimer(today); state.changed(); onQuiz() }
            )
            VSpace(12)
            when {
                data.finished > 0 -> Text(
                    "🎉 Misi selesai dalam ${formatDuration((data.finished - data.started) / 1000)}. Sampai jumpa besok!",
                    color = WW.Mint, fontWeight = FontWeight.Bold
                )
                data.started == 0L -> Button(
                    onClick = { repo.startTimer(today); state.changed(); onLearn() },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = WW.Amber)
                ) { Text("▶  Mulai Misi & Timer", fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(6.dp)) }
                else -> Button(
                    onClick = { if (!data.vocabDone) onLearn() else onQuiz() },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = WW.Indigo)
                ) { Text("Lanjutkan Misi →", fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(6.dp)) }
            }
        }

        VSpace(14)
        TheoryHomeCard(state, onOpen = onTheory, onAll = onTheoryAll)

        VSpace(14)
        val tip = when {
            data.finished > 0 -> "Kerja bagus! Sudah bantu orang tua hari ini? Catat di tab Kegiatan supaya dapat poin tambahan."
            data.day <= Curriculum.PHASE1_END -> "Fokus hari ini: Grammar #${Curriculum.currentRule(data.day)} – ${Content.rule(Curriculum.currentRule(data.day)).title}. Baca teorinya dulu di kartu hijau di atas!"
            data.day <= Curriculum.PHASE2_END -> "Fase pengulangan: aku memilihkan soal dari aturan yang masih lemah. Semangat!"
            else -> "Fase tryout! Soal campuran dari semua aturan. Tunjukkan kemampuan terbaikmu!"
        }
        Mascot(tip)

        VSpace(14)
        SectionTitle("Cara dapat poin")
        SectionCard {
            PointRow("✅", "Soal benar di percobaan pertama", "+${Points.Q_FIRST_TRY}")
            PointRow("🔁", "Soal benar setelah diulang", "+${Points.Q_RETRY}")
            PointRow("🧠", "Kata lulus tes hafalan", "+${Points.VOCAB_PASS}")
            PointRow("🎯", "Misi harian tuntas", "+${Points.DAILY_BONUS}")
            PointRow("🔥", "Streak 7 hari berturut-turut", "+${Points.STREAK7_BONUS}")
            PointRow("🎓", "Lulus cek pemahaman teori (sekali per aturan)", "+${Points.THEORY_PASS}")
            PointRow("🧹", "Kegiatan rumah (diverifikasi ortu, maks 5/hari)", "+${Points.ACTIVITY}")
            VSpace(6)
            Text("1 poin = Rp100 • Maksimal 1.000 poin (Rp100.000) per bulan", fontSize = 12.sp, color = WW.Muted)
        }
        VSpace(20)
    }
}

private data class HomeData(
    val started: Long, val finished: Long, val vocabDone: Boolean, val quizDone: Boolean,
    val day: Int, val overall: Float, val streak: Int, val monthPoints: Int,
    val level: Curriculum.Level, val words: List<String>, val grammarCount: Int,
)

@Composable
private fun PointRow(emoji: String, text: String, pts: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(emoji, fontSize = 16.sp)
        Spacer(Modifier.width(8.dp))
        Text(text, Modifier.weight(1f), fontSize = 14.sp)
        Text(pts, fontWeight = FontWeight.ExtraBold, color = WW.Mint)
    }
}

@Composable
private fun MissionStep(n: Int, title: String, sub: String, done: Boolean, enabled: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (done) Color(0xFFD1FAE5) else WW.Soft)
            .clickable(enabled = enabled) { onClick() }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(if (done) WW.Mint else if (enabled) WW.Indigo else WW.Muted),
            contentAlignment = Alignment.Center
        ) { Text(if (done) "✓" else "$n", color = Color.White, fontWeight = FontWeight.ExtraBold) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Bold)
            Text(sub, fontSize = 12.sp, color = WW.Muted)
        }
        if (enabled) Text("›", fontSize = 26.sp, color = WW.Indigo)
    }
}
