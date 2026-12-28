package com.campaignhq.app.export

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import com.campaignhq.app.data.Campaigner
import com.campaignhq.app.data.SupporterExportRow
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Turns the data collected offline into human-readable files:
 * CSV (opens directly in Excel / Google Sheets), TXT, and PDF.
 * Nothing here ever writes the raw .db file — that file never leaves the device.
 */
class ExportManager(private val context: Context) {

    private val timestampFormat = SimpleDateFormat("yyyy-MM-dd_HHmm", Locale.getDefault())
    private val displayFormat = SimpleDateFormat("dd MMM yyyy, h:mm a", Locale.getDefault())

    private fun exportDir(): File =
        File(context.getExternalFilesDir(null), "exports").apply { mkdirs() }

    private fun csvEscape(value: String): String {
        val needsQuotes = value.contains(",") || value.contains("\"") || value.contains("\n")
        val escaped = value.replace("\"", "\"\"")
        return if (needsQuotes) "\"$escaped\"" else escaped
    }

    /** Campaigners as CSV — opens straight into Excel / Sheets. */
    fun exportCampaignersCsv(campaigners: List<Campaigner>): File {
        val file = File(exportDir(), "campaigners_${timestampFormat.format(Date())}.csv")
        file.bufferedWriter().use { w ->
            w.write("CampaignerId,First Name,Last Name,Phone,District,LLG,Ward,Registered On\n")
            campaigners.forEach { c ->
                w.write(
                    listOf(
                        c.campaignerId.toString(),
                        c.firstName, c.lastName, c.phone,
                        c.district, c.llg, c.ward,
                        displayFormat.format(Date(c.createdAt))
                    ).joinToString(",") { csvEscape(it) } + "\n"
                )
            }
        }
        return file
    }

    /** Supporter/need records as CSV, joined with the campaigner who collected them. */
    fun exportSupportersCsv(rows: List<SupporterExportRow>): File {
        val file = File(exportDir(), "supporters_${timestampFormat.format(Date())}.csv")
        file.bufferedWriter().use { w ->
            w.write("InfoId,First Name,Last Name,Personal Need,Ward Need,Campaigner,District,LLG,Ward,Collected On\n")
            rows.forEach { r ->
                w.write(
                    listOf(
                        r.infoId.toString(),
                        r.supporterFirstName, r.supporterLastName,
                        r.personalNeed, r.wardNeed,
                        r.campaignerName, r.district, r.llg, r.ward,
                        displayFormat.format(Date(r.createdAt))
                    ).joinToString(",") { csvEscape(it) } + "\n"
                )
            }
        }
        return file
    }

    /** A plain-text summary, readable on any phone or computer with no app at all. */
    fun exportSummaryTxt(campaigners: List<Campaigner>, rows: List<SupporterExportRow>): File {
        val file = File(exportDir(), "summary_${timestampFormat.format(Date())}.txt")
        file.bufferedWriter().use { w ->
            w.write("CAMPAIGNHQ DATA SUMMARY\n")
            w.write("Generated: ${displayFormat.format(Date())}\n")
            w.write("=".repeat(50) + "\n\n")
            w.write("Campaigners registered: ${campaigners.size}\n")
            w.write("Supporter/need records collected: ${rows.size}\n\n")

            w.write("CAMPAIGNERS\n")
            w.write("-".repeat(50) + "\n")
            campaigners.forEach { c ->
                w.write("${c.firstName} ${c.lastName} | ${c.phone} | ${c.district} / ${c.llg} / ${c.ward}\n")
            }

            w.write("\nSUPPORTER NEEDS\n")
            w.write("-".repeat(50) + "\n")
            rows.forEach { r ->
                w.write("${r.supporterFirstName} ${r.supporterLastName} (${r.ward}) — personal: ${r.personalNeed}; ward: ${r.wardNeed} — collected by ${r.campaignerName}\n")
            }
        }
        return file
    }

    /** A simple formatted PDF report, built with Android's built-in PdfDocument (no external library). */
    fun exportReportPdf(campaigners: List<Campaigner>, rows: List<SupporterExportRow>): File {
        val pageWidth = 595 // A4 at 72dpi
        val pageHeight = 842
        val margin = 36f
        val document = PdfDocument()

        val titlePaint = Paint().apply { textSize = 18f; isFakeBoldText = true }
        val headerPaint = Paint().apply { textSize = 13f; isFakeBoldText = true; color = 0xFFCE1126.toInt() }
        val bodyPaint = Paint().apply { textSize = 11f }
        val mutedPaint = Paint().apply { textSize = 9f; color = 0xFF777777.toInt() }

        var pageNumber = 1
        var page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        var canvas: Canvas = page.canvas
        var y = margin + 10f

        fun newPageIfNeeded(linesNeeded: Int = 1) {
            if (y + linesNeeded * 16f > pageHeight - margin) {
                document.finishPage(page)
                pageNumber++
                page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                canvas = page.canvas
                y = margin
            }
        }

        canvas.drawText("Time for Change — Field Data Report", margin, y, titlePaint); y += 22f
        canvas.drawText("Generated ${displayFormat.format(Date())}", margin, y, mutedPaint); y += 20f

        canvas.drawText("Campaigners (${campaigners.size})", margin, y, headerPaint); y += 18f
        campaigners.forEach { c ->
            newPageIfNeeded()
            canvas.drawText(
                "${c.firstName} ${c.lastName} — ${c.phone} — ${c.district}/${c.llg}/${c.ward}",
                margin, y, bodyPaint
            )
            y += 15f
        }
        y += 10f

        newPageIfNeeded(2)
        canvas.drawText("Supporter Needs (${rows.size})", margin, y, headerPaint); y += 18f
        rows.forEach { r ->
            newPageIfNeeded(2)
            canvas.drawText("${r.supporterFirstName} ${r.supporterLastName}  (${r.ward})", margin, y, bodyPaint)
            y += 13f
            canvas.drawText(
                "  Personal need: ${r.personalNeed}   Ward need: ${r.wardNeed}   — by ${r.campaignerName}",
                margin, y, mutedPaint
            )
            y += 16f
        }

        document.finishPage(page)

        val file = File(exportDir(), "report_${timestampFormat.format(Date())}.pdf")
        FileOutputStream(file).use { document.writeTo(it) }
        document.close()
        return file
    }

    /** Generates all three readable formats in one go, ready for sync or manual sharing. */
    fun exportAll(campaigners: List<Campaigner>, rows: List<SupporterExportRow>): List<File> = listOf(
        exportCampaignersCsv(campaigners),
        exportSupportersCsv(rows),
        exportSummaryTxt(campaigners, rows),
        exportReportPdf(campaigners, rows)
    )
}
