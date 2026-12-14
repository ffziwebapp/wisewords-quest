package com.wisewords.quest.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.security.MessageDigest
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class DbHelper(ctx: Context) : SQLiteOpenHelper(ctx, "wisewords.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE sessions(
                day INTEGER PRIMARY KEY, started INTEGER NOT NULL DEFAULT 0,
                finished INTEGER NOT NULL DEFAULT 0, duration INTEGER NOT NULL DEFAULT 0,
                vocab_keys TEXT NOT NULL DEFAULT '', quiz_keys TEXT NOT NULL DEFAULT '',
                vocab_done INTEGER NOT NULL DEFAULT 0, quiz_done INTEGER NOT NULL DEFAULT 0)"""
        )
        db.execSQL(
            """CREATE TABLE answers(
                id INTEGER PRIMARY KEY AUTOINCREMENT, day INTEGER, qkey TEXT,
                rule INTEGER, word INTEGER, first_try INTEGER, ts INTEGER)"""
        )
        db.execSQL(
            """CREATE TABLE vocab_prog(
                word INTEGER PRIMARY KEY, first_day INTEGER, correct INTEGER NOT NULL DEFAULT 0,
                wrong INTEGER NOT NULL DEFAULT 0, last_day INTEGER)"""
        )
        db.execSQL(
            """CREATE TABLE ledger(
                id INTEGER PRIMARY KEY AUTOINCREMENT, ts INTEGER, month TEXT,
                amount INTEGER, reason TEXT)"""
        )
        db.execSQL(
            """CREATE TABLE activities(
                id INTEGER PRIMARY KEY AUTOINCREMENT, day INTEGER, type TEXT,
                start_time TEXT, end_time TEXT, note TEXT,
                status INTEGER NOT NULL DEFAULT 0, points INTEGER NOT NULL DEFAULT 0)"""
        )
        db.execSQL(
            """CREATE TABLE redemptions(
                month TEXT PRIMARY KEY, points INTEGER, rupiah INTEGER, ts INTEGER)"""
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {}
}

data class Session(
    val day: Long,
    val started: Long,
    val finished: Long,
    val duration: Long,
    val vocabKeys: List<Int>,
    val quizKeys: List<String>,
    val vocabDone: Boolean,
    val quizDone: Boolean,
)

data class LedgerEntry(val ts: Long, val month: String, val amount: Int, val reason: String)

data class Activity(
    val id: Long,
    val day: Long,
    val type: String,
    val start: String,
    val end: String,
    val note: String,
    /** 0 = menunggu verifikasi, 1 = disetujui, 2 = ditolak */
    val status: Int,
    val points: Int,
)

data class Redemption(val month: String, val points: Int, val rupiah: Int, val ts: Long)

data class VocabProg(val word: Int, val firstDay: Long, val correct: Int, val wrong: Int, val lastDay: Long)

data class AnswerRow(val day: Long, val key: String, val rule: Int, val word: Int, val firstTry: Boolean)

object Points {
    const val RUPIAH_PER_POINT = 100
    const val MONTHLY_CAP = 1000 // = Rp100.000
    const val Q_FIRST_TRY = 3
    const val Q_RETRY = 1
    const val VOCAB_PASS = 2
    const val DAILY_BONUS = 5
    const val STREAK7_BONUS = 20
    const val ACTIVITY = 2
    const val ACTIVITY_MAX_PER_DAY = 5
    const val THEORY_PASS = 2 // sekali per aturan, setelah lulus cek pemahaman
}

class Repo(ctx: Context) {
    private val db = DbHelper(ctx.applicationContext).writableDatabase
    private val prefs = ctx.applicationContext.getSharedPreferences("wwq", Context.MODE_PRIVATE)

    // ---------- Profil ----------
    var studentName: String
        get() = prefs.getString("name", "") ?: ""
        set(v) { prefs.edit().putString("name", v).apply() }

    var startDay: Long
        get() = prefs.getLong("start_day", -1L)
        set(v) { prefs.edit().putLong("start_day", v).apply() }

    val onboarded: Boolean get() = startDay >= 0 && prefs.contains("pin")

    fun setPin(pin: String) { prefs.edit().putString("pin", hash(pin)).apply() }
    fun checkPin(pin: String): Boolean = prefs.getString("pin", null) == hash(pin)

    var notifAsked: Boolean
        get() = prefs.getBoolean("notif_asked", false)
        set(v) { prefs.edit().putBoolean("notif_asked", v).apply() }

    private fun hash(s: String): String =
        MessageDigest.getInstance("SHA-256").digest(("wwq-salt-" + s).toByteArray())
            .joinToString("") { "%02x".format(it) }

    // ---------- Sesi harian ----------
    fun session(day: Long): Session? {
        db.rawQuery("SELECT * FROM sessions WHERE day=?", arrayOf(day.toString())).use { c ->
            if (!c.moveToFirst()) return null
            return Session(
                c.getLong(c.getColumnIndexOrThrow("day")),
                c.getLong(c.getColumnIndexOrThrow("started")),
                c.getLong(c.getColumnIndexOrThrow("finished")),
                c.getLong(c.getColumnIndexOrThrow("duration")),
                c.getString(c.getColumnIndexOrThrow("vocab_keys")).split(",")
                    .filter { it.isNotBlank() }.map { it.toInt() },
                c.getString(c.getColumnIndexOrThrow("quiz_keys")).split(",")
                    .filter { it.isNotBlank() },
                c.getInt(c.getColumnIndexOrThrow("vocab_done")) == 1,
                c.getInt(c.getColumnIndexOrThrow("quiz_done")) == 1,
            )
        }
    }

    fun createSession(day: Long, vocabKeys: List<Int>, quizKeys: List<String>) {
        val cv = ContentValues().apply {
            put("day", day)
            put("vocab_keys", vocabKeys.joinToString(","))
            put("quiz_keys", quizKeys.joinToString(","))
        }
        db.insertWithOnConflict("sessions", null, cv, SQLiteDatabase.CONFLICT_IGNORE)
    }

    fun startTimer(day: Long) {
        db.execSQL(
            "UPDATE sessions SET started=? WHERE day=? AND started=0",
            arrayOf<Any>(System.currentTimeMillis(), day)
        )
    }

    /** Menandai bagian selesai; mengembalikan true jika misi harian baru saja tuntas. */
    fun markDone(day: Long, vocab: Boolean): Boolean {
        db.execSQL(
            "UPDATE sessions SET ${if (vocab) "vocab_done" else "quiz_done"}=1 WHERE day=?",
            arrayOf<Any>(day)
        )
        val s = session(day) ?: return false
        if (s.vocabDone && s.quizDone && s.finished == 0L) {
            val now = System.currentTimeMillis()
            val dur = if (s.started > 0) (now - s.started) / 1000 else 0
            db.execSQL(
                "UPDATE sessions SET finished=?, duration=? WHERE day=?",
                arrayOf<Any>(now, dur, day)
            )
            return true
        }
        return false
    }

    fun allSessions(): List<Session> {
        val days = mutableListOf<Long>()
        db.rawQuery("SELECT day FROM sessions ORDER BY day", null).use { c ->
            while (c.moveToNext()) days.add(c.getLong(0))
        }
        return days.mapNotNull { session(it) }
    }

    fun completedDays(): Set<Long> {
        val out = mutableSetOf<Long>()
        db.rawQuery("SELECT day FROM sessions WHERE finished>0", null).use { c ->
            while (c.moveToNext()) out.add(c.getLong(0))
        }
        return out
    }

    fun streak(today: Long): Int {
        val done = completedDays()
        var d = if (done.contains(today)) today else today - 1
        var n = 0
        while (done.contains(d)) { n++; d-- }
        return n
    }

    // ---------- Penanda poin soal (mencegah poin ganda bila misi dibuka ulang) ----------
    fun paidKeys(day: Long): Set<String> = prefs.getStringSet("paid_$day", emptySet()) ?: emptySet()
    fun addPaid(day: Long, key: String) {
        val cur = paidKeys(day).toMutableSet(); cur.add(key)
        prefs.edit().putStringSet("paid_$day", cur).apply()
    }

    // ---------- Teori grammar ----------
    fun theoryRead(): Set<Int> =
        (prefs.getStringSet("theory_read", emptySet()) ?: emptySet()).map { it.toInt() }.toSet()

    fun theoryPassed(): Set<Int> =
        (prefs.getStringSet("theory_passed", emptySet()) ?: emptySet()).map { it.toInt() }.toSet()

    fun markTheoryRead(id: Int) {
        val cur = theoryRead().map { it.toString() }.toMutableSet(); cur.add(id.toString())
        prefs.edit().putStringSet("theory_read", cur).apply()
    }

    /** Lulus cek pemahaman: +2 poin hanya untuk kelulusan pertama tiap aturan. Mengembalikan poin yang masuk. */
    fun passTheory(id: Int, title: String): Int {
        if (id in theoryPassed()) return 0
        val cur = theoryPassed().map { it.toString() }.toMutableSet(); cur.add(id.toString())
        prefs.edit().putStringSet("theory_passed", cur).apply()
        return addPoints(Points.THEORY_PASS, "Lulus teori #$id $title")
    }

    // ---------- Jawaban ----------
    fun recordAnswer(day: Long, q: Question, firstTry: Boolean) {
        val cv = ContentValues().apply {
            put("day", day); put("qkey", q.key); put("rule", q.ruleId); put("word", q.wordIndex)
            put("first_try", if (firstTry) 1 else 0); put("ts", System.currentTimeMillis())
        }
        db.insert("answers", null, cv)
    }

    fun answers(): List<AnswerRow> {
        val out = mutableListOf<AnswerRow>()
        db.rawQuery("SELECT day,qkey,rule,word,first_try FROM answers ORDER BY id", null).use { c ->
            while (c.moveToNext()) out.add(
                AnswerRow(c.getLong(0), c.getString(1), c.getInt(2), c.getInt(3), c.getInt(4) == 1)
            )
        }
        return out
    }

    // ---------- Progres kosakata ----------
    fun vocabProgress(): Map<Int, VocabProg> {
        val out = mutableMapOf<Int, VocabProg>()
        db.rawQuery("SELECT word,first_day,correct,wrong,last_day FROM vocab_prog", null).use { c ->
            while (c.moveToNext()) out[c.getInt(0)] =
                VocabProg(c.getInt(0), c.getLong(1), c.getInt(2), c.getInt(3), c.getLong(4))
        }
        return out
    }

    fun vocabResult(word: Int, day: Long, correct: Boolean) {
        db.execSQL(
            "INSERT OR IGNORE INTO vocab_prog(word,first_day,correct,wrong,last_day) VALUES(?,?,0,0,?)",
            arrayOf<Any>(word, day, day)
        )
        db.execSQL(
            "UPDATE vocab_prog SET ${if (correct) "correct=correct+1" else "wrong=wrong+1"}, last_day=? WHERE word=?",
            arrayOf<Any>(day, word)
        )
    }

    // ---------- Poin ----------
    fun monthOf(ts: Long): String {
        val d = Instant.ofEpochMilli(ts).atZone(ZoneId.systemDefault()).toLocalDate()
        return "%04d-%02d".format(d.year, d.monthValue)
    }

    fun earnedInMonth(month: String): Int {
        db.rawQuery("SELECT COALESCE(SUM(amount),0) FROM ledger WHERE month=?", arrayOf(month)).use { c ->
            c.moveToFirst(); return c.getInt(0)
        }
    }

    /** Menambah poin dengan batas 1.000 poin (Rp100.000) per bulan. Mengembalikan poin yang benar-benar masuk. */
    fun addPoints(amount: Int, reason: String): Int {
        if (amount <= 0) return 0
        val now = System.currentTimeMillis()
        val month = monthOf(now)
        val room = (Points.MONTHLY_CAP - earnedInMonth(month)).coerceAtLeast(0)
        val granted = minOf(room, amount)
        val cv = ContentValues().apply {
            put("ts", now); put("month", month); put("amount", granted)
            put("reason", if (granted < amount) "$reason (batas bulanan)" else reason)
        }
        db.insert("ledger", null, cv)
        return granted
    }

    fun ledger(limit: Int = 200): List<LedgerEntry> {
        val out = mutableListOf<LedgerEntry>()
        db.rawQuery("SELECT ts,month,amount,reason FROM ledger ORDER BY id DESC LIMIT $limit", null).use { c ->
            while (c.moveToNext()) out.add(LedgerEntry(c.getLong(0), c.getString(1), c.getInt(2), c.getString(3)))
        }
        return out
    }

    fun totalPointsAllTime(): Int {
        db.rawQuery("SELECT COALESCE(SUM(amount),0) FROM ledger", null).use { c ->
            c.moveToFirst(); return c.getInt(0)
        }
    }

    fun monthsWithPoints(): List<String> {
        val out = mutableListOf<String>()
        db.rawQuery("SELECT DISTINCT month FROM ledger ORDER BY month DESC", null).use { c ->
            while (c.moveToNext()) out.add(c.getString(0))
        }
        return out
    }

    fun redemptions(): Map<String, Redemption> {
        val out = mutableMapOf<String, Redemption>()
        db.rawQuery("SELECT month,points,rupiah,ts FROM redemptions", null).use { c ->
            while (c.moveToNext()) out[c.getString(0)] = Redemption(c.getString(0), c.getInt(1), c.getInt(2), c.getLong(3))
        }
        return out
    }

    fun redeem(month: String) {
        val pts = earnedInMonth(month).coerceAtMost(Points.MONTHLY_CAP)
        val cv = ContentValues().apply {
            put("month", month); put("points", pts)
            put("rupiah", pts * Points.RUPIAH_PER_POINT); put("ts", System.currentTimeMillis())
        }
        db.insertWithOnConflict("redemptions", null, cv, SQLiteDatabase.CONFLICT_IGNORE)
    }

    // ---------- Kegiatan harian ----------
    fun addActivity(day: Long, type: String, start: String, end: String, note: String) {
        val cv = ContentValues().apply {
            put("day", day); put("type", type); put("start_time", start); put("end_time", end); put("note", note)
        }
        db.insert("activities", null, cv)
    }

    fun activities(): List<Activity> {
        val out = mutableListOf<Activity>()
        db.rawQuery(
            "SELECT id,day,type,start_time,end_time,note,status,points FROM activities ORDER BY day DESC, id DESC",
            null
        ).use { c ->
            while (c.moveToNext()) out.add(
                Activity(
                    c.getLong(0), c.getLong(1), c.getString(2), c.getString(3),
                    c.getString(4), c.getString(5), c.getInt(6), c.getInt(7)
                )
            )
        }
        return out
    }

    /** Orang tua menyetujui kegiatan: +2 poin, maksimal 5 kegiatan berpoin per hari. */
    fun verifyActivity(a: Activity, approve: Boolean): Int {
        if (!approve) {
            db.execSQL("UPDATE activities SET status=2 WHERE id=?", arrayOf<Any>(a.id))
            return 0
        }
        var paidToday = 0
        db.rawQuery(
            "SELECT COUNT(*) FROM activities WHERE day=? AND status=1 AND points>0",
            arrayOf(a.day.toString())
        ).use { c -> c.moveToFirst(); paidToday = c.getInt(0) }
        val pts = if (paidToday < Points.ACTIVITY_MAX_PER_DAY)
            addPoints(Points.ACTIVITY, "Kegiatan: ${a.type}") else 0
        db.execSQL("UPDATE activities SET status=1, points=? WHERE id=?", arrayOf<Any>(pts, a.id))
        return pts
    }

    fun deleteActivity(id: Long) {
        db.execSQL("DELETE FROM activities WHERE id=? AND status=0", arrayOf<Any>(id))
    }

    companion object {
        fun today(): Long = LocalDate.now().toEpochDay()
    }
}
