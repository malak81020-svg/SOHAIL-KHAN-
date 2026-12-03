package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.Examination
import com.example.model.UserRole
import com.example.ui.components.AppDropdownField
import com.example.ui.components.BarChartCard
import com.example.ui.components.BarEntry
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatKpiCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.AccentBlue
import com.example.ui.theme.AccentGreen
import com.example.ui.theme.PrimaryPurple
import com.example.util.AcademicCalculations
import com.example.util.ExportHelper
import com.example.viewmodel.WorkspaceData
import kotlin.math.roundToInt

@Composable
fun ExamsMarksScreen(
    data: WorkspaceData,
    initialTab: Int = 0,
    onSaveExam: (Examination) -> Unit,
    onDeleteExam: (String) -> Unit,
    onSaveMark: (studentId: String, exam: Examination, obtained: Double, remarks: String) -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val role = data.currentRole
    var activeTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    var editingExam by remember { mutableStateOf<Examination?>(null) }
    var markDialogExam by remember { mutableStateOf<Examination?>(null) }

    var selectedReportStudentId by remember(data.students, role, data.profile.activeLinkedId) {
        mutableStateOf(
            if (role == UserRole.Student && data.profile.activeLinkedId.isNotBlank()) data.profile.activeLinkedId
            else data.students.firstOrNull()?.id.orEmpty()
        )
    }

    Scaffold(
        floatingActionButton = {
            if (activeTab == 0 && role != UserRole.Student) {
                FloatingActionButton(
                    onClick = {
                        editingExam = Examination(
                            examCode = "EX-${(data.examinations.size + 1).toString().padStart(2, '0')}",
                            examDate = AcademicCalculations.todayIso(),
                            academicYear = data.profile.academicYear,
                            courseId = data.courses.firstOrNull()?.id.orEmpty(),
                            classId = data.classes.firstOrNull()?.id.orEmpty()
                        )
                    },
                    modifier = Modifier.testTag("add_exam_fab")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Schedule Examination")
                }
            }
        }
    ) { pad ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(pad)
        ) {
            TabRow(selectedTabIndex = activeTab) {
                Tab(selected = activeTab == 0, onClick = { activeTab = 0 }, text = { Text("Exams") })
                Tab(selected = activeTab == 1, onClick = { activeTab = 1 }, text = { Text("Marks & Grades") })
                Tab(selected = activeTab == 2, onClick = { activeTab = 2 }, text = { Text("Report Cards") })
            }

            when (activeTab) {
                0 -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Text("Examination Schedules", style = MaterialTheme.typography.headlineSmall)
                        }
                        if (data.examinations.isEmpty()) {
                            item {
                                EmptyStateCard(Icons.AutoMirrored.Filled.Assignment, "No Examinations", "Create Quizzes, Assignments, Midterms, Finals, or Practical exams.")
                            }
                        } else {
                            items(data.examinations, key = { it.id.ifBlank { it.examCode } }) { exam ->
                                val courseName = data.courses.firstOrNull { it.id == exam.courseId }?.courseName ?: exam.courseId
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                                ) {
                                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${exam.examCode} • ${exam.examName}", style = MaterialTheme.typography.titleMedium)
                                            Text("${exam.examType} | $courseName | ${exam.subject}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                            Text("Date: ${exam.examDate} • Max: ${exam.totalMarks} • Pass: ${exam.passingMarks}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        if (role != UserRole.Student) {
                                            IconButton(onClick = { markDialogExam = exam }) {
                                                Icon(Icons.AutoMirrored.Filled.Assignment, contentDescription = "Enter Marks", tint = PrimaryPurple)
                                            }
                                            IconButton(onClick = { editingExam = exam }) {
                                                Icon(Icons.Filled.Edit, contentDescription = "Edit Exam")
                                            }
                                        }
                                        if (role == UserRole.Administrator) {
                                            IconButton(onClick = { onDeleteExam(exam.id) }) {
                                                Icon(Icons.Filled.Delete, contentDescription = "Delete Exam", tint = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    val visibleMarks = remember(data.marks, role, data.profile.activeLinkedId) {
                        if (role == UserRole.Student && data.profile.activeLinkedId.isNotBlank()) {
                            data.marks.filter { it.studentId == data.profile.activeLinkedId }
                        } else {
                            data.marks
                        }
                    }
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("Marks & Grading Sheet", style = MaterialTheme.typography.headlineSmall)
                                    Text("Scale: A+ ≥${data.gradingScale.aPlusMin}% | A ≥${data.gradingScale.aMin}% | B ≥${data.gradingScale.bMin}% | C ≥${data.gradingScale.cMin}% | D ≥${data.gradingScale.dMin}%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                OutlinedButton(onClick = {
                                    ExportHelper.exportCsv(
                                        context,
                                        "Marks_Results",
                                        listOf("Student ID", "Student Name", "Subject", "Obtained", "Total", "Percentage", "Grade", "Result"),
                                        visibleMarks.map { m ->
                                            val st = data.students.firstOrNull { it.id == m.studentId }
                                            listOf(st?.studentId ?: m.studentId, st?.fullName ?: "Student", m.subject, m.obtainedMarks.toString(), m.totalMarks.toString(), "${m.percentage}%", m.grade, if (m.passed) "Pass" else "Fail")
                                        }
                                    ).onSuccess { onMessage("Marks CSV ready.") }
                                }) {
                                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("CSV")
                                }
                            }
                        }

                        if (role != UserRole.Student && data.examinations.isNotEmpty()) {
                            item {
                                Button(
                                    onClick = { markDialogExam = data.examinations.first() },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("enter_marks_button")
                                ) {
                                    Text("Enter / Update Student Marks")
                                }
                            }
                        }

                        if (visibleMarks.isEmpty()) {
                            item { EmptyStateCard(Icons.AutoMirrored.Filled.Assignment, "No Marks Recorded", "Enter marks from an examination to compute percentages and grades.") }
                        } else {
                            items(visibleMarks, key = { it.id.ifBlank { "${it.examinationId}_${it.studentId}" } }) { m ->
                                val st = data.students.firstOrNull { it.id == m.studentId }
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(st?.fullName ?: m.studentId, style = MaterialTheme.typography.titleMedium)
                                            Text("${m.subject} • ${m.obtainedMarks.toInt()} / ${m.totalMarks.toInt()} (${m.percentage}%)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                            if (m.remarks.isNotBlank()) {
                                                Text(m.remarks, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text("Grade ${m.grade}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            StatusPill(if (m.passed) "Pass" else "Fail")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    val student = data.students.firstOrNull { it.id == selectedReportStudentId }
                    val studentMarks = data.marks.filter { it.studentId == selectedReportStudentId }
                    val studentAttendance = data.attendance.filter { it.studentId == selectedReportStudentId }
                    val attSummary = AcademicCalculations.summarizeAttendance(studentAttendance)
                    val avgPct = if (studentMarks.isNotEmpty()) ((studentMarks.map { it.percentage }.average()) * 10.0).roundToInt() / 10.0 else 0.0
                    val overallGrade = AcademicCalculations.calculateGrade(avgPct, data.gradingScale)
                    val overallPassed = studentMarks.isNotEmpty() && studentMarks.all { it.passed }

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Text("Student Performance & Report Card", style = MaterialTheme.typography.headlineSmall)
                            Spacer(Modifier.height(8.dp))
                            if (data.students.isNotEmpty() && role != UserRole.Student) {
                                AppDropdownField(
                                    label = "Select Student",
                                    selectedValue = selectedReportStudentId,
                                    options = data.students.map { it.id to "${it.studentId} — ${it.fullName}" },
                                    onOptionSelected = { selectedReportStudentId = it }
                                )
                            }
                        }

                        if (student == null) {
                            item { EmptyStateCard(Icons.Filled.PictureAsPdf, "No Student Selected", "Enroll students to generate academic report cards.") }
                        } else {
                            item {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    StatKpiCard("Average Score", "$avgPct%", "Overall Grade: $overallGrade", Icons.AutoMirrored.Filled.Assignment, AccentBlue, Modifier.weight(1f))
                                    StatKpiCard("Attendance", "${attSummary.ratePercent}%", if (studentMarks.isEmpty()) "Pending" else if (overallPassed) "PASS" else "FAIL", Icons.AutoMirrored.Filled.Assignment, AccentGreen, Modifier.weight(1f))
                                }
                            }
                            item {
                                BarChartCard(
                                    title = "Subject-Wise Performance",
                                    subtitle = "${student.fullName} (${student.studentId})",
                                    entries = studentMarks.map { BarEntry(it.subject.take(8), it.percentage.toFloat(), PrimaryPurple) }
                                )
                            }
                            item {
                                Button(
                                    onClick = {
                                        val course = data.courses.firstOrNull { it.id == student.courseId }
                                        val clsName = data.classes.firstOrNull { it.id == student.classId }?.let { "${it.className} (${it.section})" } ?: student.classId
                                        ExportHelper.exportStudentReportCardPdf(
                                            context = context,
                                            institutionName = data.profile.institutionName,
                                            student = student,
                                            course = course,
                                            className = clsName,
                                            marks = studentMarks,
                                            attendanceRecords = studentAttendance
                                        ).onSuccess { onMessage("Report Card PDF generated for ${student.fullName}.") }
                                            .onFailure { onMessage("PDF generation failed: ${it.localizedMessage}") }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("export_report_card_pdf_button")
                                ) {
                                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Generate & Export PDF Report Card")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingExam?.let { draft ->
        var code by remember { mutableStateOf(draft.examCode) }
        var name by remember { mutableStateOf(draft.examName) }
        var type by remember { mutableStateOf(draft.examType) }
        var subject by remember { mutableStateOf(draft.subject) }
        var date by remember { mutableStateOf(draft.examDate) }
        var total by remember { mutableStateOf(draft.totalMarks.toString()) }
        var passing by remember { mutableStateOf(draft.passingMarks.toString()) }
        var courseId by remember { mutableStateOf(draft.courseId) }
        var classId by remember { mutableStateOf(draft.classId) }

        AlertDialog(
            onDismissRequest = { editingExam = null },
            title = { Text(if (draft.id.isBlank()) "Schedule Examination" else "Edit Examination") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("Exam Code *") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Exam Name *") }, modifier = Modifier.fillMaxWidth())
                    AppDropdownField("Exam Type", type, listOf("Quiz", "Assignment", "Midterm", "Final Examination", "Practical Examination").map { it to it }) { type = it }
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject *") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Exam Date (YYYY-MM-DD)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = total, onValueChange = { total = it }, label = { Text("Total Marks *") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = passing, onValueChange = { passing = it }, label = { Text("Passing Marks *") }, modifier = Modifier.fillMaxWidth())
                    if (data.courses.isNotEmpty()) {
                        AppDropdownField("Course *", courseId, data.courses.map { it.id to it.courseName }) { courseId = it }
                    }
                    if (data.classes.isNotEmpty()) {
                        AppDropdownField("Class *", classId, data.classes.map { it.id to "${it.className} (${it.section})" }) { classId = it }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSaveExam(
                        draft.copy(
                            examCode = code.trim(),
                            examName = name.trim(),
                            examType = type,
                            subject = subject.trim(),
                            examDate = date.trim(),
                            totalMarks = total.toLongOrNull() ?: 100L,
                            passingMarks = passing.toLongOrNull() ?: 50L,
                            courseId = courseId,
                            classId = classId
                        )
                    )
                    editingExam = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editingExam = null }) { Text("Cancel") } }
        )
    }

    markDialogExam?.let { exam ->
        var selectedExamId by remember { mutableStateOf(exam.id) }
        val activeExam = data.examinations.firstOrNull { it.id == selectedExamId } ?: exam
        var selectedStudentId by remember { mutableStateOf(data.students.firstOrNull()?.id.orEmpty()) }
        var obtainedStr by remember { mutableStateOf("") }
        var remarks by remember { mutableStateOf("") }

        val previewObtained = obtainedStr.toDoubleOrNull() ?: 0.0
        val previewPct = AcademicCalculations.calculatePercentage(previewObtained, activeExam.totalMarks.toDouble())
        val previewGrade = AcademicCalculations.calculateGrade(previewPct, data.gradingScale)

        AlertDialog(
            onDismissRequest = { markDialogExam = null },
            title = { Text("Record Examination Marks") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (data.examinations.isNotEmpty()) {
                        AppDropdownField("Examination", selectedExamId, data.examinations.map { it.id to "${it.examName} (${it.subject})" }) { selectedExamId = it }
                    }
                    if (data.students.isNotEmpty()) {
                        AppDropdownField("Student", selectedStudentId, data.students.map { it.id to "${it.studentId} — ${it.fullName}" }) { selectedStudentId = it }
                    }
                    OutlinedTextField(
                        value = obtainedStr,
                        onValueChange = { obtainedStr = it },
                        label = { Text("Obtained Marks (0 - ${activeExam.totalMarks})") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Live Preview: $previewPct% • Grade $previewGrade", style = MaterialTheme.typography.labelMedium, color = PrimaryPurple)
                    OutlinedTextField(value = remarks, onValueChange = { remarks = it }, label = { Text("Remarks") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    val valNum = obtainedStr.toDoubleOrNull()
                    if (valNum == null || selectedStudentId.isBlank()) {
                        onMessage("Please select a student and enter valid numeric marks.")
                    } else {
                        onSaveMark(selectedStudentId, activeExam, valNum, remarks.trim())
                        markDialogExam = null
                    }
                }) { Text("Save Marks") }
            },
            dismissButton = { TextButton(onClick = { markDialogExam = null }) { Text("Cancel") } }
        )
    }
}
