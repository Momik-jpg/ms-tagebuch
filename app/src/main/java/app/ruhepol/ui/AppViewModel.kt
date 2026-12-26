package app.ruhepol.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.ruhepol.RuhepolApp
import app.ruhepol.data.AppSettings
import app.ruhepol.data.Entry
import app.ruhepol.data.Medication
import app.ruhepol.export.ExportFormat
import app.ruhepol.export.Exporter
import app.ruhepol.reminder.Reminders
import app.ruhepol.security.BackupCrypto
import app.ruhepol.sync.SyncCrypto
import app.ruhepol.sync.SyncService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val ruhepol = app as RuhepolApp
    private val repo = ruhepol.repository
    private val store = ruhepol.settings

    val settings: StateFlow<AppSettings?> = store.flow.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val entries: StateFlow<List<Entry>> = repo.entries
    val meds: StateFlow<List<Medication>> = repo.meds
    val ready: StateFlow<Boolean> = repo.ready

    fun open() = viewModelScope.launch { repo.open() }

    fun updateSettings(transform: (AppSettings) -> AppSettings) = viewModelScope.launch {
        store.update(transform)
        Reminders.scheduleAll(getApplication(), store.current())
    }

    fun save(e: Entry, done: () -> Unit = {}) = viewModelScope.launch {
        repo.save(e)
        Reminders.dismissDiary(getApplication())
        done()
    }

    fun delete(id: Long) = viewModelScope.launch { repo.delete(id) }

    /** Angefangene Einträge bleiben erhalten, wenn man kurz zu den Medikamenten wechselt (nur im Speicher). */
    val drafts = mutableMapOf<Long, Entry>()

    /** Gelöschter Eintrag, der sich kurz rückgängig machen lässt (statt Nachfrage-Dialog). */
    private var lastDeleted: Entry? = null
    val deletedEvents = kotlinx.coroutines.flow.MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    fun delete(e: Entry) = viewModelScope.launch {
        repo.delete(e.id)
        lastDeleted = e
        deletedEvents.tryEmit(Unit)
    }
    fun undoDelete() = viewModelScope.launch {
        lastDeleted?.let { repo.save(it.copy(id = 0)) }
        lastDeleted = null
    }
    fun saveMed(m: Medication) = viewModelScope.launch { repo.saveMed(m) }
    fun deleteMed(id: Long) = viewModelScope.launch { repo.deleteMed(id) }

    fun export(format: ExportFormat, from: LocalDate, to: LocalDate, uri: Uri, migraineOnly: Boolean = false, result: (Boolean) -> Unit) = viewModelScope.launch {
        val ok = withContext(Dispatchers.IO) {
            runCatching {
                getApplication<Application>().contentResolver.openOutputStream(uri, "wt")!!.use { out ->
                    Exporter(getApplication()).write(format, entries.value, from, to, out, migraineOnly, meds.value)
                }
            }.isSuccess
        }
        result(ok)
    }

    fun backup(uri: Uri, password: CharArray, result: (Boolean) -> Unit) = viewModelScope.launch {
        val ok = withContext(Dispatchers.IO) {
            runCatching {
                val data = BackupCrypto.encrypt(repo.backupJson().toByteArray(Charsets.UTF_8), password)
                getApplication<Application>().contentResolver.openOutputStream(uri, "wt")!!.use { it.write(data) }
            }.isSuccess
        }
        password.fill(' ')
        if (ok) updateSettings { it.copy(lastBackupAt = System.currentTimeMillis()) }
        result(ok)
    }

    fun restore(uri: Uri, password: CharArray, result: (Boolean) -> Unit) = viewModelScope.launch {
        val ok = withContext(Dispatchers.IO) {
            runCatching {
                val data = getApplication<Application>().contentResolver.openInputStream(uri)!!.use { it.readBytes() }
                repo.restore(String(BackupCrypto.decrypt(data, password), Charsets.UTF_8))
            }.isSuccess
        }
        password.fill(' ')
        result(ok)
    }

    // ---------- Abgleich zwischen zwei Geräten ----------
    val paired = kotlinx.coroutines.flow.MutableStateFlow(SyncService.isPaired(app))

    /** Dieses Gerät zeigt den QR-Code. Rückgabe: Inhalt des QR-Codes. */
    fun startPairing(result: (String) -> Unit) = viewModelScope.launch {
        val id = java.util.UUID.randomUUID().toString().replace("-", "").take(16)
        val code = SyncCrypto.newCode()
        val key = withContext(Dispatchers.Default) { SyncCrypto.key(code, id.toByteArray()).encoded }
        repo.open(); repo.setPair(id, key); key.fill(0)
        SyncService.setPairedFlag(getApplication(), true)
        SyncService.stop(getApplication())
        SyncService.start(getApplication())
        paired.value = true
        result("$PAIR_PREFIX$id:$code")
    }

    /** Dieses Gerät hat den QR-Code gescannt (oder den Code eingetippt). */
    fun joinPairing(content: String, result: (Boolean) -> Unit) = viewModelScope.launch {
        val parts = content.trim().removePrefix(PAIR_PREFIX).split(":")
        val ok = content.trim().startsWith(PAIR_PREFIX) && parts.size == 2 && parts[0].length == 16 &&
            SyncCrypto.normalize(parts[1]).length == SyncCrypto.CODE_LEN
        if (ok) {
            val key = withContext(Dispatchers.Default) {
                SyncCrypto.key(SyncCrypto.normalize(parts[1]), parts[0].toByteArray()).encoded
            }
            repo.open(); repo.setPair(parts[0], key); key.fill(0)
            SyncService.setPairedFlag(getApplication(), true)
            SyncService.stop(getApplication())
            SyncService.start(getApplication())
            SyncService.syncNow(getApplication())
            paired.value = true
        }
        result(ok)
    }

    fun unpair() = viewModelScope.launch {
        SyncService.setPairedFlag(getApplication(), false)
        SyncService.stop(getApplication())
        repo.clearPair()
        paired.value = false
    }

    fun syncNow() = SyncService.syncNow(getApplication())

    companion object { const val PAIR_PREFIX = "RUHEPOL-PAIR:1:" }

    fun wipe(done: () -> Unit) = viewModelScope.launch {
        SyncService.setPairedFlag(getApplication(), false)
        SyncService.stop(getApplication())
        repo.wipeEverything()
        Reminders.scheduleAll(getApplication(), AppSettings(reminderEnabled = false))
        done()
    }
}
