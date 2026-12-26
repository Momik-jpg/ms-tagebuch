package app.ruhepol.data

import android.content.ContentValues
import android.content.Context
import net.zetetic.database.sqlcipher.SQLiteDatabase
import net.zetetic.database.sqlcipher.SQLiteOpenHelper

/** Verschlüsselte SQLCipher-Datenbank (AES-256, Seiten-HMAC). */
class RuhepolDb(context: Context, passphrase: ByteArray) : SQLiteOpenHelper(
    context, NAME, passphrase, null, VERSION, 1, null, null, true
) {
    companion object {
        const val NAME = "ruhepol.db"
        const val VERSION = 1
        private val NO_ARGS = arrayOf<String>()
        init { System.loadLibrary("sqlcipher") }
    }

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        // Gelöschte Inhalte werden mit Nullen überschrieben
        db.rawQuery("PRAGMA secure_delete = ON", NO_ARGS).use { it.moveToFirst() }
    }

    override fun onOpen(db: SQLiteDatabase) {
        super.onOpen(db)
        // Ab v1.6: gelöschte Kennungen für den Abgleich zwischen Geräten (rein additiv)
        if (!db.isReadOnly) {
            db.execSQL("CREATE TABLE IF NOT EXISTS tombstones (uid TEXT PRIMARY KEY, at INTEGER NOT NULL)")
            db.execSQL("CREATE TABLE IF NOT EXISTS sync_pair (id TEXT PRIMARY KEY, k BLOB NOT NULL, at INTEGER NOT NULL)")
        }
    }

    /** Gekoppeltes Gerät: Kopplungs-Kennung + gemeinsamer Schlüssel (liegt nur in der verschlüsselten Datenbank). */
    fun pair(): Pair<String, ByteArray>? = readableDatabase.rawQuery("SELECT id, k FROM sync_pair LIMIT 1", NO_ARGS).use { c ->
        if (c.moveToFirst()) c.getString(0) to c.getBlob(1) else null
    }

    fun setPair(id: String, key: ByteArray) {
        val db = writableDatabase
        db.delete("sync_pair", null, NO_ARGS)
        db.insert("sync_pair", null, ContentValues().apply { put("id", id); put("k", key); put("at", System.currentTimeMillis()) })
    }

    fun clearPair() { writableDatabase.delete("sync_pair", null, NO_ARGS) }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE entries (id INTEGER PRIMARY KEY AUTOINCREMENT, ts TEXT NOT NULL, day TEXT NOT NULL, json TEXT NOT NULL)")
        db.execSQL("CREATE INDEX idx_entries_day ON entries(day)")
        db.execSQL("CREATE TABLE medications (id INTEGER PRIMARY KEY AUTOINCREMENT, json TEXT NOT NULL)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {}

    fun allEntries(): List<Entry> = readableDatabase.rawQuery(
        "SELECT id, json FROM entries ORDER BY ts DESC", NO_ARGS
    ).use { c ->
        buildList { while (c.moveToNext()) add(Json.entryFrom(c.getString(1)).copy(id = c.getLong(0))) }
    }

    fun upsert(e: Entry): Long {
        val cv = ContentValues().apply {
            put("ts", e.dateTime.toString())
            put("day", e.date.toString())
            put("json", Json.entryTo(e).toString())
        }
        val db = writableDatabase
        return if (e.id == 0L) db.insert("entries", null, cv)
        else { db.update("entries", cv, "id = ?", arrayOf(e.id.toString())); e.id }
    }

    fun deleteEntry(id: Long) { writableDatabase.delete("entries", "id = ?", arrayOf(id.toString())) }

    fun allMeds(): List<Medication> = readableDatabase.rawQuery("SELECT id, json FROM medications ORDER BY id", NO_ARGS).use { c ->
        buildList { while (c.moveToNext()) add(Json.medFrom(c.getString(1)).copy(id = c.getLong(0))) }
    }

    fun upsertMed(m: Medication): Long {
        val cv = ContentValues().apply { put("json", Json.medTo(m).toString()) }
        val db = writableDatabase
        return if (m.id == 0L) db.insert("medications", null, cv)
        else { db.update("medications", cv, "id = ?", arrayOf(m.id.toString())); m.id }
    }

    fun deleteMed(id: Long) { writableDatabase.delete("medications", "id = ?", arrayOf(id.toString())) }

    fun tombstones(): Map<String, Long> = readableDatabase.rawQuery("SELECT uid, at FROM tombstones", NO_ARGS).use { c ->
        buildMap { while (c.moveToNext()) put(c.getString(0), c.getLong(1)) }
    }

    fun addTombstone(uid: String, at: Long) {
        if (uid.isEmpty()) return
        writableDatabase.insertWithOnConflict("tombstones", null, ContentValues().apply { put("uid", uid); put("at", at) }, SQLiteDatabase.CONFLICT_REPLACE)
    }

    /** Übernimmt einen abgeglichenen Stand in einem Schritt (alles oder nichts). */
    fun replaceAllSynced(entries: List<Entry>, meds: List<Medication>, tombs: Map<String, Long>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("entries", null, NO_ARGS)
            db.delete("medications", null, NO_ARGS)
            db.delete("tombstones", null, NO_ARGS)
            entries.forEach { upsert(it.copy(id = 0)) }
            meds.forEach { upsertMed(it.copy(id = 0)) }
            tombs.forEach { (k, v) -> addTombstone(k, v) }
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
    }

    fun replaceAll(entries: List<Entry>, meds: List<Medication>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("entries", null, NO_ARGS)
            db.delete("medications", null, NO_ARGS)
            entries.forEach { upsert(it.copy(id = 0)) }
            meds.forEach { upsertMed(it.copy(id = 0)) }
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
    }
}
