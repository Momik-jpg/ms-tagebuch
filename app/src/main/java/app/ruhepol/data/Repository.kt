package app.ruhepol.data

import android.content.Context
import app.ruhepol.security.KeyManager
import app.ruhepol.sync.Snapshot
import java.util.UUID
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
        assignMissingUids()
        reload()
        _ready.value = true
    }

    private fun reload() {
        val d = db ?: return
        _entries.value = d.allEntries()
        _meds.value = d.allMeds()
    }

    /** Ältere Einträge erhalten einmalig eine Kennung für den Abgleich (Inhalt bleibt unverändert). */
    private fun assignMissingUids() {
        val d = db ?: return
        d.allEntries().filter { it.uid.isEmpty() }.forEach { d.upsert(it.copy(uid = newUid())) }
        d.allMeds().filter { it.uid.isEmpty() }.forEach { d.upsertMed(it.copy(uid = newUid())) }
    }

    private fun newUid() = UUID.randomUUID().toString()

    suspend fun save(e: Entry): Long = withContext(Dispatchers.IO) {
        val id = db!!.upsert(e.copy(uid = e.uid.ifEmpty { newUid() }, updated = System.currentTimeMillis()))
        reload()
        markToday()
        onLocalChange?.invoke()
        id
    }

    suspend fun delete(id: Long) = withContext(Dispatchers.IO) {
        _entries.value.find { it.id == id }?.let { db!!.addTombstone(it.uid, System.currentTimeMillis()) }
        db!!.deleteEntry(id); reload(); onLocalChange?.invoke()
    }

    suspend fun saveMed(m: Medication) = withContext(Dispatchers.IO) {
        db!!.upsertMed(m.copy(uid = m.uid.ifEmpty { newUid() }, updated = System.currentTimeMillis())); reload(); onLocalChange?.invoke()
    }
    suspend fun deleteMed(id: Long) = withContext(Dispatchers.IO) {
        _meds.value.find { it.id == id }?.let { db!!.addTombstone(it.uid, System.currentTimeMillis()) }
        db!!.deleteMed(id); reload(); onLocalChange?.invoke()
    }

    /** Wird nach jeder Änderung aufgerufen (z. B. um den Abgleich anzustossen). */
    var onLocalChange: (() -> Unit)? = null

    suspend fun pair(): Pair<String, ByteArray>? = withContext(Dispatchers.IO) { db?.pair() }
    suspend fun setPair(id: String, key: ByteArray) = withContext(Dispatchers.IO) { db!!.setPair(id, key) }
    suspend fun clearPair() = withContext(Dispatchers.IO) { db!!.clearPair() }

    suspend fun snapshot(): Snapshot = withContext(Dispatchers.IO) { Snapshot(_entries.value, _meds.value, db!!.tombstones()) }

    suspend fun applySynced(s: Snapshot) = withContext(Dispatchers.IO) {
        db!!.replaceAllSynced(s.entries, s.meds, s.tombs)
        reload()
    }

    suspend fun backupJson(): String = withContext(Dispatchers.IO) { Json.backup(_entries.value, _meds.value) }

    suspend fun restore(json: String) = withContext(Dispatchers.IO) {
        val (e, m) = Json.restore(json)
        db!!.replaceAll(e, m)
        assignMissingUids()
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
