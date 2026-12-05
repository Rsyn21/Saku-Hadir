package com.sakuhadir.export

import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.sakuhadir.Config
import com.sakuhadir.data.DetailAbsensiRow
import com.sakuhadir.data.RekapMuridRow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.time.YearMonth
import java.time.format.DateTimeFormatter

object ExportHelper {

    private const val XLSX_MIME =
        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"

    private val yearMonthFormatter = DateTimeFormatter.ofPattern("yyyy-MM")

    suspend fun writeXlsx(
        context: Context,
        namaKelas: String,
        yearMonth: YearMonth,
        detail: List<DetailAbsensiRow>,
        rekap: List<RekapMuridRow>
    ): File = withContext(Dispatchers.IO) {
        val exportDir = File(context.cacheDir, "export")
        if (!exportDir.exists()) {
            exportDir.mkdirs()
        }
        val safeBase = sanitizeFileSegment(Config.namaFile, fallback = "SakuHadir")
        val safeKelas = sanitizeFileSegment(namaKelas, fallback = "Kelas")
        val fileName = "${safeBase}_${safeKelas}_${yearMonth.format(yearMonthFormatter)}.xlsx"
        val outFile = File(exportDir, fileName)
        FileOutputStream(outFile).use { fos ->
            XlsxWriter.write(fos, detail, rekap)
        }
        outFile
    }

    private fun sanitizeFileSegment(raw: String, fallback: String): String =
        raw.trim()
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .replace(Regex("_+"), "_")
            .trim('_')
            .ifEmpty { fallback }

    fun shareXlsx(context: Context, file: File, namaKelas: String, yearMonth: YearMonth) {
        val authority = "${context.packageName}.fileprovider"
        val uri = FileProvider.getUriForFile(context, authority, file)
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = XLSX_MIME
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(
                Intent.EXTRA_SUBJECT,
                "${Config.namaFile} $namaKelas ${yearMonth.format(yearMonthFormatter)}"
            )
            clipData = ClipData.newUri(context.contentResolver, file.name, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(sendIntent, "Bagikan ${file.name}").apply {
            if (context !is android.app.Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        context.startActivity(chooser)
    }
}
