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
