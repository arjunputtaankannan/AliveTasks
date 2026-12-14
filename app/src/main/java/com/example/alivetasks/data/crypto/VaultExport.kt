package com.example.alivetasks.data.crypto

import android.content.ContentResolver
import android.net.Uri
import java.io.OutputStream
import java.io.Writer
import java.security.DigestInputStream
import java.security.DigestOutputStream
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

internal enum class VaultExportFormat(val label: String, val extension: String, val mime: String) {
    TEXT("Text", "txt", "text/plain"),
    EXCEL("Excel", "xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
}

internal enum class VaultExportResult { VERIFIED, UNVERIFIED, FAILED }

internal object VaultExport {
    fun fitsExcel(entries: List<VaultSecret>): Boolean {
        fun fits(text: String) = text.length <= 32767 && text.count { it == '\n' } <= 253
        return entries.sumOf { it.fields.size.toLong() } < 1048576L && entries.all { entry ->
            fits(entry.id) && fits(entry.name) && fits(entry.website) && fits(entry.notes) &&
                entry.fields.all { fits(it.label) && fits(it.value) && fits(it.website) && fits(it.notes) }
        }
    }

    // The picker is the only destination. Never stage credentials in cache or Downloads.
    fun write(resolver: ContentResolver, uri: Uri, format: VaultExportFormat, entries: List<VaultSecret>): VaultExportResult {
        require(uri.scheme == ContentResolver.SCHEME_CONTENT && entries.isNotEmpty())
        require(format != VaultExportFormat.EXCEL || fitsExcel(entries))
        val digest = MessageDigest.getInstance("SHA-256")
        val stream = checkNotNull(resolver.openOutputStream(uri, "wt"))
        DigestOutputStream(stream, digest).use { output ->
            when (format) {
                VaultExportFormat.TEXT -> writeText(output, entries)
                VaultExportFormat.EXCEL -> writeWorkbook(output, entries)
            }
        }
        val expected = digest.digest()
        val buffer = ByteArray(8192)
        return try {
            val source = resolver.openInputStream(uri) ?: return VaultExportResult.UNVERIFIED
            DigestInputStream(source, digest).use { input ->
                while (input.read(buffer) != -1) { /* Verify the complete document. */ }
            }
            if (MessageDigest.isEqual(expected, digest.digest())) VaultExportResult.VERIFIED else VaultExportResult.FAILED
        } catch (_: java.io.IOException) {
            VaultExportResult.UNVERIFIED
        } catch (_: SecurityException) {
            VaultExportResult.UNVERIFIED
        } finally {
            buffer.fill(0)
        }
    }

    private fun writeText(out: OutputStream, entries: List<VaultSecret>) {
        val writer = out.bufferedWriter(Charsets.UTF_8)
        writer.appendLine("Secret vault · ${entries.size} entries")
        entries.forEachIndexed { index, entry ->
            writer.appendLine().appendLine("----- Entry ${index + 1} -----")
            writer.appendLine("Name: ${entry.name}")
            writer.appendLine("Type: ${entry.kind.label}")
            writer.appendLine("Pinned: ${entry.pinned}")
            writer.appendLine("Website: ${entry.website}")
            entry.fields.forEach {
                writer.appendLine("${it.label}: ${it.value}")
                if (it.website.isNotEmpty()) writer.appendLine("  Field website: ${it.website}")
                if (it.notes.isNotEmpty()) writer.appendLine("  Field notes: ${it.notes}")
            }
            writer.appendLine("Notes: ${entry.notes}")
            writer.appendLine("ID: ${entry.id}")
        }
        writer.flush()
    }

    private const val REL = "http://schemas.openxmlformats.org/officeDocument/2006/relationships"
    private const val SHEET = "http://schemas.openxmlformats.org/spreadsheetml/2006/main"
    private const val PACKAGE = "http://schemas.openxmlformats.org/package/2006"
    private const val TYPE = "application/vnd.openxmlformats-officedocument.spreadsheetml"
    private val escapeSequence = Regex("_[xX][0-9a-fA-F]{4}_")

    // Literal inline strings keep leading zeros, long numbers and formula-like passwords intact.
    private fun Writer.cell(value: String) {
        append("""<c t="inlineStr"><is><t xml:space="preserve">""")
        value.forEachIndexed { i, char ->
            when {
                char == '&' -> append("&amp;")
                char == '<' -> append("&lt;")
                char == '>' -> append("&gt;")
                char == '\r' -> append("&#13;")
                char == '_' && escapeSequence.matchesAt(value, i) -> append("_x005F_")
                char < ' ' && char != '\n' && char != '\t' || char == '\ufffe' || char == '\uffff' ->
                    append("_x").append(char.code.toString(16).padStart(4, '0')).append('_')
                else -> append(char)
            }
        }
        append("</t></is></c>")
    }

    private fun writeWorkbook(out: OutputStream, entries: List<VaultSecret>) {
        ZipOutputStream(out.buffered()).use { zip ->
            val xml = zip.bufferedWriter(Charsets.UTF_8)
            fun part(path: String, content: Writer.() -> Unit) {
                zip.putNextEntry(ZipEntry(path))
                xml.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
                xml.content()
                xml.flush()
                zip.closeEntry()
            }
            part("[Content_Types].xml") {
                append("""<Types xmlns="$PACKAGE/content-types">
                    <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
                    <Default Extension="xml" ContentType="application/xml"/>
                    <Override PartName="/xl/workbook.xml" ContentType="$TYPE.sheet.main+xml"/>
                    <Override PartName="/xl/worksheets/sheet1.xml" ContentType="$TYPE.worksheet+xml"/>
                </Types>""")
            }
            part("_rels/.rels") {
                append("""<Relationships xmlns="$PACKAGE/relationships"><Relationship Id="rId1" Type="$REL/officeDocument" Target="xl/workbook.xml"/></Relationships>""")
            }
            part("xl/workbook.xml") {
                append("""<workbook xmlns="$SHEET" xmlns:r="$REL"><sheets><sheet name="Secrets" sheetId="1" r:id="rId1"/></sheets></workbook>""")
            }
            part("xl/_rels/workbook.xml.rels") {
                append("""<Relationships xmlns="$PACKAGE/relationships"><Relationship Id="rId1" Type="$REL/worksheet" Target="worksheets/sheet1.xml"/></Relationships>""")
            }
            part("xl/worksheets/sheet1.xml") {
                append("""<worksheet xmlns="$SHEET"><sheetViews><sheetView workbookViewId="0"><pane ySplit="1" topLeftCell="A2" activePane="bottomLeft" state="frozen"/></sheetView></sheetViews><cols>""")
                listOf(26, 14, 24, 42, 36, 48, 12, 38, 36, 48).forEachIndexed { i, width ->
                    val col = i + 1
                    append("""<col min="$col" max="$col" width="$width" customWidth="1"/>""")
                }
                append("</cols><sheetData>")
                var count = 0
                fun row(vararg cells: String) {
                    count++
                    require(count <= 1048576)
                    append("""<row r="$count">""")
                    cells.forEach { cell(it) }
                    append("</row>")
                }
                row("Name", "Type", "Field", "Value", "Website", "Notes", "Pinned", "Entry ID", "Field website", "Field notes")
                entries.forEach { entry ->
                    entry.fields.forEach { field ->
                        row(entry.name, entry.kind.label, field.label, field.value, entry.website,
                            entry.notes, entry.pinned.toString(), entry.id, field.website, field.notes)
                    }
                }
                append("""</sheetData><autoFilter ref="A1:J$count"/></worksheet>""")
            }
        }
    }
}
