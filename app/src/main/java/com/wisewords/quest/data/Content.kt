package com.wisewords.quest.data

import android.content.Context
import org.json.JSONArray
import kotlin.random.Random

/** Satu kata dari buku "IELTS, TOEFL & TOEIC Vocabulary". */
data class Vocab(
    val index: Int,
    val word: String,
    val pron: String,
    val pos: String,
    val meaning: String,
    val definition: String,
    val example: String,
    val exampleId: String,
)

data class GrammarQuestion(
    val q: String,
    /** options[0] selalu jawaban benar di file sumber; diacak saat ditampilkan. */
    val options: List<String>,
    val explain: String,
)

/** Satu aturan dari buku "TOEFL Grammar Guide" (23 aturan). */
data class GrammarRule(
    val id: Int,
    val title: String,
    val summary: String,
    val formula: String,
    val examples: String,
    val tips: String,
    val questions: List<GrammarQuestion>,
)

/** Soal siap tampil (opsi sudah diacak). */
data class Question(
    val key: String,
    val category: String,
    val prompt: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String,
    val ruleId: Int = 0,
    val wordIndex: Int = -1,
)

object Content {
    lateinit var vocab: List<Vocab>
        private set
    lateinit var rules: List<GrammarRule>
        private set
    private var loaded = false

    fun load(ctx: Context) {
        if (loaded) return
        val v = JSONArray(ctx.assets.open("vocab.json").bufferedReader().use { it.readText() })
        vocab = (0 until v.length()).map { i ->
            val o = v.getJSONObject(i)
            Vocab(
                i, o.getString("word"), o.getString("pron"), o.getString("pos"),
                o.getString("meaning"), o.getString("definition"),
                o.getString("example"), o.getString("exampleId"),
            )
        }
        val g = JSONArray(ctx.assets.open("grammar.json").bufferedReader().use { it.readText() })
        rules = (0 until g.length()).map { i ->
            val o = g.getJSONObject(i)
            val qs = o.getJSONArray("questions")
            GrammarRule(
                o.getInt("id"), o.getString("title"), o.getString("summary"),
                o.getString("formula"), o.getString("examples"), o.getString("tips"),
                (0 until qs.length()).map { j ->
                    val q = qs.getJSONObject(j)
                    val opts = q.getJSONArray("options")
                    GrammarQuestion(
                        q.getString("q"),
                        (0 until opts.length()).map { k -> opts.getString(k) },
                        q.getString("explain"),
                    )
                },
            )
        }
        loaded = true
    }

    fun rule(id: Int): GrammarRule = rules.first { it.id == id }

    /** Kunci soal: "g:<ruleId>:<idx>" atau "v:<tipe>:<wordIndex>". */
    fun buildQuestion(key: String, seed: Long): Question {
        val p = key.split(":")
        val rnd = Random(seed xor key.hashCode().toLong())
        return if (p[0] == "g") {
            val r = rule(p[1].toInt())
            val gq = r.questions[p[2].toInt()]
            val shuffled = gq.options.shuffled(rnd)
            Question(
                key, "Grammar • ${r.title}", gq.q, shuffled,
                shuffled.indexOf(gq.options[0]), gq.explain, ruleId = r.id,
            )
        } else {
            vocabQuestion(p[1].toInt(), p[2].toInt(), rnd, key)
        }
    }

    private fun distractors(w: Vocab, rnd: Random, n: Int = 3): List<Vocab> =
        vocab.filter { it.index != w.index }.shuffled(rnd).take(n)

    private fun vocabQuestion(type: Int, wi: Int, rnd: Random, key: String): Question {
        val w = vocab[wi]
        val others = distractors(w, rnd)
        val info = "${w.word} (${w.pron}, ${w.pos}) = ${w.meaning}.\nContoh: ${w.example}\n(${w.exampleId})"
        return when (type) {
            0 -> {
                val opts = (others.map { it.meaning } + w.meaning).shuffled(rnd)
                Question(key, "Vocabulary • Arti kata", "Apa arti kata \"${w.word}\"?",
                    opts, opts.indexOf(w.meaning), info, wordIndex = wi)
            }
            1 -> {
                val opts = (others.map { it.word } + w.word).shuffled(rnd)
                Question(key, "Vocabulary • Definisi",
                    "Which word means: \"${w.definition}\"?",
                    opts, opts.indexOf(w.word), info, wordIndex = wi)
            }
            else -> {
                val blanked = blankSentence(w)
                val opts = (others.map { it.word.lowercase() } + w.word.lowercase()).shuffled(rnd)
                if (blanked == null) {
                    val o2 = (others.map { it.meaning } + w.meaning).shuffled(rnd)
                    Question(key, "Vocabulary • Arti kata", "Apa arti kata \"${w.word}\"?",
                        o2, o2.indexOf(w.meaning), info, wordIndex = wi)
                } else {
                    Question(key, "Vocabulary • Lengkapi kalimat",
                        "Pilih kata dasar yang tepat untuk mengisi titik-titik:\n$blanked",
                        opts, opts.indexOf(w.word.lowercase()), info, wordIndex = wi)
                }
            }
        }
    }

    /** Menghilangkan kata (atau bentuk turunannya) dari contoh kalimat. */
    fun blankSentence(w: Vocab): String? {
        val base = w.word.lowercase()
        val stem = when {
            base.length > 5 && base.endsWith("e") -> base.dropLast(1)
            base.length > 5 && base.endsWith("y") -> base.dropLast(1)
            else -> base
        }
        val re = Regex("\\b(${Regex.escape(stem)}[a-z]*)\\b", RegexOption.IGNORE_CASE)
        val m = re.find(w.example) ?: return null
        return w.example.replaceRange(m.range, "_____")
    }

    fun hasFillType(wi: Int): Boolean = blankSentence(vocab[wi]) != null
}
