package com.sakuhadir.export

import com.sakuhadir.data.DetailAbsensiRow
import com.sakuhadir.data.RekapMuridRow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory

class XlsxWriterTest {

    @Test
    fun writeXlsx_createsWellFormedZipWithTwoSheets() {
        val tempFile = File.createTempFile("absensi_test_", ".xlsx")
        try {
            val detail = listOf(
                DetailAbsensiRow(
                    tanggal = "2026-12-05",
                    muridId = 1L,
                    nama = "Ani & Budi <Test>",
                    status = "Hadir",
                    jam = "07:15:00",
                    keterangan = ""
                ),
                DetailAbsensiRow(
                    tanggal = "2026-12-05",
                    muridId = 2L,
                    nama = "Citra \"Dewi\" 'S'",
                    status = "Sakit",
                    jam = "07:20:00",
                    keterangan = "Demam\u0000\u0007\u001F ringan"
                )
            )
            val rekap = listOf(
                RekapMuridRow(muridId = 1L, nama = "Ani & Budi <Test>", hadir = 1, sakit = 0, izin = 0, alfa = 0),
                RekapMuridRow(muridId = 2L, nama = "Citra \"Dewi\" 'S'", hadir = 0, sakit = 1, izin = 0, alfa = 0)
            )

            FileOutputStream(tempFile).use { fos ->
                XlsxWriter.write(fos, detail, rekap)
            }

            assertTrue("Temp xlsx should be non-empty", tempFile.length() > 0L)

            val entries = linkedMapOf<String, ByteArray>()
            ZipInputStream(tempFile.inputStream()).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    entries[entry.name] = zis.readBytes()
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }

            val expectedParts = listOf(
                "[Content_Types].xml",
                "_rels/.rels",
                "xl/workbook.xml",
                "xl/_rels/workbook.xml.rels",
                "xl/styles.xml",
                "xl/worksheets/sheet1.xml",
                "xl/worksheets/sheet2.xml"
            )
            for (part in expectedParts) {
                assertTrue("Missing zip part: $part", entries.containsKey(part))
            }

            val factory = DocumentBuilderFactory.newInstance().apply {
                isNamespaceAware = true
            }
            val parsedDocs = entries.mapValues { (name, bytes) ->
                val builder = factory.newDocumentBuilder()
                builder.parse(ByteArrayInputStream(bytes)).also {
                    assertTrue("Parsed document $name should have element", it.documentElement != null)
                }
            }

            val workbookDoc = parsedDocs.getValue("xl/workbook.xml")
            val sheetNodes = workbookDoc.getElementsByTagName("sheet")
            assertEquals(2, sheetNodes.length)
            assertEquals("Detail", sheetNodes.item(0).attributes.getNamedItem("name").nodeValue)
            assertEquals("Rekap", sheetNodes.item(1).attributes.getNamedItem("name").nodeValue)

            val sheet1Xml = String(entries.getValue("xl/worksheets/sheet1.xml"), Charsets.UTF_8)
            assertTrue(sheet1Xml.contains("Ani &amp; Budi &lt;Test&gt;"))
            assertTrue(sheet1Xml.contains("Demam ringan"))
        } finally {
            tempFile.delete()
        }
    }
}
