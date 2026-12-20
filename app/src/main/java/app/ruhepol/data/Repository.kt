package app.ruhepol.data

import android.content.Context
import app.ruhepol.security.KeyManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import java.time.LocalDate

class Repository(private val context: Context, private val settings: SettingsStore) {
    private var db: RuhepolDb? = null

    private val _entries = MutableStateFlow<List<Entry>>(emptyList())
    val entries: StateFlow<List<Entry>> = _entries
    private val _meds = MutableStateFlow<List<Medication>>(emptyList())
    val meds: StateFlow<List<Medication>> = _meds
    private val _ready = MutableStateFlow(false)
    val ready: StateFlow<Boolean> = _ready

    suspend fun open() = withContext(Dispatchers.IO) {
        if (db == null) {
            val pass = KeyManager.getOrCreateDbPassphrase(context)
            db = RuhepolDb(context, pass)
            pass.fill(0)
        }
        reload()
        _ready.value = true
    }

    private fun reload() {
        val d = db ?: return
        _entries.value = d.allEntries()
        _meds.value = d.allMeds()
    }

    suspend fun save(e: Entry): Long = withContext(Dispatchers.IO) {
        val id = db!!.upsert(e)
        reload()
        markToday()
        id
    }

    suspend fun delete(id: Long) = withContext(Dispatchers.IO) { db!!.deleteEntry(id); reload() }

    suspend fun saveMed(m: Medication) = withContext(Dispatchers.IO) { db!!.upsertMed(m); reload() }
    suspend fun deleteMed(id: Long) = withContext(Dispatchers.IO) { db!!.deleteMed(id); reload() }

    suspend fun backupJson(): String = withContext(Dispatchers.IO) { Json.backup(_entries.value, _meds.value) }

    suspend fun restore(json: String) = withContext(Dispatchers.IO) {
        val (e, m) = Json.restore(json)
        db!!.replaceAll(e, m)
        reload()
    }

    private suspend fun markToday() {
        val hasToday = _entries.value.any { it.date == LocalDate.now() }
        if (hasToday) settings.update { it.copy(lastEntryDay = LocalDate.now().toString(), lastEntryAt = System.currentTimeMillis()) }
    }

    /** Löscht alle Daten unwiderruflich (Recht auf Löschung, Art. 17 DSGVO / Art. 32 DSG). */
    suspend fun wipeEverything() = withContext(Dispatchers.IO) {
        db?.close(); db = null
        context.deleteDatabase(RuhepolDb.NAME)
        KeyManager.destroy(context)
        settings.clear()
        context.cacheDir.deleteRecursively()
        _entries.value = emptyList(); _meds.value = emptyList(); _ready.value = false
    }
}
