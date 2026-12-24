package app.ruhepol.data

import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDateTime

object Json {
    fun entryTo(e: Entry): JSONObject = JSONObject().apply {
        put("dateTime", e.dateTime.toString())
        put("wellbeing", e.wellbeing)
        put("fatigue", e.fatigue)
        put("sleepHours", e.sleepHours.toDouble())
        put("sleepQuality", e.sleepQuality)
        put("symptoms", JSONArray().apply {
            e.symptoms.forEach { s -> put(JSONObject().put("key", s.key).put("intensity", s.intensity).put("side", s.side.name)) }
        })
        e.headache?.let { h ->
            put("headache", JSONObject().apply {
                put("pain", h.pain); put("location", h.location); put("aura", h.aura); put("nausea", h.nausea)
                put("light", h.lightSensitive); put("sound", h.soundSensitive)
                put("duration", h.durationHours.toDouble()); put("acuteMed", h.acuteMed); put("medEffect", h.medEffect)
            })
        }
        put("triggers", JSONArray(e.triggers))
        put("meds", JSONArray(e.medsTaken))
        put("missed", JSONArray(e.medsMissed))
        if (e.medsPlan.isNotEmpty()) put("plan", JSONArray(e.medsPlan))
        put("relapse", e.relapse)
        put("note", e.note)
        put("voice", e.voiceTranscript)
        if (e.uid.isNotEmpty()) put("uid", e.uid)
        if (e.updated != 0L) put("upd", e.updated)
    }

    /** Inhalt ohne Abgleich-Kennung: gleich = derselbe Eintrag. */
    fun entryFingerprint(e: Entry): String = entryTo(e.copy(uid = "", updated = 0)).toString()
    fun medFingerprint(m: Medication): String = medTo(m.copy(uid = "", updated = 0)).toString()

    fun entryFrom(s: String): Entry = entryFrom(JSONObject(s))

    fun entryFrom(o: JSONObject): Entry = Entry(
        dateTime = LocalDateTime.parse(o.getString("dateTime")),
        wellbeing = o.optInt("wellbeing"),
        fatigue = o.optInt("fatigue"),
        sleepHours = o.optDouble("sleepHours", 0.0).toFloat(),
        sleepQuality = o.optInt("sleepQuality"),
        symptoms = o.optJSONArray("symptoms")?.let { a ->
            (0 until a.length()).map { i ->
                val j = a.getJSONObject(i)
                SymptomEntry(j.getString("key"), j.optInt("intensity", 2),
                    runCatching { Side.valueOf(j.optString("side", "NONE")) }.getOrDefault(Side.NONE))
            }
        } ?: emptyList(),
        headache = o.optJSONObject("headache")?.let { h ->
            Headache(
                pain = h.optInt("pain"), location = h.optString("location"), aura = h.optBoolean("aura"),
                nausea = h.optBoolean("nausea"), lightSensitive = h.optBoolean("light"),
                soundSensitive = h.optBoolean("sound"), durationHours = h.optDouble("duration", 0.0).toFloat(),
                acuteMed = h.optString("acuteMed"), medEffect = h.optInt("medEffect"),
            )
        },
        triggers = o.optJSONArray("triggers").toStrings(),
        medsTaken = o.optJSONArray("meds").toStrings(),
        medsPlan = o.optJSONArray("plan").toStrings(),
        medsMissed = o.optJSONArray("missed").toStrings(),
        relapse = o.optBoolean("relapse"),
        note = o.optString("note"),
        voiceTranscript = o.optString("voice"),
        uid = o.optString("uid"),
        updated = o.optLong("upd"),
    )

    fun medTo(m: Medication): JSONObject = JSONObject().put("name", m.name).put("dose", m.dose).put("schedule", m.schedule).put("active", m.active).put("amount", m.amount).apply {
        if (m.start.isNotEmpty()) put("start", m.start)
        if (m.uid.isNotEmpty()) put("uid", m.uid)
        if (m.updated != 0L) put("upd", m.updated)
    }
    fun medFrom(s: String): Medication = medFrom(JSONObject(s))
    fun medFrom(o: JSONObject) = Medication(name = o.getString("name"), dose = o.optString("dose"), schedule = o.optString("schedule"), active = o.optBoolean("active", true), amount = o.optString("amount"), start = o.optString("start"),
        uid = o.optString("uid"), updated = o.optLong("upd"))

    fun backup(entries: List<Entry>, meds: List<Medication>): String = JSONObject().apply {
        put("format", "ruhepol-backup"); put("version", 1)
        put("entries", JSONArray().apply { entries.forEach { put(entryTo(it)) } })
        put("medications", JSONArray().apply { meds.forEach { put(medTo(it)) } })
    }.toString()

    fun restore(s: String): Pair<List<Entry>, List<Medication>> {
        val o = JSONObject(s)
        require(o.optString("format") == "ruhepol-backup")
        val e = o.getJSONArray("entries").let { a -> (0 until a.length()).map { entryFrom(a.getJSONObject(it)) } }
        val m = o.getJSONArray("medications").let { a -> (0 until a.length()).map { medFrom(a.getJSONObject(it)) } }
        return e to m
    }

    private fun JSONArray?.toStrings(): List<String> = this?.let { a -> (0 until a.length()).map { a.getString(it) } } ?: emptyList()
}
