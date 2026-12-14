package com.wisewords.quest.logic

import com.wisewords.quest.data.AnswerRow
import com.wisewords.quest.data.Content
import com.wisewords.quest.data.Repo
import com.wisewords.quest.data.VocabProg
import kotlin.random.Random

/**
 * Rencana belajar 8 bulan (240 hari):
 *  - Hari 1–138   : Fase 1 "Petualangan Baru" – 23 aturan grammar, 6 hari per aturan.
 *                   Kosakata baru 5 kata/hari (307 kata selesai sekitar hari ke-62).
 *  - Hari 139–210 : Fase 2 "Pengulangan Cerdas" – aturan & kata yang paling lemah diulang.
 *  - Hari 211–240 : Fase 3 "Tryout Akhir" – soal campuran semua aturan.
 * Setiap hari: hafal 5 kata + 5 soal (3 grammar + 2 kosakata).
 */
object Curriculum {
    const val TOTAL_DAYS = 240
    const val DAYS_PER_RULE = 6
    const val PHASE1_END = 138
    const val PHASE2_END = 210
    const val WORDS_PER_DAY = 5
    const val GRAMMAR_PER_DAY = 3
    const val VOCAB_Q_PER_DAY = 2

    fun dayNumber(repo: Repo, today: Long): Int = (today - repo.startDay + 1).toInt().coerceAtLeast(1)

    fun phase(day: Int): Int = when {
        day <= PHASE1_END -> 1
        day <= PHASE2_END -> 2
        else -> 3
    }

    fun phaseName(day: Int): String = when (phase(day)) {
        1 -> "Fase 1 • Petualangan Baru"
        2 -> "Fase 2 • Pengulangan Cerdas"
        else -> "Fase 3 • Tryout Akhir"
    }

    fun currentRule(day: Int): Int = ((day - 1) / DAYS_PER_RULE + 1).coerceIn(1, 23)

    /** Teori terbuka sesuai jadwal: aturan ke-n terbuka pada hari ke-((n-1)*6+1). */
    fun theoryUnlockedUpTo(day: Int): Int = if (day > PHASE1_END) 23 else currentRule(day)

    fun theoryUnlockDay(id: Int): Int = (id - 1) * DAYS_PER_RULE + 1

    /** Akurasi percobaan pertama per aturan (0..1), null jika belum pernah dikerjakan. */
    fun ruleAccuracy(answers: List<AnswerRow>): Map<Int, Float> =
        answers.filter { it.rule > 0 }.groupBy { it.rule }
            .mapValues { (_, l) -> l.count { it.firstTry }.toFloat() / l.size }

    /** Progres pemahaman tiap aturan: jumlah soal berbeda yang pernah benar di percobaan pertama, target 10. */
    fun ruleMastery(answers: List<AnswerRow>): Map<Int, Float> {
        val m = mutableMapOf<Int, Float>()
        for (r in 1..23) {
            val distinct = answers.filter { it.rule == r && it.firstTry }.map { it.key }.toSet().size
            m[r] = (distinct / 10f).coerceAtMost(1f)
        }
        return m
    }

    /** Kata dianggap hafal bila sudah benar 2 kali. */
    fun vocabMastery(prog: Map<Int, VocabProg>): Float {
        val total = Content.vocab.size * 2f
        return prog.values.sumOf { minOf(it.correct, 2) } / total
    }

    fun overallProgress(answers: List<AnswerRow>, prog: Map<Int, VocabProg>): Float {
        val g = ruleMastery(answers).values.average().toFloat()
        return (g + vocabMastery(prog)) / 2f
    }

    /** Membuat (atau mengambil) misi untuk hari ini. */
    fun ensureMission(repo: Repo, today: Long) {
        if (repo.session(today) != null) return
        val day = dayNumber(repo, today)
        val rnd = Random(today)
        val prog = repo.vocabProgress()
        val answers = repo.answers()

        // ---- 5 kata hari ini ----
        val unlearned = Content.vocab.map { it.index }.filter { it !in prog.keys }
        val words = unlearned.take(WORDS_PER_DAY).toMutableList()
        if (words.size < WORDS_PER_DAY) {
            val review = prog.values
                .sortedWith(compareByDescending<VocabProg> { it.wrong - it.correct }.thenBy { it.lastDay })
                .map { it.word }
                .filter { it !in words }
            // Ambil dari 15 kata terlemah secara acak supaya bervariasi
            words += review.take(15).shuffled(rnd).take(WORDS_PER_DAY - words.size)
        }

        // ---- 3 soal grammar ----
        val correctKeys = answers.filter { it.firstTry }.map { it.key }.toSet()
        val seenKeys = answers.map { it.key }.toSet()
        val lastResult = answers.associateBy({ it.key }, { it.firstTry }) // hasil terakhir per soal
        val grammar = mutableListOf<String>()

        fun keysOf(rule: Int) = Content.rule(rule).questions.indices.map { "g:$rule:$it" }
        fun pickFrom(rule: Int, n: Int) {
            val all = keysOf(rule).filter { it !in grammar }
            val unseen = all.filter { it !in seenKeys }.shuffled(rnd)
            val notYet = all.filter { it in seenKeys && it !in correctKeys }.shuffled(rnd)
            val rest = all.filter { it in correctKeys }.shuffled(rnd)
            grammar += (unseen + notYet + rest).take(n)
        }

        when (phase(day)) {
            1 -> {
                val r = currentRule(day)
                pickFrom(r, 2)
                // soal ke-3: ulangi soal lama yang pernah salah, kalau tidak ada pakai aturan yang sama
                val wrongOld = lastResult.filter { (k, ok) -> !ok && k.startsWith("g:") && k !in grammar }
                    .keys.shuffled(rnd).firstOrNull()
                if (wrongOld != null) grammar += wrongOld else pickFrom(r, 1)
            }
            else -> {
                val acc = ruleAccuracy(answers)
                val weakest = (1..23).sortedBy { acc[it] ?: 0f }
                val pool = if (phase(day) == 2) weakest.take(8) else (1..23).toList()
                pool.shuffled(rnd).take(GRAMMAR_PER_DAY).forEach { pickFrom(it, 1) }
            }
        }
        while (grammar.size < GRAMMAR_PER_DAY) pickFrom(rnd.nextInt(1, 24), 1)

        // ---- 2 soal kosakata ----
        val vocabQ = mutableListOf<String>()
        val learned = prog.keys.toList()
        val first = words.first()
        vocabQ += "v:${typeFor(first, rnd)}:$first"
        val reviewWord = learned.filter { it !in words }
            .sortedByDescending { (prog[it]?.wrong ?: 0) - (prog[it]?.correct ?: 0) }
            .take(20).shuffled(rnd).firstOrNull() ?: words.getOrElse(1) { first }
        vocabQ += "v:${typeFor(reviewWord, rnd)}:$reviewWord"

        val quiz = (grammar.take(GRAMMAR_PER_DAY) + vocabQ).shuffled(rnd)
        repo.createSession(today, words, quiz)
    }

    private fun typeFor(word: Int, rnd: Random): Int {
        val t = rnd.nextInt(0, 3)
        return if (t == 2 && !Content.hasFillType(word)) 0 else t
    }

    // ---------- Level & gelar ----------
    data class Level(val level: Int, val title: String, val progressToNext: Float)

    private val titles = listOf(
        "Word Seeker", "Grammar Scout", "Sentence Builder", "Vocab Ranger",
        "Grammar Knight", "Word Wizard", "Eloquent Explorer", "Lexicon Master", "WiseWords Legend",
    )

    fun level(totalPoints: Int): Level {
        val per = 250
        val lvl = totalPoints / per + 1
        return Level(lvl, titles[(lvl - 1).coerceAtMost(titles.size - 1)], (totalPoints % per) / per.toFloat())
    }
}
