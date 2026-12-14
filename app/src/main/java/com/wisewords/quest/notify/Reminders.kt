package com.wisewords.quest.notify

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.wisewords.quest.MainActivity
import com.wisewords.quest.R
import com.wisewords.quest.data.Repo
import java.time.LocalDateTime
import java.time.ZoneId

/** Pengingat harian pukul 14.00 dan 19.00 (tanpa izin alarm tepat; jendela 10 menit). */
object Reminders {
    const val CHANNEL = "daily_reminder"
    val HOURS = listOf(14, 19)

    fun createChannel(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        val ch = NotificationChannel(CHANNEL, "Pengingat Belajar", NotificationManager.IMPORTANCE_HIGH)
        ch.description = "Pengingat misi harian pukul 14.00 dan 19.00"
        nm.createNotificationChannel(ch)
    }

    fun scheduleAll(ctx: Context) {
        HOURS.forEach { schedule(ctx, it) }
    }

    fun schedule(ctx: Context, hour: Int) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        val now = LocalDateTime.now()
        var next = now.withHour(hour).withMinute(0).withSecond(0).withNano(0)
        if (!next.isAfter(now)) next = next.plusDays(1)
        val millis = next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val pi = PendingIntent.getBroadcast(
            ctx, hour,
            Intent(ctx, ReminderReceiver::class.java).putExtra("hour", hour),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        am.setWindow(AlarmManager.RTC_WAKEUP, millis, 10 * 60 * 1000L, pi)
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val hour = intent.getIntExtra("hour", 14)
        Reminders.schedule(context, hour) // jadwalkan untuk besok
        val repo = Repo(context)
        if (!repo.onboarded) return
        val s = repo.session(Repo.today())
        val done = s != null && s.finished > 0
        val name = repo.studentName.ifBlank { "Sobat" }
        val (title, text) = when {
            done && hour == 19 -> "Misi hari ini selesai! 🎉" to "Hebat, $name! Jangan lupa laporkan kegiatan rumahmu hari ini ya."
            done -> return
            hour == 14 -> "Waktunya WiseWords Quest! 🦉" to "Hai $name, 5 kata baru dan 5 soal menunggumu. Cuma ±15 menit!"
            else -> "Misi belum selesai ⏰" to "$name, selesaikan misi harian sebelum tidur supaya streak-mu tidak putus!"
        }
        if (Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        Reminders.createChannel(context)
        val open = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val n = android.app.Notification.Builder(context, Reminders.CHANNEL)
            .setSmallIcon(R.drawable.ic_notif)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(android.app.Notification.BigTextStyle().bigText(text))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        context.getSystemService(NotificationManager::class.java).notify(hour, n)
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Reminders.scheduleAll(context)
    }
}
