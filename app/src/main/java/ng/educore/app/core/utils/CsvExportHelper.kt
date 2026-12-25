package ng.educore.app.core.utils

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.content.FileProvider
import ng.educore.app.core.model.InvoiceRecord
import ng.educore.app.core.model.ScoreRecord
import ng.educore.app.core.model.StaffAttendanceRecord
import ng.educore.app.core.model.StudentRecord
import java.io.File
import java.io.FileOutputStream
import java.nio.charset.StandardCharsets

object CsvExportHelper {

    fun shareStudentsCsv(
        context: Context,
        schoolName: String,
        filterLabel: String,
        students: List<StudentRecord>,
    ) {
        if (students.isEmpty()) {
            Toast.makeText(context, "No students to export.", Toast.LENGTH_SHORT).show()
            return
        }
        runCatching {
            val sb = StringBuilder()
            sb.appendLine("Admission No,First Name,Last Name,Gender,Class,Status,Guardian,Phone")
            students.forEach { st ->
                sb.appendLine(
                    csvRow(
                        st.admission_no,
                        st.first_name,
                        st.last_name,
                        st.gender,
                        st.class_name,
                        st.status,
                        st.guardian,
                        st.phone,
                    )
                )
            }
            val label = "${schoolName.ifBlank { "EduCoreNG" }}_${filterLabel.ifBlank { "Roster" }}"
            val file = writeCsvToCache(context, "EduCoreNG_Students_${sanitize(label)}.csv", sb.toString())
            shareCsvFile(
                context = context,
                file = file,
                subject = "Student Roster CSV • $filterLabel",
                chooserTitle = "Share Student Roster CSV",
            )
        }.onFailure {
            Toast.makeText(context, "Could not export student CSV: ${it.message}", Toast.LENGTH_LONG).show()
        }
    }

    fun shareScoresCsv(
        context: Context,
        schoolName: String,
        className: String,
        subjectName: String,
        scores: List<ScoreRecord>,
    ) {
        if (scores.isEmpty()) {
            Toast.makeText(context, "No scores to export.", Toast.LENGTH_SHORT).show()
            return
        }
        runCatching {
            val dynamicCols = scores.firstOrNull()?.breakdown?.map { it.name }.orEmpty()
            val sb = StringBuilder()
            if (dynamicCols.isNotEmpty()) {
                sb.appendLine(
                    csvRow(
                        *(listOf("Student Name", "Class", "Subject") +
                            dynamicCols +
                            listOf("Total", "Grade", "Remark", "Term", "Session")).toTypedArray()
                    )
                )
                scores.forEach { sc ->
                    val compValues = dynamicCols.map { colName ->
                        sc.breakdown.find { it.name == colName }?.score?.let { formatNum(it) } ?: "0"
                    }
                    sb.appendLine(
                        csvRow(
                            *(listOf(sc.student_name, sc.class_name.ifBlank { className }, sc.subject.ifBlank { subjectName }) +
                                compValues +
                                listOf(sc.total.toString(), sc.grade.grade_letter, sc.grade.remark, sc.term, sc.session)).toTypedArray()
                        )
                    )
                }
            } else {
                sb.appendLine("Student Name,Class,Subject,CA1,CA2,Exam,Total,Grade,Remark,Term,Session")
                scores.forEach { sc ->
                    sb.appendLine(
                        csvRow(
                            sc.student_name,
                            sc.class_name.ifBlank { className },
                            sc.subject.ifBlank { subjectName },
                            sc.ca1.toString(),
                            sc.ca2.toString(),
                            sc.exam.toString(),
                            sc.total.toString(),
                            sc.grade.grade_letter,
                            sc.grade.remark,
                            sc.term,
                            sc.session,
                        )
                    )
                }
            }
            val label = listOf(className, subjectName).filter { it.isNotBlank() }.joinToString("_")
                .ifBlank { schoolName.ifBlank { "Scores" } }
            val file = writeCsvToCache(context, "EduCoreNG_Scores_${sanitize(label)}.csv", sb.toString())
            shareCsvFile(
                context = context,
                file = file,
                subject = "Scorebook CSV • ${listOf(className, subjectName).filter { it.isNotBlank() }.joinToString(" · ")}",
                chooserTitle = "Share Scorebook CSV",
            )
        }.onFailure {
            Toast.makeText(context, "Could not export scores CSV: ${it.message}", Toast.LENGTH_LONG).show()
        }
    }

    fun shareInvoicesCsv(
        context: Context,
        schoolName: String,
        filterLabel: String,
        invoices: List<InvoiceRecord>,
    ) {
        if (invoices.isEmpty()) {
            Toast.makeText(context, "No fee invoices to export.", Toast.LENGTH_SHORT).show()
            return
        }
        runCatching {
            val sb = StringBuilder()
            sb.appendLine("Reference,Student Name,Class,Term,Session,Total Amount (NGN),Amount Paid (NGN),Outstanding (NGN),Status,Due Date")
            invoices.forEach { inv ->
                sb.appendLine(
                    csvRow(
                        inv.ref,
                        inv.student_name,
                        inv.class_name,
                        inv.term,
                        inv.session,
                        String.format(java.util.Locale.US, "%.2f", inv.total_amount),
                        String.format(java.util.Locale.US, "%.2f", inv.amount_paid),
                        String.format(java.util.Locale.US, "%.2f", inv.outstanding),
                        inv.status,
                        inv.due_date,
                    )
                )
            }
            val label = "${schoolName.ifBlank { "EduCoreNG" }}_${filterLabel.ifBlank { "Invoices" }}"
            val file = writeCsvToCache(context, "EduCoreNG_Fees_${sanitize(label)}.csv", sb.toString())
            shareCsvFile(
                context = context,
                file = file,
                subject = "Fee Ledger CSV • $filterLabel",
                chooserTitle = "Share Fee Ledger CSV",
            )
        }.onFailure {
            Toast.makeText(context, "Could not export fee CSV: ${it.message}", Toast.LENGTH_LONG).show()
        }
    }

    fun shareStaffAttendanceCsv(
        context: Context,
        schoolName: String,
        titleLabel: String,
        records: List<StaffAttendanceRecord>,
    ) {
        if (records.isEmpty()) {
            Toast.makeText(context, "No staff attendance records to export.", Toast.LENGTH_SHORT).show()
            return
        }
        runCatching {
            val sb = StringBuilder()
            sb.appendLine("Date,Staff Name,Staff ID,Clock In,Clock Out,Method,Status")
            records.forEach { rec ->
                sb.appendLine(
                    csvRow(
                        rec.date,
                        rec.staffName,
                        rec.staffId,
                        rec.clockInTime,
                        rec.clockOutTime,
                        rec.method,
                        rec.status,
                    )
                )
            }
            val label = "${schoolName.ifBlank { "EduCoreNG" }}_${titleLabel.ifBlank { "Staff_Attendance" }}"
            val file = writeCsvToCache(context, "EduCoreNG_Staff_Attendance_${sanitize(label)}.csv", sb.toString())
            shareCsvFile(
                context = context,
                file = file,
                subject = "Staff Attendance CSV • $titleLabel",
                chooserTitle = "Share Staff Attendance CSV",
            )
        }.onFailure {
            Toast.makeText(context, "Could not export staff attendance CSV: ${it.message}", Toast.LENGTH_LONG).show()
        }
    }

    fun shareHealthClinicCsv(
        context: Context,
        schoolName: String,
        rows: List<Array<String>>,
    ) {
        if (rows.isEmpty()) {
            Toast.makeText(context, "No clinic visits to export.", Toast.LENGTH_SHORT).show()
            return
        }
        runCatching {
            val sb = StringBuilder()
            sb.appendLine("Time,Student Name,Class,Complaint,Observation / Action,Disposition,Guardian")
            rows.forEach { cols -> sb.appendLine(csvRow(*cols)) }
            val label = schoolName.ifBlank { "EduCoreNG" }
            val file = writeCsvToCache(context, "EduCoreNG_Clinic_${sanitize(label)}.csv", sb.toString())
            shareCsvFile(
                context = context,
                file = file,
                subject = "Health Office Clinic Log • $label",
                chooserTitle = "Share Clinic Log CSV",
            )
        }.onFailure {
            Toast.makeText(context, "Could not export clinic log CSV: ${it.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun csvRow(vararg fields: String): String =
        fields.joinToString(",") { escapeCsv(it) }

    private fun escapeCsv(value: String): String {
        val clean = value.replace("\r\n", " ").replace('\n', ' ').replace('\r', ' ')
        return if (clean.contains(',') || clean.contains('"') || clean.startsWith(" ") || clean.endsWith(" ")) {
            "\"${clean.replace("\"", "\"\"")}\""
        } else {
            clean
        }
    }

    private fun formatNum(value: Double): String =
        if (value % 1.0 == 0.0) value.toInt().toString() else String.format(java.util.Locale.US, "%.1f", value)

    private fun writeCsvToCache(context: Context, fileName: String, content: String): File {
        val dir = File(context.cacheDir, "exports")
        if (!dir.exists()) dir.mkdirs()
        val file = File(dir, fileName)
        FileOutputStream(file).use { out ->
            // UTF-8 BOM so Microsoft Excel opens special symbols cleanly
            out.write(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()))
            out.write(content.toByteArray(StandardCharsets.UTF_8))
        }
        return file
    }

    private fun shareCsvFile(context: Context, file: File, subject: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }

    private fun sanitize(value: String): String =
        value.trim().replace(Regex("[^A-Za-z0-9_-]+"), "_").ifBlank { "export" }.take(32)
}
