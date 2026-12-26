package app.ruhepol.export

import android.content.Context
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import app.ruhepol.R
import app.ruhepol.data.Catalog
import app.ruhepol.data.Entry
import app.ruhepol.data.Side
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

enum class ExportFormat(val mime: String, val ext: String) {
    PDF("application/pdf", "pdf"),
    XLSX("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "xlsx"),
    DOCX("application/vnd.openxmlformats-officedocument.wordprocessingml.document", "docx"),
    CSV("text/csv", "csv"),
}

/** Erzeugt Exporte vollständig offline, ohne Fremdbibliotheken. */
class Exporter(private val ctx: Context) {
    private val dateFmt = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
    private val timeFmt = DateTimeFormatter.ofPattern("HH:mm")
    private fun s(id: Int) = ctx.getString(id)

    /** true = Migräne-Tagebuch: nur Kopfschmerz- und Migräne-Einträge mit den dafür üblichen Spalten. */
    private var migraine = false
    /** Regelmässige Medikamente (Plan); erscheinen einmal im Bericht statt bei jedem Eintrag. */
    private var plan: List<app.ruhepol.data.Medication> = emptyList()

    /** Automatisch Eingetragenes steht im Bericht pro Tag nur einmal, sonst sähe es nach doppelter Einnahme aus. */
    private var repeated: Map<Entry, Set<String>> = emptyMap()
    private fun taken(e: Entry) = e.allTaken().filterNot { it in repeated[e].orEmpty() && it !in e.medsTaken }

    fun write(format: ExportFormat, entries: List<Entry>, from: LocalDate, to: LocalDate, out: OutputStream, migraineOnly: Boolean = false,
              meds: List<app.ruhepol.data.Medication> = emptyList()) {
        migraine = migraineOnly
        plan = meds.filter { it.active && it.isRegular() }
        val list = entries.filter { !it.date.isBefore(from) && !it.date.isAfter(to) && (!migraineOnly || it.headacheLevel() != null) }.sortedBy { it.dateTime }
        repeated = buildMap {
            list.groupBy { it.date }.values.forEach { day ->
                val seen = mutableSetOf<String>()
                day.forEach { e -> put(e, seen.toSet()); seen += e.allTaken() }
            }
        }
        when (format) {
            ExportFormat.CSV -> csv(list, out)
            ExportFormat.XLSX -> xlsx(list, out)
            ExportFormat.DOCX -> docx(list, from, to, out)
            ExportFormat.PDF -> pdf(list, from, to, out)
        }
    }

    // ---------- gemeinsame Aufbereitung ----------
    private fun headers() = if (migraine) migraineHeaders() else fullHeaders()
    private fun row(e: Entry) = if (migraine) migraineRow(e) else fullRow(e)

    private fun migraineHeaders() = listOf(
        s(R.string.col_date), s(R.string.col_time), s(R.string.col_head_kind), s(R.string.col_head_pain), s(R.string.col_head_loc),
        s(R.string.col_duration), s(R.string.col_aura), s(R.string.col_nausea), s(R.string.col_light), s(R.string.col_sound),
        s(R.string.col_acute_med), s(R.string.col_med_effect), s(R.string.col_triggers), s(R.string.col_note),
    )

    private fun headKind(e: Entry) = if (e.symptoms.any { it.key == "migraine" } || e.headache?.aura == true) s(R.string.sym_migraine) else s(R.string.sym_headache)

    private fun migraineRow(e: Entry): List<Any> {
        val h = e.headache
        return listOf(
            e.date.toString(), e.dateTime.format(timeFmt), headKind(e), h?.pain?.let { n(it) } ?: "", h?.let { locLabel(it.location) } ?: "",
            h?.let { num(it.durationHours) } ?: "", yes(h?.aura == true), yes(h?.nausea == true || e.symptoms.any { it.key == "nausea" }),
            yes(h?.lightSensitive == true || e.symptoms.any { it.key == "light" }), yes(h?.soundSensitive == true),
            h?.acuteMed ?: "", h?.let { effectLabel(it.medEffect) } ?: "", e.triggers.joinToString("; ") { triggerName(it) }, e.note,
        )
    }

    private fun fullHeaders() = listOf(
        s(R.string.col_date), s(R.string.col_time), s(R.string.col_wellbeing), s(R.string.col_fatigue),
        s(R.string.col_sleep_h), s(R.string.col_sleep_q), s(R.string.col_symptoms), s(R.string.col_head_pain),
        s(R.string.col_head_loc), s(R.string.col_aura), s(R.string.col_nausea), s(R.string.col_light), s(R.string.col_sound),
        s(R.string.col_duration), s(R.string.col_acute_med), s(R.string.col_med_effect), s(R.string.col_triggers),
        s(R.string.col_meds), s(R.string.col_meds_missed), s(R.string.col_relapse), s(R.string.col_note),
    )

    private fun yes(b: Boolean) = if (b) s(R.string.yes) else ""
    private fun sideLabel(side: Side) = when (side) {
        Side.LEFT -> s(R.string.side_left); Side.RIGHT -> s(R.string.side_right); Side.BOTH -> s(R.string.side_both); Side.NONE -> ""
    }
    private fun intensityLabel(i: Int) = when (i) { 1 -> s(R.string.int_mild); 3 -> s(R.string.int_strong); else -> s(R.string.int_moderate) }
    fun symptomName(key: String) = Catalog.symptomByKey[key]?.let { s(it.label) } ?: key
    private fun triggerName(key: String) = Catalog.triggerByKey[key]?.let { s(it.label) } ?: key
    private fun locLabel(l: String) = when (l) {
        "left" -> s(R.string.side_left); "right" -> s(R.string.side_right); "both" -> s(R.string.side_both)
        "forehead" -> s(R.string.loc_forehead); "neck" -> s(R.string.loc_neck); else -> l
    }
    private fun effectLabel(e: Int) = when (e) { 1 -> s(R.string.effect_none); 2 -> s(R.string.effect_some); 3 -> s(R.string.effect_good); else -> "" }
    private fun num(f: Float) = if (f == 0f) "" else if (f % 1f == 0f) f.toInt().toString() else f.toString()
    private fun n(i: Int) = if (i == 0) "" else i.toString()

    private fun symptomText(e: Entry) = e.symptoms.joinToString("; ") { sy ->
        buildString {
            append(symptomName(sy.key)); append(" (").append(intensityLabel(sy.intensity))
            sideLabel(sy.side).takeIf { it.isNotEmpty() }?.let { append(", ").append(it) }
            append(")")
        }
    }

    private fun fullRow(e: Entry): List<Any> {
        val h = e.headache
        return listOf(
            e.date.toString(), e.dateTime.format(timeFmt), n(e.wellbeing), n(e.fatigue), num(e.sleepHours), n(e.sleepQuality),
            symptomText(e), h?.pain?.let { n(it) } ?: "", h?.let { locLabel(it.location) } ?: "", yes(h?.aura == true), yes(h?.nausea == true),
            yes(h?.lightSensitive == true), yes(h?.soundSensitive == true), h?.let { num(it.durationHours) } ?: "", h?.acuteMed ?: "",
            h?.let { effectLabel(it.medEffect) } ?: "", e.triggers.joinToString("; ") { triggerName(it) }, taken(e).joinToString("; "),
            e.medsMissed.joinToString("; "), yes(e.relapse), listOf(e.note, e.voiceTranscript.takeIf { it.isNotBlank() && it != e.note }?.let { "🎤 $it" } ?: "").filter { it.isNotBlank() }.joinToString(" | "),
        )
    }

    // ---------- CSV (UTF-8 mit BOM, Semikolon – öffnet sich korrekt in Excel CH/DE) ----------
    private fun csv(list: List<Entry>, out: OutputStream) {
        fun esc(v: Any) = "\"" + v.toString().replace("\"", "\"\"") + "\""
        val sb = StringBuilder("\uFEFF")
        sb.append(headers().joinToString(";") { esc(it) }).append("\r\n")
        list.forEach { e -> sb.append(row(e).joinToString(";") { esc(it) }).append("\r\n") }
        out.write(sb.toString().toByteArray(Charsets.UTF_8))
    }

    // ---------- Excel (.xlsx, Office Open XML) ----------
    private fun x(v: String) = v.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")
        .filter { it == '\t' || it == '\n' || it == '\r' || it >= ' ' }

    private fun col(i: Int): String { var n = i + 1; val sb = StringBuilder(); while (n > 0) { val r = (n - 1) % 26; sb.insert(0, ('A' + r)); n = (n - 1) / 26 }; return sb.toString() }

    private fun sheetXml(rows: List<List<Any>>, widths: List<Int>): String {
        val sb = StringBuilder("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?><worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
        sb.append("<sheetViews><sheetView workbookViewId=\"0\"><pane ySplit=\"1\" topLeftCell=\"A2\" activePane=\"bottomLeft\" state=\"frozen\"/></sheetView></sheetViews>")
        sb.append("<cols>"); widths.forEachIndexed { i, w -> sb.append("<col min=\"${i + 1}\" max=\"${i + 1}\" width=\"$w\" customWidth=\"1\"/>") }; sb.append("</cols>")
        sb.append("<sheetData>")
        rows.forEachIndexed { r, cells ->
            sb.append("<row r=\"${r + 1}\">")
            cells.forEachIndexed { c, v ->
                val ref = col(c) + (r + 1)
                val style = if (r == 0) " s=\"1\"" else ""
                val str = v.toString()
                val asNum = r > 0 && str.isNotEmpty() && str.toDoubleOrNull() != null && !str.contains('-')
                if (asNum) sb.append("<c r=\"$ref\"$style><v>$str</v></c>")
                else if (str.isNotEmpty()) sb.append("<c r=\"$ref\" t=\"inlineStr\"$style><is><t xml:space=\"preserve\">${x(str)}</t></is></c>")
            }
            sb.append("</row>")
        }
        sb.append("</sheetData>")
        if (rows.isNotEmpty()) sb.append("<autoFilter ref=\"A1:${col(rows[0].size - 1)}${rows.size}\"/>")
        sb.append("</worksheet>")
        return sb.toString()
    }

    private fun xlsx(list: List<Entry>, out: OutputStream) {
        val main = listOf(headers()) + list.map { row(it) }
        val widths = if (migraine) listOf(12, 7, 14, 10, 12, 8, 7, 8, 8, 8, 18, 10, 30, 40)
            else listOf(12, 7, 10, 10, 9, 10, 48, 10, 12, 7, 8, 8, 8, 8, 16, 10, 30, 24, 20, 7, 48)
        val symRows = listOf(listOf(s(R.string.col_date), s(R.string.col_time), s(R.string.col_symptom), s(R.string.col_intensity_num), s(R.string.col_intensity), s(R.string.col_side))) +
            list.flatMap { e -> e.symptoms.map { sy -> listOf(e.date.toString(), e.dateTime.format(timeFmt), symptomName(sy.key), sy.intensity.toString(), intensityLabel(sy.intensity), sideLabel(sy.side)) } }
        val files = linkedMapOf(
            "[Content_Types].xml" to """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/><Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/><Override PartName="/xl/worksheets/sheet2.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/><Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/></Types>""",
            "_rels/.rels" to """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/></Relationships>""",
            "xl/workbook.xml" to """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><sheets><sheet name="${x(s(R.string.sheet_entries)).take(31)}" sheetId="1" r:id="rId1"/><sheet name="${x(s(R.string.sheet_symptoms)).take(31)}" sheetId="2" r:id="rId2"/></sheets></workbook>""",
            "xl/_rels/workbook.xml.rels" to """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/><Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet2.xml"/><Relationship Id="rId3" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/></Relationships>""",
            "xl/styles.xml" to """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><fonts count="2"><font><sz val="11"/><name val="Calibri"/></font><font><b/><sz val="11"/><name val="Calibri"/></font></fonts><fills count="3"><fill><patternFill patternType="none"/></fill><fill><patternFill patternType="gray125"/></fill><fill><patternFill patternType="solid"><fgColor rgb="FFE3ECE9"/><bgColor indexed="64"/></patternFill></fill></fills><borders count="1"><border/></borders><cellStyleXfs count="1"><xf/></cellStyleXfs><cellXfs count="2"><xf/><xf fontId="1" fillId="2" applyFont="1" applyFill="1"/></cellXfs></styleSheet>""",
            "xl/worksheets/sheet1.xml" to sheetXml(main, widths),
            "xl/worksheets/sheet2.xml" to sheetXml(symRows, listOf(12, 7, 28, 10, 12, 12)),
        )
        zip(files, out)
    }

    // ---------- Word (.docx) ----------
    private fun docx(list: List<Entry>, from: LocalDate, to: LocalDate, out: OutputStream) {
        val body = StringBuilder()
        fun p(text: String, bold: Boolean = false, size: Int = 22, color: String? = null, spaceAfter: Int = 80) {
            body.append("<w:p><w:pPr><w:spacing w:after=\"$spaceAfter\"/></w:pPr><w:r><w:rPr>")
            if (bold) body.append("<w:b/>")
            color?.let { body.append("<w:color w:val=\"$it\"/>") }
            body.append("<w:sz w:val=\"$size\"/></w:rPr><w:t xml:space=\"preserve\">${x(text)}</w:t></w:r></w:p>")
        }
        p(s(if (migraine) R.string.report_title_migraine else R.string.report_title), bold = true, size = 36, color = "3F5E57")
        p("${from.format(dateFmt)} – ${to.format(dateFmt)}", color = "6B6B6B", spaceAfter = 200)
        summaryLines(list).forEach { p(it) }
        p("", spaceAfter = 120)
        list.forEach { e ->
            p("${e.date.format(dateFmt)}, ${e.dateTime.format(timeFmt)}", bold = true, size = 26, color = "3F5E57", spaceAfter = 40)
            entryLines(e).forEach { p(it, spaceAfter = 20) }
            p("", spaceAfter = 100)
        }
        p(s(R.string.report_disclaimer), size = 18, color = "8A8A8A")
        val doc = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"><w:body>$body<w:sectPr><w:pgSz w:w="11906" w:h="16838"/><w:pgMar w:top="1134" w:right="1134" w:bottom="1134" w:left="1134" w:header="708" w:footer="708" w:gutter="0"/></w:sectPr></w:body></w:document>"""
        zip(linkedMapOf(
            "[Content_Types].xml" to """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/></Types>""",
            "_rels/.rels" to """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/></Relationships>""",
            "word/document.xml" to doc,
        ), out)
    }

    private fun zip(files: Map<String, String>, out: OutputStream) {
        ZipOutputStream(out).use { z ->
            files.forEach { (name, content) ->
                z.putNextEntry(ZipEntry(name)); z.write(content.toByteArray(Charsets.UTF_8)); z.closeEntry()
            }
        }
    }

    // ---------- Text für PDF & Word ----------
    fun summaryLines(list: List<Entry>): List<String> = (if (migraine) migraineSummary(list) else fullSummary(list)) + planLines(list)

    /** Medikamentenplan einmal oben im Bericht, dazu wie oft etwas ausgelassen wurde. */
    private fun planLines(list: List<Entry>): List<String> = buildList {
        if (plan.isEmpty()) return@buildList
        add(s(R.string.plan_title) + " " + plan.joinToString("; ") { "${it.name} (${it.summary()})" })
        val missed = list.flatMap { it.medsMissed }.groupingBy { it }.eachCount()
        add(if (missed.isEmpty()) s(R.string.plan_none_missed)
            else s(R.string.plan_missed) + " " + missed.entries.joinToString(", ") { "${it.key} (${it.value}×)" })
    }

    private fun migraineSummary(list: List<Entry>): List<String> {
        val days = list.map { it.date }.distinct()
        val migraineDays = list.filter { it.symptoms.any { s -> s.key == "migraine" } || it.headache?.aura == true }.map { it.date }.distinct().size
        val pains = list.mapNotNull { it.headache?.pain?.takeIf { p -> p > 0 } }
        val medDays = list.filter { !it.headache?.acuteMed.isNullOrBlank() }.map { it.date }.distinct().size
        val months = days.map { java.time.YearMonth.from(it) }.distinct().size.coerceAtLeast(1)
        val trig = list.flatMap { it.triggers }.groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.take(5)
        return buildList {
            add(ctx.getString(R.string.mig_days, days.size, migraineDays))
            if (pains.isNotEmpty()) add(ctx.getString(R.string.mig_avg_pain, String.format("%.1f", pains.average()), pains.max()))
            add(ctx.getString(R.string.mig_med_days, medDays, String.format("%.1f", medDays.toFloat() / months)))
            if (trig.isNotEmpty()) add(s(R.string.sum_top_triggers) + " " + trig.joinToString(", ") { "${triggerName(it.key)} (${it.value}×)" })
        }
    }

    private fun fullSummary(list: List<Entry>): List<String> {
        val days = list.map { it.date }.distinct().size
        val symptomDays = list.filter { it.symptoms.isNotEmpty() }.map { it.date }.distinct().size
        val headDays = list.filter { (it.headache?.pain ?: 0) > 0 }.map { it.date }.distinct().size
        val relapses = list.count { it.relapse }
        val wb = list.filter { it.wellbeing > 0 }.map { it.wellbeing }
        val top = list.flatMap { it.symptoms }.groupingBy { it.key }.eachCount().entries.sortedByDescending { it.value }.take(6)
        val trig = list.flatMap { it.triggers }.groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.take(5)
        return buildList {
            add(ctx.getString(R.string.sum_entries, list.size, days))
            add(ctx.getString(R.string.sum_symptom_days, symptomDays))
            add(ctx.getString(R.string.sum_headache_days, headDays))
            if (relapses > 0) add(ctx.getString(R.string.sum_relapses, relapses))
            if (wb.isNotEmpty()) add(ctx.getString(R.string.sum_wellbeing, String.format("%.1f", wb.average())))
            if (top.isNotEmpty()) add(s(R.string.sum_top_symptoms) + " " + top.joinToString(", ") { "${symptomName(it.key)} (${it.value}×)" })
            if (trig.isNotEmpty()) add(s(R.string.sum_top_triggers) + " " + trig.joinToString(", ") { "${triggerName(it.key)} (${it.value}×)" })
        }
    }

    fun entryLines(e: Entry, withNote: Boolean = true): List<String> =
        (if (migraine) migraineLines(e) else fullLines(e)) + if (withNote && e.note.isNotBlank()) listOf("${s(R.string.col_note)}: ${e.note}") else emptyList()

    private fun migraineLines(e: Entry): List<String> = buildList {
        val h = e.headache
        val hp = mutableListOf(headKind(e))
        if ((h?.pain ?: 0) > 0) hp += "${s(R.string.col_head_pain)} ${h!!.pain}/10"
        if (h != null) {
            if (h.location.isNotEmpty()) hp += locLabel(h.location)
            if (h.durationHours > 0) hp += "${num(h.durationHours)} h"
            if (h.aura) hp += s(R.string.col_aura)
            if (h.nausea) hp += s(R.string.col_nausea)
            if (h.lightSensitive) hp += s(R.string.col_light)
            if (h.soundSensitive) hp += s(R.string.col_sound)
        }
        add(hp.joinToString(" · "))
        if (!h?.acuteMed.isNullOrBlank()) add("${s(R.string.col_acute_med)}: ${h!!.acuteMed}${effectLabel(h.medEffect).takeIf { it.isNotEmpty() }?.let { " ($it)" } ?: ""}")
        if (e.triggers.isNotEmpty()) add("${s(R.string.col_triggers)}: ${e.triggers.joinToString(", ") { triggerName(it) }}")
    }

    private fun fullLines(e: Entry): List<String> = buildList {
        val parts = mutableListOf<String>()
        if (e.wellbeing > 0) parts += "${s(R.string.col_wellbeing)}: ${e.wellbeing}/5"
        if (e.fatigue > 0) parts += "${s(R.string.col_fatigue)}: ${e.fatigue}/5"
        if (e.sleepHours > 0) parts += "${s(R.string.col_sleep_h)}: ${num(e.sleepHours)}"
        if (parts.isNotEmpty()) add(parts.joinToString(" · "))
        if (e.relapse) add("⚠ ${s(R.string.relapse_label)}")
        if (e.symptoms.isNotEmpty()) add("${s(R.string.col_symptoms)}: ${symptomText(e)}")
        e.headache?.takeIf { it.pain > 0 }?.let { h ->
            val hp = mutableListOf("${s(R.string.col_head_pain)} ${h.pain}/10")
            if (h.location.isNotEmpty()) hp += locLabel(h.location)
            if (h.durationHours > 0) hp += "${num(h.durationHours)} h"
            if (h.aura) hp += s(R.string.col_aura)
            if (h.nausea) hp += s(R.string.col_nausea)
            if (h.lightSensitive) hp += s(R.string.col_light)
            if (h.soundSensitive) hp += s(R.string.col_sound)
            if (h.acuteMed.isNotEmpty()) hp += "${h.acuteMed}${effectLabel(h.medEffect).takeIf { it.isNotEmpty() }?.let { " ($it)" } ?: ""}"
            add(hp.joinToString(" · "))
        }
        if (e.triggers.isNotEmpty()) add("${s(R.string.col_triggers)}: ${e.triggers.joinToString(", ") { triggerName(it) }}")
        taken(e).takeIf { it.isNotEmpty() }?.let { add("${s(R.string.col_meds)}: ${it.joinToString(", ")}") }
        if (e.medsMissed.isNotEmpty()) add("${s(R.string.col_meds_missed)}: ${e.medsMissed.joinToString(", ")}")
    }

    // ---------- PDF ----------
    private fun pdf(list: List<Entry>, from: LocalDate, to: LocalDate, out: OutputStream) {
        val doc = PdfDocument()
        val w = 595; val h = 842; val margin = 48f
        val contentW = (w - 2 * margin).toInt()
        val accent = 0xFF3F5E57.toInt(); val muted = 0xFF6B6B6B.toInt()
        val title = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 22f; color = accent; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) }
        val head = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 12f; color = accent; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) }
        val body = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 10f; color = 0xFF2B2B2B.toInt() }
        val small = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 8f; color = muted }
        val line = Paint().apply { color = 0xFFDCE5E2.toInt(); strokeWidth = 1f }

        var pageNo = 0
        var page: PdfDocument.Page? = null
        var y = 0f
        fun newPage() {
            page?.let { pg ->
                pg.canvas.drawText("${s(R.string.app_name)} · ${pageNo}", margin, h - 24f, small)
                doc.finishPage(pg)
            }
            pageNo++
            page = doc.startPage(PdfDocument.PageInfo.Builder(w, h, pageNo).create())
            y = margin
        }
        fun text(t: String, p: TextPaint, after: Float = 4f) {
            val layout = StaticLayout.Builder.obtain(t, 0, t.length, p, contentW).setAlignment(Layout.Alignment.ALIGN_NORMAL).setLineSpacing(1.5f, 1f).build()
            if (y + layout.height > h - margin) newPage()
            val c = page!!.canvas
            c.save(); c.translate(margin, y); layout.draw(c); c.restore()
            y += layout.height + after
        }

        newPage()
        text(s(if (migraine) R.string.report_title_migraine else R.string.report_title), title, 2f)
        text("${from.format(dateFmt)} – ${to.format(dateFmt)}", small, 14f)

        // Belastungsstreifen: ein Kästchen pro Tag
        val byDay = list.groupBy { it.date }.mapValues { (_, v) -> v.maxOf { it.burden() } }
        val totalDays = (to.toEpochDay() - from.toEpochDay() + 1).toInt().coerceAtMost(366)
        if (totalDays in 2..366) {
            val cell = (contentW / 31f).coerceAtMost(14f)
            val colors = intArrayOf(0xFFB9D3C8.toInt(), 0xFFE6CF94.toInt(), 0xFFDDA47E.toInt(), 0xFFB97A86.toInt())
            val empty = 0xFFEEEEEE.toInt()
            val p = Paint(Paint.ANTI_ALIAS_FLAG)
            val rows = (totalDays + 30) / 31
            if (y + rows * (cell + 2) + 20 > h - margin) newPage()
            for (i in 0 until totalDays) {
                val d = from.plusDays(i.toLong())
                p.color = byDay[d]?.let { colors[it.coerceIn(0, 3)] } ?: empty
                val cx = margin + (i % 31) * (cell + 2); val cy = y + (i / 31) * (cell + 2)
                page!!.canvas.drawRoundRect(cx, cy, cx + cell, cy + cell, 2f, 2f, p)
            }
            y += rows * (cell + 2) + 4
            text(s(R.string.report_legend), small, 12f)
        }

        summaryLines(list).forEach { text(it, body, 3f) }
        y += 10f
        list.forEach { e ->
            if (y + 50 > h - margin) newPage()
            page!!.canvas.drawLine(margin, y, w - margin, y, line); y += 8f
            text("${e.date.format(dateFmt)}, ${e.dateTime.format(timeFmt)}", head, 3f)
            entryLines(e).forEach { text(it, body, 2f) }
            y += 6f
        }
        y += 10f
        text(s(R.string.report_disclaimer), small)
        page?.let { pg -> pg.canvas.drawText("${s(R.string.app_name)} · $pageNo", margin, h - 24f, small); doc.finishPage(pg) }
        doc.writeTo(out)
        doc.close()
    }
}
