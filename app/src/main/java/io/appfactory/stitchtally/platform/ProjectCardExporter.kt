package io.appfactory.stitchtally.platform

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import io.appfactory.stitchtally.domain.engine.ProjectBackupSerializer
import io.appfactory.stitchtally.domain.engine.StitchTallyBackupPayload
import io.appfactory.stitchtally.domain.model.CounterProject
import io.appfactory.stitchtally.domain.model.LinkedCounter
import io.appfactory.stitchtally.domain.model.RowMilestoneNote
import io.appfactory.stitchtally.domain.model.YarnSkein
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Exports Printable Project Card PDFs and JSON full backups to app cache and launches
 * Android Share Sheet via FileProvider (zero storage permission required).
 */
object ProjectCardExporter {
    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_LEFT = 42f
    private const val LINE_HEIGHT = 18f

    suspend fun exportJsonBackup(context: Context, payload: StitchTallyBackupPayload): Result<File> =
        withContext(Dispatchers.IO) {
            runCatching {
                val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
                val file = File(exportDir, "stitchtally-backup.json")
                file.writeText(ProjectBackupSerializer.encodeBackup(payload), Charsets.UTF_8)
                file
            }
        }

    suspend fun exportPrintableProjectCardPdf(
        context: Context,
        project: CounterProject,
        counters: List<LinkedCounter>,
        milestones: List<RowMilestoneNote>,
        allocatedYarn: List<YarnSkein>,
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val cardText =
                ProjectBackupSerializer.formatPrintableProjectCard(
                    project = project,
                    counters = counters,
                    milestones = milestones,
                    allocatedYarn = allocatedYarn,
                )
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val safeTitle =
                project.title
                    .lowercase()
                    .replace(Regex("[^a-z0-9]+"), "-")
                    .trim('-')
            val file = File(exportDir, "stitchtally-${safeTitle.ifBlank { "project" }}-card.pdf")

            val document = PdfDocument()
            try {
                val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
                val page = document.startPage(pageInfo)
                val canvas = page.canvas

                val bgPaint = Paint().apply { color = Color.parseColor("#FBF7F2") }
                canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), PAGE_HEIGHT.toFloat(), bgPaint)

                val titlePaint =
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#BE185D")
                        textSize = 18f
                        typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
                    }
                val bodyPaint =
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#231D1A")
                        textSize = 11.5f
                        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
                    }

                var y = 54f
                cardText.lines().forEachIndexed { idx, line ->
                    if (y < PAGE_HEIGHT - 36f) {
                        val paint = if (idx == 0) titlePaint else bodyPaint
                        canvas.drawText(line.take(88), MARGIN_LEFT, y, paint)
                        y += if (idx == 0) 26f else LINE_HEIGHT
                    }
                }

                document.finishPage(page)
                FileOutputStream(file).use { out -> document.writeTo(out) }
                file
            } finally {
                document.close()
            }
        }
    }

    suspend fun clearExportCache(context: Context): Int = withContext(Dispatchers.IO) {
        val exportDir = File(context.cacheDir, "exports")
        if (!exportDir.exists()) {
            0
        } else {
            val files = exportDir.listFiles().orEmpty()
            var removed = 0
            files.forEach { file ->
                if (file.delete()) removed += 1
            }
            removed
        }
    }

    fun buildShareIntent(context: Context, file: File, mimeType: String, title: String): Intent {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val sendIntent =
            Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, title)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        return Intent.createChooser(sendIntent, title).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
}
