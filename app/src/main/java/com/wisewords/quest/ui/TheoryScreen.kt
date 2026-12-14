package com.wisewords.quest.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisewords.quest.data.Content
import com.wisewords.quest.data.Points
import com.wisewords.quest.logic.Curriculum
import kotlin.random.Random

/** Kartu di Beranda: "Teori Grammar Hari Ini". */
@Composable
fun TheoryHomeCard(state: AppState, onOpen: (Int) -> Unit, onAll: () -> Unit) {
    val repo = state.repo
    val info = remember(state.version) {
        val day = Curriculum.dayNumber(repo, state.today)
        Triple(Curriculum.theoryUnlockedUpTo(day), repo.theoryRead(), repo.theoryPassed())
    }
    val (unlocked, read, passed) = info
    val day = Curriculum.dayNumber(repo, state.today)
    val todayRule = if (day > Curriculum.PHASE1_END) {
        // Fase pengulangan: sarankan teori pertama yang belum lulus
        (1..23).firstOrNull { it !in passed } ?: 23
    } else Curriculum.currentRule(day)
    val r = Content.rule(todayRule)
    val isPassed = todayRule in passed
    val isRead = todayRule in read

    GradientBox(WW.MintBrush) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("🎓", fontSize = 30.sp)
                Column(
                    Modifier
                        .weight(1f)
                        .padding(start = 10.dp)
                ) {
                    Text("Teori Grammar Hari Ini", color = Color.White.copy(alpha = 0.9f), fontSize = 13.sp)
                    Text("#${r.id} ${r.title}", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
                }
                Pill(
                    when {
                        isPassed -> "✓ Lulus"
                        isRead -> "Dibaca"
                        else -> "Baru"
                    },
                    Color.White.copy(alpha = 0.25f)
                )
            }
            VSpace(8)
            Text(
                if (isPassed) "Sudah lulus cek pemahaman. Baca lagi kapan saja untuk mengulang."
                else "Pelajari teorinya, lalu lulus 3 soal cek pemahaman: +${Points.THEORY_PASS} poin.",
                color = Color.White, fontSize = 13.sp
            )
            VSpace(10)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { onOpen(todayRule) },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                    modifier = Modifier.weight(1f)
                ) { Text("📖 Baca Teori", color = WW.Mint, fontWeight = FontWeight.ExtraBold) }
                Button(
                    onClick = onAll,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.25f)),
                    modifier = Modifier.weight(1f)
                ) { Text("Semua ($unlocked/23)", color = Color.White, fontWeight = FontWeight.Bold) }
            }
        }
    }
}

/** Daftar 23 teori; terbuka sesuai jadwal 8 bulan. */
@Composable
fun TheoryHubScreen(state: AppState, onOpen: (Int) -> Unit, onBack: () -> Unit) {
    val repo = state.repo
    val day = Curriculum.dayNumber(repo, state.today)
    val unlocked = Curriculum.theoryUnlockedUpTo(day)
    val read = remember(state.version) { repo.theoryRead() }
    val passed = remember(state.version) { repo.theoryPassed() }
    Column(Modifier.fillMaxSize().background(WW.Bg)) {
        TheoryHeader("🎓 Teori Grammar", "Lulus ${passed.size}/23 • Terbuka $unlocked/23", onBack)
        LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            item {
                VSpace(12)
                Mascot("Teori dibuka bertahap sesuai jadwal: 1 aturan setiap ${Curriculum.DAYS_PER_RULE} hari. Lulus cek pemahaman = +${Points.THEORY_PASS} poin!")
                VSpace(8)
            }
            items(Content.rules) { r ->
                val open = r.id <= unlocked
                val ok = r.id in passed
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (open) Color.White else Color(0xFFF3F4F6))
                        .clickable(enabled = open) { onOpen(r.id) }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    ok -> WW.Mint
                                    open -> WW.Indigo
                                    else -> Color(0xFFD1D5DB)
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            when {
                                ok -> "✓"
                                open -> "${r.id}"
                                else -> "🔒"
                            },
                            color = Color.White, fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Column(
                        Modifier
                            .weight(1f)
                            .padding(start = 12.dp)
                    ) {
                        Text(r.title, fontWeight = FontWeight.Bold, color = if (open) WW.Ink else WW.Muted)
                        Text(
                            when {
                                ok -> "Lulus cek pemahaman"
                                r.id in read -> "Sudah dibaca • belum lulus cek"
                                open -> "Terbuka • belum dibaca"
                                else -> "Terbuka di hari ke-${Curriculum.theoryUnlockDay(r.id)} (± ${Curriculum.theoryUnlockDay(r.id) - day} hari lagi)"
                            },
                            fontSize = 12.sp, color = WW.Muted
                        )
                    }
                    if (open) Text("›", fontSize = 24.sp, color = WW.Indigo)
                }
            }
            item { VSpace(24) }
        }
    }
}

@Composable
private fun TheoryHeader(title: String, sub: String, onBack: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .background(WW.MintBrush)
            .padding(16.dp)
    ) {
        Column {
            Text("← Kembali", color = Color.White, modifier = Modifier.clickable { onBack() })
            VSpace(6)
            Text(title, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
            Text(sub, color = Color.White.copy(alpha = 0.92f), fontSize = 13.sp)
        }
    }
}

/** Halaman teori lengkap satu aturan + cek pemahaman. */
@Composable
fun TheoryDetailScreen(state: AppState, id: Int, speak: (String) -> Unit, onBack: () -> Unit) {
    val repo = state.repo
    val r = Content.rule(id)
    val t = Content.theory(id)
    LaunchedEffect(id) { repo.markTheoryRead(id); state.changed() }
    val passed = remember(state.version) { id in repo.theoryPassed() }

    Column(Modifier.fillMaxSize().background(WW.Bg)) {
        TheoryHeader("#${r.id} ${r.title}", "Sumber: TOEFL Grammar Guide • penjelasan versi siswa SMP", onBack)
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            // 1. Pengantar
            SectionCard(color = Color(0xFFEEF2FF)) {
                Text("🧭 Apa itu ${r.title}?", fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                VSpace(4)
                Text(t.intro, fontSize = 15.sp)
            }

            // 2. Teori bertahap
            SectionTitle("Teori langkah demi langkah")
            t.steps.forEachIndexed { i, s ->
                Row(Modifier.padding(vertical = 5.dp)) {
                    Box(
                        Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(WW.Indigo),
                        contentAlignment = Alignment.Center
                    ) { Text("${i + 1}", color = Color.White, fontWeight = FontWeight.Bold) }
                    Spacer(Modifier.width(10.dp))
                    Column(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White)
                            .padding(12.dp)
                    ) {
                        Text(s.title.substringAfter("– ").ifBlank { s.title }, fontWeight = FontWeight.Bold, color = WW.Indigo)
                        Text(s.text, fontSize = 15.sp)
                    }
                }
            }

            // 3. Tabel rumus
            SectionTitle("Tabel rumus")
            TheoryTable(t.table)

            // 4. Kapan dipakai & kata penanda
            SectionTitle("Kapan dipakai?")
            SectionCard {
                t.uses.forEach { u ->
                    Row(Modifier.padding(vertical = 3.dp)) {
                        Text("✔", color = WW.Mint, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(8.dp))
                        Text(u, fontSize = 15.sp)
                    }
                }
                VSpace(8)
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFFEF3C7))
                        .padding(10.dp)
                ) {
                    Column {
                        Text("🔎 KATA PENANDA", style = Header)
                        Text(t.signal, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            // 5. Perbandingan bahasa Indonesia
            SectionTitle("Bandingkan dengan bahasa Indonesia 🇮🇩")
            SectionCard(color = Color(0xFFFFF7ED)) {
                Text(t.compare, fontSize = 15.sp)
            }

            // 6. Kesalahan umum
            SectionTitle("Kesalahan umum siswa Indonesia")
            t.mistakes.forEach { m ->
                SectionCard(modifier = Modifier.padding(vertical = 4.dp)) {
                    Row {
                        Text("✗ ", color = WW.Coral, fontWeight = FontWeight.ExtraBold)
                        Text(m.wrong, color = WW.Coral, fontSize = 15.sp)
                    }
                    Row {
                        Text("✓ ", color = WW.Mint, fontWeight = FontWeight.ExtraBold)
                        Text(m.right, color = Color(0xFF047857), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Text("💡 " + m.why, fontSize = 13.sp, color = WW.Muted)
                }
            }

            // 7. Contoh bersuara
            SectionTitle("Contoh kalimat (ketuk 🔊 untuk mendengar)")
            SectionCard {
                t.examples.forEachIndexed { i, ex ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                            .clickable { speak(ex.en.substringAfter("→ ").ifBlank { ex.en }) },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(WW.GoldBrush),
                            contentAlignment = Alignment.Center
                        ) { Text("🔊", fontSize = 16.sp) }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(ex.en, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            Text(ex.id, fontSize = 13.sp, color = WW.Muted, fontStyle = FontStyle.Italic)
                        }
                    }
                    if (i < t.examples.size - 1) Box(
                        Modifier
                            .fillMaxWidth()
                            .padding(start = 46.dp)
                            .height(1.dp)
                            .background(WW.Soft)
                    )
                }
            }

            // 8. Cek pemahaman
            SectionTitle("Cek pemahaman")
            TheoryCheck(id, passed) {
                val got = repo.passTheory(id, r.title)
                state.changed()
                got
            }
            VSpace(28)
        }
    }
}

@Composable
private fun TheoryTable(rows: List<List<String>>) {
    val header = rows.first()
    val body = rows.drop(1)
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .border(1.dp, WW.Soft, RoundedCornerShape(16.dp))
            .horizontalScroll(rememberScrollState())
    ) {
        Column {
            Row(Modifier.background(WW.Indigo)) {
                header.forEachIndexed { i, h -> TableCell(h, i, true) }
            }
            body.forEachIndexed { r, row ->
                Row(Modifier.background(if (r % 2 == 0) Color.White else Color(0xFFF8F7FF))) {
                    row.forEachIndexed { i, c -> TableCell(c, i, false) }
                }
            }
        }
    }
}

@Composable
private fun TableCell(text: String, col: Int, header: Boolean) {
    val w = when (col) {
        0 -> 120.dp
        1 -> 170.dp
        else -> 200.dp
    }
    Box(
        Modifier
            .width(w)
            .padding(horizontal = 10.dp, vertical = 9.dp)
    ) {
        Text(
            text,
            color = if (header) Color.White else if (col == 0) WW.Indigo else WW.Ink,
            fontWeight = if (header || col == 0) FontWeight.Bold else FontWeight.Normal,
            fontSize = 13.sp
        )
    }
}

/**
 * 3 soal cek pemahaman. Jawab semuanya → lihat pembahasan.
 * Lulus jika ketiganya benar dalam satu percobaan; jika belum, ulangi (opsi diacak ulang).
 */
@Composable
private fun TheoryCheck(id: Int, alreadyPassed: Boolean, onPass: () -> Int) {
    val qs = Content.theory(id).check
    var attempt by remember { mutableIntStateOf(0) }
    val answers = remember(attempt) { mutableStateMapOf<Int, Int>() }
    var checked by remember(attempt) { mutableStateOf(false) }
    var reward by remember { mutableStateOf<Int?>(null) }
    val shuffled = remember(attempt) {
        qs.mapIndexed { i, q ->
            val opts = q.options.shuffled(Random(id * 100 + i * 7 + attempt))
            Pair(opts, opts.indexOf(q.options[0]))
        }
    }

    SectionCard(color = Color(0xFFF0FDF4)) {
        Text(
            if (alreadyPassed) "✅ Kamu sudah lulus teori ini. Coba lagi untuk latihan (tanpa poin)."
            else "Jawab 3 soal. Lulus jika semuanya benar: +${Points.THEORY_PASS} poin (sekali per aturan).",
            fontSize = 13.sp, color = WW.Muted
        )
        qs.forEachIndexed { i, q ->
            val (opts, correct) = shuffled[i]
            VSpace(10)
            Text("${i + 1}. ${q.q}", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            opts.forEachIndexed { k, o ->
                val sel = answers[i] == k
                val bg = when {
                    !checked -> if (sel) WW.Soft else Color.White
                    k == correct -> Color(0xFFD1FAE5)
                    sel -> Color(0xFFFFE4E6)
                    else -> Color.White
                }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(bg)
                        .border(1.5.dp, if (sel) WW.Indigo else Color(0xFFE5E7EB), RoundedCornerShape(12.dp))
                        .clickable(enabled = !checked) { answers[i] = k }
                        .padding(10.dp)
                ) { Text(o, fontSize = 14.sp) }
            }
            if (checked) {
                val ok = answers[i] == correct
                Text(
                    (if (ok) "✅ Benar. " else "❌ Jawaban benar: ${opts[correct]}. ") + q.explain,
                    fontSize = 13.sp, color = if (ok) Color(0xFF047857) else WW.Coral,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
        VSpace(12)
        if (!checked) {
            Button(
                onClick = {
                    checked = true
                    val allOk = qs.indices.all { answers[it] == shuffled[it].second }
                    if (allOk) reward = onPass()
                },
                enabled = answers.size == qs.size,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = WW.Mint)
            ) { Text("Periksa Jawaban", fontWeight = FontWeight.Bold) }
        } else {
            val allOk = qs.indices.all { answers[it] == shuffled[it].second }
            if (allOk) {
                val got = reward ?: 0
                Text(
                    if (got > 0) "🎉 Lulus! +$got poin" else "🎉 Semua benar!",
                    fontWeight = FontWeight.ExtraBold, color = Color(0xFF047857), fontSize = 17.sp
                )
            } else {
                Text("Belum semua benar. Baca lagi bagian teorinya, lalu coba lagi ya!", color = WW.Coral, fontWeight = FontWeight.Bold)
                VSpace(6)
                Button(
                    onClick = { attempt++ },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = WW.Coral)
                ) { Text("Coba Lagi 🔁", fontWeight = FontWeight.Bold) }
            }
        }
    }
}
