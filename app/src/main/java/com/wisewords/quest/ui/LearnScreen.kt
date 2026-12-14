package com.wisewords.quest.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisewords.quest.data.Content
import com.wisewords.quest.data.Points
import com.wisewords.quest.data.Vocab
import kotlin.random.Random

@Composable
fun MissionTopBar(title: String, started: Long, finished: Long, onExit: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .background(WW.HeaderBrush)
            .padding(horizontal = 12.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.2f))
                    .clickable { onExit() },
                contentAlignment = Alignment.Center
            ) { Text("✕", color = Color.White, fontWeight = FontWeight.Bold) }
            Text(
                title, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp)
            )
            TimerChip(started, finished, dark = true)
        }
    }
}

@Composable
fun LearnScreen(state: AppState, speak: (String) -> Unit, onExit: () -> Unit, onDone: () -> Unit) {
    val repo = state.repo
    val today = state.today
    val session = remember { repo.session(today)!! }
    val words = remember { session.vocabKeys.map { Content.vocab[it] } }
    var stage by remember { mutableIntStateOf(0) } // 0 = kartu hafalan, 1 = tes
    var idx by remember { mutableIntStateOf(0) }

    Column(Modifier.fillMaxSize().background(WW.Bg)) {
        MissionTopBar(
            if (stage == 0) "Hafalkan 5 Kata" else "Tes Hafalan", session.started, session.finished, onExit
        )
        if (stage == 0) {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    words.indices.forEach { i ->
                        Box(
                            Modifier
                                .weight(1f)
                                .height(8.dp)
                                .clip(RoundedCornerShape(50))
                                .background(if (i <= idx) WW.Amber else WW.Soft)
                        )
                    }
                }
                VSpace(14)
                AnimatedContent(targetState = idx, label = "card") { i ->
                    WordCard(words[i], speak)
                }
                VSpace(16)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { if (idx > 0) idx-- },
                        enabled = idx > 0,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp)
                    ) { Text("← Sebelumnya") }
                    Button(
                        onClick = { if (idx < words.size - 1) idx++ else stage = 1 },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = if (idx == words.size - 1) WW.Amber else WW.Indigo)
                    ) { Text(if (idx < words.size - 1) "Berikutnya →" else "Saya siap dites!", fontWeight = FontWeight.Bold) }
                }
                VSpace(12)
                Mascot("Tips: ucapkan kata itu 3 kali dengan keras, lalu buat 1 kalimatmu sendiri. Otak lebih cepat ingat!")
            }
        } else {
            VocabTest(words, today, state) {
                repo.addPoints(words.size * Points.VOCAB_PASS, "Hafal ${words.size} kata")
                onDone()
            }
        }
    }
}

@Composable
fun WordCard(w: Vocab, speak: (String) -> Unit) {
    SectionCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(w.word, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, color = WW.Indigo)
                Text("/${w.pron}/ • ${w.pos}", color = WW.Muted)
            }
            Box(
                Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(WW.GoldBrush)
                    .clickable { speak(w.word) },
                contentAlignment = Alignment.Center
            ) { Text("🔊", fontSize = 24.sp) }
        }
        VSpace(12)
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFFFEF3C7))
                .padding(12.dp)
        ) {
            Column {
                Text("ARTI", style = Header)
                Text(w.meaning, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = WW.Ink)
            }
        }
        VSpace(10)
        Text("DEFINISI (SEDERHANA)", style = Header)
        Text(w.definition, fontSize = 16.sp)
        VSpace(10)
        Text("CONTOH KALIMAT", style = Header)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(w.example, fontSize = 16.sp, fontStyle = FontStyle.Italic, modifier = Modifier.weight(1f))
            Text("🔊", fontSize = 20.sp, modifier = Modifier
                .padding(start = 8.dp)
                .clickable { speak(w.example) })
        }
        Text(w.exampleId, fontSize = 13.sp, color = WW.Muted)
    }
}

/** Tes arti kata: kata yang salah diulang di akhir antrean sampai benar. */
@Composable
private fun VocabTest(words: List<Vocab>, today: Long, state: AppState, onFinish: () -> Unit) {
    val repo = state.repo
    val queue = remember { mutableStateListOf<Vocab>().apply { addAll(words.shuffled()) } }
    var picked by remember { mutableStateOf<String?>(null) }
    var round by remember { mutableIntStateOf(0) }
    var passed by remember { mutableIntStateOf(0) }

    if (queue.isEmpty()) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("🧠✨", fontSize = 56.sp)
            Text("Semua kata lulus!", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
            Text("+${words.size * Points.VOCAB_PASS} poin", color = WW.Mint, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            VSpace(16)
            Button(
                onClick = onFinish, shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = WW.Indigo)
            ) { Text("Lanjut ke 5 Soal →", fontWeight = FontWeight.Bold, modifier = Modifier.padding(6.dp)) }
        }
        return
    }

    val w = queue.first()
    val options = remember(w.index, round) {
        val rnd = Random(w.index * 31 + round)
        (Content.vocab.filter { it.index != w.index }.shuffled(rnd).take(3).map { it.meaning } + w.meaning).shuffled(rnd)
    }
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text("Lulus $passed dari ${words.size} kata", color = WW.Muted)
        ProgressBar(passed / words.size.toFloat(), WW.Mint)
        VSpace(16)
        SectionCard {
            Text("Apa arti kata ini?", color = WW.Muted)
            Text(w.word, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, color = WW.Indigo)
            Text("/${w.pron}/", color = WW.Muted)
        }
        VSpace(12)
        options.forEach { opt ->
            val isCorrect = opt == w.meaning
            val bg = when {
                picked == null -> Color.White
                isCorrect -> Color(0xFFD1FAE5)
                opt == picked -> Color(0xFFFFE4E6)
                else -> Color.White
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 5.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(bg)
                    .border(2.dp, if (picked != null && isCorrect) WW.Mint else WW.Soft, RoundedCornerShape(16.dp))
                    .clickable(enabled = picked == null) {
                        picked = opt
                        repo.vocabResult(w.index, today, isCorrect)
                    }
                    .padding(14.dp)
            ) { Text(opt, fontSize = 16.sp) }
        }
        if (picked != null) {
            val ok = picked == w.meaning
            VSpace(8)
            SectionCard(color = if (ok) Color(0xFFECFDF5) else Color(0xFFFFF1F2)) {
                Text(
                    if (ok) "Benar! 🎉" else "Belum tepat. Kata ini akan muncul lagi ya.",
                    fontWeight = FontWeight.Bold, color = if (ok) WW.Mint else WW.Coral
                )
                Text("${w.word} = ${w.meaning}", fontSize = 14.sp)
                Text(w.example, fontSize = 13.sp, fontStyle = FontStyle.Italic, color = WW.Muted)
            }
            VSpace(10)
            Button(
                onClick = {
                    val first = queue.removeAt(0)
                    if (ok) passed++ else queue.add(first)
                    picked = null
                    round++
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = WW.Indigo)
            ) { Text("Lanjut", fontWeight = FontWeight.Bold, textAlign = TextAlign.Center) }
        }
    }
}
