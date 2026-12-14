package com.wisewords.quest.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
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
import com.wisewords.quest.data.Question

/**
 * Alur latihan:
 * 1. Jawab semua soal dalam satu putaran (tanpa langsung diberi tahu benar/salah).
 * 2. Muncul penjelasan untuk setiap soal.
 * 3. Soal yang salah wajib dikerjakan lagi (opsi diacak ulang) sampai semuanya benar.
 */
@Composable
fun QuizScreen(state: AppState, onExit: () -> Unit, onDone: () -> Unit) {
    val repo = state.repo
    val today = state.today
    val session = remember { repo.session(today)!! }
    var round by remember { mutableIntStateOf(0) }
    var pending by remember { mutableStateOf(session.quizKeys) }
    val questions = remember(round, pending) {
        pending.map { Content.buildQuestion(it, today * 7 + round * 1009L) }
    }
    var idx by remember { mutableIntStateOf(0) }
    val answers = remember(round) { mutableStateMapOf<String, Int>() }
    var reviewing by remember { mutableStateOf(false) }
    var roundPoints by remember { mutableIntStateOf(0) }
    var totalPoints by remember { mutableIntStateOf(0) }

    Column(Modifier.fillMaxSize().background(WW.Bg)) {
        MissionTopBar(
            when {
                reviewing -> "Pembahasan"
                round == 0 -> "5 Soal Latihan"
                else -> "Ulangi yang Salah (#$round)"
            },
            session.started, session.finished, onExit
        )

        if (!reviewing) {
            val q = questions[idx]
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Soal ${idx + 1} / ${questions.size}", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Pill(q.category.substringBefore(" •"), if (q.ruleId > 0) WW.Violet else WW.Sky)
                }
                VSpace(6)
                ProgressBar((idx + 1f) / questions.size, WW.Amber)
                VSpace(14)
                SectionCard {
                    Text(q.category, style = Header)
                    VSpace(4)
                    Text(q.prompt, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, color = WW.Ink)
                }
                VSpace(12)
                q.options.forEachIndexed { i, opt ->
                    val sel = answers[q.key] == i
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (sel) WW.Soft else Color.White)
                            .border(2.dp, if (sel) WW.Indigo else Color(0xFFE5E7EB), RoundedCornerShape(16.dp))
                            .clickable { answers[q.key] = i }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(if (sel) WW.Indigo else WW.Soft),
                            contentAlignment = Alignment.Center
                        ) { Text("ABCD"[i].toString(), color = if (sel) Color.White else WW.Indigo, fontWeight = FontWeight.Bold) }
                        Text(opt, fontSize = 16.sp, modifier = Modifier.padding(start = 12.dp))
                    }
                }
                VSpace(14)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (idx > 0) Button(
                        onClick = { idx-- }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = WW.Muted)
                    ) { Text("←") }
                    val last = idx == questions.size - 1
                    Button(
                        onClick = {
                            if (!last) idx++ else {
                                // ---- Koreksi putaran ----
                                var pts = 0
                                val paid = repo.paidKeys(today)
                                questions.forEach { qq ->
                                    val ok = answers[qq.key] == qq.correctIndex
                                    val isFirst = round == 0 && "first:${qq.key}" !in paid
                                    if (isFirst) {
                                        repo.recordAnswer(today, qq, ok)
                                        repo.addPaid(today, "first:${qq.key}")
                                        if (ok) pts += Points.Q_FIRST_TRY
                                    } else if (ok && "fix:${qq.key}" !in paid && "first:${qq.key}" in paid) {
                                        repo.addPaid(today, "fix:${qq.key}")
                                        pts += Points.Q_RETRY
                                    }
                                    if (qq.wordIndex >= 0) repo.vocabResult(qq.wordIndex, today, ok)
                                }
                                val granted = if (pts > 0) repo.addPoints(pts, if (round == 0) "Latihan soal" else "Perbaikan soal") else 0
                                roundPoints = granted
                                totalPoints += granted
                                reviewing = true
                            }
                        },
                        enabled = answers[q.key] != null,
                        modifier = Modifier.weight(2f),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = if (last) WW.Amber else WW.Indigo)
                    ) { Text(if (last) "Periksa Jawaban ✓" else "Berikutnya →", fontWeight = FontWeight.Bold) }
                }
                VSpace(8)
                Text(
                    "Jawab semua dulu. Pembahasan muncul setelah soal terakhir.",
                    fontSize = 12.sp, color = WW.Muted
                )
            }
        } else {
            val wrong = questions.filter { answers[it.key] != it.correctIndex }
            Review(questions, answers, roundPoints, wrong.size) {
                if (wrong.isEmpty()) {
                    onDone()
                } else {
                    pending = wrong.map { it.key }
                    round++
                    idx = 0
                    reviewing = false
                }
            }
        }
    }
}

@Composable
private fun Review(
    questions: List<Question>,
    answers: Map<String, Int>,
    roundPoints: Int,
    wrongCount: Int,
    onNext: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        GradientBox(if (wrongCount == 0) WW.MintBrush else WW.GoldBrush) {
            Column {
                Text(
                    if (wrongCount == 0) "Semua benar! 🏆" else "${questions.size - wrongCount} benar, $wrongCount perlu diulang 💪",
                    color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold
                )
                Text("+$roundPoints poin di putaran ini", color = Color.White)
            }
        }
        VSpace(12)
        questions.forEachIndexed { i, q ->
            val chosen = answers[q.key]
            val ok = chosen == q.correctIndex
            SectionCard(color = if (ok) Color(0xFFF0FDF4) else Color(0xFFFFF1F2)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (ok) "✅" else "❌", fontSize = 18.sp)
                    Text(
                        "Soal ${i + 1} • ${q.category}", style = Header,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
                VSpace(4)
                Text(q.prompt, fontWeight = FontWeight.SemiBold)
                VSpace(6)
                if (!ok && chosen != null) Text("Jawabanmu: ${q.options[chosen]}", color = WW.Coral, fontSize = 14.sp)
                Text("Jawaban benar: ${q.options[q.correctIndex]}", color = WW.Mint, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                VSpace(6)
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White)
                        .padding(10.dp)
                ) {
                    Text("💡 " + q.explanation, fontSize = 14.sp, color = WW.Ink)
                }
            }
            VSpace(10)
        }
        Button(
            onClick = onNext,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = if (wrongCount == 0) WW.Mint else WW.Coral)
        ) {
            Text(
                if (wrongCount == 0) "Selesaikan Misi 🎉" else "Kerjakan lagi $wrongCount soal yang salah →",
                fontWeight = FontWeight.Bold, modifier = Modifier.padding(6.dp)
            )
        }
        VSpace(20)
    }
}
