package app.ruhepol.reminder

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import app.ruhepol.MainActivity
import app.ruhepol.R
import app.ruhepol.data.AppSettings
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

object Reminders {
    const val CH_DIARY = "diary"
    const val CH_MEDS = "meds"
    const val ACTION_DIARY = "app.ruhepol.DIARY"
    const val ACTION_MED = "app.ruhepol.MED"
    const val ACTION_SNOOZE = "app.ruhepol.SNOOZE"
    const val EXTRA_OPEN_ENTRY = "open_entry"
    private const val ID_DIARY = 1
    private const val ID_MED = 2

    fun createChannels(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        // IMPORTANCE_HIGH: Erinnerung erscheint als Pop-up oben auf dem Bildschirm
        nm.createNotificationChannel(NotificationChannel(CH_DIARY, ctx.getString(R.string.ch_diary), NotificationManager.IMPORTANCE_HIGH).apply {
            description = ctx.getString(R.string.ch_diary_desc)
            lockscreenVisibility = NotificationCompat.VISIBILITY_PRIVATE
            enableVibration(true)
        })
        nm.createNotificationChannel(NotificationChannel(CH_MEDS, ctx.getString(R.string.ch_meds), NotificationManager.IMPORTANCE_HIGH).apply {
            description = ctx.getString(R.string.ch_meds_desc)
            lockscreenVisibility = NotificationCompat.VISIBILITY_PRIVATE
        })
    }

    fun scheduleAll(ctx: Context, s: AppSettings) {
        cancel(ctx, ACTION_DIARY, ID_DIARY)
        cancel(ctx, ACTION_MED, ID_MED)
        if (s.reminderEnabled) schedule(ctx, ACTION_DIARY, ID_DIARY, nextAt(s.reminderHour, s.reminderMinute))
        if (s.medReminderEnabled) schedule(ctx, ACTION_MED, ID_MED, nextAt(s.medReminderHour, s.medReminderMinute))
    }

    fun snooze(ctx: Context, minutes: Long = 60) {
        schedule(ctx, ACTION_SNOOZE, 3, LocalDateTime.now().plusMinutes(minutes))
    }

    private fun nextAt(h: Int, m: Int): LocalDateTime {
        val now = LocalDateTime.now()
        var t = now.with(LocalTime.of(h, m))
        if (!t.isAfter(now.plusSeconds(30))) t = t.plusDays(1)
        return t
    }

    private fun pi(ctx: Context, action: String, id: Int): PendingIntent =
        PendingIntent.getBroadcast(ctx, id, Intent(ctx, ReminderReceiver::class.java).setAction(action),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    private fun schedule(ctx: Context, action: String, id: Int, at: LocalDateTime) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        val millis = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        // Kein exakter Alarm nötig: Ein Zeitfenster von wenigen Minuten ist für ein Tagebuch ideal
        // und schont den Akku. Funktioniert auch im Doze-Modus.
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pi(ctx, action, id))
    }

    private fun cancel(ctx: Context, action: String, id: Int) {
        ctx.getSystemService(AlarmManager::class.java).cancel(pi(ctx, action, id))
    }

    fun canNotify(ctx: Context) = Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun showDiary(ctx: Context) {
        if (!canNotify(ctx)) return
        val open = PendingIntent.getActivity(ctx, 10,
            Intent(ctx, MainActivity::class.java).putExtra(EXTRA_OPEN_ENTRY, true).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val later = PendingIntent.getBroadcast(ctx, 11,
            Intent(ctx, ReminderReceiver::class.java).setAction(ReminderReceiver.ACTION_LATER),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        // Bewusst neutraler Text: keine Gesundheitsinformationen in der Benachrichtigung
        val n = NotificationCompat.Builder(ctx, CH_DIARY)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(ctx.getString(R.string.notif_title))
            .setContentText(ctx.getString(R.string.notif_text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setAutoCancel(true)
            .setContentIntent(open)
            .addAction(0, ctx.getString(R.string.notif_now), open)
            .addAction(0, ctx.getString(R.string.notif_later), later)
            .build()
        try { NotificationManagerCompat.from(ctx).notify(ID_DIARY, n) } catch (_: SecurityException) {}
    }

    fun showMed(ctx: Context) {
        if (!canNotify(ctx)) return
        val open = PendingIntent.getActivity(ctx, 12,
            Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val n = NotificationCompat.Builder(ctx, CH_MEDS)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(ctx.getString(R.string.notif_med_title))
            .setContentText(ctx.getString(R.string.notif_med_text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setAutoCancel(true)
            .setContentIntent(open)
            .build()
        try { NotificationManagerCompat.from(ctx).notify(ID_MED, n) } catch (_: SecurityException) {}
    }

    fun dismissDiary(ctx: Context) = NotificationManagerCompat.from(ctx).cancel(ID_DIARY)
}
