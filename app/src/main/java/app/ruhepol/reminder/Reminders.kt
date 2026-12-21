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
import app.ruhepol.data.ReminderSlot
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

object Reminders {
    const val CH_DIARY = "diary_meow5"
    const val CH_MEDS = "meds_meow5"
    // Ohne Katzen-Modus: normale Kanäle mit dem Standardton des Handys
    const val CH_DIARY_PLAIN = "diary_plain"
    const val CH_MEDS_PLAIN = "meds_plain"
    const val ACTION_DIARY = "app.ruhepol.DIARY"
    const val ACTION_MED = "app.ruhepol.MED"
    const val ACTION_SNOOZE = "app.ruhepol.SNOOZE"
    const val ACTION_NIGHT_RETRY = "app.ruhepol.NIGHT_RETRY"
    const val EXTRA_OPEN_ENTRY = "open_entry"
    const val EXTRA_SLOT = "slot"
    private const val ID_DIARY = 1
    private const val ID_MED = 2
    private const val ID_SLOT_BASE = 20
    private const val ID_NIGHT_RETRY = 40

    fun createChannels(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        // Frühere Kanäle mit festem Ton entfernen. Neu: Kanal ohne eigenen Ton, die App spielt
        // abwechselnd eines von fünf echten Miaus (siehe CatSound).
        listOf("diary", "meds", "diary_meow", "meds_meow", "diary_cat", "meds_cat").forEach { nm.deleteNotificationChannel(it) }
        // IMPORTANCE_HIGH: Erinnerung erscheint als Pop-up oben auf dem Bildschirm
        nm.createNotificationChannel(NotificationChannel(CH_DIARY, ctx.getString(R.string.ch_diary), NotificationManager.IMPORTANCE_HIGH).apply {
            description = ctx.getString(R.string.ch_diary_desc)
            lockscreenVisibility = NotificationCompat.VISIBILITY_PRIVATE
            enableVibration(true)
            setSound(null, null)
        })
        nm.createNotificationChannel(NotificationChannel(CH_MEDS, ctx.getString(R.string.ch_meds), NotificationManager.IMPORTANCE_HIGH).apply {
            description = ctx.getString(R.string.ch_meds_desc)
            lockscreenVisibility = NotificationCompat.VISIBILITY_PRIVATE
            enableVibration(true)
            setSound(null, null)
        })
        nm.createNotificationChannel(NotificationChannel(CH_DIARY_PLAIN, ctx.getString(R.string.ch_diary), NotificationManager.IMPORTANCE_HIGH).apply {
            description = ctx.getString(R.string.ch_diary_desc)
            lockscreenVisibility = NotificationCompat.VISIBILITY_PRIVATE
            enableVibration(true)
        })
        nm.createNotificationChannel(NotificationChannel(CH_MEDS_PLAIN, ctx.getString(R.string.ch_meds), NotificationManager.IMPORTANCE_HIGH).apply {
            description = ctx.getString(R.string.ch_meds_desc)
            lockscreenVisibility = NotificationCompat.VISIBILITY_PRIVATE
            enableVibration(true)
        })
    }

    fun scheduleAll(ctx: Context, s: AppSettings) {
        cancel(ctx, ACTION_DIARY, ID_DIARY) // alte Einzel-Erinnerung (frühere Version)
        cancel(ctx, ACTION_MED, ID_MED)
        ReminderSlot.entries.forEach { sl ->
            val id = ID_SLOT_BASE + sl.ordinal
            cancel(ctx, ACTION_DIARY, id, sl)
            if (s.reminderEnabled && s.isOn(sl)) {
                val m = s.minutes(sl)
                schedule(ctx, ACTION_DIARY, id, nextAt(m / 60, m % 60), sl)
            }
        }
        if (s.medReminderEnabled) schedule(ctx, ACTION_MED, ID_MED, nextAt(s.medReminderHour, s.medReminderMinute))
    }

    /** Nacht: Handy nicht in Gebrauch? Dann in 20 Minuten nochmals schauen (höchstens bis [until]). */
    fun retryNight(ctx: Context, until: Long) {
        val at = LocalDateTime.now().plusMinutes(20)
        if (at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli() > until) return
        val am = ctx.getSystemService(AlarmManager::class.java)
        val i = Intent(ctx, ReminderReceiver::class.java).setAction(ACTION_NIGHT_RETRY).putExtra("until", until)
        val p = PendingIntent.getBroadcast(ctx, ID_NIGHT_RETRY, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(), p)
    }

    /** Wird das Gerät gerade aktiv benutzt (Bildschirm an und entsperrt)? */
    fun deviceInUse(ctx: Context): Boolean {
        val pm = ctx.getSystemService(android.os.PowerManager::class.java)
        val km = ctx.getSystemService(android.app.KeyguardManager::class.java)
        return pm.isInteractive && !km.isKeyguardLocked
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

    private fun pi(ctx: Context, action: String, id: Int, slot: ReminderSlot? = null): PendingIntent =
        PendingIntent.getBroadcast(ctx, id, Intent(ctx, ReminderReceiver::class.java).setAction(action).apply { slot?.let { putExtra(EXTRA_SLOT, it.name) } },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    private fun schedule(ctx: Context, action: String, id: Int, at: LocalDateTime, slot: ReminderSlot? = null) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        val millis = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        // Kein exakter Alarm nötig: Ein Zeitfenster von wenigen Minuten ist für ein Tagebuch ideal
        // und schont den Akku. Funktioniert auch im Doze-Modus.
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pi(ctx, action, id, slot))
    }

    private fun cancel(ctx: Context, action: String, id: Int, slot: ReminderSlot? = null) {
        ctx.getSystemService(AlarmManager::class.java).cancel(pi(ctx, action, id, slot))
    }

    fun canNotify(ctx: Context) = Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun showDiary(ctx: Context, night: Boolean = false, cat: Boolean = false) {
        if (!canNotify(ctx)) return
        val open = PendingIntent.getActivity(ctx, 10,
            Intent(ctx, MainActivity::class.java).putExtra(EXTRA_OPEN_ENTRY, true).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val later = PendingIntent.getBroadcast(ctx, 11,
            Intent(ctx, ReminderReceiver::class.java).setAction(ReminderReceiver.ACTION_LATER),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        // Bewusst neutraler Text: keine Gesundheitsinformationen in der Benachrichtigung
        val n = NotificationCompat.Builder(ctx, if (cat) CH_DIARY else CH_DIARY_PLAIN)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(ctx.getString(R.string.notif_title))
            .setContentText(ctx.getString(if (night) R.string.notif_night_text else R.string.notif_text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setAutoCancel(true)
            .setContentIntent(open)
            .addAction(0, ctx.getString(R.string.notif_now), open)
            .addAction(0, ctx.getString(R.string.notif_later), later)
            .build()
        try { NotificationManagerCompat.from(ctx).notify(ID_DIARY, n); if (cat) CatSound.play(ctx, CH_DIARY, 1) } catch (_: SecurityException) {}
    }

    fun showMed(ctx: Context, cat: Boolean = false) {
        if (!canNotify(ctx)) return
        val open = PendingIntent.getActivity(ctx, 12,
            Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val n = NotificationCompat.Builder(ctx, if (cat) CH_MEDS else CH_MEDS_PLAIN)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(ctx.getString(R.string.notif_med_title))
            .setContentText(ctx.getString(R.string.notif_med_text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setAutoCancel(true)
            .setContentIntent(open)
            .build()
        try { NotificationManagerCompat.from(ctx).notify(ID_MED, n); CatSound.playMed(ctx, cat, if (cat) CH_MEDS else CH_MEDS_PLAIN) } catch (_: SecurityException) {}
    }

    fun dismissDiary(ctx: Context) = NotificationManagerCompat.from(ctx).cancel(ID_DIARY)
}
