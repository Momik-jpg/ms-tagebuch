package app.ruhepol.reminder

import app.ruhepol.sync.SyncService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import app.ruhepol.RuhepolApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import app.ruhepol.data.ReminderSlot

class ReminderReceiver : BroadcastReceiver() {
    companion object { const val ACTION_LATER = "app.ruhepol.LATER" }

    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as RuhepolApp
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                val s = app.settings.current()
                when (intent.action) {
                    Reminders.ACTION_DIARY, Reminders.ACTION_SNOOZE -> {
                        val slot = intent.getStringExtra(Reminders.EXTRA_SLOT)?.let { runCatching { ReminderSlot.valueOf(it) }.getOrNull() }
                        // Wer in den letzten 3 Stunden schon etwas eingetragen hat, wird nicht gestört.
                        val recent = System.currentTimeMillis() - s.lastEntryAt < 3 * 3600_000L
                        val skip = s.reminderOnlyIfMissing && recent && intent.action == Reminders.ACTION_DIARY
                        if (s.reminderEnabled && !skip) {
                            if (slot == ReminderSlot.NIGHT) {
                                // Nachts nur, wenn das Handy gerade benutzt wird – sonst später nochmals schauen.
                                if (Reminders.deviceInUse(context)) Reminders.showDiary(context, night = true, cat = s.theme.isCat)
                                else Reminders.retryNight(context, System.currentTimeMillis() + 4 * 3600_000L)
                            } else Reminders.showDiary(context, cat = s.theme.isCat)
                        }
                        if (intent.action == Reminders.ACTION_DIARY) Reminders.scheduleAll(context, s)
                    }
                    Reminders.ACTION_NIGHT_RETRY -> {
                        val recent = System.currentTimeMillis() - s.lastEntryAt < 3 * 3600_000L
                        if (s.reminderEnabled && s.isOn(ReminderSlot.NIGHT) && !(s.reminderOnlyIfMissing && recent)) {
                            if (Reminders.deviceInUse(context)) Reminders.showDiary(context, night = true, cat = s.theme.isCat)
                            else Reminders.retryNight(context, intent.getLongExtra("until", 0L))
                        }
                    }
                    Reminders.ACTION_MED -> {
                        if (s.medReminderEnabled) Reminders.showMed(context, cat = s.theme.isCat)
                        Reminders.scheduleAll(context, s)
                    }
                    ACTION_LATER -> {
                        Reminders.dismissDiary(context)
                        Reminders.snooze(context, 60)
                    }
                }
            } finally { pending.finish() }
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as RuhepolApp
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                Reminders.scheduleAll(context, app.settings.current())
                SyncService.start(context) // nur wenn gekoppelt
            } finally { pending.finish() }
        }
    }
}
