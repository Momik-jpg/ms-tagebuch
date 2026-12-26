package app.ruhepol

import android.app.Application
import app.ruhepol.data.Repository
import app.ruhepol.data.SettingsStore
import app.ruhepol.reminder.Reminders

class RuhepolApp : Application() {
    lateinit var settings: SettingsStore
        private set
    lateinit var repository: Repository
        private set

    override fun onCreate() {
        super.onCreate()
        settings = SettingsStore(this)
        repository = Repository(this, settings)
        Reminders.createChannels(this)
    }
}
