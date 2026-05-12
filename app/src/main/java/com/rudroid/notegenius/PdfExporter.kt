package com.rudroid.notegenius

import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.rudroid.notegenius.data.local.NoteEntity
import java.io.File

class PdfExporter(
    private val context: Context
) {
    fun export(note: NoteEntity): File {
        val document = PdfDocument()

        val pageInfo = PdfDocument.PageInfo
            .Builder(595, 842, 1)
            .create()

        val page = document.startPage(pageInfo)
        val canvas = page.canvas

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 22f
            isFakeBoldText = true
        }

        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 13f
        }

        canvas.drawText(
            note.title.ifBlank { "Untitled note" },
            40f,
            56f,
            titlePaint
        )

        var y = 92f

        wrap(note.content).forEach { line ->
            if (y < 790f) {
                canvas.drawText(line, 40f, y, bodyPaint)
                y += 20f
            }
        }

        if (note.summary.isNotBlank() && y < 760f) {
            y += 20f
            canvas.drawText("Summary", 40f, y, titlePaint)
            y += 28f

            wrap(note.summary).forEach { line ->
                if (y < 790f) {
                    canvas.drawText(line, 40f, y, bodyPaint)
                    y += 20f
                }
            }
        }

        document.finishPage(page)

        val dir = File(context.cacheDir, "exports").apply {
            mkdirs()
        }

        val file = File(
            dir,
            "${note.title.ifBlank { "note" }.sanitizeFileName()}-${note.noteId}.pdf"
        )

        file.outputStream().use { output ->
            document.writeTo(output)
        }

        document.close()

        return file
    }

    fun shareIntent(file: File): Intent {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )

        return Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    private fun wrap(
        text: String,
        max: Int = 78
    ): List<String> {
        return text.lines().flatMap { line ->
            line.chunked(max).ifEmpty {
                listOf("")
            }
        }
    }

    private fun String.sanitizeFileName(): String {
        return replace(Regex("[^a-zA-Z0-9._-]"), "_")
            .take(48)
    }
}
