package com.sakuhadir.export

import com.sakuhadir.data.DetailAbsensiRow
import com.sakuhadir.data.RekapMuridRow
import java.io.OutputStream
import java.nio.charset.StandardCharsets
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object XlsxWriter {

    private const val XML_HEADER = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"

    fun write(
        outputStream: OutputStream,
        detail: List<DetailAbsensiRow>,
        rekap: List<RekapMuridRow>
    ) {
        ZipOutputStream(outputStream).use { zip ->
            writeEntry(zip, "[Content_Types].xml", contentTypesXml())
            writeEntry(zip, "_rels/.rels", rootRelsXml())
            writeEntry(zip, "xl/workbook.xml", workbookXml())
            writeEntry(zip, "xl/_rels/workbook.xml.rels", workbookRelsXml())
            writeEntry(zip, "xl/styles.xml", stylesXml())
            writeEntry(zip, "xl/worksheets/sheet1.xml", buildDetailSheetXml(detail))
            writeEntry(zip, "xl/worksheets/sheet2.xml", buildRekapSheetXml(rekap))
        }
    }

    private fun writeEntry(zip: ZipOutputStream, name: String, content: String) {
        zip.putNextEntry(ZipEntry(name))
        zip.write(content.toByteArray(StandardCharsets.UTF_8))
        zip.closeEntry()
    }

    private fun contentTypesXml(): String = buildString {
        appendLine(XML_HEADER)
        appendLine("<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">")
        appendLine("  <Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>")
        appendLine("  <Default Extension=\"xml\" ContentType=\"application/xml\"/>")
        appendLine("  <Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/>")
        appendLine("  <Override PartName=\"/xl/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml\"/>")
        appendLine("  <Override PartName=\"/xl/worksheets/sheet1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>")
        appendLine("  <Override PartName=\"/xl/worksheets/sheet2.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>")
        append("</Types>")
    }

    private fun rootRelsXml(): String = buildString {
        appendLine(XML_HEADER)
        appendLine("<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">")
        appendLine("  <Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"xl/workbook.xml\"/>")
        append("</Relationships>")
    }

    private fun workbookXml(): String = buildString {
        appendLine(XML_HEADER)
        appendLine("<workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\">")
        appendLine("  <sheets>")
        appendLine("    <sheet name=\"Detail\" sheetId=\"1\" r:id=\"rId1\"/>")
        appendLine("    <sheet name=\"Rekap\" sheetId=\"2\" r:id=\"rId2\"/>")
        appendLine("  </sheets>")
        append("</workbook>")
    }

    private fun workbookRelsXml(): String = buildString {
        appendLine(XML_HEADER)
        appendLine("<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">")
        appendLine("  <Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet1.xml\"/>")
        appendLine("  <Relationship Id=\"rId2\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet2.xml\"/>")
        appendLine("  <Relationship Id=\"rId3\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles\" Target=\"styles.xml\"/>")
        append("</Relationships>")
    }

    private fun stylesXml(): String = buildString {
        appendLine(XML_HEADER)
        appendLine("<styleSheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">")
        appendLine("  <fonts count=\"2\">")
        appendLine("    <font><sz val=\"11\"/><name val=\"Calibri\"/></font>")
        appendLine("    <font><b/><sz val=\"11\"/><name val=\"Calibri\"/></font>")
        appendLine("  </fonts>")
        appendLine("  <fills count=\"2\">")
        appendLine("    <fill><patternFill patternType=\"none\"/></fill>")
        appendLine("    <fill><patternFill patternType=\"gray125\"/></fill>")
        appendLine("  </fills>")
        appendLine("  <borders count=\"1\">")
        appendLine("    <border><left/><right/><top/><bottom/><diagonal/></border>")
        appendLine("  </borders>")
        appendLine("  <cellStyleXfs count=\"1\">")
        appendLine("    <xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\"/>")
        appendLine("  </cellStyleXfs>")
        appendLine("  <cellXfs count=\"2\">")
        appendLine("    <xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\"/>")
        appendLine("    <xf numFmtId=\"0\" fontId=\"1\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyFont=\"1\"/>")
        appendLine("  </cellXfs>")
        append("</styleSheet>")
    }

    private fun buildDetailSheetXml(detail: List<DetailAbsensiRow>): String {
        val headers = listOf("Tanggal", "Nama", "Status", "Jam", "Keterangan")
        val maxWidths = IntArray(5) { headers[it].length }
        for (row in detail) {
            maxWidths[0] = maxOf(maxWidths[0], row.tanggal.length)
            maxWidths[1] = maxOf(maxWidths[1], row.nama.length)
            maxWidths[2] = maxOf(maxWidths[2], row.status.length)
            maxWidths[3] = maxOf(maxWidths[3], row.jam.length)
            maxWidths[4] = maxOf(maxWidths[4], row.keterangan.length)
        }
        val colWidths = listOf(
            (maxWidths[0] + 3).coerceIn(12, 16),
            (maxWidths[1] + 4).coerceIn(18, 40),
            (maxWidths[2] + 3).coerceIn(10, 16),
            (maxWidths[3] + 3).coerceIn(10, 14),
            (maxWidths[4] + 4).coerceIn(16, 48)
        )

        return buildString {
            appendLine(XML_HEADER)
            appendLine("<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">")
            appendCols(this, colWidths)
            appendLine("  <sheetData>")
            appendHeaderRow(this, 1, headers)
            detail.forEachIndexed { index, item ->
                val rowNum = index + 2
                appendLine("    <row r=\"$rowNum\">")
                appendInlineStrCell(this, 0, rowNum, item.tanggal)
                appendInlineStrCell(this, 1, rowNum, item.nama)
                appendInlineStrCell(this, 2, rowNum, item.status)
                appendInlineStrCell(this, 3, rowNum, item.jam)
                appendInlineStrCell(this, 4, rowNum, item.keterangan)
                appendLine("    </row>")
            }
            appendLine("  </sheetData>")
            append("</worksheet>")
        }
    }

    private fun buildRekapSheetXml(rekap: List<RekapMuridRow>): String {
        val headers = listOf("Nama", "Hadir", "Sakit", "Izin", "Alfa")
        var maxNama = headers[0].length
        for (row in rekap) {
            maxNama = maxOf(maxNama, row.nama.length)
        }
        val colWidths = listOf(
            (maxNama + 4).coerceIn(20, 42),
            10,
            10,
            10,
            10
        )

        return buildString {
            appendLine(XML_HEADER)
            appendLine("<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">")
            appendCols(this, colWidths)
            appendLine("  <sheetData>")
            appendHeaderRow(this, 1, headers)
            rekap.forEachIndexed { index, item ->
                val rowNum = index + 2
                appendLine("    <row r=\"$rowNum\">")
                appendInlineStrCell(this, 0, rowNum, item.nama)
                appendNumericCell(this, 1, rowNum, item.hadir)
                appendNumericCell(this, 2, rowNum, item.sakit)
                appendNumericCell(this, 3, rowNum, item.izin)
                appendNumericCell(this, 4, rowNum, item.alfa)
                appendLine("    </row>")
            }
            appendLine("  </sheetData>")
            append("</worksheet>")
        }
    }

    private fun appendCols(sb: StringBuilder, widths: List<Int>) {
        sb.appendLine("  <cols>")
        widths.forEachIndexed { index, width ->
            val col = index + 1
            sb.appendLine("    <col min=\"$col\" max=\"$col\" width=\"$width\" customWidth=\"1\"/>")
        }
        sb.appendLine("  </cols>")
    }

    private fun appendHeaderRow(sb: StringBuilder, rowNum: Int, headers: List<String>) {
        sb.appendLine("    <row r=\"$rowNum\">")
        headers.forEachIndexed { colIndex, title ->
            appendInlineStrCell(sb, colIndex, rowNum, title, styleIndex = 1)
        }
        sb.appendLine("    </row>")
    }

    private fun appendInlineStrCell(
        sb: StringBuilder,
        colIndex: Int,
        rowNum: Int,
        value: String,
        styleIndex: Int = 0
    ) {
        val ref = "${colName(colIndex)}$rowNum"
        val escaped = escapeXml(sanitizeXmlText(value))
        sb.append("      <c r=\"$ref\" s=\"$styleIndex\" t=\"inlineStr\"><is><t xml:space=\"preserve\">")
        sb.append(escaped)
        sb.appendLine("</t></is></c>")
    }

    private fun appendNumericCell(
        sb: StringBuilder,
        colIndex: Int,
        rowNum: Int,
        value: Int,
        styleIndex: Int = 0
    ) {
        val ref = "${colName(colIndex)}$rowNum"
        sb.appendLine("      <c r=\"$ref\" s=\"$styleIndex\" t=\"n\"><v>$value</v></c>")
    }

    private fun colName(index: Int): String {
        var n = index
        val sb = StringBuilder()
        while (n >= 0) {
            sb.append(('A' + (n % 26)))
            n = (n / 26) - 1
        }
        return sb.reverse().toString()
    }

    internal fun sanitizeXmlText(input: String): String {
        if (input.isEmpty()) return input
        val sb = StringBuilder(input.length)
        var i = 0
        while (i < input.length) {
            val codePoint = input.codePointAt(i)
            val charCount = Character.charCount(codePoint)
            val isValidXmlChar =
                codePoint == 0x9 ||
                    codePoint == 0xA ||
                    codePoint == 0xD ||
                    (codePoint in 0x20..0xD7FF) ||
                    (codePoint in 0xE000..0xFFFD) ||
                    (codePoint in 0x10000..0x10FFFF)
            if (isValidXmlChar && codePoint != 0x7F) {
                sb.appendCodePoint(codePoint)
            }
            i += charCount
        }
        return sb.toString()
    }

    internal fun escapeXml(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                '&' -> sb.append("&amp;")
                '<' -> sb.append("&lt;")
                '>' -> sb.append("&gt;")
                '"' -> sb.append("&quot;")
                '\'' -> sb.append("&apos;")
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }
}
