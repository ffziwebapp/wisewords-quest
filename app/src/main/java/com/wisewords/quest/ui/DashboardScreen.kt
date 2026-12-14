package com.wisewords.quest.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisewords.quest.data.Content
import com.wisewords.quest.logic.Curriculum
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun DashboardScreen(state: AppState) {
    val repo = state.repo
    val today = state.today
    val d = remember(state.version) {
        val answers = repo.answers()
        val prog = repo.vocabProgress()
        val sessions = repo.allSessions()
        DashData(
            day = Curriculum.dayNumber(repo, today),
            overall = Curriculum.overallProgress(answers, prog),
            grammar = Curriculum.ruleMastery(answers),
            accuracy = Curriculum.ruleAccuracy(answers),
            vocabLearned = prog.size,
            vocabMastered = prog.values.count { it.correct >= 2 },
            streak = repo.streak(today),
            completed = sessions.count { it.finished > 0 },
            totalSec = sessions.sumOf { it.duration },
            durByDay = sessions.associate { it.day to it.duration },
            doneDays = sessions.filter { it.finished > 0 }.map { it.day }.toSet(),
            firstTryRate = if (answers.isEmpty()) 0f else answers.count { it.firstTry } / answers.size.toFloat(),
            answered = answers.size,
            theoryRead = repo.theoryRead().size,
            theoryPassed = repo.theoryPassed().size,
        )
    }
    val start = LocalDate.ofEpochDay(repo.startDay)
    val end = start.plusDays(Curriculum.TOTAL_DAYS - 1L)
    val fmt = DateTimeFormatter.ofPattern("d MMM yyyy", Locale("id", "ID"))
    val expected = (d.day.coerceAtMost(Curriculum.TOTAL_DAYS) / Curriculum.TOTAL_DAYS.toFloat())
    val diff = d.overall - expected

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        GradientBox(WW.HeaderBrush) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Ring(d.overall, 110.dp, WW.Amber, "${(d.overall * 100).toInt()}%", "pemahaman")
                Column(
                    Modifier
                        .weight(1f)
                        .padding(start = 16.dp)
                ) {
                    Text("Target 8 Bulan", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                    Text("${start.format(fmt)} → ${end.format(fmt)}", color = Color.White.copy(alpha = 0.9f), fontSize = 13.sp)
                    VSpace(6)
                    Text("Seharusnya: ${(expected * 100).toInt()}%", color = Color.White.copy(alpha = 0.9f), fontSize = 13.sp)
                    VSpace(4)
                    Pill(
                        when {
                            diff >= -0.03f -> "✅ Sesuai target"
                            diff >= -0.10f -> "⚠️ Sedikit tertinggal"
                            else -> "⏰ Perlu dikejar"
                        },
                        Color.White.copy(alpha = 0.25f)
                    )
                }
            }
        }
        VSpace(12)
        RowSpaced {
            StatTile("🔥", "${d.streak}", "streak hari", Modifier.weight(1f))
            StatTile("🎯", "${d.completed}", "misi selesai", Modifier.weight(1f))
            StatTile("⏱", formatDuration(d.totalSec), "total belajar", Modifier.weight(1f))
        }
        VSpace(10)
        RowSpaced {
            StatTile("📗", "${d.vocabLearned}/${Content.vocab.size}", "kata dipelajari", Modifier.weight(1f))
            StatTile("⭐", "${d.vocabMastered}", "kata hafal", Modifier.weight(1f))
            StatTile("✅", "${(d.firstTryRate * 100).toInt()}%", "benar 1x coba", Modifier.weight(1f))
        }

        VSpace(10)
        RowSpaced {
            StatTile("🎓", "${d.theoryPassed}/23", "teori lulus", Modifier.weight(1f))
            StatTile("📖", "${d.theoryRead}/23", "teori dibaca", Modifier.weight(1f))
            StatTile("📝", "${d.answered}", "soal dijawab", Modifier.weight(1f))
        }

        VSpace(14)
        SectionTitle("Waktu belajar 7 hari terakhir (menit)")
        SectionCard {
            val days = (6 downTo 0).map { today - it }
            val mins = days.map { (d.durByDay[it] ?: 0L) / 60f }
            val max = (mins.maxOrNull() ?: 0f).coerceAtLeast(10f)
            Canvas(
                Modifier
                    .fillMaxWidth()
                    .height(140.dp)
            ) {
                val bw = size.width / 7f
                mins.forEachIndexed { i, m ->
                    val h = (m / max) * (size.height - 8f)
                    drawRoundRect(
                        color = if (i == 6) WW.Amber else WW.Indigo,
                        topLeft = Offset(i * bw + bw * 0.2f, size.height - h),
                        size = Size(bw * 0.6f, h.coerceAtLeast(4f)),
                        cornerRadius = CornerRadius(12f, 12f)
                    )
                }
            }
            Row(Modifier.fillMaxWidth()) {
                days.forEachIndexed { i, day ->
                    val ld = LocalDate.ofEpochDay(day)
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${mins[i].toInt()}", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text(
                            ld.dayOfWeek.getDisplayName(java.time.format.TextStyle.SHORT, Locale("id", "ID")),
                            fontSize = 11.sp, color = WW.Muted
                        )
                    }
                }
            }
        }

        VSpace(10)
        SectionTitle("Kalender misi (4 minggu)")
        SectionCard {
            val cells = (27 downTo 0).map { today - it }
            cells.chunked(7).forEach { week ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    week.forEach { day ->
                        val done = day in d.doneDays
                        val before = day < repo.startDay
                        Box(
                            Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .padding(vertical = 3.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    when {
                                        done -> WW.Mint
                                        before -> Color(0xFFF3F4F6)
                                        day == today -> WW.Amber.copy(alpha = 0.4f)
                                        else -> Color(0xFFFFE4E6)
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "${LocalDate.ofEpochDay(day).dayOfMonth}", fontSize = 11.sp,
                                color = if (done) Color.White else WW.Ink
                            )
                        }
                    }
                }
            }
            VSpace(6)
            Text("Hijau = misi selesai • Merah muda = terlewat", fontSize = 11.sp, color = WW.Muted)
        }

        VSpace(10)
        SectionTitle("Peta 8 bulan")
        SectionCard {
            (1..8).forEach { m ->
                val fromDay = (m - 1) * 30 + 1
                val toDay = m * 30
                val status = when {
                    d.day > toDay -> "✅"
                    d.day >= fromDay -> "📍"
                    else -> "🔒"
                }
                val parts = mutableListOf<String>()
                if (fromDay <= Curriculum.PHASE1_END) {
                    val a = Curriculum.currentRule(fromDay)
                    val b = Curriculum.currentRule(minOf(toDay, Curriculum.PHASE1_END))
                    parts += "Grammar #$a–#$b"
                }
                parts += if (fromDay <= 62) "kosakata baru" else "ulang kosakata lemah"
                if (toDay > Curriculum.PHASE1_END && fromDay <= Curriculum.PHASE2_END) parts += "pengulangan cerdas"
                if (toDay > Curriculum.PHASE2_END) parts += "tryout akhir"
                val focus = parts.joinToString(" • ")
                Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(status, fontSize = 18.sp, modifier = Modifier.width(30.dp))
                    Column {
                        Text("Bulan $m (hari $fromDay–$toDay)", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text(focus, fontSize = 12.sp, color = WW.Muted)
                    }
                }
            }
        }

        VSpace(10)
        SectionTitle("Pemahaman grammar per aturan")
        SectionCard {
            Content.rules.forEach { r ->
                val m = d.grammar[r.id] ?: 0f
                val acc = d.accuracy[r.id]
                Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("${r.id}", modifier = Modifier.width(26.dp), fontWeight = FontWeight.Bold, color = WW.Indigo)
                    Column(Modifier.weight(1f)) {
                        Row {
                            Text(r.title, fontSize = 13.sp, modifier = Modifier.weight(1f))
                            Text(
                                if (acc == null) "—" else "akurasi ${(acc * 100).toInt()}%",
                                fontSize = 11.sp, color = WW.Muted, textAlign = TextAlign.End
                            )
                        }
                        ProgressBar(m, if (m >= 1f) WW.Mint else WW.Indigo, 7.dp)
                    }
                }
            }
        }
        VSpace(10)
        SectionTitle("Kosakata")
        SectionCard {
            Text("Dipelajari ${d.vocabLearned} dari ${Content.vocab.size} kata")
            ProgressBar(d.vocabLearned / Content.vocab.size.toFloat(), WW.Amber)
            VSpace(8)
            Text("Sudah hafal (benar ≥ 2 kali): ${d.vocabMastered} kata")
            ProgressBar(d.vocabMastered / Content.vocab.size.toFloat(), WW.Mint)
            VSpace(6)
            Text("Total soal dijawab: ${d.answered}", fontSize = 12.sp, color = WW.Muted)
        }
        VSpace(24)
    }
}

private data class DashData(
    val day: Int,
    val overall: Float,
    val grammar: Map<Int, Float>,
    val accuracy: Map<Int, Float>,
    val vocabLearned: Int,
    val vocabMastered: Int,
    val streak: Int,
    val completed: Int,
    val totalSec: Long,
    val durByDay: Map<Long, Long>,
    val doneDays: Set<Long>,
    val firstTryRate: Float,
    val answered: Int,
    val theoryRead: Int,
    val theoryPassed: Int,
)
