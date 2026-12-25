package ng.educore.app.core.utils

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.widget.Toast
import androidx.core.content.FileProvider
import ng.educore.app.core.model.AgentReferralItem
import ng.educore.app.core.model.AgentSummaryResponse
import ng.educore.app.core.model.AttendanceStudentRow
import ng.educore.app.core.model.ClassSummaryItem
import ng.educore.app.core.model.DashboardStats
import ng.educore.app.core.model.ExamTimetableEntry
import ng.educore.app.core.model.InvoiceRecord
import ng.educore.app.core.model.PaymentTransactionRecord
import ng.educore.app.core.model.PayslipItem
import ng.educore.app.core.model.ScoreRecord
import ng.educore.app.core.model.StaffAttendanceRecord
import ng.educore.app.core.model.TimetableEntry
import ng.educore.app.ui.formatNaira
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

    fun sharePayslipPdf(
        context: Context,
        schoolName: String,
        staffName: String,
        staffId: String,
        roleLabel: String,
        payslip: PayslipItem,
    ) {
        runCatching {
            val doc = PdfDocument()
            val page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create())
            val canvas = page.canvas

            var y = drawHeader(
                canvas = canvas,
                schoolName = schoolName.ifBlank { "EduCoreNG School" },
                subtitle = "STAFF MONTHLY PAYSLIP",
                meta = payslip.period.ifBlank { "Pay Statement" },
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
            val rowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; textSize = 10.5f }
            val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = NAVY
                textSize = 12f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val linePaint = Paint().apply { color = LINE; strokeWidth = 0.8f }

            canvas.drawRoundRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 76f, 8f, 8f, cardPaint)
            canvas.drawRoundRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 76f, 8f, 8f, borderPaint)

            canvas.drawText("EMPLOYEE NAME", MARGIN + 16f, y + 22f, labelPaint)
            canvas.drawText(staffName.ifBlank { "Staff Member" }.take(34), MARGIN + 16f, y + 38f, valPaint)
            val metaStaff = listOfNotNull(
                staffId.takeIf { it.isNotBlank() && it != "—" }?.let { "ID: $it" },
                roleLabel.takeIf { it.isNotBlank() },
            ).joinToString(" · ")
            if (metaStaff.isNotBlank()) {
                canvas.drawText(metaStaff.take(44), MARGIN + 16f, y + 56f, labelPaint)
            }

            canvas.drawText("STATUS", PAGE_WIDTH * 0.68f, y + 22f, labelPaint)
            canvas.drawText(
                payslip.status.uppercase(Locale.US),
                PAGE_WIDTH * 0.68f,
                y + 38f,
                Paint(valPaint).apply {
                    color = if (payslip.status.equals("paid", true)) SUCCESS else NAVY_SOFT
                },
            )
            if (payslip.paidAt.isNotBlank()) {
                canvas.drawText("Paid: ${payslip.paidAt.take(16)}", PAGE_WIDTH * 0.68f, y + 56f, labelPaint)
            }

            y += 96f

            canvas.drawText("EARNINGS & DEDUCTIONS SUMMARY", MARGIN, y, titlePaint)
            y += 14f
            canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
            y += 24f

            canvas.drawText("Basic Salary", MARGIN + 12f, y, rowPaint)
            canvas.drawText(formatNairaExact(payslip.basicSalary), PAGE_WIDTH - MARGIN - 135f, y, valPaint)
            y += 24f

            canvas.drawText("Allowances & Bonuses", MARGIN + 12f, y, rowPaint)
            canvas.drawText(formatNairaExact(payslip.allowances), PAGE_WIDTH - MARGIN - 135f, y, Paint(valPaint).apply { color = SUCCESS })
            y += 24f

            canvas.drawText("Deductions & Taxes", MARGIN + 12f, y, rowPaint)
            canvas.drawText("-${formatNairaExact(payslip.deductions)}", PAGE_WIDTH - MARGIN - 135f, y, Paint(valPaint).apply { color = DANGER })
            y += 20f
            canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
            y += 24f

            canvas.drawRoundRect(MARGIN, y - 18f, PAGE_WIDTH - MARGIN, y + 14f, 6f, 6f, cardPaint)
            canvas.drawText("NET PAY", MARGIN + 12f, y + 2f, boldPaint)
            canvas.drawText(formatNairaExact(payslip.netPay), PAGE_WIDTH - MARGIN - 135f, y + 2f, Paint(boldPaint).apply { color = SUCCESS })
            y += 38f

            if (payslip.lineItems.isNotEmpty()) {
                canvas.drawText("ITEMIZED BREAKDOWN", MARGIN, y, titlePaint)
                y += 14f
                canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
                y += 20f
                payslip.lineItems.take(18).forEachIndexed { idx, item ->
                    if (idx % 2 == 1) canvas.drawRect(MARGIN, y - 14f, PAGE_WIDTH - MARGIN, y + 8f, cardPaint)
                    canvas.drawText(item.label.take(40), MARGIN + 12f, y, rowPaint)
                    val isDed = item.kind.contains("deduct", true)
                    val amtColor = if (isDed) DANGER else INK
                    canvas.drawText(
                        (if (isDed) "-" else "") + formatNairaExact(item.amount),
                        PAGE_WIDTH - MARGIN - 135f,
                        y,
                        Paint(rowPaint).apply { color = amtColor },
                    )
                    y += 22f
                }
            }

            drawFooter(canvas, 1)
            doc.finishPage(page)

            val fileName = "EduCoreNG_Payslip_${sanitize(payslip.period)}.pdf"
            val file = writePdfToCache(context, fileName, doc)
            doc.close()
            sharePdfFile(context, file, "Payslip ${payslip.period}", "Share Payslip PDF")
        }.onFailure {
            Toast.makeText(context, "Could not generate payslip PDF: ${it.message}", Toast.LENGTH_LONG).show()
        }
    }

    fun shareClassBroadsheetPdf(
        context: Context,
        schoolName: String,
        termSession: String,
        className: String,
        subjectName: String,
        scores: List<ScoreRecord>,
    ) {
        if (scores.isEmpty()) {
            Toast.makeText(context, "No scores in this sheet to export.", Toast.LENGTH_SHORT).show()
            return
        }
        runCatching {
            val doc = PdfDocument()
            var pageNumber = 1
            var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
            var canvas = page.canvas

            val subtitle = "CLASS SCORE BROADSHEET"
            val meta = listOfNotNull(
                className.takeIf { it.isNotBlank() },
                subjectName.takeIf { it.isNotBlank() },
                termSession.takeIf { it.isNotBlank() },
            ).joinToString(" • ").ifBlank { "Assessment Sheet" }

            var y = drawHeader(
                canvas = canvas,
                schoolName = schoolName.ifBlank { "EduCoreNG School" },
                subtitle = subtitle,
                meta = meta,
            )

            val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ROW_ALT }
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
            val linePaint = Paint().apply { color = LINE; strokeWidth = 0.7f }

            fun drawTableHeader(top: Float): Float {
                canvas.drawRect(MARGIN, top, PAGE_WIDTH - MARGIN, top + 24f, headerPaint)
                canvas.drawText("#", MARGIN + 8f, top + 15.5f, thText)
                canvas.drawText("STUDENT NAME", MARGIN + 30f, top + 15.5f, thText)
                canvas.drawText("CA", MARGIN + 265f, top + 15.5f, thText)
                canvas.drawText("EXAM", MARGIN + 315f, top + 15.5f, thText)
                canvas.drawText("TOTAL", MARGIN + 370f, top + 15.5f, thText)
                canvas.drawText("GRADE", MARGIN + 425f, top + 15.5f, thText)
                canvas.drawText("REMARK", MARGIN + 472f, top + 15.5f, thText)
                return top + 24f
            }

            y = drawTableHeader(y)
            val sorted = scores.sortedByDescending { it.total }
            sorted.forEachIndexed { idx, s ->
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
                val caSum = s.ca1 + s.ca2
                canvas.drawText("${idx + 1}", MARGIN + 8f, y + 15f, rowText)
                canvas.drawText(s.student_name.take(32).ifBlank { "Student" }, MARGIN + 30f, y + 15f, rowText)
                canvas.drawText(caSum.toString(), MARGIN + 265f, y + 15f, rowText)
                canvas.drawText(s.exam.toString(), MARGIN + 315f, y + 15f, rowText)
                canvas.drawText(s.total.toString(), MARGIN + 370f, y + 15f, rowBold)
                val gradePaint = Paint(rowBold).apply {
                    color = if (s.grade.is_pass_grade) SUCCESS else DANGER
                }
                canvas.drawText(s.grade.grade_letter.ifBlank { "—" }, MARGIN + 425f, y + 15f, gradePaint)
                canvas.drawText(s.grade.remark.take(12).ifBlank { "—" }, MARGIN + 472f, y + 15f, rowText)
                y += 23f
                canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
            }

            y += 18f
            val avg = sorted.map { it.total }.average()
            val passCount = sorted.count { it.grade.is_pass_grade }
            val topScore = sorted.firstOrNull()?.total ?: 0
            canvas.drawRoundRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 36f, 6f, 6f, cardPaint)
            canvas.drawText(
                "Students: ${sorted.size}  |  Passed: $passCount  |  Highest: $topScore  |  Class Avg: ${String.format(Locale.US, "%.1f%%", avg)}",
                MARGIN + 12f,
                y + 22f,
                rowBold,
            )

            drawFooter(canvas, pageNumber)
            doc.finishPage(page)

            val fileName = "EduCoreNG_Broadsheet_${sanitize("${className}_$subjectName")}.pdf"
            val file = writePdfToCache(context, fileName, doc)
            doc.close()
            sharePdfFile(context, file, "$className $subjectName Broadsheet", "Share Class Broadsheet PDF")
        }.onFailure {
            Toast.makeText(context, "Could not generate broadsheet PDF: ${it.message}", Toast.LENGTH_LONG).show()
        }
    }

    fun shareFeeStatementPdf(
        context: Context,
        schoolName: String,
        studentName: String,
        className: String,
        periodLabel: String,
        invoices: List<InvoiceRecord>,
        transactions: List<PaymentTransactionRecord>,
    ) {
        if (invoices.isEmpty() && transactions.isEmpty()) {
            Toast.makeText(context, "No fee records available for statement.", Toast.LENGTH_SHORT).show()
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
                subtitle = "OFFICIAL FEE ACCOUNT STATEMENT",
                meta = periodLabel.ifBlank { "Combined Billing & Payments" },
            )

            val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ROW_ALT }
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = LINE
                style = Paint.Style.STROKE
                strokeWidth = 1f
            }
            val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = MUTED; textSize = 9f }
            val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = INK
                textSize = 11f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = NAVY
                textSize = 11.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val rowText = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; textSize = 9.2f }
            val headerPaint = Paint().apply { color = NAVY }
            val thText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 9f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val linePaint = Paint().apply { color = LINE; strokeWidth = 0.7f }

            val totalBilled = invoices.sumOf { it.total_amount }
            val totalPaid = invoices.sumOf { it.amount_paid }.takeIf { it > 0.0 } ?: transactions.sumOf { it.amount }
            val totalOutstanding = invoices.sumOf { it.outstanding }

            canvas.drawRoundRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 72f, 8f, 8f, cardPaint)
            canvas.drawRoundRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 72f, 8f, 8f, borderPaint)

            canvas.drawText("ACCOUNT HOLDER / STUDENT", MARGIN + 14f, y + 20f, labelPaint)
            canvas.drawText(studentName.ifBlank { "Family / School Account" }.take(34), MARGIN + 14f, y + 36f, valPaint)
            if (className.isNotBlank()) {
                canvas.drawText("Class: $className", MARGIN + 14f, y + 54f, labelPaint)
            }

            canvas.drawText("TOTAL BILLED", PAGE_WIDTH * 0.48f, y + 20f, labelPaint)
            canvas.drawText(formatNairaExact(totalBilled), PAGE_WIDTH * 0.48f, y + 36f, valPaint)

            canvas.drawText("PAID", PAGE_WIDTH * 0.68f, y + 20f, labelPaint)
            canvas.drawText(formatNairaExact(totalPaid), PAGE_WIDTH * 0.68f, y + 36f, Paint(valPaint).apply { color = SUCCESS })

            canvas.drawText("BALANCE", PAGE_WIDTH * 0.84f, y + 20f, labelPaint)
            canvas.drawText(
                formatNairaExact(totalOutstanding),
                PAGE_WIDTH * 0.84f,
                y + 36f,
                Paint(valPaint).apply { color = if (totalOutstanding > 0) DANGER else SUCCESS },
            )

            y += 92f

            fun ensureSpace(needed: Float) {
                if (y > PAGE_HEIGHT - needed) {
                    drawFooter(canvas, pageNumber)
                    doc.finishPage(page)
                    pageNumber++
                    page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                    canvas = page.canvas
                    y = MARGIN + 16f
                }
            }

            if (invoices.isNotEmpty()) {
                canvas.drawText("INVOICES (${invoices.size})", MARGIN, y, titlePaint)
                y += 12f
                canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 22f, headerPaint)
                canvas.drawText("REF", MARGIN + 8f, y + 14.5f, thText)
                canvas.drawText("STUDENT / TERM", MARGIN + 100f, y + 14.5f, thText)
                canvas.drawText("BILLED", MARGIN + 295f, y + 14.5f, thText)
                canvas.drawText("BALANCE", MARGIN + 390f, y + 14.5f, thText)
                canvas.drawText("STATUS", MARGIN + 475f, y + 14.5f, thText)
                y += 22f

                invoices.forEachIndexed { idx, inv ->
                    ensureSpace(80f)
                    if (idx % 2 == 1) canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 22f, cardPaint)
                    val termMeta = listOf(inv.student_name.take(18), inv.term.take(12)).filter { it.isNotBlank() }.joinToString(" · ")
                    canvas.drawText(inv.ref.take(14), MARGIN + 8f, y + 14.5f, rowText)
                    canvas.drawText(termMeta.take(30), MARGIN + 100f, y + 14.5f, rowText)
                    canvas.drawText(formatNairaExact(inv.total_amount), MARGIN + 295f, y + 14.5f, rowText)
                    canvas.drawText(formatNairaExact(inv.outstanding), MARGIN + 390f, y + 14.5f, rowText)
                    canvas.drawText(
                        inv.status.uppercase(Locale.US).take(10),
                        MARGIN + 475f,
                        y + 14.5f,
                        Paint(rowText).apply { color = if (inv.outstanding <= 0) SUCCESS else DANGER },
                    )
                    y += 22f
                    canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
                }
                y += 20f
            }

            if (transactions.isNotEmpty()) {
                ensureSpace(110f)
                canvas.drawText("PAYMENT TRANSACTIONS (${transactions.size})", MARGIN, y, titlePaint)
                y += 12f
                canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 22f, headerPaint)
                canvas.drawText("DATE", MARGIN + 8f, y + 14.5f, thText)
                canvas.drawText("REFERENCE", MARGIN + 110f, y + 14.5f, thText)
                canvas.drawText("CHANNEL", MARGIN + 305f, y + 14.5f, thText)
                canvas.drawText("AMOUNT", MARGIN + 415f, y + 14.5f, thText)
                y += 22f

                transactions.forEachIndexed { idx, tx ->
                    ensureSpace(70f)
                    if (idx % 2 == 1) canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 22f, cardPaint)
                    canvas.drawText(tx.paid_at.take(15).ifBlank { "—" }, MARGIN + 8f, y + 14.5f, rowText)
                    canvas.drawText(tx.reference.ifBlank { tx.invoice_ref }.take(26), MARGIN + 110f, y + 14.5f, rowText)
                    canvas.drawText(tx.channel.ifBlank { tx.gateway }.take(16).ifBlank { "Online" }, MARGIN + 305f, y + 14.5f, rowText)
                    canvas.drawText(formatNairaExact(tx.amount), MARGIN + 415f, y + 14.5f, Paint(rowText).apply { color = SUCCESS })
                    y += 22f
                    canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
                }
            }

            drawFooter(canvas, pageNumber)
            doc.finishPage(page)

            val fileName = "EduCoreNG_Fee_Statement_${sanitize(studentName)}.pdf"
            val file = writePdfToCache(context, fileName, doc)
            doc.close()
            sharePdfFile(context, file, "Fee Statement • $studentName", "Share Fee Statement PDF")
        }.onFailure {
            Toast.makeText(context, "Could not generate fee statement PDF: ${it.message}", Toast.LENGTH_LONG).show()
        }
    }

    fun shareStudentAttendancePdf(
        context: Context,
        schoolName: String,
        className: String,
        date: String,
        rows: List<AttendanceStudentRow>,
    ) {
        if (rows.isEmpty()) {
            Toast.makeText(context, "No attendance rows to export.", Toast.LENGTH_SHORT).show()
            return
        }
        runCatching {
            val doc = PdfDocument()
            var pageNumber = 1
            var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
            var canvas = page.canvas

            val meta = listOfNotNull(
                className.takeIf { it.isNotBlank() },
                date.takeIf { it.isNotBlank() },
            ).joinToString(" • ").ifBlank { "Class Attendance Register" }

            var y = drawHeader(
                canvas = canvas,
                schoolName = schoolName.ifBlank { "EduCoreNG School" },
                subtitle = "STUDENT ATTENDANCE REGISTER",
                meta = meta,
            )

            val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ROW_ALT }
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = LINE
                style = Paint.Style.STROKE
                strokeWidth = 1f
            }
            val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = MUTED; textSize = 9f }
            val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = INK
                textSize = 11f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val headerPaint = Paint().apply { color = NAVY }
            val thText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 9f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val rowText = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; textSize = 9.5f }
            val rowBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = NAVY
                textSize = 9.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val linePaint = Paint().apply { color = LINE; strokeWidth = 0.7f }

            val amPresent = rows.count { !it.morningStatus.equals("absent", true) }
            val pmPresent = rows.count { !it.afternoonStatus.equals("absent", true) }
            canvas.drawRoundRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 58f, 8f, 8f, cardPaint)
            canvas.drawRoundRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 58f, 8f, 8f, borderPaint)

            canvas.drawText("CLASS", MARGIN + 14f, y + 20f, labelPaint)
            canvas.drawText(className.ifBlank { "Class Register" }.take(28), MARGIN + 14f, y + 38f, valPaint)

            canvas.drawText("ENROLLED", PAGE_WIDTH * 0.45f, y + 20f, labelPaint)
            canvas.drawText("${rows.size}", PAGE_WIDTH * 0.45f, y + 38f, valPaint)

            canvas.drawText("MORNING PRESENT", PAGE_WIDTH * 0.62f, y + 20f, labelPaint)
            canvas.drawText("$amPresent / ${rows.size}", PAGE_WIDTH * 0.62f, y + 38f, Paint(valPaint).apply { color = SUCCESS })

            canvas.drawText("AFTERNOON PRESENT", PAGE_WIDTH * 0.80f, y + 20f, labelPaint)
            canvas.drawText("$pmPresent / ${rows.size}", PAGE_WIDTH * 0.80f, y + 38f, Paint(valPaint).apply { color = NAVY })

            y += 76f

            fun drawTableHeader(top: Float): Float {
                canvas.drawRect(MARGIN, top, PAGE_WIDTH - MARGIN, top + 24f, headerPaint)
                canvas.drawText("#", MARGIN + 8f, top + 15.5f, thText)
                canvas.drawText("ADMISSION NO", MARGIN + 34f, top + 15.5f, thText)
                canvas.drawText("STUDENT NAME", MARGIN + 140f, top + 15.5f, thText)
                canvas.drawText("MORNING", MARGIN + 385f, top + 15.5f, thText)
                canvas.drawText("AFTERNOON", MARGIN + 455f, top + 15.5f, thText)
                return top + 24f
            }

            y = drawTableHeader(y)
            rows.forEachIndexed { idx, r ->
                if (y > PAGE_HEIGHT - 85f) {
                    drawFooter(canvas, pageNumber)
                    doc.finishPage(page)
                    pageNumber++
                    page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                    canvas = page.canvas
                    y = MARGIN + 12f
                    y = drawTableHeader(y)
                }
                if (idx % 2 == 1) canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 22f, cardPaint)
                val fullName = "${r.first_name} ${r.last_name}".trim().ifBlank { "Student #${r.id}" }
                val amStatus = r.morningStatus.uppercase(Locale.US)
                val pmStatus = r.afternoonStatus.uppercase(Locale.US)
                canvas.drawText("${idx + 1}", MARGIN + 8f, y + 14.5f, rowText)
                canvas.drawText(r.admission_no.take(16).ifBlank { "—" }, MARGIN + 34f, y + 14.5f, rowText)
                canvas.drawText(fullName.take(32), MARGIN + 140f, y + 14.5f, rowText)
                canvas.drawText(
                    amStatus.take(9),
                    MARGIN + 385f,
                    y + 14.5f,
                    Paint(rowBold).apply { color = if (amStatus == "ABSENT") DANGER else SUCCESS },
                )
                canvas.drawText(
                    pmStatus.take(9),
                    MARGIN + 455f,
                    y + 14.5f,
                    Paint(rowBold).apply { color = if (pmStatus == "ABSENT") DANGER else SUCCESS },
                )
                y += 22f
                canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
            }

            drawFooter(canvas, pageNumber)
            doc.finishPage(page)

            val fileName = "EduCoreNG_Attendance_${sanitize("${className}_$date")}.pdf"
            val file = writePdfToCache(context, fileName, doc)
            doc.close()
            sharePdfFile(context, file, "Attendance Register • $className ($date)", "Share Attendance Register PDF")
        }.onFailure {
            Toast.makeText(context, "Could not generate attendance PDF: ${it.message}", Toast.LENGTH_LONG).show()
        }
    }

    fun shareStaffAttendancePdf(
        context: Context,
        schoolName: String,
        title: String,
        subtitleMeta: String,
        records: List<StaffAttendanceRecord>,
    ) {
        if (records.isEmpty()) {
            Toast.makeText(context, "No staff attendance records to export.", Toast.LENGTH_SHORT).show()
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
                subtitle = title.uppercase(Locale.US),
                meta = subtitleMeta.ifBlank { "Staff Attendance Register" },
            )

            val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ROW_ALT }
            val headerPaint = Paint().apply { color = NAVY }
            val thText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 9f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val rowText = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; textSize = 9.2f }
            val rowBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = NAVY
                textSize = 9.2f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val linePaint = Paint().apply { color = LINE; strokeWidth = 0.7f }

            fun drawTableHeader(top: Float): Float {
                canvas.drawRect(MARGIN, top, PAGE_WIDTH - MARGIN, top + 24f, headerPaint)
                canvas.drawText("#", MARGIN + 8f, top + 15.5f, thText)
                canvas.drawText("NAME / DATE", MARGIN + 30f, top + 15.5f, thText)
                canvas.drawText("STAFF ID", MARGIN + 205f, top + 15.5f, thText)
                canvas.drawText("IN", MARGIN + 290f, top + 15.5f, thText)
                canvas.drawText("OUT", MARGIN + 360f, top + 15.5f, thText)
                canvas.drawText("STATUS", MARGIN + 435f, top + 15.5f, thText)
                return top + 24f
            }

            y = drawTableHeader(y)
            records.forEachIndexed { idx, rec ->
                if (y > PAGE_HEIGHT - 85f) {
                    drawFooter(canvas, pageNumber)
                    doc.finishPage(page)
                    pageNumber++
                    page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                    canvas = page.canvas
                    y = MARGIN + 12f
                    y = drawTableHeader(y)
                }
                if (idx % 2 == 1) canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 22f, cardPaint)
                val primaryLabel = rec.staffName.ifBlank { rec.date.ifBlank { "Record #${rec.id}" } }
                val stUpper = rec.status.replace('_', ' ').uppercase(Locale.US)
                canvas.drawText("${idx + 1}", MARGIN + 8f, y + 14.5f, rowText)
                canvas.drawText(primaryLabel.take(26), MARGIN + 30f, y + 14.5f, rowText)
                canvas.drawText(rec.staffId.ifBlank { rec.date }.take(12).ifBlank { "—" }, MARGIN + 205f, y + 14.5f, rowText)
                canvas.drawText(rec.clockInTime.take(10).ifBlank { "—" }, MARGIN + 290f, y + 14.5f, rowText)
                canvas.drawText(rec.clockOutTime.take(10).ifBlank { "—" }, MARGIN + 360f, y + 14.5f, rowText)
                canvas.drawText(
                    stUpper.take(12),
                    MARGIN + 435f,
                    y + 14.5f,
                    Paint(rowBold).apply { color = if (rec.status.equals("absent", true)) DANGER else SUCCESS },
                )
                y += 22f
                canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
            }

            drawFooter(canvas, pageNumber)
            doc.finishPage(page)

            val fileName = "EduCoreNG_Staff_Attendance_${sanitize(subtitleMeta)}.pdf"
            val file = writePdfToCache(context, fileName, doc)
            doc.close()
            sharePdfFile(context, file, "$title • $subtitleMeta", "Share Staff Attendance PDF")
        }.onFailure {
            Toast.makeText(context, "Could not generate staff attendance PDF: ${it.message}", Toast.LENGTH_LONG).show()
        }
    }

    fun shareTimetablePdf(
        context: Context,
        schoolName: String,
        scheduleTitle: String,
        termSession: String,
        entries: List<TimetableEntry>,
    ) {
        if (entries.isEmpty()) {
            Toast.makeText(context, "No timetable periods to export.", Toast.LENGTH_SHORT).show()
            return
        }
        runCatching {
            val doc = PdfDocument()
            var pageNumber = 1
            var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
            var canvas = page.canvas

            val meta = listOfNotNull(
                scheduleTitle.takeIf { it.isNotBlank() },
                termSession.takeIf { it.isNotBlank() },
            ).joinToString(" • ").ifBlank { "Weekly Academic Schedule" }

            var y = drawHeader(
                canvas = canvas,
                schoolName = schoolName.ifBlank { "EduCoreNG School" },
                subtitle = "WEEKLY CLASS TIMETABLE",
                meta = meta,
            )

            val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ROW_ALT }
            val headerPaint = Paint().apply { color = NAVY }
            val thText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 9f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val rowText = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; textSize = 9.2f }
            val rowBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = NAVY
                textSize = 9.2f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val linePaint = Paint().apply { color = LINE; strokeWidth = 0.7f }

            fun drawTableHeader(top: Float): Float {
                canvas.drawRect(MARGIN, top, PAGE_WIDTH - MARGIN, top + 24f, headerPaint)
                canvas.drawText("DAY", MARGIN + 8f, top + 15.5f, thText)
                canvas.drawText("PERIOD", MARGIN + 80f, top + 15.5f, thText)
                canvas.drawText("SUBJECT", MARGIN + 175f, top + 15.5f, thText)
                canvas.drawText("CLASS", MARGIN + 325f, top + 15.5f, thText)
                canvas.drawText("TEACHER / ROOM", MARGIN + 410f, top + 15.5f, thText)
                return top + 24f
            }

            y = drawTableHeader(y)
            entries.forEachIndexed { idx, entry ->
                if (y > PAGE_HEIGHT - 85f) {
                    drawFooter(canvas, pageNumber)
                    doc.finishPage(page)
                    pageNumber++
                    page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                    canvas = page.canvas
                    y = MARGIN + 12f
                    y = drawTableHeader(y)
                }
                if (idx % 2 == 1) canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 22f, cardPaint)
                val teacherRoom = listOfNotNull(
                    entry.teacher.takeIf { it.isNotBlank() },
                    entry.room.takeIf { it.isNotBlank() },
                ).joinToString(" · ").ifBlank { "—" }
                canvas.drawText(entry.day.take(10), MARGIN + 8f, y + 14.5f, rowBold)
                canvas.drawText(entry.period.take(14).ifBlank { "—" }, MARGIN + 80f, y + 14.5f, rowText)
                canvas.drawText(entry.subject.take(24).ifBlank { "Lesson" }, MARGIN + 175f, y + 14.5f, rowText)
                canvas.drawText(entry.class_name.take(14).ifBlank { "—" }, MARGIN + 325f, y + 14.5f, rowText)
                canvas.drawText(teacherRoom.take(24), MARGIN + 410f, y + 14.5f, rowText)
                y += 22f
                canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
            }

            drawFooter(canvas, pageNumber)
            doc.finishPage(page)

            val fileName = "EduCoreNG_Timetable_${sanitize(scheduleTitle)}.pdf"
            val file = writePdfToCache(context, fileName, doc)
            doc.close()
            sharePdfFile(context, file, "Timetable • $scheduleTitle", "Share Timetable PDF")
        }.onFailure {
            Toast.makeText(context, "Could not generate timetable PDF: ${it.message}", Toast.LENGTH_LONG).show()
        }
    }

    fun shareExamTimetablePdf(
        context: Context,
        schoolName: String,
        termSession: String,
        entries: List<ExamTimetableEntry>,
    ) {
        if (entries.isEmpty()) {
            Toast.makeText(context, "No exam papers to export.", Toast.LENGTH_SHORT).show()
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
                subtitle = "EXAMINATION TIMETABLE",
                meta = termSession.ifBlank { "Official Examination Schedule" },
            )

            val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ROW_ALT }
            val headerPaint = Paint().apply { color = NAVY }
            val thText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 9f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val rowText = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; textSize = 9.2f }
            val rowBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = NAVY
                textSize = 9.2f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val linePaint = Paint().apply { color = LINE; strokeWidth = 0.7f }

            fun drawTableHeader(top: Float): Float {
                canvas.drawRect(MARGIN, top, PAGE_WIDTH - MARGIN, top + 24f, headerPaint)
                canvas.drawText("DATE", MARGIN + 8f, top + 15.5f, thText)
                canvas.drawText("TIME", MARGIN + 90f, top + 15.5f, thText)
                canvas.drawText("SUBJECT / PAPER", MARGIN + 175f, top + 15.5f, thText)
                canvas.drawText("CLASS", MARGIN + 335f, top + 15.5f, thText)
                canvas.drawText("VENUE / INVIGILATOR", MARGIN + 410f, top + 15.5f, thText)
                return top + 24f
            }

            y = drawTableHeader(y)
            entries.forEachIndexed { idx, ex ->
                if (y > PAGE_HEIGHT - 85f) {
                    drawFooter(canvas, pageNumber)
                    doc.finishPage(page)
                    pageNumber++
                    page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                    canvas = page.canvas
                    y = MARGIN + 12f
                    y = drawTableHeader(y)
                }
                if (idx % 2 == 1) canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 22f, cardPaint)
                val venueMeta = listOfNotNull(
                    ex.venue.takeIf { it.isNotBlank() },
                    ex.invigilator.takeIf { it.isNotBlank() },
                ).joinToString(" · ").ifBlank { "—" }
                canvas.drawText(ex.date.take(12).ifBlank { "TBA" }, MARGIN + 8f, y + 14.5f, rowBold)
                canvas.drawText(ex.time.take(14).ifBlank { "—" }, MARGIN + 90f, y + 14.5f, rowText)
                canvas.drawText(ex.subject.take(25).ifBlank { "Paper" }, MARGIN + 175f, y + 14.5f, rowText)
                canvas.drawText(ex.className.take(12).ifBlank { "All" }, MARGIN + 335f, y + 14.5f, rowText)
                canvas.drawText(venueMeta.take(24), MARGIN + 410f, y + 14.5f, rowText)
                y += 22f
                canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
            }

            drawFooter(canvas, pageNumber)
            doc.finishPage(page)

            val fileName = "EduCoreNG_Exam_Timetable_${sanitize(termSession)}.pdf"
            val file = writePdfToCache(context, fileName, doc)
            doc.close()
            sharePdfFile(context, file, "Exam Timetable • $termSession", "Share Exam Timetable PDF")
        }.onFailure {
            Toast.makeText(context, "Could not generate exam timetable PDF: ${it.message}", Toast.LENGTH_LONG).show()
        }
    }

    fun shareExecutiveTermReportPdf(
        context: Context,
        schoolName: String,
        termSession: String,
        stats: DashboardStats,
        openRiskFlags: Int,
        classSummary: List<ClassSummaryItem>,
        debtors: List<InvoiceRecord>,
    ) {
        runCatching {
            val doc = PdfDocument()
            var pageNumber = 1
            var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
            var canvas = page.canvas

            var y = drawHeader(
                canvas = canvas,
                schoolName = schoolName.ifBlank { "EduCoreNG School" },
                subtitle = "EXECUTIVE TERM PERFORMANCE & FINANCE REPORT",
                meta = termSession.ifBlank { "Proprietor & School Leadership Brief" },
            )

            val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ROW_ALT }
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = LINE
                style = Paint.Style.STROKE
                strokeWidth = 1f
            }
            val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = MUTED; textSize = 9f }
            val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = INK
                textSize = 12f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = NAVY
                textSize = 11f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val headerPaint = Paint().apply { color = NAVY }
            val thText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 9f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val rowText = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; textSize = 9.2f }
            val linePaint = Paint().apply { color = LINE; strokeWidth = 0.7f }

            // Summary KPI Block 1: Academic & Operations
            canvas.drawRoundRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 66f, 8f, 8f, cardPaint)
            canvas.drawRoundRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 66f, 8f, 8f, borderPaint)

            canvas.drawText("ACTIVE STUDENTS", MARGIN + 14f, y + 22f, labelPaint)
            canvas.drawText("${stats.activeStudents}", MARGIN + 14f, y + 44f, valPaint)

            canvas.drawText("ACTIVE STAFF", MARGIN + 155f, y + 22f, labelPaint)
            canvas.drawText("${stats.totalStaff}", MARGIN + 155f, y + 44f, valPaint)

            canvas.drawText("ATTENDANCE RATE", MARGIN + 275f, y + 22f, labelPaint)
            canvas.drawText(
                "${stats.attendanceRate.toInt()}%",
                MARGIN + 275f,
                y + 44f,
                Paint(valPaint).apply { color = SUCCESS },
            )

            canvas.drawText("OPEN RISK FLAGS", MARGIN + 415f, y + 22f, labelPaint)
            canvas.drawText(
                "$openRiskFlags",
                MARGIN + 415f,
                y + 44f,
                Paint(valPaint).apply { color = if (openRiskFlags > 0) DANGER else SUCCESS },
            )
            y += 80f

            // Summary KPI Block 2: Financial Health
            canvas.drawRoundRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 66f, 8f, 8f, cardPaint)
            canvas.drawRoundRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 66f, 8f, 8f, borderPaint)

            canvas.drawText("TOTAL INVOICED", MARGIN + 14f, y + 22f, labelPaint)
            canvas.drawText(formatNaira(stats.totalInvoiced), MARGIN + 14f, y + 44f, valPaint)

            canvas.drawText("TOTAL COLLECTED", MARGIN + 175f, y + 22f, labelPaint)
            canvas.drawText(formatNaira(stats.totalCollected), MARGIN + 175f, y + 44f, Paint(valPaint).apply { color = SUCCESS })

            canvas.drawText("OUTSTANDING", MARGIN + 340f, y + 22f, labelPaint)
            canvas.drawText(formatNaira(stats.totalOutstanding), MARGIN + 340f, y + 44f, Paint(valPaint).apply { color = DANGER })

            canvas.drawText("RECOVERY", MARGIN + 465f, y + 22f, labelPaint)
            canvas.drawText("${stats.collectionRate.toInt()}%", MARGIN + 465f, y + 44f, Paint(valPaint).apply { color = NAVY })
            y += 88f

            if (classSummary.isNotEmpty()) {
                canvas.drawText("ENROLMENT BY CLASS LEVEL", MARGIN, y, titlePaint)
                y += 12f
                canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 22f, headerPaint)
                canvas.drawText("CLASS LEVEL", MARGIN + 10f, y + 14.5f, thText)
                canvas.drawText("ARMS", MARGIN + 230f, y + 14.5f, thText)
                canvas.drawText("STUDENTS", MARGIN + 455f, y + 14.5f, thText)
                y += 22f

                classSummary.take(12).forEachIndexed { idx, cs ->
                    if (y > PAGE_HEIGHT - 95f) {
                        drawFooter(canvas, pageNumber)
                        doc.finishPage(page)
                        pageNumber++
                        page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                        canvas = page.canvas
                        y = MARGIN + 12f
                    }
                    if (idx % 2 == 1) canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 20f, cardPaint)
                    canvas.drawText(cs.name.take(28), MARGIN + 10f, y + 13.5f, rowText)
                    canvas.drawText(cs.arms.ifBlank { "—" }.take(30), MARGIN + 230f, y + 13.5f, rowText)
                    canvas.drawText("${cs.count}", MARGIN + 455f, y + 13.5f, Paint(rowText).apply { typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) })
                    y += 20f
                    canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
                }
                y += 22f
            }

            if (debtors.isNotEmpty()) {
                if (y > PAGE_HEIGHT - 130f) {
                    drawFooter(canvas, pageNumber)
                    doc.finishPage(page)
                    pageNumber++
                    page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                    canvas = page.canvas
                    y = MARGIN + 12f
                }
                val topDebtors = debtors.sortedByDescending { it.outstanding }.take(20)
                canvas.drawText("TOP OUTSTANDING FEE DEBTORS (${debtors.size})", MARGIN, y, titlePaint)
                y += 12f
                canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 22f, headerPaint)
                canvas.drawText("STUDENT", MARGIN + 8f, y + 14.5f, thText)
                canvas.drawText("CLASS", MARGIN + 200f, y + 14.5f, thText)
                canvas.drawText("INVOICE REF", MARGIN + 305f, y + 14.5f, thText)
                canvas.drawText("OUTSTANDING", MARGIN + 425f, y + 14.5f, thText)
                y += 22f

                topDebtors.forEachIndexed { idx, inv ->
                    if (y > PAGE_HEIGHT - 85f) {
                        drawFooter(canvas, pageNumber)
                        doc.finishPage(page)
                        pageNumber++
                        page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                        canvas = page.canvas
                        y = MARGIN + 12f
                    }
                    if (idx % 2 == 1) canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 20f, cardPaint)
                    canvas.drawText(inv.student_name.take(28).ifBlank { inv.ref }, MARGIN + 8f, y + 13.5f, rowText)
                    canvas.drawText(inv.class_name.take(15).ifBlank { "—" }, MARGIN + 200f, y + 13.5f, rowText)
                    canvas.drawText(inv.ref.take(16), MARGIN + 305f, y + 13.5f, rowText)
                    canvas.drawText(formatNairaExact(inv.outstanding), MARGIN + 425f, y + 13.5f, Paint(rowText).apply { color = DANGER })
                    y += 20f
                    canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
                }
            }

            drawFooter(canvas, pageNumber)
            doc.finishPage(page)

            val fileName = "EduCoreNG_Executive_Term_Report_${sanitize(schoolName)}.pdf"
            val file = writePdfToCache(context, fileName, doc)
            doc.close()
            sharePdfFile(context, file, "Executive Term Report • $schoolName", "Share Term Summary Report PDF")
        }.onFailure {
            Toast.makeText(context, "Could not generate term report PDF: ${it.message}", Toast.LENGTH_LONG).show()
        }
    }

    fun shareAgentStatementPdf(
        context: Context,
        agentName: String,
        summary: AgentSummaryResponse,
        filteredReferrals: List<AgentReferralItem> = summary.referrals,
    ) {
        runCatching {
            val doc = PdfDocument()
            var pageNumber = 1
            var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
            var canvas = page.canvas

            val displayAgent = agentName.ifBlank { "EduCoreNG Partner Agent" }
            var y = drawHeader(
                canvas = canvas,
                schoolName = "EduCoreNG Partner Portal",
                subtitle = "COMMISSION, REFERRAL & PAYOUT STATEMENT",
                meta = "$displayAgent · Ref Code: ${summary.referralCode.ifBlank { "—" }}",
            )

            val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = MUTED; textSize = 9.5f }
            val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = INK
                textSize = 14f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = NAVY
                textSize = 11.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ROW_ALT }
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = LINE
                style = Paint.Style.STROKE
                strokeWidth = 1f
            }
            val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = NAVY_SOFT }
            val thText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 8.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val rowText = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; textSize = 9f }
            val linePaint = Paint().apply { color = LINE; strokeWidth = 0.7f }

            canvas.drawRoundRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 66f, 8f, 8f, cardPaint)
            canvas.drawRoundRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 66f, 8f, 8f, borderPaint)

            canvas.drawText("EARNED COMMISSION", MARGIN + 14f, y + 22f, labelPaint)
            canvas.drawText(formatNairaExact(summary.availableCommission), MARGIN + 14f, y + 44f, Paint(valPaint).apply { color = NAVY })

            canvas.drawText("PAID OUT", MARGIN + 185f, y + 22f, labelPaint)
            canvas.drawText(formatNairaExact(summary.paidOut), MARGIN + 185f, y + 44f, Paint(valPaint).apply { color = SUCCESS })

            canvas.drawText("UNPAID BALANCE", MARGIN + 340f, y + 22f, labelPaint)
            canvas.drawText(formatNairaExact(summary.pendingCommission), MARGIN + 340f, y + 44f, Paint(valPaint).apply { color = GOLD })

            canvas.drawText("SCHOOLS", MARGIN + 470f, y + 22f, labelPaint)
            canvas.drawText("${summary.activeSchools}/${summary.totalSchools.coerceAtLeast(summary.referrals.size)}", MARGIN + 470f, y + 44f, valPaint)
            y += 88f

            if (filteredReferrals.isNotEmpty()) {
                canvas.drawText("REFERRED SCHOOLS (${filteredReferrals.size})", MARGIN, y, titlePaint)
                y += 12f
                canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 22f, headerPaint)
                canvas.drawText("SCHOOL", MARGIN + 8f, y + 14.5f, thText)
                canvas.drawText("PLAN", MARGIN + 225f, y + 14.5f, thText)
                canvas.drawText("SALE AMOUNT", MARGIN + 340f, y + 14.5f, thText)
                canvas.drawText("STATUS", MARGIN + 455f, y + 14.5f, thText)
                y += 22f

                filteredReferrals.take(30).forEachIndexed { idx, ref ->
                    if (y > PAGE_HEIGHT - 85f) {
                        drawFooter(canvas, pageNumber)
                        doc.finishPage(page)
                        pageNumber++
                        page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                        canvas = page.canvas
                        y = MARGIN + 12f
                    }
                    if (idx % 2 == 1) canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 20f, cardPaint)
                    canvas.drawText(ref.schoolName.take(32), MARGIN + 8f, y + 13.5f, rowText)
                    canvas.drawText(ref.plan.ifBlank { "—" }.take(16), MARGIN + 225f, y + 13.5f, rowText)
                    canvas.drawText(if (ref.saleAmount > 0) formatNairaExact(ref.saleAmount) else "—", MARGIN + 340f, y + 13.5f, rowText)
                    val stColor = when (ref.status.lowercase()) {
                        "active", "approved", "paid" -> SUCCESS
                        "rejected", "suspended" -> DANGER
                        else -> GOLD
                    }
                    canvas.drawText(ref.status.replaceFirstChar { it.uppercase() }.take(14), MARGIN + 455f, y + 13.5f, Paint(rowText).apply { color = stColor })
                    y += 20f
                    canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
                }
                y += 20f
            }

            if (summary.transactions.isNotEmpty()) {
                if (y > PAGE_HEIGHT - 120f) {
                    drawFooter(canvas, pageNumber)
                    doc.finishPage(page)
                    pageNumber++
                    page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                    canvas = page.canvas
                    y = MARGIN + 12f
                }
                canvas.drawText("COMMISSION HISTORY (${summary.transactions.size})", MARGIN, y, titlePaint)
                y += 12f
                canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 22f, headerPaint)
                canvas.drawText("SCHOOL", MARGIN + 8f, y + 14.5f, thText)
                canvas.drawText("DATE", MARGIN + 220f, y + 14.5f, thText)
                canvas.drawText("COMMISSION", MARGIN + 335f, y + 14.5f, thText)
                canvas.drawText("STATUS", MARGIN + 455f, y + 14.5f, thText)
                y += 22f

                summary.transactions.take(25).forEachIndexed { idx, tx ->
                    if (y > PAGE_HEIGHT - 85f) {
                        drawFooter(canvas, pageNumber)
                        doc.finishPage(page)
                        pageNumber++
                        page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                        canvas = page.canvas
                        y = MARGIN + 12f
                    }
                    if (idx % 2 == 1) canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 20f, cardPaint)
                    canvas.drawText(tx.school.take(30), MARGIN + 8f, y + 13.5f, rowText)
                    canvas.drawText(tx.date.ifBlank { "—" }.take(16), MARGIN + 220f, y + 13.5f, rowText)
                    canvas.drawText(formatNairaExact(tx.amount), MARGIN + 335f, y + 13.5f, Paint(rowText).apply { typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) })
                    canvas.drawText(tx.status.replaceFirstChar { it.uppercase() }.take(14), MARGIN + 455f, y + 13.5f, rowText)
                    y += 20f
                    canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
                }
                y += 20f
            }

            if (summary.payouts.isNotEmpty()) {
                if (y > PAGE_HEIGHT - 110f) {
                    drawFooter(canvas, pageNumber)
                    doc.finishPage(page)
                    pageNumber++
                    page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                    canvas = page.canvas
                    y = MARGIN + 12f
                }
                canvas.drawText("PAYOUT HISTORY (${summary.payouts.size})", MARGIN, y, titlePaint)
                y += 12f
                canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 22f, headerPaint)
                canvas.drawText("REFERENCE / BANK", MARGIN + 8f, y + 14.5f, thText)
                canvas.drawText("DATE", MARGIN + 235f, y + 14.5f, thText)
                canvas.drawText("AMOUNT", MARGIN + 345f, y + 14.5f, thText)
                canvas.drawText("STATUS", MARGIN + 455f, y + 14.5f, thText)
                y += 22f

                summary.payouts.take(20).forEachIndexed { idx, p ->
                    if (y > PAGE_HEIGHT - 85f) {
                        drawFooter(canvas, pageNumber)
                        doc.finishPage(page)
                        pageNumber++
                        page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                        canvas = page.canvas
                        y = MARGIN + 12f
                    }
                    if (idx % 2 == 1) canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 20f, cardPaint)
                    val refBank = listOfNotNull(p.id.takeIf { it.isNotBlank() }, p.bank.takeIf { it.isNotBlank() }).joinToString(" · ").ifBlank { "Bank Payout" }
                    canvas.drawText(refBank.take(32), MARGIN + 8f, y + 13.5f, rowText)
                    canvas.drawText(p.date.ifBlank { "—" }.take(16), MARGIN + 235f, y + 13.5f, rowText)
                    canvas.drawText(formatNairaExact(p.amount), MARGIN + 345f, y + 13.5f, Paint(rowText).apply { color = SUCCESS })
                    canvas.drawText(p.status.replaceFirstChar { it.uppercase() }.take(14), MARGIN + 455f, y + 13.5f, rowText)
                    y += 20f
                    canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
                }
            }

            drawFooter(canvas, pageNumber)
            doc.finishPage(page)

            val file = writePdfToCache(context, "EduCoreNG_Agent_Statement_${sanitize(displayAgent)}.pdf", doc)
            doc.close()
            sharePdfFile(context, file, "Partner Statement • $displayAgent", "Share Partner Statement PDF")
        }.onFailure {
            Toast.makeText(context, "Could not generate agent statement PDF: ${it.message}", Toast.LENGTH_LONG).show()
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
