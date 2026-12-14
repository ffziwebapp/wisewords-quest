package com.wisewords.quest.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.wisewords.quest.logic.Curriculum

/** Perpustakaan materi: 23 aturan grammar dan kamus 307 kata (kata yang sudah dipelajari terbuka). */
@Composable
fun LibraryScreen(state: AppState, speak: (String) -> Unit, onRule: (Int) -> Unit) {
    val repo = state.repo
    var tab by remember { mutableIntStateOf(0) }
    val data = remember(state.version) {
        val answers = repo.answers()
        Triple(Curriculum.ruleMastery(answers), repo.vocabProgress(), Curriculum.dayNumber(repo, state.today))
    }
    val (mastery, prog, day) = data
    Column(Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = tab, containerColor = Color.White) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("📘 Grammar (23)") })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("📗 Kosakata (${Content.vocab.size})") })
        }
        if (tab == 0) {
            val unlockedUpTo = if (day > Curriculum.PHASE1_END) 23 else Curriculum.currentRule(day)
            LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                item { VSpace(12); Text("Sumber: TOEFL Grammar Guide (T. Dickeson)", fontSize = 12.sp, color = WW.Muted); VSpace(6) }
                items(Content.rules) { r ->
                    val open = r.id <= unlockedUpTo
                    val m = mastery[r.id] ?: 0f
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color.White)
                            .clickable { onRule(r.id) }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(if (m >= 1f) WW.Mint else if (open) WW.Indigo else Color(0xFFD1D5DB)),
                            contentAlignment = Alignment.Center
                        ) { Text(if (m >= 1f) "★" else "${r.id}", color = Color.White, fontWeight = FontWeight.ExtraBold) }
                        Column(
                            Modifier
                                .weight(1f)
                                .padding(start = 12.dp)
                        ) {
                            Text(r.title, fontWeight = FontWeight.Bold)
                            Text(
                                if (open) "Dipahami ${(m * 100).toInt()}%" else "Jadwal: hari ke-${(r.id - 1) * Curriculum.DAYS_PER_RULE + 1}",
                                fontSize = 12.sp, color = WW.Muted
                            )
                            VSpace(4)
                            ProgressBar(m, WW.Mint, 6.dp)
                        }
                        Text("›", fontSize = 24.sp, color = WW.Indigo, modifier = Modifier.padding(start = 8.dp))
                    }
                }
                item { VSpace(20) }
            }
        } else {
            var query by remember { mutableStateOf("") }
            var openWord by remember { mutableIntStateOf(-1) }
            val list = Content.vocab.filter {
                query.isBlank() || it.word.contains(query, true) || it.meaning.contains(query, true)
            }
            LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                item {
                    VSpace(10)
                    OutlinedTextField(
                        value = query, onValueChange = { query = it }, singleLine = true,
                        label = { Text("Cari kata / arti") }, modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        "Sumber: IELTS, TOEFL & TOEIC Vocabulary (2020). Sudah dipelajari: ${prog.size} kata",
                        fontSize = 12.sp, color = WW.Muted, modifier = Modifier.padding(vertical = 6.dp)
                    )
                }
                items(list, key = { it.index }) { w ->
                    val p = prog[w.index]
                    val learned = p != null
                    if (openWord == w.index) {
                        Box(Modifier.padding(vertical = 5.dp).clickable { openWord = -1 }) { WordCard(w, speak) }
                    } else {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White)
                                .clickable { openWord = w.index }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                when {
                                    p == null -> "○"
                                    p.correct >= 2 -> "★"
                                    else -> "◐"
                                },
                                color = if (learned) WW.Amber else WW.Muted, fontSize = 18.sp
                            )
                            Column(
                                Modifier
                                    .weight(1f)
                                    .padding(start = 10.dp)
                            ) {
                                Text(w.word, fontWeight = FontWeight.Bold)
                                Text(w.meaning, fontSize = 13.sp, color = WW.Muted, maxLines = 1)
                            }
                        }
                    }
                }
                item { VSpace(20) }
            }
        }
    }
}

@Composable
fun RuleDetailScreen(id: Int, speak: (String) -> Unit, onBack: () -> Unit) {
    val r = Content.rule(id)
    Column(Modifier.fillMaxSize().background(WW.Bg)) {
        Box(
            Modifier
                .fillMaxWidth()
                .background(WW.HeaderBrush)
                .padding(16.dp)
        ) {
            Column {
                Text("← Kembali", color = Color.White, modifier = Modifier.clickable { onBack() })
                VSpace(8)
                Text("Grammar Rule #${r.id}", color = Color.White.copy(alpha = 0.85f))
                Text(r.title, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            SectionCard {
                Text("📖 Penjelasan", fontWeight = FontWeight.Bold)
                Text(r.summary, fontSize = 15.sp)
            }
            VSpace(10)
            SectionCard(color = Color(0xFFEEF2FF)) {
                Text("🧩 Rumus", fontWeight = FontWeight.Bold)
                r.formula.split("•").forEach { Text("• " + it.trim(), fontSize = 15.sp) }
            }
            VSpace(10)
            SectionCard {
                Text("💬 Contoh", fontWeight = FontWeight.Bold)
                r.examples.split("•").forEach { ex ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 3.dp)) {
                        Text(ex.trim(), fontSize = 15.sp, modifier = Modifier.weight(1f))
                        Text("🔊", modifier = Modifier.clickable { speak(ex.trim()) })
                    }
                }
            }
            VSpace(10)
            SectionCard(color = Color(0xFFFEF3C7)) {
                Text("⚠️ Tips penting", fontWeight = FontWeight.Bold)
                Text(r.tips, fontSize = 15.sp)
            }
            VSpace(10)
            Mascot("Soal aturan ini muncul di misi harian sesuai jadwal. Baca rumusnya dulu, nanti lebih mudah!")
            VSpace(20)
        }
    }
}
