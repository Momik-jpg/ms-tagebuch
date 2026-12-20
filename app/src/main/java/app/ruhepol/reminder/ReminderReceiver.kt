package app.ruhepol.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import app.ruhepol.RuhepolApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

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
                        val doneToday = s.lastEntryDay == LocalDate.now().toString()
                        if (s.reminderEnabled && !(s.reminderOnlyIfMissing && doneToday)) Reminders.showDiary(context)
                        if (intent.action == Reminders.ACTION_DIARY) Reminders.scheduleAll(context, s)
                    }
                    Reminders.ACTION_MED -> {
                        if (s.medReminderEnabled) Reminders.showMed(context)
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
            try { Reminders.scheduleAll(context, app.settings.current()) } finally { pending.finish() }
        }
    }
}
