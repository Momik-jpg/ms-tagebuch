package app.ruhepol.sync

import app.ruhepol.data.Entry
import app.ruhepol.data.Json
import app.ruhepol.data.Medication
import org.json.JSONArray
import org.json.JSONObject

/** Alles, was zwischen zwei Geräten abgeglichen wird. tombs = gelöschte Kennungen -> Zeitpunkt der Löschung. */
data class Snapshot(
    val entries: List<Entry>,
    val meds: List<Medication>,
    val tombs: Map<String, Long>,
)

/**
 * Führt zwei Stände zusammen, ohne etwas zu verlieren:
 * - gleiche Kennung: die zuletzt geänderte Fassung gewinnt
 * - gleicher Inhalt mit verschiedener Kennung (z. B. aus einer Sicherung): wird zu einem Eintrag
 * - gelöscht: nur, wenn die Löschung neuer ist als die letzte Änderung
 * Beide Geräte erhalten dasselbe Ergebnis, egal in welcher Reihenfolge.
 */
object SyncMerge {
    fun merge(a: Snapshot, b: Snapshot): Snapshot {
        val tombs = HashMap(a.tombs)
        b.tombs.forEach { (k, v) -> tombs[k] = maxOf(v, tombs[k] ?: 0L) }
        val entries = mergeList(a.entries, b.entries, { it.uid }, { it.updated }, Json::entryFingerprint) { e, u -> e.copy(uid = u) }
            .filter { x -> tombs[x.uid]?.let { it < x.updated } ?: true }
            .sortedByDescending { it.dateTime }
        val meds = mergeList(a.meds, b.meds, { it.uid }, { it.updated }, Json::medFingerprint) { m, u -> m.copy(uid = u) }
            .filter { x -> tombs[x.uid]?.let { it < x.updated } ?: true }
            .sortedBy { it.name.lowercase() }
        return Snapshot(entries.map { it.copy(id = 0) }, meds.map { it.copy(id = 0) }, tombs)
    }

    private fun <T> mergeList(
        a: List<T>, b: List<T>, uid: (T) -> String, upd: (T) -> Long,
        fp: (T) -> String, withUid: (T, String) -> T,
    ): List<T> {
        val byUid = LinkedHashMap<String, T>()
        fun put(x: T) {
            val cur = byUid[uid(x)]
            byUid[uid(x)] = if (cur == null) x else newer(cur, x, upd, fp)
        }
        (a + b).forEach(::put)
        // Gleicher Inhalt unter verschiedenen Kennungen -> kleinste Kennung behalten (auf beiden Geräten gleich)
        val byFp = LinkedHashMap<String, T>()
        byUid.values.sortedBy(uid).forEach { x ->
            val k = fp(x)
            val cur = byFp[k]
            byFp[k] = if (cur == null) x else withUid(newer(cur, x, upd, fp), minOf(uid(cur), uid(x)))
        }
        return byFp.values.toList()
    }

    private fun <T> newer(x: T, y: T, upd: (T) -> Long, fp: (T) -> String): T = when {
        upd(x) > upd(y) -> x
        upd(y) > upd(x) -> y
        else -> if (fp(x) >= fp(y)) x else y // gleich alt: feste Regel, damit beide Geräte gleich entscheiden
    }

    fun toJson(s: Snapshot): String = JSONObject().apply {
        put("format", "ruhepol-sync"); put("version", 1)
        put("entries", JSONArray().apply { s.entries.forEach { put(Json.entryTo(it)) } })
        put("medications", JSONArray().apply { s.meds.forEach { put(Json.medTo(it)) } })
        put("tombs", JSONObject().apply { s.tombs.forEach { (k, v) -> put(k, v) } })
    }.toString()

    fun fromJson(str: String): Snapshot {
        val o = JSONObject(str)
        require(o.optString("format") == "ruhepol-sync")
        val e = o.getJSONArray("entries").let { a -> (0 until a.length()).map { Json.entryFrom(a.getJSONObject(it)) } }
        val m = o.getJSONArray("medications").let { a -> (0 until a.length()).map { Json.medFrom(a.getJSONObject(it)) } }
        val t = o.optJSONObject("tombs")?.let { j -> j.keys().asSequence().associateWith { j.getLong(it) } } ?: emptyMap()
        return Snapshot(e, m, t)
    }
}
