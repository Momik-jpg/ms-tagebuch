package app.ruhepol.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class AppSettings(
    val onboarded: Boolean = false,
    val consentVersion: Int = 0,
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val calmMode: Boolean = false,
    val largeText: Boolean = false,
    val appLock: Boolean = false,
    val reminderEnabled: Boolean = true,
    val reminderHour: Int = 20,
    val reminderMinute: Int = 0,
    val reminderOnlyIfMissing: Boolean = true,
    val medReminderEnabled: Boolean = false,
    val medReminderHour: Int = 8,
    val medReminderMinute: Int = 0,
    val showHeadache: Boolean = true,
    val lastEntryDay: String = "",
)

// Nur Einstellungen – keine Gesundheitsdaten. Diese liegen ausschliesslich in der verschlüsselten DB.
private val Context.dataStore by preferencesDataStore(name = "settings")

class SettingsStore(private val context: Context) {
    private object K {
        val onboarded = booleanPreferencesKey("onboarded")
        val consent = intPreferencesKey("consent_version")
        val theme = stringPreferencesKey("theme")
        val calm = booleanPreferencesKey("calm")
        val large = booleanPreferencesKey("large_text")
        val lock = booleanPreferencesKey("app_lock")
        val rem = booleanPreferencesKey("rem")
        val remH = intPreferencesKey("rem_h")
        val remM = intPreferencesKey("rem_m")
        val remMissing = booleanPreferencesKey("rem_missing")
        val med = booleanPreferencesKey("med_rem")
        val medH = intPreferencesKey("med_h")
        val medM = intPreferencesKey("med_m")
        val headache = booleanPreferencesKey("show_headache")
        val lastDay = stringPreferencesKey("last_day")
    }

    val flow: Flow<AppSettings> = context.dataStore.data.map { it.toSettings() }

    suspend fun current(): AppSettings = flow.first()

    private fun Preferences.toSettings() = AppSettings(
        onboarded = this[K.onboarded] ?: false,
        consentVersion = this[K.consent] ?: 0,
        theme = runCatching { ThemeMode.valueOf(this[K.theme] ?: "SYSTEM") }.getOrDefault(ThemeMode.SYSTEM),
        calmMode = this[K.calm] ?: false,
        largeText = this[K.large] ?: false,
        appLock = this[K.lock] ?: false,
        reminderEnabled = this[K.rem] ?: true,
        reminderHour = this[K.remH] ?: 20,
        reminderMinute = this[K.remM] ?: 0,
        reminderOnlyIfMissing = this[K.remMissing] ?: true,
        medReminderEnabled = this[K.med] ?: false,
        medReminderHour = this[K.medH] ?: 8,
        medReminderMinute = this[K.medM] ?: 0,
        showHeadache = this[K.headache] ?: true,
        lastEntryDay = this[K.lastDay] ?: "",
    )

    suspend fun update(transform: (AppSettings) -> AppSettings) {
        context.dataStore.edit { p ->
            val s = transform(p.toSettings())
            p[K.onboarded] = s.onboarded
            p[K.consent] = s.consentVersion
            p[K.theme] = s.theme.name
            p[K.calm] = s.calmMode
            p[K.large] = s.largeText
            p[K.lock] = s.appLock
            p[K.rem] = s.reminderEnabled
            p[K.remH] = s.reminderHour
            p[K.remM] = s.reminderMinute
            p[K.remMissing] = s.reminderOnlyIfMissing
            p[K.med] = s.medReminderEnabled
            p[K.medH] = s.medReminderHour
            p[K.medM] = s.medReminderMinute
            p[K.headache] = s.showHeadache
            p[K.lastDay] = s.lastEntryDay
        }
    }

    suspend fun clear() { context.dataStore.edit { it.clear() } }
}
