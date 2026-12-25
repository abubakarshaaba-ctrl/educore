package ng.educore.app.core.utils

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.widget.Toast
import androidx.core.content.FileProvider
import ng.educore.app.core.model.InvoiceRecord
import ng.educore.app.core.model.PaymentTransactionRecord
import ng.educore.app.core.model.ScoreRecord
import ng.educore.app.ui.formatNairaExact
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PdfExportHelper {
    private val NAVY = Color.parseColor("#0B1F44")
    private val NAVY_SOFT = Color.parseColor("#1D3B6E")
    private val GOLD = Color.parseColor("#D4A017")
    private val INK = Color.parseColor("#1A2233")
    private val MUTED = Color.parseColor("#5C6B82")
    private val LINE = Color.parseColor("#DCE3EE")
    private val ROW_ALT = Color.parseColor("#F4F7FB")
    private val SUCCESS = Color.parseColor("#15803D")
    private val DANGER = Color.parseColor("#B91C1C")

    private const val PAGE_WIDTH = 595 // A4 pt
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 36f

    fun shareReportCardPdf(
        context: Context,
        schoolName: String,
        termSession: String,
        studentName: String,
        studentNumber: String,
        className: String,
        scores: List<ScoreRecord>,
        attendanceRate: Double?,
    ) {
        if (scores.isEmpty()) {
            Toast.makeText(context, "No published scores to export yet.", Toast.LENGTH_SHORT).show()
            return
        }
        runCatching {
            val doc = PdfDocument()
            var pageNumber = 1
            var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
            var canvas = page.canvas

            var y = drawHeader(
                canvas = canvas,
                schoolName = schoolName.ifBlank { "EduCoreNG School" },
                subtitle = "OFFICIAL STUDENT REPORT CARD",
                meta = termSession.ifBlank { "Academic Record" },
            )

            // Student summary strip
            val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ROW_ALT }
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = LINE
                style = Paint.Style.STROKE
                strokeWidth = 1f
            }
            canvas.drawRoundRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 66f, 8f, 8f, cardPaint)
            canvas.drawRoundRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 66f, 8f, 8f, borderPaint)

            val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = MUTED; textSize = 9f }
            val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = INK
                textSize = 11.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }

            canvas.drawText("STUDENT NAME", MARGIN + 14f, y + 20f, labelPaint)
            canvas.drawText(studentName.ifBlank { "Student" }.take(34), MARGIN + 14f, y + 36f, valPaint)
            if (studentNumber.isNotBlank()) {
                canvas.drawText("ID: $studentNumber", MARGIN + 14f, y + 52f, labelPaint)
            }

            canvas.drawText("CLASS", PAGE_WIDTH * 0.56f, y + 20f, labelPaint)
            canvas.drawText(className.ifBlank { "—" }, PAGE_WIDTH * 0.56f, y + 36f, valPaint)

            val avg = scores.map { it.total }.average()
            canvas.drawText("AVERAGE", PAGE_WIDTH * 0.78f, y + 20f, labelPaint)
            canvas.drawText(String.format(Locale.US, "%.1f%%", avg), PAGE_WIDTH * 0.78f, y + 36f, valPaint)
            if (attendanceRate != null && attendanceRate > 0) {
                canvas.drawText(
                    "Attendance: ${attendanceRate.toInt()}%",
                    PAGE_WIDTH * 0.78f,
                    y + 52f,
                    labelPaint,
                )
            }

            y += 86f

            // Table header
            val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = NAVY }
            val thText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 9.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val rowText = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; textSize = 9.5f }
            val rowBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = NAVY
                textSize = 9.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }

            fun drawTableHeader(top: Float): Float {
                canvas.drawRect(MARGIN, top, PAGE_WIDTH - MARGIN, top + 24f, headerPaint)
                canvas.drawText("SUBJECT", MARGIN + 10f, top + 15.5f, thText)
                canvas.drawText("CA1", MARGIN + 235f, top + 15.5f, thText)
                canvas.drawText("CA2", MARGIN + 280f, top + 15.5f, thText)
                canvas.drawText("EXAM", MARGIN + 325f, top + 15.5f, thText)
                canvas.drawText("TOTAL", MARGIN + 375f, top + 15.5f, thText)
                canvas.drawText("GRADE", MARGIN + 430f, top + 15.5f, thText)
                canvas.drawText("REMARK", MARGIN + 475f, top + 15.5f, thText)
                return top + 24f
            }

            y = drawTableHeader(y)
            val linePaint = Paint().apply { color = LINE; strokeWidth = 0.7f }

            scores.forEachIndexed { idx, s ->
                if (y > PAGE_HEIGHT - 90f) {
                    drawFooter(canvas, pageNumber)
                    doc.finishPage(page)
                    pageNumber++
                    page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                    canvas = page.canvas
                    y = MARGIN + 12f
                    y = drawTableHeader(y)
                }
                if (idx % 2 == 1) {
                    canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 23f, cardPaint)
                }
                canvas.drawText(s.subject.take(30), MARGIN + 10f, y + 15f, rowText)
                canvas.drawText(s.ca1.toString(), MARGIN + 235f, y + 15f, rowText)
                canvas.drawText(s.ca2.toString(), MARGIN + 280f, y + 15f, rowText)
                canvas.drawText(s.exam.toString(), MARGIN + 325f, y + 15f, rowText)
                canvas.drawText(s.total.toString(), MARGIN + 375f, y + 15f, rowBold)
                val gradePaint = Paint(rowBold).apply {
                    color = if (s.grade.is_pass_grade) SUCCESS else DANGER
                }
                canvas.drawText(s.grade.grade_letter.ifBlank { "—" }, MARGIN + 430f, y + 15f, gradePaint)
                canvas.drawText(s.grade.remark.take(12).ifBlank { "—" }, MARGIN + 475f, y + 15f, rowText)
                y += 23f
                canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
            }

            // Summary strip
            y += 18f
            val passed = scores.count { it.grade.is_pass_grade }
            canvas.drawRoundRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 38f, 6f, 6f, cardPaint)
            canvas.drawText(
                "Subjects: ${scores.size}   |   Passed: $passed   |   Overall Average: ${String.format(Locale.US, "%.1f%%", avg)}",
                MARGIN + 14f,
                y + 23f,
                rowBold,
            )

            drawFooter(canvas, pageNumber)
            doc.finishPage(page)

            val fileName = "EduCoreNG_Report_${sanitize(studentName)}.pdf"
            val file = writePdfToCache(context, fileName, doc)
            doc.close()
            sharePdfFile(context, file, "$studentName Report Card", "Share Report Card")
        }.onFailure {
            Toast.makeText(context, "Could not generate PDF: ${it.message}", Toast.LENGTH_LONG).show()
        }
    }

    fun shareFeeReceiptPdf(
        context: Context,
        schoolName: String,
        invoice: InvoiceRecord,
        transactions: List<PaymentTransactionRecord>,
    ) {
        runCatching {
            val doc = PdfDocument()
            val page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create())
            val canvas = page.canvas

            var y = drawHeader(
                canvas = canvas,
                schoolName = schoolName.ifBlank { "EduCoreNG School" },
                subtitle = "SCHOOL FEE PAYMENT RECEIPT",
                meta = "Ref: ${invoice.ref}",
            )

            val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ROW_ALT }
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = LINE
                style = Paint.Style.STROKE
                strokeWidth = 1f
            }
            val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = MUTED; textSize = 9.5f }
            val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = INK
                textSize = 11.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = NAVY
                textSize = 12f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }

            // Student & invoice info
            canvas.drawRoundRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 90f, 8f, 8f, cardPaint)
            canvas.drawRoundRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 90f, 8f, 8f, borderPaint)

            canvas.drawText("STUDENT", MARGIN + 16f, y + 22f, labelPaint)
            canvas.drawText(invoice.student_name.ifBlank { "Student" }, MARGIN + 16f, y + 38f, valPaint)
            if (invoice.class_name.isNotBlank()) {
                canvas.drawText("Class: ${invoice.class_name}", MARGIN + 16f, y + 56f, labelPaint)
            }
            val termLine = listOf(invoice.term, invoice.session).filter { it.isNotBlank() }.joinToString(" • ")
            if (termLine.isNotBlank()) {
                canvas.drawText(termLine, MARGIN + 16f, y + 73f, labelPaint)
            }

            canvas.drawText("INVOICE STATUS", PAGE_WIDTH * 0.62f, y + 22f, labelPaint)
            val statusPaint = Paint(valPaint).apply {
                color = if (invoice.status.equals("paid", true)) SUCCESS else NAVY_SOFT
            }
            canvas.drawText(invoice.status.uppercase(Locale.US), PAGE_WIDTH * 0.62f, y + 38f, statusPaint)
            if (invoice.due_date.isNotBlank()) {
                canvas.drawText("Due: ${invoice.due_date}", PAGE_WIDTH * 0.62f, y + 56f, labelPaint)
            }

            y += 112f

            // Totals box
            val rowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; textSize = 11f }
            val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = NAVY
                textSize = 12.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val linePaint = Paint().apply { color = LINE; strokeWidth = 0.8f }

            canvas.drawText("FEE BREAKDOWN", MARGIN, y, titlePaint)
            y += 14f
            canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
            y += 26f

            canvas.drawText("Total Billed", MARGIN + 12f, y, rowPaint)
            canvas.drawText(formatNairaExact(invoice.total_amount), PAGE_WIDTH - MARGIN - 130f, y, boldPaint)
            y += 26f
            canvas.drawText("Amount Paid", MARGIN + 12f, y, rowPaint)
            canvas.drawText(formatNairaExact(invoice.amount_paid), PAGE_WIDTH - MARGIN - 130f, y, Paint(boldPaint).apply { color = SUCCESS })
            y += 26f
            canvas.drawLine(MARGIN, y - 10f, PAGE_WIDTH - MARGIN, y - 10f, linePaint)
            y += 6f
            canvas.drawText("Outstanding Balance", MARGIN + 12f, y, boldPaint)
            canvas.drawText(
                formatNairaExact(invoice.outstanding),
                PAGE_WIDTH - MARGIN - 130f,
                y,
                Paint(boldPaint).apply { color = if (invoice.outstanding > 0) DANGER else SUCCESS },
            )
            y += 34f

            val relatedTx = transactions.filter {
                (invoice.id > 0 && it.invoice_id == invoice.id) ||
                    (invoice.ref.isNotBlank() && it.invoice_ref.equals(invoice.ref, true))
            }
            if (relatedTx.isNotEmpty()) {
                canvas.drawText("PAYMENT TRANSACTIONS", MARGIN, y, titlePaint)
                y += 14f
                val headerPaint = Paint().apply { color = NAVY }
                val thText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = 9.5f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 22f, headerPaint)
                canvas.drawText("DATE", MARGIN + 10f, y + 14.5f, thText)
                canvas.drawText("REFERENCE", MARGIN + 120f, y + 14.5f, thText)
                canvas.drawText("CHANNEL", MARGIN + 305f, y + 14.5f, thText)
                canvas.drawText("AMOUNT", MARGIN + 415f, y + 14.5f, thText)
                y += 22f

                val cellText = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; textSize = 9.5f }
                relatedTx.take(12).forEachIndexed { idx, tx ->
                    if (idx % 2 == 1) canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 22f, cardPaint)
                    canvas.drawText(tx.paid_at.take(16).ifBlank { "—" }, MARGIN + 10f, y + 14.5f, cellText)
                    canvas.drawText(tx.reference.take(26).ifBlank { "—" }, MARGIN + 120f, y + 14.5f, cellText)
                    canvas.drawText((tx.channel.ifBlank { tx.gateway }).take(16).ifBlank { "Online" }, MARGIN + 305f, y + 14.5f, cellText)
                    canvas.drawText(formatNairaExact(tx.amount), MARGIN + 415f, y + 14.5f, cellText)
                    y += 22f
                    canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
                }
            }

            drawFooter(canvas, 1)
            doc.finishPage(page)

            val fileName = "EduCoreNG_Receipt_${sanitize(invoice.ref)}.pdf"
            val file = writePdfToCache(context, fileName, doc)
            doc.close()
            sharePdfFile(context, file, "Fee Receipt ${invoice.ref}", "Share Fee Receipt")
        }.onFailure {
            Toast.makeText(context, "Could not generate receipt: ${it.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun drawHeader(
        canvas: android.graphics.Canvas,
        schoolName: String,
        subtitle: String,
        meta: String,
    ): Float {
        val bannerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = NAVY }
        val goldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = GOLD }
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 106f, bannerPaint)
        canvas.drawRect(0f, 102f, PAGE_WIDTH.toFloat(), 108f, goldPaint)

        val schoolPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = GOLD
            textSize = 10.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            textSize = 10f
        }
        canvas.drawText(schoolName.take(40), MARGIN, 44f, schoolPaint)
        canvas.drawText(subtitle, MARGIN, 66f, subPaint)
        canvas.drawText(meta, MARGIN, 84f, metaPaint)

        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#93C5FD")
            textSize = 9.5f
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("EduCoreNG", PAGE_WIDTH - MARGIN, 44f, brandPaint)
        val dateStr = SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date())
        canvas.drawText("Issued $dateStr", PAGE_WIDTH - MARGIN, 84f, Paint(metaPaint).apply {
            textAlign = Paint.Align.RIGHT
        })

        return 128f
    }

    private fun drawFooter(canvas: android.graphics.Canvas, pageNumber: Int) {
        val linePaint = Paint().apply { color = LINE; strokeWidth = 0.8f }
        val footPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = MUTED; textSize = 8.5f }
        canvas.drawLine(MARGIN, PAGE_HEIGHT - 44f, PAGE_WIDTH - MARGIN, PAGE_HEIGHT - 44f, linePaint)
        canvas.drawText("Generated electronically via EduCoreNG • https://educoreng.online", MARGIN, PAGE_HEIGHT - 28f, footPaint)
        canvas.drawText(
            "Page $pageNumber",
            PAGE_WIDTH - MARGIN,
            PAGE_HEIGHT - 28f,
            Paint(footPaint).apply { textAlign = Paint.Align.RIGHT },
        )
    }

    private fun writePdfToCache(context: Context, fileName: String, doc: PdfDocument): File {
        val dir = File(context.cacheDir, "exports")
        if (!dir.exists()) dir.mkdirs()
        val file = File(dir, fileName)
        FileOutputStream(file).use { out -> doc.writeTo(out) }
        return file
    }

    private fun sharePdfFile(context: Context, file: File, subject: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }

    private fun sanitize(value: String): String =
        value.trim().replace(Regex("[^A-Za-z0-9_-]+"), "_").ifBlank { "document" }.take(32)
}
