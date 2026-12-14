package com.wisewords.quest.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisewords.quest.data.Repo
import com.wisewords.quest.logic.Curriculum

sealed class Screen {
    data object Onboard : Screen()
    data object Main : Screen()
    data object Learn : Screen()
    data object Quiz : Screen()
    data class Complete(val bonus: Int, val streak: Int) : Screen()
    data object Parent : Screen()
    data class Rule(val id: Int) : Screen()
    data object TheoryHub : Screen()
    data class TheoryDetail(val id: Int, val fromHub: Boolean) : Screen()
}

enum class MainTab(val label: String, val emoji: String) {
    Home("Beranda", "🏠"), Library("Materi", "📚"), Dashboard("Progres", "📊"),
    Chores("Kegiatan", "🧹"), Rewards("Poin", "🎁")
}

/** State bersama yang dibaca layar; [version] dinaikkan setiap data berubah. */
class AppState(val repo: Repo) {
    var version by mutableIntStateOf(0)
    fun changed() { version++ }
    val today: Long get() = Repo.today()
}

@Composable
fun App(repo: Repo, speak: (String) -> Unit) {
    val state = remember { AppState(repo) }
    var screen by remember { mutableStateOf<Screen>(if (repo.onboarded) Screen.Main else Screen.Onboard) }
    var tab by remember { mutableStateOf(MainTab.Home) }

    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(screen) {
        if (screen == Screen.Main && Build.VERSION.SDK_INT >= 33 && !repo.notifAsked) {
            repo.notifAsked = true
            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    BackHandler(enabled = screen != Screen.Main && screen != Screen.Onboard) {
        val cur = screen
        screen = if (cur is Screen.TheoryDetail && cur.fromHub) Screen.TheoryHub else Screen.Main
        state.changed()
    }
    BackHandler(enabled = screen == Screen.Main && tab != MainTab.Home) { tab = MainTab.Home }

    Box(
        Modifier
            .fillMaxSize()
            .background(WW.Bg)
            .safeDrawingPadding()
    ) {
    when (val s = screen) {
        Screen.Onboard -> Onboarding(repo) {
            state.changed(); screen = Screen.Main
        }
        Screen.Learn -> LearnScreen(state, speak, onExit = { state.changed(); screen = Screen.Main }) {
            state.changed()
            screen = finishPart(state, vocab = true)
        }
        Screen.Quiz -> QuizScreen(state, onExit = { state.changed(); screen = Screen.Main }) {
            state.changed()
            screen = finishPart(state, vocab = false)
        }
        is Screen.Complete -> CompleteScreen(state, s.bonus, s.streak) {
            state.changed(); screen = Screen.Main; tab = MainTab.Dashboard
        }
        Screen.Parent -> ParentScreen(state) { state.changed(); screen = Screen.Main }
        is Screen.Rule -> RuleDetailScreen(s.id, speak) { screen = Screen.Main }
        Screen.TheoryHub -> TheoryHubScreen(
            state,
            onOpen = { screen = Screen.TheoryDetail(it, fromHub = true) },
            onBack = { state.changed(); screen = Screen.Main },
        )
        is Screen.TheoryDetail -> TheoryDetailScreen(state, s.id, speak) {
            state.changed()
            screen = if (s.fromHub) Screen.TheoryHub else Screen.Main
        }
        Screen.Main -> Scaffold(
            containerColor = WW.Bg,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                NavigationBar(containerColor = Color.White, windowInsets = WindowInsets(0, 0, 0, 0)) {
                    MainTab.entries.forEach { t ->
                        NavigationBarItem(
                            selected = tab == t,
                            onClick = { tab = t },
                            icon = { Text(t.emoji, fontSize = 20.sp) },
                            label = { Text(t.label, fontSize = 11.sp) },
                            colors = NavigationBarItemDefaults.colors(indicatorColor = WW.Soft),
                        )
                    }
                }
            }
        ) { pad ->
            Box(Modifier.padding(pad)) {
                when (tab) {
                    MainTab.Home -> HomeScreen(
                        state,
                        onLearn = { screen = Screen.Learn },
                        onQuiz = { screen = Screen.Quiz },
                        onParent = { screen = Screen.Parent },
                        onTheory = { screen = Screen.TheoryDetail(it, fromHub = false) },
                        onTheoryAll = { screen = Screen.TheoryHub },
                    )
                    MainTab.Library -> LibraryScreen(state, speak) { screen = Screen.Rule(it) }
                    MainTab.Dashboard -> DashboardScreen(state)
                    MainTab.Chores -> ChoresScreen(state)
                    MainTab.Rewards -> RewardsScreen(state)
                }
            }
        }
    }
    }
}

/** Dipanggil setelah bagian kosakata/soal selesai: beri bonus bila misi harian tuntas. */
private fun finishPart(state: AppState, vocab: Boolean): Screen {
    val repo = state.repo
    val day = state.today
    val justDone = repo.markDone(day, vocab)
    if (!justDone) return Screen.Main
    var bonus = repo.addPoints(com.wisewords.quest.data.Points.DAILY_BONUS, "Bonus misi harian tuntas")
    val streak = repo.streak(day)
    if (streak > 0 && streak % 7 == 0) {
        bonus += repo.addPoints(com.wisewords.quest.data.Points.STREAK7_BONUS, "Bonus streak $streak hari")
    }
    state.changed()
    return Screen.Complete(bonus, streak)
}

@Composable
private fun Onboarding(repo: Repo, onDone: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    var pin2 by remember { mutableStateOf("") }
    var err by remember { mutableStateOf("") }
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        VSpace(20)
        GradientBox(WW.HeaderBrush) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("🦉📖✨", fontSize = 44.sp)
                Text("WiseWords Quest", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold)
                Text(
                    "Petualangan 8 bulan menaklukkan 307 kosakata akademik dan 23 aturan grammar TOEFL",
                    color = Color.White.copy(alpha = 0.9f), textAlign = TextAlign.Center
                )
            }
        }
        VSpace(16)
        Mascot("Halo! Aku Prof. Owly. Setiap hari kita hafal 5 kata dan jawab 5 soal. Yuk mulai!")
        VSpace(16)
        SectionCard {
            Text("Data siswa", fontWeight = FontWeight.Bold)
            OutlinedTextField(
                value = name, onValueChange = { name = it.take(30) },
                label = { Text("Nama panggilan siswa") }, singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            VSpace(12)
            Text("PIN Orang Tua (4 angka)", fontWeight = FontWeight.Bold)
            Text(
                "Dipakai untuk membuka Mode Orang Tua: memverifikasi kegiatan dan menyetujui penukaran poin.",
                fontSize = 12.sp, color = WW.Muted
            )
            OutlinedTextField(
                value = pin, onValueChange = { v -> pin = v.filter { it.isDigit() }.take(4) },
                label = { Text("PIN") }, singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = pin2, onValueChange = { v -> pin2 = v.filter { it.isDigit() }.take(4) },
                label = { Text("Ulangi PIN") }, singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                modifier = Modifier.fillMaxWidth()
            )
            if (err.isNotEmpty()) Text(err, color = WW.Coral, fontSize = 13.sp)
            VSpace(12)
            Button(
                onClick = {
                    err = when {
                        name.isBlank() -> "Isi nama dulu ya."
                        pin.length != 4 -> "PIN harus 4 angka."
                        pin != pin2 -> "PIN tidak sama."
                        else -> ""
                    }
                    if (err.isEmpty()) {
                        repo.studentName = name.trim()
                        repo.setPin(pin)
                        repo.startDay = Repo.today()
                        onDone()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = WW.Indigo)
            ) { Text("Mulai Petualangan 🚀", modifier = Modifier.padding(6.dp), fontWeight = FontWeight.Bold) }
            VSpace(4)
            Text(
                "Target: selesai dalam ${Curriculum.TOTAL_DAYS} hari (8 bulan).",
                fontSize = 12.sp, color = WW.Muted
            )
        }
    }
}
